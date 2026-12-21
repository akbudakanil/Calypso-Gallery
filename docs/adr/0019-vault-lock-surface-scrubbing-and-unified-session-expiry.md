# ADR 0019: Immediate Vault-Lock Surface Scrubbing, Encrypted Resume Queries, and Unified 30-Minute Session Expiry

- **Status:** Implemented
- **Date:** 2026-12-21
- **Relates to:** [ADR 0002](0002-operational-security-hardening.md) (operational security & key zeroization), [ADR 0009](0009-isolated-media-decoding.md) (isolated media decoding), [ADR 0010](0010-rust-native-vault-session-and-key-isolation.md) (Rust-native vault session & `zeroize`), [ADR 0015](0015-screen-capture-protection-policy.md) (screen capture protection), commit `9cdc320` (expired vault redirect under privacy curtain)

---

## 1. Context & Problem Statement

Under [ADR 0002](0002-operational-security-hardening.md) and [ADR 0010](0010-rust-native-vault-session-and-key-isolation.md), leaving Calypso Gallery (going to the launcher, recents, or another app) or turning off the screen immediately wipes the vault's `VMK` and `KEK` from native Rust memory via `ZeroizeOnDrop` (unless a registered foreground file operation is actively running) and clears viewing caches (`VaultBitmapPool`, `IsolatedMetadataCache`, `VideoFragment` encrypted frame cache, `EncryptedMediaDataSource` read-ahead buffers, `ExoPlayer`, Glide RAM/disk caches, and the isolated vault decoder service).

At the same time, to preserve usability, the vault UI session remains resumable behind the opaque `privacyCurtain` + isolated `VaultLockActivity` gate for **30 minutes** (`VAULT_AUTO_LOCK_TIMEOUT_MS`).

A security review on 2026-12-21 identified two concrete gaps in this 0–30 minute resumable window:

1. **Live UI surfaces retained decrypted pixels and plaintext metadata until the 30-minute expiry:**
   - `Glide.clearMemory()` clears only Glide's evictable cache/pool; it does **not** clear or zeroize `Bitmap` instances still attached to live `ImageView` / `GestureImageView` / `SubsamplingScaleImageView` / `RecyclerView.ViewHolder` instances.
   - `PhotoFragment` held full-resolution decrypted bitmaps, deep-zoom tiles, and `IsolatedGifDrawable` frames in RAM (including `ViewPager`'s `offscreenPageLimit = 1` neighbors).
   - `VideoFragment` tore down `ExoPlayer`, but did not explicitly zeroize/clear a cover bitmap attached to `binding.videoPreview`.
   - `MainActivity`, `MediaActivity`, `ViewPagerActivity`, `SearchActivity`, `PhotoVideoActivity`, and `VideoPlayerActivity` kept live `RecyclerView`/`ViewPager` adapters, decrypted filename/album-name lists (`mDirs`, static `MediaActivity.mMedia`, `mMediaFiles`, `mAllMedia`), toolbar titles, and plaintext search bar queries in RAM until `onVaultSessionExpired()` fired after 30 minutes.
   - Relying solely on `App.syncPrivacyCurtain()` (`View.INVISIBLE` + opaque overlay) is a **visual boundary**, not a **memory or defense-in-depth boundary**: a RAM dump within 0–30 minutes could extract currently open images and album listings, and any future UI/lifecycle bug (analogous to the pre-`9cdc320` expiry race) could briefly expose live views without re-authentication.

2. **Timeout mismatch between random sorting (20 min) and vault session expiry (30 min):**
   - `RANDOM_ORDER_EXPIRY_MS` was 20 minutes (using wall-clock `System.currentTimeMillis()`) while `VAULT_AUTO_LOCK_TIMEOUT_MS` was 30 minutes (using monotonic `SystemClock.elapsedRealtime()`).
   - Once `ViewPagerActivity` and `MediaActivity` drop live media lists on background lock and reload from disk after re-authentication, returning between minute 20 and minute 30 would reshuffle the user's album and left/right neighbors even though their vault session was still within the 30-minute resume window.

---

## 2. Architectural Decision

### 2.1 Four-Tier Data Disposition Model on Background / Screen-Off

On `App.onActivityStopped()` (last visible activity stopped, excluding configuration changes) and `Intent.ACTION_SCREEN_OFF`, **every piece of vault-related RAM state** falls into one of four explicit tiers:

| Tier | Data Category | Action at Lock Time (`t = 0`) | Behavior on Re-Auth (`0..30 min`) | Action at Full Expiry (`t >= 30 min`) or Explicit Exit |
| :--- | :--- | :--- | :--- | :--- |
| **1. Keys & Caches** | Rust `VMK`/`KEK`, `EncryptedMediaDataSource`, `ExoPlayer`, `VaultBitmapPool`, `VideoFragment` frame cache, `IsolatedMetadataCache` (width/height/rotation/animated), Glide memory & disk caches, `CryptoManager.metadataCache`/`folderNameCache`, vault clipboard, isolated vault decoder process | **Wiped / zeroized immediately** (`CryptoManager.clearViewingCachesOnly()` + `CryptoManager.clearKeys()` unless deferred by active `ForegroundOperationRegistry`) | Re-derived via Argon2id / strong biometrics; caches repopulated on demand | Same (plus stalled-op watchdog force wipe) |
| **2. Live UI Pixels & Decrypted Metadata** | `PhotoFragment` (`gesturesView` bitmap, `subsamplingView` tiles, `IsolatedGifDrawable`, `photoDetails`), `VideoFragment` (`videoPreview` bitmap), `RecyclerView` attached `ImageView` bitmaps + pool, `MainActivity.mDirs`/`mDirsIgnoringSearch`, static `MediaActivity.mMedia`, `ViewPagerActivity.mMediaFiles`, `SearchActivity.mAllMedia`, toolbar titles (`MainActivity`, `MediaActivity`, `ViewPagerActivity`, `PhotoVideoActivity`, `VideoPlayerActivity`) | **Dropped & zeroized immediately** via `VaultSurfaceLockRegistry.onVaultLocked()` and `purgeEncryptedStaticMediaCache()` (idempotent guard prevents double-scrub overwrites) | Re-fetched and re-decoded cleanly from encrypted `.bin`/`.meta` files on disk (~100–300 ms) | Same; flags reset and expired surfaces redirected home under curtain |
| **3. Plaintext User Search Queries** | Active search text typed by the user in `MainActivity`, `MediaActivity`, or `SearchActivity` while inside the vault | **Encrypted immediately before key wipe** into an `FVSTR:` AEAD blob (`purpose = "vault_search_query"`) via `CryptoManager.encryptStringForVault()`, then plaintext cleared from `EditText` and activity fields | Decrypted via `CryptoManager.decryptStringFromVault()` once keys are restored and re-applied to the search filter | Encrypted blob discarded (`null`) |
| **4. Opaque Navigation / Resume Coordinates** | Random hex physical paths (`mPath`, `mDirectory`), `virtual_album_<id>`, scroll offset (`position`, `offset`), video playback position (`mPositionAtPause`, `mVideoPlaybackPositions`), and `RandomOrderManager` hex-path order | **Kept unencrypted in RAM** (opaque identifiers / numeric offsets only; zero decrypted names or pixels) | Used to return to the exact album, item, scroll position, video millisecond, and identical random neighbors | Cleared (`mPendingVaultScrollOffset = null`, `mVideoPlaybackPositions.clear()`, `RandomOrderManager.clearVaultOrders()`) |

### 2.2 Ordering Invariant & Idempotency

In `VaultSessionManager.wipeRamKeysPreservingSession()`:

1. `CryptoManager.clearViewingCachesOnly()` runs **first**, while `VMK`/`KEK` are still unlocked in Rust (and even when a foreground operation is active).
2. `VaultPlaybackSessionRegistry.onVaultLocked()` synchronously executes on the main thread:
   - Closes & zeroizes encrypted streams (`VaultLockAwareStream`),
   - Tears down active players (`VaultLockAwarePlayer`) — saving `mPositionAtPause` into `ViewPagerActivity.mVideoPlaybackPositions` **before** pager detachment,
   - Scrubs all registered UI surfaces (`VaultSurfaceLockRegistry` / `VaultLockAwareSurface`) — capturing scroll offsets, encrypting any active search query under `FVSTR:` while `VMK`/`KEK` are still present, zeroizing live bitmaps (`eraseColor(0)`), detaching adapters, and clearing plaintext lists/titles.
3. `CryptoManager.clearKeys()` then calls `NativeVaultSession.lockSessionNative()`, zeroizing `VMK`/`KEK` in Rust. Because `lockVaultInternal()` also invokes `clearViewingCachesOnly()` for direct `lockVault()` callers, every surface scrub handler carries an **idempotent guard** (`mNeedsVaultReloadAfterLock` / `mNeedsVaultReload` / `mNeedsVaultTitleRestore`) so the second callback never overwrites the captured scroll offset or `FVSTR:` search blob.

### 2.3 Unified 30-Minute Expiry Window (`RandomOrderManager`)

- `RANDOM_ORDER_EXPIRY_MS` is unified with `VAULT_AUTO_LOCK_TIMEOUT_MS` (**30 minutes**), matching the existing user-facing FAQ contract (`faq_vault_timeout_text`) with zero translation churn.
- `RandomOrderManager` now uses monotonic `SystemClock.elapsedRealtime()` (matching `VaultSessionManager`) so wall-clock/NTP/timezone changes cannot desynchronize random-order expiry from vault session expiry.
- `RandomOrderManager.clearVaultOrders(vaultRootPath)` purges `"vault_show_all"`, encrypted album scopes, hidden virtual album scopes holding `.bin` paths, and vault directory entries on full 30-minute expiry (`lockNow()`) and explicit vault exit (`performVaultExit()`), while leaving public gallery random orders untouched.

---

## 3. Rationale: Why Tier-4 Opaque Coordinates Are Not Encrypted

Encrypting Tier-4 coordinates would have negligible CPU cost (< 0.2 ms for a small JSON payload), so performance is **not** the reason they remain unencrypted. They are kept unencrypted for three concrete architectural reasons:

1. **Android `Activity.intent` and `ActivityTaskManager` boundary:**
   - `MediaActivity`, `ViewPagerActivity`, `PhotoVideoActivity`, and `VideoPlayerActivity` receive `DIRECTORY`, `PATH`, `EXTRA_ALBUM_PATH`, and `SHOW_VIRTUAL_ALBUM` in their launch `Intent`. Even if local Kotlin fields were encrypted, the same opaque path strings remain in `Activity.intent` and Android's system-server `ActivityRecord`.
2. **Lock-time surface detection (`9cdc320`):**
   - `Activity.isExpiredVaultHomeRedirectNeeded()` must decide—**while the vault is locked and `VMK`/`KEK` are absent**—whether an activity belongs to a vault surface so it can stay behind the privacy curtain and redirect cleanly to gallery home after 30 minutes or process death.
3. **`FVSTR:` payload cap for large random-order lists:**
   - `CryptoManager.decryptStringFromVault()` enforces an 8 KiB cap (`MAX_VAULT_STR_CIPHER_BYTES`) on non-JSON strings. A vault album with thousands of `.bin` paths in `RandomOrderManager` would exceed that cap if serialized into a single `FVSTR:` blob.

### What Tier-4 Does — and Does Not — Reveal

- **Does NOT reveal:**
  - Original filenames (stored encrypted inside `FGVLTENC` v1 headers),
  - Original album names (stored encrypted inside `.meta` / `FVSTR:` records),
  - Pixel data, thumbnails, image dimensions (`width`/`height`), aspect ratio, orientation, color profile, EXIF/GPS metadata, or animation hints (`IsolatedMetadataCache.clearVault()` runs at `t = 0`),
  - User-typed search terms (encrypted into `FVSTR:` at `t = 0`).
- **Narrow residual exposure (0–30 min only):**
  - A privileged attacker performing a live RAM dump within 0–30 minutes can correlate *activity metadata*: which opaque random-hex `.bin` file on disk was most recently opened, its playback timestamp (`videoPositionMs > 0` implies the file is a video at least that long), scroll index, and the random shuffle order of opaque `.bin` paths. None of these reveal file contents, names, or pixel structure, and all of them are purged at 30 minutes (`lockNow()`) or explicit exit.

---

## 4. Honest Hardware, OS, and Runtime Boundaries

Even with Rust `zeroize` and immediate UI surface scrubbing, user-space Android code cannot control every lower layer. These residual risks are explicitly acknowledged:

1. **GPU / Graphics Pipeline / SurfaceFlinger Buffers:**
   - Calling `Bitmap.eraseColor(0)` and `setImageDrawable(null)` zeroes CPU-accessible mutable `Bitmap` pixel memory, and `View.INVISIBLE` + `privacyCurtain` + `FLAG_SECURE` block screenshots, Recents snapshots, and visual leaks.
   - However, hardware-accelerated rendering copies pixels into GPU textures (Vulkan / OpenGL ES), `RenderThread` display lists, and `TextureView`/`SurfaceView` `GraphicBuffer`s backed by ION/DMA-BUF/VRAM. Those hardware buffers are owned by the OS/GPU driver and cannot be deterministically overwritten from user space; they persist until the compositor/driver reclaims or overwrites them.
2. **JVM / ART Managed Heap & Immutable `String`s:**
   - While `VMK` and `KEK` live exclusively in GC-free Rust memory (`ZeroizeOnDrop`, per [ADR 0010](0010-rust-native-vault-session-and-key-isolation.md)), decrypted filenames, album names, and `Medium` objects exist transiently on the ART heap while the vault is actively viewed. Clearing references (`mDirs.clear()`, `mMedia = ArrayList()`, `title = ""`) makes them unreachable and prevents UI exposure, but ART's moving/compacting GC does not zero freed heap pages immediately; residual string bytes may linger until GC and page reuse.
3. **Immutable / Hardware-Backed Bitmaps & Native Decoders:**
   - `Bitmap.eraseColor(0)` only operates on mutable bitmaps (`isMutable == true`). Hardware-backed or immutable bitmaps (if ever produced outside `VaultBitmapPool`) can only be dereferenced/recycled, leaving deallocated native memory to the OS allocator (`jemalloc`/`scudo`). Unbinding the isolated vault decoder service (`IsolatedServiceBridge.unbindVaultImmediately`) terminates the isolated decoder process so the OS reclaims its address space.
4. **CPU Registers, Compiler Stack Spills, Swap/zRAM:**
   - As documented in [ADR 0010 §6](0010-rust-native-vault-session-and-key-isolation.md#6-known-limitations-and-honest-security-boundaries), `zeroize` guarantees volatile heap/stack writes + compiler fences on `Drop`, but no user-space library can clear CPU registers, compiler-spilled temporaries, or kernel zRAM/swap pages.
5. **Disk Ciphertext Size & OS-Level Privileged Services:**
   - `FGVLTENC` v1 does not pad payloads to fixed buckets, so on-disk `.bin` file sizes remain visible at the filesystem layer (independent of RAM state).
   - Malicious Accessibility services, root-level live instrumentation (`ptrace`/Frida while unlocked), and OS kernel crash dumps remain outside an unprivileged app's threat boundary ([ADR 0002 §9](0002-operational-security-hardening.md#9-deferred--residual-risk)).

---

## 5. Implementation Map & Verification

- **Core registries & policies:**
  - [VaultPlaybackSessionRegistry.kt](../../app/src/main/kotlin/org/fossify/gallery/helpers/vault/VaultPlaybackSessionRegistry.kt) (`VaultLockAwareSurface`, `VaultSurfaceLockRegistry`)
  - [CryptoManager.kt](../../app/src/main/kotlin/org/fossify/gallery/helpers/CryptoManager.kt) (`clearViewingCachesOnly()` now calls `purgeEncryptedStaticMediaCache()`)
  - [VaultSessionManager.kt](../../app/src/main/kotlin/org/fossify/gallery/helpers/VaultSessionManager.kt) (`clearVaultOrders()` on expiry/exit)
  - [RandomOrderManager.kt](../../app/src/main/kotlin/org/fossify/gallery/helpers/RandomOrderManager.kt) (`RANDOM_ORDER_EXPIRY_MS = VAULT_AUTO_LOCK_TIMEOUT_MS`, monotonic clock, `clearVaultOrders()`)
- **Surface lock-scrub & re-auth restore helpers:**
  - [PhotoFragmentVault.kt](../../app/src/main/kotlin/org/fossify/gallery/fragments/PhotoFragmentVault.kt)
  - [VideoFragmentVault.kt](../../app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragmentVault.kt)
  - [VideoPlayerActivityVault.kt](../../app/src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivityVault.kt)
  - [VaultSurfaceLockCleanup.kt](../../app/src/main/kotlin/org/fossify/gallery/activities/VaultSurfaceLockCleanup.kt)
  - [VaultGridLockHandlers.kt](../../app/src/main/kotlin/org/fossify/gallery/activities/VaultGridLockHandlers.kt)
  - [VaultViewerLockHandlers.kt](../../app/src/main/kotlin/org/fossify/gallery/activities/VaultViewerLockHandlers.kt)
  - [VaultDestroyCleanup.kt](../../app/src/main/kotlin/org/fossify/gallery/activities/VaultDestroyCleanup.kt) (`onDestroy()` scrubbing so finished vault activities never retain `mMediaFiles`, adapters, or titles until GC)
  - [VaultSessionMetadataPurge.kt](../../app/src/main/kotlin/org/fossify/gallery/activities/VaultSessionMetadataPurge.kt)
- **Automated tests:**
  - `RandomOrderManagerTest` (30-min alignment, 25-min preservation, `clearVaultOrders` isolation)
  - `VaultLockPolicyTest` (immediate `MediaActivity.mMedia` purge on background lock, normal gallery preservation)
  - `VaultExpiryRedirectTest` (lock-scrub contract checks across all vault surfaces, `FVSTR:` search query encryption before key wipe, surface scrubbing + random-order preservation until 30-min expiry)
- **Static analysis:** `:app:detekt` (`maxIssues: 0`), `:app:lintFossDebug`.

---

## 6. On-Device ADB Verification Log (2026-12-21)

- **Scope & release note:** Executed on a non-rooted physical Android device against `com.calypso.gallery` **v1.3.2 (`versionCode 60`, release)** and `com.calypso.gallery.debug` (debug). Version `1.3.2` predates the hardening fixes; the patched build including `VaultDestroyCleanup.kt` ships in the **next release after `1.3.2`**.
- **Privacy hygiene:** Synthetic canary values only (`CANARY_ALBUM_9911`, `CANARY_MEDIA_7722.jpg`, `CANARY_VIDEO_8833.mp4`, `CANARY_QUERY_5533`). No device serial numbers, personal paths/hashes, screenshots, or `.hprof` artifacts are committed; device-side `/data/local/tmp/after_lock.hprof` was deleted immediately after pulling.

| Check | Area | Status | Recorded Evidence |
| :--- | :--- | :--- | :--- |
| **1** | View hierarchy & privacy curtain | **Pass** | Post-lock `dumpsys activity com.calypso.gallery`: `0` canary matches (baseline showed both photo & video in `ViewPagerActivity` fragment `mArguments`); `android:id/content` transitioned to `I` (`INVISIBLE`) on `MainActivity`, `MediaActivity`, and `ViewPagerActivity`; `app:id/view_pager` `INVISIBLE` with detached fragment refs. |
| **2** | Isolated `vault_decoder` teardown | **Pass** | Verified for both photo and video playback: `com.calypso.gallery:vault_decoder` exited immediately on `HOME` (main process RSS dropped `291–295 MB → ~150 MB`). Confirmed on both release and debug builds. |
| **3** | JVM heap dump (`.hprof`, debug) | **Pass (re-verified after fix)** | Initial `after_lock.hprof` (`59.4 MB`) found `2` destroyed `ViewPagerActivity` instances retaining `mMediaFiles.size == 2` with canary `Medium` refs prior to GC → **fixed in `VaultDestroyCleanup.kt`**. Re-test on rebuilt debug APK (`54.5 MB`, after opening video, JPG, and `CANARY_QUERY_5533`): `MediaActivity.mMedia=0`, `mLastSearchedText=""`, `mEncryptedVaultSearchQuery` starts with `FVSTR:` (`len=102`, `contains_canary=False`); `MainActivity.mDirs=0`, `mDirsIgnoringSearch=0`, `mEncryptedVaultSearchQuery=null`; **`ViewPagerActivity` (`2` destroyed instances): `mMediaFiles.size=0`, `canary_hits=[]`, `vault_bin_items_in_mMediaFiles=0`**; `SearchActivity` `0` instances; `VideoFragment` `0` instances (`sVideoFrameCache=0`); `CryptoManager` `metadataCache`/`folderNameCache`/`encryptedFolderCache` `baseCount=0, table_non_null=0`; `VaultBitmapPool.pool=0`; `IsolatedMetadataCache.vaultCache=0`. |
| **4** | Rust native RAM (`VMK`/`KEK`) | **Pass (re-verified after fix on `fossRelease`)** | Initial live `/proc/$PID/mem` scan on `Pixel_8` API 35 (`google_apis`, `x86_64`, `userdebug`, `uid=0(root)`) against pre-fix debug APK (`209.12–209.23 MB`): baseline `VMK=1`, `KEK=1` in `rw-p 8KB ...base.apk`; after `KEYCODE_HOME` + 3s and `KEYCODE_SLEEP` + 3s (`mWakefulness=Asleep`), `VMK=1` and `KEK=1` remained in `static SESSION` (`.bss`) at adjacent offsets (`+0x18cc`/`+0x18ec`) with `Option` tag already cleared to `None` (`0x0000`) and `active_key_id=1`. Root cause: `guard.take()` (`Option::take()`) moved `VaultSession` out before `ZeroizeOnDrop` ran, zeroing only the moved copy. **Fixed in `session.rs`** by calling `session.zeroize()` in-place via `guard.as_mut()` before `*guard = None` in both `lock_session()` and `install_session_keys()`. **Re-test on rebuilt `gallery-60-foss-release.apk` (`opt-level=3`, `lto=true`, `codegen-units=1`, `PID=9506`):** baseline (`701` regions / `228.18 MB`, `0` errors) `VMK=1`, `KEK=1` in `rw-p 4KB ...base.apk`; **`KEYCODE_HOME` + 3s** (`706` regions / `229.33 MB`): **`VMK=0`, `KEK=0`**; **`KEYCODE_SLEEP` + 3s** (`709` regions / `229.56 MB`): **`VMK=0`, `KEK=0`**; **explicit vault exit** (`708` regions / `231.12 MB`): **`VMK=0`, `KEK=0`**. *Android 15 observation:* Initial `KEYCODE_APP_SWITCH` (Recents) kept `MainActivity` at `mResumed=true mStopped=false mWindowVisibility=0` under Pixel Launcher, so `onStop()` did not fire yet (`VMK=1`, `KEK=1`, and live surface stayed visible despite active `FLAG_SECURE` + `HIDE_NON_SYSTEM_OVERLAY_WINDOWS`). **Fixed via `onTopResumedActivityChanged` + `2000 ms` debounced lock (`calypso-recents-consistency.patch`) and re-verified on rebuilt `gallery-60-foss-release.apk` (`PID=24106`):** baseline (`608` regions / `187.51 MB`, `0` errors) `VMK=1`, `KEK=1`; **`KEYCODE_APP_SWITCH` + 3s** (`609` regions / `187.55 MB`, `0` errors): `android:id/content` `INVISIBLE` and **`VMK=0`, `KEK=0`**; returning to the app launched `VaultLockActivity` automatically (matching Android 13). **Scope note:** Dynamic root `/proc/$PID/mem` scanning was performed on an `x86_64` API 35 emulator only. For `arm64-v8a` (`lib/arm64-v8a/libcalypso_argon2.so` in `gallery-60-foss-release.apk`, `opt-level=3`, `lto=true`, `codegen-units=1`), only static binary verification was performed (confirming 64 `strb wzr` + 1 `strh wzr` in-place zeroing stores in `lockSessionNative` before clearing the `Option` tag, plus `PIE`, `NX_STACK`, `GNU_RELRO`, `BIND_NOW`, `STRIPPED`); dynamic `/proc/$PID/mem` testing on a rooted physical ARM64 device was not performed. |
| **5** | Disk caches & temp files (`run-as`, counts only) | **Pass** | `cache/image_manager_disk_cache`: `9 → 0` files after vault lock; `cache/glide`, `cache/picasso-cache`, `cache/temp`, `cache/share_temp`: absent; `files/`: `1 → 1`. |
| **6** | `FLAG_SECURE` & Recents | **Pass (default) / 1 follow-up finding** | `SECURE` and `HIDE_NON_SYSTEM_OVERLAY_WINDOWS` verified active on `MainActivity`, `MediaActivity`, and `ViewPagerActivity`; Recents card blank under default settings. `screencap` skipped per privacy constraint. **Follow-up finding:** when `blockVaultScreenshots = false`, `ScreenCapturePolicy.kt` passes `activity.setRecentsScreenshotEnabled(true)`, leaving vault thumbnails in Recents. |
| **7** | 0–30 min UX resume (random order, video position, search query) | **Pending** | Manual check of random-order preservation, `00:25` video resume, neighbors, and decrypted `FVSTR:` query restore pending. |
| **8** | Process death & 30+ min expiry | **Process death: Pass** / 31-min wait: Pending | After `HOME` + `adb shell am kill com.calypso.gallery` (`0` remaining processes), reopening routed directly to normal gallery home without showing the lock prompt or any vault frame. |
| **9** | Logcat canary scan | **Pass** | `0` application log matches across `CANARY_*`, `FVSTR:`, `VMK`, and `KEK`. |

### Follow-Up Items
1. Decide whether to decouple `setRecentsScreenshotEnabled(false)` (and related non-screenshot protections) from `blockVaultScreenshots` in [ScreenCapturePolicy.kt](../../app/src/main/kotlin/org/fossify/gallery/helpers/ScreenCapturePolicy.kt) or remove the preference outright (ADR 0015 amendment).
2. Complete **Check 7** manually and re-verify **Check 4** on the rebuilt APK using the `adb root`-capable `Google APIs` (`userdebug`) emulator.

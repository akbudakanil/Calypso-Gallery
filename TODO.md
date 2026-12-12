# TODO List

## Encrypted Vault & Privacy

### [x] Prevent internal `Pictures/` fallback for encrypted vaults using external storage (SD card / USB OTG)

- **Status:** The silent `Pictures/` fallback was removed. When an album has no recorded `.origin` or its external SD card / USB OTG location is unavailable, the physical destination folder picker (`FilePickerDialog`) is opened directly so hidden media are never written to the internal `Pictures/` directory without the user's consent.
- **Future Improvement Idea:** Optionally add an extra restriction toggle under Settings > Encrypted Vault that allows only external storage paths in the destination picker when decrypting from an external vault.

### [ ] Support `.keyx` keyfile for unlocking the encrypted vault

- **Goal:** Allow users to unlock the encrypted vault using a `.keyx` keyfile (either alongside the vault passphrase as two-factor KDF input or as a configured keyfile unlock mechanism), while preserving the `FGVLTENC` v1 security invariants.
- **Key Considerations:**
  - Provide a `.keyx` file picker and management flow under Settings → Encrypted Vault and the vault unlock prompt (using SAF / local file selection without adding any network permissions).
  - Derive/mix keyfile entropy cleanly into the Argon2id/HKDF key-derivation flow, wipe all keyfile buffers (`ByteArray`) in `finally` blocks, and keep sensitive material out of logs and backups.
  - Evaluate compatibility with the encrypt-only desktop companion CLI (`tools/calypso-cli/`) so `.keyx`-protected vaults can also be targeted during offline desktop encryption if needed.

### [ ] Evaluate moving `FGVLTENC` v1 streaming AEAD (`AES256_GCM_HKDF`) payload decryption into native Rust (`ZeroizeOnDrop`)

- **Status (Deferred / Not Currently Planned):** Keeping Tink payload streaming on `tink-android` is the intentional architecture documented in [ADR 0010](docs/adr/0010-rust-native-vault-session-and-key-isolation.md).
- **Documented Residual Risk (`ikm` Playback Window):** While an encrypted vault video is actively open/playing (while the vault is unlocked), Tink's `com.google.crypto.tink.subtle.AesGcmHkdfStreaming` holds a copy of that single file's 32-byte `DEK` in an internal `byte[] ikm` field on the ART JVM heap and does not `fill(0)` it on `close()`. Reusing a single session-bound `SeekableByteChannel` in [EncryptedMediaDataSource.kt](app/src/main/kotlin/org/fossify/gallery/helpers/EncryptedMediaDataSource.kt) already avoids spawning dozens of extra `ikm` copies during seeks, and [VaultPlaybackSessionRegistry.kt](app/src/main/kotlin/org/fossify/gallery/helpers/vault/VaultPlaybackSessionRegistry.kt) immediately closes the channel on vault lock; however, ART Moving GC / `init_on_free=0` kernels can still retain stale heap copies until overwritten.
- **Future Rationale (If Reopened):** Moving `AES256_GCM_HKDF` 256 KiB segment seeking and decryption into `rust/calypso-argon2/` (`ZeroizeOnDrop` native memory) would eliminate even the single-file `DEK` (`ikm`) from the ART heap and prevent any JVM GC relocation copies, at the cost of re-implementing Tink's streaming state machine in Rust and maintaining strict byte-for-byte parity with `tools/calypso-cli/` and `tink-android`.

### [ ] Evaluate optional bounded, zeroizable RAM cache for decrypted vault grid thumbnails

- **Status (Deferred / 0 RAM Cache Preserved):** Encrypted vault thumbnail requests continue to enforce `skipMemoryCache(true)` and `DiskCacheStrategy.NONE` per [ADR 0002](docs/adr/0002-operational-security-hardening.md) §4 and [ADR 0011](docs/adr/0011-thermal-and-cpu-performance-optimization.md) Phase 2 (single-pass header decryption + `FLAG_SKIP_EXIF` only).
- **Tradeoff & Security Constraints (If Reopened):** Fast back-and-forth scrolling in large encrypted albums re-decrypts embedded thumbnails (~320px JPEG inside the header) on every bind. A future bounded LRU cache (e.g., 20–30 MiB cap) could reduce repeated header decryptions, **only if**:
  - Cache lives strictly in-memory for decrypted display thumbnails while unlocked (zero disk writes).
  - Every evicted, cleared, or trimmed `Bitmap` is explicitly wiped (`eraseColor(0)` / pixel overwrite) and recycled immediately upon eviction, vault lock, background/screen-off, or process `onTrimMemory`.
  - Session epoch binding prevents stale cache hits across lock/unlock transitions.

### [x] Harden background/screen-off security during active foreground vault operations

- **Context:** Per [ADR 0002](docs/adr/0002-operational-security-hardening.md) §7 and [VaultSessionManager.kt](app/src/main/kotlin/org/fossify/gallery/helpers/VaultSessionManager.kt), when `ForegroundOperationRegistry.isActive` is `true` (copy/move, encrypt/decrypt, export, secure wipe, sync), RAM vault keys are intentionally preserved across backgrounding and screen-off so active transfers are not corrupted mid-flight, while `VaultLockActivity` re-authentication is armed and `clearKeys()` runs once the operation ends (`onForegroundOperationEnded`).
- **Implemented (Phase 1 — Items 1–3):**
  1. **Still wipe non-essential viewing caches on background/screen-off:** Split `wipeRamKeysPreservingSession()` in [VaultSessionManager.kt](app/src/main/kotlin/org/fossify/gallery/helpers/VaultSessionManager.kt) so `CryptoManager.clearViewingCachesOnly()` runs unconditionally before the `ForegroundOperationRegistry.isActive` early return, clearing `VaultPlaybackSessionRegistry`, `VideoFragment` encrypted frame cache, `IsolatedMetadataCache`, `VaultBitmapPool`, `SeekableExtractorsFactory`, Glide RAM cache, and vault clipboard without touching `cacheDir/images` or unbinding `IsolatedServiceBridge`.
  2. **Enforce strict notification lockscreen privacy:** Updated [FileOperationService.kt](app/src/main/kotlin/org/fossify/gallery/helpers/operations/FileOperationService.kt) to use `Notification.VISIBILITY_PRIVATE` on both channel and notification with a neutral `setPublicVersion(...)` lockscreen placeholder (`ic_files_vector` + `file_operation_generic`), alongside existing `COUNT_SUMMARY_REGEX` scrubbing.
  3. **Heartbeat-based stalled-operation watchdog:** Added `touchHeartbeat()`, `isStalled()`, and `cancelStalledOperation()` in [ForegroundOperationRegistry.kt](app/src/main/kotlin/org/fossify/gallery/helpers/operations/ForegroundOperationRegistry.kt) (fed from streaming encrypt/decrypt/wipe/copy loops) and `FOREGROUND_OP_STALL_TIMEOUT_MS` (15 min) + `CryptoManager.forceClearKeysOnStall()` in [VaultSessionManager.kt](app/src/main/kotlin/org/fossify/gallery/helpers/VaultSessionManager.kt).
- **Optional Future Enhancement (Phase 2 — Item 4):**
  4. **Optional strict-lock user setting (default off):** Consider an advanced Settings → Encrypted Vault toggle to pause/cancel background vault transfers and wipe keys immediately on screen-off for high-threat environments, keeping the current non-interruptive behavior as the default.

## File Operations & Notifications

### [ ] Re-enable Android notifications for file operations

- **Current Status (Suspended):** Android file operation notifications have been temporarily suspended via `ANDROID_NOTIFICATIONS_SUSPENDED = true` in [FileOperationService.kt](app/src/main/kotlin/org/fossify/gallery/helpers/operations/FileOperationService.kt); [OperationProgressFormatter.kt](app/src/main/kotlin/org/fossify/gallery/helpers/OperationProgressFormatter.kt) skips requesting notification permission, and the Settings → Notifications section has been removed in [SettingsActivity.kt](app/src/main/kotlin/org/fossify/gallery/activities/SettingsActivity.kt). In-app progress dialogs (`CryptoProgressDialog`) and `PARTIAL_WAKE_LOCK` CPU protection remain active.
- **Preserved Infrastructure:** The layout (`activity_settings.xml` `settings_category_notifications`), `Config.kt` notification preferences (`notificationsEnabled`, `notifyCopyMove`, `notifyCrypto`, `notifyDelete`, `notifyVirtualAlbum`), `OperationNotificationCategory.kt`, and all 11 locale `strings.xml` entries were kept intact without deletion.
- **Checklist Before Re-enabling:**
  1. Verify on a physical device via `adb logcat` why `FileOperationService` / `NotificationManager` / `POST_NOTIFICATIONS` / OEM background restrictions suppressed notifications.
  2. Set `FileOperationService.ANDROID_NOTIFICATIONS_SUSPENDED = false`.
  3. Restore `CATEGORY_NOTIFICATIONS` in `SettingsActivity.kt` (`categorySpecs`, `settingsHubGeneralCard`, and `setupNotifications()`, referencing commit `9b55e8faf` if needed).
  4. Preserve the two-tier design: a minimal "in progress" notification while the app is in the foreground, a progress bar + anonymous `"current / total (%x)"` summary when backgrounded, and immediate removal (`STOP_FOREGROUND_REMOVE`) with no completion notification when finished.

### [x] Show a dedicated explanation (and Exclude fallback) when Android 11+ blocks `.nomedia` creation

- **Context:** On Android 11+ (`API 30+`), `MediaProvider` (FUSE) blocks creating `.nomedia` files in the storage root and top-level public/system directories (such as `Audiobooks`, `Alarms`, `DCIM`, `Documents`, `Download`, `Movies`, `Music`, `Notifications`, `Pictures`, `Podcasts`, `Ringtones`, `Recordings`), even when `MANAGE_EXTERNAL_STORAGE` (All Files access) is granted. Currently, [ActivityNoMedia.kt](app/src/main/kotlin/org/fossify/gallery/extensions/ActivityNoMedia.kt) surfaces the raw OS error (e.g., `Operation not permitted`) or a generic unknown-error toast, which looks like an app bug.
- **Proposed UX & Implementation:**
  1. **Detect at failure time (no upfront static blocklist):** Still attempt `.nomedia` creation first so OEM/ROM/SD-card differences and subfolders (e.g., `DCIM/MyAlbum`) are never needlessly blocked. When direct creation fails despite All Files access on Android 11+ (e.g., `IOException` / `EPERM` / `SecurityException` on a top-level public directory or storage root), show a dedicated localized explanation instead of a raw OS toast.
  2. **Explain why and offer actionable alternatives:** Inform the user in a clear dialog that Android 11+ system restrictions prevent `.nomedia` files in top-level system folders, and suggest/offer the built-in alternatives:
     - **Exclude (`Exclude` / Hariç Tut):** Hides the folder inside Calypso Gallery without touching disk (offer a direct "Exclude instead" action when triggered from the album menu in [DirectoryAdapter.kt](app/src/main/kotlin/org/fossify/gallery/adapters/DirectoryAdapter.kt)).
     - **Encrypt (`Encrypt` / Şifrele):** Moves the media into the Encrypted Vault if hiding from other apps is required.
  3. **Cover both entry points:** Ensure both the main album overflow menu ([DirectoryAdapter.kt](app/src/main/kotlin/org/fossify/gallery/adapters/DirectoryAdapter.kt)) and Settings → Manage hidden folders ([HiddenFoldersActivity.kt](app/src/main/kotlin/org/fossify/gallery/activities/HiddenFoldersActivity.kt)) present the localized message cleanly on the UI thread.

## Isolated Media Decoding

### [ ] Evaluate pure-Rust AVIF decoding (`rav1d` + `mp4parse`) in `rust/calypso-media/`

- **Context:** `glide:avif-integration` (`libavif`/`libaom`) was removed (ADR 0009 Option 2) so zero third-party C/C++ image decoder `.so` binaries remain in the APK. Android 12+ (`API 31+`) decodes AVIF via OS `ImageDecoder` inside `isolatedProcess="true"`; Android 8–11 (`API 26–30`) currently has AVIF decoding disabled.
- **Future Goal (Option 3):** Evaluate adding pure-Rust `rav1d` + `mp4parse` inside `rust/calypso-media/` to restore AVIF support on Android 8–11 and add defense-in-depth on newer OS versions without reintroducing C/C++ FFI, weighing APK binary size and build complexity. See [docs/adr/0009-isolated-media-decoding.md](docs/adr/0009-isolated-media-decoding.md).
- **Decision (December 2026):** No change planned. AVIF remains OS-decoded on Android 12+ (`API 31+`) and unsupported on Android 8–11 (`API 26–30`); this item stays only as a record of the rejected Option 3 and can be reopened if affected-device share or user demand materially changes. General principle reaffirmed alongside this decision: prefer codecs with broad audit/fuzzing exposure and a maintainer base beyond a small team (the same bar that keeps the `wpd`/`zenwebp` WebP routes waiting below).

### [ ] Upgrade static WebP from Option A to Option B (100% pure-Rust static WebP) when `image-webp` gains lossy SIMD

- **Context:** `image-webp (0.2.4)` currently handles all lossless (`VP8L`) WebP, animated WebP playback, and lossy (`VP8 `) WebP up to `4 MP` (`MAX_RUST_LOSSY_WEBP_PIXELS`), while `> 4 MP` valid lossy WebP defers to isolated OS codecs (`libwebp` inside `isolatedProcess="true"`).
- **Security & Thermal Rationale:** Removing the 4 MP fallback eliminates C/C++ `libwebp` memory-corruption exposure (e.g., CVE-2023-4863 class) on large lossy WebP files. However, lifting the cap before ARM64 NEON/SIMD acceleration would cause a ~4–10× slowdown and noticeable CPU heat on large (12–50 MP) lossy WebP images, so staying on Option A until SIMD lands is the right security/thermal balance.
- **Tracking & Readiness Signals:**
  - Watch Releases (`Releases only`) on `https://github.com/image-rs/image-webp` (`https://crates.io/crates/image-webp`) for `SIMD`, `NEON`, `aarch64`, or `VP8`/lossy decode speedup notes.
  - Because `image-webp` favors strict `#![forbid(unsafe_code)]`, it may not add hand-written NEON intrinsics. The `zenwebp` route is **closed unless an explicit AGPL policy decision is taken**: `zenwebp >= 0.4` is AGPL-3.0-only OR commercial (the Imazen dual-license business model; `0.1.x`-`0.3.x` were MIT OR Apache-2.0, and upstream has no relicensing signal). AGPLv3 is legally combinable with Calypso's GPLv3 (§13 of both licenses) and the app is fully offline, so this is a project-policy decision (all current Rust dependencies are permissive-licensed), not a legal incompatibility — but do not adopt it by default. Instead watch `wpd` (Halide Compression, BSD-2-Clause, handwritten SIMD assembly via `fearless_simd`, released October 2026, not yet on crates.io) or any future mature, audited, NEON-accelerated permissively-licensed pure-Rust WebP decoder before removing `MAX_RUST_LOSSY_WEBP_PIXELS`. Note neither Chromium nor Firefox uses a pure-Rust WebP decoder (both ship C `libwebp`), so Option B has no browser-alignment tailwind; it is driven purely by this app's threat model.

### [x] Evaluate migrating `jxl-oxide` to `jxl-rs` once `jxl-rs` stabilizes on crates.io

- **Implemented (December 2026):** Replaced `jxl-oxide (0.12.6)` with `jxl (0.8.0)` in `rust/calypso-media/` (exact version pinned via `Cargo.lock`). Probe and static decode now drive the streaming decoder (`adjust_orientation = false` to preserve codestream-order semantics, orientation still applied downstream from the caller's EXIF value), requesting `RGBA8` output directly and enforcing the unchanged `32 MP` cap at `BasicInfo` before any pixel allocation. Verified: `cargo test --locked` green host-side including new 3×3 lossless/alpha fixtures; all four Android ABIs build via `:app:buildRustMediaAndroid`; arm64 `.so` grew by ~44 KiB (+2.1%), armv7 shrank slightly, x86_64 grew by ~750 KiB (AVX-512 kernels — emulator-only ABI, trim candidate if size matters). Cross-decoder spot-checks against `jxl-oxide`: sRGB lossless files bit-identical, photos within ±1 (u8 rounding), ICC files now color-converted to sRGB (max delta 48 on the 1×1 ICC sample), and preview-container files rejected by `jxl-oxide` now decode.

- **Context:** JPEG XL currently runs via pure-Rust `jxl-oxide (0.12.6)` inside `rust/calypso-media/` capped at `32 MP` (`MAX_JXL_SOURCE_PIXELS`). Both Chromium and Firefox adopted Google's continuously fuzzed (OSS-Fuzz) pure-Rust `jxl-rs` crate, making it the stronger long-term engine for patch velocity, fuzzing coverage against malformed `.jxl` files, and decode speed/thermals. **Production proof (October 2026):** Chrome 155 (2026-10-06) and Firefox 158 (2026-10-13) ship `jxl-rs` decoding enabled by default on all platforms including Android/WebView (Chromium integrates it through a Blink wrapper, not as a Skia codec), so `jxl-rs` is the decoder both browser engines converged on.
- **Tracking & Readiness Signals:**
  - Watch Releases (`Releases only`) on `https://github.com/libjxl/jxl-rs` and track the pure-Rust `jxl` crate on `https://crates.io/crates/jxl` (not `jpegxl-rs`, which wraps C++ `libjxl`).
  - Migrate once: (1) **Pre-`1.0` status alone is not a blocker** — the incumbent `jxl-oxide (0.12.x)` is also pre-`1.0`, and Chromium's own integration pattern is to vendor an exact `jxl-rs` version and roll it routinely; pin the exact version in `Cargo.lock` (`--locked` builds) and accept that the API surface is isolated to the JXL probe/decode functions in `static_decoders.rs` behind the existing `FORMAT_JXL` dispatch, so a breaking upstream change costs a one-file update. (2) `aarch64-linux-android` compiles cleanly in pure Rust with offline `cargo build --locked` (no external C toolchain) — verified for `jxl 0.8.0` via `cargo check` in December 2026; re-verify on every version bump. (3) Header/bounds probing and pixel/memory caps match `jxl-oxide` (keep the `32 MP` cap), with acceptable APK binary size impact and conformance spot-checks against the `jxl-oxide` corpus.
- **Security Invariants:** `jxl-rs` uses audited `unsafe` blocks on SIMD hot paths; keep `isolatedProcess="true"` sandboxing and the `MAX_JXL_SOURCE_PIXELS` (`32 MP`) DoS/OOM cap intact after migration.

### [ ] Evaluate replacing unmaintained `androidsvg` (1.4, 2019) with pure-Rust `resvg` in `rust/calypso-media/`

- **Context:** SVG is fail-closed by default (`showSvgFiles = false`, ADR 0009 Phase 5) and, when explicitly enabled, rendered in the isolated process by `com.caverock:androidsvg-aar (1.4)` — last released 2019-05-28 with no ongoing maintenance, which the in-app warning string already discloses to users. Neither browser engine is a migratable target on Android: Skia's `SkSVGDOM` lives in `experimental/svg`, is not exposed by the Android platform (`ImageDecoder` has no SVG decode path), and Chromium does not use it for web SVG (Blink has its own engine); Gecko's SVG engine is not embeddable outside Firefox/Servo.
- **Candidate:** `resvg` (`usvg` + `tiny-skia` rendering) is the Rust-ecosystem equivalent of the browser rustification path (same direction as Chromium's Rust PNG and `jxl-rs`): now developed under the Linebender org, Apache-2.0 OR MIT since `0.45`, monthly releases (`0.51.0`, 2026-12-07), and verified to compile cleanly for `aarch64-linux-android` via `cargo check` (December 2026, `default-features = false`). Rendering into the existing RGBA/`SharedMemory` transport inside `rust/calypso-media/` would remove the last legacy Java SVG parser and keep the `isolatedProcess="true"` boundary.
- **Constraints before enabling by default:** keep SVG default-off/fail-closed until proven; disable text rendering and system-font access in the isolated process (no font files reachable there); disable external resource resolution in `usvg` (no external images/fonts — embedded raster images only, to prevent SSRF-style file/network lookup from crafted SVGs); reuse existing input-size, output-dimension and pixel caps against SVG decompression bombs (including `.svgz`); measure APK binary size impact. The small-team/audit bar reaffirmed in the AVIF item applies: track `resvg` governance and fuzzing coverage as a migration precondition.

## Storage & Performance

### [ ] Evaluate lowering Glide's disk cache cap from 250 MiB to 192 MiB

- **Status (Undecided):** Keep the current 250 MiB default for now. WebP thumbnails reduced storage use substantially, but a lower cap could limit cache growth on devices with little free space.
- **Trade-off:** 192 MiB lowers the maximum cache by about 58 MiB; it may also cause earlier LRU eviction and more thumbnail/video-frame decoding when revisiting large libraries, especially on older devices. Compare storage use and revisit responsiveness on physical devices before changing the cap. 128 MiB remains a more aggressive option and is not selected.

### [ ] Complaint-driven diagnostic check: Vault video playback buffer cap (`12 s / 24 MiB` + `64 KiB` read-ahead)

- **Status (No Change Planned Unless User Reports Occur):** Current defaults in [Constants.kt](app/src/main/kotlin/org/fossify/gallery/helpers/Constants.kt) (`EXOPLAYER_VAULT_MAX_BUFFER_MS = 12000`, `EXOPLAYER_VAULT_TARGET_BUFFER_BYTES = 24 MiB`, `VAULT_DATA_SOURCE_READ_AHEAD_BYTES = 64 KiB`, with `setPrioritizeTimeOverSizeThresholds(false)` in [ZeroizingExoAllocator.kt](app/src/main/kotlin/org/fossify/gallery/helpers/vault/ZeroizingExoAllocator.kt)) are intentionally byte-capped for RAM plaintext safety.
- **When to Investigate & Quick Diagnosis:** Only revisit if users report stuttering or frequent rebuffering on **very high-bitrate (>100 Mbps) 4K/8K vault videos played over slow external USB-OTG / legacy SD cards** (where `24 MiB` holds ~1.5–2 s instead of 12 s) or slow reopen after vault lock:
  1. Check `adb logcat -s CipherReadProbe` ([MediaReadPatternProbe.kt](app/src/main/kotlin/org/fossify/gallery/helpers/MediaReadPatternProbe.kt)) to inspect read sizes, seek count, and open count.
  2. Check [EncryptedMediaDataSource.kt](app/src/main/kotlin/org/fossify/gallery/helpers/EncryptedMediaDataSource.kt) (`VAULT_DATA_SOURCE_READ_AHEAD_BYTES`, currently `64 KiB`) and [ZeroizingExoAllocator.kt](app/src/main/kotlin/org/fossify/gallery/helpers/vault/ZeroizingExoAllocator.kt) (`EXOPLAYER_VAULT_TARGET_BUFFER_BYTES`, currently `24 MiB`).
  3. **Security Invariant:** Never re-enable `setPrioritizeTimeOverSizeThresholds(true)` for vault playback or remove `ZeroizingExoAllocator` / `VaultPlaybackSessionRegistry` T0 lock teardown if tuning these values.

### [ ] Evaluate `TextureView` → `SurfaceView` migration in standalone `VideoPlayerActivity` (`gestureVideoPlayer`)

- **Context:** `VideoPlayerActivity` ([VideoPlayerActivity.kt](app/src/main/kotlin/org/fossify/gallery/activities/VideoPlayerActivity.kt), [activity_video_player.xml](app/src/main/res/layout/activity_video_player.xml)) is only used when the `gestureVideoPlayer` setting is enabled; default playback uses `ViewPagerActivity` / `VideoFragment`, which relies on `TextureView` for ViewPager swiping and `sVideoFrameCache`. Switching `VideoPlayerActivity` to `SurfaceView` avoids per-frame GPU texture copy/re-composition on 4K60 videos.
- **Mandatory Security & Compatibility Preconditions Before Implementing:**
  - Call `surfaceView.setSecure(shouldProtect)` in `onCreate()` **before** window/surface attachment (and recreate the view if protection toggles at runtime), because `Window.FLAG_SECURE` alone does not protect a separate `SurfaceView` layer against screen capture (`MediaProjection`).
  - Never call `setZOrderOnTop(true)` or `setZOrderMediaOverlay(true)`, and explicitly clear/hide the surface (`setVideoSurface(null)` / `View.INVISIBLE`) on `onPause()`, `onStop()`, and vault lock so no ghost video frame leaks behind `App.syncPrivacyCurtain()` (`TranslucentTheme`).
  - Resolve `GestureFrameLayout` pinch-to-zoom incompatibility on Android 8–12 (`minSdk = 26`) where `SurfaceView` does not obey View matrix transforms, and verify screen recording (`MediaProjection`) + lock-screen transitions on a physical device.

### [x] Enable optimized WebP disk caching (`DiskCacheStrategy.RESOURCE`) for unencrypted public MP4 fullscreen previews

- **Implemented Design:** In [VideoFragment.kt](app/src/main/kotlin/org/fossify/gallery/fragments/VideoFragment.kt) and [ViewerMediaPrefetcher.kt](app/src/main/kotlin/org/fossify/gallery/helpers/media/ViewerMediaPrefetcher.kt) (`applyPublicVideoPreviewCacheOptions`, gated by `VideoPlaybackUtils.shouldDiskCacheVideoPreview`), unencrypted public video default covers (`frameTimeMicros == null`, max 1080 px longest edge) now cache as quality-82 WebP via `DiskCacheStrategy.RESOURCE` keyed by `mMedium.getKey()`.
- **Cache Footprint & Security Invariants:** Mid-playback resume/seek frames (`frameTimeMicros != null`) remain RAM-only (`DiskCacheStrategy.NONE`) to avoid multi-entry disk bloat per video, and encrypted vault videos (`isEncrypted == true`) strictly retain `DiskCacheStrategy.NONE` and `skipMemoryCache(true)`, preserving [IsolatedMediaDecodingPolicyTest.kt](app/src/test/kotlin/org/fossify/gallery/IsolatedMediaDecodingPolicyTest.kt) and [VaultVideoPlaybackSecurityTest.kt](app/src/test/kotlin/org/fossify/gallery/VaultVideoPlaybackSecurityTest.kt).

### [ ] Evaluate isolated MediaStore thumbnail fallback for unencrypted PNG/WebP/MP4 (never direct `ContentResolver.loadThumbnail()`)

- **Why Direct `ContentResolver.loadThumbnail()` Is Rejected:** On AOSP (`ContentResolver.loadThumbnail`), OS-generated or on-demand thumbnails are decoded in-process via `ImageDecoder.decodeBitmap(...)` inside the caller's process, which violates [ADR 0009](docs/adr/0009-isolated-media-decoding.md) (`android:isolatedProcess="true"` boundary for untrusted image codecs). It must never be called from the main app process.
- **Deferred Alternative & Trade-offs:** An isolated variant could query `ContentResolver.openTypedAssetFileDescriptor(uri, "image/*", Bundle(ContentResolver.EXTRA_SIZE, ...))` and stream the returned descriptor into `:media_decoder` for PNG/WebP/MP4 fallback previews, avoiding re-decoding huge originals. However, it is deferred because MediaStore misses `.nomedia` and unindexed folders, may trigger Android `.thumbnails` writes on shared storage, and adds cross-process binder IPC latency.

## Search & Local AI Models

### [ ] Add Settings support for user-supplied lightweight visual search models (e.g., EmbeddingGemma)

- **Goal:** Add a Settings section allowing users to import, configure, and manage external lightweight on-device visual/semantic search models (such as EmbeddingGemma) without bundling large model weights in the APK or requiring internet access.
- **Key Considerations:**
  - Keep the app 100% offline and FOSS-compliant: users supply/select local model files from device storage (or external storage) via Settings, with clear model validation, storage usage visibility, and an option to unload/remove the model.
  - Run inference and local embedding indexing strictly on-device, respecting battery/thermal limits and ensuring encrypted vault media are never indexed into unencrypted caches.

## Viewer & UI

### [x] Research video and other media metadata removal, then offer GPS-only and all-metadata options in Properties

- **Status (Phase 1 Implemented):** Unified share and in-place Properties metadata sanitization via `MediaMetadataSanitizer`, `InPlaceMetadataSanitizer`, and `MediaPropertiesDialog` for `jpg`, `jpeg`, `png`, `webp`, `mp4`, and `mov` (with GPS-only + XMP GPS stripping and All-metadata scopes, minimal orientation-only JPEG EXIF wiping MakerNotes/thumbnails, two-pass streaming WebP stripping, backup-restored direct-FS writes, and Android 11+ `MediaStore.createWriteRequest` support). See [ADR 0013](docs/adr/0013-media-metadata-removal-and-properties-integration.md).
- **Optional Future Backlog (Phase 2):**
  - **Track A — Encrypted Vault metadata removal (`EncryptedPropertiesDialog`):** *Medium-High risk.* Must uphold the strict zero-plaintext-on-disk invariant (in-RAM image stripping + `memfd`/in-memory video remuxing before re-encryption with a fresh `DEK`).
  - **Track B — Additional formats (`gif`, `3gp`, `m4v`, `webm`):** *Low-Medium risk.* Pure-Kotlin GIF comment/XMP block stripping and `MediaMuxer` expansion for `.3gp`/`.m4v`/`.webm`.
  - **Track C — Pure-Kotlin ISO-BMFF GPS-only atom patcher for `.mp4`/`.mov`:** *Medium-High risk.* Targeted `©xyz`/`loci`/QuickTime ISO-6709 removal via equal-length `free` boxes without shifting `stco`/`co64` chunk offsets.

### [ ] Hide "Show on map" in viewer overflow menu when photo has no GPS EXIF data

- **Goal:** Only show `menu_show_on_map` inside the viewer "More options" menu ([ViewPagerActivity.kt](app/src/main/kotlin/org/fossify/gallery/activities/ViewPagerActivity.kt) and [PhotoVideoActivity.kt](app/src/main/kotlin/org/fossify/gallery/activities/PhotoVideoActivity.kt)) when the current photo actually contains GPS coordinates, instead of showing it unconditionally and falling back to `unknown_location` in `showFileOnMap()` ([Activity.kt](app/src/main/kotlin/org/fossify/gallery/extensions/Activity.kt)).
- **Performance & Optimization Design:**
  - **Never block the UI thread:** `refreshMenuItems()` runs on every swipe/page change on the main thread; synchronous `ExifInterface` disk/ContentResolver reads inside `refreshMenuItems()` would cause scroll/swipe jank.
  - **Fast-path exclusions:** Skip EXIF probing entirely when `isVaultMedium` is true, when `EXTRA_VIEWER_ACTION_SHOW_ON_MAP` / `BOTTOM_ACTION_SHOW_ON_MAP` already hides the overflow item, or when the medium type cannot carry EXIF GPS (e.g. videos, SVG, GIF).
  - **Bounded in-memory `LruCache`:** Cache `path -> Boolean` in a fixed-size `LruCache` (e.g. 256–500 entries; ~250–350 bytes per entry, ~150–175 KiB max RAM, zero disk footprint).
  - **Async probe on cache miss:** Temporarily keep `menu_show_on_map.isVisible = false` (or use cached value), probe `ExifInterface.getLatLong()` on a background I/O thread, and update `isVisible` + `controller.syncToolbar()` on the UI thread only if the viewer is still displaying the same path.


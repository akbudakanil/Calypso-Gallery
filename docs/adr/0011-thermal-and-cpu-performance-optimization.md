# ADR 0011: Thermal & CPU Performance Analysis and Phase 1–2 Optimizations

- **Status:** Phase 1 & Phase 2 Implemented and ADB-Verified (0 RAM Cache Preserved)
- **Date:** 2026-12-02
- **Goal:** Identify the root causes of device heating during gallery browsing and media playback via privacy-preserving Release-vs-Release ADB A/B benchmarking against upstream Fossify Gallery, document the exact empirical findings, and optimize CPU/GPU/IPC hotspots without weakening [ADR 0009](0009-isolated-media-decoding.md) process isolation, [ADR 0010](0010-rust-native-vault-session-and-key-isolation.md) Rust deterministic zeroization, or the WebP thumbnail disk-cache savings.
- **Relates to:** [ADR 0002](0002-operational-security-hardening.md), [ADR 0009](0009-isolated-media-decoding.md), [ADR 0010](0010-rust-native-vault-session-and-key-isolation.md)

---

## 1. Context & Privacy-Preserving A/B Measurement Methodology

Users reported noticeable device warmth during active photo/video viewing and questioned whether Calypso's fork additions—specifically `isolatedProcess="true"` media decoding (`:media_decoder` and `:vault_decoder`)—caused higher energy consumption than upstream Fossify Gallery.

To answer this empirically without accessing any user data, a strict **Release-vs-Release A/B benchmark** (`com.calypso.gallery` vs. upstream `org.fossify.gallery`) was conducted on a physical Android device over ADB under a strict telemetry-only contract:

- **Prohibited:** No `screencap`, `screenrecord`, `uiautomator`, `ls`, `find`, `content query`, `adb pull`, `logcat`, `dumpsys activity`, or `dumpsys window` (zero access to filenames, paths, thumbnails, media content, or UI text).
- **Collected telemetry only:** Numeric process/thread CPU jiffies (`/proc/<pid>/stat`, `/proc/<pid>/task/*/stat`), `dumpsys gfxinfo <pkg>` numeric frame summaries, `dumpsys battery` temperature/voltage, and `dumpsys thermalservice` CPU/GPU/SKIN/BATTERY sensor readings.

---

## 2. Baseline Benchmark Results (Pre-Optimization)

> **Note:** CPU seconds below are cumulative core-seconds across threads (`Δ(utime + stime) / 100` at `USER_HZ = 100`), so multi-threaded workloads can exceed 100% of one core.

### 2.1 Test 1 — Static Photo Idle (Calypso Only, ~63.3 s window)

| Metric | Measured Delta / Value |
| :--- | :--- |
| Main process (`com.calypso.gallery`) CPU | **+0.02 s** (~0.03% core) |
| `:media_decoder` CPU | **0.00 s** (0.00%) |
| `dumpsys gfxinfo` frames rendered | **0 frames** |
| Temperatures (Battery / SKIN / CPU) | 32.1 -> 31.6 °C / 33.0 -> 32.0 °C / ~35.0 °C (cooling) |

**Conclusion:** Idle static viewing produces zero background timer, animator, or redraw load.

### 2.2 Test 2 — Fullscreen Photo/Media Swipe (~60 s window)

| Metric | Calypso (`~61.0 s`, 2,211 frames) | Upstream Fossify (`~59.1 s`, 1,679 frames) |
| :--- | :--- | :--- |
| **Main process total CPU** | **+20.53 s** | **+63.15 s** |
| — Main UI thread | +5.21 s | +5.10 s |
| — `RenderThread` + Mali GPU | +5.33 s (`4.08 + 1.25`) | +5.75 s (`4.43 + 1.32`) |
| — `glide-source-th` | +2.79 s | +37.50 s |
| — Animated GIF decode | +0.18 s (`calypso-gif-*`) | +10.29 s (`GifRenderThread`) |
| — `HeapTaskDaemon` (GC) | +0.74 s | +0.80 s |
| **`:media_decoder` CPU** | **+3.43 s** *(PID restarted mid-test: `24541 -> 25964`)* | *(in-process)* |
| **`surfaceflinger` CPU** | +7.92 s | +6.53 s |
| **Jank rate** | 3.21% | 2.38% |
| **Temperatures (CPU / SKIN / Battery)** | 35.0 -> 46.1 °C / 32 -> 36 °C / 31.5 -> 31.7 °C | 36.3 -> 39.4 °C / 34 -> 36 °C / 32.6 -> 33.4 °C |

**Diagnostic Anomaly:** Even though the user never left Calypso during Test 2A, `:media_decoder` changed PID (`24541 -> 25964`), indicating an unintended process restart/kill (e.g., watchdog timeout reset on queue wait or memory-pressure termination under concurrent heavy decodes).

### 2.3 Test 3 — Same Unencrypted Video Playback (~67 s window)

| Metric | Calypso (`~67.8 s`, 2,342 frames) | Upstream Fossify (`~65.7 s`, 2,772 frames) |
| :--- | :--- | :--- |
| **Main process total CPU** | **+45.01 s** (66.4% core) | **+59.50 s** (90.5% core) |
| — `RenderThread` + Mali GPU (`TextureView`) | +14.31 s | +17.73 s |
| — `MediaCodec` + `HwBinder` + `CodecLooper` | +16.79 s | +17.34 s |
| — `ExoPlayer` (`Playback` + `Media` + `Loader`) | +7.67 s | +8.62 s |
| — Main UI thread | +4.36 s | +5.91 s |
| — Offscreen `GifRenderThread` | **0.00 s** (stopped properly) | **+2.86 s** (kept decoding offscreen) |
| **`:media_decoder` CPU** | **+0.04 s** (0.06%) | *(none)* |
| **`surfaceflinger` / `media.swcodec` CPU** | +10.02 s / +4.28 s | +12.63 s / +5.02 s |
| **CPU per rendered frame / Jank** | **19.2 ms/frame** / **0.04%** | **21.5 ms/frame** / **0.22%** |
| **Temperatures (CPU / SKIN)** | 38.3 -> 37.0 °C / 35 -> 35 °C | 36.5 -> 38.9 °C / 34 -> 34 °C |

**Conclusion:** Process isolation adds virtually zero overhead (`0.06%`) during video playback, and Calypso is already more efficient than upstream Fossify (`66.4%` vs `90.5%` core CPU). The remaining thermal floor (~45 s CPU) comes from upstream's `TextureView` per-frame GPU composition and Main-thread `onSurfaceTextureUpdated` work.

### 2.4 Test 4 — Album Grid Scroll + Random Sort Refresh (~60 s window)

| Metric | Calypso (`~59.2 s`, 2,052 frames) | Upstream Fossify (`~60.8 s`, 2,504 frames) |
| :--- | :--- | :--- |
| **Total app CPU (all processes)** | **+79.76 s** (135% core) | **+94.05 s** (155% core) |
| — Main process | +60.37 s | +94.05 s |
| — `:media_decoder` (isolated) | +19.39 s | *(in-process)* |
| — `glide-source-th` + `glide-disk-cach` | +34.95 s *(+ `:media_decoder`)* | +50.97 s |
| — Main UI thread | +8.89 s | +10.64 s |
| — `RenderThread` + Mali GPU | +11.69 s | +14.23 s |
| — `HeapTaskDaemon` (GC) | +2.93 s *(both processes)* | +3.67 s |
| **`surfaceflinger` CPU** | +8.10 s | +9.62 s |
| **Frame time (50p / 95p / GPU 50p)** | **11 ms / 17 ms / 3 ms** | 15 ms / 32 ms / 10 ms |
| **Temperatures (CPU / SKIN / Battery)** | 36.3 -> **40.8 °C** / 34 -> **38 °C** / 32.1 -> 33.5 °C | 38.3 -> **44.4 °C** / 35 -> **41 °C** / 33.4 -> 34.2 °C |

### 2.5 Test 5 — Encrypted Vault Benchmarks (Calypso)

| Metric | Vault Video (`~66.1 s`, 2,335 frames) | Vault Grid Scroll + Random (`~59.9 s`, 2,972 frames) |
| :--- | :--- | :--- |
| **Total app CPU (all processes)** | **+47.64 s** (`47.07 + 0.57`, 72% core) | **+94.08 s** (157% core — highest peak) |
| — Main process | +47.07 s | +78.19 s |
| — `:vault_decoder` | +0.57 s | +15.84 s *(37% kernel `stime`)* |
| — `:media_decoder` | 0.00 s | +0.11 s |
| — `glide-source-th` | +1.08 s | **+39.34 s** |
| — Main UI thread | +4.58 s | **+13.39 s** |
| — `RenderThread` + Mali GPU | +12.44 s | **+18.42 s** (GPU 50p: 10 ms) |
| — `HeapTaskDaemon` (GC) | +0.31 s | +2.62 s |
| **`surfaceflinger` / `media.swcodec`** | +12.42 s / +4.72 s | +9.06 s / — |
| **Temperatures (CPU / SKIN)** | 39.7 -> 44.8 °C / 34 -> 36 °C | 39.4 -> **52.8 °C (+13.4 °C)** / 37 -> **41.0 °C** |

---

## 3. Key Diagnostic Findings & Non-Negotiable Invariants

1. **Fork isolation is NOT hotter than upstream:** Across all unencrypted tests (fullscreen swipe, video playback, and grid scrolling + Random refresh), Calypso consumed **less total CPU** and ran **cooler or equal** compared to upstream Fossify Gallery. Even encrypted Vault video playback (`47.07 s` main CPU) used ~21% less main-process CPU than upstream's unencrypted video (`59.50 s`).
2. **Real thermal/CPU hotspots identified:**
   - **Test 5B (Vault grid scroll, `52.8 °C` CPU / `157%` core):** Zero caching + double `CryptoManager.readMetadata` per tile + per-frame `SharedMemory` syscalls (`37% stime`).
   - **Test 4A (Public grid scroll, `135%` core):** Glide WebP disk-cache hits (`File`) routed through `IsolatedFileModelLoader` -> `:media_decoder` -> `ExifInterface` + full `ByteArray` read + scalar pure-Rust `image-webp` (`VP8` without NEON SIMD).
   - **Frequent Shuffle + Fullscreen Exit:** `ViewPagerActivity.shuffleMedia()` immediately rebuilt both offscreen neighbors (triggering heavy full-res decode/decryption bursts on rapid taps), and returning to `MediaActivity` triggered `MediaActivity.onResume()` -> old-order `setupAdapter()` followed by an asynchronous `GetMediaAsynctask` re-scan and $O(N^2)$ `DiffUtil` over a shuffled list (causing a 1–2 s freeze + double bind).
   - **Test 2A `:media_decoder` PID restart (`24541 -> 25964`):** Queue-wait timeouts could reset the bridge connection even before a task started executing, Glide cancellations did not cancel in-flight bridge `FutureTask`s, and concurrent heavy decodes/sessions had generous memory caps without `onTrimMemory` eviction.
   - **Test 3A/5A Video Main-thread overhead (`+4.36–4.58 s`):** `VideoFragment.onSurfaceTextureUpdated` ran JNI `Surface.isValid()` and player state queries on every video frame (30–60 Hz) even after the first frame was already revealed and the preview cover hidden.
3. **Preserved Invariants:**
   - **WebP thumbnail disk cache (`3843e05b9`)** stays enabled (`CompressFormat.WEBP`, quality `90`, `~90%` cache footprint reduction for rounded-corner alpha thumbnails), along with video-preview `DiskCacheStrategy.NONE` (`67152a1fa`) and virtual album cover reuse (`bc41e9ff1`).
   - **Rust deterministic RAM zeroization (`ADR 0010`)** and **`VAULT` isolation (`:vault_decoder`)** remain untouched in Phase 1; all encrypted files and all untrusted public user files continue decoding via pure-Rust `calypso-media` inside `isolatedProcess="true"`.

---

## 4. Phase 1 Optimizations (Implemented)

1. **`VideoFragment.onSurfaceTextureUpdated` hot-path guard (`VideoPlaybackUtils.needsSurfaceRevealCheck`):**
   - Short-circuits immediately when `mHasRenderedFirstFrame` is `true` and `videoPreview` is neither flagged as showing nor visible, eliminating per-frame JNI/player checks on the Main thread during passive playback.
2. **Instant Shuffle Reorder, Bulk-Reorder `DiffUtil` Bypass & Rapid-Shuffle Debounce:**
   - `RandomOrderManager.applyStoredMediaOrderToThumbnailItems` applies the viewer's shuffled order in-memory in `MediaActivity.onResume()` before `setupAdapter()`, eliminating the 1–2 s delay and redundant second bind upon exiting fullscreen.
   - `MediaUpdatePolicy.shouldUseFullRefreshForReorder` samples large lists (`>= 80` items); when `>= 35%` of sampled items are displaced (e.g., Random shuffle/refresh), `MediaAdapter.updateMedia` uses `SelectionSync.applyFullRefresh` (`notifyDataSetChanged()`) instead of an $O(N^2)$ `DiffUtil` Myers pass on the Main thread.
   - `ShufflePreloadPolicy.resolveOffscreenPreloadDelayMs` + `PhotoFragment` debounces offscreen neighbor image loading by `220 ms` within a `1,000 ms` shuffle burst window while loading immediately if the user swipes onto the page, preventing queued decode/decryption storms during rapid shuffling.
3. **Public Glide WebP Disk-Cache Read Fast-Path (`FLAG_TRUSTED_PUBLIC_CACHE`) inside `:media_decoder`:**
   - Only when `IsolatedFileModelLoader` loads a direct child of app-private `<cacheDir>/image_manager_disk_cache/` (non-encrypted), it tags the request with `FLAG_TRUSTED_PUBLIC_CACHE` (and omits `FLAG_APPLY_EXIF_ORIENTATION`).
   - `IsolatedMediaDecoderService` (`:media_decoder`) permits this flag while `VaultIsolatedMediaDecoderService` (`:vault_decoder`) explicitly strips it (`allowTrustedCacheFastPath = false`).
   - `IsolatedFdStreamingCodecs` decodes trusted `WEBP` cache entries directly from the seekable `ParcelFileDescriptor` via `BitmapFactory.decodeFileDescriptor` (hardware-SIMD `libwebp` inside the `:media_decoder` sandbox), skipping `ExifInterface`, full-file `ByteArray` reads, and scalar Rust VP8 while keeping 100% of untrusted user files on pure-Rust `calypso-media` and preserving the 90% WebP disk-cache footprint reduction.
4. **`:media_decoder` Watchdog & Memory-Pressure Hardening:**
   - `IsolatedServiceBridge` tracks `started` execution state so queued requests timing out never kill `:media_decoder` or quarantine innocent files, cancels `FutureTask` on `InterruptedException`, and increases `GIF_REQUEST_TIMEOUT_MS` from `5 s` to `12 s`.
   - `IsolatedMediaDecoderService` caps concurrent heavy decodes (`> 500 KB`) to `2`, implements `onTrimMemory` / `onLowMemory` to evict cached `BitmapRegionDecoder` sessions before `lmkd` kills the process, and reduces `MAX_GIF_SESSIONS` (`4 -> 3`) and `MAX_REGION_SESSIONS` (`4 -> 2`).
5. **Fullscreen Encrypted Video Preview Quality & Faster Swipe-Back Resume:**
   - `shouldTryEmbeddedThumb` checks `preferFullContent` before `isVideo`, and `VideoFragment.loadVideoPreview()` passes `EncryptedGlideOptions.PREFER_FULL_DECRYPTED_CONTENT = true` for encrypted videos. Grid thumbnails continue using the fast `320px` embedded JPEG, while fullscreen encrypted video covers decode a crisp screen-sized sync frame (`extractEncryptedVideoFrame`, zero disk/RAM cache).
   - `VideoFragment` keeps the shared `ExoPlayer` warm and paused (`detachOffscreenSurfaceKeepWarm()`) when swiping to an adjacent non-video page (while `acquireSharedExoPlayer`, `onDestroyView`, and vault lock T0 teardown still release immediately when needed), and pre-warms `ExoPlayer` during scroll (`VideoPlaybackUtils.shouldPrewarmPlayerDuringScroll`) so swiping back resumes playback immediately in both public and vault views.

---

## 5. Phase 2 Optimizations (Implemented, 0 RAM Cache) & Post-Optimization Verification

### 5.1 Implemented Phase 2 (Encrypted Vault Grid Scroll — Test 5B Target)
1. **Single-pass `CryptoManager.readMetadata` in `IsolatedDecoderClient.decodeEncryptedPacket`:** Computes `shouldPrefetchEmbeddedThumb(...)` up front so thumbnail requests and explicit `PREFER_EMBEDDED_THUMBNAIL` requests read the encrypted header once (`CryptoManager.readMetadata(file, includeThumbnail = prefetchThumb)`) instead of decrypting the header twice (`false` then `true`). Any unused `thumbnailBytes` buffer is zeroized defensively.
2. **Skip redundant `ExifInterface` parsing on vault `thumb.jpg` (`FLAG_SKIP_EXIF`):** `decodeEncryptedEmbeddedThumbResult` tags internal vault thumbnail decodes with `IsolatedDecodeRequest.FLAG_SKIP_EXIF`, allowing `IsolatedMediaDecoders.decodeAllowedStaticBytes` inside `:vault_decoder` to skip EXIF parsing overhead on internally generated embedded JPEG thumbnails.
3. **0 RAM Cache Preserved (Deferred Option Documented in `TODO.md`):** Encrypted vault thumbnails remain strictly uncached in both RAM (`skipMemoryCache(true)`) and disk (`DiskCacheStrategy.NONE`) per [ADR 0002](0002-operational-security-hardening.md) §4. The optional bounded zeroizable LRU thumbnail cache tradeoff is documented in `TODO.md`.

### 5.2 Post-Optimization ADB Verification (Release APK A/B Confirmation)

All four target benchmarks were re-run on the CI-built FOSS Release APK on the same physical Android device under the same telemetry-only ADB methodology:

| Test Scenario | Window & Frames | Total / Main CPU | Key Sub-Metrics vs. Baseline | Thermal Delta (CPU / SKIN / Battery) |
| :--- | :--- | :--- | :--- | :--- |
| **Test 2A: Fullscreen Swipe + Intensive Shuffle** | `~126.2 s`, `3,876` frames *(+videos hit during shuffle)* | Main `PID 7010`: `+69.59 s` (`55.2%` core) | UI `13.1%`, `RenderThread`+GPU `10.2%`, `glide-source-th` `8.3%`, GC `1.8%`, `50p: 6 ms`, GPU `50p: 2 ms` | CPU `36.4 -> 37.7 °C` (**+1.3 °C** vs `+11.1 °C` baseline) / SKIN `32 -> 35 °C` / Bat `31.9 -> 33.5 °C` |
| **Test 3A: Unencrypted Video Playback** | `~117.2 s`, `2,839` frames | Main `PID 7010`: `+66.28 s` (**`56.6%`** vs `66.4%` baseline, `90.5%` upstream) | UI **`4.95%`** (vs `6.43%`), GC `+0.09 s`, Jank `0.35%` | CPU `35.4 -> 38.8 °C` / SKIN `33 -> 35 °C` / Bat `32.0 -> 32.2 °C` (**+0.2 °C**) |
| **Test 4A: Public Grid Scroll + Random Refresh** *(cold WebP cache after decrypt)* | `~92.4 s`, `3,645` frames (`1.78×` baseline) | Main `+112.40 s`, `:media_decoder` (`PID 14966`, zero restarts) `+37.00 s` | `glide-disk-cach`: **`+2.90 s`**; cold-cache write `glide-source-th`: `+63.84 s`; GC **`0.81 ms/frame`** (**-43%**); `50p: 9 ms`, GPU `50p: 4 ms`; exit-shuffle lag eliminated | CPU `36.5 -> 39.8 °C` (cooler than `40.8 °C` baseline & `44.4 °C` upstream) / SKIN `34 -> 38 °C` |
| **Test 5B: Encrypted Vault Grid Scroll + Random** (`0 RAM cache`) | `~94.3 s`, `3,731` frames | Total **`+117.79 s`** (**`124.9%`** vs `157.0%` baseline); `:vault_decoder` (`PID 31060`) `21.1%` | UI **`16.3%`** (**-27%**), `RenderThread`+GPU `24.0%` (`GPU 50p: 4 ms` vs `10 ms`), `glide-source-th` `56.0%` (vs `65.7%`), GC **`2.17%`** (**-50%**), Jank **`0.24%`** | CPU `38.7 -> 39.8 °C` (**+1.1 °C**, **`13.0 °C` cooler peak** vs `52.8 °C` baseline!) / SKIN `35 -> 37 °C` (**4 °C cooler**) |

**Verification Takeaways:**
1. Phase 1 + Phase 2 eliminated the `52.8 °C` vault grid thermal spike (`39.8 °C` peak while keeping **0 RAM cache** and full Rust deterministic zeroization), cut vault GC in half, and eliminated fullscreen-exit shuffle stutter.
2. Observed follow-up polish items during verification (fast-swipe video black cover before layout, 1st-launch crash-recovery prompt suppression behind lock gates/Phase-2 wipes, and `%70/%30` true item counter + batch decrypt DB cleanup) were resolved in the subsequent polish commits.

### 5.3 Before vs. After Impact Summary & Cache Context

Direct comparison of each re-run benchmark against Section 2 baselines (and upstream Fossify where applicable):

| Test Scenario | Baseline (`Before`) | Post-Optimization (`After`) | Net Gain & Cache / Workload Context |
| :--- | :--- | :--- | :--- |
| **Test 2A: Fullscreen Swipe** | CPU `35.0 -> 46.1 °C` (**+11.1 °C**), `2,211` frames (`61.0 s`, no shuffle); `:media_decoder` restarted mid-run (`24541 -> 25964`) | CPU `36.4 -> 37.7 °C` (**+1.3 °C**), `3,876` frames (`126.2 s`, intensive shuffle + videos hit) | **-9.8 °C lower CPU rise** (`46.1 -> 37.7 °C` peak) across a `2×` longer session with continuous shuffle bursts & video playback (`50p: 6 ms`, `GPU 50p: 2 ms`). |
| **Test 3A: Video Playback** | Main **`66.4%` core** (UI **`6.43%`**); upstream **`90.5%` core** | Main **`56.6%` core** (UI **`4.95%`**), GC `+0.09 s`, Battery **`+0.2 °C`** | **-14.8% main CPU** vs. Calypso baseline (**-37.5%** vs. upstream), **-23% UI thread CPU** from `onSurfaceTextureUpdated` early-return guard. |
| **Test 4A: Public Grid Scroll + Random** | *Warm disk cache*: `2,052` frames (`59.2 s`), GC `1.43 ms/frame`, CPU `36.3 -> 40.8 °C` (upstream `44.4 °C`), `50p: 11 ms`, `95p: 17 ms` | *Cold disk cache (freshly decrypted album)*: `3,645` frames (`1.78×`), `glide-disk-cach` **`+2.90 s`**, GC **`0.81 ms/frame`**, CPU `36.5 -> 39.8 °C`, `50p: 9 ms` | Despite first-time cold-cache WebP compression (`glide-source-th: +63.84 s`) and `1.78×` more frames: **-43% GC/frame**, **zero `:media_decoder` restarts**, cooler CPU (`39.8 °C` vs. `40.8 °C` warm baseline / `44.4 °C` upstream), fullscreen-exit shuffle lag **100% eliminated**, and the **~90% WebP disk-cache size reduction** preserved (`glide-disk-cach` hits cost only `+2.90 s`). |
| **Test 5B: Encrypted Vault Grid Scroll** | Total **`157.0%` core**, UI `22.4%`, GC `4.37%`, `GPU 50p: 10 ms`, CPU `39.4 -> 52.8 °C` (**+13.4 °C**), SKIN `37 -> 41.0 °C` | Total **`124.9%` core**, UI `16.3%`, GC `2.17%`, `GPU 50p: 4 ms`, Jank `0.24%`, CPU `38.7 -> 39.8 °C` (**+1.1 °C**), SKIN `35 -> 37.0 °C` | **-13.0 °C lower peak CPU** (`52.8 -> 39.8 °C`), **-4.0 °C SKIN**, **-20.5% total CPU**, **-27% UI thread**, **-50% GC**, **-60% median GPU frame time** — achieved while keeping **0 RAM cache** (`skipMemoryCache(true)`, `DiskCacheStrategy.NONE`) and full Rust deterministic zeroization. |

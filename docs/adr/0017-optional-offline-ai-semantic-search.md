# ADR 0017: Optional Offline AI Semantic Search (EmbeddingGemma 2)

- **Status:** Proposed
- **Date:** 2026-12-13
- **Relates to:** [ADR 0002](0002-operational-security-hardening.md) (operational security & wipe), [ADR 0009](0009-isolated-media-decoding.md) (isolated media decoding), [ADR 0011](0011-thermal-and-cpu-performance-optimization.md) (thermal & CPU budgets), [ADR 0016](0016-security-settings-reauth-policy.md) (security settings re-auth policy)

## Summary

Introduce optional, 100% offline semantic search (text-to-image and image-similarity search) powered by Google's Apache 2.0 **EmbeddingGemma 2** model without adding `INTERNET` permission or bloating the main Calypso Gallery APK.

Inference and model weights live in an **optional companion plugin APK** (`com.calypso.gallery.ai`) accessed over signature-verified **AIDL** (zero main-APK size growth). The feature is **opt-in** under a new **Settings → AI** subsection, is **strictly forbidden inside the encrypted Vault**, stores vectors in a **locally encrypted, path-hashed index**, and integrates with `CryptoManagerWipe.kt` so that encrypting any plain file or album immediately **secure-wipes** its AI index entries.

---

## 1. Context & Constraints

Modern gallery apps (e.g., Google Photos) offer natural-language visual search (*"beach"*, *"receipt"*, *"cat"*). Bringing a comparable capability to Calypso Gallery faces four hard constraints:

1. **Zero network permission:** `INTERNET` and `ACCESS_NETWORK_STATE` must remain permanently absent from `com.calypso.gallery`. The app cannot download model weights at runtime.
2. **APK size budget:** EmbeddingGemma 2 is modular (~740M parameters total: ~270M Text/Code, ~170M Vision, ~300M Audio). Even using only **Text + Vision** (~440M parameters), the LiteRT quantized package is **~388 MB** (~485 MB for full multimodal LiteRT-LM). Bundling this into the main APK would increase app size ~20× for all users, including those who never want AI search.
3. **Encrypted Vault (`FGVLTENC`) threat model:**
   - EmbeddingGemma 2 has **no built-in PII or sensitive-content refusal filter**; it emits a vector for every input (IDs, medical documents, private photos). While model weights are read-only and retain nothing after inference, any persisted vector can leak content semantics via open-weight query probing or embedding inversion, and plaintext paths leak filenames/folders.
   - Therefore, Vault media must **never** be indexed, and encrypting an existing plain file/album must destroy its AI index trace reliably—even across crashes.
4. **Device thermal & responsiveness budget ([ADR 0011](0011-thermal-and-cpu-performance-optimization.md)):** Real user galleries often contain 5,000–30,000+ items. A UI-blocking initial-indexing modal would lock out large libraries for 20–60+ minutes and trigger thermal throttling or OS kills.

---

## 2. Architectural Decisions

### 2.1 Distribution: Optional Companion Plugin APK + Signature-Verified AIDL

- **Chosen approach:** Ship a separate, optional plugin APK (`com.calypso.gallery.ai`) containing the LiteRT/LiteRT-LM runtime and the EmbeddingGemma 2 **Text + Vision** quantized package (~388 MB).
  - Both APKs are signed with the same release signing key; the bound AIDL service enforces signature-level permission and caller package/certificate verification.
  - Main Calypso Gallery APK growth is **~0 MB** (only AIDL stubs, local vector store, indexer coordinator, and UI).
  - Main app retains **zero `INTERNET` permission** and remains 100% F-Droid / GitHub Releases / Obtainium compatible.
  - Installation UX requires only a single optional plugin install; once installed, Calypso detects it automatically with no manual zip/file-picker steps.
- **Rejected alternatives:**
  - *Bundling weights in main APK:* Unacceptable APK bloat (~400+ MB).
  - *Google Play Asset Delivery / Dynamic Features:* Proprietary, incompatible with `foss` flavor and F-Droid.
  - *SAF external model import in main APK:* Viable fallback (avoids a second APK), but still adds LiteRT native `.so` runtime (~5–15 MB for `arm64-v8a`, 3–4× in universal APKs) and creates multi-step manual download/file-picker friction for users.

### 2.2 Model Scope & Vector Representation

- **Initial modality scope (v1):** **Text + Vision** only (~440M params, ~388 MB quantized on LiteRT). **Audio** (~300M params) is deferred to a future phase to keep storage and RAM overhead bounded.
- **Matryoshka Representation Learning (MRL):** Truncate EmbeddingGemma 2's 768-dim output vectors to **256 dimensions** (~95% multimodal retrieval quality retained; **128 dimensions** shows noticeable multimodal quality degradation and is rejected).
  - **Mandatory L2 re-normalization:** Always L2-normalize vectors **after** MRL truncation (before persistence and dot-product scoring); omitting this step silently breaks cosine/dot-product ranking.
  - Storage footprint: `float32` baseline is ~1 KB/photo (~10 MB for 10,000 photos; **~50 MB for 50,000 photos**), or ~2.5 MB (`int8`) / ~5 MB (`float16`) per 10,000 photos. Because `float32` stays well within mobile storage budgets at 50k scale, **no ANN index or external vector DB is required**—brute-force cosine/dot-product search is fast enough on mobile CPU (< 50 ms).
- **Numerical stability (critical on Android):**
  - EmbeddingGemma 2's activation range exceeds `float16` dynamic range; `float16` paths can emit **`NaN` or silently corrupted embeddings without raising errors**. Because mobile GPU/NPU delegates commonly default to `fp16`, delegate output must **never** be trusted solely because it is finite.
  - Follow EmbeddingGemma 2 guidance: prefer **`bfloat16` or `float32`** (CPU executes in `float32`) and avoid unquantized `fp16` activation paths.
  - If `int8` quantization is used for model weights or vector storage, retrieval quality **must be measured against our own validation set** before shipping (no blind quantization).

### 2.3 Vault Isolation & Secure Index Wipe

1. **Three-layer Vault exclusion:**
   - **Indexer filter:** Any path where `CryptoManager.isEncryptedFile(path)` or `CryptoManager.isEncryptedFolderPath(context, dir)` is `true` is unconditionally skipped.
   - **Search isolation:** Semantic search is disabled whenever browsing or searching inside the encrypted Vault.
   - **Pre-encryption cancellation:** Starting encryption in `ActivityVaultEncrypt.kt` cancels any queued or in-flight AI indexing work for the target file(s)/folder(s) before proceeding.
2. **Defense-in-depth for persisted index data:**
   - **No plaintext paths:** Store a salted SHA-256 hash of the canonical path (plus `MediaStore._ID` / content fingerprint) instead of raw file paths/names, preventing filename/folder leakage if a record ever survives an interrupted wipe.
   - **Encrypted local vector store:** Encrypt stored vector blobs at rest using a local AES-256-GCM key in Android Keystore. Disabling AI or invoking *"Wipe AI Index"* deletes the Keystore key (instant **crypto-shredding**) and wipes the index directory via `secureWipeDirectoryContents()`.
   - **SQLite secure delete:** Open the AI index DB with `PRAGMA secure_delete = ON` so row deletions overwrite freed bytes with zeroes, followed by `PRAGMA wal_checkpoint(TRUNCATE)` on per-file/album purge (and `VACUUM` after bulk album encryption).
3. **Crash-safe wipe hooks (`CryptoManagerWipe.kt`):**
   - Hook `purgeTracesForFile()` and `purgeFolderTraces()` to purge matching AI index entries whenever plain media is encrypted into the Vault.
   - Record pending AI index purges in `PendingWipeJournal` (`appendPendingWipe` / `processPendingWipeJournalSync`) so power loss or app crash mid-encryption is automatically reconciled on next startup.
4. **User folder controls:** Allow excluding sensitive unencrypted folders (e.g., *Screenshots*, *Documents*, *WhatsApp*) in **Settings → AI**.

### 2.4 Non-Blocking, Resumable, Thermally Throttled Indexing UX

- **Never block the UI with a modal progress dialog** for initial indexing. Initial batch indexing is the primary battery/thermal cost; by contrast, the query path is cheap (encoding a single short text string plus a brute-force vector scan).
- Run indexing in a pausable, resumable, **incremental** `WorkManager` / `ForegroundService` pipeline that **defaults to charging + device-idle constraints** (with an optional user-initiated *"Index now"* override) and displays live progress (`indexed / total`, **Pause / Resume / Cancel**) in both **Settings → AI** and the notification shade.
- **Responsiveness & thermal guardrails:**
  - Execute on `Process.THREAD_PRIORITY_BACKGROUND`, processing **1 image at a time** (reusing downscaled thumbnails—never decoding full-res originals in the main process).
  - Automatically pause or throttle during active gallery scrolling/viewing; resume at full speed when backgrounded or charging.
  - Monitor `PowerManager.currentThermalStatus` and back off at `THERMAL_STATUS_MODERATE` or higher (aligned with [ADR 0011](0011-thermal-and-cpu-performance-optimization.md)).
  - Persist checkpoints every ~25–50 items so interrupted runs never restart from zero; already-indexed photos become searchable immediately (progressive readiness banner).

### 2.5 Hardware Eligibility, Capability Gating & Device Testing Criteria

EmbeddingGemma 2 (~388 MB LiteRT quantized Text + Vision; ~400–600 MB active working set during inference) cannot run smoothly on every Android device. Rather than relying on hardcoded SoC blocklists, eligibility is enforced via **static hardware minimums + a 1-time on-device micro-benchmark**:

1. **Static Hard Minimums (checked before download/enable):**
   - **ABI:** `arm64-v8a` only (32-bit `armeabi-v7a` / `x86` are hard-blocked due to virtual-address-space limits and missing modern SIMD).
   - **Total RAM (`ActivityManager.MemoryInfo.totalMem`):**
     - `< 4 GB`: **Unsupported (hard block)** — high risk of Android LMK termination.
     - `4–6 GB`: **Supported with warning** — defaults to charging-only + screen-off indexing and aggressive idle model unload.
     - `≥ 6 GB`: **Recommended**.
   - **Free Storage (`StatFs`):** Minimum **1.0 GB free** before enabling (model + vector index + headroom).
   - **OS Version:** Android 10+ (API 29+) for reliable `PowerManager.currentThermalStatus` and LiteRT delegate support.
2. **On-Device Micro-Benchmark Gate (1-time ~3 s self-test on enable):**
   - Runs 1 synthetic 224×224 image encode + 1 short text encode, validating finite (non-`NaN`) outputs, **cosine-similarity parity between GPU/NPU delegate and CPU `float32` reference** (catching silent `fp16` corruption), delegate stability (with automatic CPU `float32` fallback), peak RSS, and latency:
     - **Tier A (`< 250 ms/image`):** Fast — normal throttled background indexing allowed.
     - **Tier B (`250–1,000 ms/image`):** Moderate — allowed, locked by default to charging + screen-off.
     - **Tier C (`> 1,000 ms/image`, OOM, or `NaN`):** Too slow / unstable — disabled with a clear device-capability notice.
3. **Pass/Fail Verification Criteria & Testing Without a Device Lab:**
   - **Target SLOs:** Text query + 10k-vector scan `< 300 ms`; peak plugin RSS `< 700 MB` (reclaiming to `< 30 MB` after 60 s idle unload); thermal status never reaches `SEVERE` (auto-backoff at `MODERATE`); foreground gallery scroll jank `< 5%` (`dumpsys gfxinfo`).
   - **4-layer test strategy:**
     1. *Own device + synthetic 2,000–5,000 JPEG stress folder:* Measure real latency, peak RSS (`dumpsys meminfo`), and 15-minute sustained thermal curve using [ADR 0011](0011-thermal-and-cpu-performance-optimization.md)'s telemetry-only ADB protocol.
     2. *Android Emulator profiles:* 3 GB RAM AVD (verify hard block), 4 GB RAM / 2-core AVD (verify Tier B/C gating & LMK survival).
     3. *JVM fault-injection tests:* Mock `MemoryInfo`, `StatFs`, `SUPPORTED_ABIS`, `ThermalStatus`, OOM, and `NaN` benchmark outputs.
     4. *Offline community beta reports:* A *"Copy Benchmark Summary"* button in **Settings → AI** (outputs only Android API, RAM GB, ABI, delegate, `ms/image`, `ms/query`, peak MB — zero user data, zero internet) for beta testers to share on GitHub.

### 2.6 Settings UI & Re-Authentication Policy ([ADR 0016](0016-security-settings-reauth-policy.md))

- Add a dedicated `SettingsActivityAi.kt` extension for **Settings → AI** (default: **OFF**).
- Align with [ADR 0016](0016-security-settings-reauth-policy.md):
  - **Enabling AI (`OFF → ON`):** Shows a clear notice (unencrypted gallery only, never Vault, plugin requirement & local storage usage).
  - **Disabling AI (`ON → OFF`) / Wiping AI Index:** Pure hardening transition with no lockout risk → applies immediately without a password prompt, stops background indexing, and securely wipes the local index + Keystore key.

---

## 3. Implementation Phases & Effort Estimate

Estimated total effort: **~15–22 focused engineering days** (~4–6 weeks solo part-time), split into **5 phases** (plus 1 optional future phase):

| Phase | Scope & Key Deliverables | Main Modules / Files | Estimated Effort |
| :--- | :--- | :--- | :--- |
| **Phase 1: Encrypted Vector Store & Vault Wipe Hooks** | Encrypted local SQLite/blob store (`helpers/ai/`), 256-dim MRL dot-product scorer, Keystore key lifecycle (crypto-shredding), hashed path keys, `PRAGMA secure_delete = ON`, `CryptoManagerWipe.kt` + `PendingWipeJournal` + `ActivityVaultEncrypt.kt` hooks, JVM unit & source-text policy tests. | `helpers/ai/*`, `CryptoManagerWipe.kt`, `ActivityVaultEncrypt.kt`, `app/src/test/...` | **3–4 days** |
| **Phase 2: AIDL Contract & Companion Plugin APK** | `IEmbeddingService.aidl` contract, signature-verified binding & watchdog/recovery in main app, standalone `com.calypso.gallery.ai` Gradle module/app wrapping LiteRT + EmbeddingGemma 2 (Text + Vision, 256-dim MRL + L2 re-normalization, `bf16`/`fp32` paths, GPU/NPU-vs-CPU `fp32` parity check with CPU fallback, OOM & `NaN` guards). | `app/src/main/aidl/...`, `helpers/ai/AiPluginBridge.kt`, companion plugin module | **4–6 days** |
| **Phase 3: Resumable Background Indexer & Thermal Throttling** | Pausable/resumable `ForegroundService`/`WorkManager` indexer, strict Vault exclusion filter, UI-interaction throttling, `PowerManager.currentThermalStatus` backpressure, notification progress, synthetic 5,000-photo stress harness for testing on small-gallery devices. | `helpers/ai/AiIndexCoordinator.kt`, `services/AiIndexService.kt`, test harness | **3–4 days** |
| **Phase 4: Settings UI ("AI") & Search Integration** | `SettingsActivityAi.kt` (opt-in toggle, plugin status/install guidance, folder exclusions, live progress & pause/cancel, secure wipe button), `SearchActivity.kt` semantic search mode (disabled in Vault, progressive readiness banner), English + blind-test localization updates. | `SettingsActivityAi.kt`, `SearchActivity.kt`, `res/values*/strings.xml`, `translation-blind-tests/` | **3–4 days** |
| **Phase 5: Security Audit, Thermal Benchmarking & Release** | Release-vs-Release ADB CPU/RAM/thermal verification ([ADR 0011](0011-thermal-and-cpu-performance-optimization.md) telemetry-only contract), retrieval-quality benchmark for any `int8` quantization on our validation set, forensic check of index wipe after file/album encryption and AI disable, Detekt/Lint/unit tests, F-Droid & GitHub Release build pipeline for the companion APK. | `.github/workflows/*`, ADB telemetry scripts, `app/src/test/...` | **2–4 days** |
| **Phase 6 *(Optional / Future)*: Audio & Video Moments** | Optional Audio encoder support (~300M params) and keyframe sampling for video-moment search once Text + Vision is stable in production. | Companion plugin + `AiIndexCoordinator` | *Deferred* |

---

## 4. Consequences & Open Questions

### Consequences
- **Zero impact on non-AI users:** Main APK size, RAM usage, background CPU, and offline permissions remain unchanged when the plugin is not installed.
- **Strong Vault boundary:** Even under crash conditions or forensic disk inspection, Vault files are never indexed and newly encrypted plain files have their semantic index entries cryptographically and physically purged.
- **Maintenance trade-off:** Shipping a companion APK introduces a second release artifact (signed with the same key) and versioned AIDL compatibility checks between `com.calypso.gallery` and `com.calypso.gallery.ai`.

### Open Questions (Pending Decision for v1.4)

1. **Companion APK repository layout**
   - *Options:* (A) Optional Gradle module inside this monorepo (excluded from default `:app` build tasks) vs. (B) Dedicated sibling repository.
   - *Decision:* `TBD`
2. **Video keyframe indexing in v1**
   - *Options:* (A) Still photos only in v1 (simplest, fastest) vs. (B) Also sample 1 representative thumbnail frame per video using the existing Vision encoder.
   - *Decision:* `TBD`
3. **Optional in-RAM sensitive-content pre-filter**
   - *Options:* (A) Rely solely on Vault exclusion + user folder exclusions in v1 vs. (B) Add an opt-in RAM-only threshold filter that skips persisting vectors closely matching sensitive document concepts.
   - *Decision:* `TBD`
4. **Tier C / borderline hardware override**
   - *Options:* (A) Hard-disable AI on `< 4 GB RAM` and Tier C (`> 1,000 ms/image`) devices vs. (B) Hard-block only `< 4 GB RAM` / 32-bit ABI, and allow an explicit *"Enable anyway (may be slow)"* override for Tier C devices.
   - *Decision:* `TBD`
5. **Minimum Android API for the AI feature**
   - *Options:* (A) Android 10+ (API 29+, full `currentThermalStatus` support) vs. (B) Match main app `minSdk` with fallback battery-temperature polling on older APIs.
   - *Decision:* `TBD`

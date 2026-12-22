# Changelog

User-facing release notes for Calypso Gallery. The original Fossify Gallery release history is kept in [CHANGELOG.md](CHANGELOG.md).

## [Unreleased]

## [1.4.1] - 2026-12-22
### Fixed

- **Hardened recycle-bin restore and atomic copy/move staging (PR #66)** — recycle-bin restores keep their journal rows when paused early for SAF/SDK 30 permission dialogs, flush and `fsync` staged output before commit, and strictly use `AtomicStaging.commit` without delete-before-rename or direct-copy fallbacks; `CopyMoveRunner` flushes/`fsync`s staged copies and verifies the staged fingerprint before committing over existing files on `CONFLICT_OVERWRITE`; `DeleteOperationEngine.copyToRecycleBinAtomically` replaces targets via `Files.move` (`ATOMIC_MOVE`, `REPLACE_EXISTING` fallback) without pre-deleting targets and `fsync`s temp writes; and `OperationResumeExecutor` no longer treats a `null` directory listing (such as an unmounted SD card) as empty before deleting a moved source directory.
- **Hardened in-place image writes, vault header durability, and duplicate cleanup (PR #67)** — routed photo editor saves, rotations, resizes, and direct file copies through `SafeImageWriteHelper` (staging, `fsync`, EXIF application, and atomic replacement) so interruptions or full disks cannot truncate existing images; `CryptoManagerHeader` now `fsync`s, length-checks, atomically replaces, and directory-syncs vault header writes and recovers a valid `.vault.tmp` when the main header is missing or damaged; `InPlaceMetadataSanitizer` writes sidecar metadata before overwriting, runs under `ForegroundOperationRegistry` with cancellation/heartbeat checks, `fsync`s staged bytes, and restores from backup if a target is left missing or truncated; `deleteSkippedCryptoSourcesBlocking` re-verifies duplicate targets before permanently deleting skipped sources; `ActivityTransferActions` verifies staged plain-copy length and full fingerprint before commit without wiping already-committed targets; folder/origin/restore metadata, CLI bridge headers/markers, and export-sync copies use atomic `fsync`ed writes; resize and metadata-removal flows honor `ForegroundOperationRegistry`; and `CryptoManagerFileDecrypt` validates decrypted staging and output lengths.
- **Data and metadata preservation across unmounted external storage (PR #68)** — reworked `isStorageVolumeMountedAndReadable` with explicit mount-prefix detection while rejecting system containers (`/`, `/storage`, `/mnt`, `/Volumes`); preserved unmounted external-volume favorites across restore and backup in `ReferenceBackupManager`; added `isSourceConfirmedAbsent` so pending deletions and wipe-journal entries stay queued for unmounted volumes instead of being marked complete; hardened `OperationDeleteResume` with atomic copy, size checks, and destination rollback when source deletion fails; and upgraded `CopyMoveRunner` and `OperationResumeExecutor` to compute and verify full streaming SHA-256 fingerprints with `fsync` before atomic commit.
- **Desktop CLI MTP bridge safety and streamed staging (PR #69)** — `tools/calypso-cli` now writes encrypted folder `.meta` files and `pending_sync` manifests atomically with `fsync`, streams Tink `AES256_GCM_HKDF` ciphertext directly to a sibling `.stage_*.tmp` file (`O(1)` RAM, `fsync`ed, atomically renamed), defers source wiping when targeting a temporary MTP bridge workspace (`CALYPSO_BRIDGE_ROOT`), requires verifying all `.bin` outputs before wiping (and `fsync`s zero-overwrite wipes before unlink), preserves unsynced local bridge files in `run.bat` and `run.sh` (with `bwrap` bind support), and verifies every MTP-pushed file exists on the device in `sync_phone.ps1`.

### Added

- **AI usage policy** — added `AI_POLICY.md` documenting how AI-assisted contributions are expected to be disclosed and reviewed, linked from `CONTRIBUTING.md` and `README.md`.

## [1.4.0] - 2026-12-21
### IMPORTANT SECURITY HARDENING

- **In-place zeroization of native Rust vault session keys (`.bss`)** — fixed a root-verified memory retention bug in `rust/calypso-argon2` (`session.rs`) where `Option::take()` moved `VaultSession` out before `ZeroizeOnDrop` ran, leaving `VMK`, `KEK`, and `active_key_id` intact inside static `.bss` memory after locking. Both `lock_session()` and `install_session_keys()` now zeroize the active session in place via `guard.as_mut()` before setting `*guard = None`, and `install_session_keys()` takes key references (`&[u8; KEY_LEN]`) instead of copying key arrays by value (re-verified via `/proc/$PID/mem` on `Pixel_8` API 35 `fossRelease` with `VMK=0` and `KEK=0` after `HOME`, `SLEEP`, `Recents`, and explicit vault exit; ADR 0019 Check 4).
- **Android 15+ and Android 17+ live Recents privacy curtain and debounced vault locking** — added `onTopResumedActivityChanged` handling (via `AppPrivacyCurtain.kt` and `AppRecentsLockController.kt`) to cover vault surfaces immediately with an opaque privacy curtain when entering live Recents where `onStop()` is deferred (with a `350 ms` grace window for explicit internal-package Activity launches) and lock/wipe `VMK`/`KEK` after `2000 ms`, matching Android 13 behavior. Added an API 37+ (Android 17) `onWindowFocusChanged(false)` visual-only privacy curtain fallback so live Recents hides vault content without falsely locking on in-app `AlertDialog` windows.
- **Immediate vault UI pixel, metadata, and search-query scrubbing on background, screen-off, or activity destroy** — leaving the app or turning off the screen while inside the Encrypted Vault now immediately zeroizes and drops live decoded bitmaps (`PhotoFragment` images, deep-zoom tiles, and GIF sessions; `VideoFragment` preview covers; and attached `RecyclerView` grid thumbnails), detaches vault adapters (before clearing `FragmentStatePagerAdapter` state so `HOME`, `Recents`, `Screen Off`, and explicit vault exit never crash or retain `mMediaFiles`), scrubs residual heap retainers (`GridSpacingItemDecoration.items`, `MediaAdapter`/`DirectoryAdapter` backing lists, `MyPagerAdapter` fragments/saved state, `GetMediaAsynctask` cached snapshots, `GridLayoutManager.spanSizeLookup`, and support-fragment `MEDIUM` bundles), purges decrypted album/file lists (`MainActivity`, static `MediaActivity.mMedia`, `ViewPagerActivity`, `SearchActivity`) and toolbar titles (`PhotoVideoActivity`, `VideoPlayerActivity`), and encrypts any active vault search query into an `FVSTR:` blob right before the native Rust `VMK`/`KEK` session is wiped — instead of waiting for the 30-minute full session expiry; finished vault activities also scrub their `mMediaFiles`/adapter/title references in `onDestroy()` so closed screens never retain plaintext names until GC. Within the 30-minute re-authentication window, re-unlocking seamlessly reloads the exact album, item, scroll offset, video timestamp, decrypted search filter, and random sort order; `RandomOrderManager` expiry is now unified at 30 minutes on a monotonic clock and purges vault orders on full expiry or explicit exit (ADR 0019, verified on-device via `.hprof`, `dumpsys`, `run-as`, and `logcat`).
- **Encrypted per-album vault sorting preferences (`FVSTR:`)** — `VaultSortingPrefs` moves custom sorting preferences and disabled flags for encrypted vault folders and hidden virtual albums out of plaintext `SharedPreferences` into a single `FVSTR:` AEAD blob (with one-time migration and removal of legacy plaintext keys), loaded lazily while unlocked and wiped from RAM on every vault lock.
- **Vault password input memory hardening** — `VaultPasswordStrength` evaluates strength directly on `CharArray` with `finally` zeroization (removing `String(secret)`), `VaultAuthInputHelper` zeroes the `Editable` backing `char[] mText` array directly before `clear()` and forgets `Editor.mUndoManager` undo/redo entries, and `VaultSecurityDialog` clears inputs and step-1 secrets on dismiss (verified on-device with zero UTF-8/UTF-16 `.hprof` hits for changed canary passwords; the residual Android framework `Editor$EditOperation.mNewText` boundary during typing is documented in `TODO.md`).
- **Release artifact debug-surface hardening** — gated debug-only operation fault-injection hooks and media read-pattern probe strings out of release DEX builds and added `ReleaseArtifactHardeningTest` in CI to verify release artifacts stay free of debug-only instrumentation.
- **Recents and overlay hardening stays active even when vault screenshots are allowed** — decoupled `FLAG_SECURE` from Recents task-snapshot suppression (`setRecentsScreenshotEnabled(false)`), overlay hiding, autofill exclusion, content-capture exclusion, and accessibility sensitivity so those protections stay enabled whenever the vault is unlocked or on a vault surface even if **Block screenshots in encrypted vault** is turned off on Android 13+; on Android 12 and below (where independent Recents suppression is unavailable), the vault screenshot toggle is hidden and `FLAG_SECURE` stays mandatory in the vault (ADR 0015 amendment).

### Added

- **Cancelable share-sanitization progress dialog and 10-minute reuse cache** — slower metadata-stripped shares now show a cancelable progress dialog after 250 ms (deleting any incomplete temporary output on cancel), and re-sharing the same unmodified file in the same mode within 10 minutes reuses the existing verified cleaned copy so large videos are not remuxed twice before automatic 30-minute cleanup.
- **Metadata removal FAQ entry** — added a dedicated FAQ entry in About explaining **Clear metadata before sharing** vs **Properties › Remove metadata**, supported container formats (`JPG`/`JPEG`, `PNG`, `WebP`, `MP4`, `MOV`), **Location only** vs **Comprehensive metadata** behavior, and temporary copy cleanup.

### Changed

- **Updated translations** — added the share-sanitization progress strings and metadata removal FAQ entry, and clarified MP4/MOV remux behavior in the share metadata info dialog across all 11 audited locales (`en`, `tr`, `az`, `de`, `es`, `b+es+419`, `es-rUS`, `ja`, `nb-rNO`, `nn`, `zh-rTW`) and `translation-blind-tests` reports.
- **Deferred viewer prefetching during video playback and shuffles** — deferred prefetch bursts right after album shuffles and skipped background video-preview preloads while a video is actively playing so playback stays smooth.
- **Build toolchain and dependency updates** — upgraded Gradle Wrapper to 9.9.4, updated Rust `getrandom` to 0.4.4 in `calypso-argon2`, and updated `ruby/setup-ruby` to 1.349.0 in release workflows.

### Fixed

- **Frozen video frame recovery after repeated shuffles and surface stalls** — tracked real `TextureView` frame updates in `VideoFragmentFrameMonitor` so frozen video surfaces automatically escalate to a clean player replacement at the preserved playback position.

## [1.3.2] - 2026-12-16
### Added

- **Resumable interrupted file operations** — copy/move batches, plain deletes, and recycle-bin restores are now journaled before execution (restores with atomic staging and per-kind resume labels such as **Deletion** and **Restore**), so a process death mid-operation leaves an exact resume prompt for the remaining files instead of losing track of the batch; the live progress dialog also re-attaches across activity recreation while the process stays alive, plain copy/move/delete resumes need no vault password or fresh conflict scan, and encrypted items still unlock first.
- **Vault password paste and incognito IME while unlocked** — the vault password field now accepts pasting, and the keyboard runs in incognito mode while the vault is unlocked so typed credentials are not learned or suggested.
- **Detailed busy-operation warning** — starting an operation while another is already running now shows a specific warning naming the running operation (instead of a generic failure) across copy, move, delete, restore, encrypt, and decrypt entries — including vault restore and recycle-bin emptying — with remaining operation entry points guarded by the same foreground-operation lock, and the unlocked wipe fallback removed when a vault operation is busy.

### Changed

- **Updated translations** — added the delete/restore resume labels, the operation-in-progress warning, and the device-owner screen-lock label across the 11 audited locales and `translation-blind-tests` reports, reworded the device-owner subtitle to refer to the device screen lock, and corrected Turkish punctuation in the resume prompt and busy warning.
- **Device-owner verification offers weak biometrics first** — device-owner checks now show a biometric-only weak-biometric prompt when a biometric can authenticate and fall back to the system device-credential prompt (with the short system credential button label) on unavailable, lockout, timeout, or the screen-lock button, while vault biometric unlock and enrollment remain strong-biometric-only; the Settings vault keyfile row also moved above the password-change row.
- **Data-loss disclaimer and supported-line upkeep in release tooling** — the README and generated GitHub release notes now carry an as-is/no-warranty data-loss disclaimer advising independent backups of media, vault data, and keyfiles, and release preparation automatically keeps the `SECURITY.md` supported line on the current release line.

### Fixed

- **Interrupted-operation recovery prompt correctness** — the resume prompt is now selected from the journal and shown before heavy startup reconciliation on any activity resume, resumed transfers no longer re-ask already-answered conflicts, declining the prompt clears the operation's verified journal rows outright so it never reappears as a fresh prompt, free-space confirmation aborts promptly when its host activity dies, theme changes defer activity recreation while an operation runs, and vault exit during a foreground operation defers the key wipe until the operation ends while resetting the UI session immediately so the home screen is never left blank behind the privacy curtain or relaunches the lock screen.
- **Live progress visibility and shortcut navigation** — running-operation dialogs re-attach on the `onResume` that matters (including over paused hosts and externally opened media screens, still never over the vault lock screen), pinned-shortcut roots return to the app home screen on Back instead of the launcher while shortcut relaunches land directly on the tapped album, external open-with intents skip the vault lock gate so targeted media opens directly, and the crypto dual progress tracker uses a per-item fraction model so progress no longer snaps at the end.
- **Storage and empty-folder data-safety hardening** — empty-folder cleanup and encrypted-album/parent cleanup are now gated on the delete-empty-folders setting, atomic conflict overwrite and cross-volume staging were hardened along with external vault sync integrity, editor saves through content URIs require truncating write mode, and interrupted encrypted-rename rewrite temps are collected as orphans and never listed as phantom copies.
- **Unique encrypted album and file names and conflict reporting** — an encrypted album folder now never holds two files with the same original name and sibling albums never share a display name (both case-insensitive, mirroring plain filesystem rules), pre-existing duplicates are repaired at unlock, sync/merge album naming and the default album name are preserved, encrypted rename/create collisions show the already-exists message formatted with the colliding name, same-folder and silent identical skips are reported in every mode, conflict scans that lose the operation lock retry instead of failing, virtual-album conflicts are keyed by display name for both existing and incoming items, hidden virtual albums are restored after unlock instead of being suppressed by the sync throttle, and a wedged operation registry whose owner died is reclaimed instead of rejecting every later operation as busy.
- **Recycle-bin and virtual-album restoration** — whole-album encrypted recycles now restore into their recreated original album (by recorded display name) instead of falling back to the first existing vault album, and large and custom-location encrypted virtual albums are restored from the vault after an app-data clear.
- **Frozen video and GIF frame recovery** — the surface-attach stall watchdog re-arms whenever a prepared, playing player is attached to a new surface and escalates to a full player re-init at the preserved position once seek-based recovery is exhausted, the GIF prefetcher wakes when parked with nothing in flight, and viewer placeholders no longer reuse Glide drawables.
- **Custom-font layout fixes** — video duration labels stay aligned inside thumbnail badges with oversized custom fonts, the vault exit prompt keeps regular weight and bounded height, and rename fields (encrypted album/file, virtual album, plain multi-file, and the plain single rename dialog) keep bounded height with the themed cursor instead of inflating or falling back to the green caret.
- **Vault biometric prompt Cancel behaviour** — the biometric prompt's negative button is present as **Cancel**, cancels the prompt reliably, and returns focus to the credential fields.

## [1.3.1] - 2026-12-14
### Changed

- **Vault background & timeout FAQ and translations** — added an FAQ entry explaining immediate RAM key & viewing-cache wiping on background/screen-off, 30-minute lock-gate resume, and >30-minute redirect to the normal gallery, clarified the keyfile remember-location deniability note, used the full app name in the share-metadata info message, and synced all 11 audited locales and `translation-blind-tests` reports; also recorded ADRs 0017 and 0018.

### Fixed

- **No vault frame flash after 30-minute expiry or process death** — kept the privacy curtain opaque and redirected expired or process-restored vault surfaces (`MainActivity`, `MediaActivity`, `ViewPagerActivity`, `SearchActivity`, `VideoPlayerActivity`, `PhotoVideoActivity`, `VaultLockActivity`, `EditActivity`) straight to the normal gallery home screen before `onResume` draws, while purging cached vault grids, headers, and video surfaces on expiry.
- **Hardened StrongBox biometrics and keyfile replacement** — enforced strict StrongBox hardware backing without silent TEE fallback for post-reboot vault keys, rejected selecting the same or byte-identical keyfile during replacement, ran keyfile header re-wraps under a non-cancelable progress dialog, and restricted the hide-keyfile-field toggle to Settings → Keyfile.
- **Custom-font layout spacing and disabled conflict info icon** — normalized line spacing, checkbox alignment, keyfile modal button centering, and `FilePickerDialog` breadcrumb/row metrics under oversized system fonts, and kept the conflict date-tie-break info icon clickable when disabled.

## [1.3.0] - 2026-12-13
### Added

- **Vault keyfile protection (`.keyx` and arbitrary files)** — added optional keyfile authentication for the encrypted vault (ADR 0012):
  - Generate a random 256-bit KeePassXC-compatible `.keyx` keyfile (with hardened XML parsing and read-back verification) or pick any existing file via SAF (from internal storage, microSD, or USB OTG) during vault setup, credential changes, or under **Settings › Vault management › Keyfile**.
  - Composite Argon2id key derivation (`CalypsoGallery:CompositeKdf:v1`) runs inside the native Rust `calypso-argon2` session while preserving `FGVLTENC` v1 header compatibility.
  - Keyfiles can be paired with a password/PIN or used alone with an empty secret (with a dedicated confirmation warning; removing a keyfile requires a secret of at least 4 characters), warn on small low-entropy files, support an optional device-local **Remember location** toggle (off by default, cleared on replace or removal), allow hiding the keyfile field on the unlock screen when no keyfile is used, and add a **How can a keyfile make my vault more secure?** FAQ entry.
- **Post-reboot biometric credential gate** — added a **Require credentials after reboot** setting under **Settings › Encrypted vault** (enabled by default), backed by an Android Keystore/StrongBox boot-bound key (`VaultBootGate` + `VaultBootReceiver`) so biometric unlock requires one manual credential unlock after each device restart.
- **Desktop CLI keyfile support** — added `-f` / `--keyfile` (and interactive keyfile prompting) to `tools/calypso-cli` with `.keyx` XML parsing and arbitrary-file SHA-256 normalization, composite KDF parity with Rust `calypso-argon2`, keyfile-only (empty secret) vaults, strict non-persistence of the keyfile path, and cloud-sync path warnings.
- **Info card in the Clear metadata before sharing dialog** — added an info icon to the **Clear metadata before sharing** dialog explaining the temporary cleaned-copy mechanism, supported formats (`JPG`/`JPEG`, `PNG`, `WebP`, `MP4`, `MOV` in both **Location only** and **Comprehensive metadata** modes), pass-through formats, and automatic cleanup.
- **Per-batch empty source folder toggle when encrypting** — added a **Delete source folder if it becomes empty** checkbox (pre-populated from **Delete empty folders after deleting their content**) to the album encryption confirmation dialog, and updated the encryption and decryption info cards to reflect subfolder and non-media preservation.
- **Global screen-capture protection** — added a **Block screenshots throughout the app** toggle under **Settings › Security** (ADR 0015), backed by a centralized `ScreenCapturePolicy` across activities and dialogs; enabling it hides the vault-only screenshot toggle while preserving its saved value, displays the *"Also covers the encrypted vault"* note whenever a vault exists, and keeps credential-entry surfaces protected regardless of preference.
- **Non-destructive vault disconnect** — added **Disconnect encrypted vault** under **Settings › Vault management** (gated by device-owner verification and a confirmation dialog, positioned above **Archive encrypted vault** and **Delete encrypted vault**) to clear in-memory keys, biometric bindings, and active vault configuration without deleting or decrypting files on disk — including when an external vault drive is unplugged — until reconnected via **Create or choose encrypted vault**.

### Changed

- **AVIF decoding moved to CrabbyAvif + dav1d** — AVIF files now decode through the same combination Chromium ships (Rust `crabby-avif` container layer with the C `dav1d` 1.5.5 pixel decoder, built from pinned submodules via Meson) instead of the platform `ImageDecoder`, which hung inside the isolated decoder process on some devices; AVIF now opens on all Android versions (removing the obsolete Android < 12 unsupported gate and the hanging `ExifInterface` AVIF probe while reading orientation from the container `irot` property), and the third-party licenses screen credits CrabbyAvif and dav1d.
- **JPEG XL decoder migrated to `jxl-rs`** — replaced `jxl-oxide (0.12.6)` with the pure-Rust `jxl (0.8.0)` decoder (the same engine Chrome 155 and Firefox 158 ship) inside `calypso-media`, keeping the isolated-process boundary and the 32 MP source cap; sRGB images decode bit-identically, ICC-profiled images now get proper color conversion to sRGB, preview-container files that `jxl-oxide` rejected now open, and associated-alpha JPEG XL images skip redundant premultiplication so semi-transparent edges do not darken.
- **SVG rendering migrated to `resvg`** — replaced the unmaintained `androidsvg` library (last released in 2019) with the pure-Rust `resvg (0.51.0)` decoder inside the isolated media process (capped at 2048 px); SVG stays disabled by default with an updated opt-in security warning, external resources and text/script rendering remain blocked, and the third-party licenses screen now credits `resvg` instead of AndroidSVG.
- **Clear metadata before sharing defaults to Off** — changed the default share metadata mode from **Location only** to **Off**, so normal sharing no longer creates temporary cleaned copies unless the user enables GPS-only or full metadata removal.
- **Unified danger tones and theme-aware dialog accents** — standardized destructive red and warning amber palettes in `SettingsCardUi` with contrast clamping across light and dark themes, reserved danger-red confirm buttons for irreversible deletions while using theme-primary confirm fills for non-destructive archive/unarchive dialogs, and styled `SmartFileConflictDialog` difference and warning banners with theme-aware fills and borders.
- **Refined encryption thumbnails notice preview** — simplified the **Show album thumbnails when encrypting** notice preview to a calm static comparison without pulsing animations or per-tile highlight borders, removed the redundant top-right ON/OFF toggle chips, aligned the bottom preview footers and album item counts inside list rows and thumbnail tiles, and restored uniform 80×56 vector icon proportions.
- **Third-party licenses audit** — audited `ThirdPartyLicensesActivity` against Gradle dependencies and both `Cargo.lock` files: updated `image-webp` to `0.2.5`, removed stale `brotli-decompressor`/`tracing` attributions, expanded the grouped Rust support crate lists (correcting `jni` to `jni-sys`), and added a grouped AndroidX attribution entry.
- **Build, CI, and documentation upkeep** — added Meson/Ninja/`libclang` `dav1d` cross-build tasks to Gradle and CI/release workflows, resolved all 47 pre-existing `lintFossDebug` errors and isolated-media Detekt issues with no new baseline entries, and recorded Architecture Decision Records for keyfile and post-reboot biometric policies (ADR 0012), per-format decoder selection (ADR 0014), screen capture protection (ADR 0015), and security/vault re-authentication policy (ADR 0016); the keyfile hardening contract tests and disconnect tests were also split into dedicated classes so Detekt's `LargeClass` limit holds without new baseline entries.
- **Asymmetric re-authentication policy for Security and Vault settings** — pure hardening transitions (such as turning on screenshot blocking, hiding key presses, or turning off PIN dots and automatic biometric prompts) now apply immediately without a verification prompt, while weakening transitions, lockout-sensitive changes, and cryptographic header rewraps continue to require credential or device-owner authentication (ADR 0016).
- **Clearer vault setup, deletion, and post-reboot wording** — renamed **Create encrypted vault** to **Create or choose encrypted vault**, renamed **Reset encrypted vault** to **Delete encrypted vault**, and updated **Require credentials after device reboot** so it clearly refers to device restarts rather than app restarts.
- **Updated translations** — added and updated translations across the 11 audited locales (`en`, `tr`, `az`, `de`, `es`, `b+es+419`, `es-rUS`, `ja`, `nb-rNO`, `nn`, `zh-rTW`) and `translation-blind-tests` comparison reports for vault keyfiles, the shortened existing-keyfile picker label, post-reboot device credential wording, global screen-capture protection, vault disconnect and updated setup/delete labels, share metadata info, PIN dots empty-PIN notice, encrypt empty-folder confirmation, updated SVG warning, and the corrected Date Taken FAQ entry. The missing encrypt-delete empty-folder checkbox/note strings were also added to the 9 blind-test locales, and all 9 `translation-blind-tests` comparison reports were re-synced with the current resources (stale cells refreshed, ghost keys removed, shifted rows repaired).

### Fixed

- **Persistent cleanup of temporary sanitized share copies** — added a persisted `JobScheduler` cleanup job (`ShareCleanupJobService`) with a 30-minute TTL plus foreground and orphan-directory sweeps (`ShareMetadataCleanup`) so temporary MediaStore and file copies created during metadata-stripped sharing are still deleted even if the app is killed or the device reboots.
- **WhatsApp media can be shared with metadata removal again** — secure-share sanitization now opens the source through MediaStore/SAF when direct filesystem access is denied (e.g. WhatsApp images and videos under `Android/media/com.whatsapp/...` without All Files Access), and detects the actual image format from the container bytes instead of trusting the filename extension (WhatsApp stores some JPEG/PNG photos as `.webp`, which previously aborted sharing with an "Invalid WebP header" error), instead of aborting with a misleading "storage may be full" toast; the failure toast no longer blames storage, and the real sanitization error is now logged under the `CalypsoShareSanitize` tag (extension only, no filename) so remaining failures are diagnosable.
- **Subfolders, non-media files, empty-folder cleanup, and trace purge on vault encrypt/decrypt** — album encryption now keeps non-media files and nested subfolders in place instead of relocating subfolders to internal storage root, respects **Delete empty folders after deleting their content** by default across encryption and skipped-file cleanup, escapes SQL `LIKE` wildcards (`%`, `_`, `\`) when purging MediaStore traces, and guards decrypt folder cleanup against I/O errors or non-vault files.
- **App password cold-start prompt timing** — fixed cold-start app lock mode so it prompts only once per process cold start until unlocked instead of re-triggering on internal navigation (such as returning from Settings) or warm background returns, suppressing Commons' timeout lock launch when no prompt is required.
- **Vault PIN dots notice and credential-change reset** — enabling per-digit PIN dots on a keyfile-only vault (0-length PIN) now shows an explanatory notice while keeping the toggle row visible (preventing disclosure of the zero PIN length); credential setup/change resets the PIN-dots opt-in to off, and unlocking with an out-of-range PIN length clears stale ON preferences.
- **Biometric reset and re-enrollment on keyfile changes** — adding, replacing, or removing a keyfile now clears existing biometric bindings (matching password/PIN changes), refreshes vault settings, and prompts to re-enroll biometrics when they were previously enabled.
- **Return to keyfile management after abandoned flows** — cancelling the file picker or a confirmation (including keyfile removal) in the Settings keyfile add/manage modals now returns to the management dialog while still authenticated — restoring the pending **Remember location** toggle — instead of exiting to Settings and requiring credential verification again.
- **Direct keyfile picker from the vault unlock screen** — tapping the keyfile selector on the unlock screen now opens the system file picker directly instead of showing an intermediate modal, keeping the **Remember location** opt-in exclusive to setup and Settings without modifying or clearing any previously remembered URI.
- **No warning-icon flash on encrypting album covers** — `DirectoryAdapter` now suppresses the failed-thumbnail warning badge while a foreground crypto operation is active (and refreshes items before finishing selection mode), preventing folders removed during encryption from flashing a warning icon.
- **Bounded custom-font line height on vault credential screens** — vault unlock and credential setup/change screens now pair `includeFontPadding="false"` with a clamped proportional line height (`14–24sp`) so oversized custom system fonts no longer stretch the keyfile card/pill or biometric button height.
- **Bounded custom-font dialog action boxes** — extended the bounded line-height treatment to compact dialog buttons, so the filled confirmation and plain cancel actions in the keyfile-removal, SVG-enable, all-files-access grant, and vault delete/archive confirmations (and other themed dialogs) no longer swell or sit off-center when a user font carries oversized vertical metrics.
- **Blank plaintext covers in encrypted-target pickers** — `PickDirectoryDialog` now blanks non-vault thumbnail paths in `ENCRYPTED_COPY`, `ENCRYPTED_MOVE`, and `ENCRYPT_TO_VAULT` pickers so plaintext covers are never passed to the disk-caching image loader.
- **MediaStore-unindexed format discovery and isolated decoder recovery** — `MediaFetcher` now merges a filesystem scan for folders containing formats MediaStore does not index (SVG on all Android versions, JPEG XL below Android 14, and AVIF below Android 12) so mixed folders show all items and accurate counts; `IsolatedServiceBridge` resets and retries binding once after a bind timeout so a crashed worker no longer leaves thumbnails black until app restart, and decode/watchdog failure stages are logged under `IsolatedMediaDecoder` without filenames or paths.
- **API-level safety fixes from lint audit** — guarded `EditText.setCursorColor`, `ImageDecoder.createSource(Callable)`, and the two-argument `Gainmap` constructor at their required Android API levels to prevent crashes on older Android versions, resolved `EditActivity` views and filters on the main thread before background work, and escaped literal `%` placeholders in localized strings.
- **Theme-matched cursors and native handles in rename dialogs** — restored Android's native text-selection handle shape and applied per-palette theme accent overrides in `SimpleActivity` so file and album rename dialogs (`RenameItemDialog`, `RenameItemsDialog`, `RenameDialog`) match the active appearance palette instead of falling back to Fossify green or static grey.
- **Desktop CLI launcher and modularization fixes** — repaired an unterminated `if` block and added `-f` keyfile bind-mounting in `tools/calypso-cli/run.sh`, and restored CLI module re-exports so the test suite runs cleanly.
- **Corrected the Date Taken sorting FAQ entry** — the answer still told users to select thumbnails and choose "Fix Date Taken value", but that selection-menu item was removed in an earlier UI cleanup; the entry now explains that the capture date comes from EXIF (and falls back to the modification date when missing) and that Calypso Gallery restores it automatically after in-app copies, moves and edits.

## [1.2.6] - 2026-12-11
### Added

- **Optional album thumbnails when encrypting** — added a default-OFF **Show album thumbnails when encrypting** setting under Settings › Encrypted vault (protected by vault password verification) that switches the encryption destination picker from the text-only list to the searchable thumbnail grid with **+ New album** support, accompanied by a theme-adaptive monochrome animated comparison notice before enabling.

### Changed

- **Repository URL update** — updated GitHub repository, release, and issue tracker links in About, fastlane metadata, GitHub templates, and changelog tooling from `akbudakanl/Calypso-Gallery` to `akbudakanil/Calypso-Gallery`.
- **Build toolchain and dependency updates** — raised `compileSdk` to 37 (keeping `targetSdk` at 36), upgraded the Kotlin Gradle Plugin to 2.5.0, KSP to 2.3.15, Glide KSP to 5.0.10, and Gradle Wrapper to 9.9.3, bumped native Rust crates (`image-webp` 0.2.5 in `calypso-media` and `sha2` 0.11.3 in `calypso-argon2`), updated the desktop CLI `cryptography` requirement to `>= 51.0.1`, and refreshed release/CI GitHub Actions (`step-security/harden-runner` 2.24.0, `ruby/setup-ruby` 1.348.0, `softprops/action-gh-release` 3.0.5).
- **Unified security toggle notices** — standardized the opt-in security relaxation dialogs (**Show album thumbnails when encrypting**, **Show a dot for each PIN digit**, and **Show SVG files**) to present the shield-highlighted warning box and filled confirmation button on every OFF → ON switch without a one-time dismissal flag.
- **Updated translations** — added missing `sort_numeric_parts` translations for Azerbaijani, US Spanish, and Norwegian Nynorsk, and added translations for the new encryption album-picker thumbnails setting and notice strings across English, Turkish, and the 9 audited locales (`az`, `de`, `es`, `b+es+419`, `es-rUS`, `ja`, `nb-rNO`, `nn`, `zh-rTW`).

### Fixed

- **Screen sleep and premature vault lock during pre-flight scans** — copy/move conflict checks, crypto transfer pre-flight scans, and external vault sync manifest scans now run under `ForegroundOperationRegistry`, keeping the screen awake and vault keys active before the transfer phase starts.
- **Pull-to-vault lock retraction on reverse scroll** — scrolling back upward after pulling down now smoothly retracts the lock indicator in sync with the finger, clamps and fades the radial aura to the free gap above the album grid so it never overlaps thumbnails, and animates the final exit continuously instead of snapping away.
- **Transient vault dialog security on background and lock** — encrypted album pickers, virtual album dialogs, and encrypted album creation prompts now enforce `FLAG_SECURE`, auto-dismiss and clear decoded cover thumbnails or text buffers when the app is backgrounded, the screen turns off, or vault keys are wiped (including outside active vault sessions), and release vault keys on cancel.

## [1.2.5] - 2026-12-07
### Added

- **In-place metadata removal from Properties** — the media Properties dialog now offers **Remove GPS metadata** and **Comprehensive metadata removal** actions that sanitize the original file in place using the same fail-closed rules as secure sharing: EXIF and XMP location tags for location-only, and EXIF, IPTC, XMP, comments, a minimal-EXIF JPEG rewrite (keeping only orientation, so MakerNotes and embedded thumbnails are dropped) and a lossless MP4/MOV container remux for comprehensive metadata, behind a confirmation with progress and per-file results (ADR 0013, phase 1).
- **Fallback when Android blocks `.nomedia`** — hiding a folder at the storage root or a top-level system folder on Android 11+ now explains the system restriction and offers to exclude the folder inside Calypso Gallery instead, pointing to the encrypted vault for hiding media from other apps as well.

### Changed

- Updated translations
- **Vault security hardening on background and screen-off** — decrypted viewing caches (vault playback sessions, encrypted frame caches, Glide RAM cache, and vault clipboard) are wiped immediately when the app is backgrounded or the screen turns off even while a foreground transfer keeps the vault keys alive; progress notifications show a neutral lockscreen placeholder without file, album, or destination names; and a 15-minute stalled-operation watchdog force-clears vault keys when a transfer stops reporting progress.
- **Secure cache clearing** — Settings › Clear cache now securely overwrites cache contents and clears decrypted image caches instead of only deleting files.
- **No logging in release builds** — all `android.util.Log` calls, including those from third-party libraries, are stripped from minified release builds.
- **CI dependency upkeep** — bumped the `ruby/setup-ruby` GitHub Action to 1.345.0.

### Fixed

- **Frozen videos after a shuffle swipe** — the player now ignores a stale-surface first frame, so swiping into a video after reordering the grid no longer leaves it frozen on the preview cover.
- **Plaintext traces after vault encryption and secure wipe** — encrypting or wiping plaintext media now purges its thumbnails, MediaStore rows, gallery database entries, disk-cache copies, widget previews, and RAM traces along with the file.
- **`.nomedia` hiding reliability** — folder hiding runs off the UI thread, treats an existing `.nomedia` as success, verifies the marker still exists after the MediaProvider scan, recognizes Android 11+ `EINVAL`/`EROFS`/FUSE restriction errors, and surfaces the real failure instead of failing silently.
- **Themed metadata removal and encrypted Properties dialogs** — the new metadata removal flow and the encrypted media Properties dialog now follow the active theme instead of inheriting the default dialog accents.

## [1.2.4] - 2026-12-03
### Changed

- **Fullscreen preview caching** — reuse grid covers and cache public video previews as WebP.
  Encrypted vault media and resumed video frames remain disk-cache free.

### Fixed

- **GIF display and covers** — reset zoom on GIF load and skip cropped fullscreen covers.
  This preserves image fit while the full image loads.

## [1.2.3] - 2026-12-02
### Added

- **Unified dual-bar vault encryption/decryption progress** — folder and multi-file vault transfers now process items one by one with a unified dual-bar progress dialog showing overall batch progress alongside the active file's progress, cleaner phase separation, and batched database cleanup during decryption.

### Changed

- **Lower CPU/thermal load and smoother media browsing** — added a dedicated express immediate decode lane for onscreen media, fast-pathed public WebP disk-cache reads, reduced vault thumbnail I/O, hardened the isolated decoder watchdog, kept the shared video player warm without redundant frame reveals, and sped up shuffle grid reordering with debounced offscreen preloads.
- **Compact vault PIN capsule and unified lock visuals** — redesigned the vault PIN dot indicator as a compact capsule capped at 12 digits with uniform empty rings and a slim vector confirm check, standardized the vault lock glyph across indicators, and updated translations for the new PIN and transfer progress strings across audited locales.

### Fixed

- **Fullscreen swipe black frames and post-shuffle video freeze** — eliminated black frames when swiping across JPEG, PNG, WebP, encrypted photos, and MP4 videos by reusing cached grid thumbnails, prefetching neighbor media, eagerly loading sized video previews with embedded fallbacks, avoiding mid-fling codec churn, and recovering video surfaces after shuffle.
- **Interrupted operation crash-recovery prompt on first launch** — ensured interrupted encryption/decryption and file-operation recovery prompts reliably appear on first launch after process death, deferring safely to `ON_RESUME` when triggered mid-resume.
- **Vault PIN setup bullets, pull-to-vault animation, and recycle bin thumbnails** — masked PIN setup input with bullets and moved the long-PIN notice to RAM-only state, kept the top-scroll vault lock icon closed and static while syncing shackle unlock and aura bloom with pull-to-vault arming, and preserved album thumbnails after moving vault items to the recycle bin and re-entering.
- **Onboarding screen viewport fitting and icon alignment** — adapted onboarding and permission screens to compact phone and tablet heights using elastic staged viewport fitting and centered onboarding icons.

## [1.2.2] - 2026-12-01
### Changed

- **Vault video playback hardening and scrubbing responsiveness** — vault video streams now reuse a single seekable AEAD channel with ephemeral key unwrapping, off-heap direct read-ahead buffers, and a 12 s / 24 MiB zeroizing ExoPlayer buffer cap that clears playback buffers and tears down active players immediately when the vault locks. Full 30-minute session expiry also purges cached vault media listings proactively, while video scrubbing uses keyframe-nearest seeking during drag and exact seeking on release, with idle progress timers and lock-screen halo animations paused when inactive.
- **Smaller thumbnail disk cache and cleaner Glide caching** — standard thumbnails now encode as lossy WebP (`quality=90`) on disk, virtual album covers reuse the underlying cover file's cache entry, video previews skip the disk cache, and isolated image decoders restore file modification timestamps in cache signatures so edited images refresh properly.

### Fixed

- **Vault ExoPlayer startup crash** — replaced Kotlin interface delegation in `ZeroizingLoadControl` with explicit Media3 `LoadControl` overrides so player initialization no longer fails on unforwarded default interface methods.
- **Compact line height for custom fonts** — normalized `TextView` line height for all user-loaded custom fonts so fonts with oversized vertical metrics no longer inflate Settings rows, and avoided recreating `Typeface` instances on every resume.

## [1.2.1] - 2026-11-30
### Added

- **Automated dependency-pin monitoring** — a scheduled CI workflow now keeps JitPack commit pins in sync, with the dependency-monitoring process documented for maintainers.

### Changed

- **Build and dependency hardening** — pinned patched buildscript-classpath libraries (BouncyCastle 1.87, Guava, commons-lang3, jose4j, jdom2, and httpclient 4.5.14), declared the Kotlin Gradle Plugin version explicitly and upgraded it to 2.4.21, and bumped jose4j (0.9.7), commons-lang3 (3.22.0), and Guava (33.8.0-jre). Dependabot coverage was widened to Fossify commons, the desktop CLI now permits newer Pillow (≥ 13), cryptography (≥ 50.0.2), and argon2-cffi (≥ 25.1) releases, and the native Rust Argon2id crate moved to `getrandom` 0.4.3 (new `fill` API).
- **Documentation and CI upkeep** — the security policy now tracks the 1.2.x release line, the JitPack pin-sync workflow was added, and the documented Detekt verification task name was corrected.

### Fixed

- **Color fidelity for custom and embedded ICC profiles** — images carrying custom ICC or ICC v4 profiles (including embedded Display P3) no longer shift color when decoded through the isolated media processes. Color spaces are normalized across the decoder IPC boundary, region tiles probe the source color space, deep zoom is skipped for unsupported custom ICC spaces, and region decoding is rejected for embedded ICC v4 profiles so zoomed tiles match the full-screen image.
- **Animated fullscreen playback after background or screen-off** — GIF, APNG and animated WebP sessions are reopened through the isolated decoder when its connection was released while the app was in the background, instead of freezing on the last frame until two swipes recreated the viewer.

## [1.2.0] - 2026-11-28
### Changed

- **Rust-backed vault key session** — the vault master key, key derivation, header handling, and single-block encryption now live in an isolated native (Rust) session instead of the JVM heap, reducing key exposure in memory. The `FGVLTENC` v1 container format is unchanged, so existing vaults and the desktop CLI remain fully compatible.

### Fixed

- **Encrypted albums scoped to the active vault** — custom encrypted folders from other vault locations no longer leak into album lists, and albums whose names cannot be decrypted are hidden instead of shown with raw folder names.
- **Desktop CLI bridge sync** — the CLI bridge now syncs after a password (KDF) rewrap, duplicate bridges are removed, and Windows temporary sync files are cleaned up.
- **Encrypted album rename dialog** — the rename dialog now uses the themed text input.
- **Region tile colors and Ultra HDR zoom** — preserved color space and Ultra HDR when zooming into large images.

## [1.1.2] - 2026-11-28
### Changed

- **Modern playback speed icons** — replaced the legacy speed icons with a centered speedometer gauge on the video player button whose needle direction reflects slow (`< 1x`), normal (`1x`), and fast (`> 1x`) speeds without overlaying text, and updated the speed picker sheet with dedicated non-overlapping `-` / `+` gauge controls.
- **Third-party Rust crate licenses** — added transitive `calypso-media` crate license notices (`zlib-rs`, `brotli-decompressor`, and support crates) to the third-party licenses screen.

### Fixed

- **Vault video progress bar alignment** — collapsed the empty bottom-actions spacer in ExoPlayer (`VideoFragment`) when bottom actions are hidden in the encrypted vault or hidden folders so the seekbar and controls sit cleanly at the bottom across MP4, MOV, and all supported formats.
- **Themed search bar text-selection handles** — applied the active `AppearancePalette` primary color to text-selection handles across all search bars (home, encrypted vault, in-album, global search, and Settings) and dialog text inputs, removing the inherited green accent handle.
- **Video surface recovery and color mode reset** — recovered lost `TextureView` video surfaces when resuming playback and reset wide-color window modes before switching to video playback.

## [1.1.1] - 2026-11-28
### Added

- **MP4/MOV video metadata stripping on share** — remuxes outgoing `.mp4` and `.mov` videos without re-encoding via `MediaExtractor` and `MediaMuxer` (`Movies/Calypso/Shared` with `.nomedia` protection), preserving orientation while stripping location (`©xyz`), device, and container metadata.
- **JPEG/PNG/WebP container-level metadata stripping** — in **Comprehensive metadata** mode, removes JPEG `APP13` (IPTC) and `COM` segments, PNG `tEXt`/`iTXt`/`zTXt` chunks, and WebP `EXIF`/`XMP ` RIFF chunks (clearing `VP8X` flags) while preserving color profiles (`ICC`/`sRGB`/`gAMA`) and pixel data.

### Fixed

- **Anonymized and brand-free shared filenames** — **Comprehensive metadata** mode now generates a random 8-character hex filename (`<hex>.<ext>`) without original timestamps or app names; **Location only** mode now uses `<original>_<hex>.<ext>` instead of the `calypso_shared_` prefix.

## [1.1.0] - 2026-11-27
### Added

- **Process-isolated media decoding (`isolatedProcess`)** — moved image bounds probing, static decoding, tile/region decoding, and animated playback out of the app process into dedicated sandboxed `:media_decoder` (public) and `:vault_decoder` (encrypted vault) processes with `memtagMode="async"` (MTE), input/output pixel caps (`4096` / `32 MP`), and crash quarantine.
- **Pure-Rust media decoders (`calypso-media`)** — bundled pure-Rust `gif`, `png` (including `> 32 MP` row-streamed non-interlaced PNG and APNG), `image-webp` (lossless `VP8L`, `<= 4 MP` lossy `VP8 `, and animated WebP), and `jxl-oxide` (`<= 32 MP` JPEG XL) decoders inside the isolated decoder processes.
- **Fail-closed SVG security toggle** — disabled SVG rendering by default and gated `androidsvg` behind **Settings → Media viewer → Media security → Show SVG files** with a confirmation dialog; unrecognized or disallowed SVG payloads are rejected at the isolated decoder boundary.
- **Ultra HDR (`Gainmap`), wide color gamut, and large-file FD streaming** — restored Android 14+ (`API 34+`) Ultra HDR `Gainmap` and `Display P3` / `BT2020` rendering via validated `SharedMemory` IPC, plus `ParcelFileDescriptor` streaming for `> 100 MiB` (up to `512 MiB`) RAW/TIFF/JPEG/HEIC files.
- **Expanded FAQs** — added localized FAQ entries covering vault encryption, conflict handling, and the `calypso-cli` workflow, and updated password-recovery guidance.

### Changed

- **Removed third-party C/C++ image and filter JNI libraries** — replaced `androidphotofilters` (`libNativeImageProcessor.so`) with pure-Kotlin filters in the editor, and removed `android-gif-drawable` (`giflib`), `webpdecoder` (`libwebp`), `jxl-coder-glide` (`libjxl`), `avif-integration` (`libavif`/`libaom`; AVIF now uses isolated OS `ImageDecoder` on Android 12+), `penfeizhou` animated decoders, `sanselan`, and `sephiroth` EXIF.
- **Refined theme palettes and dark-mode cards** — polished Midnight Blue, Deep Forest, and Velvet Violet color palettes and FAQ dark-mode cards.
- **Updated third-party licenses and translations** — added full MIT/Apache-2.0 notices and localized titles for the pure-Rust media crates across all 11 audited locales.

### Fixed

- **Fullscreen swipe & video thumbnails** — always show a thumbnail when swiping into unvisited videos, and optimized fullscreen swipe prefetching, pooled IPC buffers, and `:vault_decoder` lifecycle cleanup on vault lock.
- **Device-owner gate on vault unarchive** — require device credential or biometric verification before confirming vault unarchiving.

## [1.0.4] - 2026-11-25
### Fixed

- **CLI bridge cleanup on vault deletion** — deleting an encrypted vault now also removes every CLI bridge folder that carries a copy of its header, including the bridges under `Calypso Gallery/CLI/Archived/`. The copied `.vault` header is securely wiped and empty bridge folders are pruned; bridges of other vaults are preserved.
- **Archived bridges stay usable** — the CLI now discovers bridge headers in `CLI/Archived/<vault-id>/`, so an archived vault can keep receiving encrypted files. Its bridge stays in `CLI/Archived` while the vault is archived (never duplicated into `CLI/`), and moves back to `CLI/<vault-id>/` only when the vault is unarchived. The app's import flow and active-bridge markers follow the same rule.
- **No password prompt just for selecting a vault** — choosing an existing or archived vault now only registers its path and public header metadata; the password is asked when the vault is actually opened. Backing out of a later prompt no longer leaves an inconsistent "selected but unlocked with another vault's credentials" state.
- **Device-owner gate on vault location** — when a vault is already active, opening the vault-location option now immediately asks for the device credential / biometric (same check as archiving, skipped when the device has no secure lock), before another vault is selected. First-time setup into an empty vault slot stays ungated.
- **Unarchive restores the correct CLI bridge** — the archived entry now remembers its bridge id, so unarchiving moves exactly that bridge back to `CLI/` even when a different vault was created at the original path. Archived entries discovered from disk are also activatable and respect the "original location already occupied" warning.

## [1.0.3] - 2026-11-25
### Fixed

- **Vault archive dialog flow** — archiving an encrypted vault now shows only the "vault archived" notice with its storage location. The follow-up "create a new encrypted vault" dialog no longer appears.
- **File operation notifications and crash recovery** — hardened journal-based recovery after interrupted operations, posted immediate and fallback notifications when Android restricts foreground service launches, cleared stale completion notifications, and localized progress text.
- **Album decrypt destination picker** — album decryption now uses the physical folder picker and rejects encrypted vault albums as destinations.

### Changed

- **Updated translations** — added localized operation progress and notification strings across the audited locales.

## [1.0.2] - 2026-11-25
### Added

- **Configurable app lock timing** — added a "Lock timing" option in security settings to choose between locking only on app start or on every entry (after backgrounding or screen-off).

### Changed

- **Animated GIF and WebP thumbnails** — enabled animated GIF and WebP thumbnails with rounded corners in album grids, including inside the encrypted vault.
- **Themed file operation progress bars** — file operation and conflict dialogs now tint progress bars with the active theme's primary color.

### Fixed

- **Unified file operations, transactional delete, and crash recovery** — unified progress reporting across delete, recycle bin, restore, and virtual album operations; added transactional delete with journal-based crash recovery and two-tier background/completion notifications.
- **Isolated vault recycle bin emptying** — emptying the recycle bin from Settings now keeps the encrypted vault recycle bin and the normal recycle bin strictly isolated.
- **Viewer keep-screen-on management** — centralized keep-screen-on window flag handling across photo and video viewers.
- **Decrypt destination picker hidden folders** — matched hidden folder visibility in the vault decrypt destination picker to copy/move behavior.
- **Vault album shortcuts** — disabled the "Create shortcut" action for encrypted vault albums.

## [1.0.1] - 2026-11-25

### Added

- **Original-location album decryption and destination-picker fallback** — encrypting a folder now stores its encrypted parent location in `.origin` (keeping `.meta` CLI-compatible). Decrypting a single album restores it to its original location with an option to pick another destination, while multi-album decryption or unavailable/unrecorded origins open the destination picker directly instead of silently falling back to `Pictures/`. Confirmation and album conflict dialogs display destination paths, follow the active `AppearancePalette` across all themes, and include updated translations across all 11 audited locales.

### Changed

- **Pull-to-open vault indicator** — removed the post-settle lock/disc scale pop and added a calm ambient breathing pulse while armed and held (no size pop), preserving the top light slit, lock descent, surface disc, rim, backlit radial glow, and haptic arming feedback.

### Fixed

- **Video mute behaviour per album session** — mute now follows upstream Fossify Gallery: entering an album (or "show all files") starts with sound on, toggling it applies to videos that have not started yet, already playing videos keep their state until they are replayed, and the choice is kept when leaving fullscreen for the album grid. Exiting the album resets it to the default, and the speaker icon always matches the audio the player actually produces.
- **Fullscreen video thumbnails and fast targeted indexing** — stabilized fullscreen video thumbnail caching and added fast targeted/screenshot folder indexing.
- **Duplicate MediaStore entries** — deduplicated MediaStore queries by file path so devices returning duplicate rows no longer display duplicate thumbnails.
- **Copy and move destination picker** — destination folder selection no longer shows "No media files have been found with the selected filters" when folders exist. `MainActivity` now persists newly discovered folders to the directory cache immediately instead of dropping them on early scan cancellation, `PickDirectoryDialog` falls back to a live MediaStore scan (including disk-only and included folders) when the cache is empty or stale and hides empty non-encrypted folders while rendering a clean folder icon for empty vault albums, active media type filters no longer hide valid copy/move/decrypt destination folders, and copying from a virtual album now displays all valid real albums instead of excluding the stale owner folder.
- **Share metadata temp folder** — `Pictures/Calypso/Shared` now creates a `.nomedia` marker directly on all Android versions (and repairs existing folders missing `.nomedia` on startup) and is excluded as an internal path so it never appears as a gallery album.
- **Restricted included folders** — encrypted vault folders, Cipher app system directories and restricted Android storage subpaths can no longer be added to included folders or scanned through them. Existing entries are filtered out of the included-folders list and media scans, and trying to add one now shows an explanatory message (translated into the audited locales).

## [1.0.0] - 2026-11-24

The first public release. The entries below summarize, by concept rather than by individual commit, the changes accumulated throughout the fork.

### Added

- **Encrypted vault** — end-to-end encryption with Tink streaming AEAD, Argon2id key derivation, biometric unlock, password changes, vault export/import, archiving and forgotten-password recovery.
- **Virtual albums and favorites** — reference media without duplicating files, path repair after folder moves or renames, automatic backups and zip export/import.
- **File operations** — a single background notification for copy, move, encrypt, decrypt and delete, with progress dialogs and resumption after interruption.
- **Smart conflict handling** — byte-by-byte comparison, side-by-side preview dialogs, automatic deduplication and album merge modes.
- **Viewer and media** — encrypted media, GIF, video and SVG playback, album shuffle, video controls and scrolling improvements.
- **Settings and interface** — in-app language selector, light/dark/custom theme palettes, settings search, category cards, Calypso overflow menu and a first-run welcome flow.
- **Tablet and large-screen support** — responsive grid columns, large-screen dialogs and landscape layout improvements.
- **Desktop tooling** — a CLI for creating and decrypting vaults, syncing an external vault and offline use with Tails OS.
- **New Appearance preset themes** — added **Velvet Violet** (`#0E0A18` background, `#1A132B` surface, `#A78BFA` primary) and **Soft Coral** (`#FFF7F5` background, `#FFFFFF` surface, `#C44047` primary), expanding the built-in presets from 5 to 7 (alongside Light, Dark, Midnight Blue, Warm Paper, and Deep Forest).

### Changed and redesigned

- **App design revised** — color palette, icon set, top and bottom bars, selection action bar, welcome cards, vault lock screen and overflow menus were redesigned around one visual language.
- **Cryptography rebuilt** — asymmetric RSA was removed and the vault container format reduced to a single version. Key derivation moved first to BouncyCastle, then to native Rust/Argon2id via JNI. The password strength estimator runs entirely on-device.
- **Storage layout** — vault data moved to the `Secrets` folder, favorites and virtual-album backups into app storage; an external vault location and phone synchronization were added.
- **Distribution and identity** — the application ID changed to `com.calypso.gallery`; the project name and icon were rebranded and GPLv3 / third-party license screens were added.
- **Pull-to-open vault indicator** — updated `VaultPullIndicatorView` with `VaultPullTonePalette` for the AD-1 sequential light handoff: an elliptical top light slit, a unified `palette.surface` circular glass disc with a backlit `primary` aura, constant-hue tonal transitions with Custom theme contrast safeguards, calmer timing, and `95dp` → `115dp` asymptotic rubber-band damping.
- **Appearance preset layout** — the dark presets (Dark, Midnight Blue, Velvet Violet, Deep Forest) are grouped in the left column and the light presets plus Custom in the right column.

### Upstream (Fossify Gallery) compatibility and fixes

- Android 15/16 runtime hardening; forced screen orientation on tablets was disabled for new API compatibility.
- Upstream donation, rating, "Thank You" and modded-app detection prompts were removed.
- Upstream crashes and regressions were fixed: vault unlock, large GIF thumbnails, video playback controls and MediaStore observer delays.
- Dependencies and documentation were updated against the upstream `v1.14.2` base.

### Security and privacy

- Screenshot blocking on vault screens, clipboard and screen-share leak protection, and RAM zeroization after locking.
- The network permission was removed entirely; the app runs offline only.
- Staging, atomic replacement, read-back verification and post-interruption recovery for file transfers.

### Translations and verification

- The new interface dialogs are translated into up to 11 locales; blind translation audits and one-to-one comparison reports are kept in `translation-blind-tests`.
- Unit tests cover crypto vectors, vault format, file identity, conflict resolution and UI behavior.
- Architecture decision records live in `docs/adr`; security audit and design documents are available in multiple languages.

### Changed

- Renaming an album is now offered only when a single album is selected.
- "Reorder folders by dragging" is shown only while the album sort order is set to Custom. With Custom sorting it is also available directly in the album list's overflow menu, above "Change view type".
- Selected virtual albums can now be copied and added to other virtual albums from the selection menu.
- "Resize" is checked by default in Settings › Media viewer › Manage extra actions; all other extra actions stay unchecked by default.
- Turning the "Automatically show biometric prompt when returning to app" setting on or off now requires re-verifying the vault with the password/PIN or biometrics, like the other vault-wide security switches.
- The per-digit PIN dot indicator now supports PINs of up to 14 digits instead of 16, so the dots keep a comfortable spacing on narrow screens. Existing 15- or 16-digit PINs turn the setting off on next unlock.

### Fixed

- Pressing Back on the "Have you saved your password?" dialog after vault creation now continues to the one-time biometric offer instead of skipping it. The Security & encrypted vault settings are also refreshed as soon as the vault is created, so the "create vault" row no longer stays visible until the settings category is reopened, regardless of how the follow-up dialogs are dismissed.
- Video playback no longer stops when swiping left or right without actually changing to the neighbouring item; the current video now pauses only once the page really changes.
- Forward/backward skips, seek bar and horizontal gesture seeks are frame-accurate again: a 10-second skip advances 10 seconds instead of snapping to a nearby keyframe.
- **Overflow menu icon tint** — `CalypsoOverflowMenuPopup` now tints all row icons consistently with `palette.secondary`, including the Settings row.
- **Font changes on already open screens** — changing the app font now refreshes the search bar and other text on the main, media and settings screens immediately, without restarting the app or switching between folder and file view.

[Unreleased]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.4.1...HEAD
[1.0.0]: https://github.com/akbudakanil/Calypso-Gallery/releases/tag/1.0.0
[1.0.1]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.0.0...1.0.1
[1.0.2]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.0.1...1.0.2
[1.0.3]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.0.2...1.0.3
[1.0.4]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.0.3...1.0.4
[1.1.0]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.0.4...1.1.0
[1.1.1]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.1.0...1.1.1
[1.1.2]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.1.1...1.1.2
[1.2.0]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.1.2...1.2.0
[1.2.1]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.0...1.2.1
[1.2.2]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.1...1.2.2
[1.2.3]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.2...1.2.3
[1.2.4]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.3...1.2.4
[1.2.5]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.4...1.2.5
[1.2.6]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.5...1.2.6
[1.3.0]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.2.6...1.3.0
[1.3.1]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.3.0...1.3.1
[1.3.2]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.3.1...1.3.2
[1.4.0]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.3.2...1.4.0
[1.4.1]: https://github.com/akbudakanil/Calypso-Gallery/compare/1.4.0...1.4.1

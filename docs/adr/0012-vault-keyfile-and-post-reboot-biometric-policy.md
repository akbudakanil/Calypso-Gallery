# ADR 0012: Vault Keyfile Support (`.keyx` / User-Selected Files) and Post-Reboot Biometric Policy

- **Status:** Pending (Bekliyor) — Awaiting selection of open architectural options
- **Date:** 2026-12-02
- **Scope:** `.vault` key header, Rust native vault session (`rust/calypso-argon2`), Android vault creation/unlock/lock-gate/settings/biometric flows, and Desktop Companion CLI (`tools/calypso-cli/`).
- **Relates to:** [ADR 0001](0001-tink-streaming-aead-migration.md), [ADR 0002](0002-operational-security-hardening.md), [ADR 0004](0004-argon2-memory-and-cross-device-kdf.md), [ADR 0006](0006-strong-biometrics-only.en.md), [ADR 0008](0008-pin-dots-indicator-and-length-metadata.md), [ADR 0010](0010-rust-native-vault-session-and-key-isolation.md), [DOCS.md](../../DOCS.md)

---

## 1. Context & Motivation

Calypso Gallery currently protects the Encrypted Vault ("Şifreli Kasa") with a single knowledge factor (password or PIN) processed through calibrated native Rust `Argon2id` (ADR 0004) to derive the Password-Derived Key (`PDK`), which unwraps the Vault Master Key (`VMK`) and Key Encryption Key (`KEK`) inside `.vault` (ADR 0010), optionally paired with Android Keystore `AUTH_BIOMETRIC_STRONG` unlock (ADR 0006).

This ADR evaluates adding:
1. **Optional Two-Factor Keyfile Protection ("something you know" + "something you have"):** Supporting either a dedicated generated/imported `.keyx` keyfile or any user-selected arbitrary file (e.g., on internal storage, microSD, or USB OTG) as a mandatory companion input alongside the password/PIN.
2. **Post-Reboot Biometric Hardening Policy:** Requiring one manual password (+ keyfile, if configured) unlock after every device reboot before biometric unlock becomes available again for the remainder of that boot session.

### Invariant Boundary (Zero Media Container Churn)

Keyfile integration operates **strictly at the `PDK` derivation layer** that wraps/unwraps `VMK` in `.vault`:
- **`FGVLTENC` v1 media containers (`.bin`)**, Tink `AES256_GCM_HKDF` 256 KiB streaming payloads, `.meta` folder names, `FVSTR:` stealth metadata records, and per-file `DEK`s do **not** change.
- **Rust `VaultSession` (`ZeroizeOnDrop`):** `VMK`, `KEK`, and `activeKeyId` isolation in `rust/calypso-argon2` (ADR 0010) remains unchanged; only `.vault` header parsing/wrapping and `PDK` input composition are extended.
- **Backward Compatibility:** Existing `.vault` v1 headers (password/PIN only) remain 100% supported without migration.

---

## 2. Confirmed Decisions (Locked In)

The following product and security rules are confirmed and non-negotiable for implementation:

### D1 — Mandatory Password/PIN (No Keyfile-Only Mode)
- Keyfile-only vaults are **not** permitted; keyfile is strictly an optional second factor.
- All existing credential rules remain enforced during setup and password change: minimum 4 characters, `VaultPasswordStrength` meter, PIN/Password tabs, and `VaultPasswordReminder` interval tracking.
- **Setup UX Ordering:** During vault creation, the user first defines and confirms their password/PIN under existing rules; **after** password confirmation, an optional **"Add Keyfile"** step is presented (*Skip / Select existing file / Create & save new `.keyx`*) together with a clear, explicit warning that losing the keyfile makes the vault permanently unrecoverable.

### D2 — Optional Keyfile Location Persistence (Default: `OFF`)
- By default, the app **never** stores or remembers the keyfile path or URI on disk; the user selects the keyfile via the system file picker on each manual unlock.
- Users may optionally opt in to remembering the keyfile location on the current device (e.g., via SAF `takePersistableUriPermission`), accompanied by an explicit **"Forget saved keyfile"** (*"Kaydedilen keyfile'ı unut"*) action and graceful fallback to manual selection if the remembered file is moved, deleted, or on an unmounted external drive.

### D3 — Biometric Unlock Bypasses Keyfile Directly
- When biometrics are enabled, biometric authentication continues to unwrap `VMK` directly without prompting for the keyfile.
- Enabling biometrics on a keyfile-protected vault must display a transparent, one-time explanation noting that biometric unlock opens the vault on this device without requiring the keyfile.

### D4 — Post-Reboot Mandatory Password (+ Keyfile) Setting for Biometrics (Default: `ON`)
- Add a configurable toggle under **Settings → Encrypted Vault → Biometrics**:
  *"Require password (and keyfile) after reboot"* (*"Yeniden başlatma sonrası parola (ve keyfile) iste"*).
- **Default value:** `ON` (enabled).
- **Behaviour when `ON`:** After a device reboot, biometric unlock is blocked/hidden until the user unlocks the vault once with their password (and keyfile if configured). Once manually unlocked, biometric unlock operates normally until the next reboot.
- **Behaviour when `OFF`:** Current behavior is preserved (biometrics remain usable immediately after device unlock/reboot, subject to Android Keystore `setUnlockedDeviceRequired(true)` and `AUTH_BIOMETRIC_STRONG`).

---

## 3. Open Decisions & Options to Select (Pending)

The following architectural and UX choices remain open and must be selected before implementation begins:

### O1 — Post-Reboot Biometric Enforcement Mechanism
Because Android kills background app processes under memory pressure, keeping a biometric-decryptable copy strictly in process RAM would fail the requirement that biometrics remain usable *across process restarts until the next reboot*. Two persistent mechanisms are candidates:

- **Option A — `BOOT_COUNT` Policy Gate on Existing StrongBox/TEE AES-256-GCM:**
  - Record `Settings.Global.BOOT_COUNT` in `Config` whenever the user completes a manual password (+ keyfile) unlock.
  - On unlock attempts (and in `canUnlockWithBiometrics`), compare the current `BOOT_COUNT` with the saved value; if they differ (or if `BOOT_COUNT` is unavailable/reset), block biometric unlock until manual authentication succeeds.
  - **Pros:** Minimal effort (~2–3 hours); preserves existing StrongBox/TEE AES-256-GCM biometric keys without enrollment migration.
  - **Cons:** The Keystore-wrapped `vaultBiometricWrappedBundle` remains stored in `SharedPreferences` across reboots (though still hardware-gated by File-Based Encryption, `AUTH_BIOMETRIC_STRONG`, and `setUnlockedDeviceRequired(true)`).

- **Option B — Cryptographic Reboot Wipe via RSA-OAEP Hybrid Wrapping (`BOOT_COMPLETED` + `BOOT_COUNT` Purge):**
  - Replace symmetric AES-256-GCM biometric wrapping with an Android Keystore `RSA-OAEP` (SHA-256) keypair whose private key requires `AUTH_BIOMETRIC_STRONG` (`timeout = 0`).
  - On manual password (+ keyfile) unlock, silently wrap `VMK` using the RSA **public key** (requiring no biometric prompt at wrap time) and store the wrapped bundle.
  - On `LOCKED_BOOT_COMPLETED` / `BOOT_COMPLETED` and on app startup whenever `BOOT_COUNT` has changed, **cryptographically delete** `vaultBiometricWrappedBundle` from disk.
  - **Pros:** True cryptographic erasure of any biometric-accessible `VMK` copy across reboots while still surviving normal Android process kills within a boot session.
  - **Cons:** Higher implementation cost (~1 day + multi-device OEM testing); StrongBox RSA-2048 support varies across OEMs (falls back to TEE); requires migrating existing AES-256-GCM biometric enrollments.

- **Rejected Reference — Option C (RAM-Only Biometric Bundle):**
  - Discarded because Android frequently terminates background app processes, which would violate the "usable until the next reboot" UX goal.

---

### O2 — `VaultLockActivity` + System File Picker (SAF) Lifecycle Coordination
When the user returns from background or screen-off while a vault session is resumable, `VaultLockActivity` gates the session with RAM keys already zeroed (`VaultSessionManager.wipeRamKeysPreservingSession`). If a keyfile is required and not remembered (or remembered file is unreachable):

- **Option A (Recommended) — In-Place SAF Picker with Scoped Suppression:**
  - Launch `ACTION_OPEN_DOCUMENT` directly from `VaultLockActivity` using a scoped suppression flag in `VaultSessionManager` so the transient `onPause`/`onStop` caused by the system file picker does not loop or prematurely expire the resumable lock state.
  - Since `VMK`/`KEK` are already zeroed in Rust memory while `VaultLockActivity` is shown, suppressing re-arm during picker transit introduces zero key-exposure risk and preserves exact photo/video playback resume position.

- **Option B — Exit Resumable Session to `MainActivity`:**
  - If a keyfile must be picked at `VaultLockActivity`, exit the resumable session back to `MainActivity` and let standard `VaultSecurityDialog` handle unlocking.
  - **Pros:** Simpler activity lifecycle.
  - **Cons:** Discards the user's current position (e.g., active folder or video timestamp).

---

### O3 — `.vault` Header Versioning & Keyfile Signaling
- **Option A (Recommended) — `.vault` Format v2 with Explicit `flags` Byte:**
  - Keep `FGVLT` magic; accept `version = 1` (legacy, `flags = 0`) and `version = 2` (adds a 1-byte `flags` field, e.g., `FLAG_KEYFILE_REQUIRED = 0x01`).
  - **Pros:** Both the Android UI and Desktop CLI know deterministically before running Argon2id whether a keyfile is required, allowing clean conditional keyfile UI and accurate error reporting ("Missing keyfile" vs "Wrong password/keyfile").
  - **Cons:** Reveals on `.vault` inspection that a keyfile is enabled.

- **Option B — Implicit v1 Header (No Keyfile Flag):**
  - Keep `.vault` byte layout at v1 and fold the keyfile directly into the secret input without signaling.
  - **Pros:** Plausible deniability regarding keyfile usage.
  - **Cons:** Forces every unlock screen to expose keyfile controls even for password-only vaults, and prevents distinguishing a missing/wrong keyfile from an incorrect password.

---

### O4 — Composite Key Derivation Construction (Password + Keyfile → Argon2id)
- **Option A (Recommended) — Domain-Separated SHA-256 Pre-Mix Before Argon2id:**
  - Normalize the keyfile to 32-byte key material (`keyfileMaterial`), then compute:
    `compositeInput = SHA-256("CalypsoGallery:CompositeKdf:v1" || u32_be(len(passwordUtf8)) || passwordUtf8 || keyfileMaterial)`
  - Zero intermediate buffers (`passwordUtf8`, `keyfileMaterial`, `compositeInput` after KDF) via `Zeroize` / `Zeroizing`, and pass `compositeInput` as the `password` input to Argon2id.
  - **Pros:** Length-prefixed and domain-separated; identical and trivial to implement across Rust (`sha2` + `argon2`) and Python (`hashlib` + `argon2-cffi`) without KDF library binding caveats.
  - **Cons:** Pre-hashes inputs to 32 bytes before Argon2id (cryptographically sound for 256-bit preimage resistance; minor domain convention to freeze).

- **Option B — Argon2id RFC 9106 Secret (`K`) Parameter:**
  - Pass `keyfileMaterial` as Argon2id's keyed `secret` parameter (`K`) rather than pre-mixing with `passwordUtf8`.
  - **Pros:** Native RFC 9106 separation of password (`P`) and secret key (`K`).
  - **Cons:** Requires verifying cross-implementation `secret` parameter support and byte-exact parity in Python `argon2-cffi` low-level bindings and Rust `argon2 0.6`.

---

### O5 — `.keyx` Format Standard & Arbitrary File Hashing
- **Option A (Recommended) — KeePass 2.x XML v2.0 `.keyx` + Streaming SHA-256 for Arbitrary Files:**
  - Generated `.keyx` files follow the standard KeePass 2.x XML v2.0 `<KeyFile>` schema (32 random CSPRNG bytes hex-encoded + 4-byte SHA-256 verification hash) for broad interoperability and self-verification against corruption.
  - Any other user-selected file (photo, document, binary, etc.) is hashed via streaming `SHA-256` in fixed chunks (e.g., 64 KiB) so large files never cause `OutOfMemoryError`.
  - Optional UX safeguard: enforce/warn on zero-byte files or files exceeding a reasonable streaming safety cap.

- **Option B — Calypso-Specific `.keyx` Format or Extended Legacy Keyfile Compatibility:**
  - Define a Calypso-only binary/JSON keyfile format, or additionally recognize KeePass XML v1.0, raw 32-byte binary keyfiles, and 64-character hex text files.

---

### O6 — Existing Vault Keyfile Management & KDF Re-Wrap Flows
Decisions needed for post-creation maintenance in **Settings → Encrypted Vault**:
- **Password / Keyfile Rotation:** Whether "Change password" supports (a) keeping the current keyfile, (b) rotating to a new keyfile, (c) adding a keyfile to an existing v1 vault (header-only v1 → v2 re-wrap), and (d) removing a keyfile from a v2 vault (header-only v2 → v1 re-wrap).
- **KDF Re-Wrap (`rewrapVaultHeaderWithCurrentKdf`):** When the user adjusts "Targeted vault unlock time" (`BruteForceDialog`), `rewrapVaultHeaderWithCurrentKdf` verifies the credentials and re-wraps `.vault`. For keyfile-protected vaults, define how the keyfile is obtained (use remembered URI if valid, otherwise prompt via keyfile picker alongside the password check).

---

### O7 — Desktop Companion CLI (`tools/calypso-cli/`) Rollout Timing
- **Option A — Same Milestone (Full Parity):**
  - Update `calypso_crypto.py` and `calypso_vault.py` to parse `.vault` v2, support `--keyfile <path>` and an interactive keyfile prompt, parse `.keyx` XML + streaming SHA-256 raw files, and add cross-language golden fixtures in `make_fixtures.py` / `CliFixtureCompatibilityTest`.
- **Option B — Phased Rollout:**
  - Ship Android support first; leave `.vault` v2 unsupported in `calypso_vault.py` (failing loudly with a clear message) until a follow-up CLI milestone. *(Note: Choosing Option B temporarily blocks desktop CLI encryption into keyfile-protected vaults.)*

---

## 4. Affected Components & Modularity Constraints (`AGENTS.md`)

Because several existing vault UI files are already close to their `AGENTS.md` hard line-count ceilings (`VaultSecurityDialog.kt` ~790 lines, `VaultAuthInputHelper.kt` ~745 lines, `ActivityVaultSetup.kt` ~737 lines), new functionality must be isolated in dedicated sibling files rather than inlined:

| Layer | Planned New / Modified Areas | Notes |
| :--- | :--- | :--- |
| **Native Rust (`rust/calypso-argon2/`)** | `vault_format.rs`, `session.rs`, `jni_bridge.rs`, `session_tests.rs` | `.vault` v2 header flags, composite KDF derivation, `ZeroizeOnDrop` hygiene, rebuild Android/desktop `.so` artifacts. |
| **Kotlin Crypto & Biometrics (`helpers/`)** | New `VaultKeyfileParser.kt`, `VaultKeyfileGenerator.kt`, `VaultBootGate.kt`; updates to `NativeVaultSession.kt`, `CryptoManagerHeader.kt`, `CryptoManagerCredentials.kt`, `CryptoManagerBiometrics.kt`, `Config.kt` | `.keyx` XML generation/validation, chunked SHA-256 file hashing, post-reboot policy/crypto enforcement, persistent URI storage (`OFF` by default). |
| **Kotlin UI & Lifecycle (`dialogs/`, `extensions/`, `activities/`)** | New `VaultKeyfilePickerHelper.kt` / `VaultKeyfileSetupDialog.kt`; thin hooks in `ActivityVaultSetup.kt`, `VaultSecurityDialog.kt`, `VaultAuthInputHelper.kt`, `VaultLockActivity.kt`, `SettingsActivityVault.kt`, `SettingsActivityVaultSecurity.kt` | Strict adherence to `AGENTS.md` line ceilings and `VaultSessionManager` SAF suppression/resume rules. |
| **Desktop CLI (`tools/calypso-cli/`)** | `calypso_crypto.py`, `calypso_vault.py`, `calypso_i18n.py`, `test_calypso_vault.py`, `make_fixtures.py` | Remains strictly encrypt-only per `AGENTS.md` §5; mirrors composite KDF and `.keyx`/raw-file parsing if O7 Option A is chosen. |
| **Contract & Unit Tests** | `VaultHeaderFormatTest`, `RustVaultSessionPolicyTest`, `VaultBiometricAndHardeningTest`, `VaultLockPolicyTest`, `CliFixtureCompatibilityTest` | Cross-language `.vault` v1/v2 parity, tamper/wrong-keyfile rejection, post-reboot biometric blocking, and source-text policy contracts. |

---

## 5. Verification Criteria (Once Options Are Selected & Implemented)

Implementation will not be considered complete until all of the following pass:
1. **Rust tests:** `cargo test --manifest-path rust/calypso-argon2/Cargo.toml --locked`
2. **Android JVM unit & contract tests:** `.\gradlew.bat :app:testFossDebugUnitTest`
3. **Static analysis:** `.\gradlew.bat :app:detekt :app:lintFossDebug` (`maxIssues: 0`, no new baselines)
4. **Desktop CLI tests (if O7 Option A):** `py -3.12 -m unittest discover -s tools\calypso-cli -v`
5. **Physical device verification:** Reboot biometric lock/unlock behavior, SAF picker interaction from both `VaultSecurityDialog` and `VaultLockActivity`, USB OTG/microSD keyfile disappearance fallback, and `FGVLTENC` v1 backwards-compatibility.

f# ADR 0012: Vault Keyfile Support (`.keyx` / User-Selected Files) and Post-Reboot Biometric Policy

- **Status:** Accepted (Phase 3 complete; Phase 3.5 keyfile-only amendment implemented 2026-12-12; Phase 4 Desktop CLI parity implemented 2026-12-12 — physical device verification still pending). `O1`–`O7` locked. `O8` decided 2026-12-12 (Option A plus the Phase 3 UX Decision Log in Section 3). **D1 amended 2026-12-12** (see the revised D1 below): keyfile-only vaults are now permitted under the safeguards defined there.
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

### Explicit Non-Goals (Out of Scope for ADR 0012)
- **FIDO2 / Hardware Security Key (`hmac-secret`) Support:** Intentionally deferred to a future release (e.g., `1.4.0` / `2.0.0`). Android FOSS / no-GMS constraints prohibit Google Play Services FIDO SDKs and standard WebAuthn APIs do not expose offline CTAP2 `hmac-secret`; supporting it properly requires raw NFC (`IsoDep`), USB HID (`UsbManager`), CBOR/CTAP2 PIN protocol handling, and desktop HID driver integration. Under **O3 Option B**, `.vault` remains at format v1 with zero schema change for ADR 0012; adding FIDO2 later will cleanly introduce `.vault` v2 (which FIDO2 already needs for `credentialId`/`salt` metadata) via a header-only re-wrap without modifying `FGVLTENC` v1 (`.bin`) media containers.

---

## 2. Confirmed Decisions (Locked In)

The following product and security rules are confirmed and non-negotiable for implementation:

### D1 — Password/PIN Optional Only While a Keyfile Is Included (Keyfile-Only Permitted, Amended 2026-12-12)
- **Original D1 (superseded):** Keyfile-only vaults were not permitted; the mandatory ≥4-character password/PIN was the only guessing barrier, for the reasons recorded in the amendment rationale below. Phase 3 shipped under that rule. This amendment reverses it before Phase 4.
- **Amended rule:** The minimum-4-characters floor applies **only while no keyfile is included in the attempt**. As soon as a keyfile is attached (creation), kept/replaced (password change), or switched on for an unlock/verification attempt, the floor is lifted entirely:
  - **Empty secret (0 characters) = keyfile-only.** Permitted for both the alphanumeric password type and the PIN type (0 digits on the PIN pad). At setup/change, submission of an empty first entry shows a dedicated warning (*"You are continuing without a password…"*, `vault_keyfile_only_warning_*`) **instead of** the weak-password warning; cancelling clears the entry, continuing stores it and asks for the usual confirmation entry.
  - **1–3 characters:** the length toast is lifted while a keyfile is included, but the weak-password warning is **preserved exactly as before** — it is independent of the length gate, and a 1–3 character secret normally evaluates as weak (`VaultPasswordStrength`), so the weak dialog still appears. Without a keyfile the length toast still blocks submission before any weak warning could appear, which is unchanged.
  - **≥4 characters:** existing behaviour is preserved exactly, including the weak-password warning (`VaultPasswordStrength`, meter, PIN/Password tabs at creation).
  - **Without a keyfile:** unchanged — <4 characters is blocked by the length toast, never reaching the weak warning.
- **Plausible deniability on entry screens:** The protection type chosen at creation stays fixed on unlock/verification screens (no tabs added — Phase 3 log point 3 stands). A keyfile-only vault therefore presents the exact same PIN pad or password field as any other vault, and submits an empty secret through the identical flow; nothing on screen reveals that the secret is empty. The keyfile switch is per-attempt only (log point 3), so "empty allowed" is decided by what is actually included in that attempt, never by persisted state (no `hasKeyfile` flag appears anywhere, per `O3-B`).
- **Last-factor guard on removal (removal only, never replacement):**
  - **Settings → Keyfile management → Remove:** if the verified secret is shorter than 4 characters (empty or 1–3), removal is refused before the confirmation dialog with: *"To remove the keyfile, you need a password of at least 4 characters. Update your password to remove the keyfile."* (`vault_keyfile_remove_requires_password_*`). Replacing the keyfile with a newly created or newly picked file is **not** guarded and never shows this message.
  - **Password change with a removal intent:** the new credential is entered with no keyfile included, so the ordinary ≥4 floor applies; a too-short submission shows the same removal-specific message instead of the generic length toast.
  - **Creation-time removal** (deselecting before the vault exists) needs no guard and no message: the floor simply applies again to the not-yet-created vault.
  - **Rationale:** removal is the only transition that can strand a vault password-only below the floor; rotation always ends with a keyfile included, so it can never do that.
- **Reminder rewording (mechanism unchanged):** The 14-day (configurable) reminder keeps measuring manual credential entry — with the composite KDF, success already proves both factors when a keyfile is configured, and now also proves the empty-secret + keyfile combination. Because "password" no longer covers every case, the reminder's user-facing strings (settings row, interval dialog, due/verify/forgot texts, setup note) were reworded from "password" to "credentials" (*"giriş bilgileri"*) in English, Turkish, and the 9 audited blind-test locales. Internal identifiers (`vault_password_reminder_*` keys, `VaultPasswordReminder` functions) are deliberately unchanged.
- **Amended rationale (why the original rejection was lifted):**
  - The original objections (single-factor possession risk, arbitrary-file entropy, state coupling) remain factually true and are accepted as documented tradeoffs rather than refuted: keyfile-only is an explicit opt-in guarded by the dedicated empty-secret warning, and generated `.keyx` files remain the recommended choice (small/arbitrary-file warnings at selection time are unchanged). KeePass/KeePassXC precedent establishes this as a legitimate configuration.
  - The state-coupling objection is resolved structurally, not by warning: validity is evaluated per attempt from the keyfile actually included (`VaultAuthInputHelper.shortSecretAllowed`, wired to `VaultKeyfileAuthHelper.activeKeyfileMaterial()`), and the removal guard makes the invalid password-only-below-the-floor state unreachable through any removal flow.
  - **Not a technical limitation (unchanged):** the composite KDF (**O4-A**) already folds length-prefixed password bytes (length 0 included) together with the 32-byte keyfile material, so Rust and Python derive an empty secret identically; no `.vault` format change is needed (`O3-B` stands).
- **Scope note:** This amendment covers the Android app. Desktop CLI parity for empty secrets (interactive password prompt accepting empty when `-f` is given) landed with **Phase 4** (`O7-A`, 2026-12-12); an empty secret without a keyfile is still rejected by the CLI.

### D2 — Optional Keyfile Location Persistence (Default: `OFF`)
- By default, the app **never** stores or remembers the keyfile path or URI on disk; the user selects the keyfile via the system file picker on each manual unlock.
- Users may optionally opt in to remembering the keyfile location on the current device (e.g., via SAF `takePersistableUriPermission`), accompanied by an explicit **"Forget saved keyfile"** (*"Kaydedilen keyfile'ı unut"*) action and graceful fallback to manual selection if the remembered file is moved, deleted, or on an unmounted external drive.
- **Desktop CLI & CLI Bridge Isolation (Strict Non-Persistence):** Android's CLI Bridge (`Calypso Gallery/CLI/<id>/vault`) must **never** copy the keyfile alongside the exported `vault` header, and the Desktop CLI (`tools/calypso-cli/`) must **never** persist the keyfile path to disk (unlike `last_vault_path`) so two-factor separation is preserved.

### D3 — Biometric Unlock Bypasses Keyfile Directly
- When biometrics are enabled, biometric authentication continues to unwrap `VMK` directly without prompting for the keyfile.
- Enabling biometrics on a keyfile-protected vault must display a transparent, one-time explanation noting that biometric unlock opens the vault on this device without requiring the keyfile.
- **Implementation form (2026-12-12):** No extra dialog and no extra wizard frame. Append one conditional sentence to the existing biometric setup note (`showBiometricPasswordNoteDialog` note parameter, shown before the system prompt in both the creation offer and the Settings enrollment flows): *"Biyometrik açılışta anahtar dosyası istenmez."* The sentence appears only when the resulting vault is keyfile-protected. Rationale: dialog fatigue (**O8**) makes a separate frame likely to be skimmed, and discovery by testing cannot be relied on because many users never lock-and-test after enrollment and those who do may read the bypass as mere convenience rather than a security-model change. The enrollment moment is the only point where declining biometrics to keep keyfile enforcement is a real choice.

### D4 — Post-Reboot Mandatory Password (+ Keyfile) Setting for Biometrics (Default: `ON`)
- Add a configurable toggle under **Settings → Encrypted Vault → Biometrics**:
  *"Require password (and keyfile) after reboot"* (*"Yeniden başlatma sonrası parola (ve keyfile) iste"*).
- **Default value:** `ON` (enabled).
- **Behaviour when `ON`:** After a device reboot, biometric unlock is blocked/hidden until the user unlocks the vault once with their password (and keyfile if configured). Once manually unlocked, biometric unlock operates normally until the next reboot.
- **Behaviour when `OFF`:** Current behavior is preserved (biometrics remain usable immediately after device unlock/reboot, subject to Android Keystore `setUnlockedDeviceRequired(true)` and `AUTH_BIOMETRIC_STRONG`).

---

## 3. Architectural & UX Decisions (`O1`–`O7` Locked, `O8` Deferred to Phase 3)

Decisions `O1` through `O7` are locked for implementation; `O8` (onboarding UI placement) will be finalized at the start of Phase 3:

### O1 — Post-Reboot Biometric Enforcement Mechanism
Because Android kills background app processes under memory pressure, keeping a biometric-decryptable copy strictly in process RAM would fail the requirement that biometrics remain usable *across process restarts until the next reboot*.

- **Option C `[SELECTED]` — Pure StrongBox AES-256-GCM Double-Envelope + Hardware `K_boot` Kill-Switch:**
  - Keeps **100% StrongBox AES-256-GCM** backing (zero RSA / zero StrongBox-to-TEE fallback) while providing **true hardware cryptographic erasure across reboots**, working identically whether or not a keyfile is configured:
    1. **`K_bio` (StrongBox AES-256-GCM, persistent):** `AUTH_BIOMETRIC_STRONG`, `timeout = 0`, `setUnlockedDeviceRequired(true)`, `setInvalidatedByBiometricEnrollment(true)`. Wraps a random 32-byte intermediate secret `S_bio` (`bioKeyBlob`)—never `VMK` directly. `bioKeyBlob` alone reveals zero bits of `VMK`.
    2. **`vmkSealedSbio` (persistent in `SharedPreferences`):** `AES_GCM(HKDF(VMK, "CalypsoGallery:BioSeal:v1"), S_bio)`. Lets manual password (+ optional keyfile) unlock silently recover `S_bio` using `VMK` without prompting for biometrics.
    3. **`K_boot` (per-boot StrongBox AES-256-GCM, non-auth-gated) + `bootVmkBlob`:** On manual unlock, generates/uses `K_boot` and double-wraps `VMK` using `HKDF(S_bio, "CalypsoGallery:BootWrap:v1" || bootCount)` inside `K_boot` (`bootVmkBlob`). Survives normal Android process kills within the same boot session.
  - **Triple-Layer Reboot Purge (when `D4` is `ON`):**
    1. `LOCKED_BOOT_COMPLETED` (Direct Boot, `directBootAware="true"`, reading a Device-Encrypted mirrored `D4` flag): immediately calls `keyStore.deleteEntry(K_boot)`, destroying `K_boot` in StrongBox hardware before the lockscreen is even unlocked.
    2. `BOOT_COMPLETED`: deletes `bootVmkBlob` from `SharedPreferences` (and repeats `K_boot` deletion if needed).
    3. App startup `BOOT_COUNT` mismatch check: OEM-safe fallback that deletes both `K_boot` and `bootVmkBlob` if broadcasts were suppressed.
  - **Controlled Transition for Existing Biometric Enrollments:** New enrollments use this double-envelope by default; existing single-layer `vaultBiometricWrappedBundle` enrollments remain protected by the `BOOT_COUNT` policy gate (`Option A` fallback) until a one-time biometric upgrade/re-enrollment migrates them cleanly.

- **Option A `[LEGACY MIGRATION FALLBACK ONLY]` — `BOOT_COUNT` Policy Gate on Existing StrongBox/TEE AES-256-GCM:**
  - Record `Settings.Global.BOOT_COUNT` in `Config` on manual unlock and block biometric unlock when `BOOT_COUNT` changes.
  - Retained strictly as the transition gate for legacy single-layer biometric enrollments until migrated to Option C.

- **Option B `[REJECTED]` — Cryptographic Reboot Wipe via RSA-OAEP Hybrid Wrapping:**
  - Rejected because StrongBox RSA-2048 support varies across OEMs and frequently falls back to TEE, and requires migrating keys away from AES-256-GCM.

- **Rejected Reference — Option D (RAM-Only Biometric Bundle):**
  - Discarded because Android frequently terminates background app processes, which would violate the "usable until the next reboot" UX goal.

---

### O2 — `VaultLockActivity` + System File Picker (SAF) Lifecycle Coordination
When the user returns from background or screen-off while a vault session is resumable, `VaultLockActivity` gates the session with RAM keys already zeroed (`VaultSessionManager.wipeRamKeysPreservingSession`). If a keyfile is required and not remembered (or remembered file is unreachable):

- **Option A `[SELECTED]` — In-Place SAF Picker with Scoped Suppression:**
  - Launch `ACTION_OPEN_DOCUMENT` directly from `VaultLockActivity` using a scoped suppression flag in `VaultSessionManager` so the transient `onPause`/`onStop` caused by the system file picker does not loop or prematurely expire the resumable lock state.
  - Since `VMK`/`KEK` are already zeroed in Rust memory while `VaultLockActivity` is shown, suppressing re-arm during picker transit introduces zero key-exposure risk and preserves exact photo/video playback resume position.

- **Option B `[REJECTED]` — Exit Resumable Session to `MainActivity`:**
  - Discarded because discarding the resumable session loses the user's current folder or video playback position.

---

### O3 — `.vault` Header Versioning & Keyfile Signaling
- **Option B `[SELECTED]` — KeePassXC-Style Implicit v1 Header (No Keyfile Flag):**
  - Keep `.vault` byte layout completely unchanged at `version = 1` (`FGVLT`, zero v2 `flags` byte) and fold the keyfile directly into the composite KDF input (`O4-A`) without signaling.
  - **Plausible Deniability Contract:** When `D2` is `OFF`, neither `.vault` nor disk state (`Config`/preferences) may store any `hasKeyfile` boolean or path/URI, preserving 100% plausible deniability (matching KeePassXC's model).
  - **Unlock UX & Error Handling:** Unlock screens display a subtle, unobtrusive optional keyfile trigger/icon (like KeePassDX/KeePassXC) that password-only users can ignore; wrong/missing keyfile fails Argon2id with a generic credential error (*"Wrong password or keyfile"*).
  - **CLI Strictness:** Even while keeping `version = 1`, `tools/calypso-cli/calypso_crypto.py` must tighten its current unvalidated `take(1)` skip on the version byte to explicitly enforce `version == 1`.

- **Option A `[REJECTED]` — `.vault` Format v2 with Explicit `flags` Byte:**
  - Rejected in favor of plausible deniability under Option B.

- **Option C `[REJECTED]` — `protectionType` High-Bit Flag (`0x80`) in v1 Header:**
  - Rejected because it exposes keyfile usage without offering v2 extensibility.

---

### O4 — Composite Key Derivation Construction (Password + Keyfile → Argon2id)
- **Option A `[SELECTED]` — Domain-Separated SHA-256 Pre-Mix Before Argon2id:**
  - Normalize the keyfile to 32-byte key material (`keyfileMaterial`), then compute:
    `compositeInput = SHA-256("CalypsoGallery:CompositeKdf:v1" || u32_be(len(passwordUtf8)) || passwordUtf8 || keyfileMaterial)`
  - Zero intermediate buffers (`passwordUtf8`, `keyfileMaterial`, `compositeInput` after KDF) via `Zeroize` / `Zeroizing`, and pass `compositeInput` as the `password` input to Argon2id.
  - **Pros:** Length-prefixed and domain-separated; identical and trivial to implement across Rust (`sha2` + `argon2`) and Python (`hashlib` + `argon2-cffi`) without KDF library binding caveats.

- **Option B `[REJECTED]` — Argon2id RFC 9106 Secret (`K`) Parameter:**
  - Rejected due to higher cross-language binding/FFI parity risk between Python `argon2-cffi` and Rust `argon2`.

---

### O5 — `.keyx` Format Standard & Arbitrary File Hashing
- **Option A `[SELECTED]` — KeePass 2.x XML v2.0 `.keyx` + Streaming SHA-256 for Arbitrary Files:**
  - Generated `.keyx` files follow the standard KeePass 2.x XML v2.0 `<KeyFile>` schema (`<KeyFile><Meta><Version>2.0</Version></Meta><Key><Data Hash="...">HEX</Data></Key></KeyFile>`) with 32 random CSPRNG bytes hex-encoded + 4-byte SHA-256 verification hash for broad interoperability and self-verification against corruption:
    - Strip whitespace inside `<Data>` before hex-decoding to 32 raw bytes.
    - When the `Hash` attribute is present, verify `SHA-256(key_bytes)[:4]` (uppercase hex) **before** running Argon2id so corrupted `.keyx` files fail fast.
    - Enforce a strict size ceiling (e.g., `64 KiB`) when parsing `.keyx` XML files (distinct from streaming chunked `SHA-256` for arbitrary non-XML files).
    - In the Python CLI, parse XML using stdlib `xml.etree.ElementTree` (does not expand external entities and avoids new `pip` dependencies).
  - Any other user-selected file (photo, document, binary, etc.) is hashed via streaming `SHA-256` in fixed chunks (e.g., 64 KiB) so large files never cause `OutOfMemoryError`.
  - Optional UX safeguard: enforce/warn on zero-byte files or files exceeding a reasonable streaming safety cap.

- **Option B `[REJECTED]` — Calypso-Specific `.keyx` Format or Extended Legacy Keyfile Compatibility:**
  - Rejected to keep parser surface minimal and directly interoperable with KeePass 2.x / KeePassXC `.keyx` files.

---

### O6 — Existing Vault Keyfile Management & KDF Re-Wrap Flows
- **Option A `[SELECTED]` — Full Management in Settings (Plausible-Deniability Safe):**
  - Under **Settings → Encrypted Vault**, users can: (a) keep the current keyfile during password change, (b) add a keyfile to an existing password-only vault via header-only `.vault` v1 re-wrap, (c) rotate to a new keyfile, and (d) remove a keyfile via header-only `.vault` v1 re-wrap.
  - **Plausible-Deniability Alignment (`O3 Option B`):** Never persist a `hasKeyfile` boolean on disk. When verifying current credentials for password/keyfile changes or **`rewrapVaultHeaderWithCurrentKdf`** (`BruteForceDialog`), automatically use the remembered URI if `D2 = ON` and valid, or expose a subtle optional keyfile selector alongside the password input if `D2 = OFF`.

- **Option B `[REJECTED]` — Limited Management (Setup-Only):**
  - Rejected because existing vault owners must be able to add, rotate, or remove a keyfile without recreating their vault.

---

### O7 — Desktop Companion CLI (`tools/calypso-cli/`) Rollout Timing
- **Option A `[SELECTED]` — Same Milestone (Full Parity):**
  - Update `calypso_crypto.py`, `calypso_workflow.py`, and `calypso_vault.py` to parse `.vault` v1 with explicit `version == 1` validation (fixing the current unvalidated `take(1)`), support `-f` / `--keyfile <path>` (do not use `-k`, which is already bound to `--vault`), parse `.keyx` XML + streaming SHA-256 raw files, and re-export new public/test-referenced helpers (`parse_keyx_file`, `derive_composite_secret`, etc.) on the `calypso_vault` namespace per `AGENTS.md`.
  - In `calypso_crypto.py`, update `unwrap_vault_keys(data, secret, keyfile_material=None)` to compose the composite secret when `keyfile_material` is provided, and zero `keyfile_material` and intermediate `composite_secret` `bytearray` buffers in `finally` blocks.
  - In `calypso_workflow.py` (`unlock_master_key_with_path`), since `.vault` v1 carries no keyfile flag (`O3 Option B`), optionally prompt *"Keyfile path (optional, press Enter to skip)"* when `--keyfile` is omitted (and if authentication fails without `-f`, remind the user that a keyfile may be required via `-f`/`--keyfile`), run `is_cloud_synced_path(keyfile_path)` to emit `cloud_sync_warning` if inside a cloud-synced folder (OneDrive/iCloud/Dropbox), and **never** persist the keyfile path to disk.
  - Add cross-language golden test vectors (fixed password + sample `.keyx` + fixed salt → identical `VMK`/`KEK`) across Rust (`session_tests.rs`) and Python (`test_calypso_vault.py`, `make_fixtures.py`), plus positive/negative tests for wrong `.keyx`, missing `.keyx`, corrupted `Hash` attribute, and keyfile-less `FGVLT` v1 backward compatibility.

- **Option B `[REJECTED]` — Phased Rollout:**
  - Rejected because desktop CLI users with keyfile-protected vaults need full parity in the same milestone.

---

### O8 — Keyfile Onboarding & UI Placement `[SELECTED — Option A, with Phase 3 UX Decision Log below]`
Existing vault creation already walks the user through 5 sequential screens (`VaultChoiceDialog` location → `VaultSecurityDialog` password/PIN → 3a `showVaultPasswordSavedDialog` → 3b `VaultBiometricOfferDialog` → 3c `showVaultPullTutorialDialog`). Adding another mandatory post-password modal step risks "Next/Skip" fatigue and causes users to skim past the irreversible keyfile loss warning.

- **Option A (Recommended) — Settings-First + Single-Line Optional Row in `VaultSecurityDialog`:**
  - Add **no** new wizard popup/modal step (`3a → 3b → 3c` remain unchanged).
  - During vault creation in `VaultSecurityDialog`, display a subtle single-line optional row below password confirmation (default: `None` / collapsed, e.g., *"Keyfile (Optional): None ›"*). Average users bypass it with zero extra dialogs; advanced users tap it to select an existing file or create a `.keyx`, and the explicit permanent-data-loss warning is shown **only** when opting in.
  - Full post-creation management (add to an existing password-only vault via header-only `.vault` v1 re-wrap, rotate, remove via `.vault` v1 re-wrap, forget saved URI) lives under **Settings → Encrypted Vault → Security**.

- **Option B — Strictly Settings-Only (Zero Setup Flow Changes):**
  - Do not modify `VaultSecurityDialog` or initial vault creation screens; keyfile is configured exclusively post-creation under **Settings → Encrypted Vault → Security** (`.vault` v1 header re-wrap).
  - Optionally include a single-sentence non-intrusive hint inside existing screen `3a` (`showVaultPasswordSavedDialog`) without adding a new dialog.
  - **Pros:** Zero growth to near-ceiling `VaultSecurityDialog.kt` (~790 lines); zero onboarding clutter.
  - **Cons:** Security-focused users do not see keyfile support during initial vault creation and must open Settings afterward.

- **Rejected Reference — Option C (Extra Mandatory Post-Password Wizard Dialog):**
  - Discarded because a 6th sequential screen causes dialog fatigue and risks users blindly dismissing the critical keyfile data-loss warning.

#### Phase 3 UX Decision Log (2026-12-12) — Canonical Summary for Future Sessions

This log records the concrete UI decisions taken in the pre-Phase-3 design session. It is the authoritative record for future implementation sessions. Desktop HTML mockups (`vault_keyfile_o8_mockup.html`, `vault_keyfile_phase3_texts.html`, `vault_keyfile_toggle_mockup.html`, `vault_unlock_toggle_simulation.html`) are design references only and are not committed. If a mockup and this log disagree, this log wins.

1. **Creation card:** Option A applies. The keyfile card sits under the brute-force card. With no file selected it is a single centered title line and the card shrinks to fit content. With a file selected it grows by one location line. The location line uses the normal text color, not the theme primary. The primary stays reserved for the brute-force value token.
2. **Creation modal states:** With no file selected the modal shows the full D1 data-loss warning plus create and pick actions. With a file attached it becomes a management variant with a current-file info box, replacement actions labelled "instead", and removal separated at the bottom. Removal at creation time needs no confirmation because the vault does not exist yet and nothing is wrapped yet.
3. **Unlock factor switch:** Unlock and verification screens show a keyfile factor row on every attempt, regardless of vault composition. The row uses the same pill rectangle design as the biometric button (surface fill, border, 24dp corners, 48dp height, full width) with the switch embedded at the right edge. The row body selects or changes the file. The switch includes or excludes the file for this attempt only. A selected-but-excluded file stays visible in muted secondary color. Turning the switch on without a file opens the picker and snaps back off on cancel. A remembered location (D2) starts the switch on. The switchless pill-toggle alternative was evaluated and rejected because exclusion and the retained state were less discoverable. No new string is needed for the switch. Vault type has no tabs on unlock screens, so PIN and password-simulations are separate fixed-type screens.
4. **No switch outside unlock:** Creation, password change, and Settings management keep card-plus-modal controls. The switch is an ephemeral per-attempt control, so it belongs only where per-attempt inclusion is the question.
5. **Password change:** The keyfile card shows the current file location when the first verification used a keyfile. It shows no special status sentence. Keeping the current file is the default inside the modal. Replacement and removal intents apply only when the new password is confirmed and the header is re-wrapped. Abandoning the flow leaves existing credentials untouched. The same-password rejection must compare composite secrets rather than password strings alone, because the same password string with a rotated or removed keyfile is a different credential.
6. **Settings entry gate:** Tapping the static Settings row first requires manual credential verification with the password or PIN plus the current keyfile when one is configured. Biometrics must not satisfy this gate (`allowBiometrics = false`). Rationale: vault-wide security changes already require re-verification even while the vault is unlocked, a re-wrap needs proof of the current composite credential, and a biometric holder must not be able to remove the very factor that biometrics bypass. The row label and subtitle stay static and never encode keyfile state (plausible deniability, O3-B).
7. **Removal confirmation:** Normal confirmation dialog only. No countdown timer and no "I accept" checkbox. Rationale: the 10-second `DeleteSecretsDialog` pattern is reserved for irreversible destruction such as EMPTY vault or archive. Keyfile removal destroys no data and is reversible by re-adding a keyfile, and the path to it already crosses the Settings gate, the management modal, a separated remove action, and the confirmation dialog. A timer adds waiting without adding comprehension.
8. **Forget location equals unchecking:** There is no separate forget button. Unchecking "Konumu hatırla" inside management forgets the saved location. Unchecking at selection time only prevents storing the new selection and never deletes an existing saved location. Persistence is deferred: checking the box alone writes nothing, and the URI is stored only after a selection succeeds and the vault unlock or creation using it succeeds. A cancelled flow therefore creates no stored path. The same deferral applies in reverse inside management. Unchecking there does not revoke the permission or delete the stored location until the management change is confirmed. Cancelling restores the prior state. Re-checking an already saved location therefore needs no new selection because nothing was revoked yet. The management modal therefore exposes explicit Cancel and Done actions for the remember toggle. Accidental toggles stay pending until Done and can be withdrawn by toggling back or by cancelling. No permission is revoked and no location is written before Done. This boundary is a deliberate security and correctness choice rather than a technical constraint. A selected URI could technically be persisted immediately. Deferral also prevents a wrong file picked during a failed unlock attempt from becoming the remembered location.
9. **No secure erase for forgotten locations:** There is no file to wipe. The target is the user's own keyfile and must never be wiped or deleted by a forget action. Forgetting means releasing the persistable URI permission when present and removing the preference entry. Key material itself is never stored. The stored value is only a location string in app-private preferences.
10. **D1 warning color:** Do not use the theme primary for the data-loss warning box. Use the fixed danger pair adapted to background luminance as in `SettingsCardUi.dangerColor()` (dark `#F87171`, light `#DC2626`). Background is the danger color blended into the surface at 12 percent. Border is the blend at 30 percent. Title and icon use the danger color. Body text always uses the theme text color. Rationale: preset primaries are near-monochrome in Dark and Light, so a primary blend would make the warning nearly invisible there, and a custom primary would change the warning hue arbitrarily.
11. **Remember-location labeling:** Selection-time checkbox label is "Anahtar dosyası konumunu hatırla" with no subtext and unchecked by default. Management checkbox label is the shorter "Konumu hatırla" and starts checked when a location is saved. Every remember checkbox carries an info button at the far right end of its row, spatially separated from the checkbox, with a 36dp target. The info button toggles the security note inline without opening a dialog and without toggling the checkbox.
12. **Reminder interaction:** No mechanism change is required. The 14-day password reminder already verifies through a real manual unlock with biometrics disabled, and the clock resets only on success. With the composite KDF, success on a keyfile-protected vault inherently requires the correct keyfile as well, so the reminder measures both factors. The factor switch row must therefore be present in the reminder verification rendering of the same unlock dialog. *(Amended by Phase 3.5: user-facing reminder wording changed from "password" to "credentials" — see revised D1 — and an empty secret with the keyfile switched on now verifies successfully.)*
13. **Visual language rules:** No emoji anywhere. Icons are vector SVGs. Hint text is plain non-clickable text, never card-styled. The current-file info box uses a key icon instead of a checkmark so it never duplicates the checkbox tick. The D3 sentence form is defined in the D3 bullet above. *(Superseded in part by point 14: keyfile-only mode is no longer deferred.)*
14. **Keyfile-only (Phase 3.5, 2026-12-12):** The Phase 3 log above stands except for the D1 amendment (revised D1 bullet). Concretely: the ≥4 floor is lifted per attempt while a keyfile is included (`VaultAuthInputHelper.isSecretLengthAllowed`); at setup/change the empty first entry shows the dedicated no-password warning instead of the weak warning, while every non-empty weak secret (1–3 characters included) keeps the existing weak warning; the empty confirmation step keys off nullness of the first-step secret, not its length; unlock screens keep the creation-chosen fixed type (no tabs) and submit an empty secret through the normal flow; the Settings removal path refuses with `vault_keyfile_remove_requires_password_*` when the verified secret is <4 characters, replacement is never refused, and a removal intent during password change reuses the same message in place of the generic length toast. Reminder strings now say "credentials" (*"giriş bilgileri"*) in `values`, `values-tr`, and the 9 audited locales; internal identifiers keep their historical `password` names.

**Phase 3 string inventory (43 new Turkish strings for `strings.xml`):**

| Key | Turkish text |
| :--- | :--- |
| `vault_keyfile_title` | Anahtar dosyası |
| `vault_keyfile_setup_title` | Anahtar dosya koruması |
| `vault_keyfile_loss_warning_title` | Kalıcı Veri Kaybı Uyarısı |
| `vault_keyfile_loss_warning_body` | Anahtar dosya silinir, kaybolur veya değiştirilirse kasa parolanızı bilseniz dahi dosyalarınıza bir daha erişemezsiniz. Dosyayı mutlaka yedekleyin. |
| `vault_keyfile_create_title` | Yeni .keyx anahtar dosyası oluştur (Önerilen) |
| `vault_keyfile_create_sub` | KeePass 2.x uyumlu 256-bit rastgele anahtar — konumu siz seçersiniz (Farklı Kaydet) |
| `vault_keyfile_pick_title` | Mevcut bir dosya seç (.keyx veya rastgele dosya) |
| `vault_keyfile_pick_sub` | Dahili depolama, microSD veya USB OTG üzerinden seçin (0 byte dosyalar reddedilir) |
| `vault_keyfile_remember_all` | Anahtar dosyası konumunu hatırla |
| `vault_keyfile_remember_short` | Konumu hatırla |
| `vault_keyfile_remember_security_note` | Konum kaydedilirse anahtar dosyası kullandığınız başkaları tarafından görülebilir. Gizlemek isterseniz kapalı tutun. |
| `vault_keyfile_selected_title` | Anahtar dosya seçili |
| `vault_keyfile_selected_note_create` | Bu dosya, kasa oluşturulurken kullanılacak. |
| `vault_keyfile_replace_create_title` | Bunun yerine yeni .keyx anahtar dosyası oluştur |
| `vault_keyfile_replace_pick_title` | Bunun yerine mevcut bir dosya seç |
| `vault_keyfile_replace_sub` | Mevcut anahtar dosyanın yerine geçer |
| `vault_keyfile_remove_title` | Anahtar dosyayı kaldır |
| `vault_keyfile_remove_sub_create` | Kasa yalnızca parola/PIN ile korunacak |
| `vault_keyfile_remove_sub_change` | Yeni parolanızla birlikte uygulanır. Vazgeçerseniz mevcut koruma aynen kalır |
| `vault_keyfile_remove_sub_settings` | Onaylanırsa kasa yalnızca parola/PIN ile açılır |
| `vault_keyfile_unlock_hint` | Kasanız anahtar dosyası ile korunuyorsa dosyayı seçin. |
| `vault_keyfile_remembered_unreachable` | Kaydedilen anahtar dosyasına ulaşılamadı |
| `vault_wrong_password_or_keyfile` | Parola veya anahtar dosyası hatalı |
| `vault_wrong_pin_or_keyfile` | PIN veya anahtar dosyası hatalı |
| `vault_keyfile_change_keep_title` | Mevcut dosyayı koru (varsayılan) |
| `vault_keyfile_change_keep_sub` | Mevcut anahtar dosyası yeni parolayla kullanılmaya devam edecek |
| `vault_keyfile_settings_subtitle` | İsteğe bağlı ikinci faktör |
| `vault_keyfile_add_title` | Anahtar dosyası ekle |
| `vault_keyfile_manage_title` | Anahtar dosyası yönetimi |
| `vault_keyfile_verified_with_current` | Mevcut anahtar dosya ile doğrulandı |
| `vault_keyfile_remove_confirm_title` | Anahtar dosyası kaldırılsın mı? |
| `vault_keyfile_remove_confirm_body` | Kasa artık yalnızca parola/PIN ile açılacak. Bu değişiklikten sonra anahtar dosyası gerekmez. |
| `vault_keyfile_remove_confirm_action` | Kaldır |
| `vault_keyfile_updated_success` | Kasa anahtar dosyası ayarı güncellendi |
| `vault_keyfile_forget_location_done` | Kaydedilen anahtar dosyası konumu unutuldu |
| `vault_keyfile_biometric_bypass_note` | Biyometrik açılışta anahtar dosyası istenmez. |
| `vault_keyfile_small_title` | Küçük dosya seçildi (%1$d byte) |
| `vault_keyfile_small_body` | Bu dosya çok küçük (%1$d byte) ve yeterli rastgelelik içermeyebilir. Kasa güvenliğinizi zayıflatmasa da ikinci faktör koruması zayıf kalabilir. En yüksek güvenlik için yeni bir .keyx dosyası oluşturmanız önerilir. |
| `vault_keyfile_small_continue` | Yine de devam et |
| `vault_keyfile_read_error_title` | Anahtar dosyası kullanılamadı |
| `vault_keyfile_empty_file_body` | Dosya boş (0 byte). Anahtar dosyası olarak kullanılamaz. |
| `vault_keyfile_parse_error_body` | Dosya okunamadı veya bozuk bir anahtar dosyası. Başka bir dosya seçin. |
| `vault_keyfile_change_removed_note` | Anahtar dosyası kaldırıldı. Kasa artık yalnızca parola ile açılacak. |
| `vault_keyfile_only_warning_title` | Parola olmadan devam ediliyor |
| `vault_keyfile_only_warning_body` | Parola olmadan devam ediyorsunuz. Kasa yalnızca anahtar dosyası ile korunacak. Anahtar dosyası kaybolur veya değiştirilirse kasa kurtarılamaz. Parola olmadan devam etmek istiyor musunuz? |
| `vault_keyfile_remove_requires_password_title` | Anahtar dosyası kaldırılamıyor |
| `vault_keyfile_remove_requires_password_body` | Anahtar dosyasını kaldırmak için en az 4 karakterli bir parolaya sahip olmanız gerekir. Anahtar dosyasını kaldırmak için parolanızı güncelleyin. |

**Phase 3.5 string changes:** the 4 keys above were added to the same 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). In the same locales, the 10 `vault_password_reminder_*` user-facing strings were reworded from "password" to "credentials". The keyfile FAQ (`faq_keyfile_security_*`) opening and final bullet were updated in the same 11 audited locales (a password is now documented as optional with a keyfile, while removal still requires ≥4 characters).

**Follow-up wording correction (2026-12-12):** since Phase 3.5 a keyfile may be the only credential, so texts that framed it as a mere "second factor" or assumed a password exists were reworded in the same 11 locales: `vault_keyfile_small_body` now warns that a predictable keyfile gives weak protection — especially on its own — instead of claiming vault encryption is unaffected; the FAQ opening calls the keyfile an optional extra credential usable alone or with a password/PIN; `vault_password_saved_*`, `vault_biometric_offer_message`, `vault_biometric_setup_password_note`, and `require_password_after_reboot` now say "credentials" (*"giriş bilgileri"*); `vault_keyfile_loss_warning_body` no longer presupposes a known password; and `vault_keyfile_change_removed_note` says "password/PIN only". The "two-factor authentication" in the FAQ cloud-backup bullet refers to the cloud account, not the keyfile, and is unchanged. At setup/change an accepted empty (keyfile-only) entry now commits directly after the dedicated warning — the repeat entry is skipped because there is nothing to repeat; all non-empty secrets keep the confirmation step.

---

## 4. Affected Components & Modularity Constraints (`AGENTS.md`)

Because several existing vault UI files are already close to their `AGENTS.md` hard line-count ceilings (`VaultSecurityDialog.kt` ~790 lines, `VaultAuthInputHelper.kt` ~745 lines, `ActivityVaultSetup.kt` ~737 lines), new functionality must be isolated in dedicated sibling files rather than inlined:

| Layer | Planned New / Modified Areas | Notes |
| :--- | :--- | :--- |
| **Native Rust (`rust/calypso-argon2/`)** | `session.rs`, `jni_bridge.rs`, `session_tests.rs` (`vault_format.rs` unchanged) | `.vault` remains v1 (no header layout change per `O3-B`); optional 32-byte keyfile composite KDF (`O4-A`), `ZeroizeOnDrop` hygiene, rebuild Android/desktop `.so` artifacts. |
| **Kotlin Crypto & Biometrics (`helpers/`)** | New `VaultKeyfileParser.kt`, `VaultKeyfileGenerator.kt`, `VaultBootGate.kt`, `VaultBootReceiver.kt`; updates to `NativeVaultSession.kt`, `CryptoManagerHeader.kt`, `CryptoManagerCredentials.kt`, `CryptoManagerBiometrics.kt`, `Config.kt`, `AndroidManifest.xml` | `.keyx` XML generation/validation, chunked SHA-256 file hashing, StrongBox AES-256-GCM double-envelope + `K_boot` kill-switch (`directBootAware="true"`, DE-mirrored `D4` flag, legacy `BOOT_COUNT` transition gate), persistent URI storage (`OFF` by default, zero `hasKeyfile` disk flag). |
| **Kotlin UI & Lifecycle (`dialogs/`, `extensions/`, `activities/`)** | New `VaultKeyfilePickerHelper.kt` / `VaultKeyfileSetupDialog.kt`; thin hooks in `ActivityVaultSetup.kt`, `VaultSecurityDialog.kt` (per `O8`), `VaultAuthInputHelper.kt`, `VaultLockActivity.kt` (per `O2-A`), `SettingsActivityVault.kt`, `SettingsActivityVaultSecurity.kt` (per `O6-A`) | Strict adherence to `AGENTS.md` line ceilings, `VaultSessionManager` SAF suppression/resume rules, and subtle optional keyfile control on unlock/re-wrap UI. |
| **Desktop CLI (`tools/calypso-cli/`)** | `calypso_crypto.py`, `calypso_workflow.py`, `calypso_vault.py`, `calypso_i18n.py`, `test_calypso_vault.py`, `make_fixtures.py` | Remains strictly encrypt-only per `AGENTS.md` §5; mirrors composite KDF (`O4-A`), `.vault` v1 (`version == 1` explicit check per `O3-B`), `.keyx`/raw-file parsing, `-f`/`--keyfile`, `calypso_vault` namespace re-exports, `is_cloud_synced_path` warning, `bytearray` zeroization, and strict non-persistence of keyfile paths. |
| **Contract & Unit Tests** | `VaultBootGateTest`, `VaultHeaderFormatTest`, `RustVaultSessionPolicyTest`, `VaultBiometricAndHardeningTest`, `VaultLockPolicyTest`, `CliFixtureCompatibilityTest` | Cross-language password-only v1 vs password+keyfile v1 golden vector parity (`session_tests.rs` + `test_calypso_vault.py` / `make_fixtures.py`), corrupted `Hash` / missing keyfile / wrong-keyfile rejection, post-reboot `K_boot` / `BOOT_COUNT` blocking, and source-text policy contracts. |

---

## 5. Phased Implementation Plan (Session-by-Session Playbook)

**Operating rule for future sessions:** Implement **one phase per session** (or resume from the next `Pending` phase when the user asks to continue with a specific phase). Write and execute that phase's tests and static checks **within the same phase**—never defer tests to the end—and update the **Phase Status Tracker** table below upon completion.

### Phase Status Tracker

| Phase | Scope | Prerequisites | Status |
| :--- | :--- | :--- | :--- |
| **Phase 0** | Lock open decisions (`O1`–`O7` locked; `O8` deferred to Phase 3) & set ADR Status to `Accepted` | None | `Done` |
| **Phase 1** | Rust native core (`rust/calypso-argon2`) composite KDF (`.vault` v1 unchanged per `O3-B`) | Phase 0 | `Done` |
| **Phase 2** | Post-reboot biometric policy (`D4` / `O1-C` StrongBox double-envelope + `K_boot`, independent of keyfile UI) | Phase 0 | `Done` |
| **Phase 3** | Decide `O8`, then Android keyfile core, UI (`O8`), SAF lifecycle (`O2-A`), Settings (`O6-A`) | Phase 0, Phase 1 | `Done` |
| **Phase 3.5** | Keyfile-only amendment (revised `D1`): lift the ≥4 floor while a keyfile is included, empty-secret warning, removal last-factor guard, reminder rewording to "credentials" | Phase 3 | `Done` |
| **Phase 4** | Desktop CLI (`tools/calypso-cli/`), cross-platform parity & device verification | Phase 1, Phase 3 | `Implemented — device verification pending` |

---

### Phase 0 — Lock Architectural & UX Decisions
- **Goal:** Finalize core architectural decisions (`O1`–`O7`) with the user (with `O8` explicitly deferred to the start of Phase 3), set `- **Status:**` to `Accepted`, and mark Phase 0 `Done` in the tracker above.
- **Files / Scope:** `docs/adr/0012-vault-keyfile-and-post-reboot-biometric-policy.md`.
- **Exit Gate:** `O1`–`O7` locked; `O8` scheduled for Phase 3; Phase 0 marked `Done`.

### Phase 1 — Rust Native Core & Composite KDF (`.vault` v1)
- **Goal:** Implement composite KDF derivation (`O4-A`) in `rust/calypso-argon2` while keeping `.vault` format v1 (`O3-B`), `FGVLTENC` v1 media containers, and `VaultSession` (`VMK`/`KEK`) isolation untouched.
- **Files / Scope:** `session.rs`, `jni_bridge.rs`, `session_tests.rs` (accept optional 32-byte keyfile material over JNI/session APIs, compute domain-separated `SHA-256` composite pre-mix when provided while preserving legacy password-only Argon2id input when omitted, `Zeroize`/`Zeroizing` cleanup on all intermediate buffers, rebuild Android/desktop `.so` artifacts if applicable).
- **Exit Gate (Required Tests & Checks):**
  - `cargo test --manifest-path rust/calypso-argon2/Cargo.toml --locked` passes.
  - Tests cover `.vault` v1 password-only backward compatibility, `.vault` v1 + keyfile golden vector parity, and wrong/missing keyfile rejection.

### Phase 2 — Post-Reboot Biometric Policy (`D4` / `O1-C`)
- **Goal:** Enforce one manual unlock after device reboot before biometric unlock becomes available, using the pure StrongBox AES-256-GCM double-envelope + hardware `K_boot` kill-switch (`O1-C`) controlled by the default-`ON` Settings toggle (independent of keyfile UI).
- **Files / Scope:**
  - New `VaultBootGate.kt` and `VaultBootReceiver.kt` (`android:directBootAware="true"`, reading a Device-Encrypted mirrored `D4` flag, purging `K_boot` on `LOCKED_BOOT_COMPLETED`, purging `bootVmkBlob` + `K_boot` on `BOOT_COMPLETED`, and checking `BOOT_COUNT` mismatch on app startup).
  - Updates to `Config.kt`, `CryptoManagerBiometrics.kt` (double-envelope `K_bio` → `S_bio` + `vmkSealedSbio` + `K_boot`/`bootVmkBlob` for new enrollments; controlled `BOOT_COUNT` gate + one-time migration for legacy single-layer enrollments), `SettingsActivityVaultSecurity.kt` (*"Require password (and keyfile) after reboot"* toggle, default `ON`), `AndroidManifest.xml`, and strings/translations.
- **Exit Gate (Required Tests & Checks):**
  - New `VaultBootGateTest` + updated `VaultBiometricAndHardeningTest` pass.
  - `.\gradlew.bat :app:testFossDebugUnitTest :app:detekt :app:lintFossDebug` passes (`maxIssues: 0`, no new baselines).

### Phase 3 — Android Keyfile Core, UI (`O8`), SAF Lifecycle (`O2-A`) & Settings (`O6-A`)
- **Goal:** **First action in Phase 3: confirm `O8` (Option A vs Option B) with the user before modifying setup UI.** Then add `.keyx` XML parsing/generation, chunked arbitrary-file hashing, Android unlock/setup/settings keyfile flows (preserving plausible deniability per `O3-B`), optional `OFF`-by-default SAF URI persistence, and strict CLI Bridge isolation.
- **Files / Scope:**
  - New `VaultKeyfileParser.kt` (KeePass v2.0 XML with `64 KiB` cap & pre-Argon2id `Hash` verification + 64 KiB chunked streaming `SHA-256` for arbitrary files), `VaultKeyfileGenerator.kt`, `VaultKeyfilePickerHelper.kt` / `VaultKeyfileSetupDialog.kt`.
  - Updates to `NativeVaultSession.kt`, `CryptoManagerHeader.kt`, `CryptoManagerCredentials.kt`, `Config.kt` (SAF persistence `OFF` by default + *"Forget saved keyfile"*, zero `hasKeyfile` disk flag), CLI Bridge export exclusion (never copy keyfiles next to `vault`).
  - Thin hooks respecting `AGENTS.md` line ceilings in `VaultSecurityDialog.kt` (per chosen `O8`), `VaultAuthInputHelper.kt` (subtle optional keyfile trigger), `VaultLockActivity.kt` (in-place SAF picker with scoped suppression per `O2-A`), `SettingsActivityVault*.kt` (full management + `BruteForceDialog` KDF re-wrap per `O6-A`), and `D3` one-time biometric bypass notice.
- **Exit Gate (Required Tests & Checks):**
  - Full JVM unit & source-text contract tests (`VaultHeaderFormatTest`, `RustVaultSessionPolicyTest`, `VaultLockPolicyTest`, etc.) pass.
  - `.\gradlew.bat :app:testFossDebugUnitTest :app:detekt :app:lintFossDebug` passes (`maxIssues: 0`, no new baselines).
  - Verify all touched files remain within `AGENTS.md` soft/hard line ceilings.

### Phase 3.5 — Keyfile-Only Amendment (Revised `D1`, Android)
- **Goal:** Permit keyfile-only vaults on Android before Phase 4: lift the 4-character floor per attempt while a keyfile is included, warn specifically on an empty secret, guard keyfile removal with the last-factor rule, and reword reminder text to "credentials". No `.vault` format change (`O3-B`), no Rust/Python change (the composite KDF already accepts a zero-length secret).
- **Files / Scope:** new `VaultCredentialPolicy.kt` (pure policy functions `isSecretLengthAllowed` / `canRemoveKeyfile` / `shouldShowWeakSecretWarning`, kept out of the near-ceiling `VaultAuthInputHelper.kt` per `AGENTS.md` splitting rules); `VaultAuthInputHelper.kt` (per-attempt `shortSecretAllowed` predicate + blocked-message override); thin wiring in `VaultSecurityDialog.kt` (predicate + removal message, null-based first-step tracking, empty-secret warning in place of the weak warning), `VaultLockActivity.kt` (predicate), `SettingsActivityVaultKeyfile.kt` (removal guard before the confirmation dialog); 4 new `vault_keyfile_*` strings, 10 reworded `vault_password_reminder_*` strings, and the `faq_keyfile_security_text` opening/final bullet across the 11 audited locales; this ADR.
- **Exit Gate (Required Tests & Checks):**
  - New `VaultKeyfileOnlyPolicyTest` unit tests for the pure policy functions plus source-text contracts for the wiring, the empty-first-step fix, and the removal guard (replacement path unguarded).
  - `.\gradlew.bat :app:testFossDebugUnitTest :app:detekt :app:lintFossDebug` passes (`maxIssues: 0`, no new baselines).
  - Physical-device spot check deferred to Phase 4 verification (creation → empty-secret + keyfile vault → unlock with switch on/off; removal refusal; rotation from an empty secret).

### Phase 4 — Desktop CLI Parity (`O7-A`) & Physical Device Verification
- **Goal:** Bring `tools/calypso-cli/` to full parity under `O3-B` + `O7-A`, verify cross-language fixtures, and complete on-device hardware/lifecycle checks.
- **Files / Scope:** `tools/calypso-cli/` (`calypso_crypto.py` explicit `version == 1` validation + `bytearray` zeroization, `calypso_workflow.py` optional interactive keyfile prompt / helpful failure hint when `-f` omitted + `is_cloud_synced_path` warning + strict non-persistence, `calypso_vault.py` `-f`/`--keyfile` + namespace re-exports, `calypso_i18n.py`, `make_fixtures.py`, `test_calypso_vault.py`), and Android `CliFixtureCompatibilityTest`.
- **Exit Gate (Required Tests & Checks):**
  - `py -3.12 -m py_compile tools\calypso-cli\calypso_*.py tools\calypso-cli\test_*.py tools\calypso-cli\make_fixtures.py`
  - `py -3.12 -m unittest discover -s tools\calypso-cli -v`
  - `.\gradlew.bat :app:testFossDebugUnitTest :app:detekt :app:lintFossDebug`
  - Physical device verification checklist (Section 6 item 5, including Direct Boot `K_boot` purge, StrongBox backing verification, and KeePassXC `.keyx` interoperability).
- **Implementation note (2026-12-12):** `calypso_keyfile.py` (new sibling module, per `AGENTS.md` splitting rules) holds `parse_keyx_file`/`parse_keyx_bytes`/`load_keyfile_material` and `derive_composite_secret`; `calypso_crypto.unwrap_vault_keys(data, secret, keyfile_material=None)` enforces `version == 1`, composes the O4-A input when material is supplied, and zeroizes its internal copies (the caller's material buffer stays caller-owned for retry-loop reuse and is zeroized by `calypso_workflow` when the unlock flow ends). The workflow accepts `-f`/`--keyfile`, prompts for an optional keyfile path only when the secret itself will be prompted interactively on a TTY (scripted `-s` runs are never prompted for and instead get the `-f` hint on failure), warns via `is_cloud_synced_path`, accepts an empty secret only with a keyfile (Phase 3.5/D1 parity), and never persists the keyfile path. Golden vectors mirror `session_tests.rs` verbatim (composite input + PDK + `VMK`/`KEK`) in the new `test_calypso_keyfile.py`; `make_fixtures.py` media fixtures are unchanged because the vault header there is exercised by the Python/Rust vectors instead. The same session repaired pre-existing CLI modularization breakage that blocked the exit gate (missing `STREAM_HEADER_LENGTH`/`SUPPORTED_MEDIA_EXTENSIONS`/`SEGMENT_SIZE` imports, non-dataclass `VaultKeys`, undefined `OUTPUT_FOLDER_NAME`, and stripped `self.vault_*`/`args.vault` names in the test suite), taking `tools/calypso-cli` discovery from 37 baseline errors to fully green (43 tests). The 47 pre-existing lint errors that blocked the `:app:lintFossDebug` exit gate were fixed in the same pass (unused Glide `CheckResult`s now chain/assign their returns, `setCursorColor`/`ImageDecoder.createSource(Callable)`/`Gainmap(source, contents)` calls are guarded at their real API levels — Q/Q/35 respectively, correcting latent crashes on API 26–34 — literal `%` in two translated strings is escaped as `%%` in all locales, `EditActivity.shareImage` resolves views/filters on the main thread before backgrounding, and the Media3 `PlayerIdAwareAllocator` wrapper carries scoped `RestrictedApi`/`UnstableApi` annotations); `:app:lintFossDebug` now passes with no new baseline entries, and `cargo test --manifest-path rust/calypso-argon2/Cargo.toml --locked` passes locally (10 tests) with a portable MinGW-w64 install outside the repo. Physical device verification (Section 6 item 5, plus the Phase 3.5 spot check) remains pending manual execution.

---

## 6. Verification Criteria (Once All Phases Are Implemented)

Implementation will not be considered complete until all of the following pass:
1. **Rust tests:** `cargo test --manifest-path rust/calypso-argon2/Cargo.toml --locked`
2. **Android JVM unit & contract tests:** `.\gradlew.bat :app:testFossDebugUnitTest`
3. **Static analysis:** `.\gradlew.bat :app:detekt :app:lintFossDebug` (`maxIssues: 0`, no new baselines)
4. **Desktop CLI tests (`O7-A`):** `py -3.12 -m unittest discover -s tools\calypso-cli -v`
5. **Physical device verification:** Reboot `K_boot` / biometric lock-unlock behavior (both new double-envelope and legacy migration), SAF picker interaction from both `VaultSecurityDialog` and `VaultLockActivity`, USB OTG/microSD keyfile disappearance fallback, KeePassXC `.keyx` interoperability, and `FGVLTENC` v1 backwards-compatibility.

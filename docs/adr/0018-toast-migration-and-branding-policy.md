# ADR 0018: Selective Toast Migration & Branding Policy

- **Status:** Proposed
- **Date:** 2026-12-14
- **Relates to:** [VaultExitToast.kt](../../app/src/main/kotlin/org/fossify/gallery/helpers/VaultExitToast.kt), [AndroidManifest.xml](../../app/src/main/AndroidManifest.xml)

## Summary

The codebase currently contains **279** standard Android toast call sites (**248** `toast(...)` and **31** `showErrorToast(...)` across `app/src/main`, plus **1** custom in-app bottom bar via `VaultExitToast.show(...)`). Rather than performing a risky, wholesale removal of all 279 toasts, Calypso Gallery adopts a **selective, gradual migration policy**:

1. **Keep short status/confirmation toasts** (e.g., 2–4 words) as standard `toast(...)` calls for now.
2. **Migrate long-text toasts** (which truncate to 2 lines on Android 12+ or disappear before users can finish reading) to either an **in-app bottom banner** (generalizing the [VaultExitToast](../../app/src/main/kotlin/org/fossify/gallery/helpers/VaultExitToast.kt) pattern) or an **alert dialog**.
3. **Migrate critical/actionable error toasts** (especially `showErrorToast(...)` or user-blocking errors) to dialogs where users need time or guidance to act.
4. **Enforce the Calypso branding invariant:** All toasts and launcher icon variants must display the **new Calypso Gallery logo**, never the legacy green Fossify logo.

---

## 1. Context & Constraints

1. **Readability & Android 12+ truncation:** Starting with Android 12 (API 31), system `Toast` views are capped at two lines and ellipsized, and auto-dismiss after a short fixed duration (`LENGTH_SHORT` / `LENGTH_LONG`). Multi-sentence explanations, instructions (e.g., *"Use Settings → Unarchive vault..."*), or formatted paths/sizes are frequently cut off or missed.
2. **Upstream / Legacy coupling:** Many of the 279 toast calls live in upstream-derived files (`EditActivity`, `MediaActivity`, `CopyMoveHelper`, `AppearanceActivity`, `DirectoryAdapter`, `MediaAdapter`) or in `Context`-only helpers (`MediaFetcher`, `CryptoManager*`) that do not hold an `Activity` window (`decorView`) required by an in-app overlay like `VaultExitToast`.
3. **Branding consistency:** System toasts on Android 12+ automatically render the app's launcher icon next to the message. Previously, the legacy green Fossify icon appeared on some toasts. While most visible cases have been cleaned up, legacy density-specific `.webp` assets or `activity-alias` icon entries could still surface on specific devices/OS versions unless audited and guarded.

---

## 2. Architectural Decisions

### 2.1 Three-Tier Classification for Toasts

| Category | Examples | Decision |
| :--- | :--- | :--- |
| **Short status confirmations** | *"File saved"*, *"Theme saved"*, *"Copied"* | **Keep as-is** for now. Lightweight, non-blocking, fits comfortably within 1–2 lines. |
| **Long informational / instructional toasts** | ≥ ~45–50 chars in English (or longer in translations), or formatted with file paths/counts | **Migrate** to a shared in-app bottom banner (generalized from `VaultExitToast`) or a `Dialog` if the user must acknowledge the state. |
| **Critical / actionable errors** | `showErrorToast(...)`, insufficient space, KDF/biometric/vault-location failures | **Migrate to Dialog** when user action or reading is required; use an in-app banner for transient non-blocking errors. |

### 2.2 In-App Banner vs. Dialog Selection

- **In-app bottom banner (generalized `VaultExitToast`):** Use for non-blocking, multi-line informational notices that still benefit from auto-dismissal and theme-matched styling without interrupting flow. Note that `VaultExitToast` attaches to `activity.window.decorView`, so callers in `Context`-only helpers must either receive an `Activity` / UI callback or fall back gracefully.
- **Dialog (`AlertDialog` / `MaterialAlertDialogBuilder`):** Use when the message explains why an operation was blocked, gives multi-step recovery instructions (e.g., unarchiving a vault, re-entering credentials after biometric invalidation), or reports partial/failed batch results.

### 2.3 Branding & Logo Invariant

- **Requirement:** Every toast (system `Toast` and any custom in-app banner/toast that displays an icon) must show the **new Calypso Gallery logo** — never the legacy green Fossify icon.
- **Audit checklist (for residual green Fossify icon occurrences):**
  1. `AndroidManifest.xml`: `<application android:icon="@mipmap/ic_launcher">` and `android:roundIcon="@mipmap/ic_launcher"`, plus all `<activity-alias>` entries (`ic_launcher_red`, `ic_launcher_green`, etc. referenced by `SimpleActivity.getAppIconIDs()`).
  2. `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`: Verify all adaptive icon XMLs reference `@drawable/ic_launcher_foreground` (the new Calypso vector) and `@drawable/ic_launcher_monochrome`.
  3. `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher*.webp`: Verify all legacy raster `.webp` fallbacks (especially `ic_launcher.webp` and `ic_launcher_green.webp`) have been regenerated from the new Calypso logo and do not retain the old Fossify green icon for pre-API 26 or fallback paths.
  4. `org.fossify.commons` / external dependencies: Ensure no library resource override reintroduces an upstream Fossify icon.

---

## 3. Target List: Long-Text Toasts for Migration

The following `app/src/main` toast call sites were identified as **priority migration targets** based on English source length (≥ 47 characters) or dynamic formatting that regularly exceeds two lines (sorted by length/impact).

### 3.1 Static & String-Resource Long Toasts

| Priority | English Length | String Key / Text | Call Site(s) | Recommended Target |
| :---: | :---: | :--- | :--- | :--- |
| **P1** | 108 chars | `R.string.archived_vault_activated`<br>*"The vault is open from the archive. Use Settings → Unarchive vault to move it back to its original location."* | `extensions/ActivityVaultSetup.kt:347` | **Dialog** (actionable instruction) |
| **P1** | 99 chars | `R.string.cannot_include_restricted_or_vault_folder`<br>*"Encrypted vault folders, app system directories, and restricted Android folders cannot be included."* | `activities/SimpleActivity.kt:389` | **Dialog** or **In-App Banner** |
| **P1** | 79 chars | `R.string.vault_sync_nothing_to_sync`<br>*"No pending CLI-encrypted media (pending_sync) was found in the selected folder."* | `extensions/ActivityVaultSyncExport.kt:171`<br>`extensions/ActivityVaultSyncExport.kt:261` | **Dialog** or **In-App Banner** |
| **P1** | 70 chars | `R.string.copy_to_clipboard_disabled_in_vault`<br>*"Copying to clipboard is disabled while vault is unlocked for security."* | `activities/ViewPagerActivity.kt:1754` | **In-App Banner** |
| **P1** | 70 chars | `R.string.biometric_key_invalidated`<br>*"Biometric credentials have changed. Please enter your PIN or password."* | `helpers/VaultAuthInputHelper.kt:471`<br>`helpers/VaultAuthInputHelper.kt:538`<br>`helpers/VaultAuthInputHelper.kt:549`<br>`helpers/VaultAuthInputHelper.kt:566` | **Dialog** or inline auth prompt error |
| **P1** | 69 chars | `R.string.vault_location_not_writable`<br>*"The selected folder does not exist or is not writable on this device."* | `dialogs/VaultSecurityDialog.kt:708` | **Dialog** |
| **P1** | 68 chars | `R.string.resume_failed`<br>*"Some operations could not be completed; source files were preserved."* | `helpers/operations/OperationRecovery.kt:621` | **Dialog** |
| **P1** | 67+ chars | `R.string.existing_vault_detected_at_location`<br>*"Existing vault found at %s. Enter its password or PIN to unlock it."* | `extensions/ActivityVaultSetup.kt:630` | **Dialog** or **In-App Banner** |
| **P2** | 64 chars | `R.string.cannot_mix_encrypted_and_unencrypted`<br>*"Cannot combine encrypted and unencrypted items in this operation"* | `adapters/DirectoryAdapter.kt:1215`<br>`adapters/MediaAdapter.kt:1215`<br>`adapters/MediaAdapter.kt:1256`<br>`extensions/ActivityTransferActions.kt:69` | **In-App Banner** or **Dialog** |
| **P2** | 60 chars | `R.string.vault_keyfile_parse_error_body`<br>*"Could not read file or invalid keyfile. Choose another file."* | `helpers/VaultKeyfilePickerHelper.kt:79` | **Dialog** |
| **P2** | 54 chars | `R.string.cannot_target_encrypted_album`<br>*"Encrypted albums cannot be targeted for this operation"* | `dialogs/PickDirectoryDialog.kt:542`<br>`dialogs/PickDirectoryDialog.kt:614`<br>`extensions/ActivityVaultDecrypt.kt:446` | **In-App Banner** |
| **P2** | 51 chars | `R.string.enable_hidden_protection_first_prompt`<br>*"Please enable hidden item password protection first"* | `activities/SettingsActivityVaultSecurity.kt:62`<br>`extensions/ActivityVaultSyncExport.kt:67`<br>`extensions/ActivityVaultSyncExport.kt:276` | **Dialog** (with action/redirect) |
| **P2** | 50 chars | `R.string.kdf_settings_updated_successfully`<br>*"Brute-Force resistance updated for encrypted vault"* | `activities/SettingsActivityVault.kt:506` | **In-App Banner** |
| **P2** | 50 chars | `R.string.unarchive_vault_success`<br>*"The vault was moved back to its original location."* | `activities/SettingsActivityVaultSecurity.kt:275` | **In-App Banner** |
| **P2** | 49 chars | `R.string.archive_vault_failed`<br>*"Could not archive the vault. Nothing was changed."* | `activities/SettingsActivityVaultSecurity.kt:170`<br>`activities/SettingsActivityVaultSecurity.kt:277`<br>`extensions/ActivityVaultSetup.kt:342` | **Dialog** |
| **P2** | 49 chars | `R.string.share_metadata_failed`<br>*"Sharing cancelled: could not create a clean copy."* | `extensions/Activity.kt:138`<br>`extensions/Activity.kt:141` | **Dialog** or **In-App Banner** |
| **P2** | 47 chars | `R.string.virtual_album_cannot_be_modified`<br>*"This action is not available for virtual albums"* | `adapters/DirectoryAdapter.kt:1357`<br>`dialogs/PickDirectoryDialog.kt:618`<br>`extensions/ActivityTransferActions.kt:124`<br>`extensions/ActivityTransferActions.kt:154` | **In-App Banner** |

### 3.2 Dynamic / Formatted Toasts (Variable Length)

These call sites format paths, byte sizes, or exception messages at runtime and can easily overflow two lines:

| Pattern / String Key | Call Site(s) | Recommended Target |
| :--- | :--- | :--- |
| `org.fossify.commons.R.string.no_space` (formatted with required & available sizes) | `helpers/CopyMoveHelper.kt:404`<br>`helpers/CryptoManagerFolderCrypto.kt:115`<br>`helpers/CryptoManagerFolderDecrypt.kt:145` | **Dialog** |
| `org.fossify.commons.R.string.deleting_folder` (formatted with `tempFolderPath`) | `activities/MainActivity.kt:1313` | **In-App Banner** or progress indicator |
| `"${getString(R.string.image_editing_failed)}: ${error?.message}"` | `activities/EditActivity.kt:392`<br>`activities/SetWallpaperActivity.kt:147` | **Dialog** (with error detail) |
| `R.string.remove_metadata_partial` (*"Updated: %1$d, skipped: %2$d, failed: %3$d"*) | `dialogs/MediaPropertiesDialog.kt:242` | **In-App Banner** or **Dialog** |
| `showErrorToast(...)` (31 call sites across `app/src/main`) | `activities/`, `extensions/`, `helpers/`, `adapters/`, `dialogs/` | Audit incrementally; convert user-actionable failures to **Dialog** |

---

## 4. Rollout Plan

1. **Logo / Icon Audit:** Verify all `mipmap-*` `.webp` fallbacks and `activity-alias` entries in `AndroidManifest.xml` use the new Calypso logo so no toast can surface the legacy green Fossify icon.
2. **Generalize `VaultExitToast`:** Extract a reusable, theme-aware in-app bottom banner helper (e.g., `InAppBanner` / `CalypsoBottomMessage`) supporting `Activity` windows, optional action/dismissal, and multi-line text without truncation.
3. **Migrate P1 → P2 → Dynamic targets:** Convert the call sites listed in Section 3 incrementally, keeping short status toasts untouched.

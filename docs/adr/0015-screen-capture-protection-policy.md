# ADR 0015: Screen-Capture Protection Policy

- **Status:** Accepted
- **Date:** 2026-12-13
- **Relates to:** [ADR 0002](0002-operational-security-hardening.md) (trace hygiene / Recents snapshots), [ADR 0003](0003-resumable-file-operations.md) (resumable operations and the 30-minute vault resume window)

## Summary

Screen-capture protection (`FLAG_SECURE` and the associated Recents/overlay/autofill/content-capture/accessibility hardening) is decided by one explicit policy instead of a mixture of vault-session state, content-specific Activity flags, dialog-local flags, and an application-password override.

The policy is:

```text
protect(surface) =
    surface is a credential surface
    OR global_block_screenshots
    OR (vault is unlocked in RAM AND block_vault_screenshots)
```

The 30-minute vault resume window (`requiresVaultReauth`) and the application-password setting are **not** inputs to this decision. The resume window remains a usability feature only: vault keys are wiped on background/screen-off, while the UI session can be resumed behind `VaultLockActivity` for 30 minutes.

## 1. Context

The previous behaviour was internally inconsistent from the user's point of view:

- `SimpleActivity.onResume()` treated either an unlocked vault **or** a pending re-authentication as "vault active". After keys had been wiped on backgrounding, plain Settings could therefore still be capture-blocked for the rest of the 30-minute resume window.
- Individual Activities then re-applied protection based on narrower content tests (for example, only a secret-vault view or encrypted path), so "vault open" did not mean the same thing on every screen.
- Application-password protection forced capture protection on every window, independently of the vault screenshot setting.
- Credential dialogs and non-credential vault dialogs were forced secure through separate local calls, while `AppSecurityDialog` itself did not secure its own window.
- Changing the vault screenshot setting wrote the preference but did not refresh the current window until a later `onResume()`.
- The two generic interrupted-operation dialogs shown on launch before vault authentication did not use the vault-dialog protection helper at all.

ADR 0002's Recents/trace-hygiene goal remains valid; this ADR replaces the decision mechanism, not the goal.

## 2. Decision

### 2.1 One formula, three terms

Capture protection is enabled if and only if at least one term holds:

1. **Credential surface** — always protected, independently of all screenshot preferences:
   - `VaultLockActivity`
   - `VaultSecurityDialog` (vault verify/setup/change flows)
   - `AppSecurityDialog` (application, excluded-folder, and deletion-protection credentials)
   - `AppUnlockActivity`
2. **Global block** — a new preference, "Block screenshots throughout the app", protects every app window.
3. **Vault unlocked** — the existing "Block screenshots in encrypted vault" preference protects every window while vault keys are present in RAM (`CryptoManager.isVaultUnlocked`), regardless of whether the currently visible Activity is showing vault content.

Explicit non-inputs:

- `VaultSessionManager.isReauthPending()` — the 30-minute resume window does not protect plain Settings or normal gallery windows.
- The application-password preference by itself — it controls entry authentication, not capture. Its credential screen is protected by term 1.

Non-credential dialogs use the same formula. Dialogs do not inherit the host Activity's `FLAG_SECURE`, so the policy must be applied to the dialog's own window at show time. This includes ordinary vault dialogs (rename, album pickers, conflicts, progress, skipped files, notices) and the two generic interrupted-operation dialogs shown on launch before vault authentication. There is no remaining unconditional `secureVaultWindow()` behaviour for non-credential dialogs.

### 2.2 Preferences and migration

- Keep the existing vault screenshot preference and its current default/behaviour as the third term. Do not delete it.
- Add a global screenshot preference:
  - Always visible in the Security card, above the application-password rows.
  - Independent of both vault existence and application-password protection; a user may want capture protection without either credential system.
  - Default **off** for new installs.
  - One-time migration: on upgrade, users who already have application-password protection enabled get the global preference initially enabled, preserving their previous all-windows behaviour. The migration must run once, before the first window-protection decision, and must not re-impose the value after the user later changes it.
  - Changing it in either direction first requires device-owner authentication when the device has a secure lock screen (reuse the existing `requireDeviceOwner()` pattern); with no secure lock screen it changes without additional authentication.
- While the global preference is on, the vault screenshot row is hidden. Its stored value is preserved unchanged and the row returns when global protection is turned off. A short dynamic note under the global row states that the encrypted vault is also covered.
- Changing the global or vault screenshot preference refreshes the current foreground window immediately, after any required authentication succeeds. There is no stale-flag interval until the next `onResume()`.

### 2.3 Resume window unchanged

The 30-minute `VaultSessionManager` resume behaviour is retained unchanged. It only decides whether re-authentication returns to the exact vault media/session. It must not be read by the capture policy.

## 3. Implementation shape

Perform a full policy refactor rather than changing only the old helper's condition:

1. Introduce a pure decision type (for example `ScreenCapturePolicy`) whose inputs are surface classification (credential vs ordinary), the global preference, `isVaultUnlocked`, and the vault preference. Pending-reauth and application-password state are deliberately absent from the input, making their irrelevance testable.
2. Provide one window-application path that applies the existing side effects consistently when protected: `FLAG_SECURE`, overlay-window hiding, Recents screenshot suppression, and autofill/content-capture/accessibility sensitivity. Credential dialogs apply it to their own windows.
3. Migrate every Activity and dialog call site to the policy:
   - remove content-specific `enable` booleans and ad-hoc `applyVaultScreenProtection(true/false)` calls;
   - classify `VaultLockActivity` and `AppUnlockActivity` as credential surfaces;
   - classify all `VaultSecurityDialog` and `AppSecurityDialog` windows as credential surfaces (adding the missing protection to the latter);
   - make all other dialogs evaluate the ordinary formula when shown.
4. Add the global preference, one-time migration, Settings row/logic, dynamic note, vault-row hiding, device-owner authentication, and immediate foreground refresh.
5. Keep the vault preference's existing password-verification requirement for changing it; add the new strings across locales using the repository's normal localisation process.

## 4. Consequences

- While the vault is unlocked and the vault preference is on, screenshots/recording are blocked everywhere, including Settings and ordinary gallery screens. This is intentional and stronger than the previous content-specific Activity behaviour.
- While the vault is locked — including the 30-minute resume window — plain Settings and normal gallery screens are capture-allowed unless the global preference is on. Screenshots of the vault path/settings visible there are an accepted consequence of this simpler model.
- Existing application-password users keep all-window protection through the one-time global migration, even though application-password state is no longer a policy input. They can later turn global protection off with device-owner authentication.
- Credential entry is never capture-allowed, even if both screenshot preferences are off. A user who needs to change a vault security setting still cannot capture the password dialog; after it closes, the ordinary formula applies to Settings again.
- Hiding the vault row while global protection is on is mitigated by the dynamic note. The hidden preference value is preserved, never reset.

## 5. Verification

Verification must cover the full matrix, not only the settings toggle:

- **Pure policy unit tests:** credential/ordinary × global on/off × vault locked/unlocked/pending × vault preference on/off, including explicit assertions that pending state and application-password state do not change the ordinary-window result.
- **Existing JVM suite:** run the unit tests and repository source-text contract tests, updating their file lookups/expectations for moved policy code without weakening assertions.
- **Static analysis:** Detekt and lint for the touched Kotlin/resources.
- **Device matrix:** for states A (vault unlocked), B (keys wiped, resume pending), and C (fully locked/expired), crossed with global and vault preferences, verify screenshot, screen recording, and Recents behaviour on: plain Settings, normal gallery, vault media, credential dialogs, ordinary vault dialogs, and the generic interrupted-operation dialogs. In particular, verify that changing a preference inside Settings takes effect on the current window immediately.
- **Migration test:** an upgraded profile with application-password protection on starts with global protection on; a new profile starts with it off; changing it afterwards is never overwritten by the migration.

## 6. Rejected alternatives

- **Keep pending-reauth protection:** rejected because it makes an already-locked vault continue blocking unrelated plain screens for an invisible 30-minute period.
- **Protect only when vault content is visible:** rejected as the main model because the accepted product rule is "vault unlocked means no capture anywhere"; content-specific Activity tests produced the inconsistency this ADR removes.
- **Delete the vault preference:** rejected; users keep control over unlocked-vault capture, while credential surfaces remain mandatory.
- **Keep the application-password override:** rejected because authentication and capture protection are separate concepts. The one-time migration preserves existing application-password users' effective protection through the explicit global preference instead.
- **Gate the global preference on application password or vault existence:** rejected. Capture protection can be wanted without either credential system, and the vault is covered by, but does not bound, the global setting.
- **Always protect every vault dialog:** rejected for non-credential dialogs because it contradicts the vault preference the user explicitly controls. Credential dialogs are the exception.

---

## 7. Amendment (2026-12-21): Decoupled Recents / Window Hardening & API 33+ Gate

### Problem
When a user disabled **"Block screenshots in encrypted vault"** (`blockVaultScreenshots = false`) to allow taking manual screenshots inside the vault, `ScreenCapturePolicy.applyToWindow()` previously disabled **all** window protections together—including `setRecentsScreenshotEnabled(false)`, `setHideOverlayWindows(true)`, `importantForAutofill`, `importantForContentCapture`, and `accessibilityDataSensitive`. As a result, leaving the vault exposed decrypted vault frames in Android's Recents task switcher (and persisted system task snapshots to `/data/system_ce/0/snapshots/`).

### Decision
Split window protection into two explicit outputs (`ScreenCaptureProtection`):

1. **`blockCapture` (`FLAG_SECURE`):**
   ```text
   blockCapture(surface) =
       surface is CREDENTIAL
       OR globalBlockScreenshots
       OR (isVaultUnlocked AND (API < 33 OR blockVaultScreenshots))
   ```
   - On **Android 13+ (API 33+)**, `blockVaultScreenshots` continues to control `FLAG_SECURE` in the unlocked vault so users can still opt in to taking screenshots (after vault credential verification per ADR 0016).
   - On **Android 8–12 (API 26–32)**, `Activity.setRecentsScreenshotEnabled(false)` does not exist and setting `FLAG_SECURE` in `onPause()` races against gesture-navigation Recents snapshots. Therefore, the **"Block screenshots in encrypted vault"** row is hidden on API < 33 (`ScreenCapturePolicy.canAllowVaultScreenshots()`) and `FLAG_SECURE` remains mandatory while the vault is unlocked.

2. **`hardenWindow` (Recents suppression, overlay hiding, autofill/content-capture/accessibility):**
   ```text
   hardenWindow(surface) = blockCapture(surface) OR isVaultUnlocked OR isVaultSurface
   ```
   - `setRecentsScreenshotEnabled(!hardenWindow)` (API 33+), `setHideOverlayWindows(hardenWindow)` (API 31+), `importantForAutofill`, `importantForContentCapture`, and `accessibilityDataSensitive` stay **enabled whenever the vault is unlocked or the window is a vault surface**, even when `blockVaultScreenshots` is turned off on API 33+.
   - Plain non-vault screens (Settings, normal gallery) remain unhardened during the 30-minute locked resume window unless `globalBlockScreenshots` is enabled, preserving §4's original product boundary.


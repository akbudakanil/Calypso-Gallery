# ADR 0016: Security and Vault Settings Re-Authentication Policy

- **Status:** Accepted
- **Date:** 2026-12-13
- **Relates to:** [ADR 0006](0006-strong-biometrics-only.en.md) (strong biometrics), [ADR 0008](0008-pin-dots-indicator-and-length-metadata.md) (PIN dots), [ADR 0012](0012-vault-keyfile-and-post-reboot-biometric-policy.md) (keyfile & post-reboot biometric policy), [ADR 0015](0015-screen-capture-protection-policy.md) (screen-capture protection policy — refines the two-way re-auth wording for the global and vault screenshot toggles)

## Summary

Settings under **Security** and **Encrypted vault** use an **asymmetric, risk-based re-authentication policy**: weakening a security posture, risking user lockout, or performing cryptographic header/credential operations requires authentication, whereas pure hardening transitions that carry no lockout risk apply immediately without a password prompt.

## 1. Context

Previously, vault hardening switches (`blockVaultScreenshots`, `hideVaultKeyPresses`, `showVaultPinDots`, `showVaultAlbumThumbnailsWhenEncrypting`, `autoBiometricPromptOnVaultReturn`) called `requireVaultPassword(verifyOnly = true)` in **both** directions — even when switching from a less secure state to a more secure one. Meanwhile, `appLockMode` under **Security** did not prompt at all when weakening from *Every entry* to *Cold start only*, and `showSvgFiles` under **Media security** already followed an asymmetric pattern (confirmation on enable, immediate off).

Requiring credentials to *strengthen* a pure privacy/hardening toggle does not stop any meaningful attack: an attacker with brief access to an unlocked phone gains no data, no weaker posture, and no lockout by enabling screenshot blocking or hiding key presses. It only adds friction when the owner wants to harden the app quickly. Conversely, two categories genuinely still need protection in the "stricter" direction: transitions that can lock out a user who relies on biometrics after forgetting the vault password, and transitions that cryptographically rewrap the vault header.

## 2. Decision Rule

Every Security and Encrypted Vault setting is classified by four rules:

1. **Weakening transition (`secure → less secure`):** Always requires authentication matching the setting's domain (vault password/biometric, app password, or device-owner check).
2. **Lockout / access-loss risk (either direction):** Any transition that can cut off a legitimate user's access to the vault requires authentication even when moving toward a stricter posture (e.g. disabling vault biometrics, enabling post-reboot password requirement).
3. **Cryptographic rewrap or raw secret inspection:** Any transition that must rewrap the vault header or measure the raw PIN/password requires manual vault credentials (`allowBiometrics = false`), e.g. Argon2 profile, keyfile changes, enabling PIN dots.
4. **Pure hardening transition (`less secure → secure`, no lockout risk):** Applies immediately in a single tap without re-authentication.

## 3. Per-Setting Assignments

| Setting | Secure → Less Secure | Less Secure → Secure | Rationale |
|---|---|---|---|
| **App / Excluded / Deletion password** | App password (`AppSecurityDialog`) | Setup flow (`AppSecurityDialog`) | Enabling sets a new credential; disabling weakens protection (Rule 1). |
| **App lock mode** (`appLockMode`) | App password (*Every entry* → *Cold start*) | Immediate (*Cold start* → *Every entry*) | Weakening requires app password (Rule 1); tightening is pure hardening (Rule 4). |
| **Block screenshots in encrypted vault** | Vault password / biometric (`OFF`) | Immediate (`ON`) | Pure hardening; no lockout risk (Rules 1, 4). |
| **Block screenshots throughout the app** *(ADR 0015)* | Device-owner auth (`OFF`) | Immediate (`ON`) | Pure hardening; refines ADR 0015 §2.2 two-way wording (Rules 1, 4). |
| **Hide vault key presses** | Vault password / biometric (`OFF`) | Immediate (`ON`) | Pure hardening; no lockout risk (Rules 1, 4). |
| **Show PIN dots** | Notice + manual PIN (`ON`, `allowBiometrics = false`) | Immediate (`OFF`, clears `vaultPinLength`) | Enabling reveals PIN length & measures digits (Rules 1, 3); disabling clears metadata (Rule 4). |
| **Show album thumbnails when encrypting** | Notice + vault password / biometric (`ON`) | Immediate (`OFF`) | Pure hardening on disable (Rules 1, 4). |
| **Auto biometric prompt on vault return** | Vault password / biometric (`ON`) | Immediate (`OFF`) | Turning off reduces accidental-unlock surface without lockout (Rules 1, 4). |
| **Biometric access to encrypted vault** | Vault password + Keystore enrollment (`ON`) | Device-owner / biometric (`OFF`) | Disabling deletes biometric key and risks permanent lockout if vault password was forgotten (Rule 2). |
| **Require credentials after reboot** | Vault password / biometric (`OFF`) | Vault password / biometric (`ON`) | Enabling blocks biometric unlock after reboot; risks lockout for users relying on biometrics (Rule 2). |
| **Target vault unlock time (Argon2)** | Manual vault password | Manual vault password | Header KDF rewrap requires raw secret in both directions (Rule 3). |
| **Vault keyfile management** | Manual vault password | Manual vault password | Header rewrap + plausible deniability require manual auth (Rule 3). |
| **Disconnect encrypted vault** | Device-owner auth (`requireDeviceOwner`) | Setup flow (`Create or choose encrypted vault`) | Non-destructive disconnect hides the vault in-app without deleting or decrypting disk files, works even when an external vault is unplugged or its password was forgotten, and matches Archive/Export device-owner gating (Rule 1). |
| **Vault password reminder** | None | None | Usability reminder, not a security boundary. |

## 4. Consequences

- Future Security or Encrypted Vault settings must be assigned to the Section 2 rules and added to the Section 3 matrix when introduced.
- For [ADR 0015](0015-screen-capture-protection-policy.md), the global screenshot toggle (when implemented) follows this ADR: turning it **off** requires `requireDeviceOwner()`, while turning it **on** applies immediately.
- Source-text and policy tests (`VaultBiometricAndHardeningTest`, `VaultLockPolicyTest`, `VaultKeyfileBiometricHardeningTest`) enforce both the required weakening/lockout gates and the absence of unnecessary prompts on pure hardening transitions.

# Privacy Policy

**Last updated:** December 22, 2026

Calypso Gallery (`com.calypso.gallery`) is a free, open-source, offline-first gallery application. It does not collect, store on remote servers, sell, or share any personal data.

## Scope

This policy applies to the Calypso Gallery Android app. The companion desktop CLI (`tools/calypso-cli`) in this repository also runs strictly offline and contains no analytics, telemetry, or network functionality.

## No Network Access & No Data Collection

- **No network permissions:** `INTERNET` and `ACCESS_NETWORK_STATE` (as well as `CAMERA`) are explicitly removed from the merged Android manifest via `tools:node="remove"`.
- **Network traffic disabled:** `usesCleartextTraffic` is set to `false` and the network security configuration permits no cleartext traffic and defines no trust anchors (`<trust-anchors />`).
- **No tracking:** The app contains no advertising, analytics, telemetry, or remote crash-reporting SDKs. All operations—including media browsing, virtual albums, password strength estimation, and vault encryption/decryption—run locally on your device.
- **No automatic cloud backups:** `android:allowBackup` and `android:fullBackupContent` are disabled, and `data_extraction_rules.xml` excludes app data (`root`, `file`, `database`, `sharedpref`, and `external`) from both cloud backup and device-to-device transfer.

## Local Permissions

Permissions requested by the app are used exclusively for on-device functionality:

- **Media & storage access** (`READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_VISUAL_USER_SELECTED`, `ACCESS_MEDIA_LOCATION`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `MANAGE_MEDIA`): Used to display, organize, move, rename, copy, delete, inspect metadata, and encrypt/decrypt media and vault files you choose to manage. No file contents, filenames, or folder listings ever leave your device.
- **Biometrics** (`USE_BIOMETRIC`, and `USE_FINGERPRINT` up to Android 10): Used only to protect vault access and confirm sensitive actions through Android's system `BiometricPrompt` and hardware-backed Android Keystore (Class 3 / `BIOMETRIC_STRONG` for vault unlock). Calypso Gallery never sees, accesses, stores, or processes raw biometric data.
- **Other functional permissions** (`SET_WALLPAPER`, `RECEIVE_BOOT_COMPLETED`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK`, `HIDE_OVERLAY_WINDOWS`): Used solely for setting wallpapers, showing progress and completing long-running local file operations reliably, and hardening sensitive screens against overlay attacks.

## Local Data Storage & Deletion

App preferences, virtual album metadata, caches, and encrypted vault files are stored locally on your device (or on removable storage you select).

- **Thumbnails:** Thumbnails for regular (unencrypted) media are stored only in the app's private local cache directory. Plaintext thumbnails for encrypted vault media are never written to the disk cache; any embedded thumbnails stay inside the encrypted file header and are decoded only in memory inside an isolated process.
- Uninstalling the app or clearing app data removes all app-private data (including the thumbnail cache).
- Your media files and encrypted vault files stored in shared or external storage remain on disk until you delete them yourself.

## User-Initiated Sharing & External Actions

Because the app has no network access, data can leave the app only when you explicitly share, export, or open a file in another app or copy it to external storage. Once handed off, the receiving app or storage medium is governed by its own privacy practices. Optional metadata (EXIF) removal on share is available and disabled by default.

## Distribution Channels & Operating System

If you download or update Calypso Gallery through a third-party platform (such as GitHub or an app store), or enable OS-level diagnostics, any download statistics or crash logs collected by that platform or by Android are outside the developer's control and governed by their respective privacy policies.

## Children's Privacy

Because Calypso Gallery does not collect any personal information, it does not knowingly collect data from children or any other users.

## Changes to This Policy

Any future updates will be published in this repository with an updated date above.

## Contact

- **General questions or privacy inquiries:** Email [sound.subarctic075@passinbox.com](mailto:sound.subarctic075@passinbox.com) or open an issue at [github.com/akbudakanil/Calypso-Gallery/issues](https://github.com/akbudakanil/Calypso-Gallery/issues)
- **Security reports:** Please do not open public issues for vulnerabilities; follow [SECURITY.md](SECURITY.md) instead.

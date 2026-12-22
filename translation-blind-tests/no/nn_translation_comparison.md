# Norwegian Nynorsk (values-nn) Translation Completion & English 1-to-1 Comparison

## New fork strings - bottom actions, view switch, biometrics and vault UI (16 keys)

Added to `values-nn/strings.xml`. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_bottom_action_names` | Show action names in the bottom action bar | Vis namn på handlingane i handlingslinja nedst | Fullscreen media setting, default ON |
| 2 | `show_albums` | Show albums | Vis album | Files-view overflow item that returns to the album view |
| 3 | `vault_biometric_offer_title` | Biometric access to the vault | Biometrisk tilgang til kvelvet | One-time offer after first vault creation |
| 4 | `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | Opne kvelvet med fingeravtrykk eller andlet i staden for å skrive inn påloggingsinformasjonen din. Du treng ikkje skrive inn påloggingsinformasjonen din på nytt. | Same |
| 5 | `vault_biometric_offer_accept` | Set up biometric access | Set opp biometrisk tilgang | Positive button |
| 6 | `vault_biometric_offer_decline` | Not now | Ikkje no | Negative button |
| 7 | `password_strength_bad` | Very weak | Svært svak | Vault password strength |
| 8 | `password_strength_poor` | Weak | Svak | Vault password strength |
| 9 | `password_strength_weak` | Fair | Middels | Vault password strength |
| 10 | `password_strength_good` | Strong | Sterk | Vault password strength |
| 11 | `password_strength_excellent` | Very strong | Svært sterk | Vault password strength |
| 12 | `password_strength_hint` | A longer password with mixed characters is harder to crack. | Eit langt passord med varierte teikn er vanskelegare å knekkje. | Shown before typing |
| 13 | `vault_unlock_time_unit` | s | s | Localized seconds unit |
| 14 | `search_in_storage` | Search in storage | Søk i lagring | Second option in unencrypted copy destination picker |
| 15 | `password_must_be_at_least_4_characters` | Password must be at least 4 characters long | Passordet må vere minst 4 teikn | Alphanumeric minimum length |
| 16 | `biometric_disable_confirmation` | Confirm your biometric identity to disable biometric vault access | Stadfest den biometriske identiteten din for å deaktivera biometrisk tilgang til kvelvet | Shown in biometric confirmation prompt |

## ADR 0003 — resumable file operations (7 new keys)

Added to `values-nn/strings.xml`. Placeholders (`%1$s`, `%2$s`, `%1$d`) are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `space_unverified_warning` | Free space could not be verified (%2$s). About %1$s is required; the operation will be attempted and may stop if space runs out. | Kunne ikkje stadfeste ledig lagringsplass (%2$s). Omtrent %1$s trengst; operasjonen blir prøvd, men kan stoppe dersom plassen tek slutt. | SAF/OTG free-space warning; `%1$s` = required size, `%2$s` = reason |
| 2 | `resume_operations_title` | Interrupted operations | Avbrotne operasjonar | One-time process-death dialog title |
| 3 | `resume_operations_message` | %1$d operation(s) were interrupted. No data was lost — continue where they stopped? | %1$d operasjon(ar) vart avbrotne. Ingen data gjekk tapt – hald fram der dei stoppa? | `%1$d` = interrupted operation count |
| 4 | `resume_continue` | Continue | Hald fram | Positive dialog button |
| 5 | `resume_later` | Not now | Ikkje no | Negative dialog button |
| 6 | `resume_done` | Operations completed. | Operasjonane er fullførte. | Success toast after resume |
| 7 | `resume_failed` | Some operations could not be completed; source files were preserved. | Nokre operasjonar kunne ikkje fullførast; kjeldefilene vart behaldne. | Failure toast; no data loss |
| 8 | `space_unverified_title` | Free space unverified | Lagringsplass ikkje stadfesta | Explicit-consent dialog title for SAF/OTG free space |
| 9 | `space_continue_anyway` | Continue anyway | Hald fram likevel | Positive button: proceed without a verified space reading |

> **Scope:** `app/src/main/res/values-nn/strings.xml` was audited from scratch against `app/src/main/res/values/strings.xml`. Previously, `values-nn` contained only 23 `<string>` entries (and 0 `<plurals>`). Three inaccurate/typoed existing entries were fixed, and all 285 missing `<string>` entries plus 2 `<plurals>` entries (`restore_confirmation` and `failed_to_resize_images`) were translated into Norwegian Nynorsk, bringing `values-nn` to full parity (383 `<string>` + 2 `<plurals>` = 385 app resource entries; `search` and 18 previously overridden shared UI keys from `fossify-commons` plus 13 additional `fossify-commons` UI keys (`manage_excluded_folders`, `exclude`, `exclude_folder`, `lock_folder`, `change_cover_image`, `select_photo`, `use_default`, `column_count`, `open_the_recycle_bin`, `grid`, `list`, `resize`, `version_placeholder`) newly overridden because they are missing in `fossify-commons` `values-nn`; 374 total comparison rows with plural forms expanded). Nine keys that were missing from `values-nn/strings.xml` were translated and added (`number_of_items`, `random`, `shuffle`, `stop_showing_excluded`, `copy_to_clipboard`, `encrypt`, `decrypt`, `encrypt_album`, `decrypt_album`), and eleven existing entries were revised so that files and albums use the new \"encrypt / decrypt\" wording and so that the favorites import/export labels mention virtual albums as well. Subsequently, 22 additional keys were localized in `values-nn/strings.xml`, `hide_folder_description` was removed, and `default_hidden_album` was marked `translatable="false"` (`Default Secret Album`), bringing `values-nn/strings.xml` to 404 `<string>` + 2 `<plurals>` = 406 resource entries and 395 total comparison rows.
> **Key Terminology:** `Settings` → `Innstillingar` · `Default` → `Standard` / `Systemstandard` · `Folder` → `Mappe` · `Album` → `Album` · `Encrypted Vault` → `Kryptert kvelv` · `Hidden` → `Skjult` · `Excluded` → `Ekskludert` · `Password` → `Passord` · `Alphanumeric` → `Alfanumerisk` · `Encrypt / Decrypt` → `Kryptera / Dekryptera` · `Thumbnails` → `Minibilete` · `Recycle bin` → `Papirkorg` · `Clipboard` → `Utklippstavla`

## 1. Review of 23 Previously Existing Translations and Changes Made

| Key (`name`) | Old `values-nn` | New `values-nn` | Status / Notes |
|---|---|---|---|
| `app_launcher_name` | Galleri | Calypso Gallery | Kept |
| `edit` | Gjer om | Rediger | **Fixed** (*Gjer om* means undo/redo; standard Nynorsk for *Edit* is *Rediger*) |
| `open_camera` | Opna kameraet | Opna kameraet | Kept |
| `pin_folder` | Fest mappa | Fest mappa | Kept |
| `unpin_folder` | Løys mappa | Løys mappa | Kept |
| `pin_to_the_top` | Fest øvst | Fest øvst | Kept |
| `show_all` | Syn innhaldet i alle mapper | Syn innhaldet i alle mapper | Kept |
| `all_folders` | Alle mapper | Alle mapper | Kept |
| `folder_view` | Byt til mappesyning | Byt til mappesyning | Kept |
| `other_folder` | Anna mappe | Anna mappe | Kept |
| `show_on_map` | Syn på kartet | Syn på kartet | Kept |
| `unknown_location` | Ukjend plassering | Ukjend plassering | Kept |
| `volume` | Ljodstyrke | Ljodstyrke | Kept |
| `brightness` | Ljosstyrke | Ljosstyrke | Kept |
| `force_portrait` | Tvinga portrettmodus | Tvinga portrettmodus | Kept |
| `force_landscape` | Tvinga landskapsmodus | Tvinga landskapsmodus | Kept |
| `force_landscape_reverse` | Tvinga landskapsmodus (vrengd) | Tvinga landskapsmodus (omvend) | **Fixed** (*vrengd* means turned inside out; standard Nynorsk for *reverse* is *omvend*) |
| `fix_date_taken` | Retta dato på opptak | Retta dato på opptak | Kept |
| `fixing` | Rettar… | Rettar… | Kept |
| `language` | Språk | Språk | Kept |
| `search` | Søk | Søk | Kept (Used in ``fossify-commons`` UI) |
| `system_default` | Systemstandard | Systemstandard | Kept |
| `open_system_language_settings` | Opna språkiinnstillingane i systemet | Opna språkinnstillingane i systemet | **Fixed** (Removed double-``i`` typo in *språkiinnstillingane* → *språkinnstillingane*) |

> **Added Entries:** All remaining 285 `<string>` keys and 2 `<plurals>` blocks (4 CLDR `one`/`other` items) from `values/strings.xml` were translated following standard Norwegian Nynorsk orthography and consistent terminology with the existing entries (e.g., `syna`, `ljosstyrke`, `ljodstyrke`, `bilete`, `minibilete`). See Section 2 for the complete 1-to-1 English comparison.

### `fossify-commons` Inherited UI Overrides (31 Keys)

`org.fossify:commons:7.1.3` (`res/values-nn/values-nn.xml`) omits all 31 UI keys below (18 overridden in the previous audit and 13 added in this revision), so local overrides were added to `app/src/main/res/values-nn/strings.xml`:

| # | Key (`name`) | English (`fossify-commons`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Source / Notes |
|---:|---|---|---|---|
| 1 | `change_date_and_time_format` | Change date and time format | Endra format for dato og klokkeslett | Local override in `values-nn/strings.xml` (Settings) |
| 2 | `password_protect_file_deletion` | Password protect file deletion and moving | Passordvern for sletting og flytting av filer | Local override in `values-nn/strings.xml` (Settings) |
| 3 | `keep_last_modified` | Keep old last-modified value at file operations | Behald gammal sist-endra-verdi ved filoperasjonar | Local override in `values-nn/strings.xml` (Settings) |
| 4 | `clear_cache` | Clear cache | Tøm mellomlager | Local override in `values-nn/strings.xml` (Settings) |
| 5 | `export_settings` | Export settings | Eksporter innstillingar | Local override in `values-nn/strings.xml` (Settings) |
| 6 | `import_settings` | Import settings | Importer innstillingar | Local override in `values-nn/strings.xml` (Settings) |
| 7 | `temporarily_show_excluded` | Temporarily show excluded | Syn ekskluderte mellombels | Local override in `values-nn/strings.xml` (Options menu) |
| 8 | `change_view_type` | Change view type | Endra syningstype | Local override in `values-nn/strings.xml` (Options menu) |
| 9 | `contributors` | Contributors | Bidragsytarar | Local override in `values-nn/strings.xml` (About) |
| 10 | `known_issues` | Known issues | Kjende problem | Local override in `values-nn/strings.xml` (About) |
| 11 | `donate_to_fossify` | Donate to Fossify | Doner til Fossify | Inherited from `fossify-commons` (About) |
| 12 | `privacy_policy` | Privacy policy | Personvernerklæring | Local override in `values-nn/strings.xml` (About) |
| 13 | `create_shortcut` | Create shortcut | Lag snarveg | Local override in `values-nn/strings.xml` (CAB / ViewPager menu) |
| 14 | `print` | Print | Skriv ut | Local override in `values-nn/strings.xml` (ViewPager menu) |
| 15 | `search_files` | Search files | Søk i filer | Local override in `values-nn/strings.xml` (Search bar hint) |
| 16 | `search_folders` | Search folders | Søk i mapper | Local override in `values-nn/strings.xml` (Search bar hint) |
| 17 | `skip_the_recycle_bin` | Skip the recycle bin, delete files directly | Hopp over papirkorga og slett filene direkte | Local override in `values-nn/strings.xml` (Delete confirmation dialog); key missing in `fossify-commons` `values-nn` |
| 18 | `skip_delete_confirmation` | Always skip delete confirmation dialog | Hopp alltid over dialogen for stadfesting av sletting | Local override in `values-nn/strings.xml` (Settings); key missing in `fossify-commons` `values-nn` |
| 19 | `manage_excluded_folders` | Manage excluded folders | Handter ekskluderte mapper | Local override in `values-nn/strings.xml` (Settings); key missing in `fossify-commons` `values-nn` |
| 20 | `exclude` | Exclude | Ekskluder | Local override in `values-nn/strings.xml` (Album selection / long-press menu); key missing in `fossify-commons` `values-nn` |
| 21 | `exclude_folder` | Exclude folder | Ekskluder mappe | Local override in `values-nn/strings.xml` (Options menu); key missing in `fossify-commons` `values-nn` |
| 22 | `lock_folder` | Lock folder | Lås mappe | Local override in `values-nn/strings.xml` (Album selection / long-press menu); key missing in `fossify-commons` `values-nn` |
| 23 | `change_cover_image` | Change cover image | Endra omslagsbilete | Local override in `values-nn/strings.xml` (Album selection / long-press menu); key missing in `fossify-commons` `values-nn` |
| 24 | `select_photo` | Select photo | Vel bilete | Local override in `values-nn/strings.xml` (Album selection, "Change cover image" dialog); key missing in `fossify-commons` `values-nn` |
| 25 | `use_default` | Use default | Bruk standard | Local override in `values-nn/strings.xml` (Album selection, "Change cover image" dialog); key missing in `fossify-commons` `values-nn` |
| 26 | `column_count` | Column count | Tal på kolonnar | Local override in `values-nn/strings.xml` (Main screen and in-album Options menu); key missing in `fossify-commons` `values-nn` |
| 27 | `open_the_recycle_bin` | Open the recycle bin | Opna papirkorga | Local override in `values-nn/strings.xml` (In-album Options menu); key missing in `fossify-commons` `values-nn` |
| 28 | `grid` | Grid | Rutenett | Local override in `values-nn/strings.xml` (In-album Options menu, view type); key missing in `fossify-commons` `values-nn` |
| 29 | `list` | List | Liste | Local override in `values-nn/strings.xml` (In-album Options menu, view type); key missing in `fossify-commons` `values-nn` |
| 30 | `resize` | Resize | Endra storleik | Local override in `values-nn/strings.xml` (Selection CAB menu); key missing in `fossify-commons` `values-nn` |
| 31 | `version_placeholder` | Version %s | Versjon %s | Local override in `values-nn/strings.xml` (About screen version text); key missing in `fossify-commons` `values-nn` |

### Newly Added Fork-Only Strings (66 Keys)

These 66 strings were introduced by this fork (Calypso Gallery) and do not exist in the original Fossify Gallery:

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `video_double_tap_duration` | Double-tap seek duration | Søketid ved dobbelttrykk |  |
| 2 | `video_seek_duration_seconds` | %d seconds | %d sekund |  |
| 3 | `create_virtual_album` | Create virtual album | Lag virtuelt album |  |
| 4 | `new_virtual_album` | New album… | Nytt album… |  |
| 5 | `rename_virtual_album` | Rename album | Gje albumet nytt namn |  |
| 6 | `album_name` | Album name | Albumnamn |  |
| 7 | `virtual_folder_name` | Virtual album name | Namn på virtuelt album |  |
| 8 | `virtual_album_name_empty` | The album name cannot be empty | Albumnamnet kan ikkje vera tomt |  |
| 9 | `virtual_album_exists` | An album with this name already exists | Eit album med dette namnet finst alt |  |
| 10 | `add_to_virtual_album` | Add to virtual album | Legg til i virtuelt album |  |
| 11 | `remove_from_virtual_album` | Remove from virtual album | Fjern frå virtuelt album |  |
| 12 | `added_to_virtual_album` | Added to \"%s\" | Lagt til i \"%s\" |  |
| 13 | `already_in_virtual_album` | Already in \"%s\" | Allereie i \"%s\" |  |
| 14 | `removed_from_virtual_album` | Removed from the album | Fjerna frå albumet |  |
| 15 | `delete_virtual_album_confirmation` | Delete the album %s? Only the album is removed, your photos and videos stay where they are. | Sletta albumet %s? Berre albumet vert fjerna, bileta og videoane dine vert verande der dei er. |  |
| 16 | `virtual_album_empty` | This album is empty. Select items in any folder and use \"Add to virtual album\". | Dette albumet er tomt. Vel element i ei kva som helst mappe og bruk \"Legg til i virtuelt album\". |  |
| 17 | `virtual_album_cannot_be_modified` | This action is not available for virtual albums | Denne handlinga er ikkje tilgjengeleg for virtuelle album |  |
| 18 | `alphanumeric_password` | Alphanumeric | Alfanumerisk |  |
| 19 | `repeat_password` | Repeat password | Gjenta passord |  |
| 20 | `wrong_password` | Wrong password | Feil passord |  |
| 21 | `encrypting_files` | Encrypting files… | Krypterer filer… |  |
| 22 | `encrypting_folder` | Encrypting folder… | Krypterer mappe… |  |
| 23 | `folder_encrypted_successfully` | Folder encrypted successfully | Mappa vart kryptert |  |
| 24 | `decrypting_folder` | Decrypting folder… | Dekrypterer mappe… |  |
| 25 | `folder_decrypted_successfully` | Folder decrypted successfully | Mappa vart dekryptert |  |
| 26 | `decrypting_files` | Decrypting files… | Dekrypterer filer… |  |
| 27 | `place_finger_prompt` | Please place your finger on the fingerprint sensor | Plasser fingeren på fingeravtrykkssensoren |  |
| 28 | `connect_at_least_4_dots_prompt` | Connect at least 4 dots | Kopla saman minst 4 punkt |  |
| 29 | `access_existing_secrets_prompt` | Do you want to access your existing Secrets folder? | Vil du få tilgang til den eksisterande Secrets-mappa di? |  |
| 30 | `delete_and_recreate_secrets_prompt` | Existing Secrets folder will be deleted and a new one will be created. Are you sure? | Eksisterande Secrets-mappe vert sletta og ei ny vert laga. Er du sikker? |  |
| 31 | `confirm_checkbox_label` | I confirm | Eg stadfestar |  |
| 32 | `secret_vault` | Encrypted Vault | Kryptert kvelv |  |
| 33 | `secret_vault_empty` | Encrypted Vault is empty | Det krypterte kvelvet er tomt |  |
| - | - | `press_back_again_to_exit_vault` | Press back again to exit | Toast shown on first back press in hidden vault |
| - | - | `block_vault_screenshots` | Block screenshots in encrypted vault | Settings switch (default ON) blocking screenshots in encrypted vault |
| - | - | `block_screenshots_throughout_app` | Block screenshots throughout the app | Security card switch (default OFF, ADR 0015) blocking screenshots across the whole app |
| - | - | `block_screenshots_throughout_app_vault_note` | Also covers the encrypted vault | Dynamic note under global screenshot switch when enabled (ADR 0015) |
| 34 | `confirm_decrypt_hidden_file` | Are you sure you want to decrypt the hidden file(s)? | Er du sikker på at du vil dekryptera den/dei skjulte fila/filene? |  |
| 35 | `copy_to_clipboard_disabled_in_vault` | Copying to clipboard is disabled while vault is unlocked for security. | Kopiering til utklippstavla er deaktivert av tryggleiksomsyn medan kvelvet er låst opp. |  |
| 36 | `open_system_language_settings` | Open system language settings | Opna språkinnstillingane i systemet |  |
| 37 | `file_encrypted_successfully` | File encrypted successfully | Fila vart kryptert |  |
| 38 | `files_encrypted_successfully` | Files encrypted successfully | Filene vart krypterte |  |
| 39 | `file_decrypted_successfully` | File decrypted successfully | Fila vart dekryptert |  |
| 40 | `files_decrypted_successfully` | Files decrypted successfully | Filene vart dekrypterte |  |
| 41 | `access_hidden_items_with_biometrics` | Access hidden items with biometrics | Få tilgang til skjulte element med biometri | Settings switch, setup prompt title, and vault security dialog button |
| 42 | `enable_hidden_protection_first_prompt` | Please enable hidden item password protection first | Ver venleg og aktiver passordvern for skjulte element fyrst | Toast shown when enabling biometrics before hidden-item password protection |
| 43 | `biometric_unlock_vault` | Unlock encrypted vault | Lås opp kryptert kvelv | BiometricPrompt title when unlocking the encrypted vault |
| 44 | `biometric_unlock_prompt` | Verify your biometric identity to access hidden items | Stadfest den biometriske identiteten din for å få tilgang til skjulte element | BiometricPrompt subtitle when unlocking hidden items |
| 45 | `biometric_setup_prompt` | Confirm your biometric identity to enable biometric vault access | Stadfest den biometriske identiteten din for å aktivera biometrisk tilgang til kvelvet | BiometricPrompt subtitle when enabling biometric vault access |
| 46 | `use_password_or_pin` | Use PIN / Password | Bruk PIN / Passord | BiometricPrompt negative button to fall back to PIN/password |
| 47 | `biometric_key_invalidated` | Biometric credentials have changed. Please enter your PIN or password. | Biometriske data er endra. Ver venleg og skriv inn PIN eller passord. | Toast shown when biometric credentials changed and Keystore key invalidated |
| 48 | `no_biometric_hardware_or_enrolled` | No biometric hardware or enrolled credentials found on this device | Fann inga biometrisk maskinvare eller registrerte biometriske data på denne eininga | Toast shown when no biometric hardware or enrolled credentials exist |
| 49 | `default_hidden_album` | Default Secret Album |  | Settings / picker label for default hidden album |
| 50 | `select_hidden_album` | Select Encrypted Album | Vel kryptert album |  |
| 51 | `create_new_hidden_album` | Create New Encrypted Album | Opprett nytt kryptert album |  |
| 52 | `new_hidden_album` | New encrypted album | Nytt kryptert album |  |
| 53 | `hidden_album_name_empty` | Album name cannot be empty | Albumnamn kan ikkje vera tomt | Validation error when hidden album name is blank |
| 54 | `file_hidden_to_album` | File encrypted to \"%s\" | Fil kryptert i «%s» |  |
| 55 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d filer krypterte i «%2$s» |  |


### Newly Added Missing Translations (9 Keys) & Revised Entries (11 Keys)

Nine keys that were missing from `values-nn/strings.xml` were translated and added, and eleven existing entries were revised so that files and albums use the new \"encrypt / decrypt\" wording and so that the favorites import/export labels mention virtual albums as well.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `number_of_items` | Number of items | Tal på element | Sorting option shown in the album view only; overridden locally because it is missing in `fossify-commons` for this locale |
| 2 | `random` | Random | Tilfeldig | Sorting option offered in every sorting state; overridden locally because it is missing in `fossify-commons` for this locale |
| 3 | `shuffle` | Shuffle | Bland | Fullscreen viewer action that randomizes the media order; app owned string that was only available in English |
| 4 | `stop_showing_excluded` | Stop showing excluded | Slutt å vise ekskluderte | Main screen options-menu action that ends the temporary preview of excluded folders |
| 5 | `copy_to_clipboard` | Copy to clipboard | Kopier til utklippstavla | Fullscreen viewer action that copies a file to the clipboard |
| 6 | `encrypt` | Encrypt | Krypter | Replaces the inherited `hide` label for files; files and albums are encrypted, not hidden |
| 7 | `decrypt` | Decrypt | Dekrypter | Replaces the inherited `unhide` label for files |
| 8 | `encrypt_album` | Encrypt album | Krypter album | Album (folder) context action that encrypts the album into the vault |
| 9 | `decrypt_album` | Decrypt album | Dekrypter album | Album (folder) context action that decrypts the album back to its original location |
| 10 | `export_favorite_paths` | Export favorites and virtual albums | Eksporter favorittar og virtuelle album | Settings label; renamed because virtual albums are exported together with the favorites |
| 11 | `import_favorite_paths` | Import favorites and virtual albums | Importer favorittar og virtuelle album | Settings label; renamed because virtual albums are imported together with the favorites |
| 12 | `file_encrypted_successfully` | File encrypted successfully | Fila vart kryptert | Success toast after encrypting a single file |
| 13 | `files_encrypted_successfully` | Files encrypted successfully | Filene vart krypterte | Success toast after encrypting multiple files |
| 14 | `file_decrypted_successfully` | File decrypted successfully | Fila vart dekryptert | Success toast after decrypting a single file |
| 15 | `files_decrypted_successfully` | Files decrypted successfully | Filene vart dekrypterte | Success toast after decrypting multiple files |
| 16 | `file_hidden_to_album` | File encrypted to \"%s\" | Fil kryptert i «%s» | Success toast after encrypting a single file into album `%s` |
| 17 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d filer krypterte i «%2$s» | Success toast after encrypting `%1$d` files into album `%2$s` |
| 18 | `select_hidden_album` | Select Encrypted Album | Vel kryptert album | Dialog title for choosing the target encrypted album |
| 19 | `create_new_hidden_album` | Create New Encrypted Album | Opprett nytt kryptert album | Action label to create a new encrypted album |
| 20 | `new_hidden_album` | New encrypted album | Nytt kryptert album | Input hint / default label for a new encrypted album |

### Newly Added UI, Backup, Encryption Confirmation & Vault Strings (22 Keys)

Following the previous audit, 22 additional keys were localized in `values-nn/strings.xml` (`create_new_encrypted_virtual_album` and `new_album` for vault destination dialogs, plus 20 strings covering backup export/import, auto-backup prompt, encryption confirmations, delete-behavior options, album lock/unlock labels, and progress notifications; `hide_folder_description` was removed from the app, and `default_hidden_album` was marked `translatable="false"` as `Default Secret Album`):

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `create_new_encrypted_virtual_album` | Create new encrypted virtual album | Opprett nytt kryptert virtuelt album | Dialog option for creating an encrypted virtual album inside the vault |
| 2 | `new_album` | New album | Nytt album | Compact neutral button label in the move destination dialog |
| 3 | `filename_without_zip` | Filename (without .zip) | Filnamn (utan .zip) | Input hint in the export favorites and virtual albums dialog |
| 4 | `favorites_already_exist` | You already have a favorites list | Du har allereie ei favorittliste | Dialog title when importing favorites while a favorites list already exists |
| 5 | `delete_existing_list` | Delete existing list | Slett eksisterande liste | Radio option to replace the existing favorites list on import |
| 6 | `merge_lists` | Merge lists | Slå saman lister | Radio option to merge imported favorites with the existing list |
| 7 | `confirm` | Confirm | Stadfest | Positive button label in the favorites import conflict dialog |
| 8 | `confirm_encrypt_album` | Are you sure you want to encrypt this album? All of its media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptera dette albumet? Alle mediefilene i det vert krypterte og flytte til det krypterte kvelvet. Originalfilene vert sletta. | Confirmation prompt before encrypting a single album into the vault |
| 9 | `confirm_encrypt_albums` | Are you sure you want to encrypt the selected albums? All of their media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptera dei valde albuma? Alle mediefilene i dei vert krypterte og flytte til det krypterte kvelvet. Originalfilene vert sletta. | Confirmation prompt before encrypting multiple selected albums into the vault |
| 10 | `confirm_encrypt_file` | Are you sure you want to encrypt this file? It will be encrypted and moved to the encrypted vault. The original file will be deleted. | Er du sikker på at du vil kryptera denne fila? Ho vert kryptert og flytt til det krypterte kvelvet. Originalfila vert sletta. | Confirmation prompt before encrypting a single file into the vault |
| 11 | `confirm_encrypt_files` | Are you sure you want to encrypt the selected files? They will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptera dei valde filene? Dei vert krypterte og flytte til det krypterte kvelvet. Originalfilene vert sletta. | Confirmation prompt before encrypting multiple selected files into the vault |
| 12 | `confirm_encrypt_files_to_vault` | The selected files will be encrypted when they are copied into the encrypted vault. Do you want to continue? | Dei valde filene vert krypterte når dei vert kopierte til det krypterte kvelvet. Vil du halda fram? | Confirmation prompt when copying unencrypted files into an encrypted vault destination |
| 13 | `encrypt_decrypt_notifications` | Encrypt / Decrypt | Krypter / Dekrypter | Notification channel name for ongoing encrypt/decrypt progress notifications |
| 14 | `allow_batch_renaming` | Allow batch renaming when multiple files are selected | Tillat masseendring av namn når fleire filer er valde | Retained in values/strings.xml for parity (its Settings switch was removed in a6a78d444) |
| 15 | `keep_original_remove_from_virtual_album` | Keep the original file, remove it only from this virtual album | Behald originalfila, fjern henne berre frå dette virtuelle albumet | Checkbox in delete confirmation dialog when deleting from a virtual album |
| 16 | `keep_original_remove_from_favorites` | Keep the original file, remove it only from favorites | Behald originalfila, fjern henne berre frå favorittar | Checkbox in delete confirmation dialog when deleting from favorites |
| 17 | `delete_original_from_favorites_and_virtual_albums` | Delete the original version of a file when it is deleted from favorites and virtual albums | Slett originalversjonen av ei fil når ho vert sletta frå favorittar og virtuelle album | Settings switch controlling default delete behavior from favorites and virtual albums |
| 18 | `cannot_target_encrypted_album` | Encrypted albums cannot be targeted for this operation | Krypterte album kan ikkje veljast som mål for denne handlinga | Toast shown when an encrypted album cannot be targeted for an operation |
| 19 | `cannot_mix_encrypted_and_unencrypted` | Cannot combine encrypted and unencrypted items in this operation | Kan ikkje kombinera krypterte og ukrypterte element i denne handlinga | Toast shown when an operation attempts to combine encrypted and unencrypted items |
| 20 | `lock_album` | Lock album | Lås album | Album selection menu action replacing lock_folder |
| 21 | `unlock_album` | Unlock album | Lås opp album | Album selection menu action replacing unlock_folder |
| 23 | `auto_backup_favorites_and_virtual_albums` | Back up favorites and virtual albums to device storage | Tryggingskopier favorittar og virtuelle album til einingslagringa | Settings switch under File operations (shown after first auto-backup prompt) |

## 2. Full 1-to-1 Comparison: English vs. Norwegian Nynorsk

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) |
|---:|---|---|---|
| 1 | `app_launcher_name` | Calypso Gallery | Calypso Gallery |
| 2 | `edit` | Edit | Rediger |
| 3 | `open_camera` | Open camera | Opna kameraet |
| 4 | `hidden` | (hidden) | (skjult) |
| 5 | `excluded` | (excluded) | (ekskludert) |
| 6 | `pin_folder` | Pin folder | Fest mappa |
| 7 | `unpin_folder` | Unpin folder | Løys mappa |
| 8 | `pin_to_the_top` | Pin to the top | Fest øvst |
| 9 | `show_all` | Show all folders content | Syn innhaldet i alle mapper |
| 10 | `all_folders` | All folders | Alle mapper |
| 11 | `folder_view` | Switch to folder view | Byt til mappesyning |
| 12 | `other_folder` | Other folder | Anna mappe |
| 13 | `show_on_map` | Show on map | Syn på kartet |
| 14 | `unknown_location` | Unknown location | Ukjend plassering |
| 15 | `volume` | Volume | Ljodstyrke |
| 16 | `brightness` | Brightness | Ljosstyrke |
| 17 | `lock_orientation` | Lock orientation | Lås skjermretning |
| 18 | `unlock_orientation` | Unlock orientation | Lås opp skjermretning |
| 19 | `change_orientation` | Change orientation | Endra retning |
| 20 | `force_portrait` | Force portrait | Tvinga portrettmodus |
| 21 | `force_landscape` | Force landscape | Tvinga landskapsmodus |
| 22 | `force_landscape_reverse` | Force landscape (reverse) | Tvinga landskapsmodus (omvend) |
| 23 | `use_default_orientation` | Use default orientation | Bruk standardretning |
| 24 | `fix_date_taken` | Fix Date Taken value | Retta dato på opptak |
| 25 | `fixing` | Fixing… | Rettar… |
| 26 | `dates_fixed_successfully` | Dates fixed successfully | Datoar er retta |
| 27 | `no_date_takens_found` | No Date Taken values have been found | Fann ingen verdiar for dato på opptak |
| 28 | `share_resized` | Share a resized version | Del ei utgåve med endra storleik |
| 29 | `switch_to_file_search` | Switch to file search across all visible folders | Byt til filsøk i alle synlege mapper |
| 30 | `set_as_default_folder` | Set as default folder | Set som standardmappe |
| 31 | `unset_as_default_folder` | Unset as default folder | Ikkje bruk som standardmappe lenger |
| 32 | `reorder_by_dragging` | Reorder folders by dragging | Endra mapperekkjefølgje ved å dra |
| 33 | `reorder_by_dragging_pro` | Reorder folders by dragging (Pro) | Endra mapperekkjefølgje ved å dra (Pro) |
| 34 | `restore_to_path` | Restoring to \'%s\' | Gjenopprettar til \'%s\' |
| 35 | `full_storage_permission_required` | Calypso Gallery needs full access to display all your photos and videos. Go to Settings > Permissions > Photos and videos > Allow all. | Calypso Gallery treng full tilgang for å syna alle bileta og videoane dine. Gå til Innstillingar > Løyve > Bilete og videoar > Tillat alle. |
| 36 | `filter_media` | Filter media | Filtrer media |
| 37 | `images` | Images | Bilete |
| 38 | `videos` | Videos | Videoar |
| 39 | `gifs` | GIFs | GIF-bilete |
| 40 | `raw_images` | RAW images | RAW-bilete |
| 41 | `svgs` | SVGs | SVG-bilete |
| 42 | `portraits` | Portraits | Portrett |
| 43 | `no_media_with_filters` | No media files have been found with the selected filters. | Fann ingen mediafiler med dei valde filtra. |
| 44 | `change_filters_underlined` | <u>Change filters</u> | <u>Endra filtre</u> |
| 45 | `exclude_folder_description` | This will exclude the selection together with its subfolders from Calypso Gallery only. You can manage excluded folders in Settings. | Dette vil ekskludera utvalet saman med undermapper berre frå Calypso Gallery. Du kan handsama ekskluderte mapper i Innstillingar. |
| 46 | `exclude_folder_parent` | Exclude a parent instead? | Ekskludera ei overordna mappe i staden? |
| 47 | `excluded_activity_placeholder` | Excluding folders will make them together with their subfolders hidden just in Calypso Gallery, they will still be visible in other applications.\n\nIf you want to hide them from other apps too, use the Encrypt function. | Ekskludering av mapper gjer dei og undermappene deira skjulte berre i Calypso Gallery; dei vil framleis vera synlege i andre appar.\n\nViss du vil skjula dei frå andre appar òg, bruk Skjul-funksjonen. |
| 48 | `hidden_folders` | Hidden folders | Skjulte mapper |
| 49 | `manage_hidden_folders` | Manage hidden folders | Handsama skjulte mapper |
| 50 | `hidden_folders_placeholder` | Seems like you don\'t have any folders hidden with a \".nomedia\" file or dot prefix. | Det ser ikkje ut til at du har nokon mapper skjulte med ei \".nomedia\"-fil. |
| 51 | `hidden_all_files` | You have to grant the app All Files access to see hidden files, else it cannot work. | Du må gje appen tilgang til alle filer for å sjå skjulte filer, elles fungerer det ikkje. |
| 52 | `cant_unhide_folder` | If a folder or one of its parent folders has a dot before its name, it is hidden and cannot be unhidden like this. You have to remove the dot by renaming it. | Viss ei mappe eller ei av dei overordna mappene har eit punktum framfor namnet, er ho skjult og kan ikkje synast att slik. Du må fjerna punktumet ved å gje henne nytt namn. |
| 53 | `include_folders` | Included folders | Inkluderte mapper |
| 54 | `manage_included_folders` | Manage included folders | Handsama inkluderte mapper |
| 55 | `add_folder` | Add folder | Legg til mappe |
| 56 | `included_activity_placeholder` | If you have some folders which contain media, but were not recognized by the app, you can add them manually here.\n\nAdding some items here will not exclude any other folder. | Viss du har mapper som inneheld media, men som ikkje vart attkjende av appen, kan du leggja dei til manuelt her.\n\nÅ leggja til element her ekskluderer ikkje andre mapper. |
| 57 | `no_media_add_included` | No media files have been found. You can solve it by adding the folders containing media files manually. | Fann ingen mediafiler. Du kan løysa det ved å leggja til mappene som inneheld mediafiler manuelt. |
| 58 | `resize_and_save` | Resize selection and save | Endra storleik på utval og lagra |
| 59 | `width` | Width | Breidd |
| 60 | `height` | Height | Høgd |
| 61 | `keep_aspect_ratio` | Keep aspect ratio | Hald sideforhold |
| 62 | `invalid_values` | Please enter a valid resolution | Ver venleg og oppgje ei gyldig oppløysing |
| 63 | `resize_multiple_images` | Resize multiple images | Endra storleik på fleire bilete |
| 64 | `resize_factor` | Resize factor | Storleiksfaktor |
| 65 | `resize_factor_info` | Resize images to the given percentage, value must be within 10 and 90. | Endra storleiken på bilete til den oppgjevne prosenten; verdien må vera mellom 10 og 90. |
| 66 | `resize_factor_error` | Enter a number between 10 and 90 | Skriv inn eit tal mellom 10 og 90 |
| 67 | `images_resized_successfully` | Images resized successfully | Storleiken på bileta vart endra |
| 68 | `editor` | Editor | Redigering |
| 69 | `basic_editor` | Basic Editor | Enkel redigering |
| 70 | `advanced_editor` | Advanced Editor | Avansert redigering |
| 71 | `rotate` | Rotate | Roter |
| 72 | `invalid_image_path` | Invalid image path | Ugyldig biletsti |
| 73 | `invalid_video_path` | Invalid video path | Ugyldig videosti |
| 74 | `image_editing_failed` | Image editing failed | Biletredigering mislukkast |
| 75 | `video_editing_failed` | Video editing failed | Videoredigering mislukkast |
| 76 | `image_editing_cancelled` | Image editing cancelled | Biletredigering avbroten |
| 77 | `video_editing_cancelled` | Video editing cancelled | Videoredigering avbroten |
| 78 | `file_edited_successfully` | File edited successfully | Fila vart redigert |
| 79 | `image_edited_successfully` | Image edited successfully | Biletet vart redigert |
| 80 | `video_edited_successfully` | Video edited successfully | Videoen vart redigert |
| 81 | `edit_image_with` | Edit image with: | Rediger bilete med: |
| 82 | `edit_video_with` | Edit video with: | Rediger video med: |
| 83 | `no_image_editor_found` | No image editor found | Fann ingen biletredigeringsapp |
| 84 | `no_video_editor_found` | No video editor found | Fann ingen videoredigeringsapp |
| 85 | `unknown_file_location` | Unknown file location | Ukjend filplassering |
| 86 | `overwrite_original` | Overwrite original | Overskriv original |
| 87 | `error_saving_file` | Could not overwrite the source file | Kunne ikkje overskriva kjeldefila |
| 88 | `rotate_left` | Rotate left | Roter mot venstre |
| 89 | `rotate_right` | Rotate right | Roter mot høgre |
| 90 | `rotate_one_eighty` | Rotate by 180º | Roter 180º |
| 91 | `transform` | Transform | Transformer |
| 92 | `crop` | Crop | Beskjer |
| 93 | `draw` | Draw | Teikn |
| 94 | `flip` | Flip | Speglvend |
| 95 | `flip_horizontally` | Flip horizontally | Speglvend vassrett |
| 96 | `flip_vertically` | Flip vertically | Speglvend loddrett |
| 97 | `free_aspect_ratio` | Free | Fri |
| 98 | `other_aspect_ratio` | Other | Anna |
| 99 | `wallpaper` | Wallpaper | Bakgrunnsbilete |
| 100 | `set_as_wallpaper` | Set as Wallpaper | Set som bakgrunnsbilete |
| 101 | `set_as_wallpaper_failed` | Setting as Wallpaper failed | Kunne ikkje setja som bakgrunnsbilete |
| 102 | `set_as_wallpaper_with` | Set as wallpaper with: | Set som bakgrunnsbilete med: |
| 103 | `setting_wallpaper` | Setting wallpaper… | Set bakgrunnsbilete… |
| 104 | `wallpaper_set_successfully` | Wallpaper set successfully | Bakgrunnsbiletet vart sett |
| 105 | `portrait_aspect_ratio` | Portrait aspect ratio | Portrett-sideforhold |
| 106 | `landscape_aspect_ratio` | Landscape aspect ratio | Landskap-sideforhold |
| 107 | `home_screen` | Home screen | Heimeskjerm |
| 108 | `lock_screen` | Lock screen | Låseskjerm |
| 109 | `home_and_lock_screen` | Home and lock screen | Heime- og låseskjerm |
| 110 | `allow_changing_aspect_ratio` | Allow changing the aspect ratio | Tillat endring av sideforholdet |
| 111 | `slideshow` | Slideshow | Lysbileteframsyning |
| 112 | `interval` | Interval | Intervall |
| 113 | `include_photos` | Include photos | Ta med foto |
| 114 | `include_videos` | Include videos | Ta med videoar |
| 115 | `include_gifs` | Include GIFs | Ta med GIF-bilete |
| 116 | `random_order` | Random order | Tilfeldig rekkjefølgje |
| 117 | `move_backwards` | Move backwards | Spel baklengs |
| 118 | `loop_slideshow` | Loop slideshow | Gjenta lysbileteframsyning |
| 119 | `animation` | Animation | Animasjon |
| 120 | `no_animation` | None | Ingen |
| 121 | `fade` | Fade | Ton ut |
| 122 | `slide` | Slide | Gliding |
| 123 | `slideshow_ended` | The slideshow ended | Lysbileteframsyninga er slutt |
| 124 | `no_media_for_slideshow` | No media for the slideshow have been found | Fann ikkje media til lysbileteframsyninga |
| 125 | `group_direct_subfolders` | Group direct subfolders | Grupper direkte undermapper |
| 126 | `group_by` | Group by | Grupper etter |
| 127 | `do_not_group_files` | Do not group files | Ikkje grupper filer |
| 128 | `by_folder` | Folder | Mappe |
| 129 | `by_last_modified` | Last modified | Sist endra |
| 130 | `by_last_modified_daily` | Last modified (daily) | Sist endra (dagleg) |
| 131 | `by_last_modified_monthly` | Last modified (monthly) | Sist endra (månadleg) |
| 132 | `by_date_taken` | Date taken | Dato teken |
| 133 | `by_date_taken_daily` | Date taken (daily) | Dato teken (dagleg) |
| 134 | `by_date_taken_monthly` | Date taken (monthly) | Dato teken (månadleg) |
| 135 | `by_file_type` | File type | Filtype |
| 136 | `by_extension` | Extension | Filending |
| 137 | `show_file_count_section_header` | Show file count at section headers | Syn filtal i seksjonsoverskrifter |
| 138 | `grouping_and_sorting` | Please note that grouping and sorting are 2 independent fields | Merk at gruppering og sortering er to uavhengige felt |
| 139 | `folder_on_widget` | Folder shown on the widget: | Mappe synt på modulen: |
| 140 | `show_folder_name` | Show folder name | Syn mappenamn |
| 141 | `autoplay_videos` | Play videos automatically | Spel av videoar automatisk |
| 142 | `remember_last_video_position` | Remember last video playback position | Hugs siste videoavspelingsposisjon |
| 143 | `loop_videos` | Loop videos | Gjenta videoar |
| 144 | `video_double_tap_duration` | Double-tap seek duration | Søketid ved dobbelttrykk |
| 145 | `video_seek_duration_seconds` | %d seconds | %d sekund |
| 146 | `animate_gifs` | Animate GIFs at thumbnails | Animer GIF-bilete i minibilete |
| 147 | `max_brightness` | Max brightness when viewing fullscreen media | Maks ljosstyrke ved fullskjermsvisning |
| 148 | `render_ultra_hdr_photos` | Show Ultra HDR photos in HDR | Syn Ultra HDR-bilete i HDR |
| 149 | `crop_thumbnails` | Crop thumbnails into squares | Beskjer minibilete til kvadrat |
| 150 | `show_thumbnail_video_duration` | Show video durations | Syn videolengd |
| 151 | `screen_rotation_by` | Rotate fullscreen media by | Roter fullskjermsmedia etter |
| 152 | `screen_rotation_system_setting` | System setting | Systeminnstilling |
| 153 | `screen_rotation_device_rotation` | Device rotation | Einingsrotasjon |
| 154 | `screen_rotation_aspect_ratio` | Aspect ratio | Sideforhold |
| 155 | `black_background_at_fullscreen` | Black background at fullscreen media | Svart bakgrunn ved fullskjermsmedia |
| 156 | `scroll_thumbnails_horizontally` | Scroll thumbnails horizontally | Rull minibilete vassrett |
| 157 | `hide_system_ui_at_fullscreen` | Automatically hide system UI at fullscreen media | Skjul systemlinjer automatisk ved fullskjermsmedia |
| 158 | `delete_empty_folders` | Delete empty folders after deleting their content | Slett tomme mapper etter sletting av innhaldet |
| 159 | `keep_screen_on_fullscreen_photos` | Keep the screen on while viewing fullscreen photos | Hald skjermen på ved syning av bilete i fullskjerm |
| 160 | `allow_photo_gestures` | Allow controlling photo brightness with vertical gestures | Tillat styring av bileteljosstyrke med loddrette rørsler |
| 161 | `allow_video_gestures` | Allow controlling video volume and brightness with vertical gestures | Tillat styring av videoljodstyrke og ljosstyrke med loddrette rørsler |
| 162 | `playback_speed` | Playback speed | Avspelingsfart |
| 163 | `show_media_count` | Show folder media count on the main view | Syn tal på mediafiler i mapper på hovudsyninga |
| 164 | `show_extended_details` | Show extended details over fullscreen media | Syn utvida detaljar over fullskjermsmedia |
| 165 | `manage_extended_details` | Manage extended details | Handsama utvida detaljar |
| 166 | `one_finger_zoom` | Allow one finger zoom at fullscreen media | Tillat éin-finger-zoom i fullskjermsmedia |
| 167 | `allow_instant_change` | Allow instantly changing media by clicking on screen sides | Tillat å byta media straks ved å trykkja på skjermkantane |
| 168 | `allow_deep_zooming_images` | Allow deep zooming images | Tillat djup zooming på bilete |
| 169 | `hide_extended_details` | Hide extended details when status bar is hidden | Skjul utvida detaljar når statuslinja er skjult |
| 170 | `show_at_bottom` | Show some action buttons at the bottom of the screen | Syn nokre handlingsknappar nedst på skjermen |
| 171 | `show_recycle_bin` | Show the recycle bin on the folders screen | Syn papirkorga på mappeskjermen |
| 172 | `deep_zoomable_images` | Deep zoomable images | Djupt zoombare bilete |
| 173 | `show_highest_quality` | Show images in the highest possible quality | Syn bilete i høgst mogleg kvalitet |
| 174 | `show_recycle_bin_last` | Show the recycle bin as the last item on the main screen | Syn papirkorga som siste element på hovudskjermen |
| 175 | `allow_down_gesture` | Allow closing the fullscreen view with a down gesture | Tillat å lukka fullskjermsvisninga med ei nedoverrørsle |
| 176 | `allow_one_to_one_zoom` | Allow 1:1 zooming in with two double taps | Tillat 1:1-zooming med to dobbelttrykk |
| 177 | `open_videos_on_separate_screen` | Play videos on a separate screen with horizontal gestures | Spel videoar på ein eigen skjerm med vassrette rørsler |
| 178 | `on_video_tap` | On video tap | Ved videotrykk |
| 179 | `open_in_app_player` | Open in-app player | Opna spelar i appen |
| 180 | `open_system_default_player` | Open in another app | Opne i ein annan app |
| 181 | `show_notch` | Show a notch if available | Syn skjermhakk viss tilgjengeleg |
| 182 | `allow_rotating_gestures` | Allow rotating images with gestures | Tillat rotering av bilete med fingerrørsler |
| 183 | `file_loading_priority` | File loading priority | Prioritet for fillasting |
| 184 | `speed` | Speed | Fart |
| 185 | `compromise` | Compromise | Kompromiss |
| 186 | `avoid_showing_invalid_files` | Avoid showing invalid files | Unngå å syna ugyldige filer |
| 187 | `show_image_file_types` | Show image file types | Syn biletfiltypar |
| 188 | `allow_zooming_videos` | Allow zooming videos with double tapping them | Tillat zooming av videoar med dobbelttrykk |
| 189 | `folder_thumbnail_style` | Folder thumbnail style | Minibiletestil for mapper |
| 190 | `file_thumbnail_style` | File thumbnail style | Minibiletestil for filer |
| 191 | `mark_favorite_items` | Mark favorite items | Marker favoritelement |
| 192 | `thumbnail_spacing` | Thumbnail spacing | Minibiletemellomrom |
| 193 | `show_file_count_line` | Show file count on a separate line | Syn filtal på ei eiga linje |
| 194 | `show_file_count_brackets` | Show file count in brackets | Syn filtal i parentes |
| 195 | `show_file_count_none` | Do not show file count | Ikkje syn filtal |
| 196 | `limit_folder_title` | Limit long folder titles to 1 line | Avgrens lange mappetitlar til 1 linje |
| 197 | `square` | Square | Firkanta |
| 198 | `rounded_corners` | Rounded corners | Avrunda hjørne |
| 199 | `export_favorite_paths` | Export favorites and virtual albums | Eksporter favorittar og virtuelle album |
| 200 | `import_favorite_paths` | Import favorites and virtual albums | Importer favorittar og virtuelle album |
| 201 | `paths_imported_successfully` | Paths imported successfully | Filstiar vart importerte |
| 202 | `media_management_prompt` | To make sure that all file operations work reliably, please make this app a Media management app in your device settings. | For å vera sikker på at alle filoperasjonar fungerer påliteleg, gjer denne appen til ein mediaadministrasjonsapp i einingsinnstillingane. |
| 203 | `password_protect_excluded` | Password protect excluded folder visibility | Passordvern for synlegheita til ekskluderte mapper |
| 204 | `media_management_manual` | Something went wrong, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Noko gjekk gale. Gå til eininga sine Innstillingar – Appar – Spesiell apptilgang – Appar for mediaadministrasjon, og lat denne appen administrera media. |
| 205 | `media_management_note` | If the redirection does not work, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Viss omdirigeringa ikkje fungerer, gå til eininga sine Innstillingar – Appar – Spesiell apptilgang – Appar for mediaadministrasjon, og lat denne appen administrera media. |
| 206 | `media_management_alternative` | If you do not want to do it, you can also go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Viss du ikkje vil gjera det, kan du òg gå til eininga sine Innstillingar – Appar – Spesiell apptilgang – Appar for mediaadministrasjon, og lat denne appen administrera media. |
| 207 | `alternative_media_access` | Alternatively, you can allow accessing media files only. In that case you will not be able to work with hidden files though. | Alternativt kan du berre tillata tilgang til mediafiler. I så fall vil du ikkje kunna arbeida med skjulte filer. |
| 208 | `media_only` | Media only | Berre media |
| 209 | `all_files` | All files | Alle filer |
| 210 | `main_screen_view_on_launch` | Main screen view on launch | Hovudskjermsyning ved oppstart |
| 211 | `show_folders` | Show folders | Syn mapper |
| 212 | `show_files` | Show files | Syn filer |
| 213 | `show_all_folders` | Show a menu button for toggling Show All Folders Content quickly | Syn ein menyknapp for raskt å slå av/på \"Syn innhaldet i alle mapper\" |
| 214 | `thumbnails` | Thumbnails | Minibilete |
| 215 | `fullscreen_media` | Fullscreen media | Fullskjermsmedia |
| 216 | `extended_details` | Extended details | Utvida detaljar |
| 217 | `bottom_actions` | Bottom actions | Handlingar nedst |
| 218 | `manage_bottom_actions` | Manage visible bottom actions | Handsama synlege nedre handlingar |
| 219 | `toggle_favorite` | Toggle favorite | Slå av/på favoritt |
| 220 | `toggle_file_visibility` | Toggle file visibility | Slå av/på filsynlegheit |
| 221 | `failed_to_load_media` | Failed to load media. | Kunne ikkje lasta inn media. |
| 222 | `file_is_malformed_or_corrupted` | File is malformed or corrupted. | Fila er ugyldig eller øydelagd. |
| 223 | `media_exceeds_device_capabilities` | Media exceeds device capabilities. | Mediet overstig kapasiteten til eininga. |
| 224 | `unsupported_format` | Unsupported format. | Formatet er ikkje støtta. |
| 225 | `video_no_sound` | This video has no audio | Denne videoen har ingen ljod |
| 226 | `faq_1_title` | How can I make Calypso Gallery the default device gallery? | Korleis kan eg gjera Calypso Gallery til standardgalleriet på eininga? |
| 227 | `faq_1_text` | First you have to find the currently default gallery in the Apps section of your device settings, look for a button that says something like \"Open by default\", click on it, then select \"Clear defaults\". The next time you will try opening an image or video you should see an app picker, where you can select Calypso Gallery and make it the default app. | Fyrst må du finna det gjeldande standardgalleriet i Appar-delen av einingsinnstillingane, sjå etter ein knapp som heiter noko slikt som \"Opna som standard\", trykkja på han og deretter velja \"Fjern standardval\".\nNeste gong du prøver å opna eit bilete eller ein video, skal du sjå ein appveljar der du kan velja Calypso Gallery og gjera han til standardapp. |
| 228 | `faq_2_title` | I locked the app with a password, but I forgot it. What can I do? | Eg låste appen med eit passord, men eg har gløymt det. Kva kan eg gjera? |
| 229 | `faq_2_text` | You can solve it in 2 ways. You can either reinstall the app, or find the app in your device settings and select \"Clear data\". It will reset all your settings, it will not remove any media files. | Du kan løysa det på to måtar. Du kan anten installera appen på nytt, eller finna appen i einingsinnstillingane og velja \"Fjern data\". Det vil nullstilla alle innstillingane dine, men fjernar ingen mediafiler. |
| 230 | `faq_3_title` | How can I make an album always appear at the top? | Korleis kan eg få eit album til alltid å synast øvst? |
| 231 | `faq_3_text` | You can long press the desired album and select the Pin icon at the actions menu, that will pin it to the top. You can pin multiple folders too, pinned items will be sorted by the default sorting method. | Du kan trykkja og halda på ønskt album og velja Fest-ikonet i handlingsmenyen for å festa det øvst. Du kan festa fleire mapper òg; festa element vert sorterte etter standard sorteringsmetode. |
| 232 | `faq_4_title` | How can I fast forward videos? | Korleis kan eg spola framover i videoar? |
| 233 | `faq_4_text` | You can do it by double tapping the side of the screen, or tapping the current or max duration texts near the seekbar. If you enable opening videos on a separate screen in the app settings, you can use horizontal gestures too. | Du kan gjera det ved å dobbelttrykkja på sida av skjermen, eller trykkja på teksten for gjeldande eller maksimal lengd nær søkelinja. Viss du slår på avspeling av videoar på ein eigen skjerm i appinnstillingane, kan du bruka vassrette rørsler òg. |
| 234 | `faq_5_title` | What is the difference between hiding and excluding a folder? | Kva er skilnaden mellom å skjula og å ekskludera ei mappe? |
| 235 | `faq_5_text` | Exclude prevents displaying the folder only in Calypso Gallery, while Hide works system-wise and it hides the folder from other galleries too. It works by creating an empty \".nomedia\" file in the given folder, which you can then remove with any file manager too. Note that some devices do not allow hiding folders like Camera, Screenshots and Downloads. | Ekskluder hindrar at mappa vert synt berre i Calypso Gallery, medan Skjul verkar på systemnivå og skjuler mappa frå andre galleri òg. Det verkar ved å laga ei tom \".nomedia\"-fil i den gjeldande mappa, som du òg kan fjerna med ein kva som helst filhandsamar. Merk at somme einingar ikkje tillèt å skjula mapper som Camera, Screenshots og Downloads. |
| 236 | `faq_6_title` | Why do folders with music cover art or stickers show up? | Kvifor dukkar det opp mapper med plateomslag eller klistremerke? |
| 237 | `faq_6_text` | It can happen that you will see some unusual albums show up. You can easily exclude them by long pressing them and selecting Exclude. In the next dialog you can then select the parent folder, chances are it will prevent the other related albums showing up too. | Det kan henda at uvanlege album dukkar opp. Du kan enkelt ekskludera dei ved å trykkja og halda på dei og velja Ekskluder. I den neste dialogen kan du velja den overordna mappa, noko som truleg hindrar at andre relaterte album vert synte òg. |
| 238 | `faq_7_title` | A folder with images isn\'t showing up, or it doesn\'t show all items.  What can I do? | Ei mappe med bilete vert ikkje synt, eller ho syner ikkje alle elementa. Kva kan eg gjera? |
| 239 | `faq_7_text` | That can have multiple reasons, but solving it is easy. Just go in Settings -&gt; Manage Included Folders, select Plus and navigate to the required folder. | Det kan ha fleire årsaker, men det er enkelt å løysa. Berre gå til Innstillingar -&gt; Handsama inkluderte mapper, vel Pluss og naviger til den ønskte mappa. |
| 240 | `faq_8_title` | What if I want just a few particular folders visible? | Kva om eg berre vil at nokre bestemte mapper skal vera synlege? |
| 241 | `faq_8_text` | Adding a folder at the Included Folders doesn\'t automatically exclude anything. What you can do is go in Settings -&gt; Manage Excluded Folders, exclude the root folder \"/\", then add the desired folders at Settings -&gt; Manage Included Folders.         That will make only the selected folders visible, as both excluding and including are recursive and if a folder is both excluded and included, it will show up. | Å leggja til ei mappe under Inkluderte mapper ekskluderer ikkje automatisk noko anna. Det du kan gjera, er å gå til Innstillingar -&gt; Handsama ekskluderte mapper, ekskludera rotmappa \"/\", og deretter leggja til dei ønskte mappene under Innstillingar -&gt; Handsama inkluderte mapper.\nDet vil gjera berre dei valde mappene synlege, sidan både ekskludering og inkludering er rekursive, og viss ei mappe både er ekskludert og inkludert, vil ho verta synt. |
| 242 | `faq_10_title` | Can I crop images with this app? | Kan eg beskjera bilete med denne appen? |
| 243 | `faq_10_text` | Yes, you can crop images in the editor, by dragging the image corners. You can get to the editor either by long pressing an image thumbnail and selecting Edit, or selecting Edit from the fullscreen view. | Ja, du kan beskjera bilete i redigeringsverktøyet ved å dra i bilethjørna. Du kjem til redigeringsverktøyet anten ved å trykkja og halda på eit minibilete og velja Rediger, eller ved å velja Rediger frå fullskjermsvisninga. |
| 244 | `faq_11_title` | Can I somehow group media file thumbnails? | Kan eg på nokon måte gruppera minibilete av mediafiler? |
| 245 | `faq_11_text` | Sure, just use the \"Group by\" menu item while at the thumbnails view. You can group files by multiple criteria, including Date Taken. If you use the \"Show all folders content\" function you can group them by folders too. | Sjølvsagt, berre bruk menyelementet \"Grupper etter\" når du er i minibiletevisninga. Du kan gruppera filer etter fleire kriterium, inkludert Dato teken. Viss du bruker funksjonen \"Syn innhaldet i alle mapper\", kan du gruppera dei etter mapper òg. |
| 246 | `faq_12_title` | Sorting by Date Taken doesn\'t seem to work properly, how can I fix it? | Sortering etter Dato teken ser ikkje ut til å fungera skikkeleg, korleis kan eg retta det? |
| 247 | `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | Opptaksdatoen vert lesen frå EXIF-dataa til biletet. Filer kopierte frå andre stader kan mista han (nokre appar, t.d. chat-appar, fjernar EXIF); då fell sorteringa attende til endringsdatoen (kopidatoen) til fila. Calypso Gallery gjenopprettar opptaksdatoen automatisk etter kopiering, flytting og redigering i appen. Viss ei fil framleis vert sortert etter kopidatoen, manglar EXIF-opptaksdatoen og kan ikkje gjenopprettast av galleriet. |
| 248 | `faq_13_title` | I see some color banding on the images. How can I improve the quality? | Eg ser fargeband på bileta. Korleis kan eg forbetra kvaliteten? |
| 249 | `faq_13_text` | The current solution for displaying images works fine in the vast majority of cases, but if you want even better image quality, you can enable the \"Show images in the highest possible quality\" at the app settings, in the \"Deep zoomable images\" section. | Den gjeldande løysinga for biletsyning fungerer fint i dei aller fleste tilfelle, men viss du vil ha endå betre biletkvalitet, kan du slå på \"Syn bilete i høgst mogleg kvalitet\" i appinnstillingane under delen \"Djupt zoombare bilete\". |
| 250 | `faq_14_title` | I have hidden a file/folder. How can I unhide it? | Eg har skjult ei fil/mappe. Korleis kan eg gjera henne synleg att? |
| 251 | `faq_14_text` | You can either press the \"Temporarily show hidden items\" menu item at the main screen, or toggle \"Show hidden items\" in the app settings to see the hidden item. If you want to unhide it, just long press it and select \"Unhide\". Folders are hidden by adding a hidden \".nomedia\" file into them, you can delete the file with any file manager too. Note that hiding works recursively though, so if you hide a folder, all subfolders will become hidden too. So for unhiding the subfolders you have to unhide the parent folder. | Du kan anten trykkja på menyelementet \"Syn skjulte element mellombels\" på hovudskjermen, eller slå på \"Syn skjulte element\" i appinnstillingane for å sjå det skjulte elementet. Viss du vil gjera det synleg att, trykkjer og held du berre på det og vel \"Syn att\". Mapper vert skjulte ved å leggja ei skjult \".nomedia\"-fil i dei; du kan sletta denne fila med ein kva som helst filhandsamar òg. Merk likevel at skjuling verkar rekursivt, så viss du skjuler ei mappe, vert alle undermapper skjulte òg. For å gjera undermappene synlege att må du difor gjera den overordna mappa synleg att. |
| 252 | `faq_15_title` | Why does the app take up so much space? | Kvifor tek appen opp så mykje plass? |
| 253 | `faq_15_text` | App cache can take up to 250MB, it ensures quicker image loading. If the app is taking up even more space, it is most likely caused by you having items in the recycle bin. Those files count to the app size. You can clear the recycle bin by opening it and deleting all files, or from the app settings. Every file in the bin is deleted automatically after 30 days. | Appen sitt mellomlager kan ta opptil 250 MB; det syter for raskare lasting av bilete. Viss appen tek opp endå meir plass, kjem det truleg av at du har element i papirkorga. Desse filene tel med i appstorleiken. Du kan tøma papirkorga ved å opna henne og sletta alle filer, eller frå appinnstillingane. Kvar fil i papirkorga vert sletta automatisk etter 30 dagar. |
| 254 | `faq_16_title` | What happened to file and folder hiding and why cannot I see hidden items anymore? | Kva skjedde med skjuling av filer og mapper, og kvifor kan eg ikkje sjå skjulte element lenger? |
| 255 | `faq_16_text` | Starting with Android 11 you cannot hide or unhide files or folders anymore, you cannot see the hidden ones in gallery apps due to system restrictions either. You will have to use some file manager for that. | Frå og med Android 11 kan du ikkje lenger skjula eller syna filer eller mapper, og du kan heller ikkje sjå dei skjulte i galleriappar på grunn av systemavgrensingar. Du må bruka ein filhandsamar til det. |
| 256 | `faq_16_text_extra` | Or you can also grant this gallery access to All Files through your device settings, that will allow us showing hidden items and make file operations more reliable in general. | Eller du kan gje dette galleriet tilgang til Alle filer via einingsinnstillingane; det lèt oss syna skjulte element og gjer filoperasjonar meir pålitelege generelt. |
| 257 | `faq_17_title` | Why cannot I include missing folders anymore? | Kvifor kan eg ikkje inkludera manglande mapper lenger? |
| 258 | `faq_17_text` | That stopped working due to the system changes that came with Android 11 too, the app cannot browse real folders anymore, it relies on the so called MediaStore at fetching data. | Det slutta òg å fungera på grunn av systemendringane som kom med Android 11; appen kan ikkje bla gjennom verkelege mapper lenger, men er avhengig av såkalla MediaStore for å henta data. |
| 259 | `faq_18_title` | Why do I see ads during video playback? | Kvifor ser eg reklame under videoavspeling? |
| 260 | `faq_18_text` | Our apps have no ads whatsoever. If you see them during video playback, you must be using some other apps video player. Try finding your default video player in the device settings, then do a \"Clear defaults\" on it. The next time you invoke some video intent you will see an app picker prompt, where you can select what app you want to use. | Appane våre har inga reklame i det heile. Viss du ser reklame under videoavspeling, bruker du truleg videospelaren til ein annan app. Prøv å finna standard videospelar i einingsinnstillingane, og vel \"Fjern standardval\" på han. Neste gong du opnar ein video, vil du sjå ein appveljar der du kan velja kva app du vil bruka. |
| 261 | `create_virtual_album` | Create virtual album | Lag virtuelt album |
| 262 | `new_virtual_album` | New album… | Nytt album… |
| 263 | `rename_virtual_album` | Rename album | Gje albumet nytt namn |
| 264 | `album_name` | Album name | Albumnamn |
| 265 | `virtual_folder_name` | Virtual album name | Namn på virtuelt album |
| 266 | `virtual_album_name_empty` | The album name cannot be empty | Albumnamnet kan ikkje vera tomt |
| 267 | `virtual_album_exists` | An album with this name already exists | Eit album med dette namnet finst alt |
| 268 | `add_to_virtual_album` | Add to virtual album | Legg til i virtuelt album |
| 269 | `remove_from_virtual_album` | Remove from virtual album | Fjern frå virtuelt album |
| 270 | `added_to_virtual_album` | Added to \"%s\" | Lagt til i \"%s\" |
| 271 | `already_in_virtual_album` | Already in \"%s\" | Allereie i \"%s\" |
| 272 | `removed_from_virtual_album` | Removed from the album | Fjerna frå albumet |
| 273 | `delete_virtual_album_confirmation` | Delete the album %s? Only the album is removed, your photos and videos stay where they are. | Sletta albumet %s? Berre albumet vert fjerna, bileta og videoane dine vert verande der dei er. |
| 274 | `virtual_album_empty` | This album is empty. Select items in any folder and use \"Add to virtual album\". | Dette albumet er tomt. Vel element i ei kva som helst mappe og bruk \"Legg til i virtuelt album\". |
| 275 | `virtual_album_cannot_be_modified` | This action is not available for virtual albums | Denne handlinga er ikkje tilgjengeleg for virtuelle album |
| 276 | `alphanumeric_password` | Alphanumeric | Alfanumerisk |
| 277 | `enter_password` | Enter password | Skriv inn passord |
| 278 | `repeat_password` | Repeat password | Gjenta passord |
| 279 | `wrong_password` | Wrong password | Feil passord |
| 280 | `encrypting_files` | Encrypting files… | Krypterer filer… |
| 281 | `encrypting_folder` | Encrypting folder… | Krypterer mappe… |
| 282 | `folder_encrypted_successfully` | Folder encrypted successfully | Mappa vart kryptert |
| 283 | `file_encrypted_successfully` | File encrypted successfully | Fila vart kryptert |
| 284 | `files_encrypted_successfully` | Files encrypted successfully | Filene vart krypterte |
| 285 | `decrypting_folder` | Decrypting folder… | Dekrypterer mappe… |
| 286 | `folder_decrypted_successfully` | Folder decrypted successfully | Mappa vart dekryptert |
| 287 | `file_decrypted_successfully` | File decrypted successfully | Fila vart dekryptert |
| 288 | `files_decrypted_successfully` | Files decrypted successfully | Filene vart dekrypterte |
| 289 | `decrypting_files` | Decrypting files… | Dekrypterer filer… |
| 290 | `place_finger_prompt` | Please place your finger on the fingerprint sensor | Plasser fingeren på fingeravtrykkssensoren |
| 291 | `connect_at_least_4_dots_prompt` | Connect at least 4 dots | Kopla saman minst 4 punkt |
| 292 | `access_existing_secrets_prompt` | Do you want to access your existing Secrets folder? | Vil du få tilgang til den eksisterande Secrets-mappa di? |
| 293 | `delete_and_recreate_secrets_prompt` | Existing Secrets folder will be deleted and a new one will be created. Are you sure? | Eksisterande Secrets-mappe vert sletta og ei ny vert laga. Er du sikker? |
| 294 | `confirm_checkbox_label` | I confirm | Eg stadfestar |
| 295 | `secret_vault` | Encrypted Vault | Kryptert kvelv |
| 296 | `secret_vault_empty` | Encrypted Vault is empty | Det krypterte kvelvet er tomt |
| - | `press_back_again_to_exit_vault` | Press back again to exit | Trykk tilbake igjen for å avslutta |
| - | `block_vault_screenshots` | Block screenshots in encrypted vault | Blokker skjermbilete i det krypterte kvelvet |
| - | `block_screenshots_throughout_app` | Block screenshots throughout the app | Blokker skjermbilete i heile appen |
| - | `block_screenshots_throughout_app_vault_note` | Also covers the encrypted vault | Dekker også det krypterte kvelvet |
| 297 | `confirm_decrypt_hidden_file` | Are you sure you want to decrypt the hidden file(s)? | Er du sikker på at du vil dekryptera den/dei skjulte fila/filene? |
| 298 | `copy_to_clipboard_disabled_in_vault` | Copying to clipboard is disabled while vault is unlocked for security. | Kopiering til utklippstavla er deaktivert av tryggleiksomsyn medan kvelvet er låst opp. |
| 299 | `stop_showing_hidden` | Stop showing encrypted media | Slutt å syna krypterte medium |
| 300 | `system_default` | System default | Systemstandard |
| 301 | `language` | Language | Språk |
| 302 | `open_system_language_settings` | Open system language settings | Opna språkinnstillingane i systemet |
| 303 | `access_hidden_items_with_biometrics` | Access hidden items with biometrics | Få tilgang til skjulte element med biometri |
| 304 | `enable_hidden_protection_first_prompt` | Please enable hidden item password protection first | Ver venleg og aktiver passordvern for skjulte element fyrst |
| 305 | `biometric_unlock_vault` | Unlock encrypted vault | Lås opp kryptert kvelv |
| 306 | `biometric_unlock_prompt` | Verify your biometric identity to access hidden items | Stadfest den biometriske identiteten din for å få tilgang til skjulte element |
| 307 | `biometric_setup_prompt` | Confirm your biometric identity to enable biometric vault access | Stadfest den biometriske identiteten din for å aktivera biometrisk tilgang til kvelvet |
| 308 | `use_password_or_pin` | Use PIN / Password | Bruk PIN / Passord |
| 309 | `biometric_key_invalidated` | Biometric credentials have changed. Please enter your PIN or password. | Biometriske data er endra. Ver venleg og skriv inn PIN eller passord. |
| 310 | `no_biometric_hardware_or_enrolled` | No biometric hardware or enrolled credentials found on this device | Fann inga biometrisk maskinvare eller registrerte biometriske data på denne eininga |
| 311 | `default_hidden_album` | Default Secret Album | *(non-translatable in `values/strings.xml`)* |
| 312 | `select_hidden_album` | Select Encrypted Album | Vel kryptert album |
| 313 | `create_new_hidden_album` | Create New Encrypted Album | Opprett nytt kryptert album |
| 314 | `new_hidden_album` | New encrypted album | Nytt kryptert album |
| 315 | `hidden_album_name_empty` | Album name cannot be empty | Albumnamn kan ikkje vera tomt |
| 316 | `file_hidden_to_album` | File encrypted to \"%s\" | Fil kryptert i «%s» |
| 317 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d filer krypterte i «%2$s» |
| 318 | `restore_confirmation` (`one`) | Are you sure you want to restore %d file? | Er du sikker på at du vil gjenoppretta %d fil? |
| 319 | `restore_confirmation` (`other`) | Are you sure you want to restore %d files? | Er du sikker på at du vil gjenoppretta %d filer? |
| 320 | `failed_to_resize_images` (`one`) | Failed to resize %d image | Klarte ikkje å endra storleik på %d bilete |
| 321 | `failed_to_resize_images` (`other`) | Failed to resize %d images | Klarte ikkje å endra storleik på %d bilete |
| 322 | `search` *(fossify-commons)* | *(inherited from commons)* | Søk |
| 323 | `change_date_and_time_format` *(fossify-commons)* | Change date and time format | Endra format for dato og klokkeslett |
| 324 | `password_protect_file_deletion` *(fossify-commons)* | Password protect file deletion and moving | Passordvern for sletting og flytting av filer |
| 325 | `keep_last_modified` *(fossify-commons)* | Keep old last-modified value at file operations | Behald gammal sist-endra-verdi ved filoperasjonar |
| 326 | `clear_cache` *(fossify-commons)* | Clear cache | Tøm mellomlager |
| 327 | `export_settings` *(fossify-commons)* | Export settings | Eksporter innstillingar |
| 328 | `import_settings` *(fossify-commons)* | Import settings | Importer innstillingar |
| 329 | `temporarily_show_excluded` *(fossify-commons)* | Temporarily show excluded | Syn ekskluderte mellombels |
| 330 | `change_view_type` *(fossify-commons)* | Change view type | Endra syningstype |
| 331 | `contributors` *(fossify-commons)* | Contributors | Bidragsytarar |
| 332 | `known_issues` *(fossify-commons)* | Known issues | Kjende problem |
| 333 | `donate_to_fossify` *(fossify-commons)* | Donate to Fossify | Doner til Fossify |
| 334 | `privacy_policy` *(fossify-commons)* | Privacy policy | Personvernerklæring |
| 335 | `create_shortcut` *(fossify-commons)* | Create shortcut | Lag snarveg |
| 336 | `print` *(fossify-commons)* | Print | Skriv ut |
| 337 | `search_files` *(fossify-commons)* | Search files | Søk i filer |
| 338 | `search_folders` *(fossify-commons)* | Search folders | Søk i mapper |
| 339 | `skip_the_recycle_bin` *(fossify-commons)* | Skip the recycle bin, delete files directly | Hopp over papirkorga og slett filene direkte |
| 340 | `skip_delete_confirmation` *(fossify-commons)* | Always skip delete confirmation dialog | Hopp alltid over dialogen for stadfesting av sletting |
| 344 | `manage_excluded_folders` *(fossify-commons)* | Manage excluded folders | Handter ekskluderte mapper |
| 345 | `exclude` *(fossify-commons)* | Exclude | Ekskluder |
| 346 | `exclude_folder` *(fossify-commons)* | Exclude folder | Ekskluder mappe |
| 347 | `lock_folder` *(fossify-commons)* | Lock folder | Lås mappe |
| 348 | `change_cover_image` *(fossify-commons)* | Change cover image | Endra omslagsbilete |
| 349 | `select_photo` *(fossify-commons)* | Select photo | Vel bilete |
| 350 | `use_default` *(fossify-commons)* | Use default | Bruk standard |
| 351 | `column_count` *(fossify-commons)* | Column count | Tal på kolonnar |
| 352 | `open_the_recycle_bin` *(fossify-commons)* | Open the recycle bin | Opna papirkorga |
| 353 | `grid` *(fossify-commons)* | Grid | Rutenett |
| 354 | `list` *(fossify-commons)* | List | Liste |
| 355 | `resize` *(fossify-commons)* | Resize | Endra storleik |
| 356 | `version_placeholder` *(fossify-commons)* | Version %s | Versjon %s |
| 357 | `number_of_items` *(fossify-commons)* | Number of items | Tal på element |
| 358 | `random` *(fossify-commons)* | Random | Tilfeldig |
| 359 | `shuffle` | Shuffle | Bland |
| 360 | `stop_showing_excluded` *(fossify-commons)* | Stop showing excluded | Slutt å vise ekskluderte |
| 361 | `copy_to_clipboard` *(fossify-commons)* | Copy to clipboard | Kopier til utklippstavla |
| 362 | `encrypt` | Encrypt | Krypter |
| 363 | `decrypt` | Decrypt | Dekrypter |
| 364 | `encrypt_album` | Encrypt album | Krypter album |
| 365 | `decrypt_album` | Decrypt album | Dekrypter album |
| 366 | `create_new_encrypted_virtual_album` | Create new encrypted virtual album | Opprett nytt kryptert virtuelt album |
| 367 | `new_album` | New album | Nytt album |
| 368 | `filename_without_zip` | Filename (without .zip) | Filnamn (utan .zip) |
| 369 | `favorites_already_exist` | You already have a favorites list | Du har allereie ei favorittliste |
| 370 | `delete_existing_list` | Delete existing list | Slett eksisterande liste |
| 371 | `merge_lists` | Merge lists | Slå saman lister |
| 372 | `confirm` | Confirm | Stadfest |
| 373 | `confirm_encrypt_album` | Are you sure you want to encrypt this album? All of its media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptera dette albumet? Alle mediefilene i det vert krypterte og flytte til det krypterte kvelvet. Originalfilene vert sletta. |
| 374 | `confirm_encrypt_albums` | Are you sure you want to encrypt the selected albums? All of their media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptera dei valde albuma? Alle mediefilene i dei vert krypterte og flytte til det krypterte kvelvet. Originalfilene vert sletta. |
| 375 | `confirm_encrypt_file` | Are you sure you want to encrypt this file? It will be encrypted and moved to the encrypted vault. The original file will be deleted. | Er du sikker på at du vil kryptera denne fila? Ho vert kryptert og flytt til det krypterte kvelvet. Originalfila vert sletta. |
| 376 | `confirm_encrypt_files` | Are you sure you want to encrypt the selected files? They will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptera dei valde filene? Dei vert krypterte og flytte til det krypterte kvelvet. Originalfilene vert sletta. |
| 377 | `confirm_encrypt_files_to_vault` | The selected files will be encrypted when they are copied into the encrypted vault. Do you want to continue? | Dei valde filene vert krypterte når dei vert kopierte til det krypterte kvelvet. Vil du halda fram? |
| 378 | `encrypt_decrypt_notifications` | Encrypt / Decrypt | Krypter / Dekrypter |
| 379 | `allow_batch_renaming` | Allow batch renaming when multiple files are selected | Tillat masseendring av namn når fleire filer er valde |
| 380 | `keep_original_remove_from_virtual_album` | Keep the original file, remove it only from this virtual album | Behald originalfila, fjern henne berre frå dette virtuelle albumet |
| 381 | `keep_original_remove_from_favorites` | Keep the original file, remove it only from favorites | Behald originalfila, fjern henne berre frå favorittar |
| 382 | `delete_original_from_favorites_and_virtual_albums` | Delete the original version of a file when it is deleted from favorites and virtual albums | Slett originalversjonen av ei fil når ho vert sletta frå favorittar og virtuelle album |
| 383 | `cannot_target_encrypted_album` | Encrypted albums cannot be targeted for this operation | Krypterte album kan ikkje veljast som mål for denne handlinga |
| 384 | `cannot_mix_encrypted_and_unencrypted` | Cannot combine encrypted and unencrypted items in this operation | Kan ikkje kombinera krypterte og ukrypterte element i denne handlinga |
| 385 | `lock_album` | Lock album | Lås album |
| 386 | `unlock_album` | Unlock album | Lås opp album |
| 388 | `auto_backup_favorites_and_virtual_albums` | Back up favorites and virtual albums to device storage | Tryggingskopier favorittar og virtuelle album til einingslagringa |
| 389 | `access_storage_prompt` *(fossify-commons)* | Please grant our app access to all your files, it might not work well without it. | Ver venleg og gje appen vår tilgang til alle filene dine, han fungerer kanskje ikkje så godt utan dette. |
| 390 | `encrypt_info_title` | How Encryption Works | Korleis kryptering fungerer |
| 391 | `encrypt_info_message` | Folder & File Structure:\n• When an unencrypted album is encrypted, its supported media files are encrypted into a subfolder inside the vault (Secrets).\n• Both the encrypted album name and all file names/contents inside it are encrypted, so nothing is readable outside the app.\n• Non-media files (such as .pdf or .txt), skipped media items, and subfolders remain in place in the original folder.\n• If the source folder becomes empty, whether it is deleted (removing the folder name too) follows your \"Delete empty folders\" setting or the checkbox on the confirmation dialog.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new album such as Album(1) or merge into the existing encrypted album (configurable in Settings).\n• When merging, you can choose whether source files verified 100% bit-identical to the destination are deleted or kept in the source folder.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | Mappe- og filstruktur:\n• Når eit ukryptert album blir kryptert, blir det gjort om til ei kryptert undermappe inne i kvelvet (Secrets).\n• Både mappenamnet og alle filnamn og filinnhald inni det blir krypterte, slik at ingenting er leseleg utanfor appen.\n\nViss eit album med same namn alt finst:\n• Som standard spør appen om du vil oppretta eit nytt album som Album(1) eller slå saman med det eksisterande krypterte albumet (kan konfigurerast i Innstillingar).\n• Når du slår saman, kan du velja om kjeldefiler som er stadfesta 100% bit-for-bit identiske med målet skal slettast eller behaldast i kjeldemappa.\n• Ulike filer med same namn (t.d. download.jpg) blir behaldne som download(1).jpg eller handterte i samsvar med innstillinga di for konfliktløysing. |
| 392 | `decrypt_info_title` | How Decryption Works | Korleis dekryptering fungerer |
| 393 | `decrypt_info_message` | Folder & File Structure:\n• When an encrypted album is decrypted, its files are restored to its original location with its current album name and the emptied vault container is removed from the encrypted vault.\n• If no original location was recorded or that storage is unavailable, or if you choose another location, the destination picker opens so you can choose where to extract it.\n• Individual decrypted files are restored with their original name and format to the selected destination folder.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new folder such as Album(1) or merge into the existing destination folder (configurable in Settings).\n• When merging, you can choose whether encrypted copies verified 100% bit-identical to the destination are removed from the vault or kept.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | Mappe- og filstruktur:\n• Når eit kryptert album blir dekryptert, blir det gjenoppretta til den opphavlege plasseringa si med det noverande albumnamnet sitt og fjerna frå det krypterte kvelvet.\n• Viss inga opphavleg plassering vart registrert, lagringa ikkje er tilgjengeleg, eller du vel ein annan stad, opnar målveljaren slik at du kan velja kvar det skal pakkast ut.\n• Enkeltfiler som blir dekrypterte blir gjenoppretta med opphavleg namn og format til den valde målmappa.\n\nViss eit album med same namn alt finst:\n• Som standard spør appen om du vil oppretta ei ny mappe som Album(1) eller slå saman med den eksisterande målmappa (kan konfigurerast i Innstillingar).\n• Når du slår saman, kan du velja om krypterte kopiar som er stadfesta 100% bit-for-bit identiske med målet skal fjernast frå kvelvet eller behaldast.\n• Ulike filer med same namn (t.d. download.jpg) blir behaldne som download(1).jpg eller handterte i samsvar med innstillinga di for konfliktløysing. |
| 394 | `vault_location` | Vault location | Kvelvplassering |
| 395 | `vault_location_standard_summary` | Standard (Internal Storage) | Standard (Intern lagring) |
| 396 | `vault_location_unavailable_summary` | External drive disconnected (%s) | Ekstern stasjon fråkopla (%s) |
| 397 | `select_vault_location` | Select vault location | Vel kvelvplassering |
| 398 | `vault_setup_action_title` | Encrypted vault | Kryptert kvelv |
| 399 | `create_new_vault_option` | Create new vault | Opprett nytt kvelv |
| 400 | `use_existing_vault_option` | Use existing vault | Bruk eksisterande kvelv |
| 401 | `where_to_create_vault_title` | Where should the vault be created? | Kvar skal kvelvet opprettast? |
| 402 | `vault_location_default_short` | Default location | Standardplassering |
| 403 | `vault_location_custom_short` | Custom Location | Eigendefinert plassering |
| 404 | `no_existing_vault_at_location` | No existing encrypted vault (.vault) was found in the selected folder. | Ingen eksisterande kryptert kvelv (.vault) vart funnen i den valde mappa. |
| 405 | `unlock_existing_vault_at_location_prompt` | An existing encrypted vault was found at %s. Do you want to unlock and use it? Tap No to pick a different folder. | Eit eksisterande kryptert kvelv vart funne på %s. Vil du låsa det opp og bruka det? Trykk på Nei for å velja ei anna mappe. |
| 406 | `vault_location_standard_option` | Standard location (Internal Storage > Calypso Gallery > Secrets) | Standardplassering (Intern lagring > Calypso Gallery > Secrets) |
| 407 | `vault_location_custom_option` | Custom / External location (USB drive, SD card, or custom folder) | Eigendefinert / Ekstern plassering (USB-stasjon, SD-kort eller eigendefinert mappe) |
| 408 | `external_vault_unavailable_title` | External vault unavailable | Eksternt kvelv utilgjengeleg |
| 409 | `external_vault_unavailable_prompt` | Your configured vault location (%s) is currently disconnected or unavailable. Plug in the drive and tap Retry, or choose another vault location. | Den konfigurerte kvelvplasseringa di (%s) er for tida fråkopla eller utilgjengeleg. Kopla til stasjonen og trykk på Prøv på nytt, eller vel ei anna kvelvplassering. |
| 410 | `retry` | Retry | Prøv på nytt |
| 411 | `change_vault_location` | Change location | Endra plassering |
| 412 | `existing_vault_detected_at_location` | Existing vault found at %s. Enter its password or PIN to unlock it. | Eksisterande kvelv funne på %s. Skriv inn passordet eller PIN-koden for å låsa det opp. |
| 413 | `create_new_vault_at_location_prompt` | No vault exists at %s. Do you want to create a new encrypted vault at this location? | Det finst ikkje noko kvelv på %s. Vil du oppretta eit nytt kryptert kvelv på denne plasseringa? |
| 414 | `usb_direct_filesystem_required` | This USB path is only exposed through Android\'s virtual OTG provider and cannot be accessed directly as a filesystem path. Please choose a mounted storage directory or a folder on internal storage / SD card. | Denne USB-stien er berre eksponert gjennom Android sin virtuelle OTG-leverandør og kan ikkje opnast direkte som ein filsystemsti. Ver venleg og vel ein montert lagringskatalog eller ei mappe på intern lagring / SD-kort. |
| 415 | `vault_location_not_writable` | The selected folder does not exist or is not writable on this device. | Den valde mappa finst ikkje eller kan ikkje skrivast til på denne eininga. |
| 416 | `vault_location_not_readable` | The selected folder does not exist or is not readable on this device. | Den valde mappa finst ikkje eller kan ikkje lesast på denne eininga. |
| 417 | `sync_vault_from_external` | Import encrypted media from CLI | Importer kryptert medium frå CLI |
| 418 | `sync_vault_select_source_prompt` | How Encrypted Media Import Works:\n\n1. Prepare on your phone:\nSettings → Prepare CLI bridge creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker.\n\n2. Encrypt on the computer:\nPut your photos and videos in To_Encrypt. On Windows and Linux the launcher transfers the bridge automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The CLI writes encrypted .bin files, album metadata and a pending_sync list into the bridge folder - never into your vault. Root files go to Default Secret Album; subfolders become encrypted albums.\n\n3. Merge into the active vault:\nTap this row in Settings. All pending files are imported into the vault that is currently active in the app. Identical files are skipped and same-name files with different content become name(1). The bridge is cleaned only after a completely successful import. | Slik fungerer import av krypterte medium:\n\n1. Førebuing på telefonen:\nInnstillingar → Gjer CLI-bru klar opprettar ei mappe under Calypso Gallery/CLI for det aktive kvelvet, med kvelvheaderen (vault) og ein cli_bridge-markør.\n\n2. Kryptering på datamaskina:\nLegg fotoa og videoane dine i To_Encrypt. På Windows og Linux overfører startprogrammet brua automatisk når du køyrer run.bat / run.sh; på macOS kopierer du mappa med OpenMTP. CLI skriv krypterte .bin-filer, albumnedskrivingar og ei pending_sync-liste inn i brumappa - aldri inn i kvelvet ditt. Filer i rota hamnar i Default Secret Album; undermapper blir krypterte album.\n\n3. Samanslåing i det aktive kvelvet:\nTrykk på denne raden i Innstillingar. Alle ventande filer blir importerte i kvelvet som er aktivt i appen no. Identiske filer blir hoppa over, og filer med same namn men ulikt innhald blir til name(1). Brua blir rydda berre etter ein fullstendig vellykka import. |
| 419 | `conflict_handling_mode_label` | File conflict & duplicate resolution | Løysing av filkonfliktar og duplikat |
| 420 | `conflict_handling_auto_short` | Automatic (Experimental — Auto-skip identical, rename different as (1)) | Heilautomatisk (Standard — Hopp over identiske, gje ulike nytt namn som (1)) |
| 421 | `conflict_handling_smart_dialog_short` | Smart dialog (Auto-skip identical, ask when content differs) | Smart dialog (Hopp over identiske automatisk, spør når innhaldet er ulikt) |
| 422 | `album_crypto_conflict_mode_label` | Album conflict (Encrypt / Decrypt) | Albumkonflikt (Kryptera / Dekryptera) |
| 423 | `album_crypto_conflict_ask` | Always ask (Default) | Spør alltid (Standard) |
| 424 | `album_crypto_conflict_merge` | Merge into existing album | Slå saman med eksisterande album |
| 425 | `album_crypto_conflict_merge_delete_identical` | Merge into existing album and automatically delete identical sources | Slå saman med eksisterande album og slett identiske kjelder automatisk |
| 426 | `album_crypto_conflict_rename` | Create new album as (1) | Opprett nytt album som (1) |
| 427 | `album_crypto_conflict_title` | Album Already Exists | Albumet finst alt |
| 428 | `album_crypto_conflict_message` | An album named \"%s\" already exists at the destination. How would you like to proceed? | Eit album med namnet \"%s\" finst alt på målet. Korleis vil du halda fram? |
| 429 | `album_crypto_conflict_message_multiple` | %1$d selected albums already exist at the destination. How would you like to proceed?\n\nYour choice will apply to all conflicting albums. To choose separately per album, select and process them one by one. | %1$d valde album finst alt på målet. Korleis vil du halda fram?\n\nValet ditt vil gjelda for alle album med konflikt. For å velja separat per album, vel og handsam dei eitt og eitt. |
| 430 | `album_crypto_conflict_rename_option` | Create new album as \"%s\" | Opprett nytt album som \"%s\" |
| 431 | `album_crypto_conflict_rename_option_multiple` | Create new albums as (1), (2), … | Opprett nye album som (1), (2), … |
| 432 | `album_crypto_conflict_merge_option` | Merge into existing \"%s\" | Slå saman inn i eksisterande \"%s\" |
| 433 | `album_crypto_conflict_merge_option_multiple` | Merge into existing albums | Slå saman inn i eksisterande album |
| 434 | `album_crypto_delete_identical_source` | Delete identical source files (100% bit-by-bit verified) | Slett identiske kjeldefiler (100% bit-for-bit stadfesta) |
| 435 | `album_crypto_dont_ask_again` | Remember album conflict choice (merge or rename) | Hugs val for albumkonflikt (slå saman eller gje nytt namn) |
| 436 | `album_crypto_merge_identical_title` | Identical Files During Merge | Identiske filer ved samanslåing |
| 437 | `album_crypto_merge_identical_message` | When merging into \"%1$s\", if any files are already 100%% bit-identical at the destination, should their source copies be deleted or kept? | Når du slår saman inn i \"%1$s\", viss nokre filer alt er 100%% bit-identiske på målet, skal kjeldekopiane slettast eller behaldast? |
| 438 | `album_crypto_merge_identical_message_multiple` | When merging the %1$d conflicting albums, if any files are already 100%% bit-identical at the destination, should their source copies be deleted or kept? | Når du slår saman dei %1$d albuma med konflikt, viss nokre filer alt er 100%% bit-identiske på målet, skal kjeldekopiane slettast eller behaldast? |
| 439 | `delete_identical_sources` | Delete identical | Slett identiske |
| 440 | `keep_identical_sources` | Keep in source | Behald i kjelde |
| 441 | `fast_large_duplicate_check_label` | Fast duplicate check for large files (>8 MB) | Rask duplikatsjekk for store filer (>8 MB) |
| 442 | `fast_large_duplicate_check_hint` | Crucial for transfers containing large files: checks 5 blocks (1.25 MB total) per file instead of reading whole files, speeding up duplicate checks dozens of times. | Avgjerande for overføringar med store filer: sjekkar 5 blokker (1,25 MB totalt) per fil i staden for å lesa heile filer, noko som gjer duplikatsjekken titals gonger raskare. |
| 443 | `fast_large_duplicate_check_info_title` | Fast Duplicate Check (>8 MB) | Rask duplikatsjekk (>8 MB) |
| 444 | `conflict_handling_explanation_title` | File Conflict & Duplicate Resolution | Løysing av filkonfliktar og duplikat |
| 445 | `conflict_handling_explanation_message` | When copying, moving, encrypting, or decrypting files and albums (including album merges), if a file with the same name already exists at the destination:\n\n• Standard dialog (Default): Checks filename only (like the original Fossify Gallery app) without comparing file contents, and asks you to Skip / Overwrite / Keep both.\n• Smart dialog: Checks file sizes and bit-by-bit contents in RAM (encrypted files stay in memory), auto-skips identical duplicates, and asks with side-by-side previews (Skip / Overwrite / Keep both) only when content differs.\n• Automatic (Experimental): Auto-skips identical duplicates and automatically keeps both different files by naming the incoming file download(1).jpg, download(2).jpg. | Når du kopierer, flyttar, krypterer eller dekrypterer filer og album, og ei fil med same namn alt finst på målet:\n\n1. Bit-for-bit duplikatsjekk (RAM):\nAppen sjekkar filstorleikane først, og viss storleikane samsvarar, blir filinnhaldet samanlikna bit-for-bit i RAM (krypterte filer blir sjekka i minnet utan å skriva klartekst til disk). Under kopiering/flytting blir identiske filer hoppa over og originalen blir verande urørt i kjeldemappa. Når du slår saman eit album under kryptering/dekryptering, kan du velja om 100% bit-identiske kjeldefiler skal slettast eller behaldast.\n\n2. Same namn, ulikt innhald (t.d. to ulike download.jpg-filer):\n• Heilautomatisk (Standard): Behaldar begge filene utan å avbryta deg ved å gje den nye fila namnet download(1).jpg, download(2).jpg.\n• Smart dialog: Hoppar framleis stille over bit-identiske filer, og spør berre (Hopp over / Skriv over / Behald begge) når to filer har same namn, men ulikt innhald. |
| 446 | `syncing_vault_progress` | Syncing vault from external drive… | Synkroniserer kvelv frå ekstern stasjon… |
| 447 | `vault_sync_summary_message` | Vault sync complete:\n• Copied: %1$d\n• Renamed (name conflict): %2$d\n• Skipped (identical): %3$d\n• Failed: %4$d | Kvelvsynkronisering fullført:\n• Kopiert: %1$d\n• Gjeve nytt namn (namnekonflikt): %2$d\n• Hoppa over (identisk): %3$d\n• Mislykkast: %4$d |
| 448 | `vault_sync_nothing_to_sync` | No pending CLI-encrypted media (pending_sync) was found in the selected folder. | Ingen ventande CLI-krypterte medium (pending_sync) vart funne i den valde mappa. |
| 449 | `vault_sync_same_folder_error` | The selected source folder is the same as your active vault. | Den valde kjeldemappa er den same som det aktive kvelvet ditt. |
| 450 | `use_for_this_album` | Use for this album only | Bruk berre for dette albumet |
| 460 | `export_encrypted_vault` | Export encrypted vault | Eksporter kryptert kvelv |
| 461 | `export_vault_only_header` | Export folder containing only .vault file | Eksporter mappe som berre inneheld .vault-fil |
| 462 | `export_vault_entire_folder` | Export entire folder | Eksporter heile mappa |
| 463 | `export_vault_only_header_info` | To add media items encrypted on other devices using the supported CLI tool to the encrypted vault on your phone, you only need to use a folder named Secrets containing the .vault file. | For å leggja til medieelement som er krypterte på andre einingar med det støtta CLI-verktøyet i det krypterte kvelvet på telefonen din, treng du berre å bruka ei mappe kalla Secrets som inneheld .vault-fila. |
| 464 | `exporting_vault_progress` | Exporting encrypted vault… | Eksporterer kryptert kvelv… |
| 465 | `vault_export_same_folder_error` | The export destination cannot be the active vault folder or inside it. | Eksportmålet kan ikkje vera den aktive kvelvmappa eller liggja inne i ho. |
| 466 | `conflict_handling_standard_dialog_summary` | Standard dialog | Standard dialog |
| 467 | `conflict_handling_smart_dialog_summary` | Smart dialog | Smart dialog |
| 468 | `conflict_handling_auto_summary` | Automatic (Experimental) | Automatisk (eksperimentelt) |
| 469 | `conflict_handling_standard_dialog_short` | Standard dialog (Default — Checks filename only, like original Fossify Gallery) | Standard dialog (Standard — Sjekkar berre filnamnet, som den opphavlege Fossify Gallery) |
| 470 | `skipped_encrypt_files_mode_label` | Manage skipped files during encryption | Handsama filer som vart hoppa over under kryptering |
| 471 | `skipped_encrypt_files_info_message` | Choose whether files skipped in the source folder during encryption should be kept or deleted for security. This choice also applies to album conflicts during album encryption (see setting below) when the source album is merged into an existing album at the destination. | Vel om filer som vart hoppa over i kjeldemappa under kryptering skal behaldast eller slettast av tryggleiksomsyn. Dette valet gjeld òg for albumkonfliktar under albumkryptering (sjå innstillinga under) når kjeldealbumet vert slått saman med eit eksisterande album på målet. |
| 472 | `skipped_crypto_files_ask` | Always ask (Default) | Spør alltid (Standard) |
| 473 | `skipped_crypto_files_keep` | Keep | Behald |
| 474 | `skipped_crypto_files_delete` | Delete | Slett |
| 475 | `skipped_crypto_files_encrypt_message` | The files you skipped were not transferred. For your privacy, you can delete these files. | Filene du hoppa over vart ikkje overførte. For personvernet ditt kan du sletta desse filene. |
| 476 | `skipped_crypto_files_decrypt_message` | The files you skipped were not transferred. You can delete these files. | Filene du hoppa over vart ikkje overførte. Du kan sletta desse filene. |
| 477 | `skipped_crypto_files_identical_encrypt_message` | Files that already exist in the destination folder were not transferred. For your privacy, you can delete these files. | Filer som alt finst i målmappa vart ikkje overførte. For personvernet ditt kan du sletta desse filene. |
| 478 | `skipped_crypto_files_identical_decrypt_message` | Files that already exist in the destination folder were not transferred. You can delete these files. | Filer som alt finst i målmappa vart ikkje overførte. Du kan sletta desse filene. |
| 479 | `skipped_crypto_files_both_encrypt_message` | The files you skipped and the files that already exist in the destination folder were not transferred. For your privacy, you can delete these files. | Filene du hoppa over og filene som alt finst i målmappa vart ikkje overførte. For personvernet ditt kan du sletta desse filene. |
| 480 | `skipped_crypto_files_both_decrypt_message` | The files you skipped and the files that already exist in the destination folder were not transferred. You can delete these files. | Filene du hoppa over og filene som alt finst i målmappa vart ikkje overførte. Du kan sletta desse filene. |
| 481 | `skipped_crypto_files_always_ask` | Always ask | Spør alltid |
| 482 | `delete_skipped_files_confirm_title` | Are you sure? | Er du sikker? |
| 483 | `delete_skipped_files_confirm_message` | Your files will be deleted! | Filene dine vert sletta! |
| 484 | `date_tie_break_label` | When content is identical but dates differ | Når innhaldet er identisk, men datoen er ulik |
| 485 | `date_tie_break_keep_target` | Keep the existing file\'s date (default) | Behald datoen til den eksisterande fila (standard) |
| 486 | `date_tie_break_use_source` | Use the source file\'s date | Bruk datoen til kjeldefila |
| 487 | `date_tie_break_ask` | Always ask | Spør alltid |
| 488 | `date_tie_break_hint` | Applies only to Smart dialog and Automatic mode. The Standard dialog is not affected. | Gjeld berre for Smart dialog og automatisk modus. Standard dialog vert ikkje påverka. |
| 489 | `date_tie_break_ask_info_title` | Why "Always ask" disables Smart dialog and Automatic mode | Kvifor \"Spør alltid\" slår av Smart dialog og automatisk modus |
| 490 | `date_tie_break_ask_info_message` | Smart dialog and Automatic mode exist for one reason: to skip files whose content is already present, so you only see the files that really need your attention — same name, different content. That is exactly the case where comparing thumbnails can reveal bit-rot.\n\nIf you choose "Always ask" here, every identical file with a different date comes back to you as a conflict. In Smart dialog you will see two thumbnails of the very same picture, with nothing to verify, and you can decide there. Automatic (Experimental) mode never shows a dialog, so "Always ask" is not available there — selecting Automatic falls back to "Keep the existing file's date".\n\nUse this option only if you deliberately want to review every date difference, for example to fix a wrong date by hand.\n\nNote: when content is bit-identical, the EXIF capture date is identical too. A date difference means one side lost its EXIF data and fell back to the file modification date (the copy date). | Smart dialog og automatisk modus finst av éin grunn: å hoppa over filer som alt er til stades, slik at du berre ser filene som verkeleg treng merksemda di — same namn, ulikt innhald. Det er nettopp i dette tilfellet at samanlikning av minibilete kan avdekkja bit-rot.\n\nViss du vel \"Spør alltid\" her, kjem kvar identisk fil med ein annan dato tilbake til deg som ein konflikt. I Smart dialog ser du to minibilete av det same biletet, utan noko å stadfesta, og kan avgjera der. Automatisk modus (eksperimentell) viser aldri dialog, så \"Spør alltid\" er ikkje tilgjengeleg der – når du vel Automatisk, blir det falla tilbake til \"Behald datoen til den eksisterande fila\".\n\nBruk dette valet berre viss du med vilje vil gå gjennom kvar einaste datoskilnad, til dømes for å retta ein feil dato for hand.\n\nMerk: når innhaldet er bit-identisk, er EXIF-opptaksdatoen òg identisk. Ein datoskilnad tyder at den eine sida mista EXIF-dataa sine og fall tilbake til endringsdatoen til fila (kopieringsdatoen). |
| 491 | `smart_conflict_counter` | %1$s (%2$d / %3$d) | %1$s (%2$d / %3$d) |
| 492 | `smart_conflict_incoming_label` | Incoming (New) | Innkommande (ny) |
| 493 | `smart_conflict_existing_label` | Existing (Target) | Eksisterande (mål) |
| 494 | `smart_conflict_corrupted_unreadable` | Corrupted or unreadable | Øydelagd eller uleseleg |
| 495 | `smart_conflict_integrity_failed` | Integrity check failed (Bit-rot / Corrupted) | Integritetssjekk feila (bit-rot / øydelagd) |
| 496 | `smart_conflict_tap_to_preview` | Tap either thumbnail to inspect full-size preview | Trykk på eit av minibileta for å sjå førehandsvisinga i full storleik |
| 497 | `smart_conflict_comparing` | Comparing file contents and dates… | Samanliknar filinnhald og datoar… |
| 498 | `smart_conflict_content_differs_warning` | File contents differ.\nIf these two files were supposed to be the same, data corruption may have occurred. Keeping both and inspecting them is recommended. | Filinnhaldet er ulikt.\nViss desse to filene skulle vore like, kan det ha oppstått dataskade. Det tilrår å behalda begge og granska dei. |
| 499 | `smart_conflict_date_taken_differs` | File contents are identical, creation (date taken) timestamps differ. | Filinnhaldet er identisk, men tidsstempla for oppretting (dato teken) er ulike. |
| 500 | `smart_conflict_modified_date_differs` | File contents are identical, modification dates differ. | Filinnhaldet er identisk, men endringsdatoane er ulike. |
| 501 | `smart_conflict_both_dates_differ` | File contents are identical, creation and modification dates differ. | Filinnhaldet er identisk, men opprettings- og endringsdatoane er ulike. |
| 502 | `smart_conflict_meta_date_taken` | Taken: %s | Teke: %s |
| 503 | `smart_conflict_meta_date_modified` | Modified: %s | Endra: %s |
| 504 | `album_type_icons` | Album type icons | Ikon for albumtype |
| 505 | `virtual_folders` | Virtual albums | Virtuelle album |
| 506 | `favorites_album` | Favorites | Favorittar |
| 507 | `excluded_folders_album` | Excluded folders | Ekskluderte mapper |
| 508 | `hidden_folders_album` | Hidden folders | Skjulte mapper |
| 509 | `temporarily_show_hidden_folders` | Temporarily show hidden folders | Syn skjulte mapper mellombels |
| 510 | `stop_showing_hidden_folders` | Stop showing hidden folders | Slutt å syna skjulte mapper |
| 511 | `unexclude` | Stop excluding | Slutt å ekskludera |
| 512 | `hide_folder` | Hide | Skjul |
| 513 | `unhide_folder` | Unhide | Syn att |
| 514 | `about_title` | About Calypso Gallery | Om Calypso Gallery |
| 515 | `about_version` | Version %1$s (%2$s) | Versjon %1$s (%2$s) |
| 516 | `about_fork_description` | Calypso Gallery is a security-hardened, independently maintained personal fork of Fossify Gallery. Thanks to the original authors and contributors of Fossify Gallery. It is an unofficial project and is not affiliated with, endorsed by, or supported by the Fossify organization. | Calypso Gallery er ein tryggleiksherda, uavhengig vedlikehalden personleg fork av Fossify Gallery. Takk til dei opphavlege forfattarane og bidragsytarane til Fossify Gallery. Dette er eit uoffisielt prosjekt og er ikkje tilknytt, godkjent eller støtta av Fossify-organisasjonen. |
| 517 | `about_modification_notice` | This distribution is a modified version of Fossify Gallery v1.14.2 (2688360, 07-11-2026). All fork-specific modifications are documented in FORK_CHANGELOG.md. | Denne distribusjonen er ein endra versjon av Fossify Gallery v1.14.2 (2688360, 07-11-2026). Alle forksspesifikke endringar er dokumenterte i FORK_CHANGELOG.md. |
| 518 | `about_license_heading` | License | Lisens |
| 519 | `about_gpl_notice` | This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 of the License.\n\nThis program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.\n\nYou should have received a copy of the GNU General Public License along with this program. If not, use the license action below or visit https://www.gnu.org/licenses/. | Dette programmet er fri programvare: du kan distribuera det og/eller endra det i samsvar med vilkåra i GNU General Public License som publisert av Free Software Foundation, versjon 3 av lisensen.\n\nDette programmet vert distribuert i håp om at det skal vera nyttig, men UTAN NOKON GARANTI; utan ein gitt garanti for SALJGBARHEIT eller EIGNA FOR EIT FØREMÅL. Sjå GNU General Public License for fleire detaljar.\n\nDu skulle ha motteke ein kopi av GNU General Public License saman med dette programmet. Viss ikkje, bruk lisenshandlinga under eller besøk https://www.gnu.org/licenses/. |
| 520 | `about_read_gpl_license` | Read the GNU GPL v3 license | Les GNU GPL v3-lisensen |
| 522 | `about_source_heading` | Source code | Kjeldekode |
| 523 | `about_corresponding_source_notice` | The complete corresponding source for this fork is kept in the fork repository. Tagged releases also have a matching source archive. The repository contains the build scripts, dependency declarations, and complete fork history needed to inspect and rebuild the project. | Den fullstendige tilhøyrande kjeldekoden for denne forken finst i fork-repositoriet. Merkelagde utgåver har òg eit tilhøyrande kjeldearkiv. Repositoriet inneheld byggjeskripta, avhengighetserklæringane og den fullstendige fork-historikken som trengst for å granska og byggja prosjektet på nytt. |
| 524 | `about_fork_source` | Fork source code and corresponding source | Kjeldekode for forken og tilhøyrande kjelde |
| 525 | `about_release_sources` | Release source archives | Kjeldearkiv for utgåver |
| 526 | `about_fork_issues` | Fork issue tracker | Feilsporar for forken |
| 527 | `about_upstream_source` | Upstream Fossify Gallery source code | Kjeldekode for oppstraums Fossify Gallery |
| 528 | `about_upstream_project` | Upstream Fossify project | Oppstraums Fossify-prosjektet |
| 529 | `about_help_heading` | Help and legal information | Hjelp og juridisk informasjon |
| 530 | `about_faq` | Frequently asked questions | Ofte stilte spørsmål |
| 531 | `about_third_party_licenses` | Third-party licenses | Lisensar frå tredjepart |
| 532 | `gpl_license_title` | GNU General Public License v3 | GNU General Public License v3 |
| 537 | `argon2_profile_title` | Brute-Force resistance | Motstand mot brute-force |
| 541 | `brute_force_time_title` | Targeted vault unlock time | Målsetnad for opplåsingstid for kvelvet |
| 542 | `brute_force_time_hint` | Select the time spent during opening the encrypted vault. Keeping this value high provides extra security by making brute-force attacks harder. | Vel tida som blir brukt på å opne det krypterte kvelvet. Å halde denne verdien høg gir ekstra tryggleik ved å gjere brute force-åtak vanskelegare. |
| 543 | `brute_force_time_min_hint` | The lower bound is this device's safe standard time. | Nedre grense er den trygge standardtida til denne eininga. |
| 544 | `brute_force_time_value_device` | %1$.1f s (on this device) | %1$.1f s (på denne eininga) |
| 545 | `brute_force_time_out_of_range` | This time is above the selectable maximum (10 s). Tap to change it. | Denne tida er over det valbare maksimumnivået (10 s). Trykk for å endre ho. |
| 546 | `brute_force_time_value` | %1$.1f s | %1$.1f s |
| 547 | `brute_force_actual_params` | Stored: %1$d MiB / %2$d rounds | Lagra: %1$d MiB / %2$d rundar |
| 548 | `brute_force_clamped` |  (clamped) |  (avgrensa) |
| 554 | `show_pin_dots` | Show a dot for each PIN digit | Vis ein prikk for kvart siffer når PIN-koden blir skriven inn |
| 555 | `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | Vis minibilete for album ved kryptering |
| 556 | `encrypt_thumbnails_notice_title` | Album thumbnails view | Vising med albumminibilete |
| 557 | `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | Når du krypterer filer frå det vanlege galleriet, blir framside-minibileta for dei krypterte albuma dine viste på skjermen. Alle som ser skjermen din kan sjå førehandsvisingar av dei private albuma dine. |

## Settings Headers, Font Options & File Encryption Info

Added/overridden in `values-nn/strings.xml` for Settings section headers, font picker options (`Monospace` standardized), and file-only encryption info dialog:

| # | Key (`name`) | English | Norwegian Nynorsk (`values-nn/strings.xml`) |
|--:|---|---|---|
| 1 | `color_customization` | Look & feel | Utsjånad og kjensle |
| 2 | `application_settings` | Application | Applikasjon |
| 3 | `video_playback_settings` | Video playback | Videoavspeling |
| 4 | `thumbnails_and_scrolling_settings` | Thumbnails & scrolling | Minibilete og rulling |
| 5 | `media_viewer_settings` | Media viewer | Medievisar |
| 6 | `security_and_vault_settings` | Security & encrypted vault | Tryggleik og kryptert kvelv |
| 7 | `file_operations` | File operations | Filoperasjonar |
| 8 | `recycle_bin` | Recycle bin | Papirkorg |
| 9 | `migrating` | Migrating | Overføring |
| 10 | `font_system_default` | System default | Systemstandard |
| 11 | `font_monospace` | Monospace | Monospace |
| 12 | `app_font` | App font | App-skrifttype |
| 13 | `select_font_file` | Select font file… | Vel skrifttypefil… |
| 14 | `encrypt_files_info_message` | Folder & File Structure:\n• When an unencrypted album is encrypted, it is converted into an encrypted subfolder inside the vault (Secrets).\n• Both the folder name and all file names/contents inside it are encrypted, so nothing is readable outside the app. | Mappe- og filstruktur:\n• Når eit ukryptert album blir kryptert, blir det gjort om til ei kryptert undermappe inne i kvelvet (Secrets).\n• Både mappenamnet og alle filnamn og filinnhald inni det blir krypterte, slik at ingenting er leseleg utanfor appen. |

## Missing UI strings added (this revision)

`org.fossify:commons:7.1.3` does not provide these keys for Norwegian Nynorsk, and `unlocking_encrypted_vault` was missing from the app-owned resources, so local overrides were added to `values-nn/strings.xml`.

| Key (`name`) | English source | Norwegian Nynorsk | Notes |
|---|---|---|---|
| `search_in_placeholder` | Search in %s | Søk i %s | fossify-commons override; `%s` = album/folder name |
| `open_biometric_dialog` | Open biometric ID verification dialog | Opne dialog for biometrisk ID-verifisering | fossify-commons override; Biometrics tab of the inherited security dialog |
| `authenticate` | Authenticate | Autentiser | fossify-commons override; system biometric prompt title |
| `unlocking_encrypted_vault` | Unlocking encrypted vault… | Låser opp det krypterte hvelvet… | App-owned key; consistent with `hvelv` terminology |

## Appearance — Custom Colors & Saved Themes (9 keys)

Added to `values-nn/strings.xml` for the Appearance settings **Custom colors** section and **Saved themes** workflow (English source strings in `values/strings.xml` were also completed):

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `custom_colors` | Custom colors | Eigendefinerte fargar | Appearance settings section header |
| 2 | `saved_themes` | Saved themes | Lagra tema | Appearance settings row and dialog title |
| 3 | `save_theme` | Save theme | Lagra tema | Positive dialog button to save current custom theme |
| 4 | `theme_saved` | Theme saved | Tema lagra | Toast shown after saving a custom theme |
| 5 | `theme_already_saved` | This theme is already saved | Dette temaet er allereie lagra | Toast shown when the current palette is already saved or built-in |
| 6 | `no_saved_themes` | No saved themes yet | Ingen lagra tema enno | Empty state message in the Saved themes dialog |
| 7 | `custom_theme_name` | Custom theme | Eigendefinert tema | Base name for newly saved custom themes (suffixed with index) |
| 8 | `discard_changes_question` | Do you want to save your changes? | Vil du lagra endringane dine? | Prompt shown when switching themes with unsaved custom color changes |
| 9 | `continue_without_saving` | Continue without saving | Hald fram utan å lagra | Negative dialog button to discard unsaved custom color changes |

## Onboarding & Full-Screen Permission Flow (29 keys)

Added to `values-nn/strings.xml` for the 3-screen first-launch welcome and full-screen permission flow (unsupported system locales fall back cleanly to English in `values/strings.xml`). Also removed the retired `auto_backup_prompt_message` key since auto-backup is now enabled by default and always shown in Settings.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `onboarding_motto` | No sign-up, no cloud, just your gallery. | Inga registrering, inga sky, berre galleriet ditt. | Welcome screen tagline |
| 2 | `onboarding_offline_title` | Completely Offline | Heilt fråkopla | Welcome card 1 title |
| 3 | `onboarding_offline_desc` | Never connects to the internet. Your data belongs only to you. | Koplar seg aldri til internett. Dataa dine høyrer berre til deg. | Welcome card 1 description |
| 4 | `onboarding_vault_title` | Encrypted Vault | Kryptert kvelv | Welcome card 2 title |
| 5 | `onboarding_vault_desc` | Encrypt your photos and videos. No one else can access them. | Krypter bileta og videoane dine. Ingen andre kan få tilgang. | Welcome card 2 description |
| 6 | `onboarding_albums_title` | Playlists for your photos | Spelelister for bileta dine | Welcome card 3 title |
| 7 | `onboarding_albums_desc` | Virtual albums let you bring the files you want to see together in a single album, without moving them between folders or creating copies on disk. Unlike a regular copy, they use no extra storage because only the original file is kept on disk. You can add the same file to as many albums as you like, while your folder structure stays exactly as it is. | Virtuelle album lèt deg samle filene du vil sjå saman i eitt enkelt album, utan å flytte dei mellom mapper eller lage kopiar på disken. I motsetnad til vanleg kopiering brukar dei ikkje ekstra lagringsplass, sidan berre originalfila finst på disken. Du kan leggje same fil til så mange album du vil, medan mappe-strukturen din blir verande uendra. | Welcome card 3 description |
| 8 | `onboarding_media_permission_note` | Media access permission is required to display your photos and videos. | Tilgang til media er nødvendig for å syna bileta og videoane dine. | Welcome footer media permission note |
| 9 | `onboarding_continue` | Continue | Hald fram | Welcome primary button |
| 10 | `onboarding_media_required_title` | Full media access required | Full medietilgang krevst | Media permission screen title |
| 11 | `onboarding_media_required_desc` | Calypso Gallery needs full access to display all your photos and videos. | Calypso Gallery treng full tilgang for å syna alle bileta og videoane dine. | Media permission screen description |
| 12 | `onboarding_media_steps_header` | How to enable permission | Slik gjev du tilgang | Settings steps card header |
| 13 | `onboarding_media_step_1` | Settings | Innstillingar | Settings guide step 1 |
| 14 | `onboarding_media_step_2` | Permissions | Løyve | Settings guide step 2 |
| 15 | `onboarding_media_step_3` | Photos and videos | Bilete og videoar | Settings guide step 3 |
| 16 | `onboarding_media_step_4` | Allow all | Tillat alle | Settings guide step 4 (final) |
| 17 | `onboarding_media_required_hint` | Once access is granted, your gallery will open automatically when you return to the app. | Når tilgang er gjeven, opnar galleriet automatisk når du går attende til appen. | Media permission screen return hint |
| 18 | `onboarding_go_to_settings` | Go to settings | Gå til innstillingar | Media permission primary button |
| 19 | `onboarding_close` | Close | Lukk | Media permission secondary button |
| 20 | `onboarding_all_files_title` | All files access | Tilgang til alle filer | All files access screen title |
| 21 | `onboarding_all_files_desc` | All files access is recommended for the Encrypted Vault and seamless file management. | Tilgang til alle filer er tilrådd for kryptert kvelv og saumlaus filhandtering. | All files access screen subtitle |
| 22 | `onboarding_all_files_vault_title` | Encrypted Vault and hidden folders | Kryptert kvelv og skjulte mapper | All files card 1 title |
| 23 | `onboarding_all_files_vault_desc` | Manage your encrypted files and hidden folders without system restrictions. | Handter krypterte filer og skjulte mapper utan systemavgrensingar. | All files card 1 description |
| 24 | `onboarding_all_files_backup_title` | Don\'t lose your Favorites and Virtual Albums | Ikkje mist favorittane og dei virtuelle albuma dine | All files card 2 title |
| 25 | `onboarding_all_files_backup_desc` | Keep your favorites and virtual albums automatically backed up on your device even if you accidentally uninstall the app. You can turn off automatic backup anytime in app settings. | Sjølv om du ved eit uhell slettar appen, vert favorittane og dei virtuelle albuma dine automatisk tryggingskopierte på eininga. Du kan når som helst slå av automatisk tryggingskopiering i appinnstillingane. | All files card 2 description |
| 26 | `onboarding_all_files_offline_title` | Still completely on your device | Framleis heilt på eininga di | All files card 3 title |
| 27 | `onboarding_all_files_offline_desc` | The app stays completely offline, this permission is used only for local file operations. | Appen held fram med å verka fråkopla, dette løyvet vert berre nytta til lokale filoperasjonar. | All files card 3 description |
| 28 | `onboarding_grant_access` | Grant access | Gjev tilgang | All files primary button |
| 29 | `onboarding_not_now` | Not now | Ikkje no | All files secondary button |

## Vault Lock & Album Header Polish (4 keys)

Added to `values-nn/strings.xml` for the redesigned Vault Lock screen biometric button and album interior header.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `use_biometrics` | Use biometrics | Bruk biometri | Vault lock screen biometric button label |
| 2 | `media_header_items_count` | %d items | %d element | MediaActivity album header item count |
| 3 | `media_header_virtual_album` | Virtual album · %d items | Virtuelt album · %d element | MediaActivity virtual album header subtitle |
| 4 | `media_header_encrypted_album` | Encrypted album · %d items | Kryptert album · %d element | MediaActivity encrypted album header subtitle |
## Appearance Live Preview (4 keys)

Added to `values-nn/strings.xml` for the live Appearance preview card and WCAG contrast warning.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `appearance_preview` | Preview | Førehandsvising | Appearance live preview section header |
| 2 | `appearance_preview_text` | Your memories, your colors | Minna dine, fargane dine | Appearance preview sample headline |
| 3 | `appearance_preview_button` | Sample button | Dømeknapp | Appearance preview sample button |
| 4 | `appearance_contrast_warning` | Low contrast: text %1$.1f:1, button %2$.1f:1. Increase it for readability. | Låg kontrast: tekst %1$.1f:1, knapp %2$.1f:1. Auk kontrasten for betre lesbarheit. | WCAG contrast warning in Appearance preview |

## Vault Privacy Input Toggle (1 key)

Added to `values-nn/strings.xml` for the optional shoulder-surfing protection switch (default off).

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `hide_vault_key_presses` | Hide key presses when entering vault password | Skjul tastetrykk ved inntasting av kvelvpassord | Settings switch to hide PIN/password key press feedback |

## PIN Dot Indicator Setting (1 key)

Added to `values-nn/strings.xml` for the optional per-digit PIN dot indicator (default off; only shown for PINs of at most 16 digits).

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_pin_dots` | Show a dot for each PIN digit | Vis ein prikk for kvart siffer når PIN-koden blir skriven inn | Settings switch; hidden for alphanumeric vaults and PINs longer than 16 digits |

## KDF Unlock-Time Hint Revision (this revision)

Updated `brute_force_time_hint` and added `brute_force_time_min_hint` in `values-nn/strings.xml`. The lower-bound sentence is appended only when the device's measured safe floor is above 1.0 s.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_time_hint` | Select the time spent during opening the encrypted vault. Keeping this value high provides extra security by making brute-force attacks harder. | Vel tida som blir brukt på å opne det krypterte kvelvet. Å halde denne verdien høg gir ekstra tryggleik ved å gjere brute force-åtak vanskelegare. | Explanation shown in the target vault unlock time dialog |
| 2 | `brute_force_time_min_hint` | The lower bound is this device's safe standard time. | Nedre grense er den trygge standardtida til denne eininga. | Appended only when minSec > 1.0 |

## Biometric Unavailability Explanation (this revision)

Added to `values-nn/strings.xml`. The Settings row now stays visible when a vault exists; if the device only has weak (Class 2) biometrics or cannot create a hardware-backed key, the row is disabled and these strings explain why in a dialog and under the row. They replace the short `no_biometric_hardware_or_enrolled` toast. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_biometric_unavailable_title` | Biometric vault access unavailable | Biometrisk tilgang til kvelvet er ikkje tilgjengeleg | Dialog title |
| 2 | `vault_biometric_unavailable_no_hardware` | This device has no strong biometric hardware (fingerprint or Class 3 face unlock). Vault biometric access is unavailable; use your PIN or password. | Denne eininga har ikkje sterk biometrisk maskinvare (fingeravtrykk eller andletsgjenkjenning i klasse 3). Biometrisk tilgang til kvelvet er ikkje tilgjengeleg; bruk PIN-koden eller passordet ditt. | `BIOMETRIC_ERROR_NO_HARDWARE` |
| 3 | `vault_biometric_unavailable_none_enrolled` | No strong biometric is enrolled. Weak face unlock is not accepted; enrol a fingerprint or a Class 3 face unlock in system settings. | Det er ikkje registrert sterk biometri. Svak andletsgjenkjenning blir ikkje godteken; registrer eit fingeravtrykk eller andletsgjenkjenning i klasse 3 i systeminnstillingane. | `BIOMETRIC_ERROR_NONE_ENROLLED`; weak face unlock rejected |
| 4 | `vault_biometric_unavailable_hw_unavailable` | The biometric sensor is temporarily unavailable. Try again later. | Den biometriske sensoren er mellombels utilgjengeleg. Prøv igjen seinare. | `BIOMETRIC_ERROR_HW_UNAVAILABLE` |
| 5 | `vault_biometric_unavailable_security_update` | Biometrics require a security update before they can be used. | Biometri krev ei tryggleiksoppdatering før ho kan brukast. | `BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED` |
| 6 | `vault_biometric_unavailable_no_secure_key` | A hardware-backed key (TEE/StrongBox) could not be created on this device. Vault biometric access is disabled for security reasons. | Det kunne ikkje opprettast ein maskinvarebeskytta nøkkel (TEE/StrongBox) på denne eininga. Biometrisk tilgang til kvelvet er deaktivert av tryggleiksgrunnar. | `canAuthenticate()` succeeded but no TEE/StrongBox key |
| 7 | `vault_biometric_unavailable_generic` | Vault biometric access is unavailable on this device. Enrol a fingerprint or a strong face unlock in system settings, or use your PIN or password. | Biometrisk tilgang til kvelvet er ikkje tilgjengeleg på denne eininga. Registrer eit fingeravtrykk eller sterk andletsgjenkjenning i systeminnstillingane, eller bruk PIN-koden eller passordet ditt. | Fallback explanation |

## Password Reminder Strings (this revision)

Added/updated in `values-nn/strings.xml`. The reminder is shown in-app when the vault is opened and no password/PIN unlock happened during the configured interval. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_password_reminder` | Remind me to enter my credentials | Minne meg på å skrive inn påloggingsinformasjonen min regelmessig |  |
| 2 | `vault_password_reminder_disabled` | Off | Av |  |
| 3 | `vault_password_reminder_weeks` | %d weeks | %d veker |  |
| 4 | `vault_password_reminder_months` | %d months | %d månader |  |
| 5 | `vault_password_reminder_dialog_title` | Reminder interval | Påminningsintervall |  |
| 6 | `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | Om du ikkje opnar det krypterte kvelvet ved å skrive inn påloggingsinformasjonen din i denne perioden, minner vi deg på det. |  |
| 7 | `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | Vi sender deg regelmessige påminningar slik at du ikkje gløymer påloggingsinformasjonen din. Du kan slå dette av i Innstillingar → Kryptert kvelv → Minne meg på å skrive inn påloggingsinformasjonen min regelmessig. |  |
| 8 | `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | Om du vel å logge inn med biometri, må du hugse at du framleis må kjenne påloggingsinformasjonen din. |  |
| 9 | `vault_password_saved_title` | Have you saved your credentials? | Har du lagra påloggingsinformasjonen din? |  |
| 10 | `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | Om du gløymer eller mister påloggingsinformasjonen din, mister du permanent tilgang til det krypterte kvelvet ditt. Sørg for at du har lagra påloggingsinformasjonen ein stad før du held fram. Bruk av ein passordbehandlar blir tilrådd. |  |
| 11 | `vault_password_saved_confirm` | Yes, I saved it | Ja, eg har lagra det |  |
| 12 | `vault_password_saved_later` | I will save it | Eg skal lagre det |  |
| 13 | `vault_password_reminder_due_title` | Do you still remember your vault credentials? | Hugsar du framleis påloggingsinformasjonen til kvelvet ditt? |  |
| 14 | `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | Du har ikkje opna det krypterte kvelvet ved å skrive inn påloggingsinformasjonen din i denne perioden. Påloggingsinformasjonen din er den einaste måten å gjenopprette kvelvet på. |  |
| 15 | `vault_password_reminder_verify_title` | Confirm your credentials | Stadfest påloggingsinformasjonen din |  |
| 16 | `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | Dette er ikkje ei opplåsing av kvelvet. Vi vil berre stadfeste at du framleis kjenner påloggingsinformasjonen din. |  |
| 17 | `vault_password_reminder_verified` | Credentials confirmed | Påloggingsinformasjonen er stadfesta |  |
| 18 | `vault_password_reminder_not_now` | Not now | Ikkje no |  |
| 19 | `vault_password_reminder_forgot_title` | Do not remember your credentials? | Hugsar du ikkje påloggingsinformasjonen din? |  |
| 20 | `vault_password_reminder_forgot_steps` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — this does not move the vault.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. You can archive the current vault and create a new one, copy the encrypted data for another device, or delete the vault folder at %1$s with a file manager (cannot be undone). | 1. Lås opp med biometri.\n2. Kopier dei krypterte dataene.\n3. Innstillingar → Arkiver det krypterte kvelvet og opprett eit nytt.\n\nOm biometri ikkje verkar: arkiver, kopier eller slett mappa %1$s med ein filbehandlar. |  |
| 21 | `vault_password_reminder_verify_action` | Verify my credentials | Stadfest påloggingsinformasjonen min |  |
| 22 | `vault_password_reminder_forgot_action` | I don't remember | Eg hugsar ikkje |  |
| 23 | `vault_password_reminder_open_settings` | Open settings | Opne innstillingar |  |
| 24 | `empty_encrypted_vault` | Delete encrypted vault | Slett kryptert kvelv | Renamed label |

## Vault Archive & Forgot-Password Strings (this revision)

Added/updated in `values-nn/strings.xml`. Archive moves the old vault; export copies it; deletion is left to the file manager (ADR 0007). English source: `values/strings.xml`.

| # | Key (`name`) | English | Norwegian Nynorsk |
|--:|---|---|---|
| 1 | `archive_vault` | Archive encrypted vault | Arkiver kryptert kvelv |
| 2 | `archive_vault_summary` | Moves the old vault to the archive and creates a new one | Flyttar det gamle kvelvet til arkivet og lagar eit nytt |
| 3 | `archive_vault_confirm` | The current vault will be moved to the archive and a new vault will be created in the default location. Nothing is deleted. To use the vault on another device, use Export encrypted vault — it copies the files and the current vault stays where it is. | Det noverande kvelvet blir flytta til arkivet og eit nytt blir laga på standardstaden. Ingenting blir sletta. For bruk på ein annan eining, bruk Eksporter kryptert kvelv — det kopierer og kvelvet blir liggjande. |
| 4 | `archive_vault_success` | Vault archived. Location: %1$s | Kvelvet er arkivert. Plassering: %1$s |
| 5 | `archive_vault_failed` | Could not archive the vault. Nothing was changed. | Klarte ikkje å arkivere kvelvet. Ingenting vart endra. |
| 6 | `select_archived_vault` | Select from archived vaults | Vel frå arkiverte kvelv |
| 7 | `archived_vault_indexed` | %1$d. archived vault | %1$d. arkivert kvelv |
| 8 | `archived_vault_unknown_date` | Encrypted vault with unknown date | Kryptert kvelv med ukjend dato |
| 9 | `archived_vault_invalid` | Invalid archive entry | Ugyldig arkivoppføring |
| 10 | `archived_vault_invalid_message` | Vault header not found at %1$s. You can delete this folder with a file manager. | Fann ikkje kvelvheader i %1$s. Du kan slette mappa med ein filbehandlar. |
| 11 | `copy_path` | Copy path | Kopier sti |
| 12 | `faq_forgot_password_title` | I forgot my encrypted vault password, what can I do? | Eg har gløymd passordet til det krypterte kvelvet, kva kan eg gjere? |
| 13 | `faq_forgot_password_text` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — copying is not moving; the original stays in place.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. To create a new vault in the same location as the inaccessible vault, you can reset, export, or archive your current vault from Settings. You can also check the disk location of the folder containing your encrypted vault in Settings to delete or move your vault from there. Deletion cannot be undone. | 1. Lås opp med biometri.\n2. Kopier (eksporter) dei krypterte dataene — kopiering er ikkje flytting; originalen blir verande.\n3. Innstillingar → Arkiver det krypterte kvelvet og opprett eit nytt.\n\nOm biometri heller ikkje kan låse opp, er kvelvet utilgjengeleg. For å opprette eit nytt kvelv på same staden som det utilgjengelege kvelvet, kan du tilbakestille, eksportere eller arkivere det noverande kvelvet frå Innstillingar. Du kan òg sjå plasseringa på disken for mappa som inneheld det krypterte kvelvet i Innstillingar, for å slette eller flytte kvelvet derfrå. Sletting kan ikkje angrast. |
| 14 | `vault_password_reminder_forgot_steps` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — this does not move the vault.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. You can archive the current vault and create a new one, copy the encrypted data for another device, or delete the vault folder at %1$s with a file manager (cannot be undone). | 1. Lås opp med biometri.\n2. Kopier dei krypterte dataene.\n3. Innstillingar → Arkiver det krypterte kvelvet og opprett eit nytt.\n\nOm biometri ikkje verkar: arkiver, kopier eller slett mappa %1$s med ein filbehandlar. |

## Unarchive Strings (this revision)

Added to `values-nn/strings.xml`. Unarchive moves the vault back to its recorded original location; no swap, no password.

| # | Key | English | Norwegian Nynorsk |
|--:|---|---|---|
| 1 | `unarchive_vault` | Unarchive vault | Ta ut av arkivet |
| 2 | `unarchive_vault_summary` | Moves the vault back to its location before archiving | Flyttar kvelvet tilbake til plasseringa før arkivering |
| 3 | `unarchive_vault_confirm` | The vault will be moved back to its original location. No password is required. Continue? | Kvelvet blir flytta tilbake til originalplasseringa. Ingen passord krevst. Halde fram? |
| 4 | `unarchive_vault_success` | The vault was moved back to its original location. | Kvelvet er flytta tilbake. |
| 5 | `unarchive_vault_blocked` | Another vault is located where this vault used to be. Archive that vault first, then unarchive this one. | På den tidlegare plasseringa ligg eit anna kvelv. Arkiver det først, og ta deretter dette ut av arkivet. |
| 6 | `unarchive_vault_merge` | Combine data into one vault | Slå saman data i eitt kvelv |
| 7 | `unarchive_vault_merge_steps` | Unlock the archived vault with its password, export the files in decrypted form, then import them into the other vault. The existing conflict-handling modes apply. | Lås opp det arkiverte kvelvet med passord, eksporter filene dekryptert og importer dei i det andre kvelvet. |
| 8 | `archived_vault_activated` | The vault is open from the archive. Use Settings → Unarchive vault to move it back to its original location. | Kvelvet er opna frå arkivet. Bruk Innstillingar → Ta ut av arkivet. |

## Export Target Conflict Strings (this revision)

Added to `values-nn/strings.xml`. Export now targets `<picked>/Calypso Gallery/Secrets` and is blocked when the target holds a different vault.

| # | Key | English | Norwegian Nynorsk |
|--:|---|---|---|
| 1 | `export_vault_different_vault` | The destination already contains a different encrypted vault. Export was cancelled to protect it. Choose an empty folder. | Målmappa inneheld allereie eit anna kryptert kvelv. Eksporten vart avbroten for å verne det. Vel ei tom mappe. |
| 2 | `export_vault_unknown_content` | The destination contains encrypted files but no vault header. Export was cancelled to avoid mixing vaults. | Målmappa inneheld krypterte filer, men ingen kvelvheader. Eksporten vart avbroten. |

## Existing Vault Time Recalculation (this revision)





Added `brute_force_time_value_device` and `brute_force_time_out_of_range` to `values-nn/strings.xml`. The Settings/vault-setup summary now shows the existing vault's real unlock time on the current device (measured on unlock, otherwise estimated from the portable `.vault` KDF cost), with a note when it exceeds the 10 s maximum, showing only the stored parameters when this device has no measurement yet.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_time_value_device` | %1$.1f s (on this device) | %1$.1f s (på denne eininga) | Value shown for an existing vault |
| 2 | `brute_force_time_out_of_range` | This time is above the selectable maximum (10 s). Tap to change it. | Denne tida er over det valbare maksimumnivået (10 s). Trykk for å endre ho. | Shown when the real time exceeds 10 s |

## Silent identical-skip toast & Automatic mode date tie-break (this revision)

Added the `identical_files_skipped` plural and revised `date_tie_break_ask_info_message` in `values-nn/strings.xml`. Smart dialog and Automatic mode now report silently skipped, byte-identical files at the end of an operation with a short toast; identical files with different dates that were reviewed in the thumbnail conflict dialog are excluded. "Always ask" can no longer be selected in Automatic (Experimental) mode and falls back to keeping the existing file's date. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `identical_files_skipped` | one: "%d identical file skipped" / other: "%d identical files skipped" | one: "%d identisk fil hoppa over" / other: "%d identiske filer hoppa over" | Short end-of-operation toast in Smart/Automatic mode |
| 2 | `date_tie_break_ask_info_message` | Smart dialog and Automatic mode exist for one reason: to skip files whose content is already present, so you only see the files that really need your attention — same name, different content. That is exactly the case where comparing thumbnails can reveal bit-rot.\n\nIf you choose "Always ask" here, every identical file with a different date comes back to you as a conflict. In Smart dialog you will see two thumbnails of the very same picture, with nothing to verify, and you can decide there. Automatic (Experimental) mode never shows a dialog, so "Always ask" is not available there — selecting Automatic falls back to "Keep the existing file's date".\n\nUse this option only if you deliberately want to review every date difference, for example to fix a wrong date by hand.\n\nNote: when content is bit-identical, the EXIF capture date is identical too. A date difference means one side lost its EXIF data and fell back to the file modification date (the copy date). | Smart dialog og automatisk modus finst av éin grunn: å hoppa over filer som alt er til stades, slik at du berre ser filene som verkeleg treng merksemda di — same namn, ulikt innhald. Det er nettopp i dette tilfellet at samanlikning av minibilete kan avdekkja bit-rot.\n\nViss du vel \"Spør alltid\" her, kjem kvar identisk fil med ein annan dato tilbake til deg som ein konflikt. I Smart dialog ser du to minibilete av det same biletet, utan noko å stadfesta, og kan avgjera der. Automatisk modus (eksperimentell) viser aldri dialog, så \"Spør alltid\" er ikkje tilgjengeleg der – når du vel Automatisk, blir det falla tilbake til \"Behald datoen til den eksisterande fila\".\n\nBruk dette valet berre viss du med vilje vil gå gjennom kvar einaste datoskilnad, til dømes for å retta ein feil dato for hand.\n\nMerk: når innhaldet er bit-identisk, er EXIF-opptaksdatoen òg identisk. Ein datoskilnad tyder at den eine sida mista EXIF-dataa sine og fall tilbake til endringsdatoen til fila (kopieringsdatoen). | Revised: "Always ask" unavailable in Automatic; falls back to keep-target date |

## New strings (biometric setup, device-owner check, archive size)

| Key | Translation |
|---|---|
| `vault_biometric_setup_continue` | Hald fram |
| `device_owner_verify_title` | Stadfest eigar av eininga |
| `device_owner_verify_subtitle` | Stadfest med biometri eller skjermlås for eininga for å halde fram. Kvelvpassordet er ikkje nødvendig. |
| `archive_total_size_title` | Arkivlager |
| `archive_total_size` | Samla storleik på arkiverte kvelv: %1$s |

## Weak password confirmation

| Key | Translation |
|---|---|
| `weak_password_warning_title` | Veikt passord |
| `weak_password_warning_message` | Dette passordet blir rekna som veikt. Eit lengre og meir komplekst passord er tilrådd for tryggleiken til kvelvet. Vil du halde fram likevel? |
| `weak_password_warning_continue` | Hald fram likevel |

## Minimalist Settings, Appearance Redesign & Recent Fork Strings (this revision)

| Key | English | Norwegian Nynorsk |
|---|---|---|
| `appearance_title` | Appearance | Utsjånad |
| `search_settings` | Search settings | Søk i innstillingar |
| `license_tink_title` | Google Tink (streaming AEAD and HKDF cryptography) | Google Tink (strøymande AEAD- og HKDF-kryptografi) |
| `license_rustcrypto_argon2_title` | RustCrypto Argon2 (native Argon2id key derivation) | RustCrypto Argon2 (native Argon2id-nøkkelutleiing) |
| `license_material_icons_title` | Material Design Icons (UI icons) | Material Design Icons (grensesnittikon) |
| `checking_password` | Checking password… | Kontrollerer passord… |
| `vault_same_password_title` | Same password | Same passord |
| `vault_same_password_message` | The new password is identical to the current vault password. Please choose a different one. | Det nye passordet er likt det noverande passordet for kvelvet. Ver venleg og vel eit anna. |
| `brute_force_time_with_params` | %1$.1f s (%2$d MiB / %3$d rounds) | %1$.1f s (%2$d MiB / %3$d rundar) |
| `brute_force_high_memory_warning` | Higher values use more memory. You may have trouble opening your vault on devices with 2 GB of RAM or less. If that happens, lower the unlock time in app settings and export the vault again. | Høgare verdiar bruker meir minne. Du kan få problem med å opne kvelvet på einingar med 2 GB RAM eller mindre. Om dette skjer, senkar du opningstida i appinnstillingane og eksporterer kvelvet på nytt. |
| `measuring_device_kdf_speed` | Measuring standard KDF speed on this device… | Måler standard KDF-snøggleik på denne eininga… |
| `kdf_settings_updated_successfully` | Brute-Force resistance updated for encrypted vault | Motstand mot brute force oppdatert for det krypterte kvelvet |
| `appearance_automatic` | Automatic | Automatisk |
| `follow_system_theme` | Follow system theme | Fylg systemtema |
| `follow_system_theme_summary` | Automatically switches between light and dark | Byter automatisk mellom lyst og mørkt tema |
| `theme_midnight_blue` | Midnight Blue | Midnattsblå |
| `theme_warm_paper` | Warm Paper | Varmt papir |
| `theme_deep_forest` | Deep Forest | Djup skog |
| `appearance_contrast_ok` | Good contrast · Text %1$.1f:1 · Button %2$.1f:1 | God kontrast · Tekst %1$.1f:1 · Knapp %2$.1f:1 |
| `appearance_backup_section` | Backup | Tryggingskopi |
| `backup_saved_themes_to_storage` | Back up saved themes to device storage | Tryggingskopier lagra tema til einingslager |
| `settings_group_general` | General | Generelt |
| `settings_group_folders_and_loading` | Folders and loading | Mapper og lasting |
| `settings_group_security` | Security | Tryggleik |
| `settings_group_vault_management` | Vault management | Kvelvhandsaming |
| `settings_group_playback` | Playback | Avspeling |
| `settings_group_gestures_and_tap` | Gestures and tap | Rørsler og trykk |
| `settings_group_display_and_motion` | Display and motion | Vising og rørsle |
| `settings_group_thumbnail_styles` | Thumbnail styles | Minibiletestilar |
| `settings_group_general_behavior` | General behavior | Generell åtferd |
| `settings_group_conflicts_and_crypto` | Conflicts and encryption rules | Konfliktar og krypteringsreglar |
| `settings_group_cleanup` | Cleanup | Opprydding |
| `settings_group_storage` | Storage | Lagring |
| `settings_group_settings_and_favorites` | Settings and favorites | Innstillingar og favorittar |
| `settings_group_vault_transfer` | Encrypted vault transfer | Overføring av kryptert kvelv |
| `settings_search_results` | Search results | Søkjeresultat |
| `settings_no_search_results` | No matching settings found. | Fann ingen innstillingar som passar. |

## Active keys added since 2688360 (7 November) - added in this revision

The following strings were added after the base commit `2688360` (7 November) and are now documented here. English source: `values/strings.xml` (or the corresponding license/defaults resource). Target source: `values-nn/strings.xml`.

| # | Key (`name`) | English | nn (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `about_copyright_notice` | Copyright © Fossify Gallery contributors\nCopyright © 2026 Calypso Gallery contributors | *(translatable="false"; not localized)* | |
| 2 | `app_name` | Calypso Gallery | *(translatable="false"; not localized)* | |
| 3 | `auto_biometric_prompt_on_vault_return` | Automatically show biometric prompt when returning to app | Vis biometrisk stadfesting automatisk når du går tilbake til appen | |
| 4 | `biometric_access_to_encrypted_vault` | Biometric access to encrypted vault | Biometrisk tilgang til kryptert kvelv | |
| 5 | `change_encrypted_vault_password` | Change encrypted vault password | Endre passord for kryptert kvelv | |
| 6 | `create_encrypted_vault` | Create or choose encrypted vault | Opprett eller vel kryptert kvelv | |
| 7 | `delete_auto_backup_confirm` | Delete device storage backups for the %1$s created while this setting was enabled? | Vil du slette tryggingskopiane på einingslagringa for %1$s som vart laga medan denne innstillinga var aktiv? | |
| 8 | `delete_auto_backup_target_both` | favorites and virtual albums | favorittar og virtuelle album | |
| 9 | `delete_auto_backup_target_favorites` | favorites | favorittar | |
| 10 | `delete_auto_backup_target_virtual_albums` | virtual albums | virtuelle album | |
| 11 | `empty_encrypted_vault_warning` | The encrypted vault (Secrets) and all its files will be permanently deleted. Are you sure? | Det krypterte kvelvet (Secrets) og alle filene i det vert sletta permanent. Er du sikker? | |
| 12 | `encrypted_vault` | Encrypted vault | Kryptert kvelv | |
| 13 | `encrypted_vault_emptied` | Encrypted vault emptied | Kryptert kvelv tømt | |
| 14 | `enter_new_password` | Enter new password | Skriv inn nytt passord | |
| 15 | `enter_new_pin` | Enter new PIN | Skriv inn ny PIN | |
| 16 | `fast_large_duplicate_check_info_message` | Why this matters for large copy/move transfers:\n\nWhen copying or moving large files, such as gigabytes of videos, exact bit-by-bit checking must read both the source and destination files from start to finish whenever filenames and sizes match—taking minutes on fast storage or much longer on SD cards.\n\nHow Fast Check works:\n• Files under 8 MB are ALWAYS checked 100% bit-by-bit.\n• For files over 8 MB, the app compares file size plus five 256 KB blocks distributed across the start, 25%, 50%, 75%, and end of the file (1.25 MB total per side).\n• For a 50 GB archive of 50 MB–1 GB videos, this cuts disk reads by ~40× to ~800×.\n\nWhen to enable or disable:\n• Recommended ON: If most of your gallery consists of large files (&gt;8 MB), two intact, distinct files sharing the same name, exact byte size, and all 5 sampled regions is virtually impossible in practice.\n• Recommended OFF (no speedup): If your gallery consists mostly of photos or files under 8 MB, this setting provides no significant speed gain since files under 8 MB are always checked 100% bit-by-bit.\n• Encrypt, decrypt, and external USB vault sync operations always perform full bit-by-bit verification. | Kvifor dette er viktig ved store kopierings-/flytteoverføringar:\n\nNår du kopierer eller flyttar store filer, som gigabyte med videoar, må nøyaktig bit-for-bit-sjekk lesa både kjelde- og målfila frå start til slutt kvar gong filnamn og storleikar samsvarar—noko som tek minutt på rask lagring eller mykje lenger på SD-kort.\n\nSlik fungerer rask sjekk:\n• Filer under 8 MB blir ALLTID sjekka 100% bit-for-bit.\n• For filer over 8 MB samanliknar appen filstorleik pluss fem 256 KB-blokker fordelte på start, 25%, 50%, 75% og slutt av fila (1,25 MB totalt per side).\n• For eit 50 GB-arkiv med 50 MB–1 GB-videoar reduserer dette disklesing med ~40× til ~800×.\n\nNår ho bør aktiverast eller deaktiverast:\n• Tilrådd PÅ: Viss mesteparten av galleriet ditt består av store filer (&gt;8 MB), er det i praksis nærast umogleg at to intakte, ulike filer deler same namn, nøyaktig bytestorleik og alle 5 utvalde område.\n• Tilrådd AV (ingen snøggleiksgevinst): Viss galleriet ditt hovudsakleg består av bilete eller filer under 8 MB, gjev denne innstillinga inga merkbar snøggleiksgevinst sidan filer under 8 MB alltid blir sjekka 100% bit-for-bit.\n• Synkronisering av eksternt USB-kvelv blir alltid verande fullt Tink AEAD-autentisert. | |
| 21 | `license_fossify_commons_text` | GNU General Public License v3.0 — Copyright © Fossify Commons contributors. | *(translatable="false"; not localized)* | |
| 22 | `license_fossify_commons_title` | Fossify Commons | *(translatable="false"; not localized)* | |
| 23 | `license_fossify_commons_url` | https://github.com/FossifyOrg/Commons | *(translatable="false"; not localized)* | |
| 26 | `license_material_icons_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | |
| 27 | `license_material_icons_url` | https://github.com/google/material-design-icons | *(translatable="false"; not localized)* | |
| 28 | `license_rustcrypto_argon2_text` | Bundles Rust crates argon2 (0.6.0), zeroize (1.9.2), jni-sys (0.4.1), aes-gcm (0.11.1), aes (0.9.4), aead (0.6.1), ctr (0.10.1), ghash (0.6.0), polyval (0.7.3), hkdf (0.13.0), hmac (0.13.0), sha2 (0.11.3), blake2 (0.11.0), password-hash (0.6.1), phc (0.6.1), getrandom (0.4.3), cfg-if (1.0.5), and their crypto support crates (cipher, crypto-common, digest, block-buffer, cpufeatures, cmov, ctutils, hybrid-array, inout, typenum).\n\nCopyright (c) 2020-2024 RustCrypto Developers (argon2, zeroize)\nCopyright (c) jni-rs contributors (jni-sys: https://github.com/jni-rs/jni-sys)\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* |  |
| 29 | `license_rustcrypto_argon2_url` | https://github.com/RustCrypto/password-hashes | *(translatable="false"; not localized)* | |
| 30 | `license_tink_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* |  |
| 31 | `license_tink_url` | https://github.com/tink-crypto/tink-java | *(translatable="false"; not localized)* | |
| 34 | `no_virtual_albums_yet` | No virtual albums yet. Tap \"New album\" to create one. | Ingen virtuelle album enno. Trykk på \"Nytt album\" for å laga eitt. | |
| 35 | `password_changed_successfully` | Password changed successfully | Passordet er endra | |
| 36 | `refresh` | Refresh | Oppdater | |
| 37 | `repeat_new_password` | Repeat new password | Gjenta nytt passord | |
| 38 | `repeat_new_pin` | Repeat new PIN | Gjenta ny PIN | |
| 39 | `resume_op_copy` | Copy | Kopiering | |
| 40 | `resume_op_decrypt` | Decryption | Dekryptering | |
| 41 | `resume_op_encrypt` | Encryption | Kryptering | |
| 42 | `resume_op_move` | Move | Flytting | |
| 43 | `resume_operation_aborted_message` | %1$s operation was aborted. Already completed files were kept. | %1$s-operasjonen vart avbroten. Filer som alt var fullførte vart behaldne. | |
| 44 | `resume_operation_interrupted_message` | %1$s operation was interrupted (%2$d remaining item(s)). No data was lost — do you want to continue? | %1$s-operasjonen vart avbroten (%2$d attståande element). Ingen data gjekk tapt – vil du halde fram? | |
| 45 | `search_virtual_albums` | Search virtual albums | Søk i virtuelle album | |
| 46 | `vault_no_recovery_warning` | Offline encryption is used. If you forget your password or PIN, there is no way to recover your vault. | Fråkopla kryptering vert nytta. Dersom du gløymer passordet eller PIN-koden, finst det ingen måte å gjenopprette kvelvet på. | |
| 47 | `vault_not_created_prompt` | You haven\'t created a vault yet. Do you want to create a vault? | Du har ikkje oppretta eit kvelv enno. Vil du opprette eit kvelv? | |
| 48 | `waiting_for_free_space_or_storage` | Waiting for free space or destination storage… | Ventar på ledig plass eller mållagring… | |

## Vault setup tutorial & PIN-dot preview notice (this revision)

Added the six strings introduced by the vault setup-tutorial and PIN-dot live-preview design updates (`dba5068f0`, `4ea5b1f8f`) to `values-nn/strings.xml`. English source: `values/strings.xml`. The `&lt;b&gt;…&lt;/b&gt;` emphasis in `vault_pull_tutorial_message` and the literal `10 %` in `pin_dots_notice_note` are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_pull_tutorial_title` | Your encrypted vault is ready | Det krypterte kvelvet ditt er klart | One-time tutorial shown after vault creation |
| 2 | `vault_pull_tutorial_message` | While at the top of the list on the main screen, &lt;b&gt;pull down from the top&lt;/b&gt; and hold until the lock icon settles, then release. | Når du er øvst i lista på hovudskjermen, &lt;b&gt;dra ned frå toppen&lt;/b&gt; og hald til låseikonet har stabilisert seg, slepp deretter. | `&lt;b&gt;` emphasis preserved |
| 3 | `vault_pull_tutorial_note` | For your privacy, the vault never appears as a separate folder or icon on the home screen; it only opens with this gesture. | Av personvernomsyn blir kvelvet aldri vist som ei eiga mappe eller eit ikon på heimeskjermen; det opnar berre med denne rørsla. | Privacy note |
| 4 | `vault_pull_tutorial_confirm` | Got it | Forstått | Positive button |
| 5 | `pin_dots_notice_title` | Alternative PIN appearance | Alternativ PIN-vising | One-time preview dialog before enabling PIN dots |
| 6 | `pin_dots_notice_note` | Anyone seeing your screen can count the empty rings to tell your PIN length. This reduces the number of passwords to try by about 10%. If you find having your PIN length known acceptable from a security standpoint, you can use this view. | Alle som ser skjermen din kan telje dei tomme sirklane for å finne PIN-lengda di. Dette reduserer talet på passord som må prøvast med omtrent 10 %. Om du reknar det som akseptabelt frå eit tryggleiksperspektiv at PIN-lengda di er kjend, kan du bruke denne visa. | `10 %` kept with Norwegian spacing |

## Filename toggle, album search hint & extra viewer actions (this revision)

Added the five strings introduced by the dynamic filename toggle, album search hint, and extra fullscreen viewer actions updates (`e79197d7f`) to `values-nn/strings.xml`. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_filenames` | Show filenames | Vis filnamn | Media-view overflow toggle label when filenames are hidden |
| 2 | `hide_filenames` | Hide filenames | Gøym filnamn | Media-view overflow toggle label when filenames are visible |
| 3 | `search_in_album` | Search in album | Søk i album | Album-view search hint |
| 4 | `show_extra_viewer_actions` | Show extra actions on fullscreen media | Vis ekstra handlingar på fullskjermsmedium | Settings switch label |
| 5 | `manage_extra_viewer_actions` | Manage extra actions | Administrer ekstra handlingar | Settings row label and extra-actions dialog title |

## Secure sharing — metadata sanitization (this revision)

Added the six strings for the new **Settings → Security → Secure sharing** three-mode setting. A sanitized temporary copy is shared; the original media file is never modified. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `settings_group_secure_sharing` | Secure sharing | Sikker deling | New eyebrow in the Security category |
| 2 | `settings_share_metadata_title` | Clear metadata before sharing | Fjern metadata før deling | Settings row label and radio dialog title |
| 3 | `share_metadata_off` | Off | Av | No sanitization |
| 4 | `share_metadata_location_only` | Location only | Berre plassering | Default mode: strips GPS tags |
| 5 | `share_metadata_all` | Comprehensive metadata | Omfattande metadata | Strips Make/Model/Software/DateTime/XMP too |
| 6 | `share_metadata_failed` | Sharing cancelled: could not create a clean copy. | Deling avbruten: kunne ikkje lage ein rein kopi. | Shown when a clean copy cannot be made; sharing is aborted |

## File operation notifications (this revision)

Added the notification settings section (category heading, per-operation toggles, permission row and progress messages) introduced by the file-operation notification work to `values-nn/strings.xml`. Translated independently from the English source in `values/strings.xml`, matching the locale's existing terminology; the `…` ellipses are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `notifications_settings` | Notifications | Varsel | Settings category label |
| 2 | `settings_group_operation_notifications` | File operation notifications | Varsel om filoperasjonar | Settings subcategory eyebrow |
| 3 | `notifications_enabled` | Show operation progress | Vis framdrift for operasjonar | Settings switch label |
| 4 | `notify_copy_move` | Copy and move | Kopier og flytt | Per-operation toggle label |
| 5 | `notify_crypto` | Encrypt and decrypt | Krypter og dekrypter | Per-operation toggle label |
| 6 | `notify_delete` | Delete and recycle bin | Slett og papirkorg | Per-operation toggle label |
| 7 | `notify_virtual_album` | Virtual album updates | Oppdateringar av virtuelle album | Per-operation toggle label |
| 8 | `notifications_info` | Android requires a persistent notification while a background file operation runs. Detailed progress is only shown after you leave the app — while you are inside it, the on-screen dialog is used instead. File names, paths and vault contents are never included in notifications. | Android krev eit vedvarande varsel medan ein filoperasjon køyrer i bakgrunnen. Detaljert framdrift blir berre vist etter at du har forlate appen – medan du er i appen, blir dialogboksen på skjermen brukt i staden. Filnamn, baner og innhaldet i kvelvet blir aldri tekne med i varsel. | Explanatory text below the settings group |
| 9 | `notification_permission_label` | Notification permission | Varslingsløyve | Android notification permission label |
| 10 | `notification_permission_granted` | Granted | Gitt | Permission status / positive action |
| 11 | `notification_permission_request` | Tap to allow | Trykk for å tillate | Permission request hint |
| 12 | `file_operations_notifications` | File operations | Filoperasjonar | Notification channel / section title |
| 13 | `file_operation_copy_move` | Copying / moving files… | Kopierer / flyttar filer… | Progress notification title; `…` preserved |
| 14 | `file_operation_crypto` | Encrypting / decrypting files… | Krypterer / dekrypterer filer… | Progress notification title; `…` preserved |
| 15 | `file_operation_delete` | Deleting files… | Sletter filer… | Progress notification title; `…` preserved |
| 16 | `file_operation_virtual_album` | Updating albums… | Oppdaterer album… | Progress notification title; `…` preserved |
| 17 | `file_operation_generic` | File operation in progress… | Filoperasjon pågår… | Fallback progress notification title |
| 18 | `checking_files_before_transfer` | Checking files before transfer… | Sjekkar filer før overføring… | Pre-transfer verification progress |
| 19 | `checking_files_before_crypto` | Checking files before encryption… | Sjekkar filer før kryptering… | Pre-encryption verification progress |
| 20 | `deleting_files_progress` | Deleting files… | Sletter filer… | Deletion progress status |

## Unlock-time security levels (this revision)

Added the four fork-only `brute_force_level_*` keys used by the themed unlock-time dial in Settings and first-time vault setup. The label follows the chosen unlock time: 0–2.5 s fast, 2.5–5 s balanced, 5–7.5 s high, 7.5–10 s maximum. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_level_fast` | Fast unlock | Rask opplåsing | 0–2.5 s |
| 2 | `brute_force_level_balanced` | Balanced security | Balansert tryggleik | 2.5–5 s |
| 3 | `brute_force_level_high` | High security | Høg tryggleik | 5–7.5 s |
| 4 | `brute_force_level_maximum` | Maximum protection | Maksimalt vern | 7.5–10 s |

## Unlock-time level descriptions (this revision)

Added the four fork-only `brute_force_level_*_desc` keys shown under the themed unlock-time dial in Settings and first-time vault setup. The 0–2.5 s description is now `Hızlı kasa açılışı` / `Fast vault opening` (previously `Düşük KDF maliyeti`, which is no longer used). English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_level_fast_desc` | Fast vault opening | Rask opplåsing av kvelvet | 0–2.5 s |
| 2 | `brute_force_level_balanced_desc` | Recommended range | Tilrådd område | 2.5–5 s |
| 3 | `brute_force_level_high_desc` | More memory usage | Auka minnebruk | 5–7.5 s |
| 4 | `brute_force_level_maximum_desc` | Memory warning active | Minneåtvaring aktiv | 7.5–10 s |

## CLI bridge import strings (this revision)

The import flow now uses a per-vault bridge folder created by the app; the old "unified Secrets folder / export .vault" wording is replaced. Three keys were updated or added in `values-nn/strings.xml` (Norwegian Nynorsk).

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `sync_vault_from_external` | Import encrypted media from CLI | Importer kryptert medium frå CLI | Settings row label; kept unchanged in English |
| `sync_vault_select_source_prompt` | How Encrypted Media Import Works:\n\n1. Prepare on your phone:\nSettings → Prepare CLI bridge creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker.\n\n2. Encrypt on the computer:\nPut your photos and videos in To_Encrypt. On Windows and Linux the launcher transfers the bridge automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The CLI writes encrypted .bin files, album metadata and a pending_sync list into the bridge folder - never into your vault. Root files go to Default Secret Album; subfolders become encrypted albums.\n\n3. Merge into the active vault:\nTap this row in Settings. All pending files are imported into the vault that is currently active in the app. Identical files are skipped and same-name files with different content become name(1). The bridge is cleaned only after a completely successful import. | Slik fungerer import av krypterte medium:\n\n1. Førebuing på telefonen:\nInnstillingar → Gjer CLI-bru klar opprettar ei mappe under Calypso Gallery/CLI for det aktive kvelvet, med kvelvheaderen (vault) og ein cli_bridge-markør.\n\n2. Kryptering på datamaskina:\nLegg fotoa og videoane dine i To_Encrypt. På Windows og Linux overfører startprogrammet brua automatisk når du køyrer run.bat / run.sh; på macOS kopierer du mappa med OpenMTP. CLI skriv krypterte .bin-filer, albumnedskrivingar og ei pending_sync-liste inn i brumappa - aldri inn i kvelvet ditt. Filer i rota hamnar i Default Secret Album; undermapper blir krypterte album.\n\n3. Samanslåing i det aktive kvelvet:\nTrykk på denne raden i Innstillingar. Alle ventande filer blir importerte i kvelvet som er aktivt i appen no. Identiske filer blir hoppa over, og filer med same namn men ulikt innhald blir til name(1). Brua blir rydda berre etter ein fullstendig vellykka import. | Rewritten for the bridge workflow; `\n` preserved in XML |
| `vault_sync_cli_busy` | The CLI is still writing to the bridge folder. Wait for it to finish, then try again. | CLI skriv framleis til brumappa. Vent til ho er ferdig, og prøv igjen. | New key; shown when the selected bridge contains the busy marker |

## CLI bridge UX strings (this revision)

New fork-only strings for the bridge preparation, mode-aware deduplication (aligned with `conflictHandlingMode`), multi-bridge selection and stale marker recovery. The date comparison setting does not decide which bridge is used, but it still applies when files are imported into the vault.

| Key | English | Localized |
|---|---|---|
| `cli_bridge_prepare_label` | Prepare CLI bridge | Gjer CLI-bru klar |
| `cli_bridge_prepare_info_title` | CLI bridge | CLI-bru |
| `cli_bridge_prepare_info_message` | Creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker. On Windows and Linux the launcher transfers it automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The bridge is a transfer area only - it never stores encrypted media permanently. The date comparison setting does not decide which bridge is used; it still applies when files are imported into the vault. | Opprettar ei mappe under Calypso Gallery/CLI for det aktive kvelvet, med kvelvheaderen (vault) og ein cli_bridge-markør. På Windows og Linux overfører startprogrammet brua automatisk når du køyrer run.bat / run.sh; på macOS kopierer du mappa med OpenMTP. Brua er berre eit overføringsområde og lagrar ikkje kryptert medium permanent. Innstillinga for datosamanlikning avgjer ikkje kva bru som blir brukt; ho gjeld framleis når filer blir importerte i kvelvet. |
| `cli_bridge_prepare_success` | CLI bridge ready: %1$s | CLI-brua er klar: %1$s |
| `cli_bridge_conflict_title` | CLI bridge already exists | CLI-brua finst alt |
| `cli_bridge_conflict_message` | A CLI bridge already exists for this vault. What should happen?\n\nThe date comparison setting does not decide which bridge is used; it still applies when files are imported into the vault. | Det finst alt ei CLI-bru for dette kvelvet. Kva skal skje?\n\nInnstillinga for datosamanlikning avgjer ikkje kva bru som blir brukt; ho gjeld framleis når filer blir importerte i kvelvet. |
| `cli_bridge_conflict_skip` | Skip | Hopp over |
| `cli_bridge_conflict_use_existing` | Use existing bridge | Bruk eksisterande bru |
| `cli_bridge_conflict_create_new` | Create new bridge | Opprett ny bru |
| `cli_bridge_selection_title` | Select CLI bridge | Vel CLI-bru |
| `cli_bridge_selection_warning` | Select the vault that is currently active in the app; otherwise the transfer will fail. | Vel kvelvet som er aktivt i appen no; elles vil importen mislukkast. |
| `vault_sync_stale_marker_title` | Unfinished write marker | Ufullstendig skrivemarkør |
| `vault_sync_stale_marker_message` | This bridge contains a write marker from %1$s. The CLI does not appear to be running. Remove the marker and continue the transfer? | Denne brua inneheld ein skrivemarkør frå %1$s. CLI ser ikkje ut til å køyre. Fjerne markøren og halde fram importen? |
| `vault_sync_stale_marker_remove` | Remove and continue | Fjern og hald fram |
| `vault_sync_stale_marker_keep` | Keep it | Behald |

## Appearance preset theme strings (this revision)

Added the two new built-in Appearance preset theme names next to `theme_deep_forest` in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `theme_velvet_violet` | Velvet Violet | Fløyelsfiolett | Dark purple preset theme (`#0E0A18` bg, `#A78BFA` primary) |
| `theme_soft_coral` | Soft Coral | Mjuk korall | Light coral preset theme (`#FFF7F5` bg, `#C44047` primary) |

## Album decryption destination strings (this revision)

Added the 5 new fork-only album decryption destination keys and updated `decrypt_info_message` in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `confirm_decrypt_album` | Decrypt \"%s\"? | Dekryptera \"%s\"? | Confirmation dialog for decrypting a single encrypted album (`%s` = album name) |
| `confirm_decrypt_albums` | Decrypt %d selected albums? | Dekryptera %d valde album? | Confirmation dialog for decrypting multiple encrypted albums (`%d` = count) |
| `decrypt_destination_label` | Destination: | Mål: | Short label above resolved destination path(s) |
| `decrypt_destination_to_be_selected` | Location to be selected | Plassering blir vald | Shown when no `.origin` is recorded or external storage is unmounted |
| `decrypt_to_other_location` | Other location | Annan stad | Concise neutral button to pick a custom destination |
| `decrypt_info_message` | Folder & File Structure:\n• When an encrypted album is decrypted, its files are restored to its original location with its current album name and the emptied vault container is removed from the encrypted vault.\n• If no original location was recorded or that storage is unavailable, or if you choose another location, the destination picker opens so you can choose where to extract it.\n• Individual decrypted files are restored with their original name and format to the selected destination folder.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new folder such as Album(1) or merge into the existing destination folder (configurable in Settings).\n• When merging, you can choose whether encrypted copies verified 100% bit-identical to the destination are removed from the vault or kept.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | Mappe- og filstruktur:\n• Når eit kryptert album blir dekryptert, blir det gjenoppretta til den opphavlege plasseringa si med det noverande albumnamnet sitt og fjerna frå det krypterte kvelvet.\n• Viss inga opphavleg plassering vart registrert, lagringa ikkje er tilgjengeleg, eller du vel ein annan stad, opnar målveljaren slik at du kan velja kvar det skal pakkast ut.\n• Enkeltfiler som blir dekrypterte blir gjenoppretta med opphavleg namn og format til den valde målmappa.\n\nViss eit album med same namn alt finst:\n• Som standard spør appen om du vil oppretta ei ny mappe som Album(1) eller slå saman med den eksisterande målmappa (kan konfigurerast i Innstillingar).\n• Når du slår saman, kan du velja om krypterte kopiar som er stadfesta 100% bit-for-bit identiske med målet skal fjernast frå kvelvet eller behaldast.\n• Ulike filer med same namn (t.d. download.jpg) blir behaldne som download(1).jpg eller handterte i samsvar med innstillinga di for konfliktløysing. | Updated (`formatted="false"` in XML); reflects automatic `.origin` restore vs. destination picker fallback |

## Included folder vault & restricted path guard (this revision)

Added `cannot_include_restricted_or_vault_folder` in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `cannot_include_restricted_or_vault_folder` | Encrypted vault folders, app system directories, and restricted Android folders cannot be included. | Krypterte kvelvmapper, systemkatalogane til appen og avgrensa Android-mapper kan ikkje inkluderast. | Toast shown when attempting to include a Cipher/vault system directory or restricted Android folder (`Android/data`, `Android/obb`) |

## File operation progress strings (this revision)

Added the 4 new fork-only progress dialog titles after `deleting_files_progress` in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `moving_to_recycle_bin_progress` | Moving to recycle bin… | Flyttar til papirkorga… | Progress dialog title when moving media/albums to the recycle bin |
| `emptying_recycle_bin_progress` | Emptying recycle bin… | Tømmer papirkorga… | Progress dialog title while emptying normal or encrypted vault recycle bin |
| `restoring_files_progress` | Restoring files… | Gjenopprettar filer… | Progress dialog title while restoring files from normal or vault recycle bin |
| `updating_virtual_album_progress` | Updating virtual album… | Oppdaterer virtuelt album… | Progress dialog title when adding to or removing items from a virtual album |

## FAQ additions & forgot-password update (this revision)

Added 6 new FAQ strings and updated `faq_forgot_password_text` in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `faq_encrypt_hide_exclude_title` | What is the difference between encrypting, hiding, and excluding? | Kva er skilnaden mellom å kryptere, skjule og utelate? | FAQ title: Encrypting vs hiding vs excluding |
| `faq_encrypt_hide_exclude_text` | These three features serve very different levels of visibility and security:\n\n• Exclude: Hides a folder only inside Calypso Gallery. The files remain untouched and unencrypted on disk, so other gallery apps and file managers can still see them. You can revert this anytime in Settings → Manage Excluded Folders.\n\n• Hide (adding .nomedia): Creates an empty \".nomedia\" file in the folder (or marks individual items as hidden) so Android\'s media scanner (MediaStore) skips that folder and its subfolders. This hides it from other gallery apps as well, not just Calypso Gallery. However, files are NOT encrypted — anyone using a file manager, connecting the phone to a computer, or enabling \"Show hidden items\" can still view them. (On Android 11+, All Files access is required, and system folders like Camera, Screenshots, or Downloads may be restricted.)\n\n• Encrypt (Encrypted Vault): Encrypts both file contents and file/folder names into the vault using strong cryptography (Argon2id + AES-256-GCM / Tink streaming encryption), and optionally deletes the original unencrypted files. Without your vault password or biometrics, no other app, file manager, or computer can read the files or their names. True privacy and protection are only provided by encryption. | Desse tre funksjonane gjev heilt ulike nivå av synlegheit og tryggleik:\n\n• Utelate: Skjuler ei mappe berre inne i Calypso Gallery. Filene blir verande urørte og ukrypterte på disken, slik at andre galleriappar og filbehandlarar framleis kan sjå dei. Du kan når som helst angre dette under Innstillingar → Handter utelatne mapper.\n\n• Skjule (leggje til .nomedia): Opprettar ei tom «.nomedia»-fil i mappa (eller merkjer enkeltobjekt som skjulte) slik at Androids medieskannar (MediaStore) hoppar over mappa og undermappene. Då blir ho òg skjult i andre galleriappar, ikkje berre Calypso Gallery. Filene blir IKKJE krypterte — alle som bruker ein filbehandlar, koplar telefonen til ei datamaskin eller slår på «Vis skjulte element» kan framleis lese dei. (På Android 11+ krevst tilgang til alle filer, og systemmapper som Kamera, Skjermbilete eller Nedlastingar kan vere avgrensa.)\n\n• Kryptere (Kryptert kvelv): Krypterer både filinnhald og fil-/mappenamn inn i kvelvet med sterk kryptografi (Argon2id + AES-256-GCM / Tink-straumkryptering), og slettar eventuelt dei ukrypterte originalfilene. Utan kvelvpassordet eller biometri kan ingen annan app, filbehandlar eller datamaskin lese filene eller namna deira. Ekte personvern og vern får ein berre med kryptering. | FAQ body: Detailed comparison of Exclude, Hide (.nomedia), and Encrypt |
| `faq_conflict_modes_title` | How do Standard dialog, Smart dialog, and Automatic modes work in File conflict & duplicate resolution? | Korleis fungerer Standarddialog, Smartdialog og Automatisk modus i Filkonflikt og duplikatkontroll? | FAQ title: Standard dialog, Smart dialog, and Automatic conflict modes |
| `faq_conflict_modes_text` | Under Settings → File operations → File conflict & duplicate resolution, you can choose how same-name conflicts are handled during copy, move, encrypt, decrypt, and vault import:\n\n• Standard dialog (Default): Checks only the filename without comparing file contents, and asks Skip / Overwrite / Keep both on every conflict.\n\n• Smart dialog: Compares file sizes first, then performs a bit-by-bit content comparison in RAM (encrypted files are verified in memory without writing plaintext to disk). For large files of 8 MiB or more, fast sampling is used by comparing sampled 256 KiB blocks (such as head, middle, and tail) instead of reading the entire file. Identical files are skipped automatically; if the content differs, you get a side-by-side preview dialog to decide.\n\n• Automatic (Experimental): Uses the same bit-by-bit / fast-sampling check to skip identical duplicates automatically, and renames different-content files as name(1).ext without asking.\n\n• Date differences (\"When content matches, dates differ\"): Applies only to Smart dialog and Automatic mode (Standard dialog is unaffected). When two files are bit-identical but their capture or modification timestamps differ, this setting decides whether to keep the target date, take the incoming date, keep the oldest/newest, or ask (in Automatic mode, \"Always ask\" falls back to keeping the target file\'s date since no dialogs are shown).\n\n• Independent from \"Keep old last modified value\": The \"Keep old last modified value at file operations\" setting in File operations does not affect conflict detection or date-tie-break rules. That setting only controls whether the filesystem\'s last-modified timestamp is preserved on destination files created during normal copy, move, or restore operations. | Under Innstillingar → Filoperasjonar → Filkonflikt og duplikatkontroll kan du velje korleis namnekonfliktar blir handterte ved kopiering, flytting, kryptering, dekryptering og kvelvimport:\n\n• Standarddialog (Standard): Sjekkar berre filnamnet utan å samanlikne innhaldet, og spør om Hopp over / Skriv over / Behald begge ved kvar konflikt.\n\n• Smartdialog: Samanliknar først filstorleiken og utfører deretter ei bit-for-bit innhaldssamanlikning i RAM (krypterte filer blir kontrollerte i minnet utan å skrive klartekst til disk). For store filer på 8 MiB eller meir blir hurtigskanning brukt til å samanlikne utvalde 256 KiB-blokker (som start, midt og slutt) i staden for heile fila. Identiske filer blir hoppa over automatisk; om innhaldet er ulikt, får du ein dialog med side-ved-side-førehandsvising.\n\n• Automatisk (Eksperimentell): Bruker den same bit-for-bit-/hurtigskanninga til å hoppe over identiske duplikatar automatisk, og gjev filer med ulikt innhald nytt namn som namn(1).ext utan å spørje.\n\n• Datoskilnader («Når innhaldet er likt, men datoane er ulike»): Gjeld berre Smartdialog og Automatisk modus (Standarddialog blir ikkje påverka). Når to filer er bit-identiske men opptaks- eller endringsdatoen er ulik, avgjer dette valet om måldatoen blir behalden, innkommande dato blir brukt, eldste/nyaste blir behalden eller om det skal spørjast (i Automatisk modus fell «Spør alltid» tilbake til å behalde målfila sin dato fordi ingen dialogar blir viste).\n\n• Uavhengig av «Behald gammal verdi for sist endra»: Innstillinga «Behald gammal verdi for sist endra ved filoperasjonar» under Filoperasjonar påverkar ikkje konfliktdeteksjon eller datoreglar. Ho styrer berre om filsystemet sitt sist-endra-tidsstempel blir teke vare på for målfiler som blir oppretta under vanleg kopiering, flytting eller gjenoppretting. | FAQ body: Bit-by-bit, 8 MiB fast sampling, date tie-break, and independence from keep_last_modified |
| `faq_cli_tool_title` | How does the desktop CLI tool work and why should I use it? | Korleis fungerer skrivebordsverktøyet CLI og kvifor bør eg bruke det? | FAQ title: Desktop CLI tool |
| `faq_cli_tool_text` | The desktop CLI tool (calypso-cli) lets you encrypt files already on your computer — or files you download on your computer instead of your phone — and transfer them into your phone\'s encrypted vault without ever writing unencrypted (plaintext) copies to the phone\'s storage.\n\nWhy this matters: When you encrypt an unencrypted file directly on your phone, the original plaintext copy is expected to be securely deleted from storage afterward; however, due to the hardware behavior of flash storage (wear-leveling on UFS/eMMC), complete physical erasure of previously written plaintext data cannot be guaranteed. With the CLI tool, the media enters your phone only in encrypted form.\n\nSupported platforms & workflow (Windows, Linux, and macOS):\n1. On your phone, go to Settings → Prepare CLI bridge to create a bridge folder under Calypso Gallery/CLI for the active vault.\n2. On your computer, place your photos and videos in the To_Encrypt folder (subfolders become encrypted albums). On Windows and Linux, run.bat / run.sh transfers to the bridge automatically; on macOS, copy the bridge folder with OpenMTP. The CLI writes encrypted .bin files and a pending_sync list only to the bridge folder — never directly into your vault.\n3. On your phone, tap Settings → Import encrypted media from CLI. All pending files are merged into the active vault, and the bridge is cleaned after a completely successful import. | Skrivebordsverktøyet CLI (calypso-cli) lèt deg kryptere filer som alt ligg på datamaskina — eller filer du lastar ned på datamaskina i staden for telefonen — og overføre dei til det krypterte kvelvet på telefonen utan at ukrypterte (klartekst) kopiar nokon gong blir skrivne til telefonen si lagring.\n\nKvifor det er viktig: Når du krypterer ei ukryptert fil direkte på telefonen, er det venta at den ukrypterte originalkopien blir sletta trygt etterpå; på grunn av maskinvara i flash-lagring (wear-leveling på UFS/eMMC) kan ein likevel ikkje garantere fullstendig fysisk sletting av tidlegare skrivne klartekstdata. Med CLI-verktøyet kjem filene inn på telefonen berre i kryptert form heilt frå starten.\n\nStøtta plattformer og flyt (Windows, Linux og macOS):\n1. På telefonen går du til Innstillingar → Klargjer CLI-bru for å opprette ei brumappe under Calypso Gallery/CLI for det aktive kvelvet.\n2. På datamaskina legg du bilete og videoar i mappa To_Encrypt (undermapper blir krypterte album). På Windows og Linux overfører run.bat / run.sh automatisk til brua; på macOS kopierer du brumappa med OpenMTP. CLI skriv krypterte .bin-filer og ei pending_sync-liste berre til brumappa — aldri direkte inn i kvelvet.\n3. På telefonen trykkjer du Innstillingar → Importer kryptert media frå CLI. Alle ventande filer blir flette inn i det aktive kvelvet, og brua blir rydda etter ein heilt vellukka import. | FAQ body: calypso-cli workflow (Windows/Linux/macOS) and flash wear-leveling rationale |
| `faq_forgot_password_text` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — copying is not moving; the original stays in place.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. To create a new vault in the same location as the inaccessible vault, you can reset, export, or archive your current vault from Settings. You can also check the disk location of the folder containing your encrypted vault in Settings to delete or move your vault from there. Deletion cannot be undone. | 1. Lås opp med biometri.\n2. Kopier (eksporter) dei krypterte dataene — kopiering er ikkje flytting; originalen blir verande.\n3. Innstillingar → Arkiver det krypterte kvelvet og opprett eit nytt.\n\nOm biometri heller ikkje kan låse opp, er kvelvet utilgjengeleg. For å opprette eit nytt kvelv på same staden som det utilgjengelege kvelvet, kan du tilbakestille, eksportere eller arkivere det noverande kvelvet frå Innstillingar. Du kan òg sjå plasseringa på disken for mappa som inneheld det krypterte kvelvet i Innstillingar, for å slette eller flytte kvelvet derfrå. Sletting kan ikkje angrast. | Updated FAQ body: Biometrics fallback, reset/export/archive, and Settings disk location guidance (no %1$s placeholder) |

## Media security & SVG toggle strings (this revision)

Added 4 new fork-only Media security & SVG toggle strings in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `media_security` | Media security | Medietryggleik | Eyebrow heading for the Media security card under Settings → Media viewer |
| `show_svg_files` | Show SVG files | Vis SVG-filer | Switch row label (default OFF) and confirmation dialog title |
| `show_svg_files_warning` | SVG is a document format, so it stays off by default. When enabled, SVG files are rendered statically in an isolated process with a memory-safe engine: text, scripts and external images are not loaded. Only enable this if you need to view SVG files. | SVG er eit dokumentformat, så det er av som standard. Når det er aktivert, vert SVG-filer viste statisk i ein isolert prosess med ein minnesikker motor: tekst, skript og eksterne bilete vert ikkje lasta. Aktiver dette berre viss du treng å vise SVG-filer. | Confirmation dialog body shown before enabling `show_svg_files` |
| `enable_svg_files` | Enable | Aktiver | Positive button in the confirmation dialog |


## Pure-Rust media decoder license titles (this revision)

Added 5 fork-only Third-party licenses title strings for `calypso-media` crates in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `license_rust_gif_title` | gif (GIF decoding) | gif (GIF-dekoding) | Third-party license title for Rust `gif` crate |
| `license_rust_png_title` | png (PNG & APNG decoding) | png (PNG- og APNG-dekoding) | Third-party license title for Rust `png` crate |
| `license_rust_image_webp_title` | image-webp (WebP & animated WebP decoding) | image-webp (WebP- og animert WebP-dekoding) | Third-party license title for Rust `image-webp` crate |
| `license_rust_jxl_oxide_title` | jxl (JPEG XL decoding) | jxl (JPEG XL-dekoding) | Third-party license title for Rust `jxl-oxide` crate |
| `license_rust_jni_sys_title` | jni-sys (Rust JNI bindings) | jni-sys (Rust JNI-bindingar) | Third-party license title for Rust `jni-sys` crate |

## PIN dots max-length notice (this revision)

Added 1 new fork-only PIN dots max-length notice string in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `pin_dots_max_length_notice` | This view is only available for PINs up to 12 digits. | Denne visinga er berre tilgjengeleg for PIN-kodar på opptil 12 siffer. | Notice dialog body shown when a user with a >12-digit PIN tries to enable `show_pin_dots` |

## Dual-bar crypto progress cleanup labels (this revision)

Added 2 new fork-only Dual-bar crypto progress cleanup label strings in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `wiping_source_files` | Securely wiping source files… | Sletter kjeldefiler trygt… | Progress label shown while securely wiping plaintext source files after encryption |
| `deleting_encrypted_source_files` | Deleting encrypted source files… | Sletter krypterte kjeldefiler… | Progress label shown while deleting encrypted source files from the vault after decryption |
## Android 11+ .nomedia restriction explanation (this revision)

Added 5 new fork-only Android 11+ .nomedia restriction explanation entries (3 `<plurals>` with CLDR `one`/`other` forms + 2 `<string>`) in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `nomedia_blocked_title` (`one`) | Folder cannot be hidden with .nomedia | Mappa kan ikkje skjulast med .nomedia | Dialog title when `.nomedia` creation is blocked on Android 11+ (singular) |
| `nomedia_blocked_title` (`other`) | Folders cannot be hidden with .nomedia | Mapper kan ikkje skjulast med .nomedia | Dialog title when `.nomedia` creation is blocked on Android 11+ (plural) |
| `nomedia_blocked_description` (`one`) | Android 11+ system restrictions prevent creating .nomedia files in the storage root or top-level system folders. If you prefer, you can exclude the selected folder so it is hidden inside Calypso Gallery, or move its media into the Encrypted Vault to hide it from other apps as well. | Systemavgrensingar i Android 11+ hindrar oppretting av .nomedia-filer i lagringsrota eller systemmapper på øvste nivå. Om du føretrekkjer det, kan du ekskludere den valde mappa slik at ho blir skjult inne i Calypso Gallery, eller flytte media inn i Kryptert kvelv for å skjule dei for andre appar òg. | Dialog body explaining Android 11+ `.nomedia` restriction and offering Exclude or Encrypted Vault (singular) |
| `nomedia_blocked_description` (`other`) | Android 11+ system restrictions prevent creating .nomedia files in the storage root or top-level system folders. If you prefer, you can exclude the selected folders so they are hidden inside Calypso Gallery, or move their media into the Encrypted Vault to hide them from other apps as well. | Systemavgrensingar i Android 11+ hindrar oppretting av .nomedia-filer i lagringsrota eller systemmapper på øvste nivå. Om du føretrekkjer det, kan du ekskludere dei valde mappene slik at dei blir skjulte inne i Calypso Gallery, eller flytte media inn i Kryptert kvelv for å skjule dei for andre appar òg. | Dialog body explaining Android 11+ `.nomedia` restriction and offering Exclude or Encrypted Vault (plural) |
| `exclude_instead` | Exclude | Ekskluder | Positive/alternative action button to exclude the folder(s) instead |
| `nomedia_create_failed` | Could not hide the folder with .nomedia. | Kunne ikkje skjule mappa med .nomedia. | Error toast/message when creating `.nomedia` fails |
| `folder_excluded` (`one`) | Folder excluded | Mappe ekskludert | Confirmation message when a folder is excluded (singular) |
| `folder_excluded` (`other`) | Folders excluded | Mapper ekskludert | Confirmation message when folders are excluded (plural) |

## Properties metadata removal (this revision)

Added 13 new fork-only Properties metadata removal strings (ADR 0013 Phase 1) in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `remove_metadata` | Remove metadata | Fjern metadata | Properties dialog neutral action button and choice dialog title |
| `remove_gps_metadata` | Remove GPS metadata | Fjern GPS-metadata | Scope option to remove GPS location metadata only |
| `remove_all_metadata` | Comprehensive metadata removal | Omfattande fjerning av metadata | Scope option to remove standard non-dimension and supported container metadata |
| `remove_gps_metadata_desc` | Removes location coordinates (EXIF & XMP GPS) while keeping camera details and capture date. | Fjernar posisjonskoordinatar (EXIF- og XMP-GPS) medan kameradetaljar og opptaksdato blir tekne vare på. | Subtitle explaining GPS-only metadata removal for images |
| `remove_all_metadata_desc` | Removes EXIF, IPTC, XMP, comments, and video container metadata while keeping image quality and orientation. | Fjernar EXIF, IPTC, XMP, kommentarar og videokontainer-metadata medan biletkvalitet og orientering blir tekne vare på. | Subtitle explaining all-metadata removal for images and videos |
| `remove_metadata_video_all_note` | Video files are losslessly remuxed, which removes standard container metadata (location, device, and creation tags). | Videofiler blir remuksa tapsfritt, noko som fjernar standard kontainer-metadata (posisjon, eining og opprettingsmerke). | Explanation shown for video-only selections (lossless remux strips standard container metadata) |
| `remove_metadata_mixed_gps_note` | Applies to supported images only; videos and unsupported files will be skipped. | Gjeld berre støtta bilete; videoar og ustøtta filer blir hoppa over. | Subtitle shown on GPS-only option when mixed media is selected |
| `remove_metadata_confirm_title` | Remove metadata permanently? | Fjerne metadata permanent? | Confirmation dialog title before in-place metadata removal |
| `remove_metadata_confirm_message` | This modifies the original file in place and cannot be undone. | Dette endrar originalfila direkte og kan ikkje angrast. | Confirmation dialog body warning that in-place removal cannot be undone |
| `remove_metadata_progress` | Removing metadata (%1$d/%2$d)… | Fjernar metadata (%1$d/%2$d)… | Progress dialog message during video or batch metadata removal |
| `remove_metadata_success` | Metadata removed | Metadata fjerna | Toast shown when metadata removal succeeds for all selected files |
| `remove_metadata_partial` | Updated: %1$d, skipped: %2$d, failed: %3$d | Oppdatert: %1$d, hoppa over: %2$d, mislukkast: %3$d | Toast shown when batch metadata removal has skipped or failed items |
| `remove_metadata_failed` | Could not remove metadata. | Kunne ikkje fjerne metadata. | Toast shown when metadata removal fails |

## Sorting option string (this revision)

Added 1 missing `fossify-commons` inherited UI override (`sort_numeric_parts`) in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `org.fossify:commons:7.1.3` (`res/values/values.xml`).

| Key (`name`) | English (`fossify-commons`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `sort_numeric_parts` | Sort numeric parts by actual value | Sorter numeriske delar etter faktisk verdi | Local override in `values-nn/strings.xml` (Sort dialog checkbox shown when sorting by Name or Path); key missing in `fossify-commons` `values-nn` |

## File conflict resolution option string (this revision)

Added 1 missing `fossify-commons` inherited UI override (`keep_both`) in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `org.fossify:commons:7.1.3` (`res/values/values.xml`).

| Key (`name`) | English (`fossify-commons`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `keep_both` | Keep both | Behald begge | Local override in `values-nn/strings.xml` (Smart and standard file conflict dialogs "Keep both" radio option); key missing in `fossify-commons` `values-nn` |

## Encryption album picker thumbnails toggle (this revision)

Added 3 new fork-only Encryption album picker thumbnails toggle and notice strings in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | Vis minibilete for album ved kryptering | Encrypted vault settings switch (default OFF) controlling whether the album picker shown during file encryption displays album cover thumbnails |
| `encrypt_thumbnails_notice_title` | Album thumbnails view | Vising med albumminibilete | `VaultNoticeDialog` title shown before enabling `show_vault_album_thumbnails_when_encrypting` |
| `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | Når du krypterer filer frå det vanlege galleriet, blir framside-minibileta for dei krypterte albuma dine viste på skjermen. Alle som ser skjermen din kan sjå førehandsvisingar av dei private albuma dine. | Shield-highlighted shoulder-surfing note in `VaultNoticeDialog` |

## Vault keyfile & post-reboot biometric policy (this revision)

Added 47 new fork-only ADR 0012 Phase 2+3 keys (1 post-reboot biometric policy key and 46 vault keyfile protection keys) in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `require_password_after_reboot` | Require credentials after device reboot | Krev påloggingsinformasjon etter omstart av eininga | Encrypted vault Settings switch requiring password (and keyfile if configured) on the first unlock after device reboot |
| `vault_keyfile_title` | Keyfile | Nøkkelfil | Section/row title for keyfile protection |
| `vault_keyfile_setup_title` | Keyfile protection | Nøkkelfilvern | Header title for keyfile protection step/card |
| `vault_keyfile_loss_warning_title` | Permanent Data Loss Warning | Åtvaring om permanent datatap | Warning dialog/banner title about losing the keyfile |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | Dersom nøkkelfila blir sletta, mista eller endra, kan du miste tilgangen til filene dine permanent. Sørg for å ta tryggingskopi av fila. | Warning explanation emphasizing permanent lockout if the keyfile is lost or modified |
| `vault_keyfile_create_title` | Create a new .keyx keyfile (Recommended) | Opprett ei ny .keyx-nøkkelfil (Tilrådd) | Option to generate a new KeePass-compatible .keyx keyfile |
| `vault_keyfile_create_sub` | 256-bit random key. You choose where to save it. | Tilfeldig 256-bits nøkkel. Du vel kvar ho skal lagrast. | Subtitle explaining the generated .keyx format and Save As picker |
| `vault_keyfile_pick_title` | Choose an existing keyfile | Vel ei eksisterande nøkkelfil | Option to select an existing file as keyfile |
| `vault_keyfile_pick_sub` | Pick from internal storage, microSD, USB OTG, or an external drive | Vel frå intern lagring, microSD, USB OTG eller ekstern disk | Subtitle explaining supported storage locations and 0-byte rejection |
| `vault_keyfile_remember_all` | Remember keyfile location | Hugs plasseringa til nøkkelfila | Full label for toggle that saves the keyfile URI |
| `vault_keyfile_remember_short` | Remember location | Hugs plassering | Compact label for toggle that saves the keyfile URI |
| `vault_keyfile_remember_security_note` | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | Dersom plasseringa blir lagra, slepp du å velja plasseringa til nøkkelfila manuelt kvar gong du opnar kvelvet, men andre vil kunna sjå at du bruker ei nøkkelfil. Hald ho av for å skjule det. | Security note explaining convenience and deniability trade-off of remembering keyfile location |
| `vault_keyfile_selected_title` | Keyfile selected | Nøkkelfil vald | Status title shown once a keyfile is chosen |
| `vault_keyfile_selected_note_create` | This file will be used when creating the vault. | Denne fila vil bli brukt når kvelvet blir oppretta. | Note shown during vault creation when a keyfile is selected |
| `vault_keyfile_replace_create_title` | Create a new .keyx keyfile instead | Opprett ei ny .keyx-nøkkelfil i staden | Action to replace selection with a newly generated .keyx keyfile |
| `vault_keyfile_replace_pick_title` | Choose an existing file instead | Vel ei eksisterande fil i staden | Action to replace selection with an existing file |
| `vault_keyfile_replace_sub` | Replaces the current keyfile | Erstatter gjeldande nøkkelfil | Subtitle for keyfile replacement actions |
| `vault_keyfile_remove_title` | Remove keyfile | Fjern nøkkelfil | Action to remove keyfile protection |
| `vault_keyfile_remove_sub_create` | Vault will be protected by password/PIN only | Kvelvet blir berre verna med passord/PIN | Subtitle when removing keyfile during vault creation |
| `vault_keyfile_remove_sub_change` | Applied together with your new password. If you cancel, existing protection stays untouched | Blir brukt saman med det nye passordet ditt. Viss du avbryt, blir eksisterande vern verande urørt | Subtitle when removing keyfile during password change |
| `vault_keyfile_remove_sub_settings` | If confirmed, the vault will open with password/PIN only | Viss stadfest, blir kvelvet berre opna med passord/PIN | Subtitle when removing keyfile in vault settings |
| `vault_keyfile_unlock_hint` | If your vault is protected with a keyfile, select the file. | Viss kvelvet ditt er verna med ei nøkkelfil, vel fila. | Helper hint on unlock dialog when vault uses a keyfile |
| `vault_keyfile_remembered_unreachable` | Saved keyfile could not be reached | Klarte ikkje å nå den lagra nøkkelfila | Error/notice shown when remembered keyfile URI is unavailable |
| `vault_wrong_password_or_keyfile` | Wrong password or keyfile | Feil passord eller nøkkelfil | Error message on unlock failure with password + keyfile |
| `vault_wrong_pin_or_keyfile` | Wrong PIN or keyfile | Feil PIN eller nøkkelfil | Error message on unlock failure with PIN + keyfile |
| `vault_keyfile_change_keep_title` | Keep current file (default) | Behald gjeldande fil (standard) | Default option in password-change flow to retain existing keyfile |
| `vault_keyfile_change_keep_sub` | The current keyfile will continue to be used with the new password | Gjeldande nøkkelfil vil framleis bli brukt med det nye passordet | Subtitle explaining current keyfile remains active with new password |
| `vault_keyfile_add_title` | Add keyfile | Legg til nøkkelfil | Action title when vault currently has no keyfile |
| `vault_keyfile_manage_title` | Keyfile management | Handsaming av nøkkelfil | Screen/dialog title for managing an existing keyfile |
| `vault_keyfile_verified_with_current` | Verified with current keyfile | Stadfest med gjeldande nøkkelfil | Status confirming current keyfile verification succeeded |
| `vault_keyfile_remove_confirm_title` | Remove keyfile? | Fjerne nøkkelfil? | Confirmation dialog title before removing keyfile |
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | Kvelvet blir no berre opna med passord/PIN. Etter denne endringa er ikkje nøkkelfila lenger nødvendig. Nøkkelfila sjølv blir ikkje sletta; appen fjernar berre tilknytinga. | Confirmation dialog body before removing keyfile |
| `vault_keyfile_remove_confirm_action` | Remove | Fjern | Positive confirmation button for removing keyfile |
| `vault_keyfile_updated_success` | Vault keyfile setting updated | Nøkkelfilinnstilling for kvelv oppdatert | Toast/snackbar shown after updating vault keyfile setting |
| `vault_keyfile_forget_location_done` | Saved keyfile location forgotten | Gløymde lagra nøkkelfilplassering | Confirmation message after clearing remembered keyfile URI |
| `vault_keyfile_biometric_bypass_note` | Biometric unlock does not ask for the keyfile. | Biometrisk opplåsing spør ikkje etter nøkkelfila. | Note explaining biometric unlock does not prompt for keyfile |
| `vault_keyfile_small_title` | Small file selected (%1$d bytes) | Lita fil vald (%1$d byte) | Warning dialog title when selected file has low entropy/size (`%1$d` = byte count) |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | Denne fila er svært lita (%1$d byte) og inneheld kanskje ikkje nok tilfeldigheit. Ei føreseieleg nøkkelfil gjev svakt vern – særleg når ho vert brukt åleine. Det er tilrådd å oppretta ei ny .keyx-fil for maksimal tryggleik. | Warning body advising a new .keyx file for low-size file (`%1$d` = byte count) |
| `vault_keyfile_small_continue` | Continue anyway | Hald fram likevel | Button to proceed with the small file |
| `vault_keyfile_read_error_title` | Could not use keyfile | Kunne ikkje bruke nøkkelfil | Error dialog title when selected keyfile cannot be used |
| `vault_keyfile_empty_file_body` | File is empty (0 bytes). It cannot be used as a keyfile. | Fila er tom (0 byte). Ho kan ikkje brukast som nøkkelfil. | Error body for 0-byte files |
| `vault_keyfile_parse_error_body` | Could not read file or invalid keyfile. Choose another file. | Kunne ikkje lesa fila eller ugyldig nøkkelfil. Vel ei anna fil. | Error body when reading or parsing a keyfile fails |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | Nøkkelfil fjerna. Kvelvet blir no berre opna med passord/PIN. | Notice after keyfile is removed during password change |
| `vault_keyfile_done` | Done | Ferdig | Completion button label in keyfile setup/management |
| `vault_keyfile_remember_note_toggle_desc` | Show or hide security note | Vis eller skjul tryggingsmerknad | Content description for security-note expand/collapse button |
| `vault_keyfile_change_footer_note` | Applied when new password is confirmed | Blir brukt når nytt passord blir stadfest | Footer note in password-change keyfile panel |

## Vault keyfile hide-on-unlock toggle (this revision)

Added 3 new fork-only ADR 0012 Phase 3 keys in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was added alongside the English source in the same commits.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `vault_keyfile_hide_on_unlock` | Hide keyfile field on password entry screen | Gøym nøkkelfilfeltet på passordskjermen | Toggle label in the keyfile creation/add modal (shown only while no keyfile is present) hiding the keyfile field on the password entry screen |
| `vault_keyfile_hide_note` | Keeping this option off deters someone trying to open the encrypted vault by preventing them from telling whether a keyfile is used. If you turn this option on, the keyfile box will not appear on the password entry screen. If you accept that your not using a keyfile will be revealed, you can enable this option for a simpler appearance. | Å halde dette avskrudd skremmer nokon som prøver å opne det krypterte kvelvet, fordi vedkomande ikkje kan seie om ei nøkkelfil vert brukt. Dersom du slår dette på, vert nøkkelfilfeltet ikkje vist på passordskjermen. Dersom du godtek at det vert avslørt at du ikkje brukar ei nøkkelfil, kan du aktivere dette for eit enklare utsjånad. | Security note under the hide-keyfile toggle explaining that keeping it off deters anyone trying to open the vault from telling whether a keyfile is used |
| `vault_keyfile_apply` | Apply | Bruk | Footer Apply button label in the keyfile creation/add modal applying the deferred hide preference |

## Vault keyfile removal confirmation wording (this revision)

Updated 1 existing fork-only ADR 0012 Phase 3 key in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was updated alongside the English source in the same commit. The existing Section 2 / 47-row table row for this key carries the same updated wording.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | Kvelvet blir no berre opna med passord/PIN. Etter denne endringa er ikkje nøkkelfila lenger nødvendig. Nøkkelfila sjølv blir ikkje sletta; appen fjernar berre tilknytinga. | Confirmation dialog body before removing keyfile; clarifies the keyfile file itself is not deleted (the app only removes the association and has read-only access to picked files) |

## Vault keyfile FAQ (this revision)

Added 2 new fork-only FAQ keys in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was added alongside the English source in the same commit. The entry sits in the FAQ list right after the encrypt/hide/exclude entry.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Nynorsk (`values-nn/strings.xml`) | Notes |
|---|---|---|---|
| `faq_keyfile_security_title` | How can a keyfile make my vault more secure? | Korleis kan ei nøkkelfil gjere kvelvet mitt tryggare? | FAQ question title explaining the security benefit of a keyfile |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | Ei nøkkelfil er ein valfri ekstra påloggingsinformasjon: ho kan brukast saman med passordet eller PIN-koden din, eller åleine utan nokon av dei. Opplåsing krev fila, pluss passordet eller PIN-koden din om du har sett eitt: når ei nøkkelfil vert brukt, kan passordet også vere tomt, og kvelvet er då berre verna av nøkkelfila. Appen kombinerer passordet ditt med innhaldet i fila, så ei feil eller manglande fil (eller eit feil passord, om du har sett eitt) held kvelvet låst. For å fjerne nøkkelfila seinare må passordet ditt vere på minst 4 teikn. Fila sjølv blir aldri lagra i kvelvet eller lasta opp nokon stad.\n\nOpprette ei nøkkelfil: Ei generert .keyx-fil med ein tilfeldig 256-bit nøkkel blir tilrådd. Du kan også velje ei eksisterande fil. Bilde og dokument fungerer også, men føreseielege filer gjev svakare vern, og ei kvar redigering gjer dei ubrukelege. Å gje nytt namn til ei fil er greit. Å endre innhaldet er det ikkje.\n\nTryggaste oppsett: Oppbevar nøkkelfila utanfor denne eininga, til dømes på ein ekstern disk eller USB-pinne, og kopl til berre når du låser opp. Viss nokon får tak i telefonen din og passordet ditt, treng dei framleis fila.\n• Oppbevar minst ein sikkerheitskopi på ein eigen og trygg stad. Ein privat skykopi er grei viss kontoen har eit sterkt unikt passord og tofaktorautentisering.\n• Rediger eller lagre aldri nøkkelfila på nytt. Ein endra byte gjer henne ubrukeleg. Viss nøkkelfila går tapt eller blir endra, kan ikkje kvelvet gjenopprettast, sjølv om du kjenner passordet.\n• Biometrisk opplåsing ber ikkje om nøkkelfila. Slå av biometri viss fila må krevjast kvar gong.\n• Appen hugsar berre plasseringa til nøkkelfila viss du aktiverer \"Hugs plasseringa til nøkkelfila\".\n• Appen registrerer ikkje om kvelvet ditt bruker ei nøkkelfil. Difor blir valet for nøkkelfil vist på opplåsingsskjermen.\n• Du kan leggje til, erstatte eller fjerne ei nøkkelfil seinare i Innstillingar. Du må fyrst stadfeste den noverande påloggingsinformasjonen din og nøkkelfila. Å fjerne nøkkelfila krev eit passord på minst 4 teikn; å erstatte henne gjer det ikkje. | FAQ answer for the keyfile security entry. It covers how the keyfile works, why a generated .keyx file is recommended, the strongest setup, backup and editing warnings, biometric unlock, the remember-location opt-in, plausibility deniability, and managing the keyfile later in Settings |

## Vault keyfile-only & reminder credentials wording (Phase 3.5, this revision)

Added 4 new fork-only ADR 0012 Phase 3.5 keys (`vault_keyfile_only_warning_*`, `vault_keyfile_remove_requires_password_*`) and reworded 10 existing `vault_password_reminder_*` keys from password to credentials and updated `faq_keyfile_security_text` in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`. Turkish source: `values-tr/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_password_reminder` | Remind me to enter my credentials | Minne meg på å skrive inn påloggingsinformasjonen min regelmessig | Settings row label for the periodic credential-entry reminder (reworded from password to credentials) |
| `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | Om du ikkje opnar det krypterte kvelvet ved å skrive inn påloggingsinformasjonen din i denne perioden, minner vi deg på det. | Reminder interval explanation dialog (reworded to credentials) |
| `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | Vi sender deg regelmessige påminningar slik at du ikkje gløymer påloggingsinformasjonen din. Du kan slå dette av i Innstillingar → Kryptert kvelv → Minne meg på å skrive inn påloggingsinformasjonen min regelmessig. | Setup note about periodic credential reminders (reworded to credentials) |
| `vault_password_reminder_due_title` | Do you still remember your vault credentials? | Hugsar du framleis påloggingsinformasjonen til kvelvet ditt? | Reminder due title (reworded to credentials) |
| `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | Du har ikkje opna det krypterte kvelvet ved å skrive inn påloggingsinformasjonen din i denne perioden. Påloggingsinformasjonen din er den einaste måten å gjenopprette kvelvet på. | Reminder due message (reworded to credentials) |
| `vault_password_reminder_verify_action` | Verify my credentials | Stadfest påloggingsinformasjonen min | Reminder verify button (reworded to credentials) |
| `vault_password_reminder_verify_title` | Confirm your credentials | Stadfest påloggingsinformasjonen din | Verification screen title (reworded to credentials) |
| `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | Dette er ikkje ei opplåsing av kvelvet. Vi vil berre stadfeste at du framleis kjenner påloggingsinformasjonen din. | Verification screen message (reworded to credentials) |
| `vault_password_reminder_verified` | Credentials confirmed | Påloggingsinformasjonen er stadfesta | Verification success toast (reworded to credentials) |
| `vault_password_reminder_forgot_title` | Do not remember your credentials? | Hugsar du ikkje påloggingsinformasjonen din? | Forgot-credentials recovery title (reworded to credentials) |
| `vault_keyfile_only_warning_title` | Continuing without a password | Hald fram utan passord | Empty-secret (keyfile-only) warning dialog title at vault creation/password change |
| `vault_keyfile_only_warning_body` | You are continuing without a password. The vault will be protected by the keyfile only. If the keyfile is lost or changed, the vault cannot be recovered. Do you still want to continue without a password? | Du held fram utan passord. Kvelvet vil berre vere verna av nøkkelfila. Om nøkkelfila går tapt eller vert endra, kan ikkje kvelvet gjenopprettast. Vil du halda fram utan passord? | Empty-secret warning body: vault will be protected by the keyfile only; losing the keyfile makes it unrecoverable |
| `vault_keyfile_remove_requires_password_title` | Keyfile cannot be removed | Nøkkelfila kan ikkje fjernast | Keyfile removal refusal dialog title when the secret is shorter than 4 characters |
| `vault_keyfile_remove_requires_password_body` | To remove the keyfile, you need a password of at least 4 characters. Update your password to remove the keyfile. | For å fjerne nøkkelfila treng du eit passord på minst 4 teikn. Oppdater passordet ditt for å fjerne nøkkelfila. | Keyfile removal refusal body: at least 4 characters required to remove the keyfile; update the password first |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | Ei nøkkelfil er ein valfri ekstra påloggingsinformasjon: ho kan brukast saman med passordet eller PIN-koden din, eller åleine utan nokon av dei. Opplåsing krev fila, pluss passordet eller PIN-koden din om du har sett eitt: når ei nøkkelfil vert brukt, kan passordet også vere tomt, og kvelvet er då berre verna av nøkkelfila. Appen kombinerer passordet ditt med innhaldet i fila, så ei feil eller manglande fil (eller eit feil passord, om du har sett eitt) held kvelvet låst. For å fjerne nøkkelfila seinare må passordet ditt vere på minst 4 teikn. Fila sjølv blir aldri lagra i kvelvet eller lasta opp nokon stad.\n\nOpprette ei nøkkelfil: Ei generert .keyx-fil med ein tilfeldig 256-bit nøkkel blir tilrådd. Du kan også velje ei eksisterande fil. Bilde og dokument fungerer også, men føreseielege filer gjev svakare vern, og ei kvar redigering gjer dei ubrukelege. Å gje nytt namn til ei fil er greit. Å endre innhaldet er det ikkje.\n\nTryggaste oppsett: Oppbevar nøkkelfila utanfor denne eininga, til dømes på ein ekstern disk eller USB-pinne, og kopl til berre når du låser opp. Viss nokon får tak i telefonen din og passordet ditt, treng dei framleis fila.\n• Oppbevar minst ein sikkerheitskopi på ein eigen og trygg stad. Ein privat skykopi er grei viss kontoen har eit sterkt unikt passord og tofaktorautentisering.\n• Rediger eller lagre aldri nøkkelfila på nytt. Ein endra byte gjer henne ubrukeleg. Viss nøkkelfila går tapt eller blir endra, kan ikkje kvelvet gjenopprettast, sjølv om du kjenner passordet.\n• Biometrisk opplåsing ber ikkje om nøkkelfila. Slå av biometri viss fila må krevjast kvar gong.\n• Appen hugsar berre plasseringa til nøkkelfila viss du aktiverer \"Hugs plasseringa til nøkkelfila\".\n• Appen registrerer ikkje om kvelvet ditt bruker ei nøkkelfil. Difor blir valet for nøkkelfil vist på opplåsingsskjermen.\n• Du kan leggje til, erstatte eller fjerne ei nøkkelfil seinare i Innstillingar. Du må fyrst stadfeste den noverande påloggingsinformasjonen din og nøkkelfila. Å fjerne nøkkelfila krev eit passord på minst 4 teikn; å erstatte henne gjer det ikkje. | Keyfile FAQ answer (opening and final bullet updated for keyfile-only vaults: a password is optional with a keyfile, but removal requires at least 4 characters) |

## Keyfile-only credentials wording correction (this revision)

Reworded 9 existing fork-only keys from password/second-factor wording to credentials in `values-nn/strings.xml` (Norwegian Nynorsk). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was updated alongside the English source in the same commit. The existing table rows for these keys carry the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | Denne fila er svært lita (%1$d byte) og inneheld kanskje ikkje nok tilfeldigheit. Ei føreseieleg nøkkelfil gjev svakt vern – særleg når ho vert brukt åleine. Det er tilrådd å oppretta ei ny .keyx-fil for maksimal tryggleik. | Small-file warning shown only while configuring a keyfile: a predictable file gives weak protection, especially on its own (reworded; no longer framed as a second factor) |
| `vault_password_saved_title` | Have you saved your credentials? | Har du lagra påloggingsinformasjonen din? | Post-setup credentials-saved dialog title (reworded from password to credentials) |
| `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | Om du gløymer eller mister påloggingsinformasjonen din, mister du permanent tilgang til det krypterte kvelvet ditt. Sørg for at du har lagra påloggingsinformasjonen ein stad før du held fram. Bruk av ein passordbehandlar blir tilrådd. | Post-setup credentials-saved dialog message (reworded from password to credentials) |
| `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | Opne kvelvet med fingeravtrykk eller andlet i staden for å skrive inn påloggingsinformasjonen din. Du treng ikkje skrive inn påloggingsinformasjonen din på nytt. | Biometric offer message: open the vault with fingerprint or face instead of entering credentials (reworded) |
| `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | Om du vel å logge inn med biometri, må du hugse at du framleis må kjenne påloggingsinformasjonen din. | Biometric setup note: credentials are still needed after biometric enrollment (reworded) |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | Dersom nøkkelfila blir sletta, mista eller endra, kan du miste tilgangen til filene dine permanent. Sørg for å ta tryggingskopi av fila. | Keyfile loss warning body (no longer presupposes a known password) |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | Nøkkelfil fjerna. Kvelvet blir no berre opna med passord/PIN. | Notice after keyfile removal during password change: vault now opens with password/PIN only (reworded) |
| `require_password_after_reboot` | Require credentials after device reboot | Krev påloggingsinformasjon etter omstart av eininga | Settings switch requiring credentials on the first unlock after device reboot (reworded from password to credentials) |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | Ei nøkkelfil er ein valfri ekstra påloggingsinformasjon: ho kan brukast saman med passordet eller PIN-koden din, eller åleine utan nokon av dei. Opplåsing krev fila, pluss passordet eller PIN-koden din om du har sett eitt: når ei nøkkelfil vert brukt, kan passordet også vere tomt, og kvelvet er då berre verna av nøkkelfila. Appen kombinerer passordet ditt med innhaldet i fila, så ei feil eller manglande fil (eller eit feil passord, om du har sett eitt) held kvelvet låst. For å fjerne nøkkelfila seinare må passordet ditt vere på minst 4 teikn. Fila sjølv blir aldri lagra i kvelvet eller lasta opp nokon stad.\n\nOpprette ei nøkkelfil: Ei generert .keyx-fil med ein tilfeldig 256-bit nøkkel blir tilrådd. Du kan også velje ei eksisterande fil. Bilde og dokument fungerer også, men føreseielege filer gjev svakare vern, og ei kvar redigering gjer dei ubrukelege. Å gje nytt namn til ei fil er greit. Å endre innhaldet er det ikkje.\n\nTryggaste oppsett: Oppbevar nøkkelfila utanfor denne eininga, til dømes på ein ekstern disk eller USB-pinne, og kopl til berre når du låser opp. Viss nokon får tak i telefonen din og passordet ditt, treng dei framleis fila.\n• Oppbevar minst ein sikkerheitskopi på ein eigen og trygg stad. Ein privat skykopi er grei viss kontoen har eit sterkt unikt passord og tofaktorautentisering.\n• Rediger eller lagre aldri nøkkelfila på nytt. Ein endra byte gjer henne ubrukeleg. Viss nøkkelfila går tapt eller blir endra, kan ikkje kvelvet gjenopprettast, sjølv om du kjenner passordet.\n• Biometrisk opplåsing ber ikkje om nøkkelfila. Slå av biometri viss fila må krevjast kvar gong.\n• Appen hugsar berre plasseringa til nøkkelfila viss du aktiverer \"Hugs plasseringa til nøkkelfila\".\n• Appen registrerer ikkje om kvelvet ditt bruker ei nøkkelfil. Difor blir valet for nøkkelfil vist på opplåsingsskjermen.\n• Du kan leggje til, erstatte eller fjerne ei nøkkelfil seinare i Innstillingar. Du må fyrst stadfeste den noverande påloggingsinformasjonen din og nøkkelfila. Å fjerne nøkkelfila krev eit passord på minst 4 teikn; å erstatte henne gjer det ikkje. | Keyfile FAQ answer: a keyfile is an optional extra credential, usable alone or together with a password/PIN (opening sentence reworded; no longer framed as a second factor) |

## Share metadata info (this revision)

One fork-only key (`share_metadata_info_message`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the info icon in the 'Clear metadata before sharing' settings dialog. English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `share_metadata_info_message` | When this setting is on, Calypso Gallery shares a cleaned copy of the file and leaves your original untouched. The cleaned copy is written by rewriting the image container (or remuxing the video) without the selected metadata, keeping the pixels, dimensions, orientation and color profile. This works for JPG/JPEG, PNG and WebP images in both Location only and Comprehensive metadata modes. For MP4/MOV videos, the file is always losslessly remuxed, which removes standard container metadata (location, device, and creation tags) in both modes. Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW and others) cannot be rewritten safely, so they are shared exactly as they are. The temporary cleaned copy is deleted automatically once sharing is done. | Når denne innstillinga er på, deler Calypso Gallery ein reinsa kopi av fila og let originalen stå urørt. Den reinsa kopien vert laga ved å skriva bildebehaldaren på nytt (eller ved å remukse videoen) utan dei valde metadatane, samstundes som pikselar, dimensjonar, orientering og fargeprofil vert bevarte. Dette verkar for JPG/JPEG-, PNG- og WebP-bilete i både «Berre posisjon»- og «Omfattande metadata»-modus. MP4/MOV-videoar blir alltid remuksa tapsfritt i begge modusane, noko som fjernar standard kontainer-metadata (posisjon, eining og opprettingsmerke). Andre format (GIF, HEIC, AVIF, JPEG XL, SVG, RAW med fleire) kan ikkje skrivast sikkert på nytt, så dei vert delte nøyaktig som dei er. Den mellombelse reinsa kopien vert sletta automatisk når delinga er ferdig. | Info-icon dialog for the Clear metadata before sharing setting: explains the cleaned-copy mechanism (original untouched, temp copy deleted after sharing), that JPG/JPEG, PNG and WebP images support both modes, that MP4/MOV videos are always losslessly remuxed (removing standard container metadata in both modes), and that other formats share as-is |

## App-lock timing, source cleanup, Date Taken FAQ, and English-only entries (this revision)

Four translatable keys (`app_lock_mode_label`, `app_lock_mode_cold_start`, `app_lock_mode_every_entry`, `cleaning_up_source_files`) were localized in all 9 blind-test locales. `faq_12_text` was already localized in every locale but was missing from most of these lists; it is included here for parity. The remaining rows are `translatable="false"` entries (the `avif` format label and license-list texts/URLs/titles) that intentionally stay English-only in every locale; they are listed here so the comparison is complete. The `share_metadata_failed` row in the Secure sharing section above was also corrected: its key cell had been overwritten with the English text and the localized texts still described the previous storage-full wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `app_lock_mode_label` | Lock timing | Låsetidspunkt | Settings dialog title for app lock timing |
| `app_lock_mode_cold_start` | Only on app start | Berre ved appstart | App lock mode option: lock only when the app is started |
| `app_lock_mode_every_entry` | On every entry | Kvar gong appen vert opna | App lock mode option: lock on every entry into the app |
| `cleaning_up_source_files` | Cleaning up source files… | Ryddar opp i kjeldefiler… | Progress text while original source files are cleaned up after a vault operation |
| `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | Opptaksdatoen vert lesen frå EXIF-dataa til biletet. Filer kopierte frå andre stader kan mista han (nokre appar, t.d. chat-appar, fjernar EXIF); då fell sorteringa attende til endringsdatoen (kopidatoen) til fila. Calypso Gallery gjenopprettar opptaksdatoen automatisk etter kopiering, flytting og redigering i appen. Viss ei fil framleis vert sortert etter kopidatoen, manglar EXIF-opptaksdatoen og kan ikkje gjenopprettast av galleriet. | FAQ answer about Date Taken sorting (already localized; listed here for parity across all reports) |
| `avif` | AVIF | *(translatable="false"; not localized)* | Format label; English-only by design |
| `license_androidx_additional_text` | Bundles AndroidX libraries androidx.print, androidx.lifecycle:lifecycle-runtime, androidx.constraintlayout, androidx.documentfile, androidx.swiperefreshlayout, and androidx.room (runtime and ktx, plus Room compiler-generated code).\n\nCopyright The Android Open Source Project\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_additional_title` | AndroidX (additional components: Print, Lifecycle, ConstraintLayout, DocumentFile, SwipeRefreshLayout, Room) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_additional_url` | https://developer.android.com/jetpack/androidx/releases | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_biometric_text` | Copyright The Android Open Source Project\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_biometric_title` | AndroidX Biometric (biometric prompt) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_biometric_url` | https://developer.android.com/jetpack/androidx/releases/biometric | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_exifinterface_text` | Copyright The Android Open Source Project\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_exifinterface_title` | AndroidX ExifInterface (EXIF metadata) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_androidx_exifinterface_url` | https://developer.android.com/jetpack/androidx/releases/exifinterface | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_crabby_avif_text` | Bundles Rust crate crabby-avif (0.1.0, commit 438d355) with the dav1d C decoder (1.5.5, built from source).\n\nCopyright (c) the CrabbyAvif authors (Apache-2.0) and the dav1d authors (BSD-2-Clause)\n\nLicensed under the Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option (CrabbyAvif); BSD 2-Clause License (dav1d): redistribution and use in source and binary forms, with or without modification, are permitted provided that the above copyright notice and this list of conditions are retained in source distributions and reproduced in binary distributions, and neither the name of the copyright holders nor contributors may be used to endorse products derived from this software without specific prior written permission. THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_crabby_avif_title` | CrabbyAvif (AVIF decoding) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_crabby_avif_url` | https://github.com/webmproject/CrabbyAvif | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_fast_scroller_text` | Copyright © Tibor Kaputa\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_fast_scroller_title` | RecyclerView-FastScroller (section scrollbar) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_fast_scroller_url` | https://github.com/tibbi/RecyclerView-FastScroller | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_material_components_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_material_components_title` | Material Components for Android (UI components) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_material_components_url` | https://github.com/material-components/material-components-android | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_gif_text` | Bundles Rust crate gif (0.14.2).\n\nCopyright (c) 2015 nwin / The image-rs Developers\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_gif_url` | https://github.com/image-rs/image-gif | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_image_webp_text` | Bundles Rust crate image-webp (0.2.5).\n\nCopyright (c) image-rs/image-webp contributors\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_image_webp_url` | https://github.com/image-rs/image-webp | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_jni_sys_text` | Bundles Rust crate jni-sys (0.4.1).\n\nCopyright (c) 2015 The rust-jni-sys Developers\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_jni_sys_url` | https://github.com/jni-rs/jni-sys | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_jxl_oxide_text` | Bundles Rust crate jxl (0.8.0).\n\nCopyright (c) the JPEG XL Project Authors\n\nLicensed under the BSD 3-Clause License.\n\nRedistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:\n\n1. Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.\n2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.\n3. Neither the name of the copyright holder nor the names of its contributors may be used to endorse or promote products derived from this software without specific prior written permission.\n\nTHIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS \"AS IS\" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_jxl_oxide_url` | https://github.com/libjxl/jxl-rs | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_media_support_text` | Bundles transitive Rust crates for calypso-media: fdeflate (0.3.7), flate2 (1.1.11), miniz_oxide (0.8.9, 0.9.1), weezl (0.1.12), crc32fast (1.5.6), adler2 (2.0.1), simd-adler32 (0.3.10), byteorder-lite (0.1.0), byteorder (1.5.1), bitflags (2.13.2), cfg-if (1.0.5), quick-error (2.0.1), jni-sys-macros (0.4.1), jxl (0.8.0), jxl_simd (0.8.0), jxl_transforms (0.8.0), array-init (2.1.0), num-traits (0.2.19), thiserror (2.0.21), resvg (0.51.0), usvg (0.51.0), tiny-skia (0.12.0), tiny-skia-path (0.12.0), kurbo (0.13.1), svgtypes (0.16.2), simplecss (0.2.2), roxmltree (0.21.3), data-url (0.3.2), imagesize (0.15.0), rgb (0.8.53), crabby-avif (0.1.0), dav1d (1.5.5), aho-corasick (1.1.5), arrayref (0.3.9), arrayvec (0.7.9), bytemuck (1.25.2), either (1.19.0), euclid (0.22.14), fearless_simd (1.3.0), filtra (0.1.1), filtra_core (0.1.1), filtra_kernels (0.1.1), filtra_types (0.1.1), float-cmp (0.9.0), hashbrown (0.12.3), indexmap (1.9.3), itertools (0.13.0), itoa (1.0.19), libc (0.2.191), libloading (0.8.9), memchr (2.8.4), minimal-lexical (0.2.1), nom (7.1.3), once_cell (1.21.4), os_str_bytes (6.6.1), polycool (0.4.0), regex (1.13.2), regex-automata (0.4.19), regex-syntax (0.8.12), rustc-hash (2.1.4), serde (1.0.230), serde_core (1.0.230), serde_json (1.0.157), siphasher (1.0.5), smallvec (1.16.6), strict-num (0.1.1), and zmij (1.0.23).\n\nCopyright (c) the respective crate authors and contributors.\n\nLicensed under MIT (or Apache-2.0 / BSD-2-Clause / BSD-3-Clause / Zlib / 0BSD / Unlicense, as applicable per crate).\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_media_support_title` | fdeflate / flate2 / miniz_oxide / weezl / support crates | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_media_support_url` | https://crates.io | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_png_text` | Bundles Rust crate png (0.18.1).\n\nCopyright (c) 2015 nwin / The image-rs Developers\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_png_url` | https://github.com/image-rs/image-png | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_resvg_text` | Bundles Rust crates resvg (0.51.0), usvg (0.51.0), and tiny-skia (0.12.0).\n\nCopyright (c) the Resvg Authors\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_resvg_title` | resvg (SVG rendering) | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_resvg_url` | https://github.com/linebender/resvg | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_zlib_rs_text` | Bundles transitive Rust crate zlib-rs (0.6.9).\n\nCopyright (c) Trifecta Tech Foundation and zlib-rs contributors\n\nLicensed under the zlib License (Zlib).\n\nThis software is provided \'as-is\', without any express or implied warranty. In no event will the authors be held liable for any damages arising from the use of this software.\n\nPermission is granted to anyone to use this software for any purpose, including commercial applications, and to alter it and redistribute it freely, subject to the following restrictions:\n\n1. The origin of this software must not be misrepresented; you must not claim that you wrote the original software. If you use this software in a product, an acknowledgment in the product documentation would be appreciated but is not required.\n2. Altered source versions must be plainly marked as such, and must not be misrepresented as being the original software.\n3. This notice may not be removed or altered from any source distribution. | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_zlib_rs_title` | zlib-rs | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |
| `license_rust_zlib_rs_url` | https://github.com/trifectatechfoundation/zlib-rs | *(translatable="false"; not localized)* | Third-party license list entry; English-only by design |


## PIN dots empty-PIN notice (this revision)

One fork-only key (`pin_dots_empty_pin_notice`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). It is shown when enabling the per-digit PIN dots after authenticating with an empty secret on a keyfile-only vault: the switch stays off, but now with an explanation instead of silently doing nothing. The toggle row deliberately stays visible for an empty secret (unlike the over-12-digits case) so its disappearance cannot disclose that the length is 0; only the RAM-held authenticated length is consulted, nothing about the length is written to disk for this check.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `pin_dots_empty_pin_notice` | PIN dots need a PIN of at least 1 digit. Your vault currently opens with a keyfile only, so there is no PIN length to show. | PIN-prikkar krev ein PIN på minst 1 siffer. Kvelvet ditt vert for tida berre opna med ei nøkkelfil; det finst inga PIN-lengd å vise. | Shown instead of silently leaving PIN dots off when enabling it after authenticating with an empty secret (keyfile-only vault); the toggle row stays visible so the 0 length is not disclosed by its disappearance |

## Vault keyfile pick-title wording (this revision)

Updated 1 existing fork-only ADR 0012 Phase 3 key (`vault_keyfile_pick_title`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`. The existing table row for this key carries the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_pick_title` | Choose an existing keyfile | Vel ei eksisterande nøkkelfil | Option to select an existing file as keyfile (creation/add and unlock modals) |

## Encrypt confirmation — delete-empty-folder checkbox (this revision)

Two fork-only keys (`encrypt_delete_empty_folder_checkbox`, `encrypt_delete_empty_folder_note`) were added across the audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the confirmation-dialog checkbox that deletes the source folder after encryption when it becomes empty. English source: `values/strings.xml` (`values/strings.xml:385`).

| Key | English | Localized | Description |
|---|---|---|---|
| `encrypt_delete_empty_folder_checkbox` | Delete source folder if it becomes empty | Slett kildefolderen om han blir tom | Checkbox on the encrypt confirmation dialog; shown when the source folder would become empty after encryption |
| `encrypt_delete_empty_folder_note` | Only deletes the folder if no non-media files, skipped items, or subfolders remain. Default comes from File operations settings. | Slettar berre folderen om ingen ikkje-mediefiler, oversprungne element eller underfolderar er igjen. Standardverdien kjem frå innstillingane for filoperasjonar. | Explanatory note under the checkbox |

## Post-reboot credential gate wording — device disambiguation (this revision)

One existing fork-only ADR 0012 Phase 2 key (`require_password_after_reboot`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) to name the device explicitly, so the settings switch cannot be read as asking for credentials after the app restarts (it applies on the first unlock after a device reboot). The resource key name is unchanged; only the displayed label changed.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `require_password_after_reboot` | Require credentials after device reboot | Krev påloggingsinformasjon etter omstart av eininga | Settings switch requiring credentials on the first unlock after device reboot (device now named explicitly; previously "Require credentials after reboot") |

Each `<lang>_translation_comparison.md` ends with a `## Post-reboot credential gate wording — device disambiguation (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart, and the existing table rows for this key carry the same updated wording.

## Vault disconnect & management wording (this revision)

Added 4 new fork-only keys (`disconnect_encrypted_vault`, `disconnect_encrypted_vault_action`, `disconnect_encrypted_vault_confirm`, `encrypted_vault_disconnected`) and updated 2 existing fork-only keys (`create_encrypted_vault`, `empty_encrypted_vault`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`. The existing table rows for `create_encrypted_vault` and `empty_encrypted_vault` carry the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `create_encrypted_vault` | Create or choose encrypted vault | Opprett eller vel kryptert kvelv | Vault setup row shown when no active vault is connected |
| `empty_encrypted_vault` | Delete encrypted vault | Slett kryptert kvelv | Destructive vault deletion row in Vault management |
| `disconnect_encrypted_vault` | Disconnect encrypted vault | Kopla frå kryptert kvelv | Non-destructive row in Vault management to turn off the active vault |
| `disconnect_encrypted_vault_action` | Disconnect | Kopla frå | Positive confirmation button in the disconnect dialog |
| `disconnect_encrypted_vault_confirm` | Your encrypted files will stay intact on disk and will not be deleted or decrypted. The app will hide the vault and behave as a normal gallery until you reconnect it via Settings → Create or choose encrypted vault. | Dei krypterte filene dine blir verande urørte på disken og blir korkje sletta eller dekrypterte. Appen skjuler kvelvet og fungerer som eit vanleg galleri til du koplar det til att via Innstillingar → Opprett eller vel kryptert kvelv. | Confirmation dialog body explaining that files stay intact on disk |
| `encrypted_vault_disconnected` | Encrypted vault disconnected | Kryptert kvelv kopla frå | Toast confirmation after disconnecting the active vault |
## Same-keyfile replacement guard & remember-location note (this revision)

Added 2 new fork-only keys (ault_keyfile_same_file_title, ault_keyfile_same_file_body) across all 11 audited locales (alues/, alues-tr/, and the 9 blind-test locales). English source: alues/strings.xml.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| ault_keyfile_same_file_title | Same keyfile selected | Same nøkkelfil vald | Notice dialog title when replacement pick matches the current keyfile |
| ault_keyfile_same_file_body | This file matches your current keyfile. Choose a different file to replace it. | Denne fila samsvarar med den noverande nøkkelfila di. Vel ei anna fil for å erstatta henne. | Notice dialog body instructing the user to pick a different file |
| `vault_keyfile_remember_security_note` | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | Dersom plasseringa blir lagra, slepp du å velja plasseringa til nøkkelfila manuelt kvar gong du opnar kvelvet, men andre vil kunna sjå at du bruker ei nøkkelfil. Hald ho av for å skjule det. | Security note explaining convenience and deniability trade-off of remembering keyfile location |


## Vault background & timeout FAQ (this revision)

Added 2 new fork-only FAQ keys (`faq_vault_timeout_title`, `faq_vault_timeout_text`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `faq_vault_timeout_title` | What happens if I switch apps or turn off the screen while inside the Encrypted Vault? | Kva skjer dersom eg byter app eller slår av skjermen medan eg er i det krypterte kvelvet? | FAQ question title explaining vault backgrounding, screen-off, and 30-minute expiry behavior |
| `faq_vault_timeout_text` | Whenever you leave the app or turn off the screen while inside the Encrypted Vault, the encryption keys and viewing caches are wiped from memory immediately. (If a vault file operation is actively running, only the keys needed to finish that transfer stay in memory until it completes, while viewing caches are still cleared right away.)\n\n• Returning within 30 minutes: After unlocking on the full-screen lock gate with your password, PIN, or biometrics, you can continue right where you left off.\n\n• Returning after more than 30 minutes (or after the system stops the background process): For security and privacy, the vault session closes completely and takes you straight back to the normal gallery home screen without even showing a vault unlock screen. You can open the Encrypted Vault again from the normal gallery whenever you need it. | Når du forlèt appen eller slår av skjermen medan du er inne i det krypterte kvelvet, blir krypteringsnøklane og visingshurtigbufferane sletta frå minnet straks. (Dersom ei filhandling i kvelvet held på, blir berre nøklane som trengst haldne til ho er ferdig, medan visingshurtigbufferar framleis blir tømde med ein gong.)\n\n• Dersom du kjem attende innan 30 minutt: Etter at du har låst opp fullskjermsperra med passord, PIN eller biometri, kan du halde fram akkurat der du slapp.\n\n• Dersom du kjem attende etter meir enn 30 minutt (eller etter at systemet avslutta bakgrunnsprosessen): Av omsyn til tryggleik og personvern blir kvelvøkta avslutta heilt, og du blir send rett tilbake til startsida i det vanlege galleriet utan at opplåsingsskjermen for kvelvet blir vist. Du kan opne det krypterte kvelvet på nytt frå det vanlege galleriet når du treng det. | FAQ answer covering immediate RAM wipe, 30-minute lock-gate resume, and >30-minute/process-death redirect to the normal gallery |

## Resume operation labels (this revision)

Added 2 new fork-only resume-prompt label keys (`resume_op_delete`, `resume_op_restore`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). The labels name the interrupted operation kind in the resume prompt (for example the Turkish deletion label reads as the noun "Silme" so the message reads naturally).

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `resume_op_delete` | Deletion | Sletting | Operation-type label in the interrupted-operation prompt for DELETE batches. |
| `resume_op_restore` | Restore | Gjenoppretting | Operation-type label in the interrupted-operation prompt for recycle-bin RESTORE batches. |

## Busy operation warning (this revision)

Added 1 new fork-only warning key (`operation_in_progress_warning`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). It is shown in a detailed dialog when a second file operation is rejected because another operation is already running.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `operation_in_progress_warning` | Another file operation is already running. Wait for it to finish before starting a new copy, move, delete, restore, encrypt or decrypt operation. | En annan filoperasjon pågår allereie. Vent til han er ferdig før du startar ein ny kopi-, flytt-, slette-, gjenopprettings-, krypterings- eller dekrypteringsoperasjon. | Busy dialog text shown when an operation is rejected because another foreground file operation owns the registry. |

## Device-owner prompt wording (this revision)

One existing fork-only key (`device_owner_verify_subtitle`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) so the device-owner prompt does not imply a PIN-only lock screen. Device-owner verification now accepts weak or strong biometrics plus the device credential on every API level; Android's system prompt adapts to the configured PIN, pattern, or alphanumeric password. Vault biometric unlock and enrollment remain strong-biometric-only. The existing table row for this key carries the updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `device_owner_verify_subtitle` | Confirm with your biometric or device screen lock to continue. The vault password is not required. | Stadfest med biometri eller skjermlås for eininga for å halde fram. Kvelvpassordet er ikkje nødvendig. | Device-owner confirmation prompt subtitle shown before archive/unarchive, export, disconnect, vault switch, global screenshot disable, and vault biometric disable |

## Device-owner screen-lock button (this revision)

One new fork-only key (`device_owner_use_screen_lock`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). Device-owner verification is now two-stage: an available weak (Class 2) or strong biometric is offered first with a biometric-only prompt whose negative button carries this label; the device credential (PIN, pattern, or alphanumeric password) is shown only as the fallback. This prevents the combined prompt from going straight to the credential and skipping an enrolled weak face. Back/cancel aborts without falling back. Vault biometric unlock and enrollment remain strong-biometric-only.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `device_owner_use_screen_lock` | Use device screen lock | Bruk skjermlåsen for eininga | Negative button on the biometric-only device-owner prompt; choosing it falls back to the device screen lock (PIN, pattern, or password) |


## Share preparation progress (this revision)

Three new fork-only keys (`share_preparing_title`, `share_preparing_single`, `share_preparing_progress`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the cancelable share-preparation progress dialog. English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `share_preparing_title` | Preparing to share | Førebur deling | Title of the cancelable share-preparation progress dialog |
| `share_preparing_single` | Preparing media… | Førebur medium… | Progress status text for a single image or video being sanitized before sharing |
| `share_preparing_progress` | Preparing (%1$d/%2$d)… | Førebur (%1$d/%2$d)… | Progress status text showing current/total items during a multi-file share sanitization |


## Metadata removal FAQ (this revision)

Two new fork-only FAQ keys (`faq_metadata_removal_title`, `faq_metadata_removal_text`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `faq_metadata_removal_title` | How does metadata removal work? | Korleis fungerer fjerning av metadata? | FAQ question title explaining how metadata removal works across Settings and Properties |
| `faq_metadata_removal_text` | Calypso Gallery offers two separate ways to remove metadata:\n\n• Settings → Clear metadata before sharing: Creates a cleaned temporary copy and leaves your original file untouched. If cleaning fails or you cancel, sharing is stopped and any incomplete temporary copy is deleted. For slower jobs, a cancelable progress dialog appears after 250 ms.\n• Properties → Remove metadata: Modifies the original file in place permanently and cannot be undone.\n\nSupported formats:\n• Images (JPG/JPEG, PNG, WebP): The container is rewritten while preserving pixels, dimensions, orientation, and color profile.\n• Videos (MP4/MOV): Losslessly remuxed while preserving video/audio quality and orientation.\n• Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV, and others) cannot be rewritten safely, so they are shared as-is when sharing and skipped in Properties.\n\nLocation only vs Comprehensive metadata:\n• For images, Location only removes GPS tags (EXIF and XMP GPS) while keeping camera details and capture date. Comprehensive metadata removes standard non-dimension EXIF, IPTC, XMP, and supported container metadata, and anonymizes the shared filename. Dimensions, orientation, color profile, trailing data (such as Motion Photo payloads), or encoded stream metadata (such as video SEI) may remain.\n• For videos, remuxing removes standard container metadata (location, device, and creation tags). When sharing, Location only still remuxes MP4/MOV videos so GPS coordinates are never leaked (keeping the original base name with a random suffix). In Properties, removing GPS only skips videos so your original file's capture date and device details are not permanently erased.\n\nTemporary share copies & 10-minute cache:\n• Cleaned share copies are stored under Pictures/Calypso/Shared (images) and Movies/Calypso/Shared (videos), hidden from galleries with a .nomedia marker, and deleted automatically after 30 minutes.\n• Re-sharing the exact same unmodified file in the same mode within 10 minutes reuses the existing verified copy so large videos are not remuxed twice (leaving at least 20 minutes before cleanup, and reusing the same temporary random filename suffix during that window). | Calypso Gallery tilbyr to separate måtar å fjerne metadata på:\n\n• Innstillingar → Fjern metadata før deling: Lagar ein reinsa mellombels kopi og let originalfila vere urørt. Viss reinsinga mislykkast eller du avbryt, blir delinga stoppa og den ufullstendige kopien sletta. Ved tregare jobbar visest ein avbrytbar framdriftsdialog etter 250 ms.\n• Eigenskapar → Fjern metadata: Endrar originalfila permanent på staden og kan ikkje angrast.\n\nStøtta format:\n• Bilete (JPG/JPEG, PNG, WebP): Behaldaren blir skriven på nytt medan pikslar, dimensjonar, orientering og fargeprofil blir bevarte.\n• Videoar (MP4/MOV): Blir remuksa tapsfritt medan video-/lydkvalitet og orientering blir bevarte.\n• Andre format (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV m.fl.) kan ikkje skrivast sikkert på nytt, så dei blir delte som dei er og hoppa over i Eigenskapar.\n\nBerre posisjon vs. Omfattande metadata:\n• For bilete fjernar Berre posisjon GPS-merke (EXIF og XMP GPS) og beheld kameradetaljar og opptaksdato. Omfattande metadata fjernar standard ikkje-dimensjonsbasert EXIF, IPTC, XMP og støtta kontainer-metadata, og anonymiserer det delte filnamnet. Dimensjonar, orientering, fargeprofil, etterfølgjande data (som Motion Photo) eller koda straummetadata (som video-SEI) kan bli verande.\n• For videoar fjernar remuksing standard kontainer-metadata (posisjon, eining og oppretting). Ved deling blir difor MP4/MOV-videoar også remuksa i Berre posisjon-modus for å unngå GPS-lekkasje (basisnamnet blir behalde med eit tilfeldig suffiks). I Eigenskapar hoppar Berre GPS over videoar slik at opptaksdato og einingsdetaljar i originalfila ikkje blir permanent sletta.\n\nMellombelse delingskopiar og 10-minutts buffer:\n• Reinsa kopiar blir lagra under Pictures/Calypso/Shared (bilete) og Movies/Calypso/Shared (videoar), gøymde med ei .nomedia-fil, og blir sletta automatisk etter 30 minutt.\n• Viss du deler nøyaktig same uendra fil i same modus innan 10 minutt, blir den verifiserte kopien brukt på nytt slik at store videoar ikkje blir remuksa to gonger (minst 20 minutt står att før sletting, og det same mellombelse tilfeldige suffikset blir brukt i dette tidsrommet). | FAQ answer covering temp copy vs in-place removal, supported formats, video Location-only exception, 250 ms debounced dialog, 30-min cleanup, and 10-min cache |
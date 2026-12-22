# Norwegian Bokmål (values-nb-rNO) Translation Completion & English 1-to-1 Comparison

## New fork strings - bottom actions, view switch, biometrics and vault UI (16 keys)

Added to `values-nb-rNO/strings.xml`. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_bottom_action_names` | Show action names in the bottom action bar | Vis navn på handlingene i handlingslinjen nederst | Fullscreen media setting, default ON |
| 2 | `show_albums` | Show albums | Vis album | Files-view overflow item that returns to the album view |
| 3 | `vault_biometric_offer_title` | Biometric access to the vault | Biometrisk tilgang til hvelvet | One-time offer after first vault creation |
| 4 | `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | Åpne hvelvet med fingeravtrykk eller ansikt i stedet for å skrive inn legitimasjonen din. Du trenger ikke å skrive den inn på nytt. | Same |
| 5 | `vault_biometric_offer_accept` | Set up biometric access | Sett opp biometrisk tilgang | Positive button |
| 6 | `vault_biometric_offer_decline` | Not now | Ikke nå | Negative button |
| 7 | `password_strength_bad` | Very weak | Svært svak | Vault password strength |
| 8 | `password_strength_poor` | Weak | Svak | Vault password strength |
| 9 | `password_strength_weak` | Fair | Middels | Vault password strength |
| 10 | `password_strength_good` | Strong | Sterk | Vault password strength |
| 11 | `password_strength_excellent` | Very strong | Svært sterk | Vault password strength |
| 12 | `password_strength_hint` | A longer password with mixed characters is harder to crack. | Et langt passord med varierte tegn er vanskeligere å knekke. | Shown before typing |
| 13 | `vault_unlock_time_unit` | s | s | Localized seconds unit |
| 14 | `search_in_storage` | Search in storage | Søk i lagring | Second option in unencrypted copy destination picker |
| 15 | `password_must_be_at_least_4_characters` | Password must be at least 4 characters long | Passordet må være minst 4 tegn | Alphanumeric minimum length |
| 16 | `biometric_disable_confirmation` | Confirm your biometric identity to disable biometric vault access | Bekreft din biometriske identitet for å deaktivere biometrisk tilgang til hvelvet | Shown in biometric confirmation prompt |

## ADR 0003 — resumable file operations (7 new keys)

Added to `values-nb-rNO/strings.xml`. Placeholders (`%1$s`, `%2$s`, `%1$d`) are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `space_unverified_warning` | Free space could not be verified (%2$s). About %1$s is required; the operation will be attempted and may stop if space runs out. | Kunne ikke bekrefte ledig lagringsplass (%2$s). Omtrent %1$s trengs; operasjonen forsøkes, men kan stoppe hvis plassen tar slutt. | SAF/OTG free-space warning; `%1$s` = required size, `%2$s` = reason |
| 2 | `resume_operations_title` | Interrupted operations | Avbrutte operasjoner | One-time process-death dialog title |
| 3 | `resume_operations_message` | %1$d operation(s) were interrupted. No data was lost — continue where they stopped? | %1$d operasjon(er) ble avbrutt. Ingen data gikk tapt – fortsett der de stoppet? | `%1$d` = interrupted operation count |
| 4 | `resume_continue` | Continue | Fortsett | Positive dialog button |
| 5 | `resume_later` | Not now | Ikke nå | Negative dialog button |
| 6 | `resume_done` | Operations completed. | Operasjonene er fullført. | Success toast after resume |
| 7 | `resume_failed` | Some operations could not be completed; source files were preserved. | Noen operasjoner kunne ikke fullføres; kildefilene ble beholdt. | Failure toast; no data loss |
| 8 | `space_unverified_title` | Free space unverified | Lagringsplass ikke bekreftet | Explicit-consent dialog title for SAF/OTG free space |
| 9 | `space_continue_anyway` | Continue anyway | Fortsett likevel | Positive button: proceed without a verified space reading |

> **Scope:** `app/src/main/res/values-nb-rNO/strings.xml` was audited against `app/src/main/res/values/strings.xml`. Three existing errors/typos were corrected, two multiline placeholders were normalized, and all 91 missing strings were translated into Norwegian Bokmål and added, bringing `values-nb-rNO` to full parity (363 `<string>` + 2 `<plurals>` = 365 app resource entries; `search` and 17 previously overridden shared UI keys from `fossify-commons` plus 4 additional `fossify-commons` UI keys (`exclude_folder`, `column_count`, `open_the_recycle_bin`, `version_placeholder`) newly overridden because they are missing in `fossify-commons` `values-nb-rNO`; 364 total comparison rows with plural forms expanded). Nine keys that were missing from `values-nb-rNO/strings.xml` were translated and added (`number_of_items`, `random`, `shuffle`, `stop_showing_excluded`, `copy_to_clipboard`, `encrypt`, `decrypt`, `encrypt_album`, `decrypt_album`), and eleven existing entries were revised so that files and albums use the new \"encrypt / decrypt\" wording and so that the favorites import/export labels mention virtual albums as well. Subsequently, 22 additional keys were localized in `values-nb-rNO/strings.xml`, `hide_folder_description` was removed, and `default_hidden_album` was marked `translatable="false"` (`Default Secret Album`), bringing `values-nb-rNO/strings.xml` to 384 `<string>` + 2 `<plurals>` = 386 resource entries and 385 total comparison rows.
> **Key Terminology:** `Settings` → `Innstillinger` · `Default` → `Standard` / `Systemstandard` · `Folder` → `Mappe` · `Album` → `Album` · `Encrypted Vault` → `Kryptert hvelv` · `Hidden` → `Skjult` · `Excluded` → `Ekskludert` · `Password` → `Passord` · `Alphanumeric` → `Alfanumerisk` · `Encrypt / Decrypt` → `Krypter / Dekrypter` · `Thumbnails` → `Minibilder` · `Recycle bin` → `Papirkurv` · `Clipboard` → `Utklippstavlen`

## 1. Summary of Revisions & Newly Added Norwegian Bokmål Strings & Translations

### 1.1 Revisions to Previously Existing Translations

| Key (`name`) | Old `values-nb-rNO` | New `values-nb-rNO` | Status / Notes |
|---|---|---|---|
| `no_media_with_filters` | Ingen media-filer er funnet med de valgte filtrene. | Ingen mediafiler er funnet med de valgte filtrene. | **Improved** (Removed stray hyphen to match `mediafiler` in `no_media_add_included`) |
| `change_filters_underlined` | `<u>Endre filtere</u>` | <u>Endre filtre</u> | **Fixed** (Correct Bokmål plural of *filter* is *filtre*, not *filtere*) |
| `invalid_values` | Oppfør en gyldig oppløsning | Vennligst oppgi en gyldig oppløsning | **Fixed** (*oppfør* means behave/list; *oppgi* means enter) |
| `included_activity_placeholder` | *(literal newlines around `\n`)* | Hvis du har noen mapper som inneholder media, men ikke ble gjenkjent av appen, kan du legge dem til manuelt her.\n\nÅ legge til noen elementer her, ekskluderer ikke noen annen mappe. | **Normalized** (Removed stray spaces caused by literal XML newlines) |
| `excluded_activity_placeholder` | *(literal newlines around `\n`)* | Ekskludering av mapper vil gjøre dem sammen med deres undermapper, skjulte bare i Calypso Gallery. De vil fortsatt være synlige i andre apper.\n\nHvis du vil skjule dem fra andre apper også, bruk Skjul-funksjonen. | **Normalized** (Removed stray spaces caused by literal XML newlines) |

### 1.2 Newly Added Fork-Only Strings (66 Keys)

These 66 strings were introduced by this fork (Calypso Gallery) and do not exist in the original Fossify Gallery:

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|---|
| 10 | `video_double_tap_duration` | Double-tap seek duration | Søketid ved dobbelttrykk | Video settings: double-tap forward/rewind seek interval |
| 11 | `video_seek_duration_seconds` | %d seconds | %d sekunder | Used with durations 3, 5, 10, 15 via String.format |
| 12 | `create_virtual_album` | Create virtual album | Opprett virtuelt album | Virtual albums section action |
| 13 | `new_virtual_album` | New album… | Nytt album… | Action label for creating a new virtual album |
| 14 | `rename_virtual_album` | Rename album | Gi albumet nytt navn | Action label to rename a virtual album |
| 15 | `album_name` | Album name | Albumnavn | Input hint / label for album name |
| 16 | `virtual_folder_name` | Virtual album name | Navn på virtuelt album | Input hint / label for virtual album |
| 17 | `virtual_album_name_empty` | The album name cannot be empty | Albumnavnet kan ikke være tomt | Validation error when album name is empty |
| 18 | `virtual_album_exists` | An album with this name already exists | Et album med dette navnet finnes allerede | Validation error when album name already exists |
| 19 | `add_to_virtual_album` | Add to virtual album | Legg til i virtuelt album | Menu action to add items to a virtual album |
| 20 | `remove_from_virtual_album` | Remove from virtual album | Fjern fra virtuelt album | Menu action to remove items from a virtual album |
| 21 | `added_to_virtual_album` | Added to \"%s\" | Lagt til i \"%s\" | Toast message preserving \"%s\" |
| 22 | `already_in_virtual_album` | Already in \"%s\" | Allerede i \"%s\" | Toast message preserving \"%s\" |
| 23 | `removed_from_virtual_album` | Removed from the album | Fjernet fra albumet | Toast message after removing items from an album |
| 24 | `delete_virtual_album_confirmation` | Delete the album %s? Only the album is removed, your photos and videos stay where they are. | Slette albumet %s? Bare albumet fjernes, bildene og videoene dine forblir der de er. | No extra quotes around %s (formatted with album name or count) |
| 25 | `virtual_album_empty` | This album is empty. Select items in any folder and use \"Add to virtual album\". | Dette albumet er tomt. Velg elementer i en hvilken som helst mappe og bruk \"Legg til i virtuelt album\". | Empty state placeholder referencing "Legg til i virtuelt album" (Add to virtual album) |
| 26 | `virtual_album_cannot_be_modified` | This action is not available for virtual albums | Denne handlingen er ikke tilgjengelig for virtuelle album | Toast message when action is unsupported on virtual albums |
| 27 | `alphanumeric_password` | Alphanumeric | Alfanumerisk | Alphanumeric input label |
| 28 | `repeat_password` | Repeat password | Gjenta passord | Password confirmation prompt |
| 29 | `wrong_password` | Wrong password | Feil passord | Password validation error |
| 30 | `encrypting_files` | Encrypting files… | Krypterer filer… | Progress message |
| 31 | `encrypting_folder` | Encrypting folder… | Krypterer mappe… | Progress message |
| 32 | `folder_encrypted_successfully` | Folder encrypted successfully | Mappen ble kryptert | Success message |
| 33 | `decrypting_folder` | Decrypting folder… | Dekrypterer mappe… | Progress message |
| 34 | `folder_decrypted_successfully` | Folder decrypted successfully | Mappen ble dekryptert | Success message |
| 35 | `decrypting_files` | Decrypting files… | Dekrypterer filer… | Progress message |
| 36 | `place_finger_prompt` | Please place your finger on the fingerprint sensor | Plasser fingeren på fingeravtrykkssensoren | Fingerprint authentication prompt |
| 37 | `connect_at_least_4_dots_prompt` | Connect at least 4 dots | Koble sammen minst 4 punkter | Pattern lock validation prompt |
| 38 | `access_existing_secrets_prompt` | Do you want to access your existing Secrets folder? | Vil du få tilgang til din eksisterende Secrets-mappe? | Keeps literal folder name Secrets |
| 39 | `delete_and_recreate_secrets_prompt` | Existing Secrets folder will be deleted and a new one will be created. Are you sure? | Eksisterende Secrets-mappe vil bli slettet og en ny vil bli opprettet. Er du sikker? | Keeps literal folder name Secrets |
| 40 | `confirm_checkbox_label` | I confirm | Jeg bekrefter | Checkbox label, suffixed with countdown (10) in dialog |
| 41 | `secret_vault` | Encrypted Vault | Kryptert hvelv | Vault feature title ("Kryptert hvelv") |
| 42 | `secret_vault_empty` | Encrypted Vault is empty | Det krypterte hvelvet er tomt | Empty state placeholder for Encrypted Vault |
| - | - | `press_back_again_to_exit_vault` | Press back again to exit | Toast shown on first back press in hidden vault |
| - | - | `block_vault_screenshots` | Block screenshots in encrypted vault | Settings switch (default ON) blocking screenshots in encrypted vault |
| - | - | `block_screenshots_throughout_app` | Block screenshots throughout the app | Security card switch (default OFF, ADR 0015) blocking screenshots across the whole app |
| - | - | `block_screenshots_throughout_app_vault_note` | Also covers the encrypted vault | Dynamic note under global screenshot switch when enabled (ADR 0015) |
| 43 | `confirm_decrypt_hidden_file` | Are you sure you want to decrypt the hidden file(s)? | Er du sikker på at du vil dekryptere de(n) skjulte filen(e)? | Confirmation prompt for singular/plural file(s) |
| 44 | `copy_to_clipboard_disabled_in_vault` | Copying to clipboard is disabled while vault is unlocked for security. | Kopiering til utklippstavlen er deaktivert av sikkerhetshensyn mens hvelvet er låst opp. | Security notice while vault is unlocked |
| 45 | `open_system_language_settings` | Open system language settings | Åpne systemets språkinnstillinger | Fork-only addition: opens the device language picker (not in the original Fossify Gallery) |
| 46 | `file_encrypted_successfully` | File encrypted successfully | Filen ble kryptert |  |
| 47 | `files_encrypted_successfully` | Files encrypted successfully | Filene ble kryptert |  |
| 48 | `file_decrypted_successfully` | File decrypted successfully | Filen ble dekryptert |  |
| 49 | `files_decrypted_successfully` | Files decrypted successfully | Filene ble dekryptert |  |
| 50 | `access_hidden_items_with_biometrics` | Access hidden items with biometrics | Få tilgang til skjulte elementer med biometri | Settings switch, setup prompt title, and vault security dialog button |
| 51 | `enable_hidden_protection_first_prompt` | Please enable hidden item password protection first | Aktiver passordbeskyttelse for skjulte elementer først | Toast shown when enabling biometrics before hidden-item password protection |
| 52 | `biometric_unlock_vault` | Unlock encrypted vault | Lås opp kryptert hvelv | BiometricPrompt title when unlocking the encrypted vault |
| 53 | `biometric_unlock_prompt` | Verify your biometric identity to access hidden items | Bekreft din biometriske identitet for å få tilgang til skjulte elementer | BiometricPrompt subtitle when unlocking hidden items |
| 54 | `biometric_setup_prompt` | Confirm your biometric identity to enable biometric vault access | Bekreft din biometriske identitet for å aktivere biometrisk tilgang til hvelvet | BiometricPrompt subtitle when enabling biometric vault access |
| 55 | `use_password_or_pin` | Use PIN / Password | Bruk PIN / Passord | BiometricPrompt negative button to fall back to PIN/password |
| 56 | `biometric_key_invalidated` | Biometric credentials have changed. Please enter your PIN or password. | Biometriske data er endret. Vennligst skriv inn PIN eller passord. | Toast shown when biometric credentials changed and Keystore key invalidated |
| 57 | `no_biometric_hardware_or_enrolled` | No biometric hardware or enrolled credentials found on this device | Ingen biometrisk maskinvare eller registrerte biometriske data funnet på denne enheten | Toast shown when no biometric hardware or enrolled credentials exist |
| 58 | `default_hidden_album` | Default Secret Album |  | Settings / picker label for default hidden album |
| 59 | `select_hidden_album` | Select Encrypted Album | Velg kryptert album |  |
| 60 | `create_new_hidden_album` | Create New Encrypted Album | Opprett nytt kryptert album |  |
| 61 | `new_hidden_album` | New encrypted album | Nytt kryptert album |  |
| 62 | `hidden_album_name_empty` | Album name cannot be empty | Albumnavn kan ikke være tomt | Validation error when hidden album name is blank |
| 63 | `file_hidden_to_album` | File encrypted to \"%s\" | Fil kryptert i «%s» |  |
| 64 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d filer kryptert i «%2$s» |  |

### 1.3 Newly Added Translations for Strings Already Present in the Original Fossify Gallery (45 Keys)

These 45 strings already exist in the original Fossify Gallery (upstream); only the translations below were newly added in this fork:

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `cant_unhide_folder` | If a folder or one of its parent folders has a dot before its name, it is hidden and cannot be unhidden like this. You have to remove the dot by renaming it. | Hvis en mappe eller en av dens overordnede mapper har et punktum foran navnet, er den skjult og kan ikke vises igjen på denne måten. Du må fjerne punktumet ved å gi den nytt navn. | Explanation of dot-prefixed hidden folders |
| 2 | `fade` | Fade | Uttoning | Slideshow transition animation option |
| 3 | `slide` | Slide | Glidning | Slideshow transition animation option |
| 4 | `render_ultra_hdr_photos` | Show Ultra HDR photos in HDR | Vis Ultra HDR-bilder i HDR | Media settings: render Ultra HDR photos in HDR |
| 5 | `media_management_manual` | Something went wrong, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Noe gikk galt. Gå til enhetens Innstillinger – Apper – Spesiell apptilgang – Apper for mediaadministrasjon, og tillat at denne appen administrerer media. | Error fallback directing user to Android Special app access settings |
| 6 | `media_management_note` | If the redirection does not work, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Hvis omdirigeringen ikke fungerer, gå til enhetens Innstillinger – Apper – Spesiell apptilgang – Apper for mediaadministrasjon, og tillat at denne appen administrerer media. | Redirect fallback note for Media management apps permission |
| 7 | `media_management_alternative` | If you do not want to do it, you can also go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Hvis du ikke vil gjøre det, kan du også gå til enhetens Innstillinger – Apper – Spesiell apptilgang – Apper for mediaadministrasjon, og tillat at denne appen administrerer media. | Alternative instructions for Media management apps permission |
| 8 | `failed_to_load_media` | Failed to load media. | Kunne ikke laste inn media. | Media viewer error message |
| 9 | `file_is_malformed_or_corrupted` | File is malformed or corrupted. | Filen er ugyldig eller ødelagt. | Media player/viewer error message |
| 10 | `media_exceeds_device_capabilities` | Media exceeds device capabilities. | Mediet overstiger enhetens kapasitet. | Media player/viewer error message |
| 11 | `faq_1_title` | How can I make Calypso Gallery the default device gallery? | Hvordan kan jeg gjøre Calypso Gallery til enhetens standardgalleri? | FAQ 1 question |
| 12 | `faq_1_text` | First you have to find the currently default gallery in the Apps section of your device settings, look for a button that says something like \"Open by default\", click on it, then select \"Clear defaults\". The next time you will try opening an image or video you should see an app picker, where you can select Calypso Gallery and make it the default app. | Først må du finne det nåværende standardgalleriet i Apper-delen av enhetsinnstillingene, se etter en knapp som heter noe slikt som \"Åpne som standard\", trykke på den og deretter velge \"Fjern standardvalg\".\nNeste gang du prøver å åpne et bilde eller en video, skal du se en appvelger der du kan velge Calypso Gallery og gjøre den til standardapp. | FAQ 1 answer; matches standard Norwegian Android settings labels |
| 13 | `faq_2_title` | I locked the app with a password, but I forgot it. What can I do? | Jeg låste appen med et passord, men jeg har glemt det. Hva kan jeg gjøre? | FAQ 2 question |
| 14 | `faq_2_text` | You can solve it in 2 ways. You can either reinstall the app, or find the app in your device settings and select \"Clear data\". It will reset all your settings, it will not remove any media files. | Du kan løse det på to måter. Du kan enten installere appen på nytt, eller finne appen i enhetsinnstillingene og velge \"Slett data\". Det vil tilbakestille alle innstillingene dine, men det vil ikke fjerne noen mediafiler. | FAQ 2 answer |
| 15 | `faq_3_title` | How can I make an album always appear at the top? | Hvordan kan jeg få et album til å alltid vises øverst? | FAQ 3 question |
| 16 | `faq_3_text` | You can long press the desired album and select the Pin icon at the actions menu, that will pin it to the top. You can pin multiple folders too, pinned items will be sorted by the default sorting method. | Du kan trykke og holde på ønsket album og velge Fest-ikonet i handlingsmenyen for å feste det til toppen. Du kan også feste flere mapper; festede elementer blir sortert etter standard sorteringsmetode. | FAQ 3 answer; matches "Fest" terminology |
| 17 | `faq_4_title` | How can I fast forward videos? | Hvordan kan jeg spole fremover i videoer? | FAQ 4 question |
| 18 | `faq_4_text` | You can do it by double tapping the side of the screen, or tapping the current or max duration texts near the seekbar. If you enable opening videos on a separate screen in the app settings, you can use horizontal gestures too. | Du kan gjøre det ved å dobbelttrykke på siden av skjermen, eller trykke på teksten for nåværende eller maksimal varighet nær søkelinjen. Hvis du aktiverer avspilling av videoer på en separat skjerm i appinnstillingene, kan du også bruke horisontale bevegelser. | FAQ 4 answer |
| 19 | `faq_5_title` | What is the difference between hiding and excluding a folder? | Hva er forskjellen mellom å skjule og å ekskludere en mappe? | FAQ 5 question |
| 20 | `faq_5_text` | Exclude prevents displaying the folder only in Calypso Gallery, while Hide works system-wise and it hides the folder from other galleries too. It works by creating an empty \".nomedia\" file in the given folder, which you can then remove with any file manager too. Note that some devices do not allow hiding folders like Camera, Screenshots and Downloads. | Ekskluder hindrer at mappen vises kun i Calypso Gallery, mens Skjul fungerer på systemnivå og skjuler mappen også for andre gallerier. Det fungerer ved å opprette en tom \".nomedia\"-fil i den aktuelle mappen, som du også kan fjerne med en hvilken som helst filbehandler. Merk at enkelte enheter ikke tillater å skjule mapper som Camera, Screenshots og Downloads. | FAQ 5 answer; keeps folder names Camera, Screenshots, Downloads literal |
| 21 | `faq_6_title` | Why do folders with music cover art or stickers show up? | Hvorfor vises mapper med plateomslag eller klistremerker? | FAQ 6 question |
| 22 | `faq_6_text` | It can happen that you will see some unusual albums show up. You can easily exclude them by long pressing them and selecting Exclude. In the next dialog you can then select the parent folder, chances are it will prevent the other related albums showing up too. | Det kan skje at uvanlige album dukker opp. Du kan enkelt ekskludere dem ved å trykke og holde på dem og velge Ekskluder. I den neste dialogen kan du så velge den overordnede mappen, noe som sannsynligvis også vil hindre at andre relaterte album vises. | FAQ 6 answer |
| 23 | `faq_7_title` | A folder with images isn\'t showing up, or it doesn\'t show all items.  What can I do? | En mappe med bilder vises ikke, eller den viser ikke alle elementer. Hva kan jeg gjøre? | FAQ 7 question |
| 24 | `faq_7_text` | That can have multiple reasons, but solving it is easy. Just go in Settings -&gt; Manage Included Folders, select Plus and navigate to the required folder. | Det kan ha flere årsaker, men det er enkelt å løse. Bare gå til Innstillinger -&gt; Håndter inkluderte mapper, velg Pluss og naviger til ønsket mappe. | FAQ 7 answer; matches "Håndter inkluderte mapper" |
| 25 | `faq_8_title` | What if I want just a few particular folders visible? | Hva om jeg bare vil at noen bestemte mapper skal være synlige? | FAQ 8 question |
| 26 | `faq_8_text` | Adding a folder at the Included Folders doesn\'t automatically exclude anything. What you can do is go in Settings -&gt; Manage Excluded Folders, exclude the root folder \"/\", then add the desired folders at Settings -&gt; Manage Included Folders.         That will make only the selected folders visible, as both excluding and including are recursive and if a folder is both excluded and included, it will show up. | Å legge til en mappe under Inkluderte mapper ekskluderer ikke automatisk noe annet. Det du kan gjøre er å gå til Innstillinger -&gt; Håndter ekskluderte mapper, ekskludere rotmappen \"/\", og deretter legge til ønskede mapper under Innstillinger -&gt; Håndter inkluderte mapper.\nDet vil gjøre bare de valgte mappene synlige, siden både ekskludering og inkludering er rekursive, og hvis en mappe både er ekskludert og inkludert, vil den vises. | FAQ 8 answer; matches "Håndter ekskluderte/inkluderte mapper" |
| 27 | `faq_10_title` | Can I crop images with this app? | Kan jeg beskjære bilder med denne appen? | FAQ 10 question |
| 28 | `faq_10_text` | Yes, you can crop images in the editor, by dragging the image corners. You can get to the editor either by long pressing an image thumbnail and selecting Edit, or selecting Edit from the fullscreen view. | Ja, du kan beskjære bilder i redigeringsverktøyet ved å dra i bildehjørnene. Du kommer til redigeringsverktøyet enten ved å trykke og holde på et minibilde og velge Rediger, eller ved å velge Rediger fra fullskjermvisningen. | FAQ 10 answer |
| 29 | `faq_11_title` | Can I somehow group media file thumbnails? | Kan jeg på noen måte gruppere minibilder av mediafiler? | FAQ 11 question |
| 30 | `faq_11_text` | Sure, just use the \"Group by\" menu item while at the thumbnails view. You can group files by multiple criteria, including Date Taken. If you use the \"Show all folders content\" function you can group them by folders too. | Selvfølgelig, bare bruk menyelementet \"Grupper etter\" når du er i minibildevisningen. Du kan gruppere filer etter flere kriterier, inkludert Dato tatt. Hvis du bruker funksjonen \"Vis alle mappers innhold\", kan du også gruppere dem etter mapper. | FAQ 11 answer; matches "Grupper etter", "Dato tatt", "Vis alle mappers innhold" |
| 31 | `faq_12_title` | Sorting by Date Taken doesn\'t seem to work properly, how can I fix it? | Sortering etter Dato tatt ser ikke ut til å fungere skikkelig, hvordan kan jeg fikse det? | FAQ 12 question |
| 32 | `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | Opptaksdatoen leses fra bildets EXIF-data. Filer som er kopiert fra andre steder kan miste den (noen apper, f.eks. chat-apper, fjerner EXIF); da faller sorteringen tilbake til filens endringsdato (kopidato). Calypso Gallery gjenoppretter opptaksdatoen automatisk etter kopiering, flytting og redigering i appen. Hvis en fil fortsatt sorteres etter kopidatoen, mangler EXIF-opptaksdatoen og kan ikke gjenopprettes av galleriet. | FAQ 12 answer; matches "Korriger Dato tatt-verdi" and "minibilder" |
| 33 | `faq_13_title` | I see some color banding on the images. How can I improve the quality? | Jeg ser fargebånd på bildene. Hvordan kan jeg forbedre kvaliteten? | FAQ 13 question |
| 34 | `faq_13_text` | The current solution for displaying images works fine in the vast majority of cases, but if you want even better image quality, you can enable the \"Show images in the highest possible quality\" at the app settings, in the \"Deep zoomable images\" section. | Den nåværende løsningen for bildevisning fungerer fint i de aller fleste tilfeller, men hvis du ønsker enda bedre bildekvalitet, kan du aktivere \"Vis bilder i høyest mulig kvalitet\" i appinnstillingene under delen \"Dyp zoombare bilder\". | FAQ 13 answer; matches "Vis bilder i høyest mulig kvalitet" and "Dyp zoombare bilder" |
| 35 | `faq_14_title` | I have hidden a file/folder. How can I unhide it? | Jeg har skjult en fil/mappe. Hvordan kan jeg gjøre den synlig igjen? | FAQ 14 question |
| 36 | `faq_14_text` | You can either press the \"Temporarily show hidden items\" menu item at the main screen, or toggle \"Show hidden items\" in the app settings to see the hidden item. If you want to unhide it, just long press it and select \"Unhide\". Folders are hidden by adding a hidden \".nomedia\" file into them, you can delete the file with any file manager too. Note that hiding works recursively though, so if you hide a folder, all subfolders will become hidden too. So for unhiding the subfolders you have to unhide the parent folder. | Du kan enten trykke på menyelementet \"Vis skjulte elementer midlertidig\" på hovedskjermen, eller slå på \"Vis skjulte elementer\" i appinnstillingene for å se det skjulte elementet. Hvis du vil gjøre det synlig igjen, trykker og holder du bare på det og velger \"Vis igjen\". Mapper skjules ved å legge til en skjult \".nomedia\"-fil i dem; du kan også slette denne filen med en hvilken som helst filbehandler. Merk imidlertid at skjuling fungerer rekursivt, så hvis du skjuler en mappe, blir alle undermapper også skjult. For å gjøre undermappene synlige igjen må du derfor gjøre den overordnede mappen synlig igjen. | FAQ 14 answer |
| 37 | `faq_15_title` | Why does the app take up so much space? | Hvorfor tar appen opp så mye plass? | FAQ 15 question |
| 38 | `faq_15_text` | App cache can take up to 250MB, it ensures quicker image loading. If the app is taking up even more space, it is most likely caused by you having items in the recycle bin. Those files count to the app size. You can clear the recycle bin by opening it and deleting all files, or from the app settings. Every file in the bin is deleted automatically after 30 days. | Appens hurtigbuffer kan ta opptil 250 MB; den sørger for raskere innlasting av bilder. Hvis appen tar opp enda mer plass, skyldes det sannsynligvis at du har elementer i papirkurven. Disse filene teller med i appstørrelsen. Du kan tømme papirkurven ved å åpne den og slette alle filer, eller fra appinnstillingene. Hver fil i papirkurven slettes automatisk etter 30 dager. | FAQ 15 answer; matches "papirkurven" |
| 39 | `faq_16_title` | What happened to file and folder hiding and why cannot I see hidden items anymore? | Hva skjedde med skjuling av filer og mapper, og hvorfor kan jeg ikke se skjulte elementer lenger? | FAQ 16 question (faq_16_text was already present) |
| 40 | `faq_16_text_extra` | Or you can also grant this gallery access to All Files through your device settings, that will allow us showing hidden items and make file operations more reliable in general. | Eller du kan også gi dette galleriet tilgang til Alle filer via enhetsinnstillingene; det lar oss vise skjulte elementer og gjør filoperasjoner mer pålitelige generelt. | FAQ 16 follow-up regarding All Files access |
| 41 | `faq_17_title` | Why cannot I include missing folders anymore? | Hvorfor kan jeg ikke inkludere manglende mapper lenger? | FAQ 17 question |
| 42 | `faq_17_text` | That stopped working due to the system changes that came with Android 11 too, the app cannot browse real folders anymore, it relies on the so called MediaStore at fetching data. | Det sluttet også å fungere på grunn av systemendringene som kom med Android 11; appen kan ikke lenger bla gjennom ekte mapper, men er avhengig av såkalte MediaStore for å hente data. | FAQ 17 answer; keeps MediaStore literal |
| 43 | `faq_18_title` | Why do I see ads during video playback? | Hvorfor ser jeg reklame under videoavspilling? | FAQ 18 question |
| 44 | `faq_18_text` | Our apps have no ads whatsoever. If you see them during video playback, you must be using some other apps video player. Try finding your default video player in the device settings, then do a \"Clear defaults\" on it. The next time you invoke some video intent you will see an app picker prompt, where you can select what app you want to use. | Appene våre har ingen reklame overhodet. Hvis du ser reklame under videoavspilling, bruker du sannsynligvis videospilleren til en annen app. Prøv å finne standard videospiller i enhetsinnstillingene, og velg \"Fjern standardvalg\" på den. Neste gang du åpner en video, vil du se en appvelger der du kan velge hvilken app du vil bruke. | FAQ 18 answer |
| 45 | `enter_password` | Enter password | Skriv inn passord | Password prompt |

### 1.4 `fossify-commons` Inherited UI Strings & Local Overrides (21 Keys)

10 of these 21 shared UI keys are inherited from `org.fossify:commons:7.1.3` (`res/values-nb-rNO/values-nb-rNO.xml`), while `contributors`, `known_issues`, `donate_to_fossify`, `privacy_policy`, `skip_the_recycle_bin`, `exclude_folder`, `column_count`, `open_the_recycle_bin`, and `version_placeholder` were missing and added as local overrides in `app/src/main/res/values-nb-rNO/strings.xml`:

| # | Key (`name`) | English (`fossify-commons`) | Norwegian Bokmål | Source / Notes |
|---:|---|---|---|---|
| 1 | `change_date_and_time_format` | Change date and time format | Endre format for dato og klokkeslett | Inherited from `fossify-commons` (Settings) |
| 2 | `password_protect_file_deletion` | Password protect file deletion and moving | Passordbeskytt sletting og flytting av filer | Inherited from `fossify-commons` (Settings) |
| 3 | `keep_last_modified` | Keep old last-modified value at file operations | Behold sist-endret-verdi ved filoperasjoner | Inherited from `fossify-commons` (Settings) |
| 4 | `clear_cache` | Clear cache | Tøm hurtiglager | Inherited from `fossify-commons` (Settings) |
| 5 | `export_settings` | Export settings | Eksporter innstillinger | Inherited from `fossify-commons` (Settings) |
| 6 | `import_settings` | Import settings | Importer innstillinger | Inherited from `fossify-commons` (Settings) |
| 7 | `temporarily_show_excluded` | Temporarily show excluded | Vis ekskluderte midlertidig | Inherited from `fossify-commons` (Options menu) |
| 8 | `change_view_type` | Change view type | Endre visningstype | Inherited from `fossify-commons` (Options menu) |
| 9 | `contributors` | Contributors | Bidragsytere | Local override in `values-nb-rNO/strings.xml` (About) |
| 10 | `known_issues` | Known issues | Kjente problemer | Local override in `values-nb-rNO/strings.xml` (About) |
| 11 | `donate_to_fossify` | Donate to Fossify | Doner til Fossify | Inherited from `fossify-commons` (About) |
| 12 | `privacy_policy` | Privacy policy | Personvernerklæring | Local override in `values-nb-rNO/strings.xml` (About) |
| 13 | `create_shortcut` | Create shortcut | Opprett snarvei | Inherited from `fossify-commons` (CAB / ViewPager menu) |
| 14 | `print` | Print | Skriv ut | Inherited from `fossify-commons` (ViewPager menu) |
| 15 | `search_files` | Search files | Søk i filer | Local override in `values-nb-rNO/strings.xml` (Search bar hint) |
| 16 | `search_folders` | Search folders | Søk i mapper | Local override in `values-nb-rNO/strings.xml` (Search bar hint) |
| 17 | `skip_the_recycle_bin` | Skip the recycle bin, delete files directly | Hopp over papirkurven og slett filene direkte | Local override in `values-nb-rNO/strings.xml` (Delete confirmation dialog); key missing in `fossify-commons` `values-nb-rNO` |
| 18 | `exclude_folder` | Exclude folder | Ekskluder mappe | Local override in `values-nb-rNO/strings.xml` (Options menu); key missing in `fossify-commons` `values-nb-rNO` |
| 19 | `column_count` | Column count | Antall kolonner | Local override in `values-nb-rNO/strings.xml` (Main screen and in-album Options menu); key missing in `fossify-commons` `values-nb-rNO` |
| 20 | `open_the_recycle_bin` | Open the recycle bin | Åpne papirkurven | Local override in `values-nb-rNO/strings.xml` (In-album Options menu); key missing in `fossify-commons` `values-nb-rNO` |
| 21 | `version_placeholder` | Version %s | Versjon %s | Local override in `values-nb-rNO/strings.xml` (About screen version text); key missing in `fossify-commons` `values-nb-rNO` |

### Newly Added Missing Translations (9 Keys) & Revised Entries (11 Keys)

Nine keys that were missing from `values-nb-rNO/strings.xml` were translated and added, and eleven existing entries were revised so that files and albums use the new \"encrypt / decrypt\" wording and so that the favorites import/export labels mention virtual albums as well.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `number_of_items` | Number of items | Antall elementer | Sorting option shown in the album view only; overridden locally because it is missing in `fossify-commons` for this locale |
| 2 | `random` | Random | Tilfeldig | Sorting option offered in every sorting state; overridden locally because it is missing in `fossify-commons` for this locale |
| 3 | `shuffle` | Shuffle | Bland | Fullscreen viewer action that randomizes the media order; app owned string that was only available in English |
| 4 | `stop_showing_excluded` | Stop showing excluded | Slutt å vise ekskluderte | Main screen options-menu action that ends the temporary preview of excluded folders |
| 5 | `copy_to_clipboard` | Copy to clipboard | Kopier til utklippstavlen | Fullscreen viewer action that copies a file to the clipboard |
| 6 | `encrypt` | Encrypt | Krypter | Replaces the inherited `hide` label for files; files and albums are encrypted, not hidden |
| 7 | `decrypt` | Decrypt | Dekrypter | Replaces the inherited `unhide` label for files |
| 8 | `encrypt_album` | Encrypt album | Krypter album | Album (folder) context action that encrypts the album into the vault |
| 9 | `decrypt_album` | Decrypt album | Dekrypter album | Album (folder) context action that decrypts the album back to its original location |
| 10 | `export_favorite_paths` | Export favorites and virtual albums | Eksporter favoritter og virtuelle album | Settings label; renamed because virtual albums are exported together with the favorites |
| 11 | `import_favorite_paths` | Import favorites and virtual albums | Importer favoritter og virtuelle album | Settings label; renamed because virtual albums are imported together with the favorites |
| 12 | `file_encrypted_successfully` | File encrypted successfully | Filen ble kryptert | Success toast after encrypting a single file |
| 13 | `files_encrypted_successfully` | Files encrypted successfully | Filene ble kryptert | Success toast after encrypting multiple files |
| 14 | `file_decrypted_successfully` | File decrypted successfully | Filen ble dekryptert | Success toast after decrypting a single file |
| 15 | `files_decrypted_successfully` | Files decrypted successfully | Filene ble dekryptert | Success toast after decrypting multiple files |
| 16 | `file_hidden_to_album` | File encrypted to \"%s\" | Fil kryptert i «%s» | Success toast after encrypting a single file into album `%s` |
| 17 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d filer kryptert i «%2$s» | Success toast after encrypting `%1$d` files into album `%2$s` |
| 18 | `select_hidden_album` | Select Encrypted Album | Velg kryptert album | Dialog title for choosing the target encrypted album |
| 19 | `create_new_hidden_album` | Create New Encrypted Album | Opprett nytt kryptert album | Action label to create a new encrypted album |
| 20 | `new_hidden_album` | New encrypted album | Nytt kryptert album | Input hint / default label for a new encrypted album |

### Newly Added UI, Backup, Encryption Confirmation & Vault Strings (22 Keys)

Following the previous audit, 22 additional keys were localized in `values-nb-rNO/strings.xml` (`create_new_encrypted_virtual_album` and `new_album` for vault destination dialogs, plus 20 strings covering backup export/import, auto-backup prompt, encryption confirmations, delete-behavior options, album lock/unlock labels, and progress notifications; `hide_folder_description` was removed from the app, and `default_hidden_album` was marked `translatable="false"` as `Default Secret Album`):

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `create_new_encrypted_virtual_album` | Create new encrypted virtual album | Opprett nytt kryptert virtuelt album | Dialog option for creating an encrypted virtual album inside the vault |
| 2 | `new_album` | New album | Nytt album | Compact neutral button label in the move destination dialog |
| 3 | `filename_without_zip` | Filename (without .zip) | Filnavn (uten .zip) | Input hint in the export favorites and virtual albums dialog |
| 4 | `favorites_already_exist` | You already have a favorites list | Du har allerede en favorittliste | Dialog title when importing favorites while a favorites list already exists |
| 5 | `delete_existing_list` | Delete existing list | Slett eksisterende liste | Radio option to replace the existing favorites list on import |
| 6 | `merge_lists` | Merge lists | Slå sammen lister | Radio option to merge imported favorites with the existing list |
| 7 | `confirm` | Confirm | Bekreft | Positive button label in the favorites import conflict dialog |
| 8 | `confirm_encrypt_album` | Are you sure you want to encrypt this album? All of its media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptere dette albumet? Alle mediefilene i det blir kryptert og flyttet til det krypterte hvelvet. Originalfilene blir slettet. | Confirmation prompt before encrypting a single album into the vault |
| 9 | `confirm_encrypt_albums` | Are you sure you want to encrypt the selected albums? All of their media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptere de valgte albumene? Alle mediefilene i dem blir kryptert og flyttet til det krypterte hvelvet. Originalfilene blir slettet. | Confirmation prompt before encrypting multiple selected albums into the vault |
| 10 | `confirm_encrypt_file` | Are you sure you want to encrypt this file? It will be encrypted and moved to the encrypted vault. The original file will be deleted. | Er du sikker på at du vil kryptere denne filen? Den blir kryptert og flyttet til det krypterte hvelvet. Originalfilen blir slettet. | Confirmation prompt before encrypting a single file into the vault |
| 11 | `confirm_encrypt_files` | Are you sure you want to encrypt the selected files? They will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptere de valgte filene? De blir kryptert og flyttet til det krypterte hvelvet. Originalfilene blir slettet. | Confirmation prompt before encrypting multiple selected files into the vault |
| 12 | `confirm_encrypt_files_to_vault` | The selected files will be encrypted when they are copied into the encrypted vault. Do you want to continue? | De valgte filene blir kryptert når de kopieres til det krypterte hvelvet. Vil du fortsette? | Confirmation prompt when copying unencrypted files into an encrypted vault destination |
| 13 | `encrypt_decrypt_notifications` | Encrypt / Decrypt | Krypter / Dekrypter | Notification channel name for ongoing encrypt/decrypt progress notifications |
| 14 | `allow_batch_renaming` | Allow batch renaming when multiple files are selected | Tillat masseendring av navn når flere filer er valgt | Retained in values/strings.xml for parity (its Settings switch was removed in a6a78d444) |
| 15 | `keep_original_remove_from_virtual_album` | Keep the original file, remove it only from this virtual album | Behold originalfilen, fjern den bare fra dette virtuelle albumet | Checkbox in delete confirmation dialog when deleting from a virtual album |
| 16 | `keep_original_remove_from_favorites` | Keep the original file, remove it only from favorites | Behold originalfilen, fjern den bare fra favoritter | Checkbox in delete confirmation dialog when deleting from favorites |
| 17 | `delete_original_from_favorites_and_virtual_albums` | Delete the original version of a file when it is deleted from favorites and virtual albums | Slett originalversjonen av en fil når den slettes fra favoritter og virtuelle album | Settings switch controlling default delete behavior from favorites and virtual albums |
| 18 | `cannot_target_encrypted_album` | Encrypted albums cannot be targeted for this operation | Krypterte album kan ikke velges som mål for denne handlingen | Toast shown when an encrypted album cannot be targeted for an operation |
| 19 | `cannot_mix_encrypted_and_unencrypted` | Cannot combine encrypted and unencrypted items in this operation | Kan ikke kombinere krypterte og ukrypterte elementer i denne handlingen | Toast shown when an operation attempts to combine encrypted and unencrypted items |
| 20 | `lock_album` | Lock album | Lås album | Album selection menu action replacing lock_folder |
| 21 | `unlock_album` | Unlock album | Lås opp album | Album selection menu action replacing unlock_folder |
| 23 | `auto_backup_favorites_and_virtual_albums` | Back up favorites and virtual albums to device storage | Sikkerhetskopier favoritter og virtuelle album til enhetslagringen | Settings switch under File operations (shown after first auto-backup prompt) |

## 2. Full 1-to-1 Comparison: English vs. Norwegian Bokmål

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) |
|---:|---|---|---|
| 1 | `app_launcher_name` | Calypso Gallery | Calypso Gallery |
| 2 | `edit` | Edit | Rediger |
| 3 | `open_camera` | Open camera | Åpne kamera |
| 4 | `hidden` | (hidden) | (skjult) |
| 5 | `excluded` | (excluded) | (ekskludert) |
| 6 | `pin_folder` | Pin folder | Fest mappe |
| 7 | `unpin_folder` | Unpin folder | Løsne mappe |
| 8 | `pin_to_the_top` | Pin to the top | Fest til toppen |
| 9 | `show_all` | Show all folders content | Vis alle mappers innhold |
| 10 | `all_folders` | All folders | Alle mapper |
| 11 | `folder_view` | Switch to folder view | Skift til mappevisning |
| 12 | `other_folder` | Other folder | Annen mappe |
| 13 | `show_on_map` | Show on map | Vis på kart |
| 14 | `unknown_location` | Unknown location | Ukjent plassering |
| 15 | `volume` | Volume | Lydstyrke |
| 16 | `brightness` | Brightness | Lysstyrke |
| 17 | `lock_orientation` | Lock orientation | Lås skjermorientering |
| 18 | `unlock_orientation` | Unlock orientation | Lås opp skjermorientering |
| 19 | `change_orientation` | Change orientation | Endre orientering |
| 20 | `force_portrait` | Force portrait | Framtving portrett |
| 21 | `force_landscape` | Force landscape | Framtving landskap |
| 22 | `force_landscape_reverse` | Force landscape (reverse) | Framtving landskap (omvendt) |
| 23 | `use_default_orientation` | Use default orientation | Bruk standardorientering |
| 24 | `fix_date_taken` | Fix Date Taken value | Korriger Dato tatt-verdi |
| 25 | `fixing` | Fixing… | Korrigerer… |
| 26 | `dates_fixed_successfully` | Dates fixed successfully | Datoer er korrigerte |
| 27 | `no_date_takens_found` | No Date Taken values have been found | Ingen verdier for Dato tatt er funnet |
| 28 | `share_resized` | Share a resized version | Del versjon med endret størrelse |
| 29 | `switch_to_file_search` | Switch to file search across all visible folders | Skift til filsøk i alle synlige mapper |
| 30 | `set_as_default_folder` | Set as default folder | Sett som standardmappe |
| 31 | `unset_as_default_folder` | Unset as default folder | Ikke lenger sett som standardmappe |
| 32 | `reorder_by_dragging` | Reorder folders by dragging | Endre mapperekkefølge ved å dra |
| 33 | `reorder_by_dragging_pro` | Reorder folders by dragging (Pro) | Endre mapperekkefølge ved å dra (Pro) |
| 34 | `restore_to_path` | Restoring to \'%s\' | Gjenoppretter til \'%s\' |
| 35 | `full_storage_permission_required` | Calypso Gallery needs full access to display all your photos and videos. Go to Settings > Permissions > Photos and videos > Allow all. | Calypso Gallery trenger full tilgang for å vise alle dine bilder og videoer. Gå til Innstillinger > Tillatelser > Bilder og videoer > Tillat alle. |
| 36 | `filter_media` | Filter media | Filtrer media |
| 37 | `images` | Images | Bilder |
| 38 | `videos` | Videos | Videoer |
| 39 | `gifs` | GIFs | GIF-bilder |
| 40 | `raw_images` | RAW images | RAW-format-bilder |
| 41 | `svgs` | SVGs | SVG-bilder |
| 42 | `portraits` | Portraits | Portretter |
| 43 | `no_media_with_filters` | No media files have been found with the selected filters. | Ingen mediafiler er funnet med de valgte filtrene. |
| 44 | `change_filters_underlined` | <u>Change filters</u> | <u>Endre filtre</u> |
| 45 | `exclude_folder_description` | This will exclude the selection together with its subfolders from Calypso Gallery only. You can manage excluded folders in Settings. | Dette vil ekskludere valgte sammen med undermapper, bare fra Calypso Gallery. Ekskluderte mapper kan håndteres i Innstillinger. |
| 46 | `exclude_folder_parent` | Exclude a parent instead? | Ekskludere en overordnet isteden\? |
| 47 | `excluded_activity_placeholder` | Excluding folders will make them together with their subfolders hidden just in Calypso Gallery, they will still be visible in other applications.\n\nIf you want to hide them from other apps too, use the Encrypt function. | Ekskludering av mapper vil gjøre dem sammen med deres undermapper, skjulte bare i Calypso Gallery. De vil fortsatt være synlige i andre apper.\n\nHvis du vil skjule dem fra andre apper også, bruk Skjul-funksjonen. |
| 48 | `hidden_folders` | Hidden folders | Skjulte mapper |
| 49 | `manage_hidden_folders` | Manage hidden folders | Håndter skjulte mapper |
| 50 | `hidden_folders_placeholder` | Seems like you don\'t have any folders hidden with a \".nomedia\" file or dot prefix. | Ser ut til at du ikke har skjult noen mapper med en \".nomedia\"-fil. |
| 51 | `hidden_all_files` | You have to grant the app All Files access to see hidden files, else it cannot work. | Du må gi appen tilgang til alle filer for å se skjulte filer, ellers fungerer det ikke. |
| 52 | `cant_unhide_folder` | If a folder or one of its parent folders has a dot before its name, it is hidden and cannot be unhidden like this. You have to remove the dot by renaming it. | Hvis en mappe eller en av dens overordnede mapper har et punktum foran navnet, er den skjult og kan ikke vises igjen på denne måten. Du må fjerne punktumet ved å gi den nytt navn. |
| 53 | `include_folders` | Included folders | Inkluderte mapper |
| 54 | `manage_included_folders` | Manage included folders | Håndter inkluderte mapper |
| 55 | `add_folder` | Add folder | Legg til mappe |
| 56 | `included_activity_placeholder` | If you have some folders which contain media, but were not recognized by the app, you can add them manually here.\n\nAdding some items here will not exclude any other folder. | Hvis du har noen mapper som inneholder media, men ikke ble gjenkjent av appen, kan du legge dem til manuelt her.\n\nÅ legge til noen elementer her, ekskluderer ikke noen annen mappe. |
| 57 | `no_media_add_included` | No media files have been found. You can solve it by adding the folders containing media files manually. | Ingen mediafiler er funnet. Dette kan løses ved å legge til mapper som inneholder mediafiler manuelt. |
| 58 | `resize_and_save` | Resize selection and save | Endre størrelse og lagre |
| 59 | `width` | Width | Bredde |
| 60 | `height` | Height | Høyde |
| 61 | `keep_aspect_ratio` | Keep aspect ratio | Behold sideforhold |
| 62 | `invalid_values` | Please enter a valid resolution | Vennligst oppgi en gyldig oppløsning |
| 63 | `resize_multiple_images` | Resize multiple images | Endre størrelse på flere bilder |
| 64 | `resize_factor` | Resize factor | Faktor for størrelsesendring |
| 65 | `resize_factor_info` | Resize images to the given percentage, value must be within 10 and 90. | Endre størrelse på bilder til den angitte prosenten, verdi må være mellom 10 og 90. |
| 66 | `resize_factor_error` | Enter a number between 10 and 90 | Angi et tall mellom 10 og 90 |
| 67 | `images_resized_successfully` | Images resized successfully | Størrelsen på bildene endret |
| 68 | `editor` | Editor | Redigering |
| 69 | `basic_editor` | Basic Editor | Enkel redigering |
| 70 | `advanced_editor` | Advanced Editor | Avansert redigering |
| 71 | `rotate` | Rotate | Roter |
| 72 | `invalid_image_path` | Invalid image path | Ugyldig bildebane |
| 73 | `invalid_video_path` | Invalid video path | Ugyldig videobane |
| 74 | `image_editing_failed` | Image editing failed | Bilderedigering feilet |
| 75 | `video_editing_failed` | Video editing failed | Videoredigering feilet |
| 76 | `image_editing_cancelled` | Image editing cancelled | Bilderedigering avbrutt |
| 77 | `video_editing_cancelled` | Video editing cancelled | Videoredigering avbrutt |
| 78 | `file_edited_successfully` | File edited successfully | Fil vellykket redigert |
| 79 | `image_edited_successfully` | Image edited successfully | Bilde vellykket redigert |
| 80 | `video_edited_successfully` | Video edited successfully | Video vellykket redigert |
| 81 | `edit_image_with` | Edit image with: | Rediger bilde med: |
| 82 | `edit_video_with` | Edit video with: | Rediger video med: |
| 83 | `no_image_editor_found` | No image editor found | Ingen bilderedigeringsapp funnet |
| 84 | `no_video_editor_found` | No video editor found | Ingen videoredigeringsapp funnet |
| 85 | `unknown_file_location` | Unknown file location | Ukjent filplassering |
| 86 | `overwrite_original` | Overwrite original | Overskriv original |
| 87 | `error_saving_file` | Could not overwrite the source file | Kunne ikke overskrive kildefilen |
| 88 | `rotate_left` | Rotate left | Roter til venstre |
| 89 | `rotate_right` | Rotate right | Roter til høyre |
| 90 | `rotate_one_eighty` | Rotate by 180º | Roter med 180º |
| 91 | `transform` | Transform | Transformer |
| 92 | `crop` | Crop | Beskjær |
| 93 | `draw` | Draw | Tegn |
| 94 | `flip` | Flip | Speilvend |
| 95 | `flip_horizontally` | Flip horizontally | Speilvend horisontalt |
| 96 | `flip_vertically` | Flip vertically | Speilvend vertikalt |
| 97 | `free_aspect_ratio` | Free | Fri |
| 98 | `other_aspect_ratio` | Other | Annen |
| 99 | `wallpaper` | Wallpaper | Bakgrunnsbilde |
| 100 | `set_as_wallpaper` | Set as Wallpaper | Sett som bakgrunnsbilde |
| 101 | `set_as_wallpaper_failed` | Setting as Wallpaper failed | Å sette som bakgrunnsbilde feilet |
| 102 | `set_as_wallpaper_with` | Set as wallpaper with: | Sett som bakgrunnsbilde med: |
| 103 | `setting_wallpaper` | Setting wallpaper… | Stiller inn bakgrunnsbilde… |
| 104 | `wallpaper_set_successfully` | Wallpaper set successfully | Bakgrunnsbilde vellykket stilt inn |
| 105 | `portrait_aspect_ratio` | Portrait aspect ratio | Portrett-sideforhold |
| 106 | `landscape_aspect_ratio` | Landscape aspect ratio | Landskap-sideforhold |
| 107 | `home_screen` | Home screen | Startskjerm |
| 108 | `lock_screen` | Lock screen | Låseskjerm |
| 109 | `home_and_lock_screen` | Home and lock screen | Start- og låseskjerm |
| 110 | `allow_changing_aspect_ratio` | Allow changing the aspect ratio | Tillat endring av sideforholdet |
| 111 | `slideshow` | Slideshow | Lysbildeshow |
| 112 | `interval` | Interval | Intervall |
| 113 | `include_photos` | Include photos | Inkluder bilder |
| 114 | `include_videos` | Include videos | Inkluder videoer |
| 115 | `include_gifs` | Include GIFs | Inkluder GIF-bilder |
| 116 | `random_order` | Random order | Tilfeldig rekkefølge |
| 117 | `move_backwards` | Move backwards | Avspill bakover |
| 118 | `loop_slideshow` | Loop slideshow | Gjenta lysbildeshow |
| 119 | `animation` | Animation | Animasjon |
| 120 | `no_animation` | None | Ingen |
| 121 | `fade` | Fade | Uttoning |
| 122 | `slide` | Slide | Glidning |
| 123 | `slideshow_ended` | The slideshow ended | Lysbildeshowet er slutt |
| 124 | `no_media_for_slideshow` | No media for the slideshow have been found | Ingen media for lysbildeshowet er funnet |
| 125 | `group_direct_subfolders` | Group direct subfolders | Grupper direkte undermapper |
| 126 | `group_by` | Group by | Grupper etter |
| 127 | `do_not_group_files` | Do not group files | Ikke grupper filer |
| 128 | `by_folder` | Folder | Mappe |
| 129 | `by_last_modified` | Last modified | Sist endret |
| 130 | `by_last_modified_daily` | Last modified (daily) | Sist endret (daglig) |
| 131 | `by_last_modified_monthly` | Last modified (monthly) | Sist endret (månedlig) |
| 132 | `by_date_taken` | Date taken | Dato tatt |
| 133 | `by_date_taken_daily` | Date taken (daily) | Dato tatt (daglig) |
| 134 | `by_date_taken_monthly` | Date taken (monthly) | Dato tatt (månedlig) |
| 135 | `by_file_type` | File type | Filtype |
| 136 | `by_extension` | Extension | Endelse |
| 137 | `show_file_count_section_header` | Show file count at section headers | Vis filantall i seksjonsoverskrifter |
| 138 | `grouping_and_sorting` | Please note that grouping and sorting are 2 independent fields | Vær oppmerksom på at gruppering og sortering er to uavhengige områder |
| 139 | `folder_on_widget` | Folder shown on the widget: | Mappe vist på modulen: |
| 140 | `show_folder_name` | Show folder name | Vis mappenavn |
| 141 | `autoplay_videos` | Play videos automatically | Avspill videoer automatisk |
| 142 | `remember_last_video_position` | Remember last video playback position | Husk siste videoavspillingsposisjon |
| 143 | `loop_videos` | Loop videos | Gjenta videoer |
| 144 | `video_double_tap_duration` | Double-tap seek duration | Søketid ved dobbelttrykk |
| 145 | `video_seek_duration_seconds` | %d seconds | %d sekunder |
| 146 | `animate_gifs` | Animate GIFs at thumbnails | Animert GIF i minibildevisning |
| 147 | `max_brightness` | Max brightness when viewing fullscreen media | Maks lysstyrke ved mediavisning |
| 148 | `render_ultra_hdr_photos` | Show Ultra HDR photos in HDR | Vis Ultra HDR-bilder i HDR |
| 149 | `crop_thumbnails` | Crop thumbnails into squares | Beskjær minibilder i kvadrater |
| 150 | `show_thumbnail_video_duration` | Show video durations | Vis videolengde |
| 151 | `screen_rotation_by` | Rotate fullscreen media by | Roter media etter |
| 152 | `screen_rotation_system_setting` | System setting | Systeminnstilling |
| 153 | `screen_rotation_device_rotation` | Device rotation | Enhetsrotasjon |
| 154 | `screen_rotation_aspect_ratio` | Aspect ratio | Sideforhold |
| 155 | `black_background_at_fullscreen` | Black background at fullscreen media | Svart bakgrunn og statuslinje i mediavisningen |
| 156 | `scroll_thumbnails_horizontally` | Scroll thumbnails horizontally | Horisontal rulling av minibilder |
| 157 | `hide_system_ui_at_fullscreen` | Automatically hide system UI at fullscreen media | Skjul automatisk systemlinjer ved mediavisning |
| 158 | `delete_empty_folders` | Delete empty folders after deleting their content | Slett tomme mapper etter sletting av deres innhold |
| 159 | `keep_screen_on_fullscreen_photos` | Keep the screen on while viewing fullscreen photos | Hold skjermen på ved visning av bilder i fullskjermmodus |
| 160 | `allow_photo_gestures` | Allow controlling photo brightness with vertical gestures | Tillat å styre fotolysstyrke med vertikale bevegelser |
| 161 | `allow_video_gestures` | Allow controlling video volume and brightness with vertical gestures | Tillat å styre videovolum og lysstyrke med vertikale bevegelser |
| 162 | `playback_speed` | Playback speed | Avspillingshastighet |
| 163 | `show_media_count` | Show folder media count on the main view | Vis mediaantallet i mapper på hovedvisningen |
| 164 | `show_extended_details` | Show extended details over fullscreen media | Vis flere detaljer i mediavisningen |
| 165 | `manage_extended_details` | Manage extended details | Velg detaljer |
| 166 | `one_finger_zoom` | Allow one finger zoom at fullscreen media | Tillat en-finger-zoom i mediavisningen |
| 167 | `allow_instant_change` | Allow instantly changing media by clicking on screen sides | Tillat å skifte media øyeblikkelig ved å trykke på kanten av skjermen |
| 168 | `allow_deep_zooming_images` | Allow deep zooming images | Tillat dyp bildezooming |
| 169 | `hide_extended_details` | Hide extended details when status bar is hidden | Skjul utvidede detaljer når statuslinjen er skjult |
| 170 | `show_at_bottom` | Show some action buttons at the bottom of the screen | Vis noen handlingsknapper nederst på skjermen |
| 171 | `show_recycle_bin` | Show the recycle bin on the folders screen | Vis papirkurven på mappeskjermen |
| 172 | `deep_zoomable_images` | Deep zoomable images | Dyp zoombare bilder |
| 173 | `show_highest_quality` | Show images in the highest possible quality | Vis bilder i høyest mulig kvalitet |
| 174 | `show_recycle_bin_last` | Show the recycle bin as the last item on the main screen | Vis papirkurven som siste element på hovedskjermen |
| 175 | `allow_down_gesture` | Allow closing the fullscreen view with a down gesture | Tillat lukking av mediavisningen med en nedoverbevegelse |
| 176 | `allow_one_to_one_zoom` | Allow 1:1 zooming in with two double taps | Tillat å zoome 1:1 med to dobbeltrykk |
| 177 | `open_videos_on_separate_screen` | Play videos on a separate screen with horizontal gestures | Spill videoer på en separat skjerm med horisontale bevegelser |
| 178 | `on_video_tap` | On video tap | Ved videotrykk |
| 179 | `open_in_app_player` | Open in-app player | Åpne spilleren i appen |
| 180 | `open_system_default_player` | Open in another app | Åpne i en annen app |
| 181 | `show_notch` | Show a notch if available | Vis flik hvis tilgjengelig |
| 182 | `allow_rotating_gestures` | Allow rotating images with gestures | Tillat rotering av bilder med fingerbevegelser |
| 183 | `file_loading_priority` | File loading priority | Fillastingsprioritet |
| 184 | `speed` | Speed | Hastighet |
| 185 | `compromise` | Compromise | Kompromiss |
| 186 | `avoid_showing_invalid_files` | Avoid showing invalid files | Unngå visning av ugyldige filer |
| 187 | `show_image_file_types` | Show image file types | Vis bildefiltyper |
| 188 | `allow_zooming_videos` | Allow zooming videos with double tapping them | Tillat zooming av videoer ved å dobbelttrykke dem |
| 189 | `folder_thumbnail_style` | Folder thumbnail style | Minibildestil for mapper |
| 190 | `file_thumbnail_style` | File thumbnail style | Minibildestil for filer |
| 191 | `mark_favorite_items` | Mark favorite items | Marker favorittelementer |
| 192 | `thumbnail_spacing` | Thumbnail spacing | Minibildemellomrom |
| 193 | `show_file_count_line` | Show file count on a separate line | Vis antall filer på en separat linje |
| 194 | `show_file_count_brackets` | Show file count in brackets | Vis antall filer i parentes |
| 195 | `show_file_count_none` | Do not show file count | Ikke vis antall filer |
| 196 | `limit_folder_title` | Limit long folder titles to 1 line | Begrens lange mappetitler til 1 linje |
| 197 | `square` | Square | Firkantet |
| 198 | `rounded_corners` | Rounded corners | Avrundede hjørner |
| 199 | `export_favorite_paths` | Export favorites and virtual albums | Eksporter favoritter og virtuelle album |
| 200 | `import_favorite_paths` | Import favorites and virtual albums | Importer favoritter og virtuelle album |
| 201 | `paths_imported_successfully` | Paths imported successfully | Filbaner importert |
| 202 | `media_management_prompt` | To make sure that all file operations work reliably, please make this app a Media management app in your device settings. | For å være sikker på at alle filoperasjoner fungerer pålitelig, gjør denne appen til en mediaadministrasjonsapp i enhetsinnstillingene. |
| 203 | `password_protect_excluded` | Password protect excluded folder visibility | Passordbeskytt synligheten til ekskluderte mapper |
| 204 | `media_management_manual` | Something went wrong, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Noe gikk galt. Gå til enhetens Innstillinger – Apper – Spesiell apptilgang – Apper for mediaadministrasjon, og tillat at denne appen administrerer media. |
| 205 | `media_management_note` | If the redirection does not work, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Hvis omdirigeringen ikke fungerer, gå til enhetens Innstillinger – Apper – Spesiell apptilgang – Apper for mediaadministrasjon, og tillat at denne appen administrerer media. |
| 206 | `media_management_alternative` | If you do not want to do it, you can also go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | Hvis du ikke vil gjøre det, kan du også gå til enhetens Innstillinger – Apper – Spesiell apptilgang – Apper for mediaadministrasjon, og tillat at denne appen administrerer media. |
| 207 | `alternative_media_access` | Alternatively, you can allow accessing media files only. In that case you will not be able to work with hidden files though. | Alternativt kan du kun tillate tilgang til mediafiler. I dette tilfellet vil du riktignok ikke kunne arbeide med skjulte filer. |
| 208 | `media_only` | Media only | Kun media |
| 209 | `all_files` | All files | Alle filer |
| 210 | `main_screen_view_on_launch` | Main screen view on launch | Hovedskjermvisning ved oppstart |
| 211 | `show_folders` | Show folders | Vis mapper |
| 212 | `show_files` | Show files | Vis filer |
| 213 | `show_all_folders` | Show a menu button for toggling Show All Folders Content quickly | Vis en menyknapp for å raskt slå av/på \"Vis alle mappers innhold\" |
| 214 | `thumbnails` | Thumbnails | Minibilder |
| 215 | `fullscreen_media` | Fullscreen media | Mediavisning |
| 216 | `extended_details` | Extended details | Utvidede detaljer |
| 217 | `bottom_actions` | Bottom actions | Handlinger nederst |
| 218 | `manage_bottom_actions` | Manage visible bottom actions | Behandle nedre handlingsknapper |
| 219 | `toggle_favorite` | Toggle favorite | Slå av/på favoritt |
| 220 | `toggle_file_visibility` | Toggle file visibility | Filsynlighet av/på |
| 221 | `failed_to_load_media` | Failed to load media. | Kunne ikke laste inn media. |
| 222 | `file_is_malformed_or_corrupted` | File is malformed or corrupted. | Filen er ugyldig eller ødelagt. |
| 223 | `media_exceeds_device_capabilities` | Media exceeds device capabilities. | Mediet overstiger enhetens kapasitet. |
| 224 | `unsupported_format` | Unsupported format. | Ikke-støttet format. |
| 225 | `video_no_sound` | This video has no audio | Denne videoen har ingen lyd |
| 226 | `faq_1_title` | How can I make Calypso Gallery the default device gallery? | Hvordan kan jeg gjøre Calypso Gallery til enhetens standardgalleri? |
| 227 | `faq_1_text` | First you have to find the currently default gallery in the Apps section of your device settings, look for a button that says something like \"Open by default\", click on it, then select \"Clear defaults\". The next time you will try opening an image or video you should see an app picker, where you can select Calypso Gallery and make it the default app. | Først må du finne det nåværende standardgalleriet i Apper-delen av enhetsinnstillingene, se etter en knapp som heter noe slikt som \"Åpne som standard\", trykke på den og deretter velge \"Fjern standardvalg\".\nNeste gang du prøver å åpne et bilde eller en video, skal du se en appvelger der du kan velge Calypso Gallery og gjøre den til standardapp. |
| 228 | `faq_2_title` | I locked the app with a password, but I forgot it. What can I do? | Jeg låste appen med et passord, men jeg har glemt det. Hva kan jeg gjøre? |
| 229 | `faq_2_text` | You can solve it in 2 ways. You can either reinstall the app, or find the app in your device settings and select \"Clear data\". It will reset all your settings, it will not remove any media files. | Du kan løse det på to måter. Du kan enten installere appen på nytt, eller finne appen i enhetsinnstillingene og velge \"Slett data\". Det vil tilbakestille alle innstillingene dine, men det vil ikke fjerne noen mediafiler. |
| 230 | `faq_3_title` | How can I make an album always appear at the top? | Hvordan kan jeg få et album til å alltid vises øverst? |
| 231 | `faq_3_text` | You can long press the desired album and select the Pin icon at the actions menu, that will pin it to the top. You can pin multiple folders too, pinned items will be sorted by the default sorting method. | Du kan trykke og holde på ønsket album og velge Fest-ikonet i handlingsmenyen for å feste det til toppen. Du kan også feste flere mapper; festede elementer blir sortert etter standard sorteringsmetode. |
| 232 | `faq_4_title` | How can I fast forward videos? | Hvordan kan jeg spole fremover i videoer? |
| 233 | `faq_4_text` | You can do it by double tapping the side of the screen, or tapping the current or max duration texts near the seekbar. If you enable opening videos on a separate screen in the app settings, you can use horizontal gestures too. | Du kan gjøre det ved å dobbelttrykke på siden av skjermen, eller trykke på teksten for nåværende eller maksimal varighet nær søkelinjen. Hvis du aktiverer avspilling av videoer på en separat skjerm i appinnstillingene, kan du også bruke horisontale bevegelser. |
| 234 | `faq_5_title` | What is the difference between hiding and excluding a folder? | Hva er forskjellen mellom å skjule og å ekskludere en mappe? |
| 235 | `faq_5_text` | Exclude prevents displaying the folder only in Calypso Gallery, while Hide works system-wise and it hides the folder from other galleries too. It works by creating an empty \".nomedia\" file in the given folder, which you can then remove with any file manager too. Note that some devices do not allow hiding folders like Camera, Screenshots and Downloads. | Ekskluder hindrer at mappen vises kun i Calypso Gallery, mens Skjul fungerer på systemnivå og skjuler mappen også for andre gallerier. Det fungerer ved å opprette en tom \".nomedia\"-fil i den aktuelle mappen, som du også kan fjerne med en hvilken som helst filbehandler. Merk at enkelte enheter ikke tillater å skjule mapper som Camera, Screenshots og Downloads. |
| 236 | `faq_6_title` | Why do folders with music cover art or stickers show up? | Hvorfor vises mapper med plateomslag eller klistremerker? |
| 237 | `faq_6_text` | It can happen that you will see some unusual albums show up. You can easily exclude them by long pressing them and selecting Exclude. In the next dialog you can then select the parent folder, chances are it will prevent the other related albums showing up too. | Det kan skje at uvanlige album dukker opp. Du kan enkelt ekskludere dem ved å trykke og holde på dem og velge Ekskluder. I den neste dialogen kan du så velge den overordnede mappen, noe som sannsynligvis også vil hindre at andre relaterte album vises. |
| 238 | `faq_7_title` | A folder with images isn\'t showing up, or it doesn\'t show all items.  What can I do? | En mappe med bilder vises ikke, eller den viser ikke alle elementer. Hva kan jeg gjøre? |
| 239 | `faq_7_text` | That can have multiple reasons, but solving it is easy. Just go in Settings -&gt; Manage Included Folders, select Plus and navigate to the required folder. | Det kan ha flere årsaker, men det er enkelt å løse. Bare gå til Innstillinger -&gt; Håndter inkluderte mapper, velg Pluss og naviger til ønsket mappe. |
| 240 | `faq_8_title` | What if I want just a few particular folders visible? | Hva om jeg bare vil at noen bestemte mapper skal være synlige? |
| 241 | `faq_8_text` | Adding a folder at the Included Folders doesn\'t automatically exclude anything. What you can do is go in Settings -&gt; Manage Excluded Folders, exclude the root folder \"/\", then add the desired folders at Settings -&gt; Manage Included Folders.         That will make only the selected folders visible, as both excluding and including are recursive and if a folder is both excluded and included, it will show up. | Å legge til en mappe under Inkluderte mapper ekskluderer ikke automatisk noe annet. Det du kan gjøre er å gå til Innstillinger -&gt; Håndter ekskluderte mapper, ekskludere rotmappen \"/\", og deretter legge til ønskede mapper under Innstillinger -&gt; Håndter inkluderte mapper.\nDet vil gjøre bare de valgte mappene synlige, siden både ekskludering og inkludering er rekursive, og hvis en mappe både er ekskludert og inkludert, vil den vises. |
| 242 | `faq_10_title` | Can I crop images with this app? | Kan jeg beskjære bilder med denne appen? |
| 243 | `faq_10_text` | Yes, you can crop images in the editor, by dragging the image corners. You can get to the editor either by long pressing an image thumbnail and selecting Edit, or selecting Edit from the fullscreen view. | Ja, du kan beskjære bilder i redigeringsverktøyet ved å dra i bildehjørnene. Du kommer til redigeringsverktøyet enten ved å trykke og holde på et minibilde og velge Rediger, eller ved å velge Rediger fra fullskjermvisningen. |
| 244 | `faq_11_title` | Can I somehow group media file thumbnails? | Kan jeg på noen måte gruppere minibilder av mediafiler? |
| 245 | `faq_11_text` | Sure, just use the \"Group by\" menu item while at the thumbnails view. You can group files by multiple criteria, including Date Taken. If you use the \"Show all folders content\" function you can group them by folders too. | Selvfølgelig, bare bruk menyelementet \"Grupper etter\" når du er i minibildevisningen. Du kan gruppere filer etter flere kriterier, inkludert Dato tatt. Hvis du bruker funksjonen \"Vis alle mappers innhold\", kan du også gruppere dem etter mapper. |
| 246 | `faq_12_title` | Sorting by Date Taken doesn\'t seem to work properly, how can I fix it? | Sortering etter Dato tatt ser ikke ut til å fungere skikkelig, hvordan kan jeg fikse det? |
| 247 | `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | Opptaksdatoen leses fra bildets EXIF-data. Filer som er kopiert fra andre steder kan miste den (noen apper, f.eks. chat-apper, fjerner EXIF); da faller sorteringen tilbake til filens endringsdato (kopidato). Calypso Gallery gjenoppretter opptaksdatoen automatisk etter kopiering, flytting og redigering i appen. Hvis en fil fortsatt sorteres etter kopidatoen, mangler EXIF-opptaksdatoen og kan ikke gjenopprettes av galleriet. |
| 248 | `faq_13_title` | I see some color banding on the images. How can I improve the quality? | Jeg ser fargebånd på bildene. Hvordan kan jeg forbedre kvaliteten? |
| 249 | `faq_13_text` | The current solution for displaying images works fine in the vast majority of cases, but if you want even better image quality, you can enable the \"Show images in the highest possible quality\" at the app settings, in the \"Deep zoomable images\" section. | Den nåværende løsningen for bildevisning fungerer fint i de aller fleste tilfeller, men hvis du ønsker enda bedre bildekvalitet, kan du aktivere \"Vis bilder i høyest mulig kvalitet\" i appinnstillingene under delen \"Dyp zoombare bilder\". |
| 250 | `faq_14_title` | I have hidden a file/folder. How can I unhide it? | Jeg har skjult en fil/mappe. Hvordan kan jeg gjøre den synlig igjen? |
| 251 | `faq_14_text` | You can either press the \"Temporarily show hidden items\" menu item at the main screen, or toggle \"Show hidden items\" in the app settings to see the hidden item. If you want to unhide it, just long press it and select \"Unhide\". Folders are hidden by adding a hidden \".nomedia\" file into them, you can delete the file with any file manager too. Note that hiding works recursively though, so if you hide a folder, all subfolders will become hidden too. So for unhiding the subfolders you have to unhide the parent folder. | Du kan enten trykke på menyelementet \"Vis skjulte elementer midlertidig\" på hovedskjermen, eller slå på \"Vis skjulte elementer\" i appinnstillingene for å se det skjulte elementet. Hvis du vil gjøre det synlig igjen, trykker og holder du bare på det og velger \"Vis igjen\". Mapper skjules ved å legge til en skjult \".nomedia\"-fil i dem; du kan også slette denne filen med en hvilken som helst filbehandler. Merk imidlertid at skjuling fungerer rekursivt, så hvis du skjuler en mappe, blir alle undermapper også skjult. For å gjøre undermappene synlige igjen må du derfor gjøre den overordnede mappen synlig igjen. |
| 252 | `faq_15_title` | Why does the app take up so much space? | Hvorfor tar appen opp så mye plass? |
| 253 | `faq_15_text` | App cache can take up to 250MB, it ensures quicker image loading. If the app is taking up even more space, it is most likely caused by you having items in the recycle bin. Those files count to the app size. You can clear the recycle bin by opening it and deleting all files, or from the app settings. Every file in the bin is deleted automatically after 30 days. | Appens hurtigbuffer kan ta opptil 250 MB; den sørger for raskere innlasting av bilder. Hvis appen tar opp enda mer plass, skyldes det sannsynligvis at du har elementer i papirkurven. Disse filene teller med i appstørrelsen. Du kan tømme papirkurven ved å åpne den og slette alle filer, eller fra appinnstillingene. Hver fil i papirkurven slettes automatisk etter 30 dager. |
| 254 | `faq_16_title` | What happened to file and folder hiding and why cannot I see hidden items anymore? | Hva skjedde med skjuling av filer og mapper, og hvorfor kan jeg ikke se skjulte elementer lenger? |
| 255 | `faq_16_text` | Starting with Android 11 you cannot hide or unhide files or folders anymore, you cannot see the hidden ones in gallery apps due to system restrictions either. You will have to use some file manager for that. | Fra og med Android 11 kan du ikke lenger skjule/vise filer eller mapper, du kan heller ikke se de skjulte i galleriapper pga. systemrestriksjoner. Du må bruke en filbehandlingsapp for det. |
| 256 | `faq_16_text_extra` | Or you can also grant this gallery access to All Files through your device settings, that will allow us showing hidden items and make file operations more reliable in general. | Eller du kan også gi dette galleriet tilgang til Alle filer via enhetsinnstillingene; det lar oss vise skjulte elementer og gjør filoperasjoner mer pålitelige generelt. |
| 257 | `faq_17_title` | Why cannot I include missing folders anymore? | Hvorfor kan jeg ikke inkludere manglende mapper lenger? |
| 258 | `faq_17_text` | That stopped working due to the system changes that came with Android 11 too, the app cannot browse real folders anymore, it relies on the so called MediaStore at fetching data. | Det sluttet også å fungere på grunn av systemendringene som kom med Android 11; appen kan ikke lenger bla gjennom ekte mapper, men er avhengig av såkalte MediaStore for å hente data. |
| 259 | `faq_18_title` | Why do I see ads during video playback? | Hvorfor ser jeg reklame under videoavspilling? |
| 260 | `faq_18_text` | Our apps have no ads whatsoever. If you see them during video playback, you must be using some other apps video player. Try finding your default video player in the device settings, then do a \"Clear defaults\" on it. The next time you invoke some video intent you will see an app picker prompt, where you can select what app you want to use. | Appene våre har ingen reklame overhodet. Hvis du ser reklame under videoavspilling, bruker du sannsynligvis videospilleren til en annen app. Prøv å finne standard videospiller i enhetsinnstillingene, og velg \"Fjern standardvalg\" på den. Neste gang du åpner en video, vil du se en appvelger der du kan velge hvilken app du vil bruke. |
| 261 | `create_virtual_album` | Create virtual album | Opprett virtuelt album |
| 262 | `new_virtual_album` | New album… | Nytt album… |
| 263 | `rename_virtual_album` | Rename album | Gi albumet nytt navn |
| 264 | `album_name` | Album name | Albumnavn |
| 265 | `virtual_folder_name` | Virtual album name | Navn på virtuelt album |
| 266 | `virtual_album_name_empty` | The album name cannot be empty | Albumnavnet kan ikke være tomt |
| 267 | `virtual_album_exists` | An album with this name already exists | Et album med dette navnet finnes allerede |
| 268 | `add_to_virtual_album` | Add to virtual album | Legg til i virtuelt album |
| 269 | `remove_from_virtual_album` | Remove from virtual album | Fjern fra virtuelt album |
| 270 | `added_to_virtual_album` | Added to \"%s\" | Lagt til i \"%s\" |
| 271 | `already_in_virtual_album` | Already in \"%s\" | Allerede i \"%s\" |
| 272 | `removed_from_virtual_album` | Removed from the album | Fjernet fra albumet |
| 273 | `delete_virtual_album_confirmation` | Delete the album %s? Only the album is removed, your photos and videos stay where they are. | Slette albumet %s? Bare albumet fjernes, bildene og videoene dine forblir der de er. |
| 274 | `virtual_album_empty` | This album is empty. Select items in any folder and use \"Add to virtual album\". | Dette albumet er tomt. Velg elementer i en hvilken som helst mappe og bruk \"Legg til i virtuelt album\". |
| 275 | `virtual_album_cannot_be_modified` | This action is not available for virtual albums | Denne handlingen er ikke tilgjengelig for virtuelle album |
| 276 | `alphanumeric_password` | Alphanumeric | Alfanumerisk |
| 277 | `enter_password` | Enter password | Skriv inn passord |
| 278 | `repeat_password` | Repeat password | Gjenta passord |
| 279 | `wrong_password` | Wrong password | Feil passord |
| 280 | `encrypting_files` | Encrypting files… | Krypterer filer… |
| 281 | `encrypting_folder` | Encrypting folder… | Krypterer mappe… |
| 282 | `folder_encrypted_successfully` | Folder encrypted successfully | Mappen ble kryptert |
| 283 | `file_encrypted_successfully` | File encrypted successfully | Filen ble kryptert |
| 284 | `files_encrypted_successfully` | Files encrypted successfully | Filene ble kryptert |
| 285 | `decrypting_folder` | Decrypting folder… | Dekrypterer mappe… |
| 286 | `folder_decrypted_successfully` | Folder decrypted successfully | Mappen ble dekryptert |
| 287 | `file_decrypted_successfully` | File decrypted successfully | Filen ble dekryptert |
| 288 | `files_decrypted_successfully` | Files decrypted successfully | Filene ble dekryptert |
| 289 | `decrypting_files` | Decrypting files… | Dekrypterer filer… |
| 290 | `place_finger_prompt` | Please place your finger on the fingerprint sensor | Plasser fingeren på fingeravtrykkssensoren |
| 291 | `connect_at_least_4_dots_prompt` | Connect at least 4 dots | Koble sammen minst 4 punkter |
| 292 | `access_existing_secrets_prompt` | Do you want to access your existing Secrets folder? | Vil du få tilgang til din eksisterende Secrets-mappe? |
| 293 | `delete_and_recreate_secrets_prompt` | Existing Secrets folder will be deleted and a new one will be created. Are you sure? | Eksisterende Secrets-mappe vil bli slettet og en ny vil bli opprettet. Er du sikker? |
| 294 | `confirm_checkbox_label` | I confirm | Jeg bekrefter |
| 295 | `secret_vault` | Encrypted Vault | Kryptert hvelv |
| 296 | `secret_vault_empty` | Encrypted Vault is empty | Det krypterte hvelvet er tomt |
| - | `press_back_again_to_exit_vault` | Press back again to exit | Trykk tilbake igjen for å avslutte |
| - | `block_vault_screenshots` | Block screenshots in encrypted vault | Blokker skjermbilder i det krypterte hvelvet |
| - | `block_screenshots_throughout_app` | Block screenshots throughout the app | Blokker skjermbilder i hele appen |
| - | `block_screenshots_throughout_app_vault_note` | Also covers the encrypted vault | Dekker også det krypterte hvelvet |
| 297 | `confirm_decrypt_hidden_file` | Are you sure you want to decrypt the hidden file(s)? | Er du sikker på at du vil dekryptere de(n) skjulte filen(e)? |
| 298 | `copy_to_clipboard_disabled_in_vault` | Copying to clipboard is disabled while vault is unlocked for security. | Kopiering til utklippstavlen er deaktivert av sikkerhetshensyn mens hvelvet er låst opp. |
| 299 | `stop_showing_hidden` | Stop showing encrypted media | Slutt å vise krypterte medier |
| 300 | `system_default` | System default | Systemstandard |
| 301 | `language` | Language | Språk |
| 302 | `open_system_language_settings` | Open system language settings | Åpne systemets språkinnstillinger |
| 303 | `access_hidden_items_with_biometrics` | Access hidden items with biometrics | Få tilgang til skjulte elementer med biometri |
| 304 | `enable_hidden_protection_first_prompt` | Please enable hidden item password protection first | Aktiver passordbeskyttelse for skjulte elementer først |
| 305 | `biometric_unlock_vault` | Unlock encrypted vault | Lås opp kryptert hvelv |
| 306 | `biometric_unlock_prompt` | Verify your biometric identity to access hidden items | Bekreft din biometriske identitet for å få tilgang til skjulte elementer |
| 307 | `biometric_setup_prompt` | Confirm your biometric identity to enable biometric vault access | Bekreft din biometriske identitet for å aktivere biometrisk tilgang til hvelvet |
| 308 | `use_password_or_pin` | Use PIN / Password | Bruk PIN / Passord |
| 309 | `biometric_key_invalidated` | Biometric credentials have changed. Please enter your PIN or password. | Biometriske data er endret. Vennligst skriv inn PIN eller passord. |
| 310 | `no_biometric_hardware_or_enrolled` | No biometric hardware or enrolled credentials found on this device | Ingen biometrisk maskinvare eller registrerte biometriske data funnet på denne enheten |
| 311 | `default_hidden_album` | Default Secret Album | *(non-translatable in `values/strings.xml`)* |
| 312 | `select_hidden_album` | Select Encrypted Album | Velg kryptert album |
| 313 | `create_new_hidden_album` | Create New Encrypted Album | Opprett nytt kryptert album |
| 314 | `new_hidden_album` | New encrypted album | Nytt kryptert album |
| 315 | `hidden_album_name_empty` | Album name cannot be empty | Albumnavn kan ikke være tomt |
| 316 | `file_hidden_to_album` | File encrypted to \"%s\" | Fil kryptert i «%s» |
| 317 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d filer kryptert i «%2$s» |
| 318 | `restore_confirmation` (`one`) | Are you sure you want to restore %d file? | Er du sikker på du vil gjenopprette %d fil? |
| 319 | `restore_confirmation` (`other`) | Are you sure you want to restore %d files? | Er du sikker på du vil gjenopprette %d filer? |
| 320 | `failed_to_resize_images` (`one`) | Failed to resize %d image | Klarte ikke endre størrelse på %d bilde |
| 321 | `failed_to_resize_images` (`other`) | Failed to resize %d images | Klarte ikke endre størrelse på %d bilder |
| 322 | `search` *(fossify-commons)* | *(inherited from commons)* | Søk |
| 323 | `change_date_and_time_format` *(fossify-commons)* | Change date and time format | Endre format for dato og klokkeslett |
| 324 | `password_protect_file_deletion` *(fossify-commons)* | Password protect file deletion and moving | Passordbeskytt sletting og flytting av filer |
| 325 | `keep_last_modified` *(fossify-commons)* | Keep old last-modified value at file operations | Behold sist-endret-verdi ved filoperasjoner |
| 326 | `clear_cache` *(fossify-commons)* | Clear cache | Tøm hurtiglager |
| 327 | `export_settings` *(fossify-commons)* | Export settings | Eksporter innstillinger |
| 328 | `import_settings` *(fossify-commons)* | Import settings | Importer innstillinger |
| 329 | `temporarily_show_excluded` *(fossify-commons)* | Temporarily show excluded | Vis ekskluderte midlertidig |
| 330 | `change_view_type` *(fossify-commons)* | Change view type | Endre visningstype |
| 331 | `contributors` *(fossify-commons)* | Contributors | Bidragsytere |
| 332 | `known_issues` *(fossify-commons)* | Known issues | Kjente problemer |
| 333 | `donate_to_fossify` *(fossify-commons)* | Donate to Fossify | Doner til Fossify |
| 334 | `privacy_policy` *(fossify-commons)* | Privacy policy | Personvernerklæring |
| 335 | `create_shortcut` *(fossify-commons)* | Create shortcut | Opprett snarvei |
| 336 | `print` *(fossify-commons)* | Print | Skriv ut |
| 337 | `search_files` *(fossify-commons)* | Search files | Søk i filer |
| 338 | `search_folders` *(fossify-commons)* | Search folders | Søk i mapper |
| 339 | `skip_the_recycle_bin` *(fossify-commons)* | Skip the recycle bin, delete files directly | Hopp over papirkurven og slett filene direkte |
| 343 | `exclude_folder` *(fossify-commons)* | Exclude folder | Ekskluder mappe |
| 344 | `column_count` *(fossify-commons)* | Column count | Antall kolonner |
| 345 | `open_the_recycle_bin` *(fossify-commons)* | Open the recycle bin | Åpne papirkurven |
| 346 | `version_placeholder` *(fossify-commons)* | Version %s | Versjon %s |
| 347 | `number_of_items` *(fossify-commons)* | Number of items | Antall elementer |
| 348 | `random` *(fossify-commons)* | Random | Tilfeldig |
| 349 | `shuffle` | Shuffle | Bland |
| 350 | `stop_showing_excluded` *(fossify-commons)* | Stop showing excluded | Slutt å vise ekskluderte |
| 351 | `copy_to_clipboard` *(fossify-commons)* | Copy to clipboard | Kopier til utklippstavlen |
| 352 | `encrypt` | Encrypt | Krypter |
| 353 | `decrypt` | Decrypt | Dekrypter |
| 354 | `encrypt_album` | Encrypt album | Krypter album |
| 355 | `decrypt_album` | Decrypt album | Dekrypter album |
| 356 | `create_new_encrypted_virtual_album` | Create new encrypted virtual album | Opprett nytt kryptert virtuelt album |
| 357 | `new_album` | New album | Nytt album |
| 358 | `filename_without_zip` | Filename (without .zip) | Filnavn (uten .zip) |
| 359 | `favorites_already_exist` | You already have a favorites list | Du har allerede en favorittliste |
| 360 | `delete_existing_list` | Delete existing list | Slett eksisterende liste |
| 361 | `merge_lists` | Merge lists | Slå sammen lister |
| 362 | `confirm` | Confirm | Bekreft |
| 363 | `confirm_encrypt_album` | Are you sure you want to encrypt this album? All of its media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptere dette albumet? Alle mediefilene i det blir kryptert og flyttet til det krypterte hvelvet. Originalfilene blir slettet. |
| 364 | `confirm_encrypt_albums` | Are you sure you want to encrypt the selected albums? All of their media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptere de valgte albumene? Alle mediefilene i dem blir kryptert og flyttet til det krypterte hvelvet. Originalfilene blir slettet. |
| 365 | `confirm_encrypt_file` | Are you sure you want to encrypt this file? It will be encrypted and moved to the encrypted vault. The original file will be deleted. | Er du sikker på at du vil kryptere denne filen? Den blir kryptert og flyttet til det krypterte hvelvet. Originalfilen blir slettet. |
| 366 | `confirm_encrypt_files` | Are you sure you want to encrypt the selected files? They will be encrypted and moved to the encrypted vault. The original files will be deleted. | Er du sikker på at du vil kryptere de valgte filene? De blir kryptert og flyttet til det krypterte hvelvet. Originalfilene blir slettet. |
| 367 | `confirm_encrypt_files_to_vault` | The selected files will be encrypted when they are copied into the encrypted vault. Do you want to continue? | De valgte filene blir kryptert når de kopieres til det krypterte hvelvet. Vil du fortsette? |
| 368 | `encrypt_decrypt_notifications` | Encrypt / Decrypt | Krypter / Dekrypter |
| 369 | `allow_batch_renaming` | Allow batch renaming when multiple files are selected | Tillat masseendring av navn når flere filer er valgt |
| 370 | `keep_original_remove_from_virtual_album` | Keep the original file, remove it only from this virtual album | Behold originalfilen, fjern den bare fra dette virtuelle albumet |
| 371 | `keep_original_remove_from_favorites` | Keep the original file, remove it only from favorites | Behold originalfilen, fjern den bare fra favoritter |
| 372 | `delete_original_from_favorites_and_virtual_albums` | Delete the original version of a file when it is deleted from favorites and virtual albums | Slett originalversjonen av en fil når den slettes fra favoritter og virtuelle album |
| 373 | `cannot_target_encrypted_album` | Encrypted albums cannot be targeted for this operation | Krypterte album kan ikke velges som mål for denne handlingen |
| 374 | `cannot_mix_encrypted_and_unencrypted` | Cannot combine encrypted and unencrypted items in this operation | Kan ikke kombinere krypterte og ukrypterte elementer i denne handlingen |
| 375 | `lock_album` | Lock album | Lås album |
| 376 | `unlock_album` | Unlock album | Lås opp album |
| 378 | `auto_backup_favorites_and_virtual_albums` | Back up favorites and virtual albums to device storage | Sikkerhetskopier favoritter og virtuelle album til enhetslagringen |
| 379 | `access_storage_prompt` *(fossify-commons)* | Please grant our app access to all your files, it might not work well without it. | Vennligst gi appen vår tilgang til alle filene dine, den fungerer kanskje ikke så bra uten dette. |
| 380 | `encrypt_info_title` | How Encryption Works | Slik fungerer kryptering |
| 381 | `encrypt_info_message` | Folder & File Structure:\n• When an unencrypted album is encrypted, its supported media files are encrypted into a subfolder inside the vault (Secrets).\n• Both the encrypted album name and all file names/contents inside it are encrypted, so nothing is readable outside the app.\n• Non-media files (such as .pdf or .txt), skipped media items, and subfolders remain in place in the original folder.\n• If the source folder becomes empty, whether it is deleted (removing the folder name too) follows your \"Delete empty folders\" setting or the checkbox on the confirmation dialog.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new album such as Album(1) or merge into the existing encrypted album (configurable in Settings).\n• When merging, you can choose whether source files verified 100% bit-identical to the destination are deleted or kept in the source folder.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | Mappe- og filstruktur:\n• Når et ukryptert album krypteres, gjøres det om til en kryptert undermappe inne i hvelvet (Secrets).\n• Både mappenavnet og alle filnavn og filinnhold inni det krypteres, slik at ingenting er lesbart utenfor appen.\n\nHvis et album med samme navn allerede finnes:\n• Som standard spør appen om du vil opprette et nytt album som Album(1) eller slå sammen med det eksisterende krypterte albumet (kan konfigureres i Innstillinger).\n• Når du slår sammen, kan du velge om kildefiler som er bekreftet 100% bit-for-bit identiske med målet skal slettes eller beholdes i kildemappen.\n• Ulike filer med samme navn (f.eks. download.jpg) beholdes som download(1).jpg eller håndteres i henhold til innstillingen for konfliktløsning. |
| 382 | `decrypt_info_title` | How Decryption Works | Slik fungerer dekryptering |
| 383 | `decrypt_info_message` | Folder & File Structure:\n• When an encrypted album is decrypted, its files are restored to its original location with its current album name and the emptied vault container is removed from the encrypted vault.\n• If no original location was recorded or that storage is unavailable, or if you choose another location, the destination picker opens so you can choose where to extract it.\n• Individual decrypted files are restored with their original name and format to the selected destination folder.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new folder such as Album(1) or merge into the existing destination folder (configurable in Settings).\n• When merging, you can choose whether encrypted copies verified 100% bit-identical to the destination are removed from the vault or kept.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | Mappe- og filstruktur:\n• Når et kryptert album dekrypteres, gjenopprettes det til sin opprinnelige plassering med sitt nåværende albumnavn og fjernes fra det krypterte hvelvet.\n• Hvis ingen opprinnelig plassering ble registrert, lagringen er utilgjengelig, eller du velger et annet sted, åpnes målvelgeren slik at du kan velge hvor det skal pakkes ut.\n• Enkeltfiler som dekrypteres gjenopprettes med sitt opprinnelige navn og format til den valgte målmappen.\n\nHvis et album med samme navn allerede finnes:\n• Som standard spør appen om du vil opprette en ny mappe som Album(1) eller slå sammen med den eksisterende målmappen (kan konfigureres i Innstillinger).\n• Når du slår sammen, kan du velge om krypterte kopier som er bekreftet 100% bit-for-bit identiske med målet skal fjernes fra hvelvet eller beholdes.\n• Ulike filer med samme navn (f.eks. download.jpg) beholdes som download(1).jpg eller håndteres i henhold til innstillingen for konfliktløsning. |
| 384 | `vault_location` | Vault location | Hvelvplassering |
| 385 | `vault_location_standard_summary` | Standard (Internal Storage) | Standard (Intern lagring) |
| 386 | `vault_location_unavailable_summary` | External drive disconnected (%s) | Ekstern stasjon frakoblet (%s) |
| 387 | `select_vault_location` | Select vault location | Velg hvelvplassering |
| 388 | `vault_setup_action_title` | Encrypted vault | Kryptert hvelv |
| 389 | `create_new_vault_option` | Create new vault | Opprett nytt hvelv |
| 390 | `use_existing_vault_option` | Use existing vault | Bruk eksisterende hvelv |
| 391 | `where_to_create_vault_title` | Where should the vault be created? | Hvor skal hvelvet opprettes? |
| 392 | `vault_location_default_short` | Default location | Standardplassering |
| 393 | `vault_location_custom_short` | Custom Location | Egendefinert plassering |
| 394 | `no_existing_vault_at_location` | No existing encrypted vault (.vault) was found in the selected folder. | Ingen eksisterende kryptert hvelv (.vault) ble funnet i den valgte mappen. |
| 395 | `unlock_existing_vault_at_location_prompt` | An existing encrypted vault was found at %s. Do you want to unlock and use it? Tap No to pick a different folder. | Et eksisterende kryptert hvelv ble funnet på %s. Vil du låse det opp og bruke det? Trykk på Nei for å velge en annen mappe. |
| 396 | `vault_location_standard_option` | Standard location (Internal Storage > Calypso Gallery > Secrets) | Standardplassering (Intern lagring > Calypso Gallery > Secrets) |
| 397 | `vault_location_custom_option` | Custom / External location (USB drive, SD card, or custom folder) | Egendefinert / Ekstern plassering (USB-stasjon, SD-kort eller egendefinert mappe) |
| 398 | `external_vault_unavailable_title` | External vault unavailable | Eksternt hvelv utilgjengelig |
| 399 | `external_vault_unavailable_prompt` | Your configured vault location (%s) is currently disconnected or unavailable. Plug in the drive and tap Retry, or choose another vault location. | Den konfigurerte hvelvplasseringen din (%s) er for øyeblikket frakoblet eller utilgjengelig. Koble til stasjonen og trykk på Prøv på nytt, eller velg en annen hvelvplassering. |
| 400 | `retry` | Retry | Prøv på nytt |
| 401 | `change_vault_location` | Change location | Endre plassering |
| 402 | `existing_vault_detected_at_location` | Existing vault found at %s. Enter its password or PIN to unlock it. | Eksisterende hvelv funnet på %s. Skriv inn passordet eller PIN-koden for å låse det opp. |
| 403 | `create_new_vault_at_location_prompt` | No vault exists at %s. Do you want to create a new encrypted vault at this location? | Det finnes ingen hvelv på %s. Vil du opprette et nytt kryptert hvelv på denne plasseringen? |
| 404 | `usb_direct_filesystem_required` | This USB path is only exposed through Android\'s virtual OTG provider and cannot be accessed directly as a filesystem path. Please choose a mounted storage directory or a folder on internal storage / SD card. | Denne USB-banen er bare eksponert gjennom Androids virtuelle OTG-leverandør og kan ikke åpnes direkte som en filsystembane. Vennligst velg en montert lagringskatalog eller en mappe på intern lagring / SD-kort. |
| 405 | `vault_location_not_writable` | The selected folder does not exist or is not writable on this device. | Den valgte mappen finnes ikke eller kan ikke skrives til på denne enheten. |
| 406 | `vault_location_not_readable` | The selected folder does not exist or is not readable on this device. | Den valgte mappen finnes ikke eller kan ikke leses på denne enheten. |
| 407 | `sync_vault_from_external` | Import encrypted media from CLI | Importer kryptert media fra CLI |
| 408 | `sync_vault_select_source_prompt` | How Encrypted Media Import Works:\n\n1. Prepare on your phone:\nSettings → Prepare CLI bridge creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker.\n\n2. Encrypt on the computer:\nPut your photos and videos in To_Encrypt. On Windows and Linux the launcher transfers the bridge automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The CLI writes encrypted .bin files, album metadata and a pending_sync list into the bridge folder - never into your vault. Root files go to Default Secret Album; subfolders become encrypted albums.\n\n3. Merge into the active vault:\nTap this row in Settings. All pending files are imported into the vault that is currently active in the app. Identical files are skipped and same-name files with different content become name(1). The bridge is cleaned only after a completely successful import. | Slik fungerer import av krypterte medier:\n\n1. Forberedelse på telefonen:\nInnstillinger → Gjør CLI-bro klar oppretter en mappe under Calypso Gallery/CLI for det aktive hvelvet, med hvelvheaderen (vault) og en cli_bridge-markør.\n\n2. Kryptering på datamaskinen:\nLegg fotoene og videoene dine i To_Encrypt. På Windows og Linux overfører startprogrammet broen automatisk når du kjører run.bat / run.sh; på macOS kopierer du mappen med OpenMTP. CLI skriver krypterte .bin-filer, albummetadata og en pending_sync-liste inn i bromappen - aldri inn i hvelvet ditt. Filer i roten havner i Default Secret Album; undermapper blir krypterte album.\n\n3. Sammenslåing i det aktive hvelvet:\nTrykk på denne raden i Innstillinger. Alle ventende filer importeres i hvelvet som er aktivt i appen nå. Identiske filer hoppes over, og filer med samme navn men ulikt innhold blir til name(1). Broen ryddes bare etter en fullstendig vellykket import. |
| 409 | `conflict_handling_mode_label` | File conflict & duplicate resolution | Løsning av filkonflikter og duplikater |
| 410 | `conflict_handling_auto_short` | Automatic (Experimental — Auto-skip identical, rename different as (1)) | Helautomatisk (Standard — Hopp over identiske, gi ulike nytt navn som (1)) |
| 411 | `conflict_handling_smart_dialog_short` | Smart dialog (Auto-skip identical, ask when content differs) | Smart dialog (Hopp over identiske automatisk, spør når innholdet er ulikt) |
| 412 | `album_crypto_conflict_mode_label` | Album conflict (Encrypt / Decrypt) | Albumkonflikt (Krypter / Dekrypter) |
| 413 | `album_crypto_conflict_ask` | Always ask (Default) | Spør alltid (Standard) |
| 414 | `album_crypto_conflict_merge` | Merge into existing album | Slå sammen med eksisterende album |
| 415 | `album_crypto_conflict_merge_delete_identical` | Merge into existing album and automatically delete identical sources | Slå sammen med eksisterende album og slett identiske kilder automatisk |
| 416 | `album_crypto_conflict_rename` | Create new album as (1) | Opprett nytt album som (1) |
| 417 | `album_crypto_conflict_title` | Album Already Exists | Albumet finnes allerede |
| 418 | `album_crypto_conflict_message` | An album named \"%s\" already exists at the destination. How would you like to proceed? | Et album med navnet \"%s\" finnes allerede på målet. Hvordan vil du fortsette? |
| 419 | `album_crypto_conflict_message_multiple` | %1$d selected albums already exist at the destination. How would you like to proceed?\n\nYour choice will apply to all conflicting albums. To choose separately per album, select and process them one by one. | %1$d valgte album finnes allerede på målet. Hvordan vil du fortsette?\n\nValget ditt vil gjelde for alle album med konflikt. For å velge separat per album, velg og behandle dem ett og ett. |
| 420 | `album_crypto_conflict_rename_option` | Create new album as \"%s\" | Opprett nytt album som \"%s\" |
| 421 | `album_crypto_conflict_rename_option_multiple` | Create new albums as (1), (2), … | Opprett nye album som (1), (2), … |
| 422 | `album_crypto_conflict_merge_option` | Merge into existing \"%s\" | Slå sammen inn i eksisterende \"%s\" |
| 423 | `album_crypto_conflict_merge_option_multiple` | Merge into existing albums | Slå sammen inn i eksisterende album |
| 424 | `album_crypto_delete_identical_source` | Delete identical source files (100% bit-by-bit verified) | Slett identiske kildefiler (100% bit-for-bit bekreftet) |
| 425 | `album_crypto_dont_ask_again` | Remember album conflict choice (merge or rename) | Husk valg for albumkonflikt (slå sammen eller gi nytt navn) |
| 426 | `album_crypto_merge_identical_title` | Identical Files During Merge | Identiske filer ved sammenslåing |
| 427 | `album_crypto_merge_identical_message` | When merging into \"%1$s\", if any files are already 100%% bit-identical at the destination, should their source copies be deleted or kept? | Når du slår sammen inn i \"%1$s\", hvis noen filer allerede er 100%% bit-identiske på målet, skal kildekopiene slettes eller beholdes? |
| 428 | `album_crypto_merge_identical_message_multiple` | When merging the %1$d conflicting albums, if any files are already 100%% bit-identical at the destination, should their source copies be deleted or kept? | Når du slår sammen de %1$d albumene med konflikt, hvis noen filer allerede er 100%% bit-identiske på målet, skal kildekopiene slettes eller beholdes? |
| 429 | `delete_identical_sources` | Delete identical | Slett identiske |
| 430 | `keep_identical_sources` | Keep in source | Behold i kilde |
| 431 | `fast_large_duplicate_check_label` | Fast duplicate check for large files (>8 MB) | Rask duplikatsjekk for store filer (>8 MB) |
| 432 | `fast_large_duplicate_check_hint` | Crucial for transfers containing large files: checks 5 blocks (1.25 MB total) per file instead of reading whole files, speeding up duplicate checks dozens of times. | Avgjørende for overføringer med store filer: sjekker 5 blokker (1,25 MB totalt) per fil i stedet for å lese hele filer, noe som gjør duplikatsjekken titalls ganger raskere. |
| 433 | `fast_large_duplicate_check_info_title` | Fast Duplicate Check (>8 MB) | Rask duplikatsjekk (>8 MB) |
| 434 | `conflict_handling_explanation_title` | File Conflict & Duplicate Resolution | Løsning av filkonflikter og duplikater |
| 435 | `conflict_handling_explanation_message` | When copying, moving, encrypting, or decrypting files and albums (including album merges), if a file with the same name already exists at the destination:\n\n• Standard dialog (Default): Checks filename only (like the original Fossify Gallery app) without comparing file contents, and asks you to Skip / Overwrite / Keep both.\n• Smart dialog: Checks file sizes and bit-by-bit contents in RAM (encrypted files stay in memory), auto-skips identical duplicates, and asks with side-by-side previews (Skip / Overwrite / Keep both) only when content differs.\n• Automatic (Experimental): Auto-skips identical duplicates and automatically keeps both different files by naming the incoming file download(1).jpg, download(2).jpg. | Når du kopierer, flytter, krypterer eller dekrypterer filer og album, og en fil med samme navn allerede finnes på målet:\n\n1. Bit-for-bit duplikatsjekk (RAM):\nAppen sjekker filstørrelsene først, og hvis størrelsene samsvarer, sammenlignes filinnholdet bit-for-bit i RAM (krypterte filer sjekkes i minnet uten å skrive klartekst til disk). Under kopiering/flytting hoppes identiske filer over og originalen forblir urørt i kildemappen. Når du slår sammen et album under kryptering/dekryptering, kan du velge om 100% bit-identiske kildefiler skal slettes eller beholdes.\n\n2. Samme navn, ulikt innhold (f.eks. to forskjellige download.jpg-filer):\n• Helautomatisk (Standard): Beholder begge filene uten å avbryte deg ved å gi den nye filen navnet download(1).jpg, download(2).jpg.\n• Smart dialog: Hopper fortsatt stille over bit-identiske filer, og spør bare (Hopp over / Skriv over / Behold begge) når to filer har samme navn, men ulikt innhold. |
| 436 | `syncing_vault_progress` | Syncing vault from external drive… | Synkroniserer hvelv fra ekstern stasjon… |
| 437 | `vault_sync_summary_message` | Vault sync complete:\n• Copied: %1$d\n• Renamed (name conflict): %2$d\n• Skipped (identical): %3$d\n• Failed: %4$d | Hvelvsynkronisering fullført:\n• Kopiert: %1$d\n• Gi nytt navn (navnekonflikt): %2$d\n• Hoppet over (identisk): %3$d\n• Mislyktes: %4$d |
| 438 | `vault_sync_nothing_to_sync` | No pending CLI-encrypted media (pending_sync) was found in the selected folder. | Ingen ventende CLI-krypterte medier (pending_sync) ble funnet i den valgte mappen. |
| 439 | `vault_sync_same_folder_error` | The selected source folder is the same as your active vault. | Den valgte kildemappen er den samme som det aktive hvelvet ditt. |
| 440 | `use_for_this_album` | Use for this album only | Bruk kun for dette albumet |
| 450 | `export_encrypted_vault` | Export encrypted vault | Eksporter kryptert hvelv |
| 451 | `export_vault_only_header` | Export folder containing only .vault file | Eksporter mappe som kun inneholder .vault-fil |
| 452 | `export_vault_entire_folder` | Export entire folder | Eksporter hele mappen |
| 453 | `export_vault_only_header_info` | To add media items encrypted on other devices using the supported CLI tool to the encrypted vault on your phone, you only need to use a folder named Secrets containing the .vault file. | For å legge til medieelementer som er kryptert på andre enheter med det støttede CLI-verktøyet i det krypterte hvelvet på telefonen din, trenger du bare å bruke en mappe kalt Secrets som inneholder .vault-filen. |
| 454 | `exporting_vault_progress` | Exporting encrypted vault… | Eksporterer kryptert hvelv… |
| 455 | `vault_export_same_folder_error` | The export destination cannot be the active vault folder or inside it. | Eksportmålet kan ikke være den aktive hvelvmappen eller ligge inne i den. |
| 456 | `conflict_handling_standard_dialog_summary` | Standard dialog | Standard dialog |
| 457 | `conflict_handling_smart_dialog_summary` | Smart dialog | Smart dialog |
| 458 | `conflict_handling_auto_summary` | Automatic (Experimental) | Automatisk (eksperimentelt) |
| 459 | `conflict_handling_standard_dialog_short` | Standard dialog (Default — Checks filename only, like original Fossify Gallery) | Standard dialog (standard — sjekker bare filnavnet, som i det originale Fossify Gallery) |
| 460 | `skipped_encrypt_files_mode_label` | Manage skipped files during encryption | Håndter filer som hoppes over under kryptering |
| 461 | `skipped_encrypt_files_info_message` | Choose whether files skipped in the source folder during encryption should be kept or deleted for security. This choice also applies to album conflicts during album encryption (see setting below) when the source album is merged into an existing album at the destination. | Velg om filer som hoppes over i kildemappen under kryptering skal beholdes eller slettes av sikkerhetshensyn. Dette valget gjelder også ved albumkonflikter under albumkryptering (se innstillingen nedenfor), når kildealbumet slås sammen med et eksisterende album på målet. |
| 462 | `skipped_crypto_files_ask` | Always ask (Default) | Alltid spørre (standard) |
| 463 | `skipped_crypto_files_keep` | Keep | Behold |
| 464 | `skipped_crypto_files_delete` | Delete | Slett |
| 465 | `skipped_crypto_files_encrypt_message` | The files you skipped were not transferred. For your privacy, you can delete these files. | Filene du hoppet over ble ikke overført. Av personvernhensyn kan du slette disse filene. |
| 466 | `skipped_crypto_files_decrypt_message` | The files you skipped were not transferred. You can delete these files. | Filene du hoppet over ble ikke overført. Du kan slette disse filene. |
| 467 | `skipped_crypto_files_identical_encrypt_message` | Files that already exist in the destination folder were not transferred. For your privacy, you can delete these files. | Filer som allerede finnes i målmappen ble ikke overført. Av personvernhensyn kan du slette disse filene. |
| 468 | `skipped_crypto_files_identical_decrypt_message` | Files that already exist in the destination folder were not transferred. You can delete these files. | Filer som allerede finnes i målmappen ble ikke overført. Du kan slette disse filene. |
| 469 | `skipped_crypto_files_both_encrypt_message` | The files you skipped and the files that already exist in the destination folder were not transferred. For your privacy, you can delete these files. | Filene du hoppet over og filene som allerede finnes i målmappen ble ikke overført. Av personvernhensyn kan du slette disse filene. |
| 470 | `skipped_crypto_files_both_decrypt_message` | The files you skipped and the files that already exist in the destination folder were not transferred. You can delete these files. | Filene du hoppet over og filene som allerede finnes i målmappen ble ikke overført. Du kan slette disse filene. |
| 471 | `skipped_crypto_files_always_ask` | Always ask | Alltid spørre |
| 472 | `delete_skipped_files_confirm_title` | Are you sure? | Er du sikker? |
| 473 | `delete_skipped_files_confirm_message` | Your files will be deleted! | Filene dine blir slettet! |
| 474 | `date_tie_break_label` | When content is identical but dates differ | Når innholdet er identisk, men datoene er ulike |
| 475 | `date_tie_break_keep_target` | Keep the existing file\'s date (default) | Behold datoen til den eksisterende filen (standard) |
| 476 | `date_tie_break_use_source` | Use the source file\'s date | Bruk datoen til kildefilen |
| 477 | `date_tie_break_ask` | Always ask | Alltid spørre |
| 478 | `date_tie_break_hint` | Applies only to Smart dialog and Automatic mode. The Standard dialog is not affected. | Gjelder kun for Smart dialog og automatisk modus. Standard dialog påvirkes ikke. |
| 479 | `date_tie_break_ask_info_title` | Why "Always ask" disables Smart dialog and Automatic mode | Hvorfor «Alltid spørre» deaktiverer Smart dialog og automatisk modus |
| 480 | `date_tie_break_ask_info_message` | Smart dialog and Automatic mode exist for one reason: to skip files whose content is already present, so you only see the files that really need your attention — same name, different content. That is exactly the case where comparing thumbnails can reveal bit-rot.\n\nIf you choose "Always ask" here, every identical file with a different date comes back to you as a conflict. In Smart dialog you will see two thumbnails of the very same picture, with nothing to verify, and you can decide there. Automatic (Experimental) mode never shows a dialog, so "Always ask" is not available there — selecting Automatic falls back to "Keep the existing file's date".\n\nUse this option only if you deliberately want to review every date difference, for example to fix a wrong date by hand.\n\nNote: when content is bit-identical, the EXIF capture date is identical too. A date difference means one side lost its EXIF data and fell back to the file modification date (the copy date). | Smart dialog og automatisk modus finnes av én grunn: å hoppe over filer hvis innhold allerede er til stede, slik at du bare ser filene som virkelig trenger din oppmerksomhet — samme navn, ulikt innhold. Det er nettopp i slike tilfeller at sammenligning av minibilder kan avdekke bit-forråtnelse.\n\nHvis du velger «Alltid spørre» her, vil hver identisk fil med en annen dato komme tilbake til deg som en konflikt. I Smart dialog ser du to minibilder av helt samme bilde, uten noe å verifisere, og kan bestemme der. Automatisk modus (eksperimentell) viser aldri en dialog, så «Alltid spørre» er ikke tilgjengelig der – når du velger Automatisk, falles det tilbake til «Behold datoen til den eksisterende filen».\n\nBruk dette alternativet bare hvis du bevisst vil gå gjennom hvert eneste datoforskjell, for eksempel for å rette en feil dato manuelt.\n\nMerk: når innholdet er bit-identisk, er EXIF-opptaksdatoen også identisk. En datoforskjell betyr at den ene siden mistet EXIF-dataene sine og falt tilbake til filens endringsdato (kopieringsdatoen). |
| 481 | `smart_conflict_counter` | %1$s (%2$d / %3$d) | %1$s (%2$d / %3$d) |
| 482 | `smart_conflict_incoming_label` | Incoming (New) | Innkommende (ny) |
| 483 | `smart_conflict_existing_label` | Existing (Target) | Eksisterende (mål) |
| 484 | `smart_conflict_corrupted_unreadable` | Corrupted or unreadable | Skadet eller uleselig |
| 485 | `smart_conflict_integrity_failed` | Integrity check failed (Bit-rot / Corrupted) | Integritetskontroll mislyktes (bit-forråtnelse / skadet) |
| 486 | `smart_conflict_tap_to_preview` | Tap either thumbnail to inspect full-size preview | Trykk på et av minibildene for å se forhåndsvisning i full størrelse |
| 487 | `smart_conflict_comparing` | Comparing file contents and dates… | Sammenligner filinnhold og datoer… |
| 488 | `smart_conflict_content_differs_warning` | File contents differ.\nIf these two files were supposed to be the same, data corruption may have occurred. Keeping both and inspecting them is recommended. | Filinnholdet er ulikt.\nHvis disse to filene skulle vært like, kan datakorruptasjon ha oppstått. Det anbefales å beholde begge og undersøke dem. |
| 489 | `smart_conflict_date_taken_differs` | File contents are identical, creation (date taken) timestamps differ. | Filinnholdet er identisk, men tidsstemplene for opprettelse (opptaksdato) er ulike. |
| 490 | `smart_conflict_modified_date_differs` | File contents are identical, modification dates differ. | Filinnholdet er identisk, men endringsdatoene er ulike. |
| 491 | `smart_conflict_both_dates_differ` | File contents are identical, creation and modification dates differ. | Filinnholdet er identisk, men opprettelses- og endringsdatoene er ulike. |
| 492 | `smart_conflict_meta_date_taken` | Taken: %s | Opptatt: %s |
| 493 | `smart_conflict_meta_date_modified` | Modified: %s | Endret: %s |
| 494 | `album_type_icons` | Album type icons | Ikoner for albumtype |
| 495 | `virtual_folders` | Virtual albums | Virtuelle album |
| 496 | `favorites_album` | Favorites | Favoritter |
| 497 | `excluded_folders_album` | Excluded folders | Ekskluderte mapper |
| 498 | `hidden_folders_album` | Hidden folders | Skjulte mapper |
| 499 | `temporarily_show_hidden_folders` | Temporarily show hidden folders | Vis skjulte mapper midlertidig |
| 500 | `stop_showing_hidden_folders` | Stop showing hidden folders | Slutt å vise skjulte mapper |
| 501 | `unexclude` | Stop excluding | Slutt å ekskludere |
| 502 | `hide_folder` | Hide | Skjul |
| 503 | `unhide_folder` | Unhide | Vis igjen |
| 504 | `about_title` | About Calypso Gallery | Om Calypso Gallery |
| 505 | `about_version` | Version %1$s (%2$s) | Versjon %1$s (%2$s) |
| 506 | `about_fork_description` | Calypso Gallery is a security-hardened, independently maintained personal fork of Fossify Gallery. Thanks to the original authors and contributors of Fossify Gallery. It is an unofficial project and is not affiliated with, endorsed by, or supported by the Fossify organization. | Calypso Gallery er en sikkerhetsherdet, uavhengig vedlikeholdt personlig fork av Fossify Gallery. Takk til de opprinnelige forfatterne og bidragsyterne til Fossify Gallery. Dette er et uoffisielt prosjekt og er ikke tilknyttet, godkjent eller støttet av Fossify-organisasjonen. |
| 507 | `about_modification_notice` | This distribution is a modified version of Fossify Gallery v1.14.2 (2688360, 07-11-2026). All fork-specific modifications are documented in FORK_CHANGELOG.md. | Denne distribusjonen er en modifisert versjon av Fossify Gallery v1.14.2 (2688360, 07-11-2026). Alle forkspesifikke endringer er dokumentert i FORK_CHANGELOG.md. |
| 508 | `about_license_heading` | License | Lisens |
| 509 | `about_gpl_notice` | This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 of the License.\n\nThis program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.\n\nYou should have received a copy of the GNU General Public License along with this program. If not, use the license action below or visit https://www.gnu.org/licenses/. | Dette programmet er fri programvare: du kan redistribuere det og/eller endre det i henhold til vilkårene i GNU General Public License, slik den er publisert av Free Software Foundation, versjon 3 av lisensen.\n\nDette programmet distribueres i håp om at det vil være nyttig, men UTEN NOEN GARANTI; uten engang den underforståtte garantien for SALGBARHET eller EGNETHET FOR ET BESTEMT FORMÅL. Se GNU General Public License for flere detaljer.\n\nDu skal ha mottatt en kopi av GNU General Public License sammen med dette programmet. Hvis ikke, bruk lisenshandlingen nedenfor eller besøk https://www.gnu.org/licenses/. |
| 510 | `about_read_gpl_license` | Read the GNU GPL v3 license | Les GNU GPL v3-lisensen |
| 512 | `about_source_heading` | Source code | Kildekode |
| 513 | `about_corresponding_source_notice` | The complete corresponding source for this fork is kept in the fork repository. Tagged releases also have a matching source archive. The repository contains the build scripts, dependency declarations, and complete fork history needed to inspect and rebuild the project. | Den fullstendige tilsvarende kildekoden for denne forken finnes i fork-repositoriet. Merkede utgivelser har også et tilhørende kildearkiv. Repositoriet inneholder byggeskript, avhengighetserklæringer og fullstendig forkhistorikk som trengs for å granske og bygge prosjektet på nytt. |
| 514 | `about_fork_source` | Fork source code and corresponding source | Forkens kildekode og tilsvarende kilde |
| 515 | `about_release_sources` | Release source archives | Kildearkiver for utgivelser |
| 516 | `about_fork_issues` | Fork issue tracker | Feilsporing for forken |
| 517 | `about_upstream_source` | Upstream Fossify Gallery source code | Kildekode for oppstrøms Fossify Gallery |
| 518 | `about_upstream_project` | Upstream Fossify project | Oppstrøms Fossify-prosjektet |
| 519 | `about_help_heading` | Help and legal information | Hjelp og juridisk informasjon |
| 520 | `about_faq` | Frequently asked questions | Ofte stilte spørsmål |
| 521 | `about_third_party_licenses` | Third-party licenses | Lisenser fra tredjeparter |
| 522 | `gpl_license_title` | GNU General Public License v3 | GNU General Public License v3 |
| 527 | `argon2_profile_title` | Brute-Force resistance | Brute-force-motstand |
| 531 | `brute_force_time_title` | Targeted vault unlock time | Målsetting for opplåsingstid for hvelvet |
| 532 | `brute_force_time_hint` | Select the time spent during opening the encrypted vault. Keeping this value high provides extra security by making brute-force attacks harder. | Velg tiden som brukes på å åpne det krypterte hvelvet. Å holde denne verdien høy gir ekstra sikkerhet ved å gjøre brute force-angrep vanskeligere. |
| 533 | `brute_force_time_min_hint` | The lower bound is this device's safe standard time. | Nedre grense er denne enhetens sikre standardtid. |
| 534 | `brute_force_time_value_device` | %1$.1f s (on this device) | %1$.1f s (på denne enheten) |
| 535 | `brute_force_time_out_of_range` | This time is above the selectable maximum (10 s). Tap to change it. | Denne tiden er over det valgbare maksimumet (10 s). Trykk for å endre den. |
| 536 | `brute_force_time_value` | %1$.1f s | %1$.1f s |
| 537 | `brute_force_actual_params` | Stored: %1$d MiB / %2$d rounds | Lagret: %1$d MiB / %2$d runder |
| 538 | `brute_force_clamped` |  (clamped) |  (begrenset) |
| 544 | `show_pin_dots` | Show a dot for each PIN digit | Vis én prikk for hvert siffer når PIN-koden tastes inn |
| 545 | `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | Vis minibilder for album ved kryptering |
| 546 | `encrypt_thumbnails_notice_title` | Album thumbnails view | Visning med albumminibilder |
| 547 | `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | Når du krypterer filer fra det vanlige galleriet, vises forside-minibildene for de krypterte albumene dine på skjermen. Alle som ser skjermen din kan se forhåndsvisninger av de private albumene dine. |

## Settings Headers, Font Options & File Encryption Info

Added/overridden in `values-nb-rNO/strings.xml` for Settings section headers, font picker options (`Monospace` standardized), and file-only encryption info dialog:

| # | Key (`name`) | English | Norwegian Bokmål (`values-nb-rNO/strings.xml`) |
|--:|---|---|---|
| 1 | `color_customization` | Look & feel | Utseende og følelse |
| 2 | `application_settings` | Application | Applikasjon |
| 3 | `video_playback_settings` | Video playback | Videoavspilling |
| 4 | `thumbnails_and_scrolling_settings` | Thumbnails & scrolling | Minibilder og rulling |
| 5 | `media_viewer_settings` | Media viewer | Medieviser |
| 6 | `security_and_vault_settings` | Security & encrypted vault | Sikkerhet og kryptert hvelv |
| 7 | `font_system_default` | System default | Systemstandard |
| 8 | `font_monospace` | Monospace | Monospace |
| 9 | `app_font` | App font | App-skrifttype |
| 10 | `select_font_file` | Select font file… | Velg skrifttypefil… |
| 11 | `encrypt_files_info_message` | Folder & File Structure:\n• When an unencrypted album is encrypted, it is converted into an encrypted subfolder inside the vault (Secrets).\n• Both the folder name and all file names/contents inside it are encrypted, so nothing is readable outside the app. | Mappe- og filstruktur:\n• Når et ukryptert album krypteres, gjøres det om til en kryptert undermappe inne i hvelvet (Secrets).\n• Både mappenavnet og alle filnavn og filinnhold inni det krypteres, slik at ingenting er lesbart utenfor appen. |

## Missing UI strings added (this revision)

`org.fossify:commons:7.1.3` does not provide these keys for Norwegian Bokmål, and `unlocking_encrypted_vault` was missing from the app-owned resources, so local overrides were added to `values-nb-rNO/strings.xml`.

| Key (`name`) | English source | Norwegian Bokmål | Notes |
|---|---|---|---|
| `search_in_placeholder` | Search in %s | Søk i %s | fossify-commons override; `%s` = album/folder name |
| `open_biometric_dialog` | Open biometric ID verification dialog | Åpne dialog for biometrisk ID-verifisering | fossify-commons override; Biometrics tab of the inherited security dialog |
| `authenticate` | Authenticate | Autentiser | fossify-commons override; system biometric prompt title |
| `unlocking_encrypted_vault` | Unlocking encrypted vault… | Låser opp det krypterte hvelvet… | App-owned key; consistent with `hvelv` terminology |

## Appearance — Custom Colors & Saved Themes (9 keys)

Added to `values-nb-rNO/strings.xml` for the Appearance settings **Custom colors** section and **Saved themes** workflow (English source strings in `values/strings.xml` were also completed):

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `custom_colors` | Custom colors | Egendefinerte farger | Appearance settings section header |
| 2 | `saved_themes` | Saved themes | Lagrede temaer | Appearance settings row and dialog title |
| 3 | `save_theme` | Save theme | Lagre tema | Positive dialog button to save current custom theme |
| 4 | `theme_saved` | Theme saved | Tema lagret | Toast shown after saving a custom theme |
| 5 | `theme_already_saved` | This theme is already saved | Dette temaet er allerede lagret | Toast shown when the current palette is already saved or built-in |
| 6 | `no_saved_themes` | No saved themes yet | Ingen lagrede temaer ennå | Empty state message in the Saved themes dialog |
| 7 | `custom_theme_name` | Custom theme | Egendefinert tema | Base name for newly saved custom themes (suffixed with index) |
| 8 | `discard_changes_question` | Do you want to save your changes? | Vil du lagre endringene dine? | Prompt shown when switching themes with unsaved custom color changes |
| 9 | `continue_without_saving` | Continue without saving | Fortsett uten å lagre | Negative dialog button to discard unsaved custom color changes |

## Onboarding & Full-Screen Permission Flow (29 keys)

Added to `values-nb-rNO/strings.xml` for the 3-screen first-launch welcome and full-screen permission flow (unsupported system locales fall back cleanly to English in `values/strings.xml`). Also removed the retired `auto_backup_prompt_message` key since auto-backup is now enabled by default and always shown in Settings.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `onboarding_motto` | No sign-up, no cloud, just your gallery. | Ingen registrering, ingen sky, bare galleriet ditt. | Welcome screen tagline |
| 2 | `onboarding_offline_title` | Completely Offline | Helt frakoblet | Welcome card 1 title |
| 3 | `onboarding_offline_desc` | Never connects to the internet. Your data belongs only to you. | Kobler seg aldri til internett. Dataene dine tilhører bare deg. | Welcome card 1 description |
| 4 | `onboarding_vault_title` | Encrypted Vault | Kryptert hvelv | Welcome card 2 title |
| 5 | `onboarding_vault_desc` | Encrypt your photos and videos. No one else can access them. | Krypter bildene og videoene dine. Ingen andre kan få tilgang. | Welcome card 2 description |
| 6 | `onboarding_albums_title` | Playlists for your photos | Spillelister for bildene dine | Welcome card 3 title |
| 7 | `onboarding_albums_desc` | Virtual albums let you bring the files you want to see together in a single album, without moving them between folders or creating copies on disk. Unlike a regular copy, they use no extra storage because only the original file is kept on disk. You can add the same file to as many albums as you like, while your folder structure stays exactly as it is. | Virtuelle album lar deg samle filene du vil se sammen i ett enkelt album, uten å flytte dem mellom mapper eller lage kopier på disken. I motsetning til vanlig kopiering bruker de ikke ekstra lagringsplass, siden bare originalfilen finnes på disken. Du kan legge samme fil til så mange album du vil, mens mappestrukturen din forblir uendret. | Welcome card 3 description |
| 8 | `onboarding_media_permission_note` | Media access permission is required to display your photos and videos. | Tilgang til medier er nødvendig for å vise bildene og videoene dine. | Welcome footer media permission note |
| 9 | `onboarding_continue` | Continue | Fortsett | Welcome primary button |
| 10 | `onboarding_media_required_title` | Full media access required | Full medietilgang kreves | Media permission screen title |
| 11 | `onboarding_media_required_desc` | Calypso Gallery needs full access to display all your photos and videos. | Calypso Gallery trenger full tilgang for å vise alle dine bilder og videoer. | Media permission screen description |
| 12 | `onboarding_media_steps_header` | How to enable permission | Slik gir du tilgang | Settings steps card header |
| 13 | `onboarding_media_step_1` | Settings | Innstillinger | Settings guide step 1 |
| 14 | `onboarding_media_step_2` | Permissions | Tillatelser | Settings guide step 2 |
| 15 | `onboarding_media_step_3` | Photos and videos | Bilder og videoer | Settings guide step 3 |
| 16 | `onboarding_media_step_4` | Allow all | Tillat alle | Settings guide step 4 (final) |
| 17 | `onboarding_media_required_hint` | Once access is granted, your gallery will open automatically when you return to the app. | Når tilgang er gitt, åpnes galleriet automatisk når du går tilbake til appen. | Media permission screen return hint |
| 18 | `onboarding_go_to_settings` | Go to settings | Gå til innstillinger | Media permission primary button |
| 19 | `onboarding_close` | Close | Lukk | Media permission secondary button |
| 20 | `onboarding_all_files_title` | All files access | Tilgang til alle filer | All files access screen title |
| 21 | `onboarding_all_files_desc` | All files access is recommended for the Encrypted Vault and seamless file management. | Tilgang til alle filer anbefales for kryptert hvelv og sømløs filbehandling. | All files access screen subtitle |
| 22 | `onboarding_all_files_vault_title` | Encrypted Vault and hidden folders | Kryptert hvelv og skjulte mapper | All files card 1 title |
| 23 | `onboarding_all_files_vault_desc` | Manage your encrypted files and hidden folders without system restrictions. | Administrer krypterte filer og skjulte mapper uten systembegrensninger. | All files card 1 description |
| 24 | `onboarding_all_files_backup_title` | Don\'t lose your Favorites and Virtual Albums | Ikke mist favorittene og de virtuelle albumene dine | All files card 2 title |
| 25 | `onboarding_all_files_backup_desc` | Keep your favorites and virtual albums automatically backed up on your device even if you accidentally uninstall the app. You can turn off automatic backup anytime in app settings. | Selv om du ved et uhell sletter appen, sikkerhetskopieres favorittene og de virtuelle albumene dine automatisk på enheten. Du kan når som helst slå av automatisk sikkerhetskopiering i appinnstillingene. | All files card 2 description |
| 26 | `onboarding_all_files_offline_title` | Still completely on your device | Fortsatt helt på enheten din | All files card 3 title |
| 27 | `onboarding_all_files_offline_desc` | The app stays completely offline, this permission is used only for local file operations. | Appen fortsetter å fungere frakoblet, denne tillatelsen brukes kun til lokale filoperasjoner. | All files card 3 description |
| 28 | `onboarding_grant_access` | Grant access | Gi tilgang | All files primary button |
| 29 | `onboarding_not_now` | Not now | Ikke nå | All files secondary button |

## Vault Lock & Album Header Polish (4 keys)

Added to `values-nb-rNO/strings.xml` for the redesigned Vault Lock screen biometric button and album interior header.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `use_biometrics` | Use biometrics | Bruk biometri | Vault lock screen biometric button label |
| 2 | `media_header_items_count` | %d items | %d elementer | MediaActivity album header item count |
| 3 | `media_header_virtual_album` | Virtual album · %d items | Virtuelt album · %d elementer | MediaActivity virtual album header subtitle |
| 4 | `media_header_encrypted_album` | Encrypted album · %d items | Kryptert album · %d elementer | MediaActivity encrypted album header subtitle |
## Appearance Live Preview (4 keys)

Added to `values-nb-rNO/strings.xml` for the live Appearance preview card and WCAG contrast warning.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `appearance_preview` | Preview | Forhåndsvisning | Appearance live preview section header |
| 2 | `appearance_preview_text` | Your memories, your colors | Dine minner, dine farger | Appearance preview sample headline |
| 3 | `appearance_preview_button` | Sample button | Eksempelknapp | Appearance preview sample button |
| 4 | `appearance_contrast_warning` | Low contrast: text %1$.1f:1, button %2$.1f:1. Increase it for readability. | Lav kontrast: tekst %1$.1f:1, knapp %2$.1f:1. Øk kontrasten for bedre lesbarhet. | WCAG contrast warning in Appearance preview |

## Vault Privacy Input Toggle (1 key)

Added to `values-nb-rNO/strings.xml` for the optional shoulder-surfing protection switch (default off).

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `hide_vault_key_presses` | Hide key presses when entering vault password | Skjul tastetrykk ved inntasting av hvelvpassord | Settings switch to hide PIN/password key press feedback |

## PIN Dot Indicator Setting (1 key)

Added to `values-nb-rNO/strings.xml` for the optional per-digit PIN dot indicator (default off; only shown for PINs of at most 16 digits).

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_pin_dots` | Show a dot for each PIN digit | Vis én prikk for hvert siffer når PIN-koden tastes inn | Settings switch; hidden for alphanumeric vaults and PINs longer than 16 digits |

## KDF Unlock-Time Hint Revision (this revision)

Updated `brute_force_time_hint` and added `brute_force_time_min_hint` in `values-nb-rNO/strings.xml`. The lower-bound sentence is appended only when the device's measured safe floor is above 1.0 s.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_time_hint` | Select the time spent during opening the encrypted vault. Keeping this value high provides extra security by making brute-force attacks harder. | Velg tiden som brukes på å åpne det krypterte hvelvet. Å holde denne verdien høy gir ekstra sikkerhet ved å gjøre brute force-angrep vanskeligere. | Explanation shown in the target vault unlock time dialog |
| 2 | `brute_force_time_min_hint` | The lower bound is this device's safe standard time. | Nedre grense er denne enhetens sikre standardtid. | Appended only when minSec > 1.0 |

## Biometric Unavailability Explanation (this revision)

Added to `values-nb-rNO/strings.xml`. The Settings row now stays visible when a vault exists; if the device only has weak (Class 2) biometrics or cannot create a hardware-backed key, the row is disabled and these strings explain why in a dialog and under the row. They replace the short `no_biometric_hardware_or_enrolled` toast. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_biometric_unavailable_title` | Biometric vault access unavailable | Biometrisk tilgang til hvelvet er ikke tilgjengelig | Dialog title |
| 2 | `vault_biometric_unavailable_no_hardware` | This device has no strong biometric hardware (fingerprint or Class 3 face unlock). Vault biometric access is unavailable; use your PIN or password. | Denne enheten har ikke sterk biometrisk maskinvare (fingeravtrykk eller ansiktsgjenkjenning i klasse 3). Biometrisk tilgang til hvelvet er ikke tilgjengelig; bruk PIN-koden eller passordet ditt. | `BIOMETRIC_ERROR_NO_HARDWARE` |
| 3 | `vault_biometric_unavailable_none_enrolled` | No strong biometric is enrolled. Weak face unlock is not accepted; enrol a fingerprint or a Class 3 face unlock in system settings. | Det er ikke registrert sterk biometri. Svak ansiktsgjenkjenning godtas ikke; registrer et fingeravtrykk eller ansiktsgjenkjenning i klasse 3 i systeminnstillingene. | `BIOMETRIC_ERROR_NONE_ENROLLED`; weak face unlock rejected |
| 4 | `vault_biometric_unavailable_hw_unavailable` | The biometric sensor is temporarily unavailable. Try again later. | Den biometriske sensoren er midlertidig utilgjengelig. Prøv igjen senere. | `BIOMETRIC_ERROR_HW_UNAVAILABLE` |
| 5 | `vault_biometric_unavailable_security_update` | Biometrics require a security update before they can be used. | Biometri krever en sikkerhetsoppdatering før den kan brukes. | `BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED` |
| 6 | `vault_biometric_unavailable_no_secure_key` | A hardware-backed key (TEE/StrongBox) could not be created on this device. Vault biometric access is disabled for security reasons. | Det kunne ikke opprettes en maskinvarebeskyttet nøkkel (TEE/StrongBox) på denne enheten. Biometrisk tilgang til hvelvet er deaktivert av sikkerhetsgrunner. | `canAuthenticate()` succeeded but no TEE/StrongBox key |
| 7 | `vault_biometric_unavailable_generic` | Vault biometric access is unavailable on this device. Enrol a fingerprint or a strong face unlock in system settings, or use your PIN or password. | Biometrisk tilgang til hvelvet er ikke tilgjengelig på denne enheten. Registrer et fingeravtrykk eller sterk ansiktsgjenkjenning i systeminnstillingene, eller bruk PIN-koden eller passordet ditt. | Fallback explanation |

## Password Reminder Strings (this revision)

Added/updated in `values-nb-rNO/strings.xml`. The reminder is shown in-app when the vault is opened and no password/PIN unlock happened during the configured interval. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_password_reminder` | Remind me to enter my credentials | Påminn meg om å skrive inn legitimasjonen min regelmessig |  |
| 2 | `vault_password_reminder_disabled` | Off | Av |  |
| 3 | `vault_password_reminder_weeks` | %d weeks | %d uker |  |
| 4 | `vault_password_reminder_months` | %d months | %d måneder |  |
| 5 | `vault_password_reminder_dialog_title` | Reminder interval | Påminnelsesintervall |  |
| 6 | `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | Hvis du ikke åpner det krypterte hvelvet ved å skrive inn legitimasjonen din i denne perioden, minner vi deg på det. |  |
| 7 | `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | Vi sender deg jevnlige påminnelser slik at du ikke glemmer legitimasjonen din. Du kan slå dette av i Innstillinger → Kryptert hvelv → Påminn meg om å skrive inn legitimasjonen min regelmessig. |  |
| 8 | `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | Hvis du velger å logge inn med biometri, må du huske at du fortsatt må kjenne legitimasjonen din. |  |
| 9 | `vault_password_saved_title` | Have you saved your credentials? | Har du lagret legitimasjonen din? |  |
| 10 | `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | Hvis du glemmer eller mister legitimasjonen din, mister du permanent tilgang til det krypterte hvelvet ditt. Sørg for at du har lagret den et sted før du fortsetter. Bruk av en passordbehandler anbefales. |  |
| 11 | `vault_password_saved_confirm` | Yes, I saved it | Ja, jeg har lagret det |  |
| 12 | `vault_password_saved_later` | I will save it | Jeg skal lagre det |  |
| 13 | `vault_password_reminder_due_title` | Do you still remember your vault credentials? | Husker du fortsatt legitimasjonen til hvelvet ditt? |  |
| 14 | `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | Du har ikke åpnet det krypterte hvelvet ved å skrive inn legitimasjonen din i denne perioden. Legitimasjonen din er den eneste måten å gjenopprette hvelvet på. |  |
| 15 | `vault_password_reminder_verify_title` | Confirm your credentials | Bekreft legitimasjonen din |  |
| 16 | `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | Dette er ikke en opplåsing av hvelvet. Vi vil bare bekrefte at du fortsatt kjenner legitimasjonen din. |  |
| 17 | `vault_password_reminder_verified` | Credentials confirmed | Legitimasjonen er bekreftet |  |
| 18 | `vault_password_reminder_not_now` | Not now | Ikke nå |  |
| 19 | `vault_password_reminder_forgot_title` | Do not remember your credentials? | Husker du ikke legitimasjonen din? |  |
| 20 | `vault_password_reminder_forgot_steps` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — this does not move the vault.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. You can archive the current vault and create a new one, copy the encrypted data for another device, or delete the vault folder at %1$s with a file manager (cannot be undone). | 1. Lås opp med biometri.\n2. Kopier de krypterte dataene.\n3. Innstillinger → Arkiver det krypterte hvelvet og opprett et nytt.\n\nHvis biometri ikke virker: arkiver, kopier eller slett mappen %1$s med en filbehandler. |  |
| 21 | `vault_password_reminder_verify_action` | Verify my credentials | Bekreft legitimasjonen min |  |
| 22 | `vault_password_reminder_forgot_action` | I don't remember | Jeg husker ikke |  |
| 23 | `vault_password_reminder_open_settings` | Open settings | Åpne innstillinger |  |
| 24 | `empty_encrypted_vault` | Delete encrypted vault | Slett kryptert hvelv | Renamed label |

## Vault Archive & Forgot-Password Strings (this revision)

Added/updated in `values-nb-rNO/strings.xml`. Archive moves the old vault; export copies it; deletion is left to the file manager (ADR 0007). English source: `values/strings.xml`.

| # | Key (`name`) | English | Norwegian Bokmål |
|--:|---|---|---|
| 1 | `archive_vault` | Archive encrypted vault | Arkiver kryptert hvelv |
| 2 | `archive_vault_summary` | Moves the old vault to the archive and creates a new one | Flytter det gamle hvelvet til arkivet og lager et nytt |
| 3 | `archive_vault_confirm` | The current vault will be moved to the archive and a new vault will be created in the default location. Nothing is deleted. To use the vault on another device, use Export encrypted vault — it copies the files and the current vault stays where it is. | Det nåværende hvelvet flyttes til arkivet og et nytt opprettes på standardstedet. Ingenting slettes. For bruk på en annen enhet, bruk Eksporter kryptert hvelv — det kopierer og hvelvet blir liggende. |
| 4 | `archive_vault_success` | Vault archived. Location: %1$s | Hvelvet er arkivert. Plassering: %1$s |
| 5 | `archive_vault_failed` | Could not archive the vault. Nothing was changed. | Kunne ikke arkivere hvelvet. Ingenting ble endret. |
| 6 | `select_archived_vault` | Select from archived vaults | Velg fra arkiverte hvelv |
| 7 | `archived_vault_indexed` | %1$d. archived vault | %1$d. arkivert hvelv |
| 8 | `archived_vault_unknown_date` | Encrypted vault with unknown date | Kryptert hvelv med ukjent dato |
| 9 | `archived_vault_invalid` | Invalid archive entry | Ugyldig arkivoppføring |
| 10 | `archived_vault_invalid_message` | Vault header not found at %1$s. You can delete this folder with a file manager. | Fant ikke hvelvheader i %1$s. Du kan slette mappen med en filbehandler. |
| 11 | `copy_path` | Copy path | Kopier sti |
| 12 | `faq_forgot_password_title` | I forgot my encrypted vault password, what can I do? | Jeg har glemt passordet til det krypterte hvelvet, hva kan jeg gjøre? |
| 13 | `faq_forgot_password_text` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — copying is not moving; the original stays in place.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. To create a new vault in the same location as the inaccessible vault, you can reset, export, or archive your current vault from Settings. You can also check the disk location of the folder containing your encrypted vault in Settings to delete or move your vault from there. Deletion cannot be undone. | 1. Lås opp med biometri.\n2. Kopier (eksporter) de krypterte dataene — kopiering er ikke flytting; originalen blir værende.\n3. Innstillinger → Arkiver det krypterte hvelvet og opprett et nytt.\n\nHvis biometri heller ikke kan låse opp, er hvelvet utilgjengelig. For å opprette et nytt hvelv på samme sted som det utilgjengelige hvelvet, kan du tilbakestille, eksportere eller arkivere det nåværende hvelvet fra Innstillinger. Du kan også se plasseringen på disken for mappen som inneholder det krypterte hvelvet i Innstillinger, for å slette eller flytte hvelvet derfra. Sletting kan ikke angres. |
| 14 | `vault_password_reminder_forgot_steps` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — this does not move the vault.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. You can archive the current vault and create a new one, copy the encrypted data for another device, or delete the vault folder at %1$s with a file manager (cannot be undone). | 1. Lås opp med biometri.\n2. Kopier de krypterte dataene.\n3. Innstillinger → Arkiver det krypterte hvelvet og opprett et nytt.\n\nHvis biometri ikke virker: arkiver, kopier eller slett mappen %1$s med en filbehandler. |

## Unarchive Strings (this revision)

Added to `values-nb-rNO/strings.xml`. Unarchive moves the vault back to its recorded original location; no swap, no password.

| # | Key | English | Norwegian Bokmål |
|--:|---|---|---|
| 1 | `unarchive_vault` | Unarchive vault | Ta ut av arkivet |
| 2 | `unarchive_vault_summary` | Moves the vault back to its location before archiving | Flytter hvelvet tilbake til plasseringen før arkivering |
| 3 | `unarchive_vault_confirm` | The vault will be moved back to its original location. No password is required. Continue? | Hvelvet flyttes tilbake til originalplasseringen. Ingen passord kreves. Fortsette? |
| 4 | `unarchive_vault_success` | The vault was moved back to its original location. | Hvelvet er flyttet tilbake. |
| 5 | `unarchive_vault_blocked` | Another vault is located where this vault used to be. Archive that vault first, then unarchive this one. | På hvelvets tidligere plassering ligger et annet hvelv. Arkiver det først, og ta deretter dette ut av arkivet. |
| 6 | `unarchive_vault_merge` | Combine data into one vault | Slå sammen data i ett hvelv |
| 7 | `unarchive_vault_merge_steps` | Unlock the archived vault with its password, export the files in decrypted form, then import them into the other vault. The existing conflict-handling modes apply. | Lås opp det arkiverte hvelvet med passord, eksporter filene dekryptert og importer dem i det andre hvelvet. |
| 8 | `archived_vault_activated` | The vault is open from the archive. Use Settings → Unarchive vault to move it back to its original location. | Hvelvet er åpnet fra arkivet. Bruk Innstillinger → Ta ut av arkivet. |

## Export Target Conflict Strings (this revision)

Added to `values-nb-rNO/strings.xml`. Export now targets `<picked>/Calypso Gallery/Secrets` and is blocked when the target holds a different vault.

| # | Key | English | Norwegian Bokmål |
|--:|---|---|---|
| 1 | `export_vault_different_vault` | The destination already contains a different encrypted vault. Export was cancelled to protect it. Choose an empty folder. | Målmappen inneholder allerede et annet kryptert hvelv. Eksporten ble avbrutt for å beskytte det. Velg en tom mappe. |
| 2 | `export_vault_unknown_content` | The destination contains encrypted files but no vault header. Export was cancelled to avoid mixing vaults. | Målmappen inneholder krypterte filer, men ingen hvelvheader. Eksporten ble avbrutt. |

## Existing Vault Time Recalculation (this revision)





Added `brute_force_time_value_device` and `brute_force_time_out_of_range` to `values-nb-rNO/strings.xml`. The Settings/vault-setup summary now shows the existing vault's real unlock time on the current device (measured on unlock, otherwise estimated from the portable `.vault` KDF cost), with a note when it exceeds the 10 s maximum, showing only the stored parameters when this device has no measurement yet.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_time_value_device` | %1$.1f s (on this device) | %1$.1f s (på denne enheten) | Value shown for an existing vault |
| 2 | `brute_force_time_out_of_range` | This time is above the selectable maximum (10 s). Tap to change it. | Denne tiden er over det valgbare maksimumet (10 s). Trykk for å endre den. | Shown when the real time exceeds 10 s |

## Silent identical-skip toast & Automatic mode date tie-break (this revision)

Added the `identical_files_skipped` plural and revised `date_tie_break_ask_info_message` in `values-nb-rNO/strings.xml`. Smart dialog and Automatic mode now report silently skipped, byte-identical files at the end of an operation with a short toast; identical files with different dates that were reviewed in the thumbnail conflict dialog are excluded. "Always ask" can no longer be selected in Automatic (Experimental) mode and falls back to keeping the existing file's date. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `identical_files_skipped` | one: "%d identical file skipped" / other: "%d identical files skipped" | one: "%d identisk fil hoppet over" / other: "%d identiske filer hoppet over" | Short end-of-operation toast in Smart/Automatic mode |
| 2 | `date_tie_break_ask_info_message` | Smart dialog and Automatic mode exist for one reason: to skip files whose content is already present, so you only see the files that really need your attention — same name, different content. That is exactly the case where comparing thumbnails can reveal bit-rot.\n\nIf you choose "Always ask" here, every identical file with a different date comes back to you as a conflict. In Smart dialog you will see two thumbnails of the very same picture, with nothing to verify, and you can decide there. Automatic (Experimental) mode never shows a dialog, so "Always ask" is not available there — selecting Automatic falls back to "Keep the existing file's date".\n\nUse this option only if you deliberately want to review every date difference, for example to fix a wrong date by hand.\n\nNote: when content is bit-identical, the EXIF capture date is identical too. A date difference means one side lost its EXIF data and fell back to the file modification date (the copy date). | Smart dialog og automatisk modus finnes av én grunn: å hoppe over filer hvis innhold allerede er til stede, slik at du bare ser filene som virkelig trenger din oppmerksomhet — samme navn, ulikt innhold. Det er nettopp i slike tilfeller at sammenligning av minibilder kan avdekke bit-forråtnelse.\n\nHvis du velger «Alltid spørre» her, vil hver identisk fil med en annen dato komme tilbake til deg som en konflikt. I Smart dialog ser du to minibilder av helt samme bilde, uten noe å verifisere, og kan bestemme der. Automatisk modus (eksperimentell) viser aldri en dialog, så «Alltid spørre» er ikke tilgjengelig der – når du velger Automatisk, falles det tilbake til «Behold datoen til den eksisterende filen».\n\nBruk dette alternativet bare hvis du bevisst vil gå gjennom hvert eneste datoforskjell, for eksempel for å rette en feil dato manuelt.\n\nMerk: når innholdet er bit-identisk, er EXIF-opptaksdatoen også identisk. En datoforskjell betyr at den ene siden mistet EXIF-dataene sine og falt tilbake til filens endringsdato (kopieringsdatoen). | Revised: "Always ask" unavailable in Automatic; falls back to keep-target date |

## New strings (biometric setup, device-owner check, archive size)

| Key | Translation |
|---|---|
| `vault_biometric_setup_continue` | Fortsett |
| `device_owner_verify_title` | Bekreft enhetsinnehaver |
| `device_owner_verify_subtitle` | Bekreft med biometri eller enhetens skjermlås for å fortsette. Hvelvpassordet er ikke nødvendig. |
| `archive_total_size_title` | Arkivlagring |
| `archive_total_size` | Samlet størrelse på arkiverte hvelv: %1$s |

## Weak password confirmation

| Key | Translation |
|---|---|
| `weak_password_warning_title` | Svakt passord |
| `weak_password_warning_message` | Dette passordet anses som svakt. Et lengre og mer komplekst passord anbefales for sikkerheten til hvelvet. Vil du fortsette likevel? |
| `weak_password_warning_continue` | Fortsett likevel |

## Minimalist Settings, Appearance Redesign & Recent Fork Strings (this revision)

| Key | English | Norwegian Bokmål |
|---|---|---|
| `appearance_title` | Appearance | Utseende |
| `search_settings` | Search settings | Søk i innstillinger |
| `license_tink_title` | Google Tink (streaming AEAD and HKDF cryptography) | Google Tink (strømmende AEAD- og HKDF-kryptografi) |
| `license_rustcrypto_argon2_title` | RustCrypto Argon2 (native Argon2id key derivation) | RustCrypto Argon2 (innebygd Argon2id-nøkkelutledning) |
| `license_material_icons_title` | Material Design Icons (UI icons) | Material Design Icons (grensesnittikoner) |
| `checking_password` | Checking password… | Kontrollerer passord… |
| `vault_same_password_title` | Same password | Samme passord |
| `vault_same_password_message` | The new password is identical to the current vault password. Please choose a different one. | Det nye passordet er likt det nåværende passordet for hvelvet. Velg et annet. |
| `brute_force_time_with_params` | %1$.1f s (%2$d MiB / %3$d rounds) | %1$.1f s (%2$d MiB / %3$d runder) |
| `brute_force_high_memory_warning` | Higher values use more memory. You may have trouble opening your vault on devices with 2 GB of RAM or less. If that happens, lower the unlock time in app settings and export the vault again. | Høyere verdier bruker mer minne. Du kan få problemer med å åpne hvelvet på enheter med 2 GB RAM eller mindre. Hvis dette skjer, senker du åpningstiden i appinnstillingene og eksporterer hvelvet på nytt. |
| `measuring_device_kdf_speed` | Measuring standard KDF speed on this device… | Måler standard KDF-hastighet på denne enheten… |
| `kdf_settings_updated_successfully` | Brute-Force resistance updated for encrypted vault | Motstand mot brute force oppdatert for det krypterte hvelvet |
| `appearance_automatic` | Automatic | Automatisk |
| `follow_system_theme` | Follow system theme | Følg systemtema |
| `follow_system_theme_summary` | Automatically switches between light and dark | Bytter automatisk mellom lyst og mørkt tema |
| `theme_midnight_blue` | Midnight Blue | Midnattsblå |
| `theme_warm_paper` | Warm Paper | Varmt papir |
| `theme_deep_forest` | Deep Forest | Dyp skog |
| `appearance_contrast_ok` | Good contrast · Text %1$.1f:1 · Button %2$.1f:1 | God kontrast · Tekst %1$.1f:1 · Knapp %2$.1f:1 |
| `appearance_backup_section` | Backup | Sikkerhetskopi |
| `backup_saved_themes_to_storage` | Back up saved themes to device storage | Sikkerhetskopier lagrede temaer til enhetslagring |
| `settings_group_general` | General | Generelt |
| `settings_group_folders_and_loading` | Folders and loading | Mapper og lasting |
| `settings_group_security` | Security | Sikkerhet |
| `settings_group_vault_management` | Vault management | Hvelvadministrasjon |
| `settings_group_playback` | Playback | Avspilling |
| `settings_group_gestures_and_tap` | Gestures and tap | Bevegelser og trykk |
| `settings_group_display_and_motion` | Display and motion | Visning og bevegelse |
| `settings_group_thumbnail_styles` | Thumbnail styles | Minibildestiler |
| `settings_group_general_behavior` | General behavior | Generell oppførsel |
| `settings_group_conflicts_and_crypto` | Conflicts and encryption rules | Konflikter og krypteringsregler |
| `settings_group_cleanup` | Cleanup | Opprydding |
| `settings_group_storage` | Storage | Lagring |
| `settings_group_settings_and_favorites` | Settings and favorites | Innstillinger og favoritter |
| `settings_group_vault_transfer` | Encrypted vault transfer | Overføring av kryptert hvelv |
| `settings_search_results` | Search results | Søkeresultater |
| `settings_no_search_results` | No matching settings found. | Fant ingen samsvarende innstillinger. |

## Active keys added since 2688360 (7 November) - added in this revision

The following strings were added after the base commit `2688360` (7 November) and are now documented here. English source: `values/strings.xml` (or the corresponding license/defaults resource). Target source: `values-nb-rNO/strings.xml`.

| # | Key (`name`) | English | nb-rNO (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `about_copyright_notice` | Copyright © Fossify Gallery contributors\nCopyright © 2026 Calypso Gallery contributors | *(translatable="false"; not localized)* | |
| 2 | `app_name` | Calypso Gallery | *(translatable="false"; not localized)* | |
| 3 | `auto_biometric_prompt_on_vault_return` | Automatically show biometric prompt when returning to app | Vis biometrisk bekreftelse automatisk når du går tilbake til appen | |
| 4 | `biometric_access_to_encrypted_vault` | Biometric access to encrypted vault | Biometrisk tilgang til kryptert hvelv | |
| 5 | `change_encrypted_vault_password` | Change encrypted vault password | Endre passord for kryptert hvelv | |
| 6 | `create_encrypted_vault` | Create or choose encrypted vault | Opprett eller velg kryptert hvelv | |
| 7 | `delete_auto_backup_confirm` | Delete device storage backups for the %1$s created while this setting was enabled? | Vil du slette sikkerhetskopiene på enhetslagringen for %1$s som ble opprettet mens denne innstillingen var aktiv? | |
| 8 | `delete_auto_backup_target_both` | favorites and virtual albums | favoritter og virtuelle album | |
| 9 | `delete_auto_backup_target_favorites` | favorites | favoritter | |
| 10 | `delete_auto_backup_target_virtual_albums` | virtual albums | virtuelle album | |
| 11 | `empty_encrypted_vault_warning` | The encrypted vault (Secrets) and all its files will be permanently deleted. Are you sure? | Det krypterte hvelvet (Secrets) og alle filene i det vil bli slettet permanent. Er du sikker? | |
| 12 | `encrypted_vault` | Encrypted vault | Kryptert hvelv | |
| 13 | `encrypted_vault_emptied` | Encrypted vault emptied | Kryptert hvelv tømt | |
| 14 | `enter_new_password` | Enter new password | Skriv inn nytt passord | |
| 15 | `enter_new_pin` | Enter new PIN | Skriv inn ny PIN | |
| 16 | `fast_large_duplicate_check_info_message` | Why this matters for large copy/move transfers:\n\nWhen copying or moving large files, such as gigabytes of videos, exact bit-by-bit checking must read both the source and destination files from start to finish whenever filenames and sizes match—taking minutes on fast storage or much longer on SD cards.\n\nHow Fast Check works:\n• Files under 8 MB are ALWAYS checked 100% bit-by-bit.\n• For files over 8 MB, the app compares file size plus five 256 KB blocks distributed across the start, 25%, 50%, 75%, and end of the file (1.25 MB total per side).\n• For a 50 GB archive of 50 MB–1 GB videos, this cuts disk reads by ~40× to ~800×.\n\nWhen to enable or disable:\n• Recommended ON: If most of your gallery consists of large files (&gt;8 MB), two intact, distinct files sharing the same name, exact byte size, and all 5 sampled regions is virtually impossible in practice.\n• Recommended OFF (no speedup): If your gallery consists mostly of photos or files under 8 MB, this setting provides no significant speed gain since files under 8 MB are always checked 100% bit-by-bit.\n• Encrypt, decrypt, and external USB vault sync operations always perform full bit-by-bit verification. | Hvorfor dette er viktig ved store kopierings-/flytteoverføringer:\n\nNår du kopierer eller flytter store filer, som gigabyte med videoer, må nøyaktig bit-for-bit-sjekk lese både kilde- og målfilen fra start til slutt hver gang filnavn og størrelser samsvarer—noe som tar minutter på rask lagring eller mye lenger på SD-kort.\n\nSlik fungerer rask sjekk:\n• Filer under 8 MB sjekkes ALLTID 100% bit-for-bit.\n• For filer over 8 MB sammenligner appen filstørrelse pluss fem 256 KB-blokker fordelt på start, 25%, 50%, 75% og slutt av filen (1,25 MB totalt per side).\n• For et 50 GB-arkiv med 50 MB–1 GB-videoer reduserer dette disklesing med ~40× til ~800×.\n\nNår den bør aktiveres eller deaktiveres:\n• Anbefalt PÅ: Hvis mesteparten av galleriet ditt består av store filer (&gt;8 MB), er det i praksis nærmest umulig at to intakte, ulike filer deler samme navn, nøyaktig bytestørrelse og alle 5 utvalgte områder.\n• Anbefalt AV (ingen hastighetsgevinst): Hvis galleriet ditt hovedsakelig består av bilder eller filer under 8 MB, gir denne innstillingen ingen merkbar hastighetsgevinst siden filer under 8 MB alltid sjekkes 100% bit-for-bit.\n• Synkronisering av eksternt USB-hvelv forblir alltid fullt Tink AEAD-autentisert. | |
| 21 | `license_fossify_commons_text` | GNU General Public License v3.0 — Copyright © Fossify Commons contributors. | *(translatable="false"; not localized)* | |
| 22 | `license_fossify_commons_title` | Fossify Commons | *(translatable="false"; not localized)* | |
| 23 | `license_fossify_commons_url` | https://github.com/FossifyOrg/Commons | *(translatable="false"; not localized)* | |
| 26 | `license_material_icons_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | |
| 27 | `license_material_icons_url` | https://github.com/google/material-design-icons | *(translatable="false"; not localized)* | |
| 28 | `license_rustcrypto_argon2_text` | Bundles Rust crates argon2 (0.6.0), zeroize (1.9.2), jni-sys (0.4.1), aes-gcm (0.11.1), aes (0.9.4), aead (0.6.1), ctr (0.10.1), ghash (0.6.0), polyval (0.7.3), hkdf (0.13.0), hmac (0.13.0), sha2 (0.11.3), blake2 (0.11.0), password-hash (0.6.1), phc (0.6.1), getrandom (0.4.3), cfg-if (1.0.5), and their crypto support crates (cipher, crypto-common, digest, block-buffer, cpufeatures, cmov, ctutils, hybrid-array, inout, typenum).\n\nCopyright (c) 2020-2024 RustCrypto Developers (argon2, zeroize)\nCopyright (c) jni-rs contributors (jni-sys: https://github.com/jni-rs/jni-sys)\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* |  |
| 29 | `license_rustcrypto_argon2_url` | https://github.com/RustCrypto/password-hashes | *(translatable="false"; not localized)* | |
| 30 | `license_tink_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* |  |
| 31 | `license_tink_url` | https://github.com/tink-crypto/tink-java | *(translatable="false"; not localized)* | |
| 34 | `no_virtual_albums_yet` | No virtual albums yet. Tap \"New album\" to create one. | Ingen virtuelle album ennå. Trykk på \"Nytt album\" for å opprette et. | |
| 35 | `password_changed_successfully` | Password changed successfully | Passordet er endret | |
| 36 | `refresh` | Refresh | Oppdater | |
| 37 | `repeat_new_password` | Repeat new password | Gjenta nytt passord | |
| 38 | `repeat_new_pin` | Repeat new PIN | Gjenta ny PIN | |
| 39 | `resume_op_copy` | Copy | Kopiering | |
| 40 | `resume_op_decrypt` | Decryption | Dekryptering | |
| 41 | `resume_op_encrypt` | Encryption | Kryptering | |
| 42 | `resume_op_move` | Move | Flytting | |
| 43 | `resume_operation_aborted_message` | %1$s operation was aborted. Already completed files were kept. | %1$s-operasjonen ble avbrutt. Filer som allerede var fullført ble beholdt. | |
| 44 | `resume_operation_interrupted_message` | %1$s operation was interrupted (%2$d remaining item(s)). No data was lost — do you want to continue? | %1$s-operasjonen ble avbrutt (%2$d gjenstående elementer). Ingen data gikk tapt – vil du fortsette? | |
| 45 | `search_virtual_albums` | Search virtual albums | Søk i virtuelle album | |
| 46 | `skip_delete_confirmation` | Always skip delete confirmation dialog | Hopp alltid over dialogen for bekreftelse av sletting | |
| 47 | `vault_no_recovery_warning` | Offline encryption is used. If you forget your password or PIN, there is no way to recover your vault. | Frakoblet kryptering brukes. Hvis du glemmer passordet eller PIN-koden, finnes det ingen måte å gjenopprette hvelvet på. | |
| 48 | `vault_not_created_prompt` | You haven\'t created a vault yet. Do you want to create a vault? | Du har ikke opprettet et hvelv ennå. Vil du opprette et hvelv? | |
| 49 | `waiting_for_free_space_or_storage` | Waiting for free space or destination storage… | Venter på ledig plass eller mållagring… | |

## Vault setup tutorial & PIN-dot preview notice (this revision)

Added the six strings introduced by the vault setup-tutorial and PIN-dot live-preview design updates (`dba5068f0`, `4ea5b1f8f`) to `values-nb-rNO/strings.xml`. English source: `values/strings.xml`. The `&lt;b&gt;…&lt;/b&gt;` emphasis in `vault_pull_tutorial_message` and the literal `10 %` in `pin_dots_notice_note` are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_pull_tutorial_title` | Your encrypted vault is ready | Det krypterte hvelvet ditt er klart | One-time tutorial shown after vault creation |
| 2 | `vault_pull_tutorial_message` | While at the top of the list on the main screen, &lt;b&gt;pull down from the top&lt;/b&gt; and hold until the lock icon settles, then release. | Når du er øverst i listen på hovedskjermen, &lt;b&gt;dra ned fra toppen&lt;/b&gt; og hold til låseikonet har stabilisert seg, og slipp deretter. | `&lt;b&gt;` emphasis preserved |
| 3 | `vault_pull_tutorial_note` | For your privacy, the vault never appears as a separate folder or icon on the home screen; it only opens with this gesture. | Av personvernhensyn vises aldri hvelvet som en egen mappe eller et ikon på hjemskjermen; det åpnes bare med denne bevegelsen. | Privacy note |
| 4 | `vault_pull_tutorial_confirm` | Got it | Forstått | Positive button |
| 5 | `pin_dots_notice_title` | Alternative PIN appearance | Alternativ PIN-visning | One-time preview dialog before enabling PIN dots |
| 6 | `pin_dots_notice_note` | Anyone seeing your screen can count the empty rings to tell your PIN length. This reduces the number of passwords to try by about 10%. If you find having your PIN length known acceptable from a security standpoint, you can use this view. | Alle som ser skjermen din kan telle de tomme sirklene for å finne PIN-lengden din. Dette reduserer antall passord som må prøves med omtrent 10 %. Hvis du anser det som akseptabelt fra et sikkerhetsperspektiv at PIN-lengden din er kjent, kan du bruke denne visningen. | `10 %` kept with Norwegian spacing |

## Filename toggle, album search hint & extra viewer actions (this revision)

Added the five strings introduced by the dynamic filename toggle, album search hint, and extra fullscreen viewer actions updates (`e79197d7f`) to `values-nb-rNO/strings.xml`. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_filenames` | Show filenames | Vis filnavn | Media-view overflow toggle label when filenames are hidden |
| 2 | `hide_filenames` | Hide filenames | Skjul filnavn | Media-view overflow toggle label when filenames are visible |
| 3 | `search_in_album` | Search in album | Søk i album | Album-view search hint |
| 4 | `show_extra_viewer_actions` | Show extra actions on fullscreen media | Vis ekstra handlinger på fullskjermsmedier | Settings switch label |
| 5 | `manage_extra_viewer_actions` | Manage extra actions | Administrer ekstra handlinger | Settings row label and extra-actions dialog title |

## Secure sharing — metadata sanitization (this revision)

Added the six strings for the new **Settings → Security → Secure sharing** three-mode setting. A sanitized temporary copy is shared; the original media file is never modified. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `settings_group_secure_sharing` | Secure sharing | Sikker deling | New eyebrow in the Security category |
| 2 | `settings_share_metadata_title` | Clear metadata before sharing | Fjern metadata før deling | Settings row label and radio dialog title |
| 3 | `share_metadata_off` | Off | Av | No sanitization |
| 4 | `share_metadata_location_only` | Location only | Kun plassering | Default mode: strips GPS tags |
| 5 | `share_metadata_all` | Comprehensive metadata | Omfattende metadata | Strips Make/Model/Software/DateTime/XMP too |
| 6 | `share_metadata_failed` | Sharing cancelled: could not create a clean copy. | Deling avbrutt: kunne ikke lage en ren kopi. | Shown when a clean copy cannot be made; sharing is aborted |

## File operation notifications (this revision)

Added the notification settings section (category heading, per-operation toggles, permission row and progress messages) introduced by the file-operation notification work to `values-nb-rNO/strings.xml`. Translated independently from the English source in `values/strings.xml`, matching the locale's existing terminology; the `…` ellipses are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `notifications_settings` | Notifications | Varsler | Settings category label |
| 2 | `settings_group_operation_notifications` | File operation notifications | Varsler om filoperasjoner | Settings subcategory eyebrow |
| 3 | `notifications_enabled` | Show operation progress | Vis fremdrift for operasjoner | Settings switch label |
| 4 | `notify_copy_move` | Copy and move | Kopier og flytt | Per-operation toggle label |
| 5 | `notify_crypto` | Encrypt and decrypt | Krypter og dekrypter | Per-operation toggle label |
| 6 | `notify_delete` | Delete and recycle bin | Slett og papirkurv | Per-operation toggle label |
| 7 | `notify_virtual_album` | Virtual album updates | Oppdateringer av virtuelle album | Per-operation toggle label |
| 8 | `notifications_info` | Android requires a persistent notification while a background file operation runs. Detailed progress is only shown after you leave the app — while you are inside it, the on-screen dialog is used instead. File names, paths and vault contents are never included in notifications. | Android krever en vedvarende varsel mens en filoperasjon kjører i bakgrunnen. Detaljert fremdrift vises bare etter at du har forlatt appen – mens du er i appen, brukes dialogboksen på skjermen i stedet. Filnavn, baner og innholdet i hvelvet tas aldri med i varsler. | Explanatory text below the settings group |
| 9 | `notification_permission_label` | Notification permission | Varslingstillatelse | Android notification permission label |
| 10 | `notification_permission_granted` | Granted | Gitt | Permission status / positive action |
| 11 | `notification_permission_request` | Tap to allow | Trykk for å tillate | Permission request hint |
| 12 | `file_operations_notifications` | File operations | Filoperasjoner | Notification channel / section title |
| 13 | `file_operation_copy_move` | Copying / moving files… | Kopierer / flytter filer… | Progress notification title; `…` preserved |
| 14 | `file_operation_crypto` | Encrypting / decrypting files… | Krypterer / dekrypterer filer… | Progress notification title; `…` preserved |
| 15 | `file_operation_delete` | Deleting files… | Sletter filer… | Progress notification title; `…` preserved |
| 16 | `file_operation_virtual_album` | Updating albums… | Oppdaterer album… | Progress notification title; `…` preserved |
| 17 | `file_operation_generic` | File operation in progress… | Filoperasjon pågår… | Fallback progress notification title |
| 18 | `checking_files_before_transfer` | Checking files before transfer… | Sjekker filer før overføring… | Pre-transfer verification progress |
| 19 | `checking_files_before_crypto` | Checking files before encryption… | Sjekker filer før kryptering… | Pre-encryption verification progress |
| 20 | `deleting_files_progress` | Deleting files… | Sletter filer… | Deletion progress status |

## Unlock-time security levels (this revision)

Added the four fork-only `brute_force_level_*` keys used by the themed unlock-time dial in Settings and first-time vault setup. The label follows the chosen unlock time: 0–2.5 s fast, 2.5–5 s balanced, 5–7.5 s high, 7.5–10 s maximum. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_level_fast` | Fast unlock | Rask opplåsing | 0–2.5 s |
| 2 | `brute_force_level_balanced` | Balanced security | Balansert sikkerhet | 2.5–5 s |
| 3 | `brute_force_level_high` | High security | Høy sikkerhet | 5–7.5 s |
| 4 | `brute_force_level_maximum` | Maximum protection | Maksimal beskyttelse | 7.5–10 s |

## Unlock-time level descriptions (this revision)

Added the four fork-only `brute_force_level_*_desc` keys shown under the themed unlock-time dial in Settings and first-time vault setup. The 0–2.5 s description is now `Hızlı kasa açılışı` / `Fast vault opening` (previously `Düşük KDF maliyeti`, which is no longer used). English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_level_fast_desc` | Fast vault opening | Rask opplåsing av hvelvet | 0–2.5 s |
| 2 | `brute_force_level_balanced_desc` | Recommended range | Anbefalt område | 2.5–5 s |
| 3 | `brute_force_level_high_desc` | More memory usage | Økt minnebruk | 5–7.5 s |
| 4 | `brute_force_level_maximum_desc` | Memory warning active | Minneadvarsel aktiv | 7.5–10 s |

## CLI bridge import strings (this revision)

The import flow now uses a per-vault bridge folder created by the app; the old "unified Secrets folder / export .vault" wording is replaced. Three keys were updated or added in `values-nb-rNO/strings.xml` (Norwegian Bokmål).

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `sync_vault_from_external` | Import encrypted media from CLI | Importer kryptert media fra CLI | Settings row label; kept unchanged in English |
| `sync_vault_select_source_prompt` | How Encrypted Media Import Works:\n\n1. Prepare on your phone:\nSettings → Prepare CLI bridge creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker.\n\n2. Encrypt on the computer:\nPut your photos and videos in To_Encrypt. On Windows and Linux the launcher transfers the bridge automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The CLI writes encrypted .bin files, album metadata and a pending_sync list into the bridge folder - never into your vault. Root files go to Default Secret Album; subfolders become encrypted albums.\n\n3. Merge into the active vault:\nTap this row in Settings. All pending files are imported into the vault that is currently active in the app. Identical files are skipped and same-name files with different content become name(1). The bridge is cleaned only after a completely successful import. | Slik fungerer import av krypterte medier:\n\n1. Forberedelse på telefonen:\nInnstillinger → Gjør CLI-bro klar oppretter en mappe under Calypso Gallery/CLI for det aktive hvelvet, med hvelvheaderen (vault) og en cli_bridge-markør.\n\n2. Kryptering på datamaskinen:\nLegg fotoene og videoene dine i To_Encrypt. På Windows og Linux overfører startprogrammet broen automatisk når du kjører run.bat / run.sh; på macOS kopierer du mappen med OpenMTP. CLI skriver krypterte .bin-filer, albummetadata og en pending_sync-liste inn i bromappen - aldri inn i hvelvet ditt. Filer i roten havner i Default Secret Album; undermapper blir krypterte album.\n\n3. Sammenslåing i det aktive hvelvet:\nTrykk på denne raden i Innstillinger. Alle ventende filer importeres i hvelvet som er aktivt i appen nå. Identiske filer hoppes over, og filer med samme navn men ulikt innhold blir til name(1). Broen ryddes bare etter en fullstendig vellykket import. | Rewritten for the bridge workflow; `\n` preserved in XML |
| `vault_sync_cli_busy` | The CLI is still writing to the bridge folder. Wait for it to finish, then try again. | CLI skriver fortsatt til bromappen. Vent til den er ferdig, og prøv igjen. | New key; shown when the selected bridge contains the busy marker |

## CLI bridge UX strings (this revision)

New fork-only strings for the bridge preparation, mode-aware deduplication (aligned with `conflictHandlingMode`), multi-bridge selection and stale marker recovery. The date comparison setting does not decide which bridge is used, but it still applies when files are imported into the vault.

| Key | English | Localized |
|---|---|---|
| `cli_bridge_prepare_label` | Prepare CLI bridge | Gjør CLI-bro klar |
| `cli_bridge_prepare_info_title` | CLI bridge | CLI-bro |
| `cli_bridge_prepare_info_message` | Creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker. On Windows and Linux the launcher transfers it automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The bridge is a transfer area only - it never stores encrypted media permanently. The date comparison setting does not decide which bridge is used; it still applies when files are imported into the vault. | Oppretter en mappe under Calypso Gallery/CLI for det aktive hvelvet, med hvelvheaderen (vault) og en cli_bridge-markør. På Windows og Linux overfører startprogrammet broen automatisk når du kjører run.bat / run.sh; på macOS kopierer du mappen med OpenMTP. Broen er kun et overføringsområde og lagrer ikke kryptert media permanent. Innstillingen for datosammenligning avgjør ikke hvilken bro som brukes; den gjelder fortsatt når filer importeres i hvelvet. |
| `cli_bridge_prepare_success` | CLI bridge ready: %1$s | CLI-broen er klar: %1$s |
| `cli_bridge_conflict_title` | CLI bridge already exists | CLI-broen finnes allerede |
| `cli_bridge_conflict_message` | A CLI bridge already exists for this vault. What should happen?\n\nThe date comparison setting does not decide which bridge is used; it still applies when files are imported into the vault. | Det finnes allerede en CLI-bro for dette hvelvet. Hva skal skje?\n\nInnstillingen for datosammenligning avgjør ikke hvilken bro som brukes; den gjelder fortsatt når filer importeres i hvelvet. |
| `cli_bridge_conflict_skip` | Skip | Hopp over |
| `cli_bridge_conflict_use_existing` | Use existing bridge | Bruk eksisterende bro |
| `cli_bridge_conflict_create_new` | Create new bridge | Opprett ny bro |
| `cli_bridge_selection_title` | Select CLI bridge | Velg CLI-bro |
| `cli_bridge_selection_warning` | Select the vault that is currently active in the app; otherwise the transfer will fail. | Velg hvelvet som er aktivt i appen nå; ellers vil importen mislykkes. |
| `vault_sync_stale_marker_title` | Unfinished write marker | Ufullstendig skrivemarkør |
| `vault_sync_stale_marker_message` | This bridge contains a write marker from %1$s. The CLI does not appear to be running. Remove the marker and continue the transfer? | Denne broen inneholder en skrivemarkør fra %1$s. CLI ser ikke ut til å kjøre. Fjerne markøren og fortsette importen? |
| `vault_sync_stale_marker_remove` | Remove and continue | Fjern og fortsett |
| `vault_sync_stale_marker_keep` | Keep it | Behold |

## Appearance preset theme strings (this revision)

Added the two new built-in Appearance preset theme names next to `theme_deep_forest` in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `theme_velvet_violet` | Velvet Violet | Fløyelsfiolett | Dark purple preset theme (`#0E0A18` bg, `#A78BFA` primary) |
| `theme_soft_coral` | Soft Coral | Myk korall | Light coral preset theme (`#FFF7F5` bg, `#C44047` primary) |

## Album decryption destination strings (this revision)

Added the 5 new fork-only album decryption destination keys and updated `decrypt_info_message` in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `confirm_decrypt_album` | Decrypt \"%s\"? | Dekryptere \"%s\"? | Confirmation dialog for decrypting a single encrypted album (`%s` = album name) |
| `confirm_decrypt_albums` | Decrypt %d selected albums? | Dekryptere %d valgte album? | Confirmation dialog for decrypting multiple encrypted albums (`%d` = count) |
| `decrypt_destination_label` | Destination: | Mål: | Short label above resolved destination path(s) |
| `decrypt_destination_to_be_selected` | Location to be selected | Plassering velges | Shown when no `.origin` is recorded or external storage is unmounted |
| `decrypt_to_other_location` | Other location | Annet sted | Concise neutral button to pick a custom destination |
| `decrypt_info_message` | Folder & File Structure:\n• When an encrypted album is decrypted, its files are restored to its original location with its current album name and the emptied vault container is removed from the encrypted vault.\n• If no original location was recorded or that storage is unavailable, or if you choose another location, the destination picker opens so you can choose where to extract it.\n• Individual decrypted files are restored with their original name and format to the selected destination folder.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new folder such as Album(1) or merge into the existing destination folder (configurable in Settings).\n• When merging, you can choose whether encrypted copies verified 100% bit-identical to the destination are removed from the vault or kept.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | Mappe- og filstruktur:\n• Når et kryptert album dekrypteres, gjenopprettes det til sin opprinnelige plassering med sitt nåværende albumnavn og fjernes fra det krypterte hvelvet.\n• Hvis ingen opprinnelig plassering ble registrert, lagringen er utilgjengelig, eller du velger et annet sted, åpnes målvelgeren slik at du kan velge hvor det skal pakkes ut.\n• Enkeltfiler som dekrypteres gjenopprettes med sitt opprinnelige navn og format til den valgte målmappen.\n\nHvis et album med samme navn allerede finnes:\n• Som standard spør appen om du vil opprette en ny mappe som Album(1) eller slå sammen med den eksisterende målmappen (kan konfigureres i Innstillinger).\n• Når du slår sammen, kan du velge om krypterte kopier som er bekreftet 100% bit-for-bit identiske med målet skal fjernes fra hvelvet eller beholdes.\n• Ulike filer med samme navn (f.eks. download.jpg) beholdes som download(1).jpg eller håndteres i henhold til innstillingen for konfliktløsning. | Updated (`formatted="false"` in XML); reflects automatic `.origin` restore vs. destination picker fallback |

## Included folder vault & restricted path guard (this revision)

Added `cannot_include_restricted_or_vault_folder` in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `cannot_include_restricted_or_vault_folder` | Encrypted vault folders, app system directories, and restricted Android folders cannot be included. | Krypterte hvelvmapper, appens systemkataloger og begrensede Android-mapper kan ikke inkluderes. | Toast shown when attempting to include a Cipher/vault system directory or restricted Android folder (`Android/data`, `Android/obb`) |

## File operation progress strings (this revision)

Added the 4 new fork-only progress dialog titles after `deleting_files_progress` in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `moving_to_recycle_bin_progress` | Moving to recycle bin… | Flytter til papirkurven… | Progress dialog title when moving media/albums to the recycle bin |
| `emptying_recycle_bin_progress` | Emptying recycle bin… | Tømmer papirkurven… | Progress dialog title while emptying normal or encrypted vault recycle bin |
| `restoring_files_progress` | Restoring files… | Gjenoppretter filer… | Progress dialog title while restoring files from normal or vault recycle bin |
| `updating_virtual_album_progress` | Updating virtual album… | Oppdaterer virtuelt album… | Progress dialog title when adding to or removing items from a virtual album |

## FAQ additions & forgot-password update (this revision)

Added 6 new FAQ strings and updated `faq_forgot_password_text` in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `faq_encrypt_hide_exclude_title` | What is the difference between encrypting, hiding, and excluding? | Hva er forskjellen mellom å kryptere, skjule og ekskludere? | FAQ title: Encrypting vs hiding vs excluding |
| `faq_encrypt_hide_exclude_text` | These three features serve very different levels of visibility and security:\n\n• Exclude: Hides a folder only inside Calypso Gallery. The files remain untouched and unencrypted on disk, so other gallery apps and file managers can still see them. You can revert this anytime in Settings → Manage Excluded Folders.\n\n• Hide (adding .nomedia): Creates an empty \".nomedia\" file in the folder (or marks individual items as hidden) so Android\'s media scanner (MediaStore) skips that folder and its subfolders. This hides it from other gallery apps as well, not just Calypso Gallery. However, files are NOT encrypted — anyone using a file manager, connecting the phone to a computer, or enabling \"Show hidden items\" can still view them. (On Android 11+, All Files access is required, and system folders like Camera, Screenshots, or Downloads may be restricted.)\n\n• Encrypt (Encrypted Vault): Encrypts both file contents and file/folder names into the vault using strong cryptography (Argon2id + AES-256-GCM / Tink streaming encryption), and optionally deletes the original unencrypted files. Without your vault password or biometrics, no other app, file manager, or computer can read the files or their names. True privacy and protection are only provided by encryption. | Disse tre funksjonene gir svært ulike nivåer av synlighet og sikkerhet:\n\n• Ekskludere: Skjuler en mappe bare inne i Calypso Gallery. Filene forblir urørte og ukrypterte på disken, slik at andre galleriapper og filbehandlere fortsatt kan se dem. Du kan når som helst angre dette under Innstillinger → Administrer ekskluderte mapper.\n\n• Skjule (legge til .nomedia): Oppretter en tom «.nomedia»-fil i mappen (eller merker enkeltobjekter som skjulte) slik at Androids medieskanner (MediaStore) hopper over mappen og undermappene. Da skjules den også i andre galleriapper, ikke bare Calypso Gallery. Filene krypteres IKKE — alle som bruker en filbehandler, kobler telefonen til en datamaskin eller slår på «Vis skjulte elementer» kan fortsatt lese dem. (På Android 11+ kreves tilgang til alle filer, og systemmapper som Kamera, Skjermbilder eller Nedlastinger kan være begrenset.)\n\n• Kryptere (Kryptert hvelv): Krypterer både filinnhold og fil-/mappenavn inn i hvelvet med sterk kryptografi (Argon2id + AES-256-GCM / Tink-strømkryptering), og sletter eventuelt de ukrypterte originalfilene. Uten hvelvpassordet eller biometri kan ingen annen app, filbehandler eller datamaskin lese filene eller navnene deres. Ekte personvern og beskyttelse oppnås bare med kryptering. | FAQ body: Detailed comparison of Exclude, Hide (.nomedia), and Encrypt |
| `faq_conflict_modes_title` | How do Standard dialog, Smart dialog, and Automatic modes work in File conflict & duplicate resolution? | Hvordan fungerer Standarddialog, Smartdialog og Automatisk modus i Filkonflikt og duplikatkontroll? | FAQ title: Standard dialog, Smart dialog, and Automatic conflict modes |
| `faq_conflict_modes_text` | Under Settings → File operations → File conflict & duplicate resolution, you can choose how same-name conflicts are handled during copy, move, encrypt, decrypt, and vault import:\n\n• Standard dialog (Default): Checks only the filename without comparing file contents, and asks Skip / Overwrite / Keep both on every conflict.\n\n• Smart dialog: Compares file sizes first, then performs a bit-by-bit content comparison in RAM (encrypted files are verified in memory without writing plaintext to disk). For large files of 8 MiB or more, fast sampling is used by comparing sampled 256 KiB blocks (such as head, middle, and tail) instead of reading the entire file. Identical files are skipped automatically; if the content differs, you get a side-by-side preview dialog to decide.\n\n• Automatic (Experimental): Uses the same bit-by-bit / fast-sampling check to skip identical duplicates automatically, and renames different-content files as name(1).ext without asking.\n\n• Date differences (\"When content matches, dates differ\"): Applies only to Smart dialog and Automatic mode (Standard dialog is unaffected). When two files are bit-identical but their capture or modification timestamps differ, this setting decides whether to keep the target date, take the incoming date, keep the oldest/newest, or ask (in Automatic mode, \"Always ask\" falls back to keeping the target file\'s date since no dialogs are shown).\n\n• Independent from \"Keep old last modified value\": The \"Keep old last modified value at file operations\" setting in File operations does not affect conflict detection or date-tie-break rules. That setting only controls whether the filesystem\'s last-modified timestamp is preserved on destination files created during normal copy, move, or restore operations. | Under Innstillinger → Filoperasjoner → Filkonflikt og duplikatkontroll kan du velge hvordan navnekonflikter håndteres ved kopiering, flytting, kryptering, dekryptering og hvelvimport:\n\n• Standarddialog (Standard): Sjekker bare filnavnet uten å sammenligne innholdet, og spør om Hopp over / Overskriv / Behold begge ved hver konflikt.\n\n• Smartdialog: Sammenligner først filstørrelsen og utfører deretter en bit-for-bit innholdssammenligning i RAM (krypterte filer kontrolleres i minnet uten å skrive klartekst til disk). For store filer på 8 MiB eller mer brukes hurtigskanning som sammenligner utvalgte 256 KiB-blokker (som start, midt og slutt) i stedet for hele filen. Identiske filer hoppes automatisk over; hvis innholdet er forskjellig, vises en dialog med side-ved-side-forhåndsvisning.\n\n• Automatisk (Eksperimentell): Bruker den samme bit-for-bit-/hurtigskanningen til å hoppe over identiske duplikater automatisk, og gir filer med ulikt innhold nytt navn som navn(1).ext uten å spørre.\n\n• Datoforskjeller («Når innholdet er likt, men datoene er ulike»): Gjelder bare Smartdialog og Automatisk modus (Standarddialog påvirkes ikke). Når to filer er bit-identiske men opptaks- eller endringsdatoen er ulik, bestemmer dette valget om måldatoen beholdes, innkommende dato brukes, eldste/nyeste beholdes eller om det skal spørres (i Automatisk modus faller «Spør alltid» tilbake til å beholde målfilens dato fordi ingen dialoger vises).\n\n• Uavhengig av «Behold gammel verdi for sist endret»: Innstillingen «Behold gammel verdi for sist endret ved filoperasjoner» under Filoperasjoner påvirker ikke konfliktdeteksjon eller datoregler. Den styrer bare om filsystemets sist-endret-tidsstempel bevares på målfiler som opprettes under vanlig kopiering, flytting eller gjenoppretting. | FAQ body: Bit-by-bit, 8 MiB fast sampling, date tie-break, and independence from keep_last_modified |
| `faq_cli_tool_title` | How does the desktop CLI tool work and why should I use it? | Hvordan fungerer skrivebordsverktøyet CLI og hvorfor bør jeg bruke det? | FAQ title: Desktop CLI tool |
| `faq_cli_tool_text` | The desktop CLI tool (calypso-cli) lets you encrypt files already on your computer — or files you download on your computer instead of your phone — and transfer them into your phone\'s encrypted vault without ever writing unencrypted (plaintext) copies to the phone\'s storage.\n\nWhy this matters: When you encrypt an unencrypted file directly on your phone, the original plaintext copy is expected to be securely deleted from storage afterward; however, due to the hardware behavior of flash storage (wear-leveling on UFS/eMMC), complete physical erasure of previously written plaintext data cannot be guaranteed. With the CLI tool, the media enters your phone only in encrypted form.\n\nSupported platforms & workflow (Windows, Linux, and macOS):\n1. On your phone, go to Settings → Prepare CLI bridge to create a bridge folder under Calypso Gallery/CLI for the active vault.\n2. On your computer, place your photos and videos in the To_Encrypt folder (subfolders become encrypted albums). On Windows and Linux, run.bat / run.sh transfers to the bridge automatically; on macOS, copy the bridge folder with OpenMTP. The CLI writes encrypted .bin files and a pending_sync list only to the bridge folder — never directly into your vault.\n3. On your phone, tap Settings → Import encrypted media from CLI. All pending files are merged into the active vault, and the bridge is cleaned after a completely successful import. | Skrivebordsverktøyet CLI (calypso-cli) lar deg kryptere filer som allerede ligger på datamaskinen — eller filer du laster ned på datamaskinen i stedet for telefonen — og overføre dem til telefonens krypterte hvelv uten at ukrypterte (klartekst) kopier noen gang skrives til telefonens lagring.\n\nHvorfor det er viktig: Når du krypterer en ukryptert fil direkte på telefonen, forventes det at den ukrypterte originalkopien slettes sikkert etterpå; på grunn av maskinvaren i flash-lagring (wear-leveling på UFS/eMMC) kan man likevel ikke garantere fullstendig fysisk sletting av tidligere skrevne klartekstdata. Med CLI-verktøyet kommer filene inn på telefonen kun i kryptert form helt fra starten.\n\nStøttede plattformer og flyt (Windows, Linux og macOS):\n1. På telefonen går du til Innstillinger → Klargjør CLI-bro for å opprette en bromappe under Calypso Gallery/CLI for det aktive hvelvet.\n2. På datamaskinen legger du bilder og videoer i mappen To_Encrypt (undermapper blir krypterte album). På Windows og Linux overfører run.bat / run.sh automatisk til broen; på macOS kopierer du bromappen med OpenMTP. CLI skriver krypterte .bin-filer og en pending_sync-liste bare til bromappen — aldri direkte inn i hvelvet.\n3. På telefonen trykker du Innstillinger → Importer kryptert media fra CLI. Alle ventende filer flettes inn i det aktive hvelvet, og broen ryddes etter en helt vellykket import. | FAQ body: calypso-cli workflow (Windows/Linux/macOS) and flash wear-leveling rationale |
| `faq_forgot_password_text` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — copying is not moving; the original stays in place.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. To create a new vault in the same location as the inaccessible vault, you can reset, export, or archive your current vault from Settings. You can also check the disk location of the folder containing your encrypted vault in Settings to delete or move your vault from there. Deletion cannot be undone. | 1. Lås opp med biometri.\n2. Kopier (eksporter) de krypterte dataene — kopiering er ikke flytting; originalen blir værende.\n3. Innstillinger → Arkiver det krypterte hvelvet og opprett et nytt.\n\nHvis biometri heller ikke kan låse opp, er hvelvet utilgjengelig. For å opprette et nytt hvelv på samme sted som det utilgjengelige hvelvet, kan du tilbakestille, eksportere eller arkivere det nåværende hvelvet fra Innstillinger. Du kan også se plasseringen på disken for mappen som inneholder det krypterte hvelvet i Innstillinger, for å slette eller flytte hvelvet derfra. Sletting kan ikke angres. | Updated FAQ body: Biometrics fallback, reset/export/archive, and Settings disk location guidance (no %1$s placeholder) |

## Media security & SVG toggle strings (this revision)

Added 4 new fork-only Media security & SVG toggle strings in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `media_security` | Media security | Mediesikkerhet | Eyebrow heading for the Media security card under Settings → Media viewer |
| `show_svg_files` | Show SVG files | Vis SVG-filer | Switch row label (default OFF) and confirmation dialog title |
| `show_svg_files_warning` | SVG is a document format, so it stays off by default. When enabled, SVG files are rendered statically in an isolated process with a memory-safe engine: text, scripts and external images are not loaded. Only enable this if you need to view SVG files. | SVG er et dokumentformat, så det er av som standard. Når det er aktivert, vises SVG-filer statisk i en isolert prosess med en minnesikker motor: tekst, skript og eksterne bilder lastes ikke inn. Aktiver dette bare hvis du trenger å vise SVG-filer. | Confirmation dialog body shown before enabling `show_svg_files` |
| `enable_svg_files` | Enable | Aktiver | Positive button in the confirmation dialog |


## Pure-Rust media decoder license titles (this revision)

Added 5 fork-only Third-party licenses title strings for `calypso-media` crates in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `license_rust_gif_title` | gif (GIF decoding) | gif (GIF-dekoding) | Third-party license title for Rust `gif` crate |
| `license_rust_png_title` | png (PNG & APNG decoding) | png (PNG- og APNG-dekoding) | Third-party license title for Rust `png` crate |
| `license_rust_image_webp_title` | image-webp (WebP & animated WebP decoding) | image-webp (WebP- og animert WebP-dekoding) | Third-party license title for Rust `image-webp` crate |
| `license_rust_jxl_oxide_title` | jxl (JPEG XL decoding) | jxl (JPEG XL-dekoding) | Third-party license title for Rust `jxl-oxide` crate |
| `license_rust_jni_sys_title` | jni-sys (Rust JNI bindings) | jni-sys (Rust JNI-bindinger) | Third-party license title for Rust `jni-sys` crate |

## PIN dots max-length notice (this revision)

Added 1 new fork-only PIN dots max-length notice string in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `pin_dots_max_length_notice` | This view is only available for PINs up to 12 digits. | Denne visningen er bare tilgjengelig for PIN-koder på opptil 12 siffer. | Notice dialog body shown when a user with a >12-digit PIN tries to enable `show_pin_dots` |

## Dual-bar crypto progress cleanup labels (this revision)

Added 2 new fork-only Dual-bar crypto progress cleanup label strings in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `wiping_source_files` | Securely wiping source files… | Sletter kildefiler sikkert… | Progress label shown while securely wiping plaintext source files after encryption |
| `deleting_encrypted_source_files` | Deleting encrypted source files… | Sletter krypterte kildefiler… | Progress label shown while deleting encrypted source files from the vault after decryption |
## Android 11+ .nomedia restriction explanation (this revision)

Added 5 new fork-only Android 11+ .nomedia restriction explanation entries (3 `<plurals>` with CLDR `one`/`other` forms + 2 `<string>`) in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `nomedia_blocked_title` (`one`) | Folder cannot be hidden with .nomedia | Mappen kan ikke skjules med .nomedia | Dialog title when `.nomedia` creation is blocked on Android 11+ (singular) |
| `nomedia_blocked_title` (`other`) | Folders cannot be hidden with .nomedia | Mapper kan ikke skjules med .nomedia | Dialog title when `.nomedia` creation is blocked on Android 11+ (plural) |
| `nomedia_blocked_description` (`one`) | Android 11+ system restrictions prevent creating .nomedia files in the storage root or top-level system folders. If you prefer, you can exclude the selected folder so it is hidden inside Calypso Gallery, or move its media into the Encrypted Vault to hide it from other apps as well. | Systembegrensninger i Android 11+ hindrer oppretting av .nomedia-filer i lagringsroten eller systemmapper på øverste nivå. Hvis du foretrekker det, kan du ekskludere den valgte mappen slik at den skjules inne i Calypso Gallery, eller flytte mediene inn i Kryptert hvelv for å skjule dem for andre apper også. | Dialog body explaining Android 11+ `.nomedia` restriction and offering Exclude or Encrypted Vault (singular) |
| `nomedia_blocked_description` (`other`) | Android 11+ system restrictions prevent creating .nomedia files in the storage root or top-level system folders. If you prefer, you can exclude the selected folders so they are hidden inside Calypso Gallery, or move their media into the Encrypted Vault to hide them from other apps as well. | Systembegrensninger i Android 11+ hindrer oppretting av .nomedia-filer i lagringsroten eller systemmapper på øverste nivå. Hvis du foretrekker det, kan du ekskludere de valgte mappene slik at de skjules inne i Calypso Gallery, eller flytte mediene inn i Kryptert hvelv for å skjule dem for andre apper også. | Dialog body explaining Android 11+ `.nomedia` restriction and offering Exclude or Encrypted Vault (plural) |
| `exclude_instead` | Exclude | Ekskluder | Positive/alternative action button to exclude the folder(s) instead |
| `nomedia_create_failed` | Could not hide the folder with .nomedia. | Kunne ikke skjule mappen med .nomedia. | Error toast/message when creating `.nomedia` fails |
| `folder_excluded` (`one`) | Folder excluded | Mappe ekskludert | Confirmation message when a folder is excluded (singular) |
| `folder_excluded` (`other`) | Folders excluded | Mapper ekskludert | Confirmation message when folders are excluded (plural) |

## Properties metadata removal (this revision)

Added 13 new fork-only Properties metadata removal strings (ADR 0013 Phase 1) in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `remove_metadata` | Remove metadata | Fjern metadata | Properties dialog neutral action button and choice dialog title |
| `remove_gps_metadata` | Remove GPS metadata | Fjern GPS-metadata | Scope option to remove GPS location metadata only |
| `remove_all_metadata` | Comprehensive metadata removal | Omfattende fjerning av metadata | Scope option to remove standard non-dimension and supported container metadata |
| `remove_gps_metadata_desc` | Removes location coordinates (EXIF & XMP GPS) while keeping camera details and capture date. | Fjerner posisjonskoordinater (EXIF- og XMP-GPS) mens kameradetaljer og opptaksdato beholdes. | Subtitle explaining GPS-only metadata removal for images |
| `remove_all_metadata_desc` | Removes EXIF, IPTC, XMP, comments, and video container metadata while keeping image quality and orientation. | Fjerner EXIF, IPTC, XMP, kommentarer og videokontainer-metadata mens bildekvalitet og orientering beholdes. | Subtitle explaining all-metadata removal for images and videos |
| `remove_metadata_video_all_note` | Video files are losslessly remuxed, which removes standard container metadata (location, device, and creation tags). | Videofiler remukses tapsfritt, noe som fjerner standard kontainer-metadata (posisjon, enhet og opprettelsesetiketter). | Explanation shown for video-only selections (lossless remux strips standard container metadata) |
| `remove_metadata_mixed_gps_note` | Applies to supported images only; videos and unsupported files will be skipped. | Gjelder kun støttede bilder; videoer og ustøttede filer hoppes over. | Subtitle shown on GPS-only option when mixed media is selected |
| `remove_metadata_confirm_title` | Remove metadata permanently? | Fjerne metadata permanent? | Confirmation dialog title before in-place metadata removal |
| `remove_metadata_confirm_message` | This modifies the original file in place and cannot be undone. | Dette endrer originalfilen direkte og kan ikke angres. | Confirmation dialog body warning that in-place removal cannot be undone |
| `remove_metadata_progress` | Removing metadata (%1$d/%2$d)… | Fjerner metadata (%1$d/%2$d)… | Progress dialog message during video or batch metadata removal |
| `remove_metadata_success` | Metadata removed | Metadata fjernet | Toast shown when metadata removal succeeds for all selected files |
| `remove_metadata_partial` | Updated: %1$d, skipped: %2$d, failed: %3$d | Oppdatert: %1$d, hoppet over: %2$d, mislyktes: %3$d | Toast shown when batch metadata removal has skipped or failed items |
| `remove_metadata_failed` | Could not remove metadata. | Kunne ikke fjerne metadata. | Toast shown when metadata removal fails |

## Sorting option string (this revision)

Documented 1 `fossify-commons` inherited UI string (`sort_numeric_parts`), which is already localized in `org.fossify:commons:7.1.3` (`res/values-nb-rNO/values-nb-rNO.xml`); no local override in `values-nb-rNO/strings.xml` was required.

| Key (`name`) | English (`fossify-commons`) | Norwegian Bokmål (`fossify-commons`) | Notes |
|---|---|---|---|
| `sort_numeric_parts` | Sort numeric parts by actual value | Sorter numeriske deler etter faktisk verdi | Inherited from `fossify-commons` (Sort dialog checkbox shown when sorting by Name or Path) |

## File conflict resolution option string (this revision)

Documented 1 `fossify-commons` inherited UI string (`keep_both`), which is already localized in `org.fossify:commons:7.1.3` (`res/values-nb-rNO/values-nb-rNO.xml`); no local override in `values-nb-rNO/strings.xml` was required.

| Key (`name`) | English (`fossify-commons`) | Norwegian Bokmål (`fossify-commons`) | Notes |
|---|---|---|---|
| `keep_both` | Keep both | Behold begge | Inherited from `fossify-commons` (Smart and standard file conflict dialogs "Keep both" radio option) |

## Encryption album picker thumbnails toggle (this revision)

Added 3 new fork-only Encryption album picker thumbnails toggle and notice strings in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | Vis minibilder for album ved kryptering | Encrypted vault settings switch (default OFF) controlling whether the album picker shown during file encryption displays album cover thumbnails |
| `encrypt_thumbnails_notice_title` | Album thumbnails view | Visning med albumminibilder | `VaultNoticeDialog` title shown before enabling `show_vault_album_thumbnails_when_encrypting` |
| `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | Når du krypterer filer fra det vanlige galleriet, vises forside-minibildene for de krypterte albumene dine på skjermen. Alle som ser skjermen din kan se forhåndsvisninger av de private albumene dine. | Shield-highlighted shoulder-surfing note in `VaultNoticeDialog` |

## Vault keyfile & post-reboot biometric policy (this revision)

Added 47 new fork-only ADR 0012 Phase 2+3 keys (1 post-reboot biometric policy key and 46 vault keyfile protection keys) in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `require_password_after_reboot` | Require credentials after device reboot | Krev legitimasjon etter omstart av enheten | Encrypted vault Settings switch requiring password (and keyfile if configured) on the first unlock after device reboot |
| `vault_keyfile_title` | Keyfile | Nøkkelfil | Section/row title for keyfile protection |
| `vault_keyfile_setup_title` | Keyfile protection | Nøkkelfilbeskyttelse | Header title for keyfile protection step/card |
| `vault_keyfile_loss_warning_title` | Permanent Data Loss Warning | Advarsel om permanent datatap | Warning dialog/banner title about losing the keyfile |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | Hvis nøkkelfilen slettes, mistes eller endres, kan du miste tilgangen til filene dine permanent. Sørg for å sikkerhetskopiere filen. | Warning explanation emphasizing permanent lockout if the keyfile is lost or modified |
| `vault_keyfile_create_title` | Create a new .keyx keyfile (Recommended) | Opprett en ny .keyx-nøkkelfil (Anbefalt) | Option to generate a new KeePass-compatible .keyx keyfile |
| `vault_keyfile_create_sub` | 256-bit random key. You choose where to save it. | Tilfeldig 256-bits nøkkel. Du velger hvor den skal lagres. | Subtitle explaining the generated .keyx format and Save As picker |
| `vault_keyfile_pick_title` | Choose an existing keyfile | Velg en eksisterende nøkkelfil | Option to select an existing file as keyfile |
| `vault_keyfile_pick_sub` | Pick from internal storage, microSD, USB OTG, or an external drive | Velg fra intern lagring, microSD, USB OTG eller ekstern disk | Subtitle explaining supported storage locations and 0-byte rejection |
| `vault_keyfile_remember_all` | Remember keyfile location | Husk plassering av nøkkelfil | Full label for toggle that saves the keyfile URI |
| `vault_keyfile_remember_short` | Remember location | Husk plassering | Compact label for toggle that saves the keyfile URI |
| `vault_keyfile_remember_security_note` | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | Hvis plasseringen lagres, slipper du å velge plasseringen til nøkkelfilen manuelt hver gang du åpner hvelvet, men andre vil kunne se at du bruker en nøkkelfil. Hold den av for å skjule den. | Security note explaining convenience and deniability trade-off of remembering keyfile location |
| `vault_keyfile_selected_title` | Keyfile selected | Nøkkelfil valgt | Status title shown once a keyfile is chosen |
| `vault_keyfile_selected_note_create` | This file will be used when creating the vault. | Denne filen vil bli brukt når hvelvet opprettes. | Note shown during vault creation when a keyfile is selected |
| `vault_keyfile_replace_create_title` | Create a new .keyx keyfile instead | Opprett en ny .keyx-nøkkelfil i stedet | Action to replace selection with a newly generated .keyx keyfile |
| `vault_keyfile_replace_pick_title` | Choose an existing file instead | Velg en eksisterende fil i stedet | Action to replace selection with an existing file |
| `vault_keyfile_replace_sub` | Replaces the current keyfile | Erstatter gjeldende nøkkelfil | Subtitle for keyfile replacement actions |
| `vault_keyfile_remove_title` | Remove keyfile | Fjern nøkkelfil | Action to remove keyfile protection |
| `vault_keyfile_remove_sub_create` | Vault will be protected by password/PIN only | Hvelvet vil bare være beskyttet med passord/PIN | Subtitle when removing keyfile during vault creation |
| `vault_keyfile_remove_sub_change` | Applied together with your new password. If you cancel, existing protection stays untouched | Brukes sammen med det nye passordet ditt. Hvis du avbryter, forblir eksisterende beskyttelse urørt | Subtitle when removing keyfile during password change |
| `vault_keyfile_remove_sub_settings` | If confirmed, the vault will open with password/PIN only | Hvis bekreftet, vil hvelvet bare åpnes med passord/PIN | Subtitle when removing keyfile in vault settings |
| `vault_keyfile_unlock_hint` | If your vault is protected with a keyfile, select the file. | Hvis hvelvet ditt er beskyttet med en nøkkelfil, velger du filen. | Helper hint on unlock dialog when vault uses a keyfile |
| `vault_keyfile_remembered_unreachable` | Saved keyfile could not be reached | Kunne ikke nå den lagrede nøkkelfilen | Error/notice shown when remembered keyfile URI is unavailable |
| `vault_wrong_password_or_keyfile` | Wrong password or keyfile | Feil passord eller nøkkelfil | Error message on unlock failure with password + keyfile |
| `vault_wrong_pin_or_keyfile` | Wrong PIN or keyfile | Feil PIN eller nøkkelfil | Error message on unlock failure with PIN + keyfile |
| `vault_keyfile_change_keep_title` | Keep current file (default) | Behold gjeldende fil (standard) | Default option in password-change flow to retain existing keyfile |
| `vault_keyfile_change_keep_sub` | The current keyfile will continue to be used with the new password | Gjeldende nøkkelfil vil fortsette å bli brukt med det nye passordet | Subtitle explaining current keyfile remains active with new password |
| `vault_keyfile_add_title` | Add keyfile | Legg til nøkkelfil | Action title when vault currently has no keyfile |
| `vault_keyfile_manage_title` | Keyfile management | Håndtering av nøkkelfil | Screen/dialog title for managing an existing keyfile |
| `vault_keyfile_verified_with_current` | Verified with current keyfile | Bekreftet med gjeldende nøkkelfil | Status confirming current keyfile verification succeeded |
| `vault_keyfile_remove_confirm_title` | Remove keyfile? | Fjerne nøkkelfil? | Confirmation dialog title before removing keyfile |
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | Hvelvet vil nå bare åpnes med passord/PIN. Etter denne endringen er nøkkelfilen ikke lenger nødvendig. Nøkkelfilen i seg selv slettes ikke; appen fjerner bare tilknytningen. | Confirmation dialog body before removing keyfile |
| `vault_keyfile_remove_confirm_action` | Remove | Fjern | Positive confirmation button for removing keyfile |
| `vault_keyfile_updated_success` | Vault keyfile setting updated | Nøkkelfilinnstilling for hvelv oppdatert | Toast/snackbar shown after updating vault keyfile setting |
| `vault_keyfile_forget_location_done` | Saved keyfile location forgotten | Lagret nøkkelfilplassering glemt | Confirmation message after clearing remembered keyfile URI |
| `vault_keyfile_biometric_bypass_note` | Biometric unlock does not ask for the keyfile. | Biometrisk opplåsing spør ikke etter nøkkelfilen. | Note explaining biometric unlock does not prompt for keyfile |
| `vault_keyfile_small_title` | Small file selected (%1$d bytes) | Liten fil valgt (%1$d byte) | Warning dialog title when selected file has low entropy/size (`%1$d` = byte count) |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | Denne filen er svært liten (%1$d byte) og inneholder kanskje ikke nok tilfeldighet. En forutsigbar nøkkelfil gir svak beskyttelse – spesielt når den brukes alene. Det anbefales å opprette en ny .keyx-fil for maksimal sikkerhet. | Warning body advising a new .keyx file for low-size file (`%1$d` = byte count) |
| `vault_keyfile_small_continue` | Continue anyway | Fortsett likevel | Button to proceed with the small file |
| `vault_keyfile_read_error_title` | Could not use keyfile | Kunne ikke bruke nøkkelfil | Error dialog title when selected keyfile cannot be used |
| `vault_keyfile_empty_file_body` | File is empty (0 bytes). It cannot be used as a keyfile. | Filen er tom (0 byte). Den kan ikke brukes som nøkkelfil. | Error body for 0-byte files |
| `vault_keyfile_parse_error_body` | Could not read file or invalid keyfile. Choose another file. | Kunne ikke lese filen eller ugyldig nøkkelfil. Velg en annen fil. | Error body when reading or parsing a keyfile fails |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | Nøkkelfil fjernet. Hvelvet vil nå bare åpnes med passord/PIN. | Notice after keyfile is removed during password change |
| `vault_keyfile_done` | Done | Ferdig | Completion button label in keyfile setup/management |
| `vault_keyfile_remember_note_toggle_desc` | Show or hide security note | Vis eller skjul sikkerhetsmerknad | Content description for security-note expand/collapse button |
| `vault_keyfile_change_footer_note` | Applied when new password is confirmed | Brukes når nytt passord bekreftes | Footer note in password-change keyfile panel |

## Vault keyfile hide-on-unlock toggle (this revision)

Added 3 new fork-only ADR 0012 Phase 3 keys in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was added alongside the English source in the same commits.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `vault_keyfile_hide_on_unlock` | Hide keyfile field on password entry screen | Skjul nøkkelfilfeltet på passordskjermen | Toggle label in the keyfile creation/add modal (shown only while no keyfile is present) hiding the keyfile field on the password entry screen |
| `vault_keyfile_hide_note` | Keeping this option off deters someone trying to open the encrypted vault by preventing them from telling whether a keyfile is used. If you turn this option on, the keyfile box will not appear on the password entry screen. If you accept that your not using a keyfile will be revealed, you can enable this option for a simpler appearance. | Å holde dette avskrudd avskrekker noen som prøver å åpne det krypterte hvelvet, fordi vedkommende ikke kan si om en nøkkelfil brukes. Hvis du slår dette på, vises ikke nøkkelfilfeltet på passordskjermen. Hvis du aksepterer at det avsløres at du ikke bruker en nøkkelfil, kan du aktivere dette for et enklere utseende. | Security note under the hide-keyfile toggle explaining that keeping it off deters anyone trying to open the vault from telling whether a keyfile is used |
| `vault_keyfile_apply` | Apply | Bruk | Footer Apply button label in the keyfile creation/add modal applying the deferred hide preference |

## Vault keyfile removal confirmation wording (this revision)

Updated 1 existing fork-only ADR 0012 Phase 3 key in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was updated alongside the English source in the same commit. The existing Section 2 / 47-row table row for this key carries the same updated wording.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | Hvelvet vil nå bare åpnes med passord/PIN. Etter denne endringen er nøkkelfilen ikke lenger nødvendig. Nøkkelfilen i seg selv slettes ikke; appen fjerner bare tilknytningen. | Confirmation dialog body before removing keyfile; clarifies the keyfile file itself is not deleted (the app only removes the association and has read-only access to picked files) |

## Vault keyfile FAQ (this revision)

Added 2 new fork-only FAQ keys in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was added alongside the English source in the same commit. The entry sits in the FAQ list right after the encrypt/hide/exclude entry.

| Key (`name`) | English (`values/strings.xml`) | Norwegian Bokmål (`values-nb-rNO/strings.xml`) | Notes |
|---|---|---|---|
| `faq_keyfile_security_title` | How can a keyfile make my vault more secure? | Hvordan kan en nøkkelfil gjøre hvelvet mitt sikrere? | FAQ question title explaining the security benefit of a keyfile |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | En nøkkelfil er en valgfri ekstra legitimasjon: den kan brukes sammen med passordet eller PIN-koden din, eller alene uten noen av dem. Opplåsing krever filen, pluss passordet eller PIN-koden din hvis du har satt en: når en nøkkelfil brukes, kan passordet også være tomt, og hvelvet er da bare beskyttet av nøkkelfilen. Appen kombinerer passordet ditt med filens innhold, så en feil eller manglende fil (eller et feil passord, hvis du har satt et) holder hvelvet låst. For å fjerne nøkkelfilen senere må passordet ditt være på minst 4 tegn. Filen i seg selv lagres aldri i hvelvet eller lastes opp noe sted.\n\nOpprette en nøkkelfil: En generert .keyx-fil med en tilfeldig 256-bit nøkkel anbefales. Du kan også velge en eksisterende fil. Bilder og dokumenter fungerer også, men forutsigbare filer gir svakere beskyttelse, og enhver redigering gjør dem ubrukelige. Å gi nytt navn til en fil er greit. Å endre innholdet er det ikke.\n\nSikreste oppsett: Oppbevar nøkkelfilen utenfor denne enheten, for eksempel på en ekstern disk eller USB-pinne, og koble den til bare når du låser opp. Hvis noen får tak i telefonen din og passordet ditt, trenger de fortsatt filen.\n• Oppbevar minst én sikkerhetskopi på et eget og trygt sted. En privat skykopi er grei hvis kontoen har et sterkt unikt passord og tofaktorautentisering.\n• Rediger eller lagre aldri nøkkelfilen på nytt. Én endret byte gjør den ubrukelig. Hvis nøkkelfilen går tapt eller endres, kan ikke hvelvet gjenopprettes, selv om du kjenner passordet.\n• Biometrisk opplåsing ber ikke om nøkkelfilen. Slå av biometri hvis filen må kreves hver gang.\n• Appen husker bare plasseringen av nøkkelfilen hvis du aktiverer \"Husk plassering av nøkkelfil\".\n• Appen registrerer ikke om hvelvet ditt bruker en nøkkelfil. Derfor vises alternativet for nøkkelfil på opplåsingsskjermen.\n• Du kan legge til, erstatte eller fjerne en nøkkelfil senere i Innstillinger. Du må først bekrefte den nåværende legitimasjonen din og nøkkelfilen. Å fjerne nøkkelfilen krever et passord på minst 4 tegn; å erstatte den gjør det ikke. | FAQ answer for the keyfile security entry. It covers how the keyfile works, why a generated .keyx file is recommended, the strongest setup, backup and editing warnings, biometric unlock, the remember-location opt-in, plausibility deniability, and managing the keyfile later in Settings |

## Vault keyfile-only & reminder credentials wording (Phase 3.5, this revision)

Added 4 new fork-only ADR 0012 Phase 3.5 keys (`vault_keyfile_only_warning_*`, `vault_keyfile_remove_requires_password_*`) and reworded 10 existing `vault_password_reminder_*` keys from password to credentials and updated `faq_keyfile_security_text` in `values-nb-rNO/strings.xml` (Norwegian Bokmal). English source: `values/strings.xml`. Turkish source: `values-tr/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_password_reminder` | Remind me to enter my credentials | Påminn meg om å skrive inn legitimasjonen min regelmessig | Settings row label for the periodic credential-entry reminder (reworded from password to credentials) |
| `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | Hvis du ikke åpner det krypterte hvelvet ved å skrive inn legitimasjonen din i denne perioden, minner vi deg på det. | Reminder interval explanation dialog (reworded to credentials) |
| `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | Vi sender deg jevnlige påminnelser slik at du ikke glemmer legitimasjonen din. Du kan slå dette av i Innstillinger → Kryptert hvelv → Påminn meg om å skrive inn legitimasjonen min regelmessig. | Setup note about periodic credential reminders (reworded to credentials) |
| `vault_password_reminder_due_title` | Do you still remember your vault credentials? | Husker du fortsatt legitimasjonen til hvelvet ditt? | Reminder due title (reworded to credentials) |
| `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | Du har ikke åpnet det krypterte hvelvet ved å skrive inn legitimasjonen din i denne perioden. Legitimasjonen din er den eneste måten å gjenopprette hvelvet på. | Reminder due message (reworded to credentials) |
| `vault_password_reminder_verify_action` | Verify my credentials | Bekreft legitimasjonen min | Reminder verify button (reworded to credentials) |
| `vault_password_reminder_verify_title` | Confirm your credentials | Bekreft legitimasjonen din | Verification screen title (reworded to credentials) |
| `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | Dette er ikke en opplåsing av hvelvet. Vi vil bare bekrefte at du fortsatt kjenner legitimasjonen din. | Verification screen message (reworded to credentials) |
| `vault_password_reminder_verified` | Credentials confirmed | Legitimasjonen er bekreftet | Verification success toast (reworded to credentials) |
| `vault_password_reminder_forgot_title` | Do not remember your credentials? | Husker du ikke legitimasjonen din? | Forgot-credentials recovery title (reworded to credentials) |
| `vault_keyfile_only_warning_title` | Continuing without a password | Fortsett uten passord | Empty-secret (keyfile-only) warning dialog title at vault creation/password change |
| `vault_keyfile_only_warning_body` | You are continuing without a password. The vault will be protected by the keyfile only. If the keyfile is lost or changed, the vault cannot be recovered. Do you still want to continue without a password? | Du fortsetter uten passord. Hvelvet vil bare være beskyttet av nøkkelfilen. Hvis nøkkelfilen går tapt eller endres, kan ikke hvelvet gjenopprettes. Vil du fortsette uten passord? | Empty-secret warning body: vault will be protected by the keyfile only; losing the keyfile makes it unrecoverable |
| `vault_keyfile_remove_requires_password_title` | Keyfile cannot be removed | Nøkkelfilen kan ikke fjernes | Keyfile removal refusal dialog title when the secret is shorter than 4 characters |
| `vault_keyfile_remove_requires_password_body` | To remove the keyfile, you need a password of at least 4 characters. Update your password to remove the keyfile. | For å fjerne nøkkelfilen trenger du et passord på minst 4 tegn. Oppdater passordet ditt for å fjerne nøkkelfilen. | Keyfile removal refusal body: at least 4 characters required to remove the keyfile; update the password first |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | En nøkkelfil er en valgfri ekstra legitimasjon: den kan brukes sammen med passordet eller PIN-koden din, eller alene uten noen av dem. Opplåsing krever filen, pluss passordet eller PIN-koden din hvis du har satt en: når en nøkkelfil brukes, kan passordet også være tomt, og hvelvet er da bare beskyttet av nøkkelfilen. Appen kombinerer passordet ditt med filens innhold, så en feil eller manglende fil (eller et feil passord, hvis du har satt et) holder hvelvet låst. For å fjerne nøkkelfilen senere må passordet ditt være på minst 4 tegn. Filen i seg selv lagres aldri i hvelvet eller lastes opp noe sted.\n\nOpprette en nøkkelfil: En generert .keyx-fil med en tilfeldig 256-bit nøkkel anbefales. Du kan også velge en eksisterende fil. Bilder og dokumenter fungerer også, men forutsigbare filer gir svakere beskyttelse, og enhver redigering gjør dem ubrukelige. Å gi nytt navn til en fil er greit. Å endre innholdet er det ikke.\n\nSikreste oppsett: Oppbevar nøkkelfilen utenfor denne enheten, for eksempel på en ekstern disk eller USB-pinne, og koble den til bare når du låser opp. Hvis noen får tak i telefonen din og passordet ditt, trenger de fortsatt filen.\n• Oppbevar minst én sikkerhetskopi på et eget og trygt sted. En privat skykopi er grei hvis kontoen har et sterkt unikt passord og tofaktorautentisering.\n• Rediger eller lagre aldri nøkkelfilen på nytt. Én endret byte gjør den ubrukelig. Hvis nøkkelfilen går tapt eller endres, kan ikke hvelvet gjenopprettes, selv om du kjenner passordet.\n• Biometrisk opplåsing ber ikke om nøkkelfilen. Slå av biometri hvis filen må kreves hver gang.\n• Appen husker bare plasseringen av nøkkelfilen hvis du aktiverer \"Husk plassering av nøkkelfil\".\n• Appen registrerer ikke om hvelvet ditt bruker en nøkkelfil. Derfor vises alternativet for nøkkelfil på opplåsingsskjermen.\n• Du kan legge til, erstatte eller fjerne en nøkkelfil senere i Innstillinger. Du må først bekrefte den nåværende legitimasjonen din og nøkkelfilen. Å fjerne nøkkelfilen krever et passord på minst 4 tegn; å erstatte den gjør det ikke. | Keyfile FAQ answer (opening and final bullet updated for keyfile-only vaults: a password is optional with a keyfile, but removal requires at least 4 characters) |

## Keyfile-only credentials wording correction (this revision)

Reworded 9 existing fork-only keys from password/second-factor wording to credentials in `values-nb-rNO/strings.xml` (Norwegian Bokmål). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was updated alongside the English source in the same commit. The existing table rows for these keys carry the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | Denne filen er svært liten (%1$d byte) og inneholder kanskje ikke nok tilfeldighet. En forutsigbar nøkkelfil gir svak beskyttelse – spesielt når den brukes alene. Det anbefales å opprette en ny .keyx-fil for maksimal sikkerhet. | Small-file warning shown only while configuring a keyfile: a predictable file gives weak protection, especially on its own (reworded; no longer framed as a second factor) |
| `vault_password_saved_title` | Have you saved your credentials? | Har du lagret legitimasjonen din? | Post-setup credentials-saved dialog title (reworded from password to credentials) |
| `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | Hvis du glemmer eller mister legitimasjonen din, mister du permanent tilgang til det krypterte hvelvet ditt. Sørg for at du har lagret den et sted før du fortsetter. Bruk av en passordbehandler anbefales. | Post-setup credentials-saved dialog message (reworded from password to credentials) |
| `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | Åpne hvelvet med fingeravtrykk eller ansikt i stedet for å skrive inn legitimasjonen din. Du trenger ikke å skrive den inn på nytt. | Biometric offer message: open the vault with fingerprint or face instead of entering credentials (reworded) |
| `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | Hvis du velger å logge inn med biometri, må du huske at du fortsatt må kjenne legitimasjonen din. | Biometric setup note: credentials are still needed after biometric enrollment (reworded) |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | Hvis nøkkelfilen slettes, mistes eller endres, kan du miste tilgangen til filene dine permanent. Sørg for å sikkerhetskopiere filen. | Keyfile loss warning body (no longer presupposes a known password) |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | Nøkkelfil fjernet. Hvelvet vil nå bare åpnes med passord/PIN. | Notice after keyfile removal during password change: vault now opens with password/PIN only (reworded) |
| `require_password_after_reboot` | Require credentials after device reboot | Krev legitimasjon etter omstart av enheten | Settings switch requiring credentials on the first unlock after device reboot (reworded from password to credentials) |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | En nøkkelfil er en valgfri ekstra legitimasjon: den kan brukes sammen med passordet eller PIN-koden din, eller alene uten noen av dem. Opplåsing krever filen, pluss passordet eller PIN-koden din hvis du har satt en: når en nøkkelfil brukes, kan passordet også være tomt, og hvelvet er da bare beskyttet av nøkkelfilen. Appen kombinerer passordet ditt med filens innhold, så en feil eller manglende fil (eller et feil passord, hvis du har satt et) holder hvelvet låst. For å fjerne nøkkelfilen senere må passordet ditt være på minst 4 tegn. Filen i seg selv lagres aldri i hvelvet eller lastes opp noe sted.\n\nOpprette en nøkkelfil: En generert .keyx-fil med en tilfeldig 256-bit nøkkel anbefales. Du kan også velge en eksisterende fil. Bilder og dokumenter fungerer også, men forutsigbare filer gir svakere beskyttelse, og enhver redigering gjør dem ubrukelige. Å gi nytt navn til en fil er greit. Å endre innholdet er det ikke.\n\nSikreste oppsett: Oppbevar nøkkelfilen utenfor denne enheten, for eksempel på en ekstern disk eller USB-pinne, og koble den til bare når du låser opp. Hvis noen får tak i telefonen din og passordet ditt, trenger de fortsatt filen.\n• Oppbevar minst én sikkerhetskopi på et eget og trygt sted. En privat skykopi er grei hvis kontoen har et sterkt unikt passord og tofaktorautentisering.\n• Rediger eller lagre aldri nøkkelfilen på nytt. Én endret byte gjør den ubrukelig. Hvis nøkkelfilen går tapt eller endres, kan ikke hvelvet gjenopprettes, selv om du kjenner passordet.\n• Biometrisk opplåsing ber ikke om nøkkelfilen. Slå av biometri hvis filen må kreves hver gang.\n• Appen husker bare plasseringen av nøkkelfilen hvis du aktiverer \"Husk plassering av nøkkelfil\".\n• Appen registrerer ikke om hvelvet ditt bruker en nøkkelfil. Derfor vises alternativet for nøkkelfil på opplåsingsskjermen.\n• Du kan legge til, erstatte eller fjerne en nøkkelfil senere i Innstillinger. Du må først bekrefte den nåværende legitimasjonen din og nøkkelfilen. Å fjerne nøkkelfilen krever et passord på minst 4 tegn; å erstatte den gjør det ikke. | Keyfile FAQ answer: a keyfile is an optional extra credential, usable alone or together with a password/PIN (opening sentence reworded; no longer framed as a second factor) |

## Share metadata info (this revision)

One fork-only key (`share_metadata_info_message`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the info icon in the 'Clear metadata before sharing' settings dialog. English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `share_metadata_info_message` | When this setting is on, Calypso Gallery shares a cleaned copy of the file and leaves your original untouched. The cleaned copy is written by rewriting the image container (or remuxing the video) without the selected metadata, keeping the pixels, dimensions, orientation and color profile. This works for JPG/JPEG, PNG and WebP images in both Location only and Comprehensive metadata modes. For MP4/MOV videos, the file is always losslessly remuxed, which removes standard container metadata (location, device, and creation tags) in both modes. Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW and others) cannot be rewritten safely, so they are shared exactly as they are. The temporary cleaned copy is deleted automatically once sharing is done. | Når denne innstillingen er på, deler Calypso Gallery en renset kopi av filen og lar originalen være urørt. Den rensede kopien lages ved å skrive bildebeholderen på nytt (eller ved å remukse videoen) uten de valgte metadataene, samtidig som piksler, dimensjoner, orientering og fargeprofil bevares. Dette fungerer for JPG/JPEG-, PNG- og WebP-bilder i både «Kun posisjon»- og «Omfattende metadata»-modus. MP4/MOV-videoer remukses alltid tapsfritt i begge modusene, noe som fjerner standard kontainer-metadata (posisjon, enhet og opprettelsesetiketter). Andre formater (GIF, HEIC, AVIF, JPEG XL, SVG, RAW med flere) kan ikke skrives sikkert på nytt, så de deles nøyaktig som de er. Den midlertidige rensede kopien slettes automatisk når delingen er ferdig. | Info-icon dialog for the Clear metadata before sharing setting: explains the cleaned-copy mechanism (original untouched, temp copy deleted after sharing), that JPG/JPEG, PNG and WebP images support both modes, that MP4/MOV videos are always losslessly remuxed (removing standard container metadata in both modes), and that other formats share as-is |

## App-lock timing, source cleanup, Date Taken FAQ, and English-only entries (this revision)

Four translatable keys (`app_lock_mode_label`, `app_lock_mode_cold_start`, `app_lock_mode_every_entry`, `cleaning_up_source_files`) were localized in all 9 blind-test locales. `faq_12_text` was already localized in every locale but was missing from most of these lists; it is included here for parity. The remaining rows are `translatable="false"` entries (the `avif` format label and license-list texts/URLs/titles) that intentionally stay English-only in every locale; they are listed here so the comparison is complete. The `share_metadata_failed` row in the Secure sharing section above was also corrected: its key cell had been overwritten with the English text and the localized texts still described the previous storage-full wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `app_lock_mode_label` | Lock timing | Tidspunkt for låsing | Settings dialog title for app lock timing |
| `app_lock_mode_cold_start` | Only on app start | Bare ved appstart | App lock mode option: lock only when the app is started |
| `app_lock_mode_every_entry` | On every entry | Hver gang appen åpnes | App lock mode option: lock on every entry into the app |
| `cleaning_up_source_files` | Cleaning up source files… | Rydder opp i kildefiler… | Progress text while original source files are cleaned up after a vault operation |
| `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | Opptaksdatoen leses fra bildets EXIF-data. Filer som er kopiert fra andre steder kan miste den (noen apper, f.eks. chat-apper, fjerner EXIF); da faller sorteringen tilbake til filens endringsdato (kopidato). Calypso Gallery gjenoppretter opptaksdatoen automatisk etter kopiering, flytting og redigering i appen. Hvis en fil fortsatt sorteres etter kopidatoen, mangler EXIF-opptaksdatoen og kan ikke gjenopprettes av galleriet. | FAQ answer about Date Taken sorting (already localized; listed here for parity across all reports) |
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
| `pin_dots_empty_pin_notice` | PIN dots need a PIN of at least 1 digit. Your vault currently opens with a keyfile only, so there is no PIN length to show. | PIN-prikker krever en PIN på minst 1 siffer. Hvelvet ditt åpnes for øyeblikket bare med en nøkkelfil; det finnes ingen PIN-lengde å vise. | Shown instead of silently leaving PIN dots off when enabling it after authenticating with an empty secret (keyfile-only vault); the toggle row stays visible so the 0 length is not disclosed by its disappearance |

## Vault keyfile pick-title wording (this revision)

Updated 1 existing fork-only ADR 0012 Phase 3 key (`vault_keyfile_pick_title`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`. The existing table row for this key carries the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_pick_title` | Choose an existing keyfile | Velg en eksisterende nøkkelfil | Option to select an existing file as keyfile (creation/add and unlock modals) |

## Encrypt confirmation — delete-empty-folder checkbox (this revision)

Two fork-only keys (`encrypt_delete_empty_folder_checkbox`, `encrypt_delete_empty_folder_note`) were added across the audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the confirmation-dialog checkbox that deletes the source folder after encryption when it becomes empty. English source: `values/strings.xml` (`values/strings.xml:385`).

| Key | English | Localized | Description |
|---|---|---|---|
| `encrypt_delete_empty_folder_checkbox` | Delete source folder if it becomes empty | Slett kildefolderen hvis den blir tom | Checkbox on the encrypt confirmation dialog; shown when the source folder would become empty after encryption |
| `encrypt_delete_empty_folder_note` | Only deletes the folder if no non-media files, skipped items, or subfolders remain. Default comes from File operations settings. | Sletter bare folderen hvis ingen ikke-mediefiler, hoppede elementer eller undermapper gjenstår. Standardverdien kommer fra innstillingene for filoperasjoner. | Explanatory note under the checkbox |

## Post-reboot credential gate wording — device disambiguation (this revision)

One existing fork-only ADR 0012 Phase 2 key (`require_password_after_reboot`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) to name the device explicitly, so the settings switch cannot be read as asking for credentials after the app restarts (it applies on the first unlock after a device reboot). The resource key name is unchanged; only the displayed label changed.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `require_password_after_reboot` | Require credentials after device reboot | Krev legitimasjon etter omstart av enheten | Settings switch requiring credentials on the first unlock after device reboot (device now named explicitly; previously "Require credentials after reboot") |

Each `<lang>_translation_comparison.md` ends with a `## Post-reboot credential gate wording — device disambiguation (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart, and the existing table rows for this key carry the same updated wording.

## Vault disconnect & management wording (this revision)

Added 4 new fork-only keys (`disconnect_encrypted_vault`, `disconnect_encrypted_vault_action`, `disconnect_encrypted_vault_confirm`, `encrypted_vault_disconnected`) and updated 2 existing fork-only keys (`create_encrypted_vault`, `empty_encrypted_vault`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`. The existing table rows for `create_encrypted_vault` and `empty_encrypted_vault` carry the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `create_encrypted_vault` | Create or choose encrypted vault | Opprett eller velg kryptert hvelv | Vault setup row shown when no active vault is connected |
| `empty_encrypted_vault` | Delete encrypted vault | Slett kryptert hvelv | Destructive vault deletion row in Vault management |
| `disconnect_encrypted_vault` | Disconnect encrypted vault | Koble fra kryptert hvelv | Non-destructive row in Vault management to turn off the active vault |
| `disconnect_encrypted_vault_action` | Disconnect | Koble fra | Positive confirmation button in the disconnect dialog |
| `disconnect_encrypted_vault_confirm` | Your encrypted files will stay intact on disk and will not be deleted or decrypted. The app will hide the vault and behave as a normal gallery until you reconnect it via Settings → Create or choose encrypted vault. | De krypterte filene dine forblir urørt på disken og blir verken slettet eller dekryptert. Appen skjuler hvelvet og fungerer som et vanlig galleri til du kobler det til igjen via Innstillinger → Opprett eller velg kryptert hvelv. | Confirmation dialog body explaining that files stay intact on disk |
| `encrypted_vault_disconnected` | Encrypted vault disconnected | Kryptert hvelv koblet fra | Toast confirmation after disconnecting the active vault |
## Same-keyfile replacement guard & remember-location note (this revision)

Added 2 new fork-only keys (ault_keyfile_same_file_title, ault_keyfile_same_file_body) across all 11 audited locales (alues/, alues-tr/, and the 9 blind-test locales). English source: alues/strings.xml.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| ault_keyfile_same_file_title | Same keyfile selected | Samme nøkkelfil valgt | Notice dialog title when replacement pick matches the current keyfile |
| ault_keyfile_same_file_body | This file matches your current keyfile. Choose a different file to replace it. | Denne filen samsvarer med den nåværende nøkkelfilen din. Velg en annen fil for å erstatte den. | Notice dialog body instructing the user to pick a different file |
| `vault_keyfile_remember_security_note` | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | Hvis plasseringen lagres, slipper du å velge plasseringen til nøkkelfilen manuelt hver gang du åpner hvelvet, men andre vil kunne se at du bruker en nøkkelfil. Hold den av for å skjule den. | Security note explaining convenience and deniability trade-off of remembering keyfile location |


## Vault background & timeout FAQ (this revision)

Added 2 new fork-only FAQ keys (`faq_vault_timeout_title`, `faq_vault_timeout_text`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `faq_vault_timeout_title` | What happens if I switch apps or turn off the screen while inside the Encrypted Vault? | Hva skjer hvis jeg bytter app eller slår av skjermen mens jeg er i det krypterte hvelvet? | FAQ question title explaining vault backgrounding, screen-off, and 30-minute expiry behavior |
| `faq_vault_timeout_text` | Whenever you leave the app or turn off the screen while inside the Encrypted Vault, the encryption keys and viewing caches are wiped from memory immediately. (If a vault file operation is actively running, only the keys needed to finish that transfer stay in memory until it completes, while viewing caches are still cleared right away.)\n\n• Returning within 30 minutes: After unlocking on the full-screen lock gate with your password, PIN, or biometrics, you can continue right where you left off.\n\n• Returning after more than 30 minutes (or after the system stops the background process): For security and privacy, the vault session closes completely and takes you straight back to the normal gallery home screen without even showing a vault unlock screen. You can open the Encrypted Vault again from the normal gallery whenever you need it. | Når du forlater appen eller slår av skjermen mens du er inne i det krypterte hvelvet, slettes krypteringsnøklene og visningshurtigbufferne fra minnet umiddelbart. (Hvis en filoperasjon i hvelvet pågår, beholdes bare nøklene som trengs til overføringen er ferdig, men visningshurtigbuffere tømmes fortsatt med en gang.)\n\n• Hvis du kommer tilbake innen 30 minutter: Etter at du har låst opp fullskjermsperren med passord, PIN eller biometri, kan du fortsette akkurat der du slapp.\n\n• Hvis du kommer tilbake etter mer enn 30 minutter (eller etter at systemet avsluttet bakgrunnsprosessen): Av hensyn til sikkerhet og personvern avsluttes hvelvøkten helt, og du sendes rett tilbake til startskjermen i det vanlige galleriet uten at opplåsingsskjermen for hvelvet vises. Du kan åpne det krypterte hvelvet på nytt fra det vanlige galleriet når du trenger det. | FAQ answer covering immediate RAM wipe, 30-minute lock-gate resume, and >30-minute/process-death redirect to the normal gallery |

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
| `operation_in_progress_warning` | Another file operation is already running. Wait for it to finish before starting a new copy, move, delete, restore, encrypt or decrypt operation. | En annen filoperasjon pågår allerede. Vent til den er ferdig før du starter en ny kopi-, flytt-, slette-, gjenopprettings-, krypterings- eller dekrypteringsoperasjon. | Busy dialog text shown when an operation is rejected because another foreground file operation owns the registry. |

## Device-owner prompt wording (this revision)

One existing fork-only key (`device_owner_verify_subtitle`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) so the device-owner prompt does not imply a PIN-only lock screen. Device-owner verification now accepts weak or strong biometrics plus the device credential on every API level; Android's system prompt adapts to the configured PIN, pattern, or alphanumeric password. Vault biometric unlock and enrollment remain strong-biometric-only. The existing table row for this key carries the updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `device_owner_verify_subtitle` | Confirm with your biometric or device screen lock to continue. The vault password is not required. | Bekreft med biometri eller enhetens skjermlås for å fortsette. Hvelvpassordet er ikke nødvendig. | Device-owner confirmation prompt subtitle shown before archive/unarchive, export, disconnect, vault switch, global screenshot disable, and vault biometric disable |

## Device-owner screen-lock button (this revision)

One new fork-only key (`device_owner_use_screen_lock`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). Device-owner verification is now two-stage: an available weak (Class 2) or strong biometric is offered first with a biometric-only prompt whose negative button carries this label; the device credential (PIN, pattern, or alphanumeric password) is shown only as the fallback. This prevents the combined prompt from going straight to the credential and skipping an enrolled weak face. Back/cancel aborts without falling back. Vault biometric unlock and enrollment remain strong-biometric-only.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `device_owner_use_screen_lock` | Use device screen lock | Bruk enhetens skjermlås | Negative button on the biometric-only device-owner prompt; choosing it falls back to the device screen lock (PIN, pattern, or password) |


## Share preparation progress (this revision)

Three new fork-only keys (`share_preparing_title`, `share_preparing_single`, `share_preparing_progress`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the cancelable share-preparation progress dialog. English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `share_preparing_title` | Preparing to share | Forbereder deling | Title of the cancelable share-preparation progress dialog |
| `share_preparing_single` | Preparing media… | Forbereder medie… | Progress status text for a single image or video being sanitized before sharing |
| `share_preparing_progress` | Preparing (%1$d/%2$d)… | Forbereder (%1$d/%2$d)… | Progress status text showing current/total items during a multi-file share sanitization |


## Metadata removal FAQ (this revision)

Two new fork-only FAQ keys (`faq_metadata_removal_title`, `faq_metadata_removal_text`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `faq_metadata_removal_title` | How does metadata removal work? | Hvordan fungerer fjerning av metadata? | FAQ question title explaining how metadata removal works across Settings and Properties |
| `faq_metadata_removal_text` | Calypso Gallery offers two separate ways to remove metadata:\n\n• Settings → Clear metadata before sharing: Creates a cleaned temporary copy and leaves your original file untouched. If cleaning fails or you cancel, sharing is stopped and any incomplete temporary copy is deleted. For slower jobs, a cancelable progress dialog appears after 250 ms.\n• Properties → Remove metadata: Modifies the original file in place permanently and cannot be undone.\n\nSupported formats:\n• Images (JPG/JPEG, PNG, WebP): The container is rewritten while preserving pixels, dimensions, orientation, and color profile.\n• Videos (MP4/MOV): Losslessly remuxed while preserving video/audio quality and orientation.\n• Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV, and others) cannot be rewritten safely, so they are shared as-is when sharing and skipped in Properties.\n\nLocation only vs Comprehensive metadata:\n• For images, Location only removes GPS tags (EXIF and XMP GPS) while keeping camera details and capture date. Comprehensive metadata removes standard non-dimension EXIF, IPTC, XMP, and supported container metadata, and anonymizes the shared filename. Dimensions, orientation, color profile, trailing data (such as Motion Photo payloads), or encoded stream metadata (such as video SEI) may remain.\n• For videos, remuxing removes standard container metadata (location, device, and creation tags). When sharing, Location only still remuxes MP4/MOV videos so GPS coordinates are never leaked (keeping the original base name with a random suffix). In Properties, removing GPS only skips videos so your original file's capture date and device details are not permanently erased.\n\nTemporary share copies & 10-minute cache:\n• Cleaned share copies are stored under Pictures/Calypso/Shared (images) and Movies/Calypso/Shared (videos), hidden from galleries with a .nomedia marker, and deleted automatically after 30 minutes.\n• Re-sharing the exact same unmodified file in the same mode within 10 minutes reuses the existing verified copy so large videos are not remuxed twice (leaving at least 20 minutes before cleanup, and reusing the same temporary random filename suffix during that window). | Calypso Gallery tilbyr to separate måter å fjerne metadata på:\n\n• Innstillinger → Fjern metadata før deling: Lager en renset midlertidig kopi og lar originalfilen være urørt. Hvis rensingen mislykkes eller du avbryter, stoppes delingen og den ufullstendige kopien slettes. For tregere oppgaver vises en avbrytbar fremdriftsdialog etter 250 ms.\n• Egenskaper → Fjern metadata: Endrer originalfilen permanent på stedet og kan ikke angres.\n\nStøttede formater:\n• Bilder (JPG/JPEG, PNG, WebP): Beholderen skrives på nytt mens piksler, dimensjoner, orientering og fargeprofil bevares.\n• Videoer (MP4/MOV): Remukses tapsfritt mens video-/lydkvalitet og orientering bevares.\n• Andre formater (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV m.fl.) kan ikke skrives sikkert på nytt, så de deles som de er og hoppes over i Egenskaper.\n\nKun posisjon vs. Omfattende metadata:\n• For bilder fjerner Kun posisjon GPS-tagger (EXIF og XMP GPS) og beholder kameradetaljer og opptaksdato. Omfattende metadata fjerner standard ikke-dimensjonsbasert EXIF, IPTC, XMP og støttede kontainer-metadata, og anonymiserer det delte filnavnet. Dimensjoner, orientering, fargeprofil, etterfølgende data (som Motion Photo) eller kodede strømmetadata (som video-SEI) kan bli værende.\n• For videoer fjerner remuksing standard kontainer-metadata (posisjon, enhet og opprettelse). Ved deling remukses derfor MP4/MOV-videoer også i Kun posisjon-modus for å unngå GPS-lekkasje (basisnavnet beholdes med et tilfeldig suffiks). I Egenskaper hopper Kun GPS over videoer slik at originalfilens opptaksdato og enhetsdetaljer ikke slettes permanent.\n\nMidlertidige delingskopier og 10-minutters buffer:\n• Rensede kopier lagres under Pictures/Calypso/Shared (bilder) og Movies/Calypso/Shared (videoer), skjult med en .nomedia-fil, og slettes automatisk etter 30 minutter.\n• Hvis du deler nøyaktig samme uendrede fil i samme modus innen 10 minutter, gjenbrukes den verifiserte kopien slik at store videoer ikke remukses to ganger (minst 20 minutter gjenstår før sletting, og samme midlertidige tilfeldige suffiks brukes i dette tidsrommet). | FAQ answer covering temp copy vs in-place removal, supported formats, video Location-only exception, 250 ms debounced dialog, 30-min cleanup, and 10-min cache |
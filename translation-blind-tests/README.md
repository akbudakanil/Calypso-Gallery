# Translation Blind Tests

This directory stores translation audit and blind-review comparison reports for **Calypso Gallery**. Each target language has its own dedicated subfolder so that string audits, terminology notes, and 1-to-1 English comparison tables remain cleanly organized and easy to maintain.

> [!NOTE]
> **Notes — Translation Requests & Feedback:**  
> For strings inherited from Fossify Gallery, please contribute fixes through [Fossify on Hosted Weblate](https://hosted.weblate.org/projects/fossify/gallery) or report them on the [upstream issue tracker](https://github.com/FossifyOrg/Gallery/issues); those changes flow back into this fork with upstream updates. Use this project's [GitHub Issues](https://github.com/akbudakanil/Calypso-Gallery/issues) only for strings unique to Calypso Gallery, or to request a full audit/support for a new language.

## Directory Structure

```text
translation-blind-tests/
├── README.md
├── az/
│   └── az_translation_comparison.md
├── de/
│   └── de_translation_comparison.md
├── es/
│   ├── b+es+419_translation_comparison.md
│   ├── es_translation_comparison.md
│   └── es-rUS_translation_comparison.md
├── ja/
│   └── ja_translation_comparison.md
├── no/
│   ├── nb-rNO_translation_comparison.md
│   └── nn_translation_comparison.md
└── zh-rTW/
    └── zh-rTW_translation_comparison.md
```

### Language Subfolders

| Subfolder | Android Resource Dir | Language | Audit File |
|---|---|---|---|
| `az/` | `app/src/main/res/values-az/` | Azerbaijani | [`az_translation_comparison.md`](az/az_translation_comparison.md) |
| `de/` | `app/src/main/res/values-de/` | German | [`de_translation_comparison.md`](de/de_translation_comparison.md) |
| `es/` | `app/src/main/res/values-es/` | Spanish (Standard) | [`es_translation_comparison.md`](es/es_translation_comparison.md) |
| `es/` | `app/src/main/res/values-b+es+419/` | Spanish (Latin America) | [`b+es+419_translation_comparison.md`](es/b+es+419_translation_comparison.md) |
| `es/` | `app/src/main/res/values-es-rUS/` | Spanish (United States) | [`es-rUS_translation_comparison.md`](es/es-rUS_translation_comparison.md) |
| `ja/` | `app/src/main/res/values-ja/` | Japanese | [`ja_translation_comparison.md`](ja/ja_translation_comparison.md) |
| `no/` | `app/src/main/res/values-nb-rNO/` | Norwegian Bokmål | [`nb-rNO_translation_comparison.md`](no/nb-rNO_translation_comparison.md) |
| `no/` | `app/src/main/res/values-nn/` | Norwegian Nynorsk | [`nn_translation_comparison.md`](no/nn_translation_comparison.md) |
| `zh-rTW/` | `app/src/main/res/values-zh-rTW/` | Traditional Chinese (Taiwan) | [`zh-rTW_translation_comparison.md`](zh-rTW/zh-rTW_translation_comparison.md) |

## Purpose & Methodology

1. **Dual-Source Completeness Audit (App + `fossify-commons`):** Every target `values-<lang>/strings.xml` file must be checked against **both** string sources:
   - **App-owned resources:** `app/src/main/res/values/strings.xml` (`921 <string>` (`875` translatable) and `6 <plurals>` entries = `927` resource entries, `881` translatable). Earlier fork keys — `show_bottom_action_names`, `show_albums`, the four `vault_biometric_offer_*` strings, the six `password_strength_*` strings, `vault_unlock_time_unit`, `search_in_storage`, `password_must_be_at_least_4_characters`, `biometric_disable_confirmation` and the `identical_files_skipped` plural — are documented in the "New fork strings" table at the top of each comparison report, while the most recent additions (including the minimalist Settings hub, Appearance preset themes, contrast indicator, saved theme storage backup, KDF calibration, open-source library license titles, the vault setup tutorial, the PIN-dot preview and max-length notices (`pin_dots_max_length_notice`), the dynamic filename toggle, album search hint, extra fullscreen viewer actions, the Secure sharing metadata-sanitization strings, the ADR 0013 Properties metadata removal strings, the encryption album-picker thumbnails toggle & notice (`show_vault_album_thumbnails_when_encrypting`, `encrypt_thumbnails_notice_title`, `encrypt_thumbnails_notice_note`), the ADR 0015 global screen-capture protection strings (`block_screenshots_throughout_app`, `block_screenshots_throughout_app_vault_note`), the vault disconnect & management wording (`disconnect_encrypted_vault*`, `encrypted_vault_disconnected`, `create_encrypted_vault`, `empty_encrypted_vault`), the same-keyfile replacement guard (`vault_keyfile_same_file_title`, `vault_keyfile_same_file_body`), and the vault background & timeout FAQ (`faq_vault_timeout_title`, `faq_vault_timeout_text`)) are recorded in the `(this revision)` sections at the end of each report.
   - **Inherited library resources (`org.fossify:commons`):** Strings used in Settings, Options menus, About (`AboutActivity`), contextual action bars (CAB), and shared dialogs (such as `change_date_and_time_format`, `password_protect_file_deletion`, `keep_last_modified`, `clear_cache`, `export_settings`, `import_settings`, `temporarily_show_excluded`, `change_view_type`, `contributors`, `known_issues`, `donate_to_fossify`, `privacy_policy`, `create_shortcut`, `print`, and `search`) live in the `org.fossify:commons` AAR dependency (`res/values/values.xml` and `res/values-<lang>/values-<lang>.xml`) rather than `app/src/main/res/values/strings.xml`. Because several locales in `org.fossify:commons` are incomplete, any missing `fossify-commons` keys should be overridden locally in `app/src/main/res/values-<lang>/strings.xml`.
2. **Blind Translation & Consistency Review:** Missing or inaccurate strings are translated independently from the English source while matching existing Fossify Gallery terminology, UI tone, placeholders (`%s`, `%d`), HTML/escape sequences (`&gt;`, `\'`, `\"`, `\n`), and plural rules (CLDR categories per language).
3. **1-to-1 Comparison Report:** Each `<lang>_translation_comparison.md` file documents:
   - Scope and key terminology glossary.
   - Section 1: Summary of newly added or revised translations with contextual notes.
   - Section 2: Full 1-to-1 comparison table pairing every English source entry (plus any overridden `fossify-commons` keys) with its localized counterpart.

## AI-Generated Baselines and Community Review

The translations documented in this folder are produced initially with AI assistance. They are meant as a starting point for review rather than as final wording: native speakers are invited to check them against the English source and flag anything that reads unnaturally, uses the wrong register, or is simply inaccurate.

To make that review practical, every `<lang>_translation_comparison.md` report places the English source string and its localized counterpart side by side in a single table row, along with a note on where the string appears in the app. Reviewers can therefore evaluate the complete set of user-facing text at a glance, without cross-referencing XML resource files by hand, and can propose clearer or more idiomatic alternatives with minimal effort.

**Where to contribute.** The preferred route is to improve translations in **Fossify Gallery upstream**, not in this fork. Fossify manages translations in [Hosted Weblate](https://hosted.weblate.org/projects/fossify/gallery), and Weblate commits accepted translations back to the upstream repository. This fork follows upstream releases and imports their translations, so a fix made upstream benefits both projects. Please report problems with shared strings through the [upstream issue tracker](https://github.com/FossifyOrg/Gallery/issues) or submit them directly on Weblate.

**How to tell where a string belongs.** You do not have to guess from the wording: search the string key in Fossify's [`values/strings.xml`](https://github.com/FossifyOrg/Gallery/blob/main/app/src/main/res/values/strings.xml) or in the Weblate component. If the key exists there, the string is upstream and the fix belongs on Weblate; if it does not, it is Calypso-specific. As a quick rule of thumb, anything tied to the encrypted vault (`Secrets`), passwords, PINs, KDF, biometrics, virtual albums, conflict-handling settings, or Calypso branding is fork-only, while ordinary gallery features (folders, sorting, slideshow, wallpaper, editor, recycle bin) come from upstream. If you are still unsure, report the string here and it will be redirected upstream where appropriate.

Contributions here are still welcome, but only for strings that exist solely in Calypso Gallery—such as vault, encryption, and virtual-album wording—so that all shared strings remain in sync with upstream.

## Notes on Shared & Inherited Resources

- **Why `fossify-commons` must be checked alongside `values/strings.xml`:** Checking only `app/src/main/res/values/strings.xml` can leave visible UI labels in English if `org.fossify:commons`'s own `res/values-<lang>/values-<lang>.xml` is missing those keys. Adding local `<string>` overrides in `app/src/main/res/values-<lang>/strings.xml` takes precedence during Android resource merging without duplicating the entire `fossify-commons` resource table into `app/src/main/res/values/strings.xml`.
- **Plural forms (`<plurals>`):** English defines `one` and `other` quantities for `restore_confirmation`, `failed_to_resize_images`, `identical_files_skipped`, `nomedia_blocked_title`, `nomedia_blocked_description` and `folder_excluded`. Spanish locales additionally define `many`; languages with different CLDR plural rules (for example, Japanese and Traditional Chinese using only `other`) map accordingly in XML while retaining full row-by-row parity in the comparison table.

## Terminology Note — `alphanumeric_password`

The vault credential tab uses **Alphanumeric** (not "Password" / "Şifre"): it denotes a full alphanumeric secret, as opposed to a PIN or the generic password concept used elsewhere in the app. Current translations:

| Locale | Label |
|---|---|
| English (`values/`) | Alphanumeric |
| Türkçe (`values-tr/`) | Alfanumerik |
| Azerbaijani (`values-az/`) | Alfanumerik |
| Deutsch (`values-de/`) | Alphanumerisch |
| Español — Standard / Latin America / US (`values-es/`, `values-b+es+419/`, `values-es-rUS/`) | Alfanumérico |
| 日本語 (`values-ja/`) | 英数字 |
| Norsk bokmål (`values-nb-rNO/`) | Alfanumerisk |
| Norsk nynorsk (`values-nn/`) | Alfanumerisk |
| 繁體中文 (`values-zh-rTW/`) | 英數字 |

Related password-prompt strings (`enter_password`, `repeat_password`, `wrong_password`, `enter_new_password`, `repeat_new_password`, `change_encrypted_vault_password`, `faq_2_title`, `existing_vault_detected_at_location`) consistently use the word for **password** — Türkçe `parola`, Azerbaijani `parol` — and reserve `şifre` / `şifrə` strictly for encryption ("encrypt", "encrypted vault"). The other audited locales already follow the same distinction (`Passwort`, `contraseña`, `パスワード`, `passord`, `密碼`).

### Unlock-time security levels (this revision)

The four fork-only `brute_force_level_*` keys (`fast`, `balanced`, `high`, `maximum`) label the themed unlock-time dial in both Settings and first-time vault setup, and the matching `brute_force_level_*_desc` keys explain each range under the dial. For 0–2.5 s the description is `Hızlı kasa açılışı` / `Fast vault opening`; the older `Düşük KDF maliyeti` wording is no longer used. These are Calypso-specific (KDF/unlock time), so translations belong in this fork, not upstream Weblate. All nine audited locales are documented in `(this revision)` sections at the end of their comparison reports.

## Adding a New Language Audit

1. Create a subfolder named after the Android locale code (e.g., `fr/`, `es/`, `zh-rCN/`).
2. Audit `app/src/main/res/values-<lang>/strings.xml` against **both** `app/src/main/res/values/strings.xml` **and** `org.fossify:commons`'s `res/values/values.xml` / `res/values-<lang>/values-<lang>.xml`, and add any missing entries or local `fossify-commons` overrides to `app/src/main/res/values-<lang>/strings.xml`.
3. Add `<lang>_translation_comparison.md` inside `translation-blind-tests/<lang>/` with English descriptions, a summary of added/updated keys, and the full English-vs-target comparison table.
4. Register the new subfolder in the table above.

## CLI Bridge Import Strings (this revision)

The encrypted-media import flow now uses a per-vault **bridge folder** created by the app under `Calypso Gallery/CLI`. Three keys were updated or added in all audited locales (English/Türkçe included):

| Key | Change |
|---|---|
| `sync_vault_from_external` | Settings row label ("Import CLI / external encrypted media"); unchanged in English, reworded in the nine audit locales. |
| `sync_vault_select_source_prompt` | Rewritten for the bridge workflow (prepare on phone → encrypt on computer → merge into active vault). The old "unified Secrets folder / export `.vault` header" wording is gone, and the header is now named `vault`. |
| `vault_sync_cli_busy` | **New key** in every locale, shown when the selected bridge still contains the CLI busy marker. |

Each `<lang>_translation_comparison.md` has a `## CLI bridge import strings (this revision)` section at the end with the English source and the localized value side by side.

### Bridge preparation, deduplication and recovery strings (this revision)

Fifteen more fork-only keys were added in all 11 locales (`cli_bridge_prepare_*`, `cli_bridge_conflict_*`, `cli_bridge_selection_*`, `vault_sync_stale_marker_*`), each with a `## CLI bridge UX strings (this revision)` table at the end of the audit reports.

Bridge deduplication follows the existing **`conflictHandlingMode`** setting rather than a hard-coded warning:

| Mode | Bridge behaviour |
|---|---|
| Standard dialog (default) | Ask: Skip / Use existing bridge / Create new bridge |
| Smart dialog | Silently reuse the bridge when the KEK fingerprint matches; ask only when it differs |
| Automatic (experimental) | Silently reuse when it matches; create a new bridge automatically when it does not |

The **date comparison** setting (`dateTieBreakMode`) does **not** decide which bridge folder is used — that decision is based on the marker fingerprint. It **does** apply when files from the bridge are imported into the vault, because each `.bin` header carries the original `dateTaken`/`lastModified` values. The import path must therefore honour `DateTieBreakPolicy` (currently it only copies the staged file's filesystem mtime in `CryptoManagerExportSync.kt`). The existing normalization `AUTO + ASK → KEEP_TARGET` in `Config.kt` is unchanged.

### Appearance preset theme strings (this revision)

Two fork-only Appearance preset theme keys were added next to `theme_deep_forest` across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales):

| Key (`name`) | English | Turkish | Theme |
|---|---|---|---|
| `theme_velvet_violet` | Velvet Violet | Kadife Mor | Dark purple preset (`#0E0A18` bg, `#A78BFA` primary) |
| `theme_soft_coral` | Soft Coral | Yumuşak Mercan | Light coral preset (`#FFF7F5` bg, `#C44047` primary) |

Each `<lang>_translation_comparison.md` ends with an `## Appearance preset theme strings (this revision)` table pairing the English source and localized counterpart.

### Album decryption destination strings (this revision)

Six fork-only keys (`5` new + `1` updated) document the album-decryption destination flow across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales):

| Key (`name`) | Change | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|---|
| `confirm_decrypt_album` | **New** | `Decrypt \"%s\"?` | `\"%s\" albümünün şifresi çözülsün mü?` | Single encrypted album decryption confirmation (`%s` = album name) |
| `confirm_decrypt_albums` | **New** | `Decrypt %d selected albums?` | `Seçilen %d albümün şifresi çözülsün mü?` | Multi-album decryption confirmation (`%d` = count) |
| `decrypt_destination_label` | **New** | `Destination:` | `Hedef konum:` | Label above resolved destination path(s) in the decrypt dialog |
| `decrypt_destination_to_be_selected` | **New** | `Location to be selected` | `Konum seçilecek` | Fallback text when `.origin` is missing or external storage is unmounted |
| `decrypt_to_other_location` | **New** | `Other location` | `Başka yere çöz` | Concise neutral AlertDialog button to pick a custom destination |
| `decrypt_info_message` | **Updated** | Restores to original `.origin` location or opens destination picker | Orijinal konuma geri çıkarma / hedef seçici açıklaması | Keeps `formatted="false"`; separates album `.origin` restore from individual file decryption |

Each `<lang>_translation_comparison.md` ends with an `## Album decryption destination strings (this revision)` table pairing the English source and localized counterpart.

### File operation progress strings (this revision)

Four fork-only progress dialog titles were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales):

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `moving_to_recycle_bin_progress` | `Moving to recycle bin…` | `Geri dönüşüm kutusuna taşınıyor…` | Progress dialog title when moving media or albums to the recycle bin |
| `emptying_recycle_bin_progress` | `Emptying recycle bin…` | `Geri dönüşüm kutusu boşaltılıyor…` | Progress dialog title while emptying the normal or encrypted vault recycle bin |
| `restoring_files_progress` | `Restoring files…` | `Dosyalar geri yükleniyor…` | Progress dialog title while restoring files from the normal or vault recycle bin |
| `updating_virtual_album_progress` | `Updating virtual album…` | `Sanal albüm güncelleniyor…` | Progress dialog title when adding to or removing items from a virtual album |

Each `<lang>_translation_comparison.md` ends with a `## File operation progress strings (this revision)` table pairing the English source and localized counterpart.

### Media security & SVG toggle strings (this revision)

Four fork-only keys were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the Media security card and SVG viewing confirmation dialog:

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `media_security` | `Media security` | `Medya güvenliği` | Eyebrow heading for the Media security card under Settings → Media viewer |
| `show_svg_files` | `Show SVG files` | `SVG dosyalarını göster` | Switch row label (default OFF) and confirmation dialog title |
| `show_svg_files_warning` | `SVG files are rendered in an isolated process using an older third-party library that no longer receives updates. Only enable this if you need to view SVG files.` | `SVG dosyaları, artık güncelleme almayan eski bir üçüncü parti kütüphane ile izole bir süreçte işlenir. Yalnızca SVG dosyalarını görüntülemeniz gerekiyorsa etkinleştirin.` | Confirmation dialog body shown before enabling `show_svg_files` |
| `enable_svg_files` | `Enable` | `Etkinleştir` | Positive button in the confirmation dialog |

Each `<lang>_translation_comparison.md` ends with a `## Media security & SVG toggle strings (this revision)` table pairing the English source and localized counterpart.

### PIN dots max-length notice (this revision)

One fork-only notice string was added immediately after `pin_dots_notice_note` across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales):

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `pin_dots_max_length_notice` | `This view is only available for PINs up to 12 digits.` | `Bu görünüm en fazla 12 haneli PIN\'ler için kullanılabilir.` | `VaultNoticeDialog` body shown under `pin_dots_notice_title` when a user with a >12-digit PIN tries to enable `show_pin_dots` |

Each `<lang>_translation_comparison.md` ends with a `## PIN dots max-length notice (this revision)` table pairing the English source and localized counterpart.

### Properties metadata removal (this revision)

Thirteen fork-only keys (`remove_metadata`, `remove_gps_metadata`, `remove_all_metadata`, `remove_gps_metadata_desc`, `remove_all_metadata_desc`, `remove_metadata_video_all_note`, `remove_metadata_mixed_gps_note`, `remove_metadata_confirm_title`, `remove_metadata_confirm_message`, `remove_metadata_progress`, `remove_metadata_success`, `remove_metadata_partial`, `remove_metadata_failed`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for ADR 0013 Phase 1 plaintext Properties metadata removal.

Each `<lang>_translation_comparison.md` ends with a `## Properties metadata removal (this revision)` table pairing the English source and localized counterpart.

### Sorting option string (this revision)

The `sort_numeric_parts` checkbox (`Sort numeric parts by actual value`, shown in the Sort dialog when sorting by Name or Path) is inherited from `org.fossify:commons:7.1.3`. It is already localized in `values-de`, `values-es`, `values-b+es+419`, `values-ja`, `values-nb-rNO`, and `values-zh-rTW`, and was missing in `values-az`, `values-es-rUS`, and `values-nn`, where local overrides were added in `app/src/main/res/values-<lang>/strings.xml`.

Each `<lang>_translation_comparison.md` ends with a `## Sorting option string (this revision)` table pairing the English source and localized counterpart.

### File conflict resolution option string (this revision)

The `keep_both` radio option (`Keep both`, used in both `SmartFileConflictDialog` and the inherited `FileConflictDialog`) is inherited from `org.fossify:commons:7.1.3`. It is already localized in `values-tr`, `values-de`, `values-es`, `values-b+es+419`, `values-ja`, `values-nb-rNO`, and `values-zh-rTW`, and was missing in `values-az`, `values-es-rUS`, and `values-nn`, where local overrides were added in `app/src/main/res/values-<lang>/strings.xml`:

| Locale | Source | `keep_both` |
|---|---|---|
| English (`values/`) | `org.fossify:commons:7.1.3` | Keep both |
| Türkçe (`values-tr/`) | `org.fossify:commons:7.1.3` | İkisini de sakla |
| Azerbaijani (`values-az/`) | Local override (`values-az/strings.xml`) | Hər ikisini saxla |
| Deutsch (`values-de/`) | `org.fossify:commons:7.1.3` | Beide behalten |
| Español — Standard (`values-es/`) | `org.fossify:commons:7.1.3` | Mantener ambos |
| Español — Latin America (`values-b+es+419/`) | `org.fossify:commons:7.1.3` | Mantener ambos |
| Español — US (`values-es-rUS/`) | Local override (`values-es-rUS/strings.xml`) | Mantener ambos |
| 日本語 (`values-ja/`) | `org.fossify:commons:7.1.3` | 両方保持する |
| Norsk bokmål (`values-nb-rNO/`) | `org.fossify:commons:7.1.3` | Behold begge |
| Norsk nynorsk (`values-nn/`) | Local override (`values-nn/strings.xml`) | Behald begge |
| 繁體中文 (`values-zh-rTW/`) | `org.fossify:commons:7.1.3` | 雙方皆保留 |

Each `<lang>_translation_comparison.md` ends with a `## File conflict resolution option string (this revision)` table pairing the English source and localized counterpart.

### Encryption album picker thumbnails toggle (this revision)

Three fork-only keys (`show_vault_album_thumbnails_when_encrypting`, `encrypt_thumbnails_notice_title`, `encrypt_thumbnails_notice_note`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the default-OFF settings toggle and its `VaultNoticeDialog` preview shown on every `OFF → ON` switch:

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | Şifreleme sırasında albüm küçük resimlerini göster | Encrypted vault settings switch (default OFF) |
| `encrypt_thumbnails_notice_title` | Album thumbnails view | Albüm küçük resimleri görünümü | `VaultNoticeDialog` title shown before enabling |
| `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | Normal galeriden dosya şifrelerken gizli albümlerinizin kapak küçük resimleri ekranda görünür. Ekranınızı gören biri gizli albümlerinizin önizlemelerini görebilir. | Shield-highlighted shoulder-surfing note in `VaultNoticeDialog` |

| Locale | File | `show_vault_album_thumbnails_when_encrypting` | `encrypt_thumbnails_notice_title` |
|---|---|---|---|
| English (`values/`) | `values/strings.xml` | Show album thumbnails when encrypting | Album thumbnails view |
| Türkçe (`values-tr/`) | `values-tr/strings.xml` | Şifreleme sırasında albüm küçük resimlerini göster | Albüm küçük resimleri görünümü |
| Azerbaijani (`values-az/`) | `values-az/strings.xml` | Şifrələmə zamanı albom miniatürlərini göstər | Albom miniatürləri görünüşü |
| Deutsch (`values-de/`) | `values-de/strings.xml` | Album-Vorschaubilder beim Verschlüsseln anzeigen | Album-Vorschaubild-Ansicht |
| Español — Standard (`values-es/`) | `values-es/strings.xml` | Mostrar miniaturas de álbumes al cifrar | Vista de miniaturas de álbumes |
| Español — Latin America (`values-b+es+419/`) | `values-b+es+419/strings.xml` | Mostrar miniaturas de álbumes al cifrar | Vista de miniaturas de álbumes |
| Español — US (`values-es-rUS/`) | `values-es-rUS/strings.xml` | Mostrar miniaturas de álbumes al cifrar | Vista de miniaturas de álbumes |
| 日本語 (`values-ja/`) | `values-ja/strings.xml` | 暗号化時にアルバムのサムネイルを表示する | アルバムサムネイル表示 |
| Norsk bokmål (`values-nb-rNO/`) | `values-nb-rNO/strings.xml` | Vis minibilder for album ved kryptering | Visning med albumminibilder |
| Norsk nynorsk (`values-nn/`) | `values-nn/strings.xml` | Vis minibilete for album ved kryptering | Vising med albumminibilete |
| 繁體中文 (`values-zh-rTW/`) | `values-zh-rTW/strings.xml` | 加密時顯示相簿縮圖 | 相簿縮圖檢視 |

Each `<lang>_translation_comparison.md` also records all three keys in Section 2 and ends with an `## Encryption album picker thumbnails toggle (this revision)` table.

### Vault keyfile & post-reboot biometric policy (this revision)

Forty-seven fork-only ADR 0012 keys (`1` Phase 2 post-reboot biometric policy key `require_password_after_reboot` and `46` Phase 3 vault keyfile protection keys `vault_keyfile_*` / `vault_wrong_*`) were added across all 9 blind-test locales (`values-az`, `values-de`, `values-es`, `values-b+es+419`, `values-es-rUS`, `values-ja`, `values-nb-rNO`, `values-nn`, `values-zh-rTW`) alongside `values/strings.xml` and `values-tr/strings.xml`:

| Scope | Keys | Purpose |
|---|---|---|
| ADR 0012 Phase 2 (`1` key) | `require_password_after_reboot` | Settings switch requiring password (and keyfile if configured) on the first unlock after device reboot |
| ADR 0012 Phase 3 (`46` keys) | `vault_keyfile_*`, `vault_wrong_password_or_keyfile`, `vault_wrong_pin_or_keyfile` | Optional KeePass 2.x `.keyx` / arbitrary-file second-factor setup, loss warning, remember-location toggle & note, password-change/settings management, unlock hints & error messages (preserving `%1$d` placeholders) |

Each `<lang>_translation_comparison.md` ends with a `## Vault keyfile & post-reboot biometric policy (this revision)` 47-row comparison table pairing every English source entry with its localized counterpart.

### Vault keyfile hide-on-unlock toggle (this revision)

Three fork-only ADR 0012 Phase 3 keys (`vault_keyfile_hide_on_unlock`, `vault_keyfile_hide_note`, `vault_keyfile_apply`) were added later on 2026-12-12, after the 47 keys above, across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). The toggle is shown in the keyfile creation/add modal only while no keyfile is present; its note text was revised in the same day's follow-up commits, and the values below are the final 2026-12-12 wording:

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `vault_keyfile_hide_on_unlock` | Hide keyfile field on password entry screen | Parola girme ekranında anahtar dosyası alanını gizle | Toggle label in the keyfile creation/add modal (shown only while no keyfile is present) hiding the keyfile field on the password entry screen |
| `vault_keyfile_hide_note` | Keeping this option off deters someone trying to open the encrypted vault by preventing them from telling whether a keyfile is used. If you turn this option on, the keyfile box will not appear on the password entry screen. If you accept that your not using a keyfile will be revealed, you can enable this option for a simpler appearance. | Bu seçeneğin kapalı olması, şifreli kasayı açmaya çalışan birisinin anahtar dosyası kullanılıp kullanılmadığını anlamasını engelleyerek caydırıcılık sağlar. Bu seçeneği açarsanız Parola girme alanında anahtar dosyası kutucuğu görünmez. Anahtar dosyası kullanmadığınızın ortaya çıkmasını kabul ediyorsanız daha sade bir görünüm için bu seçeneği aktifleştirebilirsiniz. | Security note under the hide-keyfile toggle explaining that keeping it off deters anyone trying to open the vault from telling whether a keyfile is used |
| `vault_keyfile_apply` | Apply | Uygula | Footer Apply button label in the keyfile creation/add modal applying the deferred hide preference |

Each `<lang>_translation_comparison.md` ends with a `## Vault keyfile hide-on-unlock toggle (this revision)` 3-row comparison table pairing every English source entry with its localized counterpart.

### Vault keyfile removal confirmation wording (this revision)

One existing fork-only ADR 0012 Phase 3 key (`vault_keyfile_remove_confirm_body`) was updated across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales): the removal confirmation now states that the keyfile itself is not deleted — the app only removes the association, because it has read-only access to picked files. Removing a keyfile never deletes the file on disk, for any file type.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | Kasa artık yalnızca parola/PIN ile açılacak. Bu değişiklikten sonra anahtar dosyası gerekmez. Anahtar dosyasının kendisi silinmez; uygulama yalnızca ilişkiyi kaldırır. | Confirmation dialog body before removing keyfile; clarifies the keyfile file itself is not deleted (the app only removes the association and has read-only access to picked files) |

Each `<lang>_translation_comparison.md` ends with a `## Vault keyfile removal confirmation wording (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart.

### Vault keyfile FAQ (this revision)

Two fork-only FAQ keys (`faq_keyfile_security_title`, `faq_keyfile_security_text`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). The shortened answer explains how a keyfile works as a second factor, why a generated `.keyx` file is recommended over an existing file, the strongest setup (keeping the keyfile off the device), backup and never-edit warnings, biometric unlock bypassing the keyfile, the opt-in remember-location choice (quoted with its exact localized label), plausibility deniability on the unlock screen, and managing the keyfile later in Settings.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `faq_keyfile_security_title` | How can a keyfile make my vault more secure? | Bir anahtar dosyası kasamı nasıl daha güvenli hâle getirebilir? | FAQ question title explaining the security benefit of a keyfile |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking still requires your password or PIN, and now also the file. The app combines your password with the contents of the file. If either is wrong or missing, the vault stays closed. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current password and keyfile first. | Bir anahtar dosyası isteğe bağlı ek bir giriş bilgisidir: parola/PIN\'inizle birlikte ya da parola olmadan tek başına kullanılabilir. Kasayı açmak için parola veya PIN\'iniz hâlâ gerekir. Artık dosya da gerekir. Uygulama parolanızı dosyanın içeriğiyle birleştirir. İkisinden biri yanlış veya eksikse kasa kapalı kalır. Dosyanın kendisi kasanın içinde saklanmaz ve hiçbir yere yüklenmez.\n\nAnahtar dosyası oluşturma: Rastgele 256-bit anahtar içeren üretilmiş bir .keyx dosyası önerilir. Mevcut bir dosyayı da seçebilirsiniz. Fotoğraflar ve belgeler de işe yarar, ancak tahmin edilebilir dosyalar daha zayıf koruma sağlar ve herhangi bir düzenleme onları bozar. Dosyanın adını değiştirmek sorun değildir. İçeriği değiştirilemez.\n\nEn güçlü kurulum: Anahtar dosyasını bu cihazın dışında tutun. Örneğin bir harici sürücüde veya USB bellekte saklayın ve yalnızca açarken bağlayın. Birisi telefonunuzu ele geçirip parolanızı öğrense bile kasayı açmak için yine dosyaya ihtiyaç duyar.\n• En az bir yedeğini ayrı ve güvenli bir yerde saklayın. Hesap güçlü ve benzersiz bir parolaya ve iki faktörlü kimlik doğrulamaya sahipse özel bir bulut kopyası uygundur.\n• Anahtar dosyasını asla düzenlemeyin ve yeniden kaydetmeyin. Değişen tek bir bayt onu işe yaramaz hâle getirir. Anahtar dosyası kaybolursa veya değişirse kasayı parola bilginizle bile kurtaramazsınız.\n• Biyometrik açış anahtar dosyası sormaz. Dosyanın her seferinde zorunlu olmasını istiyorsanız biyometriyi kapatın.\n• Uygulama anahtar dosyasının konumunu yalnızca \"Anahtar dosyası konumunu hatırla\" seçeneğini açarsanız hatırlar.\n• Uygulama kasanızın anahtar dosyası kullanıp kullanmadığını kaydetmez. Anahtar dosyası seçeneğinin açış ekranında görünmesinin nedeni budur.\n• Anahtar dosyasını daha sonra Ayarlar bölümünden ekleyebilir, değiştirebilir veya kaldırabilirsiniz. Önce mevcut parolanızı ve anahtar dosyanızı doğrulamanız gerekir. | FAQ answer for the keyfile security entry. It covers how the keyfile works, why a generated .keyx file is recommended, the strongest setup, backup and editing warnings, biometric unlock, the remember-location opt-in, plausibility deniability, and managing the keyfile later in Settings |

Each `<lang>_translation_comparison.md` ends with a `## Vault keyfile FAQ (this revision)` 2-row comparison table pairing every English source entry with its localized counterpart.

### Vault keyfile-only & reminder credentials wording (Phase 3.5, this revision)

Four fork-only ADR 0012 Phase 3.5 keys (`vault_keyfile_only_warning_title`, `vault_keyfile_only_warning_body`, `vault_keyfile_remove_requires_password_title`, `vault_keyfile_remove_requires_password_body`) were added, and the 10 user-facing `vault_password_reminder_*` keys were reworded from password to credentials, across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) on 2026-12-12. The new keys cover the empty-secret (keyfile-only) warning at vault creation/password change and the refusal dialog shown when removing a keyfile from a vault whose secret is shorter than 4 characters. Replacement of a keyfile is never refused. The keyfile FAQ (`faq_keyfile_security_text`) opening and final bullet were updated in all 11 audited locales.

| Key | English | Turkish | Description |
| :--- | :--- | :--- | :--- |
| `vault_password_reminder` | Remind me to enter my credentials | Giriş bilgilerimi düzenli hatırlat | Settings row label for the periodic credential-entry reminder (reworded from password to credentials) |
| `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | Bu süre boyunca şifreli kasaya giriş bilgilerinizi girerek giriş yapmazsanız, size hatırlatırız. | Reminder interval explanation dialog (reworded to credentials) |
| `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | Giriş bilgilerinizi unutmadığınızdan emin olmak için düzenli hatırlatmalar göndereceğiz. Bunu Ayarlar → Şifreli kasa → Giriş bilgilerimi düzenli hatırlat üzerinden kapatabilirsiniz. | Setup note about periodic credential reminders (reworded to credentials) |
| `vault_password_reminder_due_title` | Do you still remember your vault credentials? | Kasa giriş bilgilerinizi hâlâ hatırlıyor musunuz? | Reminder due title (reworded to credentials) |
| `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | Bu süre boyunca şifreli kasaya giriş bilgilerinizi girerek giriş yapmadınız. Kasayı kurtarmanın tek yolu giriş bilgilerinizdir. | Reminder due message (reworded to credentials) |
| `vault_password_reminder_verify_action` | Verify my credentials | Giriş bilgilerimi doğrula | Reminder verify button (reworded to credentials) |
| `vault_password_reminder_verify_title` | Confirm your credentials | Giriş bilgilerinizi doğrulayın | Verification screen title (reworded to credentials) |
| `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | Bu bir kasa açılışı değildir. Yalnızca giriş bilgilerinizi hâlâ bildiğinizi doğruluyoruz. | Verification screen message (reworded to credentials) |
| `vault_password_reminder_verified` | Credentials confirmed | Giriş bilgileriniz doğrulandı | Verification success toast (reworded to credentials) |
| `vault_password_reminder_forgot_title` | Do not remember your credentials? | Giriş bilgilerinizi hatırlamıyor musunuz? | Forgot-credentials recovery title (reworded to credentials) |
| `vault_keyfile_only_warning_title` | Continuing without a password | Parola olmadan devam ediliyor | Empty-secret (keyfile-only) warning dialog title at vault creation/password change |
| `vault_keyfile_only_warning_body` | You are continuing without a password. The vault will be protected by the keyfile only. If the keyfile is lost or changed, the vault cannot be recovered. Do you still want to continue without a password? | Parola olmadan devam ediyorsunuz. Kasa yalnızca anahtar dosyası ile korunacak. Anahtar dosyası kaybolur veya değiştirilirse kasa kurtarılamaz. Parola olmadan devam etmek istiyor musunuz? | Empty-secret warning body: vault will be protected by the keyfile only; losing the keyfile makes it unrecoverable |
| `vault_keyfile_remove_requires_password_title` | Keyfile cannot be removed | Anahtar dosyası kaldırılamıyor | Keyfile removal refusal dialog title when the secret is shorter than 4 characters |
| `vault_keyfile_remove_requires_password_body` | To remove the keyfile, you need a password of at least 4 characters. Update your password to remove the keyfile. | Anahtar dosyasını kaldırmak için en az 4 karakterli bir parolaya sahip olmanız gerekir. Anahtar dosyasını kaldırmak için parolanızı güncelleyin. | Keyfile removal refusal body: at least 4 characters required to remove the keyfile; update the password first |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | Bir anahtar dosyası isteğe bağlı ek bir giriş bilgisidir: parola/PIN\'inizle birlikte ya da parola olmadan tek başına kullanılabilir. Kasayı açmak için dosya gerekir; bir parola belirlediyseniz parola veya PIN\'iniz de gerekir. Anahtar dosyası kullanıldığında parola boş da olabilir; bu durumda kasa yalnızca anahtar dosyası ile korunur. Uygulama parolanızı dosyanın içeriğiyle birleştirir; dosya yanlış veya eksikse (parola belirlenmişse parola da yanlışsa) kasa kapalı kalır. Anahtar dosyasını daha sonra kaldırmak için parolanızın en az 4 karakter olması gerekir. Dosyanın kendisi kasanın içinde saklanmaz ve hiçbir yere yüklenmez.\n\nAnahtar dosyası oluşturma: Rastgele 256-bit anahtar içeren üretilmiş bir .keyx dosyası önerilir. Mevcut bir dosyayı da seçebilirsiniz. Fotoğraflar ve belgeler de işe yarar, ancak tahmin edilebilir dosyalar daha zayıf koruma sağlar ve herhangi bir düzenleme onları bozar. Dosyanın adını değiştirmek sorun değildir. İçeriği değiştirilemez.\n\nEn güçlü kurulum: Anahtar dosyasını bu cihazın dışında tutun. Örneğin bir harici sürücüde veya USB bellekte saklayın ve yalnızca açarken bağlayın. Birisi telefonunuzu ele geçirip parolanızı öğrense bile kasayı açmak için yine dosyaya ihtiyaç duyar.\n• En az bir yedeğini ayrı ve güvenli bir yerde saklayın. Hesap güçlü ve benzersiz bir parolaya ve iki faktörlü kimlik doğrulamaya sahipse özel bir bulut kopyası uygundur.\n• Anahtar dosyasını asla düzenlemeyin ve yeniden kaydetmeyin. Değişen tek bir bayt onu işe yaramaz hâle getirir. Anahtar dosyası kaybolursa veya değişirse kasayı parola bilginizle bile kurtaramazsınız.\n• Biyometrik açış anahtar dosyası sormaz. Dosyanın her seferinde zorunlu olmasını istiyorsanız biyometriyi kapatın.\n• Uygulama anahtar dosyasının konumunu yalnızca \"Anahtar dosyası konumunu hatırla\" seçeneğini açarsanız hatırlar.\n• Uygulama kasanızın anahtar dosyası kullanıp kullanmadığını kaydetmez. Anahtar dosyası seçeneğinin açış ekranında görünmesinin nedeni budur.\n• Anahtar dosyasını daha sonra Ayarlar bölümünden ekleyebilir, değiştirebilir veya kaldırabilirsiniz. Önce mevcut giriş bilgilerinizi ve anahtar dosyanızı doğrulamanız gerekir. Anahtar dosyasını kaldırmak için parolanızın en az 4 karakter olması gerekir; değiştirmek için gerekmez. | Keyfile FAQ answer (opening and final bullet updated for keyfile-only vaults: a password is optional with a keyfile, but removal requires at least 4 characters) |

Each `<lang>_translation_comparison.md` ends with a `## Vault keyfile-only & reminder credentials wording (Phase 3.5, this revision)` 15-row comparison table pairing every English source entry with its localized counterpart.

## Keyfile-only credentials wording correction (this revision)

Reworded 9 existing fork-only keys from password/second-factor wording to credentials (`vault_keyfile_small_body`, `vault_password_saved_*`, `vault_biometric_offer_message`, `vault_biometric_setup_password_note`, `vault_keyfile_loss_warning_body`, `vault_keyfile_change_removed_note`, `require_password_after_reboot`, and the `faq_keyfile_security_text` opening) in `values/`, `values-tr/`, and the 9 blind-test locales. A keyfile may now be the only credential, so it is no longer framed as a mere second factor and no surface assumes a password exists.

| Key | English | Turkish | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | Bu dosya çok küçük (%1$d byte) ve yeterli rastgelelik içermeyebilir. Tahmin edilebilir bir anahtar dosyası zayıf koruma sağlar; özellikle tek başına kullanıldığında kasa güvenliği zayıf kalabilir. En yüksek güvenlik için yeni bir .keyx dosyası oluşturmanız önerilir. | Small-file warning shown only while configuring a keyfile: a predictable file gives weak protection, especially on its own (reworded; no longer framed as a second factor) |
| `vault_password_saved_title` | Have you saved your credentials? | Giriş bilgilerinizi kaydettiniz mi? | Post-setup credentials-saved dialog title (reworded from password to credentials) |
| `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | Giriş bilgilerinizi unutursanız veya kaybederseniz şifreli kasanıza erişiminizi kalıcı olarak kaybedersiniz. Devam etmeden önce onları bir yere kaydettiğinizden emin olun. Parola yöneticisi kullanmanız önerilir. | Post-setup credentials-saved dialog message (reworded from password to credentials) |
| `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | Kasayı giriş bilgilerinizi girerek açmak yerine parmak izi veya yüz tanıma ile açabilirsiniz. Giriş bilgilerinizi tekrar girmenize gerek yok. | Biometric offer message: open the vault with fingerprint or face instead of entering credentials (reworded) |
| `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | Biyometrik ile giriş yapmayı seçerseniz giriş bilgilerinizi hâlâ bilmeniz gerektiğini unutmayın. | Biometric setup note: credentials are still needed after biometric enrollment (reworded) |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | Anahtar dosyası silinir, kaybolur veya değiştirilirse dosyalarınıza erişiminizi kalıcı olarak kaybedebilirsiniz. Dosyayı mutlaka yedekleyin. | Keyfile loss warning body (no longer presupposes a known password) |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | Anahtar dosyası kaldırıldı. Kasa artık yalnızca parola/PIN ile açılacak. | Notice after keyfile removal during password change: vault now opens with password/PIN only (reworded) |
| `require_password_after_reboot` | Require credentials after device reboot | Cihaz yeniden başlatıldıktan sonra giriş bilgilerini iste | Settings switch requiring credentials on the first unlock after device reboot (reworded from password to credentials; device since named explicitly) |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | Bir anahtar dosyası isteğe bağlı ek bir giriş bilgisidir: parola/PIN\'inizle birlikte ya da parola olmadan tek başına kullanılabilir. Kasayı açmak için dosya gerekir; bir parola belirlediyseniz parola veya PIN\'iniz de gerekir. Anahtar dosyası kullanıldığında parola boş da olabilir; bu durumda kasa yalnızca anahtar dosyası ile korunur. Uygulama parolanızı dosyanın içeriğiyle birleştirir; dosya yanlış veya eksikse (parola belirlenmişse parola da yanlışsa) kasa kapalı kalır. Anahtar dosyasını daha sonra kaldırmak için parolanızın en az 4 karakter olması gerekir. Dosyanın kendisi kasanın içinde saklanmaz ve hiçbir yere yüklenmez.\n\nAnahtar dosyası oluşturma: Rastgele 256-bit anahtar içeren üretilmiş bir .keyx dosyası önerilir. Mevcut bir dosyayı da seçebilirsiniz. Fotoğraflar ve belgeler de işe yarar, ancak tahmin edilebilir dosyalar daha zayıf koruma sağlar ve herhangi bir düzenleme onları bozar. Dosyanın adını değiştirmek sorun değildir. İçeriği değiştirilemez.\n\nEn güçlü kurulum: Anahtar dosyasını bu cihazın dışında tutun. Örneğin bir harici sürücüde veya USB bellekte saklayın ve yalnızca açarken bağlayın. Birisi telefonunuzu ele geçirip parolanızı öğrense bile kasayı açmak için yine dosyaya ihtiyaç duyar.\n• En az bir yedeğini ayrı ve güvenli bir yerde saklayın. Hesap güçlü ve benzersiz bir parolaya ve iki faktörlü kimlik doğrulamaya sahipse özel bir bulut kopyası uygundur.\n• Anahtar dosyasını asla düzenlemeyin ve yeniden kaydetmeyin. Değişen tek bir bayt onu işe yaramaz hâle getirir. Anahtar dosyası kaybolursa veya değişirse kasayı parola bilginizle bile kurtaramazsınız.\n• Biyometrik açış anahtar dosyası sormaz. Dosyanın her seferinde zorunlu olmasını istiyorsanız biyometriyi kapatın.\n• Uygulama anahtar dosyasının konumunu yalnızca \"Anahtar dosyası konumunu hatırla\" seçeneğini açarsanız hatırlar.\n• Uygulama kasanızın anahtar dosyası kullanıp kullanmadığını kaydetmez. Anahtar dosyası seçeneğinin açış ekranında görünmesinin nedeni budur.\n• Anahtar dosyasını daha sonra Ayarlar bölümünden ekleyebilir, değiştirebilir veya kaldırabilirsiniz. Önce mevcut giriş bilgilerinizi ve anahtar dosyanızı doğrulamanız gerekir. Anahtar dosyasını kaldırmak için parolanızın en az 4 karakter olması gerekir; değiştirmek için gerekmez. | Keyfile FAQ answer: a keyfile is an optional extra credential, usable alone or together with a password/PIN (opening sentence reworded; no longer framed as a second factor) |

Each `<lang>_translation_comparison.md` ends with a `## Keyfile-only credentials wording correction (this revision)` 9-row comparison table pairing every English source entry with its localized counterpart, and the existing table rows for these keys carry the same updated wording.

### Share metadata info (this revision)

One fork-only key (`share_metadata_info_message`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the info icon in the 'Clear metadata before sharing' settings dialog. The dialog now mirrors the skipped-files settings dialog (title row inside the content view with a top-right info icon) and explains the cleaned-copy mechanism plus the supported-format boundary (JPG/JPEG, PNG and WebP images in both Location only and Comprehensive metadata modes; MP4/MOV videos are always losslessly remuxed to remove standard container metadata in both modes; other formats share as-is).

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `share_metadata_info_message` | When this setting is on, Calypso Gallery shares a cleaned copy of the file and leaves your original untouched. The cleaned copy is written by rewriting the image container (or remuxing the video) without the selected metadata, keeping the pixels, dimensions, orientation and color profile. This works for JPG/JPEG, PNG and WebP images in both Location only and Comprehensive metadata modes. For MP4/MOV videos, the file is always losslessly remuxed, which removes standard container metadata (location, device, and creation tags) in both modes. Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW and others) cannot be rewritten safely, so they are shared exactly as they are. The temporary cleaned copy is deleted automatically once sharing is done. | Bu ayar açıkken Calypso Galeri, dosyanın temizlenmiş bir kopyasını paylaşır ve orijinalinize dokunmaz. Temizlenmiş kopya; seçilen metaveriler olmadan, görselin konteyneri yeniden yazılarak (veya video yeniden mux edilerek) oluşturulur ve pikseller, boyutlar, yön ve renk profili korunur. Bu, hem Sadece konum hem Kapsamlı meta veri kiplerinde JPG/JPEG, PNG ve WebP görselleri için çalışır. MP4/MOV videoları ise her iki kipte de kayıpsız olarak yeniden paketlenir; bu işlem standart kapsayıcı metaverilerini (konum, cihaz ve oluşturma etiketleri) kaldırır. Diğer formatlar (GIF, HEIC, AVIF, JPEG XL, SVG, RAW ve diğerleri) güvenle yeniden yazılamadığı için aynen paylaşılır. Geçici temiz kopya, paylaşım bittiğinde otomatik olarak silinir. | Info-icon dialog for the Clear metadata before sharing setting: explains the cleaned-copy mechanism (original untouched, temp copy deleted after sharing), that JPG/JPEG, PNG and WebP images support both modes, that MP4/MOV videos are always losslessly remuxed (removing standard container metadata in both modes), and that other formats share as-is |

Each `<lang>_translation_comparison.md` ends with a `## Share metadata info (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart.

### App-lock timing, source cleanup, and share-failure wording (this revision)

Six translatable keys are recorded here: the three app-lock-timing keys and `cleaning_up_source_files` are newly localized in the 9 blind-test locales (previously only `values/` and `values-tr/` had them), `faq_12_text` was already localized everywhere but missing from most comparison lists, and `share_metadata_failed` carries the shortened English wording adopted after the secure-share rework (the blind-test locales and their comparison rows still described the previous storage-full message).

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `app_lock_mode_label` | Lock timing | Kilitleme zamanı | Settings dialog title for app lock timing (shown when whole-app password protection is configured) |
| `app_lock_mode_cold_start` | Only on app start | Yalnızca uygulama başlatıldığında | App lock mode option: lock only when the app is started |
| `app_lock_mode_every_entry` | On every entry | Her girişte | App lock mode option: lock on every entry into the app |
| `cleaning_up_source_files` | Cleaning up source files… | Kaynak dosyalar temizleniyor… | Progress text while original source files are cleaned up after a vault operation |
| `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | Çekim tarihi fotoğrafın EXIF verisinden okunur. Başka yerden kopyalanan dosyalar bu tarihi kaybedebilir (bazı uygulamalar, örneğin sohbet uygulamaları, EXIF verisini siler); bu durumda sıralama dosyanın değişiklik (kopyalama) tarihine düşer. Calypso Gallery, uygulama içinde yapılan kopyalama, taşıma ve düzenlemelerden sonra çekim tarihini otomatik olarak geri yükler. Bir dosya hâlâ kopyalama tarihine göre sıralanıyorsa EXIF çekim tarihi yoktur ve galeri bunu geri getiremez. | FAQ answer about Date Taken sorting (already localized in all audited locales; added to the comparison lists for parity) |
| `share_metadata_failed` | Sharing cancelled: could not create a clean copy. | Paylaşım iptal edildi: temiz kopya oluşturulamadı. | Shown when a clean copy cannot be made; sharing is aborted (wording shortened after the MediaStore/SAF secure-share rework; localized texts and comparison rows corrected to match) |

Each `<lang>_translation_comparison.md` ends with a `## App-lock timing, source cleanup, Date Taken FAQ, and English-only entries (this revision)` table pairing every English source entry with its localized counterpart. The `translatable="false"` entries added there (`avif` and the newer `license_*` title/text/url keys) intentionally remain English-only in all locales and are listed as not localized.


### PIN dots empty-PIN notice (this revision)

One fork-only key (`pin_dots_empty_pin_notice`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). Enabling "show a dot for each PIN digit" on a keyfile-only vault whose secret is empty previously left the switch off without any feedback; it now shows this notice. The toggle row stays visible for an empty secret so its disappearance cannot disclose the 0 length, and credential setup/change now also resets the PIN-dot preference to its default off state instead of carrying the previous secret's opt-in over.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `pin_dots_empty_pin_notice` | PIN dots need a PIN of at least 1 digit. Your vault currently opens with a keyfile only, so there is no PIN length to show. | PIN noktaları en az 1 haneli bir PIN gerektirir. Kasanız şu anda yalnızca anahtar dosyasıyla açılıyor; gösterilecek bir PIN uzunluğu yok. | Shown instead of silently leaving PIN dots off when enabling it after authenticating with an empty secret (keyfile-only vault); the toggle row stays visible so the 0 length is not disclosed by its disappearance |

Each `<lang>_translation_comparison.md` ends with a `## PIN dots empty-PIN notice (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart.

### Vault keyfile pick-title wording (this revision)

One existing fork-only ADR 0012 Phase 3 key (`vault_keyfile_pick_title`) was shortened across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) from "Choose an existing .keyx or any file" to "Choose an existing keyfile" so the picker action label stays concise and matches the keyfile terminology across creation and unlock modals.

| Key | English | Turkish | Description |
|---|---|---|---|
| `vault_keyfile_pick_title` | Choose an existing keyfile | Mevcut bir anahtar dosyası seç | Option to select an existing file as keyfile (creation/add and unlock modals) |

Each `<lang>_translation_comparison.md` ends with a `## Vault keyfile pick-title wording (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart, and the existing table row for this key carries the same updated wording.

### Post-reboot credential gate wording — device disambiguation (this revision)

One existing fork-only ADR 0012 Phase 2 key (`require_password_after_reboot`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) to name the device explicitly, so the settings switch cannot be read as asking for credentials after the app restarts (it applies on the first unlock after a device reboot, not after an app restart). The resource key name is unchanged; only the displayed label changed.

| Key | English | Turkish | Description |
|---|---|---|---|
| `require_password_after_reboot` | Require credentials after device reboot | Cihaz yeniden başlatıldıktan sonra giriş bilgilerini iste | Settings switch requiring credentials on the first unlock after device reboot (device now named explicitly; previously "Require credentials after reboot" / "Yeniden başlatma sonrası giriş bilgilerini iste") |

| Locale | File | `require_password_after_reboot` |
|---|---|---|
| English (`values/`) | `values/strings.xml` | Require credentials after device reboot |
| Türkçe (`values-tr/`) | `values-tr/strings.xml` | Cihaz yeniden başlatıldıktan sonra giriş bilgilerini iste |
| Azerbaijani (`values-az/`) | `values-az/strings.xml` | Cihaz yenidən başlatıldıqdan sonra giriş məlumatlarınızı tələb et |
| Deutsch (`values-de/`) | `values-de/strings.xml` | Zugangsdaten nach dem Neustart des Geräts anfordern |
| Español — Standard (`values-es/`) | `values-es/strings.xml` | Pedir credenciales tras reiniciar el dispositivo |
| Español — Latin America (`values-b+es+419/`) | `values-b+es+419/strings.xml` | Pedir credenciales tras reiniciar el dispositivo |
| Español — US (`values-es-rUS/`) | `values-es-rUS/strings.xml` | Pedir credenciales tras reiniciar el dispositivo |
| 日本語 (`values-ja/`) | `values-ja/strings.xml` | デバイスの再起動後に認証情報を要求する |
| Norsk bokmål (`values-nb-rNO/`) | `values-nb-rNO/strings.xml` | Krev legitimasjon etter omstart av enheten |
| Norsk nynorsk (`values-nn/`) | `values-nn/strings.xml` | Krev påloggingsinformasjon etter omstart av eininga |
| 繁體中文 (`values-zh-rTW/`) | `values-zh-rTW/strings.xml` | 裝置重新啟動後需要登入資訊 |

Each `<lang>_translation_comparison.md` ends with a `## Post-reboot credential gate wording — device disambiguation (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart, and the existing table rows for this key carry the same updated wording.

### Vault disconnect & management wording (this revision)

Added 4 new fork-only keys (`disconnect_encrypted_vault`, `disconnect_encrypted_vault_action`, `disconnect_encrypted_vault_confirm`, `encrypted_vault_disconnected`) and reworded 2 existing fork-only keys (`create_encrypted_vault`, `empty_encrypted_vault`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). Disconnecting the vault hides it in the app and returns to plain gallery mode without deleting or decrypting any files on disk; `create_encrypted_vault` now reflects both creating and choosing a vault, and `empty_encrypted_vault` now explicitly says "Delete" instead of "Reset".

| Key (`name`) | Change | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|---|
| `create_encrypted_vault` | **Updated** | Create or choose encrypted vault | Şifreli kasa oluştur veya seç | Vault setup row shown when no active vault is connected (covers create, use existing, and archived) |
| `empty_encrypted_vault` | **Updated** | Delete encrypted vault | Şifreli kasayı sil | Destructive vault deletion row in Vault management (replaces misleading "Reset" wording) |
| `disconnect_encrypted_vault` | **New** | Disconnect encrypted vault | Şifreli kasa bağlantısını kes | Vault management row above Archive/Delete to stop using the active vault without deleting or decrypting disk files |
| `disconnect_encrypted_vault_action` | **New** | Disconnect | Bağlantıyı kes | Positive confirmation button in the disconnect vault dialog |
| `disconnect_encrypted_vault_confirm` | **New** | Your encrypted files will stay intact on disk and will not be deleted or decrypted. The app will hide the vault and behave as a normal gallery until you reconnect it via Settings → Create or choose encrypted vault. | Şifreli dosyalarınız diskte kalmaya devam eder; silinmez ve şifresi çözülmez. Uygulama kasayı gizler ve Ayarlar → Şifreli kasa oluştur veya seç üzerinden yeniden bağlayana kadar normal galeri gibi çalışır. | Confirmation dialog message explaining that disconnect is non-destructive and reversible |
| `encrypted_vault_disconnected` | **New** | Encrypted vault disconnected | Şifreli kasa bağlantısı kesildi | Toast confirmation after disconnecting the active vault |

Each `<lang>_translation_comparison.md` ends with a `## Vault disconnect & management wording (this revision)` 6-row comparison table pairing the English source entry with its localized counterpart, and the existing table rows for `create_encrypted_vault` and `empty_encrypted_vault` carry the updated wording.

### Same-keyfile replacement guard & remember-location note (this revision)

Added 2 new fork-only keys (`vault_keyfile_same_file_title`, `vault_keyfile_same_file_body`) and updated 1 existing fork-only key (`vault_keyfile_remember_security_note`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). The same-keyfile guard prevents a no-op Argon2id header re-wrap and preserves biometric/remembered-location state when the user picks their current keyfile (or a byte-identical copy); `vault_keyfile_remember_security_note` now explains both the convenience of not picking the file manually on every unlock and the deniability trade-off.

| Key (`name`) | Change | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|---|
| `vault_keyfile_same_file_title` | **New** | Same keyfile selected | Aynı anahtar dosyası seçildi | Notice dialog title when replacement pick matches the current keyfile material |
| `vault_keyfile_same_file_body` | **New** | This file matches your current keyfile. Choose a different file to replace it. | Bu dosya mevcut anahtar dosyanızla aynı. Değiştirmek için farklı bir dosya seçin. | Notice dialog body instructing the user to pick a different file |
| `vault_keyfile_remember_security_note` | **Updated** | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | Konum kaydedilirse kasaya her girişinizde anahtar dosyası konumunu elle seçmek zorunda kalmazsınız, ancak anahtar dosyası kullandığınız başkaları tarafından öğrenilir. Gizlemek isterseniz kapalı tutun. | Security note explaining convenience and deniability trade-off of remembering keyfile location |

Each `<lang>_translation_comparison.md` ends with a `## Same-keyfile replacement guard & remember-location note (this revision)` 3-row comparison table pairing the English source entry with its localized counterpart, and the existing table row for `vault_keyfile_remember_security_note` carries the same updated wording.

### Vault background & timeout FAQ (this revision)

Added 2 new fork-only FAQ keys (`faq_vault_timeout_title`, `faq_vault_timeout_text`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). The FAQ entry explains immediate RAM key & viewing-cache wiping on background/screen-off, the 30-minute in-place resume behind `VaultLockActivity`, and the curtain-protected redirect to the normal gallery home screen after >30 minutes or OS process termination.

| Key (`name`) | Change | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|---|
| `faq_vault_timeout_title` | **New** | What happens if I switch apps or turn off the screen while inside the Encrypted Vault? | Şifreli kasadayken başka bir uygulamaya geçersem veya ekranı kapatırsam ne olur? | FAQ question title explaining vault backgrounding, screen-off, and 30-minute expiry behavior |
| `faq_vault_timeout_text` | **New** | Whenever you leave the app or turn off the screen while inside the Encrypted Vault, the encryption keys and viewing caches are wiped from memory immediately. (If a vault file operation is actively running, only the keys needed to finish that transfer stay in memory until it completes, while viewing caches are still cleared right away.)\n\n• Returning within 30 minutes: After unlocking on the full-screen lock gate with your password, PIN, or biometrics, you can continue right where you left off.\n\n• Returning after more than 30 minutes (or after the system stops the background process): For security and privacy, the vault session closes completely and takes you straight back to the normal gallery home screen without even showing a vault unlock screen. You can open the Encrypted Vault again from the normal gallery whenever you need it. | Şifreli kasadayken başka bir uygulamaya geçtiğinizde veya ekranı kapattığınızda, şifreleme anahtarları ve geçici görüntü önbellekleri bellekten anında silinir. (Arka planda devam eden bir kasa dosya işlemi varsa yalnızca işlem süresince gerekli anahtarlar korunur; görüntüleme önbellekleri yine anında temizlenir ve işlem biter bitmez anahtarlar da silinir.)\n\n• 30 dakika içinde geri dönerseniz: Tam ekran kilit ekranında parolanızı, PIN\'inizi veya biyometrik doğrulamayı girdikten sonra kaldığınız albüm veya dosyadan devam edebilirsiniz.\n\n• 30 dakikadan uzun süre sonra veya sistem uygulamayı arka planda sonlandırdığında geri dönerseniz: Güvenlik ve gizlilik için kasa oturumu tamamen kapatılır ve parola ekranı dahi gösterilmeden doğrudan normal galeri ana sayfasına yönlendirilirsiniz. Kasaya yeniden girmek için normal galeriden şifreli kasayı tekrar açabilirsiniz. | FAQ answer covering immediate RAM wipe, 30-minute lock-gate resume, and >30-minute/process-death redirect to the normal gallery |

Each `<lang>_translation_comparison.md` ends with a `## Vault background & timeout FAQ (this revision)` 2-row comparison table pairing every English source entry with its localized counterpart.

### Device-owner prompt wording (this revision)

One existing fork-only key (`device_owner_verify_subtitle`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) from "biometric or device PIN" to "biometric or device screen lock", because Android's `DEVICE_CREDENTIAL` prompt adapts to the device's configured PIN, pattern, or alphanumeric password. Device-owner verification uses `BIOMETRIC_WEAK | DEVICE_CREDENTIAL` on every supported API level (non-crypto check, no strong-biometric requirement); vault biometric unlock and enrollment remain `BIOMETRIC_STRONG`-only. The key count is unchanged; the affected comparison table rows and each report's `(this revision)` section carry the updated wording.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `device_owner_verify_subtitle` | Confirm with your biometric or device screen lock to continue. The vault password is not required. | Devam etmek için biyometrik verinizle veya cihaz ekran kilidinizle onaylayın. Kasa parolası gerekmez. | Device-owner confirmation prompt subtitle; uses the system screen-lock UI matching the user's PIN, pattern, or password |

### Device-owner screen-lock button (this revision)

One new fork-only key (`device_owner_use_screen_lock`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales), raising the app-owned totals to `921 <string>` (`875` translatable) and `6 <plurals>` = `927` entries (`881` translatable). Device-owner verification is two-stage: a biometric-only prompt (weak/Class 2 or strong) is shown first when a biometric can authenticate; its negative button ("Use device screen lock") or a biometric unavailability/lockout/timeout error falls back to the device credential prompt (PIN, pattern, or alphanumeric password), while Back/cancel aborts. Vault biometric unlock and enrollment remain `BIOMETRIC_STRONG`-only. Each `<lang>_translation_comparison.md` ends with a `## Device-owner screen-lock button (this revision)` section pairing the English source with its localized counterpart.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `device_owner_use_screen_lock` | Use device screen lock | Cihaz ekran kilidini kullan | Negative button on the biometric-only device-owner prompt; selects the screen-lock fallback |


### Share preparation progress (this revision)

Three new fork-only keys (`share_preparing_title`, `share_preparing_single`, `share_preparing_progress`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales), raising the app-owned totals to `924 <string>` (`878` translatable) and `6 <plurals>` = `930` entries (`884` translatable). They power the cancelable share-preparation progress dialog shown after a universal 250 ms debounce for uncached supported files (skipped entirely when nothing needs sanitizing or every file hits the verified 10-minute in-memory reuse cache). Each `<lang>_translation_comparison.md` ends with a `## Share preparation progress (this revision)` 3-row table pairing the English source entries with their localized counterparts.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `share_preparing_title` | Preparing to share | Paylaşıma hazırlanıyor | Title of the cancelable share-preparation progress dialog |
| `share_preparing_single` | Preparing media… | Medya hazırlanıyor… | Progress status text for a single image or video being sanitized before sharing (video percentage appended when known) |
| `share_preparing_progress` | Preparing (%1$d/%2$d)… | Hazırlanıyor (%1$d/%2$d)… | Progress status text showing current/total items during a multi-file share sanitization |


### Metadata removal FAQ (this revision)

Two new fork-only FAQ keys (`faq_metadata_removal_title`, `faq_metadata_removal_text`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales), raising the app-owned totals to `926 <string>` (`880` translatable) and `6 <plurals>` = `932` entries (`886` translatable). The FAQ entry explains both removal paths (Settings temporary cleaned copy with fail-closed abort & 250 ms debounced cancelable dialog vs Properties permanent in-place removal), supported formats, the video exception in Location only vs Comprehensive metadata, the `Pictures/Calypso/Shared` / `Movies/Calypso/Shared` 30-minute cleanup window, and the 10-minute verified reuse cache (including temporary random suffix reuse). Each `<lang>_translation_comparison.md` ends with a `## Metadata removal FAQ (this revision)` 2-row comparison table pairing every English source entry with its localized counterpart.

| Key (`name`) | English (`values/strings.xml`) | Turkish (`values-tr/strings.xml`) | Purpose |
|---|---|---|---|
| `faq_metadata_removal_title` | How does metadata removal work? | Metadata silme nasıl çalışır? | FAQ question title explaining how metadata removal works across Settings and Properties |
| `faq_metadata_removal_text` | Calypso Gallery offers two separate ways to remove metadata:\n\n• Settings → Clear metadata before sharing: Creates a cleaned temporary copy and leaves your original file untouched. If cleaning fails or you cancel, sharing is stopped and any incomplete temporary copy is deleted. For slower jobs, a cancelable progress dialog appears after 250 ms.\n• Properties → Remove metadata: Modifies the original file in place permanently and cannot be undone.\n\nSupported formats:\n• Images (JPG/JPEG, PNG, WebP): The container is rewritten while preserving pixels, dimensions, orientation, and color profile.\n• Videos (MP4/MOV): Losslessly remuxed while preserving video/audio quality and orientation.\n• Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV, and others) cannot be rewritten safely, so they are shared as-is when sharing and skipped in Properties.\n\nLocation only vs Comprehensive metadata:\n• For images, Location only removes GPS tags (EXIF and XMP GPS) while keeping camera details and capture date. Comprehensive metadata removes standard non-dimension EXIF, IPTC, XMP, and supported container metadata, and anonymizes the shared filename. Dimensions, orientation, color profile, trailing data (such as Motion Photo payloads), or encoded stream metadata (such as video SEI) may remain.\n• For videos, remuxing removes standard container metadata (location, device, and creation tags). When sharing, Location only still remuxes MP4/MOV videos so GPS coordinates are never leaked (keeping the original base name with a random suffix). In Properties, removing GPS only skips videos so your original file's capture date and device details are not permanently erased.\n\nTemporary share copies & 10-minute cache:\n• Cleaned share copies are stored under Pictures/Calypso/Shared (images) and Movies/Calypso/Shared (videos), hidden from galleries with a .nomedia marker, and deleted automatically after 30 minutes.\n• Re-sharing the exact same unmodified file in the same mode within 10 minutes reuses the existing verified copy so large videos are not remuxed twice (leaving at least 20 minutes before cleanup, and reusing the same temporary random filename suffix during that window). | Calypso Galeri metadata silmek için iki farklı yöntem sunar:\n\n• Ayarlar → Paylaşmadan önce metaverileri temizle: Temizlenmiş geçici bir kopya oluşturur ve orijinal dosyanıza dokunmaz. Temizleme başarısız olursa veya iptal ederseniz paylaşım durdurulur ve yarım kalan geçici kopya silinir. Daha uzun süren işlemlerde 250 ms sonra iptal edilebilir bir ilerleme penceresi açılır.\n• Özellikler → Metaverileri kaldır: Orijinal dosyayı doğrudan ve kalıcı olarak değiştirir; bu işlem geri alınamaz.\n\nDesteklenen formatlar:\n• Görseller (JPG/JPEG, PNG, WebP): Pikseller, boyutlar, yön ve renk profili korunarak konteyner yeniden yazılır.\n• Videolar (MP4/MOV): Görüntü/ses kalitesi ve yön korunarak kayıpsız yeniden paketleme (remux) yapılır.\n• Diğer formatlar (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV vb.) güvenle yeniden yazılamadığı için paylaşımda olduğu gibi gönderilir, Özellikler'de ise atlanır.\n\nSadece konum ve Kapsamlı meta veri farkı:\n• Görsellerde Sadece konum, kamera bilgisi ve çekim tarihini koruyarak yalnızca GPS etiketlerini (EXIF ve XMP GPS) siler. Kapsamlı meta veri temizleme ise boyut dışındaki standart EXIF, IPTC, XMP ve desteklenen konteyner metaverilerini kaldırır ve paylaşım dosya adını anonimleştirir. Boyut, yön, renk profili, dosya sonu ek verileri (ör. Motion Photo) veya kodlanmış akış içi veriler (ör. video SEI) kalabilir.\n• Videolarda remux işlemi standart konteyner metaverilerini (konum, cihaz ve oluşturma etiketleri) kaldırır. Paylaşım sırasında GPS sızıntısını önlemek için Sadece konum modunda da MP4/MOV videolar remux edilir (dosya adı yalnızca rastgele bir son ek alır). Özellikler'deki yerinde silmede ise orijinal videonun tarih ve cihaz bilgilerini kalıcı olarak silmemek için Sadece konum seçeneği videoları atlar.\n\nGeçici paylaşım kopyaları ve 10 dk önbellek:\n• Temizlenmiş kopyalar Pictures/Calypso/Shared (görseller) ve Movies/Calypso/Shared (videolar) altında .nomedia ile gizli olarak tutulur ve 30 dakika sonra otomatik silinir.\n• Aynı değiştirilmemiş dosya aynı kipte 10 dakika içinde yeniden paylaşılırsa (büyük videoları ikinci kez remux etmemek için) doğrulanmış mevcut kopya yeniden kullanılır. Bu durumda silinmeden önce en az 20 dakika süre kalır ve o 10 dakikalık pencerede aynı geçici rastgele dosya adı son eki kullanılır. | FAQ answer covering temp copy vs in-place removal, supported formats, video Location-only exception, 250 ms debounced dialog, 30-min cleanup, and 10-min cache |
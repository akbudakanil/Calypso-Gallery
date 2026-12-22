# Traditional Chinese (Taiwan, values-zh-rTW) Translation Audit, Revision & English 1-to-1 Comparison

## New fork strings - bottom actions, view switch, biometrics and vault UI (16 keys)

Added to `values-zh-rTW/strings.xml`. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_bottom_action_names` | Show action names in the bottom action bar | 在底部動作列顯示動作名稱 | Fullscreen media setting, default ON |
| 2 | `show_albums` | Show albums | 顯示相簿 | Files-view overflow item that returns to the album view |
| 3 | `vault_biometric_offer_title` | Biometric access to the vault | 保險箱生物辨識存取 | One-time offer after first vault creation |
| 4 | `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | 使用指紋或臉部取代輸入登入資訊來開啟保險箱。您不需要再次輸入登入資訊。 | Same |
| 5 | `vault_biometric_offer_accept` | Set up biometric access | 設定生物辨識存取 | Positive button |
| 6 | `vault_biometric_offer_decline` | Not now | 稍後再說 | Negative button |
| 7 | `password_strength_bad` | Very weak | 非常弱 | Vault password strength |
| 8 | `password_strength_poor` | Weak | 弱 | Vault password strength |
| 9 | `password_strength_weak` | Fair | 普通 | Vault password strength |
| 10 | `password_strength_good` | Strong | 強 | Vault password strength |
| 11 | `password_strength_excellent` | Very strong | 非常強 | Vault password strength |
| 12 | `password_strength_hint` | A longer password with mixed characters is harder to crack. | 較長且混合各種字元的密碼較難破解。 | Shown before typing |
| 13 | `vault_unlock_time_unit` | s | 秒 | Localized seconds unit |
| 14 | `search_in_storage` | Search in storage | 在儲存空間中搜尋 | Second option in unencrypted copy destination picker |
| 15 | `password_must_be_at_least_4_characters` | Password must be at least 4 characters long | 密碼至少需要 4 個字元 | Alphanumeric minimum length |
| 16 | `biometric_disable_confirmation` | Confirm your biometric identity to disable biometric vault access | 確認您的生物辨識身分以停用保險箱的生物辨識存取 | Shown in biometric confirmation prompt |

## ADR 0003 — resumable file operations (7 new keys)

Added to `values-zh-rTW/strings.xml`. Placeholders (`%1$s`, `%2$s`, `%1$d`) are preserved exactly; Taiwanese Traditional Chinese wording (資料／檔案／繼續).

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `space_unverified_warning` | Free space could not be verified (%2$s). About %1$s is required; the operation will be attempted and may stop if space runs out. | 無法確認可用空間（%2$s）。約需要 %1$s；仍會嘗試執行此操作，但若空間不足可能會中斷。 | SAF/OTG free-space warning; `%1$s` = required size, `%2$s` = reason |
| 2 | `resume_operations_title` | Interrupted operations | 中斷的操作 | One-time process-death dialog title |
| 3 | `resume_operations_message` | %1$d operation(s) were interrupted. No data was lost — continue where they stopped? | 有 %1$d 項操作已中斷。資料未遺失，要從中斷處繼續嗎？ | `%1$d` = interrupted operation count |
| 4 | `resume_continue` | Continue | 繼續 | Positive dialog button |
| 5 | `resume_later` | Not now | 稍後 | Negative dialog button |
| 6 | `resume_done` | Operations completed. | 操作已完成。 | Success toast after resume |
| 7 | `resume_failed` | Some operations could not be completed; source files were preserved. | 部分操作無法完成；來源檔案已保留。 | Failure toast; no data loss |
| 8 | `space_unverified_title` | Free space unverified | 無法確認可用空間 | Explicit-consent dialog title for SAF/OTG free space |
| 9 | `space_continue_anyway` | Continue anyway | 仍要繼續 | Positive button: proceed without a verified space reading |

> **Scope:** `app/src/main/res/values-zh-rTW/strings.xml` was audited against `app/src/main/res/values/strings.xml` and `fossify-commons` (`values-zh-rTW`). 14 existing entries with mistranslations, Mainland Chinese phrasing, terminology mismatches, or formatting bugs were revised, and all 50 missing strings were translated into Taiwanese Traditional Chinese (`zh-rTW`) and added, bringing `values-zh-rTW` to full parity (347 `<string>` + 2 `<plurals>` = 349 resource entries; 372 total comparison rows including English `one`/`other` plural forms and 29 `fossify-commons` UI keys). Nine keys that were missing from `values-zh-rTW/strings.xml` were translated and added (`number_of_items`, `random`, `shuffle`, `stop_showing_excluded`, `copy_to_clipboard`, `encrypt`, `decrypt`, `encrypt_album`, `decrypt_album`), and eleven existing entries were revised so that files and albums use the new \"encrypt / decrypt\" wording and so that the favorites import/export labels mention virtual albums as well. Subsequently, 22 additional keys were localized in `values-zh-rTW/strings.xml`, `hide_folder_description` was removed, and `default_hidden_album` was marked `translatable="false"` (`Default Secret Album`), bringing `values-zh-rTW/strings.xml` to 372 `<string>` + 2 `<plurals>` = 374 resource entries and 393 total comparison rows.
> **Key Terminology:** `Settings` → `設定` · `Default` → `預設` / `系統預設` · `Folder` → `資料夾` · `Album` → `相簿` · `Encrypted Vault` → `加密保險箱` · `Hidden` → `隱藏` · `Excluded` → `已排除` · `Password` → `密碼` · `Alphanumeric` → `英數字` · `Encrypt / Decrypt` → `加密 / 解密` · `Copy to` → `複製` (matches `fossify-commons`) · `Clipboard` → `剪貼簿` · `Search` → `搜尋` (inherited from `fossify-commons`)

## 1. Audit of Existing Translations & Newly Added Entries

### 1.1 Review of 14 Revised Existing Translations

|   # | Key (`name`)                          | Old `values-zh-rTW`                                                                          | New `values-zh-rTW`                                                                 | Reason / Notes                                                                                                            |
| --: | ------------------------------------- | -------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| 1 | `share_resized` | 共享調整尺寸後的版本 | 分享調整大小後的版本 | Replaced Mainland term `共享` with standard Taiwan UI term `分享` |
|   2 | `portraits`                           | 直向                                                                                           | 人像                                                                                  | **Fixed mistranslation:** `TYPE_PORTRAITS` filters Portrait mode photo folders (`IMG_*`), not vertical screen orientation |
|   3 | `other_aspect_ratio`                  | 其它                                                                                           | 其他                                                                                  | Standardized character usage with `other_folder` (`其他資料夾`)                                                                |
|   4 | `by_last_modified_daily`              | 最後修改 （按日）                                                                                    | 最後修改（按日）                                                                            | Removed stray space before `（按日）` for consistency with `最後修改（按月）`, `拍攝日期（按日）`, `拍攝日期（按月）`                                 |
|   5 | `compromise`                          | 妥協                                                                                           | 折衷                                                                                  | Improved Taiwan UI terminology for `PRIORITY_COMPROMISE` under `檔案讀取優先權`                                                  |
| 6 | `password_protect_excluded` | 密碼保護以隱藏特定資料夾 | 以密碼保護已排除資料夾的顯示 | **Fixed meaning:** previously confused `excluded` (`已排除`) with `hidden` (`隱藏`) |
| 7 | `toggle_file_visibility` | 檔案顯示 | 切換檔案顯示／隱藏 | Clarified toggle action to match `toggle_favorite` (`切換我的最愛`) |
| 8 | `faq_16_text_extra` | 或者，您也可以通過您的裝置設定授予此相簿存取所有檔案的權限，這將允許我們顯示隱藏項目並使檔案操作更為可靠。 | 或者，您也可以透過裝置設定授予此圖庫「所有檔案存取權」，即可顯示隱藏項目並讓檔案操作更加穩定。 | Replaced Mainland term `通過` with Taiwanese `透過` |
| 9 | `faq_18_text` | …嘗試在裝置設定中找到您的預設影片播放器，然後對其進行清除其預設值。… | 我們的應用程式絕無任何廣告。如果您在播放影片時看到廣告，代表您正在使用其他應用程式的影片播放器。請在裝置設定中找到目前的預設影片播放器，然後點選「清除預設值」。下次播放影片時，系統便會顯示應用程式選擇器，讓您選擇想使用的播放器。 | Fixed duplicated phrasing (`對其進行清除其預設值`) |
| 10 | `excluded_activity_placeholder` | 排除資料夾功能僅在 Fossify 圖片庫中排除選定的資料夾及其所有子資料夾，供其他應用程式正常顯示。\n(raw newlines)\n如要同時在其他應用程式中隱藏，請使用隱藏功能。 | 排除資料夾只會在 Calypso 圖庫中隱藏該資料夾及其子資料夾，其他應用程式仍會正常顯示。\n\n若要同時在其他應用程式中隱藏，請使用「隱藏」功能。 | Removed stray literal line breaks before `\n` and standardized app name to `Fossify 圖庫` |
| 11 | `exclude_folder_description` | 僅在 Fossify 圖片庫中排除選定的資料夾及其所有子資料夾。稍後可在設定中管理排除的資料夾。 | 僅在 Calypso 圖庫中排除選定的資料夾及其所有子資料夾。稍後可在「設定」中管理已排除的資料夾。 | Standardized app name to `Fossify 圖庫` |
| 12 | `faq_5_text` | …而隱藏則是系統級別的操作…這是通過在指定資料夾創建…像是相機、截圖和下載等資料夾。 | 「排除」只會在 Calypso 圖庫中隱藏該資料夾；「隱藏」則是系統層級的操作，也會在其他相簿應用程式中隱藏該資料夾。其原理是在指定資料夾內建立名為「.nomedia」的空白檔案，您也可以隨時使用任何檔案管理工具將其刪除。請注意，部分裝置不允許隱藏相機、螢幕截圖與下載等資料夾。 | Replaced Mainland terms (`級別`, `通過`, `創建`) with Taiwanese usage (`層級`, `透過`, `建立`, `螢幕截圖`) and standardized `Fossify 圖庫` |
| 13 | `overwrite_original` | 覆寫原始內容 | 覆寫原檔 | Clarified that the editor overwrites the original file |
| 14 | `on_video_tap` / `open_in_app_player` | 輕點影片 / 開啟應用程式內播放程式 | 輕觸影片時 / 開啟內建播放器 | Replaced Mainland `輕點` with `輕觸` (consistent with `輕觸螢幕邊緣`) and unified `播放器` with `open_system_default_player` |

*(Note: `on_video_tap` and `open_in_app_player` are listed together above for conciseness, totaling 15 adjusted string entries across 14 audit items.)*



### 1.2 Newly Added Fork-Only Strings (66 Keys)

These 66 strings were introduced by this fork (Calypso Gallery) and do not exist in the original Fossify Gallery:

| # | Key (`name`) | English (`values/strings.xml`) | Taiwanese (`values-zh-rTW/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `video_double_tap_duration` | Double-tap seek duration | 點兩下跳轉時間 | Video settings: double-tap forward/rewind seek interval; uses `點兩下` matching `allow_one_to_one_zoom` |
| 2 | `video_seek_duration_seconds` | %d seconds | %d 秒 | Used with durations 3, 5, 10, 15 via `String.format`; includes Taiwan CJK-number spacing |
| 3 | `create_virtual_album` | Create virtual album | 建立虛擬相簿 | Virtual albums section action |
| 4 | `new_virtual_album` | New album… | 新增相簿… | Action label for creating a new virtual album |
| 5 | `rename_virtual_album` | Rename album | 重新命名相簿 | Action label to rename a virtual album |
| 6 | `album_name` | Album name | 相簿名稱 | Input hint / label for album name |
| 7 | `virtual_folder_name` | Virtual album name | 虛擬相簿名稱 | Input hint / label for virtual album |
| 8 | `virtual_album_name_empty` | The album name cannot be empty | 相簿名稱不可為空 | Validation error when album name is empty |
| 9 | `virtual_album_exists` | An album with this name already exists | 已存在相同名稱的相簿 | Validation error when album name already exists |
| 10 | `add_to_virtual_album` | Add to virtual album | 加入虛擬相簿 | Menu action to add items to a virtual album |
| 11 | `remove_from_virtual_album` | Remove from virtual album | 從虛擬相簿中移除 | Menu action to remove items from a virtual album |
| 12 | `added_to_virtual_album` | Added to \"%s\" | 已加入「%s」 | Toast message using Taiwanese corner brackets `「%s」` |
| 13 | `already_in_virtual_album` | Already in \"%s\" | 已在「%s」中 | Toast message using Taiwanese corner brackets `「%s」` |
| 14 | `removed_from_virtual_album` | Removed from the album | 已從相簿中移除 | Toast message after removing items from an album |
| 15 | `delete_virtual_album_confirmation` | Delete the album %s? Only the album is removed, your photos and videos stay where they are. | 確定要刪除相簿 %s 嗎？僅會移除相簿本身，您的相片和影片仍會保留在原處。 | No extra quotes around `%s` (code passes quoted name or item count) |
| 16 | `virtual_album_empty` | This album is empty. Select items in any folder and use \"Add to virtual album\". | 此相簿為空。請在任意資料夾中選取項目，並使用「加入虛擬相簿」。 | References `add_to_virtual_album` (`加入虛擬相簿`) |
| 17 | `virtual_album_cannot_be_modified` | This action is not available for virtual albums | 此操作不適用於虛擬相簿 | Toast message when action is unsupported on virtual albums |
| 18 | `alphanumeric_password` | Alphanumeric | 英數字 | Tab label for the alphanumeric secret option; distinct from the generic password label |
| 19 | `repeat_password` | Repeat password | 再次輸入密碼 | Matches `fossify-commons` `repeat_pin` (`再次輸入PIN碼`) |
| 20 | `wrong_password` | Wrong password | 密碼錯誤 | Matches `fossify-commons` `wrong_pin` (`PIN碼錯誤`) |
| 21 | `encrypting_files` | Encrypting files… | 正在加密檔案… | Progress message using `正在…` style |
| 22 | `encrypting_folder` | Encrypting folder… | 正在加密資料夾… | Progress message using `正在…` style |
| 23 | `folder_encrypted_successfully` | Folder encrypted successfully | 資料夾加密成功 | Success message matching `圖片尺寸調整成功` |
| 24 | `decrypting_folder` | Decrypting folder… | 正在解密資料夾… | Progress message using `正在…` style |
| 25 | `folder_decrypted_successfully` | Folder decrypted successfully | 資料夾解密成功 | Success message matching `圖片尺寸調整成功` |
| 26 | `decrypting_files` | Decrypting files… | 正在解密檔案… | Progress message using `正在…` style |
| 27 | `place_finger_prompt` | Please place your finger on the fingerprint sensor | 請將手指放在指紋感應器上 | Matches `fossify-commons` `place_finger` terminology (`指紋感應器`) |
| 28 | `connect_at_least_4_dots_prompt` | Connect at least 4 dots | 請至少連接 4 個點 | Pattern lock validation prompt |
| 29 | `access_existing_secrets_prompt` | Do you want to access your existing Secrets folder? | 您要存取現有的 Secrets 資料夾嗎？ | Keeps literal folder name `Secrets` |
| 30 | `delete_and_recreate_secrets_prompt` | Existing Secrets folder will be deleted and a new one will be created. Are you sure? | 現有的 Secrets 資料夾將會被刪除並建立新的資料夾。確定要繼續嗎？ | Keeps literal folder name `Secrets` |
| 31 | `confirm_checkbox_label` | I confirm | 我確認 | Checkbox label, suffixed with countdown `(10)` in dialog |
| 32 | `secret_vault` | Encrypted Vault | 加密保險箱 | Vault feature title |
| 33 | `secret_vault_empty` | Encrypted Vault is empty | 加密保險箱為空 | Empty state placeholder for Encrypted Vault |
| - | `press_back_again_to_exit_vault` | Press back again to exit | 再按一次返回鍵即可離開 | Toast shown on first back press in hidden vault |
| - | `block_vault_screenshots` | Block screenshots in encrypted vault | 禁止在加密保險箱中擷取螢幕截圖 | Settings switch (default ON) blocking screenshots in encrypted vault |
| - | `block_screenshots_throughout_app` | Block screenshots throughout the app | 禁止在整個應用程式中擷取螢幕截圖 | Security card switch (default OFF, ADR 0015) blocking screenshots across the whole app |
| - | `block_screenshots_throughout_app_vault_note` | Also covers the encrypted vault | 同時涵蓋加密保險箱 | Dynamic note under global screenshot switch when enabled (ADR 0015) |
| 34 | `confirm_decrypt_hidden_file` | Are you sure you want to decrypt the hidden file(s)? | 確定要解密隱藏的檔案嗎？ | Confirmation prompt for decrypting hidden file(s) |
| 35 | `copy_to_clipboard_disabled_in_vault` | Copying to clipboard is disabled while vault is unlocked for security. | 基於安全考量，保險箱解鎖期間已停用複製到剪貼簿功能。 | Security notice using `剪貼簿` matching `fossify-commons` |
| 36 | `open_system_language_settings` | Open system language settings | 開啟系統語言設定 | Neutral dialog button in language picker |
| 37 | `file_encrypted_successfully` | File encrypted successfully | 檔案加密成功  | Success toast after encrypting a single file |
| 38 | `files_encrypted_successfully` | Files encrypted successfully | 檔案加密成功  | Success toast after encrypting multiple files |
| 39 | `file_decrypted_successfully` | File decrypted successfully | 檔案解密成功    | Success toast after decrypting a single file |
| 40 | `files_decrypted_successfully` | Files decrypted successfully | 檔案解密成功    | Success toast after decrypting multiple files |
| 41 | `access_hidden_items_with_biometrics` | Access hidden items with biometrics | 使用生物辨識存取隱藏項目 | Settings switch, setup prompt title, and vault security dialog button |
| 42 | `enable_hidden_protection_first_prompt` | Please enable hidden item password protection first | 請先啟用隱藏項目的密碼保護 | Toast shown when enabling biometrics before hidden-item password protection |
| 43 | `biometric_unlock_vault` | Unlock encrypted vault | 解鎖加密保險箱 | BiometricPrompt title when unlocking the encrypted vault |
| 44 | `biometric_unlock_prompt` | Verify your biometric identity to access hidden items | 驗證您的生物辨識身分以存取隱藏項目 | BiometricPrompt subtitle when unlocking hidden items |
| 45 | `biometric_setup_prompt` | Confirm your biometric identity to enable biometric vault access | 確認您的生物辨識身分以啟用保險箱的生物辨識存取 | BiometricPrompt subtitle when enabling biometric vault access |
| 46 | `use_password_or_pin` | Use PIN / Password | 使用 PIN 碼 / 密碼 | BiometricPrompt negative button to fall back to PIN/password |
| 47 | `biometric_key_invalidated` | Biometric credentials have changed. Please enter your PIN or password. | 生物辨識憑證已變更，請輸入您的 PIN 碼或密碼。 | Toast shown when biometric credentials changed and Keystore key invalidated |
| 48 | `no_biometric_hardware_or_enrolled` | No biometric hardware or enrolled credentials found on this device | 此裝置上找不到生物辨識硬體或已註冊的憑證 | Toast shown when no biometric hardware or enrolled credentials exist |
| 49 | `default_hidden_album` | Default Secret Album | 預設隱藏相簿 | Settings / picker label for default hidden album |
| 50 | `select_hidden_album` | Select Encrypted Album | 選擇加密相簿 | Dialog title for choosing the target encrypted album |
| 51 | `create_new_hidden_album` | Create New Encrypted Album | 建立新加密相簿 | Action label to create a new encrypted album |
| 52 | `new_hidden_album` | New encrypted album | 新加密相簿 | Input hint / default label for a new encrypted album |
| 53 | `hidden_album_name_empty` | Album name cannot be empty | 相簿名稱不能為空 | Validation error when hidden album name is blank |
| 54 | `file_hidden_to_album` | File encrypted to \"%s\" | 檔案已加密至「%s」 | Success toast after encrypting a single file into album `%s` |
| 55 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d 個檔案已加密至「%2$s」 | Success toast after encrypting `%1$d` files into album `%2$s` |

### 1.3 Newly Added Translations for Strings Already Present in the Original Fossify Gallery (3 Keys)

These 3 strings already exist in the original Fossify Gallery (upstream); only the translations below were newly added in this fork:

| # | Key (`name`) | English (`values/strings.xml`) | Taiwanese (`values-zh-rTW/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `enter_password` | Enter password | 輸入密碼 | Matches `fossify-commons` `enter_password` (`輸入密碼`) |
| 2 | `system_default` | System default | 系統預設 | Matches `fossify-commons` `system_default` (`系統預設`) |
| 3 | `language` | Language | 語言 | Matches `fossify-commons` `language` (`語言`) |

### 1.4 `fossify-commons` Inherited UI Strings (29 Keys)

All 29 shared UI keys below are already localized in `org.fossify:commons:7.1.3` (`res/values-zh-rTW/values-zh-rTW.xml`); no local override in `values-zh-rTW/strings.xml` was required (the last 13 keys were verified as fully translated in this revision):

| # | Key (`name`) | English (`fossify-commons`) | Taiwanese (`fossify-commons`) | Source / Notes |
|---:|---|---|---|---|
| 1 | `change_date_and_time_format` | Change date and time format | 更改日期和時間格式 | Inherited from `fossify-commons` (Settings) |
| 2 | `password_protect_file_deletion` | Password protect file deletion and moving | 保護檔案刪除和移動 | Inherited from `fossify-commons` (Settings) |
| 3 | `keep_last_modified` | Keep old last-modified value at file operations | 變更檔案後仍保留原有的最後修改日期 | Inherited from `fossify-commons` (Settings) |
| 4 | `clear_cache` | Clear cache | 清除快取 | Inherited from `fossify-commons` (Settings) |
| 5 | `export_settings` | Export settings | 匯出設定 | Inherited from `fossify-commons` (Settings) |
| 6 | `import_settings` | Import settings | 匯入設定 | Inherited from `fossify-commons` (Settings) |
| 7 | `temporarily_show_excluded` | Temporarily show excluded | 暫停排除項目 | Inherited from `fossify-commons` (Options menu) |
| 8 | `change_view_type` | Change view type | 顯示方式 | Inherited from `fossify-commons` (Options menu) |
| 9 | `contributors` | Contributors | 貢獻者 | Inherited from `fossify-commons` (About) |
| 10 | `known_issues` | Known issues | 已知問題 | Inherited from `fossify-commons` (About) |
| 11 | `donate_to_fossify` | Donate to Fossify | 贊助 Fossify | Inherited from `fossify-commons` (About) |
| 12 | `privacy_policy` | Privacy policy | 隱私政策 | Inherited from `fossify-commons` (About) |
| 13 | `create_shortcut` | Create shortcut | 建立捷徑 | Inherited from `fossify-commons` (CAB / ViewPager menu) |
| 14 | `print` | Print | 列印 | Inherited from `fossify-commons` (ViewPager menu) |
| 15 | `search_files` | Search files | 搜尋檔案 | Inherited from `fossify-commons` (Search bar hint) |
| 16 | `search_folders` | Search folders | 搜尋資料夾 | Inherited from `fossify-commons` (Search bar hint) |
| 17 | `manage_excluded_folders` | Manage excluded folders | 管理排除的資料夾 | Inherited from `fossify-commons` (Settings); verified translated in this revision |
| 18 | `exclude` | Exclude | 排除 | Inherited from `fossify-commons` (Album selection / long-press menu); verified translated in this revision |
| 19 | `exclude_folder` | Exclude folder | 排除資料夾 | Inherited from `fossify-commons` (Options menu); verified translated in this revision |
| 20 | `lock_folder` | Lock folder | 上鎖資料夾 | Inherited from `fossify-commons` (Album selection / long-press menu); verified translated in this revision |
| 21 | `change_cover_image` | Change cover image | 更換封面圖片 | Inherited from `fossify-commons` (Album selection / long-press menu); verified translated in this revision |
| 22 | `select_photo` | Select photo | 選擇相片 | Inherited from `fossify-commons` (Album selection, "Change cover image" dialog); verified translated in this revision |
| 23 | `use_default` | Use default | 使用預設 | Inherited from `fossify-commons` (Album selection, "Change cover image" dialog); verified translated in this revision |
| 24 | `column_count` | Column count | 欄數 | Inherited from `fossify-commons` (Main screen and in-album Options menu); verified translated in this revision |
| 25 | `open_the_recycle_bin` | Open the recycle bin | 開啟回收桶 | Inherited from `fossify-commons` (In-album Options menu); verified translated in this revision |
| 26 | `grid` | Grid | 格狀 | Inherited from `fossify-commons` (In-album Options menu, view type); verified translated in this revision |
| 27 | `list` | List | 列表 | Inherited from `fossify-commons` (In-album Options menu, view type); verified translated in this revision |
| 28 | `resize` | Resize | 調整尺寸 | Inherited from `fossify-commons` (Selection CAB menu); verified translated in this revision |
| 29 | `version_placeholder` | Version %s | 版本 %s | Inherited from `fossify-commons` (About screen version text); verified translated in this revision |

### Newly Added Missing Translations (9 Keys) & Revised Entries (11 Keys)

Nine keys that were missing from `values-zh-rTW/strings.xml` were translated and added, and eleven existing entries were revised so that files and albums use the new \"encrypt / decrypt\" wording and so that the favorites import/export labels mention virtual albums as well.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `number_of_items` | Number of items | 項目數 | Sorting option shown in the album view only; overridden locally because it is missing in `fossify-commons` for this locale |
| 2 | `random` | Random | 隨機 | Sorting option offered in every sorting state; overridden locally because it is missing in `fossify-commons` for this locale |
| 3 | `shuffle` | Shuffle | 隨機排列 | Fullscreen viewer action that randomizes the media order; app owned string that was only available in English |
| 4 | `stop_showing_excluded` | Stop showing excluded | 停止顯示已排除的項目 | Main screen options-menu action that ends the temporary preview of excluded folders |
| 5 | `copy_to_clipboard` | Copy to clipboard | 複製到剪貼簿 | Fullscreen viewer action that copies a file to the clipboard |
| 6 | `encrypt` | Encrypt | 加密 | Replaces the inherited `hide` label for files; files and albums are encrypted, not hidden |
| 7 | `decrypt` | Decrypt | 解密 | Replaces the inherited `unhide` label for files |
| 8 | `encrypt_album` | Encrypt album | 加密相簿 | Album (folder) context action that encrypts the album into the vault |
| 9 | `decrypt_album` | Decrypt album | 解密相簿 | Album (folder) context action that decrypts the album back to its original location |
| 10 | `export_favorite_paths` | Export favorites and virtual albums | 匯出我的最愛和虛擬相簿 | Settings label; renamed because virtual albums are exported together with the favorites |
| 11 | `import_favorite_paths` | Import favorites and virtual albums | 匯入我的最愛和虛擬相簿 | Settings label; renamed because virtual albums are imported together with the favorites |
| 12 | `file_encrypted_successfully` | File encrypted successfully | 檔案加密成功 | Success toast after encrypting a single file |
| 13 | `files_encrypted_successfully` | Files encrypted successfully | 檔案加密成功 | Success toast after encrypting multiple files |
| 14 | `file_decrypted_successfully` | File decrypted successfully | 檔案解密成功 | Success toast after decrypting a single file |
| 15 | `files_decrypted_successfully` | Files decrypted successfully | 檔案解密成功 | Success toast after decrypting multiple files |
| 16 | `file_hidden_to_album` | File encrypted to \"%s\" | 檔案已加密至「%s」 | Success toast after encrypting a single file into album `%s` |
| 17 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d 個檔案已加密至「%2$s」 | Success toast after encrypting `%1$d` files into album `%2$s` |
| 18 | `select_hidden_album` | Select Encrypted Album | 選擇加密相簿 | Dialog title for choosing the target encrypted album |
| 19 | `create_new_hidden_album` | Create New Encrypted Album | 建立新加密相簿 | Action label to create a new encrypted album |
| 20 | `new_hidden_album` | New encrypted album | 新加密相簿 | Input hint / default label for a new encrypted album |

### Newly Added UI, Backup, Encryption Confirmation & Vault Strings (22 Keys)

Following the previous audit, 22 additional keys were localized in `values-zh-rTW/strings.xml` (`create_new_encrypted_virtual_album` and `new_album` for vault destination dialogs, plus 20 strings covering backup export/import, auto-backup prompt, encryption confirmations, delete-behavior options, album lock/unlock labels, and progress notifications; `hide_folder_description` was removed from the app, and `default_hidden_album` was marked `translatable="false"` as `Default Secret Album`):

| # | Key (`name`) | English (`values/strings.xml`) | Taiwanese (`values-zh-rTW/strings.xml`) | Notes |
|---:|---|---|---|---|
| 1 | `create_new_encrypted_virtual_album` | Create new encrypted virtual album | 建立新的加密虛擬相簿 | Dialog option for creating an encrypted virtual album inside the vault |
| 2 | `new_album` | New album | 新增相簿 | Compact neutral button label in the move destination dialog |
| 3 | `filename_without_zip` | Filename (without .zip) | 檔案名稱（不含 .zip） | Input hint in the export favorites and virtual albums dialog |
| 4 | `favorites_already_exist` | You already have a favorites list | 您已經有一個我的最愛清單 | Dialog title when importing favorites while a favorites list already exists |
| 5 | `delete_existing_list` | Delete existing list | 刪除現有清單 | Radio option to replace the existing favorites list on import |
| 6 | `merge_lists` | Merge lists | 合併清單 | Radio option to merge imported favorites with the existing list |
| 7 | `confirm` | Confirm | 確認 | Positive button label in the favorites import conflict dialog |
| 8 | `confirm_encrypt_album` | Are you sure you want to encrypt this album? All of its media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | 確定要加密此相簿嗎？其中的所有媒體檔案都會被加密並移至加密保險箱，原始檔案將會被刪除。 | Confirmation prompt before encrypting a single album into the vault |
| 9 | `confirm_encrypt_albums` | Are you sure you want to encrypt the selected albums? All of their media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | 確定要加密所選相簿嗎？其中的所有媒體檔案都會被加密並移至加密保險箱，原始檔案將會被刪除。 | Confirmation prompt before encrypting multiple selected albums into the vault |
| 10 | `confirm_encrypt_file` | Are you sure you want to encrypt this file? It will be encrypted and moved to the encrypted vault. The original file will be deleted. | 確定要加密此檔案嗎？它將會被加密並移至加密保險箱，原始檔案將會被刪除。 | Confirmation prompt before encrypting a single file into the vault |
| 11 | `confirm_encrypt_files` | Are you sure you want to encrypt the selected files? They will be encrypted and moved to the encrypted vault. The original files will be deleted. | 確定要加密所選檔案嗎？它們將會被加密並移至加密保險箱，原始檔案將會被刪除。 | Confirmation prompt before encrypting multiple selected files into the vault |
| 12 | `confirm_encrypt_files_to_vault` | The selected files will be encrypted when they are copied into the encrypted vault. Do you want to continue? | 所選檔案複製到加密保險箱時將會被加密。是否要繼續？ | Confirmation prompt when copying unencrypted files into an encrypted vault destination |
| 13 | `encrypt_decrypt_notifications` | Encrypt / Decrypt | 加密 / 解密 | Notification channel name for ongoing encrypt/decrypt progress notifications |
| 14 | `allow_batch_renaming` | Allow batch renaming when multiple files are selected | 選取多個檔案時允許批次重新命名 | Retained in values/strings.xml for parity (its Settings switch was removed in a6a78d444) |
| 15 | `keep_original_remove_from_virtual_album` | Keep the original file, remove it only from this virtual album | 保留原始檔案，僅從此虛擬相簿中移除 | Checkbox in delete confirmation dialog when deleting from a virtual album |
| 16 | `keep_original_remove_from_favorites` | Keep the original file, remove it only from favorites | 保留原始檔案，僅從我的最愛中移除 | Checkbox in delete confirmation dialog when deleting from favorites |
| 17 | `delete_original_from_favorites_and_virtual_albums` | Delete the original version of a file when it is deleted from favorites and virtual albums | 從我的最愛和虛擬相簿刪除檔案時，一併刪除原始檔案 | Settings switch controlling default delete behavior from favorites and virtual albums |
| 18 | `cannot_target_encrypted_album` | Encrypted albums cannot be targeted for this operation | 加密相簿無法作為此操作的目標 | Toast shown when an encrypted album cannot be targeted for an operation |
| 19 | `cannot_mix_encrypted_and_unencrypted` | Cannot combine encrypted and unencrypted items in this operation | 此操作無法同時結合已加密與未加密的項目 | Toast shown when an operation attempts to combine encrypted and unencrypted items |
| 20 | `lock_album` | Lock album | 鎖定相簿 | Album selection menu action replacing lock_folder |
| 21 | `unlock_album` | Unlock album | 解鎖相簿 | Album selection menu action replacing unlock_folder |
| 23 | `auto_backup_favorites_and_virtual_albums` | Back up favorites and virtual albums to device storage | 將我的最愛和虛擬相簿備份至裝置儲存空間 | Settings switch under File operations (shown after first auto-backup prompt) |

## 2. Full 1-to-1 Comparison: English vs. Traditional Chinese (Taiwan)

| # | Key (`name`) | English (`values/strings.xml`) | Taiwanese (`values-zh-rTW/strings.xml`) |
|---:|---|---|---|
| 1 | `app_launcher_name` | Calypso Gallery | Calypso Gallery |
| 2 | `edit` | Edit | 編輯 |
| 3 | `open_camera` | Open camera | 開啟相機 |
| 4 | `hidden` | (hidden) | （已隱藏） |
| 5 | `excluded` | (excluded) | （已排除） |
| 6 | `pin_folder` | Pin folder | 釘選資料夾 |
| 7 | `unpin_folder` | Unpin folder | 取消釘選資料夾 |
| 8 | `pin_to_the_top` | Pin to the top | 釘選至頂端 |
| 9 | `show_all` | Show all folders content | 顯示全部資料夾內容 |
| 10 | `all_folders` | All folders | 全部資料夾 |
| 11 | `folder_view` | Switch to folder view | 切換為資料夾檢視 |
| 12 | `other_folder` | Other folder | 其他資料夾 |
| 13 | `show_on_map` | Show on map | 在地圖上顯示 |
| 14 | `unknown_location` | Unknown location | 未知的位置 |
| 15 | `volume` | Volume | 音量 |
| 16 | `brightness` | Brightness | 亮度 |
| 17 | `lock_orientation` | Lock orientation | 鎖定方向 |
| 18 | `unlock_orientation` | Unlock orientation | 解除鎖定方向 |
| 19 | `change_orientation` | Change orientation | 變更方向 |
| 20 | `force_portrait` | Force portrait | 強制直向 |
| 21 | `force_landscape` | Force landscape | 強制橫向 |
| 22 | `force_landscape_reverse` | Force landscape (reverse) | 強制橫向（反轉） |
| 23 | `use_default_orientation` | Use default orientation | 使用預設方向 |
| 24 | `fix_date_taken` | Fix Date Taken value | 修復拍攝日期 |
| 25 | `fixing` | Fixing… | 正在修復… |
| 26 | `dates_fixed_successfully` | Dates fixed successfully | 日期修復完成 |
| 27 | `no_date_takens_found` | No Date Taken values have been found | 未發現拍攝日期 |
| 28 | `share_resized` | Share a resized version | 分享調整大小後的版本 |
| 29 | `switch_to_file_search` | Switch to file search across all visible folders | 切換為搜尋所有可見資料夾中的檔案 |
| 30 | `set_as_default_folder` | Set as default folder | 設為預設資料夾 |
| 31 | `unset_as_default_folder` | Unset as default folder | 取消設為預設資料夾 |
| 32 | `reorder_by_dragging` | Reorder folders by dragging | 拖曳以重新排序資料夾 |
| 33 | `reorder_by_dragging_pro` | Reorder folders by dragging (Pro) | 拖曳以重新排序資料夾（Pro） |
| 34 | `restore_to_path` | Restoring to \'%s\' | 還原至「%s」 |
| 35 | `full_storage_permission_required` | Calypso Gallery needs full access to display all your photos and videos. Go to Settings > Permissions > Photos and videos > Allow all. | Calypso 圖庫需要完整存取權限才能顯示您所有的相片與影片。請前往「設定」→「權限」→「相片和影片」→「一律全部允許」。 |
| 36 | `filter_media` | Filter media | 篩選媒體檔案 |
| 37 | `images` | Images | 圖片 |
| 38 | `videos` | Videos | 影片 |
| 39 | `gifs` | GIFs | GIF |
| 40 | `raw_images` | RAW images | RAW 圖檔 |
| 41 | `svgs` | SVGs | SVG |
| 42 | `portraits` | Portraits | 人像 |
| 43 | `no_media_with_filters` | No media files have been found with the selected filters. | 未發現符合篩選條件的媒體檔案。 |
| 44 | `change_filters_underlined` | <u>Change filters</u> | <u>變更篩選條件</u> |
| 45 | `exclude_folder_description` | This will exclude the selection together with its subfolders from Calypso Gallery only. You can manage excluded folders in Settings. | 僅在 Calypso 圖庫中排除選定的資料夾及其所有子資料夾。稍後可在「設定」中管理已排除的資料夾。 |
| 46 | `exclude_folder_parent` | Exclude a parent instead? | 是否排除上層資料夾？ |
| 47 | `excluded_activity_placeholder` | Excluding folders will make them together with their subfolders hidden just in Calypso Gallery, they will still be visible in other applications.\n\nIf you want to hide them from other apps too, use the Encrypt function. | 排除資料夾只會在 Calypso 圖庫中隱藏該資料夾及其子資料夾，其他應用程式仍會正常顯示。\n\n若要同時在其他應用程式中隱藏，請使用「隱藏」功能。 |
| 48 | `hidden_folders` | Hidden folders | 隱藏資料夾 |
| 49 | `manage_hidden_folders` | Manage hidden folders | 管理隱藏的資料夾 |
| 50 | `hidden_folders_placeholder` | Seems like you don\'t have any folders hidden with a \".nomedia\" file or dot prefix. | 未發現以「.nomedia」檔案來隱藏的資料夾。 |
| 51 | `hidden_all_files` | You have to grant the app All Files access to see hidden files, else it cannot work. | 請務必授予此應用程式「所有檔案存取權」以檢視隱藏的檔案。 |
| 52 | `cant_unhide_folder` | If a folder or one of its parent folders has a dot before its name, it is hidden and cannot be unhidden like this. You have to remove the dot by renaming it. | 如果資料夾或其上層資料夾的名稱開頭為「.」，該資料夾將會被隱藏且無法直接取消隱藏。您需要重新命名資料夾以移除前方的「.」。 |
| 53 | `include_folders` | Included folders | 包含資料夾 |
| 54 | `manage_included_folders` | Manage included folders | 管理包含的資料夾 |
| 55 | `add_folder` | Add folder | 新增資料夾 |
| 56 | `included_activity_placeholder` | If you have some folders which contain media, but were not recognized by the app, you can add them manually here.\n\nAdding some items here will not exclude any other folder. | 若某些包含媒體檔案的資料夾未被應用程式辨識，可在此處手動新增。\n\n新增項目不會排除任何其他資料夾。 |
| 57 | `no_media_add_included` | No media files have been found. You can solve it by adding the folders containing media files manually. | 未發現媒體檔案。您可以手動加入包含媒體檔案的資料夾來解決。 |
| 58 | `resize_and_save` | Resize selection and save | 調整選取項目尺寸並儲存 |
| 59 | `width` | Width | 寬度 |
| 60 | `height` | Height | 高度 |
| 61 | `keep_aspect_ratio` | Keep aspect ratio | 維持長寬比 |
| 62 | `invalid_values` | Please enter a valid resolution | 請輸入有效的解析度 |
| 63 | `resize_multiple_images` | Resize multiple images | 批次調整圖片大小 |
| 64 | `resize_factor` | Resize factor | 調整比例 |
| 65 | `resize_factor_info` | Resize images to the given percentage, value must be within 10 and 90. | 調整圖片尺寸至指定百分比，數值範圍為 10 至 90。 |
| 66 | `resize_factor_error` | Enter a number between 10 and 90 | 請輸入 10 至 90 之間的數值 |
| 67 | `images_resized_successfully` | Images resized successfully | 圖片尺寸調整成功 |
| 68 | `editor` | Editor | 編輯工具 |
| 69 | `basic_editor` | Basic Editor | 基礎編輯工具 |
| 70 | `advanced_editor` | Advanced Editor | 進階編輯工具 |
| 71 | `rotate` | Rotate | 旋轉 |
| 72 | `invalid_image_path` | Invalid image path | 無效的圖片路徑 |
| 73 | `invalid_video_path` | Invalid video path | 無效的影片路徑 |
| 74 | `image_editing_failed` | Image editing failed | 圖片編輯失敗 |
| 75 | `video_editing_failed` | Video editing failed | 影片編輯失敗 |
| 76 | `image_editing_cancelled` | Image editing cancelled | 圖片編輯取消 |
| 77 | `video_editing_cancelled` | Video editing cancelled | 影片編輯取消 |
| 78 | `file_edited_successfully` | File edited successfully | 檔案編輯成功 |
| 79 | `image_edited_successfully` | Image edited successfully | 圖片編輯成功 |
| 80 | `video_edited_successfully` | Video edited successfully | 影片編輯成功 |
| 81 | `edit_image_with` | Edit image with: | 以其他應用程式編輯圖片： |
| 82 | `edit_video_with` | Edit video with: | 以其他應用程式編輯影片： |
| 83 | `no_image_editor_found` | No image editor found | 找不到圖片編輯工具 |
| 84 | `no_video_editor_found` | No video editor found | 找不到影片編輯工具 |
| 85 | `unknown_file_location` | Unknown file location | 未知的檔案位置 |
| 86 | `overwrite_original` | Overwrite original | 覆寫原檔 |
| 87 | `error_saving_file` | Could not overwrite the source file | 無法覆寫原始檔案 |
| 88 | `rotate_left` | Rotate left | 向左轉 |
| 89 | `rotate_right` | Rotate right | 向右轉 |
| 90 | `rotate_one_eighty` | Rotate by 180º | 旋轉 180º |
| 91 | `transform` | Transform | 變形 |
| 92 | `crop` | Crop | 裁切 |
| 93 | `draw` | Draw | 繪畫 |
| 94 | `flip` | Flip | 翻轉 |
| 95 | `flip_horizontally` | Flip horizontally | 水平翻轉 |
| 96 | `flip_vertically` | Flip vertically | 垂直翻轉 |
| 97 | `free_aspect_ratio` | Free | 自由 |
| 98 | `other_aspect_ratio` | Other | 其他 |
| 99 | `wallpaper` | Wallpaper | 桌布 |
| 100 | `set_as_wallpaper` | Set as Wallpaper | 設為桌布 |
| 101 | `set_as_wallpaper_failed` | Setting as Wallpaper failed | 設為桌布失敗 |
| 102 | `set_as_wallpaper_with` | Set as wallpaper with: | 以其他應用程式設為桌布： |
| 103 | `setting_wallpaper` | Setting wallpaper… | 正在設定桌布… |
| 104 | `wallpaper_set_successfully` | Wallpaper set successfully | 成功設為桌布 |
| 105 | `portrait_aspect_ratio` | Portrait aspect ratio | 直向長寬比 |
| 106 | `landscape_aspect_ratio` | Landscape aspect ratio | 橫向長寬比 |
| 107 | `home_screen` | Home screen | 主畫面 |
| 108 | `lock_screen` | Lock screen | 鎖定畫面 |
| 109 | `home_and_lock_screen` | Home and lock screen | 主畫面及鎖定畫面 |
| 110 | `allow_changing_aspect_ratio` | Allow changing the aspect ratio | 允許變更長寬比 |
| 111 | `slideshow` | Slideshow | 投影片 |
| 112 | `interval` | Interval | 間隔 |
| 113 | `include_photos` | Include photos | 包含相片 |
| 114 | `include_videos` | Include videos | 包含影片 |
| 115 | `include_gifs` | Include GIFs | 包含 GIF |
| 116 | `random_order` | Random order | 隨機順序 |
| 117 | `move_backwards` | Move backwards | 反向播放 |
| 118 | `loop_slideshow` | Loop slideshow | 投影片循環 |
| 119 | `animation` | Animation | 動畫 |
| 120 | `no_animation` | None | 無 |
| 121 | `fade` | Fade | 漸變 |
| 122 | `slide` | Slide | 滑動 |
| 123 | `slideshow_ended` | The slideshow ended | 投影片結束 |
| 124 | `no_media_for_slideshow` | No media for the slideshow have been found | 找不到投影片的媒體檔案 |
| 125 | `group_direct_subfolders` | Group direct subfolders | 分組子資料夾 |
| 126 | `group_by` | Group by | 分組方式 |
| 127 | `do_not_group_files` | Do not group files | 關閉分組 |
| 128 | `by_folder` | Folder | 資料夾 |
| 129 | `by_last_modified` | Last modified | 最後修改 |
| 130 | `by_last_modified_daily` | Last modified (daily) | 最後修改（按日） |
| 131 | `by_last_modified_monthly` | Last modified (monthly) | 最後修改（按月） |
| 132 | `by_date_taken` | Date taken | 拍攝日期 |
| 133 | `by_date_taken_daily` | Date taken (daily) | 拍攝日期（按日） |
| 134 | `by_date_taken_monthly` | Date taken (monthly) | 拍攝日期（按月） |
| 135 | `by_file_type` | File type | 檔案類型 |
| 136 | `by_extension` | Extension | 副檔名 |
| 137 | `show_file_count_section_header` | Show file count at section headers | 於分段標題顯示檔案數量 |
| 138 | `grouping_and_sorting` | Please note that grouping and sorting are 2 independent fields | 排序方式與分組方式為獨立設定 |
| 139 | `folder_on_widget` | Folder shown on the widget: | 在小工具顯示的資料夾： |
| 140 | `show_folder_name` | Show folder name | 顯示資料夾名稱 |
| 141 | `autoplay_videos` | Play videos automatically | 自動播放影片 |
| 142 | `remember_last_video_position` | Remember last video playback position | 記住影片上次播放位置 |
| 143 | `loop_videos` | Loop videos | 循環播放影片 |
| 144 | `video_double_tap_duration` | Double-tap seek duration | 點兩下跳轉時間 |
| 145 | `video_seek_duration_seconds` | %d seconds | %d 秒 |
| 146 | `animate_gifs` | Animate GIFs at thumbnails | 在縮圖顯示 GIF 動畫 |
| 147 | `max_brightness` | Max brightness when viewing fullscreen media | 全螢幕檢視媒體時使用最高亮度 |
| 148 | `render_ultra_hdr_photos` | Show Ultra HDR photos in HDR | 以 HDR 顯示 Ultra HDR 相片 |
| 149 | `crop_thumbnails` | Crop thumbnails into squares | 裁切縮圖為正方形 |
| 150 | `show_thumbnail_video_duration` | Show video durations | 顯示影片長度 |
| 151 | `screen_rotation_by` | Rotate fullscreen media by | 全螢幕時旋轉方向 |
| 152 | `screen_rotation_system_setting` | System setting | 系統設定方向 |
| 153 | `screen_rotation_device_rotation` | Device rotation | 裝置實際方向 |
| 154 | `screen_rotation_aspect_ratio` | Aspect ratio | 圖片長寬比 |
| 155 | `black_background_at_fullscreen` | Black background at fullscreen media | 全螢幕使用黑色背景 |
| 156 | `scroll_thumbnails_horizontally` | Scroll thumbnails horizontally | 使用橫向捲動 |
| 157 | `hide_system_ui_at_fullscreen` | Automatically hide system UI at fullscreen media | 全螢幕時自動隱藏系統介面 |
| 158 | `delete_empty_folders` | Delete empty folders after deleting their content | 資料夾清空後自動刪除 |
| 159 | `keep_screen_on_fullscreen_photos` | Keep the screen on while viewing fullscreen photos | 全螢幕檢視相片時維持螢幕開啟 |
| 160 | `allow_photo_gestures` | Allow controlling photo brightness with vertical gestures | 啟用相片亮度控制手勢 |
| 161 | `allow_video_gestures` | Allow controlling video volume and brightness with vertical gestures | 啟用影片音量與亮度控制手勢 |
| 162 | `playback_speed` | Playback speed | 播放速度 |
| 163 | `show_media_count` | Show folder media count on the main view | 在主畫面顯示資料夾內的媒體檔案數量 |
| 164 | `show_extended_details` | Show extended details over fullscreen media | 全螢幕時顯示詳細資訊 |
| 165 | `manage_extended_details` | Manage extended details | 管理詳細資訊 |
| 166 | `one_finger_zoom` | Allow one finger zoom at fullscreen media | 全螢幕時使用單指縮放 |
| 167 | `allow_instant_change` | Allow instantly changing media by clicking on screen sides | 輕觸螢幕邊緣來快速切換媒體檔案 |
| 168 | `allow_deep_zooming_images` | Allow deep zooming images | 啟用強制放大圖片 |
| 169 | `hide_extended_details` | Hide extended details when status bar is hidden | 狀態欄隱藏時，同時隱藏詳細資訊 |
| 170 | `show_at_bottom` | Show some action buttons at the bottom of the screen | 在螢幕底部顯示一些操作按鈕 |
| 171 | `show_recycle_bin` | Show the recycle bin on the folders screen | 在資料夾畫面顯示回收桶 |
| 172 | `deep_zoomable_images` | Deep zoomable images | 可強制放大的圖片 |
| 173 | `show_highest_quality` | Show images in the highest possible quality | 以最高品質顯示圖片 |
| 174 | `show_recycle_bin_last` | Show the recycle bin as the last item on the main screen | 回收桶顯示在主畫面最後 |
| 175 | `allow_down_gesture` | Allow closing the fullscreen view with a down gesture | 以下滑手勢關閉全螢幕檢視 |
| 176 | `allow_one_to_one_zoom` | Allow 1:1 zooming in with two double taps | 允許連續兩次輕觸兩下以進行 1:1 縮放 |
| 177 | `open_videos_on_separate_screen` | Play videos on a separate screen with horizontal gestures | 在獨立畫面播放影片並支援橫向手勢 |
| 178 | `on_video_tap` | On video tap | 輕觸影片時 |
| 179 | `open_in_app_player` | Open in-app player | 開啟內建播放器 |
| 180 | `open_system_default_player` | Open in another app | 在其他應用程式中開啟 |
| 181 | `show_notch` | Show a notch if available | 允許螢幕凹口遮擋畫面 |
| 182 | `allow_rotating_gestures` | Allow rotating images with gestures | 使用手勢來旋轉圖片 |
| 183 | `file_loading_priority` | File loading priority | 檔案讀取優先權 |
| 184 | `speed` | Speed | 速度 |
| 185 | `compromise` | Compromise | 折衷 |
| 186 | `avoid_showing_invalid_files` | Avoid showing invalid files | 避免顯示無效的檔案 |
| 187 | `show_image_file_types` | Show image file types | 顯示圖片檔案類型 |
| 188 | `allow_zooming_videos` | Allow zooming videos with double tapping them | 點兩下螢幕來縮放影片 |
| 189 | `folder_thumbnail_style` | Folder thumbnail style | 資料夾縮圖樣式 |
| 190 | `file_thumbnail_style` | File thumbnail style | 檔案縮圖樣式 |
| 191 | `mark_favorite_items` | Mark favorite items | 標記我的最愛 |
| 192 | `thumbnail_spacing` | Thumbnail spacing | 縮圖間距 |
| 193 | `show_file_count_line` | Show file count on a separate line | 獨立一行顯示檔案數量 |
| 194 | `show_file_count_brackets` | Show file count in brackets | 在括號內顯示檔案數量 |
| 195 | `show_file_count_none` | Do not show file count | 不顯示檔案數量 |
| 196 | `limit_folder_title` | Limit long folder titles to 1 line | 資料夾名稱最長只顯示一行 |
| 197 | `square` | Square | 方形 |
| 198 | `rounded_corners` | Rounded corners | 圓角 |
| 199 | `export_favorite_paths` | Export favorites and virtual albums | 匯出我的最愛和虛擬相簿 |
| 200 | `import_favorite_paths` | Import favorites and virtual albums | 匯入我的最愛和虛擬相簿 |
| 201 | `paths_imported_successfully` | Paths imported successfully | 路徑匯入成功 |
| 202 | `media_management_prompt` | To make sure that all file operations work reliably, please make this app a Media management app in your device settings. | 為確保所有檔案操作都能穩定運作，請在裝置設定中將此應用程式設為「媒體管理應用程式」。 |
| 203 | `password_protect_excluded` | Password protect excluded folder visibility | 以密碼保護已排除資料夾的顯示 |
| 204 | `media_management_manual` | Something went wrong, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | 發生錯誤，請前往裝置的「設定」-「應用程式」-「特殊應用程式存取權」-「媒體管理應用程式」，並允許此應用程式管理媒體。 |
| 205 | `media_management_note` | If the redirection does not work, please go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | 若重新導向未順利運作，請前往裝置的「設定」-「應用程式」-「特殊應用程式存取權」-「媒體管理應用程式」，並允許此應用程式管理媒體。 |
| 206 | `media_management_alternative` | If you do not want to do it, you can also go into your device Settings - Apps - Special app access - Media management apps and allow this app to manage media. | 若您不想這麼做，也可以前往裝置的「設定」-「應用程式」-「特殊應用程式存取權」-「媒體管理應用程式」，並允許此應用程式管理媒體。 |
| 207 | `alternative_media_access` | Alternatively, you can allow accessing media files only. In that case you will not be able to work with hidden files though. | 或者，您也可以選擇僅允許存取媒體檔案；但在此情況下，將無法處理隱藏檔案。 |
| 208 | `media_only` | Media only | 僅媒體 |
| 209 | `all_files` | All files | 所有檔案 |
| 210 | `main_screen_view_on_launch` | Main screen view on launch | 啟動時的主畫面檢視 |
| 211 | `show_folders` | Show folders | 顯示資料夾 |
| 212 | `show_files` | Show files | 顯示檔案 |
| 213 | `show_all_folders` | Show a menu button for toggling Show All Folders Content quickly | 顯示選單按鈕以快速切換「顯示全部資料夾內容」 |
| 214 | `thumbnails` | Thumbnails | 縮圖 |
| 215 | `fullscreen_media` | Fullscreen media | 全螢幕媒體檔案 |
| 216 | `extended_details` | Extended details | 詳細資訊 |
| 217 | `bottom_actions` | Bottom actions | 底部操作 |
| 218 | `manage_bottom_actions` | Manage visible bottom actions | 管理要顯示的底部操作 |
| 219 | `toggle_favorite` | Toggle favorite | 切換我的最愛 |
| 220 | `toggle_file_visibility` | Toggle file visibility | 切換檔案顯示／隱藏 |
| 221 | `failed_to_load_media` | Failed to load media. | 載入媒體失敗。 |
| 222 | `file_is_malformed_or_corrupted` | File is malformed or corrupted. | 檔案格式錯誤或損毀。 |
| 223 | `media_exceeds_device_capabilities` | Media exceeds device capabilities. | 媒體超出裝置的播放能力。 |
| 224 | `unsupported_format` | Unsupported format. | 不支援的格式。 |
| 225 | `video_no_sound` | This video has no audio | 此影片沒有音訊 |
| 226 | `faq_1_title` | How can I make Calypso Gallery the default device gallery? | 如何將 Calypso 圖庫設為裝置的預設圖庫？ |
| 227 | `faq_1_text` | First you have to find the currently default gallery in the Apps section of your device settings, look for a button that says something like \"Open by default\", click on it, then select \"Clear defaults\". The next time you will try opening an image or video you should see an app picker, where you can select Calypso Gallery and make it the default app. | 請先在裝置「設定」的「應用程式」中找到目前的預設相簿或圖庫，點選「預設開啟」，再選擇「清除預設值」。下次開啟圖片或影片時，系統便會顯示應用程式選擇器，屆時即可選擇 Calypso 圖庫並設為預設應用程式。 |
| 228 | `faq_2_title` | I locked the app with a password, but I forgot it. What can I do? | 用密碼將應用程式上鎖後忘記密碼，該怎麼辦？ |
| 229 | `faq_2_text` | You can solve it in 2 ways. You can either reinstall the app, or find the app in your device settings and select \"Clear data\". It will reset all your settings, it will not remove any media files. | 有兩種解決方法：一是重新安裝此應用程式；二是在裝置「設定」中找到此應用程式，然後點選「清除資料」（或「清除儲存空間」）。這會重設所有設定，但不會移除任何媒體檔案。 |
| 230 | `faq_3_title` | How can I make an album always appear at the top? | 如何使某個相簿顯示在最頂端？ |
| 231 | `faq_3_text` | You can long press the desired album and select the Pin icon at the actions menu, that will pin it to the top. You can pin multiple folders too, pinned items will be sorted by the default sorting method. | 長按該相簿，接著在操作選單點選圖釘圖示，即可「釘選至頂端」。您也可以同時釘選多個資料夾，已釘選的項目會依照預設排序方式排列。 |
| 232 | `faq_4_title` | How can I fast forward videos? | 如何快轉影片？ |
| 233 | `faq_4_text` | You can do it by double tapping the side of the screen, or tapping the current or max duration texts near the seekbar. If you enable opening videos on a separate screen in the app settings, you can use horizontal gestures too. | 輕觸兩下螢幕兩側，或點選進度條旁的目前播放時間／影片時長文字即可。若您在應用程式設定中啟用了「在獨立畫面播放影片並支援橫向手勢」，也可以使用橫向手勢快轉。 |
| 234 | `faq_5_title` | What is the difference between hiding and excluding a folder? | 「隱藏」與「排除」資料夾之間有什麼差別？ |
| 235 | `faq_5_text` | Exclude prevents displaying the folder only in Calypso Gallery, while Hide works system-wise and it hides the folder from other galleries too. It works by creating an empty \".nomedia\" file in the given folder, which you can then remove with any file manager too. Note that some devices do not allow hiding folders like Camera, Screenshots and Downloads. | 「排除」只會在 Calypso 圖庫中隱藏該資料夾；「隱藏」則是系統層級的操作，也會在其他相簿應用程式中隱藏該資料夾。其原理是在指定資料夾內建立名為「.nomedia」的空白檔案，您也可以隨時使用任何檔案管理工具將其刪除。請注意，部分裝置不允許隱藏相機、螢幕截圖與下載等資料夾。 |
| 236 | `faq_6_title` | Why do folders with music cover art or stickers show up? | 為何出現了音樂的封面圖或是貼圖的資料夾？ |
| 237 | `faq_6_text` | It can happen that you will see some unusual albums show up. You can easily exclude them by long pressing them and selecting Exclude. In the next dialog you can then select the parent folder, chances are it will prevent the other related albums showing up too. | 有時候會出現一些異常的相簿。長按並點選排除可排除它們，在接下來的對話框選擇它們的上層資料夾的話，有機會避免相關的相簿出現。 |
| 238 | `faq_7_title` | A folder with images isn\'t showing up, or it doesn\'t show all items.  What can I do? | 有個含有圖片的資料夾沒出現，抑或是沒有顯示所有項目時，該怎麼辦？ |
| 239 | `faq_7_text` | That can have multiple reasons, but solving it is easy. Just go in Settings -&gt; Manage Included Folders, select Plus and navigate to the required folder. | 原因可能有很多，但解決方法很簡單：前往「設定」->「管理包含的資料夾」，點選加號（+）並選擇所需資料夾即可。 |
| 240 | `faq_8_title` | What if I want just a few particular folders visible? | 如果只想顯示特定資料夾呢？ |
| 241 | `faq_8_text` | Adding a folder at the Included Folders doesn\'t automatically exclude anything. What you can do is go in Settings -&gt; Manage Excluded Folders, exclude the root folder \"/\", then add the desired folders at Settings -&gt; Manage Included Folders. That will make only the selected folders visible, as both excluding and including are recursive and if a folder is both excluded and included, it will show up. | 只將資料夾加入「包含資料夾」並不會自動排除其他資料夾。您可以先前往「設定」->「管理排除的資料夾」排除根目錄「/」，再於「設定」->「管理包含的資料夾」中加入想顯示的資料夾。由於排除與包含皆會套用至子資料夾，且同時被排除與包含的資料夾將會顯示，因此最後只會顯示您所選的資料夾。 |
| 242 | `faq_10_title` | Can I crop images with this app? | 此應用程式可以裁切圖片嗎？ |
| 243 | `faq_10_text` | Yes, you can crop images in the editor, by dragging the image corners. You can get to the editor either by long pressing an image thumbnail and selecting Edit, or selecting Edit from the fullscreen view. | 可以，在編輯工具中拖曳圖片四角即可裁切圖片。長按圖片縮圖並選擇「編輯」，或在全螢幕檢視時點選「編輯」，即可進入編輯工具。 |
| 244 | `faq_11_title` | Can I somehow group media file thumbnails? | 有辦法分類縮圖嗎？ |
| 245 | `faq_11_text` | Sure, just use the \"Group by\" menu item while at the thumbnails view. You can group files by multiple criteria, including Date Taken. If you use the \"Show all folders content\" function you can group them by folders too. | 可以，在縮圖檢視畫面點選選單中的「分組方式」即可，提供包含「拍攝日期」在內的多種分組條件。若使用了「顯示全部資料夾內容」功能，也可以依資料夾分組。 |
| 246 | `faq_12_title` | Sorting by Date Taken doesn\'t seem to work properly, how can I fix it? | 依照拍攝日期的排序好像排得不太對，要怎麼修正？ |
| 247 | `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | 拍攝日期是從照片的 EXIF 資料讀取的。從其他地方複製的檔案可能會遺失此日期（某些應用程式，例如聊天應用程式，會移除 EXIF）；此時排序會改用檔案的修改（複製）日期。Calypso Gallery 會在應用程式內複製、移動和編輯後自動還原拍攝日期。若某個檔案仍依複製日期排序，表示其 EXIF 拍攝日期已不存在，圖庫無法復原。 |
| 248 | `faq_13_title` | I see some color banding on the images. How can I improve the quality? | 看到圖片上出現了色帶問題，要如何改善畫質？ |
| 249 | `faq_13_text` | The current solution for displaying images works fine in the vast majority of cases, but if you want even better image quality, you can enable the \"Show images in the highest possible quality\" at the app settings, in the \"Deep zoomable images\" section. | 目前顯示圖片的方式在大多數情況下都能正常運作，但若想要更好的畫質，可以啟用「設定」-&gt;「可強制放大的圖片」段落中的「以最高品質顯示圖片」。 |
| 250 | `faq_14_title` | I have hidden a file/folder. How can I unhide it? | 如何取消隱藏檔案／資料夾？ |
| 251 | `faq_14_text` | You can either press the \"Temporarily show hidden items\" menu item at the main screen, or toggle \"Show hidden items\" in the app settings to see the hidden item. If you want to unhide it, just long press it and select \"Unhide\". Folders are hidden by adding a hidden \".nomedia\" file into them, you can delete the file with any file manager too. Note that hiding works recursively though, so if you hide a folder, all subfolders will become hidden too. So for unhiding the subfolders you have to unhide the parent folder. | 您可點選主畫面選單中的「暫時顯示隱藏項目」，或在應用程式設定中開啟「顯示隱藏項目」來檢視隱藏項目。若要取消隱藏，長按該項目並選擇「取消隱藏」即可。隱藏資料夾的原理是在資料夾內建立隱藏的「.nomedia」檔案，您也可以用任何檔案管理工具將其刪除。請注意，隱藏功能會套用至所有子資料夾，因此若要取消隱藏子資料夾，必須先取消隱藏其上層資料夾。 |
| 252 | `faq_15_title` | Why does the app take up so much space? | 為什麼此應用程式佔用了這麼多空間？ |
| 253 | `faq_15_text` | App cache can take up to 250MB, it ensures quicker image loading. If the app is taking up even more space, it is most likely caused by you having items in the recycle bin. Those files count to the app size. You can clear the recycle bin by opening it and deleting all files, or from the app settings. Every file in the bin is deleted automatically after 30 days. | 應用程式快取可協助圖片載入更快，最高僅佔 250 MB。如果此應用程式佔用超過 250 MB 空間，可能是回收桶中的檔案仍在佔用空間。您可刪除回收桶中的所有檔案，或在設定中快速清除。檔案進入回收桶的 30 天後將自動刪除。 |
| 254 | `faq_16_title` | What happened to file and folder hiding and why cannot I see hidden items anymore? | 檔案／資料夾隱藏怎麼了？為什麼我看不到隱藏的項目了？ |
| 255 | `faq_16_text` | Starting with Android 11 you cannot hide or unhide files or folders anymore, you cannot see the hidden ones in gallery apps due to system restrictions either. You will have to use some file manager for that. | 自 Android 11 起，因系統限制，無法再直接隱藏或取消隱藏檔案及資料夾，也無法在圖庫應用程式中檢視已隱藏的項目。您需要使用檔案管理應用程式來進行上述操作。 |
| 256 | `faq_16_text_extra` | Or you can also grant this gallery access to All Files through your device settings, that will allow us showing hidden items and make file operations more reliable in general. | 或者，您也可以透過裝置設定授予此圖庫「所有檔案存取權」，即可顯示隱藏項目並讓檔案操作更加穩定。 |
| 257 | `faq_17_title` | Why cannot I include missing folders anymore? | 為什麼不能再包含缺漏的資料夾了？ |
| 258 | `faq_17_text` | That stopped working due to the system changes that came with Android 11 too, the app cannot browse real folders anymore, it relies on the so called MediaStore at fetching data. | 受 Android 11 的系統變更影響，這項功能已無法運作。應用程式無法再直接瀏覽實際資料夾，而是改為透過系統的 MediaStore 擷取資料。 |
| 259 | `faq_18_title` | Why do I see ads during video playback? | 為什麼我在播放影片時看到廣告？ |
| 260 | `faq_18_text` | Our apps have no ads whatsoever. If you see them during video playback, you must be using some other apps video player. Try finding your default video player in the device settings, then do a \"Clear defaults\" on it. The next time you invoke some video intent you will see an app picker prompt, where you can select what app you want to use. | 我們的應用程式絕無任何廣告。如果您在播放影片時看到廣告，代表您正在使用其他應用程式的影片播放器。請在裝置設定中找到目前的預設影片播放器，然後點選「清除預設值」。下次播放影片時，系統便會顯示應用程式選擇器，讓您選擇想使用的播放器。 |
| 261 | `create_virtual_album` | Create virtual album | 建立虛擬相簿 |
| 262 | `new_virtual_album` | New album… | 新增相簿… |
| 263 | `rename_virtual_album` | Rename album | 重新命名相簿 |
| 264 | `album_name` | Album name | 相簿名稱 |
| 265 | `virtual_folder_name` | Virtual album name | 虛擬相簿名稱 |
| 266 | `virtual_album_name_empty` | The album name cannot be empty | 相簿名稱不可為空 |
| 267 | `virtual_album_exists` | An album with this name already exists | 已存在相同名稱的相簿 |
| 268 | `add_to_virtual_album` | Add to virtual album | 加入虛擬相簿 |
| 269 | `remove_from_virtual_album` | Remove from virtual album | 從虛擬相簿中移除 |
| 270 | `added_to_virtual_album` | Added to \"%s\" | 已加入「%s」 |
| 271 | `already_in_virtual_album` | Already in \"%s\" | 已在「%s」中 |
| 272 | `removed_from_virtual_album` | Removed from the album | 已從相簿中移除 |
| 273 | `delete_virtual_album_confirmation` | Delete the album %s? Only the album is removed, your photos and videos stay where they are. | 確定要刪除相簿 %s 嗎？僅會移除相簿本身，您的相片和影片仍會保留在原處。 |
| 274 | `virtual_album_empty` | This album is empty. Select items in any folder and use \"Add to virtual album\". | 此相簿為空。請在任意資料夾中選取項目，並使用「加入虛擬相簿」。 |
| 275 | `virtual_album_cannot_be_modified` | This action is not available for virtual albums | 此操作不適用於虛擬相簿 |
| 276 | `alphanumeric_password` | Alphanumeric | 英數字 |
| 277 | `enter_password` | Enter password | 輸入密碼 |
| 278 | `repeat_password` | Repeat password | 再次輸入密碼 |
| 279 | `wrong_password` | Wrong password | 密碼錯誤 |
| 280 | `encrypting_files` | Encrypting files… | 正在加密檔案… |
| 281 | `encrypting_folder` | Encrypting folder… | 正在加密資料夾… |
| 282 | `folder_encrypted_successfully` | Folder encrypted successfully | 資料夾加密成功 |
| 283 | `file_encrypted_successfully` | File encrypted successfully | 檔案加密成功  |
| 284 | `files_encrypted_successfully` | Files encrypted successfully | 檔案加密成功  |
| 285 | `decrypting_folder` | Decrypting folder… | 正在解密資料夾… |
| 286 | `folder_decrypted_successfully` | Folder decrypted successfully | 資料夾解密成功 |
| 287 | `file_decrypted_successfully` | File decrypted successfully | 檔案解密成功    |
| 288 | `files_decrypted_successfully` | Files decrypted successfully | 檔案解密成功    |
| 289 | `decrypting_files` | Decrypting files… | 正在解密檔案… |
| 290 | `place_finger_prompt` | Please place your finger on the fingerprint sensor | 請將手指放在指紋感應器上 |
| 291 | `connect_at_least_4_dots_prompt` | Connect at least 4 dots | 請至少連接 4 個點 |
| 292 | `access_existing_secrets_prompt` | Do you want to access your existing Secrets folder? | 您要存取現有的 Secrets 資料夾嗎？ |
| 293 | `delete_and_recreate_secrets_prompt` | Existing Secrets folder will be deleted and a new one will be created. Are you sure? | 現有的 Secrets 資料夾將會被刪除並建立新的資料夾。確定要繼續嗎？ |
| 294 | `confirm_checkbox_label` | I confirm | 我確認 |
| 295 | `secret_vault` | Encrypted Vault | 加密保險箱 |
| 296 | `secret_vault_empty` | Encrypted Vault is empty | 加密保險箱為空 |
| - | `press_back_again_to_exit_vault` | Press back again to exit | 再按一次返回鍵即可離開 |
| - | `block_vault_screenshots` | Block screenshots in encrypted vault | 禁止在加密保險箱中擷取螢幕截圖 |
| - | `block_screenshots_throughout_app` | Block screenshots throughout the app | 禁止在整個應用程式中擷取螢幕截圖 |
| - | `block_screenshots_throughout_app_vault_note` | Also covers the encrypted vault | 同時涵蓋加密保險箱 |
| 297 | `confirm_decrypt_hidden_file` | Are you sure you want to decrypt the hidden file(s)? | 確定要解密隱藏的檔案嗎？ |
| 298 | `copy_to_clipboard_disabled_in_vault` | Copying to clipboard is disabled while vault is unlocked for security. | 基於安全考量，保險箱解鎖期間已停用複製到剪貼簿功能。 |
| 299 | `stop_showing_hidden` | Stop showing encrypted media | 停止顯示已加密媒體 |
| 300 | `system_default` | System default | 系統預設 |
| 301 | `language` | Language | 語言 |
| 302 | `open_system_language_settings` | Open system language settings | 開啟系統語言設定 |
| 303 | `access_hidden_items_with_biometrics` | Access hidden items with biometrics | 使用生物辨識存取隱藏項目 |
| 304 | `enable_hidden_protection_first_prompt` | Please enable hidden item password protection first | 請先啟用隱藏項目的密碼保護 |
| 305 | `biometric_unlock_vault` | Unlock encrypted vault | 解鎖加密保險箱 |
| 306 | `biometric_unlock_prompt` | Verify your biometric identity to access hidden items | 驗證您的生物辨識身分以存取隱藏項目 |
| 307 | `biometric_setup_prompt` | Confirm your biometric identity to enable biometric vault access | 確認您的生物辨識身分以啟用保險箱的生物辨識存取 |
| 308 | `use_password_or_pin` | Use PIN / Password | 使用 PIN 碼 / 密碼 |
| 309 | `biometric_key_invalidated` | Biometric credentials have changed. Please enter your PIN or password. | 生物辨識憑證已變更，請輸入您的 PIN 碼或密碼。 |
| 310 | `no_biometric_hardware_or_enrolled` | No biometric hardware or enrolled credentials found on this device | 此裝置上找不到生物辨識硬體或已註冊的憑證 |
| 311 | `default_hidden_album` | Default Secret Album | *(non-translatable in `values/strings.xml`)* |
| 312 | `select_hidden_album` | Select Encrypted Album | 選擇加密相簿 |
| 313 | `create_new_hidden_album` | Create New Encrypted Album | 建立新加密相簿 |
| 314 | `new_hidden_album` | New encrypted album | 新加密相簿 |
| 315 | `hidden_album_name_empty` | Album name cannot be empty | 相簿名稱不能為空 |
| 316 | `file_hidden_to_album` | File encrypted to \"%s\" | 檔案已加密至「%s」 |
| 317 | `files_hidden_to_album` | %1$d files encrypted to \"%2$s\" | %1$d 個檔案已加密至「%2$s」 |
| 318 | `restore_confirmation` (`one`) | Are you sure you want to restore %d file? |  |
| 319 | `restore_confirmation` (`other`) | Are you sure you want to restore %d files? | 您確定要還原 %d 個檔案嗎？ |
| 320 | `failed_to_resize_images` (`one`) | Failed to resize %d image |  |
| 321 | `failed_to_resize_images` (`other`) | Failed to resize %d images | %d 張圖片尺寸調整失敗 |
| 322 | `search` *(fossify-commons)* | *(inherited from commons)* | 搜尋 |
| 323 | `change_date_and_time_format` *(fossify-commons)* | Change date and time format | 更改日期和時間格式 |
| 324 | `password_protect_file_deletion` *(fossify-commons)* | Password protect file deletion and moving | 保護檔案刪除和移動 |
| 325 | `keep_last_modified` *(fossify-commons)* | Keep old last-modified value at file operations | 變更檔案後仍保留原有的最後修改日期 |
| 326 | `clear_cache` *(fossify-commons)* | Clear cache | 清除快取 |
| 327 | `export_settings` *(fossify-commons)* | Export settings | 匯出設定 |
| 328 | `import_settings` *(fossify-commons)* | Import settings | 匯入設定 |
| 329 | `temporarily_show_excluded` *(fossify-commons)* | Temporarily show excluded | 暫停排除項目 |
| 330 | `change_view_type` *(fossify-commons)* | Change view type | 顯示方式 |
| 331 | `contributors` *(fossify-commons)* | Contributors | 貢獻者 |
| 332 | `known_issues` *(fossify-commons)* | Known issues | 已知問題 |
| 333 | `donate_to_fossify` *(fossify-commons)* | Donate to Fossify | 贊助 Fossify |
| 334 | `privacy_policy` *(fossify-commons)* | Privacy policy | 隱私政策 |
| 335 | `create_shortcut` *(fossify-commons)* | Create shortcut | 建立捷徑 |
| 336 | `print` *(fossify-commons)* | Print | 列印 |
| 337 | `search_files` *(fossify-commons)* | Search files | 搜尋檔案 |
| 338 | `search_folders` *(fossify-commons)* | Search folders | 搜尋資料夾 |
| 342 | `manage_excluded_folders` *(fossify-commons)* | Manage excluded folders | 管理排除的資料夾 |
| 343 | `exclude` *(fossify-commons)* | Exclude | 排除 |
| 344 | `exclude_folder` *(fossify-commons)* | Exclude folder | 排除資料夾 |
| 345 | `lock_folder` *(fossify-commons)* | Lock folder | 上鎖資料夾 |
| 346 | `change_cover_image` *(fossify-commons)* | Change cover image | 更換封面圖片 |
| 347 | `select_photo` *(fossify-commons)* | Select photo | 選擇相片 |
| 348 | `use_default` *(fossify-commons)* | Use default | 使用預設 |
| 349 | `column_count` *(fossify-commons)* | Column count | 欄數 |
| 350 | `open_the_recycle_bin` *(fossify-commons)* | Open the recycle bin | 開啟回收桶 |
| 351 | `grid` *(fossify-commons)* | Grid | 格狀 |
| 352 | `list` *(fossify-commons)* | List | 列表 |
| 353 | `resize` *(fossify-commons)* | Resize | 調整尺寸 |
| 354 | `version_placeholder` *(fossify-commons)* | Version %s | 版本 %s |
| 355 | `number_of_items` *(fossify-commons)* | Number of items | 項目數 |
| 356 | `random` *(fossify-commons)* | Random | 隨機 |
| 357 | `shuffle` | Shuffle | 隨機排列 |
| 358 | `stop_showing_excluded` *(fossify-commons)* | Stop showing excluded | 停止顯示已排除的項目 |
| 359 | `copy_to_clipboard` *(fossify-commons)* | Copy to clipboard | 複製到剪貼簿 |
| 360 | `encrypt` | Encrypt | 加密 |
| 361 | `decrypt` | Decrypt | 解密 |
| 362 | `encrypt_album` | Encrypt album | 加密相簿 |
| 363 | `decrypt_album` | Decrypt album | 解密相簿 |
| 364 | `create_new_encrypted_virtual_album` | Create new encrypted virtual album | 建立新的加密虛擬相簿 |
| 365 | `new_album` | New album | 新增相簿 |
| 366 | `filename_without_zip` | Filename (without .zip) | 檔案名稱（不含 .zip） |
| 367 | `favorites_already_exist` | You already have a favorites list | 您已經有一個我的最愛清單 |
| 368 | `delete_existing_list` | Delete existing list | 刪除現有清單 |
| 369 | `merge_lists` | Merge lists | 合併清單 |
| 370 | `confirm` | Confirm | 確認 |
| 371 | `confirm_encrypt_album` | Are you sure you want to encrypt this album? All of its media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | 確定要加密此相簿嗎？其中的所有媒體檔案都會被加密並移至加密保險箱，原始檔案將會被刪除。 |
| 372 | `confirm_encrypt_albums` | Are you sure you want to encrypt the selected albums? All of their media files will be encrypted and moved to the encrypted vault. The original files will be deleted. | 確定要加密所選相簿嗎？其中的所有媒體檔案都會被加密並移至加密保險箱，原始檔案將會被刪除。 |
| 373 | `confirm_encrypt_file` | Are you sure you want to encrypt this file? It will be encrypted and moved to the encrypted vault. The original file will be deleted. | 確定要加密此檔案嗎？它將會被加密並移至加密保險箱，原始檔案將會被刪除。 |
| 374 | `confirm_encrypt_files` | Are you sure you want to encrypt the selected files? They will be encrypted and moved to the encrypted vault. The original files will be deleted. | 確定要加密所選檔案嗎？它們將會被加密並移至加密保險箱，原始檔案將會被刪除。 |
| 375 | `confirm_encrypt_files_to_vault` | The selected files will be encrypted when they are copied into the encrypted vault. Do you want to continue? | 所選檔案複製到加密保險箱時將會被加密。是否要繼續？ |
| 376 | `encrypt_decrypt_notifications` | Encrypt / Decrypt | 加密 / 解密 |
| 377 | `allow_batch_renaming` | Allow batch renaming when multiple files are selected | 選取多個檔案時允許批次重新命名 |
| 378 | `keep_original_remove_from_virtual_album` | Keep the original file, remove it only from this virtual album | 保留原始檔案，僅從此虛擬相簿中移除 |
| 379 | `keep_original_remove_from_favorites` | Keep the original file, remove it only from favorites | 保留原始檔案，僅從我的最愛中移除 |
| 380 | `delete_original_from_favorites_and_virtual_albums` | Delete the original version of a file when it is deleted from favorites and virtual albums | 從我的最愛和虛擬相簿刪除檔案時，一併刪除原始檔案 |
| 381 | `cannot_target_encrypted_album` | Encrypted albums cannot be targeted for this operation | 加密相簿無法作為此操作的目標 |
| 382 | `cannot_mix_encrypted_and_unencrypted` | Cannot combine encrypted and unencrypted items in this operation | 此操作無法同時結合已加密與未加密的項目 |
| 383 | `lock_album` | Lock album | 鎖定相簿 |
| 384 | `unlock_album` | Unlock album | 解鎖相簿 |
| 386 | `auto_backup_favorites_and_virtual_albums` | Back up favorites and virtual albums to device storage | 將我的最愛和虛擬相簿備份至裝置儲存空間 |
| 387 | `encrypt_info_title` | How Encryption Works | 加密運作方式 |
| 388 | `encrypt_info_message` | Folder & File Structure:\n• When an unencrypted album is encrypted, its supported media files are encrypted into a subfolder inside the vault (Secrets).\n• Both the encrypted album name and all file names/contents inside it are encrypted, so nothing is readable outside the app.\n• Non-media files (such as .pdf or .txt), skipped media items, and subfolders remain in place in the original folder.\n• If the source folder becomes empty, whether it is deleted (removing the folder name too) follows your \"Delete empty folders\" setting or the checkbox on the confirmation dialog.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new album such as Album(1) or merge into the existing encrypted album (configurable in Settings).\n• When merging, you can choose whether source files verified 100% bit-identical to the destination are deleted or kept in the source folder.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | 資料夾與檔案結構：\n• 將未加密的相簿加密時，會轉換為加密保險箱（Secrets）內的加密子資料夾。\n• 資料夾名稱與內部所有檔案名稱及內容皆會加密，因此在應用程式外無法讀取任何內容。\n\n若已存在同名相簿：\n• 預設情況下，應用程式會詢問要建立如 Album(1) 的新相簿，或合併至現有的加密相簿（可在設定中調整）。\n• 合併時，您可選擇要刪除已驗證與目的地 100% 位元完全相同的來源檔案，或將其保留在來源資料夾中。\n• 同名但內容不同的檔案（例如 download.jpg）會保留為 download(1).jpg，或依您的衝突解決設定處理。 |
| 389 | `decrypt_info_title` | How Decryption Works | 解密運作方式 |
| 390 | `decrypt_info_message` | Folder & File Structure:\n• When an encrypted album is decrypted, its files are restored to its original location with its current album name and the emptied vault container is removed from the encrypted vault.\n• If no original location was recorded or that storage is unavailable, or if you choose another location, the destination picker opens so you can choose where to extract it.\n• Individual decrypted files are restored with their original name and format to the selected destination folder.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new folder such as Album(1) or merge into the existing destination folder (configurable in Settings).\n• When merging, you can choose whether encrypted copies verified 100% bit-identical to the destination are removed from the vault or kept.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | 資料夾與檔案結構：\n• 將加密相簿解密時，會以目前的相簿名稱還原至其原始位置，並從加密保險箱中移除。\n• 若未記錄原始位置、該儲存空間無法使用，或您選擇其他位置，系統會開啟目的地選擇器，讓您選擇要提取至何處。\n• 單獨解密的檔案會以原始名稱與格式還原至所選的目的地資料夾。\n\n若已存在同名相簿：\n• 預設情況下，應用程式會詢問要建立如 Album(1) 的新資料夾，或合併至現有的目的地資料夾（可在設定中調整）。\n• 合併時，您可選擇要從保險箱移除已驗證與目的地 100% 位元完全相同的加密複本，或將其保留。\n• 同名但內容不同的檔案（例如 download.jpg）會保留為 download(1).jpg，或依您的衝突解決設定處理。 |
| 391 | `vault_location` | Vault location | 保險箱位置 |
| 392 | `vault_location_standard_summary` | Standard (Internal Storage) | 標準（內部儲存空間） |
| 393 | `vault_location_unavailable_summary` | External drive disconnected (%s) | 外接磁碟機已中斷連線 (%s) |
| 394 | `select_vault_location` | Select vault location | 選擇保險箱位置 |
| 395 | `vault_setup_action_title` | Encrypted vault | 加密保險箱 |
| 396 | `create_new_vault_option` | Create new vault | 建立新保險箱 |
| 397 | `use_existing_vault_option` | Use existing vault | 使用現有保險箱 |
| 398 | `where_to_create_vault_title` | Where should the vault be created? | 要在哪裡建立保險箱？ |
| 399 | `vault_location_default_short` | Default location | 預設位置 |
| 400 | `vault_location_custom_short` | Custom Location | 自訂位置 |
| 401 | `no_existing_vault_at_location` | No existing encrypted vault (.vault) was found in the selected folder. | 在所選資料夾中找不到現有的加密保險箱 (.vault)。 |
| 402 | `unlock_existing_vault_at_location_prompt` | An existing encrypted vault was found at %s. Do you want to unlock and use it? Tap No to pick a different folder. | 在 %s 找到現有的加密保險箱。是否要解鎖並使用？輕觸「否」可選擇其他資料夾。 |
| 403 | `vault_location_standard_option` | Standard location (Internal Storage > Calypso Gallery > Secrets) | 標準位置（內部儲存空間 > Calypso Gallery > Secrets） |
| 404 | `vault_location_custom_option` | Custom / External location (USB drive, SD card, or custom folder) | 自訂 / 外部位置（USB 磁碟機、SD 卡或自訂資料夾） |
| 405 | `external_vault_unavailable_title` | External vault unavailable | 無法存取外部保險箱 |
| 406 | `external_vault_unavailable_prompt` | Your configured vault location (%s) is currently disconnected or unavailable. Plug in the drive and tap Retry, or choose another vault location. | 您設定的保險箱位置 (%s) 目前已中斷連線或無法使用。請接上磁碟機並輕觸「重試」，或選擇其他保險箱位置。 |
| 407 | `retry` | Retry | 重試 |
| 408 | `change_vault_location` | Change location | 變更位置 |
| 409 | `existing_vault_detected_at_location` | Existing vault found at %s. Enter its password or PIN to unlock it. | 在 %s 找到現有保險箱。請輸入密碼或 PIN 以解鎖。 |
| 410 | `create_new_vault_at_location_prompt` | No vault exists at %s. Do you want to create a new encrypted vault at this location? | %s 尚無保險箱。是否要在此位置建立新的加密保險箱？ |
| 411 | `usb_direct_filesystem_required` | This USB path is only exposed through Android\'s virtual OTG provider and cannot be accessed directly as a filesystem path. Please choose a mounted storage directory or a folder on internal storage / SD card. | 此 USB 路徑僅透過 Android 虛擬 OTG 提供者公開，無法直接作為檔案系統路徑存取。請選擇已掛載的儲存目錄，或內部儲存空間 / SD 卡上的資料夾。 |
| 412 | `vault_location_not_writable` | The selected folder does not exist or is not writable on this device. | 所選資料夾不存在，或無法在此裝置上寫入。 |
| 413 | `vault_location_not_readable` | The selected folder does not exist or is not readable on this device. | 所選資料夾不存在，或無法在此裝置上讀取。 |
| 414 | `sync_vault_from_external` | Import encrypted media from CLI | 從 CLI 匯入加密媒體 |
| 415 | `sync_vault_select_source_prompt` | How Encrypted Media Import Works:\n\n1. Prepare on your phone:\nSettings → Prepare CLI bridge creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker.\n\n2. Encrypt on the computer:\nPut your photos and videos in To_Encrypt. On Windows and Linux the launcher transfers the bridge automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The CLI writes encrypted .bin files, album metadata and a pending_sync list into the bridge folder - never into your vault. Root files go to Default Secret Album; subfolders become encrypted albums.\n\n3. Merge into the active vault:\nTap this row in Settings. All pending files are imported into the vault that is currently active in the app. Identical files are skipped and same-name files with different content become name(1). The bridge is cleaned only after a completely successful import. | 加密媒體匯入的運作方式：\n\n1. 在手機上準備：\n設定 → 準備 CLI 橋接資料夾 會為目前活動的保險箱在 Calypso Gallery/CLI 下建立資料夾，內含保險箱標頭檔 (vault) 與 cli_bridge 標記。\n\n2. 在電腦上加密：\n請將照片與影片放入 To_Encrypt。在 Windows 與 Linux 上，執行 run.bat / run.sh 時啟動程式會自動傳輸橋接資料夾；在 macOS 上請使用 OpenMTP 複製。CLI 會將加密的 .bin 檔案、相簿中繼資料與 pending_sync 清單寫入橋接資料夾，絕不寫入您的保險箱。根目錄的檔案會進入 Default Secret Album；子資料夾會成為加密相簿。\n\n3. 合併至活動保險箱：\n在設定中點選此列。所有待處理檔案都會匯入應用程式目前活動的保險箱。完全相同的檔案會略過，同名但內容不同的檔案會變成 name(1)。橋接資料夾只有在完全成功的匯入後才會清理。 |
| 416 | `conflict_handling_mode_label` | File conflict & duplicate resolution | 檔案衝突與重複處理方式 |
| 417 | `conflict_handling_auto_short` | Automatic (Experimental — Auto-skip identical, rename different as (1)) | 全自動（預設 — 略過相同檔案，不同檔案重新命名為 (1)） |
| 418 | `conflict_handling_smart_dialog_short` | Smart dialog (Auto-skip identical, ask when content differs) | 智慧對話方塊（自動略過相同檔案，僅在內容不同時詢問） |
| 419 | `album_crypto_conflict_mode_label` | Album conflict (Encrypt / Decrypt) | 相簿衝突（加密 / 解密） |
| 420 | `album_crypto_conflict_ask` | Always ask (Default) | 一律詢問（預設） |
| 421 | `album_crypto_conflict_merge` | Merge into existing album | 合併至現有相簿 |
| 422 | `album_crypto_conflict_merge_delete_identical` | Merge into existing album and automatically delete identical sources | 合併至現有相簿並自動刪除相同來源 |
| 423 | `album_crypto_conflict_rename` | Create new album as (1) | 建立新相簿為 (1) |
| 424 | `album_crypto_conflict_title` | Album Already Exists | 相簿已存在 |
| 425 | `album_crypto_conflict_message` | An album named \"%s\" already exists at the destination. How would you like to proceed? | 目的地已存在名為「%s」的相簿。您要如何處理？ |
| 426 | `album_crypto_conflict_message_multiple` | %1$d selected albums already exist at the destination. How would you like to proceed?\n\nYour choice will apply to all conflicting albums. To choose separately per album, select and process them one by one. | 所選的 %1$d 個相簿已存在於目的地。您要如何處理？\n\n您的選擇將套用至所有衝突的相簿。若要為每個相簿分別選擇，請逐一選取並處理。 |
| 427 | `album_crypto_conflict_rename_option` | Create new album as \"%s\" | 建立新相簿為「%s」 |
| 428 | `album_crypto_conflict_rename_option_multiple` | Create new albums as (1), (2), … | 建立新相簿為 (1)、(2)、… |
| 429 | `album_crypto_conflict_merge_option` | Merge into existing \"%s\" | 合併至現有的「%s」 |
| 430 | `album_crypto_conflict_merge_option_multiple` | Merge into existing albums | 合併至現有相簿 |
| 431 | `album_crypto_delete_identical_source` | Delete identical source files (100% bit-by-bit verified) | 刪除相同的來源檔案（已 100% 逐位元驗證） |
| 432 | `album_crypto_dont_ask_again` | Remember album conflict choice (merge or rename) | 記住相簿衝突選擇（合併或重新命名） |
| 433 | `album_crypto_merge_identical_title` | Identical Files During Merge | 合併期間的相同檔案 |
| 434 | `album_crypto_merge_identical_message` | When merging into \"%1$s\", if any files are already 100%% bit-identical at the destination, should their source copies be deleted or kept? | 合併至「%1$s」時，若目的地已有 100%% 位元完全相同的檔案，要刪除或保留其來源複本？ |
| 435 | `album_crypto_merge_identical_message_multiple` | When merging the %1$d conflicting albums, if any files are already 100%% bit-identical at the destination, should their source copies be deleted or kept? | 合併 %1$d 個衝突相簿時，若目的地已有 100%% 位元完全相同的檔案，要刪除或保留其來源複本？ |
| 436 | `delete_identical_sources` | Delete identical | 刪除相同檔案 |
| 437 | `keep_identical_sources` | Keep in source | 保留於來源 |
| 438 | `fast_large_duplicate_check_label` | Fast duplicate check for large files (>8 MB) | 大型檔案快速重複檢查 (>8 MB) |
| 439 | `fast_large_duplicate_check_hint` | Crucial for transfers containing large files: checks 5 blocks (1.25 MB total) per file instead of reading whole files, speeding up duplicate checks dozens of times. | 對包含大型檔案的傳輸至關重要：每個檔案僅檢查 5 個區塊（共 1.25 MB）而不必讀取整個檔案，可將重複檢查加速數十倍。 |
| 440 | `fast_large_duplicate_check_info_title` | Fast Duplicate Check (>8 MB) | 快速重複檢查 (>8 MB) |
| 441 | `conflict_handling_explanation_title` | File Conflict & Duplicate Resolution | 檔案衝突與重複解決 |
| 442 | `conflict_handling_explanation_message` | When copying, moving, encrypting, or decrypting files and albums (including album merges), if a file with the same name already exists at the destination:\n\n• Standard dialog (Default): Checks filename only (like the original Fossify Gallery app) without comparing file contents, and asks you to Skip / Overwrite / Keep both.\n• Smart dialog: Checks file sizes and bit-by-bit contents in RAM (encrypted files stay in memory), auto-skips identical duplicates, and asks with side-by-side previews (Skip / Overwrite / Keep both) only when content differs.\n• Automatic (Experimental): Auto-skips identical duplicates and automatically keeps both different files by naming the incoming file download(1).jpg, download(2).jpg. | 複製、移動、加密或解密檔案與相簿時，若目的地已存在同名檔案：\n\n1. 逐位元重複檢查 (RAM)：\n應用程式會先檢查檔案大小，若大小相符，則在 RAM 中逐位元比對檔案內容（加密檔案會在記憶體中檢查，不會將明文寫入磁碟）。複製/移動期間，相同檔案會被略過，原始檔案在來源資料夾中保持不變。在加密/解密期間合併相簿時，您可選擇要刪除或保留 100% 位元完全相同的來源檔案。\n\n2. 同名但內容不同（例如兩個不同的 download.jpg 檔案）：\n• 全自動（預設）：將新檔案命名為 download(1).jpg、download(2).jpg，不中斷您的操作並保留兩個檔案。\n• 智慧對話方塊：仍會靜默略過位元完全相同的檔案，僅在兩個檔案同名但內容不同時詢問（略過 / 覆寫 / 兩者皆保留）。 |
| 443 | `syncing_vault_progress` | Syncing vault from external drive… | 正在從外接磁碟機同步保險箱… |
| 444 | `vault_sync_summary_message` | Vault sync complete:\n• Copied: %1$d\n• Renamed (name conflict): %2$d\n• Skipped (identical): %3$d\n• Failed: %4$d | 保險箱同步完成：\n• 已複製：%1$d\n• 已重新命名（名稱衝突）：%2$d\n• 已略過（相同）：%3$d\n• 失敗：%4$d |
| 445 | `vault_sync_nothing_to_sync` | No pending CLI-encrypted media (pending_sync) was found in the selected folder. | 在所選資料夾中找不到待處理的 CLI 加密媒體 (pending_sync)。 |
| 446 | `vault_sync_same_folder_error` | The selected source folder is the same as your active vault. | 所選的來源資料夾與您使用中的保險箱相同。 |
| 447 | `use_for_this_album` | Use for this album only | 僅套用於此相簿 |
| 457 | `export_encrypted_vault` | Export encrypted vault | 匯出加密保險箱 |
| 458 | `export_vault_only_header` | Export folder containing only .vault file | 僅匯出包含 .vault 檔案的資料夾 |
| 459 | `export_vault_entire_folder` | Export entire folder | 匯出整個資料夾 |
| 460 | `export_vault_only_header_info` | To add media items encrypted on other devices using the supported CLI tool to the encrypted vault on your phone, you only need to use a folder named Secrets containing the .vault file. | 若要將使用支援的 CLI 工具在其他裝置上加密的媒體項目新增至手機上的加密保險箱，您只需使用一個名為 Secrets 且包含 .vault 檔案的資料夾即可。 |
| 461 | `exporting_vault_progress` | Exporting encrypted vault… | 正在匯出加密保險箱… |
| 462 | `vault_export_same_folder_error` | The export destination cannot be the active vault folder or inside it. | 匯出目的地不可為使用中的保險箱資料夾或其子資料夾。 |
| 463 | `conflict_handling_standard_dialog_summary` | Standard dialog | 標準對話方塊 |
| 464 | `conflict_handling_smart_dialog_summary` | Smart dialog | 智慧對話方塊 |
| 465 | `conflict_handling_auto_summary` | Automatic (Experimental) | 全自動（實驗性） |
| 466 | `conflict_handling_standard_dialog_short` | Standard dialog (Default — Checks filename only, like original Fossify Gallery) | 標準對話方塊（預設 — 僅檢查檔名，與原始 Fossify Gallery 相同） |
| 467 | `skipped_encrypt_files_mode_label` | Manage skipped files during encryption | 管理加密期間略過的檔案 |
| 468 | `skipped_encrypt_files_info_message` | Choose whether files skipped in the source folder during encryption should be kept or deleted for security. This choice also applies to album conflicts during album encryption (see setting below) when the source album is merged into an existing album at the destination. | 選擇加密期間在來源資料夾中略過的檔案要保留還是刪除，以確保安全性。當來源相簿在目的地合併至現有相簿時，此選擇也適用於相簿加密期間的相簿衝突（請參閱下方設定）。 |
| 469 | `skipped_crypto_files_ask` | Always ask (Default) | 一律詢問（預設） |
| 470 | `skipped_crypto_files_keep` | Keep | 保留 |
| 471 | `skipped_crypto_files_delete` | Delete | 刪除 |
| 472 | `skipped_crypto_files_encrypt_message` | The files you skipped were not transferred. For your privacy, you can delete these files. | 您略過的檔案未被轉移。為了您的隱私，可以刪除這些檔案。 |
| 473 | `skipped_crypto_files_decrypt_message` | The files you skipped were not transferred. You can delete these files. | 您略過的檔案未被轉移。您可以刪除這些檔案。 |
| 474 | `skipped_crypto_files_identical_encrypt_message` | Files that already exist in the destination folder were not transferred. For your privacy, you can delete these files. | 目的地資料夾中已存在的檔案未被轉移。為了您的隱私，可以刪除這些檔案。 |
| 475 | `skipped_crypto_files_identical_decrypt_message` | Files that already exist in the destination folder were not transferred. You can delete these files. | 目的地資料夾中已存在的檔案未被轉移。您可以刪除這些檔案。 |
| 476 | `skipped_crypto_files_both_encrypt_message` | The files you skipped and the files that already exist in the destination folder were not transferred. For your privacy, you can delete these files. | 您略過的檔案以及目的地資料夾中已存在的檔案未被轉移。為了您的隱私，可以刪除這些檔案。 |
| 477 | `skipped_crypto_files_both_decrypt_message` | The files you skipped and the files that already exist in the destination folder were not transferred. You can delete these files. | 您略過的檔案以及目的地資料夾中已存在的檔案未被轉移。您可以刪除這些檔案。 |
| 478 | `skipped_crypto_files_always_ask` | Always ask | 一律詢問 |
| 479 | `delete_skipped_files_confirm_title` | Are you sure? | 確定要繼續嗎？ |
| 480 | `delete_skipped_files_confirm_message` | Your files will be deleted! | 您的檔案將會被刪除！ |
| 481 | `date_tie_break_label` | When content is identical but dates differ | 當內容相同但日期不同時 |
| 482 | `date_tie_break_keep_target` | Keep the existing file\'s date (default) | 保留現有檔案的日期（預設） |
| 483 | `date_tie_break_use_source` | Use the source file\'s date | 使用來源檔案的日期 |
| 484 | `date_tie_break_ask` | Always ask | 一律詢問 |
| 485 | `date_tie_break_hint` | Applies only to Smart dialog and Automatic mode. The Standard dialog is not affected. | 僅適用於智慧對話方塊與全自動模式。標準對話方塊不受影響。 |
| 486 | `date_tie_break_ask_info_title` | Why "Always ask" disables Smart dialog and Automatic mode | 為何「一律詢問」會停用智慧對話方塊與全自動模式 |
| 487 | `date_tie_break_ask_info_message` | Smart dialog and Automatic mode exist for one reason: to skip files whose content is already present, so you only see the files that really need your attention — same name, different content. That is exactly the case where comparing thumbnails can reveal bit-rot.\n\nIf you choose "Always ask" here, every identical file with a different date comes back to you as a conflict. In Smart dialog you will see two thumbnails of the very same picture, with nothing to verify, and you can decide there. Automatic (Experimental) mode never shows a dialog, so "Always ask" is not available there — selecting Automatic falls back to "Keep the existing file's date".\n\nUse this option only if you deliberately want to review every date difference, for example to fix a wrong date by hand.\n\nNote: when content is bit-identical, the EXIF capture date is identical too. A date difference means one side lost its EXIF data and fell back to the file modification date (the copy date). | 智慧對話方塊與全自動模式存在的目的只有一個：略過內容已存在的檔案，讓您只看到真正需要留意的檔案 — 名稱相同、內容不同。而這正是比較縮圖能發現位元腐壞的情況。\n\n若您在這裡選擇「一律詢問」，每個日期不同但內容相同的檔案都會再次以衝突的形式呈現。在智慧對話方塊中，您會看到同一張圖片的兩個縮圖，卻沒有任何可驗證的差異，您可以在那裡自行決定。全自動（實驗性）模式一律不顯示對話方塊，因此「一律詢問」在此模式中無法使用；選擇全自動模式時會回退到「保留現有檔案的日期（預設）」。\n\n請僅在您刻意想逐一檢視每個日期差異時才使用此選項，例如手動修正錯誤的日期。\n\n注意：當內容逐位元完全相同時，EXIF 拍攝日期也會相同。日期不同代表其中一側遺失了 EXIF 資料，轉而使用檔案修改日期（複製日期）。 |
| 488 | `smart_conflict_counter` | %1$s (%2$d / %3$d) | %1$s (%2$d / %3$d) |
| 489 | `smart_conflict_incoming_label` | Incoming (New) | 傳入（新） |
| 490 | `smart_conflict_existing_label` | Existing (Target) | 現有（目標） |
| 491 | `smart_conflict_corrupted_unreadable` | Corrupted or unreadable | 已損毀或無法讀取 |
| 492 | `smart_conflict_integrity_failed` | Integrity check failed (Bit-rot / Corrupted) | 完整性檢查失敗（位元腐壞／損毀） |
| 493 | `smart_conflict_tap_to_preview` | Tap either thumbnail to inspect full-size preview | 輕觸任一縮圖以檢視全尺寸預覽 |
| 494 | `smart_conflict_comparing` | Comparing file contents and dates… | 正在比較檔案內容與日期… |
| 495 | `smart_conflict_content_differs_warning` | File contents differ.\nIf these two files were supposed to be the same, data corruption may have occurred. Keeping both and inspecting them is recommended. | 檔案內容不同。\n若這兩個檔案原本應該相同，可能發生了資料損毀。建議保留兩者並加以檢視。 |
| 496 | `smart_conflict_date_taken_differs` | File contents are identical, creation (date taken) timestamps differ. | 檔案內容相同，但建立（拍攝日期）時間戳記不同。 |
| 497 | `smart_conflict_modified_date_differs` | File contents are identical, modification dates differ. | 檔案內容相同，但修改日期不同。 |
| 498 | `smart_conflict_both_dates_differ` | File contents are identical, creation and modification dates differ. | 檔案內容相同，但建立與修改日期不同。 |
| 499 | `smart_conflict_meta_date_taken` | Taken: %s | 拍攝日期：%s |
| 500 | `smart_conflict_meta_date_modified` | Modified: %s | 修改日期：%s |
| 501 | `album_type_icons` | Album type icons | 相簿類型圖示 |
| 502 | `virtual_folders` | Virtual albums | 虛擬相簿 |
| 503 | `favorites_album` | Favorites | 我的最愛 |
| 504 | `excluded_folders_album` | Excluded folders | 已排除的資料夾 |
| 505 | `hidden_folders_album` | Hidden folders | 隱藏資料夾 |
| 506 | `temporarily_show_hidden_folders` | Temporarily show hidden folders | 暫時顯示隱藏資料夾 |
| 507 | `stop_showing_hidden_folders` | Stop showing hidden folders | 停止顯示隱藏資料夾 |
| 508 | `unexclude` | Stop excluding | 停止排除 |
| 509 | `hide_folder` | Hide | 隱藏 |
| 510 | `unhide_folder` | Unhide | 取消隱藏 |
| 511 | `about_title` | About Calypso Gallery | 關於 Calypso Gallery |
| 512 | `about_version` | Version %1$s (%2$s) | 版本 %1$s (%2$s) |
| 513 | `about_fork_description` | Calypso Gallery is a security-hardened, independently maintained personal fork of Fossify Gallery. Thanks to the original authors and contributors of Fossify Gallery. It is an unofficial project and is not affiliated with, endorsed by, or supported by the Fossify organization. | Calypso Gallery 是由個人獨立維護、強化安全性的 Fossify Gallery 分支。感謝 Fossify Gallery 的原始作者與貢獻者。此為非官方專案，與 Fossify 組織無任何關聯，亦未獲得其認可或支援。 |
| 514 | `about_modification_notice` | This distribution is a modified version of Fossify Gallery v1.14.2 (2688360, 07-11-2026). All fork-specific modifications are documented in FORK_CHANGELOG.md. | 此發行版本是 Fossify Gallery v1.14.2 (2688360, 07-11-2026) 的修改版本。所有分支專屬的修改皆記錄於 FORK_CHANGELOG.md。 |
| 515 | `about_license_heading` | License | 授權條款 |
| 516 | `about_gpl_notice` | This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 of the License.\n\nThis program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.\n\nYou should have received a copy of the GNU General Public License along with this program. If not, use the license action below or visit https://www.gnu.org/licenses/. | 本程式為自由軟體：您可以依據自由軟體基金會所發布的 GNU General Public License 第 3 版條款，重新散佈及／或修改本程式。\n\n本程式係以「希望能有所用途」之心散佈，但「不提供任何擔保」；亦不隱含對可銷售性或適合特定用途之擔保。詳情請參閱 GNU General Public License。\n\n您應已隨本程式收到一份 GNU General Public License 的副本。若未收到，請使用下方的授權動作，或造訪 https://www.gnu.org/licenses/。 |
| 517 | `about_read_gpl_license` | Read the GNU GPL v3 license | 閱讀 GNU GPL v3 授權條款 |
| 519 | `about_source_heading` | Source code | 原始碼 |
| 520 | `about_corresponding_source_notice` | The complete corresponding source for this fork is kept in the fork repository. Tagged releases also have a matching source archive. The repository contains the build scripts, dependency declarations, and complete fork history needed to inspect and rebuild the project. | 本分支完整的對應原始碼保存在分支儲存庫中。已標記的發行版本也提供相對應的原始碼封存檔。該儲存庫包含檢視與重新建置專案所需的建置指令碼、相依性宣告及完整的分支歷史。 |
| 521 | `about_fork_source` | Fork source code and corresponding source | 分支原始碼與對應原始碼 |
| 522 | `about_release_sources` | Release source archives | 發行版本原始碼封存檔 |
| 523 | `about_fork_issues` | Fork issue tracker | 分支問題追蹤器 |
| 524 | `about_upstream_source` | Upstream Fossify Gallery source code | 上游 Fossify Gallery 原始碼 |
| 525 | `about_upstream_project` | Upstream Fossify project | 上游 Fossify 專案 |
| 526 | `about_help_heading` | Help and legal information | 說明與法律資訊 |
| 527 | `about_faq` | Frequently asked questions | 常見問題 |
| 528 | `about_third_party_licenses` | Third-party licenses | 第三方授權條款 |
| 529 | `gpl_license_title` | GNU General Public License v3 | GNU General Public License v3 |
| 534 | `argon2_profile_title` | Brute-Force resistance | 暴力破解防護 |
| 538 | `brute_force_time_title` | Targeted vault unlock time | 設定的保險箱解鎖時間 |
| 539 | `brute_force_time_hint` | Select the time spent during opening the encrypted vault. Keeping this value high provides extra security by making brute-force attacks harder. | 選擇開啟加密保險箱時所花費的時間。提高此值可讓暴力破解攻擊更為困難，提供額外的安全性。 |
| 540 | `brute_force_time_min_hint` | The lower bound is this device's safe standard time. | 下限為此裝置的安全標準時間。 |
| 541 | `brute_force_time_value_device` | %1$.1f s (on this device) | %1$.1f 秒（此裝置） |
| 542 | `brute_force_time_out_of_range` | This time is above the selectable maximum (10 s). Tap to change it. | 此時間超過可選上限（10 秒）。點按即可變更。 |
| 543 | `brute_force_time_value` | %1$.1f s | %1$.1f 秒 |
| 544 | `brute_force_actual_params` | Stored: %1$d MiB / %2$d rounds | 已儲存：%1$d MiB / %2$d 回合 |
| 545 | `brute_force_clamped` |  (clamped) |  （已限制） |
| 551 | `show_pin_dots` | Show a dot for each PIN digit | 輸入 PIN 時，每位數字顯示一個圓點 |
| 552 | `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | 加密時顯示相簿縮圖 |
| 553 | `encrypt_thumbnails_notice_title` | Album thumbnails view | 相簿縮圖檢視 |
| 554 | `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | 從一般相簿加密檔案時，加密相簿的封面縮圖會顯示在畫面上。任何看到您螢幕的人都可能看到私人相簿的預覽畫面。 |

## Settings Headers, Font Options & File Encryption Info

Added/overridden in `values-zh-rTW/strings.xml` for Settings section headers, font picker options (`Monospace` standardized), and file-only encryption info dialog:

| # | Key (`name`) | English | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) |
|--:|---|---|---|
| 1 | `application_settings` | Application | 應用程式 |
| 2 | `video_playback_settings` | Video playback | 影片播放 |
| 3 | `thumbnails_and_scrolling_settings` | Thumbnails & scrolling | 縮圖與捲動 |
| 4 | `media_viewer_settings` | Media viewer | 媒體檢視器 |
| 5 | `security_and_vault_settings` | Security & encrypted vault | 安全性與加密保險箱 |
| 6 | `font_system_default` | System default | 系統預設 |
| 7 | `font_monospace` | Monospace | 等寬 |
| 8 | `encrypt_files_info_message` | Folder & File Structure:\n• When an unencrypted album is encrypted, it is converted into an encrypted subfolder inside the vault (Secrets).\n• Both the folder name and all file names/contents inside it are encrypted, so nothing is readable outside the app. | 資料夾與檔案結構：\n• 將未加密的相簿加密時，會轉換為加密保險箱（Secrets）內的加密子資料夾。\n• 資料夾名稱與內部所有檔案名稱及內容皆會加密，因此在應用程式外無法讀取任何內容。 |

## Missing UI strings added (this revision)

`org.fossify:commons:7.1.3` does not provide these keys for Traditional Chinese, and `unlocking_encrypted_vault` was missing from the app-owned resources, so local overrides were added to `values-zh-rTW/strings.xml`.

| Key (`name`) | English source | Traditional Chinese | Notes |
|---|---|---|---|
| `search_in_placeholder` | Search in %s | 在 %s 中搜尋 | fossify-commons override; `%s` = album/folder name |
| `open_biometric_dialog` | Open biometric ID verification dialog | 開啟生物辨識 ID 驗證對話框 | fossify-commons override; Biometrics tab of the inherited security dialog |
| `authenticate` | Authenticate | 驗證 | fossify-commons override; system biometric prompt title |
| `unlocking_encrypted_vault` | Unlocking encrypted vault… | 正在解鎖加密保險箱… | App-owned key; consistent with existing vault terminology |

## Appearance — Custom Colors & Saved Themes (9 keys)

Added to `values-zh-rTW/strings.xml` for the Appearance settings **Custom colors** section and **Saved themes** workflow (English source strings in `values/strings.xml` were also completed):

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `custom_colors` | Custom colors | 自訂顏色 | Appearance settings section header |
| 2 | `saved_themes` | Saved themes | 已儲存的主題 | Appearance settings row and dialog title |
| 3 | `save_theme` | Save theme | 儲存主題 | Positive dialog button to save current custom theme |
| 4 | `theme_saved` | Theme saved | 已儲存主題 | Toast shown after saving a custom theme |
| 5 | `theme_already_saved` | This theme is already saved | 此主題已儲存 | Toast shown when the current palette is already saved or built-in |
| 6 | `no_saved_themes` | No saved themes yet | 尚無已儲存的主題 | Empty state message in the Saved themes dialog |
| 7 | `custom_theme_name` | Custom theme | 自訂主題 | Base name for newly saved custom themes (suffixed with index) |
| 8 | `discard_changes_question` | Do you want to save your changes? | 要儲存您的變更嗎？ | Prompt shown when switching themes with unsaved custom color changes |
| 9 | `continue_without_saving` | Continue without saving | 不儲存並繼續 | Negative dialog button to discard unsaved custom color changes |

## Onboarding & Full-Screen Permission Flow (29 keys)

Added to `values-zh-rTW/strings.xml` for the 3-screen first-launch welcome and full-screen permission flow (unsupported system locales fall back cleanly to English in `values/strings.xml`). Also removed the retired `auto_backup_prompt_message` key since auto-backup is now enabled by default and always shown in Settings.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `onboarding_motto` | No sign-up, no cloud, just your gallery. | 免註冊、無雲端，專屬於您的圖庫。 | Welcome screen tagline |
| 2 | `onboarding_offline_title` | Completely Offline | 完全離線 | Welcome card 1 title |
| 3 | `onboarding_offline_desc` | Never connects to the internet. Your data belongs only to you. | 不連線至網際網路。您的資料只屬於您自己。 | Welcome card 1 description |
| 4 | `onboarding_vault_title` | Encrypted Vault | 加密保險箱 | Welcome card 2 title |
| 5 | `onboarding_vault_desc` | Encrypt your photos and videos. No one else can access them. | 加密您的相片與影片。除了您以外無人能存取。 | Welcome card 2 description |
| 6 | `onboarding_albums_title` | Playlists for your photos | 相片專屬的播放清單 | Welcome card 3 title |
| 7 | `onboarding_albums_desc` | Virtual albums let you bring the files you want to see together in a single album, without moving them between folders or creating copies on disk. Unlike a regular copy, they use no extra storage because only the original file is kept on disk. You can add the same file to as many albums as you like, while your folder structure stays exactly as it is. | 虛擬相簿可讓您將想一起查看的檔案集中在單一相簿中，不必在資料夾之間移動，也不會在磁碟上建立副本。與一般複製不同，它不會耗用儲存空間，因為磁碟上只保留原始檔案。您可以將同一個檔案加入任意數量的相簿，而資料夾結構維持不變。 | Welcome card 3 description |
| 8 | `onboarding_media_permission_note` | Media access permission is required to display your photos and videos. | 顯示您的相片與影片需要媒體存取權限。 | Welcome footer media permission note |
| 9 | `onboarding_continue` | Continue | 繼續 | Welcome primary button |
| 10 | `onboarding_media_required_title` | Full media access required | 需要完整的媒體存取權限 | Media permission screen title |
| 11 | `onboarding_media_required_desc` | Calypso Gallery needs full access to display all your photos and videos. | Calypso 圖庫需要完整存取權限才能顯示您所有的相片與影片。 | Media permission screen description |
| 12 | `onboarding_media_steps_header` | How to enable permission | 如何開啟權限 | Settings steps card header |
| 13 | `onboarding_media_step_1` | Settings | 設定 | Settings guide step 1 |
| 14 | `onboarding_media_step_2` | Permissions | 權限 | Settings guide step 2 |
| 15 | `onboarding_media_step_3` | Photos and videos | 相片和影片 | Settings guide step 3 |
| 16 | `onboarding_media_step_4` | Allow all | 一律全部允許 | Settings guide step 4 (final) |
| 17 | `onboarding_media_required_hint` | Once access is granted, your gallery will open automatically when you return to the app. | 授予權限後返回應用程式，圖庫將會自動開啟。 | Media permission screen return hint |
| 18 | `onboarding_go_to_settings` | Go to settings | 前往設定 | Media permission primary button |
| 19 | `onboarding_close` | Close | 關閉 | Media permission secondary button |
| 20 | `onboarding_all_files_title` | All files access | 所有檔案存取權 | All files access screen title |
| 21 | `onboarding_all_files_desc` | All files access is recommended for the Encrypted Vault and seamless file management. | 建議開啟所有檔案存取權，以順暢使用加密保險箱與檔案管理功能。 | All files access screen subtitle |
| 22 | `onboarding_all_files_vault_title` | Encrypted Vault and hidden folders | 加密保險箱與隱藏資料夾 | All files card 1 title |
| 23 | `onboarding_all_files_vault_desc` | Manage your encrypted files and hidden folders without system restrictions. | 不受系統限制地管理加密檔案與隱藏資料夾。 | All files card 1 description |
| 24 | `onboarding_all_files_backup_title` | Don\'t lose your Favorites and Virtual Albums | 別遺失我的最愛與虛擬相簿 | All files card 2 title |
| 25 | `onboarding_all_files_backup_desc` | Keep your favorites and virtual albums automatically backed up on your device even if you accidentally uninstall the app. You can turn off automatic backup anytime in app settings. | 即使不小心解除安裝應用程式，我的最愛與虛擬相簿仍會自動備份在您的裝置上。您隨時可以在應用程式設定中關閉自動備份。 | All files card 2 description |
| 26 | `onboarding_all_files_offline_title` | Still completely on your device | 依然完全保留在您的裝置上 | All files card 3 title |
| 27 | `onboarding_all_files_offline_desc` | The app stays completely offline, this permission is used only for local file operations. | 應用程式仍會保持離線運作，此權限僅用於本機檔案操作。 | All files card 3 description |
| 28 | `onboarding_grant_access` | Grant access | 授予權限 | All files primary button |
| 29 | `onboarding_not_now` | Not now | 稍後再說 | All files secondary button |

## Vault Lock & Album Header Polish (4 keys)

Added to `values-zh-rTW/strings.xml` for the redesigned Vault Lock screen biometric button and album interior header.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `use_biometrics` | Use biometrics | 使用生物辨識 | Vault lock screen biometric button label |
| 2 | `media_header_items_count` | %d items | %d 個項目 | MediaActivity album header item count |
| 3 | `media_header_virtual_album` | Virtual album · %d items | 虛擬相簿 · %d 個項目 | MediaActivity virtual album header subtitle |
| 4 | `media_header_encrypted_album` | Encrypted album · %d items | 加密相簿 · %d 個項目 | MediaActivity encrypted album header subtitle |
## Appearance Live Preview (4 keys)

Added to `values-zh-rTW/strings.xml` for the live Appearance preview card and WCAG contrast warning.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `appearance_preview` | Preview | 預覽 | Appearance live preview section header |
| 2 | `appearance_preview_text` | Your memories, your colors | 您的回憶，您的色彩 | Appearance preview sample headline |
| 3 | `appearance_preview_button` | Sample button | 範例按鈕 | Appearance preview sample button |
| 4 | `appearance_contrast_warning` | Low contrast: text %1$.1f:1, button %2$.1f:1. Increase it for readability. | 對比度過低：文字 %1$.1f:1、按鈕 %2$.1f:1。請提高對比以利閱讀。 | WCAG contrast warning in Appearance preview |

## Vault Privacy Input Toggle (1 key)

Added to `values-zh-rTW/strings.xml` for the optional shoulder-surfing protection switch (default off).

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `hide_vault_key_presses` | Hide key presses when entering vault password | 輸入保險庫密碼時隱藏按鍵回饋 | Settings switch to hide PIN/password key press feedback |

## PIN Dot Indicator Setting (1 key)

Added to `values-zh-rTW/strings.xml` for the optional per-digit PIN dot indicator (default off; only shown for PINs of at most 16 digits).

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_pin_dots` | Show a dot for each PIN digit | 輸入 PIN 時，每位數字顯示一個圓點 | Settings switch; hidden for alphanumeric vaults and PINs longer than 16 digits |

## KDF Unlock-Time Hint Revision (this revision)

Updated `brute_force_time_hint` and added `brute_force_time_min_hint` in `values-zh-rTW/strings.xml`. The lower-bound sentence is appended only when the device's measured safe floor is above 1.0 s.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_time_hint` | Select the time spent during opening the encrypted vault. Keeping this value high provides extra security by making brute-force attacks harder. | 選擇開啟加密保險箱時所花費的時間。提高此值可讓暴力破解攻擊更為困難，提供額外的安全性。 | Explanation shown in the target vault unlock time dialog |
| 2 | `brute_force_time_min_hint` | The lower bound is this device's safe standard time. | 下限為此裝置的安全標準時間。 | Appended only when minSec > 1.0 |

## Biometric Unavailability Explanation (this revision)

Added to `values-zh-rTW/strings.xml`. The Settings row now stays visible when a vault exists; if the device only has weak (Class 2) biometrics or cannot create a hardware-backed key, the row is disabled and these strings explain why in a dialog and under the row. They replace the short `no_biometric_hardware_or_enrolled` toast. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_biometric_unavailable_title` | Biometric vault access unavailable | 無法使用保險箱生物辨識存取 | Dialog title |
| 2 | `vault_biometric_unavailable_no_hardware` | This device has no strong biometric hardware (fingerprint or Class 3 face unlock). Vault biometric access is unavailable; use your PIN or password. | 此裝置沒有強式生物辨識硬體（指紋或第 3 類臉部解鎖）。無法使用保險箱生物辨識存取，請改用 PIN 碼或密碼。 | `BIOMETRIC_ERROR_NO_HARDWARE` |
| 3 | `vault_biometric_unavailable_none_enrolled` | No strong biometric is enrolled. Weak face unlock is not accepted; enrol a fingerprint or a Class 3 face unlock in system settings. | 未註冊強式生物辨識。系統不接受弱式臉部解鎖；請在系統設定中註冊指紋或第 3 類臉部解鎖。 | `BIOMETRIC_ERROR_NONE_ENROLLED`; weak face unlock rejected |
| 4 | `vault_biometric_unavailable_hw_unavailable` | The biometric sensor is temporarily unavailable. Try again later. | 生物辨識感測器暫時無法使用。請稍後再試。 | `BIOMETRIC_ERROR_HW_UNAVAILABLE` |
| 5 | `vault_biometric_unavailable_security_update` | Biometrics require a security update before they can be used. | 使用生物辨識前，需要先安裝安全性更新。 | `BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED` |
| 6 | `vault_biometric_unavailable_no_secure_key` | A hardware-backed key (TEE/StrongBox) could not be created on this device. Vault biometric access is disabled for security reasons. | 無法在此裝置上建立硬體支援的金鑰（TEE/StrongBox）。基於安全考量，已停用保險箱生物辨識存取。 | `canAuthenticate()` succeeded but no TEE/StrongBox key |
| 7 | `vault_biometric_unavailable_generic` | Vault biometric access is unavailable on this device. Enrol a fingerprint or a strong face unlock in system settings, or use your PIN or password. | 此裝置無法使用保險箱生物辨識存取。請在系統設定中註冊指紋或強式臉部解鎖，或使用 PIN 碼或密碼。 | Fallback explanation |

## Password Reminder Strings (this revision)

Added/updated in `values-zh-rTW/strings.xml`. The reminder is shown in-app when the vault is opened and no password/PIN unlock happened during the configured interval. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_password_reminder` | Remind me to enter my credentials | 定期提醒我輸入登入資訊 |  |
| 2 | `vault_password_reminder_disabled` | Off | 關閉 |  |
| 3 | `vault_password_reminder_weeks` | %d weeks | %d 週 |  |
| 4 | `vault_password_reminder_months` | %d months | %d 個月 |  |
| 5 | `vault_password_reminder_dialog_title` | Reminder interval | 提醒間隔 |  |
| 6 | `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | 在這段期間內，若您未透過輸入登入資訊開啟加密保險箱，我們會提醒您。 |  |
| 7 | `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | 我們會定期提醒您，以免您忘記登入資訊。您可以在「設定 → 加密保險箱 → 定期提醒我輸入登入資訊」中關閉此功能。 |  |
| 8 | `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | 若您選擇使用生物辨識登入，請記得您仍需要知道登入資訊。 |  |
| 9 | `vault_password_saved_title` | Have you saved your credentials? | 您已儲存登入資訊了嗎？ |  |
| 10 | `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | 若忘記或遺失登入資訊，您將永久失去加密保險箱的存取權。請在繼續前確認已將其儲存在某處，建議使用密碼管理器。 |  |
| 11 | `vault_password_saved_confirm` | Yes, I saved it | 是，我已儲存 |  |
| 12 | `vault_password_saved_later` | I will save it | 我會儲存 |  |
| 13 | `vault_password_reminder_due_title` | Do you still remember your vault credentials? | 您還記得保險箱登入資訊嗎？ |  |
| 14 | `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | 在這段期間內，您未透過輸入登入資訊開啟加密保險箱。登入資訊是復原保險箱的唯一途徑。 |  |
| 15 | `vault_password_reminder_verify_title` | Confirm your credentials | 確認您的登入資訊 |  |
| 16 | `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | 這不是保險箱解鎖。我們只是想確認您仍然知道您的登入資訊。 |  |
| 17 | `vault_password_reminder_verified` | Credentials confirmed | 登入資訊已確認 |  |
| 18 | `vault_password_reminder_not_now` | Not now | 稍後再說 |  |
| 19 | `vault_password_reminder_forgot_title` | Do not remember your credentials? | 不記得您的登入資訊？ |  |
| 20 | `vault_password_reminder_forgot_steps` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — this does not move the vault.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. You can archive the current vault and create a new one, copy the encrypted data for another device, or delete the vault folder at %1$s with a file manager (cannot be undone). | 1. 使用生物辨識解鎖。\n2. 複製加密資料。\n3. 設定 → 封存加密保險箱，然後建立新的保險箱。\n\n若生物辨識也無法使用：可封存、複製，或用檔案管理器刪除 %1$s 的資料夾。 |  |
| 21 | `vault_password_reminder_verify_action` | Verify my credentials | 驗證我的登入資訊 |  |
| 22 | `vault_password_reminder_forgot_action` | I don't remember | 我不記得了 |  |
| 23 | `vault_password_reminder_open_settings` | Open settings | 開啟設定 |  |
| 24 | `empty_encrypted_vault` | Delete encrypted vault | 刪除加密保險箱 | Renamed label |

## Vault Archive & Forgot-Password Strings (this revision)

Added/updated in `values-zh-rTW/strings.xml`. Archive moves the old vault; export copies it; deletion is left to the file manager (ADR 0007). English source: `values/strings.xml`.

| # | Key (`name`) | English | Traditional Chinese (Taiwan) |
|--:|---|---|---|
| 1 | `archive_vault` | Archive encrypted vault | 封存加密保險箱 |
| 2 | `archive_vault_summary` | Moves the old vault to the archive and creates a new one | 將舊保險箱移至封存區並建立新保險箱 |
| 3 | `archive_vault_confirm` | The current vault will be moved to the archive and a new vault will be created in the default location. Nothing is deleted. To use the vault on another device, use Export encrypted vault — it copies the files and the current vault stays where it is. | 目前保險箱將移至封存區，並在預設位置建立新保險箱。不會刪除任何內容。若要在其他裝置使用，請使用「匯出加密保險箱」；該操作會複製檔案，原保險箱仍保留。 |
| 4 | `archive_vault_success` | Vault archived. Location: %1$s | 保險箱已封存。位置：%1$s |
| 5 | `archive_vault_failed` | Could not archive the vault. Nothing was changed. | 無法封存保險箱，未變更任何內容。 |
| 6 | `select_archived_vault` | Select from archived vaults | 從封存的保險箱中選擇 |
| 7 | `archived_vault_indexed` | %1$d. archived vault | 第 %1$d 個封存的保險箱 |
| 8 | `archived_vault_unknown_date` | Encrypted vault with unknown date | 日期未知的加密保險箱 |
| 9 | `archived_vault_invalid` | Invalid archive entry | 無效的封存項目 |
| 10 | `archived_vault_invalid_message` | Vault header not found at %1$s. You can delete this folder with a file manager. | 在 %1$s 找不到保險箱標頭。您可以用檔案管理器刪除此資料夾。 |
| 11 | `copy_path` | Copy path | 複製路徑 |
| 12 | `faq_forgot_password_title` | I forgot my encrypted vault password, what can I do? | 我忘記加密保險箱的密碼了，該怎麼辦？ |
| 13 | `faq_forgot_password_text` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — copying is not moving; the original stays in place.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. To create a new vault in the same location as the inaccessible vault, you can reset, export, or archive your current vault from Settings. You can also check the disk location of the folder containing your encrypted vault in Settings to delete or move your vault from there. Deletion cannot be undone. | 1. 使用生物辨識解鎖。\n2. 複製（匯出）加密資料 — 複製不是移動，原始檔案仍會保留在原地。\n3. 設定 → 封存加密保險箱，然後建立新的保險箱。\n\n若生物辨識也無法解鎖，則無法存取保險箱。若要在無法存取的現有加密保險箱相同位置建立新保險箱，您可以在設定中重設、匯出或封存目前的保險箱。您也可以在設定中查看包含加密保險箱的資料夾於磁碟上的位置，並從該處刪除或移動保險箱。刪除作業無法復原。 |
| 14 | `vault_password_reminder_forgot_steps` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — this does not move the vault.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. You can archive the current vault and create a new one, copy the encrypted data for another device, or delete the vault folder at %1$s with a file manager (cannot be undone). | 1. 使用生物辨識解鎖。\n2. 複製加密資料。\n3. 設定 → 封存加密保險箱，然後建立新的保險箱。\n\n若生物辨識也無法使用：可封存、複製，或用檔案管理器刪除 %1$s 的資料夾。 |

## Unarchive Strings (this revision)

Added to `values-zh-rTW/strings.xml`. Unarchive moves the vault back to its recorded original location; no swap, no password.

| # | Key | English | Traditional Chinese |
|--:|---|---|---|
| 1 | `unarchive_vault` | Unarchive vault | 從封存區還原 |
| 2 | `unarchive_vault_summary` | Moves the vault back to its location before archiving | 將保險箱移回封存前的位置 |
| 3 | `unarchive_vault_confirm` | The vault will be moved back to its original location. No password is required. Continue? | 保險箱將移回原位置，不需要密碼。是否繼續？ |
| 4 | `unarchive_vault_success` | The vault was moved back to its original location. | 保險箱已移回原位置。 |
| 5 | `unarchive_vault_blocked` | Another vault is located where this vault used to be. Archive that vault first, then unarchive this one. | 此保險箱的原位置有另一個保險箱。請先封存那個保險箱，再還原此保險箱。 |
| 6 | `unarchive_vault_merge` | Combine data into one vault | 將資料合併到單一保險箱 |
| 7 | `unarchive_vault_merge_steps` | Unlock the archived vault with its password, export the files in decrypted form, then import them into the other vault. The existing conflict-handling modes apply. | 用密碼解鎖封存的保險箱，匯出解密後的檔案，再匯入另一個保險箱。 |
| 8 | `archived_vault_activated` | The vault is open from the archive. Use Settings → Unarchive vault to move it back to its original location. | 保險箱已從封存區開啟。請使用 設定 → 從封存區還原 移回原位置。 |

## Export Target Conflict Strings (this revision)

Added to `values-zh-rTW/strings.xml`. Export now targets `<picked>/Calypso Gallery/Secrets` and is blocked when the target holds a different vault.

| # | Key | English | Traditional Chinese |
|--:|---|---|---|
| 1 | `export_vault_different_vault` | The destination already contains a different encrypted vault. Export was cancelled to protect it. Choose an empty folder. | 目的資料夾已有另一個加密保險箱。為保護它，匯出已取消。請選擇空資料夾。 |
| 2 | `export_vault_unknown_content` | The destination contains encrypted files but no vault header. Export was cancelled to avoid mixing vaults. | 目的資料夾有加密檔案但沒有保險箱標頭，已取消匯出。 |

## Existing Vault Time Recalculation (this revision)





Added `brute_force_time_value_device` and `brute_force_time_out_of_range` to `values-zh-rTW/strings.xml`. The Settings/vault-setup summary now shows the existing vault's real unlock time on the current device (measured on unlock, otherwise estimated from the portable `.vault` KDF cost), with a note when it exceeds the 10 s maximum, showing only the stored parameters when this device has no measurement yet.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_time_value_device` | %1$.1f s (on this device) | %1$.1f 秒（此裝置） | Value shown for an existing vault |
| 2 | `brute_force_time_out_of_range` | This time is above the selectable maximum (10 s). Tap to change it. | 此時間超過可選上限（10 秒）。點按即可變更。 | Shown when the real time exceeds 10 s |

## Silent identical-skip toast & Automatic mode date tie-break (this revision)

Added the `identical_files_skipped` plural and revised `date_tie_break_ask_info_message` in `values-zh-rTW/strings.xml`. Smart dialog and Automatic mode now report silently skipped, byte-identical files at the end of an operation with a short toast; identical files with different dates that were reviewed in the thumbnail conflict dialog are excluded. "Always ask" can no longer be selected in Automatic (Experimental) mode and falls back to keeping the existing file's date. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `identical_files_skipped` | one: "%d identical file skipped" / other: "%d identical files skipped" | other: "已略過 %d 個相同的檔案" | Short end-of-operation toast in Smart/Automatic mode |
| 2 | `date_tie_break_ask_info_message` | Smart dialog and Automatic mode exist for one reason: to skip files whose content is already present, so you only see the files that really need your attention — same name, different content. That is exactly the case where comparing thumbnails can reveal bit-rot.\n\nIf you choose "Always ask" here, every identical file with a different date comes back to you as a conflict. In Smart dialog you will see two thumbnails of the very same picture, with nothing to verify, and you can decide there. Automatic (Experimental) mode never shows a dialog, so "Always ask" is not available there — selecting Automatic falls back to "Keep the existing file's date".\n\nUse this option only if you deliberately want to review every date difference, for example to fix a wrong date by hand.\n\nNote: when content is bit-identical, the EXIF capture date is identical too. A date difference means one side lost its EXIF data and fell back to the file modification date (the copy date). | 智慧對話方塊與全自動模式存在的目的只有一個：略過內容已存在的檔案，讓您只看到真正需要留意的檔案 — 名稱相同、內容不同。而這正是比較縮圖能發現位元腐壞的情況。\n\n若您在這裡選擇「一律詢問」，每個日期不同但內容相同的檔案都會再次以衝突的形式呈現。在智慧對話方塊中，您會看到同一張圖片的兩個縮圖，卻沒有任何可驗證的差異，您可以在那裡自行決定。全自動（實驗性）模式一律不顯示對話方塊，因此「一律詢問」在此模式中無法使用；選擇全自動模式時會回退到「保留現有檔案的日期（預設）」。\n\n請僅在您刻意想逐一檢視每個日期差異時才使用此選項，例如手動修正錯誤的日期。\n\n注意：當內容逐位元完全相同時，EXIF 拍攝日期也會相同。日期不同代表其中一側遺失了 EXIF 資料，轉而使用檔案修改日期（複製日期）。 | Revised: "Always ask" unavailable in Automatic; falls back to keep-target date |

## New strings (biometric setup, device-owner check, archive size)

| Key | Translation |
|---|---|
| `vault_biometric_setup_continue` | 繼續 |
| `device_owner_verify_title` | 驗證裝置所有人 |
| `device_owner_verify_subtitle` | 請用生物辨識或裝置螢幕鎖定確認以繼續。不需要輸入保險箱密碼。 |
| `archive_total_size_title` | 封存區儲存空間 |
| `archive_total_size` | 已封存保險箱的總大小：%1$s |

## Weak password confirmation

| Key | Translation |
|---|---|
| `weak_password_warning_title` | 弱式密碼 |
| `weak_password_warning_message` | 這組密碼被判定為弱式。為了保險箱安全，建議使用更長且更複雜的密碼。仍要繼續嗎？ |
| `weak_password_warning_continue` | 仍要繼續 |

## Minimalist Settings, Appearance Redesign & Recent Fork Strings (this revision)

| Key | English | Traditional Chinese (Taiwan) |
|---|---|---|
| `appearance_title` | Appearance | 外觀 |
| `search_settings` | Search settings | 搜尋設定 |
| `license_tink_title` | Google Tink (streaming AEAD and HKDF cryptography) | Google Tink（串流 AEAD 與 HKDF 加密技術） |
| `license_rustcrypto_argon2_title` | RustCrypto Argon2 (native Argon2id key derivation) | RustCrypto Argon2（原生 Argon2id 金鑰衍生） |
| `license_material_icons_title` | Material Design Icons (UI icons) | Material Design Icons（介面圖示） |
| `checking_password` | Checking password… | 正在檢查密碼… |
| `vault_same_password_title` | Same password | 密碼相同 |
| `vault_same_password_message` | The new password is identical to the current vault password. Please choose a different one. | 新密碼與目前的保險箱密碼相同。請選擇其他密碼。 |
| `brute_force_time_with_params` | %1$.1f s (%2$d MiB / %3$d rounds) | %1$.1f 秒（%2$d MiB / %3$d 回合） |
| `brute_force_high_memory_warning` | Higher values use more memory. You may have trouble opening your vault on devices with 2 GB of RAM or less. If that happens, lower the unlock time in app settings and export the vault again. | 較高的數值會使用更多記憶體。在 2 GB 以下 RAM 的裝置上，開啟保險庫時可能會遇到問題。若發生這種情況，請在應用程式設定中降低解鎖時間，然後重新匯出保險庫。 |
| `measuring_device_kdf_speed` | Measuring standard KDF speed on this device… | 正在測量此裝置的標準 KDF 速度… |
| `kdf_settings_updated_successfully` | Brute-Force resistance updated for encrypted vault | 已為加密保險箱更新暴力破解防護強度 |
| `appearance_automatic` | Automatic | 自動 |
| `follow_system_theme` | Follow system theme | 跟隨系統主題 |
| `follow_system_theme_summary` | Automatically switches between light and dark | 在淺色與深色主題之間自動切換 |
| `theme_midnight_blue` | Midnight Blue | 午夜藍 |
| `theme_warm_paper` | Warm Paper | 暖色紙張 |
| `theme_deep_forest` | Deep Forest | 深邃森林 |
| `appearance_contrast_ok` | Good contrast · Text %1$.1f:1 · Button %2$.1f:1 | 對比度良好 · 文字 %1$.1f:1 · 按鈕 %2$.1f:1 |
| `appearance_backup_section` | Backup | 備份 |
| `backup_saved_themes_to_storage` | Back up saved themes to device storage | 將已儲存的主題備份至裝置儲存空間 |
| `settings_group_general` | General | 一般 |
| `settings_group_folders_and_loading` | Folders and loading | 資料夾與載入 |
| `settings_group_security` | Security | 安全性 |
| `settings_group_vault_management` | Vault management | 保險箱管理 |
| `settings_group_playback` | Playback | 播放 |
| `settings_group_gestures_and_tap` | Gestures and tap | 手勢與點按 |
| `settings_group_display_and_motion` | Display and motion | 顯示與動態 |
| `settings_group_thumbnail_styles` | Thumbnail styles | 縮圖樣式 |
| `settings_group_general_behavior` | General behavior | 一般行為 |
| `settings_group_conflicts_and_crypto` | Conflicts and encryption rules | 衝突與加密規則 |
| `settings_group_cleanup` | Cleanup | 清理 |
| `settings_group_storage` | Storage | 儲存空間 |
| `settings_group_settings_and_favorites` | Settings and favorites | 設定與最愛 |
| `settings_group_vault_transfer` | Encrypted vault transfer | 加密保險箱傳輸 |
| `settings_search_results` | Search results | 搜尋結果 |
| `settings_no_search_results` | No matching settings found. | 找不到符合的設定。 |

## Active keys added since 2688360 (7 November) - added in this revision

The following strings were added after the base commit `2688360` (7 November) and are now documented here. English source: `values/strings.xml` (or the corresponding license/defaults resource). Target source: `values-zh-rTW/strings.xml`.

| # | Key (`name`) | English | zh-rTW (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `about_copyright_notice` | Copyright © Fossify Gallery contributors\nCopyright © 2026 Calypso Gallery contributors | *(translatable="false"; not localized)* | |
| 2 | `app_name` | Calypso Gallery | *(translatable="false"; not localized)* | |
| 3 | `auto_biometric_prompt_on_vault_return` | Automatically show biometric prompt when returning to app | 返回應用程式時自動顯示生物辨識提示 | |
| 4 | `biometric_access_to_encrypted_vault` | Biometric access to encrypted vault | 透過生物辨識存取加密保險箱 | |
| 5 | `change_encrypted_vault_password` | Change encrypted vault password | 變更加密保險箱密碼 | |
| 6 | `create_encrypted_vault` | Create or choose encrypted vault | 建立或選擇加密保險箱 | |
| 7 | `delete_auto_backup_confirm` | Delete device storage backups for the %1$s created while this setting was enabled? | 是否要刪除此設定啟用期間所建立、用於「%1$s」的裝置儲存空間備份？ | |
| 8 | `delete_auto_backup_target_both` | favorites and virtual albums | 我的最愛和虛擬相簿 | |
| 9 | `delete_auto_backup_target_favorites` | favorites | 我的最愛 | |
| 10 | `delete_auto_backup_target_virtual_albums` | virtual albums | 虛擬相簿 | |
| 11 | `empty_encrypted_vault_warning` | The encrypted vault (Secrets) and all its files will be permanently deleted. Are you sure? | 加密保險箱（Secrets）及其所有檔案將會被永久刪除。確定要繼續嗎？ | |
| 12 | `encrypted_vault` | Encrypted vault | 加密保險箱 | |
| 13 | `encrypted_vault_emptied` | Encrypted vault emptied | 加密保險箱已清空 | |
| 14 | `enter_new_password` | Enter new password | 輸入新密碼 | |
| 15 | `enter_new_pin` | Enter new PIN | 輸入新 PIN | |
| 16 | `fast_large_duplicate_check_info_message` | Why this matters for large copy/move transfers:\n\nWhen copying or moving large files, such as gigabytes of videos, exact bit-by-bit checking must read both the source and destination files from start to finish whenever filenames and sizes match—taking minutes on fast storage or much longer on SD cards.\n\nHow Fast Check works:\n• Files under 8 MB are ALWAYS checked 100% bit-by-bit.\n• For files over 8 MB, the app compares file size plus five 256 KB blocks distributed across the start, 25%, 50%, 75%, and end of the file (1.25 MB total per side).\n• For a 50 GB archive of 50 MB–1 GB videos, this cuts disk reads by ~40× to ~800×.\n\nWhen to enable or disable:\n• Recommended ON: If most of your gallery consists of large files (&gt;8 MB), two intact, distinct files sharing the same name, exact byte size, and all 5 sampled regions is virtually impossible in practice.\n• Recommended OFF (no speedup): If your gallery consists mostly of photos or files under 8 MB, this setting provides no significant speed gain since files under 8 MB are always checked 100% bit-by-bit.\n• Encrypt, decrypt, and external USB vault sync operations always perform full bit-by-bit verification. | 為何這對大型複製/移動傳輸很重要：\n\n複製或移動大型檔案（例如數 GB 的影片）時，只要檔名與大小相符，精確逐位元檢查就必須從頭到尾讀取來源與目的地檔案——在高速儲存裝置上需數分鐘，在 SD 卡上則需更久。\n\n快速檢查的運作方式：\n• 小於 8 MB 的檔案一律進行 100% 逐位元檢查。\n• 對於超過 8 MB 的檔案，應用程式會比對檔案大小以及分佈於檔案開頭、25%、50%、75% 與結尾的五個 256 KB 區塊（單側共 1.25 MB）。\n• 對於包含 50 MB–1 GB 影片的 50 GB 封存檔，這可將磁碟讀取減少約 ~40× 至 ~800×。\n\n何時啟用或停用：\n• 建議開啟：若您的圖庫大多為大型檔案 (&gt;8 MB)，兩個未損壞且不同的檔案在實務上幾乎不可能同時擁有相同檔名、精確位元組大小與全部 5 個取樣區段。\n• 建議關閉（無加速效果）：若您的圖庫主要是相片或小於 8 MB 的檔案，由於小於 8 MB 的檔案一律進行 100% 逐位元檢查，此設定不會帶來明顯的速度提升。\n• 外部 USB 保險箱同步一律維持完整的 Tink AEAD 驗證。 | |
| 21 | `license_fossify_commons_text` | GNU General Public License v3.0 — Copyright © Fossify Commons contributors. | *(translatable="false"; not localized)* | |
| 22 | `license_fossify_commons_title` | Fossify Commons | *(translatable="false"; not localized)* | |
| 23 | `license_fossify_commons_url` | https://github.com/FossifyOrg/Commons | *(translatable="false"; not localized)* | |
| 26 | `license_material_icons_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* | |
| 27 | `license_material_icons_url` | https://github.com/google/material-design-icons | *(translatable="false"; not localized)* | |
| 28 | `license_rustcrypto_argon2_text` | Bundles Rust crates argon2 (0.6.0), zeroize (1.9.2), jni-sys (0.4.1), aes-gcm (0.11.1), aes (0.9.4), aead (0.6.1), ctr (0.10.1), ghash (0.6.0), polyval (0.7.3), hkdf (0.13.0), hmac (0.13.0), sha2 (0.11.3), blake2 (0.11.0), password-hash (0.6.1), phc (0.6.1), getrandom (0.4.3), cfg-if (1.0.5), and their crypto support crates (cipher, crypto-common, digest, block-buffer, cpufeatures, cmov, ctutils, hybrid-array, inout, typenum).\n\nCopyright (c) 2020-2024 RustCrypto Developers (argon2, zeroize)\nCopyright (c) jni-rs contributors (jni-sys: https://github.com/jni-rs/jni-sys)\n\nLicensed under either of Apache License, Version 2.0 (https://www.apache.org/licenses/LICENSE-2.0) or MIT license (https://opensource.org/licenses/MIT), at your option.\n\nPermission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the \"Software\"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:\n\nThe above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE. | *(translatable="false"; not localized)* |  |
| 29 | `license_rustcrypto_argon2_url` | https://github.com/RustCrypto/password-hashes | *(translatable="false"; not localized)* | |
| 30 | `license_tink_text` | Copyright Google LLC\n\nLicensed under the Apache License, Version 2.0 (the \"License\"); you may not use this file except in compliance with the License. You may obtain a copy of the License at\n\nhttps://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software distributed under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. | *(translatable="false"; not localized)* |  |
| 31 | `license_tink_url` | https://github.com/tink-crypto/tink-java | *(translatable="false"; not localized)* | |
| 34 | `no_virtual_albums_yet` | No virtual albums yet. Tap \"New album\" to create one. | 尚未建立任何虛擬相簿。點選「新增相簿」即可建立。 | |
| 35 | `password_changed_successfully` | Password changed successfully | 密碼變更成功 | |
| 36 | `refresh` | Refresh | 重新整理 | |
| 37 | `repeat_new_password` | Repeat new password | 再次輸入新密碼 | |
| 38 | `repeat_new_pin` | Repeat new PIN | 再次輸入新 PIN | |
| 39 | `resume_op_copy` | Copy | 複製 | |
| 40 | `resume_op_decrypt` | Decryption | 解密 | |
| 41 | `resume_op_encrypt` | Encryption | 加密 | |
| 42 | `resume_op_move` | Move | 移動 | |
| 43 | `resume_operation_aborted_message` | %1$s operation was aborted. Already completed files were kept. | %1$s操作已中止。已完成的檔案仍會保留。 | |
| 44 | `resume_operation_interrupted_message` | %1$s operation was interrupted (%2$d remaining item(s)). No data was lost — do you want to continue? | %1$s操作已中斷（尚餘 %2$d 個項目）。資料未遺失，是否要繼續？ | |
| 45 | `search_virtual_albums` | Search virtual albums | 搜尋虛擬相簿 | |
| 46 | `skip_delete_confirmation` | Always skip delete confirmation dialog | 一律略過刪除確認對話框 | |
| 47 | `vault_no_recovery_warning` | Offline encryption is used. If you forget your password or PIN, there is no way to recover your vault. | 本系統採用離線加密。如果您忘記密碼或 PIN 碼，將無法復原您的保險箱。 | |
| 48 | `vault_not_created_prompt` | You haven\'t created a vault yet. Do you want to create a vault? | 您尚未建立保險箱。是否要建立保險箱？ | |
| 49 | `waiting_for_free_space_or_storage` | Waiting for free space or destination storage… | 正在等待可用空間或目標儲存裝置… | |

## Vault setup tutorial & PIN-dot preview notice (this revision)

Added the six strings introduced by the vault setup-tutorial and PIN-dot live-preview design updates (`dba5068f0`, `4ea5b1f8f`) to `values-zh-rTW/strings.xml`. English source: `values/strings.xml`. The `&lt;b&gt;…&lt;/b&gt;` emphasis in `vault_pull_tutorial_message` and the literal `10%` in `pin_dots_notice_note` are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `vault_pull_tutorial_title` | Your encrypted vault is ready | 您的加密保險箱已準備就緒 | One-time tutorial shown after vault creation |
| 2 | `vault_pull_tutorial_message` | While at the top of the list on the main screen, &lt;b&gt;pull down from the top&lt;/b&gt; and hold until the lock icon settles, then release. | 在主畫面清單頂端時，&lt;b&gt;從上方往下滑動&lt;/b&gt;並按住，直到鎖頭圖示穩定後再放開。 | `&lt;b&gt;` emphasis preserved |
| 3 | `vault_pull_tutorial_note` | For your privacy, the vault never appears as a separate folder or icon on the home screen; it only opens with this gesture. | 為了您的隱私，保險箱不會以獨立資料夾或圖示的形式出現在主畫面上；只能透過此手勢開啟。 | Privacy note |
| 4 | `vault_pull_tutorial_confirm` | Got it | 知道了 | Positive button |
| 5 | `pin_dots_notice_title` | Alternative PIN appearance | 替代 PIN 外觀 | One-time preview dialog before enabling PIN dots |
| 6 | `pin_dots_notice_note` | Anyone seeing your screen can count the empty rings to tell your PIN length. This reduces the number of passwords to try by about 10%. If you find having your PIN length known acceptable from a security standpoint, you can use this view. | 任何看到您螢幕的人都能藉由計算空心圓圈的數量得知您的 PIN 長度。這會讓需要嘗試的密碼數量減少約 10%。如果您認為從安全角度來看，讓他人知道 PIN 長度是可以接受的，便可以使用此檢視模式。 | `10%` kept literal |

## Filename toggle, album search hint & extra viewer actions (this revision)

Added the five strings introduced by the dynamic filename toggle, album search hint, and extra fullscreen viewer actions updates (`e79197d7f`) to `values-zh-rTW/strings.xml`. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `show_filenames` | Show filenames | 顯示檔案名稱 | Media-view overflow toggle label when filenames are hidden |
| 2 | `hide_filenames` | Hide filenames | 隱藏檔案名稱 | Media-view overflow toggle label when filenames are visible |
| 3 | `search_in_album` | Search in album | 在相簿中搜尋 | Album-view search hint |
| 4 | `show_extra_viewer_actions` | Show extra actions on fullscreen media | 在全螢幕媒體上顯示額外動作 | Settings switch label |
| 5 | `manage_extra_viewer_actions` | Manage extra actions | 管理額外動作 | Settings row label and extra-actions dialog title |

## Secure sharing — metadata sanitization (this revision)

Added the six strings for the new **Settings → Security → Secure sharing** three-mode setting. A sanitized temporary copy is shared; the original media file is never modified. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `settings_group_secure_sharing` | Secure sharing | 安全分享 | New eyebrow in the Security category |
| 2 | `settings_share_metadata_title` | Clear metadata before sharing | 分享前清除中繼資料 | Settings row label and radio dialog title |
| 3 | `share_metadata_off` | Off | 關閉 | No sanitization |
| 4 | `share_metadata_location_only` | Location only | 僅位置資訊 | Default mode: strips GPS tags |
| 5 | `share_metadata_all` | Comprehensive metadata | 廣泛的中繼資料 | Strips Make/Model/Software/DateTime/XMP too |
| 6 | `share_metadata_failed` | Sharing cancelled: could not create a clean copy. | 已取消分享：無法建立不含中繼資料的副本。 | Shown when a clean copy cannot be made; sharing is aborted |

## File operation notifications (this revision)

Added the notification settings section (category heading, per-operation toggles, permission row and progress messages) introduced by the file-operation notification work to `values-zh-rTW/strings.xml`. Translated independently from the English source in `values/strings.xml`, matching the locale's existing terminology (`保險箱` for "Encrypted Vault"); the `…` ellipses are preserved exactly.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `notifications_settings` | Notifications | 通知 | Settings category label |
| 2 | `settings_group_operation_notifications` | File operation notifications | 檔案操作通知 | Settings subcategory eyebrow |
| 3 | `notifications_enabled` | Show operation progress | 顯示操作進度 | Settings switch label |
| 4 | `notify_copy_move` | Copy and move | 複製並移動 | Per-operation toggle label |
| 5 | `notify_crypto` | Encrypt and decrypt | 加密並解密 | Per-operation toggle label |
| 6 | `notify_delete` | Delete and recycle bin | 刪除與資源回收筒 | Per-operation toggle label |
| 7 | `notify_virtual_album` | Virtual album updates | 虛擬專輯更新 | Per-operation toggle label |
| 8 | `notifications_info` | Android requires a persistent notification while a background file operation runs. Detailed progress is only shown after you leave the app — while you are inside it, the on-screen dialog is used instead. File names, paths and vault contents are never included in notifications. | Android 在背景執行檔案操作時需要持續顯示的通知。詳細進度只有在您離開應用程式後才會顯示；當您仍在應用程式內時，會改用畫面上的對話框。檔案名稱、路徑與保險箱內容永遠不會包含在通知中。 | Explanatory text below the settings group |
| 9 | `notification_permission_label` | Notification permission | 通知權限 | Android notification permission label |
| 10 | `notification_permission_granted` | Granted | 已授予 | Permission status / positive action |
| 11 | `notification_permission_request` | Tap to allow | 輕觸以允許 | Permission request hint |
| 12 | `file_operations_notifications` | File operations | 檔案操作 | Notification channel / section title |
| 13 | `file_operation_copy_move` | Copying / moving files… | 正在複製／移動檔案… | Progress notification title; `…` preserved |
| 14 | `file_operation_crypto` | Encrypting / decrypting files… | 正在加密／解密檔案… | Progress notification title; `…` preserved |
| 15 | `file_operation_delete` | Deleting files… | 正在刪除檔案… | Progress notification title; `…` preserved |
| 16 | `file_operation_virtual_album` | Updating albums… | 正在更新專輯… | Progress notification title; `…` preserved |
| 17 | `file_operation_generic` | File operation in progress… | 檔案操作進行中… | Fallback progress notification title |
| 18 | `checking_files_before_transfer` | Checking files before transfer… | 傳輸前正在檢查檔案… | Pre-transfer verification progress |
| 19 | `checking_files_before_crypto` | Checking files before encryption… | 加密前正在檢查檔案… | Pre-encryption verification progress |
| 20 | `deleting_files_progress` | Deleting files… | 正在刪除檔案… | Deletion progress status |

## Unlock-time security levels (this revision)

Added the four fork-only `brute_force_level_*` keys used by the themed unlock-time dial in Settings and first-time vault setup. The label follows the chosen unlock time: 0–2.5 s fast, 2.5–5 s balanced, 5–7.5 s high, 7.5–10 s maximum. English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_level_fast` | Fast unlock | 快速解鎖 | 0–2.5 s |
| 2 | `brute_force_level_balanced` | Balanced security | 平衡安全性 | 2.5–5 s |
| 3 | `brute_force_level_high` | High security | 高安全性 | 5–7.5 s |
| 4 | `brute_force_level_maximum` | Maximum protection | 最大保護 | 7.5–10 s |

## Unlock-time level descriptions (this revision)

Added the four fork-only `brute_force_level_*_desc` keys shown under the themed unlock-time dial in Settings and first-time vault setup. The 0–2.5 s description is now `Hızlı kasa açılışı` / `Fast vault opening` (previously `Düşük KDF maliyeti`, which is no longer used). English source: `values/strings.xml`.

| # | Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|--:|---|---|---|---|
| 1 | `brute_force_level_fast_desc` | Fast vault opening | 快速開啟保險箱 | 0–2.5 s |
| 2 | `brute_force_level_balanced_desc` | Recommended range | 建議範圍 | 2.5–5 s |
| 3 | `brute_force_level_high_desc` | More memory usage | 更多記憶體使用量 | 5–7.5 s |
| 4 | `brute_force_level_maximum_desc` | Memory warning active | 記憶體警告已啟用 | 7.5–10 s |

## CLI bridge import strings (this revision)

The import flow now uses a per-vault bridge folder created by the app; the old "unified Secrets folder / export .vault" wording is replaced. Three keys were updated or added in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)).

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `sync_vault_from_external` | Import encrypted media from CLI | 從 CLI 匯入加密媒體 | Settings row label; kept unchanged in English |
| `sync_vault_select_source_prompt` | How Encrypted Media Import Works:\n\n1. Prepare on your phone:\nSettings → Prepare CLI bridge creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker.\n\n2. Encrypt on the computer:\nPut your photos and videos in To_Encrypt. On Windows and Linux the launcher transfers the bridge automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The CLI writes encrypted .bin files, album metadata and a pending_sync list into the bridge folder - never into your vault. Root files go to Default Secret Album; subfolders become encrypted albums.\n\n3. Merge into the active vault:\nTap this row in Settings. All pending files are imported into the vault that is currently active in the app. Identical files are skipped and same-name files with different content become name(1). The bridge is cleaned only after a completely successful import. | 加密媒體匯入的運作方式：\n\n1. 在手機上準備：\n設定 → 準備 CLI 橋接資料夾 會為目前活動的保險箱在 Calypso Gallery/CLI 下建立資料夾，內含保險箱標頭檔 (vault) 與 cli_bridge 標記。\n\n2. 在電腦上加密：\n請將照片與影片放入 To_Encrypt。在 Windows 與 Linux 上，執行 run.bat / run.sh 時啟動程式會自動傳輸橋接資料夾；在 macOS 上請使用 OpenMTP 複製。CLI 會將加密的 .bin 檔案、相簿中繼資料與 pending_sync 清單寫入橋接資料夾，絕不寫入您的保險箱。根目錄的檔案會進入 Default Secret Album；子資料夾會成為加密相簿。\n\n3. 合併至活動保險箱：\n在設定中點選此列。所有待處理檔案都會匯入應用程式目前活動的保險箱。完全相同的檔案會略過，同名但內容不同的檔案會變成 name(1)。橋接資料夾只有在完全成功的匯入後才會清理。 | Rewritten for the bridge workflow; `\n` preserved in XML |
| `vault_sync_cli_busy` | The CLI is still writing to the bridge folder. Wait for it to finish, then try again. | CLI 仍在寫入橋接資料夾。請等待完成後再試一次。 | New key; shown when the selected bridge contains the busy marker |

## CLI bridge UX strings (this revision)

New fork-only strings for the bridge preparation, mode-aware deduplication (aligned with `conflictHandlingMode`), multi-bridge selection and stale marker recovery. The date comparison setting does not decide which bridge is used, but it still applies when files are imported into the vault.

| Key | English | Localized |
|---|---|---|
| `cli_bridge_prepare_label` | Prepare CLI bridge | 準備 CLI 橋接資料夾 |
| `cli_bridge_prepare_info_title` | CLI bridge | CLI 橋接 |
| `cli_bridge_prepare_info_message` | Creates a folder under Calypso Gallery/CLI for the active vault, containing the vault header (vault) and a cli_bridge marker. On Windows and Linux the launcher transfers it automatically when you run run.bat / run.sh; on macOS copy it with OpenMTP. The bridge is a transfer area only - it never stores encrypted media permanently. The date comparison setting does not decide which bridge is used; it still applies when files are imported into the vault. | 為目前活動的保險箱在 Calypso Gallery/CLI 下建立資料夾，內含保險箱標頭檔 (vault) 與 cli_bridge 標記。在 Windows 與 Linux 上，執行 run.bat / run.sh 時啟動程式會自動傳輸；在 macOS 上請使用 OpenMTP 複製。橋接僅是傳輸區域，不會永久儲存加密媒體。日期比較設定不決定使用哪個橋接；將檔案匯入保險箱時仍會套用。 |
| `cli_bridge_prepare_success` | CLI bridge ready: %1$s | CLI 橋接已準備完成：%1$s |
| `cli_bridge_conflict_title` | CLI bridge already exists | CLI 橋接已存在 |
| `cli_bridge_conflict_message` | A CLI bridge already exists for this vault. What should happen?\n\nThe date comparison setting does not decide which bridge is used; it still applies when files are imported into the vault. | 此保險箱的 CLI 橋接已存在。要如何處理？\n\n日期比較設定不決定使用哪個橋接；將檔案匯入保險箱時仍會套用。 |
| `cli_bridge_conflict_skip` | Skip | 略過 |
| `cli_bridge_conflict_use_existing` | Use existing bridge | 使用現有橋接 |
| `cli_bridge_conflict_create_new` | Create new bridge | 建立新橋接 |
| `cli_bridge_selection_title` | Select CLI bridge | 選取 CLI 橋接 |
| `cli_bridge_selection_warning` | Select the vault that is currently active in the app; otherwise the transfer will fail. | 請選取應用程式中目前活動的保險箱，否則匯入會失敗。 |
| `vault_sync_stale_marker_title` | Unfinished write marker | 未完成的寫入標記 |
| `vault_sync_stale_marker_message` | This bridge contains a write marker from %1$s. The CLI does not appear to be running. Remove the marker and continue the transfer? | 此橋接包含 %1$s 的寫入標記。CLI 似乎未在執行。是否移除標記並繼續匯入？ |
| `vault_sync_stale_marker_remove` | Remove and continue | 移除並繼續 |
| `vault_sync_stale_marker_keep` | Keep it | 保留 |

## Appearance preset theme strings (this revision)

Added the two new built-in Appearance preset theme names next to `theme_deep_forest` in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `theme_velvet_violet` | Velvet Violet | 絲絨紫 | Dark purple preset theme (`#0E0A18` bg, `#A78BFA` primary) |
| `theme_soft_coral` | Soft Coral | 柔和珊瑚 | Light coral preset theme (`#FFF7F5` bg, `#C44047` primary) |

## Album decryption destination strings (this revision)

Added the 5 new fork-only album decryption destination keys and updated `decrypt_info_message` in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `confirm_decrypt_album` | Decrypt \"%s\"? | 確定要解密「%s」嗎？ | Confirmation dialog for decrypting a single encrypted album (`%s` = album name; Taiwanese corner brackets `「%s」`) |
| `confirm_decrypt_albums` | Decrypt %d selected albums? | 確定要解密所選的 %d 個相簿嗎？ | Confirmation dialog for decrypting multiple encrypted albums (`%d` = count) |
| `decrypt_destination_label` | Destination: | 目的地： | Short label above resolved destination path(s) |
| `decrypt_destination_to_be_selected` | Location to be selected | 待選擇位置 | Shown when no `.origin` is recorded or external storage is unmounted |
| `decrypt_to_other_location` | Other location | 其他位置 | Concise neutral button to pick a custom destination |
| `decrypt_info_message` | Folder & File Structure:\n• When an encrypted album is decrypted, its files are restored to its original location with its current album name and the emptied vault container is removed from the encrypted vault.\n• If no original location was recorded or that storage is unavailable, or if you choose another location, the destination picker opens so you can choose where to extract it.\n• Individual decrypted files are restored with their original name and format to the selected destination folder.\n\nIf an Album with the Same Name Already Exists:\n• By default, the app asks whether to create a new folder such as Album(1) or merge into the existing destination folder (configurable in Settings).\n• When merging, you can choose whether encrypted copies verified 100% bit-identical to the destination are removed from the vault or kept.\n• Different files with the same name (e.g. download.jpg) are kept as download(1).jpg or handled according to your conflict resolution setting. | 資料夾與檔案結構：\n• 將加密相簿解密時，會以目前的相簿名稱還原至其原始位置，並從加密保險箱中移除。\n• 若未記錄原始位置、該儲存空間無法使用，或您選擇其他位置，系統會開啟目的地選擇器，讓您選擇要提取至何處。\n• 單獨解密的檔案會以原始名稱與格式還原至所選的目的地資料夾。\n\n若已存在同名相簿：\n• 預設情況下，應用程式會詢問要建立如 Album(1) 的新資料夾，或合併至現有的目的地資料夾（可在設定中調整）。\n• 合併時，您可選擇要從保險箱移除已驗證與目的地 100% 位元完全相同的加密複本，或將其保留。\n• 同名但內容不同的檔案（例如 download.jpg）會保留為 download(1).jpg，或依您的衝突解決設定處理。 | Updated (`formatted="false"` in XML); reflects automatic `.origin` restore vs. destination picker fallback |

## Included folder vault & restricted path guard (this revision)

Added `cannot_include_restricted_or_vault_folder` in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `cannot_include_restricted_or_vault_folder` | Encrypted vault folders, app system directories, and restricted Android folders cannot be included. | 無法包含加密保險庫資料夾、應用程式系統目錄以及受限制的 Android 資料夾。 | Toast shown when attempting to include a Cipher/vault system directory or restricted Android folder (`Android/data`, `Android/obb`) |

## File operation progress strings (this revision)

Added the 4 new fork-only progress dialog titles after `deleting_files_progress` in `values-zh-rTW/strings.xml` (Traditional Chinese - Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `moving_to_recycle_bin_progress` | Moving to recycle bin… | 正在移至回收桶… | Progress dialog title when moving media/albums to the recycle bin |
| `emptying_recycle_bin_progress` | Emptying recycle bin… | 正在清空回收桶… | Progress dialog title while emptying normal or encrypted vault recycle bin |
| `restoring_files_progress` | Restoring files… | 正在還原檔案… | Progress dialog title while restoring files from normal or vault recycle bin |
| `updating_virtual_album_progress` | Updating virtual album… | 正在更新虛擬相簿… | Progress dialog title when adding to or removing items from a virtual album |

## FAQ additions & forgot-password update (this revision)

Added 6 new FAQ strings and updated `faq_forgot_password_text` in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `faq_encrypt_hide_exclude_title` | What is the difference between encrypting, hiding, and excluding? | 加密、隱藏與排除之間有什麼差別？ | FAQ title: Encrypting vs hiding vs excluding |
| `faq_encrypt_hide_exclude_text` | These three features serve very different levels of visibility and security:\n\n• Exclude: Hides a folder only inside Calypso Gallery. The files remain untouched and unencrypted on disk, so other gallery apps and file managers can still see them. You can revert this anytime in Settings → Manage Excluded Folders.\n\n• Hide (adding .nomedia): Creates an empty \".nomedia\" file in the folder (or marks individual items as hidden) so Android\'s media scanner (MediaStore) skips that folder and its subfolders. This hides it from other gallery apps as well, not just Calypso Gallery. However, files are NOT encrypted — anyone using a file manager, connecting the phone to a computer, or enabling \"Show hidden items\" can still view them. (On Android 11+, All Files access is required, and system folders like Camera, Screenshots, or Downloads may be restricted.)\n\n• Encrypt (Encrypted Vault): Encrypts both file contents and file/folder names into the vault using strong cryptography (Argon2id + AES-256-GCM / Tink streaming encryption), and optionally deletes the original unencrypted files. Without your vault password or biometrics, no other app, file manager, or computer can read the files or their names. True privacy and protection are only provided by encryption. | 這三項功能在可見度與安全性上有本質上的差異：\n\n• 排除：僅在 Calypso Gallery 內不顯示該資料夾。檔案仍未加密且原封不動地留在磁碟上，其他相簿應用程式與檔案管理器依然看得到。您可以隨時在「設定 → 管理排除的資料夾」中恢復。\n\n• 隱藏（加入 .nomedia）：在資料夾內建立空白的「.nomedia」檔案（或將單一項目設為隱藏），使 Android 媒體掃描器（MediaStore）略過該資料夾及其子資料夾，因此不只 Calypso Gallery，系統中的其他相簿應用程式也不會顯示。但檔案「不會」被加密 — 任何人透過檔案管理器、將手機連接電腦，或在應用程式內開啟「顯示隱藏項目」仍可直接讀取。（在 Android 11+ 上需要所有檔案存取權限，且相機、螢幕截圖、下載等系統資料夾可能受限。）\n\n• 加密（加密保險箱）：使用高強度密碼學（Argon2id + AES-256-GCM / Tink 串流加密）將檔案內容以及檔案／資料夾名稱全部加密寫入保險箱，並可選擇刪除未加密的原始檔案。沒有保險箱密碼或生物辨識驗證，包括 Calypso Gallery 在內的任何應用程式、檔案管理器或電腦都無法讀取檔案內容與名稱。真正的隱私與保護只能透過加密實現。 | FAQ body: Detailed comparison of Exclude, Hide (.nomedia), and Encrypt |
| `faq_conflict_modes_title` | How do Standard dialog, Smart dialog, and Automatic modes work in File conflict & duplicate resolution? | 檔案衝突與重複檢查中的標準對話方塊、智慧對話方塊與自動模式如何運作？ | FAQ title: Standard dialog, Smart dialog, and Automatic conflict modes |
| `faq_conflict_modes_text` | Under Settings → File operations → File conflict & duplicate resolution, you can choose how same-name conflicts are handled during copy, move, encrypt, decrypt, and vault import:\n\n• Standard dialog (Default): Checks only the filename without comparing file contents, and asks Skip / Overwrite / Keep both on every conflict.\n\n• Smart dialog: Compares file sizes first, then performs a bit-by-bit content comparison in RAM (encrypted files are verified in memory without writing plaintext to disk). For large files of 8 MiB or more, fast sampling is used by comparing sampled 256 KiB blocks (such as head, middle, and tail) instead of reading the entire file. Identical files are skipped automatically; if the content differs, you get a side-by-side preview dialog to decide.\n\n• Automatic (Experimental): Uses the same bit-by-bit / fast-sampling check to skip identical duplicates automatically, and renames different-content files as name(1).ext without asking.\n\n• Date differences (\"When content matches, dates differ\"): Applies only to Smart dialog and Automatic mode (Standard dialog is unaffected). When two files are bit-identical but their capture or modification timestamps differ, this setting decides whether to keep the target date, take the incoming date, keep the oldest/newest, or ask (in Automatic mode, \"Always ask\" falls back to keeping the target file\'s date since no dialogs are shown).\n\n• Independent from \"Keep old last modified value\": The \"Keep old last modified value at file operations\" setting in File operations does not affect conflict detection or date-tie-break rules. That setting only controls whether the filesystem\'s last-modified timestamp is preserved on destination files created during normal copy, move, or restore operations. | 在「設定 → 檔案操作 → 檔案衝突與重複項目處理」中，您可以選擇複製、移動、加密、解密與匯入保險箱時遇到同名檔案的處理方式：\n\n• 標準對話方塊（預設）：不比對檔案內容，僅檢查檔名，每次衝突皆詢問 略過 / 覆寫 / 兩者皆保留。\n\n• 智慧對話方塊：先比對檔案大小，大小相同時在 RAM 中進行逐位元（bit-to-bit）內容比對（加密檔案會在記憶體中驗證，不會將明文寫入磁碟）。對於 8 MiB 以上的大型檔案，為維持效能會改採快速掃描，僅讀取並比對首、中、尾等 256 KiB 取樣區塊。完全相同的檔案會自動略過；若內容不同，則顯示並排預覽對話方塊供您決定。\n\n• 自動（實驗性）：採用相同的逐位元／快速掃描邏輯自動略過完全相同的重複檔案，遇到同名但內容不同的檔案則不詢問，直接將新檔案重新命名為 檔名(1).副檔名 予以保留。\n\n• 日期差異處理（「內容相同但日期不同時」）：僅適用於智慧對話方塊與自動模式（標準對話方塊不受影響）。當兩個檔案逐位元相同但拍攝或修改時間不同時，此設定決定要保留目標日期、採用來源日期、保留較舊／較新日期或詢問（自動模式不顯示對話方塊，因此「永遠詢問」會退回保留目標檔案日期）。\n\n• 與「保留舊的最後修改時間值」無關：檔案操作中的「在檔案操作時保留舊的最後修改時間值」設定不會影響衝突偵測或日期比對規則。該設定僅用於控制一般複製、移動或還原操作所建立的目標檔案，是否要沿用來源檔案在檔案系統上的最後修改時間（last modified）。 | FAQ body: Bit-by-bit, 8 MiB fast sampling, date tie-break, and independence from keep_last_modified |
| `faq_cli_tool_title` | How does the desktop CLI tool work and why should I use it? | 桌面版 CLI 工具如何運作，為什麼應該使用它？ | FAQ title: Desktop CLI tool |
| `faq_cli_tool_text` | The desktop CLI tool (calypso-cli) lets you encrypt files already on your computer — or files you download on your computer instead of your phone — and transfer them into your phone\'s encrypted vault without ever writing unencrypted (plaintext) copies to the phone\'s storage.\n\nWhy this matters: When you encrypt an unencrypted file directly on your phone, the original plaintext copy is expected to be securely deleted from storage afterward; however, due to the hardware behavior of flash storage (wear-leveling on UFS/eMMC), complete physical erasure of previously written plaintext data cannot be guaranteed. With the CLI tool, the media enters your phone only in encrypted form.\n\nSupported platforms & workflow (Windows, Linux, and macOS):\n1. On your phone, go to Settings → Prepare CLI bridge to create a bridge folder under Calypso Gallery/CLI for the active vault.\n2. On your computer, place your photos and videos in the To_Encrypt folder (subfolders become encrypted albums). On Windows and Linux, run.bat / run.sh transfers to the bridge automatically; on macOS, copy the bridge folder with OpenMTP. The CLI writes encrypted .bin files and a pending_sync list only to the bridge folder — never directly into your vault.\n3. On your phone, tap Settings → Import encrypted media from CLI. All pending files are merged into the active vault, and the bridge is cleaned after a completely successful import. | 桌面版 CLI 工具（calypso-cli）可讓您將電腦上既有的檔案，或改由電腦下載而非手機下載的檔案，直接在電腦端完成加密後傳輸至手機的加密保險箱，全程絕不將未加密（明文）檔案寫入手機磁碟。\n\n為何重要：當您在手機上直接加密未加密檔案時，預期系統會在加密後安全刪除原本的明文複本；但由於手機快閃記憶體（UFS/eMMC 的磨損均衡 wear-leveling 等）的硬體特性，無法百分之百保證先前寫入磁碟的明文資料已從實體區塊完全抹除。透過 CLI 工具，媒體從一開始就只會以加密形式進入手機。\n\n支援平台與使用步驟（Windows、Linux 與 macOS）：\n1. 在手機上前往「設定 → 準備 CLI 橋接」，於 Calypso Gallery/CLI 下為目前啟用的保險箱建立橋接資料夾。\n2. 在電腦上將照片與影片放入 To_Encrypt 資料夾（子資料夾會成為加密相簿）。在 Windows 與 Linux 上執行 run.bat / run.sh 會自動傳輸至橋接資料夾；在 macOS 上請使用 OpenMTP 複製橋接資料夾。CLI 只會將加密的 .bin 檔案與 pending_sync 清單寫入橋接資料夾，絕不會直接寫入保險箱。\n3. 在手機上點選「設定 → 從 CLI 匯入加密媒體」。所有待處理檔案會合併至目前啟用的保險箱，並在完全匯入成功後清除橋接資料夾。 | FAQ body: calypso-cli workflow (Windows/Linux/macOS) and flash wear-leveling rationale |
| `faq_forgot_password_text` | 1. Unlock the vault with biometrics.\n2. Copy (export) your encrypted data — copying is not moving; the original stays in place.\n3. Settings → Archive encrypted vault, then create a new vault.\n\nIf biometrics cannot unlock it either, the vault is inaccessible. To create a new vault in the same location as the inaccessible vault, you can reset, export, or archive your current vault from Settings. You can also check the disk location of the folder containing your encrypted vault in Settings to delete or move your vault from there. Deletion cannot be undone. | 1. 使用生物辨識解鎖。\n2. 複製（匯出）加密資料 — 複製不是移動，原始檔案仍會保留在原地。\n3. 設定 → 封存加密保險箱，然後建立新的保險箱。\n\n若生物辨識也無法解鎖，則無法存取保險箱。若要在無法存取的現有加密保險箱相同位置建立新保險箱，您可以在設定中重設、匯出或封存目前的保險箱。您也可以在設定中查看包含加密保險箱的資料夾於磁碟上的位置，並從該處刪除或移動保險箱。刪除作業無法復原。 | Updated FAQ body: Biometrics fallback, reset/export/archive, and Settings disk location guidance (no %1$s placeholder) |

## Media security & SVG toggle strings (this revision)

Added 4 new fork-only Media security & SVG toggle strings in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `media_security` | Media security | 媒體安全性 | Eyebrow heading for the Media security card under Settings → Media viewer |
| `show_svg_files` | Show SVG files | 顯示 SVG 檔案 | Switch row label (default OFF) and confirmation dialog title |
| `show_svg_files_warning` | SVG is a document format, so it stays off by default. When enabled, SVG files are rendered statically in an isolated process with a memory-safe engine: text, scripts and external images are not loaded. Only enable this if you need to view SVG files. | SVG 是一種文件格式，因此預設為停用。啟用後，SVG 檔案會在隔離處理 程序中以記憶體安全的引擎靜態渲染：文字、指令碼和外部圖片不會被載入。只有在需要檢視 SVG 檔案時才啟用。 | Confirmation dialog body shown before enabling `show_svg_files` |
| `enable_svg_files` | Enable | 啟用 | Positive button in the confirmation dialog |


## Pure-Rust media decoder license titles (this revision)

Added 5 fork-only Third-party licenses title strings for `calypso-media` crates in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `license_rust_gif_title` | gif (GIF decoding) | gif（GIF 解碼） | Third-party license title for Rust `gif` crate |
| `license_rust_png_title` | png (PNG & APNG decoding) | png（PNG 與 APNG 解碼） | Third-party license title for Rust `png` crate |
| `license_rust_image_webp_title` | image-webp (WebP & animated WebP decoding) | image-webp（WebP 與動態 WebP 解碼） | Third-party license title for Rust `image-webp` crate |
| `license_rust_jxl_oxide_title` | jxl (JPEG XL decoding) | jxl（JPEG XL 解碼） | Third-party license title for Rust `jxl-oxide` crate |
| `license_rust_jni_sys_title` | jni-sys (Rust JNI bindings) | jni-sys（Rust JNI 繫結） | Third-party license title for Rust `jni-sys` crate |

## PIN dots max-length notice (this revision)

Added 1 new fork-only PIN dots max-length notice string in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `pin_dots_max_length_notice` | This view is only available for PINs up to 12 digits. | 此檢視模式僅適用於最多 12 位數的 PIN。 | Notice dialog body shown when a user with a >12-digit PIN tries to enable `show_pin_dots` |

## Dual-bar crypto progress cleanup labels (this revision)

Added 2 new fork-only Dual-bar crypto progress cleanup label strings in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `wiping_source_files` | Securely wiping source files… | 正在安全抹除來源檔案… | Progress label shown while securely wiping plaintext source files after encryption |
| `deleting_encrypted_source_files` | Deleting encrypted source files… | 正在刪除已加密的來源檔案… | Progress label shown while deleting encrypted source files from the vault after decryption |
## Android 11+ .nomedia restriction explanation (this revision)

Added 5 new fork-only Android 11+ .nomedia restriction explanation entries (3 `<plurals>` with CLDR `other`-only form + 2 `<string>`) in `values-zh-rTW/strings.xml` (Traditional Chinese — Taiwan). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `nomedia_blocked_title` (`other`) | Folders cannot be hidden with .nomedia | 無法使用 .nomedia 隱藏資料夾 | Dialog title when `.nomedia` creation is blocked on Android 11+ (CLDR `other` only) |
| `nomedia_blocked_description` (`other`) | Android 11+ system restrictions prevent creating .nomedia files in the storage root or top-level system folders. If you prefer, you can exclude the selected folders so they are hidden inside Calypso Gallery, or move their media into the Encrypted Vault to hide them from other apps as well. | Android 11+ 系統限制無法在儲存空間根目錄或頂層系統資料夾中建立 .nomedia 檔案。如有需要，您可以排除所選資料夾，使其僅在 Calypso Gallery 內隱藏，或將其中的媒體移至加密保險箱，以同時對其他應用程式隱藏。 | Dialog body explaining Android 11+ `.nomedia` restriction and offering Exclude or Encrypted Vault (CLDR `other` only) |
| `exclude_instead` | Exclude | 排除 | Positive/alternative action button to exclude the folder(s) instead |
| `nomedia_create_failed` | Could not hide the folder with .nomedia. | 無法使用 .nomedia 隱藏該資料夾。 | Error toast/message when creating `.nomedia` fails |
| `folder_excluded` (`other`) | Folders excluded | 已排除資料夾 | Confirmation message when folder(s) are excluded (CLDR `other` only) |

## Properties metadata removal (this revision)

Added 13 new fork-only Properties metadata removal strings (ADR 0013 Phase 1) in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `remove_metadata` | Remove metadata | 移除中繼資料 | Properties dialog neutral action button and choice dialog title |
| `remove_gps_metadata` | Remove GPS metadata | 移除 GPS 中繼資料 | Scope option to remove GPS location metadata only |
| `remove_all_metadata` | Comprehensive metadata removal | 廣泛移除中繼資料 | Scope option to remove standard non-dimension and supported container metadata |
| `remove_gps_metadata_desc` | Removes location coordinates (EXIF & XMP GPS) while keeping camera details and capture date. | 移除位置座標（EXIF 與 XMP GPS），同時保留相機資訊與拍攝日期。 | Subtitle explaining GPS-only metadata removal for images |
| `remove_all_metadata_desc` | Removes EXIF, IPTC, XMP, comments, and video container metadata while keeping image quality and orientation. | 移除 EXIF、IPTC、XMP、註解與影片容器中繼資料，同時保留畫質與方向。 | Subtitle explaining all-metadata removal for images and videos |
| `remove_metadata_video_all_note` | Video files are losslessly remuxed, which removes standard container metadata (location, device, and creation tags). | 影片檔案會進行無損重新封裝，這會移除標準容器中繼資料（位置、裝置與建立標籤）。 | Explanation shown for video-only selections (lossless remux strips standard container metadata) |
| `remove_metadata_mixed_gps_note` | Applies to supported images only; videos and unsupported files will be skipped. | 僅套用於支援的圖片；影片與不支援的檔案將略過。 | Subtitle shown on GPS-only option when mixed media is selected |
| `remove_metadata_confirm_title` | Remove metadata permanently? | 要永久移除中繼資料嗎？ | Confirmation dialog title before in-place metadata removal |
| `remove_metadata_confirm_message` | This modifies the original file in place and cannot be undone. | 這會直接修改原始檔案，且無法復原。 | Confirmation dialog body warning that in-place removal cannot be undone |
| `remove_metadata_progress` | Removing metadata (%1$d/%2$d)… | 正在移除中繼資料 (%1$d/%2$d)… | Progress dialog message during video or batch metadata removal |
| `remove_metadata_success` | Metadata removed | 已移除中繼資料 | Toast shown when metadata removal succeeds for all selected files |
| `remove_metadata_partial` | Updated: %1$d, skipped: %2$d, failed: %3$d | 已更新：%1$d，已略過：%2$d，失敗：%3$d | Toast shown when batch metadata removal has skipped or failed items |
| `remove_metadata_failed` | Could not remove metadata. | 無法移除中繼資料。 | Toast shown when metadata removal fails |

## Sorting option string (this revision)

Documented 1 `fossify-commons` inherited UI string (`sort_numeric_parts`), which is already localized in `org.fossify:commons:7.1.3` (`res/values-zh-rTW/values-zh-rTW.xml`); no local override in `values-zh-rTW/strings.xml` was required.

| Key (`name`) | English (`fossify-commons`) | Traditional Chinese (Taiwan) (`fossify-commons`) | Notes |
|---|---|---|---|
| `sort_numeric_parts` | Sort numeric parts by actual value | 以實際值來排序數字部分 | Inherited from `fossify-commons` (Sort dialog checkbox shown when sorting by Name or Path) |

## File conflict resolution option string (this revision)

Documented 1 `fossify-commons` inherited UI string (`keep_both`), which is already localized in `org.fossify:commons:7.1.3` (`res/values-zh-rTW/values-zh-rTW.xml`); no local override in `values-zh-rTW/strings.xml` was required.

| Key (`name`) | English (`fossify-commons`) | Traditional Chinese (Taiwan) (`fossify-commons`) | Notes |
|---|---|---|---|
| `keep_both` | Keep both | 雙方皆保留 | Inherited from `fossify-commons` (Smart and standard file conflict dialogs "Keep both" radio option) |

## Encryption album picker thumbnails toggle (this revision)

Added 3 new fork-only Encryption album picker thumbnails toggle and notice strings in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `show_vault_album_thumbnails_when_encrypting` | Show album thumbnails when encrypting | 加密時顯示相簿縮圖 | Encrypted vault settings switch (default OFF) controlling whether the album picker shown during file encryption displays album cover thumbnails |
| `encrypt_thumbnails_notice_title` | Album thumbnails view | 相簿縮圖檢視 | `VaultNoticeDialog` title shown before enabling `show_vault_album_thumbnails_when_encrypting` |
| `encrypt_thumbnails_notice_note` | When encrypting files from the normal gallery, cover thumbnails of your encrypted albums will appear on screen. Anyone seeing your screen can see previews of your private albums. | 從一般相簿加密檔案時，加密相簿的封面縮圖會顯示在畫面上。任何看到您螢幕的人都可能看到私人相簿的預覽畫面。 | Shield-highlighted shoulder-surfing note in `VaultNoticeDialog` |

## Vault keyfile & post-reboot biometric policy (this revision)

Added 47 new fork-only ADR 0012 Phase 2+3 keys (1 post-reboot biometric policy key and 46 vault keyfile protection keys) in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `require_password_after_reboot` | Require credentials after device reboot | 裝置重新啟動後需要登入資訊 | Encrypted vault Settings switch requiring password (and keyfile if configured) on the first unlock after device reboot |
| `vault_keyfile_title` | Keyfile | 金鑰檔案 | Section/row title for keyfile protection |
| `vault_keyfile_setup_title` | Keyfile protection | 金鑰檔案保護 | Header title for keyfile protection step/card |
| `vault_keyfile_loss_warning_title` | Permanent Data Loss Warning | 永久資料遺失警告 | Warning dialog/banner title about losing the keyfile |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | 如果金鑰檔案被刪除、遺失或修改，您可能將永久無法存取您的檔案。請務必備份該檔案。 | Warning explanation emphasizing permanent lockout if the keyfile is lost or modified |
| `vault_keyfile_create_title` | Create a new .keyx keyfile (Recommended) | 建立新的 .keyx 金鑰檔案（建議） | Option to generate a new KeePass-compatible .keyx keyfile |
| `vault_keyfile_create_sub` | 256-bit random key. You choose where to save it. | 256 位元隨機金鑰，由您選擇儲存位置。 | Subtitle explaining the generated .keyx format and Save As picker |
| `vault_keyfile_pick_title` | Choose an existing keyfile | 選擇現有的金鑰檔案 | Option to select an existing file as keyfile |
| `vault_keyfile_pick_sub` | Pick from internal storage, microSD, USB OTG, or an external drive | 從內部儲存空間、microSD、USB OTG 或外接硬碟選取 | Subtitle explaining supported storage locations and 0-byte rejection |
| `vault_keyfile_remember_all` | Remember keyfile location | 記住金鑰檔案位置 | Full label for toggle that saves the keyfile URI |
| `vault_keyfile_remember_short` | Remember location | 記住位置 | Compact label for toggle that saves the keyfile URI |
| `vault_keyfile_remember_security_note` | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | 若儲存檔案位置，每次開啟保險箱時就不需要手動選擇金鑰檔案位置，但其他人會知道您使用了金鑰檔案。請保持關閉以將其隱藏。 | Security note explaining convenience and deniability trade-off of remembering keyfile location |
| `vault_keyfile_selected_title` | Keyfile selected | 已選取金鑰檔案 | Status title shown once a keyfile is chosen |
| `vault_keyfile_selected_note_create` | This file will be used when creating the vault. | 建立保險箱時將使用此檔案。 | Note shown during vault creation when a keyfile is selected |
| `vault_keyfile_replace_create_title` | Create a new .keyx keyfile instead | 改為建立新的 .keyx 金鑰檔案 | Action to replace selection with a newly generated .keyx keyfile |
| `vault_keyfile_replace_pick_title` | Choose an existing file instead | 改為選擇現有檔案 | Action to replace selection with an existing file |
| `vault_keyfile_replace_sub` | Replaces the current keyfile | 取代目前的金鑰檔案 | Subtitle for keyfile replacement actions |
| `vault_keyfile_remove_title` | Remove keyfile | 移除金鑰檔案 | Action to remove keyfile protection |
| `vault_keyfile_remove_sub_create` | Vault will be protected by password/PIN only | 保險箱將僅受密碼/PIN 保護 | Subtitle when removing keyfile during vault creation |
| `vault_keyfile_remove_sub_change` | Applied together with your new password. If you cancel, existing protection stays untouched | 與新密碼一併套用。若您取消，現有保護將保持不變 | Subtitle when removing keyfile during password change |
| `vault_keyfile_remove_sub_settings` | If confirmed, the vault will open with password/PIN only | 確認後，保險箱將僅使用密碼/PIN 開啟 | Subtitle when removing keyfile in vault settings |
| `vault_keyfile_unlock_hint` | If your vault is protected with a keyfile, select the file. | 若您的保險箱受金鑰檔案保護，請選取該檔案。 | Helper hint on unlock dialog when vault uses a keyfile |
| `vault_keyfile_remembered_unreachable` | Saved keyfile could not be reached | 無法存取已儲存的金鑰檔案 | Error/notice shown when remembered keyfile URI is unavailable |
| `vault_wrong_password_or_keyfile` | Wrong password or keyfile | 密碼或金鑰檔案錯誤 | Error message on unlock failure with password + keyfile |
| `vault_wrong_pin_or_keyfile` | Wrong PIN or keyfile | PIN 碼或金鑰檔案錯誤 | Error message on unlock failure with PIN + keyfile |
| `vault_keyfile_change_keep_title` | Keep current file (default) | 保留目前檔案（預設） | Default option in password-change flow to retain existing keyfile |
| `vault_keyfile_change_keep_sub` | The current keyfile will continue to be used with the new password | 目前的金鑰檔案將繼續與新密碼搭配使用 | Subtitle explaining current keyfile remains active with new password |
| `vault_keyfile_add_title` | Add keyfile | 新增金鑰檔案 | Action title when vault currently has no keyfile |
| `vault_keyfile_manage_title` | Keyfile management | 金鑰檔案管理 | Screen/dialog title for managing an existing keyfile |
| `vault_keyfile_verified_with_current` | Verified with current keyfile | 已使用目前的金鑰檔案驗證 | Status confirming current keyfile verification succeeded |
| `vault_keyfile_remove_confirm_title` | Remove keyfile? | 移除金鑰檔案？ | Confirmation dialog title before removing keyfile |
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | 保險箱現在將僅使用密碼/PIN 開啟。此變更後不再需要金鑰檔案。 金鑰檔案本身不會被刪除；此應用程式僅移除關聯。 | Confirmation dialog body before removing keyfile |
| `vault_keyfile_remove_confirm_action` | Remove | 移除 | Positive confirmation button for removing keyfile |
| `vault_keyfile_updated_success` | Vault keyfile setting updated | 已更新保險箱金鑰檔案設定 | Toast/snackbar shown after updating vault keyfile setting |
| `vault_keyfile_forget_location_done` | Saved keyfile location forgotten | 已清除儲存的金鑰檔案位置 | Confirmation message after clearing remembered keyfile URI |
| `vault_keyfile_biometric_bypass_note` | Biometric unlock does not ask for the keyfile. | 生物辨識解鎖不會要求提供金鑰檔案。 | Note explaining biometric unlock does not prompt for keyfile |
| `vault_keyfile_small_title` | Small file selected (%1$d bytes) | 已選取小型檔案（%1$d 位元組） | Warning dialog title when selected file has low entropy/size (`%1$d` = byte count) |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | 此檔案非常小（%1$d 位元組），可能未包含足夠的隨機性。可預測的金鑰檔案保護力較弱，尤其在單獨使用時，保險箱的安全性可能不足。為獲得最高安全性，建議建立新的 .keyx 檔案。 | Warning body advising a new .keyx file for low-size file (`%1$d` = byte count) |
| `vault_keyfile_small_continue` | Continue anyway | 仍要繼續 | Button to proceed with the small file |
| `vault_keyfile_read_error_title` | Could not use keyfile | 無法使用金鑰檔案 | Error dialog title when selected keyfile cannot be used |
| `vault_keyfile_empty_file_body` | File is empty (0 bytes). It cannot be used as a keyfile. | 檔案為空（0 位元組），無法作為金鑰檔案使用。 | Error body for 0-byte files |
| `vault_keyfile_parse_error_body` | Could not read file or invalid keyfile. Choose another file. | 無法讀取檔案或金鑰檔案無效。請選擇其他檔案。 | Error body when reading or parsing a keyfile fails |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | 已移除金鑰檔案。保險箱現在將僅使用密碼/PIN 開啟。 | Notice after keyfile is removed during password change |
| `vault_keyfile_done` | Done | 完成 | Completion button label in keyfile setup/management |
| `vault_keyfile_remember_note_toggle_desc` | Show or hide security note | 顯示或隱藏安全性備註 | Content description for security-note expand/collapse button |
| `vault_keyfile_change_footer_note` | Applied when new password is confirmed | 確認新密碼時套用 | Footer note in password-change keyfile panel |

## Vault keyfile hide-on-unlock toggle (this revision)

Added 3 new fork-only ADR 0012 Phase 3 keys in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was added alongside the English source in the same commits.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `vault_keyfile_hide_on_unlock` | Hide keyfile field on password entry screen | 在密碼輸入畫面隱藏金鑰檔案欄位 | Toggle label in the keyfile creation/add modal (shown only while no keyfile is present) hiding the keyfile field on the password entry screen |
| `vault_keyfile_hide_note` | Keeping this option off deters someone trying to open the encrypted vault by preventing them from telling whether a keyfile is used. If you turn this option on, the keyfile box will not appear on the password entry screen. If you accept that your not using a keyfile will be revealed, you can enable this option for a simpler appearance. | 保持此選項關閉，可讓試圖開啟加密保險庫的人無法得知是否使用了金鑰檔案，進而產生嚇阻作用。若您開啟此選項，金鑰檔案欄位將不會出現在密碼輸入畫面。若您接受此舉會揭露您未使用金鑰檔案，您即可啟用此選項以獲得更簡潔的外觀。 | Security note under the hide-keyfile toggle explaining that keeping it off deters anyone trying to open the vault from telling whether a keyfile is used |
| `vault_keyfile_apply` | Apply | 套用 | Footer Apply button label in the keyfile creation/add modal applying the deferred hide preference |

## Vault keyfile removal confirmation wording (this revision)

Updated 1 existing fork-only ADR 0012 Phase 3 key in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was updated alongside the English source in the same commit. The existing Section 2 / 47-row table row for this key carries the same updated wording.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `vault_keyfile_remove_confirm_body` | The vault will now open with password/PIN only. After this change, the keyfile is no longer required. The keyfile itself is not deleted; the app only removes the association. | 保險箱現在將僅使用密碼/PIN 開啟。此變更後不再需要金鑰檔案。 金鑰檔案本身不會被刪除；此應用程式僅移除關聯。 | Confirmation dialog body before removing keyfile; clarifies the keyfile file itself is not deleted (the app only removes the association and has read-only access to picked files) |

## Vault keyfile FAQ (this revision)

Added 2 new fork-only FAQ keys in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was added alongside the English source in the same commit. The entry sits in the FAQ list right after the encrypt/hide/exclude entry.

| Key (`name`) | English (`values/strings.xml`) | Traditional Chinese (Taiwan) (`values-zh-rTW/strings.xml`) | Notes |
|---|---|---|---|
| `faq_keyfile_security_title` | How can a keyfile make my vault more secure? | 金鑰檔案如何讓我的保險箱更安全？ | FAQ question title explaining the security benefit of a keyfile |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | 金鑰檔案是一項選擇性的額外登入資訊：可與您的密碼或 PIN 一起使用，也可單獨使用。解鎖需要該檔案；若您有設定密碼或 PIN，也需要密碼或 PIN。使用金鑰檔案時，密碼也可以為空，此時保險箱僅受金鑰檔案保護。應用程序會將您的密碼與檔案內容相結合，因此檔案錯誤或遺漏時（若有設定密碼，密碼錯誤時亦同），保險箱將保持鎖定。若要稍後移除金鑰檔案，您的密碼必須至少有 4 個字元。 檔案本身絕不會儲存在保險箱內，也不會上傳到任何地方。\n\n建立金鑰檔案：建議使用內含隨機 256 位元金鑰的產生式 .keyx 檔案。您也可以選擇現有檔案。相片和文件也可使用，但可預測的檔案保護較弱，且任何編輯都會使其失效。重新命名檔案沒有問題。更改其內容則不行。\n\n最強的設定：請將金鑰檔案存放在此裝置之外，例如外接硬碟或 USB 隨身碟，且僅在解鎖時接上。若有人取得您的手機和密碼，仍需要該檔案才能開啟保險箱。\n• 請至少保留一份備份在另一個安全的位置。若帳戶使用唯一且強固的密碼和雙重驗證，私人雲端備份也可以。\n• 絕不要編輯或重新儲存金鑰檔案。改變一個位元組就會使其無法使用。若金鑰檔案遺失或變更，即使知道密碼也無法還原保險箱。\n• 生物辨識解鎖不會要求金鑰檔案。若您希望每次都必須使用檔案，請關閉生物辨識。\n• 只有在您啟用「記住金鑰檔案位置」時，應用程式才會記住金鑰檔案的位置。\n• 應用程式不會記錄您的保險箱是否使用金鑰檔案。這就是金鑰檔案選項會出現在解鎖畫面上的原因。\n• 您稍後可以在設定中新增、更換或移除金鑰檔案。您必須先驗證目前的登入資訊和金鑰檔案。移除金鑰檔案需要至少 4 個字元的密碼；更換則不需要。 | FAQ answer for the keyfile security entry. It covers how the keyfile works, why a generated .keyx file is recommended, the strongest setup, backup and editing warnings, biometric unlock, the remember-location opt-in, plausibility deniability, and managing the keyfile later in Settings |

## Vault keyfile-only & reminder credentials wording (Phase 3.5, this revision)

Added 4 new fork-only ADR 0012 Phase 3.5 keys (`vault_keyfile_only_warning_*`, `vault_keyfile_remove_requires_password_*`) and reworded 10 existing `vault_password_reminder_*` keys from password to credentials and updated `faq_keyfile_security_text` in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`. Turkish source: `values-tr/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_password_reminder` | Remind me to enter my credentials | 定期提醒我輸入登入資訊 | Settings row label for the periodic credential-entry reminder (reworded from password to credentials) |
| `vault_password_reminder_dialog_message` | If you do not open the encrypted vault by entering your credentials for this long, we will remind you of it. | 在這段期間內，若您未透過輸入登入資訊開啟加密保險箱，我們會提醒您。 | Reminder interval explanation dialog (reworded to credentials) |
| `vault_password_reminder_setup_note` | We will send you periodic reminders so you do not forget your credentials. You can turn this off in Settings → Encrypted vault → Remind me to enter my credentials. | 我們會定期提醒您，以免您忘記登入資訊。您可以在「設定 → 加密保險箱 → 定期提醒我輸入登入資訊」中關閉此功能。 | Setup note about periodic credential reminders (reworded to credentials) |
| `vault_password_reminder_due_title` | Do you still remember your vault credentials? | 您還記得保險箱登入資訊嗎？ | Reminder due title (reworded to credentials) |
| `vault_password_reminder_due_message` | You have not opened the encrypted vault by entering your credentials for this long. Your credentials are the only way to recover the vault. | 在這段期間內，您未透過輸入登入資訊開啟加密保險箱。登入資訊是復原保險箱的唯一途徑。 | Reminder due message (reworded to credentials) |
| `vault_password_reminder_verify_action` | Verify my credentials | 驗證我的登入資訊 | Reminder verify button (reworded to credentials) |
| `vault_password_reminder_verify_title` | Confirm your credentials | 確認您的登入資訊 | Verification screen title (reworded to credentials) |
| `vault_password_reminder_verify_message` | This is not a vault unlock. We only want to confirm that you still know your credentials. | 這不是保險箱解鎖。我們只是想確認您仍然知道您的登入資訊。 | Verification screen message (reworded to credentials) |
| `vault_password_reminder_verified` | Credentials confirmed | 登入資訊已確認 | Verification success toast (reworded to credentials) |
| `vault_password_reminder_forgot_title` | Do not remember your credentials? | 不記得您的登入資訊？ | Forgot-credentials recovery title (reworded to credentials) |
| `vault_keyfile_only_warning_title` | Continuing without a password | 不使用密碼繼續 | Empty-secret (keyfile-only) warning dialog title at vault creation/password change |
| `vault_keyfile_only_warning_body` | You are continuing without a password. The vault will be protected by the keyfile only. If the keyfile is lost or changed, the vault cannot be recovered. Do you still want to continue without a password? | 您正在不使用密碼的情況下繼續。保險箱將僅以金鑰檔案保護。若金鑰檔案遺失或變更，保險箱將無法復原。您仍要不使用密碼繼續嗎？ | Empty-secret warning body: vault will be protected by the keyfile only; losing the keyfile makes it unrecoverable |
| `vault_keyfile_remove_requires_password_title` | Keyfile cannot be removed | 無法移除金鑰檔案 | Keyfile removal refusal dialog title when the secret is shorter than 4 characters |
| `vault_keyfile_remove_requires_password_body` | To remove the keyfile, you need a password of at least 4 characters. Update your password to remove the keyfile. | 若要移除金鑰檔案，您需要擁有至少 4 個字元的密碼。請更新您的密碼以移除金鑰檔案。 | Keyfile removal refusal body: at least 4 characters required to remove the keyfile; update the password first |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | 金鑰檔案是一項選擇性的額外登入資訊：可與您的密碼或 PIN 一起使用，也可單獨使用。解鎖需要該檔案；若您有設定密碼或 PIN，也需要密碼或 PIN。使用金鑰檔案時，密碼也可以為空，此時保險箱僅受金鑰檔案保護。應用程序會將您的密碼與檔案內容相結合，因此檔案錯誤或遺漏時（若有設定密碼，密碼錯誤時亦同），保險箱將保持鎖定。若要稍後移除金鑰檔案，您的密碼必須至少有 4 個字元。 檔案本身絕不會儲存在保險箱內，也不會上傳到任何地方。\n\n建立金鑰檔案：建議使用內含隨機 256 位元金鑰的產生式 .keyx 檔案。您也可以選擇現有檔案。相片和文件也可使用，但可預測的檔案保護較弱，且任何編輯都會使其失效。重新命名檔案沒有問題。更改其內容則不行。\n\n最強的設定：請將金鑰檔案存放在此裝置之外，例如外接硬碟或 USB 隨身碟，且僅在解鎖時接上。若有人取得您的手機和密碼，仍需要該檔案才能開啟保險箱。\n• 請至少保留一份備份在另一個安全的位置。若帳戶使用唯一且強固的密碼和雙重驗證，私人雲端備份也可以。\n• 絕不要編輯或重新儲存金鑰檔案。改變一個位元組就會使其無法使用。若金鑰檔案遺失或變更，即使知道密碼也無法還原保險箱。\n• 生物辨識解鎖不會要求金鑰檔案。若您希望每次都必須使用檔案，請關閉生物辨識。\n• 只有在您啟用「記住金鑰檔案位置」時，應用程式才會記住金鑰檔案的位置。\n• 應用程式不會記錄您的保險箱是否使用金鑰檔案。這就是金鑰檔案選項會出現在解鎖畫面上的原因。\n• 您稍後可以在設定中新增、更換或移除金鑰檔案。您必須先驗證目前的登入資訊和金鑰檔案。移除金鑰檔案需要至少 4 個字元的密碼；更換則不需要。 | Keyfile FAQ answer (opening and final bullet updated for keyfile-only vaults: a password is optional with a keyfile, but removal requires at least 4 characters) |

## Keyfile-only credentials wording correction (this revision)

Reworded 9 existing fork-only keys from password/second-factor wording to credentials in `values-zh-rTW/strings.xml` (Traditional Chinese (Taiwan)). English source: `values/strings.xml`. Turkish (`values-tr/strings.xml`) was updated alongside the English source in the same commit. The existing table rows for these keys carry the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_small_body` | This file is very small (%1$d bytes) and may not contain enough randomness. A predictable keyfile provides weak protection — especially when it is used on its own. Creating a new .keyx file is recommended for maximum security. | 此檔案非常小（%1$d 位元組），可能未包含足夠的隨機性。可預測的金鑰檔案保護力較弱，尤其在單獨使用時，保險箱的安全性可能不足。為獲得最高安全性，建議建立新的 .keyx 檔案。 | Small-file warning shown only while configuring a keyfile: a predictable file gives weak protection, especially on its own (reworded; no longer framed as a second factor) |
| `vault_password_saved_title` | Have you saved your credentials? | 您已儲存登入資訊了嗎？ | Post-setup credentials-saved dialog title (reworded from password to credentials) |
| `vault_password_saved_message` | If you forget or lose your credentials, you will permanently lose access to your encrypted vault. Make sure you have saved them somewhere before continuing. Using a password manager is recommended. | 若忘記或遺失登入資訊，您將永久失去加密保險箱的存取權。請在繼續前確認已將其儲存在某處，建議使用密碼管理器。 | Post-setup credentials-saved dialog message (reworded from password to credentials) |
| `vault_biometric_offer_message` | Open the vault with your fingerprint or face instead of entering your credentials. You don\'t need to enter them again. | 使用指紋或臉部取代輸入登入資訊來開啟保險箱。您不需要再次輸入登入資訊。 | Biometric offer message: open the vault with fingerprint or face instead of entering credentials (reworded) |
| `vault_biometric_setup_password_note` | If you choose to sign in with biometrics, remember that you still need to know your credentials. | 若您選擇使用生物辨識登入，請記得您仍需要知道登入資訊。 | Biometric setup note: credentials are still needed after biometric enrollment (reworded) |
| `vault_keyfile_loss_warning_body` | If the keyfile is deleted, lost, or modified, you may permanently lose access to your files. Be sure to back up the file. | 如果金鑰檔案被刪除、遺失或修改，您可能將永久無法存取您的檔案。請務必備份該檔案。 | Keyfile loss warning body (no longer presupposes a known password) |
| `vault_keyfile_change_removed_note` | Keyfile removed. The vault will now open with password/PIN only. | 已移除金鑰檔案。保險箱現在將僅使用密碼/PIN 開啟。 | Notice after keyfile removal during password change: vault now opens with password/PIN only (reworded) |
| `require_password_after_reboot` | Require credentials after device reboot | 裝置重新啟動後需要登入資訊 | Settings switch requiring credentials on the first unlock after device reboot (reworded from password to credentials) |
| `faq_keyfile_security_text` | A keyfile is an optional extra credential: it can be used together with your password or PIN, or on its own without one. Unlocking requires the file, plus your password or PIN if you set one: when a keyfile is used, the password may also be empty, and the vault is then protected by the keyfile alone. The app combines your password with the contents of the file, so a wrong or missing file (or a wrong password, if one is set) keeps the vault closed. To remove the keyfile later, your password must be at least 4 characters long. The file itself is never stored in the vault or uploaded anywhere.\n\nCreating a keyfile: A generated .keyx file with a random 256-bit key is recommended. You can also pick an existing file. Photos and documents work too, but predictable files give weaker protection, and any edit breaks them. Renaming a file is fine. Changing its contents is not.\n\nStrongest setup: Keep the keyfile off this device, for example on an external drive or a USB stick, and connect it only when you unlock. If someone gets your phone and learns your password, they still need the file.\n• Keep at least one backup in a separate safe place. A private cloud copy is fine when the account has a strong unique password and two-factor authentication.\n• Never edit or re-save the keyfile. One changed byte makes it useless. If the keyfile is lost or changed, the vault cannot be recovered, even if you know your password.\n• Biometric unlock does not ask for the keyfile. Turn biometrics off if the file must be required every time.\n• The app remembers the location of the keyfile only if you enable \"Remember keyfile location\".\n• The app does not record whether your vault uses a keyfile. That is why the keyfile option appears on the unlock screen.\n• You can add, replace, or remove a keyfile later in Settings. You must verify your current credentials and keyfile first. Removing the keyfile requires a password of at least 4 characters; replacing it does not. | 金鑰檔案是一項選擇性的額外登入資訊：可與您的密碼或 PIN 一起使用，也可單獨使用。解鎖需要該檔案；若您有設定密碼或 PIN，也需要密碼或 PIN。使用金鑰檔案時，密碼也可以為空，此時保險箱僅受金鑰檔案保護。應用程序會將您的密碼與檔案內容相結合，因此檔案錯誤或遺漏時（若有設定密碼，密碼錯誤時亦同），保險箱將保持鎖定。若要稍後移除金鑰檔案，您的密碼必須至少有 4 個字元。 檔案本身絕不會儲存在保險箱內，也不會上傳到任何地方。\n\n建立金鑰檔案：建議使用內含隨機 256 位元金鑰的產生式 .keyx 檔案。您也可以選擇現有檔案。相片和文件也可使用，但可預測的檔案保護較弱，且任何編輯都會使其失效。重新命名檔案沒有問題。更改其內容則不行。\n\n最強的設定：請將金鑰檔案存放在此裝置之外，例如外接硬碟或 USB 隨身碟，且僅在解鎖時接上。若有人取得您的手機和密碼，仍需要該檔案才能開啟保險箱。\n• 請至少保留一份備份在另一個安全的位置。若帳戶使用唯一且強固的密碼和雙重驗證，私人雲端備份也可以。\n• 絕不要編輯或重新儲存金鑰檔案。改變一個位元組就會使其無法使用。若金鑰檔案遺失或變更，即使知道密碼也無法還原保險箱。\n• 生物辨識解鎖不會要求金鑰檔案。若您希望每次都必須使用檔案，請關閉生物辨識。\n• 只有在您啟用「記住金鑰檔案位置」時，應用程式才會記住金鑰檔案的位置。\n• 應用程式不會記錄您的保險箱是否使用金鑰檔案。這就是金鑰檔案選項會出現在解鎖畫面上的原因。\n• 您稍後可以在設定中新增、更換或移除金鑰檔案。您必須先驗證目前的登入資訊和金鑰檔案。移除金鑰檔案需要至少 4 個字元的密碼；更換則不需要。 | Keyfile FAQ answer: a keyfile is an optional extra credential, usable alone or together with a password/PIN (opening sentence reworded; no longer framed as a second factor) |

## Share metadata info (this revision)

One fork-only key (`share_metadata_info_message`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the info icon in the 'Clear metadata before sharing' settings dialog. English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `share_metadata_info_message` | When this setting is on, Calypso Gallery shares a cleaned copy of the file and leaves your original untouched. The cleaned copy is written by rewriting the image container (or remuxing the video) without the selected metadata, keeping the pixels, dimensions, orientation and color profile. This works for JPG/JPEG, PNG and WebP images in both Location only and Comprehensive metadata modes. For MP4/MOV videos, the file is always losslessly remuxed, which removes standard container metadata (location, device, and creation tags) in both modes. Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW and others) cannot be rewritten safely, so they are shared exactly as they are. The temporary cleaned copy is deleted automatically once sharing is done. | 啟用此設定後，Calypso 圖庫會分享檔案的清除後副本，原檔案不會被修改。清除後的副本是透過在不含所選中繼資料的情況下重寫圖片容器（或重新混流影片）所建立，並保留像素、尺寸、方向和色彩設定檔。此功能適用於「僅位置」和「廣泛的中繼資料」兩種模式下的 JPG/JPEG、PNG 和 WebP 圖片。對於 MP4/MOV 影片，兩種模式都會進行無損重新封裝，這會移除標準容器中繼資料（位置、裝置與建立標籤）。其他格式（GIF、HEIC、AVIF、JPEG XL、SVG、RAW 等）無法安全地重寫，因此會原樣分享。臨時的清除後副本會在分享完成後自動刪除。 | Info-icon dialog for the Clear metadata before sharing setting: explains the cleaned-copy mechanism (original untouched, temp copy deleted after sharing), that JPG/JPEG, PNG and WebP images support both modes, that MP4/MOV videos are always losslessly remuxed (removing standard container metadata in both modes), and that other formats share as-is |

## App-lock timing, source cleanup, Date Taken FAQ, and English-only entries (this revision)

Four translatable keys (`app_lock_mode_label`, `app_lock_mode_cold_start`, `app_lock_mode_every_entry`, `cleaning_up_source_files`) were localized in all 9 blind-test locales. `faq_12_text` was already localized in every locale but was missing from most of these lists; it is included here for parity. The remaining rows are `translatable="false"` entries (the `avif` format label and license-list texts/URLs/titles) that intentionally stay English-only in every locale; they are listed here so the comparison is complete. The `share_metadata_failed` row in the Secure sharing section above was also corrected: its key cell had been overwritten with the English text and the localized texts still described the previous storage-full wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `app_lock_mode_label` | Lock timing | 鎖定時機 | Settings dialog title for app lock timing |
| `app_lock_mode_cold_start` | Only on app start | 僅在應用程式啟動時 | App lock mode option: lock only when the app is started |
| `app_lock_mode_every_entry` | On every entry | 每次進入應用程式時 | App lock mode option: lock on every entry into the app |
| `cleaning_up_source_files` | Cleaning up source files… | 正在清理來源檔案… | Progress text while original source files are cleaned up after a vault operation |
| `faq_12_text` | The capture date is read from the EXIF data of the photo. Files copied from elsewhere may lose it (some apps, e.g. chat apps, strip EXIF), in which case sorting falls back to the file modification (copy) date. Calypso Gallery automatically restores the capture date after copies, moves and edits made inside the app. If a file still sorts by its copy date, its EXIF capture date is missing and cannot be recovered by the gallery. | 拍攝日期是從照片的 EXIF 資料讀取的。從其他地方複製的檔案可能會遺失此日期（某些應用程式，例如聊天應用程式，會移除 EXIF）；此時排序會改用檔案的修改（複製）日期。Calypso Gallery 會在應用程式內複製、移動和編輯後自動還原拍攝日期。若某個檔案仍依複製日期排序，表示其 EXIF 拍攝日期已不存在，圖庫無法復原。 | FAQ answer about Date Taken sorting (already localized; listed here for parity across all reports) |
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
| `pin_dots_empty_pin_notice` | PIN dots need a PIN of at least 1 digit. Your vault currently opens with a keyfile only, so there is no PIN length to show. | PIN 圓點需要至少 1 位數的 PIN。您的保險庫目前僅以金鑰檔案開啟，沒有可顯示的 PIN 長度。 | Shown instead of silently leaving PIN dots off when enabling it after authenticating with an empty secret (keyfile-only vault); the toggle row stays visible so the 0 length is not disclosed by its disappearance |

## Vault keyfile pick-title wording (this revision)

Updated 1 existing fork-only ADR 0012 Phase 3 key (`vault_keyfile_pick_title`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`. The existing table row for this key carries the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `vault_keyfile_pick_title` | Choose an existing keyfile | 選擇現有的金鑰檔案 | Option to select an existing file as keyfile (creation/add and unlock modals) |

## Encrypt confirmation — delete-empty-folder checkbox (this revision)

Two fork-only keys (`encrypt_delete_empty_folder_checkbox`, `encrypt_delete_empty_folder_note`) were added across the audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the confirmation-dialog checkbox that deletes the source folder after encryption when it becomes empty. English source: `values/strings.xml` (`values/strings.xml:385`).

| Key | English | Localized | Description |
|---|---|---|---|
| `encrypt_delete_empty_folder_checkbox` | Delete source folder if it becomes empty | 若來源資料夾變空則刪除 | Checkbox on the encrypt confirmation dialog; shown when the source folder would become empty after encryption |
| `encrypt_delete_empty_folder_note` | Only deletes the folder if no non-media files, skipped items, or subfolders remain. Default comes from File operations settings. | 僅在沒有非媒體檔案、略過的項目或子資料夾殘留時才刪除資料夾。預設值來自檔案操作設定。 | Explanatory note under the checkbox |

## Post-reboot credential gate wording — device disambiguation (this revision)

One existing fork-only ADR 0012 Phase 2 key (`require_password_after_reboot`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) to name the device explicitly, so the settings switch cannot be read as asking for credentials after the app restarts (it applies on the first unlock after a device reboot). The resource key name is unchanged; only the displayed label changed.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `require_password_after_reboot` | Require credentials after device reboot | 裝置重新啟動後需要登入資訊 | Settings switch requiring credentials on the first unlock after device reboot (device now named explicitly; previously "Require credentials after reboot") |

Each `<lang>_translation_comparison.md` ends with a `## Post-reboot credential gate wording — device disambiguation (this revision)` 1-row comparison table pairing the English source entry with its localized counterpart, and the existing table rows for this key carry the same updated wording.

## Vault disconnect & management wording (this revision)

Added 4 new fork-only keys (`disconnect_encrypted_vault`, `disconnect_encrypted_vault_action`, `disconnect_encrypted_vault_confirm`, `encrypted_vault_disconnected`) and updated 2 existing fork-only keys (`create_encrypted_vault`, `empty_encrypted_vault`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`. The existing table rows for `create_encrypted_vault` and `empty_encrypted_vault` carry the same updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `create_encrypted_vault` | Create or choose encrypted vault | 建立或選擇加密保險箱 | Vault setup row shown when no active vault is connected |
| `empty_encrypted_vault` | Delete encrypted vault | 刪除加密保險箱 | Destructive vault deletion row in Vault management |
| `disconnect_encrypted_vault` | Disconnect encrypted vault | 中斷加密保險箱連線 | Non-destructive row in Vault management to turn off the active vault |
| `disconnect_encrypted_vault_action` | Disconnect | 中斷連線 | Positive confirmation button in the disconnect dialog |
| `disconnect_encrypted_vault_confirm` | Your encrypted files will stay intact on disk and will not be deleted or decrypted. The app will hide the vault and behave as a normal gallery until you reconnect it via Settings → Create or choose encrypted vault. | 您的加密檔案會完整保留在磁碟上，不會被刪除或解密。應用程式會隱藏保險箱並像一般圖庫一樣運作，直到您透過「設定 → 建立或選擇加密保險箱」重新連線為止。 | Confirmation dialog body explaining that files stay intact on disk |
| `encrypted_vault_disconnected` | Encrypted vault disconnected | 已中斷加密保險箱連線 | Toast confirmation after disconnecting the active vault |
## Same-keyfile replacement guard & remember-location note (this revision)

Added 2 new fork-only keys (ault_keyfile_same_file_title, ault_keyfile_same_file_body) across all 11 audited locales (alues/, alues-tr/, and the 9 blind-test locales). English source: alues/strings.xml.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| ault_keyfile_same_file_title | Same keyfile selected | 已選擇相同的金鑰檔案 | Notice dialog title when replacement pick matches the current keyfile |
| ault_keyfile_same_file_body | This file matches your current keyfile. Choose a different file to replace it. | 此檔案與您目前的金鑰檔案相同。請選擇其他檔案來取代。 | Notice dialog body instructing the user to pick a different file |
| `vault_keyfile_remember_security_note` | If the location is saved, you will not have to pick the keyfile location manually each time you open the vault, but others can tell that you use a keyfile. Keep it off to hide it. | 若儲存檔案位置，每次開啟保險箱時就不需要手動選擇金鑰檔案位置，但其他人會知道您使用了金鑰檔案。請保持關閉以將其隱藏。 | Security note explaining convenience and deniability trade-off of remembering keyfile location |


## Vault background & timeout FAQ (this revision)

Added 2 new fork-only FAQ keys (`faq_vault_timeout_title`, `faq_vault_timeout_text`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `faq_vault_timeout_title` | What happens if I switch apps or turn off the screen while inside the Encrypted Vault? | 在加密保險箱中切換到其他應用程式或關閉螢幕時會發生什麼事？ | FAQ question title explaining vault backgrounding, screen-off, and 30-minute expiry behavior |
| `faq_vault_timeout_text` | Whenever you leave the app or turn off the screen while inside the Encrypted Vault, the encryption keys and viewing caches are wiped from memory immediately. (If a vault file operation is actively running, only the keys needed to finish that transfer stay in memory until it completes, while viewing caches are still cleared right away.)\n\n• Returning within 30 minutes: After unlocking on the full-screen lock gate with your password, PIN, or biometrics, you can continue right where you left off.\n\n• Returning after more than 30 minutes (or after the system stops the background process): For security and privacy, the vault session closes completely and takes you straight back to the normal gallery home screen without even showing a vault unlock screen. You can open the Encrypted Vault again from the normal gallery whenever you need it. | 只要您在加密保險箱內離開應用程式或關閉螢幕，加密金鑰與瀏覽快取就會立即從記憶體中清除。（若當時正在執行保險箱檔案傳輸，僅會保留完成該作業所需的金鑰直到結束，但瀏覽快取仍會立即清除。）\n\n• 30 分鐘內返回：在全螢幕鎖定畫面透過密碼、PIN 碼或生物辨識解鎖後，即可從原本的位置繼續瀏覽。\n\n• 超過 30 分鐘後返回（或系統在背景終止處理程序後）：基於安全與隱私考量，保險箱工作階段會完全結束，並直接回到一般相簿主畫面，甚至不會顯示保險箱解鎖畫面。需要時可再從一般相簿重新開啟加密保險箱。 | FAQ answer covering immediate RAM wipe, 30-minute lock-gate resume, and >30-minute/process-death redirect to the normal gallery |

## Resume operation labels (this revision)

Added 2 new fork-only resume-prompt label keys (`resume_op_delete`, `resume_op_restore`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). The labels name the interrupted operation kind in the resume prompt (for example the Turkish deletion label reads as the noun "Silme" so the message reads naturally).

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `resume_op_delete` | Deletion | 刪除 | Operation-type label in the interrupted-operation prompt for DELETE batches. |
| `resume_op_restore` | Restore | 還原 | Operation-type label in the interrupted-operation prompt for recycle-bin RESTORE batches. |

## Busy operation warning (this revision)

Added 1 new fork-only warning key (`operation_in_progress_warning`) across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). It is shown in a detailed dialog when a second file operation is rejected because another operation is already running.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `operation_in_progress_warning` | Another file operation is already running. Wait for it to finish before starting a new copy, move, delete, restore, encrypt or decrypt operation. | 已有另一個檔案操作正在進行。請等候目前操作完成，再開始新的複製、移動、刪除、還原、加密或解密操作。 | Busy dialog text shown when an operation is rejected because another foreground file operation owns the registry. |

## Device-owner prompt wording (this revision)

One existing fork-only key (`device_owner_verify_subtitle`) was reworded across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) so the device-owner prompt does not imply a PIN-only lock screen. Device-owner verification now accepts weak or strong biometrics plus the device credential on every API level; Android's system prompt adapts to the configured PIN, pattern, or alphanumeric password. Vault biometric unlock and enrollment remain strong-biometric-only. The existing table row for this key carries the updated wording.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `device_owner_verify_subtitle` | Confirm with your biometric or device screen lock to continue. The vault password is not required. | 請用生物辨識或裝置螢幕鎖定確認以繼續。不需要輸入保險箱密碼。 | Device-owner confirmation prompt subtitle shown before archive/unarchive, export, disconnect, vault switch, global screenshot disable, and vault biometric disable |

## Device-owner screen-lock button (this revision)

One new fork-only key (`device_owner_use_screen_lock`) was added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). Device-owner verification is now two-stage: an available weak (Class 2) or strong biometric is offered first with a biometric-only prompt whose negative button carries this label; the device credential (PIN, pattern, or alphanumeric password) is shown only as the fallback. This prevents the combined prompt from going straight to the credential and skipping an enrolled weak face. Back/cancel aborts without falling back. Vault biometric unlock and enrollment remain strong-biometric-only.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `device_owner_use_screen_lock` | Use device screen lock | 使用裝置螢幕鎖定 | Negative button on the biometric-only device-owner prompt; choosing it falls back to the device screen lock (PIN, pattern, or password) |


## Share preparation progress (this revision)

Three new fork-only keys (`share_preparing_title`, `share_preparing_single`, `share_preparing_progress`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales) for the cancelable share-preparation progress dialog. English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `share_preparing_title` | Preparing to share | 正在準備分享 | Title of the cancelable share-preparation progress dialog |
| `share_preparing_single` | Preparing media… | 正在準備媒體… | Progress status text for a single image or video being sanitized before sharing |
| `share_preparing_progress` | Preparing (%1$d/%2$d)… | 正在準備 (%1$d/%2$d)… | Progress status text showing current/total items during a multi-file share sanitization |


## Metadata removal FAQ (this revision)

Two new fork-only FAQ keys (`faq_metadata_removal_title`, `faq_metadata_removal_text`) were added across all 11 audited locales (`values/`, `values-tr/`, and the 9 blind-test locales). English source: `values/strings.xml`.

| Key | English | Localized | Description |
| :--- | :--- | :--- | :--- |
| `faq_metadata_removal_title` | How does metadata removal work? | 移除中繼資料的運作方式為何？ | FAQ question title explaining how metadata removal works across Settings and Properties |
| `faq_metadata_removal_text` | Calypso Gallery offers two separate ways to remove metadata:\n\n• Settings → Clear metadata before sharing: Creates a cleaned temporary copy and leaves your original file untouched. If cleaning fails or you cancel, sharing is stopped and any incomplete temporary copy is deleted. For slower jobs, a cancelable progress dialog appears after 250 ms.\n• Properties → Remove metadata: Modifies the original file in place permanently and cannot be undone.\n\nSupported formats:\n• Images (JPG/JPEG, PNG, WebP): The container is rewritten while preserving pixels, dimensions, orientation, and color profile.\n• Videos (MP4/MOV): Losslessly remuxed while preserving video/audio quality and orientation.\n• Other formats (GIF, HEIC, AVIF, JPEG XL, SVG, RAW, MKV, and others) cannot be rewritten safely, so they are shared as-is when sharing and skipped in Properties.\n\nLocation only vs Comprehensive metadata:\n• For images, Location only removes GPS tags (EXIF and XMP GPS) while keeping camera details and capture date. Comprehensive metadata removes standard non-dimension EXIF, IPTC, XMP, and supported container metadata, and anonymizes the shared filename. Dimensions, orientation, color profile, trailing data (such as Motion Photo payloads), or encoded stream metadata (such as video SEI) may remain.\n• For videos, remuxing removes standard container metadata (location, device, and creation tags). When sharing, Location only still remuxes MP4/MOV videos so GPS coordinates are never leaked (keeping the original base name with a random suffix). In Properties, removing GPS only skips videos so your original file's capture date and device details are not permanently erased.\n\nTemporary share copies & 10-minute cache:\n• Cleaned share copies are stored under Pictures/Calypso/Shared (images) and Movies/Calypso/Shared (videos), hidden from galleries with a .nomedia marker, and deleted automatically after 30 minutes.\n• Re-sharing the exact same unmodified file in the same mode within 10 minutes reuses the existing verified copy so large videos are not remuxed twice (leaving at least 20 minutes before cleanup, and reusing the same temporary random filename suffix during that window). | Calypso 圖庫提供兩種獨立的移除中繼資料方式：\n\n• 設定 → 分享前清除中繼資料：建立已清除的臨時副本，原檔案不會被修改。如果清除失敗或您取消操作，分享會中止並刪除未完成的臨時副本。較耗時的操作會在 250 毫秒後顯示可取消的進度對話方塊。\n• 內容 → 移除中繼資料：直接永久修改原檔案，無法復原。\n\n支援的格式：\n• 圖片（JPG/JPEG、PNG、WebP）：重寫容器並保留像素、尺寸、方向和色彩設定檔。\n• 影片（MP4/MOV）：進行無損重新封裝並保留影片/音訊品質與方向。\n• 其他格式（GIF、HEIC、AVIF、JPEG XL、SVG、RAW、MKV 等）無法安全地重寫，因此分享時會原樣傳送，在「內容」中則會略過。\n\n「僅位置」與「廣泛的中繼資料」的差異：\n• 對於圖片，「僅位置」會移除 GPS 標籤（EXIF 與 XMP GPS）並保留相機資訊與拍攝日期；「廣泛的中繼資料」會移除非尺寸類的標準 EXIF、IPTC、XMP 與支援的容器中繼資料，並匿名化分享的檔案名稱。尺寸、方向、色彩設定檔、檔尾附加資料（例如 Motion Photo）或編碼串流中繼資料（例如影片 SEI）可能會保留。\n• 對於影片，重新封裝會移除標準容器中繼資料（位置、裝置與建立標籤）。分享時為了防止 GPS 外洩，「僅位置」模式也會對 MP4/MOV 影片重新封裝（檔案名稱會保留原名並加上隨機後綴）。在「內容」中，「僅移除 GPS」會略過影片，以免永久清除原檔案的拍攝日期與裝置資訊。\n\n臨時分享副本與 10 分鐘快取：\n• 清除後的分享副本會存放在 Pictures/Calypso/Shared（圖片）與 Movies/Calypso/Shared（影片），透過 .nomedia 檔案在相簿中隱藏，並在 30 分鐘後自動刪除。\n• 若在 10 分鐘內以相同模式重新分享完全相同且未修改的檔案，會重用已驗證的現有副本，避免大型影片被重複封裝（刪除前至少會保留 20 分鐘，且該 10 分鐘內會沿用相同的臨時隨機檔案名稱後綴）。 | FAQ answer covering temp copy vs in-place removal, supported formats, video Location-only exception, 250 ms debounced dialog, 30-min cleanup, and 10-min cache |
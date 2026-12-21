# Calypso Gallery — Agent Rules

Android gallery + encrypted vault (Fossify Gallery fork), offline desktop CLI, Rust Argon2id crate.

## Layout
- Kotlin app: `app/src/main/kotlin/org/fossify/gallery/` (activities, fragments, adapters, dialogs, extensions, helpers, models, interfaces, databases, receivers, services, views)
- Tests: `app/src/test/kotlin/org/fossify/gallery/` (JVM, synthetic container, source-text contract tests)
- CLI: `tools/calypso-cli/` | Rust KDF: `rust/calypso-argon2/` (JNI/FFI, desktop + Android)
- Build/analysis: `app/build.gradle.kts`, `detekt.yml`, `app/detekt-baseline.xml`, `app/lint-baseline.xml`
- Docs: `DOCS.md` (FGVLTENC v1 spec), `FORK_CHANGELOG.md`, `Gallery Audit.md`, `translation-blind-tests/` (9 blind-test locales)

## File Size Limits (soft / hard lines)
Never exceed hard limit. Near/over limit → split into focused sibling files before merging.
- `activities/`, `fragments/`: 700 / 1000. Extract tabs/controllers/sections as `internal` extensions (e.g. `SettingsActivityVault.kt`) or helper controllers.
- `adapters/`, `views/`: 600 / 800. Extract binders, ViewHolders, gesture/zoom controllers, DiffUtil/selection callbacks.
- `dialogs/`: 500 / 800. Dialogs stay orchestration-only; move validators/view setup/formatters to `helpers/`.
- `extensions/`: 600 / 1000 (new fork files ≤ 750). Split by domain (`ActivityVault{Setup,Encrypt,Decrypt}.kt`, `ActivityTransfer{Actions,Conflicts}.kt`, `Context*.kt`).
- `helpers/**`: 600 / 800 (split > 700). Separate crypto primitives/KDF/header/streaming, recovery phases, indexing vs scoring, menu builders.
- `models/`, `interfaces/`, `databases/`, `receivers/`, `services/`, `App.kt`: 300 / 500. One aggregate per file; receivers/services delegate to `helpers/operations/`.
- `tools/calypso-cli/*.py`: 500 / 700 (tests 800). Modules: `calypso_i18n` (constants/i18n), `calypso_crypto`, `calypso_media`, `calypso_workflow`, `calypso_vault` (entrypoint).
- `rust/calypso-argon2/src/*.rs`: 400 / 700. Split JNI, C-ABI FFI, core Argon2id.
- Tests: 700 / 1000. Group by subdomain; shared mocks/builders in `VaultTestBase.kt`, `VaultLockPolicyTestBase.kt`, `SeekIndexTestSupport.kt`.
- Layouts: 500 / 700 (new). Use `<include>` partials. Translated `strings.xml`, `AndroidManifest.xml`, `*-baseline.xml` excluded.

## Legacy No-Growth Files
`MainActivity`, `ViewPagerActivity`, `VideoFragment`, `DirectoryAdapter`, `MediaActivity`, `MediaAdapter`, `MediaFetcher`, `Config`, `PhotoFragment`, `EditActivity` (upstream, lifecycle/ActionMode/ExoPlayer/RecyclerView-coupled).
- No net growth: no new fork features, workflows, dialogs, or crypto inline.
- Only thin hooks (1–10 lines) delegating to `helpers/` or `extensions/`.
- When modifying an existing fork feature there, extract it to its own file if feasible without destabilizing upstream state.

## Splitting Rules
- Kotlin: keep `package` and public/`internal` entrypoints so callers/tests need no import changes. Share cross-file state as `internal`.
- Layering: `activities`/`fragments`/`dialogs` → `extensions`/`helpers`; `extensions` do UI prompts and delegate heavy work to `helpers`; `helpers` → `helpers/vault/`, `helpers/operations/`, `models/`, `interfaces/`, `Config`, and never hold strong refs to Activities/UI beyond short-lived callbacks/dialogs.
- Source-text tests read Kotlin via `readText()`: `AppPasswordLeakTest`, `CalypsoOverflowMenuTest`, `CliBridgeCleanupTest`, `SearchBarCursorTest`, `ShareMetadataPolicyTest`, `VaultLockPolicyTest`, `VaultBiometricAndHardeningTest`, `VaultSelectionPolicyTest`. When moving code, update their file lookups to the new file(s) without weakening assertions.
- Python: `calypso_vault.py` re-exports public/test-referenced symbols from submodules; `get_desktop_dir`, `_external_mount_roots`, `get_platform_kind`, `find_vault_files`, `find_vault_file` must stay on the `calypso_vault` namespace (tests use `patch.object(cv, ...)`).

## Static Analysis & Security Invariants
- Detekt (`detekt.yml`): `maxIssues: 0`, no new baseline entries. MaxLineLength 120, LongMethod 120, LongParameterList 10 (ctor 8), ReturnCount 4. Prefer early returns, shallow nesting, named `const val` (no MagicNumber).
- Format: file containers strictly `FGVLTENC` v1 (AES-256-GCM metadata header, HKDF-SHA256, Tink `AES256_GCM_HKDF` 256 KiB segments).
- Zeroize key material (`ByteArray`/`CharArray`) in `finally`; use `CharArray` over `String` for secrets where supported.
- Use unseeded `java.security.SecureRandom` only.
- Foreground crypto/sync/export/secure-wipe batches run under `ForegroundOperationRegistry` (lock policies defer RAM key clearing until done/cancelled).
- Desktop CLI is strictly encrypt-only: no decryption streams/modes or legacy formats forbidden by `test_calypso_vault.py`.

## Graphify
- Codebase/architecture questions: consult `graphify-out/` first (see `.agents/rules/graphify.md`).
- Once per task, after code edits are complete and verification passes, run `graphify update .` (AST-only). Skip for read-only or docs-only tasks.
- Non-blocking: if graphify is missing or fails, note it once and continue; do not install or retry in a loop. Main agent runs it once — not per subagent.

## Blind-Test Translations (`translation-blind-tests/`)
- Languages in this folder (9 locales): `values-az`, `values-de`, `values-es`, `values-b+es+419`, `values-es-rUS`, `values-ja`, `values-nb-rNO`, `values-nn`, `values-zh-rTW`, each with a `<locale>_translation_comparison.md` under `translation-blind-tests/<lang>/`.
- When a string is added/changed in any of these locales, update the translation lists in the same change: the affected locale's comparison table row plus its `(this revision)`/summary section, and — when the change spans locales or the English source (`values/strings.xml`) — the corresponding lists/sections in **every** `*_translation_comparison.md` and in `translation-blind-tests/README.md` (revision sections, terminology tables, locale/key counts). Never leave another locale's list describing superseded wording or counts.
- Untouched locales' localized values themselves do not change; only their lists (English source, summaries, counts) are refreshed. See the folder's `README.md` (§ Purpose & Methodology, § Adding a New Language Audit) for audit rules.

## Verification (run what you touched)
- Kotlin tests (Windows; set env if `java` not on PATH):
  `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; $env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"; .\gradlew.bat :app:testFossDebugUnitTest`
- Detekt/Lint (Kotlin/resource changes): `.\gradlew.bat :app:detekt :app:lintFossDebug`
- CLI (Python 3.10–3.13 with `cryptography`, `argon2-cffi`, `tink`):
  `py -3.12 -m py_compile tools\calypso-cli\calypso_*.py tools\calypso-cli\test_*.py tools\calypso-cli\make_fixtures.py`
  `py -3.12 -m unittest discover -s tools\calypso-cli -v`
- Rust/release tooling (Linux/macOS/CI):
  `cargo test --manifest-path rust/calypso-argon2/Cargo.toml --locked`
  `python3 -m unittest discover -s .github/scripts/tests -v`

## Release
- Before any release, versioning, `FORK_CHANGELOG.md`, or `.fossify/release-marker.txt` work, read `.github/workflows/prepare-release-pr.yml` and `.github/workflows/release.yml` (versioning logic, 10x `VERSION_CODE` step, tag/marker checks).
- Default release flow is local: `prepare-release-pr.yml` needs unconfigured `APP_ID`/`APP_PRIVATE_KEY` secrets, so don't push a standalone `FORK_CHANGELOG.md` commit to trigger it. Put notes under `## [Unreleased]`, run `fork_changelog.py prepare --version X.Y.Z --code <next10> --repository akbudakanil/Calypso-Gallery`, write `changelogs/{<code..code+4>}.txt` via `fork_changelog.py format --format fastlane`, run `.github/scripts/tests`, commit as `chore(release): vX.Y.Z (<code>)`, and push to `main` (triggers `release.yml`).
- Every `VERSION_CODE` in `gradle.properties` needs `fastlane/metadata/android/en-US/changelogs/<VERSION_CODE>.txt` (≤ 500 chars), generated by `.github/scripts/fork_changelog.py`.
- Fastlane (all locales): `title.txt` ≤ 30, `short_description.txt` ≤ 80, `full_description.txt` ≤ 4000 chars.
- `APPLICATION_ID` = `com.calypso.gallery` (`gradle.properties`, `fastlane/Appfile`, manifest `<queries>`); Kotlin `namespace` (`APP_ID`) stays `org.fossify.gallery`.
- Never re-enable `INTERNET`/`ACCESS_NETWORK_STATE`, proprietary SDKs, or `dependenciesInfo { includeInApk = true }`. Keep `rust/calypso-argon2/Cargo.lock` committed and in sync with `Cargo.toml` (`--locked` offline builds).

## Commits
Conventional Commits: `<type>(<scope>): <imperative summary>`. Release PR (`prepare-release-pr.yml`, `ietf-tools/semver-action`) infers bump: `feat` → minor; `BREAKING CHANGE`/`!` → major; `fix`, `bugfix`, `perf`, `refactor`, `test(s)`, `chore` → patch; `docs`/`ci` for doc/workflow-only changes. Pick the accurate type.

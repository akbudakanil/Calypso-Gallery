# AI Usage Policy

Calypso Gallery is an independently maintained, privacy and security focused Android gallery with an encrypted vault (`FGVLTENC` v1), isolated native media decoding (`rust/calypso-media/`), Argon2id key derivation (`rust/calypso-argon2/`), and a companion desktop CLI (`tools/calypso-cli/`).

This document explains how AI tools are used during development, how code is reviewed and tested, and what is expected from contributors.

## 1. Scope and Transparency

AI coding assistants are used throughout development of this project, including:

- writing and refactoring Kotlin, Rust, Python, and XML code;
- writing and updating automated unit and integration tests;
- drafting and maintaining documentation and translation updates (alongside [translation-blind-tests/](translation-blind-tests/)).

AI is used as a development tool, not as an autonomous decision-maker. The maintainer remains responsible for architecture decisions, merged changes, and published releases.

## 2. Data Privacy

Real user data, personal media, vault archives, passwords, or private keys are never sent to AI tools. AI interactions are limited to source code, synthetic test fixtures, documentation, and technical specifications.

## 3. Verification and Testing

Because AI-generated code can introduce subtle edge-case bugs or unintended behavior, changes are verified through a combination of automated checks and device testing:

### Device and Emulator Matrix
- **Physical device:** Android 13 phone (ARM architecture) — used to verify real-world storage behavior, permissions, UI/UX, biometric/lock flows, and native library execution.
- **Virtual devices:** `x86_64` Android emulators — used to verify compatibility across Android 15 (API 35) and Android 17 (API 37).

### Automated Checks
- Android unit tests (`./gradlew testFossDebugUnitTest`) and static analysis (`detekt`, `lintFossDebug`).
- Desktop CLI unit tests (`unittest`) and syntax checks.
- Rust crate tests (`cargo test`) where applicable.

### Known Testing Limits
- **External storage and SD cards:** External drives and SD-card usage scenarios have **not** yet been tested on physical hardware. Potential edge cases in this area will be examined in future on-device testing; this is currently one of the parts of the project that needs the most review and scrutiny.
- **Other environments:** Not every Android version, OEM skin (e.g., vendor-specific background restrictions or scoped storage quirks), hardware architecture, or desktop OS environment can be tested on physical hardware by an individual maintainer.

Community bug reports and device-specific feedback are relied upon to catch issues outside the maintainer's test setup.

## 4. Non-Negotiable Project Rules

Regardless of whether a change is written manually or with AI assistance, it must uphold the core security and privacy guarantees of this repository (see [AGENTS.md](AGENTS.md) and [SECURITY.md](SECURITY.md) for details):

- Offline by design: `INTERNET` and `ACCESS_NETWORK_STATE` permissions, telemetry, ads, and proprietary SDKs must never be added.
- Vault cryptography and container compatibility (`FGVLTENC` v1, AES-256-GCM header, HKDF-SHA256, Tink `AES256_GCM_HKDF`, Argon2id) must not be silently weakened or changed without an explicit migration plan.
- Sensitive key material in memory must be zeroized appropriately (`ByteArray`/`CharArray` in `finally` blocks) and cryptographically secure randomness must use unseeded `SecureRandom`.
- Isolated media decoding boundaries (`:media_decoder` / `:vault_decoder`) and vault/public isolation policies must be preserved.
- Code must remain GPLv3-compatible with documented licenses for any dependency.

## 5. Contributors

Contributors may use AI tools when preparing pull requests, provided that:

1. **Disclosure:** Briefly mention substantial AI assistance in the pull request description.
2. **Understanding and testing:** You understand every line you submit and have built and tested the change locally.
3. **No unverified output:** Pull requests containing unreviewed, untested, or copy-pasted AI output that violates repository conventions may be closed without review.

Please report potential security vulnerabilities privately as described in [SECURITY.md](SECURITY.md) rather than opening public issues or pull requests.

## 6. Audit Status and Disclaimers

This project is maintained by an individual developer and has **not** undergone an independent third-party security audit. As noted in [README.md](README.md), Calypso Gallery is provided "as is" under the [GNU GPL v3](LICENSE). Always maintain independent backups of important media, vault archives, and keyfiles.

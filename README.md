<p align="center">
  <img src="docs/store-screenshots/out/github-banner.png" alt="Calypso Gallery — private, offline-first photo management" width="100%" />
</p>

# Calypso Gallery

A private, offline-first gallery with an encrypted vault and reference-based virtual albums.

## Why this fork

Calypso Gallery is an independently maintained fork of [Fossify Gallery](https://github.com/FossifyOrg/Gallery), based on upstream commit [`268836024`](https://github.com/FossifyOrg/Gallery/commit/2688360242468f1d591eddf23740c879616bb828) (`v1.14.2`, 07-11-2026). It keeps the familiar gallery experience while replacing the parts that matter for private, local-only use: network access is removed, media can be stored in a cryptographic vault, and albums can reference files without copying them.

The upstream project and its contributors retain their copyright in the inherited code. This is an unofficial fork and is not affiliated with, endorsed by, or supported by the Fossify organization. Version `1.0.0` is the first public release; it does not map one-to-one to any upstream version. Fork changes are recorded in [FORK_CHANGELOG.md](FORK_CHANGELOG.md), while [CHANGELOG.md](CHANGELOG.md) preserves the upstream-only release history. Thanks to the developers and contributors of the Fossify Gallery

## Highlights

- **Encrypted vault** — Tink streaming AEAD with Argon2id key derivation, biometric unlock, password changes, export/import and archive recovery.
- **Reference-based virtual albums** — group media by reference; no duplicate files and no extra storage. Albums backed by vault items stay hidden and encrypted.
- **Offline by design** — the `INTERNET` and `ACCESS_NETWORK_STATE` permissions are removed from the merged manifest. No cloud, no telemetry, no ads.
- **Resumable file operations** — copy, move, encrypt, decrypt and delete run as one tracked foreground operation with progress, staging, atomic replacement and recovery after interruption.
- **Smart conflict handling** — byte-by-byte comparison with side-by-side previews, plus automatic deduplication and album merge modes.
- **Local password strength** — an on-device estimator guides vault password creation; nothing is uploaded or sent anywhere.
- **Tablet-ready layouts** — responsive grids, large-screen dialogs and landscape corrections across the app.
- **Desktop tooling** — a companion CLI for Windows, macOS and Linux that encrypts media on the computer with your vault key and writes only ciphertext into a neutral `CLI` staging folder. The app imports that batch into the currently active vault (which may be at a custom path), merging albums and skipping identical files. Plaintext is never written to the phone's disk. As a special use case, the source can also be kept in RAM on a live OS such as Tails, leaving no unencrypted copy on any disk.

## How it differs from Fossify Gallery

| Area     | Calypso Gallery                                                                                                                                                                                                    |
| -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Network  | Network permissions removed; the app runs offline only                                                                                                                                                             |
| Storage  | Vault data under `Secrets`; automatic favorites and album backups in device storage                                                                                                                                |
| Albums   | Stable file identity survives folder renames and moves; hidden/public vault isolation                                                                                                                              |
| Security | Tink AEAD vault, Argon2id KDF, `FLAG_SECURE`, RAM zeroization, clipboard/overlay leak hardening, and configurable EXIF scrubbing on share (off by default; optionally GPS-only or all non-dimension tags; originals untouched) |

## Quick start

Requires Android 8.0 (API 26) or newer. Build the FOSS variant with:

```sh
./gradlew assembleFossRelease
```

Release builds use the application ID `com.calypso.gallery`; the Kotlin namespace stays `org.fossify.gallery` for compatibility with inherited sources. Debug builds use `com.calypso.gallery.debug`. See [tools/calypso-cli/README.md](tools/calypso-cli/README.md) for the desktop CLI.

## Documentation

**Start here for the desktop CLI workflow:** [Windows & Linux (EN)](docs/manuals/windows-linux/user-manual-EN.md) · [macOS (EN)](docs/manuals/macos/user-manual-EN.md) · [Windows & Linux (TR)](docs/manuals/windows-linux/kullanim-kilavuzu-TR.md) · [macOS (TR)](docs/manuals/macos/kullanim-kilavuzu-TR.md). Read the manual for your platform before starting.

- [DOCS.md](DOCS.md) — architecture, cryptography, vault design and user guide
- [PRIVACY.md](PRIVACY.md) — offline-only privacy policy (also bundled in-app under **About → Privacy policy**)
- [AI_POLICY.md](AI_POLICY.md) — AI usage policy, testing matrix, and known limits
- [FORK_CHANGELOG.md](FORK_CHANGELOG.md) — fork changes, grouped by release
- [CHANGELOG.md](CHANGELOG.md) — upstream Fossify Gallery release history
- [docs/adr](docs/adr) — architecture decision records
- [tools/calypso-cli/README.md](tools/calypso-cli/README.md) — command-line vault tooling

## Media codecs

All still-image decoding runs inside the `isolatedProcess="true"` `:media_decoder` / `:vault_decoder` services (see [ADR 0009](docs/adr/0009-isolated-media-decoding.md)); decrypted vault media is decoded only in the vault-isolated process, never in the main process that holds vault keys in RAM. Video decoding stays with the platform codec stack.

| Format | Engine previously bundled or provided by Android OS | Runs in | Upstream |
|---|---|---|---|
| JPEG | Android OS Skia (`libjpeg-turbo`), via `BitmapFactory`/`ImageDecoder` | isolated OS codec | [google/skia](https://github.com/google/skia) · [libjpeg-turbo/libjpeg-turbo](https://github.com/libjpeg-turbo/libjpeg-turbo) |
| PNG / APNG | [`png` 0.18.1](https://github.com/image-rs/image-png) (Rust, `fdeflate`); interlaced files over 32 MP defer to the isolated OS decoder | isolated Rust / isolated OS | [image-rs/image-png](https://github.com/image-rs/image-png) |
| WebP | [`image-webp` 0.2.5](https://github.com/image-rs/image-webp) (Rust, hybrid Option A: lossless always Rust, lossy up to 4 MP Rust, larger lossy defers to isolated OS `libwebp`; animated WebP is pure Rust) | isolated Rust / isolated OS | [image-rs/image-webp](https://github.com/image-rs/image-webp) |
| GIF | [`gif` 0.14.2](https://github.com/image-rs/image-gif) (Rust) | isolated Rust | [image-rs/image-gif](https://github.com/image-rs/image-gif) |
| AVIF | [`crabby-avif`](https://github.com/webmproject/CrabbyAvif) (Rust container/pixel conversion) with [`dav1d` 1.5.5](https://code.videolan.org/videolan/dav1d) (C AV1 decode, built from the pinned `third_party/dav1d` submodule via meson) | isolated Rust + bundled C decoder | [webmproject/CrabbyAvif](https://github.com/webmproject/CrabbyAvif) · [videolan/dav1d](https://code.videolan.org/videolan/dav1d) |
| JPEG XL | [`jxl` 0.8.0](https://github.com/libjxl/jxl-rs) (Rust, `jxl-rs`) | isolated Rust | [libjxl/jxl-rs](https://github.com/libjxl/jxl-rs) |
| HEIC / RAW / DNG | Android OS codecs (OEM-dependent) | isolated OS codec | — (OS-provided) |
| SVG | [`resvg` 0.51.0](https://github.com/linebender/resvg) (Rust; text and external resources disabled), **disabled by default** | isolated Rust when explicitly enabled | [linebender/resvg](https://github.com/linebender/resvg) |
| Video | [Media3 ExoPlayer 1.10.1](https://github.com/androidx/media) demuxers (pure Java) + Android `MediaCodec` | demuxing in-app, decoding in OS codec processes (`media.codec` / `mediaswcodec`) | [androidx/media](https://github.com/androidx/media) |

Bundled Rust decoders live in [`rust/calypso-media/`](rust/calypso-media/Cargo.toml) (`gif`, `png`, `image-webp`, `jxl`, `resvg`, `crabby-avif` with the meson-built `dav1d`, `jni-sys`); versions are pinned in its `Cargo.lock` and the `third_party/` submodules.

## Disclaimer and backups

Calypso Gallery is provided "as is", without warranty of any kind, under the terms of the [GNU GPL v3](LICENSE) (Sections 15 and 16). Because the app operates entirely offline and performs direct file operations (such as moving, deleting, scrubbing metadata, and encrypting media in a local vault), unexpected software bugs, device issues, or user error can result in permanent data loss. Always maintain independent backups of your important media, vault archives, and any keyfiles.

## License and attribution

Calypso Gallery is free and open source software licensed under the **GNU General Public License, version 3**. The full text is in [LICENSE](LICENSE) and bundled in the app under **About → Read the GNU GPL v3 license**. The complete corresponding source for every release is available in this repository and in the source archives attached to each release.

The upstream Fossify Gallery source remains available at [FossifyOrg/Gallery](https://github.com/FossifyOrg/Gallery). Bundled third-party components include Tink Java (Apache-2.0), RustCrypto Argon2 / zeroize / jni (Apache-2.0 or MIT), the media codecs listed above (Rust decoders under Apache-2.0/MIT or BSD-3-Clause as applicable), and Material Design Icons (Apache-2.0); the complete in-app list is under **About → Third-party licenses**, and the raw Tink attribution is in [app/src/main/res/raw/tink_license.txt](app/src/main/res/raw/tink_license.txt).

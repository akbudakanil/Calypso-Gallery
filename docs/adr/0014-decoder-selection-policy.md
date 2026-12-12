# ADR 0014: Per-Format Decoder Selection Policy (Platform-in-Isolation vs Bundled Rust)

- **Status:** Accepted
- **Date:** 2026-12-13
- **Relates to:** [ADR 0009](0009-isolated-media-decoding.md) (isolated decoding, HDR/WCG IPC design), [TODO.md](../../TODO.md) (*Isolated Media Decoding* — HDR decode-path asymmetry, PNG ICC regression, rav1d watch trigger)

## Summary

Calypso Gallery decodes media inside the isolated process (ADR 0009). Within that boundary, each format uses either the platform decoder (`BitmapFactory`/`ImageDecoder`/`BitmapRegionDecoder`) or a bundled Rust decoder in `rust/calypso-media/`. This ADR records the selection rule so future migrations are decided per format on evidence, not by analogy to another project's roadmap.

**The default is the platform decoder.** Isolation already confines a platform C/C++ decoder's crash/DoS surface; memory safety alone is therefore not a reason to migrate a format to Rust. Migration requires at least one concrete trigger (Section 2). Another project's decision — including Chromium's — is an input to evaluation, never the decision itself.

## 1. Context: Two Criteria That Must Not Be Confused

Two different questions are easy to conflate:

1. **"Can the platform do it here?"** — API coverage (format unsupported below a given API level), platform bugs in the isolated process, hardware acceleration, metadata fidelity (ICC profiles, gainmaps, EXIF orientation, region decoding), and patch flow (Mainline/OS updates vs bundled pinning).
2. **"What does Chromium (or another browser) do?"** — a valuable maturity/security reference, but Chromium's constraints differ from ours: it ships its own codec update channel, runs massive continuous fuzzing, and has no vault keys in process-adjacent memory. "Chromium moved JPEG decoding to Rust" (hypothetically) would tell us a Rust JPEG decoder has passed a high bar; it would not tell us migrating *our* JPEG path is net-positive, because our platform JPEG path (isolated, libjpeg-turbo) has no coverage gap and carries ICC/gainmap features a Rust JPEG decoder would have to re-implement.

Following Chromium's *evidence* is wise; copying Chromium's *conclusions* without re-deriving them under our constraints is not.

## 2. Decision Rule

Keep the platform decoder unless at least one trigger holds:

- **Coverage gap:** the platform cannot decode the format on part of the supported API range (e.g. AVIF below API 31, JPEG XL on most versions), or cannot decode it in the isolated process at all (observed `ImageDecoder` AVIF hangs → CrabbyAvif/dav1d).
- **Platform decoder is abandonware or repeatedly exploitable** and a mature, widely shipped Rust alternative exists (historical examples in this codebase: `libwebp` CVE-2023-4863 behind the old third-party WebP decoder; `giflib`).
- **Required behavior the platform path lacks:** e.g. animated-format sessions for GIF/APNG/aWebP, SVG rendering with external resources and text disabled (resvg).

Conversely, do **not** migrate when the platform path is mature, hardware-accelerated, and feature-complete for our purposes — even if a Rust alternative exists. JPEG, HEIF, and RAW are in this class and remain platform-decoded (Section 3).

When a Rust path is adopted for a format, its known fidelity gaps (8-bit SDR output, no gainmap transport) must be recorded in `TODO.md` at adoption time, not discovered later.

## 3. Current Per-Format Assignments

| Format | Decoder | Rationale |
|---|---|---|
| JPEG | Platform | Mature libjpeg-turbo/Skia; ICC, Ultra HDR gainmap, EXIF, region decode all native. No trigger. |
| HEIF/HEIC | Platform | Hardware decode, gainmap; no mature Rust HEIF exists. |
| RAW/DNG | Platform (preview) | No mature Rust RAW renderer; platform embedded preview is the accepted behavior (parity with upstream). |
| PNG/APNG | Rust | Uniform hardening + animated sessions. **Known regression:** ICC profiles not carried and 16-bit reduced to 8-bit — the one format where we display worse than upstream; hybrid ICC-carry fix tracked in TODO. |
| WebP (static/animated) | Rust | Platform/third-party history (CVE-2023-4863); format is SDR-only, so no fidelity loss. |
| AVIF | Rust (CrabbyAvif + dav1d) | Coverage below API 31 + platform hang in isolation. Gainmap gap tracked in TODO. |
| JPEG XL | Rust (jxl-rs) | No platform decoder on most API levels. HDR down-converted to SDR today (TODO). |
| GIF | Rust | `giflib` replacement; animated sessions. |
| SVG | Rust (resvg) | Sandboxable rendering with external resources/text off; stays default-off. |

## 4. Consequences

- New format support or decoder swaps must name their trigger from Section 2 in the commit/ADR update; "upstream/Chromium does it" alone is insufficient justification.
- Browser adoption of a Rust decoder (e.g. a future default Rust AV1 pixel decoder in Chromium/Firefox) reopens evaluation for that format — it does not pre-decide it. The rav1d watch trigger in `TODO.md` follows this rule.
- Fidelity gaps of Rust paths are first-class tracked work (PNG ICC first), not acceptable silent trade-offs.

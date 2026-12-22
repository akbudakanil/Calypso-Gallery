# ADR 0013: Media Metadata Sanitization Architecture and Properties Integration

- **Status:** Accepted (Phase 1 Implemented & Safety-Hardened) — O1 Option A, O2 Option A, O3 (XMP GPS stripping incl. UTF-16 + `lastModified` preserved in both modes), O4 Option A, Section 2.5 audit hardening, and Phase 1 safety hardening (R1–R6 + minimal orientation-only JPEG `APP1` EXIF wiping MakerNotes & embedded thumbnails) implemented
- **Date:** 2026-12-05
- **Scope:** Outgoing share sanitization (`ShareMetadataSanitizer`, `ImageContainerMetadataStripper`, `VideoMetadataSanitizer`, `ExifUtils`), media Properties UI (`PropertiesDialog` / `EncryptedPropertiesDialog`), and supported image/video format policies.
- **Relates to:** [ADR 0002](0002-operational-security-hardening.md) (operational security & trace hygiene), [ADR 0009](0009-isolated-media-decoding.md) (isolated media decoding), [DOCS.md](../../DOCS.md), [FORK_CHANGELOG.md](../../FORK_CHANGELOG.md) (`v1.1.1`), [TODO.md](../../TODO.md) (*Viewer & UI — Research video and other media metadata removal, then offer GPS-only and all-metadata options in Properties*)

## Summary

Calypso Gallery currently strips metadata from outgoing shared copies across **6 file extensions** — **4 image extensions** (`jpg`, `jpeg`, `png`, `webp`) and **2 video extensions** (`mp4`, `mov`) — while passing all other formats (`gif`, `heic`/`heif`, `avif`, `jxl`, `svg`, RAW, `mkv`, `webm`, `3gp`, `avi`, etc.) through unmodified. Sanitization is fail-closed for supported formats, preserves visual pixel data, color profiles, and display orientation, and never modifies the original file in the user's library.

This ADR serves two purposes:
1. **As-built documentation:** Records the exact behavior, supported formats, container-level mechanics, lifecycle guarantees, and edge cases of the existing share metadata sanitizer introduced in `v1.1.1`.
2. **Architecture & research for `TODO.md`:** Evaluates excluded media formats and defines the design and open decisions required to expose both **Remove GPS metadata** and **Comprehensive metadata removal** directly in **Properties** using the same canonical sanitization rules.

## 1. Context & Motivation

When sharing photos or videos from Calypso Gallery, users can configure **Settings → Secure sharing → Clear metadata before sharing** (`share_metadata_mode`) to **Off**, **Location only** (default), or **Comprehensive metadata**. However, in the **Properties** dialog:
- Plaintext media currently delegates to upstream `org.fossify.commons.dialogs.PropertiesDialog` (`fossify-commons:7.1.3`), which only exposes a legacy EXIF removal action (image-only, no GPS-only vs. all-metadata distinction, no PNG/WebP container chunk stripping, and no video support).
- Encrypted vault media uses `EncryptedPropertiesDialog` (`RenameEncryptedDialog.kt`), which is currently read-only.

Before unifying Properties with the share flow's metadata removal scope, the repository requires an authoritative record of what the share sanitizer actually strips per format, why certain formats are excluded, and how in-place Properties mutation differs from ephemeral share copies.

## 2. Current Architecture: Outgoing Share Metadata Sanitization (As-Built)

### 2.1 Configuration Modes & Entry Points

| Mode Constant | Value | Setting Label | Default |
| :--- | :--- | :--- | :--- |
| `SHARE_METADATA_MODE_OFF` | `0` | Off | No |
| `SHARE_METADATA_MODE_LOCATION` | `1` | Location only | **Yes** |
| `SHARE_METADATA_MODE_ALL` | `2` | Comprehensive metadata | No |

- **Config persistence:** `Config.shareMetadataMode` (`Config.kt`, `Constants.kt`), configured in `SettingsActivityVault.kt` (`setupShareMetadata()`).
- **Share entry points:** `Activity.sharePath`, `Activity.sharePaths`, `Activity.shareMediumPath`, and `Activity.shareMediaPaths` (`Activity.kt`) all execute on a background thread and route paths through `sanitizeForSharing()` → `ShareMetadataSanitizer.sanitizedPaths(context, paths)`.
- **Fail-closed behavior:** Inside `ShareMetadataSanitizer.sanitizeOne()`, any failure during container stripping, remuxing, EXIF rewriting, or MediaStore finalization deletes the partial MediaStore entry and throws `ShareMetadataSanitizationException`. `sanitizeForSharing()` catches this exception, shows `R.string.share_metadata_failed`, and returns `null` to abort the share intent rather than silently leaking unstripped media.

### 2.2 Supported vs. Pass-Through Formats

`ShareMetadataSanitizer` explicitly checks the lowercase file extension against two allowlists:
- `SANITIZABLE_IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")`
- `SANITIZABLE_VIDEO_EXTENSIONS = setOf("mp4", "mov")`

Any path starting with `content://` or `file://`, any non-file path, and any extension outside those 6 values is returned **unmodified** (pass-through).

### 2.3 Format-by-Format Stripping Pipeline

| Format | `Location only` (`MODE_LOCATION`) | `Comprehensive metadata` (`MODE_ALL`) | Preserved |
| :--- | :--- | :--- | :--- |
| **JPEG** (`.jpg`, `.jpeg`) | Raw byte copy + `ExifInterface` nullifies 32 `GPS*` tags. Filename: `<base>_<8hex>.jpg`. | **Pass 1 (`ImageContainerMetadataStripper`):** Drops `APP13` (`0xFFED`, IPTC/Photoshop IRB) and `COM` (`0xFFFE`, comments). **Pass 2 (`ExifInterface`):** Nullifies all 120 tags in `AllNonDimensionExifAttributes` (camera, lens, dates, serials, software, artist, copyright, 32 GPS tags, `TAG_XMP`, `TAG_INTEROPERABILITY_INDEX`). Filename: `<8hex>.jpg`. | Pixel/scan data (`SOS`..`EOI`), `APP0` (JFIF), `APP2` (ICC profile), image dimensions, `TAG_ORIENTATION`. |
| **PNG** (`.png`) | Raw byte copy + `ExifInterface` nullifies 32 `GPS*` tags in `eXIf` chunk. Filename: `<base>_<8hex>.png`. | **Pass 1 (`ImageContainerMetadataStripper`):** Drops `tEXt`, `iTXt` (including XMP XML), and `zTXt` text chunks. **Pass 2 (`ExifInterface`):** Nullifies all 120 `AllNonDimensionExifAttributes`. Filename: `<8hex>.png`. | `IHDR`, `IDAT`, `IEND`, `iCCP`, `sRGB`, `gAMA`, pixel data, dimensions, orientation. |
| **WebP** (`.webp`) | Raw byte copy + `ExifInterface` nullifies 32 `GPS*` tags in `EXIF` chunk. Filename: `<base>_<8hex>.webp`. | **Pass 1 (`ImageContainerMetadataStripper`):** Drops `EXIF` and `XMP ` RIFF chunks, clears `VP8X` `EXIF` (`0x08`) and `XMP` (`0x04`) flag bits, and updates the RIFF header size. **Pass 2 (`ExifInterface`):** Runs `stripExif()` on the published entry. Filename: `<8hex>.webp`. | `VP8`/`VP8L`/`ANIM`/`ALPH`/`ICCP` chunks, pixel data, color profile, `VP8X` non-metadata flags. |
| **MP4 / MOV** (`.mp4`, `.mov`) | **Full container remux** via `VideoMetadataSanitizer.remuxWithoutMetadata()` (`MediaExtractor` + `MediaMuxer` `MUXER_OUTPUT_MPEG_4`). Copies only `video/*` and `audio/*` tracks; drops `udta`/`meta` atoms (`©xyz` GPS, device model, creation date, vendor tags) and non-A/V tracks. Filename: `<base>_<8hex>.<ext>`. | **Identical remux** as `Location only`, plus anonymized filename `<8hex>.<ext>`. | Encoded video & audio samples (zero re-encoding), sync-frame flags, timestamps, and display rotation (`METADATA_KEY_VIDEO_ROTATION` → `muxer.setOrientationHint()`). |

### 2.4 MediaStore Staging, Visibility & Cleanup Lifecycle

1. **No intermediate app-cache copy:** Sanitized bytes are streamed directly into a public MediaStore entry under `Pictures/Calypso/Shared` (images) or `Movies/Calypso/Shared` (videos).
2. **Gallery invisibility:** Both directories receive a `.nomedia` marker (created directly or via `MediaStore.Files` fallback on API 29+) and are explicitly filtered out via `ShareMetadataSanitizer.isShareTempPath()` in `MainActivity`, `MediaFetcher`, `ContextFolderVisibility`, `ContextMediaCache`, and `PickDirectoryDialog`.
3. **Atomic publication (API 29+):** Entries are inserted with `IS_PENDING = 1` and flipped to `IS_PENDING = 0` only after container stripping / remuxing and EXIF cleanup succeed. A bare `content://media/...` URI (no query parameters, no `FileProvider` fallback) is handed to the share intent so messaging apps accept the URI and read the sanitized `DISPLAY_NAME`.
4. **Cleanup guarantees:** Every published URI is synchronously persisted to `SharedPreferences` (`share_metadata_sanitizer` → `pending_media_uris`, using `.commit()`), scheduled for deletion after `CLEANUP_DELAY_MS = 30 minutes`, and purged on next app start (`App.kt` → `ShareMetadataSanitizer.clearTemp(this)`), which also wipes legacy `images/share_clean` cache directories.

### 2.5 Audit Findings & Subtle Edge Cases in the Current Implementation

Inspecting the current codebase reveals five important behaviors that directly affect the Properties feature:

1. **Videos have no true "GPS-only" mode today:** `VideoMetadataSanitizer.remuxWithoutMetadata()` always rebuilds the container via `MediaMuxer`, stripping *all* container metadata (`©xyz`, creation date, camera model, encoder tags, chapters/timecode tracks) in both `SHARE_METADATA_MODE_LOCATION` and `SHARE_METADATA_MODE_ALL`. Only the filename differs between the two modes for `.mp4`/`.mov`.
2. **XMP GPS leakage in `Location only` mode:** `SHARE_METADATA_MODE_LOCATION` clears only the 32 `GPS*` EXIF attributes via `ExifInterface`. If an image stores GPS coordinates inside an XMP packet (`APP1` XMP in JPEG, `iTXt` in PNG, or `XMP ` in WebP), `Location only` does not parse or scrub XMP GPS fields.
3. **Residual JPEG metadata in `Comprehensive metadata` mode:** `AllNonDimensionExifAttributes` clears 120 standard EXIF tags + `TAG_XMP`, and `ImageContainerMetadataStripper` drops `APP13` and `COM`. However, `ExifInterface.saveAttributes()` can retain proprietary camera **MakerNotes**, embedded **EXIF thumbnails** (`ThumbnailImage`), or non-standard segments (`APP12` Ducky, `APP14` Adobe) inside JPEG files.
4. **`.mov` output container format:** `VideoMetadataSanitizer` remuxes `.mov` inputs using `MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4` while preserving the `.mov` extension and `video/quicktime` MIME type. While broadly playable (QuickTime and MP4 share ISO-BMFF ancestry), non-standard QuickTime codecs or PCM audio tracks unsupported by `MUXER_OUTPUT_MPEG_4` will fail remuxing and trigger the fail-closed abort.
5. **Redundant WebP Pass 2 & defensive catch:** On WebP in `MODE_ALL`, Pass 1 already removes the `EXIF` chunk, making Pass 2 (`stripExif()`) redundant. Separately, `Activity.kt`'s `sanitizeForSharing()` has a trailing `catch (_: Throwable) { paths }` after `catch (_: ShareMetadataSanitizationException)`; tightening this to fail closed for any unexpected error prevents accidental bypasses if an exception occurs outside `sanitizeOne()`.

## 3. Media Format Research: Excluded Formats & Expansion Feasibility

The table below evaluates all media formats commonly handled by Calypso Gallery (`minSdk = 26`, `targetSdk = 36`, `androidx.exifinterface`, Android `MediaExtractor`/`MediaMuxer`, and ADR 0009 isolated decoding constraints):

| Format(s) | Typical Metadata Carried | Current Support | Why Excluded / Technical Constraints | Lossless Removal Feasibility |
| :--- | :--- | :--- | :--- | :--- |
| **JPEG** (`.jpg`, `.jpeg`) | EXIF, GPS, XMP (`APP1`), IPTC (`APP13`), Comments (`COM`), MakerNotes, EXIF thumbnail | **Supported** (GPS & All) | — | Already implemented (can harden MakerNotes/embedded thumbnail/XMP GPS). |
| **PNG** (`.png`) | `eXIf`, `tEXt`, `iTXt` (XMP), `zTXt`, `tIME` | **Supported** (GPS & All) | `tIME` chunk is not currently in `PNG_STRIPPED_CHUNKS`. | Already implemented (trivial to add `tIME` in All mode). |
| **WebP** (`.webp`) | `EXIF`, `XMP ` RIFF chunks (`VP8X` flags) | **Supported** (GPS & All) | — | Already implemented (works for static and animated WebP without touching `ANIM`/`ANMF`). |
| **MP4 / MOV** (`.mp4`, `.mov`) | `moov/udta`, `moov/meta`, `©xyz` GPS, `com.apple.quicktime.location.ISO6709`, creation time, device/software, non-A/V tracks | **Supported** (All-container remux) | `MediaMuxer` cannot selectively strip GPS while keeping other atoms. | Remuxing works for All; true GPS-only requires a dedicated ISO-BMFF box parser/patcher. |
| **GIF** (`.gif`) | Comment Extension (`0x21 0xFE`), Application Extension (`0x21 0xFF`, e.g., `XMP DataXMP`). **No EXIF/GPS standard.** | **Excluded** | Historically excluded to avoid corrupting multi-frame animated GIF sub-blocks and LZW streams; rarely carries GPS. | **Medium-Low effort:** Pure-Kotlin block scanner can drop `0x21 0xFE` comments and `XMP DataXMP` application extensions while preserving `NETSCAPE2.0` looping and all image/GCE blocks. |
| **HEIC / HEIF** (`.heic`, `.heif`) | ISO-BMFF `meta` box (`Exif` item, `mime` XMP item) | **Excluded** | AndroidX `ExifInterface.saveAttributes()` is **read-only** for HEIF (throws `UnsupportedOperationException`). Re-encoding via `Bitmap` degrades quality and drops HDR/gainmaps. | **High effort:** Requires an ISO-BMFF `meta`/`iinf`/`iloc`/`iref` box rewriter to unlink/zero `Exif` and `XMP` items without breaking tile grids or `iloc` offsets. |
| **AVIF** (`.avif`) | ISO-BMFF `meta` box (`Exif`, XMP) | **Excluded** | Same ISO-BMFF `meta` structure as HEIF; `ExifInterface` cannot write AVIF. | **High effort:** Same ISO-BMFF `meta` rewriter as HEIC/HEIF. |
| **JPEG XL** (`.jxl`) | Bare codestream (no metadata) or ISO-BMFF container (`Exif`, `xml ` boxes) | **Excluded** | `ExifInterface` does not write JXL. | **Medium effort:** Container-wrapped `.jxl` uses top-level boxes (`Exif`, `xml `) that are simpler to strip than HEIF `iloc` tables. |
| **RAW** (`.dng`, `.cr2`, `.nef`, `.arw`, `.orf`, `.rw2`) | TIFF/IFD tags (EXIF, GPS, MakerNotes, color matrices, CFA/opcode calibration data) | **Excluded** | `ExifInterface` is read-only for RAW; mutating TIFF IFDs risks corrupting camera sensor/demosaicing metadata required to render the image. | **Not recommended:** Should remain permanently excluded to prevent irreversible photo corruption. |
| **SVG** (`.svg`) | XML `<metadata>`, `<title>`, `<desc>`, XML comments | **Excluded** | Vector XML document (gated behind ADR 0009 fail-closed toggle); no binary EXIF/GPS model. | **Out of scope** for EXIF/media metadata sanitization. |
| **3GP / M4V** (`.3gp`, `.m4v`) | ISO-BMFF `udta`/`meta` atoms (same family as MP4) | **Excluded** | Not in `SANITIZABLE_VIDEO_EXTENSIONS`. | **Low effort:** Compatible with `VideoMetadataSanitizer` (`MUXER_OUTPUT_MPEG_4`) for H.264/HEVC/AAC tracks. |
| **WebM** (`.webm`) | Matroska/EBML `Info` (`MuxingApp`, `WritingApp`, `DateUTC`) and `Tags` | **Excluded** | `MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM` only supports VP8/VP9 + Vorbis/Opus (not AV1 in older APIs). | **Medium effort:** Possible via `MUXER_OUTPUT_WEBM` with strict codec allowlist checks. |
| **MKV / AVI** (`.mkv`, `.avi`) | Matroska `Tags`/`Info` or RIFF `INFO` chunks | **Excluded** | Android `MediaMuxer` does not support MKV or AVI output containers. | **High effort / Out of scope** without a custom muxer or native dependency. |

## 4. Target Architecture: Unifying Share and Properties Metadata Removal

### 4.1 Core Engine Separation (`MediaMetadataSanitizer`)

Currently, `ShareMetadataSanitizer` couples **metadata stripping logic** with **ephemeral MediaStore share staging** (`Pictures/Calypso/Shared`, `.nomedia`, filename anonymization, 30-minute cleanup). To guarantee identical removal scope across both flows without duplicating code:

1. Extract a reusable, storage-agnostic engine (e.g., `MediaMetadataSanitizer`) that accepts `(source: File, destination: OutputStream / ParcelFileDescriptor, extension: String, scope: MetadataRemovalScope)` where `MetadataRemovalScope` is `{ LOCATION_ONLY, ALL_METADATA }`.
2. Keep `ShareMetadataSanitizer` as a thin orchestrator over `MediaMetadataSanitizer` that handles MediaStore `IS_PENDING` staging, filename anonymization (in `ALL_METADATA` mode), `.nomedia`, and timed cleanup.
3. Introduce an **in-place mutation orchestrator** (e.g., `InPlaceMetadataSanitizer`) for **Properties** that:
   - **Never anonymizes or changes the filename.**
   - Writes the sanitized output to a sibling/app-private temporary file first, verifies non-zero size and successful completion, and only then replaces the original file atomically (via `rename` / `FileOutputStream` / `ContentResolver.openOutputStream` / Android 11+ `MediaStore.createWriteRequest` or SAF `DocumentFile` when required).
   - Preserves or intentionally updates filesystem `lastModified` according to scope (in **Remove GPS metadata**, preserve `lastModified` and `dateTaken` so gallery chronological sorting does not jump; in **Comprehensive metadata removal**, decide whether `lastModified` is preserved or reset — see `O3`).
   - Triggers a MediaStore rescan (`MediaScannerConnection` / `DateTakensDao` refresh) and invalidates cached metadata (`IsolatedMetadataCache`) so Properties and the viewer immediately reflect the stripped state.

### 4.2 Properties UI Integration

Because `org.fossify.commons.dialogs.PropertiesDialog` is an external library class (`fossify-commons:7.1.3`), Calypso Gallery cannot add custom dual-mode metadata actions inside it directly. To support **Remove GPS metadata** and **Comprehensive metadata removal** for both single and multi-file selections:
- Introduce a Calypso-owned `MediaPropertiesDialog` (wrapping or replacing the upstream dialog layout for media items in `ViewPagerActivity`, `PhotoVideoActivity`, and `MediaAdapter`) that:
  - Inspects whether the selected file(s) fall within the supported format set.
  - Exposes two explicit actions (or a single **"Remove metadata"** action opening a 2-option choice dialog):
    1. **Remove GPS metadata** — removes location coordinates only, preserving capture date, camera info, and orientation.
    2. **Comprehensive metadata removal** — removes standard EXIF, container text/IPTC/XMP/comment segments, and standard video container metadata while preserving pixel quality, color profiles, and orientation.
  - Requires an explicit confirmation warning that the change modifies the original file in place and cannot be undone.
  - Shows a progress indicator for videos or multi-file batches (never blocking the main thread) and reports per-file failures cleanly without leaving corrupted originals.

## 5. Finalized Decisions (Phase 1)

The following four architectural decisions have been finalized and implemented in Phase 1 (alongside all Section 2.5 audit hardening items and Phase 1 safety hardening R1–R6: PNG `tIME` stripping, minimal orientation-only JPEG `APP1` EXIF in `ALL_METADATA` wiping 100% of MakerNotes and embedded EXIF thumbnails, JPEG `APP1` XMP + `APP12` stripping while keeping `APP0`/`APP2`/`APP14`, UTF-16BE/LE XMP GPS detection, two-pass file-backed streaming WebP stripping, backup-restored direct-FS replacement + scoped write byte-count verification, Android 11+ `updateSDK30Uris` write-consent flow, startup staging cleanup, and fail-closed `Throwable` handling in `Activity.kt`'s `sanitizeForSharing()`):

### O1 — Video "Remove GPS metadata" Behavior in Properties (and Share) — **Selected: Option A**

Because `MediaMuxer` strips *all* container metadata atoms on remux, offering a separate **Remove GPS metadata** button on `.mp4`/`.mov` files without selective atom editing would silently strip creation dates, device info, and chapters.

- **Option A (Recommended for Phase 1) — Honest Scope Separation:**
  - For `.mp4`/`.mov` videos in Properties, expose **Comprehensive metadata removal** (powered by `VideoMetadataSanitizer`), and either hide **Remove GPS metadata** or clearly inform the user that video sanitization removes standard container metadata (location, device, and creation tags) via lossless remuxing.
  - **Pros:** Zero risk of corrupting complex MP4/MOV atom trees (`stco`/`co64` chunk offset tables); fast to ship; completely transparent to the user.
  - **Cons:** Users cannot strip only GPS from a video while keeping its internal creation date atom.
- **Option B — Pure-Kotlin ISO-BMFF GPS Atom Patcher:**
  - Implement a targeted MP4/MOV box parser that locates `©xyz`, `loci`, and `com.apple.quicktime.location.ISO6709` inside `moov/udta` and `moov/meta` and replaces their payloads with `free` boxes of identical byte length (avoiding `stco`/`co64` offset shifts).
  - **Pros:** True GPS-only removal for MP4/MOV while preserving creation date, device tags, and chapters; also upgrades `SHARE_METADATA_MODE_LOCATION` for videos.
  - **Cons:** Higher implementation and device-testing effort across OEM camera atom layouts (Samsung, Pixel, iPhone MOV).

### O2 — Supported Format Scope for Phase 1 vs. Phase 2 — **Selected: Option A**

- **Option A (Recommended for Phase 1) — Exact Parity with Current Share Flow (`jpg`, `jpeg`, `png`, `webp`, `mp4`, `mov`):**
  - Ship Properties support for the exact 6 extensions currently supported by `ShareMetadataSanitizer`, plus optional `tIME` stripping for PNG in `Comprehensive metadata` mode.
  - **Pros:** 100% parity with `TODO.md`'s stated goal; minimal regression surface.
- **Option B — Add Low-Risk Formats (`gif`, `3gp`, `m4v`, `webm`):**
  - Add a pure-Kotlin GIF block stripper (Comment `0x21 0xFE` + `XMP DataXMP` Application Extension) and extend `VideoMetadataSanitizer` to `.3gp`/`.m4v` (and `.webm` with VP8/VP9+Vorbis/Opus validation).
  - **Pros:** Closes the most common user-noticed gaps without introducing native libraries.
- **Option C — Full Modern Container Support (`heic`, `heif`, `avif`, `jxl`):**
  - Build a pure-Kotlin ISO-BMFF `meta` box rewriter for HEIC/HEIF/AVIF and box stripper for JXL.
  - **Pros:** Covers modern iPhone/Android HEIC camera photos.
  - **Cons:** High complexity (`iloc` offset recalculation and multi-item grid safety); best deferred to a dedicated follow-up ADR.

### O3 — Hardening `Location only` (XMP GPS) & `lastModified` Handling in Properties — **Selected: XMP GPS Stripping + Option B (`lastModified` Preserved in Both Modes)**

- **XMP GPS in `Location only` (Implemented):** Both outgoing Share and in-place Properties use `ContainerStripMode.LOCATION_ONLY_XMP`, which drops `APP1` XMP (JPEG), `iTXt` `XML:com.adobe.xmp` (PNG, including bounded zlib decompression with fail-closed fallback on unreadable compressed XMP), and `XMP ` + `VP8X_XMP_FLAG` (WebP) whenever GPS markers are present, while preserving non-GPS XMP.
- **Filesystem `lastModified` in Properties (Implemented — Option B):** `InPlaceMetadataSanitizer` preserves filesystem `lastModified` in **both** `Remove GPS metadata` and **Comprehensive metadata removal** so gallery chronological sorting never unexpectedly jumps, while invalidating `IsolatedMetadataCache` and clearing `dateTakensDB` in `ALL_METADATA` mode.

### O4 — Encrypted Vault (`EncryptedPropertiesDialog`) Support — **Selected: Option A (Phase 1 Plaintext First)**

- **Option A (Selected & Implemented for Phase 1) — Plaintext Media First:**
  - Plaintext media Properties (`MediaPropertiesDialog`) exposes **Remove GPS metadata** and **Comprehensive metadata removal**; `EncryptedPropertiesDialog` remains untouched and read-only in Phase 1.
- **Option B (Deferred to Phase 2 — Zero-Plaintext-on-Disk Invariant):**
  - Any future Phase 2 vault metadata removal **MUST** uphold Calypso Gallery's **zero-plaintext-on-disk invariant**: decrypted vault media MUST NEVER be written to disk in plaintext (including app-private cache/temp files).
  - **Images:** Decrypt and strip container/EXIF metadata purely in RAM via in-memory stream / `ByteArray` processing before re-encrypting directly into `VaultContainerWriter` with a fresh `DEK`, zeroizing buffers in `finally`.
  - **Videos:** Must use a RAM-backed `MediaDataSource` paired with a RAM-backed `memfd` (`Os.memfd_create`) or a pure-Kotlin streaming/in-place ISO-BMFF rewriter so that decrypted video bytes never touch persistent storage.

## 6. Verification & Testing Plan

Once the open decisions in Section 5 are finalized and implemented, verification should include:
1. **Unit tests (`ImageContainerMetadataStripperTest`, `MediaMetadataSanitizerTest`):**
   - Verify JPEG (`APP13`, `COM`, 32 GPS vs. 120 EXIF tags, `TAG_ORIENTATION` preserved, ICC preserved), PNG (`tEXt`, `iTXt`, `zTXt`, `eXIf`, `iCCP`/`sRGB` preserved), and WebP (`EXIF`, `XMP `, `VP8X` flags, RIFF size recalculation, animated `ANIM`/`ANMF` intact).
   - Verify no regression in `ShareMetadataPolicyTest` (3 modes, fail-closed abort, `.nomedia`, 30-minute + startup cleanup, filename anonymization restricted strictly to Share).
2. **Instrumented / Device tests (API 26–36):**
   - Verify in-place Properties mutation on JPEG, PNG, WebP, MP4, and MOV under both `MANAGE_EXTERNAL_STORAGE` and Scoped Storage (`MediaStore.createWriteRequest` / SAF).
   - Verify atomic rollback: simulate an I/O failure mid-write and assert the original file remains byte-for-byte intact.
   - Verify rotated portrait photos (EXIF `Orientation = 6/8`) and rotated videos (`METADATA_KEY_VIDEO_ROTATION = 90/270`) remain upright after stripping.
   - Verify MediaStore and `IsolatedMetadataCache` refresh so Properties immediately reflects removed GPS/EXIF fields.

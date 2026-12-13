mod animated_session;
mod avif_decoders;
mod gif_session;
mod jni_bridge;
mod pixel_ops;
mod png_webp_decoders;
mod static_decoders;

pub(crate) const FORMAT_PNG: i32 = 2;
pub(crate) const FORMAT_WEBP: i32 = 3;
pub(crate) const FORMAT_GIF: i32 = 4;
pub(crate) const FORMAT_JXL: i32 = 5;
pub(crate) const FORMAT_SVG: i32 = 6;
pub(crate) const FORMAT_AVIF: i32 = 7;

pub(crate) const MAX_SOURCE_DIMENSION: u32 = 65_536;
pub(crate) const MAX_SOURCE_PIXELS: u64 = 300_000_000;
pub(crate) const MAX_JXL_SOURCE_PIXELS: u64 = 33_554_432;
pub(crate) const MAX_RUST_PNG_PIXELS: u64 = 33_554_432;
pub(crate) const MAX_RUST_LOSSY_WEBP_PIXELS: u64 = 4_000_000;
pub(crate) const MAX_SVG_DIMENSION: u32 = 2048;
pub(crate) const MAX_AVIF_SOURCE_PIXELS: u64 = 33_554_432;
pub(crate) const MAX_OUTPUT_DIMENSION: u32 = 4096;
pub(crate) const MAX_OUTPUT_PIXELS: u64 = 16_777_216;
pub(crate) const MAX_GIF_DIMENSION: u32 = 2048;
pub(crate) const MAX_GIF_PIXELS: u64 = 4_194_304;
pub(crate) const MAX_GIF_FRAMES: usize = 4096;
pub(crate) const MAX_DECODE_ALLOC_BYTES: usize = 128 * 1024 * 1024;

#[derive(Debug)]
pub(crate) enum MediaError {
    InvalidInput,
    UnsupportedFormat,
    TooLarge,
    OutOfMemory,
    DecodeFailed,
    DeferToPlatform,
}

pub(crate) struct DecodedRgba {
    pub width: u32,
    pub height: u32,
    pub rgba: Vec<u8>,
}

pub(crate) fn try_alloc_zeroed(len: usize) -> Result<Vec<u8>, MediaError> {
    if len > MAX_DECODE_ALLOC_BYTES {
        return Err(MediaError::TooLarge);
    }
    let mut buf = Vec::new();
    if buf.try_reserve_exact(len).is_err() {
        return Err(MediaError::OutOfMemory);
    }
    buf.resize(len, 0u8);
    Ok(buf)
}

pub(crate) fn validate_source_dimensions(width: u32, height: u32) -> Result<(), MediaError> {
    if width == 0 || height == 0 || width > MAX_SOURCE_DIMENSION || height > MAX_SOURCE_DIMENSION {
        return Err(MediaError::TooLarge);
    }
    let pixels = u64::from(width) * u64::from(height);
    if pixels > MAX_SOURCE_PIXELS {
        return Err(MediaError::TooLarge);
    }
    Ok(())
}

pub(crate) fn validate_jxl_source_dimensions(width: u32, height: u32) -> Result<(), MediaError> {
    validate_source_dimensions(width, height)?;
    let pixels = u64::from(width) * u64::from(height);
    if pixels > MAX_JXL_SOURCE_PIXELS {
        return Err(MediaError::TooLarge);
    }
    Ok(())
}

pub(crate) fn compute_target_dimensions(
    src_w: u32,
    src_h: u32,
    req_w: u32,
    req_h: u32,
    max_dim: u32,
    max_pixels: u64,
) -> Result<(u32, u32), MediaError> {
    pixel_ops::compute_target_dimensions_ex(
        src_w,
        src_h,
        req_w,
        req_h,
        pixel_ops::SCALE_MODE_FIT_INSIDE,
        max_dim,
        max_pixels,
    )
}

pub(crate) fn premultiply_rgba_in_place(rgba: &mut [u8]) {
    for px in rgba.chunks_exact_mut(4) {
        let a = px[3];
        if a == 255 {
            continue;
        }
        if a == 0 {
            px[0] = 0;
            px[1] = 0;
            px[2] = 0;
            continue;
        }
        let a16 = u16::from(a);
        px[0] = ((u16::from(px[0]) * a16 + 127) / 255) as u8;
        px[1] = ((u16::from(px[1]) * a16 + 127) / 255) as u8;
        px[2] = ((u16::from(px[2]) * a16 + 127) / 255) as u8;
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    const SAMPLE_GIF_1X1: &[u8] = &[
        b'G', b'I', b'F', b'8', b'9', b'a', 0x01, 0x00, 0x01, 0x00, 0x80, 0x00, 0x00, 0xFF, 0x00,
        0x00, 0x00, 0x00, 0x00, 0x21, 0xF9, 0x04, 0x00, 0x05, 0x00, 0x00, 0x00, 0x2C, 0x00, 0x00,
        0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x02, 0x02, 0x44, 0x01, 0x00, 0x3B,
    ];

    #[test]
    fn dimension_validation_enforces_decompression_bomb_caps() {
        assert!(validate_source_dimensions(0, 10).is_err());
        assert!(validate_source_dimensions(65_537, 10).is_err());
        assert!(validate_source_dimensions(20_000, 20_000).is_err());
        assert!(validate_source_dimensions(4096, 4096).is_ok());

        let scaled = compute_target_dimensions(8000, 4000, 1000, 1000, 4096, 16_777_216).unwrap();
        assert_eq!(scaled, (1000, 500));
    }

    #[test]
    fn premultiply_scales_rgb_by_alpha() {
        let mut px = [200u8, 100, 50, 128, 200, 100, 50, 0, 200, 100, 50, 255];
        premultiply_rgba_in_place(&mut px);
        assert_eq!(&px[0..4], &[100, 50, 25, 128]);
        assert_eq!(&px[4..8], &[0, 0, 0, 0]);
        assert_eq!(&px[8..12], &[200, 100, 50, 255]);
    }

    #[test]
    fn downscale_reduces_4x4_to_2x2() {
        let src = vec![255u8; 4 * 4 * 4];
        let dst = pixel_ops::downscale_rgba_fast(&src, 4, 4, 2, 2).unwrap();
        assert_eq!(dst.len(), 2 * 2 * 4);
        assert!(dst.iter().all(|&b| b == 255));
    }

    #[test]
    fn fill_min_side_keeps_portrait_thumbnail_sharp() {
        let scaled = pixel_ops::compute_target_dimensions_ex(
            1080,
            2400,
            360,
            360,
            pixel_ops::SCALE_MODE_FILL_MIN_SIDE,
            MAX_OUTPUT_DIMENSION,
            MAX_OUTPUT_PIXELS,
        )
        .unwrap();
        assert_eq!(scaled, (360, 800));
    }

    #[test]
    fn exif_orientation_transforms_pixels_and_dimensions() {
        let px = vec![
            1, 0, 0, 255, // (0,0)
            2, 0, 0, 255, // (1,0)
            3, 0, 0, 255, // (0,1)
            4, 0, 0, 255, // (1,1)
            5, 0, 0, 255, // (0,2)
            6, 0, 0, 255, // (1,2)
        ];
        let (rot90, rw, rh) =
            pixel_ops::apply_exif_orientation_rgba(px.clone(), 2, 3, pixel_ops::EXIF_ROTATE_90)
                .unwrap();
        assert_eq!((rw, rh), (3, 2));
        // Row 0: (0,2)=5, (0,1)=3, (0,0)=1
        assert_eq!(rot90[0], 5);
        assert_eq!(rot90[4], 3);
        assert_eq!(rot90[8], 1);

        let (rot180, w180, h180) =
            pixel_ops::apply_exif_orientation_rgba(px.clone(), 2, 3, pixel_ops::EXIF_ROTATE_180)
                .unwrap();
        assert_eq!((w180, h180), (2, 3));
        assert_eq!(rot180[0], 6);

        let (flipped, fw, fh) =
            pixel_ops::apply_exif_orientation_rgba(px, 2, 3, pixel_ops::EXIF_FLIP_H).unwrap();
        assert_eq!((fw, fh), (2, 3));
        assert_eq!(flipped[0], 2);
        assert_eq!(flipped[4], 1);
    }

    #[test]
    fn fast_box_downscale_reduces_16x16_to_4x4() {
        let src = vec![180u8; 16 * 16 * 4];
        let dst = pixel_ops::downscale_rgba_fast(&src, 16, 16, 4, 4).unwrap();
        assert_eq!(dst.len(), 4 * 4 * 4);
        assert!(dst.iter().all(|&b| b == 180));
    }

    #[test]
    fn decode_static_ex_and_gif_session_round_trip_work() {
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_GIF, SAMPLE_GIF_1X1).unwrap(),
            (1, 1)
        );
        let first_frame = static_decoders::decode_static_ex(
            FORMAT_GIF,
            SAMPLE_GIF_1X1,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((first_frame.width, first_frame.height), (1, 1));
        assert_eq!((first_frame.src_width, first_frame.src_height), (1, 1));
        assert_eq!(first_frame.rgba, vec![255, 0, 0, 255]);

        let open = gif_session::open_session(SAMPLE_GIF_1X1.to_vec(), 0, 0).unwrap();
        assert_eq!((open.width, open.height, open.frame_count), (1, 1, 1));
        let frame = gif_session::render_frame(open.handle, 0).unwrap();
        assert_eq!(frame.duration_ms, 50);
        assert_eq!(frame.rgba, vec![255, 0, 0, 255]);

        let mut buf = vec![0u8; 4];
        let delay = gif_session::render_frame_into(open.handle, 0, &mut buf).unwrap();
        assert_eq!(delay, 50);
        assert_eq!(buf, vec![255, 0, 0, 255]);
        gif_session::close_session(open.handle);
    }

    #[test]
    fn png_and_lossless_webp_probe_and_decode_work() {
        let mut png_bytes = Vec::new();
        {
            let mut encoder = png::Encoder::new(&mut png_bytes, 1, 1);
            encoder.set_color(png::ColorType::Rgba);
            encoder.set_depth(png::BitDepth::Eight);
            let mut writer = encoder.write_header().unwrap();
            writer.write_image_data(&[10, 20, 30, 255]).unwrap();
        }
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_PNG, &png_bytes).unwrap(),
            (1, 1)
        );
        let decoded_png = static_decoders::decode_static_ex(
            FORMAT_PNG,
            &png_bytes,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded_png.width, decoded_png.height), (1, 1));
        assert_eq!(decoded_png.rgba, vec![10, 20, 30, 255]);

        let mut webp_bytes = Vec::new();
        {
            let encoder = image_webp::WebPEncoder::new(&mut webp_bytes);
            encoder
                .encode(&[40, 50, 60, 255], 1, 1, image_webp::ColorType::Rgba8)
                .unwrap();
        }
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_WEBP, &webp_bytes).unwrap(),
            (1, 1)
        );
        let decoded_webp = static_decoders::decode_static_ex(
            FORMAT_WEBP,
            &webp_bytes,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded_webp.width, decoded_webp.height), (1, 1));
        assert_eq!(decoded_webp.rgba, vec![40, 50, 60, 255]);
    }

    #[test]
    fn corrupt_webp_hard_fails_and_jxl_enforces_32mp_cap() {
        let corrupt_vp8l = b"RIFF\x18\x00\x00\x00WEBPVP8L\x0c\x00\x00\x00\x00\x00\x00\x00\x00\x00\x00\x00";
        let err = static_decoders::decode_static_ex(
            FORMAT_WEBP,
            corrupt_vp8l,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        );
        assert!(matches!(err, Err(MediaError::DecodeFailed)));

        assert!(validate_jxl_source_dimensions(4096, 4096).is_ok());
        assert!(matches!(
            validate_jxl_source_dimensions(8000, 8000),
            Err(MediaError::TooLarge)
        ));
    }

    #[test]
    fn jxl_probe_and_decode_work() {
        // 3x3 sRGB lossless samples from the jxl-rs test corpus. First pixel is
        // solid red; the alpha variant stores alpha=128, which finish_rgba
        // premultiplies to [128, 0, 0, 128].
        const SAMPLE_JXL_3X3: &[u8] = &[
            0xFF, 0x0A, 0x10, 0x10, 0x10, 0x50, 0xB9, 0xB7, 0x8A, 0x22, 0x08, 0x04, 0x01, 0x00,
            0xC8, 0x00, 0x4B, 0x18, 0x8B, 0x15, 0x52, 0x6C, 0x00, 0xFC, 0xE7, 0xED, 0x42, 0xD3,
            0x04, 0x84, 0x17, 0x08, 0x82, 0x9D, 0xB3, 0x7D, 0x13, 0x1D, 0x60, 0xE8, 0x7E, 0x7D,
            0xEC, 0x06, 0xE8, 0xD1, 0x73, 0x7C, 0xD6, 0xB7, 0xDE, 0xBF, 0x4B, 0xA8, 0xE0, 0x20,
            0x37, 0xFD, 0x9F, 0xD1, 0xEF, 0x19, 0x4C, 0xA4, 0x52, 0x00,
        ];
        const SAMPLE_JXL_3X3_ALPHA: &[u8] = &[
            0xFF, 0x0A, 0x10, 0x10, 0xB0, 0xA0, 0x72, 0x6F, 0x15, 0x45, 0x08, 0x10, 0x10, 0x00,
            0xC8, 0x00, 0x4B, 0x18, 0x8B, 0x15, 0x0A, 0x25, 0x82, 0xEC, 0x76, 0x40, 0xF9, 0x96,
            0x6D, 0xE9, 0x00, 0x43, 0xF9, 0xD7, 0x2F, 0xE6, 0x56, 0x40, 0x2A, 0x35, 0x1B, 0x3E,
            0xED, 0x8F, 0x3E, 0xBF, 0x28, 0x4A, 0x29, 0x4E, 0x60, 0x9F, 0xFA, 0xBF, 0x8C, 0xFA,
            0x25, 0x2F, 0x5E, 0x4B, 0x9C, 0x98, 0x08, 0x00, 0x00, 0x00,
        ];
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_JXL, SAMPLE_JXL_3X3).unwrap(),
            (3, 3)
        );
        let decoded = static_decoders::decode_static_ex(
            FORMAT_JXL,
            SAMPLE_JXL_3X3,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded.width, decoded.height), (3, 3));
        assert_eq!(&decoded.rgba[..4], &[255, 0, 0, 255]);

        let decoded_alpha = static_decoders::decode_static_ex(
            FORMAT_JXL,
            SAMPLE_JXL_3X3_ALPHA,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!(&decoded_alpha.rgba[..4], &[128, 0, 0, 128]);

        let truncated = &SAMPLE_JXL_3X3[..10];
        assert!(matches!(
            static_decoders::decode_static_ex(
                FORMAT_JXL,
                truncated,
                0,
                0,
                pixel_ops::EXIF_NORMAL,
                pixel_ops::SCALE_MODE_FIT_INSIDE,
            ),
            Err(MediaError::DecodeFailed)
        ));
    }

    #[test]
    fn svg_probe_and_decode_work_and_external_refs_are_ignored() {
        const SAMPLE_SVG: &[u8] = b"<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"4\" height=\"4\"><rect width=\"4\" height=\"4\" fill=\"#ff0000\"/></svg>";
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_SVG, SAMPLE_SVG).unwrap(),
            (4, 4)
        );
        let decoded = static_decoders::decode_static_ex(
            FORMAT_SVG,
            SAMPLE_SVG,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded.width, decoded.height), (4, 4));
        assert_eq!(&decoded.rgba[..4], &[255, 0, 0, 255]);

        // External image hrefs must never touch the filesystem: the image is
        // dropped and the rest of the document still renders.
        const SAMPLE_SVG_EXTERNAL: &[u8] = b"<svg xmlns=\"http://www.w3.org/2000/svg\" xmlns:xlink=\"http://www.w3.org/1999/xlink\" width=\"4\" height=\"4\"><rect width=\"4\" height=\"4\" fill=\"#ff0000\"/><image xlink:href=\"/etc/passwd\" width=\"4\" height=\"4\"/></svg>";
        let decoded_external = static_decoders::decode_static_ex(
            FORMAT_SVG,
            SAMPLE_SVG_EXTERNAL,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!(&decoded_external.rgba[..4], &[255, 0, 0, 255]);

        assert!(matches!(
            static_decoders::decode_static_ex(
                FORMAT_SVG,
                b"not an svg document",
                0,
                0,
                pixel_ops::EXIF_NORMAL,
                pixel_ops::SCALE_MODE_FIT_INSIDE,
            ),
            Err(MediaError::DecodeFailed)
        ));
    }

    #[test]
    fn avif_probe_and_decode_work() {
        // Locally generated 800x600 gradients (ffmpeg/libaom): GBR identity
        // and YUV420 variants. First pixels are known from the source
        // gradient; means were cross-checked against ffmpeg decoding.
        const SAMPLE_AVIF_GBR: &[u8] = include_bytes!("../tests/fixtures/sample-gbr.avif");
        const SAMPLE_AVIF_YUV: &[u8] = include_bytes!("../tests/fixtures/sample-yuv420.avif");
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_AVIF, SAMPLE_AVIF_GBR).unwrap(),
            (800, 600)
        );
        let decoded = static_decoders::decode_static_ex(
            FORMAT_AVIF,
            SAMPLE_AVIF_GBR,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded.width, decoded.height), (800, 600));
        assert_eq!(&decoded.rgba[..4], &[32, 64, 96, 255]);

        let decoded_yuv = static_decoders::decode_static_ex(
            FORMAT_AVIF,
            SAMPLE_AVIF_YUV,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!(&decoded_yuv.rgba[..4], &[33, 64, 97, 255]);

        // Reference sample from link-u/avif-sample-images (CC-BY-SA):
        // 128x128 YUV422 BT2020 with a separate alpha item.
        const SAMPLE_AVIF_PLUM: &[u8] = include_bytes!("../tests/fixtures/plum-blossom-small.avif");
        assert_eq!(
            static_decoders::probe_bounds(FORMAT_AVIF, SAMPLE_AVIF_PLUM).unwrap(),
            (128, 128)
        );
        let plum = static_decoders::decode_static_ex(
            FORMAT_AVIF,
            SAMPLE_AVIF_PLUM,
            0,
            0,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((plum.width, plum.height), (128, 128));
        // Pixel-value checks against an independent decoder (ffmpeg/libaom
        // streams 0+1, combining TV-range auxiliary alpha with premultiplied
        // RGBA): YUV + alpha decoding is deterministic across conforming AV1
        // decoders, so allow only conversion-rounding tolerance. A gamut or
        // alpha-range mix-up shifts these samples by far more than tolerance.
        let plum_pixel = |x: u32, y: u32| -> [u8; 4] {
            let i = ((y * plum.width + x) * 4) as usize;
            plum.rgba[i..i + 4].try_into().unwrap()
        };
        let assert_pixel_near = |x: u32, y: u32, expected: [u8; 4]| {
            let actual = plum_pixel(x, y);
            for ch in 0..4 {
                let diff = (actual[ch] as i32 - expected[ch] as i32).abs();
                assert!(
                    diff <= 4,
                    "plum pixel ({x},{y}) channel {ch}: got {} expected {}",
                    actual[ch],
                    expected[ch]
                );
            }
        };
        assert_pixel_near(0, 0, [0, 0, 0, 0]);
        assert_pixel_near(60, 6, [86, 71, 75, 86]);
        assert_pixel_near(64, 20, [253, 211, 212, 255]);
        assert_pixel_near(64, 64, [254, 236, 171, 255]);
        assert_pixel_near(20, 100, [0, 0, 0, 0]);

        let truncated = &SAMPLE_AVIF_YUV[..40];
        assert!(matches!(
            static_decoders::decode_static_ex(
                FORMAT_AVIF,
                truncated,
                0,
                0,
                pixel_ops::EXIF_NORMAL,
                pixel_ops::SCALE_MODE_FIT_INSIDE,
            ),
            Err(MediaError::DecodeFailed)
        ));
    }

    #[test]
    fn streaming_row_by_row_png_downscale_handles_over_32mp() {
        let width = 9000u32;
        let height = 4000u32;
        let row = [12u8, 34, 56, 255].repeat(width as usize);
        let mut png_bytes = Vec::new();
        {
            let mut encoder = png::Encoder::new(&mut png_bytes, width, height);
            encoder.set_color(png::ColorType::Rgba);
            encoder.set_depth(png::BitDepth::Eight);
            encoder.set_compression(png::Compression::Fast);
            let mut writer = encoder.write_header().unwrap();
            let mut stream = writer.stream_writer().unwrap();
            for _ in 0..height {
                use std::io::Write;
                stream.write_all(&row).unwrap();
            }
            stream.finish().unwrap();
        }

        let decoded = static_decoders::decode_static_ex(
            FORMAT_PNG,
            &png_bytes,
            512,
            512,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded.src_width, decoded.src_height), (width, height));
        assert!(decoded.width <= 512 && decoded.height <= 512);
        assert_eq!(&decoded.rgba[..4], &[12, 34, 56, 255]);
    }

    #[test]
    fn early_streaming_png_downscale_handles_over_8mp_for_screen_targets() {
        let width = 3200u32;
        let height = 2600u32; // 8.32 MP (> STREAMING_PNG_MIN_PIXELS = 8_000_000)
        let row = [90u8, 120, 150, 255].repeat(width as usize);
        let mut png_bytes = Vec::new();
        {
            let mut encoder = png::Encoder::new(&mut png_bytes, width, height);
            encoder.set_color(png::ColorType::Rgba);
            encoder.set_depth(png::BitDepth::Eight);
            encoder.set_compression(png::Compression::Fast);
            let mut writer = encoder.write_header().unwrap();
            let mut stream = writer.stream_writer().unwrap();
            for _ in 0..height {
                use std::io::Write;
                stream.write_all(&row).unwrap();
            }
            stream.finish().unwrap();
        }

        let decoded = static_decoders::decode_static_ex(
            FORMAT_PNG,
            &png_bytes,
            512,
            512,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded.src_width, decoded.src_height), (width, height));
        assert!(decoded.width <= 512 && decoded.height <= 512);
        assert_eq!(&decoded.rgba[..4], &[90, 120, 150, 255]);
    }

    #[test]
    fn early_streaming_png_downscale_handles_over_2mp_for_screen_targets() {
        let width = 2000u32;
        let height = 1200u32; // 2.4 MP (> STREAMING_PNG_MIN_PIXELS = 2_000_000)
        let row = [45u8, 85, 125, 255].repeat(width as usize);
        let mut png_bytes = Vec::new();
        {
            let mut encoder = png::Encoder::new(&mut png_bytes, width, height);
            encoder.set_color(png::ColorType::Rgba);
            encoder.set_depth(png::BitDepth::Eight);
            encoder.set_compression(png::Compression::Fast);
            let mut writer = encoder.write_header().unwrap();
            let mut stream = writer.stream_writer().unwrap();
            for _ in 0..height {
                use std::io::Write;
                stream.write_all(&row).unwrap();
            }
            stream.finish().unwrap();
        }

        let decoded = static_decoders::decode_static_ex(
            FORMAT_PNG,
            &png_bytes,
            512,
            512,
            pixel_ops::EXIF_NORMAL,
            pixel_ops::SCALE_MODE_FIT_INSIDE,
        )
        .unwrap();
        assert_eq!((decoded.src_width, decoded.src_height), (width, height));
        assert!(decoded.width <= 512 && decoded.height <= 512);
        assert_eq!(&decoded.rgba[..4], &[45, 85, 125, 255]);
    }

    #[test]
    fn apng_and_animated_webp_sessions_decode_and_reject_static() {
        let mut static_png = Vec::new();
        {
            let mut enc = png::Encoder::new(&mut static_png, 1, 1);
            enc.set_color(png::ColorType::Rgba);
            enc.set_depth(png::BitDepth::Eight);
            enc.write_header().unwrap().write_image_data(&[1, 2, 3, 255]).unwrap();
        }
        assert!(matches!(
            gif_session::open_session(static_png, 0, 0),
            Err(MediaError::UnsupportedFormat)
        ));

        let mut apng = Vec::new();
        {
            let mut enc = png::Encoder::new(&mut apng, 2, 2);
            enc.set_color(png::ColorType::Rgba);
            enc.set_depth(png::BitDepth::Eight);
            enc.set_animated(2, 0).unwrap();
            let mut writer = enc.write_header().unwrap();
            writer.set_frame_delay(5, 100).unwrap();
            writer.write_image_data(&[200, 10, 10, 255].repeat(4)).unwrap();
            writer.set_frame_delay(12, 100).unwrap();
            writer.write_image_data(&[10, 200, 10, 255].repeat(4)).unwrap();
        }
        let open_apng = gif_session::open_session(apng, 0, 0).unwrap();
        assert_eq!((open_apng.width, open_apng.height, open_apng.frame_count), (2, 2, 2));
        let f0 = gif_session::render_frame(open_apng.handle, 0).unwrap();
        assert_eq!(f0.duration_ms, 50);
        assert_eq!(&f0.rgba[..4], &[200, 10, 10, 255]);
        let f1 = gif_session::render_frame(open_apng.handle, 1).unwrap();
        assert_eq!(f1.duration_ms, 120);
        assert_eq!(&f1.rgba[..4], &[10, 200, 10, 255]);
        let mut loop_buf = vec![0u8; 16];
        let d0 = gif_session::render_frame_into(open_apng.handle, 0, &mut loop_buf).unwrap();
        assert_eq!(d0, 50);
        assert_eq!(&loop_buf[..4], &[200, 10, 10, 255]);
        gif_session::close_session(open_apng.handle);

        let mut static_webp = Vec::new();
        image_webp::WebPEncoder::new(&mut static_webp)
            .encode(&[40, 50, 60, 255], 1, 1, image_webp::ColorType::Rgba8)
            .unwrap();
        assert!(matches!(
            gif_session::open_session(static_webp.clone(), 0, 0),
            Err(MediaError::UnsupportedFormat)
        ));

        let mut webp_green = Vec::new();
        image_webp::WebPEncoder::new(&mut webp_green)
            .encode(&[0, 220, 0, 255], 1, 1, image_webp::ColorType::Rgba8)
            .unwrap();
        let vp8l_0 = &static_webp[12..];
        let vp8l_1 = &webp_green[12..];
        let mut anim_chunks = Vec::new();
        anim_chunks.extend_from_slice(b"WEBP");
        anim_chunks.extend_from_slice(b"VP8X");
        anim_chunks.extend_from_slice(&10u32.to_le_bytes());
        anim_chunks.extend_from_slice(&[0x12, 0, 0, 0, 0, 0, 0, 0, 0, 0]);
        anim_chunks.extend_from_slice(b"ANIM");
        anim_chunks.extend_from_slice(&6u32.to_le_bytes());
        anim_chunks.extend_from_slice(&[0u8; 6]);
        for (vp8l, delay_ms) in [(vp8l_0, 60u32), (vp8l_1, 80u32)] {
            anim_chunks.extend_from_slice(b"ANMF");
            let mut anmf = Vec::new();
            anmf.extend_from_slice(&[0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0]);
            let d = delay_ms.to_le_bytes();
            anmf.extend_from_slice(&[d[0], d[1], d[2], 0x02]);
            anmf.extend_from_slice(vp8l);
            if vp8l.len() % 2 == 1 {
                anmf.push(0);
            }
            let payload_len = (anmf.len() - (vp8l.len() % 2)) as u32;
            anim_chunks.extend_from_slice(&payload_len.to_le_bytes());
            anim_chunks.extend_from_slice(&anmf);
        }
        let mut anim_webp = Vec::new();
        anim_webp.extend_from_slice(b"RIFF");
        anim_webp.extend_from_slice(&(anim_chunks.len() as u32).to_le_bytes());
        anim_webp.extend_from_slice(&anim_chunks);

        let open_webp = gif_session::open_session(anim_webp, 0, 0).unwrap();
        assert_eq!((open_webp.width, open_webp.height, open_webp.frame_count), (1, 1, 2));
        let wf0 = gif_session::render_frame(open_webp.handle, 0).unwrap();
        assert_eq!(wf0.duration_ms, 60);
        assert_eq!(wf0.rgba, vec![40, 50, 60, 255]);
        let wf1 = gif_session::render_frame(open_webp.handle, 1).unwrap();
        assert_eq!(wf1.duration_ms, 80);
        assert_eq!(wf1.rgba, vec![0, 220, 0, 255]);
        gif_session::close_session(open_webp.handle);
    }
}

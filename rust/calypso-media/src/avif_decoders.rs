//! AVIF still-image decoding via CrabbyAvif (Google's Rust AVIF
//! parser/decoder, as shipped in Chromium) with the dav1d C library as the
//! AV1 pixel decoder. This mirrors the browser architecture: a safe Rust
//! container layer plus the mature C dav1d for pixels, all inside the
//! isolated decoder process.
//!
//! The platform `ImageDecoder` AVIF backend is intentionally not used: it
//! hangs indefinitely inside the isolated process on some OEM builds
//! (observed 20 s watchdog timeouts), because its codec path cannot be
//! satisfied from the isolated_app SELinux domain.

use std::num::NonZero;

use crabby_avif::decoder::{Decoder, Strictness};
use crabby_avif::image::Image as AvifImage;
use crabby_avif::reformat::rgb;
use crabby_avif::utils::pixels::Pixels;
use crabby_avif::CodecChoice;

use crate::static_decoders::{finish_rgba, DecodedStaticMeta};
use crate::{
    validate_source_dimensions, MediaError, MAX_AVIF_SOURCE_PIXELS, MAX_SOURCE_DIMENSION,
};

fn configure_decoder(decoder: &mut Decoder) {
    decoder.settings.codec_choice = CodecChoice::Dav1d;
    decoder.settings.strictness = Strictness::None;
    decoder.settings.image_size_limit = NonZero::new(MAX_AVIF_SOURCE_PIXELS as u32);
    decoder.settings.image_dimension_limit = NonZero::new(MAX_SOURCE_DIMENSION);
    decoder.settings.max_threads = 1;
}

fn open_and_parse(data: &[u8]) -> Result<Decoder, MediaError> {
    let mut decoder = Decoder::default();
    configure_decoder(&mut decoder);
    decoder.set_io_vec(data.to_vec());
    decoder.parse().map_err(|_| MediaError::DecodeFailed)?;
    Ok(decoder)
}

fn validate_avif_pixels(w: u32, h: u32) -> Result<(), MediaError> {
    let pixels = (w as u64).checked_mul(h as u64).ok_or(MediaError::TooLarge)?;
    if pixels > MAX_AVIF_SOURCE_PIXELS {
        return Err(MediaError::TooLarge);
    }
    Ok(())
}

pub(crate) fn probe_avif_bounds(data: &[u8]) -> Result<(u32, u32), MediaError> {
    let decoder = open_and_parse(data)?;
    let image = decoder.image().ok_or(MediaError::DecodeFailed)?;
    let (w, h) = (image.width, image.height);
    if w == 0 || h == 0 {
        return Err(MediaError::DecodeFailed);
    }
    validate_source_dimensions(w, h)?;
    validate_avif_pixels(w, h)?;
    Ok((w, h))
}

fn apply_mirror(rgba: Vec<u8>, w: usize, h: usize, vertical_axis: bool) -> Vec<u8> {
    let mut out = rgba.clone();
    for y in 0..h {
        for x in 0..w {
            let (sx, sy) = if vertical_axis {
                (w - 1 - x, y)
            } else {
                (x, h - 1 - y)
            };
            let si = (sy * w + sx) * 4;
            let di = (y * w + x) * 4;
            out[di..di + 4].copy_from_slice(&rgba[si..si + 4]);
        }
    }
    out
}

fn apply_rotation_ccw(rgba: Vec<u8>, w: usize, h: usize, quarter_turns_ccw: u8) -> (Vec<u8>, usize, usize) {
    match quarter_turns_ccw % 4 {
        0 => (rgba, w, h),
        2 => {
            let mut out = rgba.clone();
            for y in 0..h {
                for x in 0..w {
                    let si = (y * w + x) * 4;
                    let di = ((h - 1 - y) * w + (w - 1 - x)) * 4;
                    out[di..di + 4].copy_from_slice(&rgba[si..si + 4]);
                }
            }
            (out, w, h)
        }
        1 | 3 => {
            // 90° CCW (1) / 270° CCW = 90° CW (3): dimensions swap.
            let (nw, nh) = (h, w);
            let mut out = vec![0u8; rgba.len()];
            for y in 0..h {
                for x in 0..w {
                    let si = (y * w + x) * 4;
                    let (dx, dy) = if quarter_turns_ccw % 4 == 1 {
                        (y, w - 1 - x)
                    } else {
                        (h - 1 - y, x)
                    };
                    let di = (dy * nw + dx) * 4;
                    out[di..di + 4].copy_from_slice(&rgba[si..si + 4]);
                }
            }
            (out, nw, nh)
        }
        _ => (rgba, w, h),
    }
}

pub(crate) fn decode_avif_static(
    data: &[u8],
    req_w: u32,
    req_h: u32,
    exif_orientation: i32,
    scale_mode: i32,
) -> Result<DecodedStaticMeta, MediaError> {
    let mut decoder = open_and_parse(data)?;
    decoder
        .next_image()
        .map_err(|_| MediaError::DecodeFailed)?;
    let image: &AvifImage = decoder.image().ok_or(MediaError::DecodeFailed)?;
    let (w, h) = (image.width, image.height);
    if w == 0 || h == 0 {
        return Err(MediaError::DecodeFailed);
    }
    validate_source_dimensions(w, h)?;
    validate_avif_pixels(w, h)?;

    let mut rgb = rgb::Image::create_from_yuv(image);
    rgb.format = rgb::Format::Rgba;
    rgb.depth = 8;
    rgb.premultiply_alpha = false;
    rgb.max_threads = 1;
    rgb.allocate().map_err(|_| MediaError::DecodeFailed)?;
    rgb.convert_from_yuv(image)
        .map_err(|_| MediaError::DecodeFailed)?;

    let row_bytes = rgb.row_bytes as usize;
    let width_bytes = w as usize * 4;
    if row_bytes < width_bytes {
        return Err(MediaError::DecodeFailed);
    }
    let pixels = match &rgb.pixels {
        Some(Pixels::Buffer(buf)) => buf.clone(),
        _ => return Err(MediaError::DecodeFailed),
    };
    let mut rgba = Vec::with_capacity(width_bytes * h as usize);
    for y in 0..h as usize {
        let start = y * row_bytes;
        let end = start + width_bytes;
        rgba.extend_from_slice(pixels.get(start..end).ok_or(MediaError::DecodeFailed)?);
    }
    let has_alpha = image.alpha_present;
    let (mut rgba, mut cur_w, mut cur_h) = (rgba, w as usize, h as usize);
    if let Some(axis) = image.imir_axis {
        rgba = apply_mirror(rgba, cur_w, cur_h, axis == 0);
    }
    if let Some(angle) = image.irot_angle {
        let (rotated, nw, nh) = apply_rotation_ccw(rgba, cur_w, cur_h, angle);
        rgba = rotated;
        cur_w = nw;
        cur_h = nh;
    }
    finish_rgba(
        rgba,
        cur_w as u32,
        cur_h as u32,
        req_w,
        req_h,
        exif_orientation,
        scale_mode,
        !has_alpha,
    )
}

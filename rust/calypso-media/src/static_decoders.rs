use jxl::api::{
    Event, ExtraChannel, JxlDecoder, JxlDecoderOptions, JxlOutputBuffer, JxlPixelFormat,
};
use resvg::tiny_skia::{Pixmap, Transform};
use resvg::usvg::{ImageHrefResolver, Options as SvgOptions, Resolvers, Tree as SvgTree};

use crate::{
    avif_decoders, gif_session, pixel_ops, png_webp_decoders, premultiply_rgba_in_place,
    try_alloc_zeroed, validate_jxl_source_dimensions, validate_source_dimensions, DecodedRgba,
    MediaError, FORMAT_AVIF, FORMAT_GIF, FORMAT_JXL, FORMAT_PNG, FORMAT_SVG, FORMAT_WEBP,
    MAX_OUTPUT_DIMENSION, MAX_OUTPUT_PIXELS, MAX_SOURCE_DIMENSION, MAX_SVG_DIMENSION,
};

pub(crate) struct DecodedStaticMeta {
    pub width: u32,
    pub height: u32,
    pub src_width: u32,
    pub src_height: u32,
    pub rgba: Vec<u8>,
}

pub(crate) fn probe_bounds(format: i32, data: &[u8]) -> Result<(u32, u32), MediaError> {
    if data.is_empty() {
        return Err(MediaError::InvalidInput);
    }
    match format {
        FORMAT_PNG => png_webp_decoders::probe_png_bounds(data),
        FORMAT_WEBP => png_webp_decoders::probe_webp_bounds(data),
        FORMAT_GIF => gif_session::probe_gif_bounds(data),
        FORMAT_JXL => probe_jxl_bounds(data),
        FORMAT_SVG => probe_svg_bounds(data),
        FORMAT_AVIF => avif_decoders::probe_avif_bounds(data),
        _ => Err(MediaError::UnsupportedFormat),
    }
}

pub(crate) fn decode_static(
    format: i32,
    data: &[u8],
    req_w: u32,
    req_h: u32,
) -> Result<DecodedRgba, MediaError> {
    let decoded = decode_static_ex(
        format,
        data,
        req_w,
        req_h,
        pixel_ops::EXIF_NORMAL,
        pixel_ops::SCALE_MODE_FIT_INSIDE,
    )?;
    Ok(DecodedRgba {
        width: decoded.width,
        height: decoded.height,
        rgba: decoded.rgba,
    })
}

pub(crate) fn decode_static_ex(
    format: i32,
    data: &[u8],
    req_w: u32,
    req_h: u32,
    exif_orientation: i32,
    scale_mode: i32,
) -> Result<DecodedStaticMeta, MediaError> {
    if data.is_empty() {
        return Err(MediaError::InvalidInput);
    }
    match format {
        FORMAT_PNG => png_webp_decoders::decode_png_static(
            data,
            req_w,
            req_h,
            exif_orientation,
            scale_mode,
        ),
        FORMAT_WEBP => png_webp_decoders::decode_webp_static(
            data,
            req_w,
            req_h,
            exif_orientation,
            scale_mode,
        ),
        FORMAT_GIF => gif_session::decode_gif_first_frame_ex(
            data,
            req_w,
            req_h,
            exif_orientation,
            scale_mode,
        ),
        FORMAT_JXL => decode_jxl_static(data, req_w, req_h, exif_orientation, scale_mode),
        FORMAT_SVG => decode_svg_static(data, req_w, req_h, exif_orientation, scale_mode),
        FORMAT_AVIF => {
            avif_decoders::decode_avif_static(data, req_w, req_h, exif_orientation, scale_mode)
        }
        _ => Err(MediaError::UnsupportedFormat),
    }
}

pub(crate) fn finish_rgba(
    mut rgba: Vec<u8>,
    src_w: u32,
    src_h: u32,
    req_w: u32,
    req_h: u32,
    exif_orientation: i32,
    scale_mode: i32,
    is_opaque: bool,
) -> Result<DecodedStaticMeta, MediaError> {
    let (eff_req_w, eff_req_h) = if pixel_ops::swaps_axes(exif_orientation) {
        (req_h, req_w)
    } else {
        (req_w, req_h)
    };
    let (dst_w, dst_h) = pixel_ops::compute_target_dimensions_ex(
        src_w,
        src_h,
        eff_req_w,
        eff_req_h,
        scale_mode,
        MAX_OUTPUT_DIMENSION,
        MAX_OUTPUT_PIXELS,
    )?;
    if !is_opaque {
        premultiply_rgba_in_place(&mut rgba);
    }
    let scaled = if dst_w != src_w || dst_h != src_h {
        pixel_ops::downscale_rgba_fast(&rgba, src_w, src_h, dst_w, dst_h)?
    } else {
        rgba
    };
    let (final_rgba, final_w, final_h) =
        pixel_ops::apply_exif_orientation_rgba(scaled, dst_w, dst_h, exif_orientation)?;
    Ok(DecodedStaticMeta {
        width: final_w,
        height: final_h,
        src_width: src_w,
        src_height: src_h,
        rgba: final_rgba,
    })
}

fn jxl_decoder() -> JxlDecoder {
    let mut options = JxlDecoderOptions::default();
    // Keep pixels in codestream order (the same semantics the previous
    // jxl-oxide path had): orientation is applied downstream in finish_rgba
    // from the caller's exif_orientation, so the decoder must not rotate.
    options.adjust_orientation = false;
    JxlDecoder::new(options)
}

fn jxl_dimensions(size: (usize, usize)) -> Result<(u32, u32), MediaError> {
    let w = u32::try_from(size.0).map_err(|_| MediaError::TooLarge)?;
    let h = u32::try_from(size.1).map_err(|_| MediaError::TooLarge)?;
    Ok((w, h))
}

fn probe_jxl_bounds(data: &[u8]) -> Result<(u32, u32), MediaError> {
    let mut decoder = jxl_decoder();
    let mut input: &[u8] = data;
    loop {
        match decoder.process(&mut input, None, None) {
            Ok(Event::BasicInfo) => {
                let info = decoder.basic_info().ok_or(MediaError::DecodeFailed)?;
                let (w, h) = jxl_dimensions(info.size)?;
                validate_jxl_source_dimensions(w, h)?;
                return Ok((w, h));
            }
            Ok(Event::NeedMoreInput { .. }) | Ok(Event::Complete) => {
                return Err(MediaError::DecodeFailed);
            }
            Ok(_) => {}
            Err(_) => return Err(MediaError::DecodeFailed),
        }
    }
}

fn decode_jxl_static(
    data: &[u8],
    req_w: u32,
    req_h: u32,
    exif_orientation: i32,
    scale_mode: i32,
) -> Result<DecodedStaticMeta, MediaError> {
    let mut decoder = jxl_decoder();
    let mut input: &[u8] = data;
    let mut rgba: Option<Vec<u8>> = None;
    let mut src_w = 0u32;
    let mut src_h = 0u32;
    let mut premultiply_alpha = false;
    let decoded = loop {
        let event = match rgba.as_deref_mut() {
            Some(buf) => {
                let mut buffers =
                    vec![JxlOutputBuffer::new(buf, src_h as usize, src_w as usize * 4)];
                decoder.process(&mut input, Some(&mut buffers), None)
            }
            None => decoder.process(&mut input, None, None),
        };
        match event {
            Ok(Event::BasicInfo) => {
                let (w, h, extra_count, has_alpha, alpha_associated) = {
                    let info = decoder.basic_info().ok_or(MediaError::DecodeFailed)?;
                    let (w, h) = jxl_dimensions(info.size)?;
                    let alpha_channel = info
                        .extra_channels
                        .iter()
                        .find(|ec| ec.ec_type == ExtraChannel::Alpha);
                    let has_alpha = alpha_channel.is_some();
                    let alpha_associated =
                        alpha_channel.map(|ec| ec.alpha_associated).unwrap_or(false);
                    (w, h, info.extra_channels.len(), has_alpha, alpha_associated)
                };
                validate_jxl_source_dimensions(w, h)?;
                decoder
                    .set_pixel_format(JxlPixelFormat::rgba8(extra_count))
                    .map_err(|_| MediaError::DecodeFailed)?;
                let pixel_count = (w as usize)
                    .checked_mul(h as usize)
                    .ok_or(MediaError::TooLarge)?;
                let out_len = pixel_count.checked_mul(4).ok_or(MediaError::TooLarge)?;
                rgba = Some(try_alloc_zeroed(out_len)?);
                src_w = w;
                src_h = h;
                // finish_rgba premultiplies unless told the image is opaque.
                // Associated (premultiplied) alpha must not be premultiplied twice.
                premultiply_alpha = has_alpha && !alpha_associated;
            }
            Ok(Event::FrameComplete { .. }) => break rgba.ok_or(MediaError::DecodeFailed)?,
            Ok(Event::FrameHeader) => {}
            Ok(Event::NeedMoreInput { .. }) | Ok(Event::Complete) => {
                return Err(MediaError::DecodeFailed);
            }
            Err(_) => return Err(MediaError::DecodeFailed),
        }
    };
    finish_rgba(
        decoded,
        src_w,
        src_h,
        req_w,
        req_h,
        exif_orientation,
        scale_mode,
        !premultiply_alpha,
    )
}

fn parse_svg(data: &[u8]) -> Result<SvgTree, MediaError> {
    let options = SvgOptions::default();
    // Data-URI embedded images are resolved in memory, but string hrefs must
    // never touch the filesystem (the usvg default string resolver opens
    // local paths, which would let a crafted SVG read arbitrary files
    // reachable from this process). Text/font resolvers stay at their
    // no-font defaults: the text feature is not compiled in, and the
    // isolated process has no font access anyway.
    let resolvers = Resolvers {
        image_href: ImageHrefResolver {
            resolve_data: ImageHrefResolver::default_data_resolver(),
            resolve_string: Box::new(|_, _, _| None),
        },
    };
    SvgTree::from_data(data, &options, &resolvers).map_err(|_| MediaError::DecodeFailed)
}

fn svg_intrinsic_dimensions(tree: &SvgTree) -> Result<(u32, u32, f32, f32), MediaError> {
    let size = tree.size();
    let (w_f, h_f) = (size.width(), size.height());
    if !w_f.is_finite() || !h_f.is_finite() || w_f <= 0.0 || h_f <= 0.0 {
        return Err(MediaError::DecodeFailed);
    }
    let w = (w_f.round() as u32).clamp(1, MAX_SOURCE_DIMENSION);
    let h = (h_f.round() as u32).clamp(1, MAX_SOURCE_DIMENSION);
    validate_source_dimensions(w, h)?;
    Ok((w, h, w_f, h_f))
}

fn probe_svg_bounds(data: &[u8]) -> Result<(u32, u32), MediaError> {
    let tree = parse_svg(data)?;
    let (w, h, _, _) = svg_intrinsic_dimensions(&tree)?;
    Ok((w, h))
}

fn decode_svg_static(
    data: &[u8],
    req_w: u32,
    req_h: u32,
    exif_orientation: i32,
    scale_mode: i32,
) -> Result<DecodedStaticMeta, MediaError> {
    let tree = parse_svg(data)?;
    let (src_w, src_h, src_w_f, src_h_f) = svg_intrinsic_dimensions(&tree)?;
    let (eff_req_w, eff_req_h) = if pixel_ops::swaps_axes(exif_orientation) {
        (req_h, req_w)
    } else {
        (req_w, req_h)
    };
    let (dst_w, dst_h) = pixel_ops::compute_target_dimensions_ex(
        src_w,
        src_h,
        eff_req_w,
        eff_req_h,
        scale_mode,
        MAX_SVG_DIMENSION,
        MAX_OUTPUT_PIXELS,
    )?;
    let mut pixmap =
        Pixmap::new(dst_w, dst_h).ok_or(MediaError::TooLarge)?;
    // tiny-skia stores premultiplied RGBA, matching the downstream bitmap
    // contract, so finish_rgba must not premultiply again (is_opaque=true).
    let transform = Transform::from_scale(dst_w as f32 / src_w_f, dst_h as f32 / src_h_f);
    resvg::render(&tree, transform, &mut pixmap.as_mut());
    finish_rgba(
        pixmap.take(),
        dst_w,
        dst_h,
        req_w,
        req_h,
        exif_orientation,
        scale_mode,
        true,
    )
}

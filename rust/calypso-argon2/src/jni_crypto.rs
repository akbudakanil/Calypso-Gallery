use jni_sys::{jbyteArray, jclass, jint, jlong, JNIEnv};
use zeroize::Zeroizing;

use crate::error::VaultError;
use crate::jni_helpers::{
    read_jbyte_array_fixed, read_jbyte_array_vec, read_jbyte_array_zeroizing,
    read_jbyte_array_zeroizing_fixed, run_byte_array, run_zeroizing_byte_array,
};
use crate::session::{
    decrypt_file_header_metadata, decrypt_folder_meta, decrypt_vault_string,
    encrypt_file_header_with_dek, encrypt_folder_meta, encrypt_new_file_header,
    encrypt_vault_string, kek_fingerprint, reencrypt_file_header, unwrap_file_dek,
};
use crate::vault_format::{FILE_ID_LEN, GCM_IV_LEN, KEY_LEN};

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_encryptNewFileHeaderNative(
    env: *mut JNIEnv,
    _class: jclass,
    version: jint,
    key_id: jint,
    segment_size: jint,
    ciphertext_length: jlong,
    meta_tail: jbyteArray,
) -> jbyteArray {
    run_zeroizing_byte_array(env, || {
        let ver = u8::try_from(version)
            .map_err(|_| VaultError::InvalidParam("version out of range"))?;
        let kid = (key_id as i16) as u16;
        let seg = u32::try_from(segment_size)
            .map_err(|_| VaultError::InvalidParam("segment_size must be positive"))?;
        let ct_len = u64::try_from(ciphertext_length)
            .map_err(|_| VaultError::InvalidParam("ciphertext_length must be non-negative"))?;
        let tail = read_jbyte_array_vec(env, meta_tail)?;

        let out = encrypt_new_file_header(ver, kid, seg, ct_len, &tail)?;
        let enc_len = u32::try_from(out.enc_header.len())
            .map_err(|_| VaultError::InvalidParam("enc_header too large"))?;
        let mut packed = Zeroizing::new(Vec::with_capacity(
            FILE_ID_LEN + GCM_IV_LEN + 4 + out.enc_header.len() + KEY_LEN,
        ));
        packed.extend_from_slice(&out.file_id);
        packed.extend_from_slice(&out.header_iv);
        packed.extend_from_slice(&enc_len.to_be_bytes());
        packed.extend_from_slice(&out.enc_header);
        packed.extend_from_slice(out.dek.as_ref());
        Ok(Some(packed))
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_encryptFileHeaderWithDekNative(
    env: *mut JNIEnv,
    _class: jclass,
    version: jint,
    key_id: jint,
    file_id: jbyteArray,
    segment_size: jint,
    ciphertext_length: jlong,
    dek: jbyteArray,
    meta_tail: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let ver = u8::try_from(version)
            .map_err(|_| VaultError::InvalidParam("version out of range"))?;
        let kid = (key_id as i16) as u16;
        let fid = read_jbyte_array_fixed::<FILE_ID_LEN>(env, file_id, "file_id must be 16 bytes")?;
        let seg = u32::try_from(segment_size)
            .map_err(|_| VaultError::InvalidParam("segment_size must be positive"))?;
        let ct_len = u64::try_from(ciphertext_length)
            .map_err(|_| VaultError::InvalidParam("ciphertext_length must be non-negative"))?;
        let dek_arr = read_jbyte_array_zeroizing_fixed::<KEY_LEN>(env, dek, "dek must be 32 bytes")?;
        let tail = read_jbyte_array_vec(env, meta_tail)?;

        let (iv, enc_header) =
            encrypt_file_header_with_dek(ver, kid, &fid, seg, ct_len, &dek_arr, &tail)?;
        let mut packed = Vec::with_capacity(GCM_IV_LEN + enc_header.len());
        packed.extend_from_slice(&iv);
        packed.extend_from_slice(&enc_header);
        Ok(Some(packed))
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_decryptFileHeaderMetadataNative(
    env: *mut JNIEnv,
    _class: jclass,
    version: jint,
    key_id: jint,
    file_id: jbyteArray,
    header_iv: jbyteArray,
    enc_header: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let ver = u8::try_from(version)
            .map_err(|_| VaultError::InvalidParam("version out of range"))?;
        let kid = (key_id as i16) as u16;
        let fid = read_jbyte_array_fixed::<FILE_ID_LEN>(env, file_id, "file_id must be 16 bytes")?;
        let iv = read_jbyte_array_fixed::<GCM_IV_LEN>(env, header_iv, "header_iv must be 12 bytes")?;
        let enc = read_jbyte_array_vec(env, enc_header)?;
        decrypt_file_header_metadata(ver, kid, &fid, &iv, &enc)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_unwrapFileDekNative(
    env: *mut JNIEnv,
    _class: jclass,
    version: jint,
    key_id: jint,
    file_id: jbyteArray,
    header_iv: jbyteArray,
    enc_header: jbyteArray,
) -> jbyteArray {
    run_zeroizing_byte_array(env, || {
        let ver = u8::try_from(version)
            .map_err(|_| VaultError::InvalidParam("version out of range"))?;
        let kid = (key_id as i16) as u16;
        let fid = read_jbyte_array_fixed::<FILE_ID_LEN>(env, file_id, "file_id must be 16 bytes")?;
        let iv = read_jbyte_array_fixed::<GCM_IV_LEN>(env, header_iv, "header_iv must be 12 bytes")?;
        let enc = read_jbyte_array_vec(env, enc_header)?;
        Ok(unwrap_file_dek(ver, kid, &fid, &iv, &enc)?.map(|dek| Zeroizing::new(dek.to_vec())))
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_reencryptFileHeaderNative(
    env: *mut JNIEnv,
    _class: jclass,
    version: jint,
    key_id: jint,
    file_id: jbyteArray,
    old_header_iv: jbyteArray,
    old_enc_header: jbyteArray,
    new_meta_tail: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let ver = u8::try_from(version)
            .map_err(|_| VaultError::InvalidParam("version out of range"))?;
        let kid = (key_id as i16) as u16;
        let fid = read_jbyte_array_fixed::<FILE_ID_LEN>(env, file_id, "file_id must be 16 bytes")?;
        let old_iv = read_jbyte_array_fixed::<GCM_IV_LEN>(
            env,
            old_header_iv,
            "old_header_iv must be 12 bytes",
        )?;
        let old_enc = read_jbyte_array_vec(env, old_enc_header)?;
        let new_tail = read_jbyte_array_vec(env, new_meta_tail)?;
        match reencrypt_file_header(ver, kid, &fid, &old_iv, &old_enc, &new_tail)? {
            Some((new_iv, new_enc)) => {
                let mut packed = Vec::with_capacity(GCM_IV_LEN + new_enc.len());
                packed.extend_from_slice(&new_iv);
                packed.extend_from_slice(&new_enc);
                Ok(Some(packed))
            }
            None => Ok(None),
        }
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_encryptVaultStringNative(
    env: *mut JNIEnv,
    _class: jclass,
    purpose_utf8: jbyteArray,
    plaintext_utf8: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let purpose_bytes = read_jbyte_array_vec(env, purpose_utf8)?;
        let purpose = core::str::from_utf8(&purpose_bytes)
            .map_err(|_| VaultError::InvalidParam("purpose must be valid UTF-8"))?;
        let plain = read_jbyte_array_zeroizing(env, plaintext_utf8)?;
        let (key_id, iv, ct) = encrypt_vault_string(purpose, &plain)?;
        let mut packed = Vec::with_capacity(2 + GCM_IV_LEN + ct.len());
        packed.extend_from_slice(&key_id.to_be_bytes());
        packed.extend_from_slice(&iv);
        packed.extend_from_slice(&ct);
        Ok(Some(packed))
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_decryptVaultStringNative(
    env: *mut JNIEnv,
    _class: jclass,
    purpose_utf8: jbyteArray,
    iv: jbyteArray,
    ciphertext_and_tag: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let purpose_bytes = read_jbyte_array_vec(env, purpose_utf8)?;
        let purpose = core::str::from_utf8(&purpose_bytes)
            .map_err(|_| VaultError::InvalidParam("purpose must be valid UTF-8"))?;
        let iv_arr = read_jbyte_array_fixed::<GCM_IV_LEN>(env, iv, "iv must be 12 bytes")?;
        let ct = read_jbyte_array_vec(env, ciphertext_and_tag)?;
        decrypt_vault_string(purpose, &iv_arr, &ct)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_encryptFolderMetaNative(
    env: *mut JNIEnv,
    _class: jclass,
    name_utf8: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let name = read_jbyte_array_vec(env, name_utf8)?;
        let (iv, ct) = encrypt_folder_meta(&name)?;
        let mut packed = Vec::with_capacity(GCM_IV_LEN + ct.len());
        packed.extend_from_slice(&iv);
        packed.extend_from_slice(&ct);
        Ok(Some(packed))
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_decryptFolderMetaNative(
    env: *mut JNIEnv,
    _class: jclass,
    iv: jbyteArray,
    ciphertext_and_tag: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let iv_arr = read_jbyte_array_fixed::<GCM_IV_LEN>(env, iv, "iv must be 12 bytes")?;
        let ct = read_jbyte_array_vec(env, ciphertext_and_tag)?;
        decrypt_folder_meta(&iv_arr, &ct)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_computeKekFingerprintNative(
    env: *mut JNIEnv,
    _class: jclass,
    info_utf8: jbyteArray,
) -> jbyteArray {
    run_byte_array(env, || {
        let info = read_jbyte_array_vec(env, info_utf8)?;
        Ok(kek_fingerprint(&info)?.map(|fp| fp.to_vec()))
    })
}

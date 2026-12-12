use std::panic::{catch_unwind, AssertUnwindSafe};

use jni_sys::{jboolean, jbyteArray, jclass, jint, JNIEnv, JNI_FALSE};
use zeroize::Zeroizing;

use crate::argon2_kdf::derive_argon2id_raw;
use crate::error::VaultError;
use crate::jni_helpers::{
    read_jbyte_array_vec, read_jbyte_array_zeroizing, read_jbyte_array_zeroizing_fixed,
    read_optional_jbyte_array_zeroizing_fixed, run_bool, run_byte_array, run_zeroizing_byte_array,
    throw_if_clear, throw_vault_error,
};
use crate::session::{
    create_or_update_vault_header, export_vmk_for_biometric_wrap, install_session_keys,
    is_unlocked, lock_session, rewrap_vault_header_ephemeral, unlock_with_password,
    unlock_with_vmk, verify_secret_ephemeral,
};
use crate::vault_format::KEY_LEN;

const KEYFILE_LEN_ERR: &str = "keyfile_material must be 32 bytes";

fn parse_kdf_params(
    memory_kb: jint,
    iterations: jint,
    parallelism: jint,
    protection_type: jint,
) -> Result<(u32, u32, u32, u8), VaultError> {
    let mem = u32::try_from(memory_kb)
        .map_err(|_| VaultError::InvalidParam("memory_kb must be positive"))?;
    let iter = u32::try_from(iterations)
        .map_err(|_| VaultError::InvalidParam("iterations must be positive"))?;
    let par = u32::try_from(parallelism)
        .map_err(|_| VaultError::InvalidParam("parallelism must be positive"))?;
    let prot = u8::try_from(protection_type)
        .map_err(|_| VaultError::InvalidParam("protectionType out of range"))?;
    Ok((mem, iter, par, prot))
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeArgon2_deriveKeyArgon2idNative(
    env: *mut JNIEnv,
    _class: jclass,
    password: jbyteArray,
    salt: jbyteArray,
    memory_kb: jint,
    iterations: jint,
    parallelism: jint,
    output_length: jint,
) -> jbyteArray {
    run_zeroizing_byte_array(env, || {
        let mem_u32 = u32::try_from(memory_kb)
            .map_err(|_| VaultError::InvalidParam("memory_kb must be positive"))?;
        let iter_u32 = u32::try_from(iterations)
            .map_err(|_| VaultError::InvalidParam("iterations must be positive"))?;
        let par_u32 = u32::try_from(parallelism)
            .map_err(|_| VaultError::InvalidParam("parallelism must be positive"))?;
        let out_len = usize::try_from(output_length)
            .map_err(|_| VaultError::InvalidParam("output_length must be positive"))?;

        let pwd_bytes = read_jbyte_array_zeroizing(env, password)?;
        let salt_bytes = read_jbyte_array_zeroizing(env, salt)?;
        derive_argon2id_raw(&pwd_bytes, &salt_bytes, mem_u32, iter_u32, par_u32, out_len).map(Some)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_isSessionUnlockedNative(
    env: *mut JNIEnv,
    _class: jclass,
) -> jboolean {
    run_bool(env, || Ok(is_unlocked()))
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_lockSessionNative(
    _env: *mut JNIEnv,
    _class: jclass,
) {
    let _ = catch_unwind(AssertUnwindSafe(lock_session));
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_createOrUpdateVaultHeaderNative(
    env: *mut JNIEnv,
    _class: jclass,
    password: jbyteArray,
    memory_kb: jint,
    iterations: jint,
    parallelism: jint,
    protection_type: jint,
    is_new_vault: jboolean,
) -> jbyteArray {
    run_byte_array(env, || {
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        let (mem, iter, par, prot) =
            parse_kdf_params(memory_kb, iterations, parallelism, protection_type)?;
        create_or_update_vault_header(&pwd, None, mem, iter, par, prot, is_new_vault != JNI_FALSE)
            .map(Some)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_createOrUpdateVaultHeaderWithKeyfileNative(
    env: *mut JNIEnv,
    _class: jclass,
    password: jbyteArray,
    keyfile_material: jbyteArray,
    memory_kb: jint,
    iterations: jint,
    parallelism: jint,
    protection_type: jint,
    is_new_vault: jboolean,
) -> jbyteArray {
    run_byte_array(env, || {
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        let kf = read_optional_jbyte_array_zeroizing_fixed::<KEY_LEN>(
            env,
            keyfile_material,
            KEYFILE_LEN_ERR,
        )?;
        let (mem, iter, par, prot) =
            parse_kdf_params(memory_kb, iterations, parallelism, protection_type)?;
        create_or_update_vault_header(
            &pwd,
            kf.as_deref(),
            mem,
            iter,
            par,
            prot,
            is_new_vault != JNI_FALSE,
        )
        .map(Some)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_unlockVaultHeaderNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    password: jbyteArray,
) -> jboolean {
    run_bool(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        unlock_with_password(&header, &pwd, None)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_unlockVaultHeaderWithKeyfileNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    password: jbyteArray,
    keyfile_material: jbyteArray,
) -> jboolean {
    run_bool(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        let kf = read_optional_jbyte_array_zeroizing_fixed::<KEY_LEN>(
            env,
            keyfile_material,
            KEYFILE_LEN_ERR,
        )?;
        unlock_with_password(&header, &pwd, kf.as_deref())
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_verifyVaultSecretNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    password: jbyteArray,
) -> jboolean {
    run_bool(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        verify_secret_ephemeral(&header, &pwd, None)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_verifyVaultSecretWithKeyfileNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    password: jbyteArray,
    keyfile_material: jbyteArray,
) -> jboolean {
    run_bool(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        let kf = read_optional_jbyte_array_zeroizing_fixed::<KEY_LEN>(
            env,
            keyfile_material,
            KEYFILE_LEN_ERR,
        )?;
        verify_secret_ephemeral(&header, &pwd, kf.as_deref())
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_rewrapVaultHeaderNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    password: jbyteArray,
    new_memory_kb: jint,
    new_iterations: jint,
    new_parallelism: jint,
    new_protection_type: jint,
) -> jbyteArray {
    run_byte_array(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        let (mem, iter, par, prot) =
            parse_kdf_params(new_memory_kb, new_iterations, new_parallelism, new_protection_type)?;
        rewrap_vault_header_ephemeral(&header, &pwd, None, mem, iter, par, prot)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_rewrapVaultHeaderWithKeyfileNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    password: jbyteArray,
    keyfile_material: jbyteArray,
    new_memory_kb: jint,
    new_iterations: jint,
    new_parallelism: jint,
    new_protection_type: jint,
) -> jbyteArray {
    run_byte_array(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let pwd = read_jbyte_array_zeroizing(env, password)?;
        let kf = read_optional_jbyte_array_zeroizing_fixed::<KEY_LEN>(
            env,
            keyfile_material,
            KEYFILE_LEN_ERR,
        )?;
        let (mem, iter, par, prot) =
            parse_kdf_params(new_memory_kb, new_iterations, new_parallelism, new_protection_type)?;
        rewrap_vault_header_ephemeral(&header, &pwd, kf.as_deref(), mem, iter, par, prot)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_exportVmkForBiometricWrapNative(
    env: *mut JNIEnv,
    _class: jclass,
) -> jbyteArray {
    run_zeroizing_byte_array(env, || {
        Ok(export_vmk_for_biometric_wrap()?.map(|vmk| Zeroizing::new(vmk.to_vec())))
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_unlockVaultWithVmkNative(
    env: *mut JNIEnv,
    _class: jclass,
    header_bytes: jbyteArray,
    vmk: jbyteArray,
) -> jboolean {
    run_bool(env, || {
        let header = read_jbyte_array_vec(env, header_bytes)?;
        let vmk_bytes = read_jbyte_array_zeroizing(env, vmk)?;
        unlock_with_vmk(&header, &vmk_bytes)
    })
}

#[no_mangle]
pub unsafe extern "system" fn Java_org_fossify_gallery_helpers_NativeVaultSession_installSessionKeysForTestNative(
    env: *mut JNIEnv,
    _class: jclass,
    vmk: jbyteArray,
    kek: jbyteArray,
    key_id: jint,
) {
    let res = catch_unwind(AssertUnwindSafe(|| -> Result<(), VaultError> {
        let vmk_arr = read_jbyte_array_zeroizing_fixed::<KEY_LEN>(env, vmk, "vmk must be 32 bytes")?;
        let kek_arr = read_jbyte_array_zeroizing_fixed::<KEY_LEN>(env, kek, "kek must be 32 bytes")?;
        let kid = (key_id as i16) as u16;
        install_session_keys(*vmk_arr, *kek_arr, kid);
        Ok(())
    }));
    match res {
        Ok(Ok(())) => {}
        Ok(Err(err)) => throw_vault_error(env, err),
        Err(_) => throw_if_clear(env, c"java/lang/RuntimeException", "Native vault panic"),
    }
}

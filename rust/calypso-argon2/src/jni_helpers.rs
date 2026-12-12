use core::ffi::CStr;
use core::ptr::null_mut;
use std::ffi::CString;
use std::panic::{catch_unwind, AssertUnwindSafe};

use jni_sys::{
    jboolean, jbyte, jbyteArray, jsize, JNIEnv, JNINativeInterface__1_2, JNI_FALSE, JNI_TRUE,
};
use zeroize::Zeroizing;

use crate::error::VaultError;

const MAX_JNI_INPUT_BYTES: usize = 64 * 1024 * 1024;

pub(crate) unsafe fn jni_table<'a>(env: *mut JNIEnv) -> Option<&'a JNINativeInterface__1_2> {
    if env.is_null() {
        return None;
    }
    let table_ptr = *env;
    if table_ptr.is_null() {
        return None;
    }
    Some(&(*table_ptr).v1_2)
}

pub(crate) unsafe fn exception_occurred(
    env: *mut JNIEnv,
    table: &JNINativeInterface__1_2,
) -> bool {
    (table.ExceptionCheck)(env) == JNI_TRUE
}

pub(crate) unsafe fn read_jbyte_array_vec(
    env: *mut JNIEnv,
    arr: jbyteArray,
) -> Result<Vec<u8>, VaultError> {
    let table = jni_table(env).ok_or(VaultError::InvalidParam("invalid JNIEnv"))?;
    if arr.is_null() {
        return Err(VaultError::InvalidParam("null byte array argument"));
    }
    let len = (table.GetArrayLength)(env, arr);
    if exception_occurred(env, table) || len < 0 {
        return Err(VaultError::InvalidParam("invalid byte array length"));
    }
    let usize_len = len as usize;
    if usize_len > MAX_JNI_INPUT_BYTES {
        return Err(VaultError::InvalidParam("byte array exceeds limit"));
    }
    let mut buf = Vec::new();
    if buf.try_reserve_exact(usize_len).is_err() {
        return Err(VaultError::OutOfMemory);
    }
    buf.resize(usize_len, 0u8);
    if usize_len > 0 {
        (table.GetByteArrayRegion)(env, arr, 0, len, buf.as_mut_ptr() as *mut jbyte);
        if exception_occurred(env, table) {
            return Err(VaultError::InvalidParam("failed to copy array bytes"));
        }
    }
    Ok(buf)
}

pub(crate) unsafe fn read_jbyte_array_zeroizing(
    env: *mut JNIEnv,
    arr: jbyteArray,
) -> Result<Zeroizing<Vec<u8>>, VaultError> {
    let table = jni_table(env).ok_or(VaultError::InvalidParam("invalid JNIEnv"))?;
    if arr.is_null() {
        return Err(VaultError::InvalidParam("null byte array argument"));
    }
    let len = (table.GetArrayLength)(env, arr);
    if exception_occurred(env, table) || len < 0 {
        return Err(VaultError::InvalidParam("invalid byte array length"));
    }
    let usize_len = len as usize;
    if usize_len > MAX_JNI_INPUT_BYTES {
        return Err(VaultError::InvalidParam("byte array exceeds limit"));
    }
    let mut buf = Zeroizing::new(Vec::new());
    if buf.try_reserve_exact(usize_len).is_err() {
        return Err(VaultError::OutOfMemory);
    }
    buf.resize(usize_len, 0u8);
    if usize_len > 0 {
        (table.GetByteArrayRegion)(env, arr, 0, len, buf.as_mut_ptr() as *mut jbyte);
        if exception_occurred(env, table) {
            return Err(VaultError::InvalidParam("failed to copy array bytes"));
        }
    }
    Ok(buf)
}

pub(crate) unsafe fn read_jbyte_array_fixed<const N: usize>(
    env: *mut JNIEnv,
    arr: jbyteArray,
    label: &'static str,
) -> Result<[u8; N], VaultError> {
    let v = read_jbyte_array_vec(env, arr)?;
    v.try_into().map_err(|_| VaultError::InvalidParam(label))
}

pub(crate) unsafe fn read_jbyte_array_zeroizing_fixed<const N: usize>(
    env: *mut JNIEnv,
    arr: jbyteArray,
    label: &'static str,
) -> Result<Zeroizing<[u8; N]>, VaultError> {
    let v = read_jbyte_array_zeroizing(env, arr)?;
    if v.len() != N {
        return Err(VaultError::InvalidParam(label));
    }
    let mut fixed = Zeroizing::new([0u8; N]);
    fixed.copy_from_slice(&v);
    Ok(fixed)
}

pub(crate) unsafe fn read_optional_jbyte_array_zeroizing_fixed<const N: usize>(
    env: *mut JNIEnv,
    arr: jbyteArray,
    label: &'static str,
) -> Result<Option<Zeroizing<[u8; N]>>, VaultError> {
    if arr.is_null() {
        return Ok(None);
    }
    read_jbyte_array_zeroizing_fixed::<N>(env, arr, label).map(Some)
}

pub(crate) unsafe fn new_jbyte_array(env: *mut JNIEnv, bytes: &[u8]) -> Result<jbyteArray, VaultError> {
    let table = jni_table(env).ok_or(VaultError::InvalidParam("invalid JNIEnv"))?;
    let len = jsize::try_from(bytes.len()).map_err(|_| VaultError::OutOfMemory)?;
    let arr = (table.NewByteArray)(env, len);
    if arr.is_null() || exception_occurred(env, table) {
        return Err(VaultError::OutOfMemory);
    }
    if !bytes.is_empty() {
        (table.SetByteArrayRegion)(env, arr, 0, len, bytes.as_ptr() as *const jbyte);
        if exception_occurred(env, table) {
            (table.DeleteLocalRef)(env, arr);
            return Err(VaultError::OutOfMemory);
        }
    }
    Ok(arr)
}

pub(crate) unsafe fn throw_if_clear(env: *mut JNIEnv, class_name: &CStr, msg: &str) {
    let Some(table) = jni_table(env) else {
        return;
    };
    if exception_occurred(env, table) {
        return;
    }
    let cls = (table.FindClass)(env, class_name.as_ptr());
    if cls.is_null() || exception_occurred(env, table) {
        return;
    }
    let c_msg = CString::new(msg).unwrap_or_else(|_| {
        CString::new("Native vault error").expect("static fallback has no interior NUL")
    });
    let _ = (table.ThrowNew)(env, cls, c_msg.as_ptr());
    (table.DeleteLocalRef)(env, cls);
}

pub(crate) unsafe fn throw_vault_error(env: *mut JNIEnv, err: VaultError) {
    match err {
        VaultError::InvalidParam(msg) | VaultError::FormatInvalid(msg) => {
            throw_if_clear(env, c"java/lang/IllegalArgumentException", msg);
        }
        VaultError::OutOfMemory => {
            throw_if_clear(
                env,
                c"java/lang/OutOfMemoryError",
                "Native vault memory allocation failed",
            );
        }
        VaultError::Argon2Failed(err) => {
            let msg = format!("Argon2 derivation failed: {err}");
            throw_if_clear(env, c"java/lang/IllegalStateException", &msg);
        }
        VaultError::Locked => {
            throw_if_clear(env, c"java/lang/IllegalStateException", "Vault session is locked");
        }
        VaultError::AuthFailed => {
            throw_if_clear(env, c"java/lang/SecurityException", "Authentication failed");
        }
        VaultError::RngFailed => {
            throw_if_clear(env, c"java/lang/IllegalStateException", "OS CSPRNG failure");
        }
    }
}

pub(crate) unsafe fn run_byte_array(
    env: *mut JNIEnv,
    f: impl FnOnce() -> Result<Option<Vec<u8>>, VaultError>,
) -> jbyteArray {
    match catch_unwind(AssertUnwindSafe(f)) {
        Ok(Ok(Some(bytes))) => match new_jbyte_array(env, &bytes) {
            Ok(arr) => arr,
            Err(err) => {
                throw_vault_error(env, err);
                null_mut()
            }
        },
        Ok(Ok(None)) => null_mut(),
        Ok(Err(err)) => {
            throw_vault_error(env, err);
            null_mut()
        }
        Err(_) => {
            throw_if_clear(env, c"java/lang/RuntimeException", "Native vault panic");
            null_mut()
        }
    }
}

pub(crate) unsafe fn run_zeroizing_byte_array(
    env: *mut JNIEnv,
    f: impl FnOnce() -> Result<Option<Zeroizing<Vec<u8>>>, VaultError>,
) -> jbyteArray {
    match catch_unwind(AssertUnwindSafe(f)) {
        Ok(Ok(Some(bytes))) => match new_jbyte_array(env, &bytes) {
            Ok(arr) => arr,
            Err(err) => {
                throw_vault_error(env, err);
                null_mut()
            }
        },
        Ok(Ok(None)) => null_mut(),
        Ok(Err(err)) => {
            throw_vault_error(env, err);
            null_mut()
        }
        Err(_) => {
            throw_if_clear(env, c"java/lang/RuntimeException", "Native vault panic");
            null_mut()
        }
    }
}

pub(crate) unsafe fn run_bool(
    env: *mut JNIEnv,
    f: impl FnOnce() -> Result<bool, VaultError>,
) -> jboolean {
    match catch_unwind(AssertUnwindSafe(f)) {
        Ok(Ok(true)) => JNI_TRUE,
        Ok(Ok(false)) => JNI_FALSE,
        Ok(Err(err)) => {
            throw_vault_error(env, err);
            JNI_FALSE
        }
        Err(_) => {
            throw_if_clear(env, c"java/lang/RuntimeException", "Native vault panic");
            JNI_FALSE
        }
    }
}

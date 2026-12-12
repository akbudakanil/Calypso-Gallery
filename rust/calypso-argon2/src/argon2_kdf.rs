use argon2::{Algorithm, Argon2, Block, Params, Version};
use sha2::{Digest, Sha256};
use zeroize::{Zeroize, Zeroizing};

use crate::error::VaultError;
use crate::vault_format::KEY_LEN;

pub(crate) const MIN_OUTPUT_LEN: usize = 4;
pub(crate) const MAX_OUTPUT_LEN: usize = 1024;
pub(crate) const MIN_MEMORY_KB: u32 = 8;
pub(crate) const COMPOSITE_KDF_DOMAIN: &[u8] = b"CalypsoGallery:CompositeKdf:v1";

/// RAII guard that unconditionally wipes all Argon2 working blocks before freeing.
struct ZeroizingBlocks(Vec<Block>);

impl Drop for ZeroizingBlocks {
    fn drop(&mut self) {
        for block in &mut self.0 {
            block.zeroize();
        }
    }
}

/// Pure-Rust RFC 9106 Argon2id v1.3 raw key derivation with fallible allocation.
pub(crate) fn derive_argon2id_raw(
    password: &[u8],
    salt: &[u8],
    memory_kb: u32,
    iterations: u32,
    parallelism: u32,
    output_len: usize,
) -> Result<Zeroizing<Vec<u8>>, VaultError> {
    if !(MIN_OUTPUT_LEN..=MAX_OUTPUT_LEN).contains(&output_len) {
        return Err(VaultError::InvalidParam("output_len must be in 4..=1024"));
    }
    if memory_kb < MIN_MEMORY_KB {
        return Err(VaultError::InvalidParam("memory_kb must be >= 8"));
    }
    if iterations < 1 {
        return Err(VaultError::InvalidParam("iterations must be >= 1"));
    }
    if parallelism < 1 {
        return Err(VaultError::InvalidParam("parallelism must be >= 1"));
    }

    let params = Params::new(memory_kb, iterations, parallelism, Some(output_len))
        .map_err(|_| VaultError::InvalidParam("invalid Argon2 parameters"))?;

    let block_count = params.block_count();
    let total_bytes = block_count
        .checked_mul(core::mem::size_of::<Block>())
        .ok_or(VaultError::OutOfMemory)?;
    if total_bytes > isize::MAX as usize {
        return Err(VaultError::OutOfMemory);
    }

    let mut raw_blocks: Vec<Block> = Vec::new();
    if raw_blocks.try_reserve_exact(block_count).is_err() {
        return Err(VaultError::OutOfMemory);
    }
    raw_blocks.resize(block_count, Block::default());
    let mut blocks = ZeroizingBlocks(raw_blocks);

    let mut out = Zeroizing::new(vec![0u8; output_len]);
    let argon2 = Argon2::new(Algorithm::Argon2id, Version::V0x13, params);
    argon2
        .hash_password_into_with_memory(password, salt, &mut out, &mut blocks.0)
        .map_err(VaultError::Argon2Failed)?;

    Ok(out)
}

/// Domain-separated SHA-256 pre-mix of password and 32-byte keyfile material (`ADR 0012` O4-A).
pub(crate) fn derive_composite_kdf_input(
    password: &[u8],
    keyfile_material: &[u8; KEY_LEN],
) -> Result<Zeroizing<[u8; 32]>, VaultError> {
    let pwd_len = u32::try_from(password.len())
        .map_err(|_| VaultError::InvalidParam("password too long"))?;
    let mut hasher = Sha256::new();
    hasher.update(COMPOSITE_KDF_DOMAIN);
    hasher.update(pwd_len.to_be_bytes());
    hasher.update(password);
    hasher.update(keyfile_material);
    let mut digest = Zeroizing::new([0u8; 32]);
    let finalized = hasher.finalize();
    digest.copy_from_slice(&finalized);
    Ok(digest)
}

/// Derives the 32-byte PDK using Argon2id, composing password + optional keyfile via `O4-A`.
pub(crate) fn derive_pdk(
    password: &[u8],
    keyfile_material: Option<&[u8; KEY_LEN]>,
    salt: &[u8],
    memory_kb: u32,
    iterations: u32,
    parallelism: u32,
) -> Result<Zeroizing<[u8; KEY_LEN]>, VaultError> {
    let pdk_vec = match keyfile_material {
        Some(kf) => {
            let composite = derive_composite_kdf_input(password, kf)?;
            derive_argon2id_raw(
                composite.as_ref(),
                salt,
                memory_kb,
                iterations,
                parallelism,
                KEY_LEN,
            )?
        }
        None => derive_argon2id_raw(
            password,
            salt,
            memory_kb,
            iterations,
            parallelism,
            KEY_LEN,
        )?,
    };
    let mut pdk = Zeroizing::new([0u8; KEY_LEN]);
    pdk.copy_from_slice(&pdk_vec[..KEY_LEN]);
    Ok(pdk)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn rfc9106_params_argon2id_matches_reference_vector_without_secret_or_ad() {
        let password = [0x01u8; 32];
        let salt = [0x02u8; 16];
        let expected: [u8; 32] = [
            0x03, 0xaa, 0xb9, 0x65, 0xc1, 0x20, 0x01, 0xc9,
            0xd7, 0xd0, 0xd2, 0xde, 0x33, 0x19, 0x2c, 0x04,
            0x94, 0xb6, 0x84, 0xbb, 0x14, 0x81, 0x96, 0xd7,
            0x3c, 0x1d, 0xf1, 0xac, 0xaf, 0x6d, 0x0c, 0x2e,
        ];

        let actual = derive_argon2id_raw(&password, &salt, 32, 3, 4, 32)
            .expect("Argon2id vector derivation should succeed");
        assert_eq!(actual.as_slice(), &expected);
    }

    #[test]
    fn huge_memory_returns_oom_instead_of_aborting() {
        let err = derive_argon2id_raw(b"secret", b"saltsaltsalt1234", u32::MAX, 3, 2, 32)
            .expect_err("impossibly large allocation must return OutOfMemory");
        assert!(matches!(err, VaultError::OutOfMemory));
    }

    #[test]
    fn invalid_parameters_return_invalid_param() {
        assert!(matches!(
            derive_argon2id_raw(b"pw", b"12345678", 0, 3, 2, 32),
            Err(VaultError::InvalidParam(_))
        ));
        assert!(matches!(
            derive_argon2id_raw(b"pw", b"12345678", 64, 0, 2, 32),
            Err(VaultError::InvalidParam(_))
        ));
        assert!(matches!(
            derive_argon2id_raw(b"pw", b"12345678", 64, 3, 0, 32),
            Err(VaultError::InvalidParam(_))
        ));
        assert!(matches!(
            derive_argon2id_raw(b"pw", b"12345678", 64, 3, 2, 0),
            Err(VaultError::InvalidParam(_))
        ));
    }

    #[test]
    fn composite_kdf_input_matches_reference_vector_and_is_length_prefixed() {
        let kf = [0x42u8; KEY_LEN];
        let digest = derive_composite_kdf_input(b"test-password", &kf).unwrap();
        let expected: [u8; 32] = [
            0xa9, 0x9c, 0xf5, 0xa6, 0x64, 0x09, 0x98, 0xfd,
            0x7c, 0x7e, 0x00, 0xe4, 0x9f, 0x5b, 0xc0, 0x1d,
            0x9b, 0x32, 0x6d, 0xf8, 0x27, 0xe7, 0x12, 0x88,
            0x1d, 0x6a, 0x84, 0xb2, 0x97, 0xcc, 0x33, 0xf6,
        ];
        assert_eq!(digest.as_ref(), &expected);

        let other_kf = [0x43u8; KEY_LEN];
        let digest_other_kf = derive_composite_kdf_input(b"test-password", &other_kf).unwrap();
        assert_ne!(digest.as_ref(), digest_other_kf.as_ref());

        // Length prefix prevents boundary collisions between password and keyfile material.
        let d1 = derive_composite_kdf_input(b"ab", &[0x01u8; KEY_LEN]).unwrap();
        let mut shifted_kf = [0x01u8; KEY_LEN];
        shifted_kf[0] = b'b';
        let d2 = derive_composite_kdf_input(b"a", &shifted_kf).unwrap();
        assert_ne!(d1.as_ref(), d2.as_ref());
    }

    #[test]
    fn derive_pdk_preserves_password_only_and_matches_composite_argon2id() {
        let salt = [0x11u8; 16];
        let pw = b"pw";
        let legacy_raw = derive_argon2id_raw(pw, &salt, 32, 1, 1, KEY_LEN).unwrap();
        let pdk_no_kf = derive_pdk(pw, None, &salt, 32, 1, 1).unwrap();
        assert_eq!(pdk_no_kf.as_slice(), legacy_raw.as_slice());

        let kf = [0x22u8; KEY_LEN];
        let composite = derive_composite_kdf_input(pw, &kf).unwrap();
        let composite_raw =
            derive_argon2id_raw(composite.as_ref(), &salt, 32, 1, 1, KEY_LEN).unwrap();
        let pdk_with_kf = derive_pdk(pw, Some(&kf), &salt, 32, 1, 1).unwrap();
        assert_eq!(pdk_with_kf.as_slice(), composite_raw.as_slice());
        assert_ne!(pdk_no_kf.as_slice(), pdk_with_kf.as_slice());
    }
}

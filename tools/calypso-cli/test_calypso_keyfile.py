#!/usr/bin/env python3
"""
ADR 0012 Phase 4 tests: Desktop CLI keyfile parity (O7-A).

Covers the composite KDF golden vectors shared with Rust
(``rust/calypso-argon2/src/session_tests.rs``), ``.keyx``/arbitrary-file
normalization mirroring ``VaultKeyfileParser``, explicit ``version == 1``
validation, the ``-f``/``--keyfile`` workflow (including the Phase 3.5
empty-secret parity), cloud-sync warning, and strict non-persistence of the
keyfile path.
"""

import argparse
import hashlib
import io
import subprocess
import sys
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path
from unittest import mock

import calypso_vault as cv
from test_calypso_vault import create_test_vault_file, decrypt_bin_for_test, make_keyx_bytes


class TestCalypsoKeyfileCLI(unittest.TestCase):
    def setUp(self):
        self.tmpdir = tempfile.TemporaryDirectory()
        self.root = Path(self.tmpdir.name)
        self.desktop = self.root / "Desktop"
        self.desktop.mkdir(parents=True, exist_ok=True)
        self.secret = "calypso-golden-pass"
        self.material = bytes(range(32))
        self.vmk = bytes([0x44] * 32)
        self.kek = bytes([0x55] * 32)

        vault_dir = self.root / "ExternalUSB" / "Secrets"
        vault_dir.mkdir(parents=True, exist_ok=True)
        self.keyfile_vault_file = vault_dir / "vault"
        create_test_vault_file(
            self.keyfile_vault_file,
            self.secret,
            vmk=self.vmk,
            kek=self.kek,
            keyfile_material=self.material,
        )
        self.password_vault_file = vault_dir / "vault-password-only"
        create_test_vault_file(
            self.password_vault_file,
            self.secret,
            vmk=self.vmk,
            kek=self.kek,
        )

        self.keyx_path = self.root / "backup.keyx"
        self.keyx_path.write_bytes(make_keyx_bytes(self.material))

    def tearDown(self):
        self.tmpdir.cleanup()

    def _unlock_args(self, vault_file, secret=None, keyfile=None, pattern=None):
        return argparse.Namespace(
            vault=str(vault_file),
            secret=secret,
            pattern=pattern,
            keyfile=keyfile,
        )

    # -- Composite KDF golden vectors (Rust parity) -------------------------

    def test_composite_kdf_matches_rust_golden_vectors(self):
        # argon2_kdf.rs: composite input for "test-password" + 0x42 material.
        digest = cv.derive_composite_secret("test-password", bytes([0x42] * 32))
        self.assertEqual(
            bytes(digest).hex(),
            "a99cf5a6640998fd7c7e00e49f5bc01d9b326df827e712881d6a84b297cc33f6",
        )
        cv.zeroize_buffer(digest)
        self.assertEqual(bytes(digest), bytes(32))

        # session_tests.rs: composite input + PDK for the golden header.
        composite = cv.derive_composite_secret(self.secret, self.material)
        self.assertEqual(
            bytes(composite).hex(),
            "0ac7fd57999eaf54eab7b8b93d41f8af4c1b3e362ee649e6412b9e247ae885e5",
        )
        from argon2.low_level import Type, hash_secret_raw

        try:
            pdk = hash_secret_raw(
                secret=bytes(composite),
                salt=bytes(range(0x10, 0x20)),
                time_cost=1,
                memory_cost=8192,
                parallelism=1,
                hash_len=32,
                type=Type.ID,
            )
        finally:
            cv.zeroize_buffer(composite)
        self.assertEqual(
            pdk.hex(),
            "ac8048b814bce4d51deee94cf89518d71e70decf6ac572991a8b526134275f69",
        )

        # Length prefix prevents password/material boundary collisions.
        self.assertNotEqual(
            bytes(cv.derive_composite_secret("ab", bytes([0x01] * 32))),
            bytes(cv.derive_composite_secret("a", b"b" + bytes([0x01] * 31))),
        )
        # Empty secret is a valid composite input (keyfile-only, D1 amended).
        self.assertEqual(len(cv.derive_composite_secret("", self.material)), 32)
        with self.assertRaises(ValueError):
            cv.derive_composite_secret(self.secret, b"too-short")

    # -- Vault header with keyfile ------------------------------------------

    def test_keyfile_vault_header_unlock_and_rejections(self):
        raw = self.keyfile_vault_file.read_bytes()

        material_copy = bytearray(self.material)
        keys = cv.unwrap_vault_keys(raw, self.secret, material_copy)
        self.assertEqual((keys.vmk, keys.kek), (self.vmk, self.kek))
        # Caller-owned material must survive unwrap (retry-loop reuse);
        # the caller zeroizes it when the unlock flow is done.
        self.assertEqual(bytes(material_copy), self.material)

        self.assertEqual(
            cv.unlock_vault_header_bytes(raw, self.secret, self.material), self.kek
        )
        with self.assertRaises(ValueError):
            cv.unwrap_vault_keys(raw, self.secret)  # missing keyfile
        wrong_material = bytearray(self.material)
        wrong_material[31] ^= 0x01
        with self.assertRaises(ValueError):
            cv.unwrap_vault_keys(raw, self.secret, wrong_material)
        with self.assertRaises(ValueError):
            cv.unwrap_vault_keys(raw, "wrong-pass", self.material)
        with self.assertRaises(ValueError):
            cv.unwrap_vault_keys(raw, self.secret, b"short")

        # Password-only v1 headers keep working unchanged (backward compat).
        password_keys = cv.unwrap_vault_keys(
            self.password_vault_file.read_bytes(), self.secret
        )
        self.assertEqual((password_keys.vmk, password_keys.kek), (self.vmk, self.kek))

    def test_vault_header_version_must_be_one(self):
        raw = bytearray(self.password_vault_file.read_bytes())
        self.assertEqual(cv.unwrap_vault_keys(bytes(raw), self.secret).kek, self.kek)
        raw[5] = 2
        with self.assertRaises(ValueError) as ctx:
            cv.unwrap_vault_keys(bytes(raw), self.secret)
        self.assertIn("version", str(ctx.exception).lower())

    # -- .keyx parsing -------------------------------------------------------

    def test_parse_keyx_valid_whitespace_and_missing_hash(self):
        parsed = cv.parse_keyx_file(self.keyx_path)
        self.assertEqual(bytes(parsed), self.material)

        # Whitespace inside <Data> is stripped before hex decoding.
        spaced_hex = " ".join(
            self.material.hex()[i:i + 4] for i in range(0, 64, 4)
        ).upper()
        spaced = make_keyx_bytes(self.material).decode().replace(
            self.material.hex().upper(), spaced_hex
        )
        self.assertEqual(bytes(cv.parse_keyx_bytes(spaced.encode())), self.material)

        # No Hash attribute: accepted without verification (Kotlin parity).
        no_hash = make_keyx_bytes(self.material).decode().replace(
            f' Hash="{hashlib.sha256(self.material).digest()[:4].hex().upper()}"', ""
        )
        self.assertEqual(bytes(cv.parse_keyx_bytes(no_hash.encode())), self.material)

        # BOM + <KeyFile probe detection without a .keyx extension.
        bom_path = self.root / "keyfile.dat"
        bom_path.write_bytes(b"\xef\xbb\xbf" + make_keyx_bytes(self.material))
        self.assertEqual(bytes(cv.parse_keyx_file(bom_path)), self.material)

    def test_parse_keyx_rejections(self):
        corrupt_hash = self.root / "corrupt.keyx"
        real_hash = hashlib.sha256(self.material).digest()[:4].hex().upper()
        wrong_hash = "00000000" if real_hash != "00000000" else "11111111"
        corrupt_hash.write_bytes(make_keyx_bytes(self.material, hash_hex=wrong_hash))
        with self.assertRaises(ValueError):
            cv.parse_keyx_file(corrupt_hash)

        wrong_version = self.root / "v1.keyx"
        wrong_version.write_bytes(
            make_keyx_bytes(self.material).replace(b"2.0", b"1.0")
        )
        with self.assertRaises(ValueError):
            cv.parse_keyx_file(wrong_version)

        oversized = self.root / "oversized.keyx"
        oversized.write_bytes(make_keyx_bytes(self.material) + b" " * (70 * 1024))
        with self.assertRaises(ValueError):
            cv.parse_keyx_file(oversized)

        with_dtd = self.root / "dtd.keyx"
        payload = make_keyx_bytes(self.material).decode().replace(
            "<KeyFile>",
            '<!DOCTYPE KeyFile [<!ENTITY evil "expansion">]>\n<KeyFile>',
        )
        with_dtd.write_text(payload, encoding="utf-8")
        with self.assertRaises(ValueError):
            cv.parse_keyx_file(with_dtd)

    # -- Arbitrary-file normalization ----------------------------------------

    def test_parse_arbitrary_file_streaming_and_rejections(self):
        content = bytes((i * 7 + 3) & 0xFF for i in range(200_000))
        arbitrary = self.root / "photo.jpg"
        arbitrary.write_bytes(content)
        self.assertEqual(
            bytes(cv.parse_keyx_file(arbitrary)), hashlib.sha256(content).digest()
        )

        empty = self.root / "empty.bin"
        empty.write_bytes(b"")
        with self.assertRaises(ValueError):
            cv.parse_keyx_file(empty)

        with self.assertRaises(FileNotFoundError):
            cv.parse_keyx_file(self.root / "missing.keyx")

        # A .keyx extension forces XML parsing; garbage is not hashed.
        garbage = self.root / "garbage.keyx"
        garbage.write_bytes(b"not xml at all")
        with self.assertRaises(ValueError):
            cv.parse_keyx_file(garbage)

    # -- Workflow: -f/--keyfile, empty secret, non-persistence ---------------

    def test_unlock_with_keyfile_flag_and_empty_secret_never_persists_path(self):
        empty_secret_vault = self.keyfile_vault_file.parent / "vault-empty-secret"
        create_test_vault_file(
            empty_secret_vault,
            "",
            vmk=self.vmk,
            kek=self.kek,
            keyfile_material=self.material,
        )
        args = self._unlock_args(empty_secret_vault, secret="", keyfile=str(self.keyx_path))
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                redirect_stdout(io.StringIO()):
            keys, unlocked_path = cv.unlock_master_key_with_path(args)
        self.assertEqual((keys.vmk, keys.kek), (self.vmk, self.kek))
        self.assertEqual(unlocked_path, empty_secret_vault.resolve())

        # Strict non-persistence (D2): the config dir remembers only the
        # vault path; the keyfile path appears in no persisted file.
        config_dir = self.desktop / ".calypso-cli"
        persisted = "\n".join(
            p.read_text(encoding="utf-8") for p in config_dir.iterdir()
        )
        self.assertIn(str(empty_secret_vault), persisted)
        self.assertNotIn(str(self.keyx_path), persisted)
        self.assertNotIn("backup.keyx", persisted)

    def test_empty_secret_without_keyfile_is_rejected_with_hint(self):
        args = self._unlock_args(self.password_vault_file, secret="")
        stderr = io.StringIO()
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                mock.patch("sys.stdin.isatty", return_value=False), \
                redirect_stderr(stderr), redirect_stdout(io.StringIO()):
            with self.assertRaises(SystemExit) as ctx:
                cv.unlock_master_key_with_path(args)
        self.assertEqual(ctx.exception.code, 1)
        self.assertIn("-f/--keyfile", stderr.getvalue())

    def test_unreadable_keyfile_exits_with_error(self):
        args = self._unlock_args(
            self.keyfile_vault_file,
            secret=self.secret,
            keyfile=str(self.root / "does-not-exist.keyx"),
        )
        stderr = io.StringIO()
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                redirect_stderr(stderr), redirect_stdout(io.StringIO()):
            with self.assertRaises(SystemExit) as ctx:
                cv.unlock_master_key_with_path(args)
        self.assertEqual(ctx.exception.code, 1)
        self.assertIn("Could not read keyfile", stderr.getvalue())

    def test_cloud_synced_keyfile_warns(self):
        synced_dir = self.root / "OneDrive"
        synced_dir.mkdir(parents=True, exist_ok=True)
        synced_keyx = synced_dir / "backup.keyx"
        synced_keyx.write_bytes(make_keyx_bytes(self.material))
        args = self._unlock_args(
            self.keyfile_vault_file, secret=self.secret, keyfile=str(synced_keyx)
        )
        stdout = io.StringIO()
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                redirect_stdout(stdout):
            keys, _ = cv.unlock_master_key_with_path(args)
        self.assertEqual(keys.kek, self.kek)
        self.assertIn("Cloud-synced folder detected", stdout.getvalue())

    # -- Workflow: interactive prompt -----------------------------------------

    def test_interactive_keyfile_prompt_unlocks_and_skip_still_works(self):
        # Prompted keyfile path + interactive empty secret (keyfile-only).
        empty_secret_vault = self.keyfile_vault_file.parent / "vault-empty-secret"
        create_test_vault_file(
            empty_secret_vault,
            "",
            vmk=self.vmk,
            kek=self.kek,
            keyfile_material=self.material,
        )
        args = self._unlock_args(empty_secret_vault)
        stdout = io.StringIO()
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                mock.patch("sys.stdin.isatty", return_value=True), \
                mock.patch("builtins.input", side_effect=[str(self.keyx_path)]), \
                mock.patch("getpass.getpass", side_effect=[""]), \
                redirect_stdout(stdout):
            keys, _ = cv.unlock_master_key_with_path(args)
        self.assertEqual((keys.vmk, keys.kek), (self.vmk, self.kek))
        self.assertIn("Keyfile selected", stdout.getvalue())

        # Enter at the keyfile prompt skips it; password-only unlock unchanged.
        args = self._unlock_args(self.password_vault_file)
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                mock.patch("sys.stdin.isatty", return_value=True), \
                mock.patch("builtins.input", side_effect=[""]), \
                mock.patch("getpass.getpass", side_effect=[self.secret]), \
                redirect_stdout(io.StringIO()):
            keys, _ = cv.unlock_master_key_with_path(args)
        self.assertEqual(keys.kek, self.kek)

    def test_encrypt_mode_into_keyfile_vault(self):
        input_dir = self.root / "To_Encrypt"
        input_dir.mkdir(parents=True, exist_ok=True)
        photo = input_dir / "golden.jpg"
        payload = b"keyfile-vault-payload"
        photo.write_bytes(payload)
        vault_dir = self.keyfile_vault_file.parent

        args = argparse.Namespace(
            encrypt=True,
            vault=str(self.keyfile_vault_file),
            input=str(input_dir),
            output=str(vault_dir),
            secret=self.secret,
            pattern=None,
            keyfile=str(self.keyx_path),
            delete_source=False,
        )
        with mock.patch.object(cv, "get_desktop_dir", return_value=self.desktop), \
                redirect_stdout(io.StringIO()):
            cv.run_encrypt_mode(args, self.desktop)

        bins = list(vault_dir.rglob("*.bin"))
        self.assertEqual(len(bins), 1)
        self.assertEqual(decrypt_bin_for_test(bins[0], self.kek)["payload"], payload)

    def test_cli_help_advertises_keyfile_flag(self):
        proc = subprocess.run(
            [sys.executable, str(Path(cv.__file__)), "-h"],
            capture_output=True,
            text=True,
            timeout=60,
        )
        self.assertEqual(proc.returncode, 0)
        self.assertIn("-f", proc.stdout)
        self.assertIn("--keyfile", proc.stdout)


if __name__ == "__main__":
    unittest.main(verbosity=2)

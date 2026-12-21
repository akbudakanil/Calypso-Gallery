"""
Regression tests for streaming disk staging, atomic metadata fsync, and MTP bridge data-loss guards.
"""

import argparse
import io
import os
import secrets
import shutil
import tempfile
import unittest
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

import calypso_media
import calypso_vault as cv
from test_calypso_vault import create_test_vault_file, parse_container


class CalypsoMtpAndStagingSafetyTests(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="calypso_mtp_safety_"))
        self.desktop = self.root / "Desktop"
        self.desktop.mkdir()
        self.secret = "safety-secret-99"
        self.vmk = bytes(range(1, 33))
        self.kek = bytes(range(101, 133))
        self.vault_dir = self.root / "VaultOut"
        self.vault_dir.mkdir()
        self.vault_file = self.root / "Secrets" / "vault"
        self.vault_file.parent.mkdir(parents=True)
        create_test_vault_file(self.vault_file, self.secret, self.vmk, kek=self.kek)

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def _make_args(self, input_path: Path, output_dir: Path, delete_source: bool = False):
        return argparse.Namespace(
            input=str(input_path),
            output=str(output_dir),
            vault=str(self.vault_file),
            secret=self.secret,
            pattern=None,
            keyfile=None,
            delete_source=delete_source,
        )

    def test_encrypt_file_streams_via_staging_and_cleans_up_on_midstream_failure(self):
        src = self.root / "multi_segment.mp4"
        payload = bytes((i * 13 + 7) & 0xFF for i in range(600_000))
        src.write_bytes(payload)

        out_bin = cv.encrypt_file(src, self.vault_dir, self.kek)
        self.assertTrue(out_bin.is_file())
        self.assertEqual(list(self.vault_dir.glob(".stage_*")), [])
        parsed = parse_container(out_bin.read_bytes(), self.kek)
        self.assertEqual(parsed["payload"], payload)

        # Simulate an interrupted read mid-encryption: no partial .bin or leftover .stage_* may remain
        existing_bins = set(self.vault_dir.glob("*.bin"))
        def _boom(_chunk_len):
            raise IOError("simulated USB disconnect mid-stream")

        with self.assertRaises(IOError):
            calypso_media.encrypt_file(src, self.vault_dir, self.kek, on_chunk_processed=_boom)

        self.assertEqual(set(self.vault_dir.glob("*.bin")), existing_bins)
        self.assertEqual(list(self.vault_dir.glob(".stage_*")), [])

    def test_folder_meta_and_pending_sync_leave_no_temp_files(self):
        album_dir = self.vault_dir / "a1b2c3"
        album_dir.mkdir()
        cv.write_encrypted_folder_meta(album_dir, "Summer Trip", self.vmk, vault_dir=self.vault_dir)
        self.assertEqual(cv.read_raw_folder_meta(album_dir / ".meta", self.vmk), "Summer Trip")
        self.assertEqual(list(album_dir.glob(".meta.*.tmp")), [])

        fake_bin = album_dir / f"{secrets.token_hex(8)}.bin"
        fake_bin.write_bytes(b"placeholder")
        manifest = cv.append_pending_sync_entries(self.vault_dir, [fake_bin])
        self.assertIsNotNone(manifest)
        self.assertEqual(list(self.vault_dir.glob("pending_sync.*.tmp")), [])

    def test_temporary_mtp_bridge_never_wipes_plaintext_sources_before_phone_push(self):
        in_dir = self.root / "To_Encrypt"
        in_dir.mkdir()
        src_photo = in_dir / "precious.jpg"
        orig_bytes = b"precious-family-photo-bytes"
        src_photo.write_bytes(orig_bytes)

        temp_bridge_root = self.root / "tmp_mtp_bridge" / "CLI"
        temp_bridge_out = temp_bridge_root / "bridge_01"
        temp_bridge_out.mkdir(parents=True)

        buf = io.StringIO()
        with mock.patch.dict(os.environ, {"CALYPSO_BRIDGE_ROOT": str(temp_bridge_root)}, clear=False), \
             mock.patch("sys.stdin.isatty", return_value=True), \
             mock.patch("builtins.input", side_effect=AssertionError("Must not prompt to wipe during temp MTP bridge run")), \
             redirect_stdout(buf):
            cv.run_encrypt_mode(
                self._make_args(in_dir, output_dir=temp_bridge_out, delete_source=True),
                self.desktop,
            )

        self.assertTrue(src_photo.is_file(), "Plaintext source must survive until MTP push succeeds")
        self.assertEqual(src_photo.read_bytes(), orig_bytes)
        self.assertIn("Source wipe skipped for safety", buf.getvalue())
        created_bins = list(temp_bridge_out.rglob("*.bin"))
        self.assertEqual(len(created_bins), 1)

    def test_run_sh_preserves_bridge_temp_when_mtp_push_fails(self):
        run_sh = (Path(__file__).resolve().parent / "run.sh").read_text(encoding="utf-8")
        push_block = run_sh.split("copy_bridge_tree()", 1)[1]
        self.assertIn('if copy_bridge_tree "$CALYPSO_BRIDGE_ROOT" "$PHONE_CLI"; then', push_block)
        self.assertNotIn(
            '    if ! copy_bridge_tree "$CALYPSO_BRIDGE_ROOT" "$PHONE_CLI"; then\n'
            '        echo "[Phone] Could not copy a bridge back; copy it manually."\n'
            '        CLI_RC=1\n'
            '    fi\n'
            '    rm -rf "$BRIDGE_TEMP"',
            run_sh,
        )


if __name__ == "__main__":
    unittest.main()

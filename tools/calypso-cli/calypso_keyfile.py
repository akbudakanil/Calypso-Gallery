"""
Keyfile normalization (ADR 0012 O5-A) and composite KDF input (O4-A).

Mirrors the Android ``VaultKeyfileParser``: KeePass 2.x XML v2.0 ``.keyx``
files are parsed with a 64 KiB ceiling and a pre-KDF ``Hash`` check, while any
other user-selected file is normalized through streaming SHA-256. Either way
the result is exactly 32 bytes of key material, returned as a mutable
``bytearray`` so the caller can (and must) zero it after use.
"""

import hashlib
import hmac
import struct
import xml.etree.ElementTree as ET
from pathlib import Path

from calypso_i18n import COMPOSITE_KDF_DOMAIN

KEYFILE_MATERIAL_BYTES = 32
MAX_KEYX_XML_BYTES = 64 * 1024
STREAM_CHUNK_BYTES = 64 * 1024
_KEYX_PROBE_BYTES = 512
_HASH_PREFIX_BYTES = 4
_KEYX_VERSION = "2.0"
_UTF8_BOM = b"\xef\xbb\xbf"


def zeroize_buffer(buffer: bytearray | None) -> None:
    """Zeroes a mutable buffer in place; ``None`` and non-bytearrays are ignored."""
    if isinstance(buffer, bytearray) and buffer:
        buffer[:] = bytes(len(buffer))


def derive_composite_secret(secret, keyfile_material) -> bytearray:
    """
    Domain-separated SHA-256 pre-mix of the secret and 32-byte keyfile
    material (ADR 0012 O4-A), byte-identical to the Rust derivation in
    ``rust/calypso-argon2/src/argon2_kdf.rs``::

        SHA256("CalypsoGallery:CompositeKdf:v1" || u32_be(len(secretUtf8))
               || secretUtf8 || keyfileMaterial)

    ``secret`` may be ``str`` or bytes-like (length 0 is valid: keyfile-only
    vaults, ADR 0012 D1 as amended). ``keyfile_material`` is caller-owned and
    is not modified; the returned ``bytearray`` is caller-owned too.
    """
    material = bytes(keyfile_material)
    if len(material) != KEYFILE_MATERIAL_BYTES:
        raise ValueError("keyfile material must be exactly 32 bytes")

    secret_bytes = bytearray(
        secret.encode("utf-8") if isinstance(secret, str) else bytes(secret)
    )
    try:
        hasher = hashlib.sha256()
        hasher.update(COMPOSITE_KDF_DOMAIN)
        hasher.update(struct.pack(">I", len(secret_bytes)))
        hasher.update(secret_bytes)
        hasher.update(material)
        return bytearray(hasher.digest())
    finally:
        zeroize_buffer(secret_bytes)


def _decode_hex_exact(text: str, expected_bytes: int) -> bytearray | None:
    cleaned = "".join(text.split())
    if len(cleaned) != expected_bytes * 2:
        return None
    try:
        return bytearray(bytes.fromhex(cleaned))
    except ValueError:
        return None


def _verify_keyx_hash(key_bytes: bytearray, hash_attr: str) -> bool:
    """No ``Hash`` attribute means no check (mirrors the Kotlin parser)."""
    if not hash_attr.strip():
        return True
    expected = _decode_hex_exact(hash_attr, _HASH_PREFIX_BYTES)
    if expected is None:
        return False
    actual = hashlib.sha256(bytes(key_bytes)).digest()[:_HASH_PREFIX_BYTES]
    return hmac.compare_digest(actual, bytes(expected))


def parse_keyx_bytes(data: bytes) -> bytearray:
    """
    Parses KeePass 2.x XML v2.0 ``.keyx`` bytes into 32 bytes of key material.

    Raises ``ValueError`` for oversized/corrupt XML, a wrong version, invalid
    hex, or a ``Hash`` mismatch — always before any KDF work happens.
    """
    if len(data) > MAX_KEYX_XML_BYTES:
        raise ValueError("Keyfile exceeds the 64 KiB .keyx XML ceiling")
    if not data:
        raise ValueError("Keyfile is empty (0 bytes)")

    # Reject DTD/entity constructs up front, mirroring the Android parser.
    # ElementTree does not expand external entities, but internal ones are
    # not something a keyfile ever needs, so refuse them outright.
    text_probe = bytes(data).decode("utf-8", errors="ignore").upper()
    if "<!DOCTYPE" in text_probe or "<!ENTITY" in text_probe:
        raise ValueError("Keyfile XML must not contain a DOCTYPE or ENTITY declaration")

    try:
        root = ET.fromstring(bytes(data))
    except ET.ParseError as exc:
        raise ValueError("Invalid or unsupported keyfile XML") from exc

    if root.tag != "KeyFile":
        raise ValueError("Invalid or unsupported keyfile XML")
    version_elem = root.find("./Meta/Version")
    if version_elem is None or (version_elem.text or "").strip() != _KEYX_VERSION:
        raise ValueError("Invalid or unsupported keyfile XML version")
    data_elem = root.find("./Key/Data")
    if data_elem is None:
        raise ValueError("Invalid or unsupported keyfile XML")

    key_bytes = _decode_hex_exact("".join(data_elem.itertext()), KEYFILE_MATERIAL_BYTES)
    if key_bytes is None:
        raise ValueError("Invalid hex key material in keyfile")
    if not _verify_keyx_hash(key_bytes, data_elem.get("Hash", "")):
        zeroize_buffer(key_bytes)
        raise ValueError("Keyfile Hash mismatch")
    return key_bytes


def _looks_like_keyx(probe: bytes, filename_hint: str | None) -> bool:
    if filename_hint and filename_hint.lower().endswith(".keyx"):
        return True
    body = probe[len(_UTF8_BOM):] if probe.startswith(_UTF8_BOM) else probe
    body = body.lstrip()
    return body.startswith(b"<") and b"<KeyFile" in probe


def parse_keyx_file(path) -> bytearray:
    """
    Normalizes a ``.keyx`` file or any arbitrary user-selected file into
    32 bytes of key material (ADR 0012 O5-A).

    ``.keyx`` files (by extension or by ``<KeyFile`` probe, mirroring the
    Android parser) are XML-parsed under the 64 KiB ceiling; every other file
    is hashed with streaming SHA-256 in 64 KiB chunks so large files never
    load fully into memory. Empty files are rejected. The returned
    ``bytearray`` is caller-owned and must be zeroized after use. The file
    itself is only read, never modified.
    """
    keyfile_path = Path(path).expanduser()
    if not keyfile_path.is_file():
        raise FileNotFoundError(f"Keyfile not found: {keyfile_path}")

    with open(keyfile_path, "rb") as fh:
        probe = fh.read(_KEYX_PROBE_BYTES)
        if not probe:
            raise ValueError("Keyfile is empty (0 bytes)")

        if _looks_like_keyx(probe, keyfile_path.name):
            buffer = bytearray(probe)
            try:
                while True:
                    chunk = fh.read(STREAM_CHUNK_BYTES)
                    if not chunk:
                        break
                    buffer.extend(chunk)
                    if len(buffer) > MAX_KEYX_XML_BYTES:
                        raise ValueError("Keyfile exceeds the 64 KiB .keyx XML ceiling")
                return parse_keyx_bytes(bytes(buffer))
            finally:
                zeroize_buffer(buffer)

        hasher = hashlib.sha256(probe)
        while True:
            chunk = fh.read(STREAM_CHUNK_BYTES)
            if not chunk:
                break
            hasher.update(chunk)
        return bytearray(hasher.digest())


# Descriptive alias: this normalizes arbitrary files too, not only .keyx.
load_keyfile_material = parse_keyx_file

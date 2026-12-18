#!/usr/bin/env python3
"""Generate and verify AETHERD1 binary delta patches between two signed APKs.

Uses bsdiff4 for high-ratio suffix-array diffing, then converts its bzip2
streams and sign-magnitude `offtin` control triples into standard gzip streams
and big-endian signed int64 triples so Android can apply them in pure Kotlin
using only `java.util.zip.GZIPInputStream` and `RandomAccessFile` (~1 MB RAM).

Format (AETHERD1, big-endian header = 40 bytes):
  0..7   : ASCII magic b"AETHERD1"
  8..15  : int64 new_size
  16..23 : int64 ctrl_gzip_len
  24..31 : int64 diff_gzip_len
  32..39 : int64 extra_gzip_len
  ...    : ctrl_gzip (array of >qqq triples: add_len, copy_len, seek_offset)
  ...    : diff_gzip (raw unsigned byte deltas)
  ...    : extra_gzip (raw literal bytes)
"""

import bz2
import gzip
import hashlib
import os
import struct
import sys

MAGIC_BSDIFF40 = b"BSDIFF40"
MAGIC_AETHERD1 = b"AETHERD1"


def offtin(buf: bytes, offset: int = 0) -> int:
    """Decode bsdiff4 8-byte little-endian sign-magnitude integer."""
    y = buf[offset + 7] & 0x7F
    for i in range(6, -1, -1):
        y = (y * 256) + buf[offset + i]
    if buf[offset + 7] & 0x80:
        y = -y
    return y


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def convert_bsdiff_to_aetherd1(bsdiff_bytes: bytes) -> bytes:
    if len(bsdiff_bytes) < 32 or bsdiff_bytes[:8] != MAGIC_BSDIFF40:
        raise ValueError("Invalid BSDIFF40 stream")

    ctrl_len = offtin(bsdiff_bytes, 8)
    diff_len = offtin(bsdiff_bytes, 16)
    new_size = offtin(bsdiff_bytes, 24)
    if ctrl_len < 0 or diff_len < 0 or new_size < 0:
        raise ValueError("Corrupt BSDIFF40 header lengths")

    ctrl_start = 32
    diff_start = ctrl_start + ctrl_len
    extra_start = diff_start + diff_len
    if extra_start > len(bsdiff_bytes):
        raise ValueError("Truncated BSDIFF40 stream")

    ctrl_raw = bz2.decompress(bsdiff_bytes[ctrl_start:diff_start])
    diff_raw = bz2.decompress(bsdiff_bytes[diff_start:extra_start])
    extra_raw = bz2.decompress(bsdiff_bytes[extra_start:])

    if len(ctrl_raw) % 24 != 0:
        raise ValueError(f"Invalid bsdiff control block size: {len(ctrl_raw)}")

    ctrl_be = bytearray(len(ctrl_raw))
    for off in range(0, len(ctrl_raw), 24):
        add_len = offtin(ctrl_raw, off)
        copy_len = offtin(ctrl_raw, off + 8)
        seek_off = offtin(ctrl_raw, off + 16)
        struct.pack_into(">qqq", ctrl_be, off, add_len, copy_len, seek_off)

    ctrl_gz = gzip.compress(bytes(ctrl_be), compresslevel=9, mtime=0)
    diff_gz = gzip.compress(diff_raw, compresslevel=9, mtime=0)
    extra_gz = gzip.compress(extra_raw, compresslevel=9, mtime=0)

    header = struct.pack(
        ">8sqqqq",
        MAGIC_AETHERD1,
        new_size,
        len(ctrl_gz),
        len(diff_gz),
        len(extra_gz),
    )
    return header + ctrl_gz + diff_gz + extra_gz


def apply_aetherd1_bytes(old_bytes: bytes, patch_bytes: bytes) -> bytes:
    if len(patch_bytes) < 40 or patch_bytes[:8] != MAGIC_AETHERD1:
        raise ValueError("Invalid AETHERD1 magic")

    new_size, ctrl_gz_len, diff_gz_len, extra_gz_len = struct.unpack_from(">qqqq", patch_bytes, 8)
    if 40 + ctrl_gz_len + diff_gz_len + extra_gz_len != len(patch_bytes):
        raise ValueError("AETHERD1 payload length mismatch")

    p1 = 40 + ctrl_gz_len
    p2 = p1 + diff_gz_len
    ctrl = gzip.decompress(patch_bytes[40:p1])
    diff = gzip.decompress(patch_bytes[p1:p2])
    extra = gzip.decompress(patch_bytes[p2:])

    out = bytearray(new_size)
    old_len = len(old_bytes)
    old_pos = 0
    new_pos = 0
    diff_pos = 0
    extra_pos = 0
    ctrl_pos = 0

    while new_pos < new_size:
        add_len, copy_len, seek_off = struct.unpack_from(">qqq", ctrl, ctrl_pos)
        ctrl_pos += 24
        if add_len < 0 or copy_len < 0 or new_pos + add_len + copy_len > new_size:
            raise ValueError("Corrupt AETHERD1 control triple")

        if add_len > 0:
            # Copy diff slice then add overlapping old bytes mod 256
            d_slice = diff[diff_pos : diff_pos + add_len]
            if len(d_slice) != add_len:
                raise ValueError("Unexpected EOF in diff stream")
            out[new_pos : new_pos + add_len] = d_slice
            start_i = max(0, -old_pos)
            end_i = min(add_len, old_len - old_pos)
            if not any(d_slice) and start_i < end_i:
                out[new_pos + start_i : new_pos + end_i] = old_bytes[
                    old_pos + start_i : old_pos + end_i
                ]
            else:
                for i in range(start_i, end_i):
                    out[new_pos + i] = (out[new_pos + i] + old_bytes[old_pos + i]) & 0xFF
            new_pos += add_len
            old_pos += add_len
            diff_pos += add_len

        if copy_len > 0:
            e_slice = extra[extra_pos : extra_pos + copy_len]
            if len(e_slice) != copy_len:
                raise ValueError("Unexpected EOF in extra stream")
            out[new_pos : new_pos + copy_len] = e_slice
            new_pos += copy_len
            extra_pos += copy_len

        old_pos += seek_off

    return bytes(out)


def main() -> int:
    if len(sys.argv) == 5 and sys.argv[1] == "--verify":
        old_path, patch_path, new_path = sys.argv[2], sys.argv[3], sys.argv[4]
        with open(old_path, "rb") as f:
            old_bytes = f.read()
        with open(patch_path, "rb") as f:
            patch_bytes = f.read()
        rebuilt = apply_aetherd1_bytes(old_bytes, patch_bytes)
        expected = sha256_file(new_path)
        actual = hashlib.sha256(rebuilt).hexdigest()
        if actual != expected:
            print(f"VERIFY FAILED: expected {expected}, got {actual}", file=sys.stderr)
            return 1
        print(f"VERIFY OK: {actual}")
        return 0

    if len(sys.argv) != 4:
        print("Usage: make_delta_patch.py <old.apk> <new.apk> <out.adpatch>", file=sys.stderr)
        return 2

    import bsdiff4  # Imported lazily so --verify works without bsdiff4 installed

    old_path, new_path, out_path = sys.argv[1], sys.argv[2], sys.argv[3]
    with open(old_path, "rb") as f:
        old_bytes = f.read()
    with open(new_path, "rb") as f:
        new_bytes = f.read()

    raw_bsdiff = bsdiff4.diff(old_bytes, new_bytes)
    patch_bytes = convert_bsdiff_to_aetherd1(raw_bsdiff)

    # Self-verify bit-for-bit reconstruction before writing final artifact.
    rebuilt = apply_aetherd1_bytes(old_bytes, patch_bytes)
    expected_sha = hashlib.sha256(new_bytes).hexdigest()
    actual_sha = hashlib.sha256(rebuilt).hexdigest()
    if actual_sha != expected_sha:
        raise RuntimeError(f"Self-verification failed: {actual_sha} != {expected_sha}")

    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    with open(out_path, "wb") as f:
        f.write(patch_bytes)

    ratio = (len(patch_bytes) / len(new_bytes) * 100.0) if new_bytes else 100.0
    print(
        f"Patch created: {out_path} ({len(patch_bytes):,} bytes = {ratio:.1f}% of "
        f"{len(new_bytes):,} bytes), verified SHA-256={expected_sha[:12]}..."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

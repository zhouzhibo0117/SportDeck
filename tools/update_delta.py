#!/usr/bin/env python3
"""Reuse unchanged, already compressed entries from an installed SportDeck APK."""
import argparse
import hashlib
from pathlib import Path
import re
import struct
from zipfile import ZipFile


def spans(apk, data):
    result = {}
    with ZipFile(apk) as archive:
        for entry in archive.infolist():
            start = entry.header_offset
            name, extra = struct.unpack_from("<HH", data, start + 26)
            payload = start + 30 + name + extra
            end = payload + entry.compress_size
            if entry.filename in result or not start < payload <= end <= len(data):
                raise ValueError("Invalid ZIP entry")
            result[entry.filename] = (start, payload, end)
    return result


def verify_delta(old, new, patch):
    """Independently replay emitted wire bytes before making the recipe available."""
    if (patch[:4] != b"SDU1" or patch[4:36] != hashlib.sha256(old).digest()
            or patch[36:68] != hashlib.sha256(new).digest()):
        raise ValueError("Recipe fingerprint mismatch")
    pos, written, records = 68, 0, 0
    while pos < len(patch):
        offset, size = struct.unpack_from(">ii", patch, pos)
        pos += 8
        records += 1
        if size < 1 or offset < -1 or written + size > len(new) or records > 16384:
            raise ValueError("Recipe outside output bounds")
        if offset < 0:
            part = patch[pos:pos + size]
            pos += size
        else:
            part = old[offset:offset + size]
        if len(part) != size or part != new[written:written + size]:
            raise ValueError("Recipe did not reproduce target APK")
        written += size
    if written != len(new):
        raise ValueError("Incomplete APK")


def recent_deltas(packages, target, folder):
    """The channel retains full packages. Reuse the three most recent lower stable versions."""
    def version(path):
        match = re.fullmatch(r"SportDeck-(\d{1,4}\.\d{1,4}\.\d{1,4})\.apk", path.name)
        return tuple(map(int, match[1].split("."))) if match else ()
    current = version(target)
    if not current:
        raise ValueError("Expected the versioned SportDeck release filename")
    previous = (path for path in packages.glob("SportDeck-*.apk")
                if path.is_file() and not path.is_symlink() and () < version(path) < current)
    results = []
    for path in sorted(previous, key=version, reverse=True)[:3]:
        if target.stat().st_size - path.stat().st_size > 16 * 1024 * 1024:
            continue
        out = make_delta(path, target, folder)
        if out:
            results.append(out)
    return results


def make_delta(original, target, folder):
    match = re.fullmatch(r"SportDeck-(\d{1,4}\.\d{1,4}\.\d{1,4})\.apk", target.name)
    if not match or original.resolve() == target.resolve():
        raise ValueError("Expected distinct previous and new SportDeck APKs")
    if not all(0 < path.stat().st_size <= 64 * 1024 * 1024 for path in (original, target)):
        raise ValueError("APK exceeds update policy")
    old, new = original.read_bytes(), target.read_bytes()
    source = hashlib.sha256(old)
    patch = bytearray(b"SDU1" + source.digest() + hashlib.sha256(new).digest())
    entries, runs = spans(original, old), []
    for name, (start, payload, end) in sorted(spans(target, new).items(), key=lambda pair: pair[1]):
        if name not in entries:
            continue
        pos, body, finish = entries[name]
        if old[pos:finish] != new[start:end]:
            if old[body:finish] != new[payload:end]:
                continue
            start, pos = payload, body
        if end - start <= 16:
            continue
        if runs:
            before, after, base = runs[-1]
            gap = start - after
            if gap >= 0 and pos == base + start - before and new[after:start] == old[pos - gap:pos]:
                runs[-1] = (before, end, base)
                continue
        runs.append((start, end, pos))
    cursor = count = 0
    for start, end, pos in runs + [(len(new), len(new), 0)]:
        if cursor < start:
            patch.extend(struct.pack(">ii", -1, start - cursor))
            patch.extend(new[cursor:start])
            count += 1
        if end > start:
            patch.extend(struct.pack(">ii", pos, end - start))
            count += 1
        cursor = end
    if count > 16384 or len(patch) > 16*1024*1024 or len(patch) >= len(new):
        print("No compact recipe for this version pair. Ship the full APK.")
        return None
    verify_delta(old, new, patch)
    folder.mkdir(parents=True, exist_ok=True)
    out = folder / f"{target.stem}-from-{source.hexdigest()}.sdu"
    if out.is_symlink() or (out.exists() and out.read_bytes() != patch):
        raise ValueError("Refusing to replace an existing recipe with different bytes")
    out.write_bytes(patch)
    print(f"{out.name} {len(patch):,}/{len(new):,} bytes ({len(patch)/len(new):.2%})")
    return out


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("previous", type=Path)
    parser.add_argument("target", type=Path)
    parser.add_argument("--output-dir", type=Path, required=True)
    args = parser.parse_args()
    make_delta(args.previous, args.target, args.output_dir)

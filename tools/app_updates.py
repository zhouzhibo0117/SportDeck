#!/usr/bin/env python3
"""Sign a stable update descriptor for an already published SportDeck APK."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import unicodedata

from update_delta import recent_deltas

ROOT = Path(__file__).resolve().parents[1]
CERT = "a3199c2fae3b3b40d0d308c029c7d3e9de0cac4d2d29f219d1788d42f876c871"


def require(ok, message):
    if not ok:
        raise SystemExit(message)


def note(text, limit):
    require(text.strip() and len(text.encode("utf-16-le")) <= limit * 2 and
            all(unicodedata.category(ch) not in {"Cc", "Cf"} for ch in text), "Invalid release note")
    return text


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("apk", type=Path)
    cli.add_argument("release", type=Path, help="GitHub API release JSON")
    cli.add_argument("--key", required=True, type=Path)
    cli.add_argument("--zh", required=True)
    cli.add_argument("--en", required=True)
    cli.add_argument("--output", required=True, type=Path)
    args = cli.parse_args()
    require(ROOT not in args.key.resolve().parents and args.key.is_file(), "Keep the key outside the checkout")
    require(args.output.resolve() not in [args.key.resolve(), args.apk.resolve(), args.release.resolve()],
            "Choose a separate output file")
    source = (ROOT / "core/src/main/java/tv/sportdeck/AppRelease.java").read_text()
    key = subprocess.check_output(["openssl", "pkey", "-in", args.key, "-pubout", "-outform", "DER"])
    require(key.hex() == "".join(re.findall(r'"([a-f0-9]{8,})"', source)), "Unexpected update key")
    info = subprocess.check_output([os.environ.get("AAPT2", "aapt2"), "dump", "badging", args.apk], text=True)
    pkg = re.search(r"package: name='tv\.sportdeck\.live' versionCode='([1-9]\d*)' versionName='(\d{1,4}\.\d{1,4}\.\d{1,4})'", info)
    sdk = re.search(r"(?m)^(?:minSdk|sdk)Version:'([1-9]\d{0,2})'", info)
    require(pkg and sdk and int(pkg[1]) <= 2100000000, "Unexpected APK metadata")
    signer = ["java", "-jar", os.environ["APK_SIGNER"]] if "APK_SIGNER" in os.environ else ["apksigner"]
    report = subprocess.check_output(signer + ["verify", "--print-certs", args.apk], text=True)
    require(re.findall(r"Signer #\d+ certificate SHA-256 digest: ([a-f0-9]+)", report) == [CERT],
            "Unexpected release certificate")
    r = json.loads(args.release.read_text(encoding="utf-8"))
    require(r["draft"] is False and r["prerelease"] is False and r["tag_name"] == "v" + pkg[2],
            "Expected a published stable release")
    name = f"SportDeck-{pkg[2]}.apk"
    files = [a for a in r["assets"] if a["name"] == name]
    require(len(files) == 1 and files[0]["state"] == "uploaded", "Missing or duplicate APK")
    asset = files[0]
    size = args.apk.stat().st_size
    require(0 < size == asset["size"] <= 64 * 1024 * 1024 and 0 < asset["id"] < 10**18, "Invalid asset")
    digest = hashlib.sha256(args.apk.read_bytes()).hexdigest()
    require(asset["digest"] == "sha256:" + digest, "Local and public APK differ")
    body = "\n".join(["SportDeck-APK-1", "tv.sportdeck.live", pkg[1], pkg[2], sdk[1], str(size),
                      digest, str(asset["id"]), note(args.zh, 44), note(args.en, 80), ""]).encode()
    sig = subprocess.check_output(["openssl", "dgst", "-sha256", "-sign", args.key], input=body)
    packages = args.output.parent / "packages"
    if packages.is_dir():
        require(args.apk.name == name, "Use the public APK filename when preparing updates")
        generated = recent_deltas(packages, args.apk, args.output.parent / "patches")
        print("Verified delta recipes:", len(generated))
    args.output.write_bytes(sig.hex().encode() + b"\n" + body)
    print(name, digest)


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Sign or check a Live TV rule file with the TV's own parser and pinned public key."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile

from harness import CORE, ROOT, TEST, java_files, require, run


def verify(path, probe=False):
    jar = Path(os.environ.get("JSON_JAR", ROOT / ".gradle/json-20250107.jar")).resolve()
    require(jar)
    with tempfile.TemporaryDirectory() as classes:
        run("javac", "--release", 8, "-encoding", "UTF-8", "-cp", jar, "-d", classes,
            *java_files(CORE), TEST / "tv/sportdeck/RuleTool.java")
        run("java", "-cp", os.pathsep.join([classes, str(jar)]),
            "tv.sportdeck.RuleTool", path, *(["probe"] if probe else []))


def sign(source, output):
    location = os.getenv("SPORTDECK_RULE_KEY")
    if not location:
        raise SystemExit("Set SPORTDECK_RULE_KEY to a private key outside the source tree")
    key = Path(location).resolve()
    require(key, source)
    if ROOT in key.parents or output.resolve() in (key, source.resolve()):
        raise SystemExit("Use separate files and keep the signing key outside the source tree")
    body = source.read_bytes()
    signature = subprocess.run(["openssl", "dgst", "-sha256", "-sign", str(key)],
                               input=body, stdout=subprocess.PIPE, check=True).stdout
    with tempfile.TemporaryDirectory(dir=output.parent) as folder:
        candidate = Path(folder) / "candidate.txt"
        candidate.write_bytes(signature.hex().encode("ascii") + b"\n" + body)
        verify(candidate)
        candidate.replace(output)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["sign", "verify", "probe"])
    parser.add_argument("file", type=Path)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    if args.command == "sign":
        if args.output is None:
            parser.error("sign requires --output")
        sign(args.file.resolve(), args.output.absolute())
    else:
        if args.output:
            parser.error("--output is only used with sign")
        verify(args.file.resolve(), args.command == "probe")


if __name__ == "__main__":
    main()

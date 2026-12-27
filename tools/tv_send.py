#!/usr/bin/env python3
"""Send a public SportDeck update to a TV on the same trusted LAN. The TV checks its signature."""
import argparse
import getpass
import hashlib
import ipaddress
from pathlib import Path
import re
import socket
import struct


def read_int(stream):
    data = stream.read(4)
    if len(data) != 4:
        raise SystemExit("TV declined the session. Check the code, stable version and signed descriptor.")
    return struct.unpack(">I", data)[0]


def send(tv, code, descriptor, apk):
    address, _, port = tv.partition(":")
    addr = ipaddress.IPv4Address(address)
    if not (addr.is_private and not addr.is_unspecified and not addr.is_multicast
            and not addr.is_link_local and port.isdigit() and 0 < int(port) <= 65535):
        raise SystemExit("Enter the LAN address and port shown by SportDeck")
    if not re.fullmatch(r"[0-9]{8}", code):
        raise SystemExit("Expected eight digits from the TV")
    if descriptor.stat().st_size > 4096 or not 0 < apk.stat().st_size <= 64 * 1024 * 1024:
        raise SystemExit("Invalid app update size")
    envelope = descriptor.read_bytes()
    lines = envelope.split(b"\n")
    if (len(lines) != 12 or lines[1:3] != [b"SportDeck-APK-1", b"tv.sportdeck.live"]
            or lines[6] != str(apk.stat().st_size).encode()
            or hashlib.sha256(apk.read_bytes()).hexdigest().encode() != lines[7]):
        raise SystemExit("The APK and signed channel file do not match")
    with socket.create_connection((address, int(port)), timeout=8) as sock, \
            sock.makefile("rb") as stream, apk.open("rb") as file:
        sock.settimeout(30)
        sock.sendall(struct.pack(">4sII", b"SDL1", int(code), len(envelope)) + envelope)
        offset = read_int(stream)
        if offset > apk.stat().st_size:
            raise SystemExit("TV reported an invalid resume position")
        print(f"Sending {apk.name}, starting at byte {offset}")
        file.seek(offset)
        while block := file.read(65536):
            sock.sendall(block)
        if read_int(stream) != 0x4f4b4159:
            raise SystemExit("TV did not verify the APK")
    print("TV verified file contents. Select Install update and confirm on TV.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tv", help="address:port displayed under Updates & feedback")
    parser.add_argument("descriptor", type=Path, help="stable-v1.txt from the public update branch")
    parser.add_argument("apk", type=Path)
    args = parser.parse_args()
    try:
        send(args.tv, getpass.getpass("TV pairing code: "), args.descriptor, args.apk)
    except (OSError, ValueError) as error:
        raise SystemExit(f"Transfer failed. Check the local connection and try again. {error}") from error

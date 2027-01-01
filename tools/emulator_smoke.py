#!/usr/bin/env python3
"""Exercise an installed SportDeck build on a dedicated Android TV emulator."""
import argparse
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

from harness import app_config


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def home_actions(nodes):
    labels = (("比赛详情", "Game details"), ("看直播", "Watch live"), ("收藏", "Star"))
    row = []
    seen = set()
    for names in labels:
        for node in nodes:
            if node.get("text") in names:
                seen.add(names)
                row.append(tuple(map(int, re.findall(r"\d+", node.get("bounds", "")))))
                break
    if not row:
        print("Home action row skipped (no Spotlight game)")
        return
    require(labels[0] in seen and labels[-1] in seen, "Incomplete Home actions")
    require(all(len(box) == 4 for box in row), "Missing control bounds")
    for left, right in zip(row, row[1:]):
        gap = right[0] - left[2]
        require(0 < gap < left[3] - left[1], "Missing or oversized Home action gap")
    print(f"Home actions: {len(row)}, spacing OK")


def menu_steps(nodes, first, target):
    """Count visible rows, treating multiple choices on one line as a single D-pad stop."""
    rows = {}
    for node in nodes:
        label = node.get("text", "")
        bounds = re.fullmatch(r"\[\d+,(\d+)\]\[\d+,\d+\]", node.get("bounds", ""))
        if label and bounds:
            rows.setdefault(int(bounds[1]), []).append(label)

    def index(labels):
        matches = [i for i, top in enumerate(sorted(rows))
                   if any(text.startswith(labels) for text in rows[top])]
        require(len(matches) == 1, f"Missing or ambiguous menu row: {labels}")
        return matches[0]

    steps = index(target) - index(first)
    require(steps > 0, f"Unexpected menu order: {first}, {target}")
    return steps


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--serial", required=True, help="Explicit emulator serial from adb devices")
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--check-update", action="store_true", help="Query the public channel once")
    parser.add_argument("--direct-update", action="store_true",
                        help="Require unset system proxy fields, check the public channel and disarm LAN pairing")
    parser.add_argument("--screens", type=Path, help="Optional local screenshot directory")
    args = parser.parse_args()
    require(re.fullmatch(r"emulator-\d+", args.serial), "Expected a local Android emulator")
    package = app_config()["applicationId"]

    def adb(*command):
        return subprocess.check_output([args.adb, "-s", args.serial, *command], timeout=45)

    def shell(*command):
        return adb("shell", *command).decode("utf-8").strip()

    def keys(*buttons):
        foreground = re.search(r"mCurrentFocus=.*", shell("dumpsys", "window"))
        require(foreground and package + "/" in foreground[0], "SportDeck lost focus")
        shell("input", "keyevent", *buttons)
        time.sleep(0.45)

    def screen(name):
        raw = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        require(b"</hierarchy>" in raw, "Android did not return the view hierarchy")
        tree = ET.fromstring(raw[:raw.index(b"</hierarchy>") + len(b"</hierarchy>")])
        nodes = [node for node in tree.iter("node") if node.get("package") == package]
        require(nodes, f"Missing SportDeck controls on {name}")
        if args.screens and name != "pairing":
            args.screens.mkdir(exist_ok=True, parents=True)
            image = adb("exec-out", "screencap", "-p")
            require(image.startswith(b"\x89PNG\r\n\x1a\n"), "Invalid screenshot")
            (args.screens / (name + ".png")).write_bytes(image)
        return nodes

    def text(name):
        return "\n".join(node.get("text", "") for node in screen(name))

    require(shell("getprop", "ro.kernel.qemu") == "1", "Refusing a physical device")
    require(shell("getprop", "sys.boot_completed") == "1", "Wait for Android to finish booting")
    require("android.software.leanback" in shell("pm", "list", "features"), "Expected Android TV")
    if args.direct_update:
        for key in ("http_proxy", "global_http_proxy_host", "global_proxy_pac_url"):
            require(shell("settings", "get", "global", key) in {"", "null", ":0", "0.0.0.0:0"},
                    f"Proxy setting active: {key}")
        print("Android HTTP proxy host, port and PAC unset")
    installed = re.search(r"versionName=(\S+)", shell("dumpsys", "package", package))
    require(installed, "Install SportDeck on the emulator first")
    version = installed[1]
    result = shell("am", "start", "-S", "-W", "-n", package + "/tv.sportdeck.MainActivity")
    require("Status: ok" in result, "SportDeck did not start")
    time.sleep(3)
    home_actions(screen("home"))
    keys("MENU")
    steps = menu_steps(screen("settings"), ("界面语言", "Language"),
                       ("关于 SportDeck", "About SportDeck"))
    keys(*(["DPAD_DOWN"] * steps), "DPAD_CENTER")
    topics = screen("overview")
    overview = "\n".join(node.get("text", "") for node in topics)
    require(version in overview and not re.search(re.escape(version) + r"\s*\(\d+\)", overview),
            "Unexpected installed version on Overview")
    steps = menu_steps(topics, ("应用信息", "Overview"), ("更新与反馈", "Updates & feedback"))
    keys(*(["DPAD_DOWN"] * steps))
    updates = text("updates")
    isolated = package.endswith(".beta")
    check_button = "检查应用更新" in updates or "Check for updates" in updates
    require(version in updates and (("SportDeck Beta" in updates and not check_button)
                                   if isolated else check_button), "Unexpected update channel")
    if isolated:
        keys("DPAD_CENTER")
        require("SportDeck Beta" in text("isolated"), "Beta must stay off stable updates")
    elif args.check_update or args.direct_update:
        keys("DPAD_CENTER")
        deadline = time.monotonic() + 50
        while True:
            status = text("result")
            if not any(s in status for s in ("正在检查更新", "Checking for updates")):
                break
            require(time.monotonic() < deadline, "Update check timed out")
            time.sleep(1)
        states = ("已是最新版本", "Up to date", "本机版本较新", "Newer version installed",
                  "发现新版本", "Update available", "暂时无法确认最新版本", "Latest version unconfirmed")
        outcome = next((name for name in states if name in status), None)
        require(outcome, "No verified release response")
        require(not re.search(r"\d+\.\d+\.\d+\s*\(\d+\)", status), "Visible build code")
        print("Update check:", outcome)
    if args.direct_update and not isolated:
        keys("DPAD_RIGHT")
        pairing = text("pairing")
        require(re.search(r"\b[0-9]{8}\b", pairing)
                and re.search(r"(?:[0-9]{1,3}\.){3}[0-9]{1,3}:[0-9]+", pairing), "No pairing window")
        keys("BACK")
        closed = text("disarmed")
        require("已取消" in closed or "Cancelled" in closed, "Back did not disarm LAN")
        print("LAN receiver opened by Right and disarmed by Back")
    keys("BACK", "BACK")
    home = text("returned")
    require(all(tab in home for tab in ("比赛", "发现", "数据", "关注"))
            or all(tab in home for tab in ("Games", "Discover", "Data", "Following")),
            "Back did not restore the four main tabs")
    print(f"PASS: SportDeck {version}, About, updates and Back")


if __name__ == "__main__":
    main()

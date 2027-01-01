#!/usr/bin/env python3
"""Build or run the disposable, same-signer Android TV checks against a dedicated emulator."""
import argparse
import csv
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import tempfile
import zipfile

import harness as h

TEST = "tv.sportdeck.emulator"
TARGET = h.app_config()["applicationId"]
if TARGET not in ("tv.sportdeck.live", "tv.sportdeck.live.beta"):
    raise SystemExit("Unknown emulator target")
PREFIX = "SPORTDECK_BETA_" if TARGET.endswith(".beta") else "SPORTDECK_"
ENTRY = "tv.sportdeck.EmulatorSuite"
SCENARIOS = """Viewer MatchExtras MatchReview TeamColor ReviewPolish Interest NavigationVisual DataVisual Playback Viewing Companion StatsPanel Cutoff ArchiveHistory ArchiveBeta Navigation Home Season FootballHistory Experience Tab Center Bracket NbaPlayoff Motion
LiveMotion CrestTimeline Design Video Playlist Rule DirectoryRoute Browse Calendar RankingSeason NbaTotals NbaPortrait
HistoricalTeam FootballCrest Discover Data DataBar Award Squad ArchiveSearch StatScope Studio Directory CrestIndex Prize ProfileMetric Identity"""


def json_jar():
    return Path(os.environ.get("JSON_JAR", h.ROOT / ".gradle/json-20250107.jar")).resolve()


def capture(work, kind, destination):
    jar = json_jar()
    h.require(jar)
    h.run(
        "javac",
        "--release",
        "8",
        "-encoding",
        "UTF-8",
        "-cp",
        jar,
        "-d",
        work,
        *h.java_files(h.CORE),
        *h.java_files(h.TEST),
    )
    entry = "DrawAudit" if kind == "draws" else "RankingAudit"
    h.run(
        "java",
        "-Xmx768m",
        "-cp",
        os.pathsep.join(map(str, (work, jar))),
        "tv.sportdeck." + entry,
        "--capture",
        destination,
    )


def snapshots(assets, group, folder):
    if not folder.is_dir() or h.ROOT in folder.resolve().parents or folder.resolve() == h.ROOT:
        raise SystemExit("Use a private cache outside the project")
    target = assets / group
    target.mkdir()
    if group == "rankings":
        inventory = folder / "results.tsv"
        if not inventory.is_file() or inventory.is_symlink():
            raise SystemExit("Ranking capture is incomplete")
        shutil.copyfile(inventory, target / inventory.name)
    for file in folder.glob("*.gz"):
        if file.is_symlink() or not re.fullmatch("[a-f0-9]{64}[.]gz", file.name):
            raise SystemExit("Unexpected snapshot file")
        shutil.copyfile(file, target / file.name)


def build(work, dest, archive, draws, media=None, venues=None, player_ffmpeg=None):
    key, password = (
        Path(os.environ[PREFIX + k]).resolve() for k in ("KEYSTORE", "PASSWORD_FILE")
    )
    jar = json_jar()
    h.require(key, password, jar, h.ANDROID, h.D8, h.SIGN, h.AAPT, h.ALIGN)
    if any(h.ROOT in p.parents for p in (key, password)):
        raise SystemExit("Use the matching external signing files")
    manifest = work / "AndroidManifest.xml"
    manifest.write_text(
        f"""<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{TEST}">
    <application android:label="SportDeck emulator checks" android:allowBackup="false"/>
    <instrumentation android:name="{ENTRY}" android:targetPackage="{TARGET}"/>
    </manifest>"""
    )
    assets = work / "assets"
    shutil.copytree(h.ROOT / "tests/fixtures", assets / "fixtures")
    for file in ("beta_crests.tsv", "beta_night.tsv", "beta_prizes.tsv", "crest_sources.tsv"):
        shutil.copyfile(h.ROOT / "tools" / file, assets / file)
    if media:
        # IDs, URLs and expected drawable names only. Never include the source images in the test.
        with media.open(encoding="utf-8-sig", newline="") as src, (assets / "media.tsv").open(
            "w", encoding="utf-8", newline="") as dst:
            for row in csv.DictReader(src):
                values = [row[k] for k in ("sport", "team", "year", "reference", "resource")]
                if any(re.search(r"[\r\n\t]", x) for x in values):
                    raise SystemExit("Invalid media index")
                dst.write("\t".join(values) + "\n")
    if archive:
        snapshots(assets, "rankings", archive)
    if draws:
        snapshots(assets, "draws", draws)
    if venues:
        h.venue_assets(venues, assets, gallery=True)
    if player_ffmpeg:
        # Synthetic silent video only. Never capture or package a broadcast.
        h.run(player_ffmpeg, "-loglevel", "error", "-f", "lavfi", "-i",
              "color=0x1e4345:size=1280x720:rate=24", "-t", "35", "-an",
              "-pix_fmt", "yuv420p", "-c:v", "libx264", "-preset", "ultrafast",
              "-movflags", "+faststart", assets / "test-frame.mp4")
    for name in ("prod", "tests", "dex"):
        (work / name).mkdir()
    # Resolve the production types, but do not include them in the instrumentation APK.
    h.run(
        "javac",
        "-source",
        "8",
        "-target",
        "8",
        "-encoding",
        "UTF-8",
        "-bootclasspath",
        os.pathsep.join(map(str, (h.ANDROID, h.STUBS))),
        "-d",
        work / "prod",
        *h.java_files(h.CORE),
        *h.java_files(h.APP / "java"),
    )
    h.run("jar", "cf", work / "prod.jar", "-C", work / "prod", ".")
    shared = h.TEST / "tv/sportdeck"
    h.run(
        "javac",
        "--release",
        "8",
        "-encoding",
        "UTF-8",
        "-cp",
        os.pathsep.join(map(str, (work / "prod.jar", jar, h.ANDROID))),
        "-d",
        work / "tests",
        *h.java_files(h.ROOT / "app/emulator/java"),
        shared / "TestData.java",
        shared / "RankingAudit.java",
        shared / "DrawAudit.java",
        shared / "BracketProbe.java",
        *(shared / (name + "Scenarios.java") for name in SCENARIOS.split()),
    )
    h.run("jar", "cf", work / "tests.jar", "-C", work / "tests", ".")
    # Match the installed app’s interface desugaring, including Surface default methods.
    h.run(
        "java",
        "-cp",
        h.D8,
        "com.android.tools.r8.D8",
        "--min-api",
        h.app_config()["minSdk"],
        "--lib",
        h.ANDROID,
        "--classpath",
        work / "prod.jar",
        "--output",
        work / "dex",
        work / "tests.jar",
    )
    h.run(
        h.AAPT,
        "link",
        "-I",
        h.ANDROID,
        "--min-sdk-version",
        "29",
        "--target-sdk-version",
        "35",
        "--manifest",
        manifest,
        "-A",
        assets,
        "-o",
        work / "plain.apk",
    )
    h.run("jar", "uf", work / "plain.apk", "-C", work / "dex", "classes.dex")
    h.run(h.ALIGN, "4", work / "plain.apk", work / "aligned.apk")
    dest.parent.mkdir(parents=True, exist_ok=True)
    args = [
        "java",
        "-jar",
        h.SIGN,
        "sign",
        "--ks",
        key,
        "--ks-pass",
        "file:" + str(password),
        "--out",
        dest,
        work / "aligned.apk",
    ]
    if subprocess.run(args, capture_output=True).returncode:
        raise SystemExit("Could not sign emulator tests")
    h.run("java", "-jar", h.SIGN, "verify", dest)
    print("Built emulator checks", dest.name)


def run(args):
    if not re.fullmatch(r"emulator-[0-9]+", args.serial):
        raise SystemExit("Expected an explicit local emulator serial")

    def adb(*cmd, timeout=60):
        return subprocess.check_output(
            [args.adb, "-s", args.serial, *cmd], timeout=timeout, text=True
        ).strip()

    if (
        adb("shell", "getprop", "ro.kernel.qemu") != "1"
        or adb("shell", "getprop", "sys.boot_completed") != "1"
        or "android.software.leanback" not in adb("shell", "pm", "list", "features")
    ):
        raise SystemExit("Expected a booted TV emulator")
    config = h.app_config()
    if (
        config["applicationId"] != TARGET
        or ("versionName=" + config["versionName"])
        not in adb("shell", "dumpsys", "package", TARGET).split()
    ):
        raise SystemExit("Install the matching local APK first")
    if "package:" + TEST in adb("shell", "pm", "list", "packages", TEST).split():
        raise SystemExit("An earlier instrumentation package is still installed")
    with zipfile.ZipFile(args.run) as apk:
        manifest = apk.read("AndroidManifest.xml")
        if not all(
            value.encode("utf-16-le") in manifest or value.encode() in manifest
            for value in (TARGET, TEST, ENTRY)
        ):
            raise SystemExit("Expected the SportDeck emulator instrumentation APK")
    path = str(args.run.resolve())
    if args.windows_adb:
        path = subprocess.check_output(["wslpath", "-w", path], text=True).strip()
    if "Success" not in adb("install", path, timeout=120):
        raise SystemExit("Instrumentation install failed")
    try:
        folder = "qa-" + secrets.token_hex(8) if args.screens else ""
        args_extra = ["-e", "screens", folder] if folder else []
        if args.route:
            if args.suite != "remote" or not re.fullmatch("[a-zA-Z,]+", args.route):
                raise SystemExit(
                    "Route filter requires --suite remote and comma-separated route names"
                )
            args_extra.extend(["-e", "route", args.route])
        result = adb(
            "shell",
            "am",
            "instrument",
            "-w",
            "-e",
            "suite",
            args.suite,
            *args_extra,
            TEST + "/" + ENTRY,
            timeout=args.timeout,
        )
        print(result, flush=True)
        if folder:
            args.screens.mkdir(exist_ok=True, parents=True)
            for name in re.findall(r"^screen ([a-zA-Z0-9_-]+)$", result, re.M):
                remote = f"/sdcard/Android/data/{TARGET}/cache/{folder}/{name}.png"
                image = subprocess.check_output(
                    [args.adb, "-s", args.serial, "exec-out", "cat", remote], timeout=30
                )
                if not image.startswith(b"\x89PNG\r\n\x1a\n"):
                    raise SystemExit(f"Screenshot not available: {name}")
                (args.screens / (name + ".png")).write_bytes(image)
                adb("shell", "rm", remote)
        if "INSTRUMENTATION_CODE: -1" not in result or f"report=PASS {args.suite}" not in result:
            raise SystemExit("Android checks failed")
    finally:
        if "Success" not in adb("uninstall", TEST):
            raise SystemExit("Instrumentation cleanup failed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument(
        "--capture",
        type=Path,
        metavar="PRIVATE_CACHE",
        help="Opt-in network inventory, resumable outside the checkout",
    )
    parser.add_argument("--kind", choices=("rankings", "draws"), default="rankings")
    mode.add_argument("--build", type=Path, metavar="TEST_APK")
    mode.add_argument("--run", type=Path, metavar="TEST_APK")
    parser.add_argument("--draws", type=Path, help="Optional private NBA and UCL scoreboard cache")
    parser.add_argument(
        "--archive", type=Path, help="Optional private ranking cache for the replay APK"
    )
    parser.add_argument("--media", type=Path, help="media.csv from identity_audit.py for offline-crests")
    parser.add_argument("--venues", type=Path, help="External reviewed originals for the private gallery test only")
    parser.add_argument("--player-ffmpeg", help="FFmpeg executable to build a silent fixture for native-player")
    parser.add_argument("--adb", default="adb")
    parser.add_argument(
        "--windows-adb", action="store_true", help="Translate the test APK path from WSL"
    )
    parser.add_argument("--serial", default="")
    parser.add_argument(
        "--suite",
        choices=("fixtures", "crests", "crest-motion", "crest-replay", "offline-crests", "editions", "arenas", "venues", "venue-sources", "remote", "tables", "matrix", "history", "draws", "outage", "player-panels", "native-player", "micro", "video-cues", "all"),
        default="fixtures",
    )
    parser.add_argument("--route", default="", help="Optional comma-separated remote route IDs")
    parser.add_argument("--screens", type=Path)
    parser.add_argument("--timeout", type=int, default=1500)
    options = parser.parse_args()
    if options.capture:
        with tempfile.TemporaryDirectory(prefix="sportdeck-capture-") as tmp:
            capture(Path(tmp), options.kind, options.capture.resolve())
    elif options.build:
        with tempfile.TemporaryDirectory(prefix="sportdeck-qa-") as tmp:
            build(Path(tmp), options.build.resolve(), options.archive, options.draws, options.media,
                  options.venues, options.player_ffmpeg)
    else:
        run(options)

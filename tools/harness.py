#!/usr/bin/env python3
"""SportDeck CI entry point. No device access and no credentials in generated files."""
from pathlib import Path
import argparse
import hashlib
import os
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "app/src/main"
CORE = ROOT / "core/src/main/java"
TEST = ROOT / "core/src/test/java"
DIST = ROOT / "dist"
SDK = Path(os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT") or "sdk")
BT = SDK / "build-tools" / "35.0.0"
EXE = ".exe" if os.name == "nt" else ""
ANDROID = Path(os.getenv("ANDROID_JAR", SDK / "platforms/android-35/android.jar"))
STUBS = Path(os.getenv("ANDROID_STUBS", BT / "core-lambda-stubs.jar"))
AAPT = Path(os.getenv("AAPT2", BT / ("aapt2" + EXE)))
ALIGN = Path(os.getenv("ZIPALIGN", BT / ("zipalign" + EXE)))
D8 = Path(os.getenv("D8_JAR", BT / "lib/d8.jar"))
SIGN = Path(os.getenv("APK_SIGNER", BT / "lib/apksigner.jar"))

FONT_ASSETS = (
    "Inter-400.ttf", "Inter-500.ttf", "Inter-600.ttf", "Inter-700.ttf",
    "BarlowCondensed-Bold.ttf", "BarlowCondensed-ExtraBold.ttf",
    "OFL-inter.txt", "OFL-barlowcondensed.txt",
)


def run(*cmd, capture=False):
    result = subprocess.run([str(p) for p in cmd], cwd=ROOT, check=True, text=True,
                            stdout=subprocess.PIPE if capture else None)
    return result.stdout

def java_files(folder):
    return sorted(folder.rglob("*.java"))

def require(*items):
    for item in items:
        if not item.is_file():
            raise SystemExit(f"Missing {item}. See docs/DEVELOPMENT.md")

def app_config():
    text = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    return dict(re.findall(r'\b(applicationId|versionName|versionCode|minSdk|targetSdk)\s*=\s*"?([.\w-]+)', text))

def suite(work, mode, rounds, selected=None):
    jar = Path(os.environ.get("JSON_JAR", ROOT / ".gradle/json-20250107.jar")).resolve()
    require(jar)
    out = work / "tests"
    out.mkdir()
    run("javac", "--release", 8, "-encoding", "UTF-8", "-cp", jar, "-d", out,
        *java_files(CORE), *java_files(TEST))
    name = {"notes": "ReleaseSummary", "test": "Scenarios", "live": "LiveProbe", "browse": "BrowseProbe", "seasons": "RankingSeasonProbe", "classics": "ClassicProbe", "archive": "ArchiveProbe", "center": "CenterProbe", "brackets": "BracketProbe", "nba-brackets": "BracketProbe", "nba-totals": "NbaTotalsProbe", "preview": "Preview", "gallery": "ReadmeGallery", "bench": "NavigationBench", "updates": "UpdateProbe"}[mode]
    extra = [rounds] if mode == "live" else ([selected] if selected is not None else [])
    if mode == "nba-brackets":
        extra = ["--nba"]
    if mode == "gallery":
        extra = [app_config()["versionName"]]
    run("java", "-Djava.awt.headless=true", "-cp", os.pathsep.join([str(out), str(jar)]),
        "tv.sportdeck." + name, *extra)

def venue_assets(inputs, assets, *, gallery=False):
    """Accept only original, digest-named files from outside the checkout."""
    folder = Path(inputs).resolve()
    if not folder.is_dir() or folder == ROOT or ROOT in folder.parents:
        raise SystemExit("Expected an external directory of reviewed venue originals")
    source = (CORE / "tv/sportdeck/VenuePhoto.java").read_text()
    records = re.findall(r'add\("[^"]+", ([^,]+),\s*[0-9, ]+"([0-9a-f]{64})"\);', source)
    allowed = {digest for url, digest in records if gallery or url.startswith("COMMONS +")}
    if not allowed or {p.name for p in folder.iterdir()} != allowed:
        raise SystemExit("Expected the complete reviewed venue pack for this target")
    (assets / "venues").mkdir(parents=True)
    for digest in sorted(allowed):
        payload = (folder / digest).read_bytes()
        if len(payload) > 5 * 1024**2 or hashlib.sha256(payload).hexdigest() != digest:
            raise SystemExit("Unexpected venue original " + digest)
        (assets / "venues" / digest).write_bytes(payload)
    return sorted("assets/venues/" + digest for digest in allowed)


def build(work, live_test=None):
    require(ANDROID, STUBS, D8, AAPT, ALIGN, SIGN)
    config = app_config()
    version = config["versionName"]
    appid = config["applicationId"]
    manifest = (APP / "AndroidManifest.xml").read_text(encoding="utf-8")
    version_code = config["versionCode"]
    output = DIST
    signing_prefix = "SPORTDECK_"
    if appid.endswith(".beta"):
        output = DIST / "beta"
        signing_prefix = "SPORTDECK_BETA_"
    if live_test is not None:
        # Isolate data and signing from the installed release. The app sources stay identical.
        appid += ".watchtest"
        version += f"-v{live_test}"
        version_code = str(live_test)
        signing_prefix = "SPORTDECK_TEST_"
        output = DIST / "experimental"
        manifest = re.sub(r'android:label="SportDeck(?: Beta)?"', 'android:label="SportDeck Live Test"',
                          manifest, count=1)
    manifest = manifest.replace("<manifest ", f'<manifest package="{appid}" ', 1)
    (work / "AndroidManifest.xml").write_text(manifest, encoding="utf-8")
    run(AAPT, "compile", "--dir", APP / "res", "-o", work / "res.zip")
    resources = [work / "res.zip"]
    # A signed stable upgrade must never silently ship the network-only source build.
    beta = appid.endswith(".beta")
    stable = appid == "tv.sportdeck.live"
    full_pack = os.getenv("SPORTDECK_CRESTS") if stable or beta else None
    if stable and os.getenv("SPORTDECK_KEYSTORE") and not full_pack:
        raise SystemExit("A signed SportDeck release requires SPORTDECK_CRESTS")
    local_crests = full_pack or (os.getenv("SPORTDECK_BETA_CRESTS") if beta else None)
    local_prizes = os.getenv("SPORTDECK_BETA_PRIZES") if beta else None
    if local_prizes:
        prizes = Path(local_prizes).resolve()
        if not local_crests or not prizes.is_dir() or prizes == ROOT or ROOT in prizes.parents:
            raise SystemExit("Expected an external, verified Beta prize directory and crest pack")
    if local_crests:
        inputs = Path(local_crests).resolve()
        if not inputs.is_dir() or inputs == ROOT or ROOT in inputs.parents:
            raise SystemExit("Expected an external, verified crest directory")
        flags = (["--full"] if full_pack else []) + (["--prizes"] if local_prizes else [])
        run("node", ROOT / "tools/beta_crests.cjs", inputs, work / "crests", *flags)
        run(AAPT, "compile", "--dir", work / "crests", "-o", work / "crests.zip")
        resources.append(work / "crests.zip")
    pack = os.getenv("SPORTDECK_BETA_VENUES") if beta else os.getenv("SPORTDECK_VENUES") if stable else None
    venues = venue_assets(pack, work / "photos") if pack else []
    extra = ["-A", work / "photos"] if venues else []
    motion = work / "motion"
    run("node", ROOT / "tools/motion/compile.cjs", motion)
    extra.extend(["-A", motion, "-0", "motion"])
    unsigned = work / "unsigned.apk"
    run(AAPT, "link", "-I", ANDROID, "--manifest", work / "AndroidManifest.xml", "--min-sdk-version",
        config["minSdk"], "--target-sdk-version", config["targetSdk"], "--version-code", version_code,
        "--version-name", version, "-A", APP / "assets", *extra, "-o", unsigned, *resources)
    classes = work / "classes"
    classes.mkdir()
    # Preserve filenames but omit line tables in the size-constrained Beta APK only.
    debug = ["-g:source"] if config["applicationId"].endswith(".beta") else []
    run("javac", *debug, "-source", 8, "-target", 8, "-encoding", "UTF-8", "-bootclasspath",
        os.pathsep.join([str(ANDROID), str(STUBS)]), "-d", classes, *java_files(CORE), *java_files(APP / "java"))
    run("jar", "cf", work / "classes.jar", "-C", classes, ".")
    dex = work / "dex"
    dex.mkdir()
    run("java", "-cp", D8, "com.android.tools.r8.D8", "--release", "--min-api", config["minSdk"],
        "--lib", ANDROID, "--output", dex, work / "classes.jar")
    with zipfile.ZipFile(unsigned, "a") as apk:
        for src in sorted(dex.glob("*.dex")):
            apk.write(src, src.name, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
    aligned = work / "aligned.apk"
    run(ALIGN, "-f", "4", unsigned, aligned)
    signing = os.getenv(signing_prefix + "KEYSTORE")
    credential = os.getenv(signing_prefix + "PASSWORD_FILE")
    if bool(signing) != bool(credential):
        raise SystemExit("Set both signing variables or leave both unset")
    if signing:
        keystore, password = (Path(path).resolve() for path in (signing, credential))
        if any(not p.is_file() or ROOT in p.parents for p in (keystore, password)):
            raise SystemExit("Signing requires two files outside the project")
        suffix = ""
    else:
        # A local APK is disposable. Its key and password share the build directory lifetime.
        keystore, password = work / "local.p12", work / "passphrase"
        password.write_text(secrets.token_urlsafe(32), encoding="ascii")
        password.chmod(0o600)
        run("keytool", "-genkeypair", "-storetype", "PKCS12", "-alias", "androiddebugkey",
            "-keystore", keystore, "-storepass:file", password, "-keyalg", "RSA", "-keysize",
            2048, "-validity", "3650", "-dname", "CN=SportDeck Local Debug")
        suffix = "-local"
    target = work / "signed.apk"
    command = ["java", "-jar", SIGN, "sign", "--ks", keystore,
               "--ks-pass", "file:" + str(password), "--out", target, aligned]
    # Signing diagnostics can contain local paths. Keep them out of shared build logs.
    if subprocess.run(command, cwd=ROOT, capture_output=True).returncode:
        raise SystemExit("APK signing failed. Check the signing identity and password file.")
    run("java", "-jar", SIGN, "verify", "--verbose", target)
    run(ALIGN, "-c", "4", target)
    info = run(AAPT, "dump", "badging", target, capture=True)
    identity = f"package: name='{appid}' versionCode='{version_code}' versionName='{version}'"
    if identity not in info or "leanback-launchable-activity" not in info:
        raise SystemExit("Invalid television manifest")
    if live_test is not None and "SportDeck Live Test" not in info:
        raise SystemExit("Live test must use its own launcher name")
    if appid.endswith(".beta") and ("REQUEST_INSTALL_PACKAGES" in info or "SportDeck Beta" not in info):
        raise SystemExit("Beta must use its own launcher and cannot request package installs")
    if appid == "tv.sportdeck.live" and ("REQUEST_INSTALL_PACKAGES" not in info or "SportDeck Beta" in info):
        raise SystemExit("Release package must support user-confirmed updates and use the public launcher")
    with zipfile.ZipFile(target) as apk:
        if apk.testzip() or "classes.dex" not in apk.namelist():
            raise SystemExit("Broken APK")
        assets = [n for n in apk.namelist() if n.startswith("assets/")]
        expected = ["assets/names.tsv", *("assets/fonts/" + name for name in FONT_ASSETS)]
        expected.append("assets/clubs.motion")
        reel = apk.getinfo("assets/clubs.motion")
        if (reel.compress_type != zipfile.ZIP_STORED or reel.file_size > 3 * 1024 * 1024
                or apk.read(reel) != (motion / "clubs.motion").read_bytes()):
            raise SystemExit("Unexpected club motion asset")
        budget = 1664 * 1024 + reel.file_size
        if venues:
            expected.extend(venues)
            budget += 6 * 1024 * 1024
            if any(hashlib.sha256(apk.read(n)).hexdigest() != Path(n).name for n in venues):
                raise SystemExit("Venue image changed while packaging")
        # Compare the actual signed payload, including pack-free source builds and watch tests.
        names = set()
        if local_crests:
            for table, variant in (("beta_crests", ""), ("beta_night", "_night")):
                for row in (ROOT / f"tools/{table}.tsv").read_text().splitlines():
                    names.add("crest_" + row.split("\t")[0] + variant)
            budget += 24 * 1024 * 1024
        if full_pack:
            for row in (ROOT / "tools/crest_sources.tsv").read_text().splitlines():
                key, digest, url, ink = row.split("\t")
                names.add("provider_" + digest)
                if ink != "-":
                    names.add("provider_" + key + "_night")
            budget += 36 * 1024 * 1024
        if local_prizes:
            for row in (ROOT / "tools/beta_prizes.tsv").read_text().splitlines():
                names.add(row.split("\t")[0])
            budget += 3 * 1024 * 1024
        packed = [Path(n).stem for n in apk.namelist() if n.startswith("res/drawable")
                  and Path(n).stem.startswith(("crest_", "provider_", "prize_"))]
        if sorted(packed) != sorted(names):
            raise SystemExit("Unexpected or missing packaged artwork")
        if stable and target.stat().st_size > 64 * 1024 * 1024:
            raise SystemExit("APK exceeds the stable update limit")
        if sorted(assets) != sorted(expected) or target.stat().st_size > budget:
            raise SystemExit(f"Unexpected packaged data or APK size regression ({target.stat().st_size} bytes)")
    output.mkdir(parents=True, exist_ok=True)
    release = output / f"SportDeck-{version}{suffix}.apk"
    shutil.copyfile(target, release)
    sha = hashlib.sha256(release.read_bytes()).hexdigest()
    release.with_suffix(".apk.sha256").write_text(sha+"  "+release.name+"\n", encoding="ascii")
    print(f"Verified {release.name}   {release.stat().st_size:,} bytes   {sha}")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["notes", "test", "live", "browse", "seasons", "classics", "archive", "center", "brackets", "nba-brackets", "nba-totals", "preview", "gallery", "bench", "updates", "apk", "check"])
    parser.add_argument("--suite", metavar="NAME", help="Run one offline group (test only)")
    parser.add_argument("--rounds", type=int, default=1, choices=range(1,11))
    parser.add_argument("--live-test", type=int, metavar="BUILD",
                        help="Build SportDeck Live Test alongside the release using a separate app ID")
    parser.add_argument("--refresh", action="store_true",
                        help="Purge the stable manifest and retry failed routes (updates only)")
    args = parser.parse_args()
    if args.refresh and args.mode != "updates":
        parser.error("--refresh requires updates")
    if args.suite is not None and args.mode != "test":
        parser.error("--suite requires test. The release check always runs every suite.")
    if args.live_test is not None and (args.mode not in ("apk", "check") or not 1 <= args.live_test <= 2100000000):
        parser.error("--live-test requires apk or check and a positive Android version code")
    if args.mode in ("check", "notes", "apk"):
        highlights = (CORE / "tv/sportdeck/ReleaseHighlights.java").read_text(encoding="utf-8")
        if f'VERSION = "{app_config()["versionName"]}"' not in highlights:
            raise SystemExit("Review the bilingual About highlights for this build in ReleaseHighlights.java")
    with tempfile.TemporaryDirectory(prefix="sportdeck-") as temp:
        folder = Path(temp)
        if args.mode == "check":
            run(sys.executable, ROOT / "tools/identity_audit.py", "--static", "--output", folder / "audit")
        if args.mode != "apk":
            suite(folder, "test" if args.mode == "check" else args.mode, args.rounds,
                  "--refresh" if args.refresh else args.suite)
        if args.mode in ("check", "apk"):
            build(folder, args.live_test)

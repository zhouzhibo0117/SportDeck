#!/usr/bin/env python3
"""SportDeck CI entry point. No device access and no credentials in generated files."""
from pathlib import Path
import argparse
import hashlib
import os
import secrets
import shutil
import subprocess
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

def suite(work, mode, rounds):
    jar = Path(os.environ.get("JSON_JAR", ROOT / ".gradle/json-20250107.jar")).resolve()
    require(jar)
    out = work / "tests"
    out.mkdir()
    run("javac", "--release", 8, "-encoding", "UTF-8", "-cp", jar, "-d", out,
        *java_files(CORE), *java_files(TEST))
    name = {"test": "Scenarios", "live": "LiveProbe", "browse": "BrowseProbe", "archive": "ArchiveProbe", "center": "CenterProbe", "preview": "Preview"}[mode]
    extra = [rounds] if mode == "live" else []
    run("java", "-Djava.awt.headless=true", "-cp", os.pathsep.join([str(out), str(jar)]),
        "tv.sportdeck." + name, *extra)

def build(work):
    require(ANDROID, STUBS, D8, AAPT, ALIGN, SIGN)
    config = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    import re
    def get(name):
        return re.search(r"\b" + name + r'\s*=\s*"?([.\w-]+)', config).group(1)
    version = get("versionName")
    appid = get("applicationId")
    manifest = (APP / "AndroidManifest.xml").read_text(encoding="utf-8")
    manifest = manifest.replace("<manifest ", f'<manifest package="{appid}" ', 1)
    (work / "AndroidManifest.xml").write_text(manifest, encoding="utf-8")
    run(AAPT, "compile", "--dir", APP / "res", "-o", work / "res.zip")
    unsigned = work / "unsigned.apk"
    run(AAPT, "link", "-I", ANDROID, "--manifest", work / "AndroidManifest.xml", "--min-sdk-version",
        get("minSdk"), "--target-sdk-version", get("targetSdk"), "--version-code", get("versionCode"),
        "--version-name", version, "-A", APP / "assets", "-o", unsigned, work / "res.zip")
    classes = work / "classes"
    classes.mkdir()
    run("javac", "-source", 8, "-target", 8, "-encoding", "UTF-8", "-bootclasspath",
        os.pathsep.join([str(ANDROID), str(STUBS)]), "-d", classes, *java_files(CORE), *java_files(APP / "java"))
    run("jar", "cf", work / "classes.jar", "-C", classes, ".")
    dex = work / "dex"
    dex.mkdir()
    run("java", "-cp", D8, "com.android.tools.r8.D8", "--release", "--min-api", get("minSdk"),
        "--lib", ANDROID, "--output", dex, work / "classes.jar")
    with zipfile.ZipFile(unsigned, "a") as apk:
        for src in sorted(dex.glob("*.dex")):
            apk.write(src, src.name, compress_type=zipfile.ZIP_DEFLATED)
    aligned = work / "aligned.apk"
    run(ALIGN, "-f", "4", unsigned, aligned)
    signing = os.getenv("SPORTDECK_KEYSTORE")
    credential = os.getenv("SPORTDECK_PASSWORD_FILE")
    if bool(signing) != bool(credential):
        raise SystemExit("Set both release signing variables or leave both unset")
    if signing:
        keystore, password = (Path(path).resolve() for path in (signing, credential))
        if any(not p.is_file() or ROOT in p.parents for p in (keystore, password)):
            raise SystemExit("Release signing requires two files outside the project")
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
    if appid not in info or "leanback-launchable-activity" not in info:
        raise SystemExit("Invalid television manifest")
    with zipfile.ZipFile(target) as apk:
        if apk.testzip() or "classes.dex" not in apk.namelist():
            raise SystemExit("Broken APK")
        assets = [n for n in apk.namelist() if n.startswith("assets/")]
        if assets != ["assets/names.tsv"] or target.stat().st_size > 1024*1024:
            raise SystemExit("Unexpected packaged data or APK size regression")
    DIST.mkdir(exist_ok=True)
    release = DIST / f"SportDeck-{version}{suffix}.apk"
    shutil.copyfile(target, release)
    sha = hashlib.sha256(release.read_bytes()).hexdigest()
    release.with_suffix(".apk.sha256").write_text(sha+"  "+release.name+"\n", encoding="ascii")
    print(f"Verified {release.name}   {release.stat().st_size:,} bytes   {sha}")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=["test", "live", "browse", "archive", "center", "preview", "apk", "check"])
    parser.add_argument("--rounds", type=int, default=1, choices=range(1,11))
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="sportdeck-") as temp:
        folder = Path(temp)
        if args.mode != "apk":
            suite(folder, "test" if args.mode == "check" else args.mode, args.rounds)
        if args.mode in ("check", "apk"):
            build(folder)

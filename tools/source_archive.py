#!/usr/bin/env python3
"""Export the reviewed source tree, including the offline documentation."""
import argparse
from functools import lru_cache
from hashlib import sha256
from pathlib import Path
import re
import subprocess
from urllib.parse import unquote
import zipfile

from harness import FONT_ASSETS

ROOT = Path(__file__).resolve().parents[1]
REPO = "../.."
PROJECT_LINK = re.compile(
    r"https?://(?:(?:www\.)?github\.com|raw\.githubusercontent\.com|api\.github\.com/repos"
    r"|(?:cdn|fastly)\.jsdelivr\.net/gh)/[^/\s]+/SportDeck(?:[/@?#]|\b)", re.I
)
GITHUB_ROUTE = re.compile(
    r"(?:releases/(?:tag|download)/v[0-9.]+(?:/SportDeck-[a-zA-Z0-9.-]+)?"
    r"|actions/workflows/(?:check|updates)\.yml|issues(?:/new(?:/choose)?)?(?:\?[a-zA-Z0-9_%.=:-]+)?"
    r"|blob/v[0-9.]+/docs/VERIFICATION\.md#[a-z0-9-]+"
    r"|releases(?:/latest)?|security/advisories/new|tree/(?:app-updates|live-rules|v[0-9.]+|[0-9a-f]{40})|blob/live-rules/rules\.txt)"
)
GALLERY = (
    "spotlight", "playoffs", "champions", "multiview", "lineup", "football", "nba", "nba-tabs",
    "player", "table", "leaders", "insights", "schedule", "history", "filter", "center", "updates",
)
LOCALES = {"README.md": "en", "README.zh-CN.md": "zh"}


def screenshots(language):
    return tuple(f"docs/images/{view}-{language}.webp" for view in GALLERY)


FILES = (
    ".gitattributes", ".gitignore", ".github/workflows/check.yml", ".github/workflows/updates.yml", ".github/dependabot.yml",
    ".github/ISSUE_TEMPLATE/bug_report.yml", ".github/ISSUE_TEMPLATE/feature_request.yml",
    ".github/ISSUE_TEMPLATE/data.yml", ".github/ISSUE_TEMPLATE/config.yml",
    ".github/pull_request_template.md", "CODE_OF_CONDUCT.md",
    "AGENTS.md", "CLAUDE.md", "GEMINI.md", "LICENSE", "CONTRIBUTING.md", "SECURITY.md",
    "README.zh-CN.md", "CHANGELOG.md", "docs/REMOTE.md",
    "docs/images/mark.svg", *screenshots("en"), *screenshots("zh"),
    "docs/BETA.md", "docs/EMULATOR_QA.md", "docs/STATE.md", "docs/DEVELOPMENT.md", "docs/SOURCES.md", "docs/VERIFICATION.md", "docs/LIVE_RULES.md", "docs/APP_UPDATES.md",
    "docs/MEDIA.md", "docs/CHAMPIONS.md", "docs/ACCESSIBILITY.md",
    "README.md", "build.gradle.kts", "settings.gradle.kts", "app/build.gradle.kts",
    "core/build.gradle.kts", "gradlew", "gradlew.bat", "gradle/wrapper/LICENSE",
    "gradle/wrapper/gradle-wrapper.properties", "gradle/wrapper/gradle-wrapper.jar",
    *("app/src/main/assets/fonts/" + name for name in FONT_ASSETS),
    "tools/motion/compile.cjs", "tools/motion/clubs.cjs", "tools/motion/geometry.cjs", "tools/motion/timing.tsv",
    "app/src/main/AndroidManifest.xml", "app/src/main/assets/names.tsv",
    "app/src/main/res/drawable/beta_banner.xml", "app/src/main/res/drawable/icon.xml", "app/src/main/res/drawable-xhdpi/banner.png",
    "app/src/main/res/values/styles.xml", "tools/harness.py", "tools/beta_crests.cjs", "tools/crest_colors.cjs", "tools/beta_crests.tsv", "tools/crest_sources.tsv", "tools/beta_night.tsv", "tools/beta_trim.tsv", "tools/beta_prizes.tsv", "docs/PRIZES.md", "tools/identity_audit.py", "docs/IDENTITY_QA.md", "tools/emulator_smoke.py", "tools/emulator_suite.py", "tools/live_rules.py", "tools/app_updates.py", "tools/update_delta.py", "tools/tv_send.py", "tools/atlas.py", "tools/portrait_index.py", "tools/source_archive.py",
)
PATTERNS = ("app/emulator/java/**/*.java", "app/src/main/java/**/*.java", "core/src/**/*.java", "tests/fixtures/*.json")


PRIVATE = re.compile(
    r"-----BEGIN (?:[A-Z0-9]+ )*PRIVATE KEY-----"
    r"|(?:/mnt/[a-z]/Users/|/Users/|/home/|[a-z]:[\\/]Users[\\/])[\w .@-]+[/\\]"
    r"|(?:https?://)[^/\s:@]+:[^/@\s]+@"
    r"|(?:^|[?&])(?:access_token|api_key|apikey|password|token|secret)=[^&\s]{8,}"
    r"|(?:Authorization:\s*Bearer\s+|github_pat_|gh[pousr]_|sk-proj-)[a-z0-9._-]{12,}"
    r"|(?<![\d.])(?:192\.168|10\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01]))\.\d{1,3}\.\d{1,3}(?![\d.])",
    re.I | re.M,
)


def links(text):
    return re.findall(r'(?:\]\(|(?:href|src)=")([^\s")]+)', text)


@lru_cache(maxsize=None)
def headings(path):
    # The guides use plain ATX headings in English and Simplified Chinese.
    titles = re.findall(r"^#{1,6} +(.+)$", path.read_text(encoding="utf-8"), re.M)
    return {re.sub(r"[^\w -]", "", title.lower()).strip().replace(" ", "-") for title in titles}


def check_guide(path, version):
    targets = set(links(path.read_text(encoding="utf-8")))
    expected = set(screenshots(LOCALES[path.name]))
    actual = {target for target in targets if target.endswith(".webp")}
    if expected != actual:
        raise SystemExit(f"Wrong gallery in {path.name}: {sorted(expected ^ actual)}")
    prefix = f"{REPO}/releases/download/"
    assets = {f"{prefix}v{version}/SportDeck-{version}{suffix}"
              for suffix in (".apk", ".apk.sha256", "-source.zip", "-source.zip.sha256")}
    workflow = f"{REPO}/actions/workflows/check.yml"
    required = assets | {f"{REPO}/releases/tag/v{version}", workflow, ".github/workflows/check.yml"}
    stale = {target for target in targets if target.startswith(prefix)} - assets
    if stale:
        raise SystemExit(f"Outdated download in {path.name}: {min(stale)}")
    missing = required - targets
    if missing:
        raise SystemExit(f"Missing link in {path.name}: {min(missing)}")


def check_java(path, text):
    relative = path.relative_to(ROOT).as_posix()
    if relative == "core/src/main/java/tv/sportdeck/Land.java":  # Generated by tools/atlas.py
        return
    # Existing classes above the 500-line limit.
    limits = {
        "core/src/main/java/tv/sportdeck/Deck.java": 583,
        "core/src/main/java/tv/sportdeck/DirectoryPainter.java": 502,
    }
    limit = limits.get(relative, 500)
    lines = len(text.splitlines())
    if lines > limit:
        raise SystemExit(f"{relative} has {lines} lines (limit {limit}).")


def inspect(path, files):
    if path.resolve() != path or not path.is_file():
        raise SystemExit(f"Expected a regular file at {path.relative_to(ROOT)}")
    if path.suffix == ".webp":
        data = path.read_bytes()
        # Extended WebP headers flag EXIF and XMP in bits 3 and 2.
        metadata = data[12:16] == b"VP8X" and len(data) >= 21 and data[20] & 0x0C
        if data[:4] != b"RIFF" or data[8:12] != b"WEBP" or metadata:
            raise SystemExit(f"Expected a WebP screenshot without metadata: {path.name}")
        return
    if path.suffix == ".ttf":
        if path.read_bytes()[:4] != b"\0\1\0\0":
            raise SystemExit(f"Invalid TrueType font: {path.name}")
        return
    if path.suffix in {".jar", ".png"}:
        return
    text = path.read_text(encoding="utf-8")
    match = PRIVATE.search(text) or PROJECT_LINK.search(text)
    if match:
        number = text.count("\n", 0, match.start()) + 1
        raise SystemExit(f"Private content in {path.relative_to(ROOT)} line {number}")
    if path.suffix == ".java":
        check_java(path, text)
    if path.suffix == ".md":
        for target in links(text):
            if target.startswith(("https://", "http://", "mailto:")):
                continue
            # GitHub resolves repository routes from blob/<ref>/<file>.
            depth = len(path.parent.relative_to(ROOT).parts)
            prefix = "../" * (depth + 2)
            if target.startswith(prefix) and GITHUB_ROUTE.fullmatch(target[len(prefix):]):
                continue
            local, _, anchor = target.partition("#")
            linked = (path.parent / unquote(local)).resolve() if local else path
            if linked not in files:
                raise SystemExit(f"Unpackaged link in {path.relative_to(ROOT)}: {target}")
            if anchor and linked.suffix == ".md" and unquote(anchor) not in headings(linked):
                raise SystemExit(f"Missing heading in link from {path.relative_to(ROOT)}: {target}")


def check_git(files):
    names = subprocess.check_output(["git", "ls-files", "-z"], cwd=ROOT).decode("utf-8")
    tracked = {ROOT / name for name in names.split("\0") if name}
    if tracked != files:
        for path in sorted(files ^ tracked):
            print("Only in Git:" if path in tracked else "Only in archive:", path.relative_to(ROOT))
        raise SystemExit("Git index differs from the archive manifest")
    if subprocess.run(["git", "diff", "--quiet", "--"], cwd=ROOT).returncode:
        raise SystemExit("Unstaged changes in tracked files")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--lint", action="store_true", help="Check the source tree without writing a ZIP")
    parser.add_argument("--tag", help="Require a matching public release tag, e.g. v1.2.3")
    parser.add_argument("--check-git", action="store_true",
                        help="Require a matching Git index and no unstaged changes")
    parser.add_argument("--output-dir", type=Path, default=ROOT / "dist",
                        help="Write the ZIP and checksum here (default: dist/)")
    args = parser.parse_args()
    config = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    version = re.search(r'versionName\s*=\s*"([\w.-]+)"', config).group(1)
    out = args.output_dir
    dest = out / f"SportDeck-{version}-source.zip"
    files = {ROOT / path for path in FILES}
    for pattern in PATTERNS:
        matches = list(ROOT.glob(pattern))
        if not matches:
            raise SystemExit(f"No files for {pattern}")
        files.update(matches)
    if args.check_git:
        check_git(files)
    for path in sorted(files):
        inspect(path, files)
    # Local builds and published downloads have independent versions.
    verification = (ROOT / "docs/VERIFICATION.md").read_text(encoding="utf-8")
    target = re.search(r"^Release links target `(\d+\.\d+\.\d+)`\.$", verification, re.M)
    if not target or f"../{REPO}/releases/tag/v{target[1]}" not in links(verification):
        raise SystemExit("Missing release target in docs/VERIFICATION.md")
    for name in LOCALES:
        guide = ROOT / name
        if version not in guide.read_text(encoding="utf-8"):
            raise SystemExit(f"Missing source version {version} in {name}")
        check_guide(guide, target[1])
    if args.tag is not None and (args.tag != f"v{version}" or target[1] != version):
        raise SystemExit("Release tag, app version and download links must match")
    state = (ROOT / "docs/STATE.md").read_text(encoding="utf-8")
    changes = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    code = re.search(r"^\s*versionCode\s*=\s*(\d+)\s*$", config, re.M).group(1)
    if f"SportDeck {version} · version code {code} ·" not in state:
        raise SystemExit("Update the current version in docs/STATE.md")
    first = re.search(r"^## +\[?(\d+\.\d+\.\d+(?:-beta\.\d+)?)", changes, re.M)
    if not first or first[1] != version:
        raise SystemExit("The first release in CHANGELOG.md must match the app")
    if args.lint:
        print(f"PASS: {len(files)} source files, version {version} ({code}), links and privacy checks")
        return
    out.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(dest, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for path in sorted(files):
            if path.resolve() != path or not path.is_file():
                raise SystemExit("Project file changed during packaging")
            relative = path.relative_to(ROOT).as_posix()
            entry = zipfile.ZipInfo("SportDeck/" + relative)
            entry.create_system = 3
            entry.external_attr = (0o100755 if relative == "gradlew" else 0o100644) << 16
            payload = path.read_bytes()
            if relative == "gradlew.bat":
                payload = payload.replace(b"\r\n", b"\n").replace(b"\n", b"\r\n")
            archive.writestr(entry, payload, compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(dest) as archive:
        if archive.testzip() or len(archive.namelist()) != len(files):
            raise SystemExit("Source archive failed integrity check")
    digest = sha256(dest.read_bytes()).hexdigest()
    dest.with_suffix(".zip.sha256").write_text(f"{digest}  {dest.name}\n", encoding="ascii")
    print(f"{len(files)} files, {dest.name}, {digest}")


if __name__ == "__main__":
    main()

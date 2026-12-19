#!/usr/bin/env python3
"""Build the source handoff from a reviewed list of project paths."""
from hashlib import sha256
from pathlib import Path
import re
import zipfile

ROOT = Path(__file__).resolve().parents[1]
FILES = (
    ".gitignore", ".github/workflows/check.yml", "AGENTS.md", "CLAUDE.md", "GEMINI.md",
    "docs/STATE.md", "docs/DEVELOPMENT.md", "docs/SOURCES.md", "docs/VERIFICATION.md",
    "docs/MEDIA.md", "docs/CHAMPIONS.md",
    "README.md", "build.gradle.kts", "settings.gradle.kts", "app/build.gradle.kts",
    "core/build.gradle.kts", "gradlew", "gradlew.bat", "gradle/wrapper/LICENSE",
    "gradle/wrapper/gradle-wrapper.properties", "gradle/wrapper/gradle-wrapper.jar",
    "app/src/main/AndroidManifest.xml", "app/src/main/assets/names.tsv",
    "app/src/main/res/drawable/icon.xml", "app/src/main/res/drawable-xhdpi/banner.png",
    "app/src/main/res/values/styles.xml", "tools/harness.py", "tools/portrait_index.py", "tools/source_archive.py",
)
PATTERNS = ("app/src/main/java/**/*.java", "core/src/**/*.java", "tests/fixtures/*.json")


PRIVATE = re.compile(
    r"-----BEGIN (?:[A-Z0-9]+ )*PRIVATE KEY-----"
    r"|(?:/mnt/[a-z]/Users/|/Users/|/home/|[a-z]:[\\/]Users[\\/])[\w .@-]+[/\\]"
    r"|(?:https?://)[^/\s:@]+:[^/@\s]+@"
    r"|(?:^|[?&])(?:access_token|api_key|apikey|password|token|secret)=[^&\s]{8,}"
    r"|(?:Authorization:\s*Bearer\s+|github_pat_|gh[pors]_|sk-proj-)[a-z0-9._-]{12,}"
    r"|(?<![\d.])(?:192\.168|10\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01]))\.\d{1,3}\.\d{1,3}(?![\d.])",
    re.I | re.M,
)


def inspect(path):
    if path.resolve() != path or not path.is_file():
        raise SystemExit(f"Expected a regular file at {path.relative_to(ROOT)}")
    if path.suffix in {".jar", ".png"}:
        return
    text = path.read_text(encoding="utf-8")
    match = PRIVATE.search(text)
    if match:
        number = text.count("\n", 0, match.start()) + 1
        raise SystemExit(f"Review potentially private content in {path.relative_to(ROOT)} line {number}")


def main():
    config = (ROOT / "app/build.gradle.kts").read_text(encoding="utf-8")
    version = re.search(r'versionName\s*=\s*"([\w.-]+)"', config).group(1)
    out = ROOT / "dist"
    out.mkdir(exist_ok=True)
    dest = out / f"SportDeck-{version}-source.zip"
    files = {ROOT / path for path in FILES}
    for pattern in PATTERNS:
        matches = list(ROOT.glob(pattern))
        if not matches:
            raise SystemExit(f"No files for {pattern}")
        files.update(matches)
    for path in files:
        inspect(path)
    with zipfile.ZipFile(dest, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for path in sorted(files):
            if path.resolve() != path or not path.is_file():
                raise SystemExit("Project file changed during packaging")
            relative = path.relative_to(ROOT).as_posix()
            entry = zipfile.ZipInfo("SportDeck/" + relative)
            entry.create_system = 3
            entry.external_attr = (0o100755 if relative == "gradlew" else 0o100644) << 16
            archive.writestr(entry, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(dest) as archive:
        if archive.testzip() or len(archive.namelist()) != len(files):
            raise SystemExit("Source archive failed integrity check")
    digest = sha256(dest.read_bytes()).hexdigest()
    dest.with_suffix(".zip.sha256").write_text(f"{digest}  {dest.name}\n", encoding="ascii")
    print(f"{len(files)} files, {dest.name}, {digest}")


if __name__ == "__main__":
    main()

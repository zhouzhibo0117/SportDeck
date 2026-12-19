# Development

## Setup

Install JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Python 3.9 or newer. Set `ANDROID_HOME` or `ANDROID_SDK_ROOT`. Gradle 8.9 and Android Gradle Plugin 8.7.3 compile Java 8 sources. Android supplies `org.json` at runtime. The desktop suite uses JSON-java 20250107.

```sh
mkdir -p .gradle
curl -fLsS https://repo.maven.apache.org/maven2/org/json/json/20250107/json-20250107.jar -o .gradle/json-20250107.jar
echo "85d4c1ab192d3117fd02c7fff1ec0fe63ade45cf56def7fe950ef060cf06e99f  .gradle/json-20250107.jar" | sha256sum -c -
export JSON_JAR="$PWD/.gradle/json-20250107.jar"
python3 tools/harness.py check
```

The Gradle equivalents for core tests and a debug APK are `./gradlew --configure-on-demand :core:check` and `./gradlew :app:assembleDebug`. On Windows, use `gradlew.bat`. The SDK harness reads version, application ID and SDK levels from the app module. It does not require a Gradle download.

## Checks

Run these commands at the repository root. Only the four network probes contact data providers.

| Command | Scope |
| --- | --- |
| `python3 tools/harness.py test` | Offline fixtures, calculations, cache behavior, asynchronous transitions and remote navigation |
| `python3 tools/harness.py check` | Offline suite, APK build, alignment, signature, TV launcher, size and asset checks |
| `python3 tools/harness.py apk` | APK build and verification only |
| `python3 tools/harness.py preview` | Shared layouts rendered at 1920 × 1080 in `dist/preview` |
| `python3 tools/harness.py live --rounds 2` | Current schedules, detail, image responses and a second refresh |
| `python3 tools/harness.py browse` | Ranking categories, two weeks of historical results and game statistics |
| `python3 tools/harness.py archive` | Profiles, roster identities, historical records, awards and portrait decoding |
| `python3 tools/harness.py center` | Three NBA games, five football games, two player searches and four trophies |
| `python3 tools/portrait_index.py DIRECTORY` | Verify local squad snapshots against the [media index](MEDIA.md) |
| `python3 tools/source_archive.py` | Inspect allowlisted files and export a source ZIP with SHA-256 |

For previews, `SD_MEDIA` may point to a UTF-8 TSV mapping URLs to local files. `SD_FONT` and `SD_BOLD` accept local fonts with Latin and Chinese glyphs. The renderer falls back to placeholders without a media library. Keep these inputs outside the project.

## Signing and packaging

With no signing variables, the SDK harness generates a fresh PKCS12 identity in its temporary build directory. The local APK has a `-local` suffix and will not upgrade a build signed with another key. For release builds, set both `SPORTDECK_KEYSTORE` and `SPORTDECK_PASSWORD_FILE` to existing files outside the working tree. Pass the password through the file. Keep it out of commands and logs. The harness rejects incomplete configuration.

The source exporter includes the wrapper, CI checks, project guides, source code, resources and small test fixtures. It rejects symlinks, local user paths, recognizable secrets and private network addresses in text. Review each release before sharing. A pattern check cannot detect every secret or inspect unavailable repository history.

## Code structure

| Component | Responsibility |
| --- | --- |
| `Feed`, `EspnFeed`, `Explorer` | Provider requests, schema translation and read-only searches |
| `Boards`, `LiveEngine`, `Refresh` | Competition snapshots, polling, freshness and detail cache |
| `BrowseEngine`, `DirectoryEngine`, `ProfileEngine` | On-demand history, rankings, profiles, roster and awards |
| `Deck`, `Studio`, `MatchReports` | D-pad transitions, return state and match analysis screens |
| `Library`, `StudioEngine`, `LiveMoments` | Local preferences, foreground lookups, alert baselines and smart rotation |
| `Analysis`, `Rotation`, `ParallelDay` | Event alignment, lineup reconciliation and historical replay |
| `Surface`, painters and `DesktopSurface` | Shared drawing operations and offline previews |
| `MainActivity`, `Pictures` | Android lifecycle, input, preferences and bounded media requests |

The Android chart cache stores geometry for one lead plot and two shot charts. Publish a new detail snapshot when game data changes. Mutating a published shot list would leave the cached drawing stale. Keep text and remote media out of the chart callbacks. For a hardware check, capture the first 24 rapid tab changes and a repeat of 48 changes at 68 ms intervals, then change theme and game and check both courts.

All network callbacks publish to the UI executor. Stopping a session cancels pending work and invalidates old callbacks. Test stale responses whenever a selection may change before a request completes.

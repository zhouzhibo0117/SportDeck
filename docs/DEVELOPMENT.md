# Development

## Setup

Use JDK 17. For an APK, install Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` to the SDK directory. Gradle 8.9 and Android Gradle Plugin 8.7.3 compile Java 8 sources.

### Gradle

Run `./gradlew --configure-on-demand :core:check` for core tests or `./gradlew :app:assembleDebug` for a debug APK. On Windows use `gradlew.bat`. Gradle resolves JSON-java for the desktop tests. Android supplies `org.json` at runtime.

### SDK harness

The harness runs without a Gradle download. Install Python 3.9 or newer. The desktop suite uses JSON-java 20250107, which the commands below fetch and verify. Run them from the repository root on Linux or WSL.

```sh
mkdir -p .gradle
curl -fLsS https://repo.maven.apache.org/maven2/org/json/json/20250107/json-20250107.jar -o .gradle/json-20250107.jar
echo "85d4c1ab192d3117fd02c7fff1ec0fe63ade45cf56def7fe950ef060cf06e99f  .gradle/json-20250107.jar" | sha256sum -c -
export JSON_JAR="$PWD/.gradle/json-20250107.jar"
python3 tools/harness.py check
```

To test live video alongside the release, run `python3 tools/harness.py check --live-test 7`. This builds **SportDeck Live Test** under `dist/experimental/` with its own application ID, `tv.sportdeck.live.watchtest`. Increment the build number for each update. Set `SPORTDECK_TEST_KEYSTORE` and `SPORTDECK_TEST_PASSWORD_FILE` to external test-only files to keep the same signing identity across installs. With both unset, the harness creates a disposable identity.

The checked local APK appears under `dist/` with a `-local.apk` suffix. Use `python3 tools/harness.py test` for offline tests without the Android SDK.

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
| `python3 tools/source_archive.py --output-dir dist/check` | Check allowlisted files, local links, headings and both guides' release URLs. Write a ZIP and SHA-256 under `dist/check/`. |
| `python3 tools/source_archive.py --check-git --output-dir dist/check` | Also require a matching Git index and no unstaged tracked changes |

For previews, `SD_MEDIA` may point to a UTF-8 TSV mapping URLs to local files. `SD_FONT` and `SD_BOLD` accept local fonts with Latin and Chinese glyphs. The renderer falls back to placeholders without a media library. Keep these inputs outside the project.

### Continuous integration

[SportDeck checks](../.github/workflows/check.yml) runs three jobs on pull requests, pushes to `main` and version tags. You can also start it from the Actions tab.

- **Documentation and source ZIP** checks the Git index, validates links and rebuilds the archive from the extracted files. The two ZIPs must match byte for byte.
- **Offline tests and TV package** runs the SDK harness with a temporary signing key and verifies the TV launcher, signature, size and assets.
- **Gradle debug build** validates the wrapper, runs `:core:check` and builds `:app:assembleDebug` using the dependencies declared in Gradle.

CI needs no production signing credentials. The data probes are manual so a provider outage cannot block a pull request. Dependabot groups GitHub Actions updates into a monthly review.

## Signing and packaging

With no signing variables, the SDK harness generates a fresh PKCS12 identity in its temporary build directory. The local APK has a `-local` suffix and will not upgrade a build signed with another key. For release builds, set both `SPORTDECK_KEYSTORE` and `SPORTDECK_PASSWORD_FILE` to existing files outside the working tree. Pass the password through the file. Keep it out of commands and logs. The harness rejects incomplete configuration.

The source exporter includes the wrapper, CI checks, project guides, source code, resources and small test fixtures. It rejects symlinks, local user paths, recognizable secrets and private network addresses in text. Review each release before sharing. A pattern check cannot detect every secret or inspect unavailable repository history.

### Release checklist

1. Set `versionName` and increment `versionCode` in [the app module](../app/build.gradle.kts). Keep the Android version unchanged for documentation-only commits.
2. Run the SDK checks with the release signing configuration. Verify the package name, version, signing fingerprint and APK checksum. Record the results in [verification](VERIFICATION.md).
3. Update both READMEs, the [changelog](../CHANGELOG.md) and [project state](STATE.md). Stage intended changes, then run `git diff --cached --check` and `python3 tools/source_archive.py --check-git --output-dir dist/check`. Build the extracted ZIP in a clean directory.
4. Commit and create an annotated `v<versionName>` tag. From a clean checkout of the tag, run `python3 tools/source_archive.py --check-git` to generate the release ZIP and checksum in `dist/`. Attach only the signed APK, source ZIP and their two SHA-256 files to the release.
5. Compare the uploaded digests with the local files. After publishing, download both pairs without signing in and verify the checksums. For a local release, keep both guides linked to the last published assets. After publication, update the published version in `docs/VERIFICATION.md`, both download sections and the published source digest on `main` to avoid a self-referential checksum. Keep the published tag and files intact.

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
| `ViewerOptions`, `OptionsPainter` | Home layout and global display preferences |
| `Geography`, `AtlasPainter`, `MapMotion` | Offline geography, club and venue coordinates, camera interpolation |
| `FooterNote`, `MotionView` | Timed captions on the independent animation layer |
| `CenterPainter`, `ArenaArt` | Game Center, score presentation and offline stadium artwork |
| `Pictures`, `LogoCache`, `Disk` | Visible image requests, logo validation and disk budgets |
| `HomeCompetitions`, `HomePickerPainter`, `LivePulse` | Home selection, remote grid and live icon animation |
| `JrsDirectory`, `ScheduleReader` | Dated address bulletin, bounded refresh and schedule fallback |
| `WatchDiscovery`, `ListingPage`, `StreamCheck` | Event matching, channel selection and playlist validation |
| `WatchActivity`, `LiveTuning`, `VideoProbe` | Native playback, short-lived channel lookups and resolution checks |
| `MainActivity`, `Pictures` | Android lifecycle, input, preferences and bounded media requests |

The Android chart cache stores geometry for one lead plot and two shot charts. Publish a new detail snapshot when game data changes. Mutating a published shot list would leave the cached drawing stale. Keep text and remote media out of the chart callbacks. For a hardware check, capture the first 24 rapid tab changes and a repeat of 48 changes at 68 ms intervals, then change theme and game and check both courts.

All network callbacks publish to the UI executor. Stopping a session cancels pending work and invalidates old callbacks. Test stale responses whenever a selection may change before a request completes.

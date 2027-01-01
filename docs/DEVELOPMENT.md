# Development

Coding agents follow the [project defaults for parallel work](../AGENTS.md#parallel-work-by-default). Split independent tasks early. Use separate build folders, serialize commands to each emulator and run timing comparisons on an idle host.

## Game and navigation motion

Keep the projected match and visible row as the only data sources for motion. Use stable team and game keys. A new selection can cancel a cue, and a discarded view must release its animation state. Do not start a scoring cue from a cold snapshot. Score protection, delayed scores, stale data and reduced motion take precedence over live cues.

Run `python3 tools/harness.py test --suite motion` for the desktop transition checks. The [TV groups](EMULATOR_QA.md#game-and-navigation-motion) drive the installed board and player controls with test-only snapshots. The release APK contains no replay event generator.

## Setup

Use JDK 17. APK builds also use Node.js 18 or newer on PATH to compile football animation tracks. For an APK, install Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` to the SDK directory. Gradle 8.9 and Android Gradle Plugin 8.7.3 compile Java 8 sources.

### Gradle

Run `./gradlew --configure-on-demand :core:check` for core tests or `./gradlew :app:assembleDebug` for a debug APK. On Windows use `gradlew.bat`. Gradle resolves JSON-java for the desktop tests. Android supplies `org.json` at runtime.

### SDK harness

This branch builds **SportDeck** (`tv.sportdeck.live`) in `dist/`. Keep release and test signing identities separate. Run `python3 tools/harness.py notes` to print the bilingual highlights shared with the About page. The base APK budget is 1,664 KiB. The harness adds separate allowances for the compiled motion asset, offline artwork and venue photos. Signed stable builds require the complete pack and stay within the 64 MiB update limit. See [signing and release](#release-checklist) for the release workflow.

The harness runs without a Gradle download. Install Python 3.9 or newer. The desktop suite uses JSON-java 20250107, which the commands below fetch and verify. Run them from the repository root on Linux or WSL.

```sh
mkdir -p .gradle
curl -fLsS https://repo.maven.apache.org/maven2/org/json/json/20250107/json-20250107.jar -o .gradle/json-20250107.jar
echo "85d4c1ab192d3117fd02c7fff1ec0fe63ade45cf56def7fe950ef060cf06e99f  .gradle/json-20250107.jar" | sha256sum -c -
export JSON_JAR="$PWD/.gradle/json-20250107.jar"
python3 tools/harness.py check
```

To test live video alongside the release, run `python3 tools/harness.py check --live-test 7`. This builds **SportDeck Live Test** under `dist/experimental/` with its own application ID, `tv.sportdeck.live.watchtest`. Increment the build number for each update. Set `SPORTDECK_TEST_KEYSTORE` and `SPORTDECK_TEST_PASSWORD_FILE` to external test-only files to keep the same signing identity across installs. With both unset, the harness creates a disposable identity.

The APK appears under `dist/`. Disposable builds have a `-local.apk` suffix. Use `python3 tools/harness.py test` for offline tests without the Android SDK.

### Local crest library

The Gradle and SDK builds both run [the motion compiler](../tools/motion/compile.cjs) with Node built-ins. It emits a seekable `clubs.motion` asset from [team choreography](../tools/motion/clubs.cjs) and [the timing table](../tools/motion/timing.tsv). The compiler checks balanced drawing operations and rigid badge transforms. The app loads the visible team’s commands on the badge worker. NBA layers use native drawing code. Keep original artwork outside the repository.

For a pack prepared for 1.2.0, include the two additional UEFA inputs `club_7922.png` and `club_20025.png` using the exact digests in [the index](../tools/beta_crests.tsv). Older editions still resolve to their dated provider assets.

The SDK harness reads `SPORTDECK_CRESTS` for the stable app and the viewer Beta. It requires the full directory for a signed stable upgrade. Without it, an unsigned-source checkout can still build a disposable development APK with on-demand media. The separate `SPORTDECK_BETA_CRESTS` variable selects the older, partial viewer pack only when the full pack is unset. Use only artwork you have permission to use.

1. Use Node.js 26 with `@resvg/resvg-js@2.6.2`, `pngjs@7.0.0` and `sharp@0.35.6` in a separate tools directory for the complete pack.
2. Each line in [the index](../tools/beta_crests.tsv) records a key, optional last NBA season, SHA-256 and source URL. Name each input after the key with the URL's original extension. The build verifies every file locally and never fetches artwork.
3. The [dark variant index](../tools/beta_night.tsv) uses the same first year as the base design. For an HTTPS entry, provide `<key>_night.svg` matching the recorded digest. A palette entry uses the SHA-256 of the normalized SVG and zero-based inclusive path ranges with RGB fills. A raster entry uses the base file digest and an `ink:from=to@radius` rule with a minimum radius in percent of the image dimension. These entries need no extra files. Review each variant against its light original after a source or parser change.
4. Review [the trim list](../tools/beta_trim.tsv) for marks outside the design. Each entry pins the normalized SVG digest and specific paths. Inspect both sizes on both themes. A white area inside a crest can be part of the design.
5. Store each original from the [supplemental index](../tools/crest_sources.tsv) under `provider/<sha256>` inside the external directory. Each row gives the provider key, SHA-256, exact URL and optional ink recipe. Identical content shares a file. Preserve the actual format, even for a GIF or JPEG served at a PNG URL. Revalidate identities and media whenever an address, digest or variant changes.
6. Set the matching signing variables for an upgrade. Run the following command with the paths to the external dependencies and the complete pack.

```sh
NODE_PATH=/external/tools/node_modules SPORTDECK_CRESTS=/external/crests SPORTDECK_VENUES=/external/venues python3 tools/harness.py check
```

Compare packaged resources with the previous release before starting device checks. Run `node tools/crest_colors.cjs "$SPORTDECK_CRESTS" --check` with the same Node dependencies to verify the offline chart colours. Run without `--check` to regenerate `CrestColors.java` from the verified pack after an artwork change. Check both themes, the alternate kit colour and the no-colour fallback.

Private Beta builds use `SPORTDECK_BETA_PRIZES` for the 70 reviewed [award images](PRIZES.md). The directory contains one `<key>.png` per row in [the digest index](../tools/beta_prizes.tsv). The converter checks its hash, dimensions and corners. Neither external pack goes into source archives. For a new image, check the actual award, design period and recipient engraving before adding the source and digest. Refresh the coverage table from `PrizeScenarios` and test the preceding and following editions.

The converter keeps simple paths as Android vectors and uses a transparent rendering for SVG gradients, masks and other unsupported operations. The harness checks the complete set of drawable names. The complete pack uses the existing 24 MiB allowance plus 36 MiB for provider artwork. Raster files use lossless WebP where helpful, up to the largest requested 512 px edge. The stable updater limit stays at 64 MiB. The source archive includes the recipe and checksum index. It excludes all external team artwork. A source-only build can use the same dated network references, subject to availability.

## Live TV maintenance

See [Live TV rules](LIVE_RULES.md) for signing, offline verification, mirror checks and rollback. Rule publication uses a separate worktree and key. A regular build never needs a rule signing key.

## Test scope

Apply the [project defaults](../AGENTS.md#test-scope-and-turnaround) to each change. Choose by behavior and risk, including shared code. The time ranges guide planning. Keep all applicable checks even when they take longer.

| Scope | Typical time | Verification |
| --- | --- | --- |
| Icon, spacing or color | 2–4 min | Lint, run the affected desktop group and inspect emulator screenshots at the reported entry point. |
| Interaction or logic | 3–6 min | Add a regression case, check related entry points and replay the affected routes, including focus, Back and recovery. |
| Major feature or release | 10–20 min | Run the complete SDK check and the applicable emulator and network checks. Follow the release checklist for distribution. |

Start independent work together. Keep one input driver per device. Reuse fixtures and media only after verifying their digests. Confirm the installed APK hash before a batch. Rebuild when its inputs change and keep results separate by hash. Run the identity checks for names, logos, dates, text layout or translation changes. Record skipped cases and rerun failures after fixing their cause.

## Checks

Run these commands at the repository root. For a small change, lint first and run the nearest suite. Before a release, run the full check. The desktop checks run offline. Network probes and the running Android app contact their configured services.

```sh
python3 tools/source_archive.py --lint
python3 tools/harness.py test --suite video
```

The offline groups are `scores`, `home`, `visuals`, `motion`, `logos`, `video`, `browse`, `studio` and `center`. The runner rejects unknown groups. Only `test` accepts `--suite`. Omit it to run all groups.

| Command | Scope |
| --- | --- |
| `python3 tools/source_archive.py --lint` | Check release metadata, source budgets, privacy patterns and local links without writing an archive |
| `python3 tools/harness.py test` | Offline fixtures, calculations, cache behavior, asynchronous transitions and remote navigation |
| `python3 tools/harness.py check` | Offline suite, APK build, alignment, signature, TV launcher, size and asset checks |
| `python3 tools/harness.py apk` | APK build and verification only |
| `python3 tools/harness.py notes` | Print the bilingual highlights from the About page for the current version |
| `python3 tools/harness.py gallery` | Render both sets of desktop previews at 1920 × 1080 in `dist/gallery` |
| `python3 tools/harness.py bench` | Writes 768 synthetic league, team and flag files (52 KiB each), then reopens the store and counts hits. Separately measures desktop input and Java2D drawing for settings, NBA tabs and lineups over five passes after two warm-ups. |
| `python3 tools/harness.py preview` | Shared layouts rendered at 1920 × 1080 in `dist/preview` |
| `python3 tools/harness.py live --rounds 2` | Current schedules, detail, image responses and a second refresh |
| `python3 tools/harness.py browse` | Ranking categories, two weeks of historical results and game statistics |
| `python3 tools/harness.py seasons` | Verify historical tables and scoring leaders against the requested editions |
| `python3 tools/harness.py classics` | Compare the local catalog with event IDs, teams, scores, dates, selected players and their statistics |
| `python3 tools/harness.py archive` | Profiles, roster identities, historical records, awards and portrait decoding |
| `python3 tools/harness.py nba-totals` | Check current and past NBA player totals, eligibility, ordering and identity |
| `python3 tools/harness.py nba-brackets` | Check the complete 1984–2026 NBA playoff archive, including scoring, links and champions. This reads more than 120 monthly scoreboards. |
| `python3 tools/harness.py brackets` | Ten completed tournament editions, playoff counts, winners, progression and season separation |
| `python3 tools/harness.py center` | Three NBA games, five football games, two player searches and four trophies |
| `python3 tools/portrait_index.py DIRECTORY` | Verify local squad snapshots against the [media index](MEDIA.md) |
| `python3 tools/source_archive.py --output-dir dist/check` | Check allowlisted files, local links, headings and both guides' release URLs. Write a ZIP and SHA-256 under `dist/check/`. |
| `python3 tools/source_archive.py --check-git --output-dir dist/check` | Also require a matching Git index and no unstaged tracked changes |

For previews, `SD_MEDIA` may point to a UTF-8 TSV mapping URLs to local files. `SD_FONT` and `SD_BOLD` set the regular and bold fallback fonts for Chinese and other glyphs absent from the packaged faces. The renderer falls back to placeholders without a media library. Keep these inputs outside the project.

For a comparable run, keep the JDK, fonts, fixture media and display size fixed. The benchmark advances a simulated clock by 100 or 68 ms per input. Each interval has two warm-ups and five measured passes. It checks the expected tab after every input, reports p50, p95, p99 and maximum time, and counts samples over 16.67 ms. The Java2D work includes input dispatch and drawing. Measure presented frames on hardware separately.

On Android trace the sections named SportDeck.input and SportDeck.paint. On API 29 or later SportDeck.inputToDrawMs measures the latest key to the start of the next board or focus draw. Repeated input may share a draw. Use frame timeline data for presentation time. The panel cache takes immutable snapshots and excludes live badges, focus rings and changing names.

### Typography

[TypeStyle](../core/src/main/java/tv/sportdeck/TypeStyle.java) selects faces in design units. [TextFit](../core/src/main/java/tv/sportdeck/TextFit.java) measures each candidate at its final size, including a change of face when a number crosses the emphasis threshold. The Android renderer requests tabular figures. Use the emulator to verify exact digit widths and system fallback. Java2D uses the same font files with host-specific shaping.

The [font assets](SOURCES.md#typefaces) are static TrueType files for API 23 and later. Barlow Condensed Bold and ExtraBold match the upstream files. Inter uses four Latin subsets from the Google Fonts variable file (SHA-256 `29160a80ff49ddcab2c97711247e08b1fab27a484a329ce8b813d820dc559031`). The instances use optical size 14 and weights 400, 500, 600 and 700. Retain Latin Extended, combining marks, punctuation, numeric symbols and the `tnum` feature when refreshing the subsets. Keep the notices with the fonts and update the asset list in `tools/harness.py`.

### Android TV emulator

Set `SPORTDECK_VENUES` for a public release or `SPORTDECK_BETA_VENUES` for the private viewer. The directory holds the three unchanged [Commons files](SOURCES.md#venue-photos-and-maps), including Wikimedia’s 3,840-pixel-wide version of Chase Center. Name each file by its lowercase SHA-256 with no extension. The harness checks each original and the resulting assets. For the dedicated gallery test only, `tools/emulator_suite.py --build <test-apk> --venues <folder>` expects all reviewed originals in that format. Keep both input folders and the test APK outside the checkout. The viewer only decodes a visible venue. The opt-in `venue-sources` test checks the installed assets first and fetches the remaining originals. Keep the JPEG request header for the reviewed set. The Lyon host negotiates WebP when advertised, and two JPEG originals have PNG filenames.

The [TV regression checklist](EMULATOR_QA.md) covers rendering and Activity navigation. [emulator_suite.py](../tools/emulator_suite.py) builds a disposable test APK from `app/emulator` and shared desktop scenarios. It requires the matching external signing pair, package, version, emulator serial and Leanback support. Keep it private and never publish the test APK. Test the installed full APK with the [offline procedure](EMULATOR_QA.md#offline-crests). The matrix checks the compiled resources. The main APK includes neither instrumentation nor fixtures.

Use a dedicated Android TV AVD for routine APK tests. Boot it with a D-pad, a 1920 × 1080 display and an empty profile on the first run. Reuse the profile for upgrade tests. Set `ANDROID_SERIAL` to its emulator serial from `adb devices`.

```sh
adb -s "$ANDROID_SERIAL" install -r "$APK"
python3 tools/emulator_smoke.py --serial "$ANDROID_SERIAL" --screens dist/emulator
```

For archive regression, build the matching instrumentation with `--archive` and `--draws` pointing to the local snapshots. Use the same installed APK for these runs and give each emulator a separate output directory.

For [player regression](EMULATOR_QA.md#live-player-panels), run the two opt-in suites separately on one 16:9 AVD. The panel suite works with a standard instrumentation build. For both suites, build once with `python3 tools/emulator_suite.py --build "$QA/player.apk" --player-ffmpeg ffmpeg`. Supply the FFmpeg executable name or path at build time. Its `lavfi` color source and `libx264` encoder generate a 35-second silent 1280 × 720 clip inside the private test APK. Keep the installed app unchanged between runs.

| Arguments to the emulator suite | What to inspect |
| --- | --- |
| `--suite player-panels --screens "$QA/panels"` | Inspect both edges of each card and the feed picker over a solid color drawn on a real SurfaceView. Check both languages, both themes, motion, score and pause overlays. |
| `--suite native-player` | Use the FFmpeg-enabled test APK. Check actual video bounds, media clock, focus, pause, resume and Back in the secure player. Keep screen capture off. |
| `--suite offline-crests` | Build instrumentation with `--media` pointing to the replay’s media.csv. Disconnect SportDeck on the AVD first. Run cold profile, resource and Discover checks. |
| `--suite editions` | Include April 2016 in the draws and 2026/27 NBA steals in the rankings. Inspect six scoreboard headers plus eight bilingual, light and dark kickoff and season views. The April detail body is outside the fixture. |
| `--suite remote --route Pedri,PedriZh,Hornets,HornetsZh` | Use the current Barcelona roster and historical 2006/07 NBA directory. Check the last national row, labels, season, transparency, both themes and return state. |
| `--suite remote --route Jordan,JordanZh` | From the 1984/85 rookie award, inspect the single ten-year First Team entry in English dark and Chinese light. Visit 1987, select 1997 and return to the rookie row. |
| `--suite remote --route Steals,awards` | Open the latest NBA steals picker, move to page two, cancel and check focus. Open the 2023/24 award list and return to the same season. |
| `--suite crests` | Resolve every season in both themes and inspect the full set of sheets at header and list sizes. An asterisk identifies a separate night resource. This also checks Hornets transparency and renders the award pack. Check the final profile views for image cropping and theme selection. |
| `--suite remote --route Blocks` | Follow the English player table through per-game and totals. The live roster can change. Keep the fixed long-name tests too. |
| `--suite remote --route Compact,Search,center,Picks` | Check the four tabs, competition count, first frame of focus movement in Find, Game Center and Back. |

The script checks the emulator and Leanback flags before restarting SportDeck. It reads Home control bounds, visits Overview and Updates & feedback, checks the installed version and presses Back twice. A wall or an empty board can skip the Home row. Use Spotlight with a live game to check delayed video. Pass `--check-update` to query the public channel once. The script never accepts an update. Use `--adb` for a platform-tools executable or a wrapper that sets a separate adb server port.

| Change | Start with | When to use the target TV |
| --- | --- | --- |
| Layout, dates, language, focus, scores and profiles | Desktop fixtures and emulator key sequences | A TV-specific crop, scaling or key mapping problem |
| Playback and feed discovery | Simulated outages, native emulator playback, switching and Back | Chipset codecs, HDR, audio sync, hardware decoding or a failure on that network |
| Animation, startup and memory | Repeatable desktop and AVD workloads | Actual frame pacing, prolonged heat, low-memory restarts or remote latency |
| Signed updates | Manifest tests, local install over a previous APK and a separate test app for installer prompts | Device restrictions on install sources, firmware-specific confirmation or first production update on that device |

Keep direct and proxied results separate. An adb replacement checks signing continuity and retained settings. An in-app update also exercises the download, source permission and Android installer. Publish the tested APK before changing the [stable channel](APP_UPDATES.md).

### README gallery

Run `python3 tools/harness.py gallery` from the project root. The renderer uses the app version in Gradle and the same navigation paths in both languages. Use the font and media settings above. Optional `SD_GALLERY_FEEDS` points to a directory of scoreboard responses named by competition key, such as `eng.1.json`. These supply current competition artwork. The featured games retain their fixture IDs, scores and dates.

Use the same match and metric for the two languages. Check the NBA scoring leaders for long names and the advanced stats for percentage alignment. Render current and historical Games in the same time zone in both languages. Check the time bar, first day on each page, mixed results and fixtures, preceding week and selected day. Check team and player lists at both text sizes. Export both languages to WebP. Use a width of 1600 px for Spotlight and 1200 px for the other stills. For each NBA animation, combine `lead`, `shot-dark`, `nba` and `lead-light` in that order at 960 × 540 with a two-second delay. Keep the animation inside the expandable section.

Capture the two bracket views in each language on the Android TV emulator at 1920 × 1080. Use the same season and selected tie for each pair. For 2024/25, select Bucks–Pacers in the NBA and Liverpool–Paris Saint-Germain in the Champions League. Wait for the crests to load, then export as `playoffs` and `champions` at 1200 × 675.

Review both guides with the images loaded. The source check requires the complete `-en.webp` and `-zh.webp` sets in the corresponding guides.

### Continuous integration

[SportDeck checks](../.github/workflows/check.yml) runs three jobs on pull requests, pushes to `main` and version tags. You can also start it from the Actions tab.

- **Documentation and source ZIP** checks the Git index, validates links and rebuilds the archive from the extracted files. The two ZIPs must match byte for byte. On tag builds, the tag, Android version and download links must agree.
- **Offline tests and TV package** runs the SDK harness with a temporary signing key and verifies the TV launcher, signature, size and assets.
- **Gradle debug build** validates the wrapper, runs `:core:check` and builds `:app:assembleDebug` using the dependencies declared in Gradle.

CI uses disposable signing keys. Provider probes run manually. Dependabot groups GitHub Actions updates into a monthly review.

### Project links

The guides use repository-relative GitHub routes. The About QR code uses the project name and Android TV topic. Check the decoded address in both themes after changing it. The rule loader identifies the project by ID. Re-run the [signed rule probe](LIVE_RULES.md) after a transfer.

## Signing and packaging

With no signing variables, the SDK harness generates a fresh PKCS12 identity in its temporary build directory. The local APK has a `-local` suffix and will not upgrade a build signed with another key. For release builds, set both `SPORTDECK_KEYSTORE` and `SPORTDECK_PASSWORD_FILE` to existing files outside the working tree. Pass the password through the file. Keep it out of commands and logs. The harness rejects incomplete configuration.

The source exporter includes the wrapper, CI checks, project guides, source code, resources and small test fixtures. It rejects symlinks, local user paths, recognizable secrets and private network addresses in text. Review each release before sharing. A pattern check cannot detect every secret or inspect unavailable repository history.

### Release checklist

1. Set `versionName` and increment `versionCode` in [the app module](../app/build.gradle.kts). Set the same version in [ReleaseHighlights.java](../core/src/main/java/tv/sportdeck/ReleaseHighlights.java), review both languages and run `python3 tools/harness.py notes`. Keep the Android version unchanged for documentation-only commits.
2. Run the SDK checks with the release signing configuration and the complete offline pack. Verify the package name, version, signing fingerprint and APK checksum. Record the results in [verification](VERIFICATION.md).
3. Refresh the [README gallery](#readme-gallery), both guides, the changelog and project state. For a public release, set the release target in `docs/VERIFICATION.md` and point both guides at the new assets **before tagging**. Local builds may still link to the last public version.
4. Stage the reviewed files. Run `git diff --cached --check` and `python3 tools/source_archive.py --check-git --tag v<versionName> --output-dir dist/check` with the actual tag name. Build the extracted ZIP in a clean directory and compare its APK payload with the signed build.
5. Commit, create an annotated tag and regenerate the ZIP from a clean checkout of that tag. Push the branch and tag, check CI and upload the signed APK, the named source ZIP and their two SHA-256 files to a draft release.
6. Compare all four digests before publication. After publishing, verify both pairs without signing in. Keep the ZIP digest in its companion file and release notes. Embedding it in the source archive would change the digest.
7. [Sign and publish the stable manifest](APP_UPDATES.md#publish-an-update) after verifying the release files. Check the [Update channel](../.github/workflows/updates.yml) run for the release tag. If the manifest arrives after the waiting period, run the workflow again on `main`.
8. [Probe the same URLs](APP_UPDATES.md#channel-checks) from the release network with `python3 tools/harness.py updates`. Record any regional differences. Run an in-app check on the Android TV emulator.

## Code structure

| Component | Responsibility |
| --- | --- |
| `Feed`, `EspnFeed`, `Explorer` | Provider requests, schema translation and read-only searches |
| `AppRelease`, `UpdateChannel`, `UpdateFeed`, `UpdateState` | Signed app descriptors, bounded downloads and remote actions |
| `AppUpdates`, `TvInstaller` | Android lifecycle, archive checks and installer sessions |
| `Boards`, `LiveEngine`, `Refresh` | Competition snapshots, polling, freshness and detail cache |
| `GameTimeline`, `GamePeriod`, `MatchCards` | Local day, week and month navigation and a chronological list keyed by competition and event |
| `DataIndex`, `DataRows`, `HistoricalTeams` | Group-aware tables, metric columns and NBA identity by season |
| `BrowseEngine`, `DirectoryEngine`, `ProfileEngine` | On-demand history, rankings, profiles, roster and awards |
| `Deck`, `BoardCursor`, `DetailControls`, `VideoFocus` | Page transitions, match selection, row focus and return from playback |
| `Studio`, `CenterTools`, `DirectoryReports` | Game Center navigation, multiview, search and player history |
| `MatchReports`, `CompetitionReports` | Match analysis and standings projections |
| `SeasonFeed`, `BracketSeason`, `Bracket` | Calendar queries, edition identity and progression |
| `BracketView`, `BracketLayout`, `BracketPainter` | D-pad navigation, visible rounds, access controls and drawing |
| `Library`, `StudioEngine`, `LiveMoments` | Local preferences, foreground lookups, alert baselines and smart rotation |
| `Analysis`, `Rotation`, `ParallelDay` | Event alignment, lineup reconciliation and historical replay |
| `Surface`, `MatchCards`, `DetailPanels`, `DesktopSurface` | Shared layouts and offline previews |
| `RemoteKeys`, `FocusLabels` | Android key mapping and spoken focus descriptions |
| `ViewerOptions`, `OptionsPainter` | Home layout and global display preferences |
| `Geography`, `AtlasPainter`, `MapMotion` | Offline geography, club and venue coordinates, camera interpolation |
| `FooterNote`, `MotionView` | Timed captions on the independent animation layer |
| `CenterPainter`, `ArenaArt` | Game Center, score presentation and offline stadium artwork |
| `Pictures`, `LogoCache`, `Disk` | Visible image requests, logo validation and disk budgets |
| `HomeCompetitions`, `HomePickerPainter`, `LivePulse` | Home selection, remote grid and live icon animation |
| `JrsDirectory`, `ScheduleReader` | Dated address bulletin, bounded refresh and schedule fallback |
| `WatchDiscovery`, `ListingPage` | Event matching and channel selection |
| `LiveRead`, `LivePlaylist`, `StreamCheck` | Cancellable HTTPS reads, playlist validation and bounded fallback |
| `WatchActivity`, `LiveTuning`, `VideoProbe` | Native playback, short-lived channel lookups and resolution checks |
| `MainActivity`, `Pictures` | Android lifecycle, input, preferences and bounded media requests |

The source check limits new Java files to 500 lines. Two existing classes have higher ceilings in `tools/source_archive.py`. Lower those ceilings as responsibilities move out. The generated map data in `Land.java` is excluded.

The Android chart cache stores geometry for one lead plot and two shot charts. Publish a new detail snapshot when game data changes. Mutating a published shot list would leave the cached drawing stale. Keep text and remote media out of the chart callbacks. For a hardware check, capture the first 24 rapid tab changes and a repeat of 48 changes at 68 ms intervals, then change theme and game and check both courts.

All network callbacks publish to the UI executor. Stopping a session cancels pending work and invalidates old callbacks. Test stale responses whenever a selection may change before a request completes.

## Version tags

Only tag a verified commit when building a GitHub Release. Read the version from `app/build.gradle.kts` and verify the release commit. Skip tags for local builds, emulator tests and private TV Betas. Never move a released tag to a later fix.

```sh
version=$(sed -n 's/.*versionName = "\([^"]*\)".*/\1/p' app/build.gradle.kts)
test -n "$version" && git tag -a "v$version" -m "SportDeck $version"
git show --no-patch "v$version"
test "$(git rev-parse HEAD)" = "$(git rev-parse "v$version^{commit}")"
```

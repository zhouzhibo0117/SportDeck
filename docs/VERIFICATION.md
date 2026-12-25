# Release verification

2026-12-26 · SportDeck 0.15.0 · version code 45 · `tv.sportdeck.live`

## Release files

Release links target `0.15.0`.

[0.15.0 release](../../../releases/tag/v0.15.0) · Checksums refer to the named APK and source ZIP. The ZIP includes the Gradle wrapper.

| File | Verification |
| --- | --- |
| [SportDeck-0.15.0.apk](../../../releases/download/v0.15.0/SportDeck-0.15.0.apk) · 951,495 bytes | [SHA-256](../../../releases/download/v0.15.0/SportDeck-0.15.0.apk.sha256) |
| [SportDeck-0.15.0-source.zip](../../../releases/download/v0.15.0/SportDeck-0.15.0-source.zip) | [SHA-256](../../../releases/download/v0.15.0/SportDeck-0.15.0-source.zip.sha256) · generated from the tag |

```sh
sha256sum -c SportDeck-0.15.0.apk.sha256
sha256sum -c SportDeck-0.15.0-source.zip.sha256
apksigner verify --print-certs SportDeck-0.15.0.apk
```

In PowerShell, use `Get-FileHash .\SportDeck-0.15.0.apk -Algorithm SHA256`.

The signing certificate SHA-256 is `a3199c2fae3b3b40d0d308c029c7d3e9de0cac4d2d29f219d1788d42f876c871`, unchanged from 0.5.0. The APK passes v1, v2 and v3 signature checks and ZIP alignment. The TV APK declares `INTERNET` and `REQUEST_INSTALL_PACKAGES`. [App updates](APP_UPDATES.md) require an explicit check and Android confirmation.

## 0.15.0 checks

### Desktop and Android TV emulator

The release build passed 6,313 checks with the SDK harness defaults. The signed APK SHA-256 is `3c6de486e303ecd468aca071f2188fe785b3d25238ddc562069ce9619f735ced`. Earlier display tests used host fonts and saved media. The emulator ran Android TV API 36 at 1920 × 1080.

- The preview configuration passed 6,302 checks. The local APK built from the source archive passed signature verification. The emulator's installed APK matched the build by SHA-256.
- Opened all 19 supported competitions through Rankings on the first build. Results, season selection, round lists, two-leg scores and the return path from a single game were checked separately.
- The network probe checked ten completed editions, including the 2020 and 2021 NBA playoffs, the 2024/25 Champions League and two Club World Cups played in 2023.
- Replayed 39 season samples across the 19 competitions. Separate browsing checks returned 65 populated tables and four empty categories. Premier League and NBA historical games opened with team and player statistics.
- A 16-second network delay triggered Retry. Removing the delay and pressing OK loaded the NBA draw. The final install passed Home, About and Back. Switching seasons reached the 2018 World Cup and 2016 European Championship qualifying play-offs and the 2022/23 and 2024/25 Nations League.
- A 72-key NBA run crossed both conferences four times. Frame-time P95 was 28 and 29 ms in the first two builds. Three runs after limiting gradient overdraw and reusing text display lists gave 18, 18 and 21 ms. The final build measured 19 ms in all three 2025/26 runs.
- The 2024/25 draw measured 26 ms as badges loaded. Three subsequent runs including the last second of animation gave 28, 26 and 27 ms. Repeating the 2025/26 protocol on 2024/25 gave 18, 26 and 27 ms. Focus returned to the original series and the crash log stayed empty. These emulator samples vary with GPU load. Physical TV performance and live changes during an active knockout round remain unverified.

### Published files and updates

- GitHub Actions passed the source, SDK and Gradle jobs on both `main` and `v0.15.0`. The tagged ZIP reproduced byte for byte. Its SHA-256 is `0699ed3c3567822e31cfd620fcae058f9b0696ac68457d5bd8a6c46a40b7ac3e`. Rebuilding the extracted source reproduced all 17 APK entries. Verify the distributed APK against the checksum above.
- Anonymous downloads of all four release files matched the local digests. Both GitHub guides loaded 17 localized images each at desktop and phone widths. The release page listed all four files and both languages.
- The [signed update](../../../tree/d368a858fb4d6751265341d8710d487b0e601f7a) passed verification on GitHub Actions and the release workstation. Both APK routes and all four required manifest routes matched 0.15.0. jsDelivr accepted both purge requests. The [legacy Fastly alias](APP_UPDATES.md#channel-checks) still returned 0.14.2 on those checks. Only 0.13.0 and 0.13.1 use it as a fallback.
- On a clean Android TV API 36 emulator, 0.14.2 offered **Download & install** for 0.15.0. After an in-place ADB install of the public APK, 0.15.0 reported **Up to date**. The installed SHA-256 matched the release. Home, About and Back passed. In-app installer prompts and physical TV performance were outside this run.

## 0.14.2 checks

This release includes the motion changes and the 0.14.1 corrections. The two rounds below separate the initial candidate from the final build.

### Desktop and emulator

- `python3 tools/harness.py check` passed 6,150 scenarios, assertions and remote transitions before the release documentation refresh, including 122 logo checks. Coverage includes malformed metadata, expiry, disk bounds, rewrites, equal timestamps, independent budgets, clears and time zone changes.
- The signed APK is 931,015 bytes. SHA-256 is `6f437ceaca77764b477a2a1a02247ac00d30442fc9d7b3618055cd0e62f8f548`. The v1, v2 and v3 signatures passed verification.
- The desktop logo workload wrote 768 synthetic files of 52 KiB each, then opened a new reader. The counts increased from 629 to 768 warm hits. The median of three write p95 results fell from 12.076 to 0.579 ms. These figures measure local files with no network, image decoding or TV rendering.
- The dedicated Android TV emulator (API 36) accepted the signed 0.14.2 upgrade. The installed file matched the candidate digest. Launch, home actions and spacing, About, Updates and Back passed. The Windows emulator process exited during three separate attempts at longer runs. The remaining scenarios used host OpenGL with Vulkan disabled. Emulator timing is excluded from TV results.

### Public release checks

- The tagged source ZIP reproduced byte for byte. The extracted release tree passed 6,161 checks. Its rebuilt APK matched the tested app across all 17 file entries. Use the published APK checksum to verify the download.
- GitHub Actions passed the source, SDK and Gradle checks for the release commit on both the main branch and the tag. All four assets were downloaded without signing in and matched the local SHA-256 values.
- The release workstation verified the signed [update descriptor](../../../tree/app-updates), both APK routes, the branch and commit mirrors, and the legacy Fastly URL. The two APK routes served the same bytes. Results can vary across networks and caches.
- On a fresh Android TV emulator (API 36) using the host proxy, 0.13.2 offered **Download & install** for 0.14.2. After an in-place ADB install of the public APK, the app reported **Up to date**. Home, About, Updates and Back passed. The system installer confirmation screen was outside this run.

### Physical TV · Android 14, 1920 × 1080 at 60 Hz

The first separate test package exercised 44 paired sequences with the same fixtures, local images and key order. It ran the 0.14.1 baseline followed by the 0.14.2 candidate. The cases covered all top-level pages, the multi-game and director layouts, score changes, navigation and Back, history, standings, search, football, basketball, profiles, settings, reduced motion, high contrast, offline views and the local video controls. These are grouped scenarios. They do not individually time every data-dependent effect.

- Android FrameMetrics reported 231 of 5,094 frames above 33.3 ms on the baseline (4.53%) and 85 of 5,099 on the first candidate (1.67%). No metric notifications were dropped during these sequences. The high baseline cost of the first stadium transition sequence accounts for much of this difference. The test order was fixed and frame counts varied.
- Consecutive stadium switches went from a 39.2 ms p95 to 21.9 ms. The candidate had no frames above 33.3 ms in 37 of 44 scenarios. The first pass still had slow frames on competition filtering, tab changes, rankings, NBA margin analysis and playback. The worst player window frame was 222.0 ms. Local playback, side controls, channel switching, pause and resume alone cannot establish streaming reliability or audio sync.
- For each version, the test requested 30 synthetic 500 px logos across leagues, teams and countries, first at list size and then at profile size. The baseline held 25 large copies at the polling limit, with 352 fresh-file reads across repeated polls. The candidate reused all 30 immediately with zero reads. After ten large photos the baseline reread all 30. The candidate still had all 30 in memory. Both versions recovered all 30 from files after recreating the loader.
- A separate online pass drew 126 entries across 24 competitions. The first route recorded 32 logo source requests. A shorter repeat after recreating the activity recorded 19 fresh-file reads and 5 source requests. Repeated draws can reuse the same badge. These are call counts and the routes differ. Across four online samples, 3 of 433 frames exceeded 33.3 ms. Real feed availability, cache permissions, validation and connection speed can vary.

### Follow-up on the same TV

The second test package compared the first candidate with one change. The final build keeps the same directional slide and easing but holds text at its original scale. The match lift, photo reveal and remote focus animations remain. The run included repeated sequences and a stadium control. It did not repeat the entire 44-case sweep.

Frames above 33.3 ms across 18 targeted sequences went from 120 of 2,756 (4.35%) to 2 of 2,758 (0.07%). The following table shows window p95 in milliseconds and the count of frames over 33.3 ms. The two runs follow the same input route.

| Sequence | First candidate p95 | Final p95 | First slow / total | Final slow / total |
| --- | ---: | ---: | ---: | ---: |
| Competition filter | 56.4 | 14.6 | 31 / 139 | 0 / 143 |
| Competition filter repeat | 18.3 | 12.5 | 0 / 149 | 0 / 149 |
| Top tabs | 55.6 | 22.7 | 27 / 127 | 2 / 126 |
| Top tabs repeat | 55.6 | 15.8 | 31 / 128 | 0 / 127 |
| NBA tabs | 42.5 | 15.4 | 14 / 178 | 0 / 178 |
| NBA tabs repeat | 37.4 | 13.1 | 11 / 177 | 0 / 177 |
| Football tabs | 22.3 | 17.1 | 0 / 100 | 0 / 99 |
| Football tabs repeat | 20.1 | 14.6 | 0 / 99 | 0 / 99 |
| Schedule | 16.2 | 16.0 | 0 / 177 | 0 / 178 |
| Schedule repeat | 18.6 | 15.5 | 0 / 177 | 0 / 178 |
| Lineup | 16.6 | 15.2 | 0 / 227 | 0 / 228 |
| Standings | 28.6 | 17.5 | 5 / 151 | 0 / 150 |
| Standings repeat | 15.8 | 15.9 | 0 / 150 | 0 / 150 |
| NBA margin analysis | 18.3 | 12.9 | 0 / 183 | 0 / 182 |
| NBA margin analysis repeat | 17.8 | 12.8 | 0 / 183 | 0 / 183 |

This measures Android window rendering in the isolated test app. Shared loads, first use, variable input timing and a small sample can affect the results. Remote latency and sustained 60 fps remain unverified. The launcher and updater in the signed app do not contain the fixture driver, event receiver or timed inputs.

The TV package service confirmed the in-place upgrade from signed 0.14.1 (43) to signed 0.14.2 (44). A separate readback confirmed the installed version. Launch was requested. The final package did not send screenshots or frame timings.

## 0.14.1 checks

Local test build, 2026-12-25. Public downloads and in-app updates were at 0.13.2 (41).

### Package and automated checks

- The SDK build passed 6,106 desktop checks, including 219 motion checks. The 178 additions since 0.14.0 cover the Results menu (48), rapid navigation and search (114), and football phases and rotation (16).
- The signed APK is 926,919 bytes. SHA-256 is `1c308b93020037136dfb50fb5396d716959b152992f7ed6594c527cfd0f052cd`. ZIP alignment and v1, v2 and v3 signature checks passed.
- A dedicated Android TV emulator (API 36) accepted the in-place upgrade from 0.14.0 to 0.14.1. The installed APK matched the candidate digest. Launch, Home spacing, About, Updates and Back passed. The emulator crash buffer was empty. A separate fixture build exercised the two-game rotation cases below.

### Physical TV · Android 14, 1920 × 1080 at 60 Hz

The TV package service confirmed in-place installation of the signed app from 0.13.2 (41) to 0.14.0 (42), then to 0.14.1 (43). A second package query confirmed version 43. A launch request was sent. The service did not verify the foreground screen of the signed app. The 265 captured application views came from four test builds across the investigation, including intermediate and loading states.

- A separately signed test app ran on this TV with its own storage. The runs combined foreground Android key events and direct setup of complex cases. Captures cover the app window. User storage in the main package was kept separate. The test runner, test video and fixtures are outside the signed candidate.
- The network board reported 24 synchronized competitions and 126 entries. Checks covered starring and unstarring, competition filtering, 2/3/6-game layouts, swapping, pinning, rotation, Schedule page reversal, detail and Back, football and NBA previews, Results, Rankings and player and team profiles. Search included player, team and date queries. Some pages were caught during loading. The league knockout page had no records.
- Two historical NBA games advanced together in replay and returned to the start. Real results showed a 109–114 margin split into +2, −12 and +5 for Golden State. Switching teams reversed all signs. A second game covered a player-filtered shot chart and 25 lineup entries.
- Settings covered both languages, both themes, full effects, reduced motion, high contrast, large type, service status, help, attribution, licences, privacy and update feedback. Cache deletion was cancelled. Preference reset was left untouched. A light ranking fixture initially omitted the map layer. A separate check in the normal activity with a populated table confirmed the light map, heading and rows together.
- Fixed inputs exercised lineup selection and roster, timed shots and penalties, scoring and correction, the final whistle, multiview score changes, same-clock free throws, scoring runs, five-player substitutions, milestones, season gaps, awards and failure placeholders. Failure was simulated inside the app.
- Native playback used a local test clip. Two choices used that same clip and a third forced preflight failure. The panel changed scale from 1 to 0.7 and back. The score strip hid after about three seconds. The picker changed edges. The second selection became active on its first frame. Preflight failure kept the existing player and returned to the picker. Layered Back and pause/resume were exercised.

### Regressions found during the TV run

- The selected-day menu had a week label that still opened the day's games. The old code failed the new test. On the TV, the December 12–18 NBA week contained 44 games. December 18 narrowed this to 3. **Whole week** restored the same 44. Desktop tests also cover empty days.
- The original stoppage-time sample kept a single live match on screen despite the late-game predicate being false. A test with an explicit second-half status reproduced the failure at 80 minutes. Active halves now use the same break detection as the scoreboard. With two simultaneous simulated games, the TV and emulator both switched from a halftime break and a normal 48th minute after the configured eight seconds. Both held a 90+3′ draw and resumed rotation on a two-goal lead.

### Frame samples and limits

The first 0.14.0 test build recorded Android FrameMetrics total duration during short input sequences. Samples include application rendering. They exclude the physical remote path and TV panel latency.

| Sequence | Frames | Median | p95 | Max | Over 33.3 ms |
| --- | ---: | ---: | ---: | ---: | ---: |
| Spotlight changes | 215 | 9.6 ms | 20.1 ms | 63.5 ms | 6 |
| Schedule navigation | 98 | 14.9 ms | 17.1 ms | 27.1 ms | 0 |
| NBA tabs during loading | 180 | 7.5 ms | 10.1 ms | 11.6 ms | 0 |

The TV retrieved the signed 0.13.2 descriptor. In a separate check of that response, the production verifier with the main application ID and code 43 returned **Newer version installed**. The test package rejected the identity mismatch as expected. The public branch reference matched the local release copy and the signed release APK digest matched. A direct desktop update probe timed out. An in-app install was outside this run.

Still open are a live provider stream and recovery, audio sync, hardware key latency, prolonged playback and heat, live ranking and bracket changes, 4K/HDR and other TV models. No live score changed on the network feed during the run. The short samples include several slow Home frames.

## 0.14.0 checks

Local test build. The public release and app update channel were at 0.13.2 during these checks.

### Signed package

- The SDK build passed 5,928 desktop checks including 203 in the new motion suite. The suite covers interrupted transitions, game and team identity, score corrections, reconnection, missing statistics, ranking changes and reduced motion.
- The signed APK is 926,919 bytes. SHA-256 is `01cbc349b4c423976d89b36f184c0c4756bf2fb8d141a628e11ba22713cd11e7`. APK alignment and v1, v2 and v3 signatures passed.
- A dedicated Android TV 16 emulator (API 36, 1920 × 1080) received 0.13.2 (41) and then 0.14.0 (42) in place. The installed APK matched the candidate digest. Simplified Chinese and Light survived the update. Home, About, What’s new, Updates & feedback, a quick reversal in Schedule, details and Back passed with an empty crash buffer.
- Additional local passes covered English Dark, starring and removing a game, Chinese Light with Less Motion and a zero system animation scale. The setting was restored after the check.

### Data and playback

- The live probe read 24 competitions plus selected football and NBA details and images. No live game was available for the second refresh. The browse probe read 65 populated ranking tables, four expected empty categories and Premier League and NBA results with player and team statistics.
- The archive probe checked NBA, Bundesliga and EURO rosters, records and portraits. The match center probe passed three NBA games, five football games, two player lookups and four trophy images. One football game included 31 mapped shots. Four had none. The shootout sample contained ten attempts.
- A separate emulator test package used fixed data for multiview swaps, a formation and roster, shot intervals, ordered penalties, free throws, five-player groups, the scoring breakdown, large ranking text and player profiles. Stepping back through penalties hides subsequent results on both sides. The 122–115 test game reconciled to −6, +9 and +4 points. Changing the reference team reversed the signs.
- Local test video and a controlled failed preflight exercised companion scores, picker docking, first-frame confirmation, keeping the current decoder on preflight failure, the three-second strip and layered Back. Test media and fixture entry points are excluded from the candidate.
- Physical TV input latency, frame pacing, older Android compositors, real live changes, provider failures, prolonged playback and audio sync remain open. The later physical run is recorded under [0.14.1](#0141-checks).

## 0.13.2 checks

Android TV 16 emulator, API 36. The last physical TV check used [0.13.0](#0130-checks).

### Release build

- Installed the signed 0.13.1 APK on a dedicated Android TV emulator and selected Simplified Chinese and Light. An in-place ADB install of 0.13.2 retained both preferences. The installed APK matched the release file by SHA-256.
- Checked Home, Overview, What’s new, Updates & feedback and Back in Chinese Light and English Dark. The crash buffer was empty.
- Rebuilt the application from the source ZIP. The contents of all 17 APK entries matched the tested release. The two APK containers have different hashes. Use the published checksum for the download.

### Public update channel

- The [update checks](../../../actions/workflows/updates.yml) passed on GitHub Actions and the release workstation. Both verified the signed 0.13.2 manifest on GitHub, jsDelivr and GitHub Raw. Both APK downloads matched the release digest. All four release assets passed a separate anonymous download check.
- jsDelivr accepted two refresh requests. The legacy Fastly URL still served the signed 0.13.0 manifest on both networks. [Only 0.13.0 and 0.13.1 use that fallback](APP_UPDATES.md#channel-checks).
- Direct checks failed on the emulator. With the host proxy, 0.13.1 offered **Download & install** for 0.13.2. After an in-place ADB install of the public APK, 0.13.2 reported **Up to date**. The Android installer prompt was outside this run.

### Typography and navigation

- The SDK release build passed 5,735 checks in UTC. Home card checks cover Shanghai, UTC, Los Angeles and Kiritimati. The APK contains six Latin font files and two licence notices. None of the fonts includes Han characters. Gradle also passed with a separate host font for Chinese.
- A fixture build on Android TV 16 rendered 66 states in both languages and both themes at 1920 × 1080. The light runs used reduced motion. Of 12,214 text runs, none extended outside the viewport or overlapped another label in the same layer. The cache counters use an explicit ellipsis while loading.
- Sixteen player overlay captures covered feed selection, docking, the score strip and pause. Android reported no ellipsized lines. These checks used a blank video surface. Live decoding and TCL rendering remain untested for this change.
- At 1280 × 720 the search dialog hid its duplicate heading. Both languages kept the full name and both action buttons above the keyboard.
- The pre-release test build passed Home, About, updates and Back. At 1280 × 720 the large NBA points table kept Shai Gilgeous-Alexander and Giannis Antetokounmpo on one line.
- Both 65-key runs kept the same process. After warm-up, a separate 60-key run on SwiftShader measured 85 ms median / 129 ms p95 with system fonts and 85 ms / 109 ms with the new fonts. Both builds missed frame deadlines. Timings varied with host load.

## 0.13.1 checks

Android TV 16 emulator, API 36, 1920 × 1080. The last physical TCL check used [0.13.0](#0130-checks).

| Area | Coverage |
| --- | --- |
| Desktop | 5,303 checks, including day changes, leap dates, daylight saving transitions, time zone changes, civil birthdays, spoken dates, cross-year headers and pagination. Checked all seven weekday labels in both schedule layouts with the gallery fonts and the default Java fonts. |
| Schedule and Results | English and Chinese, light and dark themes, reduced motion, NBA and football. Selected December 1 in the grid, checked the November–December range and browsed a previous year. Opened a game on page two and returned to the selected row. |
| Live data | Service status showed 24 of 24 competitions synced. Checked local timestamps for scores and live rules. |
| Home and About | The favourite control stays next to Game Details while feeds load. The installed and public versions omit the Android build code. |

### Earlier emulator trials

- Reproduced the empty space on 0.13.0. Installed the signed 0.13.1 candidate with adb over 0.13.0. The Chinese language setting survived.
- Fiorentina vs Bologna showed an 18 px gap between Game Details and Star during discovery. The same match gained Watch live with 18 px on each side. The native player reported 1920 × 1080 AVC and returned to Home.
- The original build reported **Up to date**. The candidate reported **Newer version installed** and public release 0.13.0. Both checks used the host proxy on the AVD. The initial direct request failed. No proxy is bundled.
- A separate QA package used a signed local fixture with a test identity. Denying the install source and cancelling the installer each kept 0.0.1. After retry and system confirmation, the package reported 0.0.2 and retained Chinese. Source access was reset and the QA app removed. This test did not use the public download endpoint.
- [Emulator smoke test](DEVELOPMENT.md#android-tv-emulator) passed in English and Chinese. Physical remote latency, TV frame pacing and audio output were outside this run.

## 0.13.0 checks

| Test | Result |
| --- | --- |
| Signed APK | 488,034 bytes · version code 39 · v1, v2, v3 · same signing certificate as 0.12.1 |
| SHA-256 | `9519015374624effa5a67674694d4eb67a0291af74c307c2f3b08de01b7c61c4` |
| Desktop | 4,683 scenarios, assertions and remote transitions. Both themes and languages. Signature, package, version ordering, redirects, damaged transfers, cancellation and stale callbacks. |
| Publishing tool | Reproduced the public signature. Rejected a draft, a prerelease, a mismatched tag, a missing asset and a bad digest. |
| TCL Q9L Pro · Android 14 | The independent test app updated itself from v38 to v39 via Android's confirmation screen. A separate local HTTPS endpoint served the signed trial. A theme and a test follow survived the update. Rechecking reported the current version. |
| Pre-release download test | The release asset host timed out on the TV. With the contents API, the TV verified the complete 475,746-byte public 0.12.1 APK and its signing certificate. |
| Cancellation and integrity | In v40, Back cancelled a check and a download. A second file with one byte changed failed verification before installation. |
| Production | TCL transfer installed 0.13.0 over 0.12.1. Three package reads agreed. Before publication, the viewer confirmed that the TV correctly identified 0.12.1 as an older release. |

After publication the TCL viewer confirmed **Up to date** with public version 0.13.0. Both APK routes matched the signed manifest.

The trial already had installation access. The first-time permission prompt and device policy denial remain untested on this TV. A production-to-production update through SportDeck requires a later public build. [Update channel](APP_UPDATES.md)

## 0.12.1 checks

| Test | Result |
| --- | --- |
| Signed APK | 475,746 bytes · version code 38 · v1, v2, v3 · same signing certificate as 0.12.0 |
| SHA-256 | `e996264642f1a62910ff964d6b29ca832048116de0e844bdd022bd146e70ae03` |
| TCL Q9L Pro | In-place update from 0.12.0. Three package reads agreed. The viewer confirmed startup and the project label without an account name. |
| Independent trial v37 | 16 About pages, 26 checkpoints, 81 key presses, zero focus errors. Two final Back presses returned to Home. |
| Rapid navigation | 40 presses at 95 ms intervals. 253 frames at 60 Hz. Median 8.0 ms, p95 11.5 ms, maximum 13.6 ms. |
| Project QR | Both desktop and both TV captures decoded to the same GitHub query. One matching repository at test time. Search results may change. |
| Live rules | GitHub and both jsDelivr hosts returned identical verified v1 bytes. The TV reported v1 current after a manual check. |
| Desktop | 4,463 scenarios, assertions and remote transitions. Both languages, two themes and all effect modes. |

Frame timings cover the warm About view in the trial package. The release has no capture or input hooks. Hardware TalkBack, playback and self-installation were outside this run.

## 0.12.0 checks

The TCL Q9L Pro reported 0.12.0 (37) after updating from 0.11.4, on a second package query and before launch. The viewer opened About and confirmed the installed version and the removal of the description below the logo. The signed release is 479,842 bytes. SHA-256 is `382609434a93382785de8ba56e9046b3839a9e20747d853f7a30f224e0880f17`. The signing certificate matches 0.11.4. The TV launcher, v1–v3 signatures, alignment and absence of trial hooks were checked. The app requests only internet access.

- The independent v36 trial on Android 14 (60 Hz) reached all 17 About pages. All 25 checkpoints and 40 rapid focus changes matched expectations across 76 scripted key presses. Two further Back presses returned to Home. The trial covered Chinese in dark mode and selected English pages in light mode with reduced motion. The release and issue links decoded correctly from TV captures.
- The rapid test moved between topics every 95 ms. Across 253 Android frame samples the median was 8.1 ms, p95 was 11.7 ms and the maximum was 14.4 ms. These measurements cover the trial's warm About screen only. They do not measure playback or end-to-end remote latency.
- The desktop harness passed 4,543 checks. Coverage includes both languages, both themes, all three effect modes, long version names, empty responses, cached scores, failures, focus, Back and accessible text. The offline licence matches LICENSE. Four desktop QR images decoded to the two public URLs.
- The public Releases page still lists 0.8.1. App self-installation and TalkBack on hardware were not tested. Signed live rule updates remain separate from application releases.

## 0.11.4 checks

The TCL Q9L Pro reported SportDeck 0.11.4 (36) after an in-place update from 0.11.3, on a separate package query and at launch. Startup and logo rendering passed visual review. The signed APK is 467,554 bytes. SHA-256 is `fd18fc1267a47951218bcc959998cbdf9917e7a0927f7aaa3dd8af6ea6eb677e`. The signing certificate, v1–v3 signatures, alignment, launcher and package were checked. The release contains no scripted input, receiver or trial fixtures.

### Competition logos on TCL

The independent app replayed scoreboard extracts with on-demand image requests. Both trials used the same public Club World Cup final (event 735958). Screen setup was scripted. Android key events moved focus across all 24 choices and back at 88 ms intervals.

| Trial | Direction keys | Frame samples | Median | p95 | Maximum | Over 33.33 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| v34 | 46 / 46 | 268 | 8.7 ms | 12.0 ms | 12.8 ms | 0 |
| v35 | 46 / 46 | 269 | 8.7 ms | 11.9 ms | 13.7 ms | 0 |

- Both trials loaded all 24 competition logos in each theme. Back returned to Home. Frame times cover the warm filter navigation sequence and exclude startup, network waits and other pages.
- v34 covered Schedule, the competition menu, Results, Home, match details and Center. PSG’s blue outer edge and the gold competition mark sat directly on the page. The English update label was truncated.
- v35 showed the complete English label in both themes, eight visible competition marks in Rankings and the PSG row in Schedule. The trial verified artwork, not the availability of current standings, full match reports or public video streams.

### Desktop and network

The desktop harness passed 2,867 checks. Regression tests cover reordered or missing images, a failed dark download, transparent corners in the PSG schedule row, fallback symbols, cache URL restrictions and the English status label. The network probe returned scoreboards for all 24 competitions. Of the 24 captured logo lists, 23 supplied a dark URL. Coppa Italia supplied only a default. Twelve pairs had identical files and eleven differed. No source images are bundled with the release.

## 0.11.3 checks

The TCL Q9L Pro updated from 0.11.2 (34) to 0.11.3 (35). The package query, installer and launch check agreed. Startup and crest rendering passed visual review. The signed release is 467,554 bytes. Its SHA-256 is `e85ed5e92cd2674be135175a458f6168373e47b1223c4308400c4e8ef2d6c337`. Checks covered the existing signing certificate, v1–v3 signatures, package identity, ZIP alignment and the absence of test hooks.

- The independent v33 trial used sample pairings with live image requests. All targets were ready across ten captures covering Home, Schedule, details, multiview and Juventus in both themes. The test selected the correct game on 36 of 36 channel-key presses, 92 ms apart. Across 175 Android frame samples the median was 8.3 ms, p95 was 28.8 ms and the longest took 35.2 ms.
- The desktop harness passed 2,834 checks. All 30 NBA marks and both Juventus variants fit seven slot sizes. The 500 × 500 Lakers and Nuggets files contained 460 × 282 and 460 × 460 visible shapes. The Bulls’ reds had previously triggered a luminance-only background rule.
- Replayed [Club World Cup event 735958](https://site.api.espn.com/apis/site/v2/sports/soccer/fifa.cwc/scoreboard?dates=20250713) through the desktop renderer. The 0.11.2 Schedule drew a pale rounded rectangle behind PSG. The 0.11.3 renderer preserved the transparent corners with the same bytes. Both PSG image variants matched, with 70,531 fully transparent pixels each. The competition icon still had a separate background in this build.

## 0.11.2 checks

### Installed release

On December 20, 2026 the TCL Q9L Pro updated SportDeck 0.11.1 (33) to 0.11.2 (34) in place. The installer, a separate package query and the launch check all returned version 34. The test receiver was closed before the release install. The viewer confirmed that the installed app opened, tabs switched correctly and NBA matchups showed the visitor first.

The local APK is 467,554 bytes. SHA-256 is `fdd893bbd3cb770b2e0d1cce8c7d25e6ec084633e2a3accf7460f770dc030bd3`. APK signatures v1, v2 and v3, signer continuity, ZIP alignment, package, launcher and the absence of trial instrumentation and sample streams were checked. GitHub downloads still refer to 0.8.1.

### Independent TV trials

Recorded data supplied repeatable starting points. The trial sent Android key events through the activity on the TV. Some steps selected a starting screen programmatically. The trial app used separate storage for favourites, settings and cache deletion.

| Trial | Key presses | Passed / checked | Scope |
| --- | ---: | ---: | --- |
| v29 | 551 | 333 / 333 | Tab selection and Back, fixtures, rankings, profiles, goals, playback controls |
| v30 | 845 | 519 / 520 | Expanded navigation. A previous goal was still enabled, so OK removed it. |
| v31 | 875 | 540 / 540 | Cleared trial goals before the run. Tested all six NBA and five football options, switching and removal. |
| v32 | 909 | 564 / 564 | New pickers, venue labels, both team links, NBA display order, light and dark layouts, 16 checks of stored goals |

- v32 visited all 24 Home filters, competition lists in Schedule, Results and Rankings, and 69 ranking metric choices. It exercised calendar, team history, seasons, awards, lineups, box scores, shot filters, replay, multiview, search, following, reminders, settings, reduced motion and return paths. The search dialog opened. The trial did not exercise every keyboard or data combination.
- The Hawks appeared on the left and above the Nuggets in the period table. Both links opened the intended team. Football stayed home first. Ball Arena kept its spelling in both languages. Some cold images briefly showed initials. Both NBA crests appeared by the shot chart.
- The TV returned 58 captures. The Rodri year picker showed the Ballon d’Or, EURO player award, European Championship, Premier League and Community Shield. The cache probe ran after clearing the trial cache and found no retained awards. Image coverage is based on visible captures, not this probe.
- Direct network checks loaded Rodri’s profile and biography, with 25 indexed awards and team titles, and opened Juventus from Cristiano Ronaldo’s history. Juventus returned 54 catalogued titles and 38 roster entries. Back restored the same club. The TV reported current signed rules v1.
- A local HLS test paused before first frame, resumed at 1920 × 1080, switched to 1280 × 720 and retained that feed on a failed third choice. No public live match or provider failover was verified in this round.

### Rapid navigation on the TCL

The trial checked the selected tab after each press on a 60 Hz display. These Android frame durations include rendering work. They do not measure input-to-photon latency or a sustained frame rate.

| v32 key interval | Destinations | Frame samples | Median | p95 | Max | Over 33.33 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 104 ms | 40 / 40 | 271 | 19.1 ms | 29.0 ms | 39.1 ms | 1 |
| 65 ms | 40 / 40 | 180 | 9.0 ms | 19.8 ms | 32.5 ms | 0 |

### Desktop checks

The harness passed 2,830 checks. The last remote script also passed a desktop rehearsal. A separate text bounds scan across 120 views in both languages and both themes found no intersections under its thresholds. It excludes obscured backgrounds and cannot rule out collisions with every live value. The archive includes working-tree sources, including files absent from the Git index. Check the index before publishing a tag.

## 0.11.1 checks

### Installed release

On December 20, 2026 the TCL Q9L Pro upgraded from 0.11.0 (32) to 0.11.1 (33). The installer, a separate package query and the launcher check all reported version code 33. The viewer confirmed that the app opened and the Results date bar was clear. Both test receivers had stopped. The installed package matches the previous signer, passes signature schemes v1 through v3, alignment and TV launcher checks, and contains no trial receiver or media samples. Size is 451,170 bytes. SHA-256 is `23f6cfa61767d5df059858fc19406cff64f6cda727f9c5fcbd9f4f4955cf2899`.

### Independent TV trials

- v27 exercised recorded scores, profiles and a season response. The player overview showed Athletic Club and Spain separately. The remote switched between one international row and seven club rows, then left the profile. An animated tab icon still appeared above a menu. A fast page change left some crests pending.
- v28 kept the background icons below the menu. The TV loaded visible crests for a captured 11-game French Cup slate. All 12 crests on page one and all 10 on page two were present in the captures. The second pass reused some cached files. This is a coverage check with a partly warm cache.
- v28 opened Liverpool from a saved match and fetched five seasons directly on the TV, from 2007–08 to 2011–12. Each returned 38 games. The cabinet showed 48 titles across six competitions in the local index. Selecting the earliest league title opened 1901. A fresh Premier League Results page showed the selected week, the latest-week label and eight games.
- Each run sent 48 NBA tab changes at 68 ms intervals with no wrong destination. Android reported 219 frame samples in each run. In v28 the median was 9.5 ms, p95 was 13.7 ms and the maximum was 30.6 ms. No samples exceeded 33 ms. Both trials used a recorded game. Sustained frame rate and public video playback were outside this patch test.

### Desktop and network

The date label overlap, simultaneous period and tab focus, missing French Cup localization and a national team in the club list each failed a regression test on the earlier code. After the fixes 2,348 offline checks passed. A layout sweep checked 112 screen states in four language and display combinations. It found the date conflict and a second aggregate label on the bracket. No text intersections remained in the measured foreground bands after the fixes. The sweep ignores obscured text beneath a modal and cannot verify every runtime overlay or provider string.

The scoreboard probe reached 24 competitions. The rankings and results probe saw 65 populated categories, four empty ones and two historical games with player and team statistics. The archive probe covered an NBA player, a club footballer and a national team player. A separate sample of 416 football team IDs had 416 Chinese labels, 353 primary crest references and 62 mapped fallbacks. Reus FC Reddis remained unmatched. Older queries can still be empty. Liverpool returned no season record for the 1992 or 2000 opening years. See [historical coverage](CHAMPIONS.md#historical-coverage).

## 0.11.0 checks

On December 20, 2026, a TCL Q9L Pro reported 0.11.0 (32) after an in-place upgrade from 0.9.0 (30) and again on the launch check. The local release APK is 434,786 bytes with SHA-256 `3ada081dffc74ee5fad3675f178f09984ec3974050ea7c74d7c10e125f51748a`. It matches the previous signing certificate, verifies under APK signature schemes v1, v2 and v3, and passes the alignment, TV launcher and asset checks. The receiver was closed before installing the release. The viewer confirmed launch and smooth remote navigation across Schedule, Results and Rankings on the installed build.

- The final SDK harness passed 2,247 checks, including 342 video checks. The checks include a deterministic 50,000-key navigation sequence, a late Watch action, selection after reordered lineups, large tables, leap dates, a rejected detail snapshot and missing shot identities.
- Replay covered two free throws at 33.1 seconds in the fourth quarter, a stoppage-time goal after minute 90 and two games ending with a score at the same time. The selected play and final score remain separate.
- The live, browse, archive and center probes exercised scoreboards, images, two historical games, 65 populated ranking tables, four empty categories and player searches. Three NBA games returned 528 located shots with matching shooter IDs, periods and compatible field-goal counts. Four of five football samples returned no located shots. MLS supplied 31. The shipped offline NBA fixture omits shooter IDs. Its chart can filter by period only. A separate synthetic attempt tests the player filter.
- The offline preview suite produced 112 frames covering English and Chinese, light and dark themes, compact layouts and missing media. Four additional desktop captures used the Denver–Atlanta feed to inspect shooter filters and team availability. Reports dated after tip-off are excluded from pregame information.

### Desktop navigation

Both versions ran on one host with the same fonts, image cache, fixtures and 1920 × 1080 Java2D surface. For each simulated interval, two warm-ups preceded five measured passes. Both builds reached the expected tab on all 480 NBA inputs. Each pair below gives the 0.10.0 value followed by the 0.11.0 value, in milliseconds. The last column counts samples over 16.67 ms.

| Action | Interval | Samples | p95 | p99 | Over budget |
| --- | ---: | ---: | ---: | ---: | ---: |
| NBA tabs | 100 | 240 | 14.000 → 12.551 | 16.865 → 15.775 | 3 → 1 |
| NBA tabs | 68 | 240 | 13.365 → 11.527 | 16.438 → 15.723 | 2 → 1 |
| Football lineup | 100 | 80 | 50.681 → 19.240 | 52.871 → 21.700 | 80 → 23 |
| Football lineup | 68 | 80 | 47.244 → 22.509 | 55.825 → 30.216 | 80 → 29 |
| Settings focus | 100 | 80 | 0.085 → 0.160 | 0.215 → 0.318 | 0 → 0 |
| Settings focus | 68 | 80 | 0.084 → 0.086 | 0.230 → 0.193 | 0 → 0 |

These timings include input dispatch and CPU drawing. They depend on the host and cannot establish the TV frame rate. The slowest NBA input at the 100 ms interval was 38.666 ms. The settings sample adds a small amount of work. Lineup navigation still exceeds the desktop frame budget on some keys.

### TCL measurements for 0.11.0

Independent builds 22–26 used the Android remote handler, a 1920 × 1080 app surface and a 60 Hz display on Android 14. Timings use Android FrameMetrics total duration, in milliseconds. They include animation frames. The input intervals are scheduled times. These samples do not measure panel FPS or physical remote latency.

| Screen entry | Initial median / p95 | Final median / p95 | Frames over 33.3 ms, initial → final |
| --- | ---: | ---: | ---: |
| Schedule | 59.9 / 69.6 | 20.0 / 31.9 | 20 of 24 → 1 of 32 |
| Results | 49.0 / 54.6 | 7.8 / 9.2 | 24 of 28 → 1 of 28 |
| Rankings | 40.2 / 40.9 | 8.3 / 12.7 | 23 of 30 → 0 of 29 |

Each row compares a short entry sample in builds 23 and 25. Build 24 isolated the map change with the same temporary competition. Its medians were 20.0, 8.0 and 8.4 ms. Live data, cache warmth and device load varied. A 960 × 540 backing layer now holds the map on API 29+ and the first world path compiles off the UI thread. Schedule entry can still exceed one refresh interval.

- **NBA.** Five 48-key passes at each speed reached all 480 expected tabs. At 100 ms, per-pass p95 ranged from 12.1 to 20.5 ms. One of 1,538 frames exceeded 33.3 ms. At 68 ms, p95 was 12.7–13.0 ms and all 1,088 frames stayed under 33.3 ms. The last build also passed 96 tab changes in English with a light theme and reduced motion.
- **Navigation.** Build 25 cleared and restored all 24 Home competitions. Two 48-key passes through the Schedule rail at 100 and 68 ms had zero position errors. None of 524 frames exceeded 33.3 ms. Build 26 repeated the 68 ms pass and returned to All. Five 16-key Settings runs returned to the initial row. The first Settings entry still had a 209 ms outlier. These were repeated visits in one session, not five cold starts.
- **Views.** The TV drew 112 offline samples on an Android canvas with media disabled. Separate foreground checks covered Home modes, filters, Schedule, Results, Rankings, Following, Center and Settings. Player selection returned to the same position on the pitch. Team overview, squad, period selection and box-score focus were exercised with recorded games. A sample drawing does not establish the timing or availability of remote data.
- **Public live feeds.** No supported game was live during the initial 24-competition check. A test-only A-League mapping matched Adelaide United and Newcastle Jets. The sole eligible playlist was missing. Two KBL games selected from the public listings each decoded at 1280 × 720 on the TV. The other eligible feed in each game returned HTTP 404 or 410. The viewer confirmed picture and sound. After the fix, confirming a known outage kept the current picture, retry countdown and list visible. Switching between two working public feeds remains unverified for this build.
- **Controlled playback.** Two locally generated HLS signals on the TV exercised the native player. From the remote OK event to the first frame, 1080p → 720p took 409 ms and the reverse took 406 ms. The viewer also moved the picker and paused and resumed video. The final test repeated the switch in 404 ms, paused before the first frame, resumed and checked a sample score strip at 279 ms and 3,259 ms. It was visible on the first check and hidden on the second. These intervals exclude public feed discovery and CDN delay.
- **Limits.** The shipped 24 competitions did not change. Test-only signals, mappings, diagnostics and sample video are absent from the signed app. A live scoreboard synchronized with real video, a seven-plus-feed list, extended playback, screen-reader focus and repeated process cold starts still need device coverage.

## 0.10.0 checks

Local preview only. The offline harness passed 2,165 checks, including remote transitions, and rendered 97 examples. The app build passed alignment, launcher, signing and asset checks. The independent test package uses a separate application ID and key.

The standard client passed both network probes. It read boards for all 24 competitions and decoded NBA, Bundesliga and EURO portraits. A separate run through the workstation proxy returned HTTP 403 for the Bundesliga portrait samples. Image availability varies by network.

The desktop comparison used the same fixture set, fonts and 1920 × 1080 Java2D surface. Each run used two warm-ups and five measured passes. Each value includes input handling and drawing. Focus movement in 0.10.0 reuses the settings cards. The two desktop renderers do not simulate Android composition, display refresh, network latency or decoder startup.

| Action | Samples per build | 0.9.0 p95 | 0.10.0 p95 |
| --- | ---: | ---: | ---: |
| Menu, four steps down, OK | 30 | 14.56 ms | 10.57 ms |
| Settings focus | 80 | 14.11 ms | 0.10 ms |
| NBA detail tabs | 240 | 30.88 ms | 22.30 ms |

The TCL reported 0.9.0 (30) for the main package. The installation request for the separate test app stopped before download. No 0.10.0 performance, playback or remote input results are available from the TV. Repeat the cold and warm settings sequence five times, capture frame durations and dropped reports, then test NBA tabs at 100 ms and 68 ms per key. Check the last focus, city and selected feed after each burst.

## 0.9.0 checks

**Desktop.** The full harness passed 1,951 assertions, scenarios and remote transitions. The video suite covered 334. Tests include unknown signatures, expired or conflicting revisions, damaged cache values, name conflicts, fixed selectors, scoped hosts, cancellation, cooldowns and bilingual settings. The preview run produced 79 frames.

The signed APK is 361,058 bytes with SHA-256 `6b9e0039435f5a25d0e1efa5d1067a53b5b7340dd81371b39e69ff57390f0cca`. Its signing certificate matches 0.8.1. The public download above remains on 0.8.1.

The [live-rules branch](../../../tree/live-rules) published revision 1. The 1,263-byte signed file has SHA-256 `09e279ea5f4c5e3af50d9ad6a90872d6112a583194e10cf2bafa5731b88bed32`. The JRS bulletin returned two eligible hosts. Direct desktop requests sometimes timed out. The desktop probe verified byte-for-byte matches from GitHub and both mirrors through the workstation proxy.

**TCL Q9L Pro.** The separate test app checked automatic updates, disable, reset cancellation, confirmed reset, manual refresh, Back and playback. The trial surfaced whitespace changes when saving multiline text. The final format writes exact bytes as hex. A failed download in the reset state left the built-in rules usable.

- The v18 trial downloaded and verified revision 1 directly on the TV in 702 ms in one manual check. A separate process loaded and verified that saved copy. Playback reached a 1280 × 720 first frame 624 ms after the Watch action. Four labels passed the menu filter. The second Chinese feed passed preflight.
- During earlier trials, the two Chinese feeds rendered at 720p. The other two HD playlists returned HTTP 404. The v17 trial retained the playing feed and displayed both missing-feed states. No additional media domain was authorized.
- Opening Settings and Live TV in v18 yielded 89 frames. Median frame time was 19.5 ms and p95 was 55.0 ms. Ten frames exceeded 33.3 ms. Six key handlers had a median time of 0.7 ms. This short cold navigation sample includes background work. It does not establish sustained frame rate.
- After the diagnostic receiver stopped, the TV reported the signed app at version 0.9.0 (30). The viewer confirmed revision 1 and normal Chinese live playback in the installed release. Feed availability, other TVs and future provider changes remain unverified.

## 0.8.1 checks

The offline suite passed 1,858 checks across eight groups, including 241 video checks. New cases cover Q labels, child playlists and rejection of unrecognized hosts. The signed APK matches the code and assets of a clean build without test instrumentation.

## TCL live playback

**Signed release.** A TCL Q9L Pro reported 0.8.1 (29) after updating from 0.7.3 (27) and again after launch. With the test receiver off, the viewer confirmed live playback on the TV.

**Instrumented trial.** During Denver Nuggets vs Los Angeles Lakers, 0.8.0 missed the Q feed and rejected the M feed’s child playlist. Version 0.8.1 recognized both and played them directly on the TV. Two other HD feeds returned HTTP 404 in a separate desktop check.

| Operation | Result |
| --- | --- |
| Open Watch live | 833 ms to first frame, 583 ms on re-entry |
| Switch Q⑤ → M⑥ → Q⑤ | 637 ms and 861 ms from OK to first frame with both feeds already checked |
| Video and audio | 1280 × 720 and one audio track on each feed. The viewer confirmed Chinese commentary and smooth switching and pausing. |
| Lose audio focus during a switch | The player cancelled the lookup and paused the original feed. OK resumed playback. |
| Return to scores | Back closed the picker. Leaving playback restored focus to Watch live on the same game. |

The trial sent Android key events through the regular app handlers. Android reported the following window frame times.

| Operation | Window frames | 95th percentile |
| --- | ---: | ---: |
| 32 NBA tab changes | 221 | 21.4 ms |
| 22 score-strip moves | 134 | 10.5 ms |
| Feed picker navigation | 14 | 16.4 ms |

The first 0.8.0 run recorded 36.5 ms at the 95th percentile on the strip. Content and redraw counts differed between runs, so these readings cannot establish a frame-rate improvement. Releasing the native player took 106–121 ms. Window timings do not measure video frame rate or panel latency.

## 0.8.0 checks

- The offline suite passed 1,844 assertions and remote transitions across eight groups. It covers interrupted reads, refused playlists, malformed variants and stale callbacks.
- All 77 desktop previews and their visible image request counts matched 0.7.3 with the same fixtures, fonts and media.
- The network probe read all 24 competition boards, football and NBA details, and nine image responses. The JRS address bulletin returned two accepted schedule hosts. A desktop browser using the TV schedule policy read 73 rows. The same page redirected an Android-labelled client to a phone layout with no matching rows. These checks do not establish live video availability.
- The later [NBA trial](#tcl-live-playback) reproduced the missing playback button on 0.8.0 and verified the fix on 0.8.1.

## 0.7.3

2026-12-20 · SportDeck 0.7.3 · version code 27

## Maps and timed captions

The TCL Q9L Pro reported 0.7.3 (27) after an in-place update from 0.7.2 (26) and on the launch check. The APK is 340,578 bytes with SHA-256 `214717a760613598759deb1c1c8a5919a917ed304c6c9300638f69972688d467`. Its certificate matches 0.7.2. The DEX and content assets match the uninstrumented trial build. The release requests only internet access.

The v12 test app exercised the remote handler on the same TV. On the filter, schedule, rankings and settings screens, the first partially transparent draw occurred 1,020–1,023 ms after binding. The first clear draw followed at 1,255–1,257 ms. Each fade included 14 intermediate draws. Icon and label opacity matched throughout. A late filter repaint left the caption hidden. Switching to Settings during another hold gave the new caption its full duration.

The selected Premier League club, next row and team profile all used centered city coordinates at the same zoom. The drawing probe found no fixed center marks. The filter selection stayed at 24. These checks used application counters, independent of TV panel timing.

The desktop suite passed 1,767 checks and generated 77 previews. Coverage includes both languages and themes, reduced motion, fresh and delayed stats, interrupted fade timers and repeated draws.

## Previous release

2026-12-20 · SportDeck 0.7.2 · version code 26

## Club maps and Game Center

The TCL Q9L Pro reported SportDeck 0.7.2 (26) after an in-place update from 0.7.1 (25) and on the launch check. The APK is 336,482 bytes with SHA-256 `6454b35afa4142e4b8ea90ca05e6729f9797db81acd1585ab672d86f3d725ec8`. Its certificate matches 0.7.1. The DEX and content assets match the build without diagnostics. The only requested permission is internet access.

The separate v11 build opened the Home filter, reached the bottom-right shortcut in Game Center, moved to the top bar and returned to Home. Its competition selection stayed at 24. A run of ten direction changes, 155 ms apart within each direction, returned to the Premier League. The app recorded 89 map draws and 11 board draws during this interval. Peak map drawing CPU time for that run was 1.312 ms. The first map draw took 12.52 ms. These figures exclude GPU time and panel refresh. The Premier League table, next team and profile all reported a city pin at the club zoom level.

After eviction of the decoded image cache, the test app recorded two successful local logo decodes within 1.5 seconds and seven by the end of the run. A separate five-image HTTP check returned 304 on all conditional requests. A local sample of 51 encoded logos and variants totaled 2,959,623 bytes. The sample does not establish the size of the full catalog.

The desktop suite passed 1,704 checks and rendered 74 previews. It covered venue and team identity, selection in both sports, centered projection, interrupted camera moves, reduced motion, delayed history data, cache expiry and conditional reuse. The device check used scripted remote events and app counters. The desktop images are not TV captures.

## Previous version

2026-12-20 · SportDeck 0.7.1 · version code 25

## Home controls and maps

The signed 0.7.1 APK updated 0.7.0 (24) in place on the TCL Q9L Pro. The TV reported version code 25 after installation and at launch. The signing certificate matches 0.7.0. The APK is 311,906 bytes with SHA-256 `6e356d0cc4089c7c4e2b96e094292984feab92cd7a89e97c4d20d46cda52795e`. The executable and assets match the uninstrumented trial build. The release contains no scripted input or diagnostic receiver.

The desktop suite passed 1,460 checks and rendered 70 previews. It tests navigation across all 24 competitions, sport-specific venue IDs, point placement in Solid mode and both offline arena illustrations.

The separate 0.7.1-v9 installation verified the filter, layout, wall editor, rotation, follow management, alerts and saved default tab. Version v10 selected the NBA alone, restored all competitions, opened Schedule, moved through 12 rapid league changes and returned to the Premier League. The map tracked World, North America, the United Kingdom and France. The app reached Results and Rankings, returned to Home and reported both the illustrated fallback and a decoded photo. These checks measured app state, not the panel frame rate.

## Previous version

2026-12-20 · SportDeck 0.7.0 · version code 24

## Home and live listings

The TCL Q9L Pro reported `tv.sportdeck.live` version 0.7.0 (24) after the in-place upgrade from 0.6.0 (23) and again after the launch request. The signing certificate matches 0.6.0. The APK is 275,042 bytes with SHA-256 `41ccef076901fe4fe20fdea3c62bd174d131acd34f08c4b51b0fa7294a513b67`. Its DEX matches the uninstrumented test build. The release contains no diagnostic receiver or scripted keys.

The offline suite passed 1,037 checks and the preview run rendered 64 frames at 1920 × 1080. It covers saved and empty selections, pending and failed feeds, hidden pins, both rotation modes, reduced motion, address validation and bulletin ordering.

The separate 0.7.0-v8 test app on a TCL Q9L Pro drove its remote handler through Settings. The saved count changed from 24 to eight, zero, one and back to 24. With NBA selected, Spotlight, Multiview and Auto Director each had 16 games.

On the same TV, the bulletin returned two candidates. The reader loaded 74 entries from JRS39 and identified five feeds for a Serie A match. The viewer confirmed the icons and entered playback with the remote. The native player reported a 1920 × 1080 first frame 1.43 seconds after OK. The timing covers a single start. The test did not measure frame rate.

## 0.6.0 · Live video on TCL

The viewer's TCL Q9L Pro reported `tv.sportdeck.live` version 0.6.0 (23) after the in-place upgrade from 0.5.0 (22) and again after the launch request. The Android signing certificate matches 0.5.0. The signed APK is 266,850 bytes with SHA-256 `52cb2af96e3bc5c62c16f4a62faf51456ebec5f854322c1f6185953cb7b9abbf`.

The release passed 910 offline checks. Its DEX and assets match the uninstrumented player build. It contains no test automation, timing receiver or computer-assisted playback path.

### Playback timings

An instrumented build, 0.6.0-v7, ran on the same TV during Manchester City vs Hull City. The TV retrieved the listings and media directly. The timings below use the device's monotonic clock. The test drove the app's remote key handler for the two manual selections.

| Interval | Elapsed |
| --- | ---: |
| Start of schedule request to verified Watch live button | 6.202 s |
| Live score selected to verified button, including debounce and reader startup | 6.598 s |
| Watch live confirmed to first 1280 × 720 frame | 0.565 s |
| Watch live confirmed to automatic 1920 × 1080 frame | 4.831 s |
| Switch to checked Chinese HD ⑥, OK to first frame | 0.570 s |
| Return to checked Chinese HD ⑦, OK to first frame | 0.667 s |

The playback position advanced for 24 seconds after the return switch. Both manual switches reused checked playlists. An uncached feed adds provider lookup time. An earlier run on the same fixture took about 11 seconds for discovery and 7 seconds for a first uncached switch. These runs sampled different network and provider conditions. The feed numbered ⑥ changed from 1080p to 720p during the match. The TV did not expose usable dropped-frame counts. NBA video has not been tested on hardware.

## GitHub downloads

The remaining sections document the published 0.5.0 package and its original test runs.

### 0.5.0 release files

The signed Android package is `tv.sportdeck.live`, version 0.5.0 (22). The values below identify the production build.

| Item | SHA-256 |
| --- | --- |
| `SportDeck-0.5.0.apk` | `a3088256714ea5a35b097fdd2d663086a0afa595a37df039c9b1a568e4c93666` |
| `SportDeck-0.5.0-source.zip` | `5be1d849e39dcf0dfc9d221c4decb4750e94bf5e67fb37f885e7d361f89ae0f3` |
| Signing certificate | `a3199c2fae3b3b40d0d308c029c7d3e9de0cac4d2d29f219d1788d42f876c871` |

Download a file and its matching `.sha256` from [the 0.5.0 release](../../../releases/tag/v0.5.0). The source digest covers the named ZIP built from [the release commit](../../../tree/95298b6484a44772079814bf032953b633ad0568). GitHub also generates two archives labelled **Source code** with different checksums.

From the download directory, run the command for the file you chose.

```sh
sha256sum -c SportDeck-0.5.0.apk.sha256
sha256sum -c SportDeck-0.5.0-source.zip.sha256
```

In PowerShell, use `Get-FileHash .\SportDeck-0.5.0.apk -Algorithm SHA256` or substitute the ZIP filename. Compare the result with the corresponding row. Android Build Tools can display the certificate with `apksigner verify --print-certs SportDeck-0.5.0.apk`.

## Desktop results

| Check | Result |
| --- | --- |
| Offline suite | 779 scenarios, assertions and remote transitions passed |
| SDK build | TV launcher present, ZIP alignment verified, APK signatures v1, v2 and v3 verified |
| Upgrade identity | The single signing certificate matches 0.4.0 |
| APK | 246,370 bytes, with only `assets/names.tsv` under assets |
| Preview | 62 desktop frames at 1920 × 1080, including both languages and themes |
| Current schedules | All 24 competition endpoints returned data. The second check observed a completed game. |
| Rankings | 65 populated categories and four empty categories across 24 competitions |
| History | Seven Premier League and 55 NBA results in the reference week. Both selected box scores contained team and player statistics. |
| Profiles | NBA, Bundesliga and EURO roster, season, portrait and identity checks passed |
| Game Center | Three NBA games, five football games, two local-day lookups, two athlete searches and four trophy images passed |

The 2027 Asian Cup and 2028 EURO qualifying goals and assists categories were empty. An empty response is kept separate from a network error. Older results remain available through date search.

## Fixed regression cases

| Game ID | Observed data |
| --- | --- |
| NBA 401910130 | 105 scores, 42 reconciled five-player units across both teams |
| NBA 401910131 | 114 scores, 37 units |
| NBA 401910132 | 126 scores, 25 units |
| Champions League 401862897 | 1–1 before the shootout, 10 kicks and a 4–3 shootout result |
| Asian Cup 698531 | Four goals |
| Club World Cup 735958 | Three goals |
| Copa América 703953 | One goal in extra time |
| MLS 761922 | Four goals and 31 located attempts |

Of 345 scoring plays in the three NBA games, 31 used a seconds-only clock. The timeline converts both clock formats to milliseconds. An additional two-leg tie reported a home-first aggregate of 2–1. The NBA playoff fixture reported a home-first series score of 2–3. Harry Kane and Jamal Murray each returned five game-log records and a next fixture.

The offline suite covers incomplete timelines, repeated event IDs, lineup rejection, score changes through ties, mute preferences, stale callbacks, fixed slots, date boundaries and nested Back navigation. The matchday table is a temporary comparison of selected football results. Each track uses elapsed game time, with shootouts reviewed separately.

## TCL Q9L Pro

The television reported Android 14 and a 60 Hz display. The temporary builds used isolated preferences. They captured the SportDeck window at 1920 × 1080 and collected Android frame metrics. All scripted keys went through the activity's key handler. The production APK has no test runner, capture or results transport.

### Navigation crash

The first test build stopped before the second checkpoint. The Android exit history recorded six app crashes. The desktop renderer previously drew every icon in place, bypassing the Android motion layer. Replaying the actual header through that layer reproduced an exception on the seventh icon. Settings followed the six navigation sections, but the array only had six entries. The overlay now reuses a growable list. The regression test checks every section, Settings and the next frame reset.

### Functional checks

- t12 completed 572 scripted keys and 71 captures. It covered follow and target changes, multiview focus, the NBA scoring log, five-player groups, individual differentials, player profiles, date search, shot locations, shootouts, brackets, two simultaneous replays and the four new competition tables.
- t13 completed 351 scripted keys and 36 captures. The match panel kept both team names inside their columns in English and Chinese. The Asian Cup, Copa América and MLS each loaded their own trophy. The profile header omitted an empty team marker and the knockout play-off round used its Chinese name.
- t14 completed 328 scripted keys and 27 captures. It exercised navigation, Settings, NBA game 401910132, a theme change, game 401910131 and a return to the home screen. The previous app exit at launch was an update.
- t15 completed 328 scripted keys and 28 captures, including a second first-visit burst after switching games. The three pairs of court plots were prepared before activating Tactics. The dark and light courts, labels and lead lines matched the two games. Both runs had one start, zero unfinished steps, zero step timeouts and zero recorded crashes.
- The Android search field received focus on the TV. The test supplied text and submitted the dialog. It did not measure typing speed or physical remote latency.
- Image tasks interrupted when their list left the screen were counted separately from failed decodes. The tests did not force a network outage or witness a goal during a live refresh.

### Frame times

Each sample used direction keys spaced 68 ms apart. P95 is calculated from Android window frame duration in the selected burst. It does not include all loading and page entry frames.

| Build and input | Frames | P95 (ms) | Over 16.667 ms | Over 33.334 ms |
| --- | ---: | ---: | ---: | ---: |
| t12, enter and leave navigation | 120 | 12.020 | 0 | 0 |
| t12, Game Center | 186 | 9.223 | 0 | 0 |
| t12, competition list | 171 | 9.183 | 0 | 0 |
| t12, multiview | 106 | 11.270 | 0 | 0 |
| t12, NBA scoring log | 146 | 9.481 | 0 | 0 |
| t12, NBA tabs | 124 | 19.095 | 17 | 0 |
| t13, enter and leave navigation | 120 | 11.901 | 0 | 0 |
| t13, move between sections | 156 | 9.219 | 0 | 0 |
| t13, light theme navigation | 121 | 11.996 | 0 | 0 |
| t13, NBA tabs | 122 | 19.299 | 22 | 0 |
| t13, repeated NBA tabs | 221 | 17.568 | 18 | 0 |
| t14, first NBA burst | 126 | 17.083 | 9 | 0 |
| t14, repeated NBA tabs | 221 | 12.813 | 0 | 0 |
| t15, enter and leave navigation | 121 | 12.518 | 0 | 0 |
| t15, move between sections | 158 | 9.533 | 0 | 0 |
| t15, first NBA burst | 123 | 16.376 | 7 | 0 |
| t15, repeated NBA tabs | 220 | 12.540 | 0 | 0 |
| t15, second game, first burst | 123 | 12.923 | 2 | 0 |
| t15, second game, repeated tabs | 121 | 12.552 | 0 | 0 |
| t15, navigation after returning home | 220 | 12.365 | 0 | 0 |

The first NBA burst used 24 direction keys. The repeat used 48. P95 uses the sorted sample at zero-based index floor((n − 1) × 0.95). In t15, nine of 587 frames across the four NBA bursts took longer than 16.667 ms. The slowest took 29.821 ms. These short samples measure window rendering during input. Launch, loading and page transitions can still take longer.

t14 cached only the chart shapes, leaving labels and scores live. t15 schedules the two court plots after 320 ms on the overview. The app cancels this work on navigation, pause or memory pressure. The cache holds at most three tiles, about 2.2 MiB, keyed by detail identity, period and theme.

After the viewer confirmed the update, the TV reported SportDeck 0.5.0, version code 22. A separate package query after the launch request returned the same version. Capture ended with the last test build. These results do not include a recording of the production screen.

The production build follows t15. The TV test package and release APK use the same signing certificate. The release contains only the internet permission and the names table under assets. A clean build of the exported sources reproduced the application payload, excluding signing metadata.

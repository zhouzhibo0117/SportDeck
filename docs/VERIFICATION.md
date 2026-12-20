# Release verification

2026-12-20 · SportDeck 0.8.1 · version code 29 · `tv.sportdeck.live`

## Release files

Release links target `0.8.1`.

Download the [0.8.1 release](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.8.1) and the matching checksum for each file. Use the named source ZIP below for checksum verification. It includes the Gradle wrapper. GitHub generates separate source archives with different checksums.

| File | Verification |
| --- | --- |
| [SportDeck-0.8.1.apk](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk) · 344,674 bytes | [SHA-256](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk.sha256) · `5c5e3d7f897273e108a9f7a24056ac78e2bfb4d2bc681426a399636b385d2e0a` |
| [SportDeck-0.8.1-source.zip](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1-source.zip) | [SHA-256](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1-source.zip.sha256) · generated from the tag |

```sh
sha256sum -c SportDeck-0.8.1.apk.sha256
sha256sum -c SportDeck-0.8.1-source.zip.sha256
apksigner verify --print-certs SportDeck-0.8.1.apk
```

In PowerShell, use `Get-FileHash .\SportDeck-0.8.1.apk -Algorithm SHA256`.

The signing certificate SHA-256 is `a3199c2fae3b3b40d0d308c029c7d3e9de0cac4d2d29f219d1788d42f876c871`, unchanged from 0.5.0. The APK passes v1, v2 and v3 signature checks and ZIP alignment. It declares a TV launcher and requests only internet access.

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

Download a file and its matching `.sha256` from [the 0.5.0 release](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.5.0). The source digest covers the named ZIP built from [the release commit](https://github.com/zhouzhibo0117/SportDeck/tree/95298b6484a44772079814bf032953b633ad0568). GitHub also generates two archives labelled **Source code** with different checksums.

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

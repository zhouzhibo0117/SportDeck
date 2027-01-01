# Release verification

## 1.2.2 checks

2027-01-01 · Android TV · version code 55 · [Files and signature](#release-files)

- The signed APK has SHA-256 `31d88947caf37691dc5acc8d20c63cdfc3f432470de298f28387ab75d394bba3`. The signing certificate and all 1,706 resource and asset files match 1.2.1.
- The desktop suite passed 98,350 checks, including 2,693 motion and 15,719 playback checks. Regression tests cover stopped clocks, revisiting an old and-one, late details, score corrections and the difference between a double-double and a triple-double.
- The [identity replay](IDENTITY_QA.md) checked 152,296 references and 418,273 layouts. All nine comparison files matched 1.2.1. The six unavailable historical queries and 602 missing artwork references are unchanged. The APK resolved 3,402 drawable aliases. Schedule probes reached 29 competitions through a proxy.
- The Android TV matrix covered 640 season choices, 2,420 season and metric combinations, 12,544 directional inputs, 1,078 virtual clicks and 1,484 champion profile round trips. The archive replay returned 119,288 rows across 2,331 queries.
- The motion replays captured score changes, shot placement, period switching, large games-behind values, W33 and L20, and the live overlay controls. Both selected ranking effects showed zero changed pixels with reduced motion.
- Five temporary Android TV emulators read back the same signed build. An upgrade from 1.2.1 retained the language, appearance, motion settings and a saved game. The main 1080p run completed 57 remote routes with 2,186 key events. Six of 89 live standings and scoring queries had empty results. Pedri’s current summary had no metrics. The test verified the player and club IDs, then exercised the empty layout and the recorded five-column layout separately.
- Both themes passed 14,610 crest animation checks for 30 NBA teams and 457 football clubs. With app networking blocked, 12,956 offline crest loads made zero network attempts. Networking was restored.
- At 1080p and 720p, the player replay captured 84 overlay states and exercised 40 native player keys at each resolution in two languages and themes. The 720p run also checked the home and compact routes. The emulator returned to 1080p.
- Playback overlays used controlled callbacks and a test background. Native playback used a silent local H.264 clip. The tests sampled individual transitions and did not include a live broadcast or physical TV. Hardware frame pacing, speaker sync, actual remote latency and decoder handoffs remain unmeasured for this version.

The first concurrent navigation runs recorded frame p95 of 36.468 ms with full motion and 79.200 ms with Less Motion. The table shows the separate rerun after other workloads ended. Each mode used three runs of 60 directional inputs at 68 ms intervals, following a warm-up. Times are the median run p95. Frame counts cover all three runs. These emulator results do not establish a constant 60 fps.

| 1080p Android TV emulator | Dispatch (ms) | Frame (ms) | Over 16.67 ms | Missed callbacks |
| --- | ---: | ---: | ---: | ---: |
| Full motion | 2.071 | 18.626 | 224/225 | 0 |
| Less Motion | 1.833 | 18.928 | 187/187 | 0 |
| System animations off | 2.038 | 19.134 | 184/185 | 0 |

## 1.2.1 checks

2027-01-01 · Android TV · version code 54 · [Files and signature](#release-files)

- The signed APK has SHA-256 `90faf7e19a653ddf6bc67ed2c17ba767b3fb91f940393b3903cbecb28247c794`. Its signing certificate matches 1.2.0. All 1,703 previous resources and assets match byte for byte. The additions are the club animation data and two current crests.
- The desktop suite passed 97,369 checks, including 15,719 playback checks. A regression exercises the opening of a game with a cached preview, delayed scores and late callbacks. A pregame scoring average must never appear as points in the current game.
- The [identity replay](IDENTITY_QA.md) checked 152,296 references and 418,273 layouts. All nine comparison files matched the reference run. Six historical queries remain unavailable and 602 artwork references remain missing. Live probes reached all 29 competitions. Archived checks returned 119,288 rows from 2,331 queries.
- Four Android TV emulators verified the signed APK digest. One updated from the published 1.2.0 package. The 57 remote routes used 2,159 key events. The checks covered 640 season choices, 2,420 season and metric combinations, 12,544 directional inputs, 1,078 virtual clicks and 1,484 champion-to-profile round trips. The offline run made no network attempts for 12,956 crest loads. Networking was restored.
- Both themes passed 14,610 animation frame checks across 30 NBA teams and 457 football clubs. The 1080p and 720p playback runs used a silent H.264 clip and captured 84 overlay states per resolution in Chinese and English. Tests cover switching teams, scrolling, pauses, hidden scores, missing values, long names, refresh and Back.
- A temporary Android 14 TV app ran the exact release DEX and 1,706 matching resources and assets alongside separate test code. The first pass completed 24 routes with 759 inputs and 399 assertions, including eight LAN remote transitions. Controlled score changes, team profiles, following and reduced motion were checked over 299 frames. Both sports passed the two-language player panel checks with recorded data.
- One live NBA broadcast rendered at 1280 × 720. The first pass left the panel before the roster loaded. A second pass with the same release DEX waited for data and verified both teams, the first two player rows on each side, and continued playback. It completed 21 inputs and 21 assertions. Each team returned 11 player lines. The temporary test app was removed. Football playback used a local clip, with no live football timing measurement.
- After warm-up, three runs per motion setting recorded 403 frames on the TV. Median run p95 was 28.190 ms with motion and 21.995 ms with reduced motion. The longest was 29.371 ms. There were no dropped frame reports. These checks do not measure infrared latency, speaker sync, or older Android rendering paths.
- After publication, all four public files matched the local copies. Patches from 1.2.0, 1.1.4 and 1.1.3 rebuilt the signed APK without a full download. The 1.2.0 emulator offered 1.2.1. The 1.2.1 emulator initially reported *Latest version unconfirmed*. A repeat check showed *Up to date* in Chinese and English. The optional Fastly route for 0.13.0 and 0.13.1 still served a signed 1.1.3 descriptor during the check.

## 1.2.0 checks

2027-01-01 · Android TV · version code 53 · [Files and signature](#release-files)

- The signed APK has SHA-256 `6e5a66458d80b3840d1c9c37ffa900404801f785802d2b3a8e8cb97184fbde74`. The desktop suite passed 88,801 checks, including 7,528 playback checks.
- The [identity replay](IDENTITY_QA.md) matched nine reference files across 418,273 layout checks. The recorded corpus retains six unavailable queries and 602 missing artwork entries. The additional Chinese literals in the code scan are provider status patterns.
- A physical TV reproduced missing live actions at two simultaneous NBA half-times. The provider used `第二节完`. Regression tests cover both games, a football half-time, tied and untied overtime boundaries, cancellations and duplicate listings. The live board, kickoff and both sides must still match.
- All four Android TV emulators read back the signed digest. One upgraded the published 1.1.4 installation in place. The three main navigation runs completed 53 paths and 1,968 key events. The settings shortcut test now checks the package channel. Beta stays isolated while the stable shortcut starts an update check. The previous test expected isolation on both packages.
- Coverage included 29 competitions, 640 season choices including Latest, 2,420 season and metric combinations, 12,544 directional inputs, 1,076 virtual clicks and 1,484 champion-to-profile round trips. The archive returned 119,288 rows across 2,331 queries, with 230 empty and six unavailable results. Draw replays covered the NBA, 4,678 Champions League matches and Copa América. The 89 online ranking queries returned 621 pages. Goals and assists for the 2027 Asian Cup and 2028 European qualifiers were empty. A separate board probe reached all 29 competitions.
- With app networking disabled on the emulator, 12,948 crest loads required zero network attempts. Eight cold profile views and 30 classic games passed. Access was restored. The 1080p and 720p runs covered both languages, both themes, side panels, the score strip and a silent H.264 playback fixture.
- The physical TV retained the original Beta 3 and stable apps. A temporary test package ran the corrected release DEX and all 1,703 matching resource and asset files, with separate measurement code and fixtures. On Android 14 at 1920 × 1080 the final run completed 19 paths, 656 inputs and 263 assertions. Eight inputs came through the LAN remote. In-app events covered holds, repeat and Back. One live NBA feed rendered at 1280 × 720 about 734 ms after activation and advanced. The score strip, companion panel and feed menu passed. Half-time status was replayed from the earlier observation. The live game had resumed by the retest.
- After warm-up, three runs per motion setting recorded 403 frames. Median run p95 was 23.568 ms with animations and 21.823 ms with reduced motion. The slowest frame took 31.611 ms. No callback reports were lost. These measurements do not cover infrared or Bluetooth latency, speaker sync, panel colour accuracy or comfort at a particular seating distance. The temporary package was removed.

## 1.2.0 Beta 3

The private [C10 revision](BETA.md) uses version code 31. The signed APK is 65,741,642 bytes with SHA-256 `64ccc1737c174846e79f8ade500b66cc98b9d34ae668256b533595a00f13de33`. A 1920 × 1080 Android TV emulator read back that digest. All 1,773 asset and resource entries matched Beta 2 by size and CRC. The public package stayed unchanged.

- A trial build clipped the fractional seconds of a synthetic OT60 clock in large text on desktop and Android. The final layout gives clocks 252 design pixels. The same fixtures now pass, including single and repeated times, scorer names, group changes, corrections and Back.
- The desktop harness passed 88,769 checks. The Android fixtures passed 16 groups, including 1,048 match insight checks. The home remote route passed 47 key events. A separate replay produced 22 frames for the scoring log, newest-first list, free throws, page transition, runs and turning points. Five matching Beta 2 and Beta 3 views supplied the comparison.
- The [identity replay](IDENTITY_QA.md) matched all nine reference files across 418,273 layout checks. It retained six unavailable queries and 602 missing artwork entries. This was a focused emulator check with recorded data. It did not include physical TV tests or a new survey of live feeds.

## 1.2.0 Beta 2

The private [11-item revision](BETA.md) uses version code 30. The signed APK is 65,741,642 bytes with SHA-256 `66b47174b49bd56b046466006adc6e9e211fd116acc41bb4d3ccae9c4d1a9553`. All four 1920 × 1080 Android TV emulators read back that digest. The desktop build and the installed build matched in every uncompressed ZIP entry. Only the installed build supplied the after images. Public packages were unchanged.

- The desktop harness passed 88,373 checks. The [identity replay](IDENTITY_QA.md) matched nine Beta 1 files across 152,296 references, 45 width profiles and 418,273 layout checks. Some long labels still use an ellipsis. This replay does not establish every historical colour or translation.
- The emulator covered all 29 competitions, 640 season choices including Latest, 2,420 season and metric combinations, 12,544 directional inputs, 1,076 virtual clicks and 1,484 title-to-profile round trips. The 2,331 archived queries returned 119,288 rows with the same 230 empty and six unavailable results. The draw replay covered the NBA, 4,678 Champions League matches and Copa América. The 89 online queries covered 621 pages. The 2027 Asian Cup and 2028 European qualifiers each returned empty goals and assists tables.
- All 53 standard remote paths passed with 1,945 key events across three groups. An interrupted controller left four unfinished reports. The repeated segments passed after each previous input driver had stopped. The app's network access and the emulator animation setting were restored.
- Each motion mode passed three rapid tab runs with zero missed callback reports. In normal, reduced and system-disabled order, median run p95 dispatch took 2.537, 2.002 and 2.262 ms. Median run p95 frame times were 30.629, 19.471 and 19.127 ms. Respectively, 218 of 224, 176 of 183 and 182 of 185 frames exceeded 16.67 ms. Shared emulator load varied. These functional results show frame-time variation. Physical TV frame rates remain unmeasured.
- The four language and theme pairs passed player panels, feed changes, delay and score-strip checks. A silent local clip covered 18 native playback key events. The 225 Android render samples and 32 player images include the 36 comparisons in the private review. B08 uses 16 sampled phases. C15 uses the production note timeline at 0, 1,125 and 1,251 ms.
- A trial package lacked the optional trophy pack. The final package preserved the prior resources and added 34 competition files. Offline checks covered 70 award images in both themes and sizes, 3,374 NBA season/theme aliases, Hornets transparency, eight cold profile views, 30 offline classics and 12,948 crest loads from 3,237 distinct references without a network request. The 602 records lacking an image reference remain outside that load count.
- This run excluded physical TV playback, live-provider reliability, audio sync and audible TalkBack. No public release or update was published.

## 1.2.0 Beta 1

This private Android TV build implements [69 review items](BETA.md). The 64,407,383-byte signed APK has SHA-256 `8e83e4185c3b5a864a2e45af956e97442ba1a428fc20412cc85834aad7b18e82`. Four dedicated TV emulators read back that digest from the installed Beta. The stable package on the primary AVD retained its original digest.

- The desktop harness passed 87,680 checks. The [identity replay](IDENTITY_QA.md) matched nine 1.1.4 baselines across 152,296 references and 418,273 width checks. Some labels still use an ellipsis. The comparison does not validate every historical or linguistic choice.
- The emulator exercised 29 competitions, 640 season choices including Latest, 2,420 season and metric combinations and 1,484 title-to-profile round trips. The history replay returned 119,288 rows across 2,331 queries, with 230 empty and six unavailable. The draw replay included 4,678 Champions League games. The online run made 89 queries across 621 pages. Four empty tables covered goals and assists for the 2027 Asian Cup and 2028 European qualifiers.
- All 53 standard remote paths passed with 1,945 key events across three groups, including the repeated 16-route segment. A 32 ms Find test exposed a false alarm from comparing an in-flight outline with a settled frame. The corrected test checks the destination, selected row, visible outline and movement before and after each key. It then requires an exact final rectangle.
- The focus checks passed with normal motion, reduced motion and system animations disabled. Three rapid-navigation runs per mode gave median run p95 dispatch times of 2.92, 2.51 and 2.53 ms and frame times of 19.63, 19.49 and 19.09 ms respectively. Frames over 16.67 ms numbered 208/214, 181/183 and 181/183. No missing frame callbacks were reported. The slowest run reached a frame p95 of 50.6 ms. Concurrent emulators and host load affect these timings. They cannot establish physical TV frame rates.
- The four language and theme pairs passed player overlays, feed changes, both docks, score delay and list-edge checks. A local silent clip covered 18 native playback key events. Live source reliability, audio sync and physical TV decoders remain untested.
- An early build omitted the optional award images. The final offline run checked all 70 reviewed assets in two sizes and both themes, 3,374 NBA season and theme combinations and Hornets transparency. Cold-cache badge tests covered 12,812 loads and all 30 Discover classics without app image requests. The 602 season references without a verified badge remain a data limitation. Remote portraits still depend on the provider.
- The local review pairs 122 before-and-after examples across 69 items, including explicitly simulated pairing and live video states. Screenshots and private APKs stay outside the source archive. No public release or physical TV installation was made.

## 1.1.4 checks

2027-01-01 · Android TV · version code 52 · [Files and signature](#release-files)

- The signed APK has SHA-256 `e35c22b948d1b4ee7fcd6b0408e844914d0898b02e6510e588e1e2ef922ae575`. The API 36 emulator upgraded in place from the published 1.1.3 APK. Both installed hashes matched. The SDK harness passed 81,614 checks.
- The 1.1.3 baseline reproduced two different missing edges over a video surface. At 1920 × 1080 a companion card lost 192 pixels on its left, and a left-docked feed picker cut off the ends of the status labels. The [player regression](EMULATOR_QA.md#live-player-panels) samples the composite after layout, docking, rapid reversal, a change to 4:3, compact pause and rollback. The test now checks each fixture crest separately after a warm-color test missed the blue and white Clippers badge.
- At 1920 × 1080 and 1280 × 720, English and Chinese panels passed in dark and light mode, including reduced motion. At each resolution the suite checked 152 edge pixels across multiple states, plus four team crests, text bounds and control hints. Each secure native playback run passed 18 remote keys. Opening and closing the panel kept the same decoder and advancing playback clock.
- The Android fixture suite recorded 1,396 frames and 57,219 labels. The viewing preferences and hidden-score route passed 48 key events, and the simulated outage and recovery route passed nine. The matrix ran 2,420 season and metric queries, 12,544 directional inputs and 1,076 virtual clicks. Six historical headers passed.
- The [seven checks](IDENTITY_QA.md) replayed 2,331 queries, 152,296 references and 418,273 layout checks. The nine comparison files matched the 1.1.3 baseline. Six unavailable queries and 602 missing artwork entries remain in that historical inventory. The live scoreboard probe through a host proxy returned all 29 competitions and an NBA score change on refresh.
- The player tests use synthetic frames and a silent local H.264 clip. They do not establish hardware decoder, audio sync or live stream performance on a physical TV.

## 1.1.3 checks

2027-01-01 · Android TV · version code 51 · [Files and signature](#release-files)

- **Signed APK.** SHA-256 `f218358633048e6cd826466c6006772ae06c99446d988180d5aa0638a88384aa`. All three bundled [venue photos](SOURCES.md#venue-photos-and-maps) match the reviewed originals. The 70 private Beta award images stay outside the public package.
- **Desktop.** The SDK harness passed 80,371 checks. The [seven identity checks](IDENTITY_QA.md) replayed 152,296 references and 418,273 layout checks across 45 width profiles. Existing gaps remain, including 602 missing artwork entries. The replay used stored evidence and did not recheck the entire CDN.
- **Android TV emulator.** The installed APK matched the signed file on API 36 at 1920 × 1080. Checks covered Search on Games and Following, schedule restoration, focus, the empty Following list, venue photos and recovery after a network outage. On the stable Updates page, Right starts LAN reception. The settings test now skips paging on single-page topics and checks both Back actions separately.

## 1.1.3 private builds

[Reproduction steps](EMULATOR_QA.md#interface-regression) · The physical TV ran the private viewer. The public APK was tested on the emulator.

### 1.1.3 Beta 9 · build 28

The TV upgraded from Beta 8 to Beta 9 alongside stable 1.1.2 (50). The installed APK on the TV and emulator matched SHA-256 `390d47464510148b578dfa9b51bb9ecf3ae1e201eb23ea46d6c2b3d9210ecc16`. Search stayed beside the logo on both Games and Following. Back restored the selected tab or schedule row. The emulator also checked English, light mode, reduced motion and accessibility activation.

The TV ran Android 14 at 1920 × 1080 and 60 Hz. The isolated test app used the viewer's primary DEX and 1,739 identical resources and assets. A second DEX drove the test with separate preferences. Each run began with eight remote keys, followed by events dispatched to the focused activity. The temporary app was removed after both runs.

| TV run | Passed routes | Keys | Assertions | Limits |
| --- | ---: | ---: | ---: | --- |
| Navigation and rendering | 29 | 1,134 | 399 | No games in progress among 147 events. Live signal skipped. Chase Center used a fixture. |
| Motion repeat | 8 | 460 | 106 | One warm-up and three pairs of normal and reduced motion after a 2.5 s pause. |

The first normal-motion sample had a 64.16 ms p95, with 13 of 76 frames over 33 ms. Reduced motion measured 17.03 ms. In the paired repeats, p95 ranged from 10.81 to 11.99 ms with normal motion and 10.88 to 15.52 ms with reduced motion. No repeat frame exceeded 33 ms. The initial slowdown remains unexplained.

### 1.1.3 Beta 8 · build 27

**TV installation.** The private viewer upgraded in place from Beta 7 (26) on 2027-01-01. The signed 64,354,135-byte APK had the same signer as Beta 7. The APK on the TV and the dedicated emulator matched SHA-256 `bff87c4e3c8359a45396a2fcfa04be1a3d7a1ef99daece250021063c0e324e78`. Final package queries confirmed Beta 8 (27), stable 1.1.2 (50) and removal of the temporary test application.

**Hardware method.** The TV ran Android 14 with a 1920 × 1080 application window at 60 Hz. Each run verified the installed viewer digest. An isolated application used the same primary DEX and 1,739 identical resource and asset files, a separate preference store and an extra test DEX. The first eight directions in each run came through the TV remote protocol. The remaining inputs were dispatched to the focused activity. Window captures and frame metrics came from the test application. The test did not inspect the user's saved follows.

| TV run | Key events | Passed | Other outcomes |
| --- | ---: | ---: | --- |
| Beta 7 baseline | 1,105 | 24 | Two empty Following actions needed an extra press. Team roster and English standings failed to load. No live game. |
| Beta 8 main run | 1,124 | 28 | The subscribed competition had four games, so the empty-list precondition failed. No live game. |
| Beta 8 focused repeat | 46 | 5 | Used a controlled empty competition and blocked feed requests in the test process for the recovery check. No live game. |

- All four baseline failures passed on Beta 8. The 31 distinct passing routes include both empty states, a populated list, search, schedule, settings, game details, hidden scores, Game Center, profiles, awards, two comparison sizes, repeated navigation and network recovery. The focused repeat preserved the same signed viewer.
- Under the simulated outage the NBA directory retained 30 teams, Boston remained selected and no players appeared. Restoring access and pressing OK loaded 17 players for that team. The direct TV probe found 30 teams and 30 standings entries. The independent desktop feed probe returned 17 Boston and 18 Atlanta players. The original two loading errors did not identify a specific upstream cause.
- The first run used the actual Rockets–Warriors game. After midnight a controlled Chase Center example checked the same asset on Beta 8. Both themes and switching back used a 1,920 × 816 bitmap and a matching layer at scale 1. Other venues can have lower-resolution sources or an illustration.
- Six top-bar return trips per mode on Beta 8 yielded 66 normal and 63 reduced-motion frames. P95 window frame durations were 17.30 and 15.59 ms respectively. Neither sample exceeded 33 ms. These single-run samples exclude remote transport and panel latency.
- The board contained 144 games at the first playback check and 147 at both subsequent checks. None was live. Video start, pause, resume and audio remain unverified on hardware.

**Other checks.** On API 36, the 1080p emulator passed fixtures, EmptyFollowing (including an Android accessibility click and a repeat with system animations off), following, SearchButton, Search, settings, Chase, center, Shortcuts, Focus, outage recovery, arenas and offline crests. The 12,812 offline crest loads made zero network attempts. Network and animation settings were restored. The desktop suite passed 80,310 checks. The [identity replay](IDENTITY_QA.md) recorded no new omissions. The full SDK check built a separate local artifact that was never sent to the TV.

### 1.1.3 Beta 7 · build 26

The dedicated 1920 × 1080 API 36 Android TV emulator reported SHA-256 `89c27da9dba144e6419fd99fe8d2e3222d8e8338a997eea058ceeb02396c8813` for the signed private APK.

**TV installation, 2026-12-31.** The 64,354,135-byte APK matched the emulator-tested digest and the Beta 4 signing certificate before transfer. The TV reported Beta 4 (23) before the upgrade. A new connection after installation confirmed `tv.sportdeck.live.beta` 1.1.3-beta.7 (26) and `tv.sportdeck.live` 1.1.2 (50). The initial installation query returned package versions only. The subsequent [hardware run](#113-beta-8--build-27) verified the installed digest and recorded four failures. The following visual and interaction checks used the emulator and desktop.

- The old Chase Center framing retained about 446 × 190 pixels from a 1,296 × 729 photograph. The background also passed through a 75% render layer. The new [photo](SOURCES.md#venue-photos-and-maps) supplies a 3,840 × 1,632 region from the full width of a 3,840 × 2,880 file. On the Rockets–Warriors screen, `Chase` checked a 1,920 × 816 decoded bitmap and a 1,920 × 816 layer at unit scale in both themes.
- All 94 photos passed the Android gallery checks for region dimensions and bounds. The viewer keeps the full width for 92 venues and trims edge obstructions at The City Ground and MetLife Stadium. Only four source files reach 1,920 pixels in width. Smaller photos still need scaling to fill the screen.
- The source check matched the three packaged files and 90 of 91 remote photos on the first pass. The request for NBA venue 1841 timed out. An isolated retry on the same installed APK matched the recorded digest. Both credit pages and Back passed.
- Late photo arrival passed with normal motion, reduced motion and system animation disabled. The original system animation setting was restored and verified.
- The Toronto fixtures covered the placeholder, Spotlight, Game Center and rotation in both languages and themes. `SearchButton` and the shared emulator fixtures passed. The desktop suite passed 80,221 checks. The seven identity reports matched Beta 6 and the bilingual interface inventory matched after ignoring source line numbers.

### 1.1.3 Beta 6 · build 25

The dedicated Android TV emulator reported SHA-256 `ac30b1cab5dd77127a8d94da5d8883aaf9676c406f2eaaa7f40eb1b1264a9fe1` for the signed private APK. No physical TV was used for this build.

- On Beta 5, Left from Games skipped Search and landed on the filter. The same key now focuses the magnifying glass. The `SearchButton` route checks the outline, OK, Back, the neighbouring tools, accessibility activation and the return to the schedule. The original Up shortcut remains available.
- Activating Search through accessibility from a player ranking exposed a second outline on the remembered cell. The regression checks for one outline, the spoken name of Search, hidden ranking actions and restoration of the original cell in both languages and both ranking text sizes.
- The emulator passed `SearchButton` and `Shortcuts` with system animation enabled and disabled, plus `Focus`, `home`, `settings`, `Compact`, `games`, `Search` and the shared fixtures. The final desktop suite passed 80,049 checks.
- The seven identity reports matched the Beta 5 snapshots. The interface text changes were confined to the header and the built-in remote guide.

### 1.1.3 Beta 5 · build 24

The dedicated 1920 × 1080 API 36 Android TV emulator reported the local APK digest `82258a111d6409591ec51826f83c76ea65055b37bb88902673c00b3f75884f87`. The physical TV remained on Beta 4 during this check.

- The new layout assertion caught the previous hint row on Beta 4. Beta 5 passed in both languages and themes. In the same game, outside the clock and sync status, screenshot changes were confined to the removed row (y = 149–172).
- `Shortcuts` passed with normal and disabled system animations, including Search, Back, Schedule and Spotlight. `Focus` passed with normal animations. The emulator fixtures and 79,978 desktop checks passed.
- The seven identity reports matched the Beta 4 snapshots. Ignoring source line numbers, the bilingual interface inventory lost only the three hint entries.

### 1.1.3 Beta 4 · build 23

Three dedicated 1920 × 1080 Android TV emulators ran the private viewer. Each installed base APK matched SHA-256 `623d3be6e8619a83f740b4a010b017096ab3ce532888f0ae3a513c9b262ef188`. The usability checks and timings below use this build on emulators. The public release stays at 1.1.2.

**TV installation, 2026-12-31.** The TV reported SportDeck 1.1.2 (50) and no independent Beta before installation. The local APK matched the emulator-tested digest. After installation a fresh connection returned both `tv.sportdeck.live.beta` 1.1.3-beta.4 (23) and `tv.sportdeck.live` 1.1.2 (50). The TV reported package versions only. Launch, playback, remote interaction and frame timing on hardware remain untested.

- The [94 views](SOURCES.md#venue-photos-and-maps) include 41 new photographs and 23 further changes to framing from Beta 3. All 30 NBA and 64 football views are interiors. Each gallery cell matched its expected viewport. We inspected the source crops at native size, including clocks above the baskets in Toronto and small displays along the stands at the Etihad and MetLife. The desktop checks exclude 17 known display areas. No masking or selective paint was used. Some views are tight, and older names, kits and stadium designs can remain. The photos illustrate venues and have no claim to the date of the selected match.
- The Android source check matched the two Commons files in the signed viewer and fetched the remaining 92 originals with the expected digests. Future replacements are rejected until reviewed. Ten Toronto captures exercise the same framing in both themes, with the score, clock, scheduled tipoff and game state supplied by the fixture. The desktop texture test projects its fixed screen samples into the current source crop.
- Both ranking sizes kept the selected name through a page turn and a pause of over ten seconds. The menu identified both the comparison partner and the player to clear. Back from a profile restored the original row and team cell. The two Android comparison nodes include the original 28.0 and 27.9 points per game as well as signed differences. The equal-makes example reconciled 43 of 98 with 43 of 90. Filtering removed the whole-game comparison.
- An early archive replay caught the 2021 Premier League season label under the comparison shortcut. The fixed archive header reserves room in the team column and shares the painted bounds with Android accessibility. The full replay passed 2,331 queries covering 16,451 pages and 119,288 rows, including 230 empty results and six known unavailable assists queries.
- The desktop suite passed 79,956 checks. The [identity audit](IDENTITY_QA.md) replayed 152,296 records, 97,416 paired cards and 418,273 width checks. Seven comparison files matched the previous snapshot byte for byte. The 12,285 measured ellipses, 602 missing artwork entries and 193 missing codes remain tracked. Historical NBA portraits are more tightly framed, with no guarantee of the photograph's year.
- The fixture run recorded 1,353 frames and 56,314 labels. The matrix covered 29 competitions, 640 season choices, 12,544 directional inputs, 1,076 virtual clicks, 127 secondary clicks, 543 crest decodes and 1,484 champion profile round trips. Draw replay included 4,678 Champions League matches. Blocking the app's network exercised 12,812 crest loads, 30 classic matches and outage recovery. The original network policy was restored and read back.

- The live table walk used 896 keys for 89 queries, 621 pages and 4,264 rows. Goals and assists were empty for the 2027 Asian Cup and 2028 EURO qualifiers. The 52 standard Activity routes used 2,017 keys counting each once. With the system animation scale at zero, Focus, Shortcuts, Pair and PairLarge used 160 additional keys. A few host command sessions and one ADB connection ended early. Each interrupted group ran again on the same APK. Only complete runs count.
- Separate screen recordings covered 147 full-motion, 73 reduced-motion and 54 system-off foreground frames. None showed a blank panel or two bright top outlines. The Toronto photo faded in only with full motion. The original recording window ended before that fade, so the full-motion recording was repeated with a longer window. Variable-rate recordings were excluded from performance measurements.
- An additional test-only Android client took and cleared accessibility focus on 11 controls per language. It verified the focus event, selected player, comparison shortcut, page turn, clear action, differences and Back. Android synthesized 11 non-silent English clips. With no installed Mandarin voice on the emulator, Windows synthesized the 11 Chinese node strings locally. One detailed player row took 15.36 seconds at that engine's default rate. TalkBack was unavailable. Neither synthesis check measures TalkBack timing or validates pronunciation.
- The [source checks](DEVELOPMENT.md) passed on an isolated snapshot with 537 source files. Recompiling the application Java sources after a line wrap produced a byte-identical `classes.dex` to the installed Beta. The desktop harness produced a separate local build that was never installed.

For this comparison the same primary emulator opened `nba:401910225` on both builds. Timing excluded recording and concurrent emulator work. Each cell is the median of three per-run P95 values in milliseconds, with 60 timed inputs per run and no missed frame reports. The previous review used a different, football fixture.

| Setting | Frame P95, Beta 3 → 4 | Dispatch P95, Beta 3 → 4 | Beta 4 frames over 16.67 ms |
| --- | --- | --- | --- |
| Full | 51.115 → 19.336 | 3.909 → 2.526 | 190 / 194 |
| Reduced | 19.581 → 19.266 | 3.387 → 2.417 | 183 / 187 |
| System off | 19.846 → 19.542 | 3.175 → 2.752 | 185 / 188 |

The large improvement was confined to full motion on this fixture. Most sampled frames still took longer than 16.67 ms. These figures cannot establish a sustained frame rate on a TV, or the time from a key press to a visible result.

### 1.1.3 Beta 3 · build 22

The dedicated Android TV emulator ran the private Beta on API 36 at 1920 × 1080. The installed file matched SHA-256 `8c4435caeeb0170c794db0610309af567b7a3dd81b2a28e480094c553a51e6aa`. The public package, version and download links remain at 1.1.2. There was no hardware test or publication.

- The viewer uses 30 NBA arena views and 64 football grounds. Venue IDs were checked against the sport and event data. The six gallery sheets use a frozen copy of each approved original and the Android decoder and viewport. Review covered the entire crop, including the sides of both baskets. A changed original fails the digest check. The fallback drawing is illustrative. A photo can predate a renovation or naming change.
- A preliminary online run found a negotiated WebP response in Lyon, plus rate limits on the three Commons originals. All 94 reviewed files were JPEG, including two with PNG filenames. The final app requests JPEG for those URLs. The separate source test verified three originals in the installed APK and fetched all 91 other files without using the disk cache. No guarantee applies to future CDN responses. Recheck the original and the viewport before accepting changed bytes.
- The Toronto sample includes the illustration, ten photo captures of Spotlight, Game Center and rotation, the 08:30 start and a fourth-quarter 105–103 score with 02:14 remaining. The clock and scores are fixture data. The desktop contrast check now requires visible texture both beside the score and in the stands. The Android check samples both themes next to the time and score. Credits and Back were checked in Chinese and English.
- Both ranking sizes kept Kevin Durant visible after paging through the full 2011/12 points ranking and waiting more than ten seconds. Cancelling on Kobe Bryant kept the row. Reselecting, completing the comparison, visiting a season profile and returning restored the intended cell. The focus check sampled the temporary layer before release and after the final panel took over.
- The Handoff walks cover stopping on Data, the second row of Following, crossing to Settings and reversing to Games with immediate OK. A controlled late delivery on the same game verified that only the stadium layer crossfades with motion enabled. Three independent recordings covered 137, 54 and 56 foreground frames in full motion, reduced motion and system-off modes. No empty screen or simultaneous bright top outlines appeared in those samples. Screen recording uses a variable frame rate and was excluded from the timing runs.
- The full desktop run passed 79,865 checks. The [identity and language replay](IDENTITY_QA.md) covered 152,296 records, 97,416 paired cards and 418,273 width checks. Media references, historical changes and missing items matched Beta 2. There are 602 pre-existing artwork gaps and 193 code gaps, overlapping across 709 entries. The changed comparison instructions and photo credits were checked in both languages. Historical evidence and manual language review remain partial.
- The emulator fixture replay recorded 1,345 frames and 55,911 labels. The control matrix covered 29 competitions, 640 season options, 12,544 directional inputs, 1,076 primary and 127 secondary clicks, 543 packaged crest decodes and 1,484 champion profile round trips. Draw replay included 4,678 Champions League matches.

- Archive replay covered 2,331 queries, 16,451 pages and 119,288 rows. There were 230 empty results and six unavailable assists queries. The live table walk used 915 keys across 89 queries, 621 pages and 4,264 rows. Goals and assists were empty for the 2027 Asian Cup and 2028 EURO qualifiers. Blocking the viewer's network confirmed 12,812 offline crest loads, zero network attempts by the loader and 30 classic matches. The outage and recovery walk passed. The network rule was restored and read back.
- All 52 standard Activity routes passed, with 2,049 keys counting each once. Another 158 keys covered Focus, Shortcuts, Pair and PairLarge with system animation disabled. During a separate recorded run the emulator connection briefly dropped during cleanup. The exit handler restored and read back the original animation setting. Later system-off runs passed and restored that setting as well.
- The desktop harness and the archive allowlist passed in an isolated snapshot of the working tree using a temporary Git index. Public build metadata stayed at 1.1.2. The only packaged venue originals in the local Beta are the three attributed Commons photographs.

Timing excludes screen recording. On the same emulator and first match (`eng.1:401878730`), each setting used three runs per build and 60 timed inputs per run. Each cell below compares the median of three P95 measurements in milliseconds. The last column counts frames across those three Beta 3 runs.

| Setting | Total frame P95, Beta 2 → 3 | Dispatch P95, Beta 2 → 3 | Beta 3 frames over 16.67 ms |
| --- | --- | --- | --- |
| Full | 19.270 → 19.591 | 3.789 → 2.897 | 188 / 198 |
| Reduced | 18.883 → 19.347 | 2.923 → 3.036 | 175 / 183 |
| System animation off | 18.883 → 19.032 | 2.987 → 3.367 | 174 / 183 |

The full-motion frame P95 values were 52.020, 19.190 and 19.591 ms. Three additional checks logged 19.448, 19.975 and 19.431 ms. The first sample stayed in the comparison and the extra checks are reported separately. The higher first result did not repeat. There were no missing frame callbacks. The changes improve the timing of the page transition and late photo delivery. Overall frame P95 did not improve. Dispatch excludes presentation latency. Frames above a threshold are not a dropped-frame count.

### 1.1.3 Beta 2 · build 21

The dedicated Android TV emulator (API 36, 1920 × 1080) ran `tv.sportdeck.live.beta`. Its installed base APK matched SHA-256 `e7db0deae1d68b377533045b0f0b6de60979953f3bbaf16957b1064f78d5c590`. The local build uses separate Beta packaging. The public release stays at 1.1.2. No physical TV was used.

- Desktop checks passed 79,370 scenarios, assertions and transitions. The application Java sources matched those in the isolated build. The [seven identity and bilingual checks](IDENTITY_QA.md) replayed 152,296 records, 97,416 paired cards and 418,273 width checks. Media, missing items, historical changes and the source catalog matched the Beta 1 snapshot. The existing 602 artwork and 193 code gaps overlap. The two new spoken instructions and the comparison label were checked in Chinese and English. The historical assets and translations have only partial manual coverage.
- The dedicated Focus walk checked the gear, the return to Games, immediate OK and both ends of Settings. The first test compared the outer outline against the inner button coordinates. After accounting for six pixels on each edge, all five routes in the group passed on the same installed app. A further walk sampled the narrow overlay pixels before key release and checked that they cleared after settling. Both player walks confirmed the comparison action, cancelled back to the team, selected two players and returned from a season profile to the original row.
- The Toronto fixture uses a real venue photo and controlled game data. The pregame replay captured 08:30 in Spotlight and Game Center in both themes and a fallback frame without a loaded photo. At 02:14 in the fourth quarter, both teams had three-digit scores. Spotlight, Game Center and Auto Director showed 105–103 with the visitor first. All ten photo frames passed the checks beside the digits. The desktop test compares synthetic LED stripes behind the score and in the stands.
- Android fixtures recorded 1,337 frames and 54,944 labels. The control sweep covered 29 competitions, 640 season choices, 12,544 directional inputs, 1,076 primary and 127 secondary virtual clicks, and 1,484 champion profile round trips. The emulator decoded 543 packaged crests and checked 70 award images at two sizes in each theme. The history suite replayed 2,331 queries with 119,288 rows, 230 empty queries and six unavailable assists queries. The draw suite included 4,678 Champions League matches.
- All 52 named Activity routes passed, with 2,014 key events counting each route once. The host exited during the eight-route honours and profiles group. That group ran again in full after the previous viewer process had exited. A separate system-off pass covered Focus, Shortcuts, Pair and PairLarge with 124 key events. The original animator scale was restored and read back.
- The online sweep used 909 key events across 29 competitions, 89 queries, 621 pages and 4,264 rows. The 2027 Asian Cup and 2028 EURO qualifying goals and assists queries returned four empty tables. With networking blocked for the Beta app, eight cold profile views, 12,812 offline crest loads and 30 built-in games passed. The artwork replay made zero network attempts. The recovery walk retried a failed ranking request and returned to Search. The final readback confirmed networking was restored, the temporary runner was removed and the installed APK was unchanged.

Fresh measurements used the same featured match and emulator for both builds. Each cell reports the median of three per-run P95 values in milliseconds. Each run times 60 directional key events and includes six trips to the gear and back. Dispatch includes waiting for the UI thread and excludes display latency.

| Mode | Frame time, Beta 1 → 2 | Draw time, Beta 1 → 2 | Dispatch, Beta 1 → 2 | Beta 2 frames over 16.67 ms |
| --- | --- | --- | --- | --- |
| Full effects | 27.614 → 19.389 | 4.783 → 0.418 | 3.451 → 2.737 | 181 / 191 |
| Less Motion | 19.081 → 19.212 | 2.628 → 0.314 | 2.737 → 2.951 | 173 / 183 |
| System animations off | 19.507 → 19.151 | 3.255 → 0.264 | 4.572 → 2.840 | 176 / 183 |

Full effects frame P95 values were 52.354, 27.614 and 27.162 ms on Beta 1 and 19.349, 19.527 and 19.389 ms on Beta 2. Frame times in the two reduced modes stayed close to their baselines. All 18 complete runs reported zero lost callbacks. A host interruption during one system-off sample required restoring the setting and repeating that sample. Only the completed run counts. Most frames still exceeded 16.67 ms on the emulator. These samples cannot establish a sustained frame rate on a TV.

### 1.1.3 Beta 1 · build 20

The working tree keeps the 1.1.2 release configuration. A separate build directory used the same application Java sources with Beta packaging, the offline crest pack and 70 award images. The dedicated Android TV emulator ran `tv.sportdeck.live.beta` version 1.1.3-beta.1 (20), API 36, 1920 × 1080. The installed APK matched SHA-256 `c9518d785be10e43eda064e7845d5df2a338a0ebb5a2eb4f157282b0b09b604f`. No public release or physical TV test.

- Desktop checks covered 79,337 scenarios, assertions and transitions. [Identity and bilingual checks](IDENTITY_QA.md) replayed 152,296 records, 97,416 paired layouts and 418,273 text measurements. Compared with the frozen audit, the media, missing references and historical changes CSVs were identical. The 602 entries missing artwork and 193 missing codes overlap. Source checks and bilingual samples do not establish the accuracy of every historical graphic or translation.
- Android fixtures recorded 1,333 frames with 54,460 labels. The control sweep covered 29 competitions, 640 season choices including Latest, 12,544 directional inputs, 1,076 primary and 127 secondary virtual clicks and 1,484 champion profile round trips.
- The Android parser replayed 2,331 historical ranking requests. Of these, 2,095 had data, 230 were empty and six assist rankings were unavailable in the source snapshot. The four layout combinations retained all 119,288 rows. Draws included 4,678 Champions League matches.
- The emulator decoded 543 packaged crest variants, checked both themes and two sizes for 70 award images, then tested eight cold profile views, 12,812 offline crest loads and all 30 built-in matches with the Beta app disconnected. The network settings were restored and read back. A separate failed request test retried the same table and returned to Search.
- The Games shortcuts, both player comparison paths and profile round trips ran through Activity key events. Score changes, shot locations and special match phases use controlled input on the Android renderer. Animation durations are design targets.
- The 50 named Activity routes passed with 1,877 key events, counting each route once. A host process ended before it could collect the eight-route awards group. The entire group ran again after the original viewer exited. Only its completed run is counted.
- The separate online sweep used 908 key events across 29 competitions, 89 queries, 621 pages and 4,264 rows. The 2027 Asian Cup and 2028 EURO qualifying goals and assists queries returned four empty tables. This was a time-specific observation.
- Both themes passed the football possession and basketball chart colour checks. A single sample at 90 ms initially fell on the moving tab marker's overlap with the focus outline. The test now checks the visible area of each segment at 0, 90 and 180 ms. The complete drawing suite passed on the same installed APK, including hidden scores, shootouts, extra time, overtime and reduced motion.
- Three 60-key navigation samples reached all destinations and handled immediate confirmation. Dispatch p95 was 4.023, 6.535 and 6.158 ms. Android frame p95 was 51.915, 54.402 and 51.681 ms. Of 227 frames, 213 exceeded 16.67 ms with zero missing callbacks. Rapid navigation is still a frame pacing risk on this emulator. Key dispatch excludes presentation latency.
- With Android animator duration scale set to zero, Shortcuts, Pair and PairLarge passed again. One more 60-key sample recorded 6.734 ms dispatch p95 and 21.752 ms frame p95, with 59 of 64 frames over 16.67 ms. The system setting was restored and read back. The emulator no longer had the temporary instrumentation package installed.

## Release files

Release links target `1.2.2`.

[1.2.2 release](../../../releases/tag/v1.2.2) · Checksums refer to the named APK and source ZIP. The ZIP includes the Gradle wrapper.

| File | Verification |
| --- | --- |
| [SportDeck-1.2.2.apk](../../../releases/download/v1.2.2/SportDeck-1.2.2.apk) · 65,817,698 bytes | [SHA-256](../../../releases/download/v1.2.2/SportDeck-1.2.2.apk.sha256) |
| [SportDeck-1.2.2-source.zip](../../../releases/download/v1.2.2/SportDeck-1.2.2-source.zip) | [SHA-256](../../../releases/download/v1.2.2/SportDeck-1.2.2-source.zip.sha256) · generated from the tag |

```sh
sha256sum -c SportDeck-1.2.2.apk.sha256
sha256sum -c SportDeck-1.2.2-source.zip.sha256
apksigner verify --print-certs SportDeck-1.2.2.apk
```

In PowerShell, use `Get-FileHash .\SportDeck-1.2.2.apk -Algorithm SHA256`.

The signing certificate SHA-256 is `a3199c2fae3b3b40d0d308c029c7d3e9de0cac4d2d29f219d1788d42f876c871`, unchanged from 0.5.0. The APK passes v1, v2 and v3 signature checks and ZIP alignment. The TV APK declares `INTERNET` and `REQUEST_INSTALL_PACKAGES`. [App updates](APP_UPDATES.md) require an explicit check and Android confirmation.

## Earlier results

The [v1.1.2 source tree](../../../tree/v1.1.2) preserves the full release and hardware logs through 1.1.2. See the [release history](../CHANGELOG.md) for individual results. To read the record offline, run `git show v1.1.2:docs/VERIFICATION.md`.

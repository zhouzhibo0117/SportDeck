# Release verification

## 1.1.2 checks

2026-12-28 · SportDeck 1.1.2 · version code 50 · `tv.sportdeck.live`

The [updater guide](APP_UPDATES.md) covers distribution and the [emulator checklist](EMULATOR_QA.md) separates public network checks from local fixtures.

- The physical TV's transfer service reported 1.1.0 (48) before a LAN install and 1.1.1 (49) ten seconds after the request. The transfer server closed. Only the published APK went to that device.
- Desktop checks covered 79,245 assertions and actions, including both languages, themes, reduced motion, stale callbacks, signed fallback, wrong ranges, offline partials, pauses, corrupt bytes and code rejection. The catalog audit covered 8,161 keys.
- The Android TV emulator had no HTTP proxy, global proxy host or PAC. The public API initially responded with 403 and zero remaining requests. A signed descriptor still resolved in 7.4 seconds. Early full download attempts stalled. In a separate test with the first 54,529,545 bytes preloaded, the last 64 KiB arrived from Raw and the release route after switching at byte 54,552,971. The complete SHA-256 matched.
- After public connectivity improved, a development build of the transfer engine downloaded the published 1.1.0 and 1.1.1 from zero and verified the official digests. The latter completed in 16.9 seconds for 54,595,081 bytes. These are observations on one network.
- The first installation trial exposed a destructive timer. Android was still scanning the APK when the app abandoned the committed session. A foreground return now observes the outstanding session without cancelling it.
- The final 1.1.2 APK contains 54,607,369 bytes, SHA-256 `710eae83ad2f5a2525b40c50829144f5992419fa9d203bbde57b17c7bc7d4d01`. The emulator returned this digest after a local install. The signing tool and standalone generator independently produced the same 1,219,699-byte delta from the official 1.1.1. On Android, reconstruction resumed at byte 98,304 and reproduced the signed target. A deliberately corrupted partial triggered replacement. The installed source was unchanged. The production verifier rejected the test descriptor.
- A separate, disposable app used a test signing key, an isolated HTTPS server and two test builds labelled 1.1.2 and 1.1.3. Two delta routes returned errors. With the only remaining route throttled, the remote paused at 19% and resumed from byte 245,760. The 1,218,182-byte delta was the only payload requested. Android confirmed installation. The new base APK matched the expected SHA-256 and the app relaunched. The fixture server and test package were removed. This test label does not identify a public release.
- A separate LAN trial used emulator port redirection. A QA bootstrap paired with the computer and accepted a candidate after interruption at 5 MiB. A second pairing resumed from that offset. Both cancellation and installation were verified after fixing the system handoff. The temporary permission and port were restored. Intermediate UI tests covered English dark and Chinese light with reduced motion.
- Users upgrading from 1.1.1 need a full APK. Verifying a public delta through the TV UI requires a later release with a matching delta for 1.1.2. The tests above used a local reconstruction and an isolated test channel.

## 1.1.1 checks

2026-12-27 · SportDeck 1.1.1 · version code 49 · `tv.sportdeck.live`

The signed upgrade is 54,595,081 bytes. Its SHA-256 is `1454b9a92d9548e63753df94af5b12b60537ac44686394e30e558e9fe3247415`. The installed 1.1.0 and its replacement on the API 36 TV emulator matched their respective APK hashes. These checks used the emulator only.

- The desktop build passed 79,124 checks. A missing full pack stopped the signed build. A deliberately modified copy of the 2016 Clippers input failed the source digest check.
- The replay covered 152,296 references. Among 12,272 team, season and design rows, 1,717 NBA rows and 9,953 football rows mapped to compiled assets. These include 6,799 rows using exact provider snapshots. The 36 NBA and 566 football rows without image references remain separate. The replay measures coverage of the recorded choices. Some images are general provider designs or reproductions.
- Android denied networking to the app UID and a connection check failed before and after the isolated loader run. The [offline test](EMULATOR_QA.md#offline-crests) cleared both image stores, exercised the real picture loader on 3,203 distinct URLs in both themes at list and header sizes, and counted 12,812 successful loads with zero network attempts. Captures of Leonard and 2015/16 Manchester City use test data and the installed renderer. They check cold badge pixels, language, appearance, motion settings and Back independently of remote profile availability.
- The crest gallery verified 3,374 season and theme mappings, 1,812 rendered slots and Hornets transparency. Two April 2016 games passed dark to light to dark checks. The target retained the same signing identity. The separate test app was removed and the emulator networking policy restored.
- With the app still offline during the second run, 33 remote inputs traversed all 30 built-in Discover matches. Both sides of every match showed a crest. The fixture suite recorded 1,315 frames. The control matrix covered 29 competitions, 640 season choices including Latest and 2,420 season and metric queries.
- A clean source archive build using the same 1,565 verified external files reproduced the content of all 1,669 APK entries. This compares decompressed files, excluding ZIP timestamps and the APK signing block.

## 1.1.0 checks

2026-12-27 · SportDeck 1.1.0 · version code 48 · `tv.sportdeck.live`

The 1,451,281-byte signed APK has SHA-256 `8b238d1f4fb1ea11fe0862ce03ff585759769fc76975ddaeee9f81c61a7968e9`. Its package and signing certificate match 1.0.1. A dedicated Android TV emulator received the first candidate over 1.0.1 and then the revised signed build in place. No physical TV was used for this release.

- The clean SDK build passed 74,088 offline checks. All 18 payload entries matched the installed candidate. The portrait spacing test checks the loaded image and the centred placeholder code separately, even on hosts with no media cache.
- Twelve emulator remote routes covered both languages, both themes, reduced motion, Back, Discover, Game Center, profiles and awards. The fixture run recorded 1,315 frames. Jordan’s ten All-NBA First Team selections appear once as a group. Pedri’s five labelled metrics remain visible when focusing the last national team.
- The first build showed a team code for the 2006/07 Hornets after the PNG provider returned HTTP 403. The revised build verified the reviewed SVG and displayed the light and dark versions. The remote route now waits for a decoded badge. The 2008/09–2012/13 Hornets and New Orleans Jazz retain their previous sources. The former timed out during one network check.
- The four-tab browse probe enters Games via the time bar. The English Premier League and NBA samples returned 11 and 51 results in the fixed week. Both selected finals opened with player and team statistics. Of 84 current table queries, 80 returned rows. Goals and assists were empty for the 2028 Euro qualifiers and the 2027 Asian Cup.
- The [identity replay](IDENTITY_QA.md) covers 152,296 references with six unavailable historical queries. This measures saved records and layout constraints. It cannot establish complete translation or artwork coverage. [Award images](PRIZES.md) cover 1,294 of 3,753 recorded editions. A missing image uses a category symbol.
- Release checks use the [source ZIP procedure](DEVELOPMENT.md#release-checklist) and the [emulator checklist](EMULATOR_QA.md). Private image packs and the instrumentation package are excluded from the release.

## 1.0.1 checks

2026-12-27 · SportDeck 1.0.1 · version code 47 · `tv.sportdeck.live`

The signed release candidate is 1,303,825 bytes with SHA-256 `841c606b7f20079875f7d80e704c70d977dfc5123ae36413c4c932a3c045b791`. Its Android certificate matches the 1.0.0 release. Version code 47 retains the stable package, update keys and Android TV launcher. The SDK harness passed 34,064 checks before packaging. No physical TV run is implied.

### Development regression before signing

2026-12-27 · Development builds used a dedicated Android TV API 36 emulator, local signing and the source tree described in [State](STATE.md). The following results describe that pre-release run.

| Check | Result |
| --- | --- |
| Desktop | The final source passed 34,064 scenarios, assertions and remote transitions. It built below the 1,280 KiB limit. All 8,397 early player seasons were compared with the row representation after column packing. |
| Android TV fixtures | The final build checked 802 frames and 36,676 labels with both languages, themes, larger text, long names, reduced motion, placeholder and Back cases. Fixed tests include delayed award data and retaining the earlier selected edition across grouping. |
| Android TV controls | The matrix covered 29 competitions, 640 season choices including Latest, 2,420 season and metric requests, 12,493 directional inputs, 1,065 virtual clicks, 112 further clicks across 25 secondary views and 1,484 champion profile round trips. It checked 28,564 frames and 1,081,775 labels. These are automated control observations. |
| Online rankings | Across 29 competitions the emulator sent 891 remote key events, visited 89 current queries and opened 621 pages with 4,264 rows. The Asian Cup 2027 and EURO Qualifiers 2028 goal and assist lists returned no players. These four current lists are tracked separately from the historical coverage totals. |
| Draws | Replay verified the NBA 1984–2026, Champions League 2003–2026 and Copa América 2021 test editions, including 4,678 Champions League matches. Years are edition identifiers. |
| Historical replay | The final data catalog replayed 2,331 queries and checked 84,276 frames and 7,930,414 labels across language, theme and size combinations. 2,095 queries supplied 119,289 records in 16,451 pages. Of 230 empty results, 140 have no applicable stat or group stage. The remaining 90 and six rejected requests are [listed by edition](EMULATOR_QA.md#历史查询复核). |
| On-screen navigation | A complete 28-route run produced 91 screenshots and 1,039 remote events. A subsequent host connection ended before the automation session could disconnect. That incomplete run is excluded. Rechecks in smaller groups covered standings, date and name search, the evening matchup preview, period marks, Bobcats, award views and returning from profiles. |
| Final interaction checks | On the installed local build, both Bulls views showed six titles. With all sources settled, both James views showed 47 records in this sample. Online data can change. Tested an empty evening, restored connectivity after a network outage, entered “Clippers” via the TV input dialog, previewed a live game and a final, opened Indiana against LA and returned to the same result. Both team crests rendered without the extra circular background. |
| Football lineups | A sample of 105 matches included 204 complete starting elevens across 14 formations. Six sides lacked a starting eleven. A reduced [real fixture](../tests/fixtures/formation-401878732.json) checks both teams in multiple match states. With the actual remote controls, opened Newcastle United v Manchester City, switched the pitch and names, selected Nico González, opened his profile and returned to his selected marker. |
| Crest review | Inspected a desktop comparison of 171 historical designs. Compared 2011/12 Chicago and Miami with the released version on the emulator, then checked 1994/95 Miami independently. Keep period artwork, app-specific adjustments and official dark SVGs distinct. No official dark variant is assumed for every season. |

A query with records can still cover only the published leaders. Missing player IDs, incomplete award series and unreliable remote media remain possible. A successful replay checks the software against its inputs. It cannot establish the accuracy of every source, live decoder performance, TV speaker sync or network conditions in the living room.

## 1.0.0 checks

2026-12-27 · The signed APK is 1,135,889 bytes with SHA-256 `9a5b4833b2073f9e88acebd48afa19508c2b4cabfe935b1302019a9c45eb1b07`. Its public application ID and Android signing certificate match the installed 0.15.0 (45) baseline. The version code increases to 46. The release uses the user-confirmed stable update channel. The private Beta and instrumentation package are excluded from release assets.

- The desktop harness passed over 28,000 assertions and remote transitions. The network checks use LiveProbe, BrowseProbe, ArchiveProbe, CenterProbe, BracketProbe and NbaTotalsProbe. An empty or unverifiable response stays unavailable rather than borrowing a different edition.
- The [award inventory](CHAMPIONS.md#逐项收录范围) checks 3,318 recipients. The Android-compatible parsers also read 240 distinct football profiles and their club or national histories from a private snapshot. All 501 football player rows have an online or local destination. The Rodri fixture guards against duplicate entries when a season prize moves out of the per-player supplement.
- All five second divisions have decodable league marks for both themes. The checked sample includes 102 distinct current club marks, ten additional provider variants and seven palettes pinned to exact image contents. Test fixtures reject a different image at the same URL.
- The [Android TV emulator checklist](EMULATOR_QA.md) covers a signed in-place upgrade, focus, language, theme, reduced motion, network loss, repeated stints, historical identities and returning to the same recipient. The emulator matrix enumerates 29 competitions and 1,947 season and metric choices, including Latest. It checks the absence of 485 private resources. The remote routes include James, Salah, Salva, Hamer, the 2012 Bobcats and five second divisions. The Spanish 1999/00 scoring award opens through the awards year picker, which reaches earlier editions than the standings selector. The draw replay covers 1984–2026 NBA playoffs, 2003–2026 Champions League editions and the 2021 Copa América.
- No physical television was used for 1.0.0. Network probes and emulator runs do not measure real decoder latency, speaker sync, sustained TV frame rates or availability of every future game.

## Beta checks

### Beta 6 emulator checks

2026-12-27 · Private 1.1.0-beta.6 · build 19 · 29,482,129 bytes · SHA-256 `ca357b68a79eb785f771244ae640154cb5853298323ca168abb41426f6c3cd74`.

- The SDK check passed 73,811 assertions, scenarios and transitions. All 631 APK entries match an independent build. Both builds use the certificate from build 17. These checks cover the private package only. The public release and physical TV were untouched.
- The local identity replay covered 152,296 references, including 119,288 leaderboard entries. Six of the 2,331 recorded queries were unavailable. The same cached sources were used for this replay. An image decoding successfully does not establish its historical accuracy.
- The [award inventory](PRIZES.md) contains 3,753 distinct competition, award and year combinations. It maps 1,294 to an edition and leaves 2,459 with a symbol. The source and artwork hashes, lookup by type, title versus individual distinctions, unknown years, malformed bytes and selected redesign boundaries are checked. The separate offline report was exercised in Chromium across all 142 years.
- In profile fixtures, the same season summary is tested with zero to four career rows, both languages and both themes. Checks cover football outfield players, keepers, NBA percentages, combined or partial appearances, missing stats and historical isolation. All 30 classics have distinct team and athlete columns. Score protection applies to numbers and spoken focus labels. A previous roster test expected the literal GK in Chinese. It now requires 门将 in Chinese and GK in English and rejects the later position in either language.
- On the dedicated Android TV emulator, package and hash matched the signed APK above. Twelve remote routes used 569 key events. Pedri and the 2006/07 Hornets were opened in English dark and Chinese light through the roster and team directory. Focus and Back returned to the original lists. The run visited all 30 Discover picks, In form, Game Center, NBA and Premier League awards, club and player titles and the Jordan and Salah profiles.
- The installed resources resolved 3,374 NBA season and theme pairs. Four Hornets resources passed checks for actual transparent openings and retained ink in both themes. The gallery rendered 453 crest keys and 70 award images at two sizes in each theme, totalling 2,092 samples. The gallery shows base resources and includes alternates. The profile screens verify final compositing. The [media notes](MEDIA.md) explain period references and local corrections.
- Android fixtures counted 1,315 frames and 52,555 labels, with 7,886 trophy and 361 player statistics checks. The input matrix covered 29 competitions, 640 season choices, 12,544 directional events, 1,076 virtual clicks, 127 secondary view clicks and 1,484 champion profile round trips. The offline recovery route passed with 9 key events. These are automated checks and sampled visual reviews. They do not establish that every historical image has an authoritative original.

### Beta 5 emulator checks

2026-12-27 · Private 1.1.0-beta.5 · build 18 · 26,546,818 bytes · SHA-256 `5655ec550a9ed0ec4747f7ddae4b9ded68d644925bf12be3eebbc67c25e96e18`.

- Replayed the same catalog, ESPN biographies and TheSportsDB replies for Jordan, James, Bryant, Curry, Duncan, Johnson and Harden. Build 17 counted 35 duplicate selections across the seven samples. Build 18 counted zero duplicates. For Jordan, the five overlapping entries for 1987–1991 explain the change from 48 to 43 records, including six college records. The [ten NBA selections](CHAMPIONS.md#player-honours) are the stable reference. Live totals may vary with coverage.
- Checked spelling variants across 2,659 NBA individual season records in 24 categories and replayed the 2,262 linked records on 669 player profiles. Unlinked rows stayed in the season list. The desktop harness passed 65,204 scenarios, assertions and transitions. The archive feed probe passed. The identity replay covered 152,296 references and retained six unavailable queries.
- On a dedicated Android TV emulator, the installed hash matched the APK above. The two Jordan routes used 65 and 70 key events. Both checked the ten distinct years, scrolled to 1987, selected 1997 and returned to the 1984/85 award. ClubTitles, PlayerTitles, awards and Salah passed. The fixture run recorded 1,252 frames and 49,307 labels. See [the checklist](EMULATOR_QA.md).
- All 555 APK entries matched the independent check build. The signing certificate matches build 17. The physical TV remained on build 17.

### Beta 4 TV checks

2026-12-27 · Private 1.1.0-beta.4 · build 17. The physical Android 14 TV upgraded the viewer from build 16 to 17 in place. Its installed SHA-256 matched the [emulator APK](#beta-4-emulator-checks). The stable package remained at 1.0.1 (47).

- The viewer received a launch request and directional commands. The TV's screenshot endpoint refused connections. A separate test installation read its own window using PixelCopy and checked the viewer file hash. It kept the viewer's primary DEX and 549 asset and resource files byte for byte. Its application ID, test code and storage were separate.
- The first pass reported 15 routes, 335 inputs and 160 state checks with zero failures. We checked the featured game, details and return, Star focus, the game rail, NBA steals in both languages, changing and canceling seasons, the award list, player profiles, filters, Find focus and the Minnesota team column. The pre-kickoff replay used a fixed local time of 18:55 for a 19:30 start in the test window. It left the TV clock unchanged.
- All 12 destinations were correct during six rapid round trips across the four tabs. Android FrameMetrics reported 184 frames in a 1920 × 1080 window at 60 Hz. The median frame took 9.88 ms, p95 was 16.08 ms and the maximum was 29.78 ms. This sample measures frames rendered by the app. It does not measure the panel, remote latency or live video playback.
- A brief receiver interruption affected the tab route's detailed log. A second TV pass covered six routes, 256 inputs and 51 checks with zero failures, including a repeat of the tab route. Each run confirmed eight transitions through the TV remote channel. Other inputs went through the foreground Activity. The counts include repeat visits.
- The first pre-match frame used a temporary Palermo code while the image loaded. After allowing visible images to load, we confirmed both team crests in the Chinese dark and English light replays. We also navigated to the actual Modena–Palermo match, checked both crests in the live header and details, and returned to that match. A cold load can still show placeholders.
- Canceling on page two kept the latest NBA steals table and the season button. From the empty 1961/62 table, OK opened 1973/74 and Back restored 1961/62. The same viewer APK also passed fresh emulator runs of Steals, Compact and Editions. Both temporary TV installations were removed. A final TV query confirmed build 17, stable build 47 and no remaining test package.

### Beta 4 emulator checks

2026-12-27 · Private 1.1.0-beta.4 · build 17 · 26,546,818 bytes · SHA-256 `ae085260e069787d75a5f665be87a6ecbc95020eaa6e54a5e6877f705cfd88cb`.

- Installed the private viewer in two 1920 × 1080 API 36 Android TV emulators. Both installed packages matched that hash. All 555 unpacked entries matched the independent check build.
- The desktop harness passed 61,155 scenarios, assertions and transitions. The same text rules flagged 40 source locations in 21 files on build 16 and zero on build 17. This counts literal call sites. The scan cannot classify every sentence assembled at runtime. The historical replay reused the existing 2,331 queries, 802 media probes and 1,790 team checks. [Known gaps](IDENTITY_QA.md) remain, including six unavailable queries.
- [Reproduction steps](EMULATOR_QA.md) cover the 18:55 home screen with a 19:30 kickoff, plus NBA steals. The four bilingual light and dark home renders include the static focus outline. At 1080p, the high-contrast gap to the records was 24 px in Chinese and 25 px in English. The gap to the lower rail heading was 30 and 32 px respectively. The home action center moved from y=610 to y=644 in manual mode. Auto already used y=644.
- The full season dialog shrank from 718 to 658 design pixels. The grid still holds five rows of four choices. Every sport, ranking type and season was checked in both languages, including the latest option. The matrix covered 640 season choices across 29 competitions and 2,420 combinations per language. Remote checks covered canceling on page two, the earliest steals season, the award list and offline retry. Actual panel scaling, decoding and live feed switching remain hardware checks.
- The 40 standard remote routes passed with 1,418 key events. The live table walk used another 910 key events to inspect 89 queries, 621 pages and 4,264 rows. The 2027 Asian Cup and 2028 European qualifiers had no current goals or assists rows. Both previous editions opened. The offline table replay found 2,095 populated, 230 empty and six unavailable queries. Draws, crest sheets, network loss and recovery also passed. The host lost two early reports. Both passed on repeat runs with the same viewer. A separate connection timeout occurred while copying the final remote screenshots after the emulator had reported success. All remaining frames were retrieved from the same test folder and checked against the emulator files.

### Beta 3 TV checks

2026-12-27 · Private 1.1.0-beta.3 · build 16. The physical TV upgraded from build 13 through build 15 to build 16. The installed viewer file is 26,550,914 bytes. The TV and dedicated emulator both returned SHA-256 `698b10c24efbbd9e39e9c86073a441f97dd734d6ef1a5423cab3868f377fcfcf`. The stable installation remained on 1.0.1 (47).

- The first TV run completed 21 routes and 225 state checks on build 15. Window inspection still found the white Liverpool crest disappearing over Salah’s portrait. The old position fails the new desktop regression. Build 16 keeps the badge and portrait separate on the profile, match player panel, comparison, in-form card and Game Center preview. Desktop checks passed 50,695 scenarios, assertions and navigation transitions. A second build produced the same bytes inside all 555 ZIP entries.
- On Android TV API 36, the build 16 checks covered fixtures, the two April 2016 match headers, crest rendering, the interaction matrix, offline recovery, historical tables and draws. The eight online routes covered Home, Discover, James, Salah, Find, Picks, Compare and Blocks. The matrix recorded 12,544 directions, 1,076 clicks and 127 secondary actions. The historical replay counted 119,288 rows on 16,451 populated pages. Its inputs include 230 empty and six unavailable results.
- On the Android 14 TV, the system declined instrumentation of the viewer and did not provide a usable system screenshot. A temporary isolated installation used the same primary DEX and 549 byte-identical asset and resource files, with a separate test entry point, package identity and storage. It read only its own window. The two April 2016 game selections came from an archive. The TV fetched the game details online.
- The first build 16 pass reported 22 routes, 546 inputs and 231 state checks with zero failures. Eight directional inputs used the TV remote channel. Other inputs went through the foreground Activity. Six round trips across the four tabs recorded 188 frames at 1920 × 1080 and 60 Hz. Android FrameMetrics reported a median of 9.81 ms, p95 of 16.63 ms and maximum of 30.24 ms. Physical button latency, panel processing, live stream startup and sustained playback were outside this run.

A capture interruption left incomplete per-route logs for Compare, score protection, European scorers and second divisions. All four passed a separate run, together with the player honours timeline and grouping route. Counting each route once gives **23 routes, 579 inputs and 243 state checks**. The temporary apps were removed. The TV confirmed build 16 and the unchanged stable package after cleanup. The viewer received a launch request and directional keys. The final panel image was unavailable.

### 1.1.0-beta.3 local checks

The private APK uses code 15 and is 26,550,914 bytes. Its SHA-256 is `8e9714b85a13ec8eec5e9d97a58743063c2ddcc9aadf03b80d21218d0f05c3bc`. The SDK harness passed 50,455 offline checks and verified the signature. The [identity and language inventory](IDENTITY_QA.md) covers 152,296 references. The paired team labels, size profiles, team directory and provider image evidence passed the recorded checks. The source archive excludes provider responses and private artwork.

Two API 36 Android TV emulators at 1920 × 1080 installed the signed Beta. The four 2016 playoff teams were drawn in both themes and after switching back. The crest gallery checked 3,374 season/theme resolutions and rendered 1,808 slots. The NBA blocks leaderboard was checked in English for per-game and cumulative figures. Both score headers returned to the same dark-theme pixels. Every one of the 1,808 image regions contained foreground pixels. The original dark-on-dark and light-on-light variants need their paired theme resources, including the in-game white treatment for the Juventus wordmark.

The Android matrix decoded 537 drawables, traversed 640 season options including Latest, recorded 12,544 direction inputs, exercised 1,076 virtual clicks and 127 secondary actions, and opened and returned from 1,484 champion profiles. The historical replay recorded 16,451 populated pages and 119,288 rows. The cached draws, simulated outage and recovery, and both app languages passed. Before the final run the fixtures exposed an incorrect flag assumption for local score-only matches and a club-only test for national flags. The NBA cumulative rebound route now checks the player ID and the accented name.

The offline checks now run automatically before building. In a separate negative test they rejected duplicate keys, an empty name, mismatched club and country scope, an unreviewed team, overlapping artwork, an unverified URL, a changed action and a misaligned bilingual list. A rebuild with the new preflight had identical content in all 555 ZIP entries. Local ZIP timestamps changed. The APK retained here is the signed file used by both emulators.

All 15 emulator groups passed on this APK. Its SHA-256 matched the installed base package on each emulator. The final smoke test checked the launcher, About, update isolation and Back. The online walk issued 89 current queries across 621 pages with 4,264 rows. The four empty responses covered goals and assists for the 2027 Asian Cup and 2028 European qualifiers. These counts are separate from the frozen historical archive. No physical television or public release was changed.

### 1.1.0-beta.2 local checks

The signed private Beta uses code 14 and is 25,842,825 bytes. Its SHA-256 is `89013516934a4afd3489ffd0e1fa31cd5401dc52d44caec41d2a0ec237df3f02`. Signing schemes v1, v2 and v3 verified. Both dedicated Android TV emulators reported that exact APK digest. A separate build from the 506-file source archive passed 39,840 desktop checks. Its 515 uncompressed entries all matched the installed package. The two containers have independent signatures and timestamps. [Emulator results and limits](EMULATOR_QA.md) cover navigation, the team column, season aliases and scoreboards. This build has no public tag or stable update.

### 1.1.0-beta.1 local checks

The local TV build uses version code 13 under `tv.sportdeck.live.beta` and a separate signing certificate. It is 25,419,806 bytes with SHA-256 `f77a2b1489fd6f253d0f8f0bdf0be67b58e18a3c3d649cd762de3553d7e26815`. The external artwork stays private. Both sets of 35,433 desktop checks passed and all 503 decoded package entries matched after rebuilding from the source archive. A second dedicated emulator installed 0.16.0-beta.12 and upgraded to this build. The main emulator retained stable 1.0.1. See the [66-item plan](BETA_110.md) and [emulator results](EMULATOR_QA.md) for the procedures, data limitations and timing samples. No physical TV was used.

The 1.0.1 stable update check timed out on a direct emulator connection in this environment. A temporary local proxy returned a verified up-to-date response. The signed manifest and both package routes also passed an independent check. The proxy was removed after the test. Beta never uses that release channel for app updates.

### Beta 11

2026-12-26 to 2026-12-27 · SportDeck 0.16.0-beta.11 (11) · local Beta. The signed TV APK is 23,093,908 bytes with SHA-256 `9a45098965388269d5ed5461804a0d3e6a50c8e1599a2e915ef2f3ee3d584665`.

- Desktop check passed 27,223 assertions and transitions. A separate audit replayed 102 downloaded second-division tables through the archive and team directory. All title IDs matched the first-place club and all 2,145 team-season entries had localized names.
- On the Android TV emulator, the installed APK matched the signed file. All 23,628 fixture checks and the 197-key hold, awards and Championship routes passed. The matrix covered 446 drawable decodes, 29 competitions, 597 season choices including Latest, 1,947 season and metric queries, 12,493 directional inputs, 1,065 virtual clicks, 112 clicks in 25 secondary views and 1,484 champion profile round trips. Outage and recovery passed.
- The TV package list confirmed Beta 11 alongside stable 0.15.0 (45). The isolated test app used the viewer DEX and the same 458 assets and resource files. Four remote directions and 350 in-app key events completed five routes with zero failures. The first video scan reached no live selection in its 36 steps and was skipped. A later Premier League selection exercised playback. The test package was removed and both viewer versions were checked again.
- At 1080p and 60 Hz, two 30-press top-bar runs at 88 ms intervals had p95 times of 36.09 and 27.44 ms. Maxima were 58.88 and 41.39 ms. Respectively 6/101 and 1/120 frames exceeded 33.3 ms. Neither run had a frame over 100 ms. The two NBA lists had 0/781 over 33.3 ms. Both tab samples preceded playback. The high load immediately after video in Beta 10 still needs a like-for-like comparison.
- There were 8.83 seconds from the live candidate to the play key, including discovery, a test screenshot and focus movement. The 1080p first frame arrived 1,134 ms after the play key. Over the next 19 sample intervals the clock advanced 15,200 ms in 15,222 ms. Score overlay, panel, pause, resume and manual switch worked. Switching to 720p took 1,796 ms. After the initial 9.6 seconds the media clock advanced 60,000 ms in 60,014 ms. These samples cannot establish continuous rendering or audio sync across all sources.
- Back restored the same match. Restoring the Watch action took 9,168 ms after return, longer than the 5,716 ms in Beta 10. The 60-second offer had expired during playback. Revalidating an offer is separate from the score refresh and the first-frame delay. Both discovery and post-video tab performance remain hardware follow-ups. No live content was recorded.

### Beta 10

2026-12-26 · SportDeck 0.16.0-beta.10 (10) · local Beta. The signed TV file is 23,089,812 bytes with SHA-256 `09163ff2cf2043be8d5056f3543b6a762c9949aac39911c9584f8e151f74524e`.

- Desktop check passed 27,222 assertions and transitions. The award audit loads all 348 indexed editions, validates the recipient and link counts, checks shared awards, a cancelled All-Star Game and roster mismatches. The network browse probe found 80 populated tables, four empty categories and two complete historical games. All five new competitions returned standings, goals and assists. Their current standings contained 24, 22, 18, 20 and 18 teams in English, Spanish, German, Italian and French order.
- The emulator verified an in-place Beta 9 upgrade. Final targeted remote run passed 247 key events in five routes. The earlier NBA and UCL archive checks reached both the trophy history and multi-year brackets. The Championship scenario initially stopped one Up short of the season control. The controls matrix originally expected the title list before entering it. Both tests now navigate through the awards page. The matrix passed 1,947 season and metric queries, 12,493 directional checks, 1,065 virtual clicks, 25 secondary screens and 1,484 champion profile round trips across 29 competitions. Network outage and recovery passed.
- The physical TV reported Beta 10 and stable 0.15.0 separately. A disposable process reused the original viewer DEX and all 458 assets and resource files. Four remote directions plus 373 in-app key events passed all seven routes. Verified the historical 2011/12 Bobcats and 2015/16 Leicester squads, the individual award and lineup filters and the Championship table. No live video was captured.
- The Premier League feed reported a first 720p frame after 620 ms. Its clock jumped from 0 to 12,688 ms within 802 ms. From then on it advanced 8,600 ms in 8,812 ms. The score strip, panel, pause, resume and switch worked. After the 1,840 ms switch, the second 720p clock advanced from 10,559 to 70,599 ms in 60,015 ms. Returning to the same match restored Watch after 5,716 ms. A media clock cannot confirm perceived frame continuity or audio sync.
- The two 30-press tab sequences produced very different results. The first, immediately after video, had 189/208 frames above 33.3 ms with p95 39.69 ms. The repeat had 1/204 with p95 22.97 ms. The two NBA scrolls had no frames over 33.3 ms in 784 samples. Follow up both the post-video load and the initial media clock jump.

### Beta 9

2026-12-26 · SportDeck 0.16.0-beta.9 (9) · private Beta package. [Regression checklist and commands](EMULATOR_QA.md). The desktop and emulator checks below preceded the [separate hardware run](#beta-9-on-the-physical-tv).

- **Build and upgrade** — Upgraded Beta 8 in place. Reinstalled the final signed Beta 9 after the Copa América fix. The installed base APK matched the 23,061,140-byte build. SHA-256 `9342816e94b0f19adae44f92cf911e605378a9f774ebf024984d0e8343fdaa7d`. Home actions, About, Beta update isolation and Back passed. All 458 files under assets and drawable paths matched Beta 8. The viewer APK contained no emulator test classes, response snapshots or test fixtures.
- **Desktop** — 16,349 offline assertions and transitions. A second run from the unpacked source archive passed all 16,349 checks and produced a local 1,058,065-byte APK without the private assets. Network probes checked 69 default categories, 14 historical samples, 16 NBA checks, profiles, match analysis, cup draws and 30 classics. One classic summary timed out on the first run. Repeating that game confirmed the score and both player lines.
- **Android local matrix** — 12,856 Android fixture assertions in 11 groups. 446 packaged drawings decoded. 485 competition/season choices including Latest produced 1,611 metric and basis combinations. A walk with seed 20261226 covered all 12 application keys and 10 page kinds in 12,493 inputs. It visited 14 of the 25 Studio views. Separate fixtures exercised all 25 in both languages and simulated 112 additional actions. The other accessibility scenarios exercised 886 controls across 59 starting states. All 1,382 champion rows opened the expected team and returned to the selected row.
- **Activity** — Before the TV run, 14 workflows passed with 508 key events and 62 screenshots, including the Copa América route. The expanded suite passed all 16 workflows with 665 key down events and 65 emulator screenshots, including held keys and the Charlotte Bobcats profile. The totals are separate runs. An earlier run lost the instrumentation connection and showed unavailable standings in the directory flow. It is excluded from these totals. Checked all 30 distinct Discover picks, five detail tabs, all 16 About pages, the team directory, combined player filters, following, Center and archived brackets. Checked NBA 2021/22 rebounds, including Rudy Gobert at 14.7 per game and Nikola Jokic at 1,019 total. Returning from the empty EURO qualifying categories preserved the metric and year. OK from the 2023 Club World Cup empty group table opened its bracket. Back restored 2023 and switching to the right loaded the goals table.
- **Latest tables** — Used the installed Activity to request all 74 categories, including the five NBA totals. The walk read 536 pages and observed 3,662 rows. Asian Cup 2027 and EURO qualifying 2028 both returned empty goals and assists. The test checks identities on the rows. It does not visit every player profile.
- **History** — Captured 1,537 distinct historical league, edition and metric combinations and replayed the responses with Android JSON in the installed app. The 1,321 populated results had 77,643 rows in 10,829 normal pages. Normal dark Chinese and large light English variants preserved row counts, focus and table bounds. All 418 historical NBA queries returned rows. The 153 empty football queries included 19 Club World Cup standings, 67 goals and 67 assists. The app rejected 57 football leaderboards with unverifiable years and three with the wrong year. Three queries returned HTTP 404. The 63 unavailable results were tested for retry. Counts and state transitions do not independently establish the correctness of every statistic.
- **Draws** — Desktop and Android used the same snapshot to check 43 NBA postseasons (1984–2026, 3,412 games and 682 series or play-in ties), 24 Champions League seasons (2002/03–2025/26) and the 2021 Copa América (28 games, eight knockout ties and Argentina as champion). The 4,678 football fixtures include qualifying and group play. The checks use the app's championship catalog, with extra count, advancement and game checks for NBA series.
- **Delayed competition** — A missing season on the 2021 Copa América standings led to a provider entry labelled 2021 with key 2020. The 2021 calendar scoreboard contained 28 games with that same identifier. Using the 2020 key restored both groups, the goals table and assists. Added round-trip checks for all 461 explicit competition and season choices.
- **Window checks** — During the Beta 9 work, used the system keyboard for NBA 2012 search. Checked Home, Data and Settings in 1280 × 720 with system animations disabled, then restored 1920 × 1080 and the previous animation setting. MainActivity key events, ADB key events and offscreen shared rendering are counted separately. Artwork may still be loading when screenshots are taken.
- **Playback** — During the Beta 8 baseline the secure player reported active 1920 × 1080 and 1280 × 720 sources for Aston Villa against Leeds. Checked source selection, pause and resume, the score panel and Back via Android accessibility state. No video capture, long playback, audio timing, TV decoder or physical remote measurements.
- **Recovery** — The test process interrupted connections to the fixture provider. Verified the home error, local classics, a failed standings load without stale rows and a successful retry for the same league. The emulator retained other connectivity. Real network loss and reconnection on a TV remain open.

#### Beta 9 on the physical TV

2026-12-26 · TCL Q9L Pro · user-requested installation and testing

- **Installed package** — The TV reported Beta 7 (7) before the transfer. The signed Beta 7 and Beta 9 APKs had the same signer. The TV downloaded the Beta 9 file identified above and reported `tv.sportdeck.live.beta` 0.16.0-beta.9 (9) after installation. Stable `tv.sportdeck.live` stayed at 0.15.0 (45). The hash above identifies the file served to the TV. The TV package query reports the installed version only.
- **Observation** — A launch request was sent for Beta 9. Wireless debugging was unavailable and the system screenshot endpoint refused the connection. No device debugging settings were changed. Package version checks alone cannot establish which control is focused or whether prior viewer settings survived.
- **Separate measurement package** — SportDeck Live Test used the signed viewer's original `classes.dex` and identical contents for all 458 files under `assets/` and `res/`. A second DEX drove only this process and observed its own windows. The application ID, signing key, manifest, preferences and caches were separate. Only the score app window was copied. No player images or stream addresses were recorded. The local receiver stopped after testing. The TV reported the temporary package removed and both viewer versions unchanged.
- **Input** — On Android 14 at 1920 × 1080, 60 Hz, four TCL network remote commands moved Home → navigation → Games → Home → content. Each step was confirmed from the foreground Activity. A further 720 Android key down events, including repeats, went to the app's Activity. Physical button travel, the handheld remote's repeat rate, panel latency, overscan and viewing distance were outside this test.
- **Completed run** — 17 routes passed with 210 explicit assertions and waits. There were 65 distinct non-player screenshot files. Checked the three home layouts, five detail tabs, schedule and date controls, 30 distinct classics, team and player profiles and filters, following, Center, 16 About pages, English light and Chinese dark rendering and a settings round trip through Activity recreation. Some network images were still loading at capture time.
- **History** — Checked NBA 2005/06 and 2006/07, Champions League 2014/15 and 2015/16, 2021 Copa América and 2023 Club World Cup flows. The 2011/12 directory and team profile showed Charlotte Bobcats and the historical crest. The 2021/22 NBA rebound leaders were Rudy Gobert at 14.7 per game and Nikola Jokic at 1,019 total.
- **Playback** — Tottenham Hotspur v AFC Bournemouth offered four sources. The first frame callback was observed about 1.03 s after OK on a 1920 × 1080 feed. The score strip appeared, the side panel opened and closed, OK paused and Media Play/Pause resumed playback. The change to a 1280 × 720 feed took about 1.47 s. Playback position advanced at each of 13 five-second samples after switching. The first feed's position advanced only 779 ms in the first 5.5 s after the rendering callback. A short startup stall cannot be ruled out. These state samples do not verify decoded frame cadence, audio output or sync. Back restored the same fixture. At 4.5 s the scores were stale and the action was Details while the feed was unavailable. The next fresh score was visible later. Automatic refocus after refresh was not observed on this TV.
- **Test corrections** — The first TV attempt required the old window to retain focus for key release even after launching or finishing the player. It stopped early and is excluded. The corrected TV script permits the original Activity to lose focus after key down and checks the destination before sending another command. The final run attaches the frame observer only while the window is resumed. The first emulator rehearsal also advanced past live games during refresh. The corrected probe waits for the selected live match and counts missing offers separately.

Android FrameMetrics total duration on the TV during repeated key sequences is shown below. Each run covered three trips across all six tabs and four ten-row round trips on the NBA standings. The down events were requested 88 ms apart on tabs and 68 ms apart on rows. Screenshot capture was outside each timed window. Neither run reported dropped metric notifications.

| Sequence | Frames | Median | p95 | Maximum | Over 33.3 ms | Over 50 ms |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Tabs 1 | 209 | 20.21 ms | 28.16 ms | 58.42 ms | 6 | 2 |
| Tabs 2 | 203 | 10.79 ms | 26.60 ms | 41.92 ms | 4 | 0 |
| Standings 1 | 391 | 10.68 ms | 18.05 ms | 32.54 ms | 0 | 0 |
| Standings 2 | 389 | 10.56 ms | 16.83 ms | 20.89 ms | 0 | 0 |

The installed Beta 9 on the dedicated emulator also passed the targeted Home, hold, Bobcats and Rebounds routes (220 key down events). The desktop harness again passed 16,349 checks. Neither the test code nor the test observations changed the installed viewer APK. An earlier test expected row 11 on page one. The screenshot showed an eight-row first page and the correct third row on page two. The corrected check verifies the absolute position and the team ID after scrolling back.

A separate emulator follow-up used the installed viewer for the same live match. After more than 80 seconds in the player, the MainActivity accessibility tree showed Details selected without a Watch action at the three-second sample after Back. The seven-second sample showed Watch selected again with no intervening key events. This checks focus restoration on the emulator only.

### Beta 8

2026-12-26 · SportDeck 0.16.0-beta.8 (8) · private Android TV emulator build only. The physical TV was left on its last verified Beta 7 installation and stable 0.15.0.

- **Desktop** — The SDK harness passed 15,397 checks in nine groups, including 293 logo checks. Cases include warm theme changes, the Hornets/Bobcats boundary, missing local resources, a failed dark drawable and invalid references. The source-only APK also built without the private library.
- **Package** — The private APK is 23,057,044 bytes. SHA-256 `17c981c7fed170dec710a043edb728cc3b70f173318bafd287ce5c459e62e59a`. APK signatures v1 through v3 and alignment passed. Its signing certificate matches Beta 7. The emulator reported version code 8 after an in-place install. Its installed base APK matched the local digest. All 379 previous crest resources, bundled fonts and names are byte-identical between signed APKs.
- **Artwork** — 62 new NBA dark designs cover 618 team-seasons. Five more cover football. Nine NBA dark files come from the league CDN. For the other 58, comparisons found identical Android paths and transforms for 55 palettes and unchanged alpha channels for three PNGs. These are display adaptations. Historical fidelity of each source and every palette is unverified.
- **Android resources** — A temporary instrumentation package inspected all 2,492 drawable keys. The 2,046 aliases resolved to their expected source designs. All 446 base and alternate resources rendered to a transparent canvas at 128 pixels with nonempty foreground and no solid four-corner matte. All 260 Android vectors were within 4.9% mean absolute premultiplied channel error on occupied pixels against the corresponding SVG reference. The comparison measures rendering accuracy. The temporary package was then removed.
- **Remote control** — Compared the 1995/96 Warriors, the 2011/12 Eastern Conference table, Charlotte, Chicago, Golden State and Miami profiles, the 2016/17 Clippers and Magic, and the 2023/24 Jazz with the previous build. Back returned from Miami's profile to the selected row.
- **Theme changes** — With the Bulls selected in the 2011/12 directory, changed dark → light → dark in the same process. The selection remained on Chicago. All 42,624 pixels in the 222 × 192 profile badge area matched Beta 7 in light mode and matched the first Beta 8 dark view after switching back. Both themes were checked with reduced motion. Physical panel brightness and remote input latency remain unmeasured.

### Beta 7

On 2026-12-26 a separate local Beta 7 build targeted the Android TV emulator. No public package or update metadata changed.

- **Physical TV** — On 2026-12-26, T-Cast verified Beta 6 (6) and stable 0.15.0 (45) before the requested installation. After verifying the local APK digest and matching signer, we upgraded the Beta in place and requested launch. A separate TV query confirmed 0.16.0-beta.7 (7) alongside unchanged 0.15.0 (45). The foreground screen and physical TV rendering were not independently verified.

- **Package** — The private 0.16.0-beta.7 APK is 21,875,051 bytes. SHA-256 `5e4a420dd2ee3547c69c7b8b463c2596e7043152e30db69227e1d559fcdec142`. Signatures v1, v2 and v3 passed. The signer matches Beta 6. Verified version code 7, `tv.sportdeck.live.beta`, the TV launcher and the installed APK digest on the dedicated API 36 emulator.
- **Resource rendering** — A temporary test package loaded the installed application's drawables on that emulator, without access to its private data. All 1,869 names and alias targets resolved. All 379 distinct images rendered with visible content and no opaque square corners at 128 pixels. Each of 197 native vectors was compared against a separate SVG render. None exceeded the 4.9% mean absolute channel difference threshold over non-empty pixels. This check cannot establish the historical authenticity of the source drawing or measure physical TV performance.
- **Desktop** — All nine offline suites passed 15,252 checks including the complete 1983/84–2025/26 NBA playoff crest index, ambiguous subtitles, alias boundaries, league-scoped identity, persisted seasons and a dark Juventus wordmark. An independent source-only SDK build without the media directory passed at 1,053,969 bytes.
- **Artwork** — Verified 187 NBA vector sources for 1,677 team-seasons. The complete private library contains 197 Android vectors, 24 transparent SVG renders, 158 PNGs and 1,490 season aliases. The index contains hashes and URLs only. A separate network check decoded 634 distinct ESPN club files (200 from the UEFA sample, 434 from the other directories). Four had opaque square backgrounds. Three UEFA images and ten matched TheSportsDB images replace opaque or small sources. Five small originals were retained where a larger image had a conflicting design. The sample still uses online artwork for 197 other Champions League club IDs.
- **Archive replay** — The production parser read 4,694 Champions League fixtures (2002/03 through 2025/26). The 346 unique provider IDs all had Chinese labels and usable crest references. All 368 main knockout ties, including the new knockout play-offs, mapped both participants to local artwork. This counts 71 different club IDs. Qualifiers and group tables can still need a connection. The older 2002/03 format first has knockout ties at the quarter-finals.
- **Team names** — Checked 1,488 distinct IDs in the combined ESPN football sample, including team directories for 23 competitions, historical squads and tournament scoreboards. No missing Chinese labels in the sample after adding 927 catalog rows covering names and placeholder entries. A translation may be a transliteration. This check does not establish that every local convention is correct.
- **Reproduction** — In the Beta 6 emulator the three Manchester City ties in the 2015/16 draw all showed MNC. The adjacent Kyiv, Malmö and qualifying-round labels were in English. The 2025/26 round crest loaded in the same emulator, so an intermittent failure in that edition remains unconfirmed.
- **Remote control** — On the final signed Beta 7 build, entered the 2015/16 table, opened the draw and inspected the three eagle marks. Opened the two legs against Dynamo Kyiv, then used Back to return to the same tie. The 2025/26 draw showed the round badge. Separate runs in this Beta cycle checked Chinese and English, reduced motion, light and dark backgrounds and the 2011/12 Bobcats profile. This is emulator evidence only.

### Beta 6

On 2026-12-26 the local 0.16.0-beta.6 APK (1,025,297 bytes) passed v1, v2 and v3 signature checks. SHA-256 was `18e6be4c111418b3e9510f6b1dd10dcc372bdac18bc1157b77acc5432d9f78e0`. The SDK harness keeps source filenames and omits Java line tables for the Beta APK to stay below 1 MiB. Offline tests retain line numbers. The stable build is unchanged.

- **Desktop** — 13,215 scenarios, assertions and remote transitions across nine suites. Coverage includes a player absent from the rankings, two-team stints, late roster responses, unavailable editions, historical headers that exclude later profile teams, 49-team pagination, accent folding, combinations of initial and position, large type, both themes and languages, focus restoration and outline removal.
- **Provider samples** — All 20 Premier League rosters returned 618 distinct players at the time of the check. Sample reads also included 30 current NBA teams, 124 FA Cup teams, 48 World Cup teams, 19 Lakers players and 36 Arsenal players in 2011/12. NBA participant pages yielded 222 players for 1989/90, 440 for 1998/99, 458 for 2006/07, 478 for 2011/12 and 582 for 2025/26. These are source counts and can omit records.
- **Historical crests** — Validated 1,643 team-season mappings and the content digests of 171 distinct PNGs against temporary local samples. The 211 original mapped crest samples retained transparent corners. A preliminary Java network sample encountered 21 timeouts among 57 requests, mostly at one host. Three matching marks moved to verified ESPN URLs. The final targeted probe passed 13 of 13 including the Bobcats, Nets, SuperSonics, Grizzlies and those three replacements. This is no guarantee of availability for other marks or locations.
- **Android TV emulator** — Verified the signed Beta 6 file against the installed APK on the dedicated API 36 emulator. Checked the player and team paths, profile return, season selection, position and surname filters, English large type, both themes, 2011/12 Charlotte and New Jersey, and 2007/08 Seattle. The smoke test passed Home actions, About, update isolation and Back.
- **Physical TV** — On 2026-12-26, T-Cast reported Beta 5 (5) and stable 0.15.0 (45). The local Beta 6 digest matched the tested APK and its signer matched Beta 5. After the in-place upgrade and launch request, a separate TV package query confirmed 0.16.0-beta.6 (6) and stable 0.15.0 (45). Foreground display and the on-device APK hash could not be verified over ADB. No playback measurement or public release.

### Beta 5

On 2026-12-26 the local 0.16.0-beta.5 APK (1,037,585 bytes) passed v1, v2 and v3 signature checks. SHA-256 was `ca0a97eb546e002f43c60990689bdf35bad11f224b32bce5f7c0d89dcc2e845b`. All five local Beta builds have the same signer.

- **Desktop** — 12,461 scenarios, assertions and remote transitions in nine suites. The Data toolbar cases cover 24 competitions in both languages and themes, including large text, non-overlapping controls, missing groups after refresh, group row positions for accessibility, season labels and expanding the second conference. Other checks cover offline retry, long names, visible portraits, totals and Back.
- **Android TV emulator** — Installed on the dedicated 1920 × 1080 API 36 emulator with Beta 4 data retained. Verified the installed APK hash. Checked the 2011/12 NBA standings, East and West, the Bulls profile and return, per-game and total player scoring, full-screen list, playoffs and champion selection. Checked English dark large-text columns, Premier League standings and scorers, FA Cup, World Cup groups, European World Cup qualifying, About and Beta update isolation. The Android accessibility tree exposed eight clickable team rows in order with the same bounds as the table. No public channel change.
- **Physical TV** — On 2026-12-26, T-Cast reported Beta 1 (1) and stable 0.15.0 (45) before the in-place upgrade. A separate package query after the launch request confirmed 0.16.0-beta.5 (5) and stable 0.15.0 (45). The local APK and signing identity were verified before delivery. Foreground display and the on-device file hash were not independently verified.

### Beta 4

On 2026-12-26 the local 0.16.0-beta.4 APK (1,037,585 bytes) passed v1, v2 and v3 signature checks. SHA-256 was `63edf5fb6148182330906fa171cdbbfff7c7a89e2831d77c11fc70aa4fcf84c6`. All four local Beta packages have the same signer.

- **Desktop** — 9,012 scenarios, assertions and remote transitions, including 138 logo checks. Synthetic cases cover white details behind a diagonal boundary, dithered white backgrounds, edge blending, an edge-to-edge design, transparent input, unrelated assets, both backgrounds and bounded allocations.
- **Historical NBA images** — Of 217 locally sampled season PNGs, 211 matched the allowed team and year rules. All 211 had opaque input and transparent exterior corners after decoding. Both light and dark desktop sheets were reviewed. Six filenames outside the mapping were excluded. This sample does not cover every team-season. See [source and processing limits](SOURCES.md#historical-teams).
- **Android TV** — Installed over Beta 3 on the dedicated 1920 × 1080 API 36 emulator without clearing storage. The APK hash matched. Checked the Bobcats profile and selected row in both themes, Back to the same team, the 2007 playoff draw and scoring leaders, and Seattle in English with large text. Home, About, update isolation and Back passed. The physical television was unchanged.

### Beta 3

On 2026-12-26 the local APK (1,037,585 bytes) passed v1, v2 and v3 signature checks. SHA-256 was `a47fde05a35eae3504f00982632746bd1d2f058c82d00789b79e578e6ca4bc63`.

- **Desktop** — 8,996 scenarios, assertions and remote transitions across nine suites. Cases include leader eligibility, distinct ordering of averages and totals, trades, missing portraits, historical round formats, score-only records, search, stale responses, date boundaries and return navigation.
- **NBA playoff archives** — The cached season sweep in Shanghai and Los Angeles time zones covered 43 editions from 1983/84 to 2025/26. It checked 3,412 games including play-ins, series outcomes, links and champions. For 1984–2015 all 2,456 games matched the reference by date, home and away IDs and score after corrections. The 2007 playoffs contained 79 games, 15 series and 14 links. A desktop pass over 2,272 draw layouts reported no clipping or overlaps. See [sources](SOURCES.md#early-nba-playoffs).
- **Online and archived samples** — 16 NBA leader queries and 14 historical ranking checks passed. Of 69 current categories, 65 returned records. Two past matches returned team and player statistics. Extra samples covered ten tournament draws, five NBA players across 96 season records and team scoring in five seasons. These are samples of available data. Early Champions League coverage remains incomplete.
- **Android TV** — On the dedicated 1920 × 1080 API 36 emulator the installed APK matched the hash above. Home, About, the isolated update screen and Back passed. The 2006/07 ranking showed eight player portraits on the first page in Chinese. Kobe Bryant showed 31.6 points per game, 2,430 season points and 33,643 career points. The English dark large-text run showed six rows and preserved the selected season when switching totals. Other Beta 3 checks included the 1989/90 rankings, 2011/12 team scoring and Bobcats profile, playoffs in 1984, 2001 and 2007 and the 1968 European Championship.
- **Television** — At the time of the Beta 3 checks the television had Beta 1 alongside stable 0.15.0. Beta 3 has only been tested on the emulator. No Beta 3 hardware measurements or public update are available.

### Beta 2

On 2026-12-26 the signed Beta 2 APK (1,008,913 bytes) passed v1, v2 and v3 signature checks. Its SHA-256 was `5b1d0394e6bc880c26b73e3ea44754a83d5eecfa5fa9ac33fa63b25fd3ae4a5e`.

- **Desktop** — 8,528 scenarios, assertions and remote transitions across nine suites. Coverage includes local date boundaries, stale responses, rank ties and group boundaries, accessible labels, image fallbacks, saved identities, reduced motion, Back and focus restoration. Separate bracket checks exercised 832 cached layouts and 14 rendered samples.
- **Online** — 14 historical ranking queries passed. Of 69 current categories, 65 returned records and four were empty. The week of 14–20 December 2026 in Asia/Shanghai returned 11 Premier League and 51 NBA games. One result from each sport returned team and player statistics. The NBA queries for 23 June 2025 and January 2025 returned one and 231 games respectively. Other probes checked 30 classic games, 60 player performances and draws from ten tournament editions.
- **Team history** — 165 distinct NBA badge URLs returned PNGs across 89 team records for seasons ending in 1998, 2012 and 2024 and 79 indexed champion seasons. The app decoder was sampled separately on 13 images. These are availability and decoding checks. They do not establish the historical accuracy of every badge. See [identity rules and gaps](SOURCES.md#historical-teams).
- **Android TV** — On the dedicated 1920 × 1080 API 36 emulator, the installed Beta 2 APK matched the SHA-256 above. Home, About, the isolated update screen and Back passed. Remote checks also covered a week with final and upcoming games, a date search, match detail and return, the 2011/12 East standings, teams, Bobcats profile and row restoration, player leaders, champions and playoffs. The English dark large-text run included Seattle in 2007/08. The Chinese run used the light theme and reduced motion.
- **Television** — Beta 1 was installed at the user's request alongside stable 0.15.0. Beta 2 has only been installed on the emulator. There are no Beta 2 hardware performance figures.

For Beta 1, a short launch, keyboard, search, game detail and playoff trace had 50 frames marked janky out of 86 by Android, with p50 19 ms and p95 77 ms. This was a mixed, cold-start emulator sample without a baseline. The release files and installation records below describe the public release.

## Release files

Release links target `1.1.2`.

[1.1.2 release](../../../releases/tag/v1.1.2) · Checksums refer to the named APK and source ZIP. The ZIP includes the Gradle wrapper.

| File | Verification |
| --- | --- |
| [SportDeck-1.1.2.apk](../../../releases/download/v1.1.2/SportDeck-1.1.2.apk) · 54,607,369 bytes | [SHA-256](../../../releases/download/v1.1.2/SportDeck-1.1.2.apk.sha256) |
| [SportDeck-1.1.2-source.zip](../../../releases/download/v1.1.2/SportDeck-1.1.2-source.zip) | [SHA-256](../../../releases/download/v1.1.2/SportDeck-1.1.2-source.zip.sha256) · generated from the tag |

```sh
sha256sum -c SportDeck-1.1.2.apk.sha256
sha256sum -c SportDeck-1.1.2-source.zip.sha256
apksigner verify --print-certs SportDeck-1.1.2.apk
```

In PowerShell, use `Get-FileHash .\SportDeck-1.1.2.apk -Algorithm SHA256`.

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

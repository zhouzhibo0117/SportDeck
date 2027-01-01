# Android TV regression checklist

Use a dedicated Android TV emulator. Keep one input driver per AVD. Record the installed APK hash, version, resolution, language, theme, text size, animation settings and data timestamp. Save the first failure and screenshots in a separate directory for each build and route. See [verification records](VERIFICATION.md), the [remote guide](REMOTE.md) and [seven identity checks](IDENTITY_QA.md).

## Game and navigation motion

For 1.2.2, first verify an upgrade from 1.2.1. Check the saved language, motion preferences and follows before starting the replays. Run the following groups with the same verified app and instrumentation packages on an isolated 1920 × 1080 Android TV AVD. Supply a separate screen folder for each run.

- `micro` exercises the score flip, tie, lead change, correction, buzzer, shot chart, period selection and ranking rows. Check that the equals sign and arrow replace the dash. At 06 the added attempt must resolve at its real coordinates. No extra summary may cover the court. Inspect 54 and 55 at integer and half-game gaps, W33 and L20. Count at most six steps plus a break on a long streak. Verify zero motion in the reduced sample, light English rows and Back.
- `video-cues` samples the live overlays, detail and player sheets, score protection, signal changes and retry. Its frame callback is controlled by the replay. Pair this with `native-player` and `player-panels` for playback and remote interaction. Confirm live timing separately against a broadcast.
- On `Pedri` and `PedriZh`, confirm club and national team focus and Back. If the live summary has no metrics, verify the raw response for that athlete and club before exercising the empty layout. Inspect the separate five-column replay from the 2026/27 profile capture. Keep the two results separate from current season evidence.
- Run `fixtures`, `matrix` and the remote routes. Check focus retention across rapid direction changes, theme changes and return from a detail screen. Verify missing data and avoid substituting a guessed event. Reserve decoder switching, HDMI and physical remote timing for hardware runs.

When revisiting a game with a stopped clock, check that an old and-one does not play again. In the basic NBA player table, compare a points/assists double-double with a triple-double and a row with missing steals or blocks.

## 1.2.1 · Team logos and live game stats

Run `tools/emulator_smoke.py --check-update` on the previous and current builds in both languages. The animation switch adds one row in 1.2.1. Navigate by the visible labels, verify the installed version in Overview and return to Home without changing the switch. After publication, expect the previous version to offer the new release and the current version to show *Up to date*. Record any *Latest version unconfirmed* response separately and retry.

Run [team logo animations](#team-logo-animations) and [live player panels](#live-player-panels) against the same installed APK. Check an upgrade from 1.2.0 for saved follows, layout and score protection. Verify the new animation switch starts enabled and respects reduced motion.

## Team logo animations

- Use the same installed APK hash throughout. On a TV emulator with PixelCopy window support (API 26+), run `crest-replay` with screen capture. It uses the real hardware-accelerated activity and controlled in-memory scores. Check Dallas against Houston, the scoring side, Back from details, the championship, Charlotte and Miami, Arsenal against Manchester City, the team profile, following, reduced motion and the independent switch. Keep frame timestamps with each crop.
- Run `crest-motion` on the complete pack. Inspect the saved contact sheets for both themes. Each entry shows original, focus and small focus/score comparisons. All 487 current marks must resolve by sport, team ID and variant. The software canvas checks five phases for each of three variants and compares both endpoints against the original. Treat this separately from window sampling.
- On the remote settings route, preview Off then confirm, read back the saved value and re-enable. Repeat rapid focus moves, a protected or delayed score, a correction, kickoff, an aggregate tie, a historical edition and a missing image. Check the selected ranking team column as well as search, Discover, Following and multiview.
- Inspect the jaw and neck of the Dallas horse, the wing roots of the Charlotte hornet and the rocket exhaust at both sizes. Check the original proportions, mask seams, text clearance and return to rest.

## 1.2.0 · Live breaks and update channels

- Reproduce the simultaneous Pelicans–Lakers and Thunder–Heat games with a `第二节完` listing. Keep the board live, match both sides and verify the feed. Repeat from match details and the companion list. Include a football first-half break, a tied fourth quarter, a final score, an interruption and a duplicate listing.
- Send a remote input before waiting on a particular home match. An untouched spotlight can select another game on refresh. Record playback as covered only after first frame, advancing time, both panels and Back. Record local video separately.
- Open the settings update shortcut on each package. Beta stays isolated. Stable starts a check without downloading or installing automatically. Verify the actual package and its SHA-256 again after an upgrade.

## 1.2.0 Beta 3 · C10

- Open the scoring log from the turning points for fixture `401910132`. Compare Denver at Q1 11:06, 10:45 and both 10:16 free throws. Check the same clock position, weight, size and colour with the first, middle and last rows focused. Move down through both free throws, cross the page boundary and return with Back.
- Open the newest-first list. Step from the two Q4 33.1 plays to Q4 39.3. The preview clock and final score must stay in place. Check the period and clutch filters, both themes, both languages and larger text.
- Exercise long names, missing scorers, overtime with fractional seconds and score corrections. A correction interrupts the group and must never display +0. Keep the complete timestamp visible.

## 1.2.0 Beta 2 review

Keep [the 11 review IDs](BETA.md) with the before and after images. Use the same fixture and record any language or theme change. Recheck the installed package before each segment. Repeat incomplete segments even if the device appeared to progress. Never combine captures from different builds in the after column.

- **A01**. Compare both languages and themes with a visible score, a protected score and the expanded delay controls. On a cold cache, verify all 29 competition keys against the correct themed assets. Compare the packaged file list to the previous Beta and confirm the 70 prize resources are present.
- **B03, B04 and B08**. Check active rotation, pause and resume. Confirm the progress bar advances without a numeric countdown. Compare empty and populated dates, weekday offsets, starred dates and counts over 99. Observe two different spinner phases and the static reduced-motion variant. Test local results with a remote search pending, a live filter with no matches, offline recovery and a true empty list.
- **C08–C11**. Compare chart colours in both themes and with missing, identical and very dark kit colours. Check NBA away-first and football home-first ordering against the header and actual possession pixels. Verify one pair of zone headings, shot outcomes and the square focus cue. Step through scoring streaks across team, period and page boundaries. Retain independent selection of each score.
- **C15**. Sample the lower-right note at entry, during fade and after dismissal. Verify the formulas open with OK after the hint clears. Repeat with stale data and reduced motion.
- **F02 and F04**. Exercise first and last rows of five-card standings projections and seven-card results, long English names, aggregate and penalty labels, large text, selected-row bounds, spoken labels and Back.

## 1.2.0 Beta 1 review

Use the [69 items](BETA.md) as a route index. For this preview, set both `SPORTDECK_CRESTS` and `SPORTDECK_BETA_PRIZES` to the verified packs before building. The `crests` suite expects all 70 prize resources. Retain each installer digest alongside its own screenshots. Repeat the following on the final build.

- **Video and multiview** · In `player-panels`, open the four-feed picker with Q⑤ and M⑥. Rebind to 14 feeds, scroll to M13, change sides, check both edges, text layout and current feed. Inspect the score strip before and after delay adjustment. Run `native-player` with the silent clip. Check filled, empty and swapped slots, director pause and Back.
- **Dates and replay** · Check months beginning Sunday and Monday, February in a leap year, full month, unloaded dates and week boundaries. Add two and then three completed matches, try an ineligible live game, and enable spoiler protection. Check the timeline, preview, temporary standings, focus names and one-minute steps.
- **Match detail** · Reverse home and away. Inspect the advancing team, penalty misses, an untaken attempt, substitutions and cards. Compare no attempts with no makes, missing positions, identical clocks, plus/minus signs, first lineup, empty rotation and partial opponent history.
- **Search and following** · Send Left 32 ms after entering Find, before any screenshot delay. Require an unchanged destination and selection, no header focus or reversal and an exact final outline. Repeat at All competitions. Check shortcuts versus results, no match, failed request and recovery. Mark a classic watched and undo. Check competition and round scopes, hidden scores, player filters, alerts over the bottom row and Back.
- **Stats and profiles** · Include mixed groups, the last page of a conference, large type, a transferred player with splits, unknown IDs, missing portrait, a partial comparison and a title with no opponent data. Check both languages and themes with reduced motion.
- **Settings** · Inspect network states, independent cache limits and rule reset with and without changes. Match the in-app changelog to `python3 tools/harness.py notes`. Exercise LAN countdown only with test data in the renderer. Verify Beta has no install permission.

## Running the suites

Follow [development setup](DEVELOPMENT.md#android-tv-emulator) for SDK, JSON dependencies and signing. Start a dedicated API 29+ Android TV AVD, preferably API 36. Set `ANDROID_SERIAL` to that emulator, `APK` to the signed build matching the checkout and `QA` to a fresh private output directory. Keep signing files, caches, screenshots, responses and test packages outside the source tree. Never point the emulator scripts at a household TV.

```sh
python3 tools/harness.py check
adb -s "$ANDROID_SERIAL" install -r "$APK"
python3 tools/emulator_smoke.py --serial "$ANDROID_SERIAL" --screens "$QA/smoke"
python3 tools/emulator_suite.py --build "$QA/test.apk"
for group in fixtures matrix outage remote tables
do
  python3 tools/emulator_suite.py --serial "$ANDROID_SERIAL" --run "$QA/test.apk" \
    --suite "$group" --screens "$QA/$group" || exit 1
done
```

Use the same signing key for the test APK and target app. The scripts check the emulator, Leanback and the configured package and version. For Beta-specific checks use the private build with bundled crests. For Windows adb from WSL, pass a wrapper with `--adb` and add `--windows-adb` for path conversion. On normal exit the tests restore viewer preferences and remove the test APK. Network caches and runtime counters may change.

If the host connection drops, mark the route incomplete. Wait for instrumentation to exit, inspect preferences and remove only the temporary `tv.sportdeck.emulator` package if necessary. Repeat the interrupted group. Preserve both attempts, including query parameters and the first timeout screenshot.

| Suite | Evidence and pass criteria |
| --- | --- |
| `fixtures` | Replay match, archive and playback failures inside Android. Require an assertion in every group and no exceptions. |
| `matrix` | Enumerate seasons, metrics, champions and assets. Check seeded navigation, virtual clicks, identity, clipping, focus and profile returns. |
| `outage` | Interrupt competition requests in the test process. Check offline classics, stale rows, retry messaging and reload of the same competition after recovery. |
| [`player-panels`](#live-player-panels) | Inspect composited pixels and overlay text on a solid test frame in a regular window. |
| [`native-player`](#live-player-panels) | Decode the local test clip in the protected player and verify layout, playback and key events without capturing the screen. |
| `remote` | Send Android KeyEvents to the Activity. Verify selected objects on the main thread, page, metric, dialog contents, accessible labels and return positions. |
| `tables` | Browse each current competition and metric, including NBA totals. Verify every page and linked row. Record empty tables separately. |
| `history` | Compare desktop and Android query results. Render each page in Chinese/dark/normal and English/light/large. Check counts, selection, pagination and retry. |
| `draws` | Rebuild brackets from matching snapshots. Check NBA match and series counts, progression and champions, Champions League editions, finals and winners, and all 28 matches of the postponed 2021 Copa América. |

Append `--route` to `--suite remote` for a case-sensitive, comma-separated subset. Omit the filter for all standard routes. Run each of `Speed`, `SpeedLess`, `Handoff` and `HandoffLess` alone with its exact filter. These two groups cover the original [1.1.0 scenarios](BETA.md#viewer-beta). Run newer routes below separately for targeted checks.

```text
--suite remote --route home,settings,games,discover,directory,hold,following,center,Evening,Playback,Compact,Search,Picks,Demo,Compare
--suite remote --route Early,ArchiveGoals,ClubTitles,PlayerTitles,Night,Vintage,Joint,MatchPreview,Bobcats,awards,second,roster,James,Salah,Legends,Divisions,NBA,UCL,Asian,EURO,Rebounds,CWC,Copa
```

## Interface regression

Run `fixtures` and `editions` first. For `editions`, build instrumentation with [archive snapshots](#archive-replay) covering April 2016 draws and 2026/27 NBA steals. Compare both languages and themes, normal and large text and reduced motion. Only one control should have focus. Selected tabs retain a short underline. Check the first and settled frames, held keys, immediate activation and Back. Record original system animation scales before disabling them and restore and verify them after testing. See [preview results](VERIFICATION.md#113-private-builds).

### Navigation and recovery

1. **Search** — Run `SearchButton,Shortcuts,Focus`. From the main game press Up, then Left through Filter, Layout and the magnifying glass. Check a single focus ring, no caption or up arrow, and the left boundary. Select opens Search. Back returns to the icon, then Games. On Following, Layout and Filter disappear and Search stays beside the logo. Compare its Android bounds across tabs. On the English light schedule with reduced motion, inspect the accessible name and activate the node. Return through Layout and Filter to Games with the schedule intact. Compare `search-following`, `search-button`, `search-open` and `search-schedule-en`. Repeat with system animations off. Run `home,Compact,settings` for controls and help.
2. **Games** — From the main game press Up to Games. Verify that no shortcut row appears below it. Press Up for Search, Back, Down for Schedule, Up for Games and Select to reopen the main game. Move through the four tabs to the center button without opening a page in transit. In Search, inspect the first and settled frames of the competition grid. Check independent count text and a single active row with 1, 6, 12, 23, 24, 25, 29, 30, 31, 42 and 60 icons.
3. **Following** — Run `EmptyFollowing,following,center` and repeat `EmptyFollowing` with system animations off. From the main game press Up and Right three times. One Select opens Search on an empty list. Back restores the tab. Activate the accessible search action directly and check return focus. Use `InterestScenarios` in both languages. With follows but no matching games, open management. With games, enter the original list. Down still reaches shortcuts. Recheck the match count after midnight or feed updates.
4. **Rosters** — Run `Search,settings` and the `outage` suite. Check jersey filters, English rankings, offline feedback and manual retry. Cover interruption, retry limits, team changes and current NBA fallback in `SquadScenarios`. Keep the team visible and roster empty on failure. Select the player column after recovery and verify each team ID. Historical rosters must never fall back to current players.
5. **Focus** — In `Focus`, traverse Games to Settings and back. Verify a centered ring 12 design pixels wider and taller than its control. Open Settings mid-traversal, repeat between first and last rows, return to the gear and reverse direction before immediately opening the main game. Inspect `bar-settings`, `bar-games`, `bar-about` and `bar-home` for residual outlines. Repeat with system animations disabled.

### Comparisons and charts

- Run `Pair,PairLarge,Compare`. On the 2011/12 NBA scoring list, check the two Right steps from a name and one from a team cell. Enter comparison, press Back and verify the original team cell. Select the first player, open the full list, change pages and wait ten seconds. The name, second-player prompt and focused announcement must persist.
- Return to the team column and verify both names before comparing with Kevin Durant. Clear Durant while focused on Kobe Bryant. Stay on Bryant's row. Collapsed filters retain season and average/total mode. Back reopens the filter. Select two players, verify the prompt clears, open a season profile and return to the same row. Check Left in both text sizes.
- Activate the comparison entry through the Android accessibility tree. Verify names, rank, mode, row after paging, clear target and Back. The 2011/12 comparison exposes raw scoring averages 28.0 and 27.9, a 0.1 point difference, 2.6 rebound difference and 1.1 assist difference in the opposite direction. Log nodes, focus events, synthesis and audible TalkBack checks separately.
- On the 2021 Premier League scoring list, check source notes and the comparison button in both languages and list sizes. Move between names and teams. Keep headings clear and the accessibility bounds aligned. Replay historical tables including other notes and empty states.
- Compare `design-*-lead`, `shots` and `filter`. The NBA away team appears left. Match both line colours to the corresponding team labels and switch at zero. Check the counts for made shots (dots) and misses (crosses) after each filter change. Empty filters clear the legend. Both teams made 43 shots and Atlanta attempted eight more than Denver. Suppress full-game conclusions for filtered, late or inconsistent stats. Check comparison columns and the football `possession` bar.
- Inspect `baseline`, `goal`, `correction`, `close` and `stale`. Check net clearance, correction visibility at two seconds and expiry. Use `extra`, `overtime`, `pens` and `protected` for extra time, overtime, shootouts and hidden scores. Compare `transition` tab markers at 0, 90 and 180 ms. Repeat shortcuts and comparisons with system animations off.

### Motion and venue images

- Run `Speed`, `SpeedLess` and `Speed` with system animations off separately. Collect at least three runs per mode. Record opening game, effective animation state, lost callbacks, key dispatch and total frame p95. Each run has six round trips of five inputs per direction, 68 ms apart. Verify all landings, final focus and immediate Select. Compare median run p95 by mode and list frames over 16.67 ms. Dispatch excludes display latency.
- Record `Handoff`, `HandoffLess` and `Handoff` with system animations off in separate runs. Stop on Data, second-row Following actions and Settings. Reverse direction and select immediately. Deliver a late photo for the same game. Only the background fades in normal mode. The other modes switch immediately. Inspect foreground footage for residual offsets and outlines.
- Run `--suite arenas --screens "$QA/arenas"`. Check the 08:30 Toronto fixture with the illustration first, then the real arena in Chinese/dark and English/light on the main game and in the center. Simulate Q4 at 02:14, away 105 and home 103. Check rotation, court texture and both stands. Times and scores are synthetic. Run `Chase` for Houston at Golden State. On a 1920 × 1080 AVD verify a 1920 × 816 bitmap and drawing layer in `chase-dark` and `chase-light`.
- Use separate instrumentation builds. The normal build runs `--suite venue-sources` against 94 digests. A private Beta built with venue assets checks three bundled photos and fetches 91 directly, bypassing disk cache. Check credits and Back in both languages. Build the gallery with `--build "$QA/gallery.apk" --venues "$QA/originals"` using digest-named originals. Run `--suite venues --screens "$QA/venues"` on that build.
- Inspect six contact sheets left to right, top to bottom in [catalog order](../core/src/main/java/tv/sportdeck/VenuePhoto.java). Match each interior to its venue and original image. Verify decoded dimensions, court proportions, stands and panorama aspect ratios. Keep 92 full-width photos and two edge crops. Small clocks are acceptable. Avoid heavy cropping, black patches and blur. Reject wrong files and review changed originals.

### Profiles, honors and season menus

- Run `Pedri,PedriZh,Jordan,JordanZh,Hornets,HornetsZh`. Check the last national-team row against club stats and keep combined seasons separate from individual clubs. Verify thumbnails, category placeholders, expanded images and Back. Check starts, substitute appearances, goals, assists and shots separately. Use fixtures for zero to four career entries, outfield players, goalkeepers and basketball. Preserve nulls, incomplete parentheses and historical seasons.
- Run `awards,ClubTitles,PlayerTitles,Jordan,JordanZh,Salah`. Compare team and individual honors, historical and current trophies, and grouped and chronological totals. Use category icons for unavailable images and check the [award inventory](PRIZES.md). Jordan's 1984/85 Rookie of the Year route had 43 honors including six college awards. Check ten All-NBA First Team years (1987–1993, 1996–1998), nine defensive selections, scroll to 1987 and jump back to 1997. Back twice restores the starting award. Verify changed live totals against individual records.
- Test hyphens, ordinals, split years, count-only entries, reordered and duplicate payloads across three sources. Recheck NBA awards by player ID with spelling variants. Keep same-name players and team titles separate. Historical scoring leaders alone do not establish a Golden Boot.
- Open Salah from 2024/25 Premier League awards. Switch club and national team and return to the award. Check white and red Liverpool crests with opaque, transparent, pending and missing portraits. Repeat on comparisons, Discover and center previews. Use `VisualUpgradeScenarios.portraitSpacing` in both languages, sizes and themes. Compare real screenshots after automated navigation.
- In `editions` inspect `kickoff-*` for Modena vs Palermo at 18:55 before a 19:30 kickoff, records 12-3-3 and 12-5-1. Check one status line, button center y=644, favorite and playback states, rotation, reduced motion and overdue unconfirmed starts. Compare `seasons-*` at both sizes. In `Steals` press Up, Select, Right. Focus the first named season with Latest still checked. Down five times reaches page two. Back keeps the original season. Check cancellation, reselection and the 1961/62 → 1973/74 shortcut.
- Recheck 29 competitions, 611 named seasons, 29 Latest entries and 2,420 season/metric combinations per language. Verify headings, menu footer, first and last pages, accessible labels, focus coordinates, knockout links and retry.

## Live player panels

Use the [emulator setup](DEVELOPMENT.md#android-tv-emulator) and the same verified app APK for both suites. Request each suite explicitly. The `remote` route named `Playback` exercises board actions and viewing preferences. Neither that route nor `--suite all` runs these two checks.

```sh
python3 tools/emulator_suite.py --build "$QA/player.apk" --player-ffmpeg ffmpeg
python3 tools/emulator_suite.py --run "$QA/player.apk" --serial "$ANDROID_SERIAL" \
  --suite player-panels --screens "$QA/panels"
python3 tools/emulator_suite.py --run "$QA/player.apk" --serial "$ANDROID_SERIAL" \
  --suite native-player
```

**Panel images.** `player-panels` draws a solid color directly into the player’s SurfaceView on the emulator. It samples the combined image, including the video layer. Inspect the saved images at 1920 × 1080 and repeat at 1280 × 720 with a separate output folder.

1. In `en-dark-scores`, check the two 04:00 NBA fixtures with the lower card selected. Read Milwaukee at Atlanta and the Clippers at Cleveland in that order. Check both rounded left edges, both teams, tipoff time and date, and the full focus outline. The footer should offer Select and Close without a switch prompt for upcoming games. Compare Chinese and English in both themes. Dark runs animate and light runs use reduced motion.
2. Check the panel during buffering and after a 16:9 to 4:3 source change. Keep the picture proportional and its right edge left of the cards. In `*-live`, verify football home first, NBA visitor first, the score and its data timestamp. Compare the English `*-delay` and `*-empty` views for one or zero other games. Check the score strip and pause message for clipped text or interference with other controls.
3. Compare `*-feeds-left`, `*-feeds-right` and `*-feeds-list`. Inspect the last row of the 14-feed list, the scrollbar and retry text. After a failed switch the picker must remain usable. Rapid left and right docking must settle at the last requested edge.

**Current game.** Press Left from full screen. In `*-nba-stats`, check 51 and 43 rebounds. In `*-football-stats`, check 73.2% and 26.8% possession. Check the left column with NBA and football data in English and Chinese, both themes and reduced motion. Look for clipped labels on long names. Check team order with an away-first payload. Use Up and Down to switch between team stats and game details. Verify that missing stats leave useful match details and that protected scores and pending delayed data reveal no player names, figures or events. Switch games, then deliver a late response for the old game. Only the current game's details should appear.

**Player stats.** From each page, press Left again. Compare `*-players-home`, `*-players-away` and `*-players-last`. Use Up and Down to select a player and Left or Right to switch teams. Verify the selected name and numbers stay together through refreshes. Check NBA minutes, points, rebounds, assists, steals, blocks, turnovers, fouls, plus/minus and makes/attempts for field goals, three-pointers and free throws. For football check goals, assists, shots, shots on target, fouls drawn and committed, yellow and red cards, and saves. Distinguish zero from missing values (–). Back must restore the original page. A second Back must restore full screen.

**Player names.** In both languages, compare the left panel's roster, selected player and event list. LeBron James should appear as `L.James` throughout, with no space after the dot. Keep a single name intact. Use an ellipsis only if the compact name still overflows. Check that a screen reader gets the full name, even with an ellipsis.

**Native playback.** `native-player` opens the generated clip in WatchActivity. Keep `FLAG_SECURE` enabled and omit `--screens`. Record the instrumentation result, including the first failing key and surface bounds on a timeout. From full screen, open the stats panel with Left and check that playback advances. Pause and resume with OK and the Play/Pause key on both the main panel and the player page. On the main panel, test Right and Back separately to close it and restore the picture. From full screen, Right opens other games. Down selects the second game. OK on an upcoming game must keep the same game and advancing MediaPlayer. Up selects the first game and Left closes the panel. With other games open on a 16:9 display, the video surface must end at or before 70.5% of screen width. Try rapid Left, Right, Left from full screen, then close the current game panel with Back. Closing restores the full picture. Verify pause and resume, Down for the score strip, Right for delay, Up for feeds, both docking directions, Back to video and Back to Home.

Keep image evidence and decoder results separate. These emulator runs leave live feed discovery, network buffering, audio sync and physical TV composition unverified.

## Direct and LAN updates

1. Use a dedicated AVD without HTTP, global host or PAC proxy settings. Record version, installed SHA-256 and free space. Separate public network, LAN, fixture and hardware results.
2. Run [smoke checks](../tools/emulator_smoke.py) with `--direct-update`. Check proxies, public manifest and LAN receiver. Simulate rate limits, stale caches, invalid signatures and mismatched manifests. A stale manifest alone cannot establish that the installed version is current.
3. Interrupt full and delta transfers, leave, reopen and resume. Check 206 ranges, 200 restart, offset errors, stalled transfers, route changes, low storage and final SHA-256. Preserve partial files offline. Late callbacks after Back must never start installation.
4. Check LAN pairing, wrong codes, signer mismatch, reconnect, transfer confirmation, permission return and installer cancellation. Read back version and installed hash, remove forwarding and restore permissions. Production builds must reject manifests signed with temporary test keys.
5. Inspect progress, speed, ETA, long labels, focus and Back in both languages and themes with reduced motion. Private Betas cannot check stable updates or enable LAN reception. After publication check discovery and download digest from the previous stable release and current status from the new release.

## Offline crests

1. Verify the signed APK, package, version and installed SHA-256. Run [identity audit](../tools/identity_audit.py) on matching snapshots. Build [instrumentation](../tools/emulator_suite.py) with `--media "$QA/report/media.csv" --archive "$QA/rankings" --draws "$QA/draws"`.
2. On a compatible dedicated AVD record `cmd connectivity get-chain3-enabled` and `cmd connectivity get-package-networking-enabled <package>`. If initially disabled and allowed, run `cmd connectivity set-package-networking-enabled false <package>` then `cmd connectivity set-chain3-enabled true` and confirm deny. Airplane mode may leave virtual Ethernet active. Always restore and verify both original settings, including after failures.
3. Run `--suite offline-crests`. Verify failed connectivity, clear image and logo caches, replay Leonard's two Clippers entries and Manchester City in the 2015/16 Champions League. Compare crest pixels before and after loading in both languages and themes with reduced motion and Back. Detect unexpected network traffic. Open bundled Discover matches in the Activity. Offline fixtures establish image selection and drawing only.
4. Resolve each season key and dark URL. Check decoding, transparency and placeholders at two sizes. Run `crests` and `editions` for the 2006/07 Hornets and 2016 playoff headers `400874342` and `400874357`. Switch dark → light → dark. Inspect Hornets letter openings, arms, wings and shoes, Houston lettering, Clippers counters and Portland outlines. Compare large and small images and LA venue names. Header fixtures exclude the detail body.
5. Repeat `Hornets,HornetsZh` on the signed release with on-demand media. Wait for actual decoding. A key, team ID or placeholder is insufficient. Keep private bundle results separate.

## Release checklist

- [ ] Verify first install on a blank AVD, same-signer upgrade, downgrade rejection, installed hash, cold start and resume. Confirm `tv.sportdeck.live.beta` stays separate from stable. Check favorites, layout, language, theme and update channels.
- [ ] Move, select, cancel, return and reopen controls. Inspect focus, selection, labels, icons and announcements. Exercise first and last rows, page edges, rapid input and repeat Select. Return to the same object, year and row. For holds, reuse down time, increase repeat counts and release once. Ten steps from row one with eight rows per page lands on page two, row three.
- [ ] Run `home,games,hold,Evening,Compact`. Exercise all three layouts, pause/resume rotation, automatic switching, multiview editing, pin, swap, remove, clear filters, undo, empty board and saved favorites. Verify dates across midnight, week, month, year and leap day. Test daily and monthly views, competition filters, partial retries and delayed callbacks. Keep history and replay isolated from live data.
- [ ] Check both sports across scheduled, live, halftime, final, postponed, canceled, overtime, shootouts and two-leg matches. Inspect all five detail tabs, lineups, substitutions, comparisons, stats, leads and shot maps. Cover away-first data, event ID collisions across competitions, ties, red cards, missing coordinates and incomplete events. Verify [Newcastle vs Manchester City](https://www.espn.com/soccer/lineups/_/gameId/401878732) has 11 unique players per side in 4-1-4-1 and 4-2-3-1. Toggle names, open Nico González and return. Use roster fallback for unreliable positions.
- [ ] Run `discover,MatchPreview,center`. Cycle through 30 unique classics, channel keys, refresh, sport filters, related games and recent highlights. Verify team and player cards, follows, score protection and accessible labels. Open every center tool. Keep raw stage slugs out of both languages. Name queries stay in Search and date queries open Games.
- [ ] Run `directory,Search,Bobcats,roster`. Combine surname, position and jersey filters including zero and duplicates. Test no match, more, retry, keyboard cancellation, Chinese competitions, English names, dates, ambiguous names and historical aliases. Verify sport, team and player IDs. Check Kemba Walker in 2011/12 Charlotte and Jamie Vardy in 2015/16 Leicester.
- [ ] Run `Early,ArchiveGoals,Night,Vintage,Joint,Rebounds,Blocks,Compare`. Check 1946/47, three divisions in 1949/50, Chamberlain's 50.4 average and 4,029 total in 1961/62, 1973/74 and 1983/84. Leave untracked stats empty. Switch all five NBA metrics between averages and raw totals while retaining player ID and year. Check Timberwolves in Blocks at both sizes. Check Messi's 14 goals in 2011/12 and the three and six tied World Cup assist leaders in 1990 and 1998.
- [ ] Run `NBA,UCL,Asian,EURO,CWC,Copa`. Check seeds, series, wins, qualification, two legs, finals, champions, incomplete brackets and retry. Cover NBA 1984, 2006, 2007, 2020, 2021 and latest complete season, Champions League 2015/16 and both formats, 2023 Asian Cup, empty EURO qualifying, 2007 and 2023 Club World Cups and 2021 Copa América with 2020 source ID. Check standings, brackets, goals and assists.
- [ ] Run `awards,second,James,Salah,Legends,Divisions,ClubTitles,PlayerTitles`. Check five second divisions, Leeds in 2024/25, 2023/24 Boston and Nikola Jokić, six Chicago championships, James's separate Cleveland spells, Hamer and Salva. Verify club links, independent paging, staff and local-only records. Keep championship-only seasons free of empty award categories.
- [ ] Run `following,Picks,Demo,center`. Test management, feed, read state, paging, expiry, undo, unfollow, summaries, preferences and replay with two to four games. Play, pause, reset, seek and exit. Verify reminders inside the app.
- [ ] Run `settings,Compact`. Test languages, system and explicit themes, all three effects levels, disabled animations, sizes, caches, live rules and every About page. Check cancellation for clearing, reset, install and update. Use disposable environments for destructive tests.
- [ ] Run `Playback` and `outage`. Cover absent, pending, available and failed sources. Check timeouts, stale cache, cross-page callbacks and recovery. Distinguish empty results, unverified years and network errors. Check hidden scores in details, charts, alerts, history, side games and announcements. Scores embedded in video remain visible.
- [ ] Run [`player-panels` and `native-player`](#live-player-panels) separately. Check both card edges on the synthetic frame and verify the video returns to full screen after rapid input on the secure player.
- [ ] Cross-check Chinese and English, dark and light, normal and large text and reduced motion. Capture 720p and 1080p samples of long names, missing portraits, old crests, first and last pages and repeated theme switches. Check clipping, spacing, focus, contrast and wrong-season cache hits before and after loading.

## Historical coverage

The 2026-12-27 snapshot counted competition × end year × metric, separating NBA totals and averages. Another 473 queries for 43 early NBA seasons extended 1,858 originals. The ranking replay returned 119,289 rows across 16,451 pages. The [identity baseline](IDENTITY_QA.md#frozen-baseline-and-gaps) reports its own row count.

| Original group | Queries | With records | Inapplicable | Unverified |
| --- | ---: | ---: | ---: | ---: |
| Nonzero tables | 1,549 | 1,549 | 0 | 0 |
| Empty tables | 165 | 113 | 19 | 33 |
| Unavailable | 86 | 56 | 4 | 26 |
| All-zero tables | 58 | 20 | 1 | 37 |
| Added NBA seasons | 473 | 357 | 116 | 0 |
| Total | 2,331 | 2,095 | 140 | 96 |

The 140 inapplicable queries cover 19 Club World Cups without groups, five World Cups before FIFA tracked assists and 116 untracked NBA metrics. Of 96 unresolved assist tables, 90 lacked usable data, five lacked verified seasons or tables and Serie B 2011/12 returned HTTP 404. See [source rules](SOURCES.md#previous-seasons) before filling gaps.

| Unverified assist tables | End years | Count |
| --- | --- | ---: |
| Copa América | 2001, 2007 | 2 |
| Asian Cup | 2007, 2011, 2015 | 3 |
| Bundesliga | 2003–2005 | 3 |
| 2. Bundesliga | 2007–2008, 2013, 2015 | 4 |
| Club World Cup | 2005–2006, 2008, 2014 | 4 |
| Copa del Rey | 2003–2014 | 12 |
| Coppa Italia | 2003–2015 | 13 |
| Coupe de France | 2003–2015 | 13 |
| League Cup (England) | 2003 | 1 |
| FA Cup | 2005, 2009 | 2 |
| La Liga | 2003–2004 | 2 |
| Ligue 1 | 2003–2006 | 4 |
| Ligue 2 | 2007–2008, 2014–2015 | 4 |
| DFB-Pokal | 2003–2008, 2012, 2018 | 8 |
| Segunda División | 2007–2008, 2010, 2012–2017 | 9 |
| Serie A | 2003–2005 | 3 |
| Serie B | 2007–2009, 2011–2015 | 8 |
| World Cup qualifying (Europe) | 2010 | 1 |

### Archive replay

Reuse verified snapshots for routine runs. Capture fresh public responses only for a new historical review. The tool caches by URL, rate-limits requests and stops on service refusal. Resume timeouts in the same directory. Use a new directory for refreshed evidence.

```sh
python3 tools/emulator_suite.py --capture "$QA/rankings" --kind rankings > "$QA/ranking-capture.log" || exit 1
python3 tools/emulator_suite.py --capture "$QA/draws" --kind draws > "$QA/draw-capture.log" || exit 1
python3 tools/emulator_suite.py --build "$QA/replay.apk" --archive "$QA/rankings" --draws "$QA/draws"
for group in history draws
do
  python3 tools/emulator_suite.py --run "$QA/replay.apk" --serial "$ANDROID_SERIAL" --suite "$group" || exit 1
done
```

Review `RankingAudit.AT` and bracket baselines at season changes. Trace each `0` and `unavailable` in `results.tsv` by code, year and metric in `ranking-capture.log`. Zero means an empty response. Unavailable can indicate an uncertain year, missing fields or a request failure. Replay checks agreement between runtimes. Independently verify known games and players.

For disputed years compare displayed year, metadata, dates, groups and requested ID. Query both seasons if headings roll over early. Keep conflicting groups separate. Before reordering a ranking verify raw counts, appearances, eligibility, complete pagination, columns and identities. Test season selection, bracket links and retry for each empty state.

## Earlier evidence

For the original per-build logs see `docs/EMULATOR_QA.md` at [v1.1.2](../../../tree/v1.1.2) and the [verification ledger](VERIFICATION.md). Counts below describe prior builds only.

- 1.1.0 Beta 1 passed 35,433 desktop checks, 38 Activity routes and 1,364 keys. Beta 2 passed 39,840 checks, 39 routes and 1,405 keys. Its matrix covered 12,544 directional inputs, 1,076 main and 127 secondary virtual clicks, 1,484 champion returns, 497 assets and 1,687 NBA season keys. The two rebuilt APKs matched across 515 unpacked entries.
- The current-season walk covered 29 competitions, 89 queries, 621 pages and 4,264 rows. Four scorer and assist tables were empty for Asian Cup 2027 and EURO qualifying 2028. Draws covered NBA 1984–2026, Champions League 2003–2026 (4,678 games) and Copa América 2021. Keep live results separate from frozen data.
- Build 15 passed 21 TV routes before visual review caught Salah's overlapping crest. Build 16 covered 23 routes, 579 inputs and 243 state checks. Eight inputs used the TV remote channel. The others used a separate test app. Build 17 reduced internal status wording from 40 source locations in 21 files to zero.
- Earlier 0.16.0 Beta 9 emulator runs covered 16 routes, 665 keys, 1,537 historical queries and 77,643 rows. The [separate TV test](../../../blob/v1.1.2/docs/VERIFICATION.md#beta-9-on-the-physical-tv) covered 720 inputs and 210 checks. The first stream advanced just 0.78 s in 5.5 s despite a 1.03 s first frame. Continued playback needs separate measurement.

The historical 68 ms navigation runs used 60 inputs each. Times are in milliseconds. Background counts cover completed ranking tasks only. Frame counts vary with emulator load.

| Build and run | Dispatch p95 | Frame p95 | Over 16.67 ms | Lost callbacks | Tasks |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1.0.1 · 1 | 14.283 | 34.551 | 150/155 | 0 | 3 |
| 1.0.1 · 2 | 14.006 | 34.649 | 121/123 | 0 | 3 |
| 1.0.1 · 3 | 13.878 | 52.164 | 137/152 | 0 | 1 |
| 1.0.1 · 4 | 13.549 | 36.625 | 155/161 | 0 | 1 |
| Beta 1 · 1 | 5.262 | 34.278 | 62/68 | 0 | 2 |
| Beta 1 · 2 | 3.228 | 19.389 | 67/67 | 0 | 0 |
| Beta 1 · 3 | 2.377 | 19.443 | 63/64 | 0 | 2 |

## Hardware follow-up

1. Reproduce defects from the reported entry, retain a failing fixture, fix the shared cause and rerun the original, adjacent and opposite cases. Compare coverage against prior runs. Keep desktop, offscreen rendering, Activity and physical TV evidence separate. Verify the installed APK before sending input.
2. On authorized TV runs, distinguish app events, network remote and physical keys. Verify foreground focus and stop if the app loses it. Account for playback window handoff. Check overscan, viewing distance, small crests, long presses, Back, Menu, channel and playback keys. Record temporary test app differences, disable receivers, remove the temporary package and verify installed versions.
3. Check source availability, first frame, resolution, score, side games, switching, fallback, pause, resume, audio focus and return. Sample the media clock every 800 ms after startup and for 60 s after switching. Check game ID, data freshness and focus while a live button returns. Mark unavailable signals untested. Keep secure windows protected. Record player state without video or stream URLs.
4. After playback, traverse six navigation stops three times at 88 ms intervals. Repeat warm and record order. Collect visible-window frame count, median, p95, maximum, missed callbacks and frames over 33.3 ms. Exclude screenshot encoding, network waits and idle time. Separately check motion quality, audio sync, sustained playback, standby recovery, memory, heat and vendor install prompts where applicable.
5. Record build, platform, display settings, shortest key sequence, competition, event or object ID, sample time, expected and observed results, logs, fix, retest and remaining limitations in [verification](VERIFICATION.md).

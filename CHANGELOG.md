# Release history

## 1.2.2

2027-01-01 · Android TV 6.0+ · version code 55 · [Release](../../releases/tag/v1.2.2) · [Verification](docs/VERIFICATION.md#122-checks)

- Added 120 short, event-driven transitions in native game, schedule, competition, discovery and video views. Existing controls and motion preferences apply.
- Updated the NBA shot chart to mark the new attempt without a central summary. Games behind use one ball, and streaks of eight or more use three steps on each side of a break.
- Kept stopped-clock and-one cues tied to fresh score changes. Player badges account for additional double-digit categories, including triple-doubles.
- Added desktop motion checks and Android TV replays for live score changes, shot location, large standings values and video overlays.

## 1.2.1

2027-01-01 · Android TV 6.0+ · version code 54 · [Release](../../releases/tag/v1.2.1) · [Verification](docs/VERIFICATION.md#121-checks)

- **Live game panel** · Press Left during full-screen video to see team stats and game details while playback continues. Right still opens other games. Both panels respect score protection and the selected delay.
- **Player stats** · Press Left again for NBA or football player stats. Use Up and Down to pick a player and Left and Right to switch teams. Back restores the previous page. The panel uses short names such as `L.James` and keeps full names for screen readers.
- **Team logo animations** · Current crests for all 30 NBA teams and 457 football clubs animate once on game cards, match details, team profiles, Discover, search, Following and selected ranking rows. The independent switch in Settings defaults to on.
- **Live moments** · Added cues for kickoff, scoring, following, wins, progression and confirmed titles. Delays, score protection, replay, stale data and corrections suppress live celebrations.
- **Historical artwork** · Preserved previous seasons when selecting the current UEFA badges for Jablonec and Iberia 1999.
- **Data and compatibility** · When play starts, the live panel discards pregame season averages and requests current game stats. The crest and trophy caches use lookups supported on Android 6.0.

## 1.2.0

2027-01-01 · Android TV 6.0+ · version code 53 · [Release](../../releases/tag/v1.2.0) · [Verification](docs/VERIFICATION.md#120-checks)

- **Live feed availability** · Recognise basketball quarter breaks and football half-time when the provider marks a period complete. A live match and a verified feed are still required.
- **Live TV** · The score strip shows the competition and team crests. Feed IDs line up beside commentary languages and measured resolutions. Auto Director shows switch progress. Multiview previews both slots before a swap.
- **Games and search** · Calendar dates show game counts and followed games. Search separates shortcuts from results. Discover lets you undo a watched mark. Temporary follows show scope and expiry.
- **Match analysis** · Charts use team colours and distinguish shot outcomes with symbols. Scoring lists align clocks and group consecutive scores. Each free throw remains selectable. Score corrections interrupt a run.
- **Standings and profiles** · Qualification projections group fixtures. Knockout results fit on one line. Rankings identify visible groups. Player comparisons show differences by stat, and players who moved teams can have both full-season and per-team figures.
- **Settings and feedback** · Loading, empty lists and failed requests have distinct states. Check cache usage by category, see the pairing code countdown for a LAN update and read the current highlights in About.

## 1.2.0-beta.3

Private preview · version code 31 · [Scoring times](docs/BETA.md)

- Both scoring lists align clocks in one column. The clock and final score in the preview stay in place as you step through consecutive free throws.
- Score corrections have their own label and interrupt a scoring run.

## 1.2.0-beta.2

Private preview · version code 30 · [Review changes](docs/BETA.md)

- The live score strip includes competition marks for all 29 competitions. Automatic switching uses its progress bar, and calendar counts have their own corner badges.
- Active requests have a loading indicator that respects reduced motion. Empty lists and failed requests stay still.
- Two-team charts use team colours with contrast adjustments. Shot charts group column headers, shot results use distinct symbols and colours, and scoring lists repeat identity only at group boundaries.
- Metric explanations fade from the bottom right. Press OK to reopen the full definitions.
- Qualification projections show five fixtures per page. Knockout results put both teams and the score on one line.

## 1.2.0-beta.1

Private preview · version code 29 · [Implementation and verification](docs/BETA.md)

- Live video shows team crests, a separate delay adjustment row and aligned feed identifiers. Multiview shows destination slots. Parallel replays hide scoring cues for protected games.
- The date picker follows weekdays. Search separates shortcuts from results. Following shows the scope of temporary selections and the type of each alert.
- Match analysis highlights qualification, substitutions, shots, scoring runs and lineups. Rankings label visible groups. Profiles distinguish full seasons, team splits and award years.
- Settings show cache limits, service states and the effects of rule changes. In-app highlights and the notes command use the same bilingual text. The stable update channel stays disabled in the Beta.

## 1.1.4

2027-01-01 · Android TV 6.0+ · version code 52 · [Release](../../releases/tag/v1.1.4) · [Verification](docs/VERIFICATION.md#114-checks)

- **Live video** · Fixed clipping along the left edge of the other games panel. The video keeps its aspect ratio beside the cards, even when the feed changes resolution.
- **Other games** · Cards show both teams and their crests, with the score or start time between them. Upcoming games keep their start time when score delay is on. The panel offers a switch only for eligible live games.
- **Playback controls** · Kept the scrollbar inside the feed list when switching sides. The three-second score strip fades in place. Pause and buffering messages stay clear of the cards, and closing the panel while paused restores the pause timer.

## 1.1.3

2027-01-01 · Android TV 6.0+ · version code 51 · [Release](../../releases/tag/v1.1.3) · [Verification](docs/VERIFICATION.md#113-checks)

- **Navigation** · Search stays beside the logo. From Games, Left moves through Filter, Layout and Search. Up opens Search directly. Back returns to the original control and preserves the selected schedule row.
- **Following** · On an empty list, one press of OK opens Find or Manage follows. The on-screen action has its own accessibility target.
- **Focus and motion** · An outline marks remote focus while a tint marks the active tab. Holding a direction moves the outline without redrawing each page. Games drops the extra hint row. The SportDeck slash marks tab changes and key game moments. Score corrections stay visible for 2.5 seconds.
- **Venue photos** · Preserved the full width of 92 of 94 photographs and removed the extra downscaling and team colour overlay. Chase Center uses a 3,840-pixel-wide image. Supported devices fade in late photos when motion is enabled. Missing or changed photos fall back to an illustration.
- **Player comparisons** · Rankings show how many Right presses reach the comparison menu. The first pick remains visible across pages and appears in both Compare and Clear. Back restores filters. Differences require matching competitions, seasons and statistical measures.
- **Charts** · Team colours follow scoreboard order. Shot charts distinguish makes and misses, update counts after filtering and explain ties in baskets made when shot attempts differ. Delayed scores show their last update time.
- **Profiles** · Historical NBA portraits use a closer crop. Player profiles separate season totals from career rows and preserve space for missing portraits and award images.
- **Network recovery** · Rankings, directories and rosters retry a dropped request once. If the current NBA directory fails to load, the local catalog keeps all 30 teams selectable. Retrying a roster preserves the selected team.

## 1.1.2

2026-12-28 · Android TV 6.0+ · version code 50 · [Release](../../releases/tag/v1.1.2) · [Update guide](docs/APP_UPDATES.md) · [Verification](../../blob/v1.1.2/docs/VERIFICATION.md#112-checks)

- Install the full APK once to upgrade to 1.1.2. Later releases can reuse unchanged files with a matching delta. The updater falls back to the full APK when needed.
- Pause and resume downloads, see transfer speed and time remaining, and switch routes automatically. Press Right in Updates & feedback to receive a signed APK over the LAN.
- Fixed a premature cancellation when returning to SportDeck during Android package verification. The separate Beta keeps its manual install flow.

## 1.1.1

2026-12-27 · Android TV 6.0+ · version code 49 · [Release](../../releases/tag/v1.1.1) · [Offline checks](../../blob/v1.1.2/docs/VERIFICATION.md#111-checks)

- The signed app now includes reviewed NBA and football crests. Both Clippers designs in Kawhi Leonard’s team history and the 2015/16 Manchester City crest load offline, even with an empty image cache.
- The app selects artwork by team, period and theme. Missing designs retain placeholders. Uncached profiles and portraits still need a connection. The APK is about 52.1 MiB.

## 1.1.0

2026-12-27 · Android TV 6.0+ · version code 48 · [Release](../../releases/tag/v1.1.0) · [Checks](../../blob/v1.1.2/docs/VERIFICATION.md#110-checks)

- **Navigation and viewing** · Added four tabs, a separate Game Center, viewing nights across midnight, hidden or delayed scores, in-player game switching and catch-up for follows.
- **Data and profiles** · Find players by shirt number, compare NBA players and explore past teammates or a career through a selected year. Revisit turning points and lineups by minute.
- **History and presentation** · Jump to award winners, browse [trophies by edition](docs/PRIZES.md) and see distinct NBA selections counted once per season. Updated historical badges, labelled stats, bilingual names and remote focus.

## 1.1.0-beta.6

2026-12-27 · Private Beta · version code 19 · [Emulator checks](../../blob/v1.1.2/docs/VERIFICATION.md#beta-6-emulator-checks)

- Separate season, starts, substitute appearances and performance figures in player profiles. Reuse the labelled columns for Discover, comparisons and recent appearances.
- Correct the 2006/07 Hornets lettering and other dated crests on light and dark backgrounds. Preserve painted white details.
- Select award art by competition, honour and season. The [edition list](docs/PRIZES.md) records the images and gaps.

## 1.1.0-beta.5

2026-12-27 · Private Beta · version code 18 · [Emulator checks](../../blob/v1.1.2/docs/VERIFICATION.md#beta-5-emulator-checks)

- Count each NBA player selection once across spelling variants, season formats and repeated responses. Michael Jordan now has one All-NBA First Team row with ten years.
- Keep defensive, rookie and All-NBA teams separate, including each tier. Apply the same counts to the timeline, grouped view, season filter and profile total.

## 1.1.0-beta.4

2026-12-27 · Private TV Beta · version code 17 · [TV checks](../../blob/v1.1.2/docs/VERIFICATION.md#beta-4-tv-checks)

- Give kickoff, status and actions their own space. Game details, Watch and Star share the same position in manual and rotating views. Keep the pending status when kickoff is overdue.
- Remove the coverage line and its empty space from the season picker. Keep the selected year, page count and Back. A missing table still offers the first available season, another ranking, the draw or a retry.
- Open an award by name and recipient count. Remove internal verification labels from team history, honours, comparison and playback. Add a bilingual check for these labels and [TV layout tests](docs/EMULATOR_QA.md).

## 1.1.0-beta.3

2026-12-27 · Private TV Beta · version code 16

- On the TV, a white Liverpool crest disappeared against the white part of a player photo in build 15. Build 16 moves the crest to the team line on profiles and keeps crests outside portraits in match details, comparisons, Discover and Game Center.
- Separate the name, short label, display code and season artwork. Use historical player names for dated records, preserve accents and compound surnames, and avoid invented three-letter placeholders.
- Fix eight Inter Milan entries and a duplicate Manchester United row in early Champions League tables. Separate Guam and Guatemala. Extend MLS history and add verified display alternatives for dark backgrounds.
- Localize tournament group names, qualification and relegation notes, basketball percentages and sport-specific season awards. Add a repeatable [identity and language audit](docs/IDENTITY_QA.md).

## 1.1.0-beta.2

2026-12-27 · Private TV Beta · version code 14

- Games combines the spotlight with the schedule. Discover, Data and Following complete the four tabs. Open Game Center next to Following for all six tools.
- Keep the outline in Find on horizontal input. Reserve a heading for the competition count. Remove duplicate coaching text and hide raw competition codes from match previews.
- Use single-line team names on leaderboards. Give the team more room without moving the player column.
- Prefer reviewed historical artwork throughout loading. Dark palettes share the same geometry at list and detail sizes. Check the Rockets and Clippers on archived April 2016 scoreboards.
- Prefer Crystal Palace, Palace and CRY at the appropriate widths. Avoid automatically displaying provider contractions such as C Palace.
- Include the Celtics design for seasons ending 1951–60. Restore the contemporary Staples Center name on earlier Los Angeles NBA scoreboards.
- See [the emulator log](docs/EMULATOR_QA.md) for results and limits. The stable update channel remains on 1.0.1.

## 1.1.0-beta.1

Local Android TV Beta · independent package · [Implementation and acceptance plan](docs/BETA.md#viewer-beta)

- Pick a viewing night, resume a game, narrow results by favorites or look up a player by team, role and shirt number.
- Hide scores, delay updates, choose a playback policy and preview other games before switching. Recaps link to the underlying plays when available.
- Compare two players, retain selections across ranking modes, browse rosters as of a season, and follow a championship through its bracket.
- Review changes since leaving, try a temporary follow, explore themed collections and open a simulated final day.
- Compare the default six tabs with four, return directly to a match and reach common actions from a match row. The [regression log](docs/EMULATOR_QA.md) lists coverage and hardware limits.

## 1.0.1

Android TV · version code 47 · 2026-12-27 · [Verification](../../blob/v1.1.2/docs/VERIFICATION.md#101-checks)

- Switch between a timeline and repeat wins on team and player Honours. Open the years behind a count. Match verified personal awards to the athlete by sport and ID.
- Extend regular-season NBA standings, totals, averages and rosters back to 1946/47. Restore 189 football leaderboards, including tied leaders. Distinguish missing data from untracked stats and knockout formats. Expand [awards](docs/CHAMPIONS.md#season-awards) to 21 competitions.
- Use single-line nicknames on NBA scorecards. Keep the full matchup on the main stage. Show eligible historical crests with verified dark variants, remove the search card's extra backing and keep the original silhouette on fallback artwork.
- Read more football formations, including Newcastle's 4-1-4-1, without losing the full-name list or player focus on return.

## 1.0.0

Android TV · version code 46 · 2026-12-27 · [Verification](../../blob/v1.1.2/docs/VERIFICATION.md#100-checks)

- Browse past, live and upcoming games on one timeline. Discover classics and related games. Explore standings, season rosters, unranked players, NBA totals, brackets and awards in Data.
- Add five second divisions. Normalize approved league artwork URLs, supply missing marks and use theme-aware team crests. Historical names and badges follow the selected edition.
- Open [football award recipients](docs/CHAMPIONS.md#season-awards) and return to the same row. Show repeat stints separately in NBA career histories. Keep club marks, names and years in their own space in both sports.
- Coalesce rapid navigation, prioritize the selected game on return from playback and ignore initial HLS timestamp discontinuities when checking for stalls.
- Retain the public application ID, signing identity and user-confirmed update path. Private Beta builds and their media packs remain separate.

## 0.16.0-beta.11

Local Android TV Beta · version code 11 · 2026-12-27 · [Verification](../../blob/v1.1.2/docs/VERIFICATION.md#beta-11)

- Allow the first stream timestamp to settle before judging sustained playback for automatic quality selection.
- Prioritize the visible game on return from playback. Keep successful refresh deadlines for other competitions on the same day and allow retries after errors or a clock change.
- Skip redundant cursor animation and background redraws while moving quickly across the top navigation.

## 0.16.0-beta.10

Local Android TV Beta · version code 10 · 2026-12-26 · [Verification](../../blob/v1.1.2/docs/VERIFICATION.md#beta-10)

- Expand the Data championship shortcut into a season award browser. Keep all champions one action away and support joint winners, lineups, verified profile links and individual award histories.
- Carry the selected year into the roster from the table, team directory and title history. Include former NBA names. Show actual regular-season participants or an explicit missing state.
- Add the second divisions in England, Spain, Germany, Italy and France with 102 historical titles, Chinese club names and season-aware directories.
- Defer speculative video comparisons until the native media clock advances. Coalesce image and data work during rapid top navigation.

## 0.16.0-beta.9

Local Android TV Beta · version code 9 · 2026-12-26 · [TV regression checklist](docs/EMULATOR_QA.md) · [Physical TV checks](../../blob/v1.1.2/docs/VERIFICATION.md#beta-9-on-the-physical-tv)

- Use the season of the populated standings groups when the provider rolls the header forward early. Reject mixed years and support a single ungrouped table.
- Map the provider’s 2020 Copa América season key to the 2021 edition in tables, team records and draws.
- Recover historical NBA rankings that arrive out of order. Check the complete page set, then calculate rankings using the existing appearance rules and exact totals.
- Offer another season directly from an empty football category. Keep retry for failed requests.
- Open the same edition's bracket from a verified Club World Cup edition without a group table.
- Run shared cases on Android TV, check accessible controls and championship links, drive the installed Beta and replay private score and ranking snapshots in a disposable test APK.
- Exercise held D-pad keys across tab and standings page boundaries. Check the 2011/12 Charlotte Bobcats identity, roster, badge year and Back in the installed Beta on the emulator.

## 0.16.0-beta.8

Local Android TV Beta · version code 8 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Add dark versions of 62 NBA and five football designs to the private pack. Nine use NBA dark SVGs. The other versions use reviewed display colours for the original season artwork.
- Keep the app's light theme, team identity and saved season unchanged. Give dark rows and profiles independent bitmap cache keys. Fall back to the ordinary season resource when a dark drawable is unavailable.

## 0.16.0-beta.7

Local Android TV Beta · version code 7 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Load season-specific NBA and football artwork locally in the private Beta. Draw fine paths at the size needed by the list or profile. Keep transparent PNGs for complex drawings. The default build retains network fallbacks.
- Restore Manchester City's eagle through 2015/16, preserve the round crest from 2016/17, and fill gaps in qualifying rounds and group tables. Handle Juventus's historical wordmark on dark backgrounds. Keep the original badge across saved items.
- Add Chinese team and bracket labels, including early European qualifiers. Keep names in Chinese when a column is narrow. Match a football subtitle without a team ID only when the full label has a unique translation.

## 0.16.0-beta.6

Local Android TV Beta · version code 6 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Add **Teams** and **Players** next to Search. Preview a squad by moving between clubs, enter a player profile with the D-pad and return to the same row. Keep the selected table and statistic. Show the selected team and position in historical player headers.
- Browse players independently of leaderboard cutoffs. Filter by surname initial and position, see team-loading progress and retry missing squads. Selected NBA seasons use recorded regular-season appearances, including documented trades.
- Prefer reviewed, season-specific high-resolution NBA marks. Use separate thumbnails for lists, retain the original season identity in saved items and remove the artificial pale outline on older artwork.

## 0.16.0-beta.5

Local Android TV Beta · version code 5 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Open Data on a browsable table. Remove the six menu tiles and the read-only first-page preview. Keep search, season and date above the available statistics.
- Show playoffs, knockouts, rounds and champions according to competition format and title coverage. Put rounds inside the draw where possible. Cups without standings retain a separate team directory.
- Select a row directly, expand the current list or switch conferences from the standings category. Keep the active season, statistic and relevant page on return. Share the visible team totals and group row positions with accessibility controls.

## 0.16.0-beta.4

Local Android TV Beta · version code 4 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Remove the exterior white background from historical NBA crests and size each crest by its visible shape. Preserve enclosed white details and keep dark lettering legible in both themes.
- Apply the same treatment to new downloads and existing cache entries. The original files, current team marks and player photos stay unchanged.

## 0.16.0-beta.3

Local Android TV Beta · version code 3 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Show player portraits on the visible ranking rows. The selected NBA year and metric follow the player into the profile.
- Switch between per-game and cumulative NBA leaders, team scoring and season records. Show the provider’s career row separately. Handle multi-team seasons and apply the eligibility rules for historical leaders.
- Restore NBA playoff stages, best-of-five opening rounds and missing or conflicting historical results. The draw picker covers the 16-team format from 1983/84.
- Search for draws directly by edition. Correct historical football stage names, competition boundaries and shootout decisions. Include the 1960–2000 European Championship finals in the local archive.

## 0.16.0-beta.2

Local Android TV Beta · version code 2 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Use one kickoff-ordered Games list for local weeks, days and months. Date searches from Data and Center use the same controls. Keep historical responses separate from live scores.
- Align team, player and champion records in lists. Keep group boundaries, tied ranks, metric labels, large text and profile return positions.
- Give dense football bracket columns more space, show six ties at a time and keep the remaining ties reachable. Separate round and series scores.
- Pair historical NBA names with season-specific marks in games, rankings and champion records. Keep former identities separate from present-day rosters. See [historical teams](docs/SOURCES.md#historical-teams) for coverage.
- Keep the existing Beta package and signing identity. Public downloads and the stable update feed stay at 0.15.0.

## 0.16.0-beta.1

Local Android TV Beta · version code 1 · 2026-12-26 · [Walkthrough](docs/BETA.md)

- Combine dates, schedules and completed games in Games. Keep live refresh and the results cache separate.
- Add Data with search, historical rankings, player categories, team and player profiles, tournament paths and a local index of champions.
- Add Discover with 30 verified football and NBA classics, shared teams and players, and dated recommendations based on recent games and leaderboard data.
- Redesign Center and the match reports around visual previews, score and period charts and focus-preserving navigation.
- Include adjacent provider days when searching a local month. Support dates before 1970 and retain the selected search result when returning from a profile.
- Install under `tv.sportdeck.live.beta`. Stable downloads and application updates stay on 0.15.0.

## [0.15.0](../../releases/tag/v0.15.0)

Android version code 45 · 2026-12-26 · [Download APK](../../releases/download/v0.15.0/SportDeck-0.15.0.apk) · [Verification](../../blob/v1.1.2/docs/VERIFICATION.md#0150-checks)

- Follow [playoff and cup brackets](docs/REMOTE.md#brackets) across 19 competitions from Rankings, Results or Match Center. Inspect every available game, leg or replay.
- Browse season results and rounds. Keep the selected matchup when returning from game details.
- Keep delayed tournaments in their original season. Restore the 2020 and 2021 NBA playoff windows and separate the two Club World Cups held in 2023. Ignore postponed duplicates and playoff metadata attached to regular-season games.
- Reuse the visible bracket labels during navigation and keep logos independent of the text cache.

## [0.14.2](../../releases/tag/v0.14.2)

Android version code 44 · 2026-12-26 · [Download APK](../../releases/download/v0.14.2/SportDeck-0.14.2.apk)

- Bring the remote, live score, match analysis and player improvements from the 0.14.0 and 0.14.1 test builds to the stable channel. See [TV verification](../../blob/v1.1.2/docs/VERIFICATION.md#0142-checks).

- Increase the logo file budget from 32 to 96 MiB and show usage alongside both limits. Existing eligible files keep their original expiry dates.
- Reuse decoded logos between list and profile views. Give them a separate reader and memory pool so large photos cannot evict them.
- Track cache sizes between writes and evict in batches. Keep the latest write if access timestamps tie.
- Reduce the work per frame during stadium transitions, fast ranking changes and photo clipping. Keep glyphs at one size during directional page slides. Reuse formatted dates and refresh deadlines, and stop the rotation timer animation when paused.

## 0.14.1 (local candidate)

Android version code 43 · 2026-12-25

- Split the two actions in the Results date menu. **View day** enters the selected day's games. **Whole week** clears the filter without jumping to the current week. It remains available on a day with no games.
- Distinguish active halves from halftime for live alerts and Auto Director. Smart rotation can hold a close football match from the 80th minute through stoppage time.
- Exercise the date menu, rapid page reversal, search result selection and smart rotation in [TV and desktop tests](../../blob/v1.1.2/docs/VERIFICATION.md#0141-checks).

## 0.14.0 (local candidate)

Android version code 42 · 2026-12-25

- Make remote targets clear during repeated presses, tab changes, returns and saves. Animate only changed digits and distinguish corrections from confirmed goals.
- Keep identity across three-game swaps, pinned tiles, close finishes, late video offers, starting lineups, added time and ordered shootouts.
- Show equal-clock NBA plays, stepwise runs, filtered shots, lineup differences and a reversible points breakdown checked against both totals.
- Follow local dates into results, keep the selected team through standings updates, trace confirmed advancement, and distinguish player milestones, missing seasons and award types.
- Add a companion score panel to the player, transfer the active marker on the first frame and preserve the current feed when preflight fails. The score strip retains its three-second lifetime.
- See [verification](../../blob/v1.1.2/docs/VERIFICATION.md#0140-checks) for device coverage.

## [0.13.2](../../releases/tag/v0.13.2)

Android version code 41 · 2026-12-20 · [Download APK](../../releases/download/v0.13.2/SportDeck-0.13.2.apk)

- Use Inter for Latin text and Barlow Condensed for scores and key figures. Chinese follows the TV’s system font.
- Fit long names across two lines and keep accents together. Use a short date when the relative day would crowd the competition name. Keep kickoff times, advancement markers and stat labels clear of adjacent text.
- Keep the search field and both actions above the keyboard on compact TV displays.
- Check the signed update against the latest stable APK. If the primary manifest is stale, try mirrors pinned to the channel commit. Show **Update syncing** while versions disagree.
- [Verify each update route](docs/APP_UPDATES.md#channel-checks) after publication and again after the shared cache interval. Report legacy Fastly issues as warnings.

## [0.13.1](../../releases/tag/v0.13.1)

Android version code 40 · 2026-12-20 · [Download APK](../../releases/download/v0.13.1/SportDeck-0.13.1.apk)

- Group games by local day. Results show a calendar badge for each date and repeat it on a new page. Week labels include both months or years when the range crosses a boundary.
- Localize dates in game cards, details, profiles, availability reports, search, service status and spoken labels. Birthdays keep the same day in every time zone.
- Keep Game Details and Star together until a verified video feed is ready. Spotlight and Auto Director share button positions with the screen reader.
- Show the installed and public version names in Settings and About. Android still uses the internal build number to compare releases.
- Add an [Android TV emulator check](docs/DEVELOPMENT.md#android-tv-emulator) for Home, About, update status and Back.

On 0.13.0, open **Settings → About SportDeck → Updates & feedback** and press **OK**. [Update guide](docs/APP_UPDATES.md)

## [0.13.0](../../releases/tag/v0.13.0)

Android version code 39 · 2026-12-20 · [Download APK](../../releases/download/v0.13.0/SportDeck-0.13.0.apk)

- Check for a stable release in **Settings → About SportDeck → Updates & feedback**. View its size and release notes before downloading.
- Cancel a check or download with Back. Android asks for confirmation before installation.
- Verify the signed manifest, package name, version, file size, SHA-256 and signing certificate. The update branch and GitHub Releases serve identical APKs.
- Refresh the English and Chinese guides with localized previews of the new controls, football formations, standings and NBA charts.

Install 0.13.0 over earlier releases using a USB drive or the TV transfer tool. Future updates are available [in the app](docs/APP_UPDATES.md).

## [0.12.1](../../releases/tag/v0.12.1)

Android version code 38 · 2026-12-20 · [Download APK](../../releases/download/v0.12.1/SportDeck-0.12.1.apk)

- Shorten Chinese and English labels, remote shortcuts and missing-data messages.
- Combine release and issue links in one project QR code.
- Request signed rules by repository ID. Resolve mirror paths at runtime.
- Check source archives for account-specific project URLs.

## 0.12.0 (local build, 2026-12-20)

Android version code 37

- Open **Settings → About SportDeck** for the installed app and Android versions, active live rules and release notes.
- Check score updates by competition, including the last good timestamp when a refresh fails.
- Add an offline remote guide, privacy and storage notes, sources, licence text and QR codes for releases and issue reports.
- Rename the manual Live TV check to distinguish rule updates from app releases.

## 0.11.4 (local build, 2026-12-20)

Android version code 36

- Remove the extra tile behind competition logos. Use the supplied dark variant on dark surfaces and the default image in light mode or after a failed download.
- Cache supported NBA and Asian Cup image URLs within the existing logo budget. Draw a theme-aware sport symbol while artwork is unavailable.
- Shorten English update labels beside the clock and keep the last update time on its own line.

## 0.11.3 (local build, 2026-12-20)

Android version code 35

- Remove automatic backing colours from team crests. In dark mode, Juventus uses the provider’s white mark when available. Light mode uses the black one.
- Centre the visible artwork and fit wide logos to the space between labels. Measure the image once during decoding.

## 0.11.2 (local build, 2026-12-20)

Android version code 34

- Switch tabs with the directional pad. Back returns to the current competition list and tab. Settings return to the control that opened them.
- Show competition shortcuts beside the relevant remote keys. Omit repeated competition names in filtered fixtures. Down moves between NBA conferences without committing a selection.
- Open linked teams from player history and return to the same row. Group multiple spells with one team while preserving gaps in the seasons.
- Give very dark and very light crests a contrasting background. Keep the original artwork intact.
- Show visitors first in NBA matchups, period totals, shot charts, box scores, replays and the live overlay. Football stays home first. Use the same Latin venue name in both languages.
- Add crests, portraits, award images and selection marks to pickers. Load six additional award images on demand and distinguish historical trophy designs.
- Merge player-specific records with provider data. The first verified entry covers Rodri. See [sources and limits](docs/CHAMPIONS.md#player-honours).

## 0.11.1 (local build, 2026-12-20)

Android version code 33

- Move the date shortcut out of the Results header. Remove duplicate bracket totals, overlapping menu symbols and competing focus rings in the NBA period selector.
- Keep the selected team or player through ranking updates. Hide group switching on a single table and clear stale selections when rows disappear.
- Add 314 Chinese team names and 62 football crest mappings. Load visible crests separately from portraits and stadiums.
- Label the team profile shortcut. Separate club and national team spells, season records and trends for football players.
- Offer earlier team seasons in batches of five. Expand the [title index](docs/CHAMPIONS.md#historical-coverage) to 1,382 records across 22 competitions. Show historical competition names where applicable.

## 0.11.0 (local build, 2026-12-20)

Android version code 32

- Keep the same game, player or action selected as results arrive. A disappearing Watch live button consumes the next confirmation. Accessibility actions have stable identities.
- Show the selected scoring play above the final score. Keep same-clock free throws separate, include stoppage goals in replay and qualify advancement from confirmed results.
- Add a calendar, competition groups, direct conference jumps, neighboring teams and six-row standings alongside the standard eight rows.
- Compare availability by team, follow starters between pitch and list, pick a period and filter located shots by verified shooter. Show season samples and distinguish personal awards from team titles.
- Let viewers rearrange a temporary wall, preview appearance, clear photos separately and check the score during video with Down.
- Cache stable court, pitch and chart layers. On Android 10 and newer, render the map in a separate half-resolution layer and keep labels at full resolution.
- Keep the current video and the picker open when a feed is still in its retry window. Show playlist verification separately from decoded resolution.

## 0.10.0 (unreleased)

Android version code 31

- Rebalanced crests, stadium contrast, live indicators and score changes. The Home filter now offers five seconds to undo a clear.
- Grouped results by local date and separated competition scrolling from page numbers. Rankings highlight the row and the active profile target.
- Added goal scores where the timeline agrees with the board, directional lineup selection, NBA period markers and a shooting view for box-score rows.
- Separated missing statistics from zeroes and limited season comparisons to matching samples. Updated profiles, awards, Game Center, wall previews and replay filters.
- Separated focus from saved choices, successful rule checks from attempts and available feeds from actual playback. Back can cancel a switch while waiting for video.
- Reused the settings panel and game backdrop, avoided restarting short transitions on repeat input and delayed city movement until focus settles. Added a [desktop benchmark](docs/DEVELOPMENT.md#checks).

## 0.9.0

Android version code 30 · 2026-12-20

- Added signed [Live TV rules](docs/LIVE_RULES.md). Channel names, priorities, listing fields, team aliases and individual CDN hosts can change between app releases.
- Added **Settings → Live TV** with a version, last check, manual refresh, automatic updates and a confirmed reset. The player keeps the same rules for the entire match session.
- A playlist returning HTTP 404 or 410 now shows **Unavailable** in the feed picker for a minute. Quality and status have their own column.
- Drew a custom SportDeck wordmark for the TV header. The compact Home mark leaves the layout and filter controls in place.

## [0.8.1](../../releases/tag/v0.8.1)

Android version code 29 · 2026-12-20 · [Download APK](../../releases/download/v0.8.1/SportDeck-0.8.1.apk)

- Restored **Watch live** for affected NBA games. SportDeck now accepts a child playlist on one additional HTTPS host when a trusted master playlist names it.
- Added numbered Chinese HD Q feeds to the picker alongside M feeds. Presenter channels and ambiguous labels remain excluded.
- Both Chinese feeds played at 720p in the [Denver vs Los Angeles playback test](../../blob/v1.1.2/docs/VERIFICATION.md#081-checks).

## [0.8.0](../../releases/tag/v0.8.0)

Android version code 28 · 2026-12-20 · [Download APK](../../releases/download/v0.8.0/SportDeck-0.8.0.apk)

First public release since 0.5.0. It includes the live player, Home filters, club maps and Game Center changes listed below.

- Live video checks the playlist and its media references before showing the play button. If the first feed is unavailable, SportDeck can check one alternative. A refusal or rate limit ends that attempt.
- The schedule reader identifies the television correctly on sites that redirect Android clients to a phone page.
- Losing audio focus pauses playback and cancels a pending switch. Press OK to resume. Leaving the game cancels outstanding playlist reads.
- Multiview reuses the current pin order without building a string on every lookup. Remote input, match cards, game analysis and animation layers now have separate owners.
- Contributors can [run one of eight offline suites](docs/DEVELOPMENT.md#checks). Release checks still run all eight. CI checks tag and download consistency.

## 0.7.3

Android version code 27 · 2026-12-20

- Removed the fixed circle from maps and content panels. The camera still pans to the selected city.
- Lower-right tips pair a symbol with a short caption. Both fade together after one second. Score refreshes and image loads leave the timer alone.
- Profile page counts, replay state and delayed statistics stay visible next to the controls they describe.

## 0.7.2

Android version code 26 · 2026-12-20

- Game Center shares Home’s scoreboard and top bar. Six shortcuts fit on one screen. The Home funnel now stands alone.
- Offline maps pan between regions and zoom in on 156 club locations. A small ring marks the city at screen center. Less Motion and Solid skip the transition.
- Crests, competition logos and flags have a dedicated 32 MiB store. Expired entries with validators can refresh without downloading the image again. Other images have a separate 32 MiB budget.
- Game Center follows late results and releases the match action when the game leaves the board.

## 0.7.1

Android version code 25 · 2026-12-20

- Choose competitions and layouts on Home. Following now opens follow management and game alerts directly. Pin a default tab from any game.
- Schedule, Results and Rankings share a grouped competition list and offline maps. Known host cities appear when a game has focus.
- Added 56 football venue photo links and illustrated stadiums for missing or loading photos.

## 0.7.0

Android version code 24 · 2026-12-20

- **Settings → Home competitions** filters Spotlight, the score strip, Multiview and Auto Director. All 24 competitions start enabled. Hidden pins and follows are preserved.
- Live status and Watch live icons share a slow pulse. Less Motion and Solid keep them still.
- The TV reads the JRS address bulletin and remembers working HTTPS schedules. A missing listing leaves the scoreboard available.

## 0.6.0

Android version code 23 · 2026-12-20

- The TV can match a live score to a public JRS33 listing and open eligible feeds in the Android player. Chinese commentary takes priority. The player checks actual resolution and skips streamer-labelled channels.
- The first working feed starts while the TV checks for a higher resolution. Recent games and nearby channels reuse short-lived playlist checks.
- **Up** opens the feed picker. **OK** switches feeds, and **Back** closes the picker or returns to the score.

## [0.5.0](../../releases/tag/v0.5.0)

Android version code 22 · 2026-12-19 · [Download APK](../../releases/download/v0.5.0/SportDeck-0.5.0.apk) · [Source at v0.5.0](../../tree/v0.5.0) · [Checksums and device tests](docs/VERIFICATION.md)

- Game Center adds name and date searches, pinned multiview layouts, foreground alerts and smart rotation.
- Player focus brings recent games, upcoming fixtures and single-game targets together. Parallel matchday replays two to four scoring timelines on a shared clock.
- Football adds five-minute shot intervals, shootouts, the Asian Cup, Club World Cup, Copa América and MLS.
- NBA analysis now covers clutch scoring, scoring runs, five-player units and on/off differentials.
- Fixed a crash when navigating to Settings, local-day searches across time zones and clipped team names. Reusing NBA chart geometry reduces work during repeated tab changes.

## Earlier releases

| Version | Android code | Highlights |
| --- | ---: | --- |
| 0.4.0 | 16 | Team and player profiles, season records, squads and honours |
| 0.3.0 | 13 | Additional competitions, visual effects and match analysis |
| 0.2.0 | 10 | Historical results, rankings and box scores |
| 0.1.2 | 7 | Football formations and TV layout fixes |
| 0.1.1 | 5 | TV performance improvements |
| 0.1.0 | 1 | First native Android TV build with football and NBA scores |

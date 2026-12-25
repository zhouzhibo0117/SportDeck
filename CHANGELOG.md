# Release history

## [0.15.0](../../releases/tag/v0.15.0)

Android version code 45 · 2026-12-26 · [Download APK](../../releases/download/v0.15.0/SportDeck-0.15.0.apk) · [Verification](docs/VERIFICATION.md#0150-checks)

- Follow [playoff and cup brackets](docs/REMOTE.md#brackets) across 19 competitions from Rankings, Results or Match Center. Inspect every available game, leg or replay.
- Browse season results and rounds. Keep the selected matchup when returning from game details.
- Keep delayed tournaments in their original season. Restore the 2020 and 2021 NBA playoff windows and separate the two Club World Cups held in 2023. Ignore postponed duplicates and playoff metadata attached to regular-season games.
- Reuse the visible bracket labels during navigation and keep logos independent of the text cache.

## [0.14.2](../../releases/tag/v0.14.2)

Android version code 44 · 2026-12-26 · [Download APK](../../releases/download/v0.14.2/SportDeck-0.14.2.apk)

- Bring the remote, live score, match analysis and player improvements from the 0.14.0 and 0.14.1 test builds to the stable channel. See [TV verification](docs/VERIFICATION.md#0142-checks).

- Increase the logo file budget from 32 to 96 MiB and show usage alongside both limits. Existing eligible files keep their original expiry dates.
- Reuse decoded logos between list and profile views. Give them a separate reader and memory pool so large photos cannot evict them.
- Track cache sizes between writes and evict in batches. Keep the latest write if access timestamps tie.
- Reduce the work per frame during stadium transitions, fast ranking changes and photo clipping. Keep glyphs at one size during directional page slides. Reuse formatted dates and refresh deadlines, and stop the rotation timer animation when paused.

## 0.14.1 (local candidate)

Android version code 43 · 2026-12-25

- Split the two actions in the Results date menu. **View day** enters the selected day's games. **Whole week** clears the filter without jumping to the current week. It remains available on a day with no games.
- Distinguish active halves from halftime for live alerts and Auto Director. Smart rotation can hold a close football match from the 80th minute through stoppage time.
- Exercise the date menu, rapid page reversal, search result selection and smart rotation in [TV and desktop tests](docs/VERIFICATION.md#0141-checks).

## 0.14.0 (local candidate)

Android version code 42 · 2026-12-25

- Make remote targets clear during repeated presses, tab changes, returns and saves. Animate only changed digits and distinguish corrections from confirmed goals.
- Keep identity across three-game swaps, pinned tiles, close finishes, late video offers, starting lineups, added time and ordered shootouts.
- Show equal-clock NBA plays, stepwise runs, filtered shots, lineup differences and a reversible points breakdown checked against both totals.
- Follow local dates into results, keep the selected team through standings updates, trace confirmed advancement, and distinguish player milestones, missing seasons and award types.
- Add a companion score panel to the player, transfer the active marker on the first frame and preserve the current feed when preflight fails. The score strip retains its three-second lifetime.
- See [verification](docs/VERIFICATION.md#0140-checks) for device coverage.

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
- Both Chinese feeds played at 720p in the [Denver vs Los Angeles playback test](docs/VERIFICATION.md#081-checks).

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

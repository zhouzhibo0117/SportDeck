<h1 align="center"><img src="docs/images/mark.svg" width="42" align="absmiddle" alt=""> SportDeck</h1>

<p align="center"><strong>Football &amp; NBA scores on Android TV</strong><br>
Track six games at once, follow playoff brackets and watch live video.</p>

<p align="center">
  <a href="../../releases/tag/v1.2.2"><kbd>v1.2.2</kbd></a>
  <a href="#install"><kbd>Android TV 6.0+</kbd></a>
  <a href="LICENSE"><kbd>MIT</kbd></a>
  <a href="../../actions/workflows/check.yml"><kbd>CI</kbd></a>
</p>

<p align="center">
  <a href="README.zh-CN.md">Simplified Chinese</a> · <a href="../../releases/download/v1.2.2/SportDeck-1.2.2.apk"><strong>Download APK</strong></a> · <a href="#install">Install</a> · <a href="docs/REMOTE.md">Remote</a>
</p>

## What's new in 1.2.2

- **Game motion** · See 120 short transitions across games, schedules, stats, standings, brackets, profiles, Discover and live controls. When the score draws level, the dash briefly becomes an equals sign.
- **NBA shot charts and standings** · New shots appear at their recorded locations. A single ball distinguishes whole and half games behind. Streaks of eight or more show the first and last three steps alongside the exact count.
- **Remote controls** · Use the directional pad and Back without waiting for a transition. Choose **Settings → Visual effects → Less Motion** for a steadier display. Team logo animations also have their own switch.

[Release notes](CHANGELOG.md) · [Playback controls](#live-video)

### Highlights from 1.2.1

- **Live game stats** · Press **Left** in full screen to see team stats and game details beside the video. Press **Left** again for individual players. Up and Down select a player. Left and Right switch teams. Press Back to return one step. **Right** from full screen still opens other games.
- **Team logo animations** · Pause on a game card to see the two crests move in sequence. The scoring team gets a shorter animation. Current marks for all 30 NBA teams and 457 football clubs also animate on profiles, in search, in Following and on selected ranking rows.
- **Motion settings** · Toggle the animations in **Settings → Team logo animations**. Reduced motion and score protection take priority.

### Highlights from 1.2.0

- **Live TV and multiview** · Press **Down** during playback for the competition badge, team crests and score. Press **Up** to compare feeds. Preview both slots before swapping games in Multiview. Verified feeds stay available during quarter breaks and half-time.
- **Find a game** · The calendar counts loaded games for each date. Search lists shortcuts separately from results. Temporary follows show what they cover and when they expire.
- **Match analysis** · Charts use team colours. Scoring times line up in one column so you can follow a run and step through free throws at the same clock time. Knockout results keep both teams and the score on one line.
- **Rankings and profiles** · See which groups are on the current page, compare two players stat by stat and check a traded player's full season alongside each team's figures.

## Explore teams, players and seasons

Under **Games**, press **Down** for the schedule or **OK** for the featured game. **Discover** links classic games to team and player profiles.

In **Data**, press **Right** from Search for **Teams** and again for **Players**. Filter by surname initial or position, including unranked players. Select a season and press **Left** on a team overview for its roster. Press **OK** on an NBA player metric to switch between averages and totals.

**Data → Awards** lists champions, individual honours and lineups. Select a recipient to open their profile. Press **Up** from the first row to choose a season. [Award coverage](docs/CHAMPIONS.md#season-awards) · [Artwork by season](docs/PRIZES.md)

![Spotlight on Bayern Munich vs Werder Bremen, with four more games along the bottom](docs/images/spotlight-en.webp)

### Honours and historical seasons

In team and player **Honours**, press **OK** on the tab to switch between **Timeline** and **By honour**. Press **Down** to browse and **OK** to expand a year or an award. Select a year to jump to that win. Regular-season NBA rankings and rosters start in 1946/47. Playoff brackets start in 1983/84. See [coverage and missing statistics](docs/SOURCES.md#previous-seasons).

## Install

**SportDeck 1.2.2 (55)** · Android TV 6.0+ · [Verification](docs/VERIFICATION.md#122-checks)

SportDeck runs on Android TV and Google TV devices that allow APK installation. Live video requires a working system WebView and support for the feed's audio and video codecs.

On 0.13.0 or later, [check for updates](#check-for-updates) in the app. To upgrade manually, install over the existing release to keep your follows, layouts and settings. The private Beta stores its own data.

1. Download the [signed APK](../../releases/download/v1.2.2/SportDeck-1.2.2.apk) and [SHA-256 file](../../releases/download/v1.2.2/SportDeck-1.2.2.apk.sha256). [Verify the download](docs/VERIFICATION.md#release-files).
2. Transfer `SportDeck-1.2.2.apk` to the device by network or USB. Open the file and confirm installation.
3. Connect to the internet and open **SportDeck**. Use the gear to change language, theme or [motion and contrast](docs/ACCESSIBILITY.md#adjust-the-display).

The signed APK includes [offline NBA and football crests](docs/MEDIA.md#offline-team-crests). Live scores, uncached profiles and portraits require a connection.

<details>
<summary>Alternative download and ADB installation</summary>

The [update channel](../../tree/app-updates) hosts a second copy of the signed APK. With an authorized TV connected, run `adb install -r SportDeck-1.2.2.apk`.

Release builds since 0.5.0 share a [signing certificate](docs/VERIFICATION.md#release-files). Debug builds use a separate key. Uninstalling clears local data.

</details>

## Check for updates

On 1.1.0 and later, check for updates in **Settings**. On earlier versions, open **Settings → About SportDeck → Updates & feedback**. Press **OK** to download an available update. After verification, confirm installation in Android.

Starting with 1.1.2, a matching delta update reuses unchanged files from your installed APK. Press **Back** or **OK** to pause a download and **OK** to resume. For a [local transfer from a computer](docs/APP_UPDATES.md#transfer-from-a-computer), press **Right** in Updates & feedback.

If **Update syncing** appears, try again in a few minutes. If Android asks you to authorize an installation source, select **SportDeck**, allow installation and return to the app. [Update troubleshooting](docs/APP_UPDATES.md)

<details>
<summary>Find the update button</summary>

![Updates and feedback with the installed version and Check for updates button](docs/images/updates-en.webp)

</details>

## Playoff and cup brackets

| NBA playoffs · East meets West | Champions League · Two legs and a shootout |
| --- | --- |
| ![The 2024/25 NBA draw with the Bucks–Pacers series selected and the path to the Finals in blue](docs/images/playoffs-en.webp) | ![Liverpool and Paris Saint-Germain tied 1–1 on aggregate. Paris won 4–1 on penalties](docs/images/champions-en.webp) |

1. In **Data**, choose the competition and season. Move right to the draw or playoffs.
2. Move up or down between matchups and left or right along the draw. Press **OK** to see each game or leg. Select one for details. **Back** restores your place.
3. Change seasons with the channel buttons, or press **Up** from the first matchup for the season picker.

Brackets cover 19 competitions. Earlier seasons and qualifiers can have gaps. A path stays open until the result confirms who advanced. [Remote guide](docs/REMOTE.md#brackets) · [Archive coverage](docs/SOURCES.md#tournament-archives)

## Follow a game

1. Press **OK** on **Game Details**. For another matchup, move **Down** to the score strip, choose a game and press **OK**.
2. Use **Left** and **Right** to switch tabs. **Tactics** shows formations or shot charts. **Box Score** covers team and player stats.
3. From the main score, press **Up**. Use **Left** and **Right** to switch pages. Press **Down** or **OK** to enter a page. **Back** moves up one level.

Scores and stats use fixed-width digits. Long player names can wrap onto a second line. Choose **Settings → Ranking text → Large** for six rows per page instead of eight.

Games are grouped by local day. Press **Down** from the Games tab to choose this week, a previous or next week, or a date. The channel keys switch between weeks, days and months.

| Multiview · Six games | NBA · Shot charts |
| --- | --- |
| ![Six football and NBA games in Multiview](docs/images/multiview-en.webp) | ![Atlanta Hawks and Denver Nuggets shots in light mode](docs/images/nba-en.webp) |
| **NBA · Scoring leaders** | **NBA · Advanced stats** |
| ![NBA scoring leaders with player names, teams and per-game averages](docs/images/leaders-en.webp) | ![Atlanta and Denver compared by shooting efficiency, rebounding and possessions](docs/images/insights-en.webp) |
| **Football · Starting lineups** | **Player focus · Recent games** |
| ![Bayern Munich and Werder Bremen formations](docs/images/lineup-en.webp) | ![Jamal Murray’s recent games and scoring target](docs/images/player-en.webp) |
| **Football · Shots and corners** | **Data · League table** |
| ![Charlotte and Orlando shots in five-minute intervals](docs/images/football-en.webp) | ![Premier League standings with Arsenal selected](docs/images/table-en.webp) |
| **Games · Local time** | **Games · Premier League** |
| ![Schedule with the local day above each group of games](docs/images/schedule-en.webp) | ![Weekly results with one calendar badge per matchday](docs/images/history-en.webp) |

<details>
<summary>NBA lead tracker and shot charts in both themes</summary>

![Atlanta at Denver, alternating between the lead tracker and shot charts](docs/images/nba-tabs-en.webp)

Four [desktop previews](docs/MEDIA.md#readme-images), two seconds per frame.

</details>

- **NBA** shows visitors first. In **Overview**, press **OK** to choose a quarter. In **Insights**, press **Down** twice for a scoring breakdown and **OK** to switch sides. In **Tactics**, filter shots by period or player.
- **Football** shows the home team first. In **Tactics**, press **OK** to move between starters and **OK** again to open a profile.
- Press **Down** on a player overview to browse the most recent teams first. Press **OK** for the team, then **Back** for the original row. Football profiles separate club and national careers.

## Version and help

Open **Settings → About SportDeck**. Up and Down select a topic. Left and Right turn pages.

| Topic | Contents |
| --- | --- |
| Overview | Installed version, Android version, live rules and release notes |
| Service status | Last sync, failures and cached scores for each of the 29 competitions |
| Remote guide | Home, live feeds, Games, Data and player profiles |
| Privacy & storage | Network requests, local records and cache controls |
| Credits & licence | Data, artwork, maps, fonts and the MIT licence |
| Updates & feedback | Check for app updates or scan the QR code for releases and issues |

## Live video

With automatic updates enabled, SportDeck checks [playback rules](docs/LIVE_RULES.md) every six hours in the foreground. To check now, open **Settings → Live TV → Check for rule updates**.

When **Watch live** appears beside **Game Details**, press **Right → OK**. SportDeck plays video directly on the TV, prefers Chinese commentary and checks for 1080p.

| During live video | Action |
| --- | --- |
| Left in full screen | Open this game's stats in a column on the left. The video keeps playing. |
| Team stats or game details | Up or Down switches between the two pages. Left opens player stats. Right or Back closes the panel. |
| Player stats | Up or Down selects a player. Left or Right switches teams. Back returns to the previous team stats or details page. Press Back again for full screen. |
| Right in full screen | Show up to two other games. Press again to close the panel. |
| Other games | Use Up or Down to select a game. Press OK when prompted to check for a live feed. Back cancels the check or closes the panel. |
| Up in full screen | Open the feed list. Focus a feed to see its measured start time when available. Use Left or Right to dock the list, OK to switch feeds and Back to close. |
| Down in full screen | Show this game's score for three seconds. While the delay controls are visible, Left or Right adjusts the score delay by one second. |
| OK in full screen or on the team, details or player pages | Pause or resume. The Play/Pause key also works with either panel open. |
| Back in full screen | Return to scores. |

NBA player stats include minutes, points, rebounds, assists, steals, blocks, turnovers, fouls, plus/minus and makes/attempts for field goals, three-pointers and free throws. Football stats include goals, assists, shots, shots on target, fouls drawn and committed, yellow and red cards, and saves. A dash (–) marks a missing value. Player stats stay hidden while the score is protected or the app is waiting for delayed data. The panel shows short names such as `L.James` and keeps full names for screen readers.

**Playing** means the TV has shown a frame. **Verified** means the playlist passed a check. Feed availability and resolution vary by game. The player displays the actual resolution.

## Matchday tools

| Games · Choose your competitions | Game Center · Six shortcuts |
| --- | --- |
| ![Competition picker in light mode](docs/images/filter-en.webp) | ![Game Center with the current score and quick actions](docs/images/center-en.webp) |

- **Home competitions** · From the main score, press **Up** and move left to the funnel, then press **OK** to open the filter. All 29 competitions start enabled. Your filters apply to the score strip, Multiview and Auto Director. The schedule keeps all games.
- **Layout** · Open the layout icon beside the filter. Pin games to a wall, change the rotation interval or enable smart rotation for close finishes.
- **Player profiles** · Use **Data → Players** to find past seasons and honours. Set a game target in **Player focus**. The star on a matchup saves that game.
- **Match analysis** · Choose **Match center** beside the star in the game toolbar. Set your preferred tab with the pin. Review shootouts, scoring runs or five-player lineups. **Insights** adds true shooting and estimated points per 100 possessions for NBA games.
- **Score replay** · Add two to four completed games to **Parallel matchday**. Replay scoring events on a shared clock. With only football games selected, a temporary table shows the standings for those games.

## Competitions

| Category | Coverage |
| --- | --- |
| Basketball | NBA |
| Second divisions | Championship, LaLiga 2, Serie B, 2. Bundesliga, Ligue 2 |
| Football leagues | Premier League, LaLiga, Serie A, Bundesliga, Ligue 1, MLS |
| International clubs | Champions League, Europa League, Conference League, Club World Cup |
| Domestic cups | FA Cup, EFL Cup, Copa del Rey, Coppa Italia, DFB-Pokal, Coupe de France |
| National teams | World Cup, EURO, Asian Cup, Copa América, UEFA Nations League, European World Cup qualifiers, EURO Qualifiers |

All 29 competitions have score feeds. Standings, player records, injuries and shot locations vary by competition and season. [Data sources and formulas](docs/SOURCES.md)

## Common questions

| Symptom | Check |
| --- | --- |
| Scores without video | Select a live game for a few seconds. Check Android System WebView and the live rules. |
| Stale score | Live competitions normally refresh every 15 seconds in the foreground. Check the competition in Service status. |
| Missing seasons | Each request covers up to five seasons. Open Seasons → OK → Choose years. |
| Older results | Choose a date in Games or enter a local date in Search. |
| Empty ranking or roster | Press OK to retry. If the current NBA directory fails to load, you can still select a team and retry its roster. |
| Shirt icon | The portrait is missing or the player identity is unconfirmed. |
| Image storage | Logos can use up to 96 MiB on disk and other images up to 32 MiB. Settings → Image cache shows usage and lets you clear photos while keeping logos. |

Search terms go to ESPN. [External services](docs/SOURCES.md) supply scores, images, video and updates. Preferences, follows and recent items stay on the TV.

[App issues](../../issues/new?template=bug_report.yml) · [Data corrections](../../issues/new?template=data.yml)

## Build

[Android TV emulator tests](docs/DEVELOPMENT.md#android-tv-emulator)

[1.2.2 source ZIP](../../releases/download/v1.2.2/SportDeck-1.2.2-source.zip) · [SHA-256 checksum](../../releases/download/v1.2.2/SportDeck-1.2.2-source.zip.sha256)

The source ZIP includes the [build instructions and file checksums](docs/DEVELOPMENT.md#local-crest-library). Supply the verified artwork separately to reproduce the offline pack.

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` and run from the repository root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat :app:assembleDebug`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run `./gradlew :core:check` to test the core module.

The [SDK harness](docs/DEVELOPMENT.md#sdk-harness) uses Python 3.9+, JSON-java 20250107 and a fresh local key per build. [Architecture](docs/DEVELOPMENT.md#code-structure) · [Tests and previews](docs/DEVELOPMENT.md#checks)

[Contribute](CONTRIBUTING.md) · [Issues](../../issues) · [Security](SECURITY.md) · [Release history](CHANGELOG.md) · [CI workflow](.github/workflows/check.yml)

SportDeck code is licensed under [MIT](LICENSE). The bundled [fonts](docs/SOURCES.md#typefaces) use the SIL Open Font License. Third-party data, logos, photos and test extracts retain their original rights. [Credits and terms](docs/SOURCES.md#images-and-fixtures)

<h1 align="center"><img src="docs/images/mark.svg" width="42" align="absmiddle" alt=""> SportDeck</h1>

**SportDeck 1.1.2** · [Release notes](CHANGELOG.md) · [Remote guide](docs/REMOTE.md#top-bar) · [Artwork by season](docs/PRIZES.md)

**Pause and resume updates.** Install the full APK once to upgrade to 1.1.2. Future updates can reuse installed crests and other unchanged files when a matching delta is available. You can also [transfer an update over your local network](docs/APP_UPDATES.md#transfer-from-a-computer).

The signed APK includes [NBA and football crests](docs/MEDIA.md#offline-team-crests). Both Clippers badges in Kawhi Leonard’s team history and Manchester City’s 2015/16 crest display even on a first visit without an image cache. Live scores, uncached profiles and portraits still need a connection.

The four tabs are **Games**, **Discover**, **Data** and **Following**. On Games, press **Down** for the schedule or **OK** for the featured game. Press **Up** from a tab to find a player by team and shirt number. **Game Center** sits beside Following.

Try a viewing night across midnight, hide scores, compare two NBA players or browse a career up to a chosen season. Each number in the profile summary has its own label.

<p align="center"><strong>Football &amp; NBA scores on Android TV</strong><br>
Track six games at once, follow playoff brackets and watch live video.</p>

<p align="center">
  <a href="../../releases/tag/v1.1.2"><kbd>v1.1.2</kbd></a>
  <a href="#install"><kbd>Android TV 6.0+</kbd></a>
  <a href="LICENSE"><kbd>MIT</kbd></a>
  <a href="../../actions/workflows/check.yml"><kbd>CI</kbd></a>
</p>

<p align="center">
  <a href="README.zh-CN.md">简体中文</a> · <a href="../../releases/download/v1.1.2/SportDeck-1.1.2.apk"><strong>Download APK</strong></a> · <a href="#install">Install</a> · <a href="docs/REMOTE.md">Remote</a>
</p>

## Explore teams, players and seasons

**Games** combines results, live scores and upcoming games in kickoff order. **Discover** shuffles classics and links each game to its teams and players.

**Data** opens with a table already visible. Press **Right** from Search for **Teams** and again for **Players**. Filter by surname initial or position, including unranked players. Choose a season and press **Left** from a team overview for that squad. Press **OK** on an NBA player metric to switch between averages and totals.

**Data → Awards** groups champions, individual honours and lineups. Select a recipient to open their profile. Press **Up** above the first row to choose an edition. Select **Past winners** in the category menu for a historical list. [Award coverage](docs/CHAMPIONS.md#逐项收录范围) · [Remote guide](docs/REMOTE.md)

![Spotlight on Bayern Munich vs Werder Bremen, with four more games along the bottom](docs/images/spotlight-en.webp)

### Honours and historical seasons

In team and player **Honours**, press **OK** on the tab to switch between **Timeline** and **By honour**. Press **Down** to browse and **OK** to expand a year or an award. Select a year to jump to that win. Regular-season NBA rankings and rosters start in 1946/47. Playoff brackets start in 1983/84. See [coverage and missing statistics](docs/SOURCES.md#previous-seasons).

## Install

If you also use the private Beta, open **SportDeck** to check for stable updates. Each app keeps its own preferences.

**Version 1.1.2 (50)** · Android TV 6.0+ · 54,607,369 bytes · [Release notes](CHANGELOG.md) · [Verification](docs/VERIFICATION.md#112-checks)

**Compatible devices** · Android TV and Google TV sets, boxes and streaming sticks that allow APK installation. Use the directional pad, OK and Back. Live video also requires a working system WebView and support for the stream’s audio and video codecs.

**Running 0.13.0 or later?** [Check for updates](#check-for-updates) in **Settings**.

1. Download the [signed APK](../../releases/download/v1.1.2/SportDeck-1.1.2.apk) and [SHA-256 file](../../releases/download/v1.1.2/SportDeck-1.1.2.apk.sha256). [Verify the download](docs/VERIFICATION.md#release-files).
2. Transfer `SportDeck-1.1.2.apk` to the device over the network or by USB. Open the file and confirm installation.
3. Connect to the internet and open **SportDeck**. Use the gear to change language, theme or [motion and contrast](docs/ACCESSIBILITY.md#adjust-the-display).

**Upgrading from 0.12.1 or earlier?** Install the APK over your existing release to keep your follows, layouts and settings. In-app updates start with 0.13.0.

<details>
<summary>Alternative download and ADB installation</summary>

The [update channel](../../tree/app-updates) hosts a second copy of the signed APK. The [release check](docs/APP_UPDATES.md#channel-checks) compares both APKs against the signed SHA-256 and tests each manifest URL. With an authorized TV connected, run `adb install -r SportDeck-1.1.2.apk`.

Release builds since 0.5.0 share a [signing certificate](docs/VERIFICATION.md#release-files). Debug builds use a separate key. Uninstalling clears local data.

</details>

## Check for updates

On 1.1.0 and later, open **Settings** and choose the update action. On earlier versions, open **Settings → About SportDeck → Updates & feedback** and press **OK**. When an update is available, review its size and release notes. Press **OK** again to download. Through 1.1.1, **Back** cancels. Starting with 1.1.2, **Back** or **OK** pauses a download and **OK** resumes it. In Updates & feedback, press **Right** to [receive an update from a computer](docs/APP_UPDATES.md#transfer-from-a-computer).

If **Update syncing** appears, the signed update and the latest release differ. Check again in a few minutes.

SportDeck checks the file before Android asks you to confirm installation. If Android lists installation sources, select **SportDeck**, allow installation and return to the app. [Verification and troubleshooting](docs/APP_UPDATES.md)

<details>
<summary>Find the update button</summary>

![Updates and feedback with the installed version and Check for updates button](docs/images/updates-en.webp)

</details>

## Playoff and cup brackets

| NBA playoffs · East meets West | Champions League · Two legs and a shootout |
| --- | --- |
| ![The 2024/25 NBA draw with the Bucks–Pacers series selected and the path to the Finals in blue](docs/images/playoffs-en.webp) | ![Liverpool and Paris Saint-Germain tied 1–1 on aggregate. Paris won 4–1 on penalties](docs/images/champions-en.webp) |

- Choose the competition and season in **Data**. Move right to the draw or playoffs. Move vertically between matchups and horizontally along the path to the final.
- **Open a matchup.** Move up or down within a round and left or right along the draw. Press **OK** to see every game or leg, then choose one for details. **Back** restores your place.
- Use the channel buttons to revisit a season or press **Up** from the first matchup for the season picker.

Brackets cover 19 competitions. Earlier seasons and qualifiers can have gaps. A path stays open until the result confirms who advanced. [Remote guide](docs/REMOTE.md#brackets) · [Archive coverage](docs/SOURCES.md#tournament-archives)

## Follow a game

1. Press **OK** on **Game Details**. For another matchup, move **Down** to the score strip, choose a game and press **OK**.
2. Use **Left** and **Right** to switch tabs. **Tactics** shows formations or shot charts. **Box Score** covers team and player stats.
3. From the main score, press **Up**. **Left** and **Right** switch pages immediately. Press **Down** or **OK** to enter a page. **Back** moves up one level.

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

SportDeck checks [playback rules](docs/LIVE_RULES.md) separately every six hours in the foreground. To check now, open **Settings → Live TV → Check for rule updates**.

When **Watch live** appears beside **Game Details**, press **Right → OK**. SportDeck plays video directly on the TV, prefers Chinese commentary and checks for 1080p.

Press **Up** to see available feeds such as **Chinese HD Q⑤** and **Chinese HD M⑥**. Choose a feed and press **OK** to switch. **Back** closes the list. With the list closed, **OK** pauses or resumes and **Back** returns to scores.

During playback, press **Left** or **Right** with the picker closed to show up to two other scores. **Back** first closes this panel. In the picker, **Left** and **Right** dock the list at either edge.

During playback, press **Down** for a three-second score strip. Its timestamp comes from the score feed, which may run ahead of the video. **Playing** means the TV has shown a frame. **Verified** means the playlist passed a check. If a feed shows a countdown, **OK** keeps the current video and the list open. Choose another feed or wait to retry. **Back** cancels a pending switch.

Feed numbers and picture quality vary by game. Both Chinese feeds decoded at 720p in the [Nuggets–Lakers TV test](docs/VERIFICATION.md#081-checks). Check the player overlay for the actual resolution.

## Matchday tools

| Games · Choose your competitions | Game Center · Six shortcuts |
| --- | --- |
| ![Competition picker in light mode](docs/images/filter-en.webp) | ![Game Center with the current score and quick actions](docs/images/center-en.webp) |

- **Home competitions** · From the main score, press **Up** and move left to the funnel, then press **OK** to open the filter. All 29 competitions start enabled. The score strip, Multiview and Auto Director share your selection. Schedule keeps every game.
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
| Empty rankings | Try another category. Press OK to retry a failed request. |
| Shirt icon | The portrait is missing or the player identity is unconfirmed. |
| Image storage | Logos can use up to 96 MiB on disk and other images up to 32 MiB. Settings → Image cache shows usage and lets you clear photos while keeping logos. |

Search terms go to ESPN. [External services](docs/SOURCES.md) supply scores, images, video and updates. Preferences, follows and recent items stay on the TV.

[App issues](../../issues/new?template=bug_report.yml) · [Data corrections](../../issues/new?template=data.yml)

## Build

[Android TV emulator tests](docs/DEVELOPMENT.md#android-tv-emulator)

[1.1.2 source ZIP](../../releases/download/v1.1.2/SportDeck-1.1.2-source.zip) · [SHA-256 checksum](../../releases/download/v1.1.2/SportDeck-1.1.2-source.zip.sha256)

The source ZIP includes the [build instructions and file checksums](docs/DEVELOPMENT.md#local-crest-library). Supply the verified artwork separately to reproduce the offline pack.

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` and run from the repository root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat :app:assembleDebug`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run `./gradlew :core:check` to test the core module.

The [SDK harness](docs/DEVELOPMENT.md#sdk-harness) uses Python 3.9+, JSON-java 20250107 and a fresh local key per build. [Architecture](docs/DEVELOPMENT.md#code-structure) · [Tests and previews](docs/DEVELOPMENT.md#checks)

[Contribute](CONTRIBUTING.md) · [Issues](../../issues) · [Security](SECURITY.md) · [Release history](CHANGELOG.md) · [CI workflow](.github/workflows/check.yml)

SportDeck code is licensed under [MIT](LICENSE). The bundled [fonts](docs/SOURCES.md#typefaces) use the SIL Open Font License. Third-party data, logos, photos and test extracts retain their original rights. [Credits and terms](docs/SOURCES.md#images-and-fixtures)

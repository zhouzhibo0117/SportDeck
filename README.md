<h1 align="center"><img src="docs/images/mark.svg" width="42" align="absmiddle" alt=""> SportDeck</h1>

<p align="center"><strong>Football &amp; NBA scores on Android TV</strong><br>
Six-game multiview, shot charts and live video.</p>

<p align="center">
  <a href="../../releases/tag/v0.12.1"><kbd>v0.12.1</kbd></a>
  <a href="#install"><kbd>Android TV 6.0+</kbd></a>
  <a href="LICENSE"><kbd>MIT</kbd></a>
  <a href="../../actions/workflows/check.yml"><kbd>CI</kbd></a>
</p>

<p align="center">
  <a href="README.zh-CN.md">简体中文</a> · <a href="../../releases/download/v0.12.1/SportDeck-0.12.1.apk"><strong>Get APK</strong></a> · <a href="#install">Install</a> · <a href="docs/REMOTE.md">Remote</a>
</p>

![Spotlight on Bayern Munich vs Werder Bremen, with four other scores along the bottom](docs/images/spotlight-en.webp)

## Install

Android TV 6.0 or later · Directional remote · Internet connection

**0.12.1** · [Release history](CHANGELOG.md) · [TCL verification](docs/VERIFICATION.md#0121-checks)

1. Download the [signed APK](../../releases/download/v0.12.1/SportDeck-0.12.1.apk) (465 KiB) and its [SHA-256 file](../../releases/download/v0.12.1/SportDeck-0.12.1.apk.sha256). [Verify the download](docs/VERIFICATION.md#release-files).
2. Open `SportDeck-0.12.1.apk` from a USB drive and confirm on the TV. On supported TCL models you can also send it via Multi-Screen Interaction.
3. Open **SportDeck** in the TV's app list. Use the gear to change language, theme or [motion and contrast](docs/ACCESSIBILITY.md#adjust-the-display).

<details>
<summary>Updating SportDeck or installing with ADB</summary>

Install over a 0.5.0–0.12.0 release signed with the same key to keep your follows, layouts and settings. Uninstalling clears them. Debug builds use a different key.

With an authorized device connected, run `adb install -r SportDeck-0.12.1.apk`.

[Signing fingerprint](docs/VERIFICATION.md#release-files) · [TCL playback tests](docs/VERIFICATION.md#tcl-live-playback) · [All releases](../../releases)

</details>

## App updates in 0.13.0

The public download above is **0.12.1**. The [0.13.0 build](docs/VERIFICATION.md#0130-checks) adds **Settings → About SportDeck → Updates & feedback**. Press **OK** to check. A newer release shows its size and release notes. Press **OK** again to download and open the TV installer. **Back** cancels the transfer.

The TV may ask to allow installs from SportDeck. Confirm the update on screen. [Package checks and troubleshooting](docs/APP_UPDATES.md)

## Upgrading from 0.8.1

- Pick a date with Right in Results. Back restores the previous selection in Schedule, Rankings and profiles.
- NBA visitors appear first. Browse team records by year and separate club and international careers in player profiles.
- **About SportDeck** includes sync times for 24 competitions, remote shortcuts and a project QR code.
- Live rules update independently. Install app releases through the TV installer.

## Follow a game

1. Press **OK** on **Game Details**. For another matchup, move **Down** to the score strip, choose a game and press **OK**.
2. Use **Left** and **Right** to switch tabs. **Tactics** shows formations or shot charts. **Box Score** covers team and player stats.
3. From the main score, press **Up**. **Left** and **Right** switch pages immediately. Press **Down** or **OK** to enter a page. **Back** moves up one level.

| Multiview · Six games on one screen | NBA · Shot charts for both teams |
| --- | --- |
| ![Football and NBA games in a six-tile layout](docs/images/multiview.webp) | ![Denver and Atlanta shot locations in light mode](docs/images/nba.webp) |
| **Football · Shots by five-minute interval** | **Player focus · Recent games and targets** |
| ![Charlotte and Orlando shots and corners by interval](docs/images/football.webp) | ![Jamal Murray's recent games, next fixture and scoring target](docs/images/player.webp) |

<details>
<summary>See the NBA lead tracker and shot charts in both themes</summary>

![A sequence of four TCL captures switching between the lead tracker and shot charts](docs/images/nba-tabs.webp)

Four TCL Q9L Pro captures, two seconds each. [Screenshot sources](docs/MEDIA.md#readme-images)

</details>

NBA games put the visitor on the left or on top. Football keeps the home team first. Both languages use the venue’s Latin spelling. The team and player pickers show crests, portraits and the active choice when available.

**[0.11.2 on TCL](docs/VERIFICATION.md#0112-checks)** · Choose one competition in Schedule to see dates and fixtures without repeated league names. From a player’s **Overview**, press **Right** for team history, **Up/Down** to select a team and **OK** to open a linked profile. **Back** restores the selected team. See [player honour sources](docs/CHAMPIONS.md#player-honours).

Step through a scoring run and see the score after each basket. In the NBA overview, press **OK** to pick a quarter. For larger standings, select **Settings → Ranking text → Large**. Six teams fit on a page. [Remote guide](docs/REMOTE.md#inside-a-game)

## Version and help

Open **Settings → About SportDeck**. Up and Down select a topic. Left and Right turn pages.

| Topic | Contents |
| --- | --- |
| Overview | Installed version, Android version, live rules and release notes |
| Service status | Last sync, failures and cached scores for each of the 24 competitions |
| Remote guide | Home, live feeds, schedule, results and player profiles |
| Privacy & storage | Network requests, local records and cache controls |
| Credits & licence | Media, data and map sources, full MIT licence |
| Updates & feedback | Scan the code, select SportDeck and open Releases or Issues |

## Live video

**Settings → Live TV → Check for rule updates** refreshes the [signed feed rules](docs/LIVE_RULES.md) independently of the app. Automatic checks run every six hours in the foreground. Restoring built-in rules disables automatic checks.

When **Watch live** appears beside **Game Details**, press **Right → OK**. SportDeck plays video directly on the TV, prefers Chinese commentary and checks for 1080p.

Press **Up** to see available feeds such as **Chinese HD Q⑤** and **Chinese HD M⑥**. Choose a feed and press **OK** to switch. **Back** closes the list. With the list closed, **OK** pauses or resumes and **Back** returns to scores.

During playback, press **Down** for a three-second score strip. Its timestamp comes from the score feed, which may run ahead of the video. **Playing** means the TV has shown a frame. **Verified** means the playlist passed a check. If a feed shows a countdown, **OK** keeps the current video and the list open. Choose another feed or wait to retry. **Back** cancels a pending switch.

Feed numbers and picture quality vary by game. Both Chinese feeds decoded at 720p in the [Nuggets–Lakers TV test](docs/VERIFICATION.md#tcl-live-playback). Check the player overlay for the actual resolution.

## Matchday tools

| Home · Choose your competitions | Game Center · Six shortcuts |
| --- | --- |
| ![Competition picker in light mode](docs/images/filter-en.webp) | ![Game Center with the current score and quick actions](docs/images/center-en.webp) |

- **Home competitions** · From the main score, press **Up → Left → OK** to open the filter. All 24 competitions start enabled. The strip, Multiview and Auto Director share your selection. Schedule keeps every game.
- **Layout** · Open the layout icon beside the filter. Pin games to a wall, change the rotation interval or enable smart rotation for close finishes.
- **Player profiles** · Use **Center → Search** to find past seasons and honours. Set a game target in **Player focus**. The star on a matchup saves just that game.
- **Match analysis** · Choose **Match center** beside the star in the game toolbar. Set your preferred tab with the pin. Review shootouts, scoring runs or five-player lineups. **Insights** adds true shooting and estimated points per 100 possessions for NBA games.
- **Score replay** · Add two to four completed games to **Parallel matchday**. Replay scoring events on a shared clock. A temporary table ranks just the selected football games.

## Competitions

| Category | Coverage |
| --- | --- |
| Basketball | NBA |
| Football leagues | Premier League, LaLiga, Serie A, Bundesliga, Ligue 1, MLS |
| International clubs | Champions League, Europa League, Conference League, Club World Cup |
| Domestic cups | FA Cup, EFL Cup, Copa del Rey, Coppa Italia, DFB-Pokal, Coupe de France |
| National teams | World Cup, EURO, Asian Cup, Copa América, UEFA Nations League, European World Cup qualifiers, EURO Qualifiers |

All 24 competitions have score feeds. Standings, player records, injuries and shot locations vary by competition and season. [Data sources and formulas](docs/SOURCES.md)

## Common questions

| Symptom | Check |
| --- | --- |
| Scores without video | Select a live game for a few seconds. Check Android System WebView and the live rules. |
| Stale score | Live competitions normally refresh every 15 seconds in the foreground. Check the competition in Service status. |
| Missing seasons | Each request covers up to five seasons. Open Seasons → OK → Choose years. |
| Older results | Press Right on a result to choose a date, or enter a local date in Search. |
| Empty rankings | Try another category. Press OK to retry a failed request. |
| Shirt icon | The portrait is missing or the player identity is unconfirmed. |
| Image storage | Logos and other images each have a 32 MiB disk budget. Use Settings → Image cache to clear them. |

Search terms go to ESPN. [External services](docs/SOURCES.md) supply scores, images, feeds and rules. Preferences, follows and recent items stay on the TV.

[App issues](../../issues/new?template=bug_report.yml) · [Data corrections](../../issues/new?template=data.yml)

## Build

[0.12.1 source ZIP](../../releases/download/v0.12.1/SportDeck-0.12.1-source.zip) · [SHA-256 checksum](../../releases/download/v0.12.1/SportDeck-0.12.1-source.zip.sha256)

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` and run from the repository root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat :app:assembleDebug`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run `./gradlew :core:check` to test the core module.

The [SDK harness](docs/DEVELOPMENT.md#sdk-harness) uses Python 3.9+, JSON-java 20250107 and a fresh local key per build. [Architecture](docs/DEVELOPMENT.md#code-structure) · [Tests and previews](docs/DEVELOPMENT.md#checks)

[Contribute](CONTRIBUTING.md) · [Issues](../../issues) · [Security](SECURITY.md) · [Release history](CHANGELOG.md) · [CI workflow](.github/workflows/check.yml)

SportDeck code is licensed under [MIT](LICENSE). Third-party data, logos, photos and test extracts retain their original rights. [Credits and terms](docs/SOURCES.md#images-and-fixtures)

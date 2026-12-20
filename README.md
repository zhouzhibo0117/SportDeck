<h1 align="center"><img src="docs/images/mark.svg" width="42" align="absmiddle" alt=""> SportDeck</h1>

<p align="center"><strong>Football &amp; NBA scores on Android TV</strong><br>
Follow six games at once, open a shot chart or watch a live feed when available.</p>

<p align="center">
  <a href="https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.8.1"><kbd>v0.8.1</kbd></a>
  <a href="#install"><kbd>Android TV 6.0+</kbd></a>
  <a href="LICENSE"><kbd>MIT</kbd></a>
  <a href="https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml"><img src="https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml/badge.svg?branch=main" alt="Build and tests" align="absmiddle"></a>
</p>

<p align="center">
  <a href="README.zh-CN.md">简体中文</a> · <a href="https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk"><strong>Get APK</strong></a> · <a href="#install">Install</a> · <a href="docs/REMOTE.md">Remote</a>
</p>

![Spotlight on Bayern Munich vs Werder Bremen, with four other scores along the bottom](docs/images/spotlight-en.webp)

## Install

You need Android TV 6.0 or later, a directional remote and an internet connection.

**0.8.1** restores [Watch live](#live-video) for some NBA games and recognizes numbered Chinese HD Q feeds. [Release notes](CHANGELOG.md)

1. Download the [signed APK](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk) (337 KiB) and its [SHA-256 file](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk.sha256). [Verify the download](docs/VERIFICATION.md#release-files).
2. Open `SportDeck-0.8.1.apk` from a USB drive and confirm on the TV. On supported TCL models you can also send it via Multi-Screen Interaction.
3. Open **SportDeck** in the TV's app list. Use the gear to change language, theme or [motion and contrast](docs/ACCESSIBILITY.md#adjust-the-display).

<details>
<summary>Updating SportDeck or installing with ADB</summary>

Install over a signed 0.5.0–0.8.0 release to keep your follows, layouts and settings. Uninstalling clears them. Debug builds use a different key.

With an authorized device connected, run `adb install -r SportDeck-0.8.1.apk`.

[Signing fingerprint](docs/VERIFICATION.md#release-files) · [TCL playback tests](docs/VERIFICATION.md#tcl-live-playback) · [All releases](https://github.com/zhouzhibo0117/SportDeck/releases)

</details>

## Follow a game

1. Press **OK** on **Game Details**. For another matchup, move **Down** to the score strip, choose a game and press **OK**.
2. Use **Left** and **Right** to switch tabs. **Tactics** shows formations or shot charts. **Box Score** covers team and player stats.
3. Press **Back** to return. From the main score, press **Up** for **Schedule**, **Results**, **Rankings** and **Center**.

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

## Live video

When **Watch live** appears beside **Game Details**, press **Right → OK**. SportDeck plays video directly on the TV, prefers Chinese commentary and checks for 1080p.

Press **Up** to see available feeds such as **Chinese HD Q⑤** and **Chinese HD M⑥**. Choose a feed and press **OK** to switch. **Back** closes the list. With the list closed, **OK** pauses or resumes and **Back** returns to scores.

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

**Why can I see a live score but no video?** Leave the game selected for a few seconds. The TV uses Android System WebView to look up [third-party feeds](docs/SOURCES.md#live-video). The button stays hidden if no available feed in your region passes the check.

**Is the score current?** Active feeds normally refresh every 15 seconds in the foreground. Check the last update time for delays. If the board fails to load, press **OK** to retry. Alerts work while the app is open.

**Where are older games?** Browse **Results** by week. For a local date, enter `YYYYMMDD` or `YYYYMM` in **Center → Search → Find a name or date**, then select the competition.

**Why is a ranking empty?** Some seasons have no published leaders. Try another category. **Data unavailable** indicates a failed request.

**Why is a photo missing?** Images load on demand. A shirt stands in for a missing or unverified portrait. Clearing **Settings → Image Cache** preserves preferences. [Image sources](docs/MEDIA.md)

**How much storage do images use?** Crests, flags and competition logos have a 32 MiB disk budget. Other images share another 32 MiB. The TV reuses fresh logos across restarts and checks for changes when they expire. [Cache policy](docs/SOURCES.md#local-storage)

**What leaves the TV?** External providers serve scores and images. The TV contacts the JRS address bulletin, public schedules and [feed providers](docs/SOURCES.md#live-video) to check live listings and play video. Text searches go to ESPN. Follows, targets, layouts and recent visits stay local. No account or analytics SDK. [Cache limits](docs/SOURCES.md#local-storage)

Still stuck? [Report an app issue](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=bug_report.yml) or [flag incorrect data](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=data.yml). Include the match and local time for score reports.

## Build

[0.8.1 source ZIP](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1-source.zip) · [SHA-256 checksum](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1-source.zip.sha256)

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` and run from the repository root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat :app:assembleDebug`. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run `./gradlew :core:check` to test the core module.

The [SDK harness](docs/DEVELOPMENT.md#sdk-harness) uses Python 3.9+, JSON-java 20250107 and a fresh local key per build. [Architecture](docs/DEVELOPMENT.md#code-structure) · [Tests and previews](docs/DEVELOPMENT.md#checks)

[Contribute](CONTRIBUTING.md) · [Issues](https://github.com/zhouzhibo0117/SportDeck/issues) · [Security](SECURITY.md) · [Release history](CHANGELOG.md) · [CI workflow](https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml)

SportDeck code is licensed under [MIT](LICENSE). Third-party data, logos, photos and test extracts retain their original rights. [Credits and terms](docs/SOURCES.md#images-and-fixtures)

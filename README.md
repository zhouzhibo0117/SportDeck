<h1 align="center"><img src="docs/images/mark.svg" width="42" align="absmiddle" alt=""> SportDeck</h1>

<p align="center"><strong>Live football and NBA scores for Android TV.</strong><br>
Follow six games at once. Press OK for a closer look.</p>

<p align="center">
  <a href="https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.5.0"><kbd>v0.5.0</kbd></a>
  <a href="#install"><kbd>Android TV 6.0+</kbd></a>
  <a href="LICENSE"><kbd>MIT</kbd></a>
  <a href="https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml"><img src="https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml/badge.svg?branch=main" alt="Build and tests" align="absmiddle"></a>
</p>

<p align="center">
  English · <a href="README.zh-CN.md">简体中文</a> · <a href="https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.5.0/SportDeck-0.5.0.apk"><strong>Download APK</strong></a> · <a href="docs/REMOTE.md">Remote</a> · <a href="https://github.com/zhouzhibo0117/SportDeck/issues/new/choose">Issues</a>
</p>

![Spotlight on Bayern Munich vs Werder Bremen, with four other scores along the bottom](docs/images/spotlight-en.webp)

## Watch a game

1. Press **OK** on **Game Details**. For another matchup, move **Down** to the score strip, choose a game and press **OK**.
2. Use **Left** and **Right** to switch tabs. **Tactics** shows formations or shot charts. **Box Score** covers team and player stats.
3. Press **Back** to return. From the main score, press **Up** for **Schedule**, **Results**, **Rankings** and **Center**.

Scores and match events only. No video streams.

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

## Matchday tools

- **Multiview** — Pin two, three or six games in **Center → Customize multiview**. Or choose **Settings → Auto Director** and let smart rotation stay with close finishes.
- **Player profiles** — Use **Center → Search** to find past seasons and honours. Set a game target in **Player focus**. The star on a matchup saves just that game.
- **Match analysis** — Open **Match center** from the right end of the game toolbar. Review shootouts, scoring runs or five-player lineups. **Insights** adds true shooting and estimated points per 100 possessions for NBA games.
- **Score replay** — Add two to four completed games to **Parallel matchday**. Replay scoring events on a shared clock. A temporary table ranks just the selected football games.

## Competitions

| Category | Coverage |
| --- | --- |
| Basketball | NBA |
| Football leagues | Premier League, LaLiga, Bundesliga, Serie A, Ligue 1, MLS |
| International clubs | Champions League, Europa League, Conference League, Club World Cup |
| Domestic cups | FA Cup, EFL Cup, Copa del Rey, DFB-Pokal, Coppa Italia, Coupe de France |
| National teams | World Cup, EURO, Asian Cup, Copa América, UEFA Nations League, EURO Qualifiers, European World Cup qualifiers |

All 24 competitions have score feeds. Standings, player records, injuries and shot locations vary by competition and season. [Data sources and formulas](docs/SOURCES.md)

## Install

Requires Android TV 6.0+, a directional remote and internet access. [Tested on TCL Q9L Pro, Android 14, 60 Hz](docs/VERIFICATION.md#tcl-q9l-pro).

1. Download [SportDeck-0.5.0.apk](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.5.0/SportDeck-0.5.0.apk) (241 KiB) and the [SHA-256 checksum](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.5.0/SportDeck-0.5.0.apk.sha256). [Verify the APK](docs/VERIFICATION.md#release-files) before installing.
2. Open the APK on a USB drive, or use TCL Multi-Screen Interaction where available. Confirm installation on the TV.
3. Launch SportDeck. In **Settings**, choose a language, theme and motion level.

With an authorized ADB connection, use `adb install -r SportDeck-0.5.0.apk`. Updates require the same signing key. Uninstalling clears saved preferences and follows.

## Common questions

**Is the score current?** Active feeds normally refresh every 15 seconds in the foreground. Check the last update time for delays. If the board fails to load, press **OK** to retry. Alerts work while the app is open.

**Where are older games?** Browse **Results** by week. For a local date, enter `YYYYMMDD` or `YYYYMM` in **Center → Search → Find a name or date**, then select the competition.

**Why is a ranking empty?** Some seasons have no published leaders. Try another category. **Data unavailable** indicates a failed request.

**Why is a photo missing?** Images load on demand. A shirt stands in for a missing or unverified portrait. Clearing **Settings → Image Cache** preserves preferences. [Image sources](docs/MEDIA.md)

**What leaves the TV?** External providers serve scores and images. Text searches go to ESPN. Follows, targets, layouts and recent visits stay local. No account or analytics SDK. [Cache limits](docs/SOURCES.md#local-storage)

## Build

[0.5.0 source ZIP](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.5.0/SportDeck-0.5.0-source.zip) · [SHA-256 checksum](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.5.0/SportDeck-0.5.0-source.zip.sha256) · [All releases](https://github.com/zhouzhibo0117/SportDeck/releases)

Install JDK 17, Android SDK Platform 35 and Build Tools 35.0.0. Set `ANDROID_HOME` and run from the repository root.

```sh
./gradlew :app:assembleDebug
```

On Windows use `gradlew.bat :app:assembleDebug`. The APK at `app/build/outputs/apk/debug/app-debug.apk` cannot update a release install.

The [SDK harness](docs/DEVELOPMENT.md#sdk-harness) uses Python 3.9+, JSON-java 20250107 and a fresh local key per build. [Architecture](docs/DEVELOPMENT.md#code-structure) · [Tests and previews](docs/DEVELOPMENT.md#checks)

[Contribute](CONTRIBUTING.md) · [Security](SECURITY.md) · [Release history](CHANGELOG.md) · [CI workflow](https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml)

SportDeck code is licensed under [MIT](LICENSE). Third-party data, logos, photos and test extracts retain their original rights. [Credits and terms](docs/SOURCES.md#images-and-fixtures)

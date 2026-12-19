# SportDeck

SportDeck is a remote-controlled football and NBA scoreboard for Android TV. It follows 24 competitions, including the Asian Cup, Club World Cup, Copa América and MLS. The app displays scores, events and statistics. It does not stream video.

**Release 0.5.0** · Android 6.0 or later · `tv.sportdeck.live` · English and Simplified Chinese

## Watching a game

Press **Up** on the home screen to reach the navigation bar. Choose **Center** for search, follows, multiview, alerts and replays. From a game, press **Up** and select the rightmost tool for match analysis.

| To | Use the remote |
| --- | --- |
| Find a game | Choose Search. Enter a player, team, competition, `YYYYMM` or `YYYYMMDD`. Choose a competition for date searches. Tonight covers loaded games from 18:00 to noon local time. |
| Browse results | Select a competition, move right to the week, then use Left or Right. Channel buttons jump four weeks. Press Down to choose a result. |
| Browse rankings | Move right to a category and down to its pages. Press OK to select a row. Player rankings also let you select the team. |
| Keep a team or player | Open a profile and press OK on Overview. Select Follow or press the yellow button. The star on a game saves that game separately. |
| Change multiview | Select Center → Customize multiview. Choose six games, two games or one large game and two smaller games. Assign slots, then select Show multiview. |
| Pause rotation | Choose Director in Settings. Use Play/Pause or the on-screen pause button. Smart rotation holds close finishes when scores are fresh. |
| Inspect a match | Left and Right switch tabs. Down advances through events, lineups, comparisons, honours or player statistics. Select a lineup or box-score row to open a profile. |
| Review football shots | Open Shots by interval. Move down to filter the map to a five-minute interval. Right shows shootout attempts when available. |
| Review NBA scoring | Left and Right switch between scoring plays, clutch time, periods and scoring runs. On the lineups page, switch to player on/off differentials. |
| Track a player | Choose Player focus to see the current performance, recent log and next fixture. Set a per-game target and follow the player for alerts. |
| Replay past games | Add two to four completed games from their match centers. Start Parallel matchday. Press OK to play or pause, Left or Right to step through scores, Up to restart and Down to toggle points for all-football selections. |
| Return | Back restores the previous page and selection. Menu opens settings outside the Center. |

The game log, knockout bracket, injury reports and shooting coordinates depend on provider coverage. Times are local to the TV. A player’s scheduled fixture does not guarantee participation. The player index preserves original spelling and accents in both interface languages.

## Build

Use JDK 17, Android SDK 35, Build Tools 35.0.0 and a local JSON-java jar. [Development](docs/DEVELOPMENT.md) includes the dependency checksum, signing procedure and all test commands.

```sh
python3 tools/harness.py check
python3 tools/harness.py preview
python3 tools/source_archive.py
```

The default build uses a temporary signing identity. To update an installed copy, sign with the same release certificate. Generated APKs, checksums and previews appear under `dist/`.

## Data and privacy

SportDeck polls while it is in the foreground. Active competitions normally refresh every 15 seconds. Network time and publication delay can increase that interval. Alerts never take focus. Teams, players, targets, layouts and recent visits stay in private app storage. Text searches go to ESPN. There is no account or analytics SDK.

Images load on demand. A team abbreviation, shirt or trophy outline fills in when a source is unavailable. Player photos and match archives are excluded from the APK.

[Sources and calculations](docs/SOURCES.md) · [Image provenance](docs/MEDIA.md) · [Champions](docs/CHAMPIONS.md) · [Verification](docs/VERIFICATION.md) · [Project state](docs/STATE.md)

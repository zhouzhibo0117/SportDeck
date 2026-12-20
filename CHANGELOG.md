# Release history

## [0.8.1](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.8.1)

Android version code 29 · 2026-12-20 · [Download APK](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.1/SportDeck-0.8.1.apk)

- Restored **Watch live** for affected NBA games. SportDeck now accepts a child playlist on one additional HTTPS host when a trusted master playlist names it.
- Added numbered Chinese HD Q feeds to the picker alongside M feeds. Presenter channels and ambiguous labels remain excluded.
- [Tested on a TCL Q9L Pro](docs/VERIFICATION.md#tcl-live-playback) with Denver vs Los Angeles. Both Chinese feeds played at 720p.

## [0.8.0](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.8.0)

Android version code 28 · 2026-12-20 · [Download APK](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.8.0/SportDeck-0.8.0.apk)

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

## [0.5.0](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.5.0)

Android version code 22 · 2026-12-19 · [Download APK](https://github.com/zhouzhibo0117/SportDeck/releases/download/v0.5.0/SportDeck-0.5.0.apk) · [Source at v0.5.0](https://github.com/zhouzhibo0117/SportDeck/tree/v0.5.0) · [Checksums and device tests](docs/VERIFICATION.md)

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

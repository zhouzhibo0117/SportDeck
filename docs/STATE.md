# Project state

Updated 2026-12-19 · SportDeck 0.5.0 · version code 22 · `tv.sportdeck.live`

The signed 0.5.0 APK matches the certificate used for 0.4.0. The TCL Q9L Pro completed t14 and t15 without a crash across 656 automated key events. The TCL reported the production package 0.5.0, version code 22, after installation and again after the launch request. The transfer and capture sessions are closed.

## Product decisions

- Personal viewing on a television, with football and the NBA first. Use free public data and request images on demand.
- Offer a featured game, a configurable wall and a rotating director. Preserve D-pad focus, light and dark themes, reduced motion, English and Simplified Chinese. Keep player names in the provider's original spelling.
- Support 24 competitions. This release adds the Asian Cup, Club World Cup, Copa América and MLS. The two qualifying competitions have no trophy.
- Keep saved games separate from team, player and competition follows. Hide no scores. Use visible freshness and source labels.
- Treat a missing field as unavailable. Show verified coordinates, lineups and player identities only. Keep official results separate from scenarios and replay calculations.

## Release notes

NBA lead and shot charts reuse three bounded tiles. Court preparation starts after 320 ms on the overview and only uses the loaded box score. Changing games, periods or themes invalidates the old geometry. In the t15 repeat test, the first game's P95 dropped from 17.568 ms in t13 to 12.540 ms. First visits still included a few frames over budget.

The navigation animation now handles all six sections and Settings. Date search uses the selected local day, including provider day boundaries. The match panel centers team names under their badges. The competition selector requests trophy artwork for the highlighted competition.

Game Center adds name and date search, recent profiles, multiview slots, foreground alerts, smart rotation, parallel matchday and match analysis. Player focus shows up to five recent appearances, the next scheduled fixture and per-game targets. NBA timelines parse seconds with or without a minute field. Team schedules accept nested scores. Duplicate events, feed interruptions, rapid navigation and stale callbacks have dedicated checks.

[Build and tests](DEVELOPMENT.md) · [Verification and limitations](VERIFICATION.md) · [Data definitions](SOURCES.md)

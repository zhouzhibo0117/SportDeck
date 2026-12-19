# Project state

Updated 2026-12-20 · SportDeck 0.8.0 · version code 28 · `tv.sportdeck.live`

The [0.8.0 release checks](VERIFICATION.md#release-files) cover the signed APK, live data, offline scenarios and the desktop renderer. The last [TCL device check](VERIFICATION.md#maps-and-timed-captions) used 0.7.3. On the next TV run, verify audio interruption while changing feeds, resuming playback and the return to scores.

## Home

[Home competitions](REMOTE.md#home) defaults to the full catalog. Selection is stored by competition key. Reuse the filtered board for the score strip, pinned wall and both rotation modes. Schedule, history, rankings and follows keep the original board.

The Home funnel and layout controls are separate from global Settings. The competition order is defined in `League.ALL`, independent of enum order and saved provider keys. Game Center opens on Search, with a match action above the shortcuts when a game is available.

The map layer follows the selected venue or club. It draws independently of the scoreboard and uses the same offline coordinates across the ranking table, lineup, box score and profile. The camera centers on the city without a marker or label. Preserve both geographical identity scopes when updating `names.tsv`. Keep the two [image stores](SOURCES.md#local-storage) separate.

Lower-right tips use a one-second hold and a 250 ms fade on the motion layer. Keep persistent warnings, page numbers and remote controls outside the timer.

## Live video

The TV reads the [JRS address bulletin](SOURCES.md#live-video) and handles [listing discovery and playback](REMOTE.md#live-video) without a companion device. Start the first working feed, then check the native dimensions of another Chinese feed if needed. A remote selection takes priority. Keep temporary addresses out of persistent storage, logs, intents and release files.

The viewer verified Chinese sound and picture, opened the player from the scoreboard and switched feeds with the physical remote in the 0.5.0-v5 trial. In the later 0.6.0-v7 run, feed ⑦ carried 1080p and feed ⑥ carried 720p. Never infer resolution from a channel number. The 0.7.0-v8 trial matched a Serie A game through JRS39 and reached a 1080p first frame. NBA video still needs a live hardware check.

## Product decisions

- Personal viewing on a television, with football and the NBA first. Use free public data and request images on demand.
- Offer a featured game, a configurable wall and a rotating director. Preserve D-pad focus, light and dark themes, reduced motion, English and Simplified Chinese. Keep player names in the provider's original spelling.
- Support 24 competitions. The two qualifying competitions have no trophy.
- Keep saved games separate from team, player and competition follows. Hide no scores. Use visible freshness and source labels.
- Treat a missing field as unavailable. Show verified coordinates, lineups and player identities only. Keep official results separate from scenarios and replay calculations.

## Repository

[GitHub](https://github.com/zhouzhibo0117/SportDeck) · [0.8.0 assets](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.8.0) · [Builds](https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml)

- Keep the Android version in [app/build.gradle.kts](../app/build.gradle.kts). Use `v<versionName>` for a release tag. Update the [changelog](../CHANGELOG.md) and both READMEs with each release.
- Keep one copy of shared contributor guidance in [AGENTS.md](../AGENTS.md). The Claude and Gemini entry files point there.
- Publish reviewed screenshots in `docs/images`. Keep release binaries, device recordings and private research outside Git. Only the signed APK, reviewed source ZIP and their checksums belong in the public release assets.
- Use the [CI checks](DEVELOPMENT.md#continuous-integration) for changes on `main`. Write trial archives to `dist/check/` so they cannot replace a released ZIP. Use the [verification guide](VERIFICATION.md#release-files) for signed files and the named source ZIP.

[Build and tests](DEVELOPMENT.md) · [Verification](VERIFICATION.md) · [Data definitions](SOURCES.md)

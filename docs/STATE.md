# Project state

Updated 2026-12-20 · SportDeck 0.6.0 · version code 23 · `tv.sportdeck.live`

The signed 0.6.0 APK updated 0.5.0 in place on the TCL Q9L Pro. The TV reported version code 23 after installation and after a launch request. [Playback timings](VERIFICATION.md#playback-timings) cover the separate instrumented build. GitHub download links still point to the published 0.5.0 files.

## Live video

The TV handles [listing discovery and playback](REMOTE.md#live-video) without a companion device. Start the first working feed, then check the native dimensions of another Chinese feed if needed. A remote selection takes priority. Keep temporary addresses out of persistent storage, logs, intents and release files.

The viewer verified Chinese sound and picture, opened the player from the scoreboard and switched feeds with the physical remote in the 0.5.0-v5 trial. In the later 0.6.0-v7 run, feed ⑦ carried 1080p and feed ⑥ carried 720p. Never infer resolution from a channel number. The measurements cover one football fixture. NBA video still needs a live hardware check.

## Product decisions

- Personal viewing on a television, with football and the NBA first. Use free public data and request images on demand.
- Offer a featured game, a configurable wall and a rotating director. Preserve D-pad focus, light and dark themes, reduced motion, English and Simplified Chinese. Keep player names in the provider's original spelling.
- Support 24 competitions. The two qualifying competitions have no trophy.
- Keep saved games separate from team, player and competition follows. Hide no scores. Use visible freshness and source labels.
- Treat a missing field as unavailable. Show verified coordinates, lineups and player identities only. Keep official results separate from scenarios and replay calculations.

## Repository

[GitHub](https://github.com/zhouzhibo0117/SportDeck) · [0.5.0 assets](https://github.com/zhouzhibo0117/SportDeck/releases/tag/v0.5.0) · [Builds](https://github.com/zhouzhibo0117/SportDeck/actions/workflows/check.yml)

- Keep the Android version in [app/build.gradle.kts](../app/build.gradle.kts). Use `v<versionName>` for a release tag. Update the [changelog](../CHANGELOG.md) and both READMEs with each release.
- Keep one copy of shared contributor guidance in [AGENTS.md](../AGENTS.md). The Claude and Gemini entry files point there.
- Publish reviewed screenshots in `docs/images`. Keep release binaries, device recordings and private research outside Git. Only the signed APK, reviewed source ZIP and their checksums belong in the public release assets.
- Use the [CI checks](DEVELOPMENT.md#continuous-integration) for changes on `main`. Write trial archives to `dist/check/` so they cannot replace a released ZIP. The [published checksums](VERIFICATION.md#release-files) refer to the tagged source.

[Build and tests](DEVELOPMENT.md) · [Verification](VERIFICATION.md) · [Data definitions](SOURCES.md)

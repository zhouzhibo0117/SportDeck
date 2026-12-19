# Project state

Updated 2026-12-19 · SportDeck 0.5.0 · version code 22 · `tv.sportdeck.live`

The signed 0.5.0 APK matches the certificate used for 0.4.0. The TCL Q9L Pro completed t14 and t15 without a crash across 656 automated key events. The TCL reported the production package 0.5.0, version code 22, after installation and again after the launch request. The [device report](VERIFICATION.md#tcl-q9l-pro) separates test-build frame times from production installation checks.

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

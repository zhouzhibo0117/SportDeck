# Project state

Updated 2026-12-20 · SportDeck 0.13.2 · version code 41 · `tv.sportdeck.live`

| Target | Version |
| --- | --- |
| [Android TV emulator](VERIFICATION.md#0132-checks) | 0.13.2 (41), API 36 |
| [Last physical TV check](VERIFICATION.md#0130-checks) | 0.13.0 (39), in-place update from 0.12.1 |
| [GitHub release](../../../releases/tag/v0.13.2) | 0.13.2 (41) |
| [App update channel](APP_UPDATES.md) | 0.13.2 (41) |
| [Signed live rules](LIVE_RULES.md) | v1 |

## Home

The competition filter defaults to all 24 competitions. It applies to Home, Multiview and Auto Director. Schedule, Results and Rankings retain the full catalogue. Focusing a top tab selects the page. Back restores the previous selection.

- Spotlight and Auto Director only allocate space for Watch live after verification. The action row stays centered as feeds appear or expire.
- NBA games show visitors first. The source model stores the home side at index zero.
- Rankings show eight rows in standard type and six in large type.
- [Team and competition logos](MEDIA.md#competition-logos) preserve transparency. Dark mode prefers the provider’s dark-background artwork.
- Maps follow the selected venue or team. Reduced motion disables the camera transition and live pulse.

## Typography

The board, search dialog and player share local [typefaces](SOURCES.md#typefaces). Inter covers Latin text and small numbers. Barlow Condensed carries scores and highlighted stats. Android supplies Chinese and other missing glyphs. Long names can wrap to two lines. The renderer measures the final text at each size before it shortens a label.

## Dates

Schedule and Results group games by local calendar day. A new page repeats the day label. Game cards use relative dates near kickoff. Archives retain the year. Birthdays are civil dates. The feed keeps its own event-day keys.

## Live video

The TV reads the schedule, checks eligible feeds and plays HLS natively. Down shows the score for three seconds. The score and video use independent clocks.

[Live rules](LIVE_RULES.md) use a numeric repository ID. The public key, rule format and revision checks are unchanged. The TV retains the last accepted rules after a failed check.

## App updates

[Application updates](APP_UPDATES.md) use a separate signing key and the stable release manifest. Checks run on request. The TV downloads the versioned APK from [app-updates](../../../tree/app-updates) and can retry through GitHub Releases. Android handles installation and confirmation.

The [release workflow](APP_UPDATES.md#channel-checks) checks the signed manifest, both APK routes and the URLs used by older clients. Only the legacy Fastly branch URL can raise a warning without failing the route checks. Results reflect the runner’s network.

Version 0.13.2 matches the signed descriptor to the latest stable release and reads fallback manifests by commit ID. Versions 0.13.0 and 0.13.1 still read branch URLs and can receive an older cached descriptor.

## Product decisions

- Football and NBA scores, personal TV use, English and Simplified Chinese.
- Latin player names and the same venue spelling in both languages.
- Separate club and national records. [Individual honours](CHAMPIONS.md#player-honours) require a player record.
- Team history loads up to five seasons per request. Missing records stay unreported.
- **Settings → About SportDeck** shows the installed version name. The updater compares numeric version codes. Its QR code identifies the project by name and topic. The six topics comprise 16 pages.

## Repository

[Controls](REMOTE.md) · [Build](DEVELOPMENT.md) · [Verification](VERIFICATION.md) · [Release history](../CHANGELOG.md) · [Contributing](../AGENTS.md)

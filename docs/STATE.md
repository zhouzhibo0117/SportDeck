# Project state

## SportDeck 1.2.0-beta.3 · version code 31 · `tv.sportdeck.live.beta`

This [private revision](BETA.md) addresses C10 in the Beta 2 review. Scoring plays share a fixed time column in chronological and reverse order. The public build remains 1.1.4. See the [Android TV checks](EMULATOR_QA.md) and [verification record](VERIFICATION.md#120-beta-3).

## SportDeck 1.2.0-beta.2 · version code 30 · `tv.sportdeck.live.beta`

This private preview addresses [11 review comments](BETA.md) on Beta 1. It shares the private app's storage and signing identity. The public package, update channel and 1.1.4 download remain unchanged. [Android TV checks](EMULATOR_QA.md) cover the shared drawing code, input paths and media fixtures. The emulator cannot verify a physical TV's video compositor, panel colour or live network quality.

## SportDeck 1.2.0-beta.1 · version code 29 · `tv.sportdeck.live.beta`

This private build implements the [69-item visual review](BETA.md). It has a separate launcher, signing identity, settings and cache. It cannot request package installs or join the public update channel. The latest public release remains 1.1.4. See the [emulator checklist](EMULATOR_QA.md) for regression cases and the plan for evidence and coverage limits.

## SportDeck 1.1.4 · version code 52 · `tv.sportdeck.live`

2027-01-01 · [Release](../../../releases/tag/v1.1.4) · [Verification](VERIFICATION.md#114-checks) · [Updates](APP_UPDATES.md)

Search stays beside the logo. On Games, Layout and Filter sit between Search and the selected tab. Up opens Search. Back restores the original selection. The [remote guide](REMOTE.md#navigation-and-focus) covers focus, chart legends and comparisons.

The public APK includes 11,670 crest assets and three [venue photos](SOURCES.md#venue-photos-and-maps). The other 91 reviewed interiors load on demand. The viewer draws the visible area at 1920 × 816. A failed request or a digest mismatch leaves the illustration in place. Award images use the public artwork service.

The [1.1.4 player checks](VERIFICATION.md#114-checks) use the TV emulator. The previous [Beta 9 hardware run](VERIFICATION.md#113-beta-9--build-28) covered a different build. The [release history](../CHANGELOG.md) covers earlier versions and private builds.

## Tournament draws

Open [brackets](REMOTE.md#brackets) from Data or Match Center for 19 competitions. Historical requests run separately from live scores. [Source coverage](SOURCES.md#tournament-archives) varies by competition and season. When a request fails, the remaining results stay visible and the missing data can be retried.

## Image cache and rendering

A 96 MiB on-disk budget covers eligible competition, team and country logos. Other artwork retains 32 MiB. Source validators and cache exclusions still apply. Decoded badges use a separate memory pool and one working size across views. The cache screen shows usage and limits for both stores.

The rankings map waits for a destination during rapid input. Earlier measurements for the reduced stadium layer appear in the [0.14.2 checks](../../../blob/v1.1.2/docs/VERIFICATION.md#0142-checks).

## Motion and playback

Focus, scores, match analysis and player controls now animate on the TV. Parallel matchday and replay controls retain their prior behavior. Physical checks combined real competition data with controlled score changes and local video. [Coverage and remaining checks](../../../blob/v1.1.2/docs/VERIFICATION.md#0142-checks) distinguish the signed app from the instrumented build.

Results can return from a single day to its original week. Auto Director uses the same halftime test as the score label. That keeps a close second half eligible for smart rotation and late-game cues.

Motion state belongs to the visible board. A new key can end a transition. Current selections, event identity and recorded values remain authoritative. [Motion controls](REMOTE.md#motion-and-data) cover the new day filter, scoring breakdown and companion scores.

## Home

The competition filter defaults to all 29 competitions. It applies to Home, Multiview and Auto Director. Games and Data retain the full catalogue. Focusing a top tab selects the page. Back restores the previous selection.

- Spotlight and Auto Director only allocate space for Watch live after verification. The action row stays centered as feeds appear or expire.
- NBA games show visitors first. The source model stores the home side at index zero.
- Rankings show eight rows in standard type and six in large type.
- [Team and competition logos](MEDIA.md#competition-logos) preserve transparency. Dark mode prefers the provider’s dark-background artwork.
- Maps follow the selected venue or team. Reduced motion disables the camera transition and live pulse.

## Typography

The board, search dialog and player share local [typefaces](SOURCES.md#typefaces). Inter covers Latin text and small numbers. Barlow Condensed carries scores and highlighted stats. Android supplies Chinese and other missing glyphs. Long names can wrap to two lines. The renderer measures the final text at each size before it shortens a label.

## Dates

Games groups fixtures and results by local calendar day. A new page repeats the day label. Game cards use relative dates near kickoff. Archives retain the year. Birthdays are civil dates. The feed keeps its own event-day keys.

## Live video

The TV reads the schedule, checks eligible feeds and plays HLS natively. Down shows the score for three seconds. The score and video use independent clocks. The companion panel prioritizes pinned and live games. Up to two cards show the competition, team crests, status and local start or score. The player measures a separate column next to the same video surface. Docking the feed picker moves its layout bounds and fades its contents. Only an eligible live game offers a switch. The current game stays in place during the check.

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

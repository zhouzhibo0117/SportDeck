# Project state

## SportDeck 1.1.2 · version code 50 · `tv.sportdeck.live`

2026-12-28 · [Release](../../../releases/tag/v1.1.2) · [Verification](VERIFICATION.md#112-checks) · [Update guide](APP_UPDATES.md)

The 54,607,369-byte APK introduces resumable downloads, delta updates and optional LAN transfer. Upgrading from 1.1.1 takes one full download. Future releases can offer smaller downloads by publishing matching deltas. The TV verifies the complete APK before installation. Public download speeds depend on the network. A signed snapshot alone cannot confirm that an installed version is current.

## SportDeck 1.1.1 · version code 49 · `tv.sportdeck.live`

2026-12-27 · [Release](../../../releases/tag/v1.1.1) · [Update channel](APP_UPDATES.md)

The 54,595,081-byte signed APK upgrades 1.1.0 in place. [Offline crest tests](VERIFICATION.md#111-checks) cover 11,670 team and season rows with artwork, including both Clippers spells on Kawhi Leonard’s profile. The 602 rows without a reference retain their existing fallback. Signed stable builds require [external inputs](DEVELOPMENT.md#local-crest-library). Source archives contain recipes and hashes.

## SportDeck 1.1.0 · version code 48 · `tv.sportdeck.live`

2026-12-27 · [Release](../../../releases/tag/v1.1.0) · [Verification](VERIFICATION.md#110-checks) · [Remote](REMOTE.md#top-bar) · [Update channel](APP_UPDATES.md)

Games now includes the schedule. Discover, Data and Following complete the four tabs. Game Center has its own button. Press Up on a tab for Find. Score protection, cross-midnight viewing nights, catch-up, player comparisons and season-aware profiles share the same remote controls.

The stable APK is 1,451,281 bytes. SHA-256 `8b238d1f4fb1ea11fe0862ce03ff585759769fc76975ddaeee9f81c61a7968e9`. It retains the public signing identity and loads visible artwork on demand. The private Beta keeps its own data, signing identity and media packs. See [award coverage](PRIZES.md) for gaps. Some older tables, team badges and player photos remain unavailable. This release uses emulator testing. Earlier TV results below refer to their named builds.

## Private test history · SportDeck 1.1.0-beta.6 · version code 19 · `tv.sportdeck.live.beta`

This local [viewer Beta](BETA_110.md) has its own launcher, storage and signing key. During this test the stable app was 1.0.1. Beta updates require a separate APK.

Build 19 separates season and game totals into labelled columns in profiles, Discover, comparison panels and Game Center. It corrects 20 historical NBA designs and includes 70 [trophy and award images](PRIZES.md). Of 3,753 stored competition, award and year combinations, 1,294 have artwork and 2,459 use a category symbol. The [emulator results](VERIFICATION.md#beta-6-emulator-checks) cover the private APK only.

Build 18 groups [NBA player honours](CHAMPIONS.md#player-honours) by award and season across the catalog and both online feeds. [Emulator checks](VERIFICATION.md#beta-5-emulator-checks) cover the full list of Michael Jordan’s ten First Team selections. The physical TV remains on build 17.

Build 17 uses a single game status above the featured actions. The season picker is year-only and the award list links directly to winners. Date limits, retries and alternative rankings appear where a result is missing.

The physical TV upgraded from build 16 to build 17. The installed viewer’s SHA-256 matches the signed APK tested on [two emulators](VERIFICATION.md#beta-4-emulator-checks). The [TV record](VERIFICATION.md#beta-4-tv-checks) separates direct viewer checks from screenshots and input checks in an isolated copy. The [build 16 checks](VERIFICATION.md#beta-3-tv-checks) cover the earlier changes to portraits and team marks.

The only tabs are Games, Discover, Data and Following. Game Center is a separate button with six tools. The schedule and featured game share Games. [Remote shortcuts](REMOTE.md#top-bar) include viewing nights, score protection, profile scope, pair comparisons and an offline demonstration. Use [the regression checklist](EMULATOR_QA.md) for coverage, exceptions and repeatable tests. The optional crest pack is private. The source package contains only its recipe and index.

[Identity and language checks](IDENTITY_QA.md) include season boundaries, competition-specific awards, compound surnames, team codes, group titles and promotion or relegation notes. The local snapshot covers 152,296 references and 1,790 independent team profiles. The media review lists 602 missing artwork entries and 193 missing codes, with overlap. Twenty common user-facing terms have a shared English spelling check. Coverage varies by season and publisher.

Team columns use one line. The private pack covers 1,687 NBA team seasons in the current franchise catalog through 2025/26. It includes a transparent Celtics reproduction for the ten seasons ending in 1951–60. Historical reproductions vary in quality. History and awards are partial. Delayed scores require prior observations. Video overlays, background notifications, hardware decoding, remote latency and viewing distance are outside the emulator result.

## Public channel

Updated 2026-12-27 · SportDeck 1.0.1 · version code 47 · `tv.sportdeck.live`

## SportDeck 1.0.1

The [signed release](../../../releases/tag/v1.0.1) uses the existing update channel. See the [checks](VERIFICATION.md#101-checks) for coverage and limitations.

- Home uses nicknames consistently across the small NBA cards. Full labels remain on the hero, detail and accessible selection. Search previews no longer put a disc behind a loaded crest. Nine matching NBA designs support reviewed dark SVGs. Other historical art retains its source quality limits.
- Both profile types offer Timeline and By honour. A dated win stays selected through regrouping. Confirmed NBA athlete IDs connect the season catalog back to personal honours. [Award coverage](CHAMPIONS.md#逐项收录范围) now spans 21 competitions, 706 editions and 4,143 non-title recipient records.
- [Previous seasons](SOURCES.md#previous-seasons) reach 1946/47 for NBA regular-season data and rosters. Playoff draws still start in 1983/84. Across 2,331 historical queries, 2,095 have rows, 140 have no applicable statistic or group stage and 96 football assist queries remain unverified. See the [breakdown by edition](EMULATOR_QA.md#历史查询复核).
- Formation parsing handles more reported shapes. Uncertain positions keep the source list. The full-name list stays available when a pitch can be drawn.

## Previous release 1.0.0

The [1.0.0 release](../../../releases/tag/v1.0.0) carries the six-tab design into the stable app. Games combines results and fixtures. Discover links classic games, teams and players. Data includes search, teams, players, season selection, rankings, cumulative statistics where supported, draws and awards. The [remote guide](REMOTE.md) lists the controls.

All 29 competitions have score feeds. Historical identities and squads depend on edition coverage. [Season awards](CHAMPIONS.md#逐项收录范围) cover 13 competitions beyond team titles. The other 14 title competitions and two qualifying routes have no individual award series. Archive-only cards do not imply an online biography. Dark palettes are tied to a particular original image. The public APK loads remote art for visible records and does not include private Beta resources.

Use the stable app's [update screen](APP_UPDATES.md). Private Beta packages remain independent. The [1.0.0 checks](VERIFICATION.md#100-checks) use a dedicated Android TV emulator and desktop probes. No physical installation or new hardware measurements are claimed. The [historical Beta notes](BETA.md) record the design iterations. Create tags only for GitHub Releases.

## Tournament draws

Open [brackets](REMOTE.md#brackets) from Data or Match Center for 19 competitions. Historical requests run separately from live scores. [Source coverage](SOURCES.md#tournament-archives) varies by competition and season. When a request fails, the remaining results stay visible and the missing data can be retried.

## Image cache and rendering

A 96 MiB on-disk budget covers eligible competition, team and country logos. Other artwork retains 32 MiB. Source validators and cache exclusions still apply. Decoded badges use a separate memory pool and one working size across views. The cache screen shows usage and limits for both stores.

Home transitions use a smaller stadium layer while the text and badges retain their original resolution. The rankings map waits for a destination during rapid input. See [release checks](VERIFICATION.md#0142-checks) for measurements.

## Motion and playback

Focus, scores, match analysis and player controls now animate on the TV. Parallel matchday and replay controls retain their prior behavior. Physical checks combined real competition data with controlled score changes and local video. [Coverage and remaining checks](VERIFICATION.md#0142-checks) distinguish the signed app from the instrumented build.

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

The TV reads the schedule, checks eligible feeds and plays HLS natively. Down shows the score for three seconds. The score and video use independent clocks. The companion panel uses two timestamped scoreboard records, prioritizing pinned and live games. It reuses the player surface and requests scores only while open. Android versions below 10 use an overlay.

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

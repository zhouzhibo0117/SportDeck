# Project state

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

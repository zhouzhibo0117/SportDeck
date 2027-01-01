# Project state

## SportDeck 1.2.2 · version code 55 · `tv.sportdeck.live`

2027-01-01 · [Release](../../../releases/tag/v1.2.2) · [Verification](VERIFICATION.md#122-checks) · [Updates](APP_UPDATES.md)

The 120 short transitions use native drawing and the existing video overlays. The [remote guide](REMOTE.md#sportdeck-122) covers controls. New NBA shots are marked at their recorded location. Standings keep the full numeric gap and streak length. The [emulator checklist](EMULATOR_QA.md#game-and-navigation-motion) covers the two motion replays and distinguishes controlled video from live broadcasts.

## SportDeck 1.2.1 · version code 54 · `tv.sportdeck.live`

2027-01-01 · [Release](../../../releases/tag/v1.2.1) · [Verification](VERIFICATION.md#121-checks) · [Updates](APP_UPDATES.md)

The [remote guide](REMOTE.md#sportdeck-121) covers the live game panel, player stats and team logo animations. The [1.2.0 guide](REMOTE.md#sportdeck-120) covers the live score strip, feed choices, multiview, calendar counts and scoring lists. Charts match the teams' colours where available. The scoring log and the newest-first list share a clock column. Rankings identify the visible groups, and profiles distinguish season totals from team splits.

The public app updates an existing stable installation. [Private builds](BETA.md) use a separate package, signing key, settings and cache. Their [emulator checks](VERIFICATION.md#120-beta-3) apply to the named Beta builds. See the [release history](../CHANGELOG.md) for earlier versions.

## Team logo animations

Current marks for 30 NBA teams and 457 football clubs use [one-shot animations](REMOTE.md#motion-and-data). The board owns visibility, score history and selection. Android draws only the visible marks and returns each to its original bitmap. The football compiler runs locally at build time. See the [asset setup](DEVELOPMENT.md#local-crest-library) and [emulator checklist](EMULATOR_QA.md#team-logo-animations).

The emulator checklist uses controlled scores and archived identity data. The [Android 14 TV check](VERIFICATION.md#121-checks) sampled both moving and stationary crests. The pre-Android 10 drawing path remains unmeasured. Existing missing identity references remain tracked independently of the current crest collection.

## Live game panel

In full-screen [live video](REMOTE.md#live-video), Left opens team stats and game details in one column. Up and Down change pages. A second Left opens player stats. Up and Down then select a player, Left and Right switch teams, and Back restores the original page. Right or Back on that page returns to full screen. OK and Play/Pause control playback throughout. Protected scores and pending delayed data hide player stats. Missing values use a dash (–).

Right from full screen opens other games. The feed picker and score delay controls retain their horizontal shortcuts. See the [player checks](EMULATOR_QA.md#live-player-panels) for the emulator procedure. The [TV check](VERIFICATION.md#121-checks) covers one live NBA broadcast and recorded test data for both sports. Timing varies with the feed and connection.

## Tournament draws

Open [brackets](REMOTE.md#brackets) from Data or Match Center for 19 competitions. Historical requests run separately from live scores. [Source coverage](SOURCES.md#tournament-archives) varies by competition and season. When a request fails, the remaining results stay visible and the missing data can be retried.

## Image cache and rendering

A 96 MiB on-disk budget covers eligible competition, team and country logos. Other artwork retains 32 MiB. Source validators and cache exclusions still apply. Decoded badges use a separate memory pool and one working size across views. The cache screen shows usage and limits for both stores.

The signed APK includes offline team crests and competition logos. The [venue viewer](SOURCES.md#venue-photos-and-maps) retains the illustration when a requested photo fails verification. The rankings map waits for a destination during rapid input. Earlier measurements for the reduced stadium layer appear in the [0.14.2 checks](../../../blob/v1.1.2/docs/VERIFICATION.md#0142-checks).

## Motion and playback

Focus, scores, match analysis and player controls respect reduced motion. In Parallel matchday, protecting a game hides scoring markers and changes the left and right keys to one-minute steps.

Results can return from a single day to its original week. Auto Director uses the same halftime test as the score label. That keeps a close second half eligible for smart rotation and late-game cues.

Motion state belongs to the visible board. A new key can end a transition. Current selections, event identity and recorded values remain authoritative. [Motion controls](REMOTE.md#motion-and-data) cover the new day filter, scoring breakdown and companion scores.

## Home

The competition filter defaults to all 29 competitions. It applies to Home, Multiview and Auto Director. Games and Data retain the full catalogue. Focusing a top tab selects the page. Back restores the previous selection.

- On the home screen, in game details and when switching games, a completed quarter or first half can still have live coverage. The app checks the live board, both teams, kickoff, listing state and feed before offering playback.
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

The TV reads the schedule, checks eligible feeds and plays HLS natively. Down shows the competition, team crests and score for three seconds. Up opens the feed list with source identifiers and measured resolutions when available. The score and video use independent clocks. The companion panel prioritizes pinned and live games. Up to two cards show the competition, team crests, status and local start or score. The player measures a separate column next to the same video surface. Docking the feed picker moves its layout bounds and fades its contents. Only an eligible live game offers a switch. The current game stays in place during the check.

[Live rules](LIVE_RULES.md) use a numeric repository ID. The public key, rule format and revision checks are unchanged. The TV retains the last accepted rules after a failed check.

## App updates

[Application updates](APP_UPDATES.md) use a separate signing key and the stable release manifest. Checks run on request. The TV can reuse unchanged files with a matching delta. Full APKs are available through [app-updates](../../../tree/app-updates) and GitHub Releases. Android handles installation and confirmation.

The [release workflow](APP_UPDATES.md#channel-checks) checks the signed manifest, both APK routes and the URLs used by older clients. Only the legacy Fastly branch URL can raise a warning without failing the route checks. Results reflect the runner’s network.

Version 0.13.2 matches the signed descriptor to the latest stable release and reads fallback manifests by commit ID. Versions 0.13.0 and 0.13.1 still read branch URLs and can receive an older cached descriptor.

## Product decisions

- Football and NBA scores, personal TV use, English and Simplified Chinese.
- Latin player names and the same venue spelling in both languages.
- Separate club and national records. [Individual honours](CHAMPIONS.md#player-honours) require a player record.
- Team history loads up to five seasons per request. Missing records stay unreported.
- **Settings → About SportDeck** shows the installed version name. The updater compares numeric version codes. Its QR code identifies the project by name and topic. The six topics comprise 18 pages.

## Repository

[Controls](REMOTE.md) · [Build](DEVELOPMENT.md) · [Verification](VERIFICATION.md) · [Release history](../CHANGELOG.md) · [Contributing](../AGENTS.md)

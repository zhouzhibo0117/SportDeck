# Data sources

## Live video

[Signed updates](LIVE_RULES.md) use the [live-rules branch](../../../tree/live-rules). The TV requests files by repository ID. On failure it resolves the public repository name in memory for the jsDelivr mirrors. Requests omit match IDs and viewing history. Two verified revisions are retained on the TV.

SportDeck refreshes the [JRS address bulletin](https://www.jrs0.com/) during live discovery, at most twice a day under normal conditions. It reads the newest dated list of numbered JRS domains, upgrades the roots to HTTPS and checks the schedule structure. The last working site and [JRS33](https://www.jrs33.com/) are fallbacks. A failed lookup can trigger an earlier refresh after a ten-minute cooldown. A refusal or rate limit stops that attempt.

A schedule change cannot authorize new match or media hosts. A live score must match one schedule row by competition, Beijing kickoff time and both teams in home and away order. SportDeck rechecks the match title and selected channel. Numbered Chinese HD Q and M feeds are eligible. Unknown and streamer-labelled channels are excluded.

The TV uses Android System WebView to read the public schedule and select a channel. Media requests in the reader are blocked. A compatible anonymous HTTPS HLS playlist is checked before the watch button appears. Android MediaPlayer connects directly to the provider. The app keeps temporary playback URLs in memory and does not relay the stream through another device.

The check accepts a live media playlist or a master playlist with up to six children. A trusted master may name a child playlist on a bundled distribution host or a specific CDN host from a signed update. The channel menu cannot use that host directly. The check validates segment and initialization URLs without fetching video. It rejects protected and finished playlists.

Discovery can try one alternate if the first feed is missing or invalid. A refusal or rate limit ends the attempt. Android handles subsequent playback requests, redirects and playlist refreshes. A feed can go offline after it passes the check.

The in-memory schedule lasts two minutes. Up to three recent games can reuse a checked playlist for one minute. During playback, the TV can check a nearby feed or a highlighted channel before the viewer presses **OK**. If the first Chinese feed is below 1080p, a muted native player can read another feed's dimensions while the current game continues. The probe never starts playback.

Listings, hosts and feed quality can change. A missing system WebView, access restrictions, protected playlists or an unrecognized page can leave a game without video. The provider controls availability. The MIT license does not grant rights to broadcasts.

## Scores and results

ESPN provides public JSON for its sports pages. Responses vary by sport, event, region and season. The service has no uptime or update guarantee for this project. An event is identified by the competition slug and event ID. The home and away sides are joined by ID, independent of their order in a payload.

[Premier League](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard) · [NBA](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard) · [NBA summary](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event=401910132)

| Competition | ESPN sport and slug |
| --- | --- |
| Bundesliga | soccer/ger.1 |
| NBA | basketball/nba |
| Premier League | soccer/eng.1 |
| Serie A | soccer/ita.1 |
| LaLiga | soccer/esp.1 |
| Ligue 1 | soccer/fra.1 |
| Champions League | soccer/uefa.champions |
| World Cup | soccer/fifa.world |
| EURO | soccer/uefa.euro |
| Europa League | soccer/uefa.europa |
| Conference League | soccer/uefa.europa.conf |
| Nations League | soccer/uefa.nations |
| FA Cup | soccer/eng.fa |
| EFL Cup | soccer/eng.league_cup |
| Copa del Rey | soccer/esp.copa_del_rey |
| DFB-Pokal | soccer/ger.dfb_pokal |
| Coppa Italia | soccer/ita.coppa_italia |
| Coupe de France | soccer/fra.coupe_de_france |
| EURO Qualifiers | soccer/uefa.euroq |
| WCQ Europe | soccer/fifa.worldq.uefa |
| Asian Cup | soccer/afc.asian.cup |
| Club World Cup | soccer/fifa.cwc |
| Copa América | soccer/conmebol.america |
| MLS | soccer/usa.1 |

Dates are displayed in the television's time zone. ESPN day requests use the US Eastern calendar. An eight-digit search requests only the provider dates that intersect the selected local day. Results are deduplicated and sorted by kick-off. A partial response keeps available games and offers a retry. The main schedule includes the provider window plus the preceding NBA day. Month and team searches have their own results. They do not replace the live board.

- Weekly results use [Premier League results](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard?dates=20261213) · [NBA results](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates=20261215).
- Standings use [Premier League](https://site.api.espn.com/apis/v2/sports/soccer/eng.1/standings) · [World Cup groups](https://site.api.espn.com/apis/v2/sports/soccer/fifa.world/standings) · [NBA conferences](https://site.api.espn.com/apis/v2/sports/basketball/nba/standings).
- Leaders use [Football scoring and assists](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/statistics) · [NBA per-game statistics](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete?limit=20&sort=offensive.avgPoints:desc).
- Match details use [Football box score](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/summary?event=401879207) · [NBA box score](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event=401910116).
- Added-time ordering can be checked against [Paderborn vs Elversberg](https://www.espn.com/soccer/match/_/gameId/401884701) · [Scoreboard](../tests/fixtures/result-401884701.json) · [Lineups and events](../tests/fixtures/formation-401884701.json).

## Tournament archives

[SeasonFeed](../core/src/main/java/tv/sportdeck/SeasonFeed.java) joins both calendar years for split football seasons and checks the season field on each event. A delayed tournament keeps its edition year. For example, the [2023 Club World Cup calendar](https://site.api.espn.com/apis/site/v2/sports/soccer/fifa.cwc/scoreboard?dates=2023&limit=280) includes two editions. European qualifying cycles use the finals year. Nations League queries include the following spring for late promotion and relegation play-offs. NBA and MLS load playoff months. The NBA window covers the delayed 2020 and 2021 playoffs. A regular-season game can include playoff metadata for the same teams. Its phase takes precedence.

The [draw](../core/src/main/java/tv/sportdeck/Bracket.java) uses competition and event IDs, then matches team IDs within the same season. A two-leg tie uses the aggregate in the feed or two confirmed leg scores. Replays, shootouts and best-of series retain their own outcomes. Third-place and relegation games have no route to the title. Qualification before a group stage has a separate path. Missing or disputed routes stay open.

For a past single-leg domestic cup game still marked scheduled, [ArchiveScore](../core/src/main/java/tv/sportdeck/ArchiveScore.java) requires matching team IDs, score, scoring log, winner flags and a subsequent round featuring only the winner. This correction applies to the season archive. The live scoreboard keeps the original status.

The app caches up to five completed queries in memory. A failed slice leaves the remaining results visible with a retry action. Older editions, qualifying rounds, administrative decisions and unannounced draws can have gaps. [Run the archive checks](DEVELOPMENT.md#setup) with `python3 tools/harness.py brackets`.

## Match analysis

The [calculation code](../core/src/main/java/tv/sportdeck/Advanced.java) leaves missing data and invalid denominators blank.

| Statistic | Calculation |
| --- | --- |
| Shot accuracy and conversion | Shots on target or team goals divided by attempts |
| Passing, long balls, crosses and tackles | Successful actions divided by attempts |
| NBA effective field goal percentage | (FGM + 0.5 × 3PM) / FGA |
| NBA true shooting percentage | PTS / (2 × (FGA + 0.44 × FTA)) |
| Offensive rebound percentage | OREB / (OREB + opponent DREB) |
| Free throw rate | FTA / FGA |
| Estimated possessions | FGA + 0.44 × FTA − OREB + turnovers |
| Offensive rating | 100 × PTS / estimated possessions |

Football intervals count distinct event IDs from the summary and commentary. Added time stays in its period. The pitch uses supplied coordinates only when the provider flags a shot map. Unlocated attempts may still count in the interval totals. Shootout kicks are separate from the match score. Shot conversion and shots on target describe observed outcomes. No expected-goals model is used.

NBA shot charts omit free throws, heaves and out-of-range positions. The [clutch filter](https://www.nba.com/cavaliers/news/features-darius-garland-clutch-250219) uses a margin of five points or fewer immediately before a score in the final five minutes of the fourth quarter or overtime. An unanswered run stops at a period boundary, opposing score or correction. Five-player units require reconciled starters, substitutions, score and minutes. The tolerance of 65 seconds covers rounded box scores. On/off numbers are raw point differentials.

Rest days count full Eastern calendar days between two games in the same competition. Availability is displayed only when reported. Prematch reports exclude timestamps later than kickoff. Where a player ID and time are available the latest applicable status takes precedence. Ranking scenarios use the current table and show arithmetic for unplayed matches. The table may already reflect a live fixture. SportDeck avoids adding its score a second time. See the [UEFA league phase](https://documents.uefa.com/r/Regulations-of-the-UEFA-Champions-League-2026/27/Article-17-Match-system-league-phase-Online), [World Cup groups](https://gpcustomersupportfwc2026.tickets.fifa.com/hc/en-gb/articles/28784798873117-10-What-is-the-format-for-the-FIFA-World-Cup-2026-tournament) and [NBA format](https://www.nba.com/news/faq). Official standings settle tie-breaks. Parallel matchday standings use only the selected football games and the 3/1/0 convention.

## Profiles and titles

Search uses the [ESPN index](https://site.api.espn.com/apis/search/v2?query=Jamal%20Murray&limit=15). Player form comes from the athlete overview, for example [Jamal Murray](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/3936299/overview) and [Harry Kane](https://site.api.espn.com/apis/common/v3/sports/soccer/athletes/142200/overview). A listed next game does not establish an appearance.

- Player records use [NBA profiles](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/3936299) · [Football profiles](https://site.api.espn.com/apis/common/v3/sports/soccer/athletes/323790).
- Team records use [Current roster](https://site.api.espn.com/apis/site/v2/sports/soccer/ger.1/teams/132/roster) · [Season records](https://site.api.espn.com/apis/site/v2/sports/soccer/ger.1/teams/132?season=2025) · [TheSportsDB team search](https://www.thesportsdb.com/api/v1/json/123/searchteams.php?t=Bayern_Munich).
- Player history uses [Biography and awards](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/3936299/bio) · [NBA seasons](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/3936299/stats) · [Football seasons](https://site.api.espn.com/apis/common/v3/sports/soccer/athletes/312146/stats?league=uefa.euro&team=164).
- Secondary matches use [TheSportsDB documentation](https://www.thesportsdb.com/docs/api) · [Player search](https://www.thesportsdb.com/api/v1/json/123/searchplayers.php?p=Nico%20Williams) · [Individual honours](https://www.thesportsdb.com/api/v1/json/123/lookuphonours.php?id=34179705).
- Team titles are checked against [Champions index](CHAMPIONS.md) · [Final league standings](https://site.api.espn.com/apis/v2/sports/soccer/eng.1/standings?season=2025) · [EURO final](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.euro/scoreboard?dates=20240714) · [UEFA champions](https://www.uefa.com/uefachampionsleague/history/winners/) · [NBA champions](https://www.nba.com/news/history-nba-champions).

The team archive requests up to five seasons per selection. The provider can return no record or a different season. SportDeck rejects conflicting team IDs and years. It distinguishes empty results from failed requests. [Historical coverage](CHAMPIONS.md#historical-coverage) describes the separate title index.

Football biographies and season tables use sport-scoped team IDs, competition types and provider flags. A team without enough evidence stays unclassified. Player records depend on the biography, career summary and selected competition returned by the provider.

The [player honours index](CHAMPIONS.md#player-honours) supplies verified records even when a provider omits awards. For example, [Rodri’s biography](https://site.api.espn.com/apis/common/v3/sports/soccer/athletes/231828/bio) returned team history without honours. The alternate search result had a different date of birth. SportDeck rejected the match. Only Rodri has a local record in 0.11.2. Other players still depend on provider coverage.

Career links use a team ID and a supported competition. Multiple spells with the same team share a row. Missing years stay visible as gaps. A team without a reliable link remains readable.

## Images and fixtures

See the [media index](MEDIA.md) for identity checks and trophy links. ESPN supplies logos, NBA photos and some arenas. For selected football clubs without a usable badge, an explicit mapping links the ESPN ID to a FotMob crest. Cross-check the team and fixture before adding a mapping. Examples include the [Coupe de France](https://www.fotmob.com/leagues/134/matches/coupe-de-france) and [Castanet crest](https://images.fotmob.com/image_resources/logo/teamlogo/293333.png). Unverified teams keep an abbreviation. The APK contains names and identifiers. It fetches visible artwork on demand. Venue sources include [The Stadium Guide](https://www.stadiumguide.com/) and organizer or club sites. The [HTTPS allowlist](../core/src/main/java/tv/sportdeck/Web.java) restricts downloads. An [NBA thumbnail](https://a.espncdn.com/combiner/i?img=/i/headshots/nba/players/full/3936299.png&w=300&h=218) is tried before the full portrait. Player names keep source spelling and accents in both languages.

- Roster references include [Bayern Munich](https://www.fotmob.com/teams/9823/squad/bayern-munchen) · [Werder Bremen](https://www.fotmob.com/teams/8697/squad/werder-bremen) · [Inter](https://www.fotmob.com/teams/8636/squad/inter) · [Lecce](https://www.fotmob.com/teams/9888/squad/lecce) · [Catalog](../app/src/main/assets/names.tsv).
- Portrait references include [Nico Williams](https://www.fotmob.com/players/1202110/nico-williams) · [Cole Palmer](https://www.fotmob.com/en-GB/players/1096353/cole-palmer).
- Formation examples use [Bayern vs Bremen](https://www.espn.com/soccer/match/_/gameId/401884700) · [Fixture](../tests/fixtures/formation-401884700.json) · [Lecce vs Inter](https://www.espn.com/soccer/match/_/gameId/401874996).
- Other reviewed sources include [Bara Ndiaye](https://www.fotmob.com/players/1798782/bara-ndiaye) · [Noah Codjo-Evora](https://www.fotmob.com/players/1845066/noah-codjo-evora) · [Olaf Gorter](https://www.fotmob.com/players/1414124/olaf-gorter) · [Konan N’Dri](https://www.fotmob.com/players/1027594/konan-ndri) · [Tiago Gabriel](https://www.fotmob.com/players/1574492/tiago-gabriel) · [Marcus Thuram](https://www.fotmob.com/players/621562/marcus-thuram) · [Curtis Jones](https://www.fotmob.com/players/933768/curtis-jones) · [Paul Erevbenagie](https://www.fotmob.com/players/2155106/paul-erevbenagie).

Test fixtures are compact response extracts. Source links identify provenance. Rights to logos, data and portraits remain with their owners. See also [Gradle Wrapper license](../gradle/wrapper/LICENSE) · [JSON-java](https://github.com/stleary/JSON-java).

### Venue photos and maps

Both languages display the full Latin-script venue name from the event, including diacritics. If it is unusable, SportDeck tries the short name and then omits the label. Local venue IDs still select map coordinates and photographs. Display names never determine the host.

The venue index pairs each sport and venue ID with a photo URL when available. It includes 64 football grounds. NBA arenas can also use the ESPN venue image service. SportDeck draws a football stadium or basketball arena while loading and when a photo is missing. The drawings are illustrative.

Offline maps use public-domain [Natural Earth](https://www.naturalearthdata.com/about/terms-of-use/) coastlines, boundaries and rivers. A game uses the venue ID. A team uses its sport and provider ID. A player uses the team attached to the selected record. The 156 club entries cover the NBA, MLS and the five major European football leagues. National teams and records without a known club fall back to the competition region. No location permission or online map service is needed.

Run `python3 tools/atlas.py ne_50m_land.zip ne_50m_admin_0_countries.zip ne_50m_rivers_lake_centerlines.zip` with the original [land](https://naturalearth.s3.amazonaws.com/50m_physical/ne_50m_land.zip), [country](https://naturalearth.s3.amazonaws.com/50m_cultural/ne_50m_admin_0_countries.zip) and [river](https://naturalearth.s3.amazonaws.com/50m_physical/ne_50m_rivers_lake_centerlines.zip) archives to regenerate `Land.java`.

City coordinates in `names.tsv` are approximate. Sources include [Natural Earth populated places](https://www.naturalearthdata.com/downloads/10m-cultural-vectors/10m-populated-places/) and [GeoNames](https://www.geonames.org/) under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). The club index rounds coordinates to two decimals and adds provider IDs and bilingual names.

## Typefaces

SportDeck includes two font families under the SIL Open Font License 1.1. The APK carries both notices in its fonts directory.

| Family | Use | Source and licence |
| --- | --- | --- |
| Inter 4.001 | Latin text, player names and small numbers | [Google Fonts](https://github.com/google/fonts/tree/main/ofl/inter) · [Inter licence](../app/src/main/assets/fonts/OFL-inter.txt) |
| Barlow Condensed 1.408 | Bold figures and ExtraBold scores | [Google Fonts](https://github.com/google/fonts/tree/main/ofl/barlowcondensed) · [Barlow licence](../app/src/main/assets/fonts/OFL-barlowcondensed.txt) |

Android supplies Chinese glyphs. Neither family requires a network request. The [build guide](DEVELOPMENT.md#typography) describes the bundled files.

## Local storage

SportDeck requests internet access. Starting with 0.13.0, it also declares the Android package installation permission for [user-initiated app updates](APP_UPDATES.md). GitHub serves signed metadata and downloads. jsDelivr can serve a copy of the metadata. The app downloads into its private cache. Private preferences hold language, theme, layouts, Home competition keys, follows, pinned matches, recent subjects and targets. The TV also keeps a short list of schedule roots, the last working root and bulletin timestamps. Search text is sent to ESPN on submission. The app stores no account, analytics identifier or advertising profile. Scoreboard files expire within 24 hours.

The TV uses up to 96 MiB of app-private file data for eligible ESPN competition logos, team crests and flags, plus mapped FotMob team crests. The per-image limit is 512 KiB. The competition cache also accepts ESPN’s specific NBA and numeric soccer logo resize URLs. Theme variants have separate keys and share the same budget. Another 32 MiB covers photos and other artwork. Writes evict the least recently used files first. Temporary writes and filesystem allocation can add overhead. Decoded logos use up to one twelfth of the app heap, capped at 20 MiB. Other images use the balance of a combined one-fifth heap budget, capped at 24 MiB for that pool. The logo loader shares a single decode across list and profile sizes. Hiding the app releases photos and trims logos to half their budget. Memory pressure can evict both pools.

Freshness follows server directives with a seven-day ceiling. Logos with validators can remain on disk after expiry. The TV sends a conditional request before reuse. A 304 response reuses the local bytes. Failed validation leaves the placeholder in place. Private, no-store and no-cache responses are excluded. **Settings → Image cache** clears both stores and keeps preferences.

### Playback score and event coverage

While video is open, Down shows the last available score. If the snapshot is at least ten seconds old, a single scoreboard request can refresh it. Requests are limited to one every ten seconds. Results must match the competition, event and both teams. A failed request leaves the original time on screen. The strip expires after three seconds even if a response arrives later.

A located basketball shot needs a period and a player from the same team to appear in that player's breakdown. Made and missed counts must fit the published field goals. Total attempts can exceed the number of located shots. A football replay preserves the order of added-time goals at the half boundary and runs through the last scoring event. Shootouts stay separate.

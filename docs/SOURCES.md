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

[ESPN team 384](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/teams/384) supplies the full name `Crystal Palace`, the short display name `C Palace` and the code `CRY`. The [club’s match report](https://www.cpfc.co.uk/news/match-reports/report-highlights-palace-draw-at-villa-after-hosts-late-fightback/) uses Palace in prose. The [Premier League match listing](https://www.premierleague.com/en/news/1323338/crystal-palace-shock-man-utd-with-last-gasp-win) uses CRY. English match cards choose the full name when it fits at the design size, Palace in narrow slots and CRY for a code. Unreviewed initial contractions such as D. Dresden fall back to the full name. No display label changes a stored club identity.

An NBA scoreboard can report the current venue name for an older game. For ESPN venue 1841 and the two known names, [the operator’s naming announcement](https://aegworldwide.com/press-center/press-releases/aeg-and-cryptocom-lead-future-creative-capital-sports-music-and) dates the change from Staples Center to Crypto.com Arena to December 25, 2021 in Los Angeles. SportDeck uses midnight Pacific time as the date boundary. Unknown times, other venues, other sports and unrelated labels retain the provider value.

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

Games uses the television’s local time zone. A day lookup requests intersecting US Eastern dates. A week uses one or two provider month slices, since the scoreboard rejects arbitrary date ranges. A local month adds only the adjacent provider days needed at its edges. The app filters by local kickoff, deduplicates by competition and event, and merges current board entries for display. A capped slice (280 games), a skipped malformed record or a failed request flags incomplete data. The user can retry without clearing other competitions. These requests never populate the live board.

Season selection uses a tournament edition or the closing year of a split season. The NBA provider accepts the closing year, European club competitions typically expect the opening year. SportDeck validates response competition, season and phase. For football leaders with inconsistent response headers, the feed checks the player’s season record, goals and assists. Ambiguous data remains unavailable. See [Beta coverage](BETA.md).

Classic game facts are stored as a small in-code index. The `classics` probe verifies the 30 event identities, dates, game results, teams, selected player IDs and 60 performance lines. Discover ranks recent games locally using game state, recency, score margin, shared teams and follows. Its team and player grid mixes dated results, live snapshots and top-three rankings. Missing positions use visibly labelled classic performances. There is no audience or search-volume feed.

- Games can query monthly scoreboards for the [Premier League](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard?dates=202612&limit=280) and [NBA](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates=202612&limit=280).
- Standings use [Premier League](https://site.api.espn.com/apis/v2/sports/soccer/eng.1/standings) · [World Cup groups](https://site.api.espn.com/apis/v2/sports/soccer/fifa.world/standings) · [NBA conferences](https://site.api.espn.com/apis/v2/sports/basketball/nba/standings).
- Leaders use [Football scoring and assists](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/statistics) · [NBA per-game statistics](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete?limit=100&sort=offensive.avgPoints:desc&seasontype=2).
- Match details use [Football box score](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/summary?event=401879207) · [NBA box score](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event=401910116).
- Added-time ordering can be checked against [Paderborn vs Elversberg](https://www.espn.com/soccer/match/_/gameId/401884701) · [Scoreboard](../tests/fixtures/result-401884701.json) · [Lineups and events](../tests/fixtures/formation-401884701.json).

## Teams and players

The team and player directories read [competition teams](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.fa/teams?limit=500) and [team rosters](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/teams/13/roster). A matching table can supply the teams, including both NBA conferences. Historical league membership comes from the selected season's table. Some cup endpoints echo this year's teams when asked for earlier editions. SportDeck rejects those responses. When available, same-edition ranking entries and, for Latest only, known fixtures can form a partial list.

[SquadFeed](../core/src/main/java/tv/sportdeck/SquadFeed.java) validates the team and the requested provider year. For example, [Arsenal's 2011/12 roster](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/teams/359/roster?season=2011) uses the opening year. A dated NBA roster can be empty, so explicitly selected NBA editions use [regular-season participants](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete?limit=180&isqualified=false&sort=offensive.points:desc&season=2012&seasontype=2&page=1). The app checks page numbers, stage, year and the final count of unique player IDs. These records can omit inactive signings and players missing from the provider's archive. A traded player appears in each documented squad and once in the competition-wide list.

The preview retries a ranking, directory or roster page once on a socket timeout, socket error or unexpected end of stream. An interrupted worker stops before retrying. A failed current NBA directory request keeps available teams and adds missing IDs from the bundled catalog. The list remains marked partial. This fallback supplies neither players nor historical team membership.

Latest and football squads are requested as needed. All teams reads up to 48 clubs per batch with two concurrent roster jobs. Further batches require a selection. The in-memory directory covers a single competition and season for ten minutes. Portraits and marks load for visible rows only.

## Scoring and eligibility

On a latest standings request, a new competition header can accompany last season’s completed rows. SportDeck compares the years on the populated tables, uses their common year for the label and rejects conflicting groups. Explicit historical queries still require the requested year. Empty football rankings keep the requested edition visible and offer the season picker.

The 2021 Copa América standings and player queries use provider key 2020. The scoreboard is requested for calendar year 2021 and its events also carry season key 2020. The public selector and bracket keep the 2021 edition.

For a Club World Cup edition with a verified competition ID and year but no standings, OK opens that edition's bracket. The 2005–2023 samples have no group table. An unknown year or a failed request still leaves retry available.

When a partial historical NBA sample is out of order, [NbaPages](../core/src/main/java/tv/sportdeck/NbaPages.java) fetches the remaining pages using the original query. The app requires a consistent regular season, league, column layout, page counts and unique player IDs. A failed or incomplete response leaves the ranking unavailable. This fallback is bounded to eight pages and 800 athletes.

[NBA leaders](../core/src/main/java/tv/sportdeck/NbaLeaders.java) request regular-season records. [Totals](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete?limit=100&isqualified=false&sort=offensive.points:desc&season=2007&seasontype=2) come from count fields with no per-game appearance filter. Completed-season averages are ordered using unrounded counts and games when available. Historical qualification uses [past games and counting-stat thresholds](https://www.basketball-reference.com/about/rate_stat_req.html) through 2012/13 and [NBA minimums and leader exceptions](https://www.nba.com/stats/help/statminimums) for recent seasons. Lockout schedules and the uneven 2019/20 schedule use separate thresholds. The default current-season rate query uses the provider’s qualified list.

A table has up to 100 leaders. For completed seasons, an unseen player cannot have more than the last count in a descending sample. Dividing that bound by the lowest applicable game threshold gives the highest possible rate for an unseen eligible player. The table stops before ties with that bound. Where a count alone could qualify an unseen player, the incomplete sample is rejected. See [the optional probe](../core/src/test/java/tv/sportdeck/NbaTotalsProbe.java).

[Player season records](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/3202/stats) join averages and totals by season, team ID and team slug. For a traded player, the published combined season takes precedence over stints. Career summaries use each source category’s own totals row. Percentages remain percentages. [Team scoring](https://site.api.espn.com/apis/v2/sports/basketball/nba/standings?season=2012) uses points for and against checked against games played and any available average. Missing totals stay empty.

## Tournament archives

[SeasonFeed](../core/src/main/java/tv/sportdeck/SeasonFeed.java) joins both calendar years for split football seasons and checks the season field on each event. A delayed tournament keeps its edition year. For example, the [2023 Club World Cup calendar](https://site.api.espn.com/apis/site/v2/sports/soccer/fifa.cwc/scoreboard?dates=2023&limit=280) includes two editions. European qualifying cycles use the finals year. Nations League queries include the following spring for late promotion and relegation play-offs. NBA and MLS load playoff months. The NBA window covers the delayed 2020 and 2021 playoffs. A regular-season game can include playoff metadata for the same teams. Its phase takes precedence.

The [draw](../core/src/main/java/tv/sportdeck/Bracket.java) uses competition and event IDs, then matches team IDs within the same season. A two-leg tie uses the aggregate in the feed or two confirmed leg scores. Replays, shootouts and best-of series retain their own outcomes. Third-place and relegation games have no route to the title. Qualification before a group stage has a separate path. Missing or disputed routes stay open.

For a past single-leg domestic cup game still marked scheduled, [ArchiveScore](../core/src/main/java/tv/sportdeck/ArchiveScore.java) requires matching team IDs, score, scoring log, winner flags and a subsequent round featuring only the winner. This correction applies to the season archive. The live scoreboard keeps the original status.

The app caches up to five completed queries in memory. A failed slice leaves the remaining results visible with a retry action. Older editions, qualifying rounds, administrative decisions and unannounced draws can have gaps. [Run the archive checks](DEVELOPMENT.md#setup) with `python3 tools/harness.py brackets`.

### Early NBA playoffs

Current [scoreboards](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates=200705&limit=280) can label multiple early rounds simply as playoffs. The [series index](../core/src/main/java/tv/sportdeck/NbaPlayoffs.java) identifies the participants and outcome of 375 series between 1984 and 2008. [First-round history](https://www.nba.com/magic/history-no-1-vs-no-8-nba-playoffs-20200810) distinguishes best-of-five through 2002 from best-of-seven beginning in 2003. The selector starts with the 1984 postseason because earlier formats have no verified complete draw here.

The [corrections](../core/src/main/java/tv/sportdeck/NbaPlayoffCorrections.java) use playoff home rows from [FiveThirtyEight’s NBA game log](https://github.com/fivethirtyeight/data/tree/master/nba-elo). They cover 14 missing and 13 conflicting games. Results with no usable ESPN event link are marked **Score only**. The local match reference keeps the source date and original team code. It never triggers a summary request. Cross-checks include the [1991 Knicks game](https://www.basketball-reference.com/boxscores/199104300NYK.html), [NBA June history](https://www.nba.com/news/history-this-date-in-nba-june) and the [2006/07 review](https://www.nba.com/news/history-season-review-2006-07).

### Football archives

[Historical stage names](../core/src/main/java/tv/sportdeck/FootballStages.java) handle MLS playoff labels, early Champions League stage aliases and the [changing World Cup format](https://www.fifa.com/en/tournaments/mens/worldcup/articles/world-cup-format-evolution-change-history-1930-2026). The 1950 final group and the second group stages of 1974, 1978 and 1982 have no elimination links. The [2002/03 Champions League](https://www.uefa.com/uefachampionsleague/news/0250-0c50f0fd6e93-36ba6418ec72-1000%E2%80%932002-03-shevchenko-spot-on-for-milan/) cross-check covers the semifinals and the [final shootout](https://www.uefa.com/newsfiles/UCL/2002/1045288_FR.pdf).

[Historical European Championship games](../core/src/main/java/tv/sportdeck/FootballEuro.java) fill the 1960–2000 gap with confirmed civil dates and results from the public-domain [OpenFootball tournament archive](https://github.com/openfootball/euro/tree/88d150a6c8db43925ea327b87e990f653c999b11). Additional sources cover [1984 dates](https://www.rsssf.org/tables/84e-full.html), [1992 dates](https://www.rsssf.org/tables/92e-full.html) and [Italy’s 1968 semifinal and replay](https://www.uefa.com/uefaeuro/history/news/026b-12acedaf815c-3e8615077509-1000--italy-s-previous-euro-semi-finals/). Records with unknown kickoff times stay outside timed game queries. They are available by tournament and round.

Targeted fixes for MLS 2004 and 2005 follow the [league playoff log](https://images.mlssoccer.com/image/upload/fl_attachment/prd-league/qpyatsqk5xbgwxbqe52y.pdf#page=13). For the 2007 Asian Cup, see the [tournament results](https://www.rsssf.org/tables/07asch.html) and [AFC tournament review](https://www.the-afc.com/en/national/afc_asian_cup/news/iraqs_2007_afc_asian_cup_fairytale_1.html). Corrections for missing shootouts require the competition, season, date, event, both teams and goals to agree. Existing shootout scores are preserved.

### Historical player photos

[The reviewed ID pairs](../core/src/main/java/tv/sportdeck/NbaPortraits.java) cover 53 retired NBA players. The cross-check used [ESPN profiles](https://site.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/366), [NBA historical player IDs](https://github.com/swar/nba_api/blob/master/src/nba_api/stats/library/data.py), [an ID crosswalk](https://github.com/djblechn-su/nba-player-team-ids/blob/master/NBA_Player_IDs.csv) and official player pages such as [Allen Iverson](https://www.nba.com/stats/player/947/shooting). An NBA ID and an ESPN athlete ID belong to different namespaces. The app checks the sport, ESPN ID, full name and any available date of birth. It accepts the corresponding [NBA portrait](https://cdn.nba.com/headshots/nba/latest/260x190/947.png) only if the image still matches the reviewed file. Some official URLs return a silhouette and are excluded. Portraits depict the individual, without a guarantee of the season or uniform. Images are fetched for visible rows and are not included in the source archive.

## Previous seasons

The 1.0.1 archive is keyed by competition, closing year and metric. The query selector previously stopped at 1990 for NBA regular-season data. Earlier ESPN results can omit an entire division or return an empty roster. Moving only the year limit would expose incomplete tables. Basketball season 1947 denotes 1946/47, including the early BAA seasons. The playoff draw has a separate 1983/84 starting point.

- [Basketball Reference season data](https://github.com/sumitrodatta/bball-reference-datasets/tree/master/Data) supplies team and opponent totals and [player totals](https://github.com/sumitrodatta/bball-reference-datasets/blob/master/Data/Player%20Totals.csv). Compare wins and losses with [FiveThirtyEight game logs](https://github.com/fivethirtyeight/data/tree/master/nba-elo). Use chronological regular-season games for streaks and the last ten. Retain the season source for points when logs differ. The roster covers players with appearances, including all listed clubs on trades. One athlete's totals count once in a leaderboard.
- Of 640 team seasons, 621 also appeared in the ESPN comparison. The five teams in the [1949/50 Central Division](https://site.api.espn.com/apis/v2/sports/basketball/nba/standings?season=1950) and Seattle in 1970/71 through 1983/84 account for 19 omissions. Keep the original Baltimore and Denver clubs distinct from the later franchises. Use period team IDs, display names and reviewed logos where available. An unlinked player opens a local season record. Never substitute a same-name portrait.
- [Qualification criteria](https://www.basketball-reference.com/about/rate_stat_req.html) vary by period. The archive orders averages as exact fractions before display rounding, retains ties through rank 100 and allows total rankings without a per-game minimum. Rebounds start in 1950/51. Steals and blocks start in 1973/74. A dash indicates an unrecorded statistic.
- The catalog stores one `early.table` and one `early.nba` row per closing year. The latter contains ten semicolon-separated columns with aligned values separated by tildes. The fields are base-36 player key, clubs joined with +, verified athlete ID if known, games, points, rebounds, assists, steals, blocks and position. `early.names` resolves the key in blocks of 100. The roster, player page, average and total rankings share these records.
- A football `leaders` entry can contain just the verified leaders. Preserve the source's coverage and all recorded ties. Exclude entire all-zero historical placeholders. Distinguish a missing metric, an edition with no group stage, an edition mismatch and a failed request. Avoid substituting another year or inferring assists from goals.

| Code | Football source and scope | Boards |
| --- | --- | ---: |
| W | Season tables, including [2011/12 cup records](https://en.wikipedia.org/wiki/2011%E2%80%9312_Copa_del_Rey). Check the edition, tournament and player clubs. | 83 |
| F | [Foot Mercato](https://www.footmercato.net/) competition and season tables | 52 |
| U | [UEFA player rankings](https://compstats.uefa.com/v1/player-ranking?competitionId=1&limit=50&offset=0&seasonYear=2012&stats=goals). The 2011/12 Champions League leader has 14 goals. | 26 |
| D | [Deux-Zéro](https://www.deux-zero.com/coupe-de-france/buteurs-epreuve/edition/2002-2003) French cup scorers from the round of 64 | 12 |
| I | [FIFA World Cup assist leaders](https://www.fifa.com/es/tournaments/mens/worldcup/canadamexicousa2026/articles/maximos-asistentes-de-la-copa-mundial-2026) from 1966 to 1998, including joint leaders. Use FIFA's own definition consistently. Earlier tournaments predate that series. | 9 |
| P | [German cup top scorers](https://en.wikipedia.org/wiki/DFB-Pokal_top_scorers), leaders only | 4 |
| S | Statbunker assists for [the 2007 Club World Cup](https://www.statbunker.com/competitions/MostAssists?comp_id=221) and [the 2003/04 FA Cup](https://statbunker.com/competitions/MostAssists?comp_id=168) | 2 |
| B | [BeSoccer 2016 Copa América assists](https://www.besoccer.com/competition/rankings/copa_america/2016/assists) | 1 |

Check [coverage and remaining gaps](EMULATOR_QA.md#historical-coverage) against the captured results. Historical factual data is separate from raw responses, media, fonts and licensing. Review the applicable terms before redistributing additional datasets.

## Historical teams

[NBA identities](../core/src/main/java/tv/sportdeck/HistoricalTeams.java) use the ESPN team ID and season **ending** year. Archived standings, player leaders, game cards, playoff draws and the champions list keep that ID for data joins. A completed player stint shows the badge of its last season. Separate city or name periods remain separate even when the ID is unchanged. The historical mapping covers the 30 active NBA franchises through 2025/26, including their earlier NBA names. The rankings browser starts at 1989/90. The [champions index](CHAMPIONS.md) goes further back.

| ESPN ID | Team by closing year | Cross-check |
| --- | --- | --- |
| 3 | Charlotte Hornets 1989–2002, New Orleans Hornets 2003–05, New Orleans/Oklahoma City Hornets 2006–07, New Orleans Hornets 2008–13, New Orleans Pelicans from 2014 | [2002 standings](https://site.api.espn.com/apis/v2/sports/basketball/nba/standings?season=2002), [2005/06](https://www.basketball-reference.com/teams/NOK/2006.html), [2006/07](https://www.basketball-reference.com/teams/NOK/2007.html), [Pelicans history](https://www.nba.com/pelicans/blog/new-orleans-charlotte-working-together-transitioning-hornets-nickname-71813) |
| 30 | Charlotte Bobcats 2005–14, Charlotte Hornets from 2015 | [Charlotte announcement](https://www.nba.com/hornets/news/buzz-back-nba-approves-bobcats-name-change-hornets), [NBA China](https://nbachina.sina.com.cn/news/4/2013-07-19/1056/14411.html), [Charlotte season index](https://www.basketball-reference.com/teams/CHO/) |
| 6 | Dallas Mavericks retained the English name. Chinese season labels use 达拉斯小牛 through 2016/17 and 达拉斯独行侠 from 2017/18. | [Chinese name announcement in January 2018](https://sports.sina.cn/nba/other/2018-01-04/detail-ifyqiwuw6133560.d.html) |
| 17, 25, 27, 29 | New Jersey through 2012, Seattle through 2008, Washington Bullets through 1997, Vancouver through 2001 | [Nets](https://cdn.nba.com/teams/uploads/sites/1610612758/2022/10/22-23SacramentoKingsMediaGuide.pdf#page=305), [SuperSonics](https://www.nba.com/news/oklahoma-city-thunders-nba-championships), [Bullets](https://cdn.nba.com/teams/uploads/sites/1610612758/2022/07/kings_media_guide_2021-22_FINAL.pdf#page=359), [Grizzlies](https://www.nba.com/news/history-this-date-in-nba-july) |

ESPN's historical logo links can resolve to the current design. SportDeck keeps the team code and season in the saved reference from [Basketball Reference](https://www.basketball-reference.com/teams/) only when a badge is visible. For example, the [2004/05](https://cdn.ssref.net/req/202412290/tlogo/bbr/CHA-2005.png), [2011/12](https://cdn.ssref.net/req/202412290/tlogo/bbr/CHA-2012.png) and [2013/14](https://cdn.ssref.net/req/202412290/tlogo/bbr/CHA-2014.png) Bobcats designs differ. The [1979](https://cdn.ssref.net/req/202412290/tlogo/bbr/SEA-1979.png) and [2008](https://cdn.ssref.net/req/202412290/tlogo/bbr/SEA-2008.png) Seattle designs also differ. [NBA title history](https://www.nba.com/nba-teams-that-joined-championship-club) confirms early champions including Minneapolis, Rochester and Syracuse.

[SeasonMarks](../core/src/main/java/tv/sportdeck/SeasonMarks.java) maps the original references to 172 reviewed PNGs across 1,653 team-season combinations, ending in 2025/26. Candidate URLs come from the [historical team data index](https://github.com/alexnoob/BasketBall-GM-Rosters/blob/master/team%20data.json) and [ESPN team marks](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/teams?limit=500). Cross-checks include [Charlotte](https://www.sportslogos.net/logos/list_by_team/258/Charlotte-Bobcats-Logos/), [Seattle](https://www.sportslogos.net/logos/list_by_team/241/Seattle-Supersonics-Logos/), [the 1977/78 Sixers](https://www.sportslogos.net/logos/view/b63l7nnxd3bl0cxemi3qahbbp/Philadelphia-76ers-Logo/1978/Primary-Logo) and [the 2002/03 Trail Blazers](https://www.sportslogos.net/logos/view/5767/Portland-Trail-Blazers-Logo/2003/Primary-Logo). The beginning of the blue Bobcats design is 2007/08. Source artwork, historic restorations and uniform variants can differ in colour or lettering.

The 1.0.1 renderer also selects nine [NBA dark SVGs](../core/src/main/java/tv/sportdeck/SeasonMarks.java) only within matching artwork periods. For example, the 2011/12 [Bulls](https://cdn.nba.com/logos/nba/1610612741/global/D/logo.svg) and [Heat](https://cdn.nba.com/logos/nba/1610612748/global/D/logo.svg) use white lettering without an added white plate. These are current NBA-provided renderings of matching designs. A period-specific official dark version is not established for every historical logo. Other dark-mode adjustments preserve alpha and stay inside the original silhouette. Six reviewed PNGs also get a local lettering treatment in dark mode. The application keys these treatments to the Miami 1989, Phoenix 1993, Seattle 1976, Memphis 2005, Portland 1971 and Minnesota 1997 artwork, using the first season's closing year. These display colours are chosen by SportDeck. The full artwork remains external.

Each alternate URL is bound to a reviewed SHA-256 digest. Exact URL, content and cache checks prevent a replacement graphic or a generic missing-image page from taking over an old season. When a reviewed source exists, a failed dark SVG can use the same season’s reviewed transparent PNG. The small reference is eligible only outside that catalog. [CrestMatte](../core/src/main/java/tv/sportdeck/CrestMatte.java) clears connected exterior paper, preserves enclosed white details and estimates edge transparency from adjacent ink. It leaves transparent pixels clear. Small originals can still lack detail. The default source build contains references and checksums only. Artwork remains with the respective owners. Public availability and permission for redistribution require separate review.

The [full crest build](DEVELOPMENT.md#local-crest-library) prioritizes local transparent artwork over both remote paths, including when an older low-resolution image is already cached. [LogoCDN NBA history](https://logocdn.com/nba/) supplies the vector archive. The [index](../tools/beta_crests.tsv) records download locations and digests, including different files for each Bobcats design. The start and end year both denote the season closing year. Identical artwork has one drawable and several season aliases. Some older logos are redrawn historical references. The build excludes known opaque or unsuitable versions. It cannot establish that every vector is a club-issued master.

Some period marks have documented dark variants, including the [2004/05 Bobcats](https://www.sportslogos.net/logos/view/25851142005/Charlotte-Bobcats-Logo/2005/Primary-Dark-Logo) and [1995/96–2000/01 SuperSonics](https://www.sportslogos.net/logos/view/24181681996/Seattle-Supersonics-Logo/1996/Primary-Dark-Logo). These archives provide context. The [night index](../tools/beta_night.tsv) identifies the nine NBA CDN inputs, including [Chicago](https://cdn.nba.com/logos/nba/1610612741/global/D/logo.svg) and [Miami](https://cdn.nba.com/logos/nba/1610612748/global/D/logo.svg). These are current dark exports for matching designs. They do not establish the exact colours worn in a given season. The remaining 58 entries are app-specific palettes applied to the existing designs, including both early Bobcats marks. Original files, light variants and historical season boundaries remain unchanged.

Former-team profiles show only the seasons and indexed championships in that period. A profile reuses the selected standings or requests the same verified season by year. The [2011/12 standings](https://site.api.espn.com/apis/v2/sports/basketball/nba/standings?season=2012) identify the Bobcats, while the [2011/12 roster](https://site.api.espn.com/apis/site/v2/sports/basketball/nba/teams/30/roster?season=2012) can return today's team name and no players. Former teams omit the current squad and city. Unknown season records and unavailable scoring averages stay blank. A Chinese-only change keeps the regular team profile.

The HTTPS and crest caches accept only the mapped Basketball Reference team codes and years. Missing or unverified art falls back to lettering. This fallback covers NBA archives only. Football crests, teams outside the mapping and undated records have no guarantee of period artwork. Season marks are not a record of every alternate uniform or game-specific design.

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

The [photo index](../core/src/main/java/tv/sportdeck/VenuePhoto.java) pairs a sport and ESPN venue ID with an original URL, pixel dimensions, a viewport and a SHA-256 digest. It covers 30 NBA home arenas and 64 football grounds. All 94 views face the playing surface or stands. The index includes 28 ESPN images, 52 from [The Stadium Guide](https://www.stadiumguide.com/sansiro/), nine from [StadiumDB](https://stadiumdb.com/stadiums/esp/estadio_la_rosaleda), one each from UEFA and OL Vallée, and the three Commons works below. Framing favours a wide view of the playing surface and stands. Small clocks and signs can remain visible in the photograph. They show details of the event pictured. SportDeck displays the selected game’s score separately. Photographs may predate renovations and naming changes. They identify the venue and can come from a different game. Unlisted venues and missing or changed photos use an illustration.

Three unchanged files from Wikimedia Commons ship in the stable and viewer Beta APKs. The app crops them at display time. The file links below identify the originals and authors. The in-app credits include the same attribution and licence terms.

- [San Francisco - Chase Center 002.jpg](https://commons.wikimedia.org/wiki/File:San_Francisco_-_Chase_Center_002.jpg) by Américo Toledano, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). SportDeck uses the full width of Wikimedia’s 3,840 × 2,880 version and crops the top and bottom for display. The crop retains the same licence.
- [Toronto Raptors Court.jpg](https://commons.wikimedia.org/wiki/File:Toronto_Raptors_Court.jpg) by Aarondavis.01, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- [SCOHAC.JPG](https://commons.wikimedia.org/wiki/File:SCOHAC.JPG) by M. Mouchoir, [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). The [former Stade Jean-Bouin](https://www.stadiumguide.com/stade-jean-bouin/) in Angers is now Stade Raymond Kopa.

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

The TV uses up to 96 MiB of app-private file data for eligible ESPN competition logos, team crests and flags, plus mapped FotMob team crests and Basketball Reference season marks. The per-image limit is 512 KiB. The competition cache also accepts ESPN’s specific NBA and numeric soccer logo resize URLs. Theme variants and season marks have separate keys and share the same budget. Another 32 MiB covers photos and other artwork. Writes evict the least recently used files first. Temporary writes and filesystem allocation can add overhead. Decoded logos use up to one twelfth of the app heap, capped at 20 MiB. Other images use the balance of a combined one-fifth heap budget, capped at 24 MiB for that pool. The logo loader shares a single decode across list and profile sizes. Hiding the app releases photos and trims logos to half their budget. Memory pressure can evict both pools.

Freshness follows server directives with a seven-day ceiling. Logos with validators can remain on disk after expiry. The TV sends a conditional request before reuse. A 304 response reuses the local bytes. Failed validation leaves the placeholder in place. Private, no-store and no-cache responses are excluded. **Settings → Image cache** clears both stores and keeps preferences.

### Playback score and event coverage

While video is open, Down shows the last available score. If the snapshot is at least ten seconds old, a single scoreboard request can refresh it. Requests are limited to one every ten seconds. Results must match the competition, event and both teams. A failed request leaves the original time on screen. The strip expires after three seconds even if a response arrives later.

A located basketball shot needs a period and a player from the same team to appear in that player's breakdown. Made and missed counts must fit the published field goals. Total attempts can exceed the number of located shots. A football replay preserves the order of added-time goals at the half boundary and runs through the last scoring event. Shootouts stay separate.

### Historical football crests and names

ESPN reuses current crest addresses in the [2015/16 Serie A table](https://site.api.espn.com/apis/v2/sports/soccer/ita.1/standings?season=2015), [2016 Juventus–Inter match](https://site.api.espn.com/apis/site/v2/sports/soccer/ita.1/scoreboard?dates=20160228) and [2011/12 Manchester City record](https://sports.core.api.espn.com/v2/sports/soccer/leagues/eng.1/seasons/2011/teams/382). [FootballCrests](../core/src/main/java/tv/sportdeck/FootballCrests.java) uses dated sources for 25 earlier design periods across eleven clubs. When the date and crest of an older saved item are both missing, it avoids guessing a later design. It keeps the ESPN ID in games, tables, leaders, titles and completed player stints. The year of the final identifies European seasons. MLS uses the calendar year.

| ESPN club ID | Current crest used from | Earlier names or design notes |
| --- | --- | --- |
| 382 | [Manchester City 2016/17](https://www.mancity.com/news/club-news/club-news/2016/june/mcfc-new-badge-is-here) | [Eagle from 1997 until 2016](https://football-logos.cc/england/manchester-city/logo-history/), then the round badge |
| 104 | [Roma 2016/17](https://logos-download.com/brands/as-roma) | The [2013 redesign](https://www.asroma.com/en/news/44479/as-roma-president-james-pallotta-unveiled-the-clubs-brand-new-logo-in-front-of-pope-francis) preceded a colour update. |
| 83 | Barcelona 2002/03 | Previous crest through the 2002 closing year |
| 86 | Real Madrid 2001/02 | Earlier stripe and lettering through 2000/01 |
| 1068 | [Atlético 2024/25](https://www.atleticodemadrid.com/noticias/el-club-cambiara-su-escudo-a-partir-de-la-temporada-2024-25/) | Use the intervening design for 2017/18 through 2023/24. |
| 111 | [Juventus 2020/21](https://www.juventus.com/en/news/articles/iconic) | The [2017 design](https://www.juventus.com/en/news/articles/new-logo-new-era) included the name. Games use the standalone J from 1 August 2020. |
| 110 | [Inter 2021/22](https://www.inter.it/en/news/2021-03-31-new-logo-inter-hq) | Season crest, excluding [special kits](https://www.inter.it/en/news/2021-05-11-inter-roma-special-jersey) |
| 363 | [Chelsea 2006/07](https://www.chelseafc.com/en/news/article/different-crests-many-trophies-one-chelsea) | After the centenary season |
| 185 | [FC Dallas 2005](https://www.mlssoccer.com/news/texas-makeover-fc-dallas-unveiled) | Dallas Burn through 2004 |
| 186 | [Sporting Kansas City 2011](https://www.sportingkc.com/news/release-sporting-kansas-city-announced) | [Kansas City Wiz in 1996, Kansas City Wizards through 2010](https://www.sportingkc.com/brand-history/) |
| 9720 | [CF Montréal 2023](https://en.cfmontreal.com/news/cf-montreal-rolls-out-new-brand-identity) | [Montreal Impact through 2020](https://en.cfmontreal.com/news/montreal-impact-becomes-club-de-foot-montreal) |

[ClubMarks](../core/src/main/java/tv/sportdeck/ClubMarks.java) binds provider IDs to reviewed artwork. Sources include [Manchester City vectors](https://logos-download.com/brands/manchester-city-fc), [LogoCDN MLS](https://logocdn.com/fifa/mls), ESPN club PNGs and [UEFA matches](https://www.uefa.com/uefachampionsleague/history/seasons/2011/matches/). The private package uses local files. The network fallback verifies downloaded bytes for dated marks. Dallas Burn is local-only. General provider images have no guarantee of period accuracy.

In the 2002/03–2025/26 Champions League sample, 62 provider IDs had no usable crest in some group or qualifying games. The supplement uses explicit closing years. Dates, opponents and scores support the association where available. Early references include [ZTE v Manchester United](https://www.uefa.com/uefachampionsleague/history/h2h/64182/52682/) and [Portadown](https://www.uefa.com/uefachampionsleague/history/clubs/52996--portadown/). Avoid applying today's identity to archived [Inter Baku](https://kassiesa.net/uefa/clubs/html/Inter-Baku.html) and [Dinamo Tirana](https://kassiesa.net/uefa/clubs/html/Dinamo-Tirana.html). The old insignia are club references and can differ from a particular kit.

A few ESPN entries have conflicting names. The Champions League display uses [KF Tirana against CSKA Sofia](https://www.uefa.com/uefachampionsleague/news/01ab-0ea7ea2fc624-6010fea11894-1000--cska-make-pressure-tell/) for 2005/06 and [Borac Banja Luka against Maccabi Haifa](https://www.uefa.com/uefachampionsleague/match/2007502--borac-vs-maccabi-haifa/matchinfo/) for 2011/12. [Rànger's v Sheriff](https://www.uefa.com/uefachampionsleague/match/301005--ranger-s-vs-sheriff/) identifies the Andorran team. The underlying event and participant IDs are preserved for score and tie joins. These display corrections do not repair unrelated provider profiles.

In the sampled clubs, a nominal 500-pixel ESPN URL could return an opaque background or an image only 100 to 151 pixels wide. For [Derry City](https://img.uefa.com/imgml/TP/teams/logos/700x700/50086.png), [Cork City](https://img.uefa.com/imgml/TP/teams/logos/700x700/52803.png) and [Aktobe](https://img.uefa.com/imgml/TP/teams/logos/700x700/79973.png), the preferred files are UEFA PNGs. Ten other replacements come from TheSportsDB, including [Rochdale](https://www.thesportsdb.com/team/134364). Verify sport, club, country, drawing and transparency before substituting a file. A different crest from the same club is insufficient evidence to replace an old design.

The Chinese catalog is keyed by sport and provider ID. Entries include regional transliterations, national teams and unresolved bracket slots. For text-only club history, a normalized full label may supply a unique translation. This lookup never assigns a team ID, picture or player. Unknown or ambiguous labels stay in provider spelling.

Other clubs, undated records and ongoing stints still use provider artwork. Individual uniform variations and the full history of each club's names are outside this list.

### Local 1.1.0 Beta 3 evidence

The private build retains reviewed URLs and digests. The source tree contains no newly downloaded artwork. The [audit](IDENTITY_QA.md) lists missing records and distinguishes a provider graphic from a dated graphic.

- [ESPN Crystal Palace](https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/teams/384), the [club match report](https://www.cpfc.co.uk/news/match-reports/report-highlights-palace-draw-at-villa-after-hosts-late-fightback/) and the [Premier League](https://www.premierleague.com/en/news/1323338/crystal-palace-shock-man-utd-with-last-gasp-win) inform the full name, compact label and code. The [Bundesliga](https://www.bundesliga.com/en/bundesliga/clubs/fc-bayern-muenchen) uses FCB for Bayern. [Basel v Manchester United](https://www.footmercato.net/live/1969420322350283221-bale-vs-manchester-united) uses BAS for Basel. Abbreviations have publisher and competition scope.
- [UEFA 2004/05 groups](https://www.uefa.com/uefachampionsleague/history/seasons/2004/groups/) and [UEFA Inter v Porto](https://www.uefa.com/uefachampionsleague/news/01a7-0e6cafa7cc67-0d37a89e2bee-1000--adriano-treble-topples-holders/) document the Manchester United and Internazionale cases. The [DFB record](https://datencenter.dfb.de/en/data-center/people/mario-vrancic/player) anchors the Paderborn correction. [AFC Guam](https://www.the-afc.com/en/east/guam.html) and ESPN team IDs 10529 and 2652 disambiguate two uses of GUA.
- [MLS club history](https://www.mlssoccer.com/news/mls-club-rebrands-recent-history-teams-changed-their-identities), [MetroStars acquisition](https://www.mlssoccer.com/news/red-bull-takes-over-metrostars) and [Red Bull New York in 2026](https://www.newyorkredbulls.com/news/sports-illustrated-tickets-kicks-off-2026-as-the-official-ticketing-partner-of-red-bull-new-york) inform edition names. [Alemannia Aachen](https://www.alemannia-aachen.de/aktuelles/nachrichten/details/Rueckkehr-zum-traditionellen-Wappen-20738h/) announced its return to the traditional crest in June 2010. The [FotMob club](https://www.fotmob.com/teams/8396/squad/alemannia-aachen) is mapped from the 2010/11 season. [UEFA 2014/15](https://editorial.uefa.com/resources/0218-0f842999110b-324fcd3e6c66-1000/first_division_clubs_in_europe_2014_15.pdf) lists Banants.
- [NBA profile](https://www.nba.com/news/history-nba-legend-kareem-abdul-jabbar), [Houston name change](https://www.deseret.com/1991/3/11/18909505/akeem-gets-the-h-back-in-his-name/), [Denver name change](https://www.deseret.com/1993/3/26/19039056/jackson-changes-name-sets-sight-on-mecca/), [Ron Artest](https://www.cbsnews.com/losangeles/news/ron-artest-asks-judge-to-approve-metta-world-peace-name-change/) and [World B. Free](https://hoopshallny.org/inductee/world-b-free/) provide name history. See the [Clippers identity change](https://www.nba.com/clippers/next-era-clippers-basketball-launches-new-logo-and-brand-identity) and [MLS Defender of the Year](https://www.mlssoccer.com/news/nashville-sc-defender-maxwell-woledzi-named-2026-mls-defender-of-the-year). Season-only records use the closing year. Offseason date cutoffs in the code are display conventions.

- [DFB’s 2009/10 record for Rot Weiss Ahlen](https://datencenter.dfb.de/competitions/2-bundesliga/seasons/2009-2010/teams/rot-weiss-ahlen?datacenter_name=datencenter) and [Olympique d’Alès club history](https://www.olympique-ales-cevennes.fr/le-club/lhistoire-de-loac/) support the full names and punctuation.
- The [June 2006 dissolution](https://www.uefa.com/news-media/news/01b6-0f848b621698-0fd8de6cff84-1000--fsscg-disbands-in-belgrade/) and [2006 competition codes](https://www.geonames.de/worldcup2006.html) support distinguishing SCG from SRB. The private pack uses [the earlier Yugoslav flag](https://commons.wikimedia.org/wiki/File:Flag_of_Yugoslavia_(1918%E2%80%931941).svg) and [the 1992–2006 flag](https://commons.wikimedia.org/wiki/File:Flag_of_Serbia_and_Montenegro_(1992%E2%80%932006).svg). The supplied red-star flag is used for the intermediate World Cups. The local EURO score archive deliberately omits artwork throughout.
- [Denver’s 1993 offseason](https://www.latimes.com/archives/la-xpm-1993-11-04-sp-53214-story.html) and the [Nuggets transactions](https://www.prosportstransactions.com/basketball/Search/SearchResults209.php?BeginDate=1989-11-1&EndDate=9990-8-6&Player=&PlayerMovementChkBx=yes&Team=Nuggets&start=100&submit=Search) distinguish the announcement from the name in use through 1992/93. See also the [Pistons transactions](https://www.prosportstransactions.com/basketball/Search/SearchResults209.php?BeginDate=1965-3-25&Player=&PlayerMovementChkBx=yes&Team=Pistons&start=900&submit=Search). An edition-wide label may differ from a date-specific one.

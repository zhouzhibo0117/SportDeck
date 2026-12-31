# Media sources

## README images

The [mark](images/mark.svg) uses the paths from the [Android icon](../app/src/main/res/drawable/icon.xml). The two guides show the same games in the app’s English and Simplified Chinese interfaces. The [gallery](DEVELOPMENT.md#readme-gallery) combines the 0.15.0 desktop renderer with Android TV emulator captures of the NBA playoffs and Champions League. Both draws show 2024/25 results. Club crests and competition logos come from the providers listed below.

Each guide contains 16 stills and one animated WebP. The NBA scoring table and advanced stats use the same [Latin fonts](SOURCES.md#typefaces) as the app. The desktop renderer uses a host font for Chinese.

The NBA sequence cycles through the lead tracker and shot charts in both themes. Each frame stays on screen for two seconds. See [frame times on a physical TV](../../../blob/v1.1.2/docs/VERIFICATION.md#frame-times).

Screen captures illustrate the app. The MIT license applies to SportDeck's own work. Club marks, photos, data and other third-party material retain their original rights. See [sources and credits](SOURCES.md#images-and-fixtures).

## Competition logos

The second-division score feeds can omit an image or return a cleartext CDN URL. [CompetitionMarks](../core/src/main/java/tv/sportdeck/CompetitionMarks.java) upgrades only the known numeric logo path to HTTPS. The reviewed image IDs are 24 (Championship), 107 (LaLiga 2), 99 (Serie B), 97 (2. Bundesliga) and 96 (Ligue 2). These defaults also work when the competition has no games. Only Ligue 2 has a distinct verified night file in this set.

The scoreboard can provide several images for one competition. SportDeck reads the `default` and `dark` tags in `leagues[].logos[].rel` and requests only the visible variant. Order does not matter. The dark theme uses the default if a dark variant is absent or fails. A ball icon follows the text colour while no image is available.

Competition logos and team crests have separate rendering paths. Both respect transparent backgrounds. The theme can select a different team variant. The Coppa Italia image includes its own white shape. Source artwork can change during a season.

## Team crests

For 102 clubs checked across those divisions, ten had distinct provider dark versions. Seven more (QPR, Bolton, Metz, Reims, Modena, Preston and Millwall) have [contrast adjustments](../core/src/main/java/tv/sportdeck/CrestInk.java) applied after checking the source digest. Keep the original transparency, silhouette and historic design. A new source image invalidates its old colour mapping. A disposable source build may omit the external pack.

The [image sources](SOURCES.md#images-and-fixtures) describe the football crest fallback. The original ESPN logo, a usable entry from its logo list and a verified alternate can supply a team image. In dark mode, Juventus, Liverpool and Tottenham can use the provider’s dark-theme artwork. A failed request falls back to the standard crest. Compare the [black Juventus mark](https://a.espncdn.com/i/teamlogos/soccer/500/111.png) with the [white one](https://a.espncdn.com/i/teamlogos/soccer/500-dark/111.png).

## Offline team crests

The full build includes reviewed historical designs and exact URL snapshots from ESPN and FotMob. [The provider index](../tools/crest_sources.tsv) separates sports, provider IDs, flags and background variants. Standard provider art can span several seasons. A readable provider image alone does not certify a particular year's design. A missing reference stays missing. Scores, online dossiers, player photos and trophies are separate.

In the [full crest build](DEVELOPMENT.md#local-crest-library), an exact season or team resource takes precedence over the image cache. The worker draws the bundled badge to a transparent surface at 256 or 512 pixels. For list icons it prefilters to 128 pixels. Larger badges keep 256 pixels through Full HD and 512 on higher resolution displays. The worker measures the visible area after filtering. The 2017–20 Juventus crest with lettering is monochrome. Its ink changes from black to white on a dark surface while preserving the alpha channel. The knockout draw, list and detail screens share these rules. No background is added to the badge.

The crest pack includes 188 editions across 1,687 NBA team seasons through 2025/26 for the 30 franchise histories in the app. The [early Celtics reproduction](https://i.ibb.co/d5T2N2m/bos1951.png) is a transparent PNG. Catalog coverage does not establish that every reproduction is official or that defunct franchises outside the catalog are covered.

The crest pack has 453 base keys and 90 [dark-theme variants](../tools/beta_night.tsv). [CrestIndex](../core/src/main/java/tv/sportdeck/CrestIndex.java) looks up the exact team and year when the app selects its dark theme, independently of the system setting. A missing or unsupported variant falls back to the regular edition before any network request. The original reference stays in favourites. Separate size and theme keys prevent late results from painting the previous theme. Only the edition's selected paths or inks change in the local display palettes. The [trim list](../tools/beta_trim.tsv) identifies print marks, opaque letter counters and reviewed ink changes by path. Both themes check the normalized path digest before omitting any path. Bundled art uses the same palette at both sizes, without per-pixel edge brightening. The renderer adds no matte or glow.

The [2006/07 Hornets](https://www.sportslogos.net/logos/view/ipmey2bn8qgparp4tf89/NOOklahoma-City-Hornets-Logo/2006/Primary-Logo) use the New Orleans lettering. The [New Orleans dark reference](https://www.sportslogos.net/logos/view/22667392003/New-Orleans-Hornets-Logo/2003/Primary-Dark-Logo) and [Charlotte version](https://www.sportslogos.net/logos/view/25688451989/Charlotte-Hornets-Logo/1989/Primary-Dark-Logo) guide the white wordmarks. The stable renderer verifies the [2003–08 Hornets SVG](https://cdn.worldvectorlogo.com/logos/new-orleans-hornets.svg) by digest, omits its page rectangle and selects the reviewed lettering at decode time. The two themes have distinct bitmap keys. The private build subtracts specific filled paths from all underlying paint. It retains the wings, shoes and ball. Never remove all white pixels or paint the panel colour into an opening. Changes to the reference digest must stop conversion pending review.

With no pack, a dated NBA reference that has a reviewed source never races a white-background thumbnail against that source. A failed dark SVG falls back to the approved transparent PNG for the same edition. Without either file a team abbreviation can be visible. Early seasons outside the reviewed catalog still depend on the available historical reference.

All team views retain transparency and the original aspect ratio. SportDeck computes the visible bounds and alpha-weighted area during decoding, then fits the crest within its slot. It never adds a background to a loaded team image. The [PSG crest](https://a.espncdn.com/i/teamlogos/soccer/500/160.png) has a white ring inside its blue edge. Initials stand in while a crest is unavailable.

## Trophies

The [edition list](PRIZES.md) and [digest index](../tools/beta_prizes.tsv) cover the private pack of 70 images. An installed edition takes precedence over cached media. When a source build lacks the pack, visible entries can request the exact approved image. Downloads use the 96 MiB crest cache, HTTP cache rules and a digest check. On a missing edition or failed load, show a neutral category symbol. Use the same edition rules for title lists, profiles, details and draws. The links below are selected examples.

| Source | ID | Image |
| --- | ---: | --- |
| [German Bundesliga](https://www.thesportsdb.com/league/4331) | 4331 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/0o56hs1684416407.png/small) |
| [NBA](https://www.thesportsdb.com/league/4387) | 4387 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/797rbc1696441106.png/small) |
| [English Premier League](https://www.thesportsdb.com/league/4328) | 4328 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/9a6kw51689108793.png/small) |
| [Italian Serie A](https://www.thesportsdb.com/league/4332) | 4332 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/83l94y1684416466.png/small) |
| [Spanish La Liga](https://www.thesportsdb.com/league/4335) | 4335 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/vc2z6q1684416521.png/small) |
| [French Ligue 1](https://www.thesportsdb.com/league/4334) | 4334 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/ygfgeq1684416349.png/small) |
| [UEFA Champions League](https://www.thesportsdb.com/league/4480) | 4480 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/31y13d1747884950.png/small) |
| [FIFA World Cup](https://www.thesportsdb.com/league/4429) | 4429 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/mmyv4f1724782185.png/small) |
| [UEFA European Championships](https://www.thesportsdb.com/league/4502) | 4502 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/zaomgo1549535961.png/small) |
| [UEFA Europa League](https://www.thesportsdb.com/league/4481) | 4481 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/czo8tz1747884321.png/small) |
| [UEFA Conference League](https://www.thesportsdb.com/league/5071) | 5071 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/qukw571747885494.png/small) |
| [UEFA Nations League](https://www.thesportsdb.com/league/4490) | 4490 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/df61si1702273359.png/small) |
| [FA Cup](https://www.thesportsdb.com/league/4482) | 4482 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/a7r8r71777395539.png/small) |
| [EFL Cup](https://www.thesportsdb.com/league/4570) | 4570 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/e7m3po1709025137.png/small) |
| [Copa del Rey](https://www.thesportsdb.com/league/4483) | 4483 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/skezda1544978155.png/small) |
| [DFB-Pokal](https://www.thesportsdb.com/league/4485) | 4485 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/ndkh4l1689575720.png/small) |
| [Coppa Italia](https://www.thesportsdb.com/league/4506) | 4506 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/6pewpq1701383911.png/small) |
| [Coupe de France](https://www.thesportsdb.com/league/4484) | 4484 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/ge50231779493990.png/small) |
| [AFC Asian Cup](https://www.thesportsdb.com/league/4866) | 4866 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/9zysg71701099946.png/small) |
| [FIFA Club World Cup](https://www.thesportsdb.com/league/4503) | 4503 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/j4j1kb1750014290.png/small) |
| [MLS Cup](https://www.thesportsdb.com/league/4346) | 4346 | [200 px](https://r2.thesportsdb.com/images/media/league/trophy/k50lm81684415987.png/small) |
| [Copa América](https://www.thesportsdb.com/honour/607-copa-america) | 607 | [256 px](https://www.thesportsdb.com/images/icons/honours/Copa_America-trophy.png) |

### Additional award artwork

| Award | TheSportsDB image |
| --- | --- |
| Ballon d’Or | [Ballon d’Or](https://www.thesportsdb.com/images/icons/honours/FIFA_Ballon_d_Or-trophy.png) |
| Champions League Player of the Season | [Player award](https://r2.thesportsdb.com/images/media/honour/trophy/nfhhj61660745943.png/small) |
| EURO 2024 Player of the Tournament | [Player award](https://r2.thesportsdb.com/images/media/honour/trophy/daghme1721053720.png/small) |
| UEFA Super Cup | [Super Cup](https://www.thesportsdb.com/images/icons/honours/UEFA_Super_Cup-trophy.png) |
| [FA Community Shield](https://www.thesportsdb.com/honour/609-english-fa-community-shield) | [Shield](https://r2.thesportsdb.com/images/media/honour/trophy/b8dncd1650834238.png/small) |
| FIFA Club World Cup 2005–2024 | [Original trophy](https://www.thesportsdb.com/images/icons/honours/FIFA_Club_World_Cup-trophy.png) |

## Player identity

The 2026–27 review covered 3,602 ESPN roster entries across 108 clubs. The matching pass retained 2,746 links to UEFA player IDs across the Champions League (966), Europa League (935) and Conference League (845). A player may appear in more than one source. Counts describe matches between records. The CDN can still return a missing or invalid file.

Within each verified club, accept a normalized full or display name only when unique on both sides. Check for conflicting identifiers. Shirt numbers, partial surnames and fuzzy matches do not establish identity. The fallback lookup checks sport, name and full date of birth. Request an alternate only after the first source fails. A 404 or 410 from the original image delays retries for six hours. Transient failures retry after one minute if the image is still needed.

### Reviewed exception

[Chesterfield](https://www.chesterfield-fc.co.uk/teams/first-team/joshkoroma) lists the same shirt number, nationality and loan from Leyton Orient as [Josh Koroma at ESPN](https://site.api.espn.com/apis/common/v3/sports/soccer/athletes/235334). The [secondary record](https://www.thesportsdb.com/player/34173583) and ESPN disagree on the birth date by one day. The automatic match remains rejected. Only the [manually reviewed portrait](https://r2.thesportsdb.com/images/media/player/cutout/x6kvnj1793801374.png/small) is linked. Awards and birth dates are kept separate.

### Rebuild the index

Each catalog row stores a key of the form `u.<ESPN player ID>`, a UEFA competition code and a UEFA player ID. Save paired squad snapshots as `<ESPN team ID>.json` and `<ESPN team ID>.html` in a separate working directory. Check the competition code and season. Run `python3 tools/portrait_index.py DIRECTORY` to review changes and pass `--write` to update the index. Keep the raw files outside the source package.

| ESPN team ID | Club | Matched / roster | Rosters |
| ---: | --- | ---: | --- |
| 887 | AEK Athens | 22 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/887/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50129--aek-athens/squad/) |
| 359 | Arsenal | 30 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/359/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52280--arsenal/squad/) |
| 362 | Aston Villa | 25 / 29 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/362/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52683--aston-villa/squad/) |
| 1068 | Atlético Madrid | 24 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/1068/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50124--atleti/squad/) |
| 124 | Borussia Dortmund | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/124/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52758--b-dortmund/squad/) |
| 83 | Barcelona | 32 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/83/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50080--barcelona/squad/) |
| 132 | Bayern Munich | 29 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/132/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50037--bayern-munchen/squad/) |
| 2980 | Bodo/Glimt | 26 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/2980/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/59333--bodo-glimt/squad/) |
| 570 | Club Brugge | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/570/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50043--club-brugge/squad/) |
| 2572 | Como | 23 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/2572/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/79946--como/squad/) |
| 436 | Fenerbahce | 23 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/436/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52692--fenerbahce/squad/) |
| 142 | Feyenoord Rotterdam | 29 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/142/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52749--feyenoord/squad/) |
| 432 | Galatasaray | 27 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/432/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50067--galatasaray/squad/) |
| 110 | Internazionale | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/110/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50138--inter/squad/) |
| 4411 | LASK Linz | 25 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/4411/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/63405--lask/squad/) |
| 11420 | RB Leipzig | 25 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/11420/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/2603790--leipzig/squad/) |
| 175 | Lens | 23 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/175/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52277--lens/squad/) |
| 166 | Lille | 26 / 29 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/166/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/75797--lille/squad/) |
| 364 | Liverpool | 30 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/364/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/7889--liverpool/squad/) |
| 382 | Manchester City | 27 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/382/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52919--man-city/squad/) |
| 360 | Manchester United | 35 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/360/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52682--man-utd/squad/) |
| 114 | Napoli | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/114/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50136--napoli/squad/) |
| 160 | Paris Saint-Germain | 27 / 29 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/160/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52747--paris/squad/) |
| 437 | FC Porto | 26 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/437/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50064--porto/squad/) |
| 148 | PSV Eindhoven | 27 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/148/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50062--psv/squad/) |
| 244 | Real Betis | 28 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/244/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52265--real-betis/squad/) |
| 86 | Real Madrid | 33 / 38 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/86/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50051--real-madrid/squad/) |
| 104 | AS Roma | 24 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/104/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50137--roma/squad/) |
| 521 | Slovan Bratislava | 28 / 38 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/521/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52797--s-bratislava/squad/) |
| 21922 | Sabah FK | 22 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/21922/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/2609356--sabah/squad/) |
| 493 | Shakhtar Donetsk | 25 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/493/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52707--shakhtar/squad/) |
| 494 | Slavia Prague | 29 / 39 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/494/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52498--slavia-praha/squad/) |
| 2250 | Sporting CP | 30 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/2250/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50149--sporting-cp/squad/) |
| 134 | VfB Stuttgart | 30 / 58 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/134/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/50107--stuttgart/squad/) |
| 510 | Viking FK | 25 / 39 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/510/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/52319--viking/squad/) |
| 102 | Villarreal | 23 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/teams/102/roster) · [UEFA](https://www.uefa.com/uefachampionsleague/clubs/70691--villarreal/squad/) |
| 441 | Anderlecht | 28 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/441/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50074--anderlecht/squad/) |
| 20024 | Ararat-Armenia | 21 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/20024/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/2610304--ararat-armenia/squad/) |
| 140 | AZ Alkmaar | 36 / 39 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/140/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52327--az-alkmaar/squad/) |
| 1929 | Benfica | 31 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/1929/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50147--benfica/squad/) |
| 1895 | Besiktas | 26 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/1895/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50157--besiktas/squad/) |
| 349 | AFC Bournemouth | 23 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/349/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/2601124--bournemouth/squad/) |
| 3362 | NK Celje | 22 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/3362/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/59030--celje/squad/) |
| 85 | Celta Vigo | 28 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/85/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/53043--celta/squad/) |
| 256 | Celtic | 28 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/256/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50050--celtic/squad/) |
| 384 | Crystal Palace | 28 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/384/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52916--crystal-palace/squad/) |
| 622 | Ferencvaros | 29 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/622/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52298--ferencvaros/squad/) |
| 597 | Dinamo Zagreb | 25 / 39 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/597/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50164--gnk-dinamo/squad/) |
| 13083 | Hapoel Be'er | 20 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/13083/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/59340--h-beer-sheva/squad/) |
| 7911 | TSG Hoffenheim | 29 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/7911/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/2600431--hoffenheim/squad/) |
| 11505 | Jagiellonia Bialystok | 28 / 37 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/11505/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/2600277--jagiellonia/squad/) |
| 111 | Juventus | 27 / 38 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/111/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50139--juventus/squad/) |
| 2990 | Lech Poznan | 28 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/2990/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/64227--lech-poznan/squad/) |
| 131 | Bayer Leverkusen | 24 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/131/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50109--leverkusen/squad/) |
| 490 | Levski Sofia | 21 / 29 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/490/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50044--levski-sofia/squad/) |
| 987 | Lillestrom | 25 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/987/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52314--lillestrom/squad/) |
| 167 | Lyon | 27 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/167/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/5312--lyon/squad/) |
| 176 | Marseille | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/176/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52748--marseille/squad/) |
| 103 | AC Milan | 33 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/103/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50058--milan/squad/) |
| 147 | NEC Nijmegen | 26 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/147/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52330--n-e-c/squad/) |
| 1010 | OFI Crete | 21 / 37 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/1010/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/52953--ofi-crete/squad/) |
| 435 | Olympiacos | 24 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/435/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/2610--olympiacos/squad/) |
| 617 | Omonia Nicosia | 24 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/617/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50077--omonia/squad/) |
| 89 | Real Sociedad | 29 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/89/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50123--real-sociedad/squad/) |
| 169 | Stade Rennais | 25 / 29 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/169/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/55031--rennes/squad/) |
| 2790 | RB Salzburg | 27 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/2790/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50030--salzburg/squad/) |
| 433 | Sparta Prague | 27 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/433/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50033--sparta-praha/squad/) |
| 3746 | SK Sturm Graz | 27 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/3746/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/50111--sturm-graz/squad/) |
| 366 | Sunderland | 26 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/366/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/53360--sunderland/squad/) |
| 21615 | Torreense | 17 / 43 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/21615/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/2603107--torreense/squad/) |
| 5807 | Union St.-Gilloise | 23 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/5807/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/64125--union-sg/squad/) |
| 11706 | Viktoria Plzen | 25 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa/teams/11706/roster) · [UEFA](https://www.uefa.com/uefaeuropaleague/clubs/64388--viktoria-plzen/squad/) |
| 105 | Atalanta | 31 / 39 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/105/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52816--atalanta/squad/) |
| 331 | Brighton & Hove Albion | 30 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/331/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2601105--brighton/squad/) |
| 126 | SC Freiburg | 25 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/126/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/59880--freiburg/squad/) |
| 7672 | FC Lugano | 22 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/7672/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/8538--lugano/squad/) |
| 174 | AS Monaco | 29 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/174/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50023--monaco/squad/) |
| 936 | Sint-Truidense | 21 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/936/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52883--sint-truidense/squad/) |
| 997 | Trabzonspor | 25 / 42 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/997/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52731--trabzonspor/squad/) |
| 152 | FC Twente | 30 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/152/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52818--twente/squad/) |
| 7853 | AGF | 24 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/7853/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50019--aarhus/squad/) |
| 139 | Ajax Amsterdam | 31 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/139/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50143--ajax/squad/) |
| 2994 | Braga | 26 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/2994/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52336--braga/squad/) |
| 620 | SK Brann | 20 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/620/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52770--brann/squad/) |
| 909 | F.C. København | 26 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/909/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52709--copenhagen/squad/) |
| 2290 | Red Star Belgrade | 27 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/2290/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50069--crvena-zvezda/squad/) |
| 10834 | CSKA Sofia | 17 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/10834/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2608297--cska-sofia/squad/) |
| 21943 | Egnatia | 17 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/21943/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/88148--egnatia/squad/) |
| 3611 | KAA Gent | 29 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/3611/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/4608--gent/squad/) |
| 2922 | Getafe | 22 / 40 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/2922/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/87960--getafe/squad/) |
| 262 | Heart of Midlothian | 21 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/262/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50120--hearts/squad/) |
| 7922 | Jablonec | 23 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/7922/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/62169--jablonec/squad/) |
| 572 | FC Midtjylland | 19 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/572/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/75795--midtjylland/squad/) |
| 3101 | FC Nordsjælland | 24 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/3101/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/79940--nordsj%C3%A6lland/squad/) |
| 443 | Panathinaikos | 24 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/443/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50084--panathinaikos/squad/) |
| 8089 | Universitatea Craiova | 21 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/8089/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2606501--univ-craiova/squad/) |
| 20710 | Borac Banja Luka | 22 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/20710/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/50104--borac/squad/) |
| 489 | Hajduk Split | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/489/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52359--hajduk-split/squad/) |
| 20025 | Iberia 1999 | 18 / 36 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/20025/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2605905--iberia-tbilisi/squad/) |
| 20703 | Inter D'Escaldes | 13 / 31 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/20703/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/63401--inter-escaldes/squad/) |
| 2528 | Kairat Almaty | 18 / 28 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/2528/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/79970--kairat-almaty/squad/) |
| 20028 | Kauno Zalgiris | 25 / 30 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/20028/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2605907--kauno-zalgiris/squad/) |
| 8169 | KuPS Kuopio | 27 / 33 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/8169/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/52350--kups-kuopio/squad/) |
| 17856 | Lincoln Red Imps | 18 / 25 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/17856/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2605572--l-red-imps/squad/) |
| 20301 | Mjällby AIF | 25 / 34 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/20301/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/74233--mjallby/squad/) |
| 22281 | Pafos | 22 / 35 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/22281/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2609532--pafos/squad/) |
| 19246 | Riga FC | 19 / 41 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/19246/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/2607924--riga/squad/) |
| 3024 | FC Thun | 27 / 32 | [ESPN](https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.europa.conf/teams/3024/roster) · [UEFA](https://www.uefa.com/uefaconferenceleague/clubs/80409--thun/squad/) |

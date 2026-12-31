# Team, player and language checks

Run all seven checks for changes to identities, logos, dates, layout or translations. Follow the same object through standings, match cards, details, brackets, awards, rosters, search, favorites and profiles. See [sources](SOURCES.md#local-110-beta-3-evidence) and the [emulator checklist](EMULATOR_QA.md).

## Seven checks

| Check | Procedure | Required cases |
| --- | --- | --- |
| 1. Season and crest | Match sport, team ID, competition, date and season. Test both ends of every interval and the seasons immediately outside it. Use the end year for European leagues. Distinguish calendar years from split seasons. | Portland, LA Clippers and Houston in 2015/16, Charlotte Bobcats, Manchester City and LA Galaxy's midseason change in 2007. |
| 2. Artwork provenance | Record the source and distinguish official variants, transparent reproductions, local recoloring and generic current crests. Check national team codes and flag paths separately. | Serbia and Montenegro vs Serbia, three eras of Yugoslavia, Guam vs Guatemala, USSR and Czechoslovakia. |
| 3. Themes | Check digests and transparency before packaging. Decode by ID in the APK. Inspect both sizes for white backgrounds, halos, broken text, lost outlines, blur and clipping. Test cold start, cache hit, offline and dark → light → dark. | Miami and Chicago in 2011/12, both 2016 playoff fixtures. Compare detail headers, period scores and rankings. |
| 4. Width | Measure real headers and name fields with app fonts and layout code. Keep ranking team columns and compact match cards on one line. Check spacing in two-line fields. Verify that details, expanded views or focus labels expose truncated names. | Minnesota Timberwolves, Oklahoma City Thunder, multi-team trades and long names with accents. |
| 5. Name variants | Keep full, short and compact names, codes and asset paths separate. Apply one width rule to both teams. Preserve compound surnames. Resolve code collisions by ID. | Crystal Palace → Palace → CRY, GSW with asset path `gs`, FCB and BAS, Kevin De Bruyne and Jaren Jackson Jr. |
| 6. Name history | Verify sport, ID and known name. Prefer event date to season. Leave uncertain change dates unresolved. Reopen old favorites and test dates and seasons on both sides of each change. | Lew Alcindor, Akeem Olajuwon, Chris Jackson, Ron Artest, Enes Kanter, Lloyd Free and Brian Williams. |
| 7. Chinese and English | Compare labels, prompts, errors and announcements on screen. Check home/away, negation, units, totals, averages, goals, penalties, advancement, playoffs and award recipients. Flag raw fields, encoding errors, bad quotes, mismatched columns and inconsistent verbs. | Football uses Extra time and basketball uses Overtime. Distinguish MLS Defender from NBA Defensive Player. Keep Latin player names, including Nikola Jokić, in both languages. |

## Reproduction

Set up the [development environment](DEVELOPMENT.md). Keep `QA` outside the source tree. The harness includes offline catalog, code, crest interval and terminology checks. Save their reports with `--static`. For the full replay use matching [ranking and draw snapshots](EMULATOR_QA.md#archive-replay). Record capture time, build, language and first failure. Review any change in query coverage before updating expectations.

```sh
python3 tools/harness.py check
python3 tools/identity_audit.py --static --output "$QA/static"
python3 tools/identity_audit.py --archive "$QA/rankings" --draws "$QA/draws" --output "$QA/report"
```

For the media and team audits, add `--probes "$QA/probes.csv" --team-index "$QA/teams.csv"`. Probes store fetch results, dimensions and digests by URL. The index stores bilingual names, source names and both codes by sport and ID. Reusing snapshots checks reference and name changes only. For new URLs, IDs, redirects, shared images or site changes, inspect the image and public team and competition records. Date the evidence. Keep snapshots, caches and raw media private.

| Output | Review |
| --- | --- |
| `summary.json`, `records.tsv` | Build, catalog digest, counts, exceptions and exemptions. Trace records by competition, sport and ID. |
| `nba.csv`, `media.csv`, `missing.csv` | Interval boundaries, source URLs, packaged names, missing artwork and codes. Investigate each new gap. |
| `changes.csv`, `widths.tsv` | Name history, longest strings, alignment, line counts, overflow and truncation. |
| `catalog.csv`, `terms.tsv`, `interface.csv`, `glossary.csv` | Compare both languages with source fields and call sites. Review hints separately. Confirm adjacent string pairs in context. |

Inspect contact sheets in manifest order, NBA first, then filename within each group. Each sheet has ten columns and up to eight rows. Check 146 × 126 and 40 × 40 cells. Count pixels differing from the background by more than 8 in any RGB channel. Investigate empty cells and verify the selected variant on screen for inverted artwork.

On a dedicated AVD verify the installed APK hash. Run `fixtures`, `crests`, `editions`, `matrix`, `history`, `draws`, `outage`, `tables` and all `remote` routes. Check focus, Back, both languages and themes, large text, reduced motion and offline states. Trace failures through source, parsing, mapping, cache, drawing and translation. Add a minimal failing case, then retest related views. Report assertions, visual review and unresolved evidence separately.

## Regression record

- **1.1.3 Beta 8** replayed all seven checks against Beta 7 snapshots. The 152,296 references, 418,273 layout checks and supporting reports matched. Two duplicate bilingual labels disappeared when the search and manage-following controls shared their visible and accessible names. The NBA fallback matched all 30 teams by ID, bilingual name, code and crest. Missing artwork, six unavailable queries and manual historical and language review remain open.
- **1.1.3 Beta 4** matched Beta 3 byte for byte on frozen identity, media, name history, NBA logo, term, omission and width reports. New wording received separate screenshot and Android node checks. Historical NBA portrait framing changed. Crest dates give no evidence of portrait dates.
- **1.1.1** added offline checks. Pass the replay's `media.csv` to the emulator. Every referenced team-season must resolve to a base asset or the [exact URL map](../tools/crest_sources.tsv). Fail new unmapped URLs and list rows without sources separately. Distinguish the page image URL from the reviewed original, which may be SVG even when the page serves PNG. Generic images retain their original evidence status. Follow [offline crest checks](EMULATOR_QA.md#offline-crests).
- **Build 19** added Hornets pixel checks and the [award inventory](PRIZES.md). The bundle had 453 crest keys and 90 dark variants. Before changing a digest, verify the artwork and year. Letter openings must show each background while white detail remains intact. Check both themes, profile and list sizes, last-row focus and placeholders.

## Frozen baseline and gaps

The 1.1.0 Beta 3 audit on 2026-12-27 covered 29 competitions. The [historical query breakdown](EMULATOR_QA.md#historical-coverage) separates empty and unavailable results.

- Of 2,331 queries, 2,095 returned rows, 230 were empty and six assist tables were unavailable. These were Copa América 2007, 2. Bundesliga 2015, DFB-Pokal 2012, Segunda División 2012 and Serie B 2011 and 2012. Keep all missing values distinct from zero.
- The 152,296 references comprised 119,288 ranking rows, 16,236 sides in 8,118 matches, 1,484 champions, 4,143 awards, 9,298 early roster entries and 1,847 directory entries. Sport-specific numeric IDs covered 1,805 teams, 14,020 players and 12,266 team-seasons. Local IDs were additional. Juventus changed artwork during the 2020 season, so match dates distinguish two variants.
- Cross-checks covered 1,790 team profile IDs. Current names served only to identify teams. Exceptions included Alès punctuation, the full name Rot Weiss Ahlen and Inter Baku vs Inter Milan. The 1,312 football club codes, 223 national team codes and NBA codes are independent of CDN paths. Verify competition codes separately and avoid guessed three-letter codes.
- The baseline had 452 base graphics and 85 dark variants. Each of 1,687 NBA season keys had one mapping. Some early marks, including Boston's, are reproductions. Only a few dark variants came from the league. Other assets retain original colors or use documented adjustments. Decoding checks availability. Authenticity requires separate historical sources.
- Of 12,272 artwork rows, 4,850 used local assets, 6,820 referenced 802 readable external URLs and 602 lacked artwork. The latter included 36 rows for 15 defunct basketball teams and 566 football rows. A total of 193 rows lacked reliable codes, including 86 also missing artwork. Grouping by team, year and missing field yielded 709 entries across 279 teams and 708 team-seasons. Five competition-specific Champions League seasons and the Juventus change explain six additional rows. Early text-only EURO results are tested separately.
- Across 45 font and width combinations, 418,273 desktop checks produced 12,285 ellipses and no wrapped ranking team columns. Two languages, two font sizes and three widths gave 97,416 matchups and 2,741 truncated labels. Inspect legibility and access to full names separately.
- The terminology inventory covered 29 full and 29 compact competition names, 91 competition/award pairs, 130 groups and 77 standardized standings notes. Of 2,722 source strings containing Chinese text, 2,282 had adjacent translation candidates. The 440 remaining sites include fragments, recognition rules and parser names. The report lists file and line. Editorial review, historical verification and TV viewing remain separate.

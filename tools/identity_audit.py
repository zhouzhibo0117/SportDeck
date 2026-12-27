#!/usr/bin/env python3
"""Repeat the offline identity, layout and language review against captured public responses."""
import argparse
import csv
import hashlib
import json
import os
import re
import tempfile
from collections import Counter, defaultdict
from pathlib import Path

import harness as h


def write(path, columns, rows):
    with path.open("w", encoding="utf-8-sig", newline="") as dst:
        writer = csv.writer(dst)
        writer.writerow(columns)
        for row in rows:
            writer.writerow(row)


def rows(path):
    with path.open(encoding="utf-8") as f:
        yield from csv.DictReader(f, delimiter="\t", quoting=csv.QUOTE_NONE)


def strings():
    """Inventory for manual review. Adjacent literals are candidates, not a translation oracle."""
    literal = re.compile(r'"(?:[^"\\\n]|\\.)*"(?:\s*\+\s*"(?:[^"\\\n]|\\.)*")*')

    def value(token):
        return re.sub(r'"\s*\+\s*"', '', token[0][1:-1])

    han = re.compile(r"[\u3400-\u9fff]")
    for base in (h.CORE, h.APP / "java"):
        for file in h.java_files(base):
            source = file.read_text(encoding="utf-8")
            items = list(literal.finditer(source))
            for i, match in enumerate(items):
                text = value(match)
                if not han.search(text):
                    continue
                prefix = source[source.rfind("\n", 0, match.start()) + 1:match.start()]
                if prefix.lstrip().startswith("//"):
                    continue
                before = items[i - 1] if i else None
                after = items[i + 1] if i + 1 < len(items) else None
                kind, english = "context", ""
                if (after and not han.search(value(after))
                        and source[match.end():after.start()].strip() in (",", ":")):
                    kind, english = "adjacent", value(after)
                elif before and not han.search(value(before)) and source[before.end():match.start()].strip() == ":":
                    kind, english = "reverse", value(before)
                yield file.stem, 1 + source.count("\n", 0, match.start()), text, english, kind


# Terms with one meaning across screens. Context-dependent labels such as
# extra time/overtime and Goalkeeper of the Year/Best Goalkeeper stay separate.
TERMS = {
    "选择球员": "Select player",
    "选择赛季": "Select season",
    "编辑同屏": "Edit multiview",
    "翻页": "Page",
    "频道键翻页": "CH ± Page",
    "效力经历": "Team history",
    "分差拆解": "Scoring breakdown",
    "比赛详情": "Game details",
    "有坐标的投篮": "Mapped shots",
    "有坐标": "Mapped",
    "切换到场均": "Show per game",
    "切换到累计": "Show totals",
    "全部赛事": "All competitions",
    "技术统计": "Box Score",
    "常规赛": "Regular season",
    "场均": "Per game",
    "累计": "Totals",
    "已选": "Selected",
    "多场同屏": "Multiview",
    "榜单": "Rankings"
}


def catalog(out, failures):
    names = h.APP / "assets/names.tsv"
    known, labels, addresses = set(), [], set()
    for number, line in enumerate(names.read_text(encoding="utf-8").splitlines(), 1):
        key, *fields = line.split("\t")
        if key in known:
            failures.append(("duplicate", key))
        known.add(key)
        if key in ("crests.soccer", "absent.soccer"):
            for item in fields[0].split():
                if item in addresses or not item.isdecimal():
                    failures.append(("conflicting crest registry", key, item))
                addresses.add(item)
        if key.partition(".")[0] in ("nba", "soccer", "retired", "club", "country", "award", "venue"):
            labels.append([number, key, *fields[:2]])
        if key.startswith(("nba.", "retired.", "soccer.", "club.")) and (
                len(fields) < 2 or not all(x.strip() and x != "-" for x in fields[:2])):
            failures.append(("empty label", key))
    for key in sorted(known):
        if key.startswith(("code.soccer.", "badge.soccer.", "national.soccer.")):
            team = key.partition(".")[2]
            if team not in known or (not key.startswith("national.") and "national." + team in known):
                failures.append(("wrong team namespace", key))
    for id_ in sorted(addresses):
        if "soccer." + id_ not in known or "national.soccer." + id_ in known:
            failures.append(("invalid club badge ID", id_))
    write(out / "catalog.csv", ("line", "id", "localized", "source_if_present"), labels)
    ui = list(strings())
    missing = set(TERMS) - {z.strip() for _, _, z, e, _ in ui if e}
    if missing:
        failures.append(("unpaired glossary terms", sorted(missing)))
    # Keep internal coverage notes out of both the TV and its spoken control labels.
    diagnostics = ("已核", "待核", "核实", "核验", "待查", "需联网", "目录快照", "已验证", "待检查",
                   "Verified online", "Verified entries", "Verified records", "Unverified profiles",
                   "index snapshot", "First listed", "coverage depends on source")
    for file, line, zh, other, kind in ui:
        if any(token in zh or token in other for token in diagnostics):
            failures.append(("viewer audit label", file, line, zh, other))
        if other and zh.strip() in TERMS and other.strip() != TERMS[zh.strip()]:
            failures.append(("inconsistent translation", file, line, zh, other))
        if other and zh.count("|") != other.count("|"):
            failures.append(("unaligned bilingual list", file, line))
    write(out / "glossary.csv", ("zh", "en"), sorted(TERMS.items()))
    write(out / "interface.csv", ("java", "line", "zh", "possible_pair", "context"), ui)
    return {"keys": len(known), "dictionary_labels": len(labels),
            "ui_han_literals": len(ui), "pair_types": dict(Counter(r[-1] for r in ui))}


def pack(out, failures):
    """Reconcile every season alias. An unambiguous alias need not be historically accurate."""
    bases, aliases, night = {}, {}, set()
    for line in (h.ROOT / "tools/beta_crests.tsv").read_text().splitlines():
        key, last, digest, url = line.split("\t")
        if key in bases or not re.fullmatch("[0-9a-f]{64}", digest):
            failures.append(("invalid base or hash", key))
        bases[key] = digest
        match = re.fullmatch(r"nba_([a-z]{3})_(\d{4})", key)
        if not match:
            continue
        start, end = int(match[2]), int(last)
        if start > end:
            failures.append(("reverse interval", key))
        for year in range(start, end + 1):
            alias = f"{match[1].upper()}-{year}"
            if alias in aliases:
                failures.append(("overlap", alias))
            aliases[alias] = key
    for line in (h.ROOT / "tools/beta_night.tsv").read_text().splitlines():
        key, digest, rule = line.split("\t")
        # SVG recipes pin normalized geometry, NBA D variants pin separate files.
        # beta_crests.cjs verifies those bytes when it compiles the private pack.
        if (key in night or key not in bases or not re.fullmatch("[0-9a-f]{64}", digest)
                or (rule.startswith("ink:") and bases.get(key) != digest) or not rule):
            failures.append(("night recipe", key))
        night.add(key)
    write(out / "nba.csv", ("season_key", "artwork", "night_recipe"),
          ((a, key, key in night) for a, key in sorted(aliases.items())))
    return {"base_art": len(bases), "night_recipes": len(night), "nba_season_keys": len(aliases)}, aliases


def crosscheck(out, failures, aliases):
    values, groups, observed = defaultdict(set), Counter(), set()
    teams, people, unknown = set(), set(), set()
    pairs, changes, logos = {}, defaultdict(set), Counter()
    packaged = {row.split("\t")[0] for row in (h.ROOT / "tools/beta_crests.tsv").read_text().splitlines()}
    packaged.update("nba_" + a.lower().replace("-", "_") for a in aliases)
    provider = {}
    for row in (h.ROOT / "tools/crest_sources.tsv").read_text().splitlines():
        key, digest, url, style = row.split("\t")
        provider[url] = "snapshot_" + key
    invalid = re.compile(r'["\ufffd]|&#|â€')
    for a in rows(out / "records.tsv"):
        for k in ("en", "zh", "compact", "cn", "player", "nick"):
            if invalid.search(a[k]):
                failures.append(("invalid name", a["source"], k, a[k]))
        sport, year, team, player = (a[k] for k in ("sport", "year", "id", "pid"))
        groups[a["source"]] += 1
        if player.isdigit():
            people.add((sport, player))
            changes[sport, player].add(a["player"])
            for k in ("player", "nick"):
                if a[k]:
                    values[sport, player, year, k].add(a[k])
        if not team.isdigit():
            continue
        teams.add((sport, team))
        if not a["en"] or not a["zh"] or (sport == "soccer" and a["en"] == a["zh"]):
            failures.append(("untranslated team", sport, team, year, a["en"]))
        if a["resource"] and a["resource"] not in packaged:
            failures.append(("missing resource", a["resource"]))
        if year != "0":
            observed.add((sport, team, year))
        for k in ("en", "zh", "compact", "cn", "abbr", "logo"):
            if a[k]:
                values[sport, team, year, k].add(a[k])
        if a["source"] == "game":
            event = a["league"], a["match"]
            if event in pairs and a["abbr"] and a["abbr"] == pairs[event][1]:
                failures.append(("opponents share a code", event, a["abbr"]))
            pairs[event] = team, a["abbr"]
        if a["source"] == "catalog":
            continue
        url = a["logo"]
        resource = a["resource"] or provider.get(url, "")
        if url and not resource:
            failures.append(("unbundled crest", sport, team, year, url))
        logos[sport, team, year, a["en"], url, resource] += 1
        if "tlogo/bbr/" in url and url.split("/")[-1][:-4] not in aliases:
            failures.append(("unpacked NBA reference", url))
        if not url or not a["abbr"]:
            unknown.add((sport, team, year, a["en"], not url, not a["abbr"]))
    exceptions = []
    for (sport, key, year, field), forms in sorted(values.items()):
        if len(forms) < 2:
            continue
        # Italy's extended 2019/20 season crossed Juventus' design change.
        if ((sport, key, year, field) == ("soccer", "111", "2020", "logo")
                and len(forms) == 2 and any(v.endswith("/500/111.png") for v in forms)
                and any("Juventus_FC_Logo_2017" in v for v in forms)):
            exceptions.append(("dated", key, year, field))
        else:
            failures.append(("conflict", sport, key, year, field, sorted(forms)))
    write(out / "media.csv", ("sport", "team", "year", "name", "reference", "resource", "uses"),
          ((*key, n) for key, n in sorted(logos.items())))
    write(out / "missing.csv", ("sport", "id", "year", "name", "no_url", "no_code"), sorted(unknown))
    write(out / "changes.csv", ("sport", "player_id", "observed_names"),
          ((*k, " / ".join(sorted(v))) for k, v in sorted(changes.items()) if len(v) > 1))
    by_kind = Counter()
    for line in (out / "terms.tsv").read_text().splitlines():
        kind, raw, zh, en = line.split("\t")
        by_kind[kind] += 1
        if not zh or not en or "待核" in zh or (zh == en and kind in ("group", "note")):
            failures.append(("untranslated", raw, zh, en))
    variants = list(rows(out / "widths.tsv"))
    if (len(variants) != 45 or any(int(r["overflow"]) for r in variants)
            or any(int(r["twoLines"]) for r in variants if r["role"] == "column")):
        failures.append(("layout", "inspect widths.tsv"))
    return {"references": sum(groups.values()), "sources": dict(groups),
            "numeric_team_ids": len(teams), "numeric_player_ids": len(people),
            "team_seasons": len(observed), "games": len(pairs), "terms": dict(by_kind),
            "missing_url_or_code": len(unknown), "exceptions": exceptions,
            "width_profiles": len(variants), "layout_checks": sum(int(r["total"]) for r in variants),
            "layouts_with_ellipsis": sum(int(r["ellipsis"]) for r in variants)}


def evidence(out, failures, probes, team_index):
    """Compare the frozen runs with independent snapshots, without contacting a provider."""
    result = {}
    if probes:
        with probes.open(encoding="utf-8-sig", newline="") as src:
            valid = {r["URL"]: r["digest"] for r in csv.DictReader(src)
                     if r["status"] in {"ok", "image"} and re.fullmatch(r"[a-f0-9]{64}", r["digest"])}
        with (out / "media.csv").open(encoding="utf-8-sig", newline="") as src:
            media = list(csv.DictReader(src))
        used = {a["reference"] for a in media if a["reference"] and not a["resource"]}
        for row in (h.ROOT / "tools/crest_sources.tsv").read_text().splitlines():
            key, digest, url, style = row.split("\t")
            if valid.get(url) != digest:
                failures.append(("unverified offline snapshot", key))
        result["snapshot_art_entries"] = sum(a["resource"].startswith("snapshot_") for a in media)
        for url in sorted(used - valid.keys()):
            failures.append(("unverified image URL", url))
        result["checked_remote_references"] = len(used & valid.keys())
        result["missing_art_entries"] = sum(not a["reference"] for a in media)
        result["bundled_art_entries"] = sum(bool(a["resource"]) for a in media)
        result["probe_snapshot_sha256"] = hashlib.sha256(probes.read_bytes()).hexdigest()
    if team_index:
        with team_index.open(encoding="utf-8-sig", newline="") as src:
            directory = list(csv.DictReader(src))
        with (out / "catalog.csv").open(encoding="utf-8-sig", newline="") as src:
            names = {a["id"]: (a["localized"], a["source_if_present"]) for a in csv.DictReader(src)
                     if a["id"].startswith(("soccer.", "nba."))}
        seen = set()
        for r in directory:
            key = r["标识"]
            if key in seen or names.get(key) != (r["中文"], r["英文"]):
                failures.append(("changed team identity", key))
            seen.add(key)
        for key in sorted(set(names) - seen):
            failures.append(("unreviewed team", key))
        result["checked_directory_entries"] = len(seen)
        result["index_snapshot_sha256"] = hashlib.sha256(team_index.read_bytes()).hexdigest()
    return result


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("--static", action="store_true", help="Run directory, terminology and crest checks without archives")
    cli.add_argument("--archive", type=Path)
    cli.add_argument("--draws", type=Path)
    cli.add_argument("--output", required=True, type=Path)
    cli.add_argument("--probes", type=Path, help="Independent image probe CSV with URL, status and digest")
    cli.add_argument("--team-index", type=Path, help="Reviewed bilingual directory CSV")
    args = cli.parse_args()
    if args.static:
        if args.archive or args.draws or args.probes or args.team_index:
            cli.error("--static does not replay snapshots")
    elif not args.archive or not args.draws:
        cli.error("provide --archive and --draws or use --static")
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=True)
    failures = []
    report = catalog(out, failures)
    counts, aliases = pack(out, failures)
    report.update(counts)
    if not args.static:
        jar = Path(os.environ.get("JSON_JAR", h.ROOT / ".gradle/json-20250107.jar")).resolve()
        h.require(jar, args.archive / "results.tsv")
        with tempfile.TemporaryDirectory(prefix="identity-") as folder:
            h.run("javac", "--release", 8, "-encoding", "UTF-8", "-cp", jar, "-d", folder,
                  *h.java_files(h.CORE), *h.java_files(h.TEST))
            java = ("java", "-Xmx1350m", "-Djava.awt.headless=true", "-cp",
                    os.pathsep.join([folder, str(jar)]), "tv.sportdeck.IdentityAudit")
            replay = h.run(*java, args.archive.resolve(), args.draws.resolve(), out / "records.tsv", capture=True)
            print(replay, flush=True)
            report["replay"] = replay.splitlines()
            h.run(*java, out / "records.tsv", out / "widths.tsv")
        report.update(crosscheck(out, failures, aliases))
        report.update(evidence(out, failures, args.probes, args.team_index))
    report["mode"] = "static" if args.static else "replay"
    report["failures"] = failures
    report["version"] = h.app_config()["versionName"]
    report["catalog_sha256"] = hashlib.sha256((h.APP / "assets/names.tsv").read_bytes()).hexdigest()
    result = json.dumps(report, indent=2, ensure_ascii=False)
    (out / "summary.json").write_text(result + "\n", encoding="utf-8")
    if args.static and not failures:
        print(f"PASS: {report['keys']} catalog keys, {len(TERMS)} bilingual terms, "
              f"{counts['base_art']} crest keys, {counts['nba_season_keys']} NBA editions")
    else:
        print(result[:2500])
    if failures:
        raise SystemExit(f"Review {len(failures)} failures in summary.json")


if __name__ == "__main__":
    main()

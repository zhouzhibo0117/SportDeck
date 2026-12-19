#!/usr/bin/env python3
"""Verify the packaged UEFA ID crosswalk against local, paired ESPN and UEFA squad snapshots."""
import argparse
from collections import defaultdict
import html
import json
from pathlib import Path
import re
import unicodedata

ROOT = Path(__file__).resolve().parents[1]
INDEX = ROOT / "app/src/main/assets/names.tsv"
PHOTOS = re.compile(
    r'<pk-avatar[^>]+alt="([^"]+)"[^>]+src="https://img\.uefa\.com/imgml/TP/players/'
    r'(\d+)/2027/324x324/(\d+)\.jpg"'
)
LATIN = str.maketrans({"ø": "o", "æ": "ae", "ł": "l", "ı": "i", "đ": "d", "ð": "d", "œ": "oe"})


def normalized(name):
    folded = html.unescape(name).casefold().translate(LATIN)
    return "".join(ch for ch in unicodedata.normalize("NFKD", folded) if ch.isalnum())


def pair(folder, team_id):
    data = json.loads((folder / f"{team_id}.json").read_text(encoding="utf-8"))
    page = (folder / f"{team_id}.html").read_text(encoding="utf-8")
    if data["team"]["id"] != team_id:
        raise ValueError(f"Wrong ESPN club for {team_id}")
    espn = defaultdict(set)
    uefa = defaultdict(set)
    for person in data["athletes"]:
        full_name = person.get("firstName", "") + " " + person.get("lastName", "")
        for name in [person.get("displayName", ""), person.get("fullName", ""), full_name]:
            key = normalized(name)
            if len(key) > 2 and re.fullmatch(r"[0-9]{1,16}", person["id"]):
                espn[key].add(person["id"])
    for name, competition, uid in PHOTOS.findall(page):
        uefa[normalized(name)].add((competition, uid))
    matched = set()
    for name, ids in espn.items():
        if len(ids) == len(uefa[name]) == 1:
            matched.add((next(iter(ids)), next(iter(uefa[name]))))
    if not matched:
        raise ValueError(f"No unique matches for {team_id}. Verify club pairing and season.")
    return matched


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("folder", type=Path, help="Local <ESPN team id>.json and .html pairs")
    cli.add_argument("--write", action="store_true", help="Replace only u.* entries")
    args = cli.parse_args()
    ledger = (ROOT / "docs/MEDIA.md").read_text(encoding="utf-8")
    clubs = re.findall(r"^\| ([0-9]+) \| .*?\[ESPN\]", ledger, re.MULTILINE)
    if len(set(clubs)) != 108 or len(clubs) != 108:
        raise ValueError("Expected three complete sets of 36 clubs")
    mapping, reverse = defaultdict(set), defaultdict(set)
    for team in clubs:
        for aid, choice in pair(args.folder, team):
            mapping[aid].add(choice)
            reverse[choice[1]].add(aid)
    rows = []
    for aid in sorted(mapping, key=int):
        if len(mapping[aid]) == 1:
            code, uid = next(iter(mapping[aid]))
            if len(reverse[uid]) == 1:
                rows.append(f"u.{aid}\t{code}\t{uid}")
    lines = INDEX.read_text(encoding="utf-8").splitlines()
    if args.write:
        other = [line for line in lines if not line.startswith("u.")]
        INDEX.write_text("\n".join(other + rows) + "\n", encoding="utf-8")
    elif rows != [line for line in lines if line.startswith("u.")]:
        raise ValueError("Crosswalk changed. Review source snapshots before updating.")
    print(f"{len(clubs)} clubs, {len(rows)} uniquely matched player IDs, no images stored")


if __name__ == "__main__":
    main()

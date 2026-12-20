# Live TV rules

The [live-rules branch](../../../tree/live-rules) supplies channel labels, team aliases, selectors and media hosts. The APK contains defaults and the verification key.

## On the TV

**Settings → Live TV** shows the active revision, last check and result. Automatic checks are on by default. The foreground app checks when due, normally every six hours. Three consecutive failed discoveries can bring the next check forward. Failed checks and early retries have a 15-minute cooldown. Missing matches and explicit access refusals do not count as failed discoveries.

**Check for rule updates** also works with automatic checks off. **Restore** takes two presses of OK, switches to built-in rules and disables automatic checks. Back cancels the confirmation. Either a manual check or enabling automatic checks can restore the same verified revision.

The TV requests `rules-v1.txt` through the GitHub Contents API by numeric repository ID. A failed or rejected response triggers a project metadata lookup. The repository ID and name must match before the TV can construct the two jsDelivr paths. The lookup and downloads share a 12-second deadline. An unreachable metadata endpoint also blocks mirror discovery. The active rules remain in place. All candidates pass the same signature and revision checks.

The TV saves two signed packages as single-line hex, the highest revision and its digest. It verifies the saved packages on load. Corruption or expiry falls back to a verified previous package or to the built-in rules. A failed download leaves valid rules in place. Restoring the defaults keeps the revision floor. Turning off automatic checks does not extend the expiry.

## What can change

The signed body uses UTF-8, a single space between fields, LF line endings and a final LF. Its first line is `sportdeck-v1 REVISION ISSUED EXPIRES`. Revision is a positive, increasing integer. The two timestamps are UTC Unix seconds. Validity cannot exceed 366 days. One file holds up to 256 directives and 32 KiB including the signature line. The parser rejects an invalid package as a whole.

| Directive | Effect |
| --- | --- |
| `label 中文高清Q 4` | Set the priority of a known family. A lower digit wins within a language and resolution group. |
| `channel 中文原画B 3 Chinese_Original` | Add a literal family with an English name. The TV accepts only a restricted prefix and alphabet. Numbered suffixes remain visible. |
| `alias soccer/367 托特纳姆` | Add an alias to a provider team ID within a sport. Known names of other teams stay reserved. |
| `selector sub_channel channels-v2` | Replace one class or ID token in a built-in selector. See the [allowed names](../core/src/main/java/tv/sportdeck/LiveRules.java). |
| `root edge.example.org` | Admit an exact HTTPS hostname for an initial playlist and its resources. |
| `cdn child.example.org` | Admit an exact child hostname only through a trusted master. It cannot supply the initial playlist. |

See the [published body](../../../blob/live-rules/rules.txt) for active additions. Each revision is a complete set of additions to the built-in defaults. Removing an addition means omitting it in a higher revision.

The APK retains competition, kickoff, team order, unique match and active channel checks. It excludes presenter and ad labels and validates playlists before playback. A reader cannot download code through this format. Scripts, arbitrary CSS, regexes, stream URLs, credentials and wildcard hosts are unsupported. Changes to the match origin, JRS bulletin trust, verification key, protocol or player require an app update.

A rules change invalidates discovery results. An open player, including manual switching, uses its original snapshot until Back. A missing playlist (HTTP 404 or 410) marks the feed unavailable for one minute in that session. The TV can keep playing the previous feed. A new rules release cannot supply missing video or change a provider's access policy.

## Publish a revision

Use the application checkout for tooling and a separate checkout of the rules branch for data. Use the same JDK and JSON dependency as the [desktop harness](DEVELOPMENT.md#setup). Signing also requires OpenSSL and the original rule signing key outside either checkout. Keep that key separate from Android signing material. Do not upload it to the repository or CI.

```sh
git fetch origin live-rules
git worktree add ../sportdeck-rules live-rules
python3 tools/harness.py test --suite video
```

Edit `rules.txt` in the rules checkout. Increment the revision and renew the timestamps. Set `SPORTDECK_RULE_KEY` in the local shell to the external signing key path. The signing tool verifies the result with the APK parser and pinned public key before replacing the output file.

```sh
python3 tools/live_rules.py sign ../sportdeck-rules/rules.txt --output ../sportdeck-rules/rules-v1.txt
python3 tools/live_rules.py verify ../sportdeck-rules/rules-v1.txt
git -C ../sportdeck-rules diff -- rules.txt
git -C ../sportdeck-rules add rules.txt rules-v1.txt
git -C ../sportdeck-rules commit -m "Update Live TV rules"
git -C ../sportdeck-rules push origin live-rules
python3 tools/live_rules.py probe ../sportdeck-rules/rules-v1.txt
```

The first line of `rules-v1.txt` is the hexadecimal RSA/SHA-256 signature of every byte that follows its LF. The offline verifier checks signature, grammar, dates and cache round-trip. The probe compares the public bytes on each host. If a mirror lags, recheck after propagation. Never reuse a revision for changed bytes. To roll back, sign the last known good body with a new, higher revision and current dates.

## Release checks

Run the [full checks](DEVELOPMENT.md#checks) and verify the archive allowlist. Exercise automatic and manual updates, disabling checks, reset confirmation, Back, retained playback and channel switching on hardware. Record the exact build and distinguish device observations from [desktop results](VERIFICATION.md).

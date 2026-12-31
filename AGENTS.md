# Contributing to SportDeck

Read the [remote guide](docs/REMOTE.md), [current state](docs/STATE.md) and [build instructions](docs/DEVELOPMENT.md). Use this file as the shared entry point for coding tools.

## Parallel work by default

In every SportDeck conversation, spawn sub-agents for independent work by default when the tools are available. Start them early and keep the main task moving. Handle short, sequential or tightly coupled tasks directly, and respect requests to work solo.

- Give each agent a distinct scope, write ownership and expected result. Parallelize independent implementation, visual review, test analysis and documentation. Keep one writer per file and one input driver per emulator.
- The lead agent coordinates shared changes and builds, reviews the combined result and runs the final checks. Verify the installed APK hash for each emulator and keep results from different builds separate. Parallel work grants no additional device, publishing or other permissions.

## Test scope and turnaround

In every conversation, choose the smallest [test scope](docs/DEVELOPMENT.md#test-scope) that covers the change. Use the highest applicable tier for mixed changes. A release always requires full verification.

- Visual adjustments (2–4 minutes). Run affected desktop checks and inspect the changed states in the TV emulator.
- Interaction or logic changes (3–6 minutes). Reproduce the issue, cover shared paths and edge cases, then replay the affected routes.
- Major features and releases (10–20 minutes). Run the full suite and release checks. Use the physical TV only for requested runs or hardware-specific cases.

These are planning targets. Expand coverage when a check fails or risk increases. Run independent checks in parallel, reuse verified inputs, and share one verified build across routes. Report failures, fixes and any untested scope.

## Project checks

- Keep Android APIs in `app`. Put focus transitions, parsing and layouts in `core` so desktop tests exercise the same paths as the TV.
- Treat a competition and event ID as the match identity. Join teams by ID. Cover away-first payloads, missing fields, different match states and late callbacks. Keep past results and replay state outside the live board.
- Reproduce bugs through the reported entry point. Trace the shared cause, audit sibling paths and contrary examples, add a regression case and replay the original interaction. Keep the [emulator checklist](docs/EMULATOR_QA.md) current.
- Isolate build outputs. Split long walks into named routes and retain results for each segment.
- Use desktop fixtures and a dedicated Android TV emulator for routine regression. Reserve physical TV tests for the [hardware cases](docs/DEVELOPMENT.md#android-tv-emulator) or a requested device run.
- Test both languages, both themes, reduced motion, long names, offline placeholders and Back. Keep player names in their original Latin spelling. Load media only for visible records.
- Scope identities to a sport. Validate team and athlete matches before using alternate portraits. Keep individual awards separate from team titles. Update [title references](docs/CHAMPIONS.md) with the catalog.
- For any change to names, logos, dates, text layout or translations, run the [seven identity and bilingual checks](docs/IDENTITY_QA.md). Review new omissions and machine checks separately from historical evidence and linguistic review.
- Run `python3 tools/harness.py check` and `python3 tools/source_archive.py --check-git` for releases. Run the relevant network probes for feed changes. Keep desktop results separate from measurements on hardware.
- Keep signing material, local paths, device identifiers, caches and raw media out of commits and source releases. Use the source archive allowlist.
- Only create an annotated Git tag `v<versionName>` when building a GitHub Release. Verify the tag target against the tested source. Skip local builds, emulator tests and private TV Betas.
- Keep both READMEs, the [release history](CHANGELOG.md) and [project state](docs/STATE.md) in sync. Record unresolved coverage limits. Do not infer an installation from a successful build.

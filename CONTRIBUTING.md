# Contributing to SportDeck

## Report a problem

Search [open and closed issues](https://github.com/zhouzhibo0117/SportDeck/issues?q=is%3Aissue) first. Reports in English or Chinese are welcome. See the [code of conduct](CODE_OF_CONDUCT.md).

| Report | What helps |
| --- | --- |
| [TV or app problem](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=bug_report.yml) | TV model, app version, starting screen and remote keys in order |
| [Match or player data](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=data.yml) | Competition, teams, local date, time zone, last update and a public reference |
| [Feature request](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=feature_request.yml) | The viewing scenario and how you would control it |
| [Private security report](SECURITY.md) | Impact and steps to reproduce, shared privately |

Remove account details, network addresses and device identifiers from screenshots and logs.

## Send a change

1. Start a branch from `main`. For a large feature, describe the viewing scenario in an issue first.
2. Keep Android-specific work in `app`. Put parsing, focus rules and layouts in `core`. Follow the [project conventions](AGENTS.md).
3. Follow the [setup guide](docs/DEVELOPMENT.md#setup). Run `python3 tools/harness.py check` for code changes. For Gradle changes, run `./gradlew :core:check :app:assembleDebug`. Run relevant provider probes for feed changes. For docs and packaging, stage the intended files and run `python3 tools/source_archive.py --check-git --output-dir dist/check`.
4. Describe what changed and how you checked it. For UI work, include English and Simplified Chinese examples and check both themes, reduced motion, long names and Back. Identify desktop previews and device captures separately.

Use English for code comments, commit messages and developer documentation. Keep both READMEs in sync. Preserve original player names and localized TV labels. Keep local paths, raw media collections, credentials, APKs and device logs out of commits.

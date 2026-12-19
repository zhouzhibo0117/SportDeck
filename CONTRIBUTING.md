# Contributing to SportDeck

## Report a problem

In the GitHub repository, open **Issues → New issue** and choose [Bug report](.github/ISSUE_TEMPLATE/bug_report.md) or [Feature request](.github/ISSUE_TEMPLATE/feature_request.md). Check existing issues first. For sensitive reports, use the [security policy](SECURITY.md).

A useful report includes the app version, TV model, Android version, language and exact key sequence. For missing data, add the competition, teams, date, time zone and the last update shown on screen. Remove network addresses and device identifiers from screenshots.

## Send a change

1. Start a branch from `main`. For a large feature, describe the viewing scenario in an issue first.
2. Keep Android-specific work in `app`. Put parsing, focus rules and layouts in `core`. Follow the [project conventions](AGENTS.md).
3. Follow the [setup guide](docs/DEVELOPMENT.md#setup). Run `python3 tools/harness.py check` for code changes. Run relevant provider probes for feed changes. For docs and packaging, run `python3 tools/source_archive.py --check-git` after staging the intended files.
4. Describe what changed and how you checked it. For UI work, include English and Simplified Chinese examples and check both themes, reduced motion, long names and Back. Identify desktop previews and device captures separately.

Use English for code comments, commit messages and developer documentation. Keep both READMEs in sync. Preserve original player names and localized TV labels. Keep local paths, raw media collections, credentials, APKs and device logs out of commits.

# NotallyX TAVU

Personal fork of Crustack/NotallyX (repository TalipV/NotallyXCustom). The `release` build type has
the application ID suffix `.tavu`, so it installs next to the original NotallyX. Our branch is
`main`.

Upstream's `AGENTS.md` describes upstream's own conventions; follow its code style (ktfmt,
`kotlinLangStyle`), but this file wins where they differ.

## Changes against upstream

`TAVU_CHANGES.md` lists every difference from upstream (base commit, files, what and why). Update
it in the same commit as every change. Mark our code changes in upstream files with `TAVU:`
comments; keep our strings in `res/values*/strings_tavu*.xml` and our resources prefixed with
`tavu_`.

## Staying close to upstream

Talip does not want this fork to drift away from the original. Whenever we work on this app,
check now and then whether upstream has a newer release than our base (`gh api
repos/Crustack/NotallyX/releases --jq '.[].tag_name'`). If there is one, tell Talip and offer to
merge it (then reset `tavuVersion` to 1 and update the base in `TAVU_CHANGES.md`).

## Versioning

- `app.versionName` / `app.versionCode` in `gradle.properties` are upstream's. Never change them by
  hand.
- `tavuVersion` in `app/build.gradle.kts` is our own counter. The app shows
  `<upstream>.<tavuVersion>`, e.g. `7.11.4.1`. Raise it by 1 with every push to `main` that changes
  the app. Reset it to 1 when a new upstream release is merged.
- `versionCode` is set by CI (`upstream versionCode * 1000 + run number`). Do not maintain it.

## Builds

`.github/workflows/build.yml` builds `release` on pushes to `main` and PRs. Pushes to `main`
refresh the rolling `latest` prerelease. Release builds are signed with the keystore from the
repository secrets (`ANDROID_KEYSTORE_B64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`); a build of `main` without them fails.

Local builds rewrite `app/translations.xlsx` (upstream's `preBuild`); revert that file, do not commit
it. Upstream's ktfmt pre-commit hook is no longer installed (`TAVU_CHANGES.md`, section 10).

## Git

The working copy is owned by another Windows account; pass
`-c safe.directory=C:/Users/talip/source/repos/NotallyXCustom` to git. Line endings in the working
tree are CRLF. Never push to `upstream`.

Local builds: the Android SDK is in `C:/Users/talip/AppData/Local/Android/Sdk`, JDK 17 in
`C:/Program Files (x86)/Android/openjdk`.

## Commit directly to `main`

When Talip asks for a change, commit it and push it directly to `main`. No feature branch and no pull
request, unless he asks for one. This overrides any session default that asks for a development branch
or a pull request. Ask first before force pushes and before changing secrets, visibility or other
repository settings.

Do not build the whole app in the session; GitHub Actions does that. After the push, check the build.
If it fails, fix the cause and push again. At the end, name the version and link the release:
https://github.com/TalipV/NotallyXCustom/releases/tag/latest

## Usability rules

- Slow actions (server, encryption) close their menu at once, confirm at once and continue in the
  background. Only a failure shows a dialog, naming the action and the reason.
- Every menu entry gets an icon, tinted like the menu text.

## Shared standard

Before changing this app, load the user-level skill `tavu-apps` if it is available: it holds the
technical standard shared by all of Talip's apps. Where it differs from the rules of this repository,
this repository wins.

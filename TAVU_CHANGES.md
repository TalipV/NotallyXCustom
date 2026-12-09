# Changes against upstream NotallyX

This file lists every place where this fork (NotallyX TAVU) differs from the original NotallyX.
Keep it complete: every change to upstream files or new file is recorded here in the same commit.
In the code, our changes are marked with `TAVU:` comments, so `git grep -n "TAVU"` finds them.

## Upstream base

| | |
|---|---|
| Upstream repository | https://github.com/Crustack/NotallyX (formerly PhilKes/NotallyX) |
| Base | newest commit of upstream's `main`, after release `v7.11.4` |
| Base commit | `39225b8e` (2026-10-30) |
| Upstream version | 7.11.4 (versionCode 71140) |

Full diff against upstream: `git diff 39225b8e main`.

When upstream is merged, update this table and check every entry below against the new upstream
code.

## 1. Own app identity (installs next to the original app)

- `app/build.gradle.kts`, build type `release`: `applicationIdSuffix = ".tavu"`, so the package is
  `com.philkes.notallyx.tavu`. The `namespace` is unchanged. (`beta` keeps upstream's `.beta`.)
- `app/src/release/res/values/strings_tavu.xml` (new): `app_name` is "NotallyX TAVU" (overrides
  upstream's string, which is not touched).

## 2. Versioning

- `app/build.gradle.kts`: `tavuVersion` (own counter) as `versionNameSuffix` of `release`
  (`7.11.4.1`); `versionCode` in CI = upstream's `app.versionCode` (`gradle.properties`) * 1000 +
  run number.

## 3. Release signing

- `app/build.gradle.kts`: signing config `release` from the environment variables
  `TAVU_KEYSTORE_FILE`, `TAVU_KEYSTORE_PASSWORD`, `TAVU_KEY_ALIAS`, `TAVU_KEY_PASSWORD`; without
  them `release` uses the debug keystore. Upstream read its own Gradle properties and failed
  without them.
- `scripts/tavu-setup-signing.ps1` (new): created the keystore (alias `notallyx-tavu`, certificate
  SHA-256 `0F:50:DF:DC:0B:EB:39:9E:44:ED:03:5B:1F:D3:AC:A7:B1:22:1C:E3:50:B3:04:87:D4:4A:13:E2:17:E1:23:D4`)
  and set the repository secrets. Run once; it never overwrites a keystore.

## 4. CI

- `.github/workflows/build.yml` (new): builds `release` on pushes to `main` and PRs; pushes to `main`
  refresh the prerelease `latest`. Skips `testReleaseUnitTest` and `generateChangelogs`, which
  upstream's `assembleRelease` runs (the latter calls the GitHub API and rewrites
  `gradle.properties`).
- `.github/workflows/deploy.yaml`, `update-translation-coverage.yaml`: only `workflow_dispatch`
  (upstream: on pushes to `main`, for its documentation site and README).

## 5. Update check

- Whenever the main screen comes to the front, the app reads the title of our GitHub release `latest`
  in the background (at most every 5 minutes). If that version is newer than the installed one, a
  dialog locks the app until that version is skipped ("Skip this version") or installed; "Open
  download page" keeps it open. Errors (e.g. offline) show nothing.
- `app/src/main/java/com/philkes/notallyx/tavu/update/TavuUpdateCheck.kt` (new, same file in all
  TAVU apps), `res/values*/strings_tavu_update.xml` (new), provider in `AndroidManifest.xml`.
- It needs a public repository and the release title "TAVU <version> (...)" that the CI writes.
- `AndroidManifest.xml`: permission `INTERNET` (since 7.11.4.4). Upstream NotallyX has no network
  access at all; without it the check failed silently. Only the update check uses it.

## 6. New files

- `CLAUDE.md`, `TAVU_CHANGES.md`.

## 7. Empty lines in lists (since 7.11.4.2)

- `presentation/viewmodel/edit/NoteModel.kt` (`getBaseNote`): empty items between others are kept, so
  a list can have empty lines; only empty items at the end are dropped. Upstream dropped every empty
  item when saving.

## 8. Back from a note opened by a widget (since 7.11.4.2)

- `presentation/activity/note/EditActivity.kt` (`tavuOpenNotesListIfAlone`): a note that is alone in
  its task (opened from a widget or a reminder) opens the notes list when it is closed, instead of
  going back to the home screen. Notes shared from other apps (`ACTION_SEND`) go back there as before.

## 9. Label widget (since 7.11.4.2)

- A second widget, "Label (all notes)": the label as a header, then every note of that label (pinned
  first, newest first) with its whole text, to scroll through; lists show their items as lines with
  ☐ / ☑. Tapping a note opens it. The label is chosen when the widget is added; tapping the empty
  widget or "reconfigure" (long press) chooses again. Locked like upstream's widget when the app lock
  is on.
- `tavu/widget/TavuLabelWidgetProvider.kt`, `TavuLabelWidgetService.kt`, `TavuLabelWidgetFactory.kt`,
  `TavuLabelWidgetConfigureActivity.kt` (new), `res/xml/tavu_label_widget.xml` (new), strings
  `res/values*/strings_tavu.xml` (new), receiver, service and activity in `AndroidManifest.xml`.
- `presentation/widget/WidgetProvider.kt` (`updateWidgets`): updates the label widgets too (notes
  changed, app locked or unlocked). Notes open through upstream's `ACTION_OPEN_NOTE` / `ACTION_OPEN_LIST`.

## 10. No ktfmt pre-commit hook (since 7.11.4.2)

- `app/build.gradle.kts`: `preBuild` no longer depends on `installLocalGitHooks`, which copied a hook
  into `.git/hooks` that formats Kotlin files with Gradle before every commit. `ktfmtPrecommit` and
  `installLocalGitHooks` stay available by hand.

## 11. Shorter "..." menu in a note (since 7.11.4.3)

- The actions from "Labels" to "Archive" except "Duplicate" and "Export" (labels, color, share,
  delete, archive) are one row of icons at the top of the sheet; the label shows on a long press.
  The other actions follow below as before.
- `presentation/view/note/action/ActionBottomSheet.kt` (`Action.tavuIconOnly`, `addTavuIconRow`),
  `MoreNoteBottomSheet.kt` (`TAVU_ICON_ACTIONS`).

## 12. Widget: tapping a list item's text opens the note (since 7.11.4.5)

- In the note widget, only the checkbox of a list item checks it off; tapping its text opens the
  note, like tapping the title. Upstream's checkbox carried the text, so the whole row toggled.
- `res/layout-v31/widget_list_item.xml`, `widget_list_child_item.xml` (checkbox without text plus
  the `TextView` `CheckBoxText`), `presentation/widget/WidgetFactory.kt` (`getListItemView`). Below
  Android 12 the text opens the note and the rest of the row still toggles.

## 13. Backspace at the start of a list item merges it into the item above (since 7.11.4.6)

- Backspace with the cursor at the start of a non-empty item appends its text to the item above and
  removes it, like deleting a line break; the cursor goes to the join. Undo restores both items.
  Upstream only deleted empty items this way. Items with children (they would be deleted with it)
  and merging into a checked item are left out.
- `presentation/view/note/listitem/ListManager.kt` (`tavuMergeWithPrevious`),
  `adapter/ListItemVH.kt` (key listener), test `TavuListManagerEditTest.kt`.

## 14. Enter in a list item moves the text after the cursor into the new item (since 7.11.4.7)

- Enter (the keyboard's "next" key) splits the item at the cursor: the text after the cursor goes
  into the new item below, with the cursor at its start, like a line break in a text. One undo
  step. With the cursor at the end, an empty item is added as before (upstream always did that).
- `presentation/view/note/listitem/ListManager.kt` (`tavuSplit`), `adapter/ListItemVH.kt`
  (`setOnNextAction`), test `TavuListManagerEditTest.kt`.

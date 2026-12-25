# AGENTS.md — Open Organizer

This repo (workspace root) is a fork of [FossifyOrg/Messages](https://github.com/FossifyOrg/Messages),
being turned into **Open Organizer**: Fossify Messages plus inbox folder
classification (Personal / Transactions / Promotions / Starred) and, over
time, the other organizer features described in `reference/SOURCE-MAP.md`.
See [DECISION.md](DECISION.md) for why this base was chosen and
[STATUS.md](STATUS.md) for what is actually implemented right now.

## Repo facts

- No remote to Fossify's upstream repo is configured anymore (the user does not intend
  to push there). The only remote is `ghpublic` →
  `https://github.com/arafathsohann/open-organizer.git`, and `main` tracks
  `ghpublic/main`. Work happens on `main`; do not use `gh-public`
  (an unrelated orphan-history branch, left as-is).
- License: **GPL-3.0**, inherited from Fossify. Any code added to `app/` is distributed
  under the same license. Do not copy proprietary (e.g. Microsoft SMS Organizer)
  code or non-free assets into this tree — see the licensing note in DECISION.md.
- Package/app id: `org.openorganizer.sms` (set via `APP_ID` in `gradle.properties`).
  Kotlin/R/BuildConfig **namespace** is intentionally kept as `org.fossify.messages`
  (set directly in `app/build.gradle.kts`, no longer derived from `APP_ID`) so upstream
  source keeps compiling unchanged against existing `org.fossify.messages.*` imports.
  Do not re-couple `namespace` back to `APP_ID` without a package-wide rename.

## Where organizer-specific code lives

- `app/src/main/kotlin/org/fossify/messages/organizer/` — new package, isolated from
  upstream Fossify code. `OrganizerFolder` (enum) + `OrganizerFolderClassifier`
  (regex keyword rules) live here; `SmartClassifier` layers sender choices and learning on top.
  `backend/` is the optional self-hosted server; keep `Tokenizer` and `backend/model.py` in step.
- `app/src/test/kotlin/org/fossify/messages/organizer/` — JUnit tests for the above
  (`OrganizerFolderClassifierTest`, 6 cases).
- Upstream files touched directly (keep these diffs small and mergeable):
  `activities/MainActivity.kt`, `adapters/BaseConversationsAdapter.kt`,
  `adapters/ConversationsAdapter.kt`, `res/layout/activity_main.xml`,
  `res/layout/item_conversation.xml`, `res/menu/menu_main.xml`,
  `res/values/strings.xml`, `res/values/donottranslate.xml`, plus the new
  `organizer_*` color/drawable/style resources (folder chips, tab icons, inbox
  row/header styling for the SMS-Organizer-style redesign).
- Prefer adding new behavior in `organizer/` and wiring it into upstream activities
  with minimal, reviewable edits, rather than rewriting upstream classes.

- The bottom bar is `res/layout/organizer_bottom_bar.xml` + `organizer/BottomBar.kt`,
  included by `activity_main.xml` and `activity_organizer_list.xml`. Extra inbox menu
  actions go in `organizer/InboxMenu.kt`.
- `private-data/` (gitignored) holds the owner's real SMS export and SMS Organizer
  folder labels, for measuring sorting accuracy. Never commit it, quote its contents,
  or copy real messages into `app/`, tests or docs.

## Build & test

The app has two flavors, `foss` and `gplay`; there is no flavor-less
`assembleDebug`/`testDebugUnitTest` task.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testFossDebugUnitTest :app:testGplayDebugUnitTest
```

Debug APK output: `app/build/outputs/apk/foss/debug/` and
`app/build/outputs/apk/gplay/debug/`. See [STATUS.md](STATUS.md) for the last
verified build/test/smoke-test run.

## Conventions

- Kotlin style matches the surrounding Fossify code (no new formatter/linter config).
  `detekt` and `lint` baselines are upstream's; don't regenerate them casually.
- New classification rules go in `OrganizerFolderClassifier` with a matching test in
  `OrganizerFolderClassifierTest` — add a test per rule/locale example, not just happy path.
- Classification only changes what the inbox *shows* (grouping/filtering); it must never
  mutate SMS/MMS storage or the Android content provider.
- Don't touch MMS/SMS delivery, backup, or blocking code paths while adding organizer
  features unless the task specifically requires it — those are upstream's maintained,
  tested paths and the whole point of this fork is to not have to reimplement them.

## Workspace context

`reference/` holds decompiled-APK research trees (`1.0.32/`, `1304.0.1/`) for the
original Microsoft SMS Organizer app, plus `SOURCE-MAP.md` indexing them. It is
gitignored (not part of this repo's history) and is reference-only — do not import
code from it directly; use it to specify behavior, then implement it natively against
Fossify's architecture here. An earlier from-scratch Kotlin prototype
(`kotlin-rewrite/`) existed and was deleted once this fork superseded it; see
[DECISION.md](DECISION.md) for why.

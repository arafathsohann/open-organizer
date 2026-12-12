# AGENTS.md — Open Organizer

This repo (workspace root) is a fork of [FossifyOrg/Messages](https://github.com/FossifyOrg/Messages),
being turned into **Open Organizer**: Fossify Messages plus inbox folder
classification (Personal / Transactions / Promotions / Starred) and, over
time, the other organizer features described in `reference/SOURCE-MAP.md`.
See [DECISION.md](DECISION.md) for why this base was chosen and
[STATUS.md](STATUS.md) for what is actually implemented right now.

## Repo facts

- Upstream remote `origin` still points at `https://github.com/FossifyOrg/Messages.git`.
  Do not push here; this is a local working fork. Keep the ability to `git fetch origin`
  and diff against upstream for updates.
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
  (regex-based preview classifier) live here.
- `app/src/test/kotlin/org/fossify/messages/organizer/` — JUnit tests for the above.
- Upstream files touched directly (keep these diffs small and mergeable):
  `activities/MainActivity.kt`, `res/layout/activity_main.xml`,
  `res/values/strings.xml`, `res/values/donottranslate.xml`,
  `res/color/organizer_folder_text.xml`, `res/drawable/organizer_folder_chip.xml`.
- Prefer adding new behavior in `organizer/` and wiring it into upstream activities
  with minimal, reviewable edits, rather than rewriting upstream classes.

## Build & test

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

Debug APK output: `app/build/outputs/apk/debug/`.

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

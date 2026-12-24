# STATUS.md

**Updated:** 24 December 2026

Source of truth for what actually exists in this fork right now. Update this file in
the same turn as any change that adds, removes, or finishes a feature — see
[CLAUDE.md](CLAUDE.md).

## Base

- Forked from Fossify Messages at upstream commit `314d2322` ("chore: update lint
  baselines (#966)"), v1.10.3 (27). `origin` remote still points at
  `https://github.com/FossifyOrg/Messages.git`; no fetch/merge from upstream has
  happened since forking.
- Rebranded strings/app id: `app_name` → "Open Organizer", `app_launcher_name` →
  "Open Organizer" (debug: "Open Organizer Debug"), `package_name` /
  `APP_ID` → `org.openorganizer.sms`. Kotlin namespace intentionally left as
  `org.fossify.messages` (see DECISION.md). Root `README.md` rewritten for Open
  Organizer; Fossify's CI (`.github/`), release tooling (`.fossify/`, `CHANGELOG.md`),
  contribution docs (`CODEOWNERS`, `CONTRIBUTING.md`), and Play/F-Droid publishing
  assets (`fastlane/`, `graphics/`, `Gemfile*`) were removed as not applicable to
  this fork (12 December 2026). **Not yet done:** store graphics and
  listing text for Open Organizer itself.

## Implemented

- **Organizer folder tabs on the inbox** (`MainActivity` + `activity_main.xml`):
  All / Personal / Transactions / Promotions / Starred chips above the conversation
  list. Selecting a tab filters the in-memory conversation list; it does not touch
  SMS/MMS storage.
  - `OrganizerFolder` enum + `OrganizerFolderClassifier`
    (`organizer/OrganizerFolder.kt`): regex classifier over a conversation's latest
    message preview only (OTP/verification/money-movement/transaction keywords →
    TRANSACTIONS; offer/discount/coupon keywords → PROMOTIONS; everything else →
    PERSONAL). STARRED is driven by existing pinned-conversation state, not the
    classifier.
  - Unit tests: `OrganizerFolderClassifierTest` — 6 cases covering India (OTP),
    Bangladesh (bKash credit), UK (parcel delivery), US (coupon), a promo/bank-word
    collision case, and a plain personal message.
  - Empty state distinguishes "no conversations at all" vs. "no conversations in this
    folder" (`organizer_empty_folder` string).
  - New resources: `res/color/organizer_folder_text.xml`,
    `res/drawable/organizer_folder_chip.xml`.

- **SMS Organizer-style inbox** based on the local 1304.0.1 v2 resources.
  The inbox uses an app-title toolbar with expandable search, outlined folder
  pills with the reference icons, an indigo compose button, and divided
  conversation rows. Inbox colors follow the system's light or dark mode.

- **Insights screen** (main menu): extracts transactions (amount, in/out,
  reference), appointments incl. doctor visits (date/time) and shipments from the
  latest 2000 inbox SMS (`organizer/InsightExtractor.kt`). Compile-checked only,
  QA pending.

- **Reminders** (main menu, or from any Insights row): manual or prefilled from a
  detected date, notification at the chosen time, rescheduled after reboot.
  Compile-checked only, QA pending.

- **Read aloud / Translate** (long-press a message): Android text-to-speech, and a
  hand-off to an installed translator app. ML Kit was not used because it is
  proprietary and conflicts with GPL-3.0. Compile-checked only, QA pending.

- **Encrypted backup** (main menu): AES-256-GCM export and restore of SMS/MMS with
  a password, plus an optional daily automatic backup into a chosen folder (one
  file per weekday). No cloud upload. Compile-checked only, QA pending.

- **Backend interface only**: `organizer/ClassificationFeedback.kt` is an unused
  no-op placeholder. There is no server and no network call.

- **Launcher icon**: a message bubble in a folder (foreground and monochrome
  layers, shared by all color variants).

- **Fossify branding removed from the UI:** About is now a short Open Organizer
  dialog with the required GPL-3.0 credit and source link; the "Thank You" purchase
  row is gone from Settings. Internal namespace stays `org.fossify.messages`.
  Compile-checked only.

## Not yet implemented

Everything else in the target feature set is still just Fossify's stock behavior, or
absent:

- Travel/finance cards (only transaction, appointment and shipment extraction exists).
- Automatic reminders (the user has to add them; nothing is created unprompted).
- Cloud (Google Drive) backup.
- Country-specific features (India train/CBSE/NEET links, etc.).
- Built-in translation and speech-to-text.
- Self-hosted capability/live-data backend integration. A prototype FastAPI service
  (`/health`, country capability endpoints) existed in the now-deleted
  `kotlin-rewrite/backend/`; it would need to be rebuilt from scratch if this
  direction is pursued.
- Store graphics and listing text for the "Open Organizer" rebrand.

## Build/test status

Verified on 24 December 2026 at `8f0bdaf7` using Android Studio's bundled JDK
and the local Android SDK.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
.\gradlew.bat :app:assembleDebug :app:testFossDebugUnitTest :app:testGplayDebugUnitTest
```

- **Build passed** for both debug flavors. APK signatures verified with `apksigner`.
  - Foss: `app/build/outputs/apk/foss/debug/messages-27-foss-debug.apk`
  - Gplay: `app/build/outputs/apk/gplay/debug/messages-27-gplay-debug.apk`
- **Unit tests passed** with 6 tests per flavor and zero failures, errors, or skips.
  The previously documented `:app:testDebugUnitTest` task abbreviation is ambiguous.
- **Inbox smoke test passed** on the Gplay debug APK with an Android 11 (API 30)
  x86_64 emulator set up for SMS. With three synthetic incoming messages, All
  showed all three threads, Personal showed the chat, Transactions showed the
  OTP, and Promotions showed the coupon. Starred showed the pinned chat and
  returned to empty after unpinning. The empty inbox and empty folder displayed
  their respective messages.
- **LDPlayer 9 smoke test passed** on the Foss debug APK (Android 9, API 28).
  Imported three synthetic SMS messages using Settings. All, Personal,
  Transactions, Promotions, and Starred showed the expected threads and
  selection state. Pinning and unpinning updated Starred, and both empty
  states displayed the expected text. Test messages were imported as a backup.
- **"Fake version" warning (fixed):** Fossify Commons showed it to any package
  outside `org.fossify.`. `app/build.gradle.kts` (`AcceptForkPackage`) patches its
  three checks at build time. Verified in the Foss debug APK's bytecode; not yet
  checked on a fresh install. Re-check after upgrading `fossify-commons`.

### Inbox redesign verification

The Foss debug APK built successfully and passed all six classifier tests.
On LDPlayer 9 (Android 9, API 28), the redesigned inbox passed all five
folder checks with three synthetic messages, including horizontal scrolling
at phone width, the empty Starred state, and pinning and unpinning. Search,
the overflow menu, and the compose button opened and worked as expected.
Verified the light and dark palettes and restored LDPlayer's display settings.

## Git status

Work is on `main`. The organizer features above were added after the last
verified run described here and still need QA.

## Workspace layout note

This repo was promoted to the workspace root on 12 December 2026 (it previously lived
in a `fossify-organizer/` subfolder). Decompiled-APK research material now lives in
the gitignored `reference/` folder at this same root. The earlier `kotlin-rewrite/`
prototype was deleted in the same pass — see [DECISION.md](DECISION.md).

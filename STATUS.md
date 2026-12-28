# STATUS.md

**Updated:** 28 December 2026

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
  this fork (12 December 2026).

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

- **Sorting** (`organizer/SmartClassifier.kt`), in this order: your choice for that
  sender, scam signs, login codes, India's TRAI sender suffix (`-P` promotions;
  `-S`/`-T`/`-G` transactions), the sender list from your server, ordinary mobile numbers (10+ digits, always Personal), a word-count Naive
  Bayes model (needs 20+ examples), then the keyword rules. Adds a **Spam** tab.
  **Move to folder** (long-press a conversation) records the choice, learns from it and
  shows why it was sorted that way. No language model. Only the latest message of a
  conversation is classified.
- **Bangla keyword rules** for offers, money movement, login codes and scam wording
  (`OrganizerFolderClassifier`). No labelled messages ship with the app.
  On one real Bangladeshi inbox (2,597 messages, compared with SMS Organizer's tabs),
  per-message agreement rose from 53% to 61% and promotions caught from 45 to 611 of 761.
  Per conversation it fell from 48% to 36%, largely because SMS Organizer keeps many
  business offers under Personal. With the mobile number rule added: 61% per message,
  43% per conversation, 566 of 761 promotions caught (some shops send from mobile numbers).
- **Automatic reminders**: new SMS with a future appointment, bill due date, travel
  time or dated shipment creates a reminder. On by default; switch in Reminders.
  Promotions and spam are skipped. SMS only, not MMS or existing messages.
- **Quiet promotions and spam** (`OrganizerFolder.isUnwanted`): new SMS and MMS sorted into
  Promotions or Spam raise no notification; Personal and Transactions do. They also get no
  automatic reminder and are left out of Insights and Finance. A wrongly sorted message is
  therefore silent until you use Move to folder.
- **Back from a conversation** opened by a notification or shortcut goes to the inbox
  instead of leaving the app (`ThreadActivity.finish`). Checked on LDPlayer 9 by opening
  the screen directly, not by tapping a real notification.
- **Translation**: uses your own server when one is set up, otherwise a translator app.
- **Self-hosted server** (`backend/`, optional): translation through LibreTranslate,
  correction collection, and sorting lists built with `train.py`. Menu → My server.
  The app now has the `INTERNET` permission and contacts only that server. Release
  builds require HTTPS. **Not deployed anywhere.**
- **Store listing**: `fastlane/metadata/android/en-US/` (text, icon, feature graphic,
  four screenshots) and `store/PRIVACY.md`. Not submitted to any store.

- **Launcher icon**: three message bubbles (white, amber, coral) stacked on an
  indigo-to-violet gradient, drawn as vectors, with a single-color themed version.
  The color variants keep the same bubbles on their own background color. The store
  icon is updated; the feature graphic still shows the old artwork.
- **Release build**: the Foss release is signed with a local key (`keystore.jks` and
  `keystore.properties`, both gitignored). On 26 December 2026 it was installed on an
  Android 13 phone and started without a crash; its screens were not tested.

- **Fossify branding removed from the UI:** About is now a short Open Organizer
  dialog with the GPL-3.0 modification notice and source link. Fossify is named
  only in the README, not in About, the store description or `docs/`; the "Thank You" purchase
  row is gone from Settings. Internal namespace stays `org.fossify.messages`.
  Compile-checked only.

- **Bottom bar** (`organizer/BottomBar.kt`): Messages, Reminders, Finance, each with a
  Fluent UI System Icon (MIT), outline when idle and filled when selected, tinted to
  match the text color. The All and Spam folder tabs use Fluent icons too. The bar was
  checked on an Android 13 phone (Messages screen only).
- **Personal is the default inbox tab** on launch (`MainActivity.selectedOrganizerFolder`),
  not All.
- **Icons on every folder tab**: All and Spam now have icons (`organizer_all_icon.xml`,
  `organizer_spam_icon.xml`), matching the existing Personal/Transactions/Promotions/Starred
  set.
- **GitHub Pages site** (`docs/`, served from `main`'s `/docs` once Pages is turned on
  in repo settings): a landing page (`index.html`) built from the fastlane store
  assets, and a static feedback page (`feedback.html`) that opens a pre-filled GitHub
  issue — no backend, no data collected by the page itself.
- **Finance tab**: detected transactions with this month's money in and out per
  currency (`organizer/FinanceSummary.kt`, `InsightsActivity` with `EXTRA_FINANCE`).
  Latest 2000 inbox SMS. No accounts, balances, cards or charts.
- **Menu additions** (`organizer/InboxMenu.kt`): Mark all as read, Refresh, Blocked
  (the blocked *numbers* list, not blocked messages), Invite friends, Feedback (GitHub
  issues). Reminders moved from the menu to the bottom bar.
- **Search**: rounded search field; result text is now readable in the light inbox.

- **One palette on every screen** (`organizer/OrganizerTheme.kt`, applied in
  `SimpleActivity`): conversations, settings, menus, dialogs and the other screens use the
  inbox colors and follow the system's light or dark mode, with flat headers. This
  replaces Fossify's color customization, so "Customize colors" is hidden in Settings.
  Checked in light and dark on LDPlayer 9 (inbox, conversation, menus, Reminders,
  Settings, several dialogs), and the reminder and scheduled message date and time
  pickers in dark. Not checked on Android 12 or later, or the Gplay and release builds.

## Not yet implemented

Compared with SMS Organizer 1304.0.1, read from its screens on 26 December 2026:

- Message rules: auto-delete old OTP, promotional and blocked messages.
- Notification switches for promotional (always off for now), OTP and reminder messages,
  and lock screen wake.
- Swipe actions: change tabs on swipe, or left to mark read and right to move.
- Unread-only filter; reminder history; choosing the SIM phone number.
- Named themes or color customization, a quick replies switch, and
  swapping the bottom bar positions.
- A blocked *messages* folder.
- Hindi keyword rules, and translations of the organizer's own screen text.

Everything else in the target feature set is still just Fossify's stock behavior, or
absent:

- Travel/finance cards (Insights is still a plain list).
- Cloud (Google Drive) backup.
- Country-specific features (India train/CBSE/NEET links, etc.).
- Speech-to-text.
- A larger starting data set taken from real, permitted messages (Hindi is not
  covered). Do not use data or rules
  taken from Microsoft SMS Organizer (its `.model` files are also encrypted).

## Build/test status

**28 December 2026:** version 1.0.0 (28). Signed Foss release built, unit tests passed. On
LDPlayer 9 the release APK opened the inbox, a conversation and back, Finance, Reminders and
the menu without a crash. New notification rules not checked on a device; Gplay not built.

**26 December 2026, later:** Foss debug build and unit tests passed. On LDPlayer 9:
bottom bar, Finance totals, search, Mark all as read, Blocked, sending an SMS (shows
sent; the emulator cannot prove delivery) and a scheduled SMS sent on time with the app
in the background. Installed on one Android 13 phone without opening it again after the
last build. Refresh, Invite friends and Feedback were not tapped. No SMS was sent from a
real SIM.

**26 December 2026 (uncommitted work):** Foss debug build and unit tests passed, and the
backend's 4 tests passed. On LDPlayer 9 (Android 9) with test SMS delivered to the app:
automatic appointment, bill and shipment reminders, the Spam tab, Move to folder, My
server settings, correction upload, list download, and translation against a local
stand-in for LibreTranslate. **Not tested:** the Docker setup, real LibreTranslate,
HTTPS, the Gplay build, and release builds (a Foss release was installed later that day). Gradle ran out of memory with the project's
8 GB heap on this 16 GB PC; `-Dorg.gradle.jvmargs=-Xmx2560m` worked.

Earlier runs:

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

Work is on `main`. Insights, read aloud, encrypted backup and the About
dialog have not had device QA.

## Workspace layout note

This repo was promoted to the workspace root on 12 December 2026 (it previously lived
in a `fossify-organizer/` subfolder). Decompiled-APK research material now lives in
the gitignored `reference/` folder at this same root. The earlier `kotlin-rewrite/`
prototype was deleted in the same pass — see [DECISION.md](DECISION.md).

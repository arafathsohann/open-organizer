# STATUS.md

**Updated:** 12 December 2026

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
  this fork (12 December 2026). **Not yet done:** app icon/branding assets, store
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

## Not yet implemented

Everything else in the target feature set is still just Fossify's stock behavior, or
absent:

- Transaction/shipment/travel/finance card extraction beyond folder classification
  (no structured data pulled out of messages yet, just a category label).
- Reminders (message-derived or manual).
- Encrypted/automatic backup beyond Fossify's existing export/import.
- Country-specific features (India train/CBSE/NEET links, etc.).
- Translation, speech features.
- Self-hosted capability/live-data backend integration. A prototype FastAPI service
  (`/health`, country capability endpoints) existed in the now-deleted
  `kotlin-rewrite/backend/`; it would need to be rebuilt from scratch if this
  direction is pursued.
- App icon / graphics / store assets for the "Open Organizer" rebrand.

## Build/test status

- Not yet run from this session. Build command:
  `./gradlew.bat :app:assembleDebug`; unit tests: `./gradlew.bat :app:testDebugUnitTest`.
  Run both before relying on this status reflecting a green build.

## Working tree note

As of this writing the above is **uncommitted** on top of the forked upstream commit
(`git status` shows modified upstream files + new `organizer/` package, test, and
resources, nothing staged/committed). Commit history here is entirely upstream's.

## Workspace layout note

This repo was promoted to the workspace root on 12 December 2026 (it previously lived
in a `fossify-organizer/` subfolder). Decompiled-APK research material now lives in
the gitignored `reference/` folder at this same root. The earlier `kotlin-rewrite/`
prototype was deleted in the same pass — see [DECISION.md](DECISION.md).

# Open Organizer

Open Organizer is an SMS/MMS app for Android that sorts your inbox into folders
— Personal, Transactions, Promotions, Starred — instead of leaving every OTP,
bank alert, delivery notice, and coupon mixed in with real conversations from
people. It's a free, open-source, GPL-3.0 take on the "smart inbox" idea popularized
by proprietary SMS organizer apps, built on a messaging core that already works.

## The problem it solves

Default SMS apps show one flat list. On phones that still get a lot of SMS/OTP
traffic, that list fills up fast with one-time codes, bank debit/credit alerts,
shipment updates, and promotional spam, burying the actual texts from people.
Open Organizer classifies each conversation's latest message and files it into a
folder automatically, so "what did my bank just send me" and "what did my friend
just say" aren't competing for the same screen.

## Built on Fossify Messages

Open Organizer is a fork of **[Fossify Messages](https://github.com/FossifyOrg/Messages)**
(GPL-3.0), part of the [Fossify](https://www.fossify.org/) suite of open-source,
no-ads, no-tracking Android apps. All credit for the underlying SMS/MMS
engineering — dual-SIM handling, multipart MMS, delivery reports, group
messaging, search, scheduling, blocking, quick replies, backup/restore — belongs
to Fossify and its contributors, and so does
[Fossify Commons](https://github.com/FossifyOrg/Commons) (GPL-3.0), the shared
library the app uses. Their work is the hard, already-solved part of
building a messaging app, and this project exists specifically so it doesn't
have to be redone from scratch (see [DECISION.md](DECISION.md) for the full
reasoning behind forking rather than writing a new app).

Open Organizer adds a layer of inbox-organization features on top of that
foundation — folder classification today, with transaction/shipment detail
extraction, reminders, and other organizer features planned — while keeping the
underlying message pipeline as close to upstream Fossify as practical, so
improvements and fixes from upstream can still be pulled in.

- **Why this base, and what the fork changes structurally:** see [DECISION.md](DECISION.md)
- **What's actually implemented today vs. still planned:** see [STATUS.md](STATUS.md)
- **Repo conventions, build/test commands, code layout:** see [AGENTS.md](AGENTS.md)
  (and [CLAUDE.md](CLAUDE.md) for Claude-specific notes)

## Build

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

Debug APK output: `app/build/outputs/apk/debug/`.

## License

GPL-3.0, inherited from Fossify Messages. See [LICENSE](LICENSE).
Upstream: https://github.com/FossifyOrg/Messages

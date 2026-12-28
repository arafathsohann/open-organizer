# Open Organizer: open-source SMS organizer for Android

A private SMS app that sorts your inbox into **Personal, Transactions, Promotions, Spam and
Starred**, keeps offers and spam quiet, and reminds you of bills, appointments, travel and
deliveries. Free, GPL-3.0, no ads, no trackers. Built with Bangladesh and India in mind.

**[Download the APK](https://github.com/arafathsohann/open-organizer/releases/latest)** ·
[Privacy policy](store/PRIVACY.md) ·
[Report a problem](https://github.com/arafathsohann/open-organizer/issues)

<p>
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="24%" alt="SMS inbox with folder tabs">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="24%" alt="Open Organizer screenshot 2">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="24%" alt="Open Organizer screenshot 3">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="24%" alt="Open Organizer screenshot 4">
</p>

## Features

- **SMS sorting on your phone.** OTPs, bank and mobile wallet alerts (bKash, Nagad, UPI),
  offers and scam messages go to their own folders. Rules cover English and Bangla.
- **Quiet promotions and spam.** Only Personal and Transactions messages notify you.
- **Move to folder.** Correct a mistake and the app remembers that sender.
- **Automatic reminders** for bill due dates, appointments, travel and parcel deliveries.
- **Finance view** with this month's money in and out, read from your messages.
- **Password-protected backup** to a file or folder you choose.
- **Read aloud and translate**, using apps on your phone or your own server.
- **Everything a messaging app needs:** MMS, dual SIM, scheduled messages, blocking,
  archive and recycle bin.

## Private by default

Sorting happens on the phone. No server is contacted unless you set up
[your own](backend/README.md). See the [privacy policy](store/PRIVACY.md).

## Install

1. Download the APK from [Releases](https://github.com/arafathsohann/open-organizer/releases/latest).
2. Allow your browser or file manager to install it.
3. Open it and accept it as your default SMS app. Your existing messages stay where they are.

## Limits of this early version

- Sorting uses keyword rules and your corrections, so it can be wrong. A wrongly sorted
  offer or spam message arrives silently. Check important dates against the original message.
- Languages other than English and Bangla sort poorly.
- MMS has not been tested in this fork.
- Not on Google Play or F-Droid yet.

[STATUS.md](STATUS.md) lists what works and what is still missing.

## Looking for a Microsoft SMS Organizer alternative?

Open Organizer offers a similar folder-based inbox as open source. It is an independent
project, not affiliated with Microsoft, and does not have all of that app's features.

## Build from source

With JDK and the Android SDK (PowerShell):

```powershell
.\gradlew.bat :app:assembleFossDebug
.\gradlew.bat :app:testFossDebugUnitTest
```

The APK is written to `app/build/outputs/apk/foss/debug/`. Code layout and conventions are
in [AGENTS.md](AGENTS.md).

## Credits and license

Open Organizer is a modified version of
[Fossify Messages](https://github.com/FossifyOrg/Messages) and uses
[Fossify Commons](https://github.com/FossifyOrg/Commons). The messaging foundation is their
work ([why this base](DECISION.md)). Licensed under [GPL-3.0](LICENSE).

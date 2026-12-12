# Open Organizer

Open Organizer is a fork of [Fossify Messages](https://github.com/FossifyOrg/Messages)
(GPL-3.0) that adds inbox organizer features on top of its SMS/MMS foundation —
folder-style grouping of conversations (Personal / Transactions / Promotions /
Starred) via a regex-based preview classifier, with more organizer features planned.

- **Why this base:** see [DECISION.md](DECISION.md)
- **What's actually implemented today:** see [STATUS.md](STATUS.md)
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

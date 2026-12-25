# CLAUDE.md

Read [AGENTS.md](AGENTS.md) first — it holds the repo facts, code layout, build
commands, and conventions that apply to any agent working in this fork. Everything
there applies here too.

Claude-specific notes:

- Treat `reference/` (decompiled-APK trees `1.0.32/`, `1304.0.1/`, and `SOURCE-MAP.md`)
  as read-only reference, not code to port verbatim — see AGENTS.md's "Workspace
  context". There is no `kotlin-rewrite/` anymore; it was deleted once this fork
  superseded it (see DECISION.md) — don't suggest reviving or referencing it.
- When asked to add an organizer feature, check [STATUS.md](STATUS.md) first so work
  isn't duplicated or built against an assumption (e.g. "MMS already works", "backup
  is automatic") that doesn't hold in this fork.
- After any change here, update STATUS.md's "Implemented" / "Not yet implemented"
  lists in the same turn — it is the source of truth for what actually exists, and it
  goes stale fast otherwise.
- `private-data/` contains real messages with codes and bank details. It stays out of
  git; report only counts from it. Its `README.md` explains each file.
- Test sending only on the emulator. Sending from a real phone costs money and reaches
  real people, so ask first.
- This is a GPL-3.0 fork of someone else's maintained project. Prefer small, additive
  diffs over refactors of upstream files, so a future re-add of Fossify's repo as a
  remote and merge from it stays tractable, even though no such remote is configured
  now (see AGENTS.md's "Repo facts").

# DECISION.md

## Decision: fork Fossify Messages instead of continuing the from-scratch Kotlin rewrite

**Date:** 12 December 2026
**Status:** Implemented — this repo (workspace root) is that fork, with initial
organizer work already on top of it (see [STATUS.md](STATUS.md)). `kotlin-rewrite/`
has since been deleted entirely (12 December 2026); its reasoning is preserved below
and in this file's history, not in a live directory.

### Context

The project's goal is a maintainable Android SMS/MMS app with "organizer" features
(folder-style grouping, transaction/promo detection, reminders, backup, country-specific
cards) inspired by the decompiled Microsoft SMS Organizer APKs cataloged in
`reference/SOURCE-MAP.md` and `reference/1304.0.1/docs/`.

Two paths existed:

1. **Continue `kotlin-rewrite/`** — a from-scratch Kotlin prototype (since deleted)
   with its own Activities, `MessageStore`, and a `MmsDeliverReceiver` that only
   logged delivery (no real MMS persistence).
2. **Fork Fossify Messages** — a maintained, GPL-3.0 Kotlin SMS/MMS app that already
   implements SMS/MMS, group messaging, search, scheduling, backup, blocking, and
   quick replies, and add organizer features on top.

### Decision

Fork Fossify Messages (this repo, cloned from
`https://github.com/FossifyOrg/Messages`, upstream kept as `origin`). Build organizer
features as additive layers on top of its message pipeline rather than reimplementing
SMS/MMS handling.

### Why

- MMS was the largest unresolved gap in the prototype; Fossify already handles it.
- Rebuilding SMS/MMS edge cases (dual SIM, multipart, delivery reports, provider
  quirks) correctly is most of the real engineering risk in this kind of app — Fossify
  has already absorbed that cost and keeps absorbing it upstream.
- Organizer features (grouping, classification, reminders) are additive UI/logic and
  don't require owning the messaging core.

### Consequences / constraints this creates

- **License:** the fork and anything shipped from it is GPL-3.0. Corresponding source
  must stay available on distribution. Proprietary Microsoft SMS Organizer code/assets
  must not be merged into this tree; the decompiled trees in `reference/` are
  reference-only for specifying *behavior*, not a source of code or assets to copy in.
  (The user has stated direct reuse of Microsoft's XML/resources is allowed for this
  project, but that permission has not been evaluated against GPL-3.0 redistribution —
  do not rely on it for anything merged here until that's explicitly resolved.)
- **Package identity:** `APP_ID` is `org.openorganizer.sms` (distinct from both
  Fossify's `org.fossify.messages` and Microsoft's package), but the Kotlin
  namespace/R/BuildConfig stay `org.fossify.messages` to avoid a full import rename
  across upstream source. This is a deliberate, temporary asymmetry — revisit if/when
  doing a real rebrand pass.
- **`kotlin-rewrite/` was deleted (12 December 2026)**, not merged. Its code must
  never be merged into this fork's messaging pipeline (manifest, SMS receiver, MMS
  stub) even if resurrected from version control elsewhere; its feature/UI
  observations are already folded into `reference/SOURCE-MAP.md` and this file.
- **Upstream sync:** keep diffs to upstream files small and isolate new logic in
  `app/src/main/kotlin/org/fossify/messages/organizer/` so future `git fetch origin`
  + merge stays tractable (see AGENTS.md).

### Alternatives considered

- Continuing `kotlin-rewrite/` to parity — rejected: would mean re-solving problems
  (MMS, dual SIM, provider edge cases) a maintained OSS project has already solved,
  for a worse near-term outcome.
- Building from an even more minimal/AOSP messaging reference instead of Fossify —
  not pursued; Fossify already matches the needed feature set closely enough that the
  extra integration work wasn't justified.

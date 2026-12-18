# Time Returns — first complete return loop

Status: Engineering slice complete; pre-pilot gates remain open
Owner: Manus with Pedro Souza's explicit continuation authorization
Related milestone: M2 — Time returns
Relevant decisions: ADR-008, ADR-010, ADR-011, ADR-021, ADR-027, ADR-034, ADR-035, ADR-037

## Outcome

A person who explicitly enables Returns can occasionally receive one quiet local
opportunity to meet an older entry again. The app selects only from eligible
local entries, persists at most one pending Return, schedules the generic text
`Algo seu voltou.`, and reveals the original date and exact content only after
the person opens the Return inside Fio. The person can close it, prevent that
entry from returning again, or pause all unsolicited Returns.

The feature remains useful with notifications denied: Fio may expose one quiet
in-app affordance for the pending Return, without a badge, queue, teaser, or
repeat reminder.

## Non-goals

- Semantic Resonance, embeddings, AI, ranking by meaning, or content-derived labels.
- Rest, Remember Later, Sealed entries, import, sync, analytics transport, or
  remote scheduling.
- Habit mechanics, reminders, badges, urgency, exact recurring weekdays, or
  notification content previews.
- Participant pilot activation with real personal data. The repository remains an
  engineering baseline until the open M1 pre-pilot gates close.

## Context read

- `AGENTS.md`
- `docs/01-PRODUCT.md`, `docs/02-PRINCIPLES.md`, `docs/03-UX.md`
- `docs/04-FEATURES.md`, `docs/05-ARCHITECTURE.md`, `docs/06-DATA-MODEL.md`
- `docs/07-RETURNS-ENGINE.md`, `docs/08-PRIVACY-SECURITY.md`,
  `docs/09-ANALYTICS-EXPERIMENTS.md`, `docs/10-ROADMAP.md`
- `docs/DECISIONS.md`, especially ADR-008, ADR-010, ADR-011, ADR-027, ADR-034,
  ADR-035 and ADR-037
- `app/mobile/src/main/java/com/projetofio/app/domain/*`
- `app/mobile/src/main/java/com/projetofio/app/application/FioService.kt`
- `app/mobile/src/main/java/com/projetofio/app/persistence/*`
- `app/mobile/src/main/java/com/projetofio/app/ui/*`
- Existing unit, instrumented, schema and privacy tests

## Assumptions and open questions

Verified:

- Android is the accepted initial client and Room v1 is the current local store.
- Existing M1 installations default to `notConfigured`; no migration may infer
  consent or schedule a Return.
- Notification copy and payload must remain generic and content-free.
- Time is the approved baseline; semantic selection is not required.

Assumptions for this engineering slice:

- A native `AlarmManager` plus an explicit Fio-owned `BroadcastReceiver` is the
  smallest no-new-dependency scheduler compatible with the existing dependency
  boundary. Exact delivery remains opportunistic.
- M2's first implementation will use the zero-history bootstrap rules for
  native entries. Imported-history bootstrap is deferred with import.
- The one-time Return record is sufficient for the first vertical slice; a
  future cadence refinement must change `algorithmVersion` and add tests.

Open before participant pilot, not before synthetic engineering:

- Manual TalkBack, physical notification/Recents, second-OEM, credential and
  independent plaintext-boundary evidence from the M1 gate.
- Final participant study consent, telemetry transport and notification policy.

## Implementation sequence

1. Add pure domain types and a deterministic Time engine with injected clock and
   random source. Encode age buckets, zero-history bootstrap, global consent,
   deleted/Never Return/pending/frequency/repeat rules, and stable algorithm
   version.
2. Add Room v2 Return persistence and migration, retaining M1's most-private
   defaults. Store only operational metadata and opaque IDs outside Entry
   ciphertext; keep Return history local.
3. Extend the repository boundary and application use cases for evaluating an
   opportunity, loading one pending Return, opening/dismissing it, Never Return,
   pause/resume, and cancelling pending records transactionally.
4. Add a native local notification channel/scheduler and opaque-ID receiver.
   Notification text is exactly `Algo seu voltou.`; no entry content or
   content-derived value crosses the notification boundary.
5. Add the explicit Settings consent surface and a quiet pending-return affordance
   in the main UI. Add the Return screen with original date/content and the
   approved controls; keep Archive and Write usable when notifications are denied.
6. Add unit tests for eligibility, age boundaries, consent precedence, deterministic
   selection, frequency/idempotency, lifecycle actions, and privacy-safe payloads.
   Add Room migration tests and Android tests for notification receiver behavior,
   pending Return opening, and content-free notifications where the environment
   permits.
7. Run the repository's debug unit tests, lint and assemble checks. Update the
   M2 status documentation with exact evidence and limitations; do not claim
   participant, release, audit or physical-device acceptance.

## Privacy and data impact

New local data: one Return history row per selected attempt, containing opaque
local IDs, algorithm/version, age bucket, lifecycle timestamps and content-free
cancellation reason. It contains no Entry text, score, topic, query or label.
Pending notification intents contain only the opaque Return ID. The notification
body contains only the canonical generic copy. No new permission besides the
Android notification permission is added, and no network endpoint, analytics SDK,
server, backup path or external dependency is introduced.

Deletion and Never Return cancel pending Return records before the entry becomes
inaccessible. Pausing cancels pending notifications but preserves writing,
Archive, export and deletion. Migration from Room v1 creates the Return table
and preserves `notConfigured`; it never creates a Return. Return history is
purged when its referenced entry is permanently purged, while terminal
content-free history may remain only as required for local idempotency in this
engineering slice.

## Tests and acceptance evidence

- Pure engine: consent states, deleted/Never Return, minimum-age boundaries,
  zero/one/two/three/four-entry bootstrap, pending-return idempotency, seven-day
  frequency cap, no repeat of an entry, injected random selection and version.
- Application: enable/pause/resume transitions, open re-check, dismiss, Never
  Return, pending cancellation and notification-denied in-app behavior.
- Persistence: Room v1-to-v2 migration, schema export, return lifecycle writes,
  transactionally cancelling pending records with deletion/policy changes.
- Android: generic notification text and opaque-only extras; no entry preview in
  notification payload; receiver can mark notification without decrypting text.
- Existing M1 tests remain green; offline build remains the default validation.
- Manual/physical accessibility and OEM checks remain explicitly open.

## Rollback or disable path

The feature is disabled by the persisted `notConfigured` default and can be
paused at any time. Removing the scheduler/receiver and leaving Return rows
terminal does not affect Entry/Draft content. If implementation evidence is
insufficient, revert the M2 code and migration together before any synthetic
v2 database is treated as a user-data release; M1 data remains readable through
an explicit Room migration path. No semantic index or user content is created
by this plan.

## Progress log

- 2026-12-18 — Audited the authorized repository at commit `a4fc835`; confirmed
  M1 Android baseline and M2 approval under ADR-037. Implementation started.
- 2026-12-18 — Implemented the first complete local Time Returns loop: pure
  deterministic engine, Room v2 migration, local AlarmManager scheduling,
  generic notification receiver, consent/pause/resume controls, Return screen,
  deletion/Never Return cancellation, and privacy-safe opaque notification IDs.
- 2026-12-18 — Added engine and migration coverage. Validation passed with
  `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64` and Android SDK 36:
  `:mobile:testDebugUnitTest`, `:mobile:lintDebug`, and
  `:mobile:assembleDebug` all completed successfully. The build was run with
  `--no-configuration-cache` because the current AGP navigation resource task
  is not configuration-cache serializable in this environment.
- 2026-12-18 — Lint/assemble emitted only the existing native-library notice
  that `libandroidx.graphics.path.so` could not be stripped and was packaged
  unchanged. No lint failure was reported.

## Final report

The M2 engineering slice is complete and suitable for continued synthetic
validation. It is not a participant-pilot, release, physical-device, OEM, or
security-audit approval. Remaining gates include manual TalkBack and physical
notification/Recents checks, second-OEM behavior, credential/lifecycle checks,
independent plaintext-boundary review, and the application-level/Android
instrumented tests listed above where the current environment permits them.

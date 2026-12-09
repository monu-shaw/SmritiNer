# SIH26003 Evidence Pack

This folder is the shared evidence record for the Android patient app and the Next.js caregiver portal. Update it throughout every milestone using the eight stages: **Understand, Plan, Build, Test, Review, Document, Ship, Automate**.

## Current milestone

Updated: 2026-12-09. Start with [stage-status.md](stage-status.md) for the consolidated status. Milestone records below distinguish implementation, command results, device observations, and checks that have not been performed.

| Record | Scope |
| --- | --- |
| [Final verification](final-verification-2026-12-09.md) | Final 2026-12-09 Android icon/APK, live dashboard, password reset, Hindi database/app support, submit loading states, release status and verification limits. |
| [Both-app documentation](app-documentation.md) | Canonical Android/web guides, eight-game catalog, API/sync and operations; link/example validation and current verification limits. |
| [Manual game speech](android-manual-game-tts.md) | Removed automatic game announcements, added circular accessible speaker button; reminder alarms unchanged; build/lint and 24 tests passed. |
| [Eight-game dashboard](eight-game-dashboard.md) | Per-game identity/latency sync, additive SQL migration, separated charts and summaries; 18 web and 24 Android tests; live rollout pending. |
| [N-back · Pictures · 1 back](android-nback-pictures.md) | Fixed 1-back, unscored warm-up, offline images and twelve self-paced questions; 24 total passing tests. |
| [Picture sequence · Forward](android-picture-sequence.md) | Ten optimized offline images, ordered recall, independent 2–6 difficulty, four new tests; 20 total passing tests. |
| [Word list · Delayed](android-delayed-word-list.md) | Offline word recognition, three-second gap, independent 1–6 difficulty, five new tests; 16 total passing tests. |
| [Patient logout / switching](android-patient-logout.md) | Final Caregiver logout action, patient-local cleanup, alarm cancellation, retained patient-owned outbox and return to pairing; runtime switching not exercised. |
| [Offline reminder alarms](android-offline-reminder-alarms.md) | Exact scheduling, full-screen alerts, snooze, Back behavior, 11 passing tests, USB installation and observed native alarm registration; lock-screen/Doze/reboot checks pending. |
| [Dynamic games / Identify Family](android-dynamic-family-games.md) | Cached rounds, staircase sync, photo MCQs, offline TTS, game tests and visual-verification limits. |
| [Pairing / two-way sync](android-pairing-sync.md) | Pairing gate, Room/media caching, patient-owned telemetry, bundle refresh and initial USB delivery. |
| [Web runtime diagnostics](web-runtime-diagnostics.md) | Missing server configuration, retired Gemini endpoint, verified family-card constraint mismatch and proposed migration; no remediation claimed. |
| [Web API / reminders](web-patient-api-reminders.md) | Caregiver reminder management and patient API implementation. |
| [Web validation](web-validation.md) | Earlier web build/test/OpenAPI results; not a fresh validation of every subsequent edit. |
| [Sync contract](web-sync-contract.md) | Cross-client API and database integration decisions. |
| [Device setup and original test](device-test.md) | Historical initial device checks; later Android milestone records supersede earlier implementation gaps. |

Add durable evidence such as command outcomes, review notes, screenshots, release artifacts, and automation runs here as those stages occur. Generated test reports and APKs are linked from milestone records; they remain rebuildable outputs rather than permanent proof that a live workflow passed.

## Evidence rules

- Link to the exact artifact or record the command, date, outcome, and relevant limitation.
- Keep patient information and credentials out of evidence files.
- Mark demo and synthetic data clearly.
- Do not label a stage complete until its evidence is present.

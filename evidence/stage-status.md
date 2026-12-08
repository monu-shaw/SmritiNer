# Stage Status — Smriti NER

Updated: 2026-12-09. This is the consolidated current status; milestone records retain historical command results and verification limits.

Latest rollout update: [Eight-game dashboard](eight-game-dashboard.md) schema now verified on configured Supabase project; migration was already applied and not rerun. Production-build LAN backend started on port 3000; telemetry APK installed with data preserved and cold launch observed. Gameplay/eight-game sync and offline/idempotency checks still require a confirmed test patient. This supersedes the pending rollout statement below.

Latest cross-client work: [Eight-game dashboard](eight-game-dashboard.md). Android uploads stable game IDs/latency; backend validation and an additive migration support them; both dashboards separate all eight games and preserve unspecified legacy Memory history. Web production build/typecheck and 18 web tests passed; Android build/lint and 24 JVM tests passed; migration verified in isolated PostgreSQL. **Live migration/deployment and updated phone installation remain pending in that order.** Prior phone launch evidence below refers to the previous APK, not this telemetry update.

Newest game: [N-back · Pictures · 1 back](android-nback-pictures.md). Fixed 1-back with unscored warm-up, twelve balanced self-paced questions, reused offline images and Room/outbox results. Build/lint and 24 JVM tests passed. Latest debug APK installed with data preserved; cold launch (5031 ms), process presence and resumed MainActivity observed. Full game playthrough remains unverified. This supersedes the 20-test picture-sequence snapshot below.

Latest game: [Picture sequence · Forward](android-picture-sequence.md), with n=2–6, compact optimized offline pictures, ordered recall and immediate ±1 difficulty. Build/lint and 20 total JVM tests pass. Latest debug APK installed via USB with data preserved; cold launch and resumed MainActivity observed. Full game playthrough remains unverified.

Also included in the installed APK: [Word list · Delayed](android-delayed-word-list.md) and [Caregiver logout / patient switching](android-patient-logout.md). Logout returns to pairing after local cleanup and alarm cancellation while preserving unsent records under their original patient IDs. Runtime patient switching remains unverified.

| Stage | Current status | Evidence / remaining work |
| --- | --- | --- |
| Understand | Complete for delivered scope | Android pairing/offline caching, dynamic games, family MCQs, staircase telemetry and offline reminder alarms; caregiver web/API workflows. [Pairing](android-pairing-sync.md), [games](android-dynamic-family-games.md), [alarms](android-offline-reminder-alarms.md). |
| Plan | Complete for delivered scope | Room migration chains, patient-owned outbox, cached media, persistent alarm occurrences/snoozes, and backend contract decisions are documented in the milestone records and [sync contract](web-sync-contract.md). |
| Build | Local Android implementation complete; web runtime remediation pending | Pairing, two-way sync, dynamic/family games, adaptive updates and native full-screen reminders are implemented. [Runtime diagnostics](web-runtime-diagnostics.md) identify the retired Gemini endpoint and family-card JSON constraint mismatch; fixes have not been applied or verified by the agent. |
| Test | Android build/lint and 20 JVM tests passed; live integration pending | Latest command: `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug`. Current JUnit XML confirms 5 reminder + 6 game-model + 5 word-list + 4 picture-sequence tests, zero failures/errors. Earlier native alarm and web results remain historical, not new validation of every live workflow. |
| Review | Implementation checks recorded; end-to-end review pending | Outbox acknowledgement/idempotency, non-destructive Room migrations, local media, alarm permissions and stale occurrence guards reviewed. Lock-screen/Doze/reboot delivery, live API flows and production security remain unverified. |
| Document | Current evidence index/status updated | [Evidence index](README.md) links milestone and runtime-diagnostic records. Patient identifiers, pairing codes and credentials are excluded. |
| Ship | Android debug delivery complete; production pending | Latest APK installed via `adb install -r` on M2006C3LII with data preserved; MainActivity launch and continued process activity observed. Production web deployment and migration remediation are not claimed complete. |
| Automate | Local runtime automation implemented; CI pending | WorkManager handles connected sync; system receivers restore alarms after boot/update/time changes. Repeatable Gradle tests exist. No CI/deployment pipeline or monitoring is recorded. |

## Latest Android verification

- [Picture-sequence evidence](android-picture-sequence.md): build/lint, 20 passing tests, optimized image import, successful USB installation and cold launch. Full playthrough not performed.
- [Offline alarm evidence](android-offline-reminder-alarms.md): build/lint success, eleven passing JVM tests, successful USB installation and cold launch, no sampled startup crash, and exact `RTC_WAKEUP` registration (`window=0`).
- [Reminder test results](../android/app/build/test-results/testDebugUnitTest/TEST-com.sih26003.smriti.data.alarm.ReminderTimesTest.xml): 5 tests, 0 failures/errors.
- [Game test results](../android/app/build/test-results/testDebugUnitTest/TEST-com.sih26003.smriti.ui.games.GameModelsTest.xml): 6 tests, 0 failures/errors.
- [Debug APK](../android/app/build/outputs/apk/debug/app-debug.apk), [test report](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint report](../android/app/build/reports/lint-results-debug.html). These generated outputs can change or disappear after a rebuild/clean.
- Pending: actual lock-screen audio/full-screen display, ten-minute snooze firing, reboot/Doze behavior, subpage Back interaction on an unlocked device, Android 14+ access settings, and offline restart/live caregiver bundle integration.
- Initial environment/device setup is historical: [environment](00-environment-setup.md), [original device test](device-test.md).

## Web verification and outstanding issues

- [Web validation](web-validation.md) records earlier local build/tests/OpenAPI checks; it does not establish current hosted integration success.
- [Runtime diagnostics](web-runtime-diagnostics.md) records a historical missing server-secret response, the Gemini retirement finding, and the array-only family-card constraint observed with read-only SQL.
- Family migration instructions were supplied, but no migration was applied by the agent; current live schema must be rechecked before proceeding. No Gemini model update or successful provider-generation check is recorded.
- Production credentials, shared rate limiting, TLS deployment and live security/integration checks remain pending. Secret values must never be added to evidence.

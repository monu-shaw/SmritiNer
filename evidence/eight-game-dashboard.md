# Eight-game telemetry and caregiver dashboard

Date: 2026-12-09. Status: implemented and locally verified; live schema/deployment and phone update pending.

## Latest rollout result — 2026-12-09

### Test-patient follow-up

- User supplied a pairing code specifically for the requested test-patient verification; code omitted from evidence.
- LAN production server returned HTTP 503 for patient analytics with detail `Pairing rate limiting is not configured.` Redis URL/token are absent. Earlier login HTTP 200 was only a page-availability check, not patient API readiness.
- Stopped the specific agent-started production server and started **Web: LAN development test** (`npm --prefix web run dev -- -H 0.0.0.0 -p 3000`). This uses the existing bounded in-memory development rate limiter; production fail-closed logic is unchanged. For production serving, configure Redis before switching back to next start.
- Test-patient analytics then returned HTTP 200 with eight distinct game histories plus LEGACY_MEMORY. Baseline record counts: MEMORY 0, ATTENTION 0, ROUTINE 0, PATTERN 3, FAMILY_FACE 1, WORDLIST_DELAYED 0, PICTURES_FORWARD 0, NBACK_PICTURES_1 0, LEGACY_MEMORY 13. These are existing records, not eight completed test actions.
- Phone initially locked, subsequently unlocked. Android CLI layout instrumentation could not install; fallback ADB UIAutomator inspection succeeded and showed the app's Memory feedback screen.
- Attempting the observed Back button via ADB failed with `SecurityException: Injecting to another application requires INJECT_EVENTS permission`. Automated gameplay cannot continue until device permits USB input control. No successful automated taps, patient switching or synthetic answers were performed. Eight-game gameplay/sync, offline reconnect, duplicate retry and authenticated dashboard checks remain pending.

- Supersedes the earlier pending/preflight status below. Connected Supabase project URL matched the application's configured project. Read-only inspection now confirms nullable `game_mode text`, nullable `latency_ms bigint`, both expected check constraints, RLS enabled on game_sessions, and latest_patient_activity with `game_mode` plus `security_invoker=true`. Both zero-row Data API checks returned HTTP 200. The migration was already present when checked; the agent did **not** rerun DDL. Hosted migration history list was empty, so this is verified schema state, not a claim of a tracked migration-history entry.
- Started the existing production build in the persistent VS Code task **Web: serve LAN backend**, using `npm --prefix web run start -- -H 0.0.0.0 -p 3000`. Next.js reported Ready; LAN `/login` returned HTTP 200 at `http://192.168.42.232:3000`. This is local/LAN serving, not a cloud deployment or OS boot service.
- USB `adb install -r` of the rebuilt telemetry APK returned **Success**, preserving app data. `am start -W` reported Status ok, COLD launch, 5208 ms. Process was present and MainActivity resumed.
- No test patient has been confirmed. No logout, patient switch, pairing request, or synthetic answer submission was performed. Authenticated eight-card rendering, each game's real sync, offline/reconnect behavior and duplicate-retry checks remain pending a confirmed test-patient pairing code. Normal app background sync may run after launch for its existing pairing; no manual score generation was performed.

## Implemented

- Stable `game_mode` identifiers distinguish MEMORY, ATTENTION, ROUTINE, PATTERN, FAMILY_FACE, WORDLIST_DELAYED, PICTURES_FORWARD and NBACK_PICTURES_1 while preserving the five cognitive domains.
- Android original games now enqueue explicit game IDs. The sync serializer sends the identifiers already present in newer games' queued offline records and also sends recorded `latency_ms`. Untagged old Memory records remain null/unspecified; old records without timing remain null. Existing idempotency keys, patient ownership, acknowledgement handling and offline queue behavior are unchanged. No Room migration or local data reset.
- Strict sync validation permits optional/null metadata for older clients, rejects unknown identifiers, wrong domain-mode combinations and invalid latency. Existing route spreads validated session fields into `game_sessions`, so the new fields are persisted by the same idempotent upsert.
- Additive [migration](../web/supabase/migrations/20261208225428_game_mode_telemetry.sql) adds nullable game_mode and latency_ms, domain/mode and latency constraints, and appends game_mode to latest_patient_activity while explicitly retaining security_invoker. No old results are rewritten, deleted or guessed; existing RLS policies/grants are preserved.
- Both main caregiver dashboard and patient detail show eight separate game summaries and per-game chart series. Summaries show record count, latest score, latest **played** level and average recorded response time. An individual answer may count as one record, not an entire game visit. Missing game results show an empty state, not zero performance.
- Main dashboard now reads the actual game_sessions written by the current patient sync route, rather than depending on the older sync_events game feed. Legacy game events are not double-counted. Its overview uses the latest 600 game records; patient detail paginates the full history. Existing reminder event display remains as before.
- Latest-activity labels in the patient list also use the game identifier. Analytics API adds per-game histories while retaining the original domain histories and baseline calculation for compatibility. OpenAPI updated.
- Previous uploads that discarded game_mode cannot reliably be split retrospectively; shown as Memory (legacy / unspecified). Existing non-Memory domains can be identified from their unambiguous domain. Playing on the older installed APK continues to upload untagged records until updated.

## Verification

- Android: `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug` — **BUILD SUCCESSFUL in 22s**, 24 tests passed; debug APK rebuilt, not installed by this task.
- Web: `npm --prefix web test` — **18 tests passed**, including four new cases testing all eight modes, legacy compatibility, invalid metadata rejection, isolated game histories, preserved domain totals, level and latency.
- `npm --prefix web run typecheck` — passed.
- `npm --prefix web run build` — passed via Web: test and build task; successful production compilation, TypeScript and route generation. An overlapping direct build attempt was rejected by the build lock; the original task completed successfully. Existing Vite configuration and Gradle deprecation warnings remain.
- OpenAPI parsed with PyYAML; asserted sync game_mode/latency_ms and analytics games fields are present.
- Isolated PostgreSQL check via PGlite 0.3.14: original game_sessions table and latest activity view extracted from initial migration; synthetic local patient and restrictive policy only, no hosted credentials/data. Actual additive migration executed, legacy nullable data preserved, eight valid modes inserted, wrong domain/unknown mode/negative/oversized latency rejected, view queried, RLS and policy preserved. Non-owner SELECT through the security-invoker view returned no rows under the restrictive policy.
- Reproduce SQL check with an installed PGlite module: `node web/scripts/check-game-telemetry-migration.mjs /absolute/path/to/@electric-sql/pglite/dist/index.js`. The validation dependency was installed in a temporary folder, not added to the application runtime.
- Editor diagnostics on changed Android sync file: no errors. Live authenticated browser rendering, real phone-to-hosted-server upload, and production RLS under actual caregiver accounts were not verified. No hosted migration/deployment was performed.

## Required rollout order

### Rollout preflight — 2026-12-09

- USB phone remains connected and authorized.
- No Next.js dev/start process observed; HTTP request to the configured LAN backend `http://192.168.42.232:3000/login` could not connect (curl status 000).
- Read-only Supabase Data API queries with `limit=0` checked column availability without reading patient rows. Both `game_sessions?select=game_mode,latency_ms` and `latest_patient_activity?select=game_mode` returned HTTP 400 / SQLSTATE 42703: game_mode column does not exist. The live migration is not applied.
- Consequently steps 3–5 were not executed: no server startup, APK installation, test-patient pairing or synthetic responses. Need the migration applied to the intended project and a confirmed disposable test patient before proceeding.

1. Back up the intended Supabase project and review [20261208225428_game_mode_telemetry.sql](../web/supabase/migrations/20261208225428_game_mode_telemetry.sql). Apply it through the project's established migration workflow (or run this single migration transaction in the SQL editor if that is how this manually initialized project is maintained). Do **not** rerun the initial schema, reset the database or blindly push unrelated migrations. The migration has a five-second lock timeout and can be retried if contention causes rollback.
2. Verify the target schema, without reading patient data:

   ```sql
   select column_name, data_type, is_nullable
   from information_schema.columns
   where table_schema = 'public' and table_name = 'game_sessions'
     and column_name in ('game_mode', 'latency_ms');
   select game_mode from public.latest_patient_activity limit 0;
   ```

3. Deploy/restart the updated web backend/dashboard. The new dashboard queries require the migration. Old Android clients remain accepted and their missing metadata stays unspecified. Do not deploy the new queries before applying SQL.
4. Install [the rebuilt debug APK](../android/app/build/outputs/apk/debug/app-debug.apk) with `adb install -r` after the updated backend is available. The new client must not be installed ahead of the new backend contract; an old strict backend rejects the extra fields (the queue is retained for retry).
5. Play one response in each game with a test patient, connect/sync, refresh the patient overview, and confirm all eight cards receive their own results. Then verify offline queue/reconnection and no duplicate record on retry. No synthetic responses were submitted against a real patient during development.

The Supabase and Postgres skills guided the additive, nullable schema change, preserved RLS/security-invoker view and isolated SQL verification. Next.js server components keep patient queries on the authenticated server side. No server key was moved into Android or the browser.

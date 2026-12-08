# Web caregiver app

[Documentation home](../README.md) · [API](../api.md) · [Operations](../operations.md)

## Stack and configuration

[Web app](../../web): Next.js 16.4.6 App Router, React 19.3, TypeScript, Supabase Auth/Postgres/Storage, Zod and Vitest. Node.js minimum 20.9.0; use the checked-in package lock with npm ci. See [package.json](../../web/package.json).

Create a private web/.env.local with your own values. Do not copy accidentally exposed credentials from examples, print keys, or commit local configuration.

| Variable | Purpose |
| --- | --- |
| NEXT_PUBLIC_SUPABASE_URL | Public project URL |
| NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY | Public browser key; NEXT_PUBLIC_SUPABASE_ANON_KEY is the legacy fallback |
| SUPABASE_SECRET_KEY | Server-only patient API credential; SUPABASE_SERVICE_ROLE_KEY is a fallback |
| UPSTASH_REDIS_REST_URL / UPSTASH_REDIS_REST_TOKEN | Shared production patient API limiting |
| GEMINI_API_KEY | Optional server-only generation provider credential |

Never prefix admin, Gemini or Redis secrets with NEXT_PUBLIC or put them in Android. Configure email/password auth, Site URL and allowed `/auth/callback` URL in Supabase; local callback example: `http://localhost:3000/auth/callback`.

```bash
npm --prefix web ci
npm --prefix web run dev -- -H 0.0.0.0 -p 3000
```

Run from the repository root and open the host on a trusted LAN. Native Android requests do not gain authorization through allowedDevOrigins. Diagnose 503 configuration errors instead of assuming CORS.

## Schema prerequisites

[001_initial_schema.sql](../../web/supabase/migrations/001_initial_schema.sql) is a standalone **initial schema** for an empty project, not a follow-up requiring an absent 0001 migration. It creates caregiver/patient/device relations, game configs/cards/sessions, reminders/logs, adaptive parameters, sync support, RLS and the private family-photos bucket.

[Telemetry migration](../../web/supabase/migrations/20261208225428_game_mode_telemetry.sql) adds nullable game_mode/latency_ms and extends latest_patient_activity with security_invoker. Apply after the initial schema and before the updated dashboard/client. Never rerun initial schema or reset live data to apply updates. Inspect existing schema/history before migration: an observed schema change need not have a tracked history entry.

**Fresh-install compatibility gap:** initial family_cards.distractor_options only permits arrays, while the current family form writes `{mode, options}`. Reconcile that constraint/payload before claiming family saves work. No corrective migration for that mismatch is present in the current migration directory. See [runtime diagnosis](../../evidence/web-runtime-diagnostics.md). These docs do not claim the current hosted constraint has been rechecked.

## Caregiver workflows

1. Register/sign in at `/register` or `/login`.
2. Create/manage patients at `/dashboard/patients`; share pairing codes privately.
3. Open a patient for game results, reminder management, cognitive configuration and family cards.
4. Set reminder title/voice message, category, locale, device-local HH:mm, weekdays and active state.
5. Generate four-domain activities with easy/medium/hard difficulty, regional context and optional auto-adjust.
6. Add family cards with name, relationship, question mode, a photo and three distinct distractors.
7. Connect the tablet; it receives changes on sync, not through a guaranteed immediate push.

Browser caregiver requests use authenticated Supabase sessions and RLS. Primary caregivers have owner-only profile operations; do not assume every linked caregiver can edit/delete a profile. Patient-code API requests use a different server-admin path bound to the resolved patient.

Family upload accepts JPEG/PNG/WebP up to 5 MB in the private bucket. Signed bundle URLs are temporary; Android downloads photos for offline access. Database deletion alone does not guarantee all Storage objects were deleted; failed writes/deletions can require orphan review through Storage APIs.

## Reporting and AI limits

All eight games have independent IDs within five cognitive domains. Main dashboard reads game_sessions, groups weekly scores per game and uses up to 600 recent records. Patient detail paginates history and charts the latest 18 records. Cards show record counts, latest score, latest **played** level and available average latency.

One answer can be one record: do not call record counts complete game visits. Old untagged Memory results remain LEGACY_MEMORY; their original mode cannot reliably be reconstructed. Original domain aggregates remain available.

Generation covers MEMORY, ATTENTION, ROUTINE and PATTERN, with Assam/Manipur/Meghalaya/Mizoram context. Auto-adjust reads domain adaptive state and clamps generation difficulty to 1–3. Provider failure or missing key falls back to deterministic rounds. Successful 201 does not prove AI generation: check generatedBy/source. A provider 404 was observed for the hard-coded Gemini model; switching to a supported model is separate unresolved work, not silently fixed here.

Latest-three-session/baseline decline flags are descriptive activity summaries, not clinical findings.

## Validation and deployment

```bash
npm --prefix web test
npm --prefix web run typecheck
npm --prefix web run build
npm --prefix web run start -- -H 0.0.0.0 -p 3000
```

Do not build into the same output directory while next dev is using it; use an isolated checkout/environment or deliberately stop the dev task. Production needs Redis; otherwise patient endpoints fail closed with 503 even when login renders. Development uses an existing in-memory limiter when Redis is absent.

Before deployment: configure HTTPS, shared limiting, secrets, RLS checks, backups, redacted logging and process supervision. LAN next dev is not production hosting; no CI/CD pipeline is provided.

## Source map

- [Dashboard](../../web/src/app/dashboard): charts, patient/reminder/game/family controls and summaries.
- [Game catalog](../../web/src/lib/game-modes.ts): IDs, domain mapping and legacy labels.
- [Analytics](../../web/src/lib/patient-analytics.ts): game/domain histories and baseline summary.
- [Patient routes](../../web/src/app/api/patient): pair, bundle, sync and analytics.
- [Sync contract](../../web/src/lib/patient-sync-contract.ts): strict metadata/batch validation.
- [Generator](../../web/src/app/api/games/generate/route.ts): authorization, AI and fallback.
- [Supabase clients](../../web/src/lib/supabase): browser/server/admin separation.
- [OpenAPI](../../web/openapi.yaml): patient API field reference.

[Operations](../operations.md) covers rollout and troubleshooting. [Evidence](../../evidence/README.md) records actual checks.

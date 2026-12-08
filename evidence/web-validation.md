# Web Validation and Review Notes

Updated: 2026-12-09

Historical web-slice record: these checks were recorded before the later Android milestones and runtime diagnostics. See [current stage status](stage-status.md) and [web runtime diagnostics](web-runtime-diagnostics.md) for current scope; no web build/test run was performed during the latest evidence-only update.

## Checks completed for the original web slice

- `npm --prefix web run build` — passed; Next.js compiled, TypeScript completed, and all routes including the new patient APIs and reminder pages were generated.
- `npm --prefix web test` — passed: 3 test files, 14 tests.
- `npx --yes @redocly/cli lint web/openapi.yaml` — passed without warnings.
- Prism mock check — `POST /api/patient/pair` with a sample pairing code returned HTTP 200 matching the documented response. This is a mock-only check, not a hosted API/database test.
- `web/.env.example` documents required public Supabase configuration, server-only Supabase secret, and production Upstash Redis limiter configuration. No credential values are copied to evidence.

## Tests written

- `web/src/lib/contracts.test.ts` covers the legacy Android outbox event contract.
- `web/src/lib/patient-api-contract.test.ts` covers pairing-code normalization, bounded sync batches, score validation, and duplicate idempotency keys.
- `web/src/lib/patient-analytics.test.ts` covers per-domain history, three-session averages, missing baselines, and the exact 15% threshold.

## Earlier checks and prior issues

- Historical npm/build/Android environment blockers in older notes are superseded by the successful build and APK install recorded in [stage-status.md](stage-status.md).
- Earlier web dependency installation reported a high-severity advisory; no dependencies were auto-upgraded for this work.

## Not verified against hosted services

- Supabase sign-in and the new routes have not been integration-tested against the live project.
- The hosted SQL schema was not changed by this implementation; its migration still needs to be applied/verified in the intended Supabase project.
- `SUPABASE_SECRET_KEY` (or `SUPABASE_SERVICE_ROLE_KEY`) and Upstash Redis credentials are not confirmed/configured for a production deployment.
- Android pairing and outbox wiring were implemented in a later milestone; see [pairing/sync evidence](android-pairing-sync.md). Successful live end-to-end API integration is still not established by these original web checks.
- Production rate limiting, TLS deployment, log redaction, pairing-code rotation, signed image expiry on a real bucket, and failure/retry behavior need deployment-level checks.

## Existing implementation review

- Legacy `/api/v1/sync/*` routes continue to use Supabase bearer auth and the existing RPC; the new patient routes resolve patient ownership from a normalized pairing code and use a server-only Supabase admin client.
- Caregiver reminder actions use cookie-authenticated Supabase and verify caregiver membership before changing a reminder. RLS remains active in the database.
- Pairing codes are bearer secrets for the new patient routes. Configure HTTPS and shared production rate limiting, avoid exposing codes in logs, and rotate any private key exposed outside its intended secret manager.
- The `.env.local` file is excluded from evidence. Never record Gemini, Supabase, or Upstash values.
# Latest verification note — 2026-12-09

See [Eight-game dashboard](eight-game-dashboard.md) for the current per-game telemetry changes: successful production build/typecheck, 18 web tests, isolated migration verification, and required rollout order. The live database migration and updated phone delivery are not claimed complete. Earlier results below remain historical.


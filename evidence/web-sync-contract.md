# Web and Android Sync Contract

Status: legacy bearer-sync contract plus patient pairing-code API contract, updated 2026-12-09.

## Authentication and access

- Caregivers sign in through Supabase Auth. The Next.js portal uses cookie-backed sessions through `@supabase/ssr` and reads data under Supabase RLS.
- The legacy Android sync API calls Next.js with an Authorization bearer token. A security-definer RPC validates the active patient-device mapping before accepting data.
- New `/api/patient/*` endpoints use a server-only Supabase secret and resolve the patient from a normalized pairing code. Pairing codes are bearer credentials.
- Production patient API requests are rate limited using shared Upstash Redis. Production fails closed if the shared limiter is not configured.

## Legacy Android sync API

- `POST /api/v1/sync/events` accepts `{ "events": [...] }`, up to 100 events. Each event uses Android Room field names: `idempotencyKey` (UUID), `eventType` (`game_session.completed` or `reminder.completed`), `payload` (JSON object), and `createdAtEpochMillis` (integer). The Android worker must parse the Room `payload` JSON string into an object before sending.
- The response returns accepted and duplicate counts. The database unique key is `idempotency_key`; Android may remove the submitted batch only after the whole request succeeds with HTTP 200. Failed batches must remain queued.
- `GET /api/v1/sync/config` returns the authenticated device's patient id, active reminder schedules, and adaptive parameters.
- Both routes require an authenticated patient-device account. Missing or invalid bearer tokens return 401; unconfigured Supabase returns 503.

## Pairing-code API

- `POST /api/patient/pair` accepts a six-character alphanumeric `pairing_code`, normalizes case, and returns a patient profile or 404.
- `GET /api/patient/{code}/bundle` returns the patient, active reminders, game configs, and family cards with one-hour signed image URLs.
- `POST /api/patient/{code}/sync` accepts up to 100 combined game sessions, adaptive parameter updates, and reminder acknowledgements. Game session idempotency keys and acknowledgement IDs prevent duplicate inserts; adaptive parameters upsert by patient/domain.
- `GET /api/patient/{code}/analytics` returns chronological per-domain scores, a three-session average, and `decline_alert` when the last three sessions average at most 85% of a positive baseline score.
- These routes are documented in [openapi.yaml](../web/openapi.yaml). The Android sync worker does not yet call them.

## Analytics and reminders

- The caregiver dashboard reads only caregiver-linked patient records and their events through RLS.
- The patient overview charts persisted game-session scores by domain. A 15% flag is a project-defined activity trend for caregiver review, not a diagnosis.
- Caregivers can create, edit, activate/deactivate, and delete reminder schedules, with selected locale, spoken text, exact 24-hour time, and repeat days. Reminder writes use the caregiver session and database RLS.
- Event and reminder changes are stored in PostgreSQL; outbox removal remains the Android client's responsibility after a successful API response.

## Operational setup

- Apply `web/supabase/migrations/001_initial_schema.sql` to the Supabase project.
- Configure the public project URL and publishable/anon key in `web/.env.local`.
- Configure `SUPABASE_SECRET_KEY` (or legacy `SUPABASE_SERVICE_ROLE_KEY`) for server-side pairing-code routes. Configure `UPSTASH_REDIS_REST_URL` and `UPSTASH_REDIS_REST_TOKEN` for production shared rate limiting. These secrets must never use a `NEXT_PUBLIC_` prefix.
- Provision caregiver/patient rows and legacy Android device Auth users in Supabase. Store no patient credentials in this repository.
- Remote SQL migration and API integration remain unverified; see [web-validation.md](web-validation.md).

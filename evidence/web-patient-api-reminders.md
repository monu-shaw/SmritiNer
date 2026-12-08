# Patient Reminder Manager and Pairing-Code API

Updated: 2026-12-09

## Scope and implementation

- `/dashboard/patients/[id]/reminders` supports caregiver creation, editing, activation/deactivation, and deletion of a patient's reminders. Fields include category, strict 24-hour `HH:mm` time, repeat days (Monday–Sunday), locale, and spoken reminder text.
- Reminder mutations use the signed-in Supabase session and require the current caregiver to be linked to the patient. Database RLS remains enabled.
- `POST /api/patient/pair` resolves a case-insensitive six-character alphanumeric code and returns the patient profile.
- `GET /api/patient/[code]/bundle` returns the patient profile, active reminders, game configs, and family cards. Private photo paths are replaced with one-hour signed URLs.
- `POST /api/patient/[code]/sync` validates and accepts at most 100 records total across game sessions, adaptive parameter updates, and reminder acknowledgements. It binds records to the patient resolved from the code and validates that referenced reminders belong to that patient.
- `GET /api/patient/[code]/analytics` returns chronological scores by domain, latest three-session average, and a decline flag against the patient's positive baseline. The caregiver patient overview renders the score chart and alert.
- Stable Problem Details JSON responses, bounded request body reads, `Cache-Control: no-store`, and API contract documentation are included.

## Data model

```text
caregivers --< patient_caregivers >-- patients
                                      |-- reminders
                                      |-- game_configs
                                      |-- family_cards -- private family-photos objects
                                      |-- game_sessions
                                      |-- adaptive_parameters
                                      `-- reminder_logs
```

No schema migration was added for this feature; it targets the existing schema in [001_initial_schema.sql](../web/supabase/migrations/001_initial_schema.sql). The migration has not been remotely applied or verified as part of this milestone.

## Operational and security limits

- Pairing codes act as bearer credentials. A person holding a code can retrieve patient data and submit patient telemetry. Use HTTPS only and protect codes from application logs, analytics, crash reports, and screenshots.
- Patient API routes use `SUPABASE_SECRET_KEY`, or legacy `SUPABASE_SERVICE_ROLE_KEY`, only on the server. Never place either in a `NEXT_PUBLIC_` variable. No secret values are recorded in evidence.
- The pairing endpoint limit is 10 requests/minute per IP; patient-data endpoints are limited to 120 requests/minute per patient/IP using Upstash Redis in configured deployments. Local development uses a process-local fallback. Production fails closed if shared rate limiting is not configured.
- The sync route performs ordered upserts across separate tables, not one database transaction. If a batch partially writes before an error, retry it with the same game `idempotency_key` and reminder acknowledgement `id`. Adaptive parameter rows upsert by `(patient_id, domain)`.
- Signed family photo URLs expire after one hour. Android clients should download and cache images for offline access.
- The API does not include pairing-code expiration/rotation or individual-device revocation. These should be considered before production rollout if bearer-code access is too broad.
- The Android application does not yet call these new routes or drain its Room outbox.

## Verification

- `npm --prefix web run build` — passed on 2026-12-09.
- `npm --prefix web test` — passed: 3 files, 14 tests.
- `npx --yes @redocly/cli lint web/openapi.yaml` — passed without warnings.
- Stoplight Prism mock: `POST /api/patient/pair` returned HTTP 200 with the OpenAPI example response.
- These are local build, unit, specification, and mock checks. No request was made to the hosted Supabase database and no hosted migration was run.

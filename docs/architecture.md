# Architecture and offline sync

[Documentation home](README.md) · [API](api.md)

## System boundary

```text
Caregiver browser → Next.js authenticated pages/actions → Supabase Auth + Postgres + private Storage
                                                        ↑
Android Compose → Room + patient-owned outbox → connected WorkManager → Next.js patient API
        ↓                         ↑
AlarmManager / offline alert     bundle + downloaded private family photos
```

Android Room and remote Postgres are separate databases. Cloud schema changes never migrate Room automatically. Browser access relies on caregiver sessions/RLS; code-based patient access resolves and binds a patient on the server using a private credential. Pairing codes are bearer credentials, not public patient IDs.

## First pairing and bundle

PatientSync normalizes a six-character alphanumeric code, posts it and requests a bundle. Reminders/configs/family metadata are cached; required images are downloaded into internal storage. Staging avoids committing a new paired profile before usable offline media is available. A failed first pairing can be retried; offline demo is separate.

Bundle reconciliation replaces cached server content and reconciles reminder alarms. Active quizzes use snapshots; new cached rounds normally take effect on next game entry. Temporary signed image URLs are for download, not permanent offline rendering.

## Write-first upload lifecycle

1. A scored answer or reminder completion commits local history and its outbox entry in a Room transaction.
2. Outbox entries have stable UUID idempotency keys and original patient IDs.
3. WorkManager requires network connectivity, schedules immediate/startup work and periodic work at 15-minute intervals, subject to OS scheduling.
4. The worker serializes batches of at most 100 records to the code-based sync API. Local JSON payload strings become structured resource rows.
5. Game metadata includes domain, game_mode, played level, score, available latency, zero hints in the current Android serializer, and timestamp. Missing older metadata stays unspecified.
6. Repeated adaptive changes in a batch are coalesced by domain. A successful response must match the paired patient; only that acknowledged batch snapshot is removed.
7. Failed requests retain the queue and retry with exponential backoff. Pull is attempted even with an empty or failed outbox; failed media refresh does not erase an acknowledged upload.

Network-connected does not guarantee backend reachability. Fifteen minutes is a scheduling request, not a delivery deadline. Multi-table server writes can partially persist before a failure, so clients retry the same IDs. Game upserts ignore already-present idempotency keys; adaptive state upserts by patient/domain and reminder logs use their stable occurrence IDs.

## Ownership and switching

Pair/sync/logout share a mutex. Logout cancels old reminders and clears patient-local caches/history without reassigning pending rows. Old rows become uploadable only when their original patient is paired again. Pre-pairing migrated rows with no owner are not assigned to a newly paired patient. Demo telemetry remains local.

## Storage and security

Remote tables include caregivers, patients, patient_caregivers, patient_devices, game_configs, family_cards, game_sessions, reminders, reminder_logs, sync_events and adaptive_parameters. The latest activity view uses security_invoker; caregiver isolation depends on the underlying RLS and link tables.

Current patient-code routes do not require a provisioned Supabase device Auth account. Legacy /api/v1/sync routes use bearer-device accounts and are not the current Android upload path.

Use HTTPS outside trusted local development. Redact pairing codes in request URLs, reverse-proxy access logs, analytics and screenshots. Never embed server/admin/provider credentials in Android or browser code. Room/media are private app storage but not an encrypted-at-rest patient vault. Device lock, backups, access control and retention require operational planning.

## Reporting

game_mode separates eight games while domain keeps five cognitive groupings. Untagged old MEMORY records remain LEGACY_MEMORY. Domain analytics remain backward compatible. Web summary counts may be scored responses rather than full game visits; latest played level is not a live adaptive-setting mirror.

Sources: [PatientSync](../android/app/src/main/java/com/sih26003/smriti/data/PatientSync.kt), [worker](../android/app/src/main/java/com/sih26003/smriti/data/OutboxSyncWorker.kt), [repository](../android/app/src/main/java/com/sih26003/smriti/data/local/SmritiRepository.kt), [sync route](../web/src/app/api/patient/[code]/sync/route.ts), [schema](../web/supabase/migrations/001_initial_schema.sql).


# Patient API

[Documentation home](README.md) · [OpenAPI reference](../web/openapi.yaml)

The current Android client uses code-based routes. Codes are six alphanumeric characters, normalized to uppercase, and grant patient access: protect them like passwords. This guide uses placeholders, not real codes or patient identities.

| Method and route | Purpose |
| --- | --- |
| POST /api/patient/pair | Exchange pairing_code for patient details |
| GET /api/patient/{code}/bundle | Patient profile, reminders, game_configs and family_cards with temporary photo URLs |
| POST /api/patient/{code}/sync | Upload game sessions, adaptive parameters and reminder acknowledgements |
| GET /api/patient/{code}/analytics | Domain/game histories, baseline and descriptive decline flag |
| POST /api/games/generate | Signed-in linked caregiver generates/configures one of four domains |

Pair body is an object with a pairing_code string. The exact response/resource definitions live in [OpenAPI](../web/openapi.yaml) and [runtime contracts](../web/src/lib/patient-sync-contract.ts); maintain both when adding fields.

## Sync example

Synthetic UUIDs and timestamps below are examples only. Do not send this batch to a real patient while testing.

```json
{
  "game_sessions": [
    {
      "idempotency_key": "00000000-0000-4000-8000-000000000001",
      "domain": "MEMORY",
      "game_mode": "PICTURES_FORWARD",
      "difficulty_level": 2,
      "accuracy": 100,
      "domain_score": 100,
      "latency_ms": 1800,
      "hints_used": 0,
      "played_at": "2026-12-09T00:00:00Z"
    }
  ],
  "adaptive_parameters": [],
  "reminder_acknowledgements": []
}
```

Batches contain 1–100 total records and use strict object validation; unknown fields fail validation. Maximum request body is 512,000 bytes on the code-based sync route. Scores range 0–100; difficulty is integer 1–10; latency is optional/null or a nonnegative safe integer; hints are nonnegative. game_mode is optional/null for backward compatibility and must belong to its domain when supplied. See [game mapping](games.md).

Adaptive rows contain domain and difficulty_level; domains must be unique within a batch. Reminder acknowledgements contain id, reminder_id and completed_at, and must reference reminders belonging to the code-resolved patient.

Success returns patient_id and accepted counts for the three resource categories. Duplicate game IDs may have an accepted insert count of zero and still be acknowledged successfully. Partial persistence across tables can precede a failed response: retry stable IDs rather than generating new UUIDs.

## Errors and limits

| Status | Meaning / action |
| --- | --- |
| 400 | Invalid JSON, batch, metadata or duplicate keys/domains within the request |
| 404 | Invalid/unknown patient code |
| 413 | Request exceeds body limit |
| 422 | Reminder acknowledgement does not belong to the patient |
| 429 | Rate limit exceeded; respect Retry-After |
| 500 | Backend/persistence failure; retry same IDs after diagnosis |
| 503 | Missing server configuration or shared production limiter unavailable |

Pair route limits requests per IP (10/minute); bundle/sync/analytics limit by patient/IP (120/minute). Local development can use an in-memory limiter. Production fails closed if shared Redis is absent/unavailable. Error details distinguish limiter configuration from missing Supabase server configuration.

## Analytics compatibility

Response includes chronological domain histories and per-game histories plus LEGACY_MEMORY. Original baseline/latest-three-session average/decline_alert remain available. The threshold flag is descriptive, not a clinical assessment. Metadata-free old Memory records cannot be retroactively assigned a game.

## Legacy device APIs

GET /api/v1/sync/config and POST /api/v1/sync/events remain for authenticated device accounts linked via patient_devices. They require bearer Auth and use a different events envelope; they are not interchangeable with the code-based batch above. Do not configure the current Android worker against the legacy endpoints without implementing their authentication/provisioning path.

Sources: [patient routes](../web/src/app/api/patient), [rate limiting/error helpers](../web/src/lib/patient-api.ts), [legacy routes](../web/src/app/api/v1/sync).


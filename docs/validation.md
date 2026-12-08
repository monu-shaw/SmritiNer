# Documentation coverage and validation

Reviewed: 2026-12-09. Scope: repository-level Markdown guides, not exhaustive KDoc/JSDoc coverage or generated function reference.

## Coverage

| Area | Guide | Source checked |
| --- | --- | --- |
| Android setup, navigation, Room, media and alarms | [Android](android/README.md) | Build/catalog, manifest, Application, database/entities, sync/repository and game screens |
| Web setup, Auth, workflows and schema prerequisites | [Web](web/README.md) | Package scripts, environment readers, family actions, generation route and migrations |
| All eight game modes | [Games](games.md) | Android game models/ViewModels and web game catalog |
| Offline data ownership and sync | [Architecture](architecture.md) | Room transactions, WorkManager, patient sync and server ingestion |
| Patient API and compatibility | [API](api.md) | Routes, strict validators, limiter and existing OpenAPI |
| Running, rollout and failure handling | [Operations](operations.md) | Current scripts, VS Code tasks and dated device/server evidence |

All six requested operational subject areas above have a guide. This is topic coverage, not a percentage claim about every public function/class. API field-level details remain in [OpenAPI](../web/openapi.yaml) and source validators to avoid duplicating a second exhaustive schema.

## Validation method

- Check local Markdown link targets, including source files and generated-report links where present in this checkout.
- Parse every fenced JSON example.
- Check every fenced Bash example with bash -n. Destructive/setup/device commands are documented, not blindly executed by a documentation check.
- Compare the eight game IDs, Room version, SDK targets, BASE_URL fallback and current test counts against source/recent evidence.
- Run Android build/test/lint and web tests/typecheck; no web production build is needed for Markdown-only edits, and one should not overwrite a running development server's output directory just to validate prose.

Execution results are recorded in [documentation evidence](../evidence/app-documentation.md). Shell syntax validation is not proof that a fresh clone has all SDK tools, credentials, network access or database prerequisites. Installation, migration and production examples require the environment and authority described in the guides.

## Historical observations, not new certification

Previous milestones recorded 24 Android JVM tests, 18 web tests, production web build/typecheck, USB installation, additive migration verification, live schema checks and a successful test-patient analytics read. Generated reports may change after rebuilds.

Eight-game device upload, offline reconnection/idempotency, patient switching, manual TTS audio, large-screen/accessibility behavior, alarm lock-screen/snooze/reboot/Doze delivery and actual caregiver-account RLS journeys remain incompletely verified. Initial family-card schema/payload mismatch and Gemini provider failure remain known issues, not fixes delivered by documentation.

The code-documenter skill guided task-based guides, source links, syntax/link checks and this explicit coverage record. No patient names, pairing codes or key values are included in the guides.

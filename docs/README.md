# Smriti NER documentation

Updated: 2026-12-09. These guides describe the checked-in implementation, not every feature in earlier planning notes.

Smriti NER consists of an offline-first Android patient app and a Next.js caregiver portal with a patient sync API. Activities and trend flags support caregiver review; they are not medical assessments.

## Guides

| Guide | Coverage |
| --- | --- |
| [Android](android/README.md) | Setup, pairing, local storage, navigation, alarms and source map |
| [Web](web/README.md) | Environment, caregiver workflows, database prerequisites and deployment |
| [Eight games](games.md) | Rules, difficulty, speech and reporting identifiers |
| [Architecture](architecture.md) | Data ownership, offline queue, media and privacy |
| [Patient API](api.md) | Endpoints, payloads, errors and compatibility |
| [Operations](operations.md) | LAN/USB workflow, validation, rollout and troubleshooting |
| [Documentation validation](validation.md) | Coverage and verification limits |

## Getting started

Run commands from the repository root. Configure the environment and migrations using the [web guide](web/README.md) first.

```bash
npm --prefix web ci
npm --prefix web run dev -- -H 0.0.0.0 -p 3000
```

In another terminal, with the project-local toolchain already installed:

```bash
source android/dev-env.sh
gradle -p android assembleDebug testDebugUnitTest lintDebug
```

Create a caregiver account and patient, then enter that patient's six-character **alphanumeric** code on the tablet. First real pairing needs connectivity. Once the bundle and photos are cached, supported games and reminders work offline. Offline Demo Mode is an explicit local testing alternative.

## Repository

- [android](../android): Kotlin/Compose application, Room database and AlarmManager.
- [web](../web): Next.js pages, APIs, contracts and migrations.
- [Bundled images](../android/app/src/main/res/drawable-nodpi): optimized offline picture-game resources. The original root assets directory is not present in this checkout.
- [evidence](../evidence/README.md): dated command results and device observations.
- [OpenAPI](../web/openapi.yaml): field-level patient API reference.

## Current implementation versus verification

Eight games, pairing/media caching, WorkManager sync, native alarms, patient switching and separate game reporting exist. Game speech is tap-only; reminder alarms retain automatic speech.

Latest recorded checks include Android build/lint with 24 JVM tests, web build/typecheck with 18 tests, isolated migration checks and USB installation. Live schema metadata and a development patient analytics response were verified. Full eight-game phone-to-dashboard uploads, offline recovery/idempotency, audible TTS and alarm lock-screen/Doze/reboot journeys remain incompletely verified. See [validation](validation.md).

No production hosting, boot-time server supervision or CI/CD pipeline is established by these docs.

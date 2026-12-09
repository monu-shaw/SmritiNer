# Smriti NER

### Build with Codex Challenge

**An offline-first cognitive gaming and memory-assistance prototype for older adults and their caregivers.**

Built around **SIH26003**, Smriti NER brings together an Android patient app and a web caregiver dashboard. My aim is to make familiar activities, everyday reminders and caregiver support available even when a device cannot stay online.

> This is a working development prototype, not a clinically validated treatment, diagnostic tool or replacement for professional care.

## Why I chose SIH26003

SIH26003 focuses on cognitive gaming and memory assistance for elderly people living with dementia in India's North Eastern Region. The problem is listed as **AI-Based Cognitive Gaming and Memory Assistance Platform for Elderly Dementia Patients in North Eastern Region (NER)** in the [SIH 2026 problem-statement listing at IET DAVV](https://sih.ietdavv.edu.in/).

What drew me to this problem was the opportunity to build something beyond a collection of games. I wanted to connect three practical needs in one experience:

- **Simple patient interactions:** large controls, readable text, familiar pictures and gentle feedback.
- **Everyday assistance:** reminders that continue to use local schedules when the internet is unavailable.
- **Caregiver involvement:** a way to configure activities and reminders and review results from another device.

I chose an offline-first design because I did not want a lost connection to make an already configured tablet unusable. The North Eastern Region focus also shaped the inclusion of regional context in generated activities and language preferences, while keeping the limitations of available offline voices explicit.

The question guiding this build became: **Can I create a patient experience that stays useful offline, while giving caregivers a connected way to support it?**

## The solution I am building

### 1. An Android app for the patient

The native Kotlin and Jetpack Compose app provides:

- Six-character alphanumeric pairing with a caregiver-created patient profile.
- An explicit Offline Demo Mode for local testing.
- Eight cognitive games with large controls and encouraging feedback.
- Cached family photographs for recognition activities.
- Native reminder alarms with Done / Taken and ten-minute Snooze actions.
- A circular Listen button for on-demand speech in the original quizzes and family game—no automatic game announcements.
- Local storage for results, schedules and pending uploads.
- A caregiver logout/change-patient action for sharing a tablet without assigning old pending records to the next patient.

Reminder alarms retain automatic speech where an offline voice is available. Alarm timing and full-screen presentation depend on Android permissions, settings and device restrictions.

### 2. A web app for the caregiver

The Next.js portal provides patient management, pairing codes, reminder configuration, cognitive-game configuration, family-card management and activity reporting.

The reporting distinguishes all eight games rather than mixing the newer activities into one Memory chart. Available data includes scores, latest played difficulty and response times. Older Memory records without game identifiers stay clearly labeled as legacy/unspecified instead of being assigned a guessed game.

Caregiver access uses Supabase authentication and database row-level security. Private family photos are downloaded into Android's internal storage for offline use.

### 3. Offline-first synchronization

Android writes activity records and pending telemetry to Room first. WorkManager sends patient-owned batches when connected, retries failures and removes acknowledged records using stable IDs. The backend returns updated reminders, game configurations and family cards for the local cache.

This means internet access is needed for initial real pairing and synchronization—not for every interaction with already cached content. It does not mean that uploads happen instantly or that every device restriction has been solved.

## Eight games, with different kinds of practice

| Game | What the patient does |
| --- | --- |
| Memory | Recalls familiar details and recognizes answers |
| Attention | Finds a target or notices a difference |
| Daily routine | Recalls everyday steps |
| Patterns | Continues a simple pattern |
| Identify Family | Recognizes a cached family photo using four choices |
| Word list · Delayed | Studies 1–6 short words, waits three seconds, then identifies them among distractors |
| Picture sequence · Forward | Remembers 2–6 pictures and selects them in the same order |
| N-back · Pictures · 1 back | Decides whether the current picture matches the immediately previous picture |

The original quizzes and family game use a two-correct-up, one-wrong-down staircase. Word List and Picture Sequence each adjust their own level by one after a correct or incorrect answer. N-back stays at 1-back with twelve self-paced comparisons. These are implemented game mechanics, not claims of therapeutic effectiveness.

See [game rules](docs/games.md) for the exact behavior and offline requirements.

## System design

![Smriti NER system design and architecture](openai-docs/smriti-system-architecture.png)

The diagram is a presentation-level overview. [Architecture documentation](docs/architecture.md) explains the precise synchronization and ownership rules.

| Layer | Technology |
| --- | --- |
| Patient interface | Kotlin, Jetpack Compose, Material 3 |
| Local persistence | Room / SQLite |
| Background synchronization | WorkManager and a patient-owned outbox |
| Offline reminders | AlarmManager and Android TextToSpeech |
| Caregiver portal and API | Next.js, React, TypeScript and Zod |
| Authentication, cloud data and photos | Supabase Auth, PostgreSQL and private Storage |
| Optional activity generation | Gemini integration with fallback rounds |

AI generation is optional: provider failures can fall back to deterministic rounds. A successfully saved configuration is not proof that the external AI provider succeeded.

## How Codex helped me build it

I used Codex as an iterative development partner across the Android app, backend, testing and documentation—not just to generate a starting template.

### Turning requirements into connected features

I described workflows such as entering a pairing code, caching a bundle, recognizing family members and scheduling offline reminders. Codex helped translate those requests into Compose screens, Room entities, repositories, API contracts and background work.

### Building and refining the games

The project grew from four cognitive domains to eight activities. Codex helped implement delayed word recognition, ordered picture recall and 1-back comparisons, alongside their difficulty rules and local telemetry. It also converted the picture assets to small offline WebP resources, including handling files whose extensions did not match their actual image format.

### Making Android and web agree

One important discovery was that newer games were being uploaded under Memory without preserving their individual identities. Codex helped carry stable game identifiers and response latency through the upload contract, database migration and dashboard, while keeping old clients and unspecified historical data understandable.

### Debugging real integration problems

The journey included patient API 503 responses, AI-provider fallback, a family-card schema/payload mismatch and Android device restrictions. Codex helped inspect logs and code, identify causes and distinguish resolved issues from remaining work. For example, the local test server needed development mode when production Redis rate-limit credentials were absent; the production safeguard was not removed.

### Responding to usability feedback

When I noticed that game TTS was triggering automatically, I asked for speech only after a tap. Codex removed the automatic trigger and replaced the wide Listen control with a circular speaker button. That small iteration reflects the kind of patient-facing detail I want to keep improving.

### Testing, delivery and explanation

Codex helped run builds, unit tests and lint, install debug APKs on the USB-connected phone, maintain an evidence record, write developer guides and generate the architecture image. It also reported when a test could not be completed—for example, when the phone rejected automated taps—rather than treating a successful build as proof of a successful user journey.

**My role remained choosing the problem, setting priorities, requesting features and refinements, and deciding the direction. Codex helped me turn those decisions into implementation and inspectable evidence.**

## What I learned

The hardest part was not adding another screen. It was keeping the full system consistent: a score written offline, its ownership, the payload sent later and the chart a caregiver eventually sees.

I learned that offline-first behavior needs deliberate handling of retries, cached media, patient switching and acknowledgements. I also learned to separate three different claims: **the code exists, the automated checks pass, and the real device workflow has been verified**. They are not interchangeable.

For me, building with Codex made the feedback loop more concrete: describe an issue, inspect the relevant code, make a focused change, run checks and record what is still unknown.

## Try the project

- **Download the Android app:** [Smriti NER debug APK](https://github.com/monu-shaw/SmritiNer/releases/download/1.0.0/app-debug.apk)
- **Open the live caregiver dashboard:** [smriti-ner-beta.vercel.app](https://smriti-ner-beta.vercel.app/)
- **Android testing pairing key:** `3PUY7Y`
- [![Watch the video](https://i.ibb.co/fdx3mX5n/1796814201707.png)](https://youtu.be/WT7qDbBGQ4A)
  

Start with the [setup guides](docs/README.md). They explain environment variables, database prerequisites and local Android tooling. A fresh clone still needs those tools and private configuration; they are intentionally not committed.

From the repository root, after setup:

```bash
npm --prefix web ci
npm --prefix web run dev -- -H 0.0.0.0 -p 3000
```

In another terminal with the documented local Android toolchain available:

```bash
source android/dev-env.sh
gradle -p android assembleDebug testDebugUnitTest lintDebug
```

Use a designated test patient, configure the reachable backend address, and follow the [LAN/USB instructions](docs/operations.md). Never commit keys, signing files, patient data or real pairing codes.

## Current status and honest limitations

The latest recorded checks include Android build/lint and **24 JVM tests**, web build/typecheck and **18 tests**, SQL migration checks and debug installation on a physical phone. See the [evidence pack](evidence/README.md) for dates and scope.

Work still needed includes:

- Completing the eight-game phone-to-dashboard, offline recovery and duplicate-retry journeys.
- Manually checking game audio, accessibility and different screen sizes.
- Testing alarms under lock-screen, snooze, reboot, Doze and device-specific restrictions.
- Resolving the documented family-card initial-schema mismatch and verifying a supported AI-provider configuration.
- Production hardening, shared Redis configuration, HTTPS deployment and CI/CD.
- Caregiver/patient usability evaluation and appropriate professional review before any real care deployment.

No clinical study, treatment benefit, diagnostic accuracy or production reliability is claimed.

## Explore the repository

- [Android app](android/README.md)
- [Caregiver web app](web/README.md)
- [Developer documentation](docs/README.md)
- [Patient API / OpenAPI](web/openapi.yaml)
- [Architecture image and generation notes](openai-docs/architecture-image-prompt.md)
- [Implementation and validation evidence](evidence/README.md)

---

**Build with Codex reflection:** Smriti NER is my attempt to turn a meaningful problem statement into a connected, testable prototype—one feature, one correction and one verified step at a time.

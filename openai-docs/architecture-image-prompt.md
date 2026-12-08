# Architecture image generation

Generated using the built-in image-generation tool on 2026-12-09.

Final image: [smriti-system-architecture.png](smriti-system-architecture.png).

This is a presentation-level system overview, not a deployment-success assertion or complete sequence diagram. Backend patient pairing is handled by the patient API; caregiver session authentication is a separate path. Bundle data is reconciled into both Room and private media, even though the visual uses a single simplified return arrow. The optional AI provider has fallback behavior and is not claimed operationally verified. For exact behavior see [architecture documentation](../docs/architecture.md).

## Original generation prompt

Use case: infographic-diagram.
Create a polished, high-resolution landscape system architecture image for the existing project "Smriti NER". This is a technical documentation diagram, not a speculative redesign. Crisp flat/vector-like shapes rendered as a raster infographic, white background, dark readable typography, restrained blue/teal/purple accents, generous whitespace, clear orthogonal directional connectors, no crossed arrows, no photographic people, no watermark. Audience: developers and project presentation reviewers. Use large legible labels, minimal concise text.

Title verbatim: "Smriti NER — System Design & Architecture"
Subtitle: "Offline-first patient app + caregiver web portal"

Arrange three clearly bounded zones with correct data flow:
LEFT ZONE heading "ANDROID PATIENT APP" with a small phone/tablet outline.
Within it:
"Jetpack Compose UI" with sublabels "8 cognitive games", "Patient setup & home", "Caregiver summary".
"Room · SQLite v4" with concise sublabels "Patient profile", "Game configs & family cards", "Scores & adaptive state", "Reminders & completions".
"Patient-owned Sync Outbox" with sublabel "Stable UUIDs · retained until acknowledged".
"Private offline media" with "Cached family photos · bundled WebP pictures".
"AlarmManager" leading to "Offline reminder alert" with "Done · 10-minute snooze · voice".
Small note inside zone: "Games and alarms work from cached local data".
UI writes to Room; Room transaction queues outbox. Room reminders feed AlarmManager. Room/media feed UI. Do NOT imply alarms require the cloud.

MIDDLE ZONE heading "SYNC & WEB BACKEND" and block "Next.js 16 · TypeScript".
A distinct block "Patient API" listing exact compact endpoint labels:
"POST /api/patient/pair"
"GET /api/patient/{code}/bundle"
"POST /api/patient/{code}/sync"
"GET /api/patient/{code}/analytics"
A separate "WorkManager" block at Android-zone boundary with sublabel "Connected jobs · retry with backoff". Outbox flows to WorkManager then patient API labeled "Scores · game IDs · latency · completions". Reverse arrow from API via sync to Room/media labeled "Reminders · game configs · family photos". Label pair arrow "6-character pairing code". Note "Batches up to 100 · idempotent retries".
Above backend show "Caregiver browser" connected to "Dashboard & server actions" in Next.js, with compact labels "Patients", "Reminders", "Game generation", "Family cards", "Per-game charts".
Clearly show browser->Next.js caregiver session route separate from Android pairing code route.
A small security block "Server-only credentials" inside backend. No credentials or real patient information.

RIGHT ZONE heading "SUPABASE SERVICES".
Three boxes "Auth" / "Caregiver sessions", "PostgreSQL" / "Patient data · game sessions · schedules" / "Row-level security", and "Private Storage" / "Family photos · signed download URLs".
Next.js backend connects to these services. No direct Android-to-Supabase database connector.
Below backend, a dashed optional service box "Gemini AI (optional)" with "Generated rounds → validated config" and "Provider failure → fallback rounds". Dashed arrow Next.js game generation<->Gemini. Do not claim provider is verified working.

BOTTOM STRIP "GAME MODES" with exactly these eight readable names across two lines:
"Memory · Attention · Daily routine · Patterns"
"Identify Family · Word list: Delayed · Picture sequence: Forward · N-back: 1 back"

Footer concise: "HTTPS outside local development · production rate limiting · no medical diagnosis"
Legend: solid arrows "Implemented data flow", dashed arrows "Optional provider".
Do not add Hilt, Ktor, Retrofit, push notifications, direct cloud-triggered alarms, medical outcome guarantees, deployment success badges, or unavailable services. Favor correct relationships and readability over extra decoration.

## Targeted final refinement

Removed erroneous outbox-to-media and media-to-alarm connectors; retained Room-to-AlarmManager and AlarmManager-to-offline-alert relationships. Text, layout and other content preserved.

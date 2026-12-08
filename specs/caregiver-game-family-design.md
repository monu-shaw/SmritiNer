# Caregiver Game and Family Memory Modules

## Scope

Add caregiver-only management for dynamic cognitive game rounds and private family-photo multiple-choice cards under `/dashboard/patients/[id]`.

## Data flow

- Server-rendered route pages read `game_configs` and `family_cards` through the authenticated Supabase SSR client.
- Game generation is a server-only Route Handler. It validates the patient, domain, difficulty, cultural context, and adaptive flag, checks caregiver ownership through `patient_caregivers`, and never exposes `GEMINI_API_KEY` to the browser.
- The generator asks Gemini for a bounded JSON payload. If the key is missing, Gemini fails, or its response cannot be validated, a deterministic localized fallback is saved instead.
- Family uploads are handled by a server action. The action validates image MIME type and size, writes to the private `family-photos` bucket below the authenticated caregiver UUID, and stores the object path in `family_cards.image_url`.
- Family previews use short-lived signed URLs generated server-side. Database and Storage RLS remain the final authorization boundary.

## Security checkpoint

- Authentication: every page action and the game Route Handler require a non-anonymous Supabase user.
- Authorization: every patient-scoped read/write checks the caregiver's `patient_caregivers` link; the database RLS policies enforce the same boundary.
- Input: Zod validates UUIDs, enum values, text lengths, integer difficulty, distractor count, and upload size/type. The LLM response is parsed as JSON and validated before persistence.
- Output: the API returns only the saved config identifier and payload; no secret or raw provider response is returned. Images are served from signed URLs, not public bucket URLs.
- Uploads: only JPEG, PNG, and WebP images up to 5 MB are accepted, with generated names that do not include user-controlled path segments.
- Error handling: provider, validation, database, and storage failures return user-safe messages and are logged server-side without logging keys or image contents.

## Acceptance criteria

- Caregivers can generate, preview, regenerate, and delete one config per patient/domain.
- Auto difficulty uses the patient's `adaptive_parameters` value when available and otherwise starts at Easy.
- Caregivers can create, preview, edit, and delete family cards with exactly three distractors.
- `npm --prefix web run build` or the equivalent local Next build reports no TypeScript errors when Node/npm are available.

# Web runtime diagnostics — 2026-12-09

Scope: read-only investigation of reported runtime errors. This record contains no patient identifiers, pairing codes, API keys or environment values. No database migration, credential change, or Gemini model update was applied during these investigations.

## Android pairing returned 503

- Requests reached the Next.js pairing route, establishing that the Android-to-server network path worked for those requests.
- A local diagnostic request with a synthetic six-character code returned `application/problem+json` with status 503 and detail `The patient sync service is not configured.`
- At the time of inspection, the local environment contained public Supabase configuration but no server-only secret variable required by [admin.ts](../web/src/lib/supabase/admin.ts).
- Guidance: configure `SUPABASE_SECRET_KEY` or the supported legacy `SUPABASE_SERVICE_ROLE_KEY` on the web server and restart it. Do not put privileged keys in Android or `NEXT_PUBLIC_` variables.
- Current credential configuration and a successful real-patient pairing were not reverified. The historical missing-secret finding must not be treated as a statement about the current environment.

## Gemini game generation returned 404

- Reported log: provider failed with 404; `/api/games/generate` subsequently returned 201.
- [Generator route](../web/src/app/api/games/generate/route.ts) was inspected and called `gemini-2.0-flash`. Google's [retirement schedule](https://ai.google.dev/gemini-api/docs/deprecations) listed that model as shut down on June 1, 2026, with `gemini-3.6-flash` as its recommended replacement at inspection time.
- The route catches provider failure, generates bundled fallback content, and saves it; a 201 therefore does not prove AI generation succeeded.
- A configurable supported model and provider verification were recommended, not implemented. No billable generation request was issued for this diagnostic.

## Family-card saves failed

- [Save action](../web/src/app/dashboard/patients/[id]/family/actions.ts) writes `distractor_options` as an object containing `mode` and `options`.
- Read-only SQL against the connected database returned constraint `family_cards_distractor_options_check` with definition `CHECK ((jsonb_typeof(distractor_options) = 'array'::text))`.
- The [initial migration](../web/supabase/migrations/001_initial_schema.sql) defines the same array-only restriction. The object written by the form violates it. The action returns a normal server-action response with a failure message, so an HTTP 200 is not evidence that a card was saved.
- Guidance supplied in chat: transactionally replace the array-only constraint, convert legacy arrays to `{mode: "WHO_IS_THIS", options: <existing array>}`, change the default to the object shape, and validate object/mode/options structure. Existing cards/photos/RLS should be preserved; legacy arrays do not retain question mode, so they are interpreted as name questions.
- The migration SQL was guidance only. No migration file was created, no migration was applied by the agent, and post-migration saving has not been verified. Any user-applied changes need a fresh constraint check before further migration work.

## Remaining verification

- Confirm the current server configuration without printing credentials.
- Select and verify an accessible supported Gemini model; distinguish generated versus fallback content.
- Recheck the live family-card constraint, track any migration in version control, and verify saving/editing with a caregiver session.
- Re-run web build/tests after actual fixes. Historical web validation is in [web-validation.md](web-validation.md).

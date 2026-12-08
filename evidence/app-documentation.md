# Both-app documentation refresh

Date: 2026-12-09. Scope: Markdown documentation only; no app implementation, database or device data changes.

## Delivered

- Replaced outdated guides in [docs](../docs/README.md) with current Android/web setup, workflows, game catalog, architecture/sync, API and operations references.
- Added [coverage and validation](../docs/validation.md), distinguishing topic coverage from exhaustive function/KDoc/JSDoc coverage.
- Converted [Android README](../android/README.md) and [web README](../web/README.md) to short links to the canonical docs, removing conflicting old claims about missing sync, display-only reminders, schema version 1 and automatic game speech.
- Documentation explicitly states six-character alphanumeric codes, Room v4, SDK 36, actual BASE_URL fallback, current eight-game mode/latency transport, manual game TTS, retained patient-owned outbox, production Redis requirement and legacy history handling.
- Known family-card schema/payload mismatch, provider fallback/404 history, missing original assets directory, security limitations and incomplete manual/device checks remain documented, not reported fixed.
- No actual credentials, patient names or pairing codes are included. Environment variable names and synthetic request examples are documentation, not live requests.

## Validation

- Android task: `source android/dev-env.sh && gradle -p android assembleDebug testDebugUnitTest lintDebug` — BUILD SUCCESSFUL in 2s; 55 tasks, 54 up-to-date. Existing 24-test suite remains passing; no new runtime tests were added for Markdown edits.
- `npm --prefix web test` — 18 passed across four files.
- `npm --prefix web run typecheck` — passed, exit 0.
- Local documentation links, Bash syntax and JSON examples checked with a Node-based Markdown scanner; final counts recorded below. First pass identified the absent original assets folder and this not-yet-created evidence file; links were corrected and the record created before rechecking.
- Final scanner: 11 Markdown files, 107 local link targets, 9 Bash blocks and 1 JSON example; zero broken links or syntax/JSON errors.
- No production web rebuild, migration execution, dependency installation, server restart, ADB installation or synthetic patient gameplay was performed for this documentation-only task. Command examples requiring setup/device changes were syntax-checked, not executed blindly.

The code-documenter skill guided task-based Markdown organization, source-backed claims, canonical entry points and an explicit coverage/validation record. A nonblocking format question was offered; Markdown matches the existing repository guides.

## Challenge README follow-up

- Added the root README for the Build with Codex Challenge: first-person project rationale, SIH26003 context, two-app solution, eight-game catalog, architecture, concrete Codex contributions, lessons, setup and honest limitations.
- Problem-statement title is attributed to the IET DAVV SIH listing; no challenge eligibility, prize, endorsement or submission-status claims were added. Personal motivation is a draft based on project priorities, not a fabricated biography or patient interview.
- Coverage: all three requested narrative topics (problem choice, solution and Codex journey), plus setup/evidence links and remaining work. This is prose coverage, not API/function coverage.
- README check: 12 local links resolve; both Bash blocks pass bash -n. No runtime implementation changes, external writes or new clinical claims. Previous test counts are explicitly identified as recorded checks, not freshly executed tests for this prose edit.

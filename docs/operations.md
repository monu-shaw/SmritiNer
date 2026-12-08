# Operations, testing and troubleshooting

[Documentation home](README.md)

## Connect a development phone

Run the web development server after configuring its environment/schema:

```bash
npm --prefix web run dev -- -H 0.0.0.0 -p 3000
```

For a trusted LAN, build Android with the actual reachable host address. For USB loopback, use a separate terminal:

```bash
source android/dev-env.sh
adb devices -l
adb reverse tcp:3000 tcp:3000
gradle -p android -PBASE_URL=http://127.0.0.1:3000 assembleDebug
adb install -r android/app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -n com.sih26003.smriti/.MainActivity
```

If several devices exist, pass adb -s with the intended serial. Reverse forwarding must be restored after reconnecting. install -r preserves app data; do not uninstall/clear data as an automatic troubleshooting step because unsynced records may be lost.

The loopback override remains in that APK until rebuilt with another BASE_URL. Phone Chrome opening a page does not prove Android uses the same backend configuration.

## Deployment order

1. Back up/inspect the intended database. Apply only required reviewed migrations; never rerun initial schema against live data.
2. Verify game_sessions.game_mode/latency_ms and latest_patient_activity.game_mode, RLS and view security.
3. Configure production Supabase/Redis credentials, Auth redirects, HTTPS and redacted logging.
4. Build in an isolated environment, then start/deploy the updated backend with process supervision.
5. Install the matching Android build after the new API supports its fields. Old clients remain accepted with unspecified metadata.
6. Verify with an explicitly designated test patient, not a real patient's clinical/activity history.

A next start login HTTP 200 is insufficient: production patient APIs require Redis and may still return 503. Do not disable the production guard. For local testing use next dev with its existing development limiter, clearly distinguished from production hosting.

## Validation commands

From repository root:

```bash
source android/dev-env.sh
gradle -p android assembleDebug testDebugUnitTest lintDebug
npm --prefix web test
npm --prefix web run typecheck
```

Run the production web build separately from an active development output directory:

```bash
npm --prefix web run build
```

Latest recorded suite sizes are 24 Android JVM tests and 18 web tests. These may grow; prefer current test reports over a frozen count. VS Code tasks provide Android build/test/lint, web test/build and LAN serving entries in [tasks.json](../.vscode/tasks.json).

Reports: [Android tests](../android/app/build/reports/tests/testDebugUnitTest/index.html), [lint](../android/app/build/reports/lint-results-debug.html). These are rebuildable outputs, not permanent evidence.

[SQL check script](../web/scripts/check-game-telemetry-migration.mjs) verifies the additive telemetry migration against isolated PGlite; it requires a separately installed PGlite module entry path. This does not substitute for checking actual hosted policies/accounts.

## Test-patient acceptance checklist

- Pair the designated code and verify profile ownership before answering.
- Play one scored response in each of eight games; compare Room/outbox and backend game_mode, played level and recorded latency.
- Confirm eight separate dashboard cards/histories; keep legacy Memory data separate.
- Disconnect connectivity, score again, confirm a local queued write, reconnect and verify eventual upload.
- Repeat the same upload/idempotency key and confirm no duplicate game record.
- Verify logout preserves old ownership and never uploads under the next patient.
- Verify first launch, each new question and feedback stay silent; only Listen triggers game TTS.
- Check alarms on unlocked/locked screen, denied permissions, snooze, reboot and Doze.
- Check screen sizes, large text and assistive technology.

Do not log codes/secrets or include unredacted family photos in evidence. Device permissions and manual steps should be observed, not marked passing based only on successful compilation.

## Troubleshooting

| Symptom | Check |
| --- | --- |
| Patient API 503 | Distinguish missing server key from missing/unavailable production Redis using sanitized error detail |
| Backend unreachable | Host IP, LAN/USB reverse, binding/port, firewall and APK BASE_URL; WorkManager connectivity alone is insufficient |
| Missing column / query failure | Apply telemetry migration before new dashboard queries; inspect schema rather than resetting data |
| Family card save fails | Initial array-only distractor_options constraint conflicts with form's object payload; review schema compatibility and Storage permissions |
| Gemini 404 but generation 201 | Fallback can save successfully; inspect generatedBy/source; current hard-coded provider model needs separate remediation |
| Old Memory scores mixed | Missing historical IDs cannot reliably be recovered; retain legacy grouping |
| No game voice | Install offline TTS voice; speech only starts after tapping Listen |
| Delayed/no alarm | Exact/notification/full-screen/channel permissions, device clock/time-zone and OEM battery/autostart restrictions |
| ADB unauthorized | Accept USB debugging on the unlocked owned device; never send PIN/password in chat |
| Automated taps denied | Device rejected input injection; allow USB input control if appropriate or test manually, never bypass the lock |
| CLI layout instrumentation fails | Record the tooling limitation; inspect via permitted alternatives/manual testing without claiming UI success |
| next build lock | Check for another running build; wait/coordinate rather than killing unrelated processes or deleting locks blindly |

## Known verification limits

[Evidence index](../evidence/README.md) records partial phone testing. A confirmed test-patient analytics read succeeded, but automated taps were rejected by the phone and no complete eight-game journey was performed. Manual game TTS audio and locked-screen alarm reliability are not certified. No cloud deployment/CI or multi-account end-to-end security certification is recorded.


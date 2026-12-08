# Phone and Local Dashboard Test

Updated: 2026-12-08

## Outcome

- Local Next.js dashboard is running at `http://localhost:3000`; the login route responds successfully and `.env.local` is loaded without printing its values.
- Android CLI and local SDK tools are installed. The requested ADB binary sees the connected physical phone as `device`.
- `adb reverse tcp:3000 tcp:3000` is active; on the phone, `http://127.0.0.1:3000/login` reaches the host's local server.
- No APK was produced: the latest `gradle -p android assembleDebug` retry waited 1m48s, then Gradle 9.6.1 failed to resolve the published AGP 9.5.0 plugin. Direct HTTPS checks confirmed the plugin artifacts exist; Java/Gradle dependency access is the blocker.

## Environment evidence

- Source `android/dev-env.sh` to select the project-local JDK, Gradle, SDK, Android CLI, and the user-specified ADB path.
- `adb devices -l` — `CIXWO7TGX87P5TKV device`.
- `adb reverse tcp:3000 tcp:3000` — active (`UsbFfs tcp:3000 tcp:3000`).
- `gradle -p android assembleDebug` — failed at AGP plugin resolution; no APK exists under `android/app/build/outputs/apk`.
- `cd web && npm test` — 5/5 passed; `npm run typecheck` — passed. Next.js is running at `http://localhost:3000`.
- Supabase sign-in and live database access have not been validated.

## Pending test steps

1. Restore Java/Gradle outbound access to Google Maven and Maven Central, then rerun `gradle -p android assembleDebug`.
2. Install the resulting debug APK with `adb install -r android/app/build/outputs/apk/debug/app-debug.apk`.
3. Launch it and exercise the offline patient screens and Room persistence.
4. Complete the Android sync client/auth and WorkManager integration before testing phone-to-server sync; port forwarding is already set up.
5. Apply the Supabase migration and validate caregiver login, API access, and database permissions.

# Android CLI Environment Setup

Updated: 2026-12-08 (Asia/Kolkata)

## Host

- OS: Ubuntu 24.04.4 LTS (Noble), Linux 6.17.0-14-generic
- Architecture: x86_64
- Android SDK root: `/home/monu/Downloads/SmritiNER/.tools/android-sdk` (project-local)
- Java: OpenJDK 21.0.13.1, unpacked under `.tools/jdk21` because system package installation is blocked in this session.
- Gradle: 9.6.1, project-local under `.tools/gradle-9.6.1` (SHA-256 verified against Gradle's published checksum).
- Android command-line tools: 24.0, installed with Android CLI; sdkmanager delegates to Android CLI in this release.
- Android CLI: 1.1.17123800, launched via the workspace wrapper in `.tools/android-cli-bin/android` and isolated under `.tools/android-cli-home`.

## Verification

| Tool/package | Result | Path / details |
| --- | --- | --- |
| `java` | INSTALLED | OpenJDK 21.0.13.1 — `.tools/jdk21/usr/lib/jvm/java-21-openjdk-amd64/bin/java` |
| `javac` | INSTALLED | 21.0.13.1 — same JDK `bin/` directory |
| `git` | INSTALLED | `/usr/bin/git` |
| `curl` | PRESENT, unusable | `/snap/bin/curl`; snap confinement reports missing permissions |
| `unzip` / `tar` | INSTALLED | `/usr/bin/unzip`, `/usr/bin/tar` |
| Gradle | INSTALLED | 9.6.1 — `.tools/gradle-9.6.1/bin/gradle`; minimum required by AGP 9.5.0 |
| `sdkmanager` | INSTALLED | 1.1.17123800 (Android CLI compatibility frontend); installed command-line-tools package is 24.0 |
| `adb` | INSTALLED | 1.0.41, Android Debug Bridge 37.0.3 — user-requested `/home/monu/Downloads/platform-tools-latest-linux/platform-tools/adb` |
| `fastboot` | INSTALLED | 37.0.3-16887417 — same user-requested platform-tools directory |
| `aapt2` | INSTALLED | Android Asset Packaging Tool 2.20-13193326 — `.tools/android-sdk/build-tools/36.0.0/aapt2` |
| Android platform 36 | INSTALLED | API 36, revision 2 |
| Android platform 37 | INSTALLED | API 37.2, revision 2; matches this app's `compileSdk = 37`; registered by Android CLI at `platforms/android-37.2` |
| Build tools 36.0.0 | INSTALLED | `.tools/android-sdk/build-tools/36.0.0` |
| Build tools 37.0.0 | INSTALLED | `.tools/android-sdk/build-tools/37.0.0` |
| Emulator | MISSING | No emulator package/device configured |

SDK package archives initially fetched from Google's official repository had their repository-provided checksums verified before extraction. The Android CLI then registered API 37.2 and updated command-line tools to 24.0. `yes | sdkmanager --licenses` was run. Use `android sdk list --all` to inspect the installed and available packages.

## Build and device status

- `gradle -p android assembleDebug` was attempted three times, including a latest retry that waited 1m48s. Gradle 9.6.1 could not resolve the declared Android Gradle Plugin `com.android.application:9.5.0`; direct HTTPS checks confirmed both its marker and plugin POM exist at Google Maven, so the Java/Gradle dependency-fetch path remains blocked. No Android APK was produced.
- The requested ADB binary at `/home/monu/Downloads/platform-tools-latest-linux/platform-tools/adb` now detects the connected physical device (`device`, USB). `adb reverse tcp:3000 tcp:3000` is active for this device.
- To enable USB debugging on another phone: Settings → About phone → tap Build number seven times; then Settings → Developer options → USB debugging. Run `adb devices -l` to check its status.
- For wireless debugging, show **Wireless debugging** on the phone, then run `/home/monu/Downloads/platform-tools-latest-linux/platform-tools/adb pair <phone-ip>:<pairing-port>` and enter the pairing code shown on the phone. Then run `/home/monu/Downloads/platform-tools-latest-linux/platform-tools/adb connect <phone-ip>:<debug-port>`.

## Project-local setup

The workspace system profile was not modified. From the repository root, load the local environment with:

```bash
source ./android/dev-env.sh
gradle -p android assembleDebug
```

This exports `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT`, `GRADLE_USER_HOME`, and PATH entries. The user-requested ADB directory is placed before the SDK's own `platform-tools` on PATH. The `android` wrapper uses Android CLI 1.1.17123800 with a project-local CLI home. `android/local.properties` points Gradle at the project-local SDK. `.tools/` and `android/local.properties` are ignored by Git.

The caregiver app's Supabase credentials remain in `web/.env.local`; this evidence intentionally does not include secret values. npm 12.2.3 was installed under `.tools/npm`, and the web dependencies are installed under `web/node_modules`. The Next.js 16.4.6 development server is running at `http://localhost:3000`; the root redirects to `/login`, which returned HTTP 200, and Next.js reported loading `.env.local`. Android emulators reach the host via `http://10.0.2.2:3000`; the connected USB phone can use `http://127.0.0.1:3000` through the active ADB reverse mapping.

## References

- [Android Gradle Plugin 9.5.0 compatibility](https://developer.android.com/build/releases/agp-9-5-0-release-notes?hl=en): minimum Gradle 9.6.0, Build Tools 36.0.0, JDK 17, maximum API 37.
- [Android Studio / command-line tools](https://developer.android.com/studio/)
- [Gradle 9.6.1 published checksums](https://gradle.org/release-checksums/)

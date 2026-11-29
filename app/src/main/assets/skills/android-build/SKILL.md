---
name: android-build
description: Build, install, or launch failed. Gradle, pm, then read the failure.
category: android
---

# Android build

Read the Gradle / pm error. Fix that error. Do not clean the universe first.

## When to use
- assembleDebug / install failed
- "could not find", SDK, manifest, R8, duplicate class

## When not to use
- The APK built and the app crashed (android-crash)

## Procedure
1. Find the wrapper (`search_files` `gradlew*`). Check: path.
2. `shell` `./gradlew :app:assembleDebug` (or the module that failed) from the project root. Check: the first real error, not the 200-line tail only.
3. `read_file` the cited file. Fix with `edit_file`.
4. Re-run the same Gradle task. Check: SUCCESS.
5. Install only if the user asked. Resolve the intended target from the user's explicit request and existing workspace/device configuration before asking for a serial.
   - For installation on the Android device hosting AndroidHarness, check `env_status` and use the existing authorized local `pm install -r <apk>` route when available. ADB serial is not required for this route. Preserve all shell policy and permission checks.
   - For an explicitly authorized external ADB target, check whether ADB is available and inspect `adb devices -l`. Match the connected, authorized device to the configured target; never assume a single connected device is the intended target. Do not pair, enroll, authorize or select a different device automatically.
   - If the intended target cannot be verified, distinguish missing transport, unauthorized/offline device, and ambiguous identity. Ask a targeted question only when existing configuration and discovery cannot resolve the blocker. Do not fabricate a serial or use a node alias as a serial.
6. Verify installation on the same authorized target using the package manager and the expected application ID. Record the actual build result, target, install result and package verification separately. Do not report deployment success from a build, notification or command dispatch alone.

## Pitfalls
- `gradlew` needs the Linux prefix (or host JDK). If 126/127, `env_status` then stop.
- Do not `--offline` unless the error is clearly network.

## Verification
The same assemble command succeeds.

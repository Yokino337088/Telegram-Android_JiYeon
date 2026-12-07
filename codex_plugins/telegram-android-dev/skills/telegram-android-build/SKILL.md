---
name: telegram-android-build
description: Configure, build, and troubleshoot APKs in the JiYeon Telegram Android fork. Use for Windows or Linux Gradle builds, SDK and NDK setup, pinned submodules, app variants, APK signing checks, and the repository's GitHub Actions workflow.
---

# Build Telegram Android

Open the repository root. Check `settings.gradle`, `.gitmodules`, the Gradle wrapper properties, module Gradle files, and `.github/workflows/android-apk.yml` for the current configuration. The initial working toolchain was JDK 17, Android SDK 36, Build Tools 36.0.0, CMake 3.22.1, NDK 27.2.12479018 for Telegram, and NDK 28.2.13676358 for the included Media3 build.

- Use `git submodule status --recursive` to check pinned revisions. Initialize missing build dependencies with `git submodule update --init --recursive --depth 1`. `TMessagesProj_Modules/media` is an included build and needs its pinned checkout even if only one app module is selected. The two nested `test262` checkouts are optional for APK builds.
- Use Android Studio or the Gradle Wrapper. On Windows, this fork ships the shell script and wrapper JAR. From PowerShell, build a debug APK for an ARM64 phone with:

  ```powershell
  java -classpath 'gradle/wrapper/gradle-wrapper.jar' org.gradle.wrapper.GradleWrapperMain :TMessagesProj_App:assembleAfatDebug '-Pandroid.injected.build.abi=arm64-v8a' '-Pandroid.injected.testOnly=false'
  ```

- From Linux or Git Bash, use `./gradlew :TMessagesProj_App:assembleAfatDebug -Pandroid.injected.build.abi=arm64-v8a -Pandroid.injected.testOnly=false`. Use `x86_64` for an x86-64 emulator and omit the ABI option for a full build. Keep `-Pandroid.injected.testOnly=false` for APKs intended for ordinary installation. For the `.web` app, check the `TMessagesProj_AppStandalone` variant in the current Gradle files.
- Resolve the built APK from Gradle's `output-metadata.json`. In the current single-ABI CI build the artifact is `TMessagesProj_App/build/intermediates/apk/afat/debug/app.apk`. Verify it with `apksigner verify`, check application ID and version with `aapt2 dump badging`, and confirm the intended `lib/<abi>/libtmessages.49.so` entry.
- The workflow runs on `master` pushes and supports manual dispatch. Use `gh run view <run-id>` for status and `gh run view <run-id> --log-failed` for failed jobs. Trace the earliest actionable Gradle, CMake, or signing error. Confirm the actual artifact exists before reporting a successful delivery.
- Read the installed `r8-analyzer` skill when investigating minified builds or keep rules. Compare cold and warm timings separately when diagnosing a slow build. Keep machine-specific SDK paths in ignored `local.properties` and credentials in their authorized configuration.

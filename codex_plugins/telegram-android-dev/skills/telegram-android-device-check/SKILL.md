---
name: telegram-android-device-check
description: Verify Telegram Android changes on an authorized device or emulator, including APK identity, install and launch, reproducible UI and account scenarios, and scoped logcat evidence. Use for runtime acceptance checks or for reproducing a Telegram Android bug.
---

# Verify Telegram on a device

1. State the expected behavior and select the variant. Find the actual APK from the build output and check its application ID and native ABI. The stock `afatDebug` package in this fork is `org.telegram.messenger.beta`; use APK metadata if branding or package configuration has changed.
2. Use the installed `android-cli` skill for supported Android CLI commands, or `adb devices -l` to discover devices. Use a selected device serial for all commands. Check `adb -s SERIAL shell getprop ro.product.cpu.abilist` before installing a single-ABI APK.
3. For a requested runtime check, install with `adb -s SERIAL install -r APK`. Add `-t` when the APK manifest marks the build as `android:testOnly` and the target is a test device. On a signature mismatch, report the existing app and signing conflict before any uninstall or data reset. Resolve the launcher with `adb -s SERIAL shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER PACKAGE`, then launch the resolved component and observe it.
4. Reach the feature through normal entry points. Use the requested or test account and check the visible state and the specific action. For chats, sending messages and making other remote account changes require authorization for the test target. Treat existing device contents as user data.
5. Collect bounded logs for the target process and relevant timestamps. Capture screens when they add evidence, avoiding unrelated private conversations or notifications. Use `anr-audit-and-fix` for ANR stacks, `android-profiler` for traces, and `testing-setup` when designing a repeatable test harness. Report the device, variant, observed result, and any steps blocked by device state or sign-in.

---
name: android-viewsystem-foundations
description: Work with classic Android Views, XML layouts, RecyclerView, ViewBinding, and AndroidX Fragment view lifecycles. Use this skill for Android framework UI work. For Telegram custom Java Views and BaseFragment screens, start with telegram-android-development.
license: MIT. See ../../LICENSE-MIT-android-agent-skills.txt.
metadata:
  upstream: https://github.com/krutikJain/android-agent-skills/tree/c5bf6731b8441019418784484cca1578413e6ad3/skills/android-viewsystem-foundations
---

# Android View system

1. Identify the owning Activity, AndroidX Fragment, custom View, or adapter. Read the actual layout or constructor. Inspect existing window insets, navigation ownership, binding lifetime, and resource variants.
2. Use the project's current rendering and lifecycle patterns. Scope bindings to the AndroidX Fragment's view lifecycle where those bindings exist. Keep RecyclerView data and item identity consistent across updates, recycling, and adapter callbacks.
3. Check the affected layout or lifecycle transition. Relevant cases can include rotation or recreation, keyboard and system insets, long localized strings, RTL, font scaling, accessibility focus, and scrolling. For custom Telegram screens, follow `BaseFragment` and the nearby custom Views.
4. Run the repository's existing target for the changed screen and report the conditions actually exercised. Use `telegram-android-device-check` for a device repro in this fork.

[Android Fragments](https://developer.android.com/guide/fragments) · [View binding](https://developer.android.com/topic/libraries/view-binding) · [ConstraintLayout](https://developer.android.com/training/constraint-layout)

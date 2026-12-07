---
name: telegram-android-development
description: Locate and modify Telegram for Android client features in this fork, including chat and dialog screens, Java Views, themes, localization, per-account message state, and app branding. Use for source navigation or product changes in the Telegram Android client.
---

# Develop the Telegram Android client

Locate the repository root by checking for `settings.gradle` and `TMessagesProj/src/main/java/org/telegram`. Read applicable project instructions and inspect the current branch and working tree before edits.

| Task | Start in `TMessagesProj/src/main/` |
| --- | --- |
| Main navigation, chat list, chat screen, settings | `java/org/telegram/ui/LaunchActivity.java`, `DialogsActivity.java`, `ChatActivity.java`, and the closest existing screen |
| Reusable Views, themed colors, layout | `java/org/telegram/ui/Cells/`, `Components/`, `ActionBar/BaseFragment.java`, and `ActionBar/Theme.java` |
| Message, account, and notification state | `java/org/telegram/messenger/` and the screen's existing controller and `NotificationCenter` observers |
| Storage and protocol boundaries | `java/org/telegram/messenger/MessagesStorage.java`, `java/org/telegram/SQLite/`, and `java/org/telegram/tgnet/` |
| User-visible strings, drawables, and launcher assets | `res/values/strings.xml`, localized `res/values-*`, `res/drawable*`, and `res/mipmap*` |

1. Trace the normal entry point and its state owner. For UI changes, follow the existing `BaseFragment`, custom Java View, `LocaleController`, and `Theme` conventions. For Android framework XML or ViewBinding code, use `android-viewsystem-foundations` as a companion.
2. Keep account IDs, observers, storage and controller queues, and UI-thread handoffs consistent with existing callers. Use the account associated with the screen or action. Pair observer registration with removal when the lifecycle requires it.
3. For branding, trace the effective merged manifest, resources, root `APP_PACKAGE`, application ID suffixes, and matching Firebase client entries for the selected variant. Keep release signing and API credentials in the project's existing local or CI configuration.
4. For display changes, check the affected screen in the relevant theme, locale, and navigation state. Use `telegram-android-build` for APK checks and `telegram-android-device-check` for device evidence. Treat compilation and observed runtime behavior as separate results.

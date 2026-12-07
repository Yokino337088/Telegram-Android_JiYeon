# Telegram Android 开发插件

用于 JiYeon fork 的 Codex 插件。覆盖 Java View、消息与账号状态、Gradle 构建、GitHub Actions 出包、真机验证、性能排查和 Android 端防御性审查。

## 在 Codex 中使用

从仓库根目录运行以下命令，或在 Codex 插件目录选择 **JiYeon Android** 并安装 **Telegram Android 开发**。

```text
codex plugin marketplace add .
codex plugin add telegram-android-dev@jiyeon-android
codex plugin list --marketplace jiyeon-android
```

安装后开启一个新会话。可以让 Codex 按任务选择技能，也可以显式调用 `$telegram-android-development`、`$telegram-android-build` 或 `$telegram-android-device-check`。

## 技能

| 技能 | 用途 |
| --- | --- |
| `telegram-android-development` | Telegram 源码导航、Java View、主题、本地化、消息与账号状态 |
| `telegram-android-build` | Windows 和 Linux 构建、Gradle 变体、子模块、APK 验证、GitHub Actions |
| `telegram-android-device-check` | APK 安装、启动、真机或模拟器回归、日志取证 |
| `android-viewsystem-foundations` | XML、AndroidX Fragment、ViewBinding 和 RecyclerView |
| `android-cli` | Android CLI、设备和模拟器、安装包检查 |
| `testing-setup` | 单元测试、UI 测试、截图测试和测试设施 |
| `anr-audit-and-fix`、`android-profiler` | ANR、Perfetto、CPU 和内存诊断 |
| `r8-analyzer` | R8 保留规则和包体排查 |
| `android-intent-security`、`android-jni-security`、`android-permissions-security` | Android Intent、JNI、权限和组件的防御性审查 |

## 上游来源

- 8 个 Google 官方技能按提交 `34c494c3338b336e14c8b7af7f64da7c119a7884` 原样收录，并保留各技能的参考资料与脚本。 [Android Skills](https://github.com/android/skills/tree/34c494c3338b336e14c8b7af7f64da7c119a7884) · [Apache 2.0](LICENSE.txt)
- `android-viewsystem-foundations` 基于 `krutikJain/android-agent-skills` 的 MIT 版本适配，示例替换为本项目的 UI 和验证入口。 [上游 View 技能](https://github.com/krutikJain/android-agent-skills/tree/c5bf6731b8441019418784484cca1578413e6ad3/skills/android-viewsystem-foundations) · [MIT 许可](LICENSE-MIT-android-agent-skills.txt)
- 三个 `telegram-android-*` 技能依据本仓库的源码、工具链和实际构建结果编写。

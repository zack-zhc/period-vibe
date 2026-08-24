# AGENTS.md

## 版本号定义

应用版本号采用 `xx.xx.xx` 三段式格式：`major.minor.bugfix`。

| 位 | 含义 | 何时递增 |
|---|---|---|
| 第一位（major） | 主版本 | 破坏性更新：不向后兼容的改动，如数据格式/数据库结构不兼容、移除既有功能、需要用户重置数据 |
| 第二位（minor） | 次版本 | 功能变化：新增功能、行为变化、依赖/库升级 |
| 第三位（bugfix） | 修订版本 | Bug 修复、性能优化、文案/样式修正等不改变行为的改动 |

### 规则

- 递增高一位时，低位归零（例如：`1.2.5` → `2.0.0`；`1.2.5` → `1.3.0`）。
- **修改代码或功能时不要顺带更新版本号**，仅在用户明确要求更新版本号时才更新 `app/build.gradle.kts` 中的 `versionName`。
- `versionCode` 单调递增（每次发布 +1，不随 major/minor 归零）。

## 构建与验证

改完代码后**只需验证编译**，不要跑完整打包：

```bash
# 验证代码可编译（最快，日常改代码后必跑）
./gradlew :app:compileDebugKotlin --console=plain

# 涉及导航/状态/数据逻辑改动时，补充单元测试
./gradlew :app:testDebugUnitTest --console=plain

# 仅发布/提交前做一次完整打包验证（耗时，日常不用）
./gradlew :app:assembleDebug
```

### 执行预期（避免误判为卡死）

- Gradle 单次执行通常需要 **1~2 分钟**（配置阶段 + KSP 注解处理 + Kotlin 编译），期间可能长时间无输出，**属正常现象，不要中断**。
- 命令以 `BUILD SUCCESSFUL` 或 `BUILD FAILED` 结尾即为完成；工具返回前 agent 不会输出内容，这是执行中而非出错。
- 执行前应告知用户"正在执行编译验证，预计 1~2 分钟"。
- **批量修改代码后只跑一次验证**，避免多次启动 Gradle（每次都有固定开销）。

### 选择原则

- 仅 UI/文案改动：只跑 `compileDebugKotlin`。
- 导航/状态/数据/仓库逻辑改动：`compileDebugKotlin` + `testDebugUnitTest`。
- 需要产出 APK（发布/装机测试）：才跑 `assembleDebug`。

## 适配系统亮色/暗色切换

当主题设置为「跟随系统」时，app 需要在系统切换亮色/暗色模式后实时跟随。本项目的 `configChanges="uiMode"` 声明使问题复杂化，以下是踩坑经验。

### 根因

`AndroidManifest.xml` 中 MainActivity 声明了 `android:configChanges="uiMode|..."`，导致系统切换主题时 Activity **不会被销毁重建**。这带来两个问题：

1. **`resources.configuration` 不更新** — configChanges 阻止了 Activity 重建，资源配置也跟着冻结，`resources.configuration.uiMode` 始终是旧值。
2. **`onConfigurationChanged` 在 app 后台时不触发** — 系统主题切换通常发生在 app 退到后台后（用户去系统设置切换），此时 Activity 不可见，系统不派发配置变更给后台 Activity。

因此以下方案**均不可靠**：
- `isSystemInDarkTheme()` / `LocalConfiguration.current` — 依赖 `resources.configuration`，configChanges 下不更新。
- 仅重写 `onConfigurationChanged` — 后台切换时不触发。
- 仅在 `onResume` 读 `resources.configuration` — 配置冻结，读到的还是旧值。

### 正确方案：UiModeManager

使用 `UiModeManager.nightMode` 查询真实系统暗色状态。`UiModeManager` 是系统级服务，无论 app 前后台、无论 configChanges 如何声明，都能返回当前真实的系统暗色模式。

```kotlin
// Activity 级可观察状态，组合中读取以注册重组依赖
private val systemNightMode = mutableStateOf(false)

private fun refreshSystemNightMode() {
    val uiModeManager = getSystemService(UiModeManager::class.java)
    systemNightMode.value = uiModeManager?.nightMode == UiModeManager.MODE_NIGHT_YES
}

// 三个生命周期回调中调用刷新，覆盖所有场景：
override fun attachBaseContext(newBase: Context) {
    super.attachBaseContext(...)  // 先 attach，否则 getResources() NPE
    refreshSystemNightMode()      // 冷启动初始化
}

override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    refreshSystemNightMode()      // app 前台时系统切换主题
}

override fun onResume() {
    super.onResume()
    refreshSystemNightMode()      // app 从后台回到前台（系统主题在后台变化后）
}
```

组合中读取 `systemNightMode.value` 派生 `darkTheme`：

```kotlin
val systemInDark = systemNightMode.value
val darkTheme = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> systemInDark
    ThemeMode.DYNAMIC -> systemInDark
}
```

### 注意事项

- **不要在属性初始化时读 `resources`** — Activity 构造时 base context 尚未 attach，`getResources()` 返回 null 导致 NPE。初值用 `mutableStateOf(false)`，在 `attachBaseContext` 中赋值。
- **三个回调缺一不可** — `attachBaseContext` 覆盖冷启动，`onConfigurationChanged` 覆盖前台切换，`onResume` 覆盖后台切换回前台。
- **验证方法** — 用 `adb shell "cmd uimode night yes/no"` 切换系统主题，配合 `adb logcat` 和 `adb shell screencap` 截图对比 MD5 确认视觉变化。注意模拟器多显示器时需用 `screencap -d <displayId>` 指定正确的显示器。

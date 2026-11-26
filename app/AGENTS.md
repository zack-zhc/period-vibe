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

- 增量编译（只改了几个文件）通常 **5~20 秒**；Gradle 守护进程冷启动、或改了构建脚本/依赖时 **1~2 分钟**，期间可能长时间无输出，**属正常现象，不要中断**。
- 命令以 `BUILD SUCCESSFUL` 或 `BUILD FAILED` 结尾即为完成；工具返回前 agent 不会输出内容，这是执行中而非出错。
- 执行前应告知用户"正在执行编译验证，预计几十秒"（冷启动或改构建脚本时说明需要 1~2 分钟）。
- **批量修改代码后只跑一次验证**，避免多次启动 Gradle（每次都有固定开销）。

### 选择原则

- 仅 UI/文案改动：只跑 `compileDebugKotlin`。
- 导航/状态/数据/仓库逻辑改动：`compileDebugKotlin` + `testDebugUnitTest`。
- 需要产出 APK（发布/装机测试）：才跑 `assembleDebug`。

### 看 UI 效果（不要为看效果跑 assembleDebug）

- 页面视觉/布局微调：在 Android Studio 里用 **Live Edit**（只改 composable 函数体）或 **Compose Preview** 查看，主要页面都有 `@Preview`。
- 逻辑方法体改动：**Apply Code Changes**。
- 新增 composable/方法、改签名、Hilt/Room/资源/Manifest 等结构改动才需要 Run。


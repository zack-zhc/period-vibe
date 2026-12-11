# AGENTS.md

## 文档

改动前先读仓库根目录的文档，它们是项目约定的唯一出处：

- [UI 规范](../docs/ui-guide.md)：设计语言、色彩/字体/形状/间距、动效、自适应、组件、无障碍、文案
- [架构文档](../docs/architecture.md)：分层、数据流、数据模型、预测、导航、后台任务、导入导出、安全、测试架构
- [代码规范](../docs/code-guide.md)：命名、Compose 规则、状态约定、注释规范、测试、构建、版本号、评审清单

## 版本号定义

应用版本号采用 `MAJOR.MINOR.PATCH` 三段式格式（SemVer 2.0.0 术语，第三位中文称"修订版"，不是 bugfix）。

| 位 | 含义 | 何时递增 |
|---|---|---|
| 第一位（MAJOR） | 主版本 | 破坏性更新：不向后兼容的改动，如数据格式/数据库结构不兼容、移除既有功能、需要用户重置数据 |
| 第二位（MINOR） | 次版本 | 功能变化：新增功能、用户可感知的行为变化 |
| 第三位（PATCH） | 修订版本 | Bug 修复、性能优化、文案/样式修正、内部重构、依赖/插件升级等不改变行为的改动 |

### 规则

- 递增高一位时，低位归零（例如：`1.2.5` → `2.0.0`；`1.2.5` → `1.3.0`）。
- 不要因为"升级了依赖/插件"就升 MINOR：用户无感知的内部升级归 PATCH 或不升版本；只有带来用户可感知行为/视觉变化时才归 MINOR。
- **修改代码或功能时不要顺带更新版本号**，仅在用户明确要求更新版本号时才更新 `app/build.gradle.kts` 中的 `versionName`。
- `versionCode` 单调递增（每次发布 +1，不随 MAJOR/MINOR 归零）。
- `versionCode` 只增不减、永不复用：即使 `versionName` 回退，或 Play 上某次发布被中止/拒绝，重新上传也只能用更大的值（Google Play 上限 2100000000）。
- `versionName` 与 `versionCode` 必须在同一个 release 提交里一起改，不允许只改其中一个。

## 代码注释

- **不要写注释。** 这是硬规则，不是偏好：注释会随代码变化而过期，代码本身应自解释。
- 只在两种情况下保留注释：`//noinspection` 这类机器指令；以及确属"代码无法表达、文档也不便承载"的平台/第三方 workaround（极少数，需在 PR 说明理由）。
- 不要写复述代码、解释字段/函数名、迁移考古（"以前/现在"）、§ 编号引用、"修改时间/作者/版本"这类注释。
- 设计决策、约定、易踩的坑写进 `docs/`，不写进代码。完整规则见[注释规范](../docs/code-guide.md#注释规范)。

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

- 仅 UI/文案改动：只跑 `compileDebugKotlin`；改了交互/布局且手边有测试机时，加跑相关 `connectedDebugAndroidTest`。
- 导航/状态/数据/仓库逻辑改动：`compileDebugKotlin` + `testDebugUnitTest`。
- 需要产出 APK（发布/装机测试）：才跑 `assembleDebug`。

## UI 自动化测试

`app/src/androidTest` 下是 Compose Test + Hilt 的 UI 测试（内存 Room、固定 zh-CN、自动预授权通知、关闭系统动效）。**测试会驱动真实 App；`connectedAndroidTest` 跑完会卸载 App 并清空数据，只能指向专用测试机/模拟器。**

```bash
# 全量 UI 测试（需要已连接的模拟器/真机；增量约 1 分钟）
./gradlew :app:connectedDebugAndroidTest --console=plain

# 只跑一个测试类（迭代时用，最快）
./gradlew :app:connectedDebugAndroidTest --console=plain \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.periodvibe.ui.HomeCtaTest

# 只跑一个方法
./gradlew :app:connectedDebugAndroidTest --console=plain \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.periodvibe.ui.HomeCtaTest#editTodayCtaOpensRecordSheet
```

- 基类：`ui/HiltUiTestBase`（规则顺序 Hilt → 测试环境 → 数据种子 → Activity）；种数据用 `seedDefaultSettings` / `seedActiveCycle` / `seedCompletedCycle(s)`。
- 数据核心用例：`RecordCreateTest`、`RecordEditTest`、`PeriodEndTest`、`PeriodBackfillTest`、`PeriodEditDatesTest`、`PeriodDeleteTest`、`HistorySwipeDeleteTest`、`HistoryCycleSwipeDeleteTest`、`HistoryAutoSelectTest`、`StatisticsDataTest`、`StatisticsEmptyTest`；DAO 约束/级联见 `test/RoomDataCrudTest`。
- 选择器优先用中文文案/`contentDescription`；改 UI 文案时同步改测试。
- 报告：`app/build/reports/androidTests/connected/debug/index.html`。

### 看 UI 效果（不要为看效果跑 assembleDebug）

- 页面视觉/布局微调：在 Android Studio 里用 **Live Edit**（只改 composable 函数体）或 **Compose Preview** 查看，主要页面都有 `@Preview`。
- 逻辑方法体改动：**Apply Code Changes**。
- 新增 composable/方法、改签名、Hilt/Room/资源/Manifest 等结构改动才需要 Run。


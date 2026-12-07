# Period Vibe UI 自动化测试可行性研究

> 研究日期：2026-12-02
> 结论先行：**可行，且已在本机端到端验证过**。不是"IDE 自己乱点"，而是"把人类测试动作写成可重复执行的 UI 测试，由 Gradle / 测试代码 / 脚本代替你点击"，agent 负责编写与执行。本项目在不动产品代码的前提下就能做黑盒验证；要做稳定的回归门禁，需要少量测试侧改造（升级 androidTest 依赖、加 Hilt 测试入口、可选加 testTag）。
> 本文只做可行性研究，**没有改动产品代码**。验证用的临时测试文件与临时 AVD 已删除，真机数据见"测试环境副作用"。

---

## 1. 结论摘要

| 问题 | 回答 |
|---|---|
| 能不能让 agent / IDE 自动点击按钮、新增/删除数据、滑动列表、确认弹窗？ | **能**。已在模拟器上用 adb + UI Automator 完整走通"引导页 → 初始设置 → 记一条经期（flow/症状/心情）"，并读到 Room 数据库确认写入正确。 |
| 能不能在逻辑上确认结果，而不只是"看起来对"？ | **能**。两种方式已验证/可行：① 测试代码直接查 Room DAO（推荐，需要 Hilt 测试改造）；② debug 包用 `run-as` 拉数据库核对（本次已实测）。 |
| 能不能让 IDE 自动执行？ | Android Studio 本身不会自主测试；**执行者应是 Gradle 测试任务或命令行脚本**。agent 可以直接跑 `connectedDebugAndroidTest`；也可用 Google 2026 年推出的 `android` CLI（`layout`/`screen`/`input`）做探索式操作。 |
| 现有代码能不能直接跑 Compose UI 测试？ | 能跑通，但有**一个必须修的版本坑**：现有 `espresso-core:3.5.1` 在 API 37 模拟器上必崩；升级到 `espresso-core:3.7.0` / `androidx.test:runner:1.7.0` 后 API 37 全部通过（实测）。 |
| 值不值得做？ | 值得。每次改动后 1.5~3 分钟即可把核心流程跑一遍，正好覆盖你现在"bug/新功能后要人工或 agent 手点"的场景；初版 2~4 天，完整覆盖 1~2 周。 |

---

## 2. 本机实测证据（2026-12-02）

### 2.1 环境

| 项 | 实测值 |
|---|---|
| 工程 | `C:\Users\zackz\AndroidStudioProjects\period-vibe`（研究期间首页改版已提交：HEAD = `80fa8c6`，版本 1.66.0 / versionCode 98） |
| 构建 | Gradle 9.6.1 / AGP 9.1.0 / Kotlin 2.3.10 / JDK 21 |
| 编译配置 | compileSdk 36、minSdk 31、targetSdk 36 |
| 依赖实况 | **实际解析到 Compose UI 1.11.0-beta02**（BOM 2024.09 已被 `material3:1.5.0-alpha18` 抬升，不是 1.7.x） |
| 现有测试 | 52 个 JVM 单元测试（无 Robolectric）；`androidTest` 只有 1 个模板测试，无 Compose UI 测试、0 处 `testTag` |
| 模拟器 | Pixel_10_Pro_Fold AVD，**Android 17 / API 37**，x86_64，1080×2364 @390dpi，已在本机运行 |
| 其它工具 | Android SDK 36/37 系统镜像已在本地；无 `cmdline-tools`/avdmanager；adb/emulator 正常 |
| CI | 仓库无 `.github`/CI 配置；origin 为 GitHub |

### 2.2 已跑通的实验

| # | 实验 | 结果 |
|---|---|---|
| 1 | 现有 instrumented 测试：`./gradlew :app:connectedDebugAndroidTest` | **BUILD SUCCESSFUL，46s**（含增量构建）。说明 instrumented 测试链路、模拟器、AGP 9.1 均正常。 |
| 2 | 黑盒"人类操作"：`adb shell input tap` + `uiautomator dump` 驱动真实 App | **完整走通**：首次启动通知权限弹窗 → 引导页 Skip → 初始设置 Done → 首页"Start tracking" → 记录抽屉选 Medium/Cramps/Happy → 保存。 |
| 3 | 逻辑确认：`run-as` 拉 Room DB + sqlite3 查询 | `cycles` 新增 1 行（start=2026-12-02）；`daily_records` 1 行（flow=MEDIUM、symptoms=CRAMPS、mood=HAPPY）；`settings.onboarding_version=1`。**与 UI 展示完全一致。** |
| 4 | Compose UI 测试探针（临时文件，已删除） | `createComposeRule` 点击、无限动画下的断言、`createAndroidComposeRule<MainActivity>()` 启动真实 Hilt/Nav3 页面并 Skip→Done→首页，**全部通过**。 |
| 5 | API 37 + 现有依赖 | **失败**：`NoSuchMethodException: android.hardware.input.InputManager.getInstance`（espresso 3.5.1 与 API 37 不兼容，不是本项目代码问题）。 |
| 6 | API 36 + 现有依赖 | 4/4 通过（21s）。说明换 API 36 模拟器可绕过。 |
| 7 | API 37 + 仅升级测试依赖（init script 强制 espresso 3.7.0 / androidx.test 1.7.0，不改工程文件） | **4/4 通过，12s**。这是推荐修复方式。 |

> 实验 4/6/7 的探针代码、实验用 API 36 AVD、临时 Gradle init script 均已清理；`git status` 与开始时一致（41 项，全部是研究前已有的 WIP）。

### 2.3 测试环境副作用（重要）

- AGP 的 `connectedAndroidTest` 在跑完后会**卸载被测 App**，`installDebug` 重新安装时数据为空。本次实验已把该模拟器上的 App 数据清空（原先是演示数据）。**正式落地时必须使用专用测试模拟器/AVD，不要指向日常在用的设备。**
- 若开启"应用锁/隐私模式"，App 会 `FLAG_SECURE`，`adb screencap` 会变黑，截图类调试/黑盒测试要在未开启锁的状态下进行。

### 2.4 Phase 0 已落地（本次实际写入仓库的测试）

| 内容 | 说明 |
|---|---|
| 依赖升级 | `espresso-core 3.5.1 → 3.7.0`、`androidx.test.ext:junit 1.1.5 → 1.3.0`，显式 `androidx.test:runner 1.7.0`（仅改 `gradle/libs.versions.toml` 与 `app/build.gradle.kts`） |
| 测试环境规则 | `TestEnvRule`：跑前把 App 语言设为 `zh-CN`（`cmd locale set-app-locales`）、预授权通知、关闭系统动效 |
| 辅助工具 | `UiTestHelpers`（按中文文案等待/点击、跳过引导与初始设置、失败时打印语义树）、`DbProbe`（直接打开 Room 数据库文件断言） |
| 用例 1 | `appLaunchesAndTabsSwitch`：冷启动 → 首页 → 点「日历」（断言日历页"今天"）→ 点「分析」→ 回「首页」 |
| 用例 2 | `addDailyRecordPersistsAndShows`：引导/初始设置 → 「开始记录」→ 选经量「中等」→ 保存 → 打开「编辑这一天」→ 选「痉挛」「开心」→ 保存 → 断言首页出现文案，并查库断言 `flow_level=MEDIUM`、`symptoms` 含 `CRAMPS`、`mood=HAPPY` |

实测结果（API 37 模拟器，`./gradlew :app:connectedDebugAndroidTest`）：

- **3/3 通过，增量 35~38 秒**（含构建；这是 2 条新用例 + 1 条原有模板用例）。
- 连续跑了两次：一次从"已有数据"状态、一次从"全新安装"状态，均通过。
- JVM 单元测试 52 条无回归（14 秒）。

### 2.5 顺带发现一个真实 bug（已修复，本次改动）

> **首页主 CTA「编辑今日记录」点击无反应。**
>
> 复现（HEAD `80fa8c6`，1.66.0，中文，API 37）：先「开始记录」保存一条经期 → 回到首页 → 点击红色主按钮「编辑今日记录」→ **没有任何反应**（记录抽屉不打开）。
>
> 对照：同一行的「更多选项」正常；当日记录卡里的「编辑这一天」正常。
>
> **根因**：首页改版把主操作换成 `SplitPrimaryButton`（主按钮 + 尾部菜单），"未来日期双按钮"与"单 CTA"两层在动画期间用两个 `Box` 叠放。非激活层虽然 `alpha=0`，但禁用态 `Button` 仍带 pointerInput，会参与命中测试并抢占点击——所以视觉上的主按钮被上层透明层挡住。
>
> **修复**：在 `HomeExpressiveScreen.HeroPrimaryActions` 给两层加 `Modifier.zIndex(...)`，让"视觉上在上"的那层同时是命中测试最上层（今天 → 单 CTA 在前；未来日期 → 双按钮在前）。
>
> **回归用例**：`HomeCtaTest.editTodayCtaOpensRecordSheet`（先种一条今日经期记录，点主 CTA，断言「编辑记录」抽屉打开）。已加入 Phase 1 测试集并全绿。

### 2.6 Phase 1 已落地（2026-12-03，本次实际写入仓库）

| 内容 | 说明 |
|---|---|
| Hilt 测试基建 | `HiltTestRunner`（`HiltTestApplication`）+ `@TestInstallIn` 内存 Room（`InMemoryDatabaseModule` 替换生产 `DatabaseModule`）+ `TestEntryPoint`/`SeedRule`（在 Activity 启动前种数据） |
| 测试基类 | `HiltUiTestBase`：Hilt 规则 → 测试环境规则 → 数据种子规则 → `createAndroidComposeRule<MainActivity>()`；每个用例独立内存库、独立安全状态（PIN prefs 清理）、固定 zh-CN |
| 用例（8 条） | `HomeCtaTest`（CTA 回归）、`OnboardingFlowTest`（引导→初始设置→首页，断言 onboardingVersion）、`RecordCreateTest`（首页空态开始经期→保存，断言 cycles/daily_records）、`RecordEditTest`（编辑记录→症状/情绪→保存，断言 DAO）、`SettingsPrivacyTest`（首页菜单→设置→隐私→隐私模式，断言落库）、`CalendarHistoryTest`（日历→历史记录列表）、`HistorySwipeDeleteTest`（**滑动**记录行→删除→确认，断言记录删除）、`AppLockPinTest`（隐私→应用锁→两次 4 位 PIN，断言应用锁开启且 PIN 已加密保存） |
| 运行结果 | `./gradlew :app:connectedDebugAndroidTest`：**9/9 通过**（8 条新用例 + 1 条原有模板用例），增量 **约 60 秒**；JVM 单测 52 条无回归 |
| 说明 | 原 Phase 0 的"真实 DB + 直接读 SQLite"用例已迁移为 Hilt 内存库断言（更干净、每测隔离）；"真实安装态"验证仍保留在手动 adb 流程与报告中（见 §2.2） |

---

### 2.7 核心数据 CRUD 测试矩阵（2026-12-03 追加）

针对"经期记录 / 历史记录 / 统计 / 趋势"四块数据，按三层补齐：

| 层面 | 新增文件 | 覆盖要点 |
|---|---|---|
| 经期记录（JVM） | `CycleRepositoryCrudTest` | 删除单条/批量删除（条数透传）、删除每日记录、调整起止日（区间外记录删除 + 缺失日补齐 + 周期回写 + periodLength 重算）、未来日期/起止倒置/与其它经期重叠/未结束周期留在后续周期之前/周期不存在、补记成功（5 天全补齐）与重叠/倒置/未来校验 |
| 历史数据（JVM） | `GetHistoryDataUseCaseTest` | 空态、周期倒序、相邻开始日差推算长度、最新周期回退存量长度、平均/最长/最短周期、平均经期天数、周期内记录升序、扁平记录（含无周期记录）、均量众数、中英文日期格式/跨年/单日/进行中展示、删除与编辑包装调用 |
| 历史数据（JVM） | `HistoryViewModelTest` | 列表映射、数据流异常落 Error、编辑模式清空选择、多选勾选/取消、批量删除成功（清空选择/退出编辑）、失败（保留选择 + 错误落框）、补记成功/失败、补记默认开始日 |
| 统计与规律性（JVM） | `CycleStatisticsTest` | 空序列、均值/方差/标准差、最短最长、规律性五档与边界、单周期变异系数按 0 |
| 统计状态（JVM） | `StatisticsViewModelAggregationTest` | 趋势点/validCycleCount/均值最值/症状记录透传、规律性由趋势点变异系数决定、单周期 |
| 趋势（JVM） | `TrendDataAdditionalTest` | 推算长度优先于存量、按开始日升序、只有进行中周期时无趋势点、21–35 天分类边界 |
| DAO（in-memory Room） | `RoomDataCrudTest` | 每日记录日期唯一约束（REPLACE 只留一行）、删周期级联删记录、周期/记录倒序查询、设置单行 upsert、覆盖日期查询（completed/open）、经期日过滤 |
| UI（instrumented） | `PeriodEndTest` | 首页结束经期：缺日补齐、endDate=今天、isCompleted、periodLength=3、无进行中周期 |
| UI（instrumented） | `PeriodBackfillTest` | 历史页补记：默认区间 5 天全落库、周期完成、periodLength=5 |
| UI（instrumented） | `PeriodEditDatesTest` | 历史详情→经期操作→调整起止日→保存：起止日/periodLength/记录数一致 |
| UI（instrumented） | `PeriodDeleteTest` | 历史详情删除经期：周期与每日记录级联清空 |
| UI（instrumented） | `HistoryMultiDeleteTest` | 多选 2 个周期批量删除：只剩 1 个周期、记录级联只剩 5 条 |
| UI（instrumented） | `StatisticsDataTest` | 5 个周期 → 趋势标题/关键指标/平均 28 天/周期规律性/规律分档，下滑后症状"痉挛"与情绪"开心"出现 |
| UI（instrumented） | `StatisticsEmptyTest` | 空态文案"暂无统计数据"+"记录满两次经期后…"+"记录今日状态"入口 |

**结果（API 37 模拟器）**：JVM 单元测试 **152 条全绿**；instrumented **22 条全绿**（8 条既有 + 13 条新增 + 模板用例，约 2 分钟）。既有 `RecordCreateTest`/`RecordEditTest`/`HistorySwipeDeleteTest` 与新增用例一起，覆盖"新增→编辑→删除"的完整闭环。

---

## 3. 三条可行路线（建议组合使用）

### 路线 A：Compose instrumented UI 测试（推荐主力，做回归门禁）

在 `app/src/androidTest` 里用 Compose Test API 写测试，跑在模拟器/真机上，真实点击、输入、滑动、断言。

- **能做什么**：`performClick`、`performTextInput`、`performTouchInput { swipeLeft() }`、`performScrollTo`、`performSemanticsAction(SetProgress)`（滑块）、对话框/弹窗断言、`waitUntil` 等；既能断言 UI 文案/状态，也能在测试里 `@Inject` 仓库/DAO 断言数据库，是"逻辑确认"最可靠的方式。
- **缺什么**：需要写测试代码；跑测试要模拟器；依赖版本需升级（见 4.1）。
- **典型成本**：增量构建 10~60s + 测试执行 20~60s；单条测试 1~5s。
- **适合**：启动/引导/记录增删改/历史左滑删除/设置开关/应用锁 PIN/日历操作/预测展示等核心流程。

### 路线 B：黑盒自动化（Maestro / Google `android` CLI / adb+uiautomator）

不写 App 内测试代码，用外部工具像人一样点真实 App。

- **adb + uiautomator（零新增依赖，本次已验证）**：`uiautomator dump` 能拿到 Compose 的 text/content-desc/bounds（已实测），配合 `input tap/swipe/text` 即可操作。优点是今天就能用，agent 可即兴探索找 bug；缺点是文本/坐标/语言一变就碎，不适合做稳定回归。
- **Maestro**：YAML 声明式流程（`tapOn`/`scrollUntilVisible`/`assertVisible`/`takeScreenshot`/`assertScreenshot`、JUnit 输出、失败截图），最接近"人类测试脚本"。无需改 App；**API 37 支持未文档化，需先花 30 分钟验证**。Compose 的 `testTag` 要以 `testTagsAsResourceId=true` 暴露才能当 id 用，否则用文案/content-desc。
- **Google `android` CLI（2026 已 1.0）**：`android layout`（JSON UI 树）/`android screen capture --annotate`/`android input`/`android preview render`，正是为 agent 操作设备设计的；还有官方"journey 测试"（步骤清单由 agent 判定并通过/失败）概念。**最值得作为 agent 的探索式工具**。
- **适合**：提 PR 前的冒烟、跨版本/跨设备手点检查、快速复现用户报的 bug、给非开发同学演示。

### 路线 C：JVM 侧 UI 测试（Robolectric，可选加速层）

- Robolectric 4.18（2026-11-12）支持 API 24~37、要求 JDK 21（本机正好 21），Compose UI 测试可跑在 JVM 上，单测速度通常是模拟器的 10 倍量级；Google 2026 的官方测试指南也把 Compose UI 行为测试放在 `test` source set（Robolectric）里。
- 代价：要加 `isIncludeAndroidResources`、Java 21 的 `--add-opens` 参数、`robolectric.properties` 等；Windows + NATIVE 图形渲染是历史上比较脆的地方，**本机未实测**，建议先做 30 分钟 spike。
- **适合**：纯 Composable 的渲染/交互/回调断言，CI 快速门禁。截图回归（Roborazzi）也可基于它，但当前 material3 是 alpha、Compose 是 beta，基准图会频繁失效，不建议现在上。

### 路线对比

| 维度 | A. Compose instrumented | B. Maestro / android CLI / adb | C. Robolectric JVM |
|---|---|---|---|
| 真实度 | 高（真机/模拟器） | 最高（完全黑盒） | 中（JVM 模拟） |
| 速度 | 中（秒级/条） | 中（秒级/步） | 快（毫秒级） |
| 稳定性 | 高（语义选择器 + 自动同步） | 中（文案/坐标/系统弹窗） | 中高（版本适配） |
| 逻辑断言（DB/状态） | **强**（可注入仓库/DAO） | 弱（只能看 UI/DB 旁路） | 强 |
| 需要改产品代码 | 基本不需要，建议少量 testTag | 不需要（tag 需 `testTagsAsResourceId`） | 不需要 |
| agent 自主性 | 高（写测试、跑测试、读报告） | 最高（即兴点击/探索） | 高 |
| 建议定位 | **回归门禁主力** | **探索/冒烟/演示** | CI 加速（可选） |

**建议组合**：A 为主（核心流程回归），B 为辅（提 PR 前冒烟 + 探索新 bug），C 作为后续 CI 优化项。

---

## 4. 本项目适配点与风险（按重要度）

### 4.1 必须处理：androidTest 依赖太旧，API 37 上直接失败（已实测）

- 现状：`espresso-core:3.5.1`、`androidx.test.ext:junit:1.1.5`、`androidx.test:runner:1.5.2`（传递依赖）。
- API 37 上 Espresso 初始化即抛 `NoSuchMethodException: InputManager.getInstance`；API 36 正常。
- 修复（小改，仅改 build 文件与版本目录）：`espresso-core:3.7.0`、`androidx.test:runner:1.7.0`、`androidx.test.ext:junit:1.3.0`，并显式声明；**已用 init script 强制版本实测 API 37 全通过**，证明是版本问题而不是工程问题。
- 另需补：`androidx.test:rules`（GrantPermissionRule/ActivityScenarioRule）、`hilt-android-testing`（若要 in-memory DB + @Inject 断言）。

### 4.2 数据隔离：建议引入 Hilt 测试入口（推荐，但不是必须）

- 现状：Room 是真实数据库 `period_vibe_database`（未加密），没有测试入口。可以直接 `run-as` 拉库校验（已验证），但跨测试复用会互相污染。
- 推荐：加 `HiltTestRunner` + `@AndroidEntryPoint HiltTestActivity` + `createAndroidComposeRule<HiltTestActivity>()`，用 `@TestInstallIn` 把 `DatabaseModule` 换成 in-memory Room，测试内 `@Inject` DAO 断言；每测独立、无残留。
- 若暂时不做：至少用专用模拟器 + `pm clear` / 每测重建导航，接受测试间数据共享。

### 4.3 选择器：现在只能靠文案 / contentDescription，建议少量 testTag

- 全工程 0 处 `testTag`；但可访问性语义做得不错：大量 `contentDescription`、`heading()`、`mergeDescendants`、`role`。Compose 测试用 `onNodeWithText` / `onNodeWithContentDescription` 就能工作（本次探针就是靠文案 "Skip"/"Done"/"Start tracking" 跑通的）。
- 风险：文案改动（本项目正在大面积改 UI）会让文本选择器失效；且 App 有中文默认 + `values-en`，测试文案随系统语言变化。
- 建议：给 8~15 个关键交互点加 `Modifier.testTag("...")`（只加语义标签，不影响视觉）；若要用 Maestro 把 tag 当 id，需在 Compose 根上 `Modifier.semantics { testTagsAsResourceId = true }`。
- 测试语言建议固定一种（例如测试跑在 en-US 模拟器上用英文文案，或反过来），避免中英混写。

### 4.4 系统交互（能自动化，但需要专门处理）

| 场景 | 现状 | 自动化方式 |
|---|---|---|
| 通知权限弹窗 | 首次启动必弹（已实测） | `GrantPermissionRule` / `UiAutomation.grantRuntimePermission` 预授权；或 UiAutomator 点 Allow |
| 生物识别 | 系统弹窗，无法脚本注入 | UI 测试里不要开 biometric，只测 PIN 键盘（自绘，可点） |
| 文件选择器（导入/导出） | SAF 系统 UI | UiAutomator 走 DocumentsUI，或跳过 UI、直接测 `CsvExportImportService`（已有单测） |
| 通知到达 | AlarmManager/通知渠道 | 测试内查 `NotificationManager.activeNotifications`；设置页有"开发者选项 → 测试通知"按钮；黑盒用 UiAutomator 拉通知栏 |
| 桌面小组件 | Glance | 建议单独用 Glance 测试 API，或在模拟器桌面上做一次性人工/UiAutomator 检查 |
| 精确闹钟/电池优化 | 系统设置页 | 只做"存在性/点击跳转"断言，不验证系统行为 |

### 4.5 日期与时钟：没有可注入的 Clock

- `HomeViewModel`、预测引擎、通知调度直接用 `LocalDate.now()` / `System.currentTimeMillis()`；模拟器不能 `adb root` 改系统时间。
- 影响：测试"经期第 N 天/预测边界/跨月"等场景时，要么按"相对今天"构造数据（可行），要么在 UI 里用日期选择器选指定日期（可自动化但繁琐），要么后续引入可注入 `Clock`（产品侧小改造，利于单测）。
- 当前模拟器系统时间与真实日期一致，按相对日期写测试即可。

### 4.6 动画/手势：实测不影响自动化，但有一个无障碍小缺口

- Compose 1.11 下实测：无限动画（`rememberInfiniteTransition`）不会卡死 `waitForIdle`；300ms 转场、HorizontalPager、历史行左滑（自定义 draggable）、图表拖拽，Compose 测试都能处理（`swipeLeft()` / `performTouchInput`）。
- 发现：`PhaseBloomFlower`（首页空态、历史空态、历史详情占位）的无限呼吸动画**没有** `rememberReducedMotion()` 门控；而 onboarding 插画、空态光环都有。建议顺手补上（无障碍 + 测试确定性一举两得）。这不是自动化阻塞项，只是质感和可测性。

### 4.7 其它

- 工作区有 41 个未提交 WIP 改动：做 UI 测试基线前先固定 commit，否则测试结果会随未提交改动漂移。
- 折叠屏 AVD：宽屏走 NavigationRail + list/detail 双栏；可用 `DeviceConfigurationOverride` 或多 AVD 覆盖紧凑/宽屏两套布局。
- 模拟器偶发系统进程崩溃（本次看到 bluetooth HCI abort）：黑盒测试需要重试/失败截图策略。
- `connectedAndroidTest` 每次会卸载 App（数据清空）——专用测试机；这也是天然的数据隔离。
- 发布包（R8/minify）不是 UI 测试目标；UI 测试跑 debug 包即可，发布前用 Maestro 对 release APK 做少量冒烟。

---

## 5. 推荐落地方案（分阶段，先小步验证）

### Phase 0：打通链路（0.5~1 天，改动只在测试侧 + build 版本）——**本次已完成，见 §2.4**

1. 升级 androidTest 依赖：espresso 3.7.0 / runner 1.7.0 / ext:junit 1.3.0 / 新增 rules；（可选）hilt-android-testing 2.59.2 + KSP。
2. 加 `HiltTestRunner` + `HiltTestActivity`（或在不需要注入时先用 `createAndroidComposeRule<MainActivity>()`）。
3. 写 3 条 smoke：启动到首页（空态）、引导页 Skip→初始设置 Done、记录抽屉保存后首页出现数据。
4. 验证命令：`./gradlew :app:connectedDebugAndroidTest --console=plain`（单类：`-Pandroid.testInstrumentationRunnerArguments.class=...`）。
   验收：API 37 模拟器上全绿、报告在 `app/build/reports/androidTests/connected/debug/index.html`。

### Phase 1：核心流程回归——**本次已完成初版（8 条）**，见 §2.6

已覆盖：引导/初始设置、首页 CTA 回归、记录创建/编辑、历史列表、历史记录左滑删除（swipe + 二次确认）、设置隐私模式、应用锁 PIN 设置。

后续可补（按需）：
- 经期：补记 / 结束经期 / 起止日编辑（含确认弹窗）
- 日历：切月、整页/一周切换、日期抽屉操作
- 设置：周期参数滑块、提醒开关、数据管理入口
- 应用锁：锁屏 → 输 PIN 解锁（当前只测到"设置 PIN + 开启"）
- 数据：导出/导入 SAF 入口（service 层已有单测）
- 宽屏/折叠屏双栏形态（可用 `DeviceConfigurationOverride` 或另一个 AVD）

断言策略：UI 断言（文案/存在性/状态）+ DAO 断言（Hilt in-memory）+ 必要时截图。

### Phase 2：探索式自动化（0.5~1 天，给 agent 用）

- 方案 A：Maestro（`maestro test .maestro/flows --format=JUNIT`），先验证 API 37 是否可用；不可用就退回下一方案。
- 方案 B：Google `android` CLI（`android layout` / `screen capture --annotate` / `input`）写一个项目内提示词/脚本，让 agent 提 PR 前跑一遍关键点击流并输出截图与结论。
- 产出：`.maestro/flows/*.yaml` 或 `scripts/ui-smoke.ps1` + `AGENTS.md` 里写明"改 UI 后先跑哪条命令"。

### Phase 3：接入 CI（1~2 天，可选）

- 最快：现有 GitHub Actions + `reactivecircus/android-emulator-runner`（或 self-hosted Windows + 现有模拟器）。
- 或用 GMD（Gradle Managed Devices）：`testOptions.managedDevices.localDevices`（AGP 9 已把 `devices` 更名为 `localDevices`），API 36 镜像本机已有；CI 上需 WHPX/足够内存。
- 门禁建议：PR 跑 `testDebugUnitTest` + 3~5 条最核心 instrumented smoke；夜间跑全量。

### 成本收益

| 项 | 估计 |
|---|---|
| 首版 smoke（Phase 0） | 0.5~1 天；每次全跑 1.5~3 分钟 |
| 核心流程回归（Phase 1） | 2~3 天；覆盖 8 成手工点击场景 |
| 探索式 agent 冒烟（Phase 2） | 0.5~1 天 |
| 维护成本 | 中低；文案改动会导致文本选择器失效（加 testTag 可降到很低） |
| 能替代的人工测试 | 回归类点击、空态/错误态、导航与数据持久化；**替代不了**视觉细节/真机厂商差异/性能/无障碍专项 |

---

## 6. 明确不建议 / 不现实的期待

1. **"IDE 自己全量乱点找出 bug 并自动判断逻辑对不对"**：不存在这种通用能力。要么写测试（明确断言），要么用 AI 判定（Maestro `assertWithAI`、`android` journey）做初筛，但不能当唯一门禁。
2. **现在上截图视觉回归**：material3 是 alpha18、Compose 是 1.11 beta，基准图每周都会变，维护成本大于收益；等依赖稳定或改用 Roborazzi + 锁定依赖后再上。
3. **用当前 API 37 AVD + 旧 espresso 跑 connected test**：已实测必失败，别浪费时间。
4. **把 `connectedAndroidTest` 指向日常使用的设备/模拟器**：会卸载 App 清数据。
5. **用黑盒 UI 自动化验证通知/闹钟/生物识别的"系统行为"**：只能验证 App 侧确实发出了请求/显示了 UI，系统是否按时触发要另测。

---

## 7. 已确认事项与剩余决策

已确认（2026-12-02）：

- 测试文案固定 **zh-CN**（`TestEnvRule` 用 `cmd locale set-app-locales ... --locales zh-CN` 实现，无需改 App）。
- 允许升级 androidTest 测试依赖（已升级并验证）。
- 只需要 Gradle 入口（`connectedDebugAndroidTest`），暂不引入 Maestro / android CLI。
- 暂不需要 CI。

待决策：

1. **逻辑断言的架构**：Phase 0 采用"真实 DB + 测试里直接读 SQLite"（零侵入，已跑通）；Phase 1 是否升级为 Hilt + in-memory DB（隔离干净、可注入 DAO/仓库，见 §4.2 与对话说明）。
2. 是否接受给十几个关键交互点加 `testTag`（纯语义属性、无视觉影响），用于抵抗文案改动。
3. 首页主 CTA 的点击 bug（§2.5）是否先修，再补一条"CTA 打开记录抽屉"的用例。

---

## 8. 附：本次验证用到的关键命令

```bash
# 现有 instrumented 测试（已实测 46s）
./gradlew :app:connectedDebugAndroidTest --console=plain

# 只跑某一个测试类 / 方法
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.periodvibe.SmokeTest
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.periodvibe.SmokeTest#saveRecord

# 黑盒驱动（本次实测）
adb shell uiautomator dump /sdcard/ui.xml && adb pull /sdcard/ui.xml
adb shell input tap <x> <y>
adb shell input swipe <x1> <y1> <x2> <y2> 300
adb exec-out screencap -p > screen.png

# 逻辑确认：debug 包读 Room（需 debug 包，本次实测）
adb exec-out run-as com.example.periodvibe cat databases/period_vibe_database > pv.db
# 再用 sqlite3 查询 cycles / daily_records / settings

# 预授权，避免首次启动通知权限弹窗
adb shell pm grant com.example.periodvibe android.permission.POST_NOTIFICATIONS

# 降低动效（App 自己会读系统设置，减少动画干扰）
adb shell settings put global animator_duration_scale 0
```

外部资料（2026-12 状态）：Compose 测试 <https://developer.android.com/develop/ui/compose/testing>；Gradle Managed Devices <https://developer.android.com/studio/test/managed-devices>；Maestro <https://docs.maestro.dev>；Google `android` CLI <https://developer.android.com/tools/agents/android-cli>；Robolectric <https://robolectric.org>。

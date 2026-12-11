# 代码规范

**适用范围**：`app/` 下的 Kotlin、Compose、测试、构建与提交约定。
**基准**：以 `master` 当前代码为准。文中命令与配置核对过 [app/build.gradle.kts](../app/build.gradle.kts)、[gradle/libs.versions.toml](../gradle/libs.versions.toml) 与 [app/AGENTS.md](../app/AGENTS.md)；规则与代码冲突时，先改本文或代码中的一方，不要让两者长期并存。
**分工**：[ui-guide.md](ui-guide.md) 管视觉、组件、文案、无障碍；[architecture.md](architecture.md) 管分层、数据流、模型、预测、导航、测试架构；本文只讲"代码怎么写"。

一句话原则：**代码自解释，规则进文档；每次提交都让改动区域更接近本文。**

## 基本风格

**结论**：Kotlin 官方风格 + Android Studio 默认格式化；仓库不引入 ktlint/detekt。

| 项 | 规则 |
|---|---|
| 基础 | Kotlin 官方风格（`gradle.properties` 的 `kotlin.code.style=official`）：4 空格、无分号、单表达式优先表达式体 |
| 类型命名 | 类/接口/对象/枚举 `PascalCase`；状态类型用 `XxxUiState`（sealed）、`XxxScreenState`（data class）语义后缀 |
| 值命名 | 函数/属性 `camelCase`；布尔用 `is/has/should/can` 前缀；回调统一 `onXxx` |
| Composable | 返回 `Unit` 的用 `PascalCase`；返回值的用小写动词（`rememberHomeHeroModel`、`adaptiveSkyHeight`）；页面入口固定 `XxxExpressiveScreen` / `XxxScreen` / `XxxM3Screen` |
| 常量 | `const val` 用 `UPPER_SNAKE_CASE`（`UI_TIMEOUT`）；顶层非 const 的 Dp/Color/Shape/Easing 用 `PascalCase`（`CardCorner`、`MaxKeySize`） |
| 文件 | 文件名 = 文件内主类型/主 Composable（`HistoryViewModel.kt`、`HistoryExpressiveScreen.kt`）；文件头不写 license/作者/日期 |
| 页面组织 | 一个页面一个包：入口 Screen + `XxxViewModel` + 页面组件 + 行/列表模型（`ui/home`、`ui/history`、`ui/settings` 同构）；跨页通用件进 `ui/components` |
| 可见性 | 默认 `private`；页面内跨文件共享用 `internal`（如 `HistoryListModels.kt`）；只有页面入口、`ui/components` 通用组件与跨层 API 用 public |
| 成员顺序 | 构造依赖 → 状态/Flow → `init` → 公开方法 → 私有实现 → 同文件状态类型放末尾（`HomeViewModel`、`SettingsViewModel` 均如此） |
| import | 按包分组（android/androidx → com → 第三方 → java/javax → kotlinx）、组内字母序；以 AS Optimize Imports 结果为准，不为排序单独提交 diff |
| 行宽 | Kotlin 源码 ≤120 字符（长字符串/测试字面量可放宽）；多参数换行时一行一个参数，参考 `HomeViewModel` 构造函数 |

## Compose 规则

**结论**：页面只做"collect 状态 + 渲染 + 上抛事件"，其余逻辑下沉到 ViewModel 或独立组件。

| 项 | 规则 |
|---|---|
| 状态提升 | 屏级 Composable 从 ViewModel 收状态，向下只传值与 `onXxx` 回调；子组件不取 ViewModel、不持有业务状态 |
| 收集 | 一律 `collectAsStateWithLifecycle()`，禁止 `collectAsState()`；屏级参数顺序：必填回调 → 可选参数 → `modifier` → `viewModel: XxxViewModel = hiltViewModel()`（放最后） |
| remember | 派生计算用 `remember(key…)`，key 写全输入（参考 `CalendarExpressiveScreen` 的 `remember(startMonth, endMonth)`）；身份相关临时状态用 `rememberSaveable(key)` |
| 临时状态 | `rememberSaveable` 只存可重建的 UI 状态（sheet 开关、选中 tab、展开态）；业务事实一律进 ViewModel |
| 副作用 | `LaunchedEffect(key)` 的 key 写全驱动参数，只有真正一次性初始化才用 `Unit`；组合期禁止 IO、导航、启动协程，这些动作放 ViewModel 或事件回调 |
| modifier | 首个可选参数 `modifier: Modifier = Modifier`，在组件最外层应用（`modifier.fillMaxSize()`）；不要用 Modifier 链模拟布局，自定义布局用 `Layout` |
| 稳定性 | `@Immutable` 给字段全不可变的 UiState / 行模型（domain 模型同样标）；`@Stable` 只给包装可变状态的类（如 `PinDotShake`）；不靠猜，用编译器稳定性报告 |
| 稳定性配置 | `compose_compiler_config.conf` 只加"确实不可变、编译器不识别"的类型：当前为 `java.time.*`、`kotlin.ranges.IntRange`；新增需在 PR 说明理由 |
| Preview | 放文件末尾，`private fun XxxPreview()`；`name` 写中文场景，深色用 `uiMode`，形态用 `widthDp/heightDp` 或 `LocalAppFormFactorMetrics`；外层包 `PeriodVibeTheme`；不接 ViewModel、不做 IO |

## ViewModel 与 UI 状态

**结论**：一个页面两类状态——数据态 `XxxUiState` 管"有什么数据"，交互态 `XxxScreenState` 管"界面当前长什么样"。

| 项 | 规则 |
|---|---|
| 数据态 | `StateFlow<XxxUiState>`，`stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Loading)`；sealed 分支 `Loading / Success / Error / NoData`，`Error` 携带文案资源 ID |
| 交互态 | `@Immutable data class XxxScreenState`（面板、对话框、选中项、提交中），字段全部给默认值；与 UiState 一起放 ViewModel 文件末尾 |
| 事件 | 一次性错误/提示用 `StateFlow<Int?>` + `consumeError()` / `consumeMessage()`，由 `ErrorSnackbarEffect` 配合 `LaunchedEffect` 消费；**不用** Channel/SharedFlow |
| 边界 | ViewModel 不引用 Compose UI 与 Android View 类型（状态类允许 `androidx.compose.runtime.Immutable`）；不注入 DAO；需要系统能力时才注入 `@ApplicationContext`（AppLock / DeveloperOptions 是现有例外，见 [architecture.md](architecture.md)） |
| 注入 | `@HiltViewModel` + 构造函数 `@Inject`；数据访问优先 UseCase，现有直连 Repository 的例外见 [architecture.md](architecture.md) 分层章 |
| 内容 | 状态只放 UI 直接能用的派生字段（Int/Boolean/已算好的数据），不镜像 domain 整张表，不放文案字符串 |

## 协程与线程

**结论**：协程只在 ViewModel 或数据层启动，生命周期跟着作用域走；UI 层不碰线程切换。

| 项 | 规则 |
|---|---|
| 作用域 | 页面逻辑一律 `viewModelScope.launch`；Application/Activity 的长任务用 `CoroutineScope(SupervisorJob() + Dispatchers.IO)` |
| 线程 | 不注入 dispatcher；阻塞 IO 在数据层 `withContext(Dispatchers.IO)`（如 `SafFileIo`、`CsvExportImportService`） |
| 取消 | 可重复触发的任务保存 `Job` 并在下次触发/离开时 `cancel()`（`CalendarViewModel` 的 `loadJobs`、`activeCycleJob`）；不要吞 `CancellationException` |
| 异常 | `catch` / `onFailure` 里 `printStackTrace()` 留痕，并把可展示错误映射成 Int 资源 ID 进事件；Flow 用 `.catch` 落到 Error 态并给重试，绝不能让 UI 永久 Loading |
| Flow | 常用 `combine` / `flatMapLatest` / `distinctUntilChanged` / `filterNotNull` / `onStart`；对外热流统一 `stateIn`，不在 Composable 里 launch 收集 |
| 测试 | 单测用 `StandardTestDispatcher()` + `Dispatchers.setMain`，用例 `runTest(dispatcher)`（参考 `HistoryViewModelTest`） |

## 资源与文案

**结论**：用户可见文案只有一个来源 `strings.xml`，中英两份必须同步；格式统一走工具函数。

| 项 | 规则 |
|---|---|
| 文案 | 代码里不出现中英文字面量；非 Compose 场景用 `context.getString(R.string…)` |
| 双语 | `values/` 为中文默认，`values-en/` 为英文；两份 key 集合必须完全一致（含 `string-array`、`plurals`），改一边必须改另一边 |
| 前缀 | 按归属页面/模块：`home_ cal_ history_ stat_ set_ onb_ setup_ pin_ applock_ period_ phase_ symptom_ mood_ flow_ notif_ widget_ import_ csv_ dlg_ nav_ error_` |
| 后缀 | 按语义：`_title / _message / _sub / _label / _cta / _hint / _action / _a11y / _format` |
| 占位符 | 一律位置参数 `%1$s` / `%1$d`，禁止裸 `%s`（英文可换序）；复数用 `<plurals>` + `pluralStringResource` |
| 无障碍 | 有含义元素用 `contentDescription = stringResource(...)`，纯装饰传 `null`，整句读屏文案用 `_a11y`；细则见 [ui-guide.md](ui-guide.md) |
| 格式 | 日期走 `AppDateFormats`（组合内 `remember*`、非组合传 locale），数字走 `localizedNumber`；禁止手拼日期 pattern 或月份名 |

## 注释规范

**结论**：默认零注释，这是硬规则；本节是全项目注释政策的正式出处。注释不承载知识——知识进 docs、测试名或更好的命名。

- 允许保留的只有两类：`//noinspection` 这类机器指令；以及确属"代码无法表达、文档也不便承载"的平台/第三方行为 workaround（1~3 行，PR 说明理由）。
- 全库清理后只保留 3 处 workaround 注释，作为范例（新增同类之前先确认确实省不掉）：
  - 为什么不用 `AnchoredDraggable`：本版 Compose settle 后 `isAnimationRunning` 卡在 `true`，下一次点击的 DOWN 会被拖动节点在 Initial 阶段消费，整行点击丢失。
  - 跨零点定时刷新走 uptime，设备深睡时 `delay` 不前进，所以回前台要用 `LifecycleResumeEffect` 补一次 `refresh()`。
  - 禁用态 `Button` 仍参与命中测试，双层 CTA 必须用 `zIndex` 让"视觉上在上"的那层同时是命中测试最上层。
- 禁止的注释：复述代码；解释字段/函数名；修改历史、作者、版本、迁移考古（"以前/现在"）；`§` 编号或"见上文"引用；长期挂账的 TODO/FIXME。
- 知识该写哪：视觉/文案 → [ui-guide.md](ui-guide.md)；结构/数据流/算法/坑 → [architecture.md](architecture.md)；通用编码约定 → 本文；行为与边界 → 测试名。
- PR 里发现与代码不符的过期注释，直接删除或迁移进 docs；能靠改名/拆函数表达的，先改代码而不是补注释。

## 测试规范

**结论**：逻辑用 JVM 单测，用户路径用 Compose UI 测试，两者不重复覆盖。

| 层 | 范围与工具 |
|---|---|
| JVM 单测（`app/src/test`，35 个文件） | UiState 状态机、UseCase、Repository、Mapper、预测引擎、列表模型、导航栈、日期格式；JUnit4 + MockK + coroutines-test，必要时 Turbine；`unitTests.isReturnDefaultValues = true` |
| Compose UI（`app/src/androidTest`，20 个测试类） | 记录/结束/补记/改日期/删除、历史滑动、统计、引导、应用锁、设置隐私；`HiltUiTestBase` + 内存 Room + 固定 zh-CN + 关系统动效；环境细节见 [architecture.md](architecture.md) |

- 新增功能补什么：状态机、校验、边界、错误映射 → JVM；跨页面可见流程 → 1 个 `XxxTest`，种子数据用 `seedDefaultSettings` / `seedActiveCycle` / `seedCompletedCycle(s)`。
- 命名与结构：类名 `XxxTest`，与被测类同包；JVM 用例用中文反引号写"行为 + 期望"（现有中英各半，新用例统一中文）；UI 测试方法名 `camelCase`，选择器优先中文文案 / `contentDescription`，改文案时同步改测试。
- 纪律：不为过测试改产品逻辑；先确认预期对不对，再决定改测试还是改代码。

## 构建与验证

**结论**：日常只编译；测试按改动面选；不为看 UI 效果打包。

| 命令 | 什么时候跑 | 耗时预期 |
|---|---|---|
| `./gradlew :app:compileDebugKotlin --console=plain` | 改完代码必跑 | 增量 5~20 秒；冷启动或改构建脚本 1~2 分钟 |
| `./gradlew :app:testDebugUnitTest --console=plain` | 导航 / 状态 / 数据 / 仓库逻辑改动 | 含编译，首次更久 |
| `./gradlew :app:connectedDebugAndroidTest --console=plain` | 交互 / 布局 / 流程改动且有测试机 | 全量增量约 1 分钟；跑完会卸载 App |
| `-Pandroid.testInstrumentationRunnerArguments.class=com.example.periodvibe.ui.HomeCtaTest`（可加 `#方法`） | 迭代单个类 / 方法 | 最快 |
| `./gradlew :app:assembleDebug` | 仅发布 / 装机需要 APK | 耗时，日常不跑 |

- 看 UI：用 Compose Preview / Live Edit / Apply Code Changes；新增 composable、改签名、动 Hilt/Room/资源/Manifest 才 Run。
- 报告：单测 `app/build/reports/tests/testDebugUnitTest/index.html`，UI 测试 `app/build/reports/androidTests/connected/debug/index.html`。
- Windows PowerShell 用 `.\gradlew.bat` 替换 `./gradlew`；批量改完只跑一次；长时间无输出不是卡死（见 [app/AGENTS.md](../app/AGENTS.md)）。

## 版本号与提交

**结论**：版本号只在用户明确要求时动；提交信息写清"做了什么"，一次提交一件事。

| 位 | 何时递增 |
|---|---|
| MAJOR | 破坏性变更：数据格式 / 数据库结构不兼容、移除功能、需要用户重置数据 |
| MINOR | 用户可感知的功能新增或行为变化 |
| PATCH | Bug 修复、性能优化、文案/样式修正、内部重构、依赖升级等无行为变化 |

- 递增高位时低位归零；`versionName` 与 `versionCode` 必须在同一个 release 提交里同改。
- `versionCode` 单调递增、只增不减、永不复用；改代码时不要顺带升版本；当前值以 [app/build.gradle.kts](../app/build.gradle.kts) 为准（2026-12 为 `1.70.1` / 104）。
- 提交信息格式 `type(scope): 中文摘要`，type 用 `feat / fix / refactor / test / chore / docs`，scope 用页面或模块（`home`、`calendar`、`history`、`settings`、`ui`、`build`、`release`）。
- release 单独一条：`chore(release): 版本号 x.y.z（versionCode N）`；摘要说清改了什么，不写"更新代码""优化"这类空话。

## 易踩的坑（Top 10）

**结论**：都是清理代码时从真实注释里收回来的经验，动相关代码前先扫一眼。

1. 禁止 `collectAsState`，统一 `collectAsStateWithLifecycle`；Room/IO 异常必须 `.catch` 到 Error 态，否则永久 Loading 或崩溃。
2. `stateIn` 的 initial 值承担首帧；只有"用户重试"才回 Loading，避免重订阅时闪转圈。
3. Strong Skipping 下 data class 里的 lambda 每次组合都是新实例，需要 `remember` 保持同一引用。
4. M3 顶栏容器色必须不透明；不要覆盖大标题栏的 style。
5. 本主题 `onSurfaceVariant` 是 60% 的标签色，12sp 小字压在卡面上对比度不足；说明文字改用 `onSurface` 的透明度档。
6. 应用锁"忘记 PIN → 清除并重置"必须同时清 PIN、失败计数、锁定倒计时，并关闭锁与生物识别；只清记录会死锁。
7. 动态取色只落库、不重排通知；根组合读同一设置流会自动重组。
8. 设置项写入统一"读-改-写 + 失败 Snackbar"；通知重排失败只记日志，不要报"保存失败"。
9. 系统可变状态（通知可用、电池白名单）初值即查、回前台重查。
10. CSV 缺列、设置单行无事务等数据层坑见 [architecture.md](architecture.md) 关键取舍章。

## 代码评审核对清单

- [ ] 命名、文件位置、可见性、成员顺序符合基本风格；没有新增文件头注释。
- [ ] Composable 只向上发事件，状态来自 ViewModel，使用 `collectAsStateWithLifecycle`。
- [ ] 没有 `collectAsState`、组合期 IO / 导航 / 启动协程，也没有漏 key 的重计算 `remember`。
- [ ] `modifier` 作为首个可选参数并在最外层应用，未用 Modifier 链模拟布局。
- [ ] UiState / ScreenState 字段最小化，一次性消息走 consume 系列，未引入 Channel/SharedFlow。
- [ ] 异常有 Error 态与重试出口，协程可取消，UI 层未出现 `Dispatchers`。
- [ ] 文案全部进 `strings.xml`、中英同步、占位符位置化，`contentDescription` 齐全。
- [ ] 除允许的 workaround 外没有注释；新知识写进了 docs 或测试名。
- [ ] 补了对应层测试且测试名说明行为；没有为过测试改产品逻辑。
- [ ] 只跑了需要的验证命令并拿到 `BUILD SUCCESSFUL`；版本号没有顺带改。
- [ ] 提交信息符合 `type(scope): 中文摘要`，一次提交做一件事。

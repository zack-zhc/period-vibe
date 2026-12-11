# Period Vibe 架构

> 范围：说明系统"是什么、怎么跑"。覆盖单模块 `app` 的分层、数据流、数据模型、预测、导航、依赖注入、后台通知、导入导出、安全与测试；不写编码规范、构建命令与评审清单（见 [code-guide.md](code-guide.md)、[ui-guide.md](ui-guide.md)）。
> 核对基线：应用 1.70.1（versionCode 104）；Room v15；导出格式 v1。

## 1. 技术栈与版本

结论：单模块 Android App，Kotlin + Jetpack Compose + Material 3 Expressive + Navigation 3 + Hilt + Room。

| 项 | 版本 / 取值 | 出处 |
|---|---|---|
| 应用版本 | 1.70.1 / versionCode 104 | [app/build.gradle.kts](../app/build.gradle.kts) |
| SDK | compileSdk 36、minSdk 31、targetSdk 36 | 同上 |
| Kotlin / AGP / KSP | 2.3.10 / 9.4.0 / 2.3.8 | [libs.versions.toml](../gradle/libs.versions.toml) |
| Compose | BOM 2024.09.00（UI 类不写版本）；material3 与 window-size-class 直钉 1.5.0-alpha18 | app/build.gradle.kts |
| M3 Adaptive | adaptive-navigation3 1.4.0-alpha03（提供 Nav3 Scene 策略） | libs.versions.toml |
| Hilt | 2.59.2，KSP 处理 | 同上 |
| Room | 2.7.0，KSP 处理，`exportSchema = false` | 同上 |
| Navigation 3 | runtime/ui 1.1.0 + lifecycle-viewmodel-navigation3 2.10.0 | 同上 |
| Glance | 1.1.1（appwidget + material3） | 同上 |
| 其它 | Gson 2.10.1、kotlinx-serialization-json 1.7.3、security-crypto 1.1.0、biometric 1.1.0、graphics-shapes 1.0.1、profileinstaller 1.4.0 | app/build.gradle.kts + libs.versions.toml |

- 版本号规则：`MAJOR.MINOR.PATCH`。MAJOR=不兼容改动（数据格式/表结构/要重置数据），MINOR=用户可感知功能，PATCH=修复、重构、依赖升级。`versionCode` 单调递增、永不复用；发布时 `versionName` 与 `versionCode` 在同一次提交一起改。详见 [code-guide.md](code-guide.md)。
- 版本号主要放在 `gradle/libs.versions.toml`；material3、adaptive、security-crypto、biometric、desugar、kotlinx-serialization 在 `app/build.gradle.kts` 直钉版本，升级时两处都要改。release 开启 R8，Java 11 + core library desugaring。

## 2. 分层与依赖方向

结论：按包分层，`ui → domain → data`，`di` 负责装配，`navigation` 描述目的地与回退栈，`utils` 是系统能力适配层。

| 包 | 职责 | 代表文件 |
|---|---|---|
| ui | Compose 页面、ViewModel、桌面组件、主题 | [HomeViewModel.kt](../app/src/main/java/com/example/periodvibe/ui/home/HomeViewModel.kt)、[WidgetUpdater.kt](../app/src/main/java/com/example/periodvibe/ui/widget/WidgetUpdater.kt) |
| domain | 纯逻辑：领域模型、预测引擎、UseCase | [CyclePredictionEngine.kt](../app/src/main/java/com/example/periodvibe/domain/prediction/CyclePredictionEngine.kt) |
| data | Room 实体/DAO/Mapper/仓库、导入导出 | [CycleRepository.kt](../app/src/main/java/com/example/periodvibe/data/repository/CycleRepository.kt) |
| di | Hilt 模块与 EntryPoint | [DatabaseModule.kt](../app/src/main/java/com/example/periodvibe/di/DatabaseModule.kt) |
| navigation | `Screen` 目的地、`TopLevelBackStack`、`NavHost` | [PeriodVibeNavHost.kt](../app/src/main/java/com/example/periodvibe/navigation/PeriodVibeNavHost.kt) |
| utils | 通知/闹钟/权限/日期/应用锁豁免 | [NotificationScheduler.kt](../app/src/main/java/com/example/periodvibe/utils/NotificationScheduler.kt) |

- ViewModel 不引用 Compose UI（状态类最多用 `@Immutable` 标注）：依赖 lifecycle、coroutines、Hilt、domain，少数注入 `NotificationScheduler`，对外给 `StateFlow<XxxState>`。注入 `@ApplicationContext` 的有 3 个：[AppLockViewModel.kt](../app/src/main/java/com/example/periodvibe/ui/applock/AppLockViewModel.kt)（调系统 `BiometricPrompt`）、[SettingsViewModel.kt](../app/src/main/java/com/example/periodvibe/ui/settings/SettingsViewModel.kt)（建 `AlarmScheduler` 读调度记录）、[DeveloperOptionsViewModel.kt](../app/src/main/java/com/example/periodvibe/ui/settings/DeveloperOptionsViewModel.kt)（调试通知与闹钟）。
- UI 优先走 UseCase；以下 7 个管理型 ViewModel 直接注入 Repository/Service：AppLock、PinSetup、Calendar、DeveloperOptions、Settings、InitialSetup、Main。没有任何 ViewModel 注入 DAO。
- 跨层现状：domain 的 UseCase 直接依赖 data 的具体仓库类（没有接口）；`data`/`utils`/`Application` 反向引用 `ui.widget.WidgetUpdater`，`navigation` 反过来引用 ui 屏幕，`utils` 依赖 data/domain。主方向仍是 `ui → domain → data`。

## 3. 数据流

结论：Room Flow 是唯一"数据源"，UI 状态全部由 ViewModel 的 StateFlow 暴露；写入走 UseCase 返回 `Result`。

```
Room Entity ─DAO Flow─▶ Mapper ─▶ Repository ─▶ UseCase / CyclePredictionEngine
                                                    │
写入 ViewModel ─UseCase(Result)─▶ Repository ─▶ DAO ─▶ ViewModel ─▶ Composable
```

| 环节 | 约定 |
|---|---|
| DAO / Mapper | 列表查询返回 `Flow`，单条/写入 `suspend`；日期唯一由唯一索引兜底；实体↔域模型只在 Mapper 转换 |
| Repository / UseCase | 仓库暴露域模型 Flow，写后刷新桌面组件；UseCase 返回 `Flow<Domain>` 或 `Result<Unit>`，只给事实与派生值 |
| ViewModel / Composable | 数据态 `StateFlow<UiState>` + `WhileSubscribed(5s)`，交互态另存不可变 `ScreenState`；Composable 一次 collect 拿一致快照，不自己取系统时间 |

- 错误：读失败由 `Flow.catch` 落到 `HomeUiState.Error`/`HistoryUiState.Error`/`SettingsUiState.Error` 并给"重试"；写失败把 `PeriodEditException` 映射成字符串资源进 Snackbar。
- 刷新：Room Flow 自动重发；首页靠 `refreshRequests` + `flatMapLatest` 重取并跨零点定时刷新；日历靠 `refreshAllCachedMonths()`；首页、历史与提醒相关设置写成功后重排提醒，日历只靠启动与每日维护闹钟。

## 4. 数据模型与表

结论：三张表；`cycles` 一对多 `daily_records` 且级联删除；`settings` 永远只有一行。

| 表 | 字段与约束 |
|---|---|
| `cycles` | id 自增主键；`start_date`（索引）、`end_date`（索引）；`cycle_length` / `period_length` / `average_flow_level` 可空；`is_completed`；`created_at`、`updated_at` |
| `daily_records` | id 主键；`date` **唯一索引**；`cycle_id` FK → `cycles.id`，**ON DELETE CASCADE**（索引）；`is_period`（索引）；`flow_level`、`symptoms`（逗号分隔枚举名）、`mood`、`note` |
| `settings` | `id = 1` 单行；31 列：周期/经期默认值与上下限、`luteal_phase_default`、7 类通知开关与时间、主题、应用锁、隐私、language、onboarding_version、updated_at；含两个历史列 `glass_appearance`、`liquid_lens` |

- 枚举落库：`Mood`(5 项)、`Symptom`(12 项)、`FlowLevel`(3 项) 一律存 `name()`；`symptoms` 多个用 `,` 连接，读取时未知名称逐项跳过；新增枚举项只能追加在末尾。
- 类型转换：`LocalDate`/`LocalDateTime` ↔ ISO 字符串（`LocalDateConverter`、`LocalDateTimeConverter`）；`settings.updated_at` 用毫秒 `Long`。
- 版本：Room `version = 15`，1→15 的显式迁移全部写在 `DatabaseModule`；JSON 导出格式 `version = 1`。
- 语义：`is_completed = false` 即"进行中经期"；`cycleLength` 在开始下一周期时按 startDate 差值回填，`periodLength` 在结束经期时按记录数回填。

## 5. 预测算法 CyclePredictionEngine

结论：纯函数预测引擎，输入 `cycles` + `daily_records` + `settings` + `today`，无 Android 依赖；无周期返回 `null`，其余情况总能给出默认值兜底的预测。

| 步骤 | 做法 |
|---|---|
| 1 序列 | 周期长度 = 相邻 `startDate` 差值，先过滤到 15..60 天；经期长度取 `cycle.periodLength`，否则该周期 `isPeriod` 记录数，保留 1..15 |
| 2 去离群 | 样本 ≥4 时做 IQR 过滤（Q1−1.5·IQR ~ Q3+1.5·IQR） |
| 3 加权 | 指数加权平均，第 i 个样本权重 `0.5^(n-1-i)`，越近越大 |
| 4 收缩 | 样本不足时向默认值收缩：n≥5→1.0、4→0.85、3→0.7、2→0.55、1→0.4 |
| 5 夹取 | 结果夹进设置区间（默认周期 21..35、经期 3..7）；`autoCalculateCycle = false` 时直接用默认值 |
| 6 基准 | `nextStart = 最近一次 startDate + 预测周期长度`；`nextEnd = nextStart + 预测经期长度 − 1` |
| 7 排卵/易孕 | `ovulation = nextStart − 黄体期`（钳制 10..16，默认 14）；排卵窗 ±3 天，易孕窗 ±5 天 |
| 8 置信度 | 样本 <2 → 0.5；否则 `n/(n+1) × (1 − min(变异系数, 0.5))`，钳制 0.1..0.95；≥0.8 高、≥0.5 中、其余低；首页样本 <2 时不显示 |
| 9 相位 | 当天有经期记录 → 经期；进行中周期 → `buildPhaseWindows` 四段（经期/卵泡/排卵/黄体，各至少 1 天、完整覆盖 1..周期长度）；预测模式 → 先排卵窗、再易孕窗、再预测经期，其余安全期 |
| 10 推迟 | 今天已有经期记录 → 不判定；进行中周期超预测长度、或预测模式下已过 `nextStart`，返回推迟天数；经期超过预测长度 +2 天，首页提示"是否已结束" |

边界情况：无历史时用默认 28/5、置信度 0.5；IQR 样本 <4 不做过滤；周期被钳到 ≥4 天才切相位；序列过滤 + 区间夹取保证脏数据不会把预测拉出合理范围。

## 6. 导航

结论：Navigation 3 + 类型安全 `NavKey`；每个顶层 tab 一条独立回退栈；宽屏 list-detail，窄屏单栏。

- 目的地：`sealed interface Screen : NavKey` + `@Serializable`。顶层只有 `Home`、`Calendar`、`Statistics`（`TopLevelScreens`）；其余页面（`History`、`Settings` 及 4 个设置子页、`DeveloperOptions`、`AppLock`/`Onboarding`/`InitialSetup`）都通过压栈或整体替换进入。
- `HistoryDetail(cycleId)` 只带 id，详情按 id 从数据流重取——进程恢复或外部导入后仍自洽。
- `TopLevelBackStack` 为每个 tab 保存独立 `NavBackStack`；`NavDisplay` 只组合"起始栈 + 当前栈"，其余栈状态由 `SaveableStateHolder` 保存。
- 切 tab：`navigateToTopLevel` 保留各栈历史；`navigateToTopLevelRoot` 额外把目标栈弹回根部（要立刻看到该 tab 首页动作时用）。
- 返回：当前栈有子页→出栈；在非起始 tab 根部→切回 `Home`；已在 `Home` 根→交系统退出。`resetTo`/`replaceWith` 清空所有栈（引导完成、锁屏接管）；解锁用 `restoreCurrentStack` 回锁定前位置。
- 持久化：`rememberSerializable` + `NavBackStackSerializer`，配置变更与进程死亡后恢复每个 tab 的栈。
- list-detail：`Settings` 与 `History` 注册 `ListDetailSceneStrategy` 的列表/详情 metadata；只有 Tablet 形态（WSC 宽 Expanded 且高非 Compact）才注册策略，其余自动单栏。返回行为用 `PopUntilContentChange`（"列表+详情"和"列表+占位"是不同内容）。
- list-detail 下历史再点另一条：先出栈再入栈，表现为"替换详情"，返回回列表而不是逐个回看。
- 模态：PIN 设置用 `AdaptiveSheet`（手机底部抽屉、平板居中对话框），由窗口尺寸类决定，不占导航栈。
- 预测性返回：`NavDisplay` 的 predictive pop 默认无转场，详情页由 `PredictiveBackCard` 自己画卡片收拢；手势状态由 `NavigationEventTransitionState.InProgress` 驱动，左边缘滑入靠右收、右边缘滑入居中收；普通返回仍走滑动转场。
- 导航 chrome：宽 <600dp 用底部导航栏（含手势条 inset），≥600dp 用左侧 `NavigationRail`；全屏流程页与设置流程页收起 chrome。
- 转场分工按 entry metadata：`SlideInFromRightMetadata`（进入/普通返回滑动）、`CardPopMetadata`（详情类预测返回交卡片，转场 none）、`LockTransitionMetadata`（上锁瞬间无动画、解锁淡入+缩放）。

## 7. 依赖注入

结论：Hilt 单例图，模块只负责建库与 DAO；仓库与 UseCase 主要靠构造注入。

| 模块 / EntryPoint | 提供 |
|---|---|
| [DatabaseModule.kt](../app/src/main/java/com/example/periodvibe/di/DatabaseModule.kt) | `AppDatabase`（库名 `period_vibe_database`，挂 1→15 迁移）+ 3 个 DAO；用 `@ApplicationContext` 建库 |
| `RepositoryModule` | 空模块；仓库都是 `@Singleton` 构造注入 |
| `UseCaseModule` | 显式绑定 `GetCalendarDataUseCase` 单例；其余 UseCase 构造注入 |
| `SettingsEntryPoint` | 备用入口（当前无调用方） |
| `WidgetEntryPoint` | 桌面组件取 `GetHomeDataUseCase` 与 `SettingsRepository` |
| `TestEntryPoint`（androidTest） | 测试取 DAO 与 `SecurityRepository` 造数/清状态 |

- `@ApplicationContext` 使用点：Room 建库、`SecurityRepository` 的 SharedPreferences/Keystore、`NotificationScheduler`/`AlarmScheduler` 的 AlarmManager、`WidgetUpdater` 广播、导入导出的 SAF，以及 §2 那 3 个 ViewModel。
- 没有自定义 Dispatcher 模块：Room 用自己的执行器，调度器内部 `withContext(Dispatchers.IO)`，`PeriodVibeApplication` 另开 `SupervisorJob() + Dispatchers.IO` 的应用级 scope。
- 测试替换：[InMemoryDatabaseModule.kt](../app/src/androidTest/java/com/example/periodvibe/test/InMemoryDatabaseModule.kt) 用 `@TestInstallIn(replaces = [DatabaseModule::class])` 换成内存 Room。

## 8. 后台与通知

结论：没有 WorkManager，全部用 `AlarmManager` + `BroadcastReceiver`；没有精确闹钟权限时降级为非精确。

- [AlarmScheduler.kt](../app/src/main/java/com/example/periodvibe/utils/AlarmScheduler.kt)：单次提醒用 `setExactAndAllowWhileIdle`（有权限时）否则 `setAndAllowWhileIdle`；每日重复用 `setInexactRepeating(INTERVAL_DAY)`；另有一个每天 03:00 的"维护闹钟"，只重排不发通知。
- 已安排时间记在 SharedPreferences `period_vibe_alarms`（AlarmManager 无公开反查 API），设置页据此显示"下次提醒"；排期时把过期时间点按预测周期长度向后滚到未来（最多 24 个周期），长期不开 App 也能续排。
- 重排时机：App 启动、通知授权回调、首页/历史写库成功、提醒相关设置保存、开机/应用更新（`BootReceiver`）、每天 03:00（`RescheduleReceiver`）、改日期/时间/时区/语言（`WidgetRefreshReceiver`）。

| 通知类型 | 触发时机 | 依赖预测 |
|---|---|---|
| `PERIOD_START` | 预测经期前 N 天 | 是 |
| `PERIOD_END` / `PERIOD_DUE` | 预测经期末日 / 当天 | 是 |
| `OVULATION` | 排卵日前 N 天 | 是 |
| `FERTILE_START` | 易孕窗首日 | 是 |
| `PAD_CHANGE` | 经期窗口内每天 | 是 |
| `MISSED_LOG` | 每天固定时间 | 否 |

- 权限与降级：Android 13+ 启动时请求 `POST_NOTIFICATIONS`；通知或渠道被关 → 提醒页横幅；无精确闹钟权限 → 横幅 + 跳 `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`，提醒仍响但不准点；电池优化 → 只检查并跳系统白名单页（不申请 `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`）。
- 通知与组件：`NotificationReceiver` 发到渠道 `period_reminder_channel`（id 1..7），隐私模式换通用文案；Glance 桌面组件状态由 `WidgetUpdater` 写入 GlanceState，`PeriodVibeWidget` 用 `currentState()` 渲染，隐私模式显示遮罩、无数据显示空态。

## 9. 导入导出

结论：JSON 是完整备份，CSV 是交换格式；导入分"覆盖/合并"两种模式，覆盖模式在单事务里执行。

- 导出：SAF `ACTION_CREATE_DOCUMENT`，文件名 `period_vibe_backup_yyyyMMdd_HHmmss.json|csv`；导出一律把 id 置空，周期引用改写成 `cycle_start_date` / `cycle_date`。
- JSON 结构：`version`(=1)、`exported_at`、`cycles[]`、`daily_records[]`；Gson 用自定义 `LocalDate`/`LocalDateTime` 适配器，`symptoms` 是字符串数组。
- CSV：一个合并文件，含 `=== CYCLES ===` 与 `=== DAILY_RECORDS ===` 两段；表头分别为 9 列和 7 列（**不含 symptoms/mood/note**，CSV 往返会丢富字段）。
- 类型嗅探：`{` → JSON；含 `=== CYCLES ===` → 合并 CSV；表头含 `start_date`+`end_date` / `is_period` → 单段 CSV；否则 UNKNOWN。JSON 解析失败会回退尝试 CSV。
- 校验点（JSON）：`version` 必须为 1；周期 `start_date` 不得重复；记录 `date` 不得重复；`FlowLevel` 必须可解析。未知 `Symptom`/`Mood` 名逐项跳过（向后兼容）。
- 自动补录（JSON）：已完成周期若 `endDate − startDate + 1 == periodLength`，导入时为缺失日期补 `isPeriod` 记录，数量回传为 `filledRecordCount`。
- 覆盖模式：`database.withTransaction` 内清空再插入，失败整体回滚，避免旧数据全丢。
- 合并模式：只插入 startDate/date 不存在的行，按 startDate 重映射 cycleId；不覆盖、不提示字段冲突。
- 防呆：待导入数据为空直接报错，避免覆盖模式清空现有数据；CSV 单行解析失败降级为 warning，允许部分成功。
- 写库成功后统一重排通知；SAF 打开期间 `AppLockGuard.isSystemPickerActive = true`，返回时不会被要求重新解锁。

## 10. 安全与隐私

结论：应用锁是"PIN/生物识别 + 失败递增锁定 + 宽限期"；数据加密只覆盖 PIN，库本身不加密。

- PIN：4 位；用 AndroidKeystore 的 AES/GCM 密钥加密后存普通 SharedPreferences（`secure_prefs`）；启动时若存在旧的 EncryptedSharedPreferences 会迁移并清空。
- 解锁：PIN 或系统 `BiometricPrompt`（只用 `BIOMETRIC_STRONG`，不用设备凭证，避免刚解锁设备时直接放行）。
- 失败锁定：连续 5 次失败后进入锁定，时长 60s 起逐次翻倍、封顶 30 分钟；倒计时由 ViewModel 每秒刷新，锁定期忽略输入且不自动弹生物识别。
- 宽限期：`appLockDelayMinutes`（0=立即）。切后台即置未解锁，回前台在宽限内自动恢复，超时才要求验证。
- 配置变更：横竖屏/折叠/深浅色会重建 Activity，靠进程级 `AppLockGuard` 保留解锁态与解锁时刻；进程被杀则冷启动必须重新验证。
- SAF 豁免：打开系统文件选择器前标记 `isSystemPickerActive`，返回时不清解锁态。锁定前的页面栈会被保存，解锁后回到原位置。
- 忘记 PIN：唯一出路是"重置应用锁 + 清除全部数据并回引导页"（`resetAppLock` 同时关闭 appLock/biometric，避免死循环）。
- 防截屏：应用锁或隐私模式任一开启即加 `FLAG_SECURE`，最近任务缩略图被遮蔽。
- 隐私模式：通知标题/正文与桌面组件都替换为通用文案/遮罩。
- 备份：`allowBackup=false` + `backup_rules`/`data_extraction_rules`，数据不随系统备份外流。

## 11. 测试架构

结论：JVM 单测覆盖逻辑与状态机，androidTest 覆盖真实 App 的交互链路；两者共享同一套 domain。

| 层 | 技术与规模 | 覆盖 |
|---|---|---|
| JVM 单测 | JUnit4 + MockK + coroutines-test（Turbine 局部使用），35 个文件 | 预测引擎与模型、Mapper、Repository（MockK + `runTest`）、UseCase、ViewModel 状态机、`TopLevelBackStack`/list-detail 判定、导入导出、闹钟/通知调度、日期格式 |
| androidTest | Hilt Testing + Compose UI Test + 内存 Room，27 个文件（含基类/规则） | 记录增删改、经期结束/补记/改起止、历史左滑删除、统计、引导、应用锁 PIN、预测性返回手势、设置隐私、Room 约束与级联 |

- `HiltUiTestBase` 规则顺序：`HiltAndroidRule` → `TestEnvRule` → `SeedRule` → `createAndroidComposeRule<MainActivity>`；`@Before` 清安全状态并复位 `AppLockGuard`。
- 测试环境：`HiltTestRunner` 用 `HiltTestApplication`；`InMemoryDatabaseModule` 替换 `DatabaseModule`；`TestEnvRule` 固定 zh-CN、关闭系统动效（记录并在结束时恢复，含僵死恢复标记）、自动授予通知权限。
- 种子数据：`seedDefaultSettings` / `seedActiveCycle` / `seedCompletedCycle(s)`；断言选择器优先中文文案与 `contentDescription`。
- JVM 单测开启 `unitTests.isReturnDefaultValues = true`，Android 框架调用返回默认值，纯逻辑可脱离设备运行。

## 12. 关键取舍与已知坑

1. 分层是"按包"而非严格 Clean：UseCase 依赖 data 的具体仓库类（无接口）；domain 模型带 `@Immutable`（Compose runtime），`CyclePhase` 甚至携带颜色 hex 字符串。
2. 反向依赖：`CycleRepository`/`SettingsRepository` 直接调 `ui.widget.WidgetUpdater`，data 层知道 UI 组件；每次写库都会同步刷新桌面组件。
3. CSV 只导出 7 列（缺 symptoms/mood/note），CSV 往返会静默丢数据；完整备份请只用 JSON。
4. 合并模式按日期跳过、不做字段级合并，也不提示冲突；同一天不同内容以现有数据为准。
5. 精确闹钟/电池优化只能"提示 + 降级"，国产 ROM 清后台后提醒仍可能丢；调度异常大多被 catch 成 logcat，失败对用户不可见，只能靠设置页"下次提醒"核对。
6. 设置是单行表，`saveSettings` 读-改-写且无版本号/事务；多个入口并发写同一行理论上会互相覆盖，改设置相关逻辑时要避免"读旧值再整体写回"。

## 新人上手顺序

1. 先读 [code-guide.md](code-guide.md) 与本文，跑一次 JVM 单测确认环境可用。
2. 从 `data/local` 三张表与三个 Mapper 入手，搞清"实体 ↔ 域模型"。
3. 顺着 `GetHomeDataUseCase` → `CyclePredictionEngine` → `HomeViewModel` 走一遍完整链路。
4. 看 [PeriodVibeNavHost.kt](../app/src/main/java/com/example/periodvibe/navigation/PeriodVibeNavHost.kt) 与 `TopLevelBackStack`，理解 tab 栈、list-detail、预测性返回。
5. 最后读 `NotificationScheduler` 与 `SettingsViewModel`，再跑一个 `HiltUiTestBase` 的 UI 用例（如 `HomeCtaTest`）。

# Period Vibe 历史记录页 · Material Design 3 Expressive 审查报告

审查对象：`ui/history/`（`HistoryExpressiveScreen.kt`、`HistoryViewModel.kt`）+ 其连带依赖 `ui/components/PeriodDateDialogs.kt`（补记经期 / 调整起止日）、`ui/components/AppMenu.kt`、`navigation/PeriodVibeNavHost.kt`（导航轨与底栏让位）、`ui/theme/`（Color / CardStyles / AppType / Spacing / Theme）
审查依据：Material Design 3 与 M3 Expressive 指南（m3.material.io / developer.android.com）、WCAG 2.1 AA、Android 无障碍与自适应窗口指南、本仓 `docs/色彩体系-M3令牌表.md` 与 `ui/theme/CardStyles.kt` 的形状语言
审查方式：只读代码 + 全部着色组合对比度复算（脚本实测，数字见第 6 节）+ 断点与窗口类交叉核对（含 80dp 导航轨占位）+ 200% 字号的排版推算
审查日期：2026-11-23
审查范围外：数据正确性（周期长度 / 经量统计口径）、导入导出、`StatisticsExpressiveScreen` 自身的既有问题（第 5 节仅在与本页指标重复处引用）

> ## 实施状态：全部 17 项已落地（2026-11-23）
>
> 6 项必改、7 项应改、4 项可改全部实施；`./gradlew :app:compileDebugKotlin` 与
> `:app:testDebugUnitTest` 均通过（BUILD SUCCESSFUL，无新增编译告警）。
> 逐项对照见文末**第 10 节**，与首轮方案不同的 7 处也在第 10 节单独说明
> （其中两项来自产品裁定：顶栏动作改「选择」、**不**加"跳分析页"的出口）。
> 本文其余部分保留为**改造前的基线记录**，不要按其中的"现状"描述理解当前代码。

---

## 1. 一句话结论

**结构是对的，表达够克制，收口还没做完。**

这一版没有靠"大圆角 + 粉底 + Material 图标"假装 Material：唯一的高饱和容器（`primaryContainer` 概览卡）+ 平静的 `surfaceContainerLow` 卡面 + 大字号统计，确实构成了单一焦点；组件选择全为 M3（`LargeFlexibleTopAppBar` / M3 上下文顶栏 / `Checkbox` 选择行 / `AlertDialog` / `LoadingIndicator` / `Menu`）；长按不直接删、破坏性动作走确认框、多选编辑态接管系统返回——这些判断都是对的。

问题集中在四处：

1. **自适应用了两把尺子**：顶栏按*窗口*宽 720dp 判断、内容按*内容*宽 720dp 判断，窗口 720–799dp 时**整页没有标题**（必改 1）；
2. **没有错误态**：读库失败要么永久转圈，要么在 `viewModelScope` 里直接崩（必改 2）；
3. **语义与可发现性**：一页三种「编辑」、补记入口是一个无标签图标、空态恰恰漏掉最该给的「补记过去的经期」（必改 3、4）；
4. **令牌纪律没走完**：`AppType` 没接入（6 处就地改字号）、17 处动效时长绕过 `motionScheme`、逐日经量只靠透明度编码且最浅一档 **2.17:1**（必改 5、6；应改 2）。

**审查判定：不通过（自审 10/16，见第 7 节）。** 无 0 分项、无组件家族误用、无 M2 混用——属于"改一轮可放行"，不是推倒重来。

---

## 2. 产品与信息结构（审查时采用的假设）

| 项 | 判断 |
|---|---|
| 平台 | Android（Jetpack Compose + material3 1.5.0-alpha18，根主题已启用 `MaterialExpressiveTheme` + `MotionScheme.expressive()`） |
| 进入方式 | 日历页 → 历史（`navigateToDetail`，`SlideInFromRightMetadata` 整页滑入），**不是**一级 tab |
| 用户目标 | ① 找回某次经期/某天的记录 ② 核对周期长度是否正常 ③ 修正录错的日期 |
| 首屏主任务 | 浏览 + 展开某次经期（判定为"读"，不是"写"） |
| 次要任务 | 补记过去的经期、调整某次经期起止日、编辑/删除单日记录、批量删除 |
| 顶层动作 | 无（本页不产出数据，只有修正） |
| 窗口 | 手机竖屏（Compact）、手机横屏（WideCompact）、折叠展开 / 平板（Wide / Tablet）；宽 ≥600dp 时左侧有 80dp 导航轨 |
| 输入 | 触摸为主；长按是"多选"的增强路径，不是唯一路径（顶栏另有入口） |
| Expressive 是否恰当 | **恰当**。健康类回顾页适合"一个英雄数字 + 平静列表"，本页也确实只用了概览卡这一个强表达点 |

---

## 3. 符合 M3 / M3 Expressive 的部分（保留，勿在改动中破坏）

| # | 事实 | 位置 |
|---|---|---|
| 1 | 顶栏形态随状态与机位切换：浏览态 `LargeFlexibleTopAppBar`（大标题 + 副标题随滚动收起）、矮窗/双栏降级单行 `TopAppBar`、编辑态换成 M3 上下文顶栏（✕ + 「已选择 N 个」+ 破坏性删除），换形走 `AnimatedContent` | `HistoryExpressiveScreen.kt:226-343` |
| 2 | 编辑态是真正的 M3 选择行：`toggleable(role = Role.Checkbox)` + `secondaryContainer` 选中底 + 同族勾选框，勾选框 `clearAndSetSemantics` 后由整行合并语义承担 | `:1081-1141` |
| 3 | 破坏性动作双层防护：长按**不**直接弹删除（先进多选），删除一律走 `AlertDialog` + `error` 色文字按钮 | `:379-383, 527-539, 1643-1675` |
| 4 | 展开/收起对读屏可见：`stateDescription`（已展开/已收起）+ `onClickLabel`（展开/收起）挂在同一个合并节点上 | `:1057-1062, 1119-1121` |
| 5 | 分组语义正确：年份是 `heading()`、周期卡不是；分组头用「年份 + 分隔线 + 计数」，读屏可按标题逐年跳转 | `:984-1020` |
| 6 | 信息不是装饰：卡面直接给出"周期长度"（旧版只有经期天数），经期节奏点带是数据指纹而非插图 | `:1206-1231, 1361-1390` |
| 7 | 形状族分工清楚：概览 34dp 超椭圆 / 列表卡 24dp 超椭圆 / 标签胶囊 / 圆形瓷贴，形状对比承担层级，不靠阴影堆 | `:792, 1098, 1352, 1571`；`CardStyles.kt:83-107` |
| 8 | 宽窗不是拉伸：≥720dp 双栏（左概览常驻、右列表独立滚动）、内容限宽 1100、编辑态列表另限 640 居中 | `:158-160, 578-647` |
| 9 | 颜色全走语义角色：`surface` / `onSurface` / `onSurfaceVariant` / `primaryContainer` / `secondaryContainer` / `outlineVariant` / `error`，全文件无字面色值（唯一例外是记录行里占位用的 `Color.Transparent`） | 全文件 |
| 10 | 三态齐备且交接干净：加载 / 空 / 有数据，`hasData` 变化只做一次 `Crossfade`，不叠"镜头交接"式多段动效 | `:349-404` |
| 11 | 触摸目标达标：顶栏图标钮 48dp、`Checkbox` 48dp、`TextButton` 经 `minimumInteractiveComponentSize` 撑到 48dp、空态 CTA显式 `heightIn(min = 48.dp)` | `:1601-1606, 1295-1309` |
| 12 | 行内菜单与全站同一支：24dp 圆角、`surfaceContainerHigh`、行高 ≥52dp、破坏项走 `error` 且文案写明后果 | `AppMenu.kt:44-97` |

---

## 4. 必改（阻断发布，6 项）

### 必改 1 · 窗口 720–799dp 时整页没有标题（顶栏与内容用了两把尺子）

**证据**：两处同值不同义的断点。

```kotlin
// 顶栏（:226）：按【窗口】宽判断
val wideLayout = LocalConfiguration.current.screenWidthDp >= 720
// 内容（:573）：按【内容】宽判断
val wide = maxWidth >= 720.dp
```

而窗口 ≥600dp 时左侧常驻 80dp 导航轨（`PeriodVibeNavHost.kt:570`、`PeriodNavigationRail.kt:26`），内容宽 = 窗口宽 − 80。于是：

| 窗口宽 | `wideLayout`（顶栏） | 内容宽 | `wide`（内容） | 结果 |
|---|---|---|---|---|
| 600–719 | false | 520–639 | false | 顶栏给页名 ✅ |
| **720–799** | **true → 顶栏 title = `Unit`**（`:304`） | **640–719** | **false → 不画 `HistoryPageHeader`** | **整页无标题** ❌ |
| ≥800 | true | ≥720 | true | 左栏 `HistoryPageHeader` 给页名 ✅ |

**后果**：在 800×1280 平板竖屏、展开态折叠屏、ChromeOS 分屏这些**最常见的宽窗场景**里，页面上没有任何"历史记录"字样——用户只知道从日历点进来了，不知道自己在哪一级；读屏也没有页面标题可播报（该 `Unit` 分支连空 `Text` 都没有）。

**改法**：只留一把尺子，并且是**内容宽**。

```kotlin
// 唯一断点：内容宽（窗口宽 − 导航轨）
val railWidth = if (LocalNavRailVisible.current) 80.dp else 0.dp
val contentWidth = LocalConfiguration.current.screenWidthDp.dp - railWidth
val twoPane = contentWidth >= 720.dp

val useLargeTopBar = hasData && !isEditMode && !compactHeight && !twoPane
// ...把 twoPane 传进 HistoryDataBody，删掉里面的 maxWidth >= 720.dp 重算
```

顺带把 `:304` 的 `wideLayout && hasData -> Unit` 改成"双栏时才留空"，并保留一个 `contentDescription`/空语义兜底，避免出现"顶栏存在但既无文字也无语义"的第三种状态。

---

### 必改 2 · 没有错误态：读库失败要么永久转圈，要么直接崩

**证据**：`HistoryUiState` 只有 `Loading` / `Success`（`HistoryViewModel.kt:319-330`）；`loadHistoryData()` 直接 `getHistoryDataUseCase().collect { }`（`:82-96`），**没有 `catch`、没有 `retry`**。

**后果**：

- Room / IO 抛异常时，`viewModelScope.launch` 里的未捕获异常走默认处理器 → **崩溃**；
- 若异常被上游吞掉而不发射，`historyData` 永远停在 `Loading` → 页面上是一个 200ms 后才出现、永远转下去的 `LoadingIndicator`（`:1619-1641`），切走再回来仍然是它（ViewModel 是 destination 作用域）；
- 单条操作的错误只走 Snackbar（`:197-201`），而**首屏读失败没有任何出口**。这违反 M3 对"错误态必须给出恢复路径"的要求。

> 首页在上一轮报告里被列为必改 2 的同一个问题，这里**没有修**：`HistoryViewModel` 仍是 `Loading` / `Success` 两态。

**改法**：

```kotlin
sealed class HistoryUiState {
    object Loading : HistoryUiState()
    data class Error(@StringRes val messageRes: Int) : HistoryUiState()   // 新增
    data class Success(...) : HistoryUiState()
}

getHistoryDataUseCase()
    .catch { _historyData.value = HistoryUiState.Error(R.string.error_load_failed) }
    .collect { ... }

fun retry() = loadHistoryData()
```

错误体给三件套：一句原因 + **重试**（`FilledTonalButton`）+ 备用出口（「去日历看这段时间」或「补记一次经期」）。不要整屏只留一个图标。

---

### 必改 3 · 一页三种「编辑」，补记只剩一个无标签图标

**证据**：同一个字符串 `history_edit`（「编辑」/ "Edit"）被三种动作共用：

| # | 动作 | 实际行为 | 位置 |
|---|---|---|---|
| 1 | 顶栏 `Edit` 图标钮 | 进入**多选**模式 | `:503-512` |
| 2 | 卡片长按的 `onLongClickLabel` | 进入**多选**并选中该卡 | `:1063, 1091-1092` |
| 3 | 记录行溢出菜单第一项 / 行的 `onClickLabel` | **编辑这一天的记录** | `:1418, 1519` |

同时「补记经期」是顶栏第二个图标钮（`Icons.Rounded.History`，`:516-524`）：在一个**就叫"历史记录"的页面**上放 History 图标，视觉上读作"历史分组"，而且 Compose 的 `IconButton` 默认不弹 Tooltip——**明眼用户完全看不到它的名字**，只有 TalkBack 能听到。

**后果**：读屏用户在一页里听到三次「编辑」，三次结果不同；「补记过去的经期」这个对本页最重要的补救入口，对明眼用户是隐形的（空态还进一步放大了这个问题，见必改 4）。这是语义错配，不是文案偏好。

**改法**：

1. 顶栏动作改名「选择」（`history_select` / "Select"），图标换 `Icons.Rounded.Checklist`；长按标签同步改为「进入多选」（`history_enter_multiselect`）。保留记录行菜单里的「编辑」不动。
2. 「补记」从图标钮改为**带文字的入口**：顶栏溢出菜单一项（`AppMenuItem(text = "补记过去的经期", leadingIcon = Icons.Rounded.HistoryAdd)`），或保留图标钮但包 `TooltipBox`（长按显示名称）。M3 的规则是"图标钮只承担约定俗成的动作"，补记不属于此类。
3. 若产品坚持顶栏两个图标，至少给「补记」换一个语义明确的图标（`EditCalendar` / `HistoryToggleOff` 之类"往过去补"的形态），别用 History。

---

### 必改 4 · 空态没有「补记过去的经期」，只有"记录今天"

**证据**：`HistoryEmptyState` 只有一个 `Button`「记录」（`:1601-1614`），调 `viewModel.showRecordSheet()` → `RecordSheetM3(hasCurrentCycle = false)`，落库路径是"从今天开一个新周期"。补记入口只在顶栏那个无标签图标里。

**后果**：空态是**唯一**一种"用户有历史可补"的信号最强的场景（刚装 App、从别处迁移、之前记录丢失）。这时给用户的唯一动作是"从今天开始记"，而没有"我上个月 5 号来过"的路径——而后者才是他们真正想做的事。用户会以为 App 不支持补记，然后放弃。

**改法**：空态给双动作，主次分明：

```
[  96dp 圆形瓷贴（现有）        ]
        暂无记录
  记录您的第一次经期，开始了解身体的节奏

   [ + 记录今天的经期 ]      ← Filled Button（主）
   [ 补记过去的经期   ]      ← OutlinedButton（次）
```

补记直接复用 `viewModel.showBackfillDialog()`；`initialDate = now.minusDays(30)` 这个默认值顺手从屏幕层（`:469`）挪进 ViewModel/对话框，让"补记默认区间"这条业务口径只存在于一处。

---

### 必改 5 · 逐日经量只靠透明度编码，最浅一档 2.17:1

**证据**：`RhythmDotStrip`（`:1361-1390`）与记录行的经量点（`:1433-1447`）用**同一个色相 + 同一尺寸**、仅靠 alpha 区分经量：

```kotlin
private fun flowDotAlpha(level: FlowLevel?): Float = when (level) {
    FlowLevel.LIGHT -> 0.40f
    FlowLevel.MEDIUM -> 0.70f
    FlowLevel.HEAVY -> 1f
    ...
}
```

实测（见第 6 节）：

| 档位 | 浅色 | 深色 | 非文本阈值 |
|---|---|---|---|
| 量少 @0.40 | **2.17:1** | **2.71:1** | 3.0 ❌ |
| 量中等 @0.70 | 4.05:1 | 5.41:1 | 3.0 ✅ |
| 量多 @1.00 | 6.32:1 | 9.65:1 | 3.0 ✅ |

**后果**：两层问题。

1. **对比度**：最浅一档在两种主题下都低于 3:1，低端屏/强光下"量少"的日子几乎看不见——而那段点带的意义正是"这次经期哪几天量少"。
2. **单通道编码**：三个档位只有一个视觉变量（透明度），违反 WCAG 1.4.1（不只靠颜色/深浅传达信息）。而且如果把 alpha 提到能过 3:1 的 0.60（3.31 / 4.34:1），与 0.70 之间只剩 **1.13:1**——**用 alpha 表达三档在数学上走不通**。

**改法**：换第二通道，别再调 alpha。

```kotlin
// 点径表达经量（4 / 7 / 10dp），透明度固定在 0.78 保证 ≥3:1
val dotSize = when (level) {
    FlowLevel.LIGHT -> 5.dp
    FlowLevel.MEDIUM -> 8.dp
    FlowLevel.HEAVY -> 11.dp
    null -> 5.dp
}
```

点带整体仍可 `clearAndSetSemantics {}`（展开后每日记录里有文字），但点带所在卡片需要一句汇总描述，例如给 `RhythmDotStrip` 加 `contentDescription = "经期 5 天，其中 2 天量多"`——本页已有 `averageFlowLevel`，汇总成本极低。

---

### 必改 6 · 200% 字号下三栏统计的标签必然被截断

**证据**：`OverviewStat` 的标签是 `labelSmall` + `maxLines = 1` + `overflow = Ellipsis`（`:933-939`），数值又同时 `maxLines = 1, softWrap = false`（`:919-921`）；三栏用 `weight(1f)` 均分（`:844-872`）。

360dp 竖屏推算：内容 320 − 卡内边距 48 − 栏间距 20 = 252 → **每栏 84dp**。

| 字号 | 「平均经期」宽度 | 结果 |
|---|---|---|
| 100%（11sp） | ≈44dp | 完整 ✅ |
| 200%（22sp） | **≈88dp > 84dp** | 截成「平均经…」❌ |

英文更糟：`Avg period` 在 200% 下约 95dp，同样截断。数值行也一样——`26–33` 在 200% 下约 90dp 已超过栏宽，`softWrap = false` 会让它横向溢出、把单位「天」挤到栏外（不是省略号，是直接画出去）。

**后果**：系统字号放到最大（老年人、视力障碍用户的常规设置）时，概览卡这张"全页唯一焦点"会退化成三行省略号——恰好是数据密度最高、最需要读清的部位。WCAG 1.4.4 要求放大到 200% 不丢内容。

**改法**：按 `fontScale` 换布局，而不是压字号。

```kotlin
val fontScale = LocalDensity.current.fontScale
if (fontScale >= 1.3f) {
    // 三行定义列表：标签在左、数值在右（Row + SpaceBetween），每行 ≥44dp
} else {
    // 现有三栏 Row
}
```

同时把这段排版收进 `AppType`（见应改 2），不要在第 6 处再写一个 `fontSize = 18.sp`。

---

## 5. 应改（7 项）与可改（4 项）

### 应改

**应改 1 · 概览卡与分析页的指标卡重复，且抢走了首屏。**

`HistoryOverviewCard`（`:768-895`）的四项指标与 `StatisticsExpressiveScreen` 的 `MetricSummaryCard`（`:731-769`）是同一组数据、同一组字符串（`history_total_cycles` / `history_avg_cycle` / `history_avg_period` / `history_cycle_range`）、同一个 `"–"` 区间写法。也就是说，用户在"分析"tab 已经看过一遍，这里又看一遍，而**代价是首屏 230–250dp**：竖屏下打开历史页，先看到的是分析数据，第一张周期卡被推到第二屏附近。

改法（二选一）：

- **A（推荐）**：概览降级成一条紧凑摘要带（「12 次 · 平均 28 天 · 区间 26–33」单行 `bodyMedium` + 一条分隔线），把 230dp 还给列表；详细趋势留在分析页，并给这条带子一个「查看分析」的文字出口。
- **B**：保留大卡，但明确它的职责是"这一段历史的读数"而不是"全局统计"——标题改成「这段记录」「2026 年」之类的局部口径，并在卡底给「查看分析」。**不要**两处都叫"概览/指标"却给同一组全局数字。

无论哪种，把三栏/四栏摘要抽成一个共用组件，别让两份 `avgCycleLength?.toString() ?: "--"` 继续并行演化。

**应改 2 · 令牌纪律两处未收口：`AppType` 没接入、动效时长绕过 `motionScheme`。**

| 位置 | 问题 | 改法 |
|---|---|---|
| `:751-755, 816-820, 912-916, 999-1002, 1150-1154, 1212-1216` | 6 处 `MaterialTheme.typography.x.copy(fontSize = …, lineHeight = …, letterSpacing = …)` 就地改字号。`ui/theme/AppType.kt` 已经是"类型阶梯 → 屏幕角色"的中间层，首页/日历都已接入，本页没有 | 在 `AppType` 补 4 个角色：`historyPageTitle()`、`historyAverageValue()`、`historyCardDateRange()`、`historyYearHeader()`、`overviewStatValue()`；只有真正随布局变化的字号（`compactHeight` 档）继续作参数传入 |
| `:253-254, 359, 596-597, 669-670, 1071, 1076, 1275-1276` | 17 处 `tween(120…240)` 字面量。根主题已设 `MotionScheme.expressive()`，但本页的自绘过渡全部绕开它——于是 M3 组件是 expressive 弹簧，页面自绘部分是线性 200ms，**同一屏两种动效语言** | 改成 `MaterialTheme.motionScheme.defaultSpatialSpec<Float>()` / `fastEffectsSpec<Float>()`（按 1.5.0-alpha18 的 API 名核实），或至少把时长收进本文件的命名常量，与 `TopBarSwapMillis` 同一处管理 |
| `:775-776` | `onPrimaryContainer.copy(alpha = 0.78f)` 是屏幕层手工合成（实测 7.73 / **4.83:1**，深色只剩 7% 余量）。这与本仓既定规则"取角色、不在屏幕层叠透明"（`PhaseTheme.kt` 头部注释、首页报告应改 7 第 4 行）相反 | 令牌层加 `onPrimaryContainerSupporting`（浅 tone 20 / 深 tone 88），屏幕取角色 |

**应改 3 · 卡片与页面的边界只有 1.13:1，分组几乎不可辨。**

`surfaceContainerLow`（#FFFBFB）压在 `surface`（#F4ECEC）上 = **1.13:1**，且卡片**无描边、无投影**（`:1097-1112`）。本仓是刻意把 Low 提到 tone 99 让卡片"高于页面"，但 1.13 已接近不可辨：卡片是**可点组件**，它的边界属于 WCAG 1.4.11 覆盖的"识别组件所必需的视觉信息"。

改法：给常态卡补 1dp `outlineVariant` 描边（与编辑态未选中卡一致，`:1100-1110`），或改用 `surfaceContainer`（tone 90）让明度差达到可辨档。注意 `outlineVariant` 本身对卡面只有 1.65:1，所以**描边只能作为"有边界"的提示，真正的分组仍要交给间距与形状**——别指望把描边加深到 3:1（那会变成表格线）。

**应改 4 · 删除失败时错误反馈被确认框压住，而且失败会清空用户的选择。**

两处：

- `deleteCycle` 失败时只设 `_errorMessage`，**对话框保持打开**（`:163-176` 只在成功时 `_showDeleteDialog.value = null`）。Snackbar 挂在页面 `Scaffold` 上（`:243`），而 `AlertDialog` 在独立窗口里、带 32% 遮罩——用户看到的是"点了删除，什么也没发生"，错误文字压在遮罩后面；
- `deleteSelectedCycles` 失败后仍然执行 `_selectedCycles.value = emptySet()` 与 `_isEditMode.value = false`（`:250-258`），**用户精心勾选的一批周期被清空**，得从头再勾。

改法：失败时把原因落到对话框内（`AlertDialog` 的 `text` 追加一行 `error` 色说明 + 保持按钮可用），或先关对话框再发带「重试」动作的 Snackbar；批量删除失败时**保留选择与编辑态**，只退出"确认框"。

**应改 5 · 进出编辑态有两次布局跳动。**

进编辑态时同时发生：概览卡收起（`:665-679`，`expandVertically` 220ms）、年份分组头消失（`:709-719`，立即）、底栏占位归零（宿主 `AnimatedVisibility` 只有 fade，200ms 后槽位塌掉 → `LocalBottomBarInset` 从 ~88dp 一帧内变 0，`:242`）。

**后果**：用户点了「选择」，卡片在手指下方整体上移约 250dp，200ms 后再跳一次（底部内边距收缩），滚动位置跟着变。这让"进入选择"读起来像页面重排，而不是状态切换。

改法：① 编辑态保留一个 48dp 的概览摘要条（而不是整块收起），把纵向位移压到一屏内可理解的范围；② 宿主底栏收起时给 `shrinkVertically`（或把 `LocalBottomBarInset` 做成动画值），让占位随动画归零而不是跳变。

**应改 6 · 「经期 N 天」胶囊与概览卡同色族，稀释了唯一焦点；且胶囊外观不可点。**

`:1187-1194` 每张周期卡都用 `primaryContainer` 做标签底色。页面声明"primaryContainer 是全页唯一的高饱和容器"（文件头注释 2），但列表里每一行都复制了一枚小号同族胶囊——焦点被摊平。另外这些胶囊是纯静态文本（`Surface` 无 `onClick`），而在本仓的形状语言里**胶囊 = 可交互**（按钮、chip、底栏选中透镜全是胶囊，见 `Shape.kt:23-30`），于是"看起来能点、点了没反应"。

改法：静态信息标签用低饱和的 `surfaceContainerHigh` + `onSurfaceVariant`（经量胶囊已经是这个写法，`:1196-1200`），把 `primaryContainer` 留给概览卡；或改成一个真正的 `AssistChip`/`SuggestionChip` 且真的可点（点开该次经期的每日记录——这也顺手给了"展开"一个冗余入口）。

**应改 7 · 文案与占位：大标题副标题无信息量、区间没有"最短–最长"说明、数字未本地化、4 条死字符串。**

- `history_large_sub`「每一段节奏，都被温柔记下」（`:267-276`）：M3E 的 `subtitle` 槽位是**承载第二层信息**的，这里放了一句纯装饰文案，而真正的读数在下方卡里。建议改成功能性副标题：「共 12 次经期 · 平均 28 天」，或「2026 年 · 12 次」。
- `rangeText`（`:785-789`）只给 `26–33`，没有任何"最短在前"的说明；两处（本页与分析页）都用 en dash，中文里读作"26 到 33"，语义正确但不自明。建议标签写成「最短–最长」或值写成「26–33」（样本量小的时候还可以标 `n=7`）。
- `state.avgCycleLength?.toString()`（`:815, 857`）没有本地化数字（阿拉伯语/印地语环境会渲染成拉丁数字，且不受系统数字偏好影响）；占位符 `"--"`（`:787-789`）是硬编码，应走字符串资源。
- 死字符串：`history_unit_count`、`history_period_days`、`history_period_length`、`history_cycle_length`（`strings.xml:334, 340-342`）在两种语言里都已无人引用——是旧 iOS 版遗留。

### 可改

**可改 1 · 加载态只有指示器，没有文字。** `:1619-1641` 空白页 + 48dp `LoadingIndicator`；首页同期是"指示器 + 加载中…"。补一句文案，成本一行。

**可改 2 · 页面标题不是 heading。** `HistoryPageHeader`（`:748-766`）与 `LargeFlexibleTopAppBar` 的 title 都没有 `heading()`，而「记录概览」和年份都有。读屏"按标题跳转"会跳过页面名，直接落到概览。给两处 title 加 `Modifier.semantics { heading() }`。

**可改 3 · 进页面时顶栏先矮后高。** `useLargeTopBar` 依赖 `hasData`（`:228`），而 `Loading` 期间 `hasData = false` → 首帧渲染单行 `TopAppBar`，数据到达后 morph 成大标题栏。首屏每次进入都闪一下。改法：大标题形态只看机位与编辑态（`!isEditMode && !compactHeight && !twoPane`），`hasData` 只用于 gate 动作图标。

**可改 4 · 概览统计的读屏顺序是「12 天 平均经期」。** `OverviewStat` 用 `semantics(mergeDescendants = true) {}`（`:907`）按子树顺序合并：数值 → 单位 → 标签。中文里定语后置听着别扭。加 `contentDescription = "$label $value$unit"` 或调整节点顺序（标签节点放前、用 `clearAndSetSemantics` 控制）。

---

## 6. 对比度实测（脚本复算，WCAG 2.1 相对亮度）

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| `onPrimaryContainer` / `primaryContainer`（概览标题、46sp 大数） | 13.28 | 7.23 | 4.5 | ✅ |
| `onPrimaryContainer@78%` / `primaryContainer`（概览支撑文字 11–14sp） | 7.73 | **4.83** | 4.5 | ✅（深色余量 7%） |
| `onSurface` / `surfaceContainerLow`（卡片日期、周期长度） | 16.70 | 12.75 | 4.5 | ✅ |
| `onSurfaceVariant` / `surfaceContainerLow`（卡片副文字、量胶囊） | 9.05 | 9.66 | 4.5 | ✅ |
| `onSurfaceVariant` / `surface`（大标题副标题、年份计数） | 8.00 | 10.89 | 4.5 | ✅ |
| `onSurface` / `secondaryContainer`（选中卡标题） | 13.27 | 7.28 | 4.5 | ✅ |
| `onSurfaceVariant` / `secondaryContainer`（选中卡副文字） | 7.20 | 5.51 | 4.5 | ✅ |
| `onSurface` / `surfaceContainerHigh`（经量胶囊） | 12.24 | 10.50 | 4.5 | ✅ |
| `secondary` / `secondaryContainer`（选中描边） | 4.99 | 5.50 | 3.0 | ✅ |
| `onSecondary` / `secondary`（勾选框勾） | 6.46 | 7.73 | 3.0 | ✅ |
| `error` / `surfaceContainerLow`（删除图标、菜单破坏项） | 6.32 | 9.65 | 3.0 | ✅ |
| `primary@1.00` / `surfaceContainerLow`（量多日点） | 6.32 | 9.65 | 3.0 | ✅ |
| `primary@0.70` / `surfaceContainerLow`（量中等日点） | 4.05 | 5.41 | 3.0 | ✅ |
| `primary@0.40` / `surfaceContainerLow`（**量少日点**） | **2.17** | **2.71** | 3.0 | ❌ |
| `surfaceContainerLow` / `surface`（卡片与页面边界） | 1.13 | 1.13 | — | ⚠️ 记录（应改 3） |
| `primaryContainer` / `surfaceContainerLow`（经期胶囊边界） | 1.26 | — | — | ⚠️ 记录 |
| `outlineVariant` / `surfaceContainerLow`（卡内分隔线） | 1.65 | — | — | 装饰，不适用 |

**结论**：文字全部达标，唯一硬伤是**经量点的最浅一档 2.17 / 2.71:1**（必改 5）。另有两处需要记录：深色下 `onPrimaryContainer@78%` 只剩 4.83:1（任何品牌色微调都会跌破 4.5，故列应改 2 令牌化）、卡片与页面的 1.13:1 边界（应改 3）。

另注：`:270-272` 那条注释——"默认副标题走 `onSurfaceVariant`（本主题是 60% 标签色），压在 `surface` 上不足 4.5:1，这里收紧到 `onSurface` 透明度档"——**与代码和实测都相反**：本主题的 `onSurfaceVariant` 是不透明 tone 30（`Color.kt:52`），实测 8.00 / 10.89:1，而代码传的恰恰就是 `onSurfaceVariant`。这是一条会误导后来人的过期注释，随应改 2 一并删除。

---

## 7. 自审评分（0 = 缺失/错误，1 = 部分正确需打磨，2 = 可发布）

| 类别 | 分 | 依据 |
|---|---|---|
| 任务清晰 | **2** | 页面名 + 列表 + 大字号读数，进入即知道"看过去的记录"；主/次/破坏性动作强弱分明 |
| 信息层级 | **1** | 概览卡强、列表平静是对的；但概览与分析页指标重复并占据首屏 250dp（应改 1），编辑态年份分组消失、三种「编辑」互相干扰（必改 3） |
| 组件语义 | **1** | 组件家族全对；扣分项：一页三种「编辑」（必改 3）、补记图标无标签（必改 3）、胶囊外观不可点（应改 6） |
| 令牌纪律 | **1** | 颜色角色干净；`AppType` 未接入（6 处就地改字号）、17 处动效时长绕过 `motionScheme`、概览支撑色屏幕层叠 78% 透明（应改 2） |
| 自适应行为 | **1** | 有双栏/限宽/矮窗压缩；但两把断点尺子导致 720–799dp 无标题（必改 1），且未用 `AppFormFactor` / `LocalNavRailVisible` |
| 状态与反馈 | **1** | 加载/空/有数据/编辑/选中/禁用都有；**缺错误态与重试**（必改 2）、失败清空选择且反馈被对话框压住（应改 4）、无忙态与撤销 |
| 无障碍 | **1** | 目标尺寸、语义色、选中态非纯色表达、展开状态描述都达标；**经量点 2.17:1 且单通道编码**（必改 5）、200% 字号截断（必改 6）、页面标题无 heading（可改 2）、动作标签重复（必改 3） |
| 表达克制 | **2** | 只有一个高饱和焦点、无无限动效、无装饰性渐变；动效数量适中且都为状态服务 |
| **合计** | **10 / 16** | 无 0 分项（组件语义 / 状态与反馈 / 无障碍均非 0），三项为 1 → **不可放行**，修完 6 项必改后复审 |

判定说明：本报告沿用首页/日历两份报告的口径——"组件语义 / 状态与反馈 / 无障碍任一项为 0"直接不通过；三项都为 1 意味着**方向不需要推翻，缺的是收口**。

---

## 8. 建议的一轮改动清单（按性价比排序）

| 顺序 | 改动 | 涉及 | 工作量 |
|---|---|---|---|
| 1 | 断点收敛为"内容宽"一把尺子，补回 720–799dp 的标题（必改 1） | `HistoryExpressiveScreen.kt:223-234, 304, 573` | 小 |
| 2 | 错误态 + 重试（必改 2） | `HistoryViewModel.kt:82-96, 319-330`；新增错误体 | 小 |
| 3 | 空态补「补记过去的经期」（必改 4）；补记入口从图标改为带文字（必改 3） | `HistoryExpressiveScreen.kt:516-524, 1544-1617` | 小 |
| 4 | 经量点改"点径 + 固定 0.78 alpha"并给汇总描述（必改 5） | `HistoryExpressiveScreen.kt:1361-1397, 1433-1447` | 小 |
| 5 | 200% 字号下概览改三行定义列表（必改 6） | `HistoryExpressiveScreen.kt:844-941` | 中 |
| 6 | 顶栏「编辑」→「选择」+ 长按标签改名（必改 3） | `HistoryExpressiveScreen.kt:503-512, 1063-1092`；`strings.xml` | 小 |
| 7 | 删除失败：错误进对话框 / 保留选择；批量失败不清空（应改 4） | `HistoryViewModel.kt:163-176, 237-260` | 小 |
| 8 | 概览去重（降级为摘要带或改局部口径）+ 抽共用指标组件（应改 1） | 本页 + `StatisticsExpressiveScreen.kt:731-769` | 中 |
| 9 | `AppType` 补 5 个角色 + 动效走 `motionScheme` + 支撑色令牌化（应改 2） | `AppType.kt`、本页、`Color.kt` | 中 |
| 10 | 卡面补 1dp 描边；静态胶囊换低饱和；标题加 `heading()`（应改 3、6；可改 2） | 本页 | 小 |

改完只需 `./gradlew :app:compileDebugKotlin --console=plain` 验证；第 2、7 项涉及状态逻辑，补跑 `:app:testDebugUnitTest`。

---

## 9. 未纳入本次审查 / 待确认

1. **三种「编辑」的命名需要产品裁定**：本报告建议顶栏改「选择」，但这会与全站其它页的顶栏动作命名习惯产生偏差（首页/日历的顶栏是「设置 / 更多」）。若产品希望保持"编辑"这个词，则至少要在图标和长按标签上区分（例如 `Checklist` 图标 + 「进入多选」标签）。
2. **概览卡的取舍（应改 1）是产品决策而非合规问题**：本报告给了 A/B 两条路，A 案会让本页少一个 M3E 表达点，B 案会让"概览"与"分析"仍有数据重叠。需要产品确认历史页到底要不要承担"看趋势"的职责。
3. **仍未做的系统级验证**：本次是代码静态审查，未跑 TalkBack（三种「编辑」的实际朗读、选择行合并语义、点带的汇总描述）、未跑 `fontScale = 2.0 × 320dp` 实机、未跑 800dp 平板竖屏（必改 1 的复现条件）。必改 1/3/5/6 落地后建议补这三组回归。
4. **`PeriodDateDialogs.kt` 只做了连带检查**：`BackfillPeriodDialog` / `EditPeriodDialog` 均为 M3 `AlertDialog`，校验在本地先拦一次（重叠/倒序）、非法时 `confirmButton` 置灰、区间外记录数先讲清楚——符合 M3 表单与确认模式，未单列问题。它们的时间选择走 `DatePickerDialog`，不在本次深审范围。
5. **`AppMenu.kt`（行内溢出菜单）**：容器与行高符合 M3，破坏项走 `error` 且文案写明后果；唯一问题是它嵌在整行可点的记录行里（`:1421-1437`），触摸宽屏/大字号时 24dp 图标钮与整行点击区相邻，存在误触可能——属组件级问题，建议另开一次组件的触摸目标审查。

---

## 10. 实施状态（2026-11-23 落地记录）

### 10.1 逐项对照

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 必改 1 | 720–799dp 无标题 | ✅ | 新增 `ui/components/BottomBarInsets.kt` 的 `NavRailWidth` + `pageContentWidthDp()`（整窗宽 − 可见导航轨）；顶栏与双栏共用 `twoPane = pageContentWidthDp().dp >= 720.dp`，`HistoryDataBody` 不再自己重算 `maxWidth >= 720.dp`。`PeriodNavigationRail` 改为复用同一个 `NavRailWidth`，80dp 只定义一处 |
| 必改 2 | 无错误态 | ✅ | `HistoryUiState.Error(messageRes)` + `loadHistoryData()` 里的 `flow.catch {}` + `retry()`；新增 `HistoryErrorState`（原因 + `FilledTonalButton`「重试」+ `TextButton`「补记过去的经期」）+ `@Preview 读取失败`；`loadHistoryData()` 开头复位 `Loading`，重试不会停在旧态 |
| 必改 3 | 一页三种「编辑」 | ✅ | 顶栏动作改「选择」+ `Icons.Rounded.Checklist`（`history_select`）；卡片长按标签改「进入多选」（`history_enter_multiselect`）；记录行菜单的「编辑」保持不变。补记从 `History` 图标改为 `EditCalendar`（避免在"历史记录"页用 History 符号）并包 `TooltipBox` + `PlainTooltip`，明眼用户长按可看到「补记经期」 |
| 必改 4 | 空态没有补记出口 | ✅ | 空态改双动作：主 `Button`「记录今天的经期」+ 次 `OutlinedButton`「补记过去的经期」（`history_backfill_empty_action`），直接复用 `showBackfillDialog()`；补记默认开始日从屏幕层的 `now().minusDays(30)` 挪进 `HistoryViewModel.defaultBackfillStartDate()`（`DefaultBackfillLookbackDays`） |
| 必改 5 | 经量点只靠透明度 | ✅ | 改**点径**编码：5 / 8 / 11dp，透明度固定 `FlowDotAlpha = 0.78f`（primary@0.78 对卡面 4.70:1 浅 / 6.39:1 深，实测）；点带用 `clearAndSetSemantics { contentDescription = "经期 5 天 · 量多 2 天" }`（新增 `history_flow_heavy_summary`），不再是空白节点；记录行的 7dp 点同步改为 11dp 容器内居中，保持日期列对齐 |
| 必改 6 | 200% 字号截断 | ✅（改结构） | 三栏数字块（`OverviewStat`）删除，改为一行可换行摘要（`overviewDigest()`：`12 次经期 · 平均经期 5 天 · 区间 26–33 天`）。不再有 `maxLines = 1` / `softWrap = false` 的数值栏，结构上不可能截断 |
| 应改 1 | 概览与分析页重复 | ✅（按产品裁定调整） | 概览卡从 4 项指标 + 三栏块压缩为"一个大号平均周期 + 一行摘要"（约 160dp，原 ≈240dp），删掉与分析页 `MetricSummaryCard` 撞型的四宫格；**不加**"查看分析"出口（分析是独立 tab）。详见 10.2（1） |
| 应改 2 | 令牌纪律 | ✅ | ① `AppType` 新增 5 个历史页角色（`historyPageTitle` / `historyAverageValue` / `historyCardDateRange` / `historyYearHeader` / `historyMetricValue`），屏幕里 6 处 `typography.x.copy(fontSize = …)` 全部消除；② 17 处 `tween(...)` 改为 `MaterialTheme.motionScheme` 的 `*SpatialSpec` / `*EffectsSpec`（`AnimatedContent.transitionSpec` 不是 @Composable 上下文，spec 在组合期取好再捕获）；③ 支撑文字改 `extendedColors.onPrimaryContainerSupporting`（新增实色令牌 `OnPrimaryContainerSupporting{Light,Dark}`），屏幕层不再叠 78% alpha；④ 删除 `:268-275` 那条与代码相反的过期注释 |
| 应改 3 | 卡片边界 1.13:1 | ✅ | 常态卡就带 1dp `outlineVariant` 描边（选中态走 `secondary`），顺带消掉"进编辑态才长出描边"的整列表跳变；未把描边加深到 3:1（会变表格线），分组仍靠间距 + 形状 |
| 应改 4 | 删除失败的反馈与选择丢失 | ✅ | 新增 `deleteError` / `isDeleting` 两个 StateFlow；失败原因写进 `AlertDialog` 的 `text`（`error` 色）而不是 Snackbar；`deleteSelectedCycles` 失败时**保留**选中集合与编辑态、只退出确认框；确认按钮在 `isDeleting` 时禁用并显示 16dp `CircularProgressIndicator`；`deleteDailyRecord` 也走同一路径 |
| 应改 5 | 进出编辑态的布局跳动 | ✅（①）/ 保留（②） | ① 窄窗编辑态不再整块收起概览，改 `OverviewSummaryRow`（一行摘要，`animateContentSize()` 过渡），列表不再上移一屏；② 宿主底栏占位归零的跳变保留——它只在列表末尾生效，可见性低，改宿主动画会牵动全部页面。详见 10.2（5） |
| 应改 6 | 胶囊稀释焦点 / 假可供性 | ✅ | 「经期 N 天」胶囊从 `primaryContainer/onPrimaryContainer` 改为 `surfaceContainerHighest/onSurface`，经量胶囊改 `surfaceContainerHigh/onSurfaceVariant`；`primaryContainer` 只留给概览卡，两枚胶囊都读作静态标签而非可点 chip |
| 应改 7 | 文案与占位 | ✅ | 大标题副标题改功能性：有数据时 `共 N 次经期 · 平均 M 天`（`history_large_sub_data`），无数据退回中性句；区间改「区间 26–33 天」（`history_range_value_format`）+ 占位符走资源（`history_value_none` = —）；数字统一 `localizedNumber()`（`NumberFormat` + 关闭分组，年份不会被写成 "2,026"）；删除 5 条死字符串（`history_unit_count` / `history_avg_period_short` / `history_period_days` / `history_period_length` / `history_cycle_length`，两种语言同步） |
| 可改 1 | 加载态无文案 | ✅ | `HistoryLoading` 改"指示器 + 正在读取记录…"（`history_loading`），并补 `horizontalCutoutInsets()` |
| 可改 2 | 页面标题不是 heading | ✅ | 顶栏两个分支的 `history_title` 与双栏的 `HistoryPageHeader` 都加 `Modifier.semantics { heading() }` |
| 可改 3 | 进页面顶栏先矮后高 | ✅ | `useLargeTopBar` 去掉 `hasData` 依赖，只看编辑态 / 矮窗 / 双栏；Loading 期也直接是大标题栏 |
| 可改 4 | 读屏顺序「12 天 平均经期」 | ✅（随结构消失） | `OverviewStat` 与其 `mergeDescendants` 一并删除，摘要是一句自然语序的文本（"12 次经期 · 平均经期 5 天 · …"） |

### 10.2 与首轮方案不同的 7 处

**（1）概览卡：压缩成"紧凑英雄卡"，而不是保留四宫格、也不加分析页出口。**

产品裁定分析页是独立 tab，历史页不需要跳转过去。于是问题只剩"首屏 240dp 的仪表盘"和"与分析页同一组数字同一组字符串"。处理方式是保留页面的 M3E 表达点（`primaryContainer` + 大号平均周期），把**四宫格**换成一行可换行的摘要：四个数字全部保留、信息不丢，但形态从"仪表盘"变回"这段记录的抬头"。窄窗高度从 ≈240dp 降到 ≈160dp。

**（2）必改 6 不是加 `fontScale` 分支，而是让三栏块消失。**

首轮方案建议 `fontScale ≥ 1.3` 时切三行定义列表。压缩概览卡后这个分支没有必要了：摘要是一行普通文本，200% 字号下自然换成两行，没有 `maxLines = 1` 就不会截断。少一个需要回归的分支。

**（3）必改 5 提高对比度靠"换通道"，不是"提 alpha"。**

实测 alpha 提到 0.60 才过 3:1，但此时与 0.70 只差 1.13:1——三档在透明度这个通道上不可能同时满足"每档过 3:1"和"档与档可辨"。所以改成点径（5/8/11dp）+ 固定 0.78 的不透明度，两个目标同时满足。

**（4）应改 3 选了"常态描边"而不是"提亮卡面"。**

本仓刻意让卡片比页面亮一档（`surface` tone 94 / `surfaceContainerLow` tone 99，见 `Color.kt` 文件头偏离说明 1），改成更深一档会推翻这条既定语言。1dp `outlineVariant`（对卡面 1.65:1）是"有边界"的提示，不是 3:1 的控制项边界——真正的分组仍由间距与形状承担，这与本仓对装饰性分隔线的一贯用法一致。

**（5）应改 5 只修了一半。**

① 编辑态的纵向跳动靠 `OverviewSummaryRow` + `animateContentSize()` 解决；② 底栏占位（`LocalBottomBarInset`）从 ~88dp 一帧归零的跳变**保留**：它只在列表滚到末尾时可见，而改宿主 `AnimatedVisibility` 的收放会同时影响首页 / 日历 / 设置，收益与风险不成比例。这一条从"缺陷"降级为"已知行为"。

**（6）必改 3 的补记入口：图标 + tooltip，而不是塞进单条溢出菜单。**

首页报告已把"单项溢出菜单"列为反模式（菜单应承载一组动作）。这里保留图标钮，但换成语义正确的 `EditCalendar` 并包 `TooltipBox`（长按显示「补记经期」），再加上空态/错误态的**带文字**入口——三个场景各有一次可见的说明，不再只靠 TalkBack。

**（7）支撑色走新增实色令牌，而不是继续用 78% alpha。**

`onPrimaryContainerSupporting` = `onPrimaryContainer` 78% 压在 `primaryContainer` 上的实色版（浅 #6A3137 / 深 #E7ABB2），放进 `ExtendedColors` 与其它自定角色同层。屏幕层不再做合成，深色 4.83:1 的余量也固定下来了（换品牌色时只需重算这一条令牌）。

### 10.3 验证结果

| 项 | 结果 |
|---|---|
| `./gradlew :app:compileDebugKotlin --console=plain` | **BUILD SUCCESSFUL**，无新增告警（顺带清掉了 `Rounded.Notes` 的废弃用法，改 `AutoMirrored`） |
| `./gradlew :app:testDebugUnitTest --console=plain` | **BUILD SUCCESSFUL**：22 个测试类 / 158 个用例，0 失败（现有测试不覆盖 `HistoryViewModel`，见 10.4） |
| 字符串一致性 | 新增 8 条 / 删除 5 条，中英同步；无残留引用（逐个 grep 确认为 0） |

### 10.4 仍需人工验收 / 建议补的用例

1. **必改 1 的复现条件**：800dp 平板竖屏 / 展开态折叠屏（内容宽 720、窗口 800）应看到双栏 + 左栏页标题；窗口 720–799 应看到顶栏标题（单列）。这两档是本次唯一的结构性修复，建议实机各看一眼。
2. **TalkBack**：① 顶栏「选择」与卡片长按「进入多选」的朗读；② 经量点带的汇总句（"经期 5 天 · 量多 2 天"）；③ 选择行合并语义是否把勾选框重复朗读。
3. **200% 字号**：概览摘要换行、卡片日期区间两行、编辑态摘要行不挤压复选框。
4. **减弱动效**：本页已无无限动效，但 `motionScheme` 的弹簧在"展开卡片"上的时长需要观感确认（比原来的 220ms tween 略弹）。
5. **补测试**：`HistoryViewModel` 目前没有单测。本次新增的状态（Error / isDeleting / deleteError / 失败保选择）建议补一组 turbine 用例，与 `StatisticsViewModelTest` 同型。

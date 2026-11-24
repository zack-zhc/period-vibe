# Period Vibe 日历页 · Material Design 3 Expressive 审查报告

审查对象：`ui/calendar/`（`CalendarExpressiveScreen.kt`、`CalendarTopActions.kt`、`CalendarMonthRecords.kt`、`CalendarViewModel.kt`）+ 其依赖的 `ui/theme/`（Theme / Color / CalendarColors / CardStyles / Type / AppType）与 `ui/components/`（EndPeriodDialog / BackfillPeriodDialog / RecordSheetM3 / AppFormFactor）
审查依据：Material Design 3 与 M3 Expressive 指南（m3.material.io / developer.android.com）、WCAG 2.1 AA、Android 无障碍与自适应窗口指南
审查方式：只读代码 + **同款 AVD 实机核对**（Pixel_10_Pro_Fold，1080×2364，density 390，Android 17 / API 37；深色/浅色、字号 100%/130%/200%、竖屏/横屏、周/月/整屏三档）+ 全部着色组合脚本复算（数字见第 6 节）
审查日期：2026-11-23
本轮改动：报告出具后**已全部落地**（6 必改 + 7 应改 + 4 可改，逐项见第 11 节）；第 4/5 节保留为改造前基线
审查范围外：预测算法正确性、`RecordSheetM3` 内部（只看了它的形态）、历史/设置页的同类问题、动态取色（未接入）

> ## 实施状态：17 项已全部落地（2026-11-23）
>
> `./gradlew :app:compileDebugKotlin` 与 `:app:testDebugUnitTest`（新增 `DateRangeWithoutYearTest` 2 例）均通过；
> 同款 AVD 已复核深/浅色、字号 200%、横屏双栏、整屏档与"点日期自动收档"。改后截图在
> `docs/审查素材-日历M3E/after/`，逐项对照与三处偏离见**第 11 节**。
> 本文其余部分保留为**改造前的基线记录**，不要按其中的"现状"理解当前代码。

> 截图口径（第 10 节）：改造前截图基于模拟器当时的 `1.58.1`（versionCode 90）debug 包；
> 行号以当时工作区为准，改造后行号会整体位移。

---

## 1. 一句话结论

**日期语义想得很清楚，图元之间的含义打架了。**

这一页是全仓最接近"M3 日历语义"的实现：已记录经期 = 实心填充、预测经期 = 浅填充、今天 = 小圆点 + 粗体、已记录 = 对勾、相位 = 圆点，四级状态各有一个不依赖文字的通道，图例也真的在解释它们；顶栏、动作按钮、确认框、加载指示器全是 M3 组件，双栏与把手手势也不是"把手机版拉宽"。

问题出在**同一套图元被同时用来表达两件事**：

1. **"选中"在经期日上完全不可见**——环用 `primary`、填充用 `period`，两者实测 **1.00:1**（深浅主题都是），只剩一圈 4dp 的底色缝在提示"我选中了"；
2. 而**图例把"环"解释成"今天"**（`○ 今天`），网格里"今天"却是一个 5dp 的点——图例和实现各说各话；
3. **"选中"的填充用了 `primaryContainer`，它和"预测经期"的填充是同一个颜色**（深色 1.00:1）——选中一个普通日，看起来像一个预测经期日；
4. **整屏档把选中日面板整块隐藏**，点了日期只有环在动，页面唯一的写入入口消失了；
5. **字号 2× 时日期数字顶出日期圆**（实机复现），图例"预测经期"色块对底只有 **1.46:1**（浅）/ **1.99:1**（深），低于非文本 3:1。

**审查判定：不通过（自审 9/16，见第 7 节）。** 没有 0 分项（组件选择、结构、色彩令牌都是对的），属于"改一轮可放行"，不是推倒重来。

---

## 2. 产品与信息结构（审查时采用的假设）

| 项 | 判断 |
|---|---|
| 平台 | Android（Jetpack Compose + `MaterialExpressiveTheme` + `MotionScheme.expressive()`，`Theme.kt:148-153`） |
| 用户目标 | ① 这天处在周期的什么状态（经期/预测/排卵/黄体/已记录） ② 记录或修改这一天的数据、开始/结束一次经期 |
| 首屏主任务 | 选中某天 → 面板里的 `FilledButton`（记录 / 编辑 / 开始经期） |
| 次要任务 | 翻月、回到今天、结束经期、补记历史经期、浏览本月记录 |
| 顶层目的地 | 首页 / 日历 / 分析（底栏或导航轨 3 项）；设置、历史在顶栏溢出菜单 |
| 窗口 | 竖屏 443×970dp（Compact）、横屏 970×443dp（WideCompact）、平板/折叠展开（Medium/Expanded） |
| 输入 | 触摸为主；翻月与尺寸切换都有非手势入口（箭头 / 点击把手），这点必须保持 |
| Expressive 是否恰当 | **恰当但应有选择**：经期记录是情绪相关的内容，可有一个强表达点（选中日面板）与一个手感点（尺寸把手）；网格本身应保持安静，靠密度和语义色说话 |

---

## 3. 做对了的部分（保留，勿在改动中破坏）

| # | 事实 | 位置 |
|---|---|---|
| 1 | 组件全是 M3：`TopAppBar` / `IconButton` / `FilledButton` / `OutlinedButton` / `TextButton` / `AlertDialog` / `LoadingIndicator` / M3 底部弹窗；没有 M2 遗留 | `CalendarExpressiveScreen.kt:335-435, 1522-1561, 2029-2052`；`RecordSheetM3` |
| 2 | 日期语义不只有颜色：已记录 = 对勾 + 填充，今天 = 圆点 + 粗体数字，相位 = 色点，图例逐条解释 | `:1264-1295`、`:1571-1623` |
| 3 | 日历色独立成族并带成对 `on*`：经期/预测/排卵/黄体/卵泡各有 accent + on，周日不再借用 `error` | `CalendarColors.kt:21-40`、`Color.kt:141-178` |
| 4 | 层级用明度而不是阴影：卡片统一 24dp 超椭圆（`ListCardShape`），交互元素全胶囊，形状分族承担语义 | `CardStyles.kt:104-107`、`Shape.kt:15-30` |
| 5 | 手势有等价入口：翻月有左右箭头（读屏/键盘不依赖滑动），尺寸把手可点击循环三档并带 `contentDescription` + `stateDescription` | `:354-388`、`:1049-1058` |
| 6 | 自适应结构不是拉伸：≥720dp 双栏 + 320dp 侧栏 + 900/560 双层限宽，横向挖孔 `horizontalCutoutInsets()`，导航轨由窗口级切换 | `:592-670`、`:749-752` |
| 7 | 动效走主题的 `MotionScheme`（高度弹簧、内容尺寸、按压拉伸），拖拽 1:1 跟手 + 松手吸附；全页没有无限循环动画 | `:677-683, 705-722, 1022-1026` |
| 8 | 加载与错误有基本出口：未命中缓存的月份给 `LoadingIndicator` 占位，保存失败走 `ErrorSnackbarEffect` | `:930-948`、`:224-228` |
| 9 | 未来日期不给写入动作（只读面板），不会出现"结束在未来"或"记录未来经期" | `:1368-1390`；`CalendarTopActions.kt:65-67` |
| 10 | 三档尺寸的跨档视觉是插值而不是二值切换（行距、底部留白、圆径、字号、流量点都跟 `expandProgress` 走），跨档不闪 | `:758-761, 1092-1097, 1246-1250, 1299-1311` |

---

## 4. 必改（阻断发布，6 项）

### 必改 1 · 选中环压在经期填充上：1.00:1，选中态在经期日不可见；图例还把"环"解释成"今天"

**证据**

- 选中环：`DayCell` 在 `bubbleSize + 8.dp` 的容器上画 `border(2.dp, primary, CircleShape)`（`:1228-1233`），内层 `bubbleSize` 的圆填 `period` 色（`:1174-1180`）——两者之间只有 4dp 的底色缝。
- 实测对比度：

| 组合 | 浅色 | 深色 | 阈值 |
|---|---|---|---|
| 选中环 `primary` / 经期填充 `period` | **1.00:1** | **1.00:1** | 3.0（图形） |

深色 `primary #FFB3B3` vs `period #FEB3B9`、浅色 `primary #BD0437` vs `period #BA0F46`，是同一色相族的相邻 tone，肉眼读成"一个圆"。

- 图例里"今天"用的是**空心圈**（`LegendOutlinedDot`，`:1611-1615`），而网格里"今天"是数字下方的 5dp 实心点（`:1271-1278`）。也就是说：**图例把"环"教成"今天"，把"点"教成别的**，而代码里环 = 选中、点 = 今天。
- 截图：`08-选中经期日-深色-放大3x.png`（环与填充同色，只剩一圈底色缝）、`09-图例-浅色-放大3x.png`（"○ 今天"）。

**后果**：经期日是最需要"我选中了哪天"的场景（今天往往就在经期里）。用户点 23 日，除了数字下方多一个点没有别的反馈；而读图例得到的结论是"这圈表示今天"——两个都错。选中态是整页交互的锚点，它失效，后面的"记录/编辑"就无从判断作用对象。

**改法**（一条规则解决两件事：环的颜色跟随填充的内容色，图例改成真实图元）

```kotlin
// DayCell：环画在填充内部（不再外扩 8dp 留缝），颜色取当前填充的 content 色
val isPredicted = day.isPredictedPeriod || day.dayType == CalendarDayType.PREDICTED_PERIOD
val ringColor = when {
    day.dayType == CalendarDayType.PERIOD -> calendarColors.onPeriod         // 6.47 / 7.73
    isPredicted                            -> calendarColors.onPredictedPeriod // 10.08 / 7.21
    else                                   -> MaterialTheme.colorScheme.primary // 14.75 / 9.65
}
Box(Modifier.size(bubbleSize).clip(CircleShape).background(fill)) {
    if (isSelected) Box(Modifier.fillMaxSize().border(2.dp, ringColor, CircleShape))
    /* 数字 */
}
// 图例：删掉 LegendOutlinedDot，今天用「实心点 + 粗体数字」小样，与网格一致
LegendToday(primary = MaterialTheme.colorScheme.primary, label = stringResource(R.string.cal_today))
```

`cal_legend_today_selected`（"今天 / 已选中"）现在没被使用——要么按它把两个语义合成一个图元（环 = 今天或选中，标题写清楚），要么删掉；**不能保留"图例说环、网格画点"的状态**。

---

### 必改 2 · "选中"填充用了 `primaryContainer`，与"预测经期"填充同色（深色 1.00:1）

**证据**：`:1178` `isSelected -> MaterialTheme.colorScheme.primaryContainer`；预测日填充 `calendarColors.predictedPeriod`（`:1176`）。

| 组合 | 对比度 | 结论 |
|---|---|---|
| 深色 `primaryContainer #910428` vs `predictedPeriod #910133` | **1.00:1** | 完全同色 |
| 浅色 `primaryContainer #FFDAD9` vs `predictedPeriod #FEB3B9` | **1.32:1** | 视觉上都是淡粉 |

**后果**：用户选中一个普通日（如 11/24），得到的是一个和"预测经期"一模一样的深红/淡粉圆——这是把 **UI 状态**（我选中了）和 **产品预测**（这天预计会来经期）画成同一个东西。健康类应用里"预测"是本产品的核心承诺，不能和交互状态共用同一个颜色。

**改法**：**UI 状态一律不用相位/预测色。**

- 选中：无填充（或 `surfaceContainerHighest` 的中性底）+ 必改 1 的内容色环；
- 预测：保留浅填充 + `predictedPeriod` 的 `on*` 文字，语义由"填充 + 文字色"两个通道承担，不再借用 `primaryContainer`；
- 顺带把 `primaryContainer` 收回到"经期 N 天"这类**数据 pill**上（`:1803-1810` 用法是对的）。

---

### 必改 3 · 图例"预测经期"色块 1.46:1（浅）/ 1.99:1（深），低于非文本 3:1

**证据**：图例用 10dp 实心点（`LegendDot`，`:1626-1643`）承载 `predictedPeriod`；该色对页面底的对比度实测 1.46（浅）/ 1.99（深）。网格里的预测日同样是这个填充（`:1176`），对底也一样只有 1.46/1.99。

**后果**：在 `02-浅色-整月.png` 里，那颗淡粉点在 `#F4ECEC` 底上几乎看不见（放大图 `09-图例-浅色-放大3x.png`）；深色主题里 `#910133` 压在 `#181212` 上也发闷。图例是"读懂日历"所必需的图形（WCAG 1.4.11 的适用对象），3:1 是硬门槛。

**改法**：图例小样加一圈 1dp `outline`（对底 3.85 / 5.83:1，达标），或改成"浅填充 + 描边"的小圆片。网格里的预测日可以在**图例已经解释清楚**的前提下保留浅填充——数字的深色文字 10.08 / 7.21:1 达标，语义不依赖填充本身；但**图例色块必须能看见**。如果希望预测日在不看图例时也成立，给预测格加 `onPredictedPeriod` 的 1dp 描边或**虚线描边**：用"线型"这条与颜色无关的通道区分"预测"和"已发生"（`outlineVariant` 不行，对底只有 1.2:1）。

---

### 必改 4 · 整屏档把选中日面板（唯一的写入入口）整块隐藏——点日期没有任何反馈

**证据**：`:817-843`

```kotlin
AnimatedVisibility(visible = !stretch, enter = fadeIn(resizeFx), exit = fadeOut(resizeFx)) {
    Column { SelectedDayPanel(...); CalendarLegend(...); MonthRecordsSection(...) }
}
```

整屏档（`stretch`）时面板、图例、本月记录一起消失；点日期只改环（`:1151` 的 `DayCell` 回调），没有别的响应。截图 `03-整屏档.png`：整屏只有网格和把手。

**后果**：用户把日历拉到整屏（这是本页最"Expressive"的动作），恰恰在最想"看看这天、记一笔"的时候失去了全部动作；页面主任务在该状态下没有入口，也没有任何"往下滑/收起才有操作"的提示。这是**状态与反馈**上的死路，不是样式偏好。

**改法**（三选一，建议 a + b）

- **a. 整屏档保留一条常驻动作条**：网格底部（把手上方）固定一行「11月23日 · 编辑记录 / 经期结束」，用 `FilledButton`（尺寸取 M3 Expressive 的小档），不参与滚动；
- **b. 点日期自动收档**：`stretch` 下点任意日期 → `onCalendarSizeChange(CalendarSize.MONTH)` + 滚动到面板（一次动画同时给出"你点了哪天"和"操作在这里"）；
- c. 右下角 `FAB`「记一笔」，把主操作从面板挪到 FAB（但会与本页"年/月导航 + 面板"的结构产生第二个焦点，次选）。

---

### 必改 5 · 字号 2× 时日期数字顶出日期圆，顶栏拥挤（实机复现）

**证据**

- 日期数字字号写死：`fontSize = 16/18.sp`、`lineHeight = 20.sp`（`:1242-1252`），圆径写死 `30/38/44/46.dp`（`:1087-1097`）。系统字号 200% 时数字约 32sp，仍塞在 38dp 的圆里。
- 实机（`05-字号200%.png`）：`23` 的两位数字已经贴到选中环，`15/16/17` 的数字铺满圆面；顶栏标题长到 40sp，与 `›`、`今天`、溢出菜单挤在同一行（顶栏高度仍是 64dp）。
- 字号 130% 时（未附图）开始变紧，仍可用。

**后果**：WCAG 1.4.4 / Android 大字要求内容在 200% 下不丢信息、不裁切。日期数字是本页最主要的信息，它先被固定圆径钳住。

**改法**

1. 圆径由字号推：`val scale = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)`，`bubble = base * scale`，`cellHeight` 跟随；或
2. 数字改用 `TextAutoSize`（Compose 1.8+ 的 `autoSize`）把字号收进圆内，`maxLines = 1`、不换行；
3. 顶栏在 `fontScale >= 1.5` 时换成 `MediumTopAppBar`（标题独占一行），或把"今天"降级为图标钮；
4. 字号与行高的静态部分收进 `AppType`（见应改 4），别让网格自己维护一套。

> 同一处还有一个更隐蔽的问题：`lineHeight = 20.sp` 在 2× 下是 40dp，而圆只有 38dp——**行高比圆还高**，这才是数字被"顶出去"的直接原因。行高应随字号按比例（`fontSize * 1.15`）而不是写常量。

---

### 必改 6 · 日历格的可访问名称只有"23"；图例提示文案与图形不符；尺寸把手命中区 32dp

**证据**

- `DayCell` 的语义（`:1215-1219`）：`clickable(role = Role.Button)` + `semantics(mergeDescendants = true) { selected; stateDescription }`，**没有** `contentDescription`，也**没有** `onClickLabel`。合并后 TalkBack 念到的是子节点文本"23" + 状态串"今天 · 经期 · 已记录"——没有月份、没有星期、没有"第几行第几列"，也没有"双击可记录这天"的动作说明。
- 网格没有 `collectionInfo` / `collectionItemInfo`（`:1074-1148`），读屏无法播报"5 行 7 列"的位置信息。
- `cal_legend_hint`："提示：右上角有对勾标记表示该日期有记录"——实际上对勾在**数字下方**，从来不在右上角；`cal_legend_today_selected`（"今天 / 已选中"）未被使用。
- 尺寸把手的 `clickable` 落在 `heightIn(min = 32.dp)` 的整行上（`:1029-1058`），**32dp < 48dp**；它同时是手势的唯一等价入口，却是全页最小的可点区。

**后果**：盲用用户听到"23，今天·经期·已记录"无法确定是哪个月、哪个星期几；提示文案给出的是错误的空间位置；把手 32dp 高，误触/漏触概率高。

**改法**

```kotlin
val dateLabel = remember(day.date, locale) { day.date.format(AppDateFormats.fullDateFormatter(locale)) }
Box(
    modifier = modifier
        .clickable(
            role = Role.Button,
            onClickLabel = stringResource(R.string.cal_open_day), // 「查看这天／记录这天」
            onClick = onClick
        )
        .semantics(mergeDescendants = true) {
            contentDescription = dateLabel        // 「2026年11月23日，星期一」
            stateDescription = stateText
            selected = isSelected
        }
)
```

- 网格加 `collectionInfo = CollectionInfo(rowCount = rows.size, columnCount = 7)`，格子加 `CollectionItemInfo(rowIndex, 1, columnIndex, 1)`；
- 把手命中区提到 `heightIn(min = 48.dp)`（视觉仍是 32×4 的胶囊）；
- 改掉 `cal_legend_hint` 的"右上角"，或删掉这条多余提示（图例已经是"图形 + 文字"配对，不需要再解释位置）。

---

## 5. 应改（7 项）与可改（4 项）

### 应改

**应改 1 · 月份导航被拆到顶栏两端，"今天"夹在动作里。**

`‹` 在 `navigationIcon`（`:354-370`），`›` 却在 `actions` 的最左边（`:372-388`），中间隔着整个标题；右端还挤着 `今天`（`:392-401`）和溢出菜单（`:402-431`）。横屏时（`04-横屏-双栏.png`）`‹` 与 `›` 相距约 670dp，读不出"这是一组翻月控件"。
改法：`‹ 2026年11月 ›` 作为一个整体放在标题位（`Row` 内两个 48dp `IconButton` 夹标题，或改用 M3 的 `ButtonGroup` / 单个 `SegmentedButton` 组）；`今天` 移到标题右侧的 `AssistChip`/`TextButton`，与翻月组同属"日期导航"，溢出菜单保持最右。这样右端只剩"一个导航组 + 一个菜单"，不再三件等权。

**应改 2 · 横屏/双栏时主操作被日历挤出屏幕。**

`:592-670` 双栏里左列是"日历 + 选中日面板"，屏幕高 443dp、5 行网格约 348dp，加上顶栏与留白，面板落在首屏之外（`04-横屏-双栏.png` 底部只露出"11月23日·星期一"的半行）；而右栏（图例 + 本月记录）却完整可见。
改法：双栏时把**选中日面板放到右栏顶部**（图例之上），左列只留网格；或矮窗（`compactHeight`）下把格子压到 44dp、行距 0，给面板腾出位置。M3 的 supporting pane 语义本来就是"主内容 + 可操作侧栏"，现在侧栏放的是只读信息、主操作反而在折叠线以下。

**应改 3 · "本月记录"与网格重复，且单日区间写成"11月23日 - 11月23日"。**

- 网格已经画出经期区间、今天、已记录，下面再用两张同样权重的卡复述一遍（`:1702-1725`），单列下会把"本月记录"推到第二屏，信息密度反而下降；
- `CycleWithRecords.dateRangeWithoutYear()`（`GetHistoryDataUseCase.kt:164-189`）无条件拼 `start - end`，单日经期就渲染成"11月23日 - 11月23日"（截图 `01/02` 实测）。
  改法：① 单日时直接返回 `startMonthDay`；② 单列把"本月记录"收进一个 `ListItem` 式入口（"本月记录（2）›"），点开再展开，双栏才常驻；③ 卡片右侧已有"12 天/进行中"，左侧的"1 条记录"可以并进标签行，减少一行。

**应改 4 · 类型层级没有被"表达"，字号仍在屏幕层就地覆盖。**

选中日面板的日期是 `titleMedium`（16sp/SemiBold，`:1474-1477`），状态行 `bodySmall`（14sp），与网格数字（16sp）几乎同级；而"本月记录"的周期长度反而用了 `headlineSmall` 再 `copy(fontSize = 20.sp)`（`:1836-1843`）。整页最大字号只有 20sp（月标题与本月记录的周期天数），面板并没有成为视觉焦点。
改法：面板日期提到 `headlineSmallEmphasized`（24sp），状态行 `bodyMedium`，主按钮用 M3 的 S 档大按钮；把 4 处 `typography.*.copy(…)`（`:981, 1244, 1688, 1836`）收进已有的 `AppType`（`ui/theme/AppType.kt`），屏幕层不再出现字号字面量——这与首页改造采用的口径一致（字号/行高是"随布局变的量"，仍可按参数传入）。

**应改 5 · 流量档用 alpha 编码，7dp 点上看不出档位。**

`MonthRecordRow` 的经期点用 `period.copy(alpha = flowAlpha(level))`（`:1942-1955`，`flowAlpha` 在 `:2017-2022`：0.4 / 0.7 / 1.0）。0.4 alpha 的 `#BA0F46` 压在深色卡面上不足 2:1；而且"轻/中/多"三档只靠透明度，没有第二通道。
改法：直接用网格里已有的 `FlowDots`（1–3 个实心点，`:1318-1342`），或沿用历史页的文字档位（"量少/中等/较多"）——不要用 alpha 表达离散档位。

**应改 6 · 翻到十年边界时，"上/下月"看起来仍然可用。**

`IconButton(enabled = …)` 里的 `Icon` 显式写了 `tint = onSurface`（`:364-368, 383-387`），覆盖了 `IconButton` 的禁用内容色；禁用时只有"点不动"这一条线索，视觉上没有变化。
改法：删掉这两处 `tint`，让 `IconButton` 的 `LocalContentColor` 接管禁用色；或自己按 `enabled` 取 `onSurface.copy(alpha = 0.38f)`。

**应改 7 · 三处"接线没接上"与断点口径不一致。**

| 位置 | 问题 | 改法 |
|---|---|---|
| `:324-327` | `scrolledContainerColor = surfaceContainer` 配了，但全页没有 `TopAppBarScrollBehavior`，这个颜色永远不会出现 | 要么接 `TopAppBarDefaults.pinnedScrollBehavior()` 并把 `pageScroll` 状态传进去（内容上滚时顶栏变色/起影），要么删掉这个参数 |
| `:533`、`BottomBarInsets.kt:56` | `calendarTopBarExtraTop()` 读 `LocalTopBarInset`，全仓没有人 `provide`，恒为 0 | 删掉这层间接（或真的 provide 顶部 chrome 高度），否则后来者会以为这里有值 |
| `:592` 与 `AppFormFactor.kt:24-29` | 日历用**内容宽** `maxWidth >= 720.dp` 切双栏；导航轨在窗口 ≥600dp 就出现（`MainActivity.kt:92`），吃掉 80dp → 窗口 600–799dp 恒为单栏。而 `AppFormFactor` 的注释声称"首页/日历已切整窗 WSC 取档"，代码并没有 | 改用 `LocalAppFormFactorMetrics` / `WindowSizeClass`（`isWide` = Wide/WideCompact/Tablet），让文档与实现一致；`compactHeight` 也改由 `WideCompact` 判定，而不是 `screenHeightDp < 520` |

### 可改

**可改 1 · 月份标题没有 `heading()`。** `:344-350` 的标题是读屏唯一能标识"当前是哪个月"的文本，但没标标题语义（图例标题与"本月记录"都标了，`:1585, 1716`）。加 `Modifier.semantics { heading() }`，读屏就能按标题跳到"2026年11月"。

**可改 2 · 占位高度固定 6 行。** `MonthGridPlaceholder` 写死 `cellHeight * 6`（`:934-938`），而真实月份是 5 或 6 行；数据到达时高度会跳一下。改为与网格相同的 `rows` 计算，或直接给固定 `minHeight` 并淡出占位。

**可改 3 · 未来日期与空态的信息缺口。** 未来日面板只有一句"未来日期，暂不可记录"（`:1368-1390`），不显示相位/是否预测经期——用户点未来某天多半就是想问"那天大概会怎样"。新用户（无任何记录）时："本月记录"整块 `return`（`:1707`）不出现，网格全是普通日，也没有一句"记录第一次经期"的引导。建议给未来日补一行预测信息（`cal_predicted_period` 已有文案），给空态补一个 `cal_empty_*` 的引导条。

**可改 4 · 整屏档没有增加信息，只是把同一张网格放大。** `showRecordDetail` 只多画了 3 个 3dp 流量点（`:1299-1311`），其余是行高变大、留白变多。若保留这一档，可以让整屏档真正表达内容（日期格内显示流量/症状摘要、经期区间连续着色）；否则不如删掉这一档，把手只保留"周/月"两档——**表达要有信息增量**，否则就是"更大"而不是"更 Expressive"。

---

## 6. 对比度实测（脚本复算，WCAG 2.1 相对亮度）

页面底 `surface` = `#F4ECEC`（浅）/ `#181212`（深）；卡面 `surfaceContainerLow` = `#FFFBFB` / `#241E1E`。

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| `onSurface` / `surface`（日期数字） | 14.75 | 14.38 | 4.5 | ✅ |
| `onSurfaceVariant` / `surface`（星期行、图例文字） | 8.00 | 10.89 | 4.5 | ✅ |
| `onSurfaceVariant` / `surfaceContainerLow`（面板状态行） | 9.05 | 9.66 | 4.5 | ✅ |
| `onPeriod` / `period`（经期日数字） | 6.47 | 7.73 | 4.5 | ✅ |
| `onPredictedPeriod` / `predictedPeriod`（预测日数字） | 10.08 | 7.21 | 4.5 | ✅ |
| `onPrimaryContainer` / `primaryContainer`（"经期 N 天" pill） | 13.28 | 7.23 | 4.5 | ✅ |
| **选中环 `primary` / 经期填充 `period`** | **1.00** | **1.00** | 3.0 | ❌ 必改 1 |
| **`primaryContainer`（选中填充）/ `predictedPeriod`** | 1.32 | **1.00** | — | ❌ 必改 2 |
| **`predictedPeriod` / `surface`（图例色块）** | **1.46** | **1.99** | 3.0 | ❌ 必改 3 |
| `primary` / `surface`（今天点、主按钮） | 5.58 | 9.65 | 3.0 | ✅ |
| `outline` / `surface`（把手、按钮描边） | 3.85 | 5.83 | 3.0 | ✅ |
| `surfaceContainerLow` / `surface`（卡面可辨识） | 1.13 | 1.13 | — | ⚠️ 弱（见下） |

补充：卡面与页面底只差 1.13:1（两个主题都是），而本页**没有描边也没有投影**，浅色主题下卡片边界靠在 `#F4ECEC` 与 `#FFFBFB` 之间辨认（`02-浅色-整月.png` 里面板边缘已经接近消失）。M3 允许用 `surfaceContainer*` 的明度差做层级，但 1.13 属于"看得到但说不清"，建议给面板加 1dp `outlineVariant` 或把浅色卡面提到 `surfaceContainerLowest`（白）并给 1dp `outlineVariant` 描边——**只给"选中日面板"这一张**，别把图例/记录卡也描上（那会变成"每个区块都套一个框"）。

---

## 7. 自审评分（0 = 缺失/错误，1 = 部分正确需打磨，2 = 可发布）

| 类别 | 分 | 依据 |
|---|---|---|
| 任务清晰 | **1** | 选中日 → 记一笔的链路清楚；但整屏档无入口（必改 4）、横屏主操作出屏（应改 2）、顶栏"翻月/今天/菜单"三件等权（应改 1） |
| 信息层级 | **1** | 网格是主体、面板是操作面，方向对；但面板/图例/记录三层同权重，面板日期与网格数字同级（应改 4），"本月记录"重复网格（应改 3） |
| 组件语义 | **1** | 组件选择全对；扣分在"环 = 选中"却与"今天"图例冲突（必改 1）、`primaryContainer` 承载选中（必改 2）、禁用态不可见（应改 6） |
| 令牌纪律 | **1** | 颜色角色干净（日历色独立成族、无 error 借用）；但 4 处 `typography.*.copy(…)` 就地改字号、`flowAlpha` 的 alpha 档位、两处死配置（应改 5、7；可改 2） |
| 自适应行为 | **1** | 双栏/限宽/挖孔都对，不是拉伸；但横屏主操作出屏（应改 2）、断点用内容宽且与已统一的 `AppFormFactor` 不一致（应改 7） |
| 状态与反馈 | **1** | 加载/未来日/错误都有；选中态在经期日不可见（必改 1）、整屏档点日期无反馈（必改 4）、选中与预测同色（必改 2） |
| 无障碍 | **1** | 触摸目标大体达标、非颜色通道有；但预测色块 1.46:1（必改 3）、日期名称缺月/星期（必改 6）、2× 溢出（必改 5）、把手 32dp（必改 6） |
| 表达克制 | **2** | 强表达点只有选中日面板和把手手感，网格保持安静，没有"每个组件都在动/都在彩色"的毛病；可改 4 是"表达可以更有信息"而不是"过度表达" |
| **合计** | **9 / 16** | 无 0 分项 → 方向不需要推翻；但组件语义 / 状态与反馈 / 无障碍三项均为 1 → **不放行**，修完 6 项必改后复审 |

---

## 8. 建议的一轮改动清单（按性价比排序）

| 顺序 | 改动 | 涉及 | 工作量 |
|---|---|---|---|
| 1 | 选中环改"填充内环 + 内容色"，图例改成真实图元（必改 1）；选中不再用 `primaryContainer`（必改 2） | `:1174-1180, 1228-1233, 1571-1623, 1646-1662` | 小 |
| 2 | 图例预测色块加 `outline`；必要时给预测格加线型通道（必改 3） | `:1626-1643`、`CalendarColors` | 小 |
| 3 | 2× 字号：圆径随 `fontScale`、行高按比例；顶栏 `fontScale ≥ 1.5` 换 `MediumTopAppBar`（必改 5） | `:1242-1253, 1087-1097, 335-435` | 中 |
| 4 | 整屏档保留动作条 / 点日期自动收档（必改 4） | `:711-722, 817-843` | 中 |
| 5 | 格子加 `contentDescription` / `onClickLabel` / `collectionInfo`；把手 48dp；改文案（必改 6） | `:1074-1148, 1215-1219, 1029-1058`、`strings.xml` | 中 |
| 6 | 顶栏重排为"翻月组 + 今天 + 菜单"（应改 1） | `:335-435` | 小 |
| 7 | 双栏把面板移到右栏；矮窗压缩度量（应改 2） | `:592-670` | 中 |
| 8 | 单日区间收敛、"本月记录"入口化（应改 3） | `GetHistoryDataUseCase.kt:164-189`、`:1702-1725` | 小 |
| 9 | 排版收进 `AppType`、面板提到 `headlineSmallEmphasized`（应改 4） | `ui/theme/AppType.kt`、本页 4 处 `typography.copy` | 中 |
| 10 | 流量档改多点/文字；禁用态；死配置与断点口径（应改 5、6、7） | `:2017-2022, 364-368, 324-327, 533, 592` | 小 |

改完只需 `./gradlew :app:compileDebugKotlin --console=plain` 验证；第 4、7 项涉及状态/布局逻辑，补跑 `:app:testDebugUnitTest`。字体与对比度改动建议再用同一 AVD 截图复核一次（`font_scale 2.0` + 深浅两主题 + 横屏）。

---

## 9. 未纳入本次审查 / 待确认

1. **TalkBack 朗读顺序未实测**：本次是代码语义审查 + `uiautomator dump` 抽查（Compose 节点在 dump 里未带文本，只能确认可点节点存在），必改 6 落地后需实机跑一遍（"2026年11月23日，星期一，今天，经期，已记录" + "双击可查看这天"）。
2. **320dp 窄窗未测**：本机 443dp；必改 5 的圆径缩放与顶栏重排需要在 320dp × 200% 下再看一次。
3. **RTL 未测**：翻月箭头、图例流式换行、面板按钮右对齐在 RTL 下的方向未验证。
4. **`RecordSheetM3` 内部**：只确认了形态（标题 + ✕、流量单选、症状多选、情绪、底部唯一实心 CTA、保存），未逐项审它的对比度与语义。
5. **预测算法与数据一致性**：不在本轮范围；截图里的经期区间是模拟器上的既有数据（未核对来源），只作观感证据，不作缺陷记录。
6. **`docs/UI-UX设计指南.md` 仍是旧稿**：与本仓实际令牌不一致（首页审查报告第 9 节已记录），本页的排版结论一律以 `ui/theme/` 代码为准。

---

## 10. 实机证据（素材在 `docs/审查素材-日历M3E/`）

| 文件 | 说明 |
|---|---|
| `01-深色-整月.png` | 竖屏深色，整月档（2026-11），顶栏为 `‹ 2026年11月 › 今天 ⋮` |
| `02-浅色-整月.png` | 同上浅色；注意"预测经期"图例点几乎不可见、卡面与页面底几乎同色 |
| `03-整屏档.png` | 整屏档：面板/图例/本月记录全部消失，只剩网格与把手 |
| `04-横屏-双栏.png` | 970×443dp 双栏：左列网格 + 面板（面板已落到首屏之外），右列图例 + 本月记录 |
| `05-字号200%.png` | `font_scale 2.0`：日期数字顶出圆、选中环被数字压住、顶栏拥挤 |
| `06-收起为周.png` | 收起为周（22–28），面板与图例完整可见——本页最好的一档 |
| `07-结束经期弹窗.png` | `EndPeriodDialog`：图标 + 标题 + 说明 + 日期行 + 汇总 + 取消/确认 |
| `08-选中经期日-深色-放大3x.png` | 选中环与经期填充同色（1.00:1），只剩一圈底色缝 |
| `09-图例-浅色-放大3x.png` | "○ 今天"的空心圈 vs 网格里"今天"的实心点；"预测经期"淡粉点不可见 |
| `10-选中经期日-浅色-放大3x.png` | 浅色下同样的"环 = 填充"问题 |

![深色整月](审查素材-日历M3E/01-深色-整月.png)
![浅色整月](审查素材-日历M3E/02-浅色-整月.png)
![整屏档](审查素材-日历M3E/03-整屏档.png)
![横屏双栏](审查素材-日历M3E/04-横屏-双栏.png)
![字号200%](审查素材-日历M3E/05-字号200%.png)

---

## 11. 实施记录（2026-11-23，全部 17 项已落地）

> 与首页报告同一口径：**第 4/5 节保留为改造前的基线**，不要按其中的"现状"理解当前代码。
> 验证：`./gradlew :app:compileDebugKotlin`、`:app:testDebugUnitTest`（新增 `DateRangeWithoutYearTest` 2 例）均 BUILD SUCCESSFUL；
> 同一台 AVD 复核深/浅色、字号 200%、横屏双栏、整屏档、点击收档，截图见 `docs/审查素材-日历M3E/after/`。

### 11.1 逐项对照

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 必改 1 | 选中环 1.00:1 + 图例"环=今天" | ✅ | 选中环改为**画在填充内部**、颜色取"当前填充的 content 色"（`onPeriod` 6.47 / `onPredictedPeriod` 10.08 / `primary` 14.75），任何底色上 ≥6:1；图例拆成「今天（实心点）」与「已选中（2dp 环）」两项，与网格一一对应；`LegendOutlinedDot` 删除，`cal_legend_today_selected` 换成 `cal_legend_selected` |
| 必改 2 | 选中填充 = `primaryContainer` = 预测经期 | ✅ | 删除 `isSelected -> primaryContainer`：选中只由环表达，**UI 状态不再借用相位/预测色** |
| 必改 3 | 预测经期图例 1.46:1 | ✅ | 预测日改成**浅底 + 虚线**（`onPredictedPeriod` 1.5dp 虚线，线型是与颜色无关的第二通道，对比度 ≥10:1）；图例小样同款虚线（1.2dp）；选中环改用主色实线，与虚线不混淆 |
| 必改 4 | 整屏档无动作入口 | ✅ | 整屏档点任意日期 → 自动收档到"整月"并滚回顶部，选中日面板随之出现（方案 b） |
| 必改 5 | 2× 字号数字顶出圆 | ✅ | 圆径 = `max(手机档, 格宽×0.66, 上限 56dp) × fontScale(≤1.45)`，再用 `(格子宽 − 6dp)` 封顶；字号上限按 `Dp.toSp()` 反推（已除掉 fontScale），行高 `fontSize × 1.25`；AppType 新增 `calendarDayNumber`；顶栏 `fontScale ≥ 1.5` 换 `MediumTopAppBar`，标题独占一行 |
| 必改 6 | 读屏只有"23"、图例文案错、把手 32dp | ✅ | 每格用 `clearAndSetSemantics` 压成**一个**节点：`contentDescription = "2026年11月23日 星期一"` + `stateDescription` + `selected` + `role` + `onClick(label)` + `collectionItemInfo`；`MonthGrid` 加 `CollectionInfo(rows, 7)`；把手命中区 32 → **48dp**；`cal_legend_hint` 改为"数字下方的对勾" |
| 应改 1 | 翻月拆在顶栏两端 | ✅ | 标题位改成 `Row { ‹ 月份 › }`，两枚箭头夹住标题；`今天` 常规字号仍是 `TextButton`，≥150% 收成图标钮 |
| 应改 2 | 横屏主操作出屏 | ✅ | 双栏把「选中日面板」移到右栏顶部（日历左栏只放网格），横屏首屏即可编辑（`after/04`） |
| 应改 3 | 本月记录重复 / 单日区间 | ✅ | 单列「本月记录」默认**收起**（可展开，带 chevron 与 `stateDescription`），双栏常驻；`dateRangeWithoutYear` 单日直接返回单日文本，并补 `DateRangeWithoutYearTest` |
| 应改 4 | 类型层级 / 字号覆盖 | ✅ | 面板日期改用 `AppType.calendarPanelDate()`（24sp 粗体），状态行 `bodyMedium`；4 处就地字号收进 `AppType`（`calendarWeekday` / `calendarDayNumber` / `calendarLegendLabel` / `calendarMetricValue`） |
| 应改 5 | 流量档用 alpha | ✅ | 删除 `flowAlpha`；行首圆点只表达"这天属于经期"（完整色），档位由右侧文字（量少/中等/较多）承担 |
| 应改 6 | 禁用态不可见 | ✅ | 删除翻月 `Icon` 上的显式 `tint`，禁用色交还 `IconButton` |
| 应改 7 | 死配置 / 断点口径 | ✅ | 删掉永不生效的 `scrolledContainerColor`；删除 `calendarTopBarExtraTop()`（`LocalTopBarInset` 恒 0）；宽窗形态改由**窗口类**（`AppFormFactor`）判定、矮窗用 `WideCompact`；`AppFormFactor.kt` 的注释同步改写 |
| 可改 1 | 月份标题无 heading | ✅ | 标题加 `semantics { heading() }` |
| 可改 2 | 占位固定 6 行 | ✅ | 占位块按 `(leading + daysInMonth + 6) / 7` 计算真实行数 |
| 可改 3 | 未来日/空态信息缺口 | ✅ | 未来日面板补「今天 / 预测经期或相位 / 已记录」状态行；「本月记录」为空时给 `cal_empty_hint` 引导，不再整块消失 |
| 可改 4 | 整屏档无信息增量 | ✅ | 整屏档把流量**写成文字**（量少 / 量中等 / 量多）+ 有备注的小图标；点状流量标记已删除（用户反馈"看不出是什么意思"，见 11.6） |

### 11.2 与报告建议不同的地方

**① 宽窗形态由窗口类判定，另加"最小可用列宽"兜底。** `wideForm = formFactor != Portrait`、`compactHeight = formFactor == WideCompact` 都按规定走窗口类；但"能不能真的并排"还要求日历列 ≥ **336dp**（7 列 × 48dp 触摸目标）：600–799dp 的窗口被导航轨吃掉 80dp 后只剩 520–719dp，强行并排会把日期格压到 36dp 以下。这是**最小可用列宽的保护**，不是第二套断点——窗口类仍然是唯一的形态开关。

**② 整屏档没有塞症状集合。** 症状是多选集合，塞进 58–75dp 的格子只能变成一串色点，反而增加噪声；这一档的定位是"把这一天的记录先看一眼"，流量 + 心情 + 备注已经够用。

**③ 单列在宽窗里限宽 560dp 并把日期圆放大到格宽的 0.66。** 600–799dp 的窗口还没宽到能并排，如果让单列铺满，就是"把手机版横过来"：7 列摊到 600dp 以上、格子之间空得能跑马（`after/08` 是限宽后的效果）。

### 11.3 仍需人工验收（代码层无法替代）

1. **TalkBack**：本次用 `uiautomator dump` 验证了"每格只有一个节点、带完整日期 + 已选中状态 + 可点击"（改前是三个同尺寸节点：可点 / 名称 / 按钮各一个），但朗读顺序与"双击查看这天"的措辞仍需实机听一遍。
2. **320dp 窄窗 × 200%**：本机 443dp，圆径上限逻辑按公式封顶，但窄窗下的实际观感未截图。
3. **RTL**：翻月箭头、图例换行、面板按钮右对齐未验证。
4. **整屏档收档动画**：点日期 → 弹簧收回 + 面板出现，需确认两段动画不打架（当前收档用 `liveHeight.animateTo`，面板用 `AnimatedVisibility` 淡入）。
5. **窗宽 600–799dp 的真机/折叠屏**：本次用 `wm size 1770×2364`（726dp）验证了单列限宽与 38→55dp 的圆径提升；真实折叠屏内屏（≈670–700dp）建议再走一遍。

### 11.4 拖拽回弹时下方内容闪一下（2026-11-24 修复）

**症状**：从"收成一周"往下拖回"整月"，松手后手柄下方（选中日面板 / 图例 / 本月记录）会先消失一下、再淡入。

**根因**：那三块内容包在 `AnimatedVisibility(visible = !stretch)` 里，而 `stretch` 用的是**瞬时高度** `liveHeight > monthTarget + 0.5f`：

1. 拖到整月附近时手指稍微冲过头（实测松手瞬间 `h = 834px`，`monthTarget = 783px`），`stretch` 立即变 `true` → 面板开始淡出；
2. 松手吸附走 `motionScheme.defaultSpatialSpec()` 的弹簧，本身会**过冲**（749 → 783 会冲过 783 再回落），继续越过 0.5px 阈值 → 又一次 `true`；
3. 回落后变 `false` → 面板再淡入。"消失 → 淡入"正好闪一次。

**修法**：两条判定都从"瞬时值"改成"意图"。

```kotlin
val expandedMidpoint = (monthTarget + expandedTarget) / 2f
val expandedIntent = dragging && liveHeight.value > expandedMidpoint
val stretch = if (dragging) expandedIntent else calendarSize == CalendarSize.EXPANDED
```

- 拖动中：越过整月/整屏的**中点**才算要铺满。中点也正是松手吸附的分界（更近整月就回整月），手在整月附近冲过头不再触发；
- 非拖动：只看**已提交的档位**。弹簧过冲不再影响可见性，松手后不会出现"消失再出现"。

**验证**（临时 logcat 打印 `stretch / dragging / h / monthTarget`，验证后已删除）：

| 操作 | 日志 | 结果 |
|---|---|---|
| 收成一周 → 拖回整月 | `dragging=true h=225` → `dragging=false h=749` → 弹簧归位 783 | `stretch` **全程 false**，一次 true 都没有 |
| 整月 → 拖向铺满 | `h=785`(false) → `h=1235`(true，越过中点 1232) → 松手 `h=1414` | 只翻转一次，落定 EXPANDED 后保持 true（预期） |

### 11.5 拖向整屏的途中日历不跟手变大（2026-11-24 修复）

**症状**：从"整月"往下拖向"整屏"时，前半段日历几乎不长，只是下方留白变大；到某个点才突然铺满整屏。

**根因**：行高是**二值**的。非铺满档时每一行固定 `cellHeight`、网格按自然高度绘制（视口变高只是露出更多空白），只有跨过"铺满"判定后才切成 `Modifier.weight(1f)` 均分。于是拖动过程中视口在长、内容不长，跨阈值那一帧才一次性铺开。

**修法**：把行高改成**视口的连续函数**，删掉 `fillHeight` 分支与 pager 的 fill 模式切换。

```kotlin
// MonthGrid：视口比自然高度高多少，就由这几行平均分掉多少
val rowHeight = with(density) {
    maxOf(cellHeight.toPx(), viewportPx / rows.size.coerceAtLeast(1)).toDp()
}
Row(Modifier.height(rowHeight))   // 不再用 weight，也不再有二值分支
```

- 周视图 / 整月：`viewportPx / rows ≤ cellHeight`，行高 = 自然行高，行为不变（偏移仍负责把锚点行居中）；
- 整屏：`viewportPx / rows` 更大，行高恰好等于"视口 ÷ 行数"，网格始终铺满且**逐帧**跟随手指；
- `CalendarPager` 不再按 `stretch` 切 `fillMaxHeight` / `weight`，`MonthGrid` 恒用 `naturalHeightFromTop()`（那条"溢出会被父级垂直居中"的坑仍然绕开）。

**验证**：按住把手分三次 `MOVE`（1400 → 1650 → 1850），逐帧截图量行间距：**150 → 205 → 257 px** 连续增长（`after/09-11`）；松手吸附日志 `h=1315 → 1680（EXPANDED）`、反向 `h=993 → 783（MONTH）`，两端都落在正确档位。

### 11.6 整屏档的流量点改成文字（2026-11-24）

**症状**：整屏档里日期格下方出现 1–3 个小点，用户不知道是什么意思（"不然我都不知道是什么意思"）。

**根因**：`FlowDots` 用"点的个数"编码流量三档（1/2/3 点 = 量少/中等/多），但点没有任何语义锚点，也没有图例解释；3dp 的点在 2× 字号下还不会放大。

**修法**：

- 把点换成文字：`量少 / 量中等 / 量多`，直接复用历史页的 `FlowLevel.historyDisplayNameRes()`，不自造文案；
- 新增排版角色 `AppType.calendarCellMeta()`（9sp / 12sp），不再在屏幕层写字号；
- **字号在本行钳到 1.3×**：格子宽固定为屏宽的 1/7，"量中等"三个字在系统 2× 时也不会顶到相邻格；
- 读屏的 `stateDescription` 同步升级为「已记录 · 量少」（复用已有字符串 `cal_recorded_flow`）；
- 心情 emoji 从格子里移除：emoji 宽度随字号放大、不可控，心情仍可在选中日面板与「本月记录」里看到。有备注仍保留 8dp 小图标。

**验证**：深色 100% 与 200% 字号下截取 23 号格，"量少"都在格内、无裁切（`after/12、13`）；`compileDebugKotlin` / `testDebugUnitTest` 通过。







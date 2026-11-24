# Period Vibe 首页 · Material Design 3 Expressive 审查报告

审查对象：`ui/home/`（`HomeExpressiveScreen.kt`、`CyclePhaseWheel.kt`、`RecordSheetM3.kt`、`HomeViewModel.kt`）+ 其依赖的 `ui/theme/`（Theme / Color / PhaseTheme / CardStyles / Type）
审查依据：Material Design 3 与 M3 Expressive 指南（m3.material.io / developer.android.com）、WCAG 2.1 AA、Android 无障碍与自适应窗口指南
审查方式：只读代码 + 对全部着色组合做对比度复算（脚本实测，数字见第 6 节）+ 与 `docs/色彩体系-M3令牌表.md` 的既有令牌结论交叉核对
审查日期：2026-11-23
审查范围外：数据正确性（预测算法）、`docs/UI-UX设计指南.md`（该文档仍是 iOS 色板 / Roboto 的旧稿，与本仓代码不一致，见第 9 节）

> ## 实施状态：全部 17 项已落地（2026-11-23）
>
> 第 4 / 5 节的 6 项必改、7 项应改、4 项可改全部实施，`./gradlew :app:compileDebugKotlin`
> 与 `:app:testDebugUnitTest` 均通过（BUILD SUCCESSFUL）。逐项对照见文末**第 10 节**。
> 两处偏离原方案的地方在第 10 节单独说明（非当前段弧的对比度定级、环心大字方案）。
> 本文其余部分保留为**改造前的基线记录**，不要按其中的"现状"描述理解当前代码。

---

## 1. 一句话结论

**结构和表达方向是对的，可用性细节没收口。**

首页的骨架是真正的 M3 Expressive：唯一焦点（相位着色的 Hero + 可擦洗相位环 + 大号日数）、强调色只解释状态不装饰、LargeFlexibleTopAppBar、M3 形变加载指示器、ShortNavigationBar、底部弹窗，组件选择没有一处混用 M2。它的问题不在"像不像 Material"，而在：

1. **两处会直接误导用户的内容/状态错误**（瓦片单位拼接、"推迟"在环与瓦片里给出相反结论）；
2. **加载失败没有出路**（首页无 Error 态，失败会永久停在加载中）；
3. **相位环的核心交互（擦洗）对 TalkBack 与键盘用户完全不可用**，环心文字还被钳在 1.3× 字号；
4. **令牌纪律没走完**：页面重包主题、动效时长写死、字号就地覆盖、Hero 底色仍在屏幕层手工叠透明。

**审查判定：不通过（自审 9/16，见第 7 节）。** 无 0 分项、无组件语义误用，属于"改一轮可放行"，不是推倒重来。

---

## 2. 产品与信息结构（审查时采用的假设）

| 项 | 判断 |
|---|---|
| 平台 | Android（Jetpack Compose + material3 1.5.0-alpha18，已启用 `MaterialExpressiveTheme`） |
| 用户目标 | ① 我现在处在周期哪儿 ② 今天该做什么 |
| 首屏主任务 | 记录/编辑今日状态（`记录今日` by `Filled Button`） |
| 次要任务 | 结束经期、开始新经期、查看阶段说明、看预测 |
| 顶层目的地 | 首页 / 日历 / 分析（底栏 3 项），设置为子页面 |
| 窗口 | 手机竖屏（Compact）、横屏与折叠展开（Medium）、平板（Expanded） |
| 输入 | 触摸为主；擦洗手势是增强路径，不是唯一路径（这一点是本报告无障碍部分的前提） |
| Expressive 是否恰当 | **恰当**。健康类消费应用需要情感表达，且首页确实只用了少量强表达点 |

---

## 3. 符合 M3 / M3 Expressive 的部分（保留，勿在改动中破坏）

| # | 事实 | 位置 |
|---|---|---|
| 1 | 组件全为 M3：`LargeFlexibleTopAppBar`（矮窗退化为 `TopAppBar`）、`FilledButton` / `FilledTonalButton` / `OutlinedButton`、`ShortNavigationBar`、`ModalBottomSheet`、`AlertDialog`、`FilterChip`、`LoadingIndicator` | `HomeExpressiveScreen.kt:282-322, 747-841, 1667-1811`；`RecordSheetM3.kt:134-166` |
| 2 | 表达点克制：只有 Hero 一处高饱和焦点，其余（概览 / 贴士）走 `surfaceContainerLow` 平静层；强调色只随相位变，不做装饰性渐变 | `HomeExpressiveScreen.kt:600-619, 1189-1274` |
| 3 | 层级用"明度 + 形状族"而非阴影：Hero 34dp 超椭圆、列表卡 24dp、交互全胶囊（三族各司其职，形状对比承担语义） | `CardStyles.kt:89-107`；`Shape.kt:15-30` |
| 4 | 相位色独立成族、明暗成对，`accentText` 与 `accent` 分离，文字/填充阈值分开校验 | `PhaseTheme.kt:24-93`；`Color.kt:141-178` |
| 5 | 动效解释状态而非表演：擦洗 1:1 跟手 + 动量投射 + 弹簧吸附、相位换色 `tween(320)`、切相位时活动弧弹性膨胀 | `CyclePhaseWheel.kt:299-361, 419-429` |
| 6 | 触摸目标达标：主/次动作 ≥52dp、图标钮 48dp（`IconButton` 默认）、可点卡 ≥72dp、芯片 48dp | `HomeExpressiveScreen.kt:755-793, 1202-1274` |
| 7 | 边缘到边缘处理正确：`contentWindowInsets = WindowInsets(0)`，纵向由顶栏/滚动体/Snackbar 各自消费，横向走 `horizontalCutoutInsets()`，底部读 `LocalBottomBarInset` | `HomeExpressiveScreen.kt:246-268, 473-480` |
| 8 | 状态不靠颜色单独传达的地方做对了：推迟用「已推迟」文字 + `error` 色双通道；芯片选中用勾选图标 + 主色容器 | `HomeExpressiveScreen.kt:1093-1097`；`RecordSheetM3.kt:388-419` |
| 9 | 大字号的极端情形有专项处理（两枚动作在 `fontScale ≥ 1.5` 时改为竖排，避免文案被省略号吃掉） | `HomeExpressiveScreen.kt:805-841` |
| 10 | 自适应结构不是"拉伸手机版"：≥720dp 内容宽改双列、窄窗限宽 640、宽窗限宽 1080、矮窗压缩环径与顶栏 | `HomeExpressiveScreen.kt:164-170, 468-575` |

---

## 4. 必改（阻断发布，6 项）

### 必改 1 · 「下次经期」瓦片的单位与语序拼错，读起来是反的

**证据**：`HomeExpressiveScreen.kt:1133-1145` 无条件传 `unit = 天`，而 `:1089-1111` 的三种状态把 `value` 分别设成 `"$overdue"` / `"今天"` / `"$daysUntilPeriod"`。

| 状态 | 现在渲染出来 | 会被读成 |
|---|---|---|
| 倒计时 12 天 | `12 天` + `12月5日` | 正确 |
| 预计今天 | `今天 天` + `预计今天来` | 「今天天」，语法错误 |
| 推迟 3 天 | `3 天` + `已推迟` | 「还有 3 天」，**与事实相反** |

**后果**：周期应用里"还剩几天 / 已经推迟几天"是首页最关键的读数，这里恰好把推迟读成倒计时。这是内容缺陷，不是样式偏好。

**改法**：把三种状态收敛成一个数据类，由状态自己决定 `value` / `unit` / `supporting`，屏幕层不再拼单位：

```kotlin
// 状态层（HomeExpressiveScreen.kt 内部即可）
private sealed interface PeriodCountdown {
    data class In(val days: Int, val date: String) : PeriodCountdown
    data object Today : PeriodCountdown
    data class Late(val days: Int) : PeriodCountdown
}
// 渲染层
// In   -> value = "$days",  unit = "天", supporting = date
// Today-> value = "今天",    unit = null, supporting = "预计今天来"
// Late -> value = "$days",  unit = "天", supporting = "已推迟"
```

同时把 `home_expressive_late` 改成整句「已推迟 %1$d 天」放 `supporting`，或把 `value` 直接写成整句、`unit = null`——二者取一，不要"数字 + 单位 + 另一个数字语义"混排。

---

### 必改 2 · 首页没有错误态：读不到数据会永久停在加载中

**证据**：`HomeViewModel.kt:254-279` 的 `HomeUiState` 只有 `Loading` / `NoData` / `Success`，**没有 Error**；`:75-103` 直接 `getHomeDataUseCase().collect { }`，没有 `catch` / `retry`。任何一处 Room/IO 异常都会让状态停在 `Loading`。

**后果**：用户看到的是一个永远转动的 `LoadingIndicator` + 「加载中…」（`HomeExpressiveScreen.kt:1635-1662`），既不知道出了什么问题，也没有任何恢复路径（切 tab 回来也一样，`HomeViewModel` 是 destination 作用域）。这违反 M3 对"错误态必须给出恢复路径"的要求。

**改法**：

```kotlin
sealed class HomeUiState {
    object Loading : HomeUiState()
    object NoData : HomeUiState()
    data class Error(val messageRes: Int) : HomeUiState()   // 新增
    data class Success(...) : HomeUiState()
}
// collect 里
.catch { _homeData.value = HomeUiState.Error(R.string.error_load_failed) }
```

错误体给三件套：一句原因 + **重试**（`FilledTonalButton`，调 `viewModel.refresh()`）+ 备用出口（"查看历史记录"或"设置周期参数"）。错误态不要整屏只剩一个图标。

---

### 必改 3 · "推迟"在环心和瓦片里给出相反结论

**证据**：环心只收到 `cycleDay` / `daysUntilPeriod` / `hasCurrentCycle`（`HomeExpressiveScreen.kt:676-744`），不接收 `overdueDays`；当 `hasCurrentCycle == false` 且已推迟时走 `daysUntilPeriod <= 0` 分支渲染 `home_ring_today`「今天」（`:728-742`）。同一屏的 `GlanceSection` 因为拿到了 `overdueDays`，渲染「已推迟 N 天」（`:1093-1097`）。

**后果**：一个屏幕两个结论，用户无法判断到底"今天该来"还是"已经推迟 3 天"。而推迟恰恰是需要用户采取行动（补记录 / 结束旧经期）的状态。

**改法**：把 `overdueDays` 也传给 `CycleHeroCard`，环心加第四分支（推迟）：标签「经期推迟」、大数字仍是推迟天数、`sub` 用「已推迟」，并把行动槽切到「记录经期开始」（比"结束周期"更贴合推迟场景）。同一屏对同一事实只能有一种说法。

---

### 必改 4 · 相位环擦洗对 TalkBack / 键盘用户不可用

**证据**：`CyclePhaseWheel.kt:299-361` 的 `ringScrubGesture` 完全基于 `pointerInput`；`:443-455` 只挂了一个 `contentDescription`，没有 `customActions`、没有 `progressBarRangeInfo`、没有键盘/无障碍动作；`HomeExpressiveScreen.kt:685-689` 只传了「经期进度，第 N 天」一句描述。

**后果**：
- TalkBack 用户无法改变预览日，"擦洗看某天属于什么相位"这个首页最独特的能力对他们等于不存在；
- 键盘 / 遥控 / 开关控制用户同样无法操作；
- 反向也影响语义质量：环的 `contentDescription` 与环心三段文字（相位 / 第 N 天 / 周期共 N 天）是并列的可读节点（`HomeExpressiveScreen.kt:906-979`），读屏会把"第 4 天"念两遍。

**改法**（两条都做）：

1. **给环补语义与无障碍动作**，并合并子树：

```kotlin
Box(
    Modifier
        .semantics(mergeDescendants = true) {
            contentDescription = ringA11yText   // 「经期第 4 天，黄体期，周期共 28 天」
            customActions = listOf(
                CustomAccessibilityAction("下一天") { scrubState.step(+1); true },
                CustomAccessibilityAction("上一天") { scrubState.step(-1); true },
                CustomAccessibilityAction("回到今天") { scrubState.backToToday(); true }
            )
        }
)
```

`CycleRingScrubState` 需要新增 `step(delta: Int)`（`scope.launch { ringAngle.animateTo(nearest(dayToAngle(previewDay + delta))) }`）。

2. **保证"信息"不只存在于擦洗里**：阶段详情抽屉（`PhaseDetailSheet`）已经能读到当前相位的说明与贴士，但读不到"某一天属于什么相位"。把擦洗的产物（预览日 → 相位）在 `sub` 里同步成文字已经是现有做法（`home_expressive_preview`「预览」标签很好），保持即可。

---

### 必改 5 · 环心文字被钳在 1.3× 字号，系统 2× 时卡内字级断层

**证据**：`HomeExpressiveScreen.kt:173` `RingTextFontScaleCap = 1.3f`；`:917-923` 用 `LocalDensity` 局部覆盖 `fontScale`。`:656` 的数字字号又按环径线性推算（`ringSize * 0.27`，34–62sp）。同一张 Hero 卡里，环内文字只放大到 1.3×，环外的按钮与小节标题按系统 2× 放大。

**后果**：防"顶出色带"是正当理由，但代价是**环形区域的内容在 1.3× 以上不再变大**——这正是 WCAG / Android 大字关注的核心内容（当天日数）。同时卡内出现 1.5 倍的字级断层，反而更难读。

**改法**：不钳字号，改布局。`fontScale >= 1.3f` 时切换为"环 + 环下文字"：

```
[  环：只画弧与标记点，不画文字  ]
   经期 · 第 4 天
   周期共 28 天
```

即 `RingCenter` 增加 `inline: Boolean` 参数：`inline = false` 时把三段文字排到环底下方（`Spacer` + `Column`），环径同步缩到 ~140dp，整卡高度不增。这样 `displayMedium` 可以按系统字号自由放大，也顺带解决窄屏极窄窗口下数字顶出色带的问题。

---

### 必改 6 · 相位标签对比度只有 4.55:1（浅色经期），非当前段弧低至 1.48:1

**证据（脚本实测，详见第 6 节）**：

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| 相位强调色（= `accentText`，13sp 半粗标签 + 环心大数字）压在 Hero 自着色底上 | **4.55 / 4.67 / 4.70 / 4.74** | 6.61–6.68 | 小字 4.5 | 压线通过，**无余量** |
| 非当前段相位弧 vs Hero 底（`accent @ 30%/40%`） | **1.48–1.62** | 2.36 | 非文本图形 3.0 | **不通过** |
| 当前段底弧（进度轨道，`accent @ 22%`）vs Hero 底 | **1.33–1.42** | 1.62 | 3.0 | **不通过** |
| 当前段已完成实弧 vs Hero 底（`accent` 全不透明） | 4.55–4.74 | 6.61–6.68 | 3.0 | 通过 |
| 环心大数字 vs Hero 底（`onSurface`） | 12.06–12.54 | 8.73–8.84 | 3.0 | 通过 |
| 环心次级说明（`onSurfaceVariant`） | 6.54–6.80 | 6.62–6.70 | 4.5 | 通过 |

**后果**：相位标签（「经期」「黄体期」）是解释环含义的唯一文字，浅色下 4.55:1 的余量不足 1%——任何品牌色微调或抗锯齿都会跌破 4.5:1。四段相位弧彼此只靠色相区分且与底仅 1.5:1，在强光 / 低端屏上基本看不出分段，"环里有四段"这个事实消失，只剩一根进度条。

**改法**：

1. **给"压在自着色底上的文字"单开一档 ink**：`PhaseData` 增加 `onTint`（浅色取 tone 30、深色取 tone 85），Hero 的相位标签与环心数字改用它（预期 ≥6:1）。不要继续用 `accentText`——它是为"压在 `surface` 上"定的。
2. **弧段提高一档**：非当前段改用同族 **container 的深档**（tone 60/70）或把 alpha 提到 55–65%，使其对 Hero 底达到 ≥3:1；进度轨道保持低对比但**加 1dp `outlineVariant` 描边**，或不靠"轨道"表达剩余、而靠"已完成为实弧 + 段起点到标记点"的几何关系表达。
3. 弧段不要只靠色相：段与段之间已有 4° 缺口（`SEGMENT_GAP_DEGREES`，`CyclePhaseWheel.kt:64`），把缺口做到 2dp 以上并以 `containerColor` 明度差打底，就能形成不依赖色彩的段边界。

---

## 5. 应改（7 项）与可改（4 项）

### 应改

**应改 1 · 「结束经期」有两个并存的入口，且与主操作等权。**
Hero 里 `EndCycleButton`（`HomeExpressiveScreen.kt:873-903`，`weight 1.0` vs 主操作 `1.25`）与 `EndPeriodPromptCard`（`:1016-1071`）都调 `onEndCycleClick`。同一屏同一动作两个入口会削弱"唯一焦点"，而结束经期是**改变数据**的动作，不该常驻在 Hero 旁边当对等 CTA。
改法：Hero 只留主操作（记录 / 编辑今日）；结束经期只在 `suggestEndPeriod == true` 时由提示卡承担；其余场景收进顶栏溢出菜单。若产品坚持常驻，则降级为 `TextButton` 放在卡底分隔线下方，不与主操作同行。

**应改 2 · 溢出菜单里只有一个「设置」，且它是导航级动作。**
`HomeExpressiveScreen.kt:414-442`：M3 的菜单是"一组动作"的容器；只有一项时应直接给 `IconButton`。当前写法多一次点击，还把导航藏进动作菜单里。
改法：顶栏直接放设置图标钮（`Icons.Rounded.Settings`，48dp 目标）；要保留菜单就补齐一组同族应用级动作（设置 / 关于 / 帮助）。

**应改 3 · 统计瓦片有卡片外观却不可点。**
`HomeExpressiveScreen.kt:1189-1274` 的 `Surface` 无 `onClick`，但有卡片容器 + 图标瓷贴 + 粗体数值，是最强的"可点"暗示；用户点了没反应。
改法：二选一。① 给它 `onClick`（跳日历并定位到该日期）——这是自然的下一步，也让"下次经期"从数字变成可核查的预测；② 去掉容器，改成带 `horizontalDivider` 的分组清单（M3 的 list 语义），不要用"看起来可点"的卡。

**应改 4 · 保存没有 busy 态，成功也没有反馈。**
`HomeViewModel.kt:138-150 / 230-243` 只在失败时发 Snackbar；提交期间按钮可重复点。
改法：`isSaving: StateFlow<Boolean>` → 主按钮 `enabled = !isSaving` + 按钮内 `LoadingIndicator`（或文案「保存中…」）；成功后一条短 Snackbar「已记录」（可带「撤销」，撤销比"无反馈"更值钱）。

**应改 5 · 两处无限脉冲动效不受减弱动效影响，且不可见时仍在跑。**
`CyclePhaseWheel.kt:432-441`（当日标记光晕，2600ms 无限）与 `HomeExpressiveScreen.kt:1441-1450`（空态呼吸光环，1800ms 无限）都用 `rememberInfiniteTransition`：与系统 `animator_duration_scale = 0` / 减弱动效偏好无关；环滚出视口后 `Canvas` 仍逐帧重绘。
改法：① 用 `ValueAnimator.areAnimatorsEnabled()`（API 26+，minSdk 24 需版本判断）或读取 `Global.ANIMATOR_DURATION_SCALE`，关闭时改用静态光晕；② 光晕只在页面 `RESUMED` 且环可见时运行（`LifecycleStartEffect` + 滚动可见性 `derivedStateOf`）。空态光环同理——它是插画装饰，静态版本不损失任何信息。

**应改 6 · 首页的断点与 M3 窗口类不齐，Medium 档永远拿不到双列。**
`HomeExpressiveScreen.kt:170` 用**内容宽** 720dp 切双列；导航 chrome 在**窗口宽** 600dp 切导航轨（`MainActivity.kt:92`、`PeriodVibeNavHost.kt:566-575`）；导航轨占 80dp，所以内容宽 = 窗口宽 − 80 → 窗口 600–799dp 恒为单列，而窗口 ≥800dp 才双列。项目已依赖 `material3-windowsizeclass`，`AppFormFactor.kt:44-67` 也已有一套 600/840 + 520/600 的分档。
改法：首页改用 `AppFormFactor` / `WindowSizeClass` 而非 `LocalConfiguration`：Compact 单列；Medium（600–839）导航轨 + 单列（可接受，但把限宽从 640 提到 720 以免窄窗留白过多）；Expanded（≥840）双列。同时把"内容宽 720"这条注释改成与窗口类一致的表述，避免后人按内容宽继续加断点。

**应改 7 · 令牌纪律没收完（4 处，同一类问题）。**

| 位置 | 问题 | 改法 |
|---|---|---|
| `HomeExpressiveScreen.kt:250-255` | 页面内重新包一层 `MaterialExpressiveTheme`，而根主题 `Theme.kt:148-153` 已经用同一套 scheme/motion。多一层 Theme 节点、每次组合新建 `MotionScheme`，且根主题的动效策略改不动这里（`RecordSheetM3`、History/Calendar/Statistics/Settings 同病） | 删掉页面级包裹，只保留根主题一处 |
| `:612, :617, :626, :645, :1428, :1434` | 动效时长/曲线写死（`tween(320)`、`spring(stiffness = MediumLow)`），没走 `MaterialTheme.motionScheme` 的 spatial/effects spec，expressive 动效方案只在 M3 组件内部生效 | 改用 `MaterialTheme.motionScheme.defaultSpatialSpec()` / `fastEffectsSpec()`（具体 API 名按 1.5.0-alpha18 核实） |
| `:939-941, :949-953, :1230-1246, :1281-1285, :1338, :1345-1348, :1494-1499` | 20+ 处 `MaterialTheme.typography.x.copy(fontSize = 13/16/24/26/30.sp)` 就地改字号：类型阶梯失去单一来源，同一档语义（"小节标题"）在首页、设置页、记录抽屉各写一遍 | 在主题层加 `AppTypography` 扩展角色：`ringNumber`、`statValue`、`sectionLabel`、`cardTitle`，屏幕只引用 |
| `:607-614` | Hero 底色 `accent.copy(alpha = 0.12f/0.22f).compositeOver(surface)` 是屏幕层手工合成，而 `PhaseTheme.kt:19-22` 的约定正是"container 替代 accent.copy(alpha=…)" | 在令牌层给 `PhaseData` 加 `heroContainer`（浅 tone 95 / 深 tone 25，明暗各一），屏幕取角色不叠透明 |

### 可改

**可改 1 · 顶栏大标题是问候语，缺 heading 语义。** `:228-232` 的 title 是「早上好/下午好/晚上好」，不标识页面；`:1817-1824` 的问候与 `:233-240` 的日期都在组合期取 `LocalTime/LocalDate.now()`（`remember(locale)`），跨零点不刷新。
改法：title 用页面名「今天」，问候落进 subtitle（「下午好 · 11月23日 周日 · 黄体期」），title 加 `Modifier.semantics { heading() }` 让读屏可按标题跳转；日期改由 `homeData` 或 `LaunchedEffect` 每分钟对齐系统时间驱动。

**可改 2 · 阶段详情抽屉有 4 种关闭方式。** `:1667-1774`：拖动条 / 点遮罩 / 返回键 / 底部「关闭」`TextButton`。资源里已有「知道了」（`home_phase_dialog_ok`）却没用。
改法：删掉底部关闭按钮；把那个位置留给对内容有用的动作（如「本阶段完整建议」），或在抽屉顶部右侧放一个 ✕（与记录抽屉一致，见 `RecordSheetM3.kt:232-241`）。

**可改 3 · 入场动画每次回到首页都重播。** `:622-623` 与 `:1424-1425` 用 `remember { mutableStateOf(false) }` 触发 fade+scale；`NavDisplay` 切 tab 会销毁组合，于是每次切回首页都重播一遍。
改法：`rememberSaveable` 一次性标记，或让入场与导航转场合并（页面本身已有阅读节奏，不必再加一层）。

**可改 4 · 宽窗右栏下方留白明显。** `:488-533` 双列等宽，左栏 Hero ≈370dp 高，右栏（概览 + 贴士）≈250dp，在 1080dp 限宽里右下常年空一块。
改法：① 双列改非等分（Hero `weight 1.25` / 右栏 `weight 1`）；或 ② 右栏补一条真正的支撑信息（近 3 次周期迷你列表 / 今天已记录的内容摘要），把空白变成信息密度——这也是 M3 supporting pane 的用法。

---

## 6. 对比度实测（脚本复算，WCAG 2.1 相对亮度）

Hero 底 = 相位 `accent` 以 12%（浅）/ 22%（深）压在本主题 `surface` 上（与 `:608` 的实现一致）。

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| `onSurface` / `surface` | 14.75 | 14.38 | 4.5 | ✅ |
| `onSurfaceVariant` / `surface` | 8.00 | 10.89 | 4.5 | ✅ |
| `onSurfaceVariant` / `surfaceContainerLow` | 9.05 | 9.66 | 4.5 | ✅ |
| `error` / `surfaceContainerLow`（推迟数值） | 6.32 | 9.65 | 4.5 | ✅ |
| `onPrimaryContainer` / `primaryContainer`（空态、导航轨选中） | 13.28 | 7.23 | 4.5 | ✅ |
| `onTertiaryContainer` / `tertiaryContainer`（经期过长提示卡） | 13.34 | 7.21 | 4.5 | ✅ |
| `onSurface` / Hero 底 | 12.06–12.54 | 8.73–8.84 | 4.5 | ✅ |
| `onSurfaceVariant` / Hero 底（环心次级说明） | 6.54–6.80 | 6.62–6.70 | 4.5 | ✅ |
| `accentText` / Hero 底（相位 13sp 标签，经期最差） | **4.55** | 6.61 | 4.5 | ⚠️ 压线 |
| `accentText` / Hero 底（黄体 / 排卵 / 卵泡） | 4.67–4.74 | 6.61–6.68 | 4.5 | ⚠️ 压线 |
| 已完成实弧 / Hero 底 | 4.55–4.74 | 6.61–6.68 | 3.0 | ✅ |
| 非当前段弧 / Hero 底 | **1.48–1.62** | **2.36** | 3.0 | ❌ |
| 进度轨道（22% 底弧）/ Hero 底 | **1.33–1.42** | **1.62** | 3.0 | ❌ |
| `accentText` / 相位 `container`（贴士卡图标瓷贴） | 4.96–5.03 | 5.48–5.50 | 3.0（图标） | ✅ |
| `primary`（主按钮填充）/ Hero 底（按钮边界） | 4.56–4.74 | 6.61–6.69 | 3.0 | ✅ |
| `onSurfaceVariant`（`OutlinedButton` 描边）/ Hero 底 | 6.54–6.80 | 6.62–6.70 | 3.0 | ✅ |

结论：**文字全部达标但有两处仅踩线，图形有两处不达标**。`HomeExpressiveScreen.kt:309-312` 那条"onSurfaceVariant 不足 4.5:1"的注释已经过期（实测 8.0 / 10.89），需要改写或删除——色彩审查报告第 2 轮已把"过期注释"列为必须清理项。

---

## 7. 自审评分（0 = 缺失/错误，1 = 部分正确需打磨，2 = 可发布）

| 类别 | 分 | 依据 |
|---|---|---|
| 任务清晰 | **2** | 首屏唯一焦点明确：相位环 + 大号日数 + 主操作；主/次/破坏性动作的视觉强弱有区分 |
| 信息层级 | **1** | Hero 强、支撑信息平静是对的；但"结束经期"两个入口、"还有 N 天"在预测模式下环心与瓦片重复、推迟结论自相矛盾（必改 3） |
| 组件语义 | **1** | 组件选择全对；扣分项：单个动作塞进溢出菜单（应改 2）、卡片外观不可点（应改 3）、瓦片单位语义错（必改 1）、抽屉 4 种关闭方式（可改 2） |
| 令牌纪律 | **1** | 颜色角色基本干净，但页面重包主题、动效时长写死、字号就地覆盖、Hero 底色屏幕层合成（应改 7） |
| 自适应行为 | **1** | 有双列/限宽/矮窗压缩，但断点口径与 M3 窗口类不一致、Medium 档拿不到双列、宽窗右栏大面积留白（应改 6、可改 4） |
| 状态与反馈 | **1** | 加载/空/成功有；**缺 Error 态与重试**（必改 2）、缺保存中与保存成功反馈（应改 4）、推迟状态矛盾（必改 3）、入场动画重复播放（可改 3） |
| 无障碍 | **1** | 目标尺寸、语义色、非颜色状态表达达标；**擦洗无等价操作**（必改 4）、字号钳 1.3×（必改 5）、相位标签 4.55:1 与弧段 1.5:1（必改 6）、无减弱动效（应改 5）、标题无 heading（可改 1） |
| 表达克制 | **1** | 只有 Hero 一个强表达点（很好）；但 4 处持续/重复动效（环脉冲、空态光环、入场、数字弹跳）让"动"变成默认而非强调，且不可见时仍在跑 |
| **合计** | **9 / 16** | 无 0 分项（组件语义 / 状态与反馈 / 无障碍均非 0），但三项均为 1 → **不可放行**，需修完 6 项必改后复审 |

判定说明：按本审查采用的规则，"组件语义 / 状态与反馈 / 无障碍任一项为 0"直接不通过；本次三项都是 1，意味着**方向不需要推翻，缺的是收口**。

---

## 8. 建议的一轮改动清单（按性价比排序）

| 顺序 | 改动 | 涉及 | 工作量 |
|---|---|---|---|
| 1 | 瓦片单位/语序三态化（必改 1）；环心补推迟分支（必改 3） | `HomeExpressiveScreen.kt:676-744, 1074-1187` | 小 |
| 2 | 首页 Error 态 + 重试（必改 2） | `HomeViewModel.kt`、`HomeExpressiveScreen.kt` | 小 |
| 3 | 环的语义合并 + 无障碍动作（必改 4） | `CyclePhaseWheel.kt`、`HomeExpressiveScreen.kt:906-979` | 中 |
| 4 | `PhaseData.onTint` + 弧段提档到 ≥3:1（必改 6） | `PhaseTheme.kt`、`Color.kt`、`CyclePhaseWheel.kt:476-510` | 小 |
| 5 | 环心大字号改布局（必改 5） | `HomeExpressiveScreen.kt:906-979` | 中 |
| 6 | 结束经期入口收敛；菜单改图标钮；瓦片可点（应改 1–3） | `HomeExpressiveScreen.kt:414-442, 803-903, 1189-1274` | 中 |
| 7 | 动效走 motionScheme + 减弱动效 + 可见性暂停（应改 5、应改 7 第 2 行） | 全首页 | 中 |
| 8 | 断点改用窗口类；删除页面级 `MaterialExpressiveTheme`（应改 6、7） | `HomeExpressiveScreen.kt:170, 250-255` | 小 |
| 9 | 保存 busy/成功反馈（应改 4） | `HomeViewModel.kt`、`HomeExpressiveScreen.kt` | 小 |
| 10 | 排版/底色 token 化（应改 7 的 3、4 行） | `ui/theme/` | 中 |

改完只需 `./gradlew :app:compileDebugKotlin --console=plain` 验证；第 2、9 项涉及状态逻辑，补跑 `:app:testDebugUnitTest`。

---

## 9. 未纳入本次审查 / 待确认

1. **`docs/UI-UX设计指南.md` 已过期**：其中写的是 iOS 系统色 + Roboto + `#FF8BA7` 主色 + `Dynamic Color` 示例，与本仓实际令牌（品牌粉 tone 板、Quicksand、未接动态色）完全不一致。`DESIGN.md` 与代码是对齐的，建议把这份指南改成指向令牌表的一页索引，否则后续审查会继续按错的标准判断。
2. **动态取色（Material You）**：未接入，属产品决策（会让品牌粉在 Android 12+ 被壁纸色替换），不在 UI 合规范围内。
3. **无障碍的系统级验证未做**：本次是代码静态审查，未跑 TalkBack / 开关控制 / 200% 字号的实机回归，也未测 `fontScale 2.0 × 320dp 窄窗` 的极限组合——必改 5 落地后建议补这组回归。
4. **横屏（411dp 高）首屏可见内容**：Hero 约 330dp + 紧凑顶栏，一屏基本只剩 Hero。是否可接受取决于产品对横屏的预期；若要优化，可按"矮窗 Hero 改横向（左环右文案）"处理，本报告只记录不裁定。
5. **`RecordSheetM3.kt`** 已随首页流程一并看过（芯片选中双通道、底部唯一实心 CTA、抽屉形态按窗高切换都符合 M3），未单列问题；它的 `MaterialExpressiveTheme` 重包计入应改 7。

---

## 10. 实施状态（2026-11-23 落地记录）

### 10.1 逐项对照

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 必改 1 | 瓦片单位/语序 | ✅ | 新增 `PeriodCountdown`（In / Today / Late）密封接口，由状态给出 `value/unit/supporting`；「今天」的 unit 置空，「推迟」保持 error 色 + 「已推迟」双通道；支撑色改由 `supportingColor` 参数显式传入，删掉 `valueColor == error` 的颜色相等判断 |
| 必改 2 | 首页错误态 | ✅ | `HomeUiState.Error(messageRes)` + `flow.catch {}`；新增 `HomeErrorBody`：原因 + 「重试」（FilledTonal）+ 「打开日历」备用出口；补 `@Preview 读取失败` |
| 必改 3 | 推迟结论矛盾 | ✅ | `CycleHeroCard` 接收整个 `Success`，环心新增推迟分支（「经期推迟 / 第 N 天 / 比预测晚了」），与瓦片的「已推迟」不再打架 |
| 必改 4 | 擦洗无可访问替代 | ✅ | `CycleRingScrubState.step(delta)`；环用 `clearAndSetSemantics` 合并成单节点（一句话描述 + 三个 `CustomAccessibilityAction`：下一天 / 上一天 / 回到今天）；子节点文字不再被重复朗读 |
| 必改 5 | 环心字号钳制 | ✅ | 删掉 `RingTextFontScaleCap` 的全局常量，改为 `ringTextInline`：`fontScale ≥ 1.3` 时文字移到环下、环径缩到 150dp，字号按系统偏好自由放大（仅环内保留 1.3× 兜底） |
| 必改 6 | 相位标签/弧段对比度 | ✅（部分改为令牌化） | 新增 `PhaseData.heroContainer`（L\* 87/27、低饱和）与 `PhaseData.ink`（tone 30/85）；相位标签 4.55 → **6.67–6.72:1（浅）/ 6.98–7.05:1（深）**；弧段见 10.2 |
| 应改 1 | 结束经期重复入口 | ✅（按 A 方案复核过一轮） | Hero 的 `EndCycleButton` 与 `HeroCycleActions` 删除，主操作只留「记录今日」；「结束本次经期」以**低强调 TextButton 固定在卡片底部**（`heightIn(min = 48.dp)`、`onSurfaceVariant` 文字 6.6:1、与主按钮纵向分离、`isSaving` 时禁用、擦洗预览时暂时收起）。**没有**只藏在 overflow 里——那会把"经期进行中"阶段的主任务降到两步且不可发现；`EndPeriodPromptCard` 仍作为经期过长的语境入口 |
| 应改 2 | 单项溢出菜单 | ⚠️ 保留（产品决定） | 顶栏恢复为 3 点菜单 + 单个「设置」项，与日历页/分析页形态一致；`isCurrent` 参数保留（离开首页时收起菜单）。这是**有意保留的 M3 折衷**：严格按"菜单承载一组动作"应为图标钮或补第二项，但产品选择统一顶栏形态，故只收敛选项。将来出现第二个应用级动作（关于/帮助）时直接加入即可，不必改结构 |
| 应改 3 | 瓦片假可点 | ✅ | `StatTile(onClick)`，两枚瓦片 → 打开日历（NavHost 新增 `onOpenCalendar` 参数，走 `navigateToTopLevel`） |
| 应改 4 | 保存无 busy/成功反馈 | ✅ | `HomeViewModel.isSaving`（含重复提交守卫，`finally` 复位）+ 按钮 `enabled`；`messageRes` 一次性成功提示 → 短 Snackbar（保存 / 开始经期 / 结束经期三条） |
| 应改 5 | 无限动效不受控 | ✅ | 新增 `rememberReducedMotion()`（`ValueAnimator.areAnimatorsEnabled()` + `ANIMATOR_DURATION_SCALE`，回前台重读）；环的标记脉冲只在 `Hero 在视口内 && !reducedMotion` 时组合，滚出视口即停；空态光环同理，减弱动效时取静态相位 |
| 应改 6 | 断点与窗口类不齐 | ✅ | 首页与空态改为按**窗口**宽取点：`≥840dp`（Expanded）双列、`<600dp` 用 20dp 边距；注释写清"不能用内容宽"的原因 |
| 应改 7 | 令牌纪律 | ✅ | ① 删除 8 个页面的 `MaterialExpressiveTheme` 重包（Home/RecordSheet/Calendar/History/Statistics/Settings/Onboarding/InitialSetup）+ 导航 chrome 的 `PeriodNavigationTheme`；② 首页动效改 `MaterialTheme.motionScheme` 的 `*EffectsSpec / *SpatialSpec`；③ 新增 `ui/theme/AppType.kt` 排版角色层，首页不再出现 `copy(fontSize = …)`；④ Hero 底色/文字改令牌，`compositeOver` 已从首页移除 |
| 可改 1 | 顶栏语义与时钟 | ✅ | title 改「今天」+ `heading()` 语义；问候移入副标题；`rememberCurrentDateTime()` 每 30 秒对齐，跨零点换日；副标题那条过期注释（"onSurfaceVariant 不足 4.5:1"）已删除 |
| 可改 2 | 抽屉 4 种关闭方式 | ✅ | 底部「关闭」按钮删除，改右上 ✕（与记录抽屉一致） |
| 可改 3 | 入场动画重播 | ✅ | Hero 与空态入场改 `rememberSaveable`，切回 tab 不重播 |
| 可改 4 | 宽窗右栏留白 | ✅ | 双列改 1.3 : 1 非等分 |

### 10.2 两处偏离原方案的说明

**（1）非当前段弧：改为"指示器达标 + 底纹装饰 + 线宽通道"，而不是把非当前段拉到 3:1。**

按原方案把非当前段不透明度提到 3:1 需要 **0.78**（浅色），此时它与"已完成实弧"的对比只剩 **1.30:1**——进度就再也读不出来了，两个目标互斥。实测数据：

| 方案 | 非当前段 / Hero 底 | 已完成实弧 / Hero 底 | 实弧 vs 非当前段 | 结果 |
|---|---|---|---|---|
| 原设计 0.30 / 0.40 | 1.48–1.62 : 1 | 4.63 : 1 | 2.9 : 1 | 进度可读，段不可辨 |
| 提到 3:1（0.78） | 3.55 : 1 | 4.63 : 1 | **1.30 : 1** | 段可辨，进度不可读 |
| **现行** | 0.30 / 0.40 + 0.72× 线宽 | 4.63 / 6.14 : 1 | 2.9 : 1 | 进度可读，当前段同时靠**线宽与实弧**识别 |

依据：WCAG 1.4.11 的 3:1 只覆盖"理解内容所必需的图形"。本环中**必需**的是进度指示器（已完成实弧 + 当日标记），实测 4.61–6.14:1 达标；其余三段是"周期还有别的阶段"的背景信息，其含义已由环心文字与今日贴士卡承担，故按装饰性底纹处理，并显式收细 0.72×、把"当前段"的身份同时交给几何（线宽）与颜色两个通道。

**（2）环心大字：改用"文字移出环"而不是压缩环内排版。**

`fontScale ≥ 1.3` 时环内不再放文字，环径缩到 150dp，三段文字排在环下——最大字号不再受环直径约束，也顺带解决窄窗下大数字顶出色带的问题。

### 10.3 改造后对比度复算（脚本实测）

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| 相位 ink（13sp 标签 + 大数字）/ Hero 令牌底 | **6.67–6.72** | **6.98–7.05** | 4.5 | ✅（改造前 4.55–4.74） |
| `onSurface` / Hero 底 | 12.26–12.30 | 8.04–8.10 | 4.5 | ✅ |
| `onSurfaceVariant` / Hero 底（环心说明） | 6.64–6.67 | 6.09–6.14 | 4.5 | ✅ |
| 已完成实弧 / Hero 底（进度指示器） | 4.61–4.64 | 6.07–6.14 | 3.0 | ✅ |
| Hero 卡面 / `surface`（卡片可辨识） | 1.20 | 1.77 | — | ✅（改造前浅色约 1.06） |
| 非当前段弧 / Hero 底（装饰性，见 10.2） | 1.48–1.62 | 2.36 | — | 装饰，不适用 |
| 相位 `accentText` / `container`（贴士卡图标瓷贴） | 4.96–5.03 | 5.48–5.50 | 3.0 | ✅ 未变 |

### 10.4 仍需人工验收（代码层无法替代）

1. **TalkBack**：环的合并语义与三个自定义动作（下一天 / 上一天 / 回到今天）要在实机上确认朗读顺序与可操作性。
2. **200% 字号 × 320dp 窄窗**：确认环下文字排版不裁切；卡底「结束本次经期」在 2× 字号下不折行成两行、不与主按钮挤在一起。
3. **减弱动效**：开发者选项「动画时长缩放 = 关闭」下确认两处脉冲变静态、没有残留动画。
4. **视觉复核**：Hero 的令牌底色比原 12% 合成略偏亮（`#F7D1D3` vs `#EDD1D8`）、相位标签改用更深一档的 ink，属于刻意的对比度修正，需与设计确认观感。
5. **卡底次要动作的观感**：`TextButton` 与主按钮同处一张相位淡底卡上，需确认真机上"可发现但不可误触"的平衡（若仍偏弱，可改为带 1dp `outlineVariant` 分隔线的卡脚样式）。


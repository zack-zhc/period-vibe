# Period Vibe UI 规范

> 范围：设计语言、色彩/字体/形状/间距令牌、动效、自适应布局、核心组件模式、文案与 i18n、无障碍、看 UI 效果的方法。命名/协程/测试/构建见 [code-guide.md](code-guide.md)，分层与数据流见 [architecture.md](architecture.md)。
> 核对基线：**以 master 代码为准**（应用 1.70.1 / versionCode 104）。文中数值全部来自当前源码常量，未在代码落地的约定不写入本文。

## 1. 设计定位与原则

结论：Material 3 Expressive 的组件与动效，叠加本项目"圆润有机（Aura Flow）"的形状/色彩令牌；层级靠色板明度差，不靠描边和投影。

- 主题入口：`MaterialExpressiveTheme` + `motionScheme = MotionScheme.expressive()`，排版与形状使用本项目令牌（[Theme.kt](../app/src/main/java/com/example/periodvibe/ui/theme/Theme.kt)）。
- 形状：无锐角。矩形容器最小 24dp 圆角；卡片用超椭圆；按钮、芯片、标签、输入框一律全胶囊。
- 卡片：`Surface` 只给 `shape + color`，无描边、无投影；页面底色 `surface`，卡面 `surfaceContainerLow`，靠明度差表达层级。
- 色彩：所有颜色都从 tone 板生成、全不透明；正文次级色用语义角色（`onSurfaceVariant` 等），不在屏幕层叠 alpha。
- 动效克制：只服务状态切换与手势反馈；常驻循环动效必须能被系统"移除动画"关掉。
- 表达性重点：首页大色块天色区承担情绪与相位；日历/分析/历史/设置回到标准 M3 顶栏 + 列表/卡片。

怎么用本文：改页面前先按 §4–§7 选令牌与布局档位，再按 §8 选组件模式；文案/无障碍在 §9–§10；看效果只按 §11。任何数值与代码冲突时，以代码为准并回来改本文。

## 2. 色彩

结论：品牌粉作种子、M3 tone 角色作骨架；相位色与扩展色是"内容语义"，固定 tone、不跟品牌色互换。

### 2.1 品牌种子与 tone 生成

- 种子色 = 品牌粉 `#FF2D55`（Lab h≈22.2°、C≈82.5）；**tone = CIELAB L***。
- 生成策略为 Fidelity：主色保持品牌彩度；辅色取种子彩度 1/3；三级色取 +72° 互补族；中性族彩度 3。
- 角色 → tone 就是 M3 基线映射；色相/彩度固定、只选 tone，越出 sRGB 时按彩度二分收敛。
- 令牌唯一出处：[Color.kt](../app/src/main/java/com/example/periodvibe/ui/theme/Color.kt)（浅/深各一套 + 固定色 + 相位色 + 分类色 + 插画色）。

### 2.2 浅色 / 深色 tone 映射

| 角色 | 浅色 tone | 深色 tone |
|---|---|---|
| primary / secondary / tertiary | 40 | 80 |
| onPrimary / onSecondary / onTertiary | 100 | 20 |
| *Container | 90 | 30 |
| on*Container | 10 | 90 |
| error | 40（固定红族 h 35） | 80 |
| surface / background | **94** | **6** |
| onSurface / onBackground | 10 | 90 |
| onSurfaceVariant | 30 | 80 |
| outline（功能描边） | 50 | 60 |
| outlineVariant（装饰分隔） | 80 | 30 |
| surfaceContainerLowest → Highest | 100 / 99 / 90 / 87 / 84 | 4 / **12** / 15 / 19 / 24 |

### 2.3 两处有意偏离 M3 基线

| 偏离 | 取值 | 原因 |
|---|---|---|
| 浅色 `surface` 基线 98 → 94；`surfaceContainerLow` 取 99 | 见上表 | 卡片无描边/无投影，卡面必须比页面更**亮**才能读出层级 |
| 深色 `surfaceContainerLow` 基线 10 → 12 | 见上表 | 同类原因，补偿无描边卡片的边界识别 |

改色时不要"修正"回基线；这两个值撑着全站的卡片层级。

### 2.4 扩展语义色 ExtendedColors

结论：M3 colorScheme 没覆盖的角色一律收进 `ExtendedColors`，通过 `extendedColors` 读取，不在屏幕层取色（[ExtendedColors.kt](../app/src/main/java/com/example/periodvibe/ui/theme/ExtendedColors.kt)）。

| 角色 | 取值 / 用途 |
|---|---|
| `segTrack` | = `surfaceContainerHighest`，分段控件轨道 |
| `illustrationNeutral` | 插画中性芯：浅白 / 深暖中性 `#514443` |
| `onPrimaryContainerSupporting` | `onPrimaryContainer` 78% 压在 `primaryContainer` 上的**实色版**；概览卡次级文字，实测 7.73:1 浅 / 4.83:1 深 |
| `sysGreen` / `onSysGreen` | 成功标记（h 144），成对使用 |
| `sysIndigo` / `sysOrange` | 图表序列（h 300 / 67），只做图形填充 |
| `moodHappy/Calm/Irritable/Anxious/Sad` | 情绪五档（h 88/150/55/330/268），只做图形 |

规则：扩展色一律不透明、按 tone 40（浅）/ 80（深）生成，对卡面 ≥6.2:1；正文次级色请直接用 `colorScheme.onSurfaceVariant`。

### 2.5 经期相位色与日历色

- 相位四族各自独立成族，与 primary/secondary/tertiary/error 完全解耦：menstrual = 品牌红偏移 −7°，follicular = 青 219°，ovulation = 紫 317°，luteal = 蓝 287°。
- 每族角色：`accent` tone 40/80（填充、弧段、标记点）、`container` 90/30（淡底）、`on*` 成对；首页 Hero 另给 `heroContainer`（L* 87/27 低饱和同族）+ `ink`（tone 30/85）。
- 已记录经期用 40/80，预测经期同族 80/30，靠明度区分（[Color.kt](../app/src/main/java/com/example/periodvibe/ui/theme/Color.kt)）。
- 用法约束（[PhaseTheme.kt](../app/src/main/java/com/example/periodvibe/ui/theme/PhaseTheme.kt)）：`accent` 只做填充/图形；文字图标压 `surface` 时用 `accentText`；淡底芯片用 `container/onContainer`；**不要把 `accent` 直接压在 `heroContainer` 上当文字**（仅 4.55–4.74:1，无余量；`ink` 为 6.67–7.05:1）。
- 日历专用角色（[CalendarColors.kt](../app/src/main/java/com/example/periodvibe/ui/theme/CalendarColors.kt)）：`period/onPeriod`、`predictedPeriod/onPredictedPeriod`、`ovulation`、`fertile`、`follicular`、`luteal`、`sundayInk`（复用 primary，不借 error）。相位→颜色统一走 `CyclePhase.phaseColor()`。

### 2.6 动态取色（Material You）

- 设置页「外观 → 系统动态取色」开启后，`colorScheme` 换成系统的 `dynamicLight/DarkColorScheme`，品牌粉让位；默认关闭，保持品牌观感。
- 只重算与 colorScheme 同源的三个角色：`ExtendedColors.segTrack`、`ExtendedColors.onPrimaryContainerSupporting`、`CalendarColors.sundayInk`；相位色、分类色、情绪色是内容语义，保持固定 tone 板。
- minSdk 31，动态取色在所有受支持设备可用，不写版本判断。

### 2.7 取色速查

| 场景 | 用哪个角色 |
|---|---|
| 页面底 | `colorScheme.surface` |
| 卡片 / 列表卡底 | `colorScheme.surfaceContainerLow` |
| 主文字、主图标 | `colorScheme.onSurface` |
| 次级文字、说明、注脚 | `colorScheme.onSurfaceVariant`（不叠 alpha） |
| 功能描边（确实需要时） | `colorScheme.outline`（tone 50/60，不是装饰） |
| 装饰分隔线 | `colorScheme.outlineVariant` |
| 强调按钮 / 选中指示 | `primary` / `primaryContainer + onPrimaryContainer` |
| 品牌容器上的次级文字 | `extendedColors.onPrimaryContainerSupporting` |
| 相位填充 / 标记；淡底芯片 | `phaseData(phase).accent`；`container + onContainer` |
| 首页 Hero 卡面底 + 文字 | `phaseData(phase).heroContainer` + `.ink` |
| 日历相位填充 | `CalendarColors` 对应角色或 `phaseColor()` |
| 图表分类 / 情绪 | `extendedColors.sysGreen/sysIndigo/sysOrange`、`mood*` |
| 成功 / 破坏性 | `sysGreen + onSysGreen`；`error + onError` |

## 3. 字体

结论：Quicksand 承担拉丁字形，中文/日韩回退系统字体；字号/字重/行高在 [Type.kt](../app/src/main/java/com/example/periodvibe/ui/theme/Type.kt) 定阶梯，屏幕角色在 [AppType.kt](../app/src/main/java/com/example/periodvibe/ui/theme/AppType.kt) 定语义，屏幕层不写 `typography.x.copy(fontSize = …)`。

| 类型档 | 字号 / 行高 | 字重 | 典型用途 |
|---|---|---|---|
| displayLarge | 80 / 90 | Bold | 令牌保留，当前页面未使用 |
| displayMedium | 56 / 64 | Bold | 首页环心/统计大数、历史均期 |
| displaySmall | 40 / 48 | Bold | 页标题、设置概览数 |
| headlineLarge | 32 / 40 | Bold | 大标题 |
| headlineMedium | 28 / 36 | Bold | 统计瓦片数值、年份组头 |
| headlineSmall | 24 / 32 | SemiBold/Bold | 对话框标题、空态标题 |
| titleLarge | 20 / 28 | Bold | 页面/卡片主标题、顶栏 |
| titleMedium | 16 / 24 | SemiBold | 小节标题、按钮文字 |
| titleSmall | 14 / 20 | SemiBold | 分组头/眉题（setup kicker） |
| bodyLarge | 18 / 28 | Normal | 引导页正文、卡片正文 |
| bodyMedium | 16 / 24 | Normal | 常规正文 |
| bodySmall | 14 / 20 | Normal | 次级说明 |
| labelLarge | 14 / 20 | SemiBold | 按钮/标签、eyebrow 基座 |
| labelMedium / labelSmall | 12 / 16 | Medium | 辅助标签、图表注记 |

- Emphasized 变体系列（display/headline/title/body/label）基本就是把字重加粗一档（个别档位字距略紧），强调焦点时用。
- 行高刻意放宽（正文约 1.5×），营造呼吸感。
- 屏幕角色示例：`ringNumber`（环心大数，字号随环径传入）、`eyebrow`（labelLarge + 2sp 字距）、`statValue`（headlineMedium，30/26sp 分档）、`sectionLabel`（titleMedium 16 SemiBold）、`cardBody`（16/23）、`emptyTitle`（24/30）、`historyRowLabel`（16/22 SemiBold）、`settingsRowTitle`（16/22 Medium）、`settingsRowSupporting`（14/18）、`calendarDayNumber`（字号传入、行高 ×1.25）。
- 需要"随布局变字号"的档位（环径、瓦片、日历格、矮窗）由调用方传 `TextUnit`，静态部分（字族/字重/字距/行高比例）只留令牌层。

## 4. 形状与圆角

结论：卡片走**超椭圆**（曲率连续），交互元素全胶囊，分段列表用"外大内小"的四角拼接。

| 形状令牌 | 值 | 适用场景 | 出处 |
|---|---|---|---|
| `CardShape` / `CardCorner` | 超椭圆 34dp | 手机档卡片（Hero、概览、周期卡） | [CardStyles.kt](../app/src/main/java/com/example/periodvibe/ui/theme/CardStyles.kt) |
| `CardShapeWide` / `CardCornerWide` | 超椭圆 32dp | 宽屏档卡片；由 `cardShapeFor(wide)` 取 |
| `ListCardShape` / `ListCardCorner` | 超椭圆 24dp | 行式列表卡（设置分组、首页贴士/功能行） |
| `SettingsItemOuterCorner` | 16dp | 分段设置组首行上沿 / 末行下沿 |
| `SettingsItemInnerCorner` | 4dp | 组内相邻行的小角（行距 2dp） |
| `CardContentInset` | 8dp | 卡片内容纵向内缩，把首末行推离角圆弧 |
| 封面栏外角 | 单侧 40dp | 首页宽窗左封面栏：只圆 End 侧两角、贴住导航轨 |
| `BottomSheetTopShape` | 上两角 28dp | 所有 ModalBottomSheet（只圆上方） |
| `MaterialTheme.shapes.extraLarge` | 32dp | 对话框、居中 form sheet |
| 时间选择对话框 | 28dp | `NotificationTimeDialog` 的弹层自有圆角（[SettingsShared.kt](../app/src/main/java/com/example/periodvibe/ui/settings/components/SettingsShared.kt)） |
| `shapes.large` | 24dp | 菜单浮层 |
| `PillShape` | 50% | 按钮、chips、标签、底栏选中透镜 |

- 超椭圆实现：`SuperellipseShape` 用 Android 官方 `androidx.graphics.shapes` 的 `RoundedPolygon.rectangle`；`smoothing = 0.5286`，即库的切割量 `(1+smoothing) × r = 1.5286r`，与 iOS 连续圆角同一条曲线。`equals/hashCode` 必须保留（形状缓存按值比较）。
- 卡片当前统一取 34dp（`CardShape`）；宽屏 32dp 档与 `cardShapeFor(wide)` 已定义，页面若要按机位切换由该入口接入。
- 分段设置项需要四角不同值，不用超椭圆，由组件层用 `RoundedCornerShape` 拼（[M3SettingsComponents.kt](../app/src/main/java/com/example/periodvibe/ui/settings/components/M3SettingsComponents.kt)）。
- 共享形状定义在 [Shape.kt](../app/src/main/java/com/example/periodvibe/ui/theme/Shape.kt)。

选圆角的三条判定：

1. 一整块内容（信息卡、Hero）→ 超椭圆 34dp；成排的行式卡 → 24dp。
2. 一张卡被拆成多行（设置分段）→ 外 16 / 内 4 + 2dp 缝，不按单卡处理。
3. 浮层（抽屉/对话框/菜单）→ 抽屉 28dp 上圆角、对话框 32dp、菜单 24dp；交互元素一律胶囊。

## 5. 间距与栅格

结论：以 8dp 体系为主、4/2dp 收细节；页面宽度由"内容类型"决定上限，窗口形态只决定布局档位。

`AppSpacing` 档位（[Spacing.kt](../app/src/main/java/com/example/periodvibe/ui/theme/Spacing.kt)）：xxs 2 / xs 4 / sm 8 / md 12 / lg 16 / xl 24 / xxl 32 / xxxl 48 / huge 64。

| 位置 | 取值 |
|---|---|
| 首页内容左右边距 | 20dp；宽屏双栏信息区 24/20dp |
| 设置根页/子页内容边距 | 16dp（矮窗双列 24dp） |
| 分析页内容边距 | 内容宽 <600dp 取 16dp，否则 24dp |
| 卡片内边距 | 列表卡 16dp；统计 Hero 卡 24dp（宽屏 28dp）；设置行横向 16dp + 纵向 12dp |
| 设置行最小高度 / 图标容器 / 图标-文字间距 | 64dp / 40dp / 16dp |
| 设置分段行距 / 分组后间距 | 2dp / 24dp |
| 首页区块间距（紧凑 / 常规） | 小节 8/12dp、块 14/24dp、提示卡 10/16dp |

内容宽度策略（[ContentWidthPolicy.kt](../app/src/main/java/com/example/periodvibe/ui/components/ContentWidthPolicy.kt)）：

| 常量 | 值 | 作用 |
|---|---|---|
| `ReadingMaxWidth` | 640dp | 阅读/列表/详情/表单单列上限（16sp 约 40 字符） |
| `CalendarMaxWidth` | 900dp | 日历页单列上限（居中） |
| `SettingsTwoColumnMaxWidth` | 1080dp | 设置矮窗双列合计上限 |
| `DashboardWideMinContentWidth` | 720dp | 分析页内容宽达到后切宽窗重排 |
| `DashboardTwoPaneMinContentWidth` | 1000dp | 分析页切左右双栏 |
| `DashboardTwoPaneMaxWidth` | 1200dp | 分析页双栏合计上限（超出限宽居中） |

断点口径：**窗口/机位**读 `AppFormFactor`；**放不放得下、换不换列**读内容宽（`BoxWithConstraints.maxWidth` 或 `pageContentWidthDp()`，已扣掉左侧导航轨 80dp）；页面级 `widthIn(max=…)` 只负责"超过可读宽度后居中"，不承担布局切换。

滚动容器：竖屏首页整页只有**一个**滚动容器——天色、柱状图、主操作与下方纸面一起滚；只有 WideCompact/Tablet 才拆成"左侧封面天色栏 + 右侧信息栏"，两栏各自独立滚动。

## 6. 动效

结论：全局走 M3 Expressive 的 `MotionScheme`；页面级转场用固定时长 + 统一缓动；所有动效都要能被"移除动画"降级为静态。

| 场景 | 参数 |
|---|---|
| 页面 push / pop | 300ms tween 横向位移（进入滑入 + 旧页滑出 1/3，返回反向；纯位移不叠 alpha） |
| 预测性返回（普通页） | 350ms 缩放 1.1→1 / 1→0.9，前 35% 淡出、后 65% 淡入，缓动 `(.1,.1,0,1)` |
| 预测性返回卡片（详情页） | 卡片外观 360ms、提交淡出 160ms；缩放 0.15、背后压暗 0.17、圆角 34dp、投影 20dp、贴边 8dp |
| 底栏显隐 | 200ms fade |
| 首页状态/日期切换 | 进入 240ms + 60ms 延迟、退出 120–60ms，缩放 0.96，`SizeTransform(clip=false)` |
| 应用锁解锁揭示 | 300ms：门 fadeOut+scaleOut(1→1.03)，内容 fadeIn+scaleIn(0.97→1) |
| 页内位移/效果 | 优先 `MaterialTheme.motionScheme.defaultSpatialSpec()/defaultEffectsSpec()` / `fastEffectsSpec()` |

- 预测性返回卡片由手势进度驱动（Nav3 的 `animateFloat` seek），拖动期间卡片不变淡、不变透明，松手提交后才淡出（[PredictiveBackCard.kt](../app/src/main/java/com/example/periodvibe/ui/components/PredictiveBackCard.kt)、[PeriodVibeNavHost.kt](../app/src/main/java/com/example/periodvibe/navigation/PeriodVibeNavHost.kt)）。
- 减少动态效果：`rememberReducedMotion()`（[ReducedMotion.kt](../app/src/main/java/com/example/periodvibe/ui/components/ReducedMotion.kt)）同时看 `ValueAnimator.areAnimatorsEnabled()` 与 `ANIMATOR_DURATION_SCALE == 0`，每次回前台重读。为 true 时**改为静态呈现**（时长 0 或关掉循环），不是把动画调快。
- 新增常驻/循环动画（脉冲、呼吸）必须接 `rememberReducedMotion()`。
- 动效三条纪律：
  1. 转场不叠 alpha：页面本身不透明，滑入/返回只做位移，避免半透明期露出窗口底色。
  2. 高频交互即时反馈（按压 120ms 级），状态切换 200–300ms 级；超过 400ms 只用于预测性返回卡片这类"有手势进度"的场景。
  3. 滚动/拖拽进行中不做会落后的缓动（如滚轮实时切换日时直接换内容）。

## 7. 自适应布局

结论：四档机位由 Material Window Size Class 派生，全站唯一取档链路；分栏与换列分别由"机位"和"内容宽"决定。

| 档位 | 判定 | 行为 |
|---|---|---|
| Portrait | 宽 <600dp | 单列瀑布流 + 底部导航栏 |
| WideCompact | 宽 ≥600dp 且高 <480dp（手机横屏/矮窗） | 双列/双栏 + 纵向度量全压缩 + 紧凑底栏 |
| Wide | 宽 600–839dp 且高 ≥480dp | 双列基础度量（首页仍单列） |
| Tablet | 宽 ≥840dp 且高 ≥480dp | 放大度量 + 限宽居中 + list-detail 分栏 + 居中 form sheet |

- 断点：宽 600 / 840dp；高 480 / 900dp（Material WSC 标准）。
- 取档链路：`MainActivity` 调 `calculateWindowSizeClass()` 一次，provide 到 `LocalWindowSizeClass` 与 `LocalAppFormFactorMetrics`（`SimpleAppFormFactorMetrics`）；页面读 `currentWindowSizeClass()` / `LocalAppFormFactorMetrics.current`，不各自写 dp 阈值；`@Preview` 无宿主时回落到 `LocalConfiguration` 的整窗 dp 换算（[AppFormFactor.kt](../app/src/main/java/com/example/periodvibe/ui/components/AppFormFactor.kt)、[MainActivity.kt](../app/src/main/java/com/example/periodvibe/MainActivity.kt)）。
- list-detail 分栏：仅 `supportsListDetailPanes()` = Tablet（宽 Expanded 且高非 Compact）。历史与设置用 Nav3 Scene 策略并排列表栏/详情栏；宽而矮的 WideCompact 不分栏（并排更挤）。
- 内容换列：历史/设置阅读列 640dp 上限；设置矮窗在内容宽 ≥640dp 时两列（合计 1080dp）；分析页 720dp 宽窗重排、1000dp 双栏；首页在 WideCompact/Tablet 拆左右两栏；日历页为单列、限宽 900dp（**没有 720dp 分栏实现**，日历只有 `maxHeight < 500dp` 的矮窗压缩）。
- 导航 chrome：宽 <600dp 用 M3 `ShortNavigationBar`（`surfaceContainer` 通栏，三项等分，选中 56×32 药丸 + `primaryContainer`）；宽 ≥600dp 用左侧 `NavigationRail`（内容 80dp + Start 侧 inset）。Loading/Onboarding/InitialSetup/AppLock 不显示；Settings 及 4 个设置子页、DeveloperOptions 收起 chrome（[PeriodBottomNavigation.kt](../app/src/main/java/com/example/periodvibe/ui/home/PeriodBottomNavigation.kt)、[PeriodNavigationRail.kt](../app/src/main/java/com/example/periodvibe/ui/home/PeriodNavigationRail.kt)）。
- insets：全站 edge-to-edge；页面 Scaffold 的 `contentWindowInsets` = `ScaffoldDefaults.contentWindowInsets ∪ 悬浮底栏占位`（`bottomBarContentWindowInsets()`），底栏真实高度经 `LocalBottomBarInset` 下发；有导航轨时 Start 侧已由轨道让开，页面只消费 End 侧横向挖孔（`horizontalCutoutInsets()`）；抽屉顶边：矮窗/全屏 = 状态栏 + 8dp，其余 >640dp 窗 56dp、否则 72dp，内容 inset 只保留底部导航条（[BottomBarInsets.kt](../app/src/main/java/com/example/periodvibe/ui/components/BottomBarInsets.kt)、[HorizontalCutoutInsets.kt](../app/src/main/java/com/example/periodvibe/ui/components/HorizontalCutoutInsets.kt)、[AdaptiveSheet.kt](../app/src/main/java/com/example/periodvibe/ui/components/AdaptiveSheet.kt)）。
- 居中 form sheet：Tablet 档 `useCenteredFormSheet = true`，模态改为 `BasicAlertDialog + Surface`（最大 560×640dp、`extraLarge` 32dp 圆角、`surfaceContainerHigh`、tonal 6dp、外 24dp 留白）；其余档位仍是底部抽屉。

## 8. 组件与模式

结论：优先用 M3 组件 + 本主题令牌组合，页面不重画组件基础形态。

| 组件 / 模式 | 何时用 | 关键约束 |
|---|---|---|
| 卡片 | 一个完整信息块/可点任务 | `Surface(shape, color)` 无描边/投影；卡面 `surfaceContainerLow`；内容 padding 16dp |
| 列表卡 | 行式信息（贴士、功能预告、选中日详情） | `ListCardShape` 24dp；图标瓷贴 40dp 圆底；行内 16/16dp |
| 分组列表 | 设置分组、初始设置 | `M3SettingsSection + item {}` 自动分发首/中/末位置；行距 2dp；组后 24dp；组头 `titleSmall` + `heading()` |
| 设置行 | 导航/静态/危险/分栏选中 | `M3SettingRow`：最小高 64dp、图标瓷贴 40dp、标题 16sp、说明 14sp、chevron 20dp；破坏性动作走 `error` 且文案写明后果；禁用行保留语义、内容 0.38α |
| 开关行 / 滑杆行 | 开关设置、数值设置 | 整行 `toggleable(role = Role.Switch)`，Switch 自身不重复接点击；滑杆用离散 `Slider`（`steps`），标签作 `contentDescription`，松手（`onValueChangeFinished`）才落库 |
| 按钮组 | 少量互斥选项 | M3 connected `ToggleButton` 组，`selectableGroup()` + `Role.RadioButton` + 首/中/末连接形状，等宽 |
| 分段按钮 | 2–3 档互斥（如导入覆盖/合并） | `SingleChoiceSegmentedButtonRow` + `SegmentedButtonDefaults.itemShape(index, count)`；文案单行省略 |
| 滑动操作 | 历史列表行的编辑/删除 | 行右滑露出 56dp 动作钮、间距 8dp；RTL 自动镜像；回弹 220ms（FastOutSlowIn）；行本身是按钮语义并带动作标签（[HistoryComponents.kt](../app/src/main/java/com/example/periodvibe/ui/history/HistoryComponents.kt)） |
| PIN / 应用锁 | 应用锁门、PIN 设置与验证抽屉 | 键盘键尺寸上限：竖屏自适应 / 横屏 46dp / 平板 60dp（间距 14/10/12dp）；触控目标由 `minimumInteractiveComponentSize` 兜到 48dp；平板锁门顶部留白 150dp 做光学居中（[SettingsMetrics.kt](../app/src/main/java/com/example/periodvibe/ui/settings/SettingsMetrics.kt)） |
| 底部栏 / 导航轨 | 一级导航 | 见 §7；选中 = `primaryContainer` 药丸 + `onPrimaryContainer` 图标/文字（实测 ≈12:1），未选中 = `onSurfaceVariant`；容器 `surfaceContainer`；装饰图标 `contentDescription = null` |
| 顶栏 | 页面标题/动作 | 根页 `LargeFlexibleTopAppBar`（滚动收起），矮窗/子页/分栏列表用 `TopAppBar`（pinned）；`containerColor = surface`、`scrolledContainerColor = surfaceContainer`；标题 `heading()`；返回/更多按钮必须有文案 `contentDescription` |
| AdaptiveSheet | 表单/详情/记录等聚焦任务 | 手机+宽屏 = `ModalBottomSheet`：`surfaceContainerLow`、上两角 28dp、宽上限 640dp（宽窗左右 ≥56dp）、顶边 72/56dp、默认拖拽条、`skipPartiallyExpanded = true`、按内容高度起始；平板 = 居中对话框；关闭靠遮罩/下滑/返回，全屏抽屉才加 ✕ |
| 对话框 | 阻断确认、日期选择、图例 | `ConfirmDialog` = `AlertDialog` + `surfaceContainerHigh` + `extraLarge` + tonal 6dp；标题 `headlineSmall`、正文 `bodyMedium`；确认在右，破坏性动作 `error` 字色但文案自解释；日期用 `DatePickerDialog`（[PeriodDateDialogs.kt](../app/src/main/java/com/example/periodvibe/ui/components/PeriodDateDialogs.kt)）；时间选择对话框单独用 28dp 圆角 + `titleMedium` 标题 |
| 菜单 | 顶栏溢出、行内更多 | `AppMenu`：`shapes.large` 24dp、`surfaceContainerLow`、tonal 0 + shadow 8dp；行最小 52dp、`bodyLarge`、前导图标 22dp、左右 16/20dp；破坏性 `error`（[AppMenu.kt](../app/src/main/java/com/example/periodvibe/ui/components/AppMenu.kt)） |
| 空状态 | 无数据首屏 | `EmptyStateLabel`（primary 短横线 + eyebrow）在上，大标题/说明/CTA 在下；空态回答"现在为什么空、下一步做什么" |
| 图表 | 周柱状、趋势图、情绪/症状分布 | 首页 `HomeWeekChart`：固定 7 列可见、snap 滚动、中心列选中；柱宽 0.66 格、柱身 RoundedCornerShape(50%)、边缘淡出 0.42/缩放 0.10；每根柱 `clearAndSetSemantics` 整句 + `Role.Button`。分析趋势图用 Canvas + `contentDescription` + 上/下一点自定义无障碍动作（[HomeWeekChart.kt](../app/src/main/java/com/example/periodvibe/ui/home/HomeWeekChart.kt)、[ExpressiveTrendChart.kt](../app/src/main/java/com/example/periodvibe/ui/statistics/ExpressiveTrendChart.kt)） |
| 骨架屏 | list-detail 详情栏占位 | `SkeletonBar`：`CircleShape`、10dp 高、`surfaceContainerHighest`；纯视觉，调用方整体 `clearAndSetSemantics {}`；配 `EmptyStateLabel` 说明（[SkeletonBar.kt](../app/src/main/java/com/example/periodvibe/ui/components/SkeletonBar.kt)） |
| 加载态 | 首次/切月加载 | M3 `LoadingIndicator` 48dp 居中 + 说明；历史页延迟 200ms 再显示，避免闪 |
| 错误态 | 数据读取失败/写失败 | 页面内错误块 = 图标 + 标题 + 说明 + 重试（FilledTonalButton，≥48dp）；瞬时失败走 `ErrorSnackbarEffect`（`errorMessageRes` → Snackbar → onConsumed），不弹模态 |

## 9. 文案与国际化

结论：中文为默认资源、英文完整镜像；字符串 key 按"屏幕前缀 + 语义后缀"命名；格式化一律用带位置参数的占位符。

- 资源：[values/strings.xml](../app/src/main/res/values/strings.xml) 与 [values-en/strings.xml](../app/src/main/res/values-en/strings.xml) 各 697 条、key 一一对应；改文案必须两边同步。
- 前缀 = 归属屏幕/模块（按当前条数）：

| 前缀 | 归属 | 前缀 | 归属 |
|---|---|---|---|
| `set_`（154） | 设置流程 | `home_`（146） | 首页 |
| `history_`（66） | 历史记录 | `cal_`（53） | 日历 |
| `stat_`（42） | 分析页 | `dlg_`（32） | 对话框 |
| `dev_`（22） | 开发者选项 | `record_`（22） | 记录抽屉 |
| `setup_`（20） | 初始设置 | `notif_`（19） | 通知 |
| `period_`（19） | 周期动作 | `pin_`（13） | 应用锁 PIN |
| `onb_`（13） | 引导页 | `applock_`（12） | 应用锁 |
| `phase_`（12） | 相位文案 | `symptom_`（12） | 症状 |
| `widget_`（9） | 桌面组件 | `import_`/`csv_` | 导入导出 |
| `error_`/`mood_` | 错误/情绪 | `nav_`/`flow_` | 导航/首启流程 |

- 后缀 = 语义：`_title/_message/_sub` 标题/正文/副标题，`_label` 字段名，`_cta` 按钮，`_desc` 说明（常作次级文案或读屏描述），`_a11y` 整句读屏文案（如 `home_progress_a11y`）。
- 占位符：一律 positional，`%1$s` / `%1$d` / `%2$d`；不写裸 `%s`，不靠拼接顺序；多参数按语义顺序排列，中英参数顺序保持一致。
- 复数：用 `<plurals>`（全库 19 组）；中文只需 `other`，英文需要 `one`/`other`；代码用 `pluralStringResource`。
- 日期/数字：统一走 [AppDateFormats.kt](../app/src/main/java/com/example/periodvibe/utils/AppDateFormats.kt)（中文 `M月d日`/`yyyy年M月`，英文 `MMM d`/`MMM yyyy`），数字用 `NumberFormat`；禁止在字符串里拼 ISO 日期或手写月份名。
- locale 取值：`LocalConfiguration.current.locales[0]`；英文环境下布局要能容纳更长文案（顶栏单行省略、按钮文案不折行）。

## 10. 无障碍

结论：对比度按 WCAG AA 校验、可点区 ≥48dp、所有状态都能被读屏念出来。

- 对比度：正文/小字 ≥4.5:1，图形/图标 ≥3:1；令牌层已实测校验（如 `onPrimaryContainerSupporting` 7.73:1 / 4.83:1，相位 `ink` 6.67–7.05:1，分类色 ≥6.2:1）。不要用 `alpha` 手工调浅承载正文的颜色。
- 触控：图标按钮/M3 组件默认 48dp；主要 CTA 高度 48–56dp；PIN 键盘由 `minimumInteractiveComponentSize` 兜底；滑杆/开关整行可点。
- 语义约定：
  - 页面标题、分区标题、年份组头、设置分组头用 `semantics { heading() }`。
  - 异步结果（保存失败、分栏详情标题切换）用 `liveRegion = LiveRegionMode.Polite`。
  - 日历日期格：`clearAndSetSemantics` 给"日期 + 状态"整句（`contentDescription` + `stateDescription`，如已记录/预测/今天），`role = Button`。
  - 组合控件（首页倒计时、图表柱）只报一句整句：`clearAndSetSemantics { contentDescription = … }`，避免子文本重复朗读。
  - 纯装饰（天色、地平线、Canvas 图形）`clearAndSetSemantics {}` 或 `contentDescription = null`；可点图标的 `contentDescription` 必须来自字符串资源。
  - 选中/禁用：`selectable`/`toggleable` 保留 selected 语义；禁用行保留 disabled 语义与行结构（只视觉降透明度），不要移除点击修饰符。
- 读屏文案写法：
  - 一句话说全"对象 + 数值 + 动作"，例如 `本阶段还剩 N 天，共 M 天`、`经期第 N 天 · 量中等`，不把数字和单位拆成两个节点。
  - 纯装饰不进读屏；图表整体给一句结论描述，再用自定义动作逐点查看，而不是让 Canvas 静默。
  - 成功提示与错误提示走不同语义：成功用 Snackbar 短提示，错误用 `liveRegion` + 可重试动作，文案写清后果。
- 大字/动态字体：字号用 `sp`，行高按字号比例（如 `size * 1.25f`）而非固定 sp。已做适配的点：首页天色高度随 `fontScale` 增高（`(fontScale−1)` 夹 0–1.4 后 ×120dp）；宽窗封面栏在 fontScale >1.3（平板 >2.6）时压缩柱区并允许滚动；柱状图标签行高按 fontScale 放大；双 CTA 在 >1.5 时改竖排；横屏矮窗 + 字号 >1.3× 时隐藏顶栏副标题；日历日期数字按格宽/行高夹取，大字号下自动缩小适配格子。验收至少看 fontScale 1.0 / 1.5 / 2.0。

## 11. 看效果的方法

结论：看视觉用 Compose Preview / Live Edit，不要为看效果跑 `assembleDebug`。

- 页面视觉/布局微调：Android Studio **Live Edit**（只改 composable 函数体）或 **Compose Preview**；逻辑方法体改动用 **Apply Code Changes**；新增 composable/方法、改签名、Hilt/Room/资源/Manifest 才 Run。
- `@Preview` 分布：

| 文件 | 数量 | 覆盖 |
|---|---|---|
| [HomeExpressiveScreen.kt](../app/src/main/java/com/example/periodvibe/ui/home/HomeExpressiveScreen.kt) | 12 | 浅/深、平板 1180×820、各相位、选中日、空态、横屏 |
| [HistoryExpressiveScreen.kt](../app/src/main/java/com/example/periodvibe/ui/history/HistoryExpressiveScreen.kt) | 6 | 有数据/空态/选中/删除/宽窗/深色 |
| [StatisticsExpressiveScreen.kt](../app/src/main/java/com/example/periodvibe/ui/statistics/StatisticsExpressiveScreen.kt) | 5 | 有数据/空态/宽窗/深色 |
| [SettingsExpressiveScreen.kt](../app/src/main/java/com/example/periodvibe/ui/settings/SettingsExpressiveScreen.kt) | 5 | 根页/双列/深色 |
| [HistoryDetailScreen.kt](../app/src/main/java/com/example/periodvibe/ui/history/HistoryDetailScreen.kt) | 4 | 记录/进行中/深色/空 |
| 两个详情占位（History/Settings） | 3 + 3 | 未选中占位骨架 |
| [HomeWeekChartPreview.kt](../app/src/main/java/com/example/periodvibe/ui/home/HomeWeekChartPreview.kt) | 4 | 柱状图各状态 |
| RecordSheet / 初始设置 / 引导页 / 设置子页 | 各 1 | 单场景 |
| debug 两个空态设计预览文件 | 各 12 | 空态变体 × 文案密度 × 深色 |

- Preview 写法：外层包 `PeriodVibeTheme(darkTheme = …)`；需要机位时 provide `LocalAppFormFactorMetrics`（`SimpleAppFormFactorMetrics(AppFormFactor.Tablet)`）或用 `widthDp/heightDp`；文案核对切 `values-en` 看英文。
- debug 设计预览入口：`app/src/debug` 内两个导出 Activity——`DesignPreviewActivity`（历史空态）与 `StatisticsDesignPreviewActivity`（分析空态），通过 `ACTION_SET` 广播切 variant/深色；设计稿与逐帧截图归档在 `design-preview/<主题>/`（含 NOTES）。这些入口只在 debug 变体存在，release 不含。
- 手势、预测性返回、无障碍朗读、insets 想在真机确认时才装机；装机用 debug 包，不必完整打包。

## 12. 改 UI 检查清单

- [ ] 颜色/圆角/间距/字号只取令牌：`colorScheme`、`extendedColors`、`phaseData`、`CardStyles/Shape`、`AppSpacing`/既定页面常量、`AppType`；不新增字面量。
- [ ] 层级靠明度差：卡面 `surfaceContainerLow`、页面 `surface`、卡片无描边/无投影、内容内缩 8dp。
- [ ] 四种形态都过一遍：手机竖屏 / 横屏矮窗（WideCompact）/ 中等宽（Wide）/ 平板（Tablet）——列数、限宽、底栏 or 导航轨、抽屉 or 居中 sheet。
- [ ] 中英双语文案齐全、占位符 positional、plurals 两侧对齐；改文案同步改 UI 测试选择器。
- [ ] 读屏整句、heading/liveRegion/stateDescription 到位、点击区 ≥48dp；新增动效可被"移除动画"降级为静态。

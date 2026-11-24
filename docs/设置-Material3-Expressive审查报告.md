# Period Vibe 设置页 · Material Design 3 Expressive 审查报告

审查对象：`ui/settings/`（`SettingsExpressiveScreen.kt`、`SettingsSubScreensM3.kt`、`components/M3SettingsComponents.kt`、`components/SettingsShared.kt`、`SettingsViewModel.kt`、`SettingsMetrics.kt`、`SettingsDetailPlaceholder.kt`）+ `navigation/SettingsListDetailScene.kt` + 其依赖的 `ui/theme/`（Theme / Color / Type / Shape / CardStyles / Spacing / AppType）
审查依据：Material Design 3 与 M3 Expressive 指南（m3.material.io / developer.android.com）、WCAG 2.1 AA、Android 无障碍与自适应窗口指南
审查方式：只读代码静态审查 + **实机逐状态截图（17 张，见文末素材目录）** + 全部着色组合对比度脚本复算（数字见第 6 节）+ 与 `docs/色彩体系-M3令牌表.md`、`docs/UI-UX设计指南.md` 交叉核对
审查日期：2026-11-24
审查范围外：设置项的业务正确性（周期预测算法、通知调度策略）、`docs/UI-UX设计指南.md`（iOS/Roboto 旧稿，与代码不一致，见第 9 节）

> ## 实施状态：必改 6 项 + 应改 8 项已全部落地（2026-11-24）
>
> `./gradlew :app:compileDebugKotlin` 与 `:app:testDebugUnitTest` 均通过（BUILD SUCCESSFUL）；
> 改造后已在模拟器上实拍复核（见第 10 节 `fix-0*.png`）。逐项对照、与审查建议不同的取舍
> 见文末**第 10 节**。本文第 3–5 节保留为**改造前的基线记录**，其中行号对应改造前代码。

> 实测环境：`sdk_gphone64_x86_64` 模拟器。手机档 1080×2364 @390dpi（≈443×970dp，竖屏）；平板档 2560×1600 @320dpi 覆盖（≈1280×800dp，双栏）；刘海（display cutout）横屏左侧 152px。状态覆盖：浅色 / 深色、字号 1.0× / 1.5× / 2.0×、竖屏 / 横屏 / 平板双栏、设置根页 + 4 个设置子页 + 清除数据确认框 + 关于弹窗。当前安装包 = 当前工作树（versionName 1.58.1，页面已无「外观」分区）。

---

## 1. 一句话结论

**M3 的骨架搭对了，收口没完成。**

设置页的组件选择这一层是干净的：section header + 单张列表卡（不逐行套卡）、大标题栏 + 二级页小顶栏的分工、`Switch` / `SingleChoiceSegmentedButtonRow` / `Slider` / `AlertDialog` 各归其位、危险动作三通道表达（文案 + error 角色 + destructive 确认按钮）、平板 list-detail、矮窗退化为单行顶栏——这些都不需要推翻。

问题集中在四处：

1. **分栏场景露出窗口底色**（双栏空态右栏不是主题 `surface`），且**列表栏没有选中态**，双栏的"当前在哪一项"完全丢失；
2. **禁用态有一套可读性事故**：分段控件被减淡两次（有效对比 1.33:1 / 1.47:1），禁用行既不说"为什么灰"也不向读屏播报 disabled；
3. **概览卡对读屏是碎片**（"28""天""周期"各自成节点），且设置页**没有 Error 态**（读库失败＝永久转圈，加载态连返回钮都没有）；
4. **令牌纪律没收**：设置页是唯一没迁到 `AppType` 的页面（12 处就地字号），根页又私有一套 `SettingRow / SettingsSection / SettingRowDivider`，断点自己写一套 720dp 与本项目 `SettingsMetrics`（明确论证"设置根页应单列 640"）互相打脸。

**审查判定：不通过（自审 9/16，见第 7 节）**。无 0 分项、无组件层面的根本性误用，属于"改一轮可放行"。

---

## 2. 产品与信息结构（审查时采用的假设）

| 项 | 判断 |
|---|---|
| 平台 | Android（Jetpack Compose + material3 1.5.0-alpha18，`MaterialExpressiveTheme`，minSdk 31 / target 36） |
| 用户目标 | 读当前周期参数 → 改提醒 / 隐私 / 数据；设置是**低频、可扫读、即时生效**的工具页 |
| 页面定位 | 由首页/日历/分析的三点菜单压栈进入（有返回钮），宽屏在设置 flow 内升级为 list-detail 列表栏 |
| 信息结构 | 概览（当前参数）→ 提醒 → 数据与隐私 → 关于 → 隐私承诺；子页 4 个：周期参数 / 提醒 / 隐私 / 数据管理 |
| 窗口 | 手机竖屏 Compact、手机横屏 WideCompact、折叠展开 Medium、平板 Expanded（≥840×600 走双栏） |
| 输入 | 触摸为主，辅助键盘/读屏；无手势专属功能 |
| Expressive 是否恰当 | **恰当**：只有一个高饱和表达点（当前参数概览卡），其余保持平静；设置页本就不该是表达欲最强的页面 |

---

## 3. 符合 M3 / M3 Expressive 的部分（保留，勿在改动中破坏）

| # | 事实 | 位置 |
|---|---|---|
| 1 | 组件全为 M3：`LargeFlexibleTopAppBar`（矮窗降级 `TopAppBar`）、`TopAppBar`（子页）、`Switch`、`SingleChoiceSegmentedButtonRow`、`Slider`、`AlertDialog`、`SnackbarHost`、`LoadingIndicator` | `SettingsExpressiveScreen.kt:212-258`；`M3SettingsComponents.kt:123-188, 478-533` |
| 2 | 分组形态正确：section header + **单张**列表卡（`surfaceContainerLow`），行不再各自套卡；行间用 `outlineVariant` 发丝线并按"文字起点"对齐（无图标 16dp / 有图标 72dp） | `SettingsExpressiveScreen.kt:629-651, 741-748`；`M3SettingsComponents.kt:190-215, 335-342` |
| 3 | 表达克制：全页唯一高饱和容器是「当前参数」概览卡（`primaryContainer` + `CardShape` 34dp 超椭圆），其余走低饱和容器；形状族分工清楚（概览卡 34 / 列表卡 24 / 交互胶囊） | `SettingsExpressiveScreen.kt:512-589`；`CardStyles.kt:83-107` |
| 4 | 设置项即时生效、无冗余保存按钮（M3 要求）；滑杆「拖动只改本地、松手才落库」避免每格写库 | `SettingsSubScreensM3.kt:124-166`；`M3SettingsComponents.kt:413-472` |
| 5 | 危险动作三通道：分组「危险操作」+ 文字/图标 `error` 角色 + 确认框实底 `error` 按钮（并解释了为何取消用中性色——本应用 primary 与 error 同属红粉相） | `SettingsSubScreensM3.kt:681-689`；`M3SettingsComponents.kt:640-702` |
| 6 | 错误恢复路径有（提醒页）：系统通知被关 / 缺精确闹钟权限 → `errorContainer` 警示条 + 直达系统设置的恢复动作 | `SettingsSubScreensM3.kt:282-302` |
| 7 | 轻量状态有：静态行（无点击）不套 `clickable`；开关行整行 `toggleable(role = Switch)` 且 `Switch(onCheckedChange = null)`，读屏只念一次 | `M3SettingsComponents.kt:348-400` |
| 8 | 触摸目标达标：行 `heightIn(min = 64.dp)`、分段控件 ≥48dp、滑杆为 M3 标准控件、返回为 `IconButton`；装饰图标 `contentDescription = null` | `M3SettingsComponents.kt:247, 515, 394-398` |
| 9 | 边缘到边缘：根页 `contentWindowInsets = 0`、纵向由顶栏/滚动体各自消费、横向 `horizontalCutoutInsets()`（实测横屏刘海一侧让开了 62dp，内容不乱缩） | `SettingsExpressiveScreen.kt:205-211, 264-272`；`HorizontalCutoutInsets.kt:20-27` |
| 10 | 自适应结构不是"拉伸手机版"：≥720dp 双列、窄窗限宽 640、平板 ≥840×600 走 list-detail（列表栏 + 详情栏/占位）、矮窗顶栏退化 + 概览卡压缩 | `SettingsExpressiveScreen.kt:189, 260-280`；`SettingsListDetailScene.kt:55-105` |
| 11 | 字号 1.5× / 2.0× 实测不裁切：概览卡三个数字、行标题+说明、分栏/单栏均随字号长大（未见文字被切） | 素材 03、04 |
| 12 | 深色主题可用：全部颜色走 `MaterialTheme.colorScheme` 角色，深色下文字对比达标（见第 6 节），没有硬编码色值 | 素材 02；`Color.kt` |

---

## 4. 必改（阻断发布，6 项）

### 必改 1 · 平板双栏的空态右栏露出窗口底色，接缝一眼可见

**证据**：`SettingsListDetailScene.kt:120-139` 的 `Row` 与 `SettingsDetailPlaceholder.kt:34-38` 的 `Box` 都没有画背景；详情页有 `Scaffold(containerColor = surface)`，**空态没有**。于是空态右栏露出 `windowBackground`：

| 主题 | 左栏（surface） | 右栏（windowBackground） | 来源 |
|---|---|---|---|
| 浅色 | `#F4ECEC` | `#F2F1F6` | `Color.kt:57` / `values/colors.xml` |
| 深色 | `#181212` | `#000000` | `Color.kt:101` / `values-night/colors.xml` |

实机像素采样（平板 1280×800dp）：`(300,800)=#FFDAD9`（列表卡）、`(1200,800)=#F2F1F6`（详情栏空态）——**右栏整体比左栏偏蓝且偏亮**，在平板上一眼能看出"两块屏拼在一起"，深色下更是纯黑与 `#181212` 的硬接缝。

**后果**：双栏是设置页在大屏上的主形态，空态又是"一进设置页就看到"的第一帧；这不是细节，是**主题背景没画对**。M3 的 surface 角色体系要求同层级页面共享同一 `surface`，当前实现把系统启动窗口底色当成了页面底。

**改法**：在场景容器上画主题底（一处修复两栏）：

```kotlin
// SettingsListDetailScene.kt content
Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) { ... }
```

`SettingsDetailPlaceholder` 同理补 `Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)`（Preview 也才有正确底）。顺带把 `window_background` 与 `surface` 对齐，或至少在主题里说明它只服务冷启动闪屏。

![平板双栏 · 空态](审查素材-设置M3E/16-平板双栏-空态.png)

---

### 必改 2 · 双栏时列表栏没有选中态，"当前详情属于哪一项"完全丢失

**证据**：`SettingsExpressiveScreen.kt:106-119` 的页面签名里没有 `selected` 之类的入参，`SettingRow`（`:659-739`）也没有选中容器；`SettingsListDetailSceneStrategy`（`SettingsListDetailScene.kt:55-105`）只负责把"列表栏 + 栈顶详情"并排画出来，没有任何选中信息回流到列表。实机平板双栏（素材 17）：右栏已经是「隐私设置」详情，左栏的「隐私设置」行与其它行**完全同款**（同样的白卡、同样的 chevron、同样的图标底）。

**后果**：
- 视觉：用户不知道右栏是谁的详情，也无法判断"再点一次同一行会不会返回"；
- 无障碍：行没有 `selected` / `selectable` 语义，TalkBack 用户即便焦点走到该行，也听不到"已选中"；
- M3：list-detail 是 M3 的 canonical pattern，**选中态是它的组成部分**（列表项的 selected 容器 + `semantics { selected = true }`），不是可选装饰。

**改法**：把"当前详情路由"作为参数传进根页，两处落地：

```kotlin
// 根页签名新增
selectedDestination: Screen? = null,

// 行容器：M3 列表项选中容器（secondaryContainer，行高不变）
val selected = destination == selectedDestination
Row(
    modifier = Modifier
        .fillMaxWidth()
        .then(if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier)
        .selectable(selected = selected, onClick = onClick)   // 自带 selected 语义
)
```

选中容器建议只用**底色**（secondaryContainer）而不用整行 error/primary 反白，保持"一行即一格"的按压语言；同时给行补 `selected` 语义，chevron 保留。

![平板双栏 · 隐私详情](审查素材-设置M3E/17-平板双栏-隐私详情.png)

---

### 必改 3 · 禁用分段控件被减淡两次，有效对比只有 1.33:1 / 1.47:1

**证据**：`M3SettingsComponents.kt:511-531`——外层对整枚 `SingleChoiceSegmentedButtonRow` 加 `.alpha(if (enabled) 1f else 0.38f)`（:516-518），同时每个 `SegmentedButton` 又传了 `enabled = enabled`（:524）。M3 的组件在 `enabled = false` 时**已经**把容器压到 `onSurface 12%`、文字压到 `onSurface 38%`；外层再乘一次 0.38，等于把禁用态减了两次。

脚本复算（第 6 节）：

| 主题 | 有效文字 / 有效底 | 对比 | 单层 38% 应为 |
|---|---|---|---|
| 浅色 | `#AAA3A3` / `#FFF7F7` | **1.33:1** | 2.35:1 |
| 深色 | `#746A6A` / `#2D2121` | **1.47:1** | 3.01:1 |

实机（素材 11）：「自动锁定时机」里的「立即 / 1 分钟 / 5 分钟」几乎消失，选中项的对勾也只剩一层影子——**用户读不出这是"一个被禁用的分段控件"，只会读成"这里没内容/坏了"**。

**后果**：M3 的 disabled 状态允许低对比（WCAG 对禁用控件豁免），但它必须**仍可被识别为一个控件、仍可读出当前选中项**。约 1.3:1 已经低于"能看见轮廓"的下限，且是本页唯一的互斥选择控件。

**改法**：二选一，不要叠加。

```kotlin
// 方案 A（推荐）：删掉外层 alpha，只让组件自带 disabled 色生效
SingleChoiceSegmentedButtonRow(
    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 48.dp)
) {
    SegmentedButton(..., enabled = enabled)  // 组件自己处理 38%
}
```

若确实觉得组件 disabled 的容器太亮，改为**只**在容器上叠一层 `surface` 30%（或自定 `SegmentedButtonDefaults.colors(disabledContainerColor = …)`），文字保持 38%——不要对整枚控件 `alpha()`。同时建议给禁用的「锁定」分区补一句原因（见必改 4）。

![隐私设置 · 应用锁关闭](审查素材-设置M3E/11-隐私设置-应用锁关闭-禁用态.png)

---

### 必改 4 · 禁用行既不说"为什么灰"，也不向读屏播报 disabled

**证据**：

1. **没有原因文案**：隐私页「修改 PIN」与「自动锁定时机」在应用锁关闭时变灰（`SettingsSubScreensM3.kt:513-550`），但页面上没有任何"需先开启应用锁"的说明。作为对照，周期参数页做对了：`SettingsSubScreensM3.kt:168-176` 在自动计算开启时补了一句「自动计算开启时，这三个手动值不生效」——同一套设计原则，两个页面两套做法。
2. **丢语义**：`M3SettingsComponents.kt:244-262` 里，`onClick == null`（含 `enabled = false` 的情况）时整个 `clickable` 不挂。结果这一行**没有 role、没有 onClick、也没有 `disabled()` 语义**——读屏只会念出标题文字，用户完全不知道"这行本来可以点，现在为什么点不动"。

**后果**：禁用态在视觉上只是"变淡"，在语义上是"消失"。M3 明确要求禁用状态可理解（配原因）且可被辅助技术识别。对隐私页尤其致命：「修改 PIN」灰着没有任何提示，用户会以为 PIN 功能坏了。

**改法**：

```kotlin
// 1) 语义：禁用也保留行语义
Modifier
    .then(
        if (onClick != null) Modifier.clickable(
            enabled = enabled,
            interactionSource = interaction,
            indication = ripple(),
            role = Role.Button,
            onClick = onClick
        ) else Modifier
    )
    .semantics { if (!enabled) disabled() }
```

```kotlin
// 2) 文案：隐私页禁用分区补一句（沿用周期参数页的做法）
if (!lockOn) {
    Text(
        text = stringResource(R.string.set_lock_needs_app_lock), // 新文案：「先开启应用锁，才能设置锁定时机与修改 PIN」
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}
```

同时把「修改 PIN」的 `supporting` 在禁用时切成「开启应用锁后可用」，让原因贴在控件旁边而不是只在页尾。

![提醒设置 · 总开关关](审查素材-设置M3E/10-提醒设置-总开关关-整页禁用.png)

---

### 必改 5 · 概览卡对读屏是碎片：一张卡要 12 次焦点，数字和单位被拆开念

**证据**：`SettingsExpressiveScreen.kt:543-567` 把三个指标排成 `Row`，`:591-624` 的 `OverviewMetric` 内部是三个独立 `Text`（数值 / 单位「天」/ 标签「周期」），整卡没有 `mergeDescendants`，也没有 `contentDescription`。Compose 里每个 `Text` 都是独立语义节点，TalkBack 的朗读顺序因此是：

```
周期概览 → 预测与提醒都按这组参数推算 →
28 → 天 → 周期 → 5 → 天 → 经期 → 14 → 天 → 黄体期 → 周期参数（按钮）
```

一个"当前参数是多少"的摘要卡变成 **12 次焦点、3 次把"28 天"读成两段**。数字与单位分离是最糟的部分：用户听到"28"时还不知道这是天数。

**后果**：设置页最核心的信息（当前周期参数）在读屏下不可扫读。M3/无障碍要求同类信息和为一个可理解单元，而不是让用户自己拼。

**改法**：给每个指标合并子树并给出**整句**描述；卡内三个指标各自一个节点即可：

```kotlin
@Composable
private fun OverviewMetric(value: Int, label: String, unit: String, ...) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label $value $unit"   // 「周期 28 天」
        }
    ) { /* 视觉结构不变，子 Text 不再单独成焦点 */ }
}
```

卡的标题行（「当前参数 / 预测与提醒都按这组参数推算」）可以再合并为一个节点；「周期参数」按钮保持独立可聚焦。顺带补 `heading()` 语义给三个分组标题（提醒 / 数据与隐私 / 关于），让读屏可按标题跳转——当前这三个标题只是普通文字节点。

---

### 必改 6 · 设置页没有 Error 态；加载态连返回钮都没有

**证据**：`SettingsViewModel.kt:886-889` 的 `SettingsUiState` 只有 `Loading` 和 `Success`；`loadSettings()`（`:121-175`）直接 `settingsRepository.getSettings().collect { }`，**没有 `catch` / 重试**。根页在 `Loading` 分支（`SettingsExpressiveScreen.kt:123-124, 144-157`）只画一枚居中 `LoadingIndicator`，**不画顶栏**，因此没有返回钮。

**后果**：任何 Room/IO 异常都会让设置页永久停在转圈上；由于设置是从首页/日历压栈进入的二级页，用户此时唯一的出口是系统返回手势/按键（页面上没有任何可见出口），且再次进入仍然转圈。这与首页审查（`docs/首页-Material3-Expressive审查报告.md` 必改 2）是同一类问题，当时的结论是"错误态必须给恢复路径"。

**改法**：

```kotlin
sealed class SettingsUiState {
    object Loading : SettingsUiState()
    data class Error(val messageRes: Int) : SettingsUiState()   // 新增
    data class Success(...) : SettingsUiState()
}
// collect 链尾
.catch { _uiState.value = SettingsUiState.Error(R.string.error_load_failed) }
```

错误体三件套：一句原因 + 「重试」（`FilledTonalButton` → `viewModel.reload()`）+ 备用出口；**加载/错误态也要有顶栏与返回钮**（把 `Scaffold + TopAppBar` 提到 `when` 之外，只切换 body）。

---

## 5. 应改（8 项）与可改（6 项）

### 应改

**应改 1 · 根页自己写了一套断点，与本项目权威自适应口径互相打脸；横屏双列参差。**

`SettingsExpressiveScreen.kt:189` 用 `LocalConfiguration.screenHeightDp < 520` 判矮窗、`:262` 用**内容宽 ≥720dp** 切双列、`:277-279` 写死限宽 640/1080 与 24/16dp 边距；而同一功能的度量权威 `SettingsMetrics.kt:42-58` 明确论证过相反的结论（"Wide/Tablet 单列限宽居中——设置根页是条目少的扁平菜单，双列只会撕出参差死空间"），`AppFormFactor.kt:64-81` 也已提供 600/840 + 520/600 的统一分档。两套口径同时存在，横屏实机（素材 05）就是后果：左栏（概览 + 提醒）比右栏先结束，右栏（数据/关于/隐私承诺）更长、一屏放不下，页底左栏整段留空——正是 `SettingsMetrics` 警告过的"参差死空间"。

改法：删除根页自写断点，改读 `LocalAppFormFactorMetrics.factor`（`isCompactHeight`、`isTabletForm`）与 `AppFormFactor`；双列只在 `WideCompact`（矮横屏、必须横向逃逸）成立，`Wide/Tablet` 回落 640 单列；同时把 `SettingsMetrics` 里已与 M3E 页面脱节的根页度量（`rootTwoColumn/rootMaxWidth/rootHPadding/rootTopPadding…`）删掉或标注只服务 PIN 抽屉，避免下一个改动继续按错的标准选。

![设置 · 横屏双列](审查素材-设置M3E/05-设置-横屏双列-浅色.png)

**应改 2 · 图标瓷贴的颜色不承载任何语义，而且在明暗两套主题里都失效。**

行首 40dp 圆底图标会在同一页里用到 `secondaryContainer` / `primaryContainer` / `tertiaryContainer` 三种容器（`SettingsExpressiveScreen.kt:764-798, 819-821`），关于弹窗又是另一套映射（`:395-419`，同一个"铃铛"在根页是 secondary、在弹窗是 tertiary）。问题有两层：

- **语义层**：颜色没有映射规则（隐私=primary、提醒=secondary、数据=secondary、关于=tertiary 读不出任何分类逻辑），属于"用颜色装饰"——M3 要求颜色承载角色；
- **实现层**：本主题浅色 `primaryContainer #FFDAD9` 与 `secondaryContainer #FEDAD9` 几乎同色，深色 `#910428` 与 `#6F3537` 都读成暗红。实机（素材 01/02）里四个瓷贴"三红一黄"，既分不出类，也把概览卡 `primaryContainer` 的"全页唯一高饱和表达"稀释成了"到处都是红块"。

改法：二选一。① **收敛为单色**：所有列表行统一 `secondaryContainer`/`onSecondaryContainer`（M3 Expressive list item 的常规做法），概览卡独占 primary；② 若坚持分类色，就把颜色定成**令牌**（`SettingsCategoryColors`）并写清映射、明暗各校验一次（当前颜色在深色下不合格），同时全站（含关于弹窗）使用同一映射。

**应改 3 · 令牌纪律：设置页是唯一没迁到 `AppType` 的页面，且根页重复造了一套列表行组件。**

| 位置 | 问题 | 改法 |
|---|---|---|
| `ui/settings/**`（12 处 `fontSize =`、多处 `lineHeight/letterSpacing` 就地覆盖） | `ui/theme/AppType.kt` 已经为首页/日历/历史定义了屏幕级排版角色，**设置页 0 引用**；同一语义（行标题、行说明、数值）在根页/组件库/子页各写一份 16sp/22sp 字面量 | 在 `AppType` 补 `settingRowTitle / settingRowSupporting / settingsHeroValue / settingsHeroLabel / sectionLabel`，屏幕层不再出现 `copy(fontSize = …)` |
| `SettingsExpressiveScreen.kt:629-748` | 根页私有的 `SettingsSection / SettingRow / SettingRowDivider` 与 `components/M3SettingsComponents.kt:190-342` 的 `M3SettingsSection / M3SettingRow / M3SettingDivider` **是同一组件的两份实现**（差异只在根页版缺 enabled/destructive、divider 硬编码 72dp、用 `LocalIndication.current` 而组件库用 `ripple()`） | 删掉根页私有版，统一用组件库（根页需要的 `enabled/destructive` 本来就有） |
| `:744`、`:836`、`:276-279`、`:262`、`:189` | 字面量：divider 72dp、footer 圆角 16dp（第三套圆角，与 34/24 两族都不同）、限宽 640/1080、边距 24/16、断点 720、高度 520 | divider inset 用 `16 + 40 + 16` 表达式或组件库默认；footer 用 `MaterialTheme.shapes.large`；其余见应改 1 |
| `:666-667, 786-787, 820-821, 395-419` | 图标容器色以字面参数逐个传，同一"分类色"在四个文件里重复 | 抽 `SettingsIconTile(icon, category)` 一个入口 |

**应改 4 · 双栏详情页顶栏标题与内容列不共轴，两侧顶栏层级也不一致。**

`M3SettingsPage`（`M3SettingsComponents.kt:123-188`）在双栏详情栏里仍然是单页 Scaffold：标题在 `Scaffold` 顶栏（距栏左 **16dp**），内容却 `widthIn(max = 640.dp)` 居中——平板实测（素材 17）详情栏宽 920dp，内容列从栏左 **156dp** 开始，于是「隐私设置」标题与下面的卡片左缘差 **140dp**。同时左栏用的是大标题栏（含副标题，约 150dp 高），右栏是小顶栏，两侧标题不在同一基线、层级也对不上。

改法：双栏详情栏内使用 `Column { TopAppBar(title = ..., modifier = Modifier.widthIn(max = 640.dp).align(CenterHorizontally)) ; content }`，让标题与内容列同轴；或按 M3 list-detail 的常规做法，两侧都降为 `MediumTopAppBar/TopAppBar` 同层级。列表栏侧建议保留大标题（它是 flow 的入口），但把详情侧标题对齐到内容列。

**应改 5 · 关于弹窗是"手搓 M3 对话框"：无标题语义、逐行散节点，内容还与根页重复。**

`SettingsExpressiveScreen.kt:384-507`：应用名/版本/简介/四行功能全是散 `Text`，读屏要 9+ 次焦点才能读完；`Dialog` 没有标题语义（TalkBack 打开对话框时听不到"关于"），四行功能（title + supporting 两个节点）也没有合并；同一句简介在根页「应用介绍」行的 supporting（`:818`）和弹窗正文（`:454`）出现两次。

改法：① 用 `AlertDialog`（或给自定义 `Dialog` 的根节点补 `semantics { paneTitle = "关于" }`），四行功能每行 `mergeDescendants`；② 根页「应用介绍」行的 supporting 改成不重复的信息（如「版本 · 本地存储 · 能力清单」），把简介只留在弹窗里。

**应改 6 · 处理中遮罩不是模态：读屏不播报、返回键可离开。**

`M3SettingsComponents.kt:595-630` 的 `M3ProcessingOverlay` 是一个 `Box + background(scrim@32%) + clickable(空回调)`：没有 `Dialog`/`popup` 语义、没有 `liveRegion`（读屏不会播报"正在导入"）、也没有 `BackHandler`（导入/导出/清除过程中用户可以直接返回离开本页，操作在 ViewModel 里继续但界面已经拆掉）。

改法：改用 `Dialog(properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false))` 包一层（视觉不变），或至少补 `Modifier.semantics { liveRegion = LiveRegionMode.Polite; paneTitle = label }` + `BackHandler(enabled = true) {}`；进度文案用 `LoadingIndicator` 自带的无障碍支持或显式 `contentDescription`。

**应改 7 · 应用锁用 Switch 承担"导航 + 设置流程"，与 M3 的 Switch 语义不符。**

`SettingsSubScreensM3.kt:498-511`：用户点「应用锁」开关，开关**不会翻转**，直接弹出 PIN 设置抽屉；取消后开关仍关。视觉上这是一个 controllable switch，行为上却是一次导航。M3 里 `Switch` = 即时生效的二元设置；"需要先走一个设置流程才能生效的开关"属于已知反模式（开关抖动/无反馈）。

改法：二选一。① 改成普通列表行（「应用锁 · 未设置 / 已开启」+ chevron），点击进 PIN 流程——语义最干净；② 保留开关，但点击后先给出中间态（开关禁用 + supporting 变「正在设置 PIN…」），并在取消路径上给 Snackbar「未设置，应用锁保持关闭」。

**应改 8 · 设置写入没有失败反馈，`toggleAppLock` 还留着指向已删除页面的空分支。**

`SettingsViewModel.kt:620-830` 的 18 个 toggle/update 全是 `getSettingsSync() → copy → updateSettings()`：没有 `try/catch`，写失败静默；滑杆/分段的本地 draft（`SettingsSubScreensM3.kt:127-135, 342-344, 389-391`）在写失败后会与库分叉；`toggleAppLock`（`:660-673`）里写着"should navigate to PinSetupScreen … handled in the UI layer (SettingsScreen)"，而 `SettingsScreen.kt` 已被删除，分支实际是空的。

改法：写操作统一走一个 `suspend fun updateSettings(block: (Settings) -> Settings)`，失败时发一次性 `event` → 页面 `SnackbarHost`（数据管理页已有这套基础设施，设置子页目前只有数据管理挂了 Snackbar）；删除 `toggleAppLock` 的死分支与过期注释。

### 可改

**可改 1 · 被压栈的二级页用了大标题栏。** 设置根页是 push 进来的二级页（带返回钮），但用了 `LargeFlexibleTopAppBar`（`:233-258`）；项目自己在 `M3SettingsComponents.kt:118-122` 写的规则是"大标题栏属于顶层目的地，二级页用小顶栏"。两种解读都成立，但**代码与注释必须统一**：要么根页改 `MediumTopAppBar`（保留标题+副标题，收起更快），要么改掉那句注释并说明设置 flow 的特例。

**可改 2 · 已定义未使用的 `onPrimaryContainerSupporting`。** `Color.kt:33-38` 专门为"概览卡上的次级文字"定义了角色（浅 7.73:1 / 深 4.83:1），`ExtendedColors` 也暴露了，但设置页概览卡的说明行仍用全量 `onPrimaryContainer`（`SettingsExpressiveScreen.kt:536-542`）——层级只靠字号差，且这个角色全仓 0 引用。要么用上（说明行/单位改 supporting 色），要么删掉这两个令牌。

**可改 3 · 概览卡把真正的设置项挤到首屏以下。** Hero 卡+大标题栏在竖屏吃掉约 65% 首屏高度（素材 01），用户打开设置第一眼看到的是"当前参数"而不是可改的项。可压缩：把「周期参数」文字按钮移到标题行右侧、三个数字缩一档（32/28sp）、去掉说明行（矮窗已经这么做了）。

**可改 4 · 版本行是 10 连点彩蛋，却 announce 为按钮且零反馈。** `SettingsExpressiveScreen.kt:808-814`：`showChevron = false` 但整行 `clickable` + `Role.Button`，连点 1–9 次无任何视觉反馈，读屏听到"版本信息，v1.58.1，按钮"却不知道按了会怎样。彩蛋可以保留，但建议：不加 `Role.Button`（用 `semantics { customActions = [长按进入开发者选项] }` 或不给语义），或让第 5 次点击开始出现一条极轻的提示（如 value 短暂变为"再点 5 次"）。

**可改 5 · 提醒页的文案/长值/配色三处细节。** ①「下次提醒」的值形如「11月16日 09:00 · 经期即将结束」，与标题同一行右对齐（`M3SettingsRow` 的 value 无 `maxLines`，`M3SettingsComponents.kt:313-319`），窄窗+大字下会挤压标题，建议 value 支持两行或下移为 supporting；②总开关关闭时 supporting 是「关闭所有提醒」（`strings.xml`，英文是 `All reminders off`）——中文是祈使句、英文是状态句，口径不一致，建议统一为「所有提醒已关闭」；③危险行 title + supporting + 图标底三处 `error`（`:681-689` + `M3SettingsComponents.kt:239-243`），M3 的常见做法是**只让动作本身**（title 或 icon）用 error，supporting 用 `onSurfaceVariant`，避免整行读成"错误"。

**可改 6 · 英文 i18n 与大字号：`maxLines = 1` 的截断风险。** 概览卡单位英文是 `d`（"28 d"），分段控件选项是 `Immediately / 1 minute / 5 minutes`（`values-en/strings.xml`），而 `M3SegmentedSetting` 的选项文字 `maxLines = 1` + Ellipsis（`M3SettingsComponents.kt:528`）：320dp 窄窗 + 1.3× 字号下三段会截断。建议单位改 `days`/`day`（或整句「28 天」直出）、分段时间选项缩短（`Now / 1 min / 5 min`）；滑杆也建议补区间端点标签（21–35 的边界目前无法从界面得知），并给 `Slider` 关联标签语义（读屏现在只听到"可调整"，标签是前一个独立节点）。

---

## 6. 对比度实测（脚本复算，WCAG 2.1 相对亮度）

**文字/容器组合（全部达标）**：

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| `onSurface` / `surface`（页面主文字） | 14.75 | 14.38 | 4.5 | ✅ |
| `onSurfaceVariant` / `surface`（分组标题） | 8.00 | 10.89 | 4.5 | ✅ |
| `onSurface` / `surfaceContainerLow`（行标题） | 16.70 | 12.75 | 4.5 | ✅ |
| `onSurfaceVariant` / `surfaceContainerLow`（行说明 / 版本号） | 9.05 | 9.66 | 4.5 | ✅ |
| `onPrimaryContainer` / `primaryContainer`（概览卡） | 13.28 | 7.23 | 4.5 | ✅ |
| `onPrimaryContainerSupporting` / `primaryContainer`（已定义未使用） | 7.73 | 4.83 | 4.5 | ✅ |
| `onSecondaryContainer` / `secondaryContainer`（图标瓷贴） | 13.28 | 7.25 | 4.5 | ✅ |
| `onTertiaryContainer` / `tertiaryContainer`（图标瓷贴） | 13.34 | 7.21 | 4.5 | ✅ |
| `onErrorContainer` / `errorContainer`（系统警告条） | 13.34 | 7.27 | 4.5 | ✅ |
| `error` / `surfaceContainerLow`（清除数据标题） | 6.32 | 9.65 | 4.5 | ✅ |

**状态/背景组合（存在问题）**：

| 组合 | 浅色 | 深色 | 判定 |
|---|---|---|---|
| 禁用分段控件有效文字 / 有效底（双重减淡） | **1.33** | **1.47** | ❌ 必改 3（单层 38% 应为 2.35 / 3.01） |
| 双栏空态右栏 `windowBackground` vs `surface` | 1.04（`#F2F1F6` vs `#F4ECEC`，色相偏蓝可见） | 1.13（`#000000` vs `#181212`，硬接缝） | ❌ 必改 1 |
| 滚动后顶栏 `surfaceContainer` vs 页面 `surface` | 1.11 | 1.21 | ✅（仅材质分层，非文字对比） |

结论：**颜色角色的使用是这一页做得最好的部分**——所有 text/container 对全部达标且余量充足，深色也没有翻车；问题全部出在状态（禁用）与"没画背景"上，属于实现层而不是色板层。

---

## 7. 自审评分（0 = 缺失/错误，1 = 部分正确需打磨，2 = 可发布）

| 类别 | 分 | 依据 |
|---|---|---|
| 任务清晰 | **2** | 设置页四个分区 + 概览入口清楚，"读当前参数 → 改设置"的路径直白；无歧义主入口（设置页无单一主 CTA，正常） |
| 信息层级 | **1** | 概览卡强、其余平静是对的；但四行彩色瓷贴抢层级（应改 2）、禁用项缺原因（必改 4）、概览卡把设置项挤到首屏以下（可改 3） |
| 组件语义 | **1** | Section+单卡、Switch、SegmentedButton、Slider、AlertDialog 全部选对；扣分：Switch 承担导航（应改 7）、禁用行丢 disabled 语义（必改 4）、分栏无选中态（必改 2）、关于弹窗手搓（应改 5） |
| 令牌纪律 | **1** | 颜色 100% 走角色（很好）；但排版未迁 `AppType`、根页重复造行组件、divider/圆角/限宽/断点大量字面量（应改 3） |
| 自适应行为 | **1** | 双列/矮窗/平板分栏都在，实测横竖屏切换保留页面状态；但两套断点互相矛盾、横屏双列参差、详情标题与内容不共轴（应改 1、4） |
| 状态与反馈 | **1** | Loading/Success 有，开关即时生效；**缺 Error 态**（必改 6）、写失败无反馈（应改 8）、禁用原因不全（必改 4）、处理中非模态（应改 6） |
| 无障碍 | **1** | 目标尺寸/角色/装饰图标/开关行语义都达标，字号 2× 不裁切；扣分：概览卡碎片化（必改 5）、禁用态 1.33:1（必改 3）、禁用行无语义（必改 4）、滑杆标签未关联、关于弹窗无标题语义（应改 5） |
| 表达克制 | **1** | 唯一高饱和概览卡是正确用法；但每行一枚彩色瓷贴把"唯一强调"稀释成装饰性用色（应改 2） |
| **合计** | **9 / 16** | 无 0 分项，但**组件语义 / 状态与反馈 / 无障碍三项均为 1** → 按本审查规则**不可放行**，需修完 6 项必改后复审 |

判定说明：与首页审查同一口径——三项关键类别任一项为 0 直接不通过；本次三项都是 1，说明**方向不需要推翻，缺的是收口**。

---

## 8. 建议的一轮改动清单（按性价比排序）

| 顺序 | 改动 | 涉及 | 工作量 |
|---|---|---|---|
| 1 | 双栏场景/空态补主题底（必改 1） | `SettingsListDetailScene.kt`、`SettingsDetailPlaceholder.kt` | 小 |
| 2 | 禁用分段控件去掉双重减淡（必改 3）+ 禁用行补语义与原因文案（必改 4） | `M3SettingsComponents.kt`、`SettingsSubScreensM3.kt`、strings | 小 |
| 3 | 概览卡语义合并 + 分组标题 `heading()`（必改 5） | `SettingsExpressiveScreen.kt` | 小 |
| 4 | 设置页 Error 态 + 重试 + 加载/错误态保留顶栏返回（必改 6） | `SettingsViewModel.kt`、`SettingsExpressiveScreen.kt` | 小 |
| 5 | 双栏列表选中态（视觉 + `selected` 语义）（必改 2） | `SettingsExpressiveScreen.kt`、`PeriodVibeNavHost.kt`、`SettingsListDetailScene.kt` | 中 |
| 6 | 根页断点改读 `LocalAppFormFactorMetrics`，横屏双列只在 `WideCompact`（应改 1） | `SettingsExpressiveScreen.kt`、`SettingsMetrics.kt` | 中 |
| 7 | 图标瓷贴收敛为单色或建令牌映射（应改 2） | `SettingsExpressiveScreen.kt`、`Color.kt`、关于弹窗 | 小 |
| 8 | 根页删私有行组件、接 `M3SettingsComponents`；排版迁 `AppType`（应改 3） | `SettingsExpressiveScreen.kt`、`AppType.kt`、`M3SettingsComponents.kt` | 中 |
| 9 | 双栏详情标题与内容共轴（应改 4）；关于弹窗语义与去重（应改 5） | `M3SettingsComponents.kt`、`SettingsExpressiveScreen.kt` | 中 |
| 10 | 处理中遮罩改模态（应改 6）；应用锁 Switch 语义（应改 7）；写失败反馈（应改 8） | `M3SettingsComponents.kt`、`SettingsSubScreensM3.kt`、`SettingsViewModel.kt` | 中 |

改完只需 `./gradlew :app:compileDebugKotlin --console=plain` 验证；第 4、5、10 项涉及状态/导航逻辑，补跑 `:app:testDebugUnitTest`。

---

## 9. 未纳入本次审查 / 待确认

1. **主题/语言跟随系统是产品决策，但代码里还留着死字段**：`MainActivity.kt:83-89` 明确"语言/主题全部跟随系统"，`Settings.themeMode` / `Settings.language`（`domain/model/Settings.kt:18,31`）已无 UI 入口，`SettingsUiState` 仍逐层透传；而 `CLAUDE.md` 与旧截图里的「外观」分区都还声称支持三档主题。请产品确认：补一个「外观」分区（含主题/语言），还是删掉死字段并修正文档。`SettingsExpressiveScreen.kt:99` 的顶部注释里"左 = 概览/提醒/**外观**"的表述已是过期残留。
2. **入口路径**：设置只从首页/日历/分析的溢出菜单进入（底栏无设置）。M3 对"设置"作为顶层目的地还是二级页都允许，本次按现状审查，不改 IA。
3. **TalkBack / 开关控制 / 键盘的实机回归未做**：本次是代码静态审查 + 截图核对，未跑读屏逐节点验收（必改 5、必改 4 的语义改动建议落地后在实机上过一遍：概览卡应只停 3–4 次、禁用行应播报"已禁用"）。
4. **`SettingsMetrics.kt` 的归属**：它现在只服务 PIN 抽屉/应用锁门与旧测量，根页已不用。建议在应改 1落地时一并决定"保留为抽屉度量"还是删除根页部分。
5. **通知权限/精确闹钟的真实权限态**：本次实机通知权限为已允许、精确闹钟已恢复 allow，因此两条 `errorContainer` 警示条只在代码层审查，未截到最坏叠加态（两条同级红条同时出现）；建议按可改 5 的配色建议调整后再补一张截图。
6. **数据导入/导出结果链路**：`M3ResultDialog`、`M3ImportConfirmDialog` 与导入模式分段控件已在代码层看过（组件语义正确），但完整文件选择/导入确认/结果弹窗流程未逐帧截图，下一轮若要覆盖数据管理全链路需真机文件环境。

---

## 附：审查素材

全部截图位于 `docs/审查素材-设置M3E/`（17 张，1080×2364 手机档 / 2560×1600 平板档）：

| 编号 | 文件 | 说明 |
|---|---|---|
| 01 | `01-设置-竖屏-浅色.png` | 根页基线（浅色） |
| 02 | `02-设置-竖屏-深色.png` | 根页基线（深色） |
| 03 | `03-设置-字号1.5x.png` | 1.5× 字号 |
| 04 | `04-设置-字号2.0x.png` | 2.0× 字号（无裁切） |
| 05 | `05-设置-横屏双列-浅色.png` | 横屏双列参差（应改 1） |
| 06 | `06-设置-滚动到底-浅色.png` | 页尾隐私承诺（16dp 圆角） |
| 07 | `07-周期参数-自动计算开启-禁用态.png` | 禁用滑杆 + 原因文案（正面案例） |
| 08 | `08-周期参数-手动值可用.png` | 可用滑杆 |
| 09 | `09-提醒设置-总开关开.png` | 提醒页基线 |
| 10 | `10-提醒设置-总开关关-整页禁用.png` | 整页禁用态 |
| 11 | `11-隐私设置-应用锁关闭-禁用态.png` | 双重减淡（必改 3） |
| 12 | `12-隐私设置-横屏.png` | 横屏子页 |
| 13 | `13-数据管理-危险操作.png` | 危险行三处 error（可改 5） |
| 14 | `14-清除数据确认框.png` | destructive 确认框（正面案例） |
| 15 | `15-关于弹窗.png` | 手搓对话框（应改 5） |
| 16 | `16-平板双栏-空态.png` | 空态右栏露窗口底色（必改 1） |
| 17 | `17-平板双栏-隐私详情.png` | 双栏无选中态 / 标题不共轴（必改 2、应改 4） |


---

## 10. 实施状态（2026-11-24 落地记录）

### 10.1 必改项对照

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 必改 1 | 双栏空态露窗口底色 | ✅ | `SettingsListDetailScene.kt:129` 场景 Row 铺 `surface`；`SettingsDetailPlaceholder.kt:41` 空态再显式铺一层，单独预览也不露底 |
| 必改 2 | 双栏列表无选中态 | ✅ | 新增 `SettingsDetailItem` 枚举 + 根页 `selectedItem` 入参（`SettingsExpressiveScreen.kt:128`），NavHost 由栈顶路由映射（`PeriodVibeNavHost.kt:471-476`）；`M3SettingRow` 新增 `selected: Boolean?`（`:289`），选中行画 `secondaryContainer` 底 + `Modifier.selectable` 语义（`:316`）；概览卡被选中时 2dp 描边 + 勾号替代箭头 |
| 必改 3 | 禁用分段双重减淡 | ✅ | `M3SegmentedSetting`（`:548`）删掉外层 `.alpha(0.38)`，禁用只由 `SegmentedButton(enabled=false)` 承担 → 有效对比从 1.33/1.47:1 回到 2.35/3.01:1（标签与选中对勾可辨） |
| 必改 4 | 禁用行无原因/无语义 | ✅ | `M3SettingRow` 的 clickable/selectable 始终保留 `enabled` 参数（禁用行带 disabled 语义）；隐私页「修改 PIN」禁用时 supporting 改「开启应用锁后可用」，并在「锁定」分组后补整句说明（`SettingsSubScreensM3.kt:576-590`，新增 `set_change_pin_requires_lock` / `set_lock_needs_app_lock`） |
| 必改 5 | 概览卡读屏碎片 | ✅ | `OverviewMetric` 用 `clearAndSetSemantics` 输出整句（`SettingsExpressiveScreen.kt:700`，新增 `set_metric_description`：中「周期 28 天」/ 英「Cycle: 28 days」）；卡标题与说明合并节点；`M3SettingsSection` 的组头补 `heading()`（`M3SettingsComponents.kt:253`） |
| 必改 6 | 无 Error 态 / 加载态无出口 | ✅ | `SettingsUiState.Error`（`SettingsViewModel.kt:812`）+ `flow.catch` + `retryLoad()`（`:186`）；根页重构为「脚手架（顶栏常驻）+ 加载/错误/成功三态体」，错误体给原因 + 重试（`SettingsExpressiveScreen.kt:283`）；三个子页也补了错误体（`SettingsSubScreensM3.kt:862`） |

### 10.2 应改项对照

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 应改 1 | 断点口径 | ✅ | 根页删掉 `screenHeightDp < 520` 与「内容宽 720 双列」，改读 `LocalAppFormFactorMetrics.isCompactHeight`：双列只在 WideCompact（矮窗）成立，Wide/Tablet 回落 640 单列；`SettingsMetrics` 裁成「PIN/应用锁门度量」并注明不再承载设置根页度量（`:1-24`） |
| 应改 2 | 图标瓷贴无语义 | ✅ | 采用方案①：`M3SettingIcon` / `M3SettingRow` 默认容器改 `surfaceContainerHighest` + `onSurfaceVariant`，删掉各调用点的 primary/secondary/tertiary 装饰色；关于弹窗四行同映射；概览卡独占 primaryContainer（导出格式对话框保留「推荐=primaryContainer」，有徽标双通道） |
| 应改 3 | 令牌纪律 | ✅ | `AppType` 新增 `settingsRowTitle/settingsRowSupporting/settingsSliderValue/settingsHeroValue/settingsHeroUnit/settingsHeroLabel`（`AppType.kt:236-266`），设置页 12 处就地字号清零；根页私有 `SettingRow/SettingsSection/SettingRowDivider` 删除，统一用 `M3SettingsComponents`；新增布局常量 `SettingsContentMaxWidth / SettingsContentHPadding / SettingsWideContent* / SettingsRow* / SettingsRowIconDividerInset`（`M3SettingsComponents.kt:105-129`） |
| 应改 4 | 双栏详情标题不共轴 | ✅ | `M3SettingsPage` 顶栏改 `BoxWithConstraints` + `titleStart = (width − 640)/2`（`:182-189`），标题与居中内容列同一起点；平板实测标题与卡片左缘对齐 |
| 应改 5 | 关于弹窗语义/重复 | ✅ | 手搓 `Dialog + Surface` 改为 M3 `AlertDialog`（icon/title 槽，对话框有标题语义）；四行功能 `mergeDescendants` 合并为单节点；根页「应用介绍」的 supporting 改成不重复的「版本、能力与本地存储说明」（新增 `set_about_row_summary`） |
| 应改 6 | 处理中非模态 | ✅ | `M3ProcessingOverlay` 补 `BackHandler`（处理中吞返回）+ `liveRegion = Polite` + `paneTitle`（`M3SettingsComponents.kt:668-681`），读屏会播报"正在导入/导出/清除" |
| 应改 7 | 应用锁 Switch 承担导航 | ✅ | 采用方案①：隐私页「应用锁」改为列表行（value 显示已开启/未开启），点击时未开启→PIN 设置流程、已开启→验证 PIN 后关闭（`SettingsSubScreensM3.kt:505-528`） |
| 应改 8 | 写失败无反馈 / 死分支 | ✅ | 新增 `saveSettings(transform, afterSave)`：读改写 + 写库异常 → 一次性 `errorMessage` → Snackbar（`SettingsViewModel.kt:198`）；18 个 toggle/update 全部改走它；三个子页共用 `rememberSettingsErrorHost`（`SettingsSubScreensM3.kt:847`）；`toggleAppLock` 的过期 `SettingsScreen` 死分支删除（`:688`） |

### 10.3 与审查建议不同的取舍

1. **双列保留在 WideCompact 档**（而不是彻底取消双列）：该档位的设计前提是「横屏纵向放不下、横向逃逸」，与 `SettingsMetrics` 的历史结论一致；横屏下左右栏长度不等仍存在（受整页共用一个滚动的约束），属该档位的已知取舍。
2. **图标瓷贴统一为中性色**（方案①），没有建立分类色令牌：本主题 secondary/primary 容器在深色下区分度本就不足，建映射会引入新的令牌负担；关于弹窗沿用同一映射，导出格式对话框的「推荐」是唯一保留语义色的地方。
3. **应用锁行在「已开启」时点击走验证 PIN 后关闭**（沿用原开关的关闭路径）：没有新增「应用锁详情页」，避免设置流程多一层导航。
4. **关于弹窗改用 AlertDialog 的 icon 槽**：横屏 443dp 高时内容需在对话框内滚动（M3 对话框的正常行为），未再压缩行高。

### 10.4 改造后复核（模拟器实拍）

| 文件 | 复核点 |
|---|---|
| `审查素材-设置M3E/fix-01-根页-竖屏.png` | 中性瓷贴、divider 与文字同轴、去重后的「应用介绍」说明 |
| `审查素材-设置M3E/fix-02-隐私页-禁用态.png` | 应用锁列表行、禁用分段可读、禁用原因两处（行内 + 分组说明） |
| `审查素材-设置M3E/fix-03-平板双栏-空态.png` | 左右两栏同为 `surface`，空态无缝 |
| `审查素材-设置M3E/fix-04-平板双栏-选中态.png` | 隐私行选中底、详情标题与内容列共轴 |
| `审查素材-设置M3E/fix-05-横屏双列.png` | WideCompact 双列 + 单行顶栏仍成立 |
| `审查素材-设置M3E/fix-06-关于弹窗.png` | AlertDialog 图标/标题/功能行（横屏内部滚动） |

### 10.5 仍需人工验收（代码层无法替代）

1. **TalkBack**：概览卡应只停 3 个指标 + 1 个按钮；禁用行应播报"已禁用"；平板双栏列表行应播报"已选中"；处理中遮罩应播报操作名且返回无效。
2. **错误态**：需构造 Room/IO 异常（或临时让 `getSettings()` 抛错）确认根页与子页都出现错误体并能重试恢复。
3. **深色 + 2.0× 字号**：复核中性瓷贴、选中底在深色下的对比与选中感知（本次复核以浅色为主）。
4. **EN 文案**：`set_metric_description` 与新增的两条锁定说明的英文长度需在 360dp 窄窗 + 1.3× 字号下复核换行。
### 10.6 追加修正（2026-11-24 · 用户反馈）

**问题**：概览卡里的「周期参数」用 `TextButton`（无容器、与卡面同色），读起来是正文链接而不是按钮。

**改法**：改为 M3 反转实底按钮——`containerColor = onPrimaryContainer`、`contentColor = primaryContainer`
（`SettingsExpressiveScreen.kt` 的 `CycleOverviewCard`），对卡面 13.28:1（浅）/ 7.23:1（深），
同时保留选中态的勾号替代箭头。实拍：`fix-07-概览卡按钮-浅色.png`、`fix-08-概览卡按钮-深色.png`。

未采用「`primary` 实底」的原因：primary 与 primaryContainer 同属红粉色相，且在卡片内会与
Hero 卡本身的强调度打架；on-container 反转按钮既明确是按钮，又留在卡片的色相族里。
### 10.7 追加修正（2026-11-24 · 设计转向：Android 16 Settings 分段式列表）

**需求**：设置页从"分组大卡 + 发丝线"改成 Android 16 Settings / M3 segmented list 的分段形态——
**一组设置里只有首行的上沿、末行的下沿是 16dp 大圆角，组内其余角都是 4dp 小圆角，行间 2dp 窄缝**，
整组读起来像"一块被细缝切开的卡"，而不是一堆各自独立的圆角胶囊；图标用彩色瓷贴。

**这是对第 3 节第 2 条（"行不再各自套卡"）的刻意覆盖**：M3 通用反模式里的"每行都成卡"针对的是把普通列表做成卡片墙；而 Android 16 Settings 的分段列表是 Google 自家的平台级设置形态（M3 segmented list），在设置这类"条目少、逐行可扫"的页面上用它换来更好的逐项识别与点击目标分离，属于有依据的 depart，不是装饰。

落地：

| 项 | 实现 |
|---|---|
| 圆角 token | `CardStyles.kt` 新增 `SettingsItemOuterCorner = 16.dp` / `SettingsItemInnerCorner = 4.dp`。这一族要"四角不同值"，超椭圆 `SuperellipseShape` 只支持统一圆角，故由组件层用 `RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)` 拼 |
| 行位置 | `SettingsRowPosition { Only / First / Middle / Last }` + `SettingsRowPosition.shape()`；`LocalSettingsRowPosition` 由分组下发 |
| 分组 API | `M3SettingsSection` 改为行登记表：`item { ... }` 登记每行，组件按顺序算出行数与首/中/末位置（`SettingsRowsScope`）。`content` 是非 composable lambda，**直接写控件会编译失败**，防止漏登记；行内 `remember`（滑杆草稿等）放进 `item` 里 |
| 行距 | `SettingsRowGap = 2.dp`（M3 segmented list 的窄缝；不是发丝线） |
| 行类型 | `M3SettingRow` / `M3SwitchRow` / `M3SliderRow` / `M3SegmentedSetting` 全部自带 `SettingsItemCard`（`surfaceContainerLow`；分栏选中项换 `secondaryContainer`，四角仍按位置走） |
| 分隔线 | `M3SettingDivider` 与 `SettingsRowIconDividerInset` 删除；根页、4 个子页、开发者选项、初次设置全部去掉分隔线 |
| 图标瓷贴 | 恢复彩色，但改成**颜色 = 分区语义**的单一映射 `SettingsIconTone`：提醒/通知=`secondary`、隐私/安全=`primary`、数据/备份=`tertiary`、关于/说明=`secondary`、周期数据=`primary`、异常状态=`error`。同一图标在全站只对应一个色档，禁止逐行随手换色 |
| 范围 | 设置根页 + 周期参数 + 提醒 + 隐私 + 数据管理 + 开发者选项 + 初次设置；关于弹窗同步为 `Info` 档 |

**修正记录**：第一版把每一行都做成四角 16dp 的独立小卡（用户反馈"每项四个方向都是大圆角"），
与本需求的"外大内小"不符；现版本按上表改成首/末行单侧大圆角 + 组内小圆角 + 2dp 细缝。

已知限制：本主题的 primary / secondary 容器在浅色下同属品牌粉（`#FFDAD9` vs `#FEDAD9`），所以"提醒"和"隐私"两档近色——这是色相族的限制，已在 `SettingsIconTone` 注释里写明；深色下则分别是暗红与砖红，可区分。

实拍：`fix-13`（根页浅色：单行组四角大、双行组外大内小）、`fix-14`（提醒页 5 行组：首末单侧大、中间四角小、2dp 缝）、`fix-15`（深色）、`fix-16`（平板双栏：选中行保持分段圆角 + 整卡高亮）。
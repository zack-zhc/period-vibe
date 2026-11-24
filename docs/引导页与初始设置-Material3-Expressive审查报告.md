# Period Vibe 引导页（Onboarding）与初始设置（Initial Setup）· Material Design 3 Expressive 审查报告

审查对象：`ui/onboarding/`（`OnboardingM3Screen.kt`、`OnboardingIllustrations.kt`、`OnboardingPage.kt`、`OnboardingViewModel.kt`）、`ui/setup/`（`InitialSetupM3Screen.kt`、`InitialSetupViewModel.kt`、`InitialSetupData.kt`、`components/SetupDateFormat.kt`），以及它们复用的 `ui/settings/components/M3SettingsComponents.kt`（`M3SettingRow` / `M3SettingsSection` / `M3SliderRow`）、`ui/theme/`（Theme / Color / Type / AppType / Shape / CardStyles / Spacing）、`ui/components/AppFormFactor.kt`、`navigation/PeriodVibeNavHost.kt` 的引导/初始设置入口
审查依据：Material Design 3 与 M3 Expressive 指南（m3.material.io / developer.android.com）、WCAG 2.1 AA、Android 无障碍与自适应窗口指南、项目既有四份 M3E 审查报告（首页 / 日历 / 历史 / 设置）与 `docs/色彩体系-M3令牌表.md`
审查方式：**只读代码静态审查 + 模拟器实机逐状态截图（17 张，见文末素材目录）+ 关键颜色组合对比度脚本复算**（数字见第 6 节）
审查日期：2026-11-24
审查范围外：周期预测算法本身、通知调度、完整 TalkBack 逐节点验收（见第 9 节）

> 实测环境：`Pixel_10_Pro_Fold` AVD（Android 模拟器 37.2.13，x86_64）。手机档 1080×2364 @390dpi（≈443×970dp，竖屏）；横屏 2364×1080（≈970×443dp，WideCompact）；中等窗 `wm size 1706x2364`（≈700×970dp，Medium 档）；平板档 `wm size 2560x1600` + `wm density 320`（≈1280×800dp，Tablet 档）。状态覆盖：浅色 / 深色、字号 1.0× / 2.0×、竖屏 / 横屏 / 中等窗 / 平板、引导 4 页 / 初始设置空态与已填态 / 日期选择器。
> 构建：截图安装包由**当前工作树**执行 `./gradlew :app:installDebug` 构建（BUILD SUCCESSFUL，versionName 1.58.1 / versionCode 90）。

> ## 实施状态：必改 4 项 + 主要应改 8 项已落地（2026-11-24）
>
> `./gradlew :app:compileDebugKotlin` 与 `:app:installDebug` 均通过（BUILD SUCCESSFUL）；
> 改动后已在模拟器上实机复核（见第 10 节 `fix-*.png`）。本文第 3–5 节保留为**改造前基线**
> （其中行号对应改造前代码）；逐项落地方式、与建议不同的取舍、未落地项见文末**第 10 节**。

---

## 1. 一句话结论

**M3 的骨架和 Expressive 的取舍基本对了，但“第一分钟”有三处真会绊人：引导页系统返回直接退出、初始设置在旋转/深浅色切换后清空已填内容、日期选择把“未选择”的确定做成死按钮且允许把未来日期当成上次经期。**

组件选型这一层是干净的：引导页用 `HorizontalPager` 承担分页（而不是自绘拖拽物理）、CTA 用 M3 `Button`/`TextButton`、初始设置用 M3 `DatePickerDialog` + M3 离散 `Slider` + 分段列表项；颜色 100% 走语义角色，明暗两套实测无翻车；形状分层（34dp 超椭圆 Hero / 16–4dp 分段行 / 胶囊 CTA）清楚；表达也克制——引导页 3 个 Expressive 落点、初始设置 1 个 Hero，其余保持安静。

问题集中在四处：

1. **状态与导航**：引导页没有 `BackHandler`，系统返回 = 退出 App；初始设置的 `LaunchedEffect(Unit) { resetState() }` + `remember` 草稿让配置变化（旋转、深浅色、字号、折叠展开）**清空用户已填内容**；
2. **输入有效性**：日期选择器无选择时“确定”可点但无动作（死按钮），`selectableDates` 未限制未来日期——实测把“明天”选成“上次经期开始”，Hero 仍以“实时预测”名义给出 29 天后的下次经期；
3. **自适应**：两页都用裸 `600dp` 分双列，Medium 窗（700dp）被切成两条 ≈302dp 窄栏、大片留白；横屏（443dp 高）初始设置的“一屏放尽”不成立，主 CTA 被切在屏外；平板的“跳过”落在屏幕中间；
4. **语义/令牌收口**：页码非当前点对比 1.46:1/1.99:1（低于 3:1）、深色插画中性环变成纯黑圈、标题无 `heading()`、滑杆标签未关联、动效未走主题的 `MotionScheme`、`AppType`/`AppSpacing`/未用字符串等死角。

**审查判定：不通过（自审 9/16，见第 7 节）**。无 0 分项、无组件层面的根本性误用，属“修完 4 项必改即可复审放行”的一轮。

---

## 2. 产品与信息结构（审查时采用的假设）

| 项 | 判断 |
|---|---|
| 平台 | Android（Jetpack Compose，material3 `1.5.0-alpha18`，`MaterialExpressiveTheme`，minSdk 31 / target 36） |
| 用户目标 | 引导页：20 秒内建立“这是什么 / 能帮我什么”的预期；初始设置：可选地填 1 个日期 + 2 个区间值，让预测立刻可用 |
| 页面定位 | 首启全屏流程：加载 → 引导（4 页）→ 初始设置 → 首页。两页都不显示底栏/导航轨（`ChromeHiddenScreens`）；初始设置 `resetTo` 后是流程根页，无返回 |
| 信息结构 | 引导页：插画（品牌情绪）→ 标题 → 一句说明 → 页码 → 主 CTA（下一步/开始使用）+ 跳过/上一步。初始设置：标题/副标题 → 实时预测 Hero（唯一表达焦点）→ 日期行 → 2 个滑杆 → 可选说明 → 完成（+ 跳过） |
| 窗口 | 手机竖屏 Compact、手机横屏 WideCompact（443dp 高）、折叠展开/中等窗 Medium（700dp）、平板 Tablet（1280dp） |
| 输入 | 触摸为主；无文本键盘输入；日期走系统日期选择器 |
| Expressive 是否恰当 | **恰当**：引导页是产品里唯一允许“情绪表达”的表面；初始设置只有 Hero 卡一个高饱和落点。两页都没有“每个元素都加圆角/彩色”的过度表达 |

---

## 3. 符合 M3 / M3 Expressive 的部分（保留，勿在改动中破坏）

| # | 事实 | 位置 |
|---|---|---|
| 1 | **M3E 主题底座已就位**：`MaterialExpressiveTheme` + `MotionScheme.expressive()`，全站弹簧曲线一致；卡片形状用 M3E 官方的 `androidx.graphics.shapes` 超椭圆（连续圆角），不是普通 `RoundedCornerShape` | `Theme.kt:146-153`；`CardStyles.kt:44-92` |
| 2 | **组件选型正确**：引导分页用 `HorizontalPager`（分页、吸附、边界回弹、无障碍翻页手势交给系统）；CTA 是 M3 `Button`、跳过/清除是 `TextButton`、返回是 `IconButton`；初始设置日期用 M3 `DatePickerDialog`，数值用 M3 离散 `Slider`，日期行用 M3 列表项 | `OnboardingM3Screen.kt:177-192, 381-405`；`InitialSetupM3Screen.kt:420-447`；`M3SettingsComponents.kt:416-532, 602-663` |
| 3 | **颜色 100% 语义角色**：两页没有出现字面色值（仅 `Color.Transparent` 与渐变 alpha），Hero 走 `primaryContainer`、正文 `onSurface`、说明 `onSurfaceVariant`、错误不涉及；明暗两套对比度实测全部达标（第 6 节） | `OnboardingM3Screen.kt:132, 160, 170, 249-254`；`InitialSetupM3Screen.kt:257, 263, 273, 294, 307` |
| 4 | **形状层级清楚**：Hero 34dp 超椭圆（`CardShape`）→ 分段列表行 16/4dp（首行上大下小、末行上小下大）→ 交互元素胶囊。没有“所有元素同一圆角”的反模式 | `InitialSetupM3Screen.kt:254-258, 329-361`；`CardStyles.kt:83-122`；`M3SettingsComponents.kt:157-172` |
| 5 | **排版层级正确**：引导页 `displaySmall` 40sp 标题 + `bodyLarge` 18sp 说明；初始设置 `displaySmall` 页标题 + `headlineLarge/Small` Hero 日期 + `bodySmall` 注脚。字号 2.0× 实测未裁切（素材 05、12、13） | `OnboardingM3Screen.kt:246-255, 283-295`；`InitialSetupM3Screen.kt:228-238, 260-309`；`Type.kt:42-48, 97-103` |
| 6 | **触摸目标达标**：返回 `IconButton` 48dp、跳过 `TextButton` ≥48dp、CTA 56dp、列表行 `heightIn(min = 64.dp)`、滑杆 M3 标准控件 | `OnboardingM3Screen.kt:154-162`；`M3SettingsComponents.kt:444-445`；`InitialSetupM3Screen.kt:388-393` |
| 7 | **边缘到边缘处理正确**：`Scaffold(contentWindowInsets = 0)` + `windowInsetsPadding(WindowInsets.safeDrawing)`；横屏实测内容起点比 32dp 边距再多让出 152px 安全区（挖孔侧），未压到摄像头 | `OnboardingM3Screen.kt:130-144`；`InitialSetupM3Screen.kt:95-104`；素材 06/14 |
| 8 | **自适应意识在**（虽然断点选错，见应改 1）：引导页 ≥600dp 或矮窗改双列；初始设置 ≥600dp 改左 Hero / 右表单；两页都做了窄窗限宽（初始设置 560dp） | `OnboardingM3Screen.kt:136, 221-299`；`InitialSetupM3Screen.kt:105-106, 166-192` |
| 9 | **表达克制**：引导页只有 3 个 Expressive 落点（插画柔光随页视差、页码胶囊形变、CTA 文案交叉淡入），其余安静；初始设置只有 Hero 一个高饱和容器，表单保持 M3 平静语汇 | `OnboardingM3Screen.kt:73-86, 306-407`；`InitialSetupM3Screen.kt:242-313` |
| 10 | **滑杆“拖动只改本地、松手才落库”**：一页里拖动几十次不会每次写库，同时 Hero 实时跟手 | `InitialSetupM3Screen.kt:107-110, 147-153`；`M3SettingsComponents.kt:590-663` |
| 11 | **日期用系统 M3 对话框**：自带月份切换、文本输入模式、无障碍与多语言（实测中文界面完整） | 素材 17；`InitialSetupM3Screen.kt:405-448` |
| 12 | **明暗两套观感连贯**：深色下 Hero 暗红、表单卡 `surfaceContainerLow`、CTA 浅粉；浅色下 Hero 淡粉、页面暖粉底，品牌粉不跑偏 | 素材 01/02/09/11；`Color.kt:28-70, 79-120` |

---

## 4. 必改（阻断发布，4 项）

### 必改 1 · 引导页系统返回直接退出 App，第 2–4 页回不到上一页

**证据**：引导页只有页内的返回箭头（`OnboardingM3Screen.kt:153-165`，`pagerState.currentPage > 0` 才出现），**整个页面没有 `BackHandler`**（全仓 `BackHandler` 只出现在 `AppLockScreen`、`HistoryExpressiveScreen`、`M3ProcessingOverlay`）。运行时验证（素材 03 的第 2 页）：

```
第 2 页 → adb shell input keyevent KEYCODE_BACK
→ MainActivity 直接 finish，前台回到下层任务（本次实测为系统设置 App）
→ 再启动 App，从第 1 页重新开始（viewModel.resetState）
```

**后果**：用户在引导第 2 页想“回上一步”，得到的却是**退出应用**；页内箭头（回第 1 页）与系统返回（退 App）是两套语义。这与 M3 的“返回应逆向当前流程步骤”相悖，也让预测性返回手势（predictive back）在这一流程里没有可用的返回目标。

**改法**：把系统返回接到 Pager 上，与页内箭头共用同一条路径：

```kotlin
// OnboardingM3Screen.kt，pagerState/scope 之后
BackHandler(enabled = pagerState.currentPage > 0) {
    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
}
```

页内箭头的 `onClick` 改为同一个 `goPrevious()` lambda，避免两处逻辑分叉。若产品希望“第 1 页按返回 = 退出”，保持 `enabled` 条件即可（第 1 页不拦截，交系统退出）。

![引导 · 第 2 页（系统返回在此退出 App）](审查素材-引导与初始设置M3E/03-引导-第二页-深色.png)

---

### 必改 2 · 配置变化清空初始设置已填内容（旋转 / 深浅色 / 字号 / 折叠展开）

**证据**：

1. `InitialSetupM3Screen.kt:87` 在**每次进入组合**时执行 `LaunchedEffect(Unit) { viewModel.resetState() }`；
2. 滑杆草稿 `InitialSetupM3Screen.kt:109-110` 用 `remember { mutableIntStateOf(...) }`（不是 `rememberSaveable`），日期本身在 ViewModel 的 `setupData` 里，而 `resetState()` 会把它清空（`InitialSetupViewModel.kt:69-72`）。

运行时验证：选好 11月25日（素材 10）后，把系统切到浅色 → Activity 重建 → 设置页回到“点击选择日期”（素材 11）；随后切字号 2.0× 仍是空态（同一条 reset 路径）。“旋转屏幕丢已填内容”是同一路径。

**后果**：首启设置是“只填一次”的流程，用户在平板/折叠屏上转个方向、或切一下深色主题，刚填的日期与滑杆值**无声消失**，且没有任何提示。M3/Android 对配置变化的基本要求是**保存并恢复用户输入**（ViewModel + `rememberSaveable`），不是把“首次进入”和“重建”混为一谈。

**改法**（三层一起修）：

```kotlin
// 1) 不要在每次组合时 reset：把“进入流程时清空”前移到 ViewModel 初始化，
//    或用一个 consumed 标记只在真正的“新流程”里执行一次。
class InitialSetupViewModel : ViewModel() {
    // init { _setupData.value = InitialSetupData() }  // 默认值即可，不需要屏幕层 reset
}

// 2) 滑杆草稿用 rememberSaveable（旋转/进程恢复后仍在）
var cycle by rememberSaveable { mutableIntStateOf(setupData.cycleLength ?: DEFAULT_CYCLE) }
var period by rememberSaveable { mutableIntStateOf(setupData.periodLength ?: DEFAULT_PERIOD) }

// 3) 日期由 ViewModel 保存（现在已经是），移除屏幕层 resetState 后即可随 VM 存活。
```

同时核对 `OnboardingM3Screen.kt:96` 的同类写法：引导页的分页位置靠 `rememberPagerState`（saveable）保住了，但 `OnboardingViewModel.currentPage` 被重置；这个 VM 状态目前是死代码（见应改 8），建议一并删除或改为真正的单一状态源。

---

### 必改 3 · 日期选择器：无选择时“确定”是死按钮；未来日期可被当作“上次经期开始”

**证据**：

1. `SetupDatePickerDialog`（`InitialSetupM3Screen.kt:405-448`）把 `confirmButton` 的 `onClick` 写成 `state.selectedDateMillis?.let { ... }`，**没有 `enabled = state.selectedDateMillis != null`**。运行时验证：空选择打开日期对话框（素材 17）→ 点“确定” → 对话框不关闭、无任何反馈（`uiautomator` 里“确定”节点仍在），是典型的**可点但无动作**；
2. `rememberDatePickerState`（`:414-419`）没有传 `selectableDates`，未来日期全部可点。运行时验证：把“明天（11月25日）”选成上次经期开始（素材 10），Hero 立即显示“12月23日 / 距下次经期还有 29 天”——把不可能的数据当成了“实时预测”。

**后果**：① 死按钮违反 M3 的 disabled/error 状态要求（可点击的确认必须产生结果，否则应禁用并说明原因）；② “上次经期开始”在未来，预测链路从第一帧就是错的，而 UI 用肯定的语气展示结果，用户没有机会发现。这是**错误预防**（error prevention）问题，不是文案问题。

**改法**：

```kotlin
val todayUtcMillis = LocalDate.now()
    .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

val state = rememberDatePickerState(
    initialSelectedDateMillis = selected?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
    selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayUtcMillis
        override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
    }
)

confirmButton = {
    TextButton(
        enabled = state.selectedDateMillis != null,   // 无选择 = 禁用
        onClick = { state.selectedDateMillis?.let { onSelect(LocalDate.ofEpochDay(it / 86_400_000L)) } }
    ) { Text(stringResource(R.string.set_confirm)) }
}
```

同时在 `InitialSetupViewModel.updateLastPeriodStartDate`（`InitialSetupViewModel.kt:27-29`）做防御性校验（`date <= LocalDate.now()`），避免其它入口绕过 UI。若产品希望允许“补记未来日期”，至少要把文案改成“预产/预计”而不是“上次经期开始”，并把 Hero 的“实时预测”降级为“预计”。

![日期选择器 · 空选择时“确定”可点但无动作](审查素材-引导与初始设置M3E/17-日期选择器-深色.png)

![初始设置 · 未来日期被接受](审查素材-引导与初始设置M3E/10-初始设置-已选日期-深色.png)

---

### 必改 4 · 提交“完成”没有提交中/失败态，写库异常会直接崩

**证据**：`InitialSetupViewModel.onComplete()`（`InitialSetupViewModel.kt:47-60`）在 `viewModelScope.launch` 里直接调用 `saveInitialSetupUseCase(...)`，**无 `try/catch`、无 `isSaving` 状态**；`SaveInitialSetupUseCase`（`SaveInitialSetupUseCase.kt:14-35`）内部也没有异常处理；CTA（`InitialSetupM3Screen.kt:386-403`）在任何时候都可点、无 loading。快速连点会并发进入两次保存；任何 Room/IO 异常都会变成未捕获异常（`viewModelScope` 默认不吞异常），表现为崩溃或流程卡死。

**后果**：初始设置是进入 App 前的最后一步，失败时用户既不知道“正在保存”也不知道“失败了怎么办”，只能重启。M3 的状态要求是：**提交中可感知（禁用 + 进度）、失败可恢复（原因 + 重试）**。设置页已有现成基础设施可以复用：`M3ProcessingOverlay`（`M3SettingsComponents.kt:789-829`）与 Snackbar/错误体模式，不该在首启流程里缺席。

**改法**：

```kotlin
// ViewModel
private val _isSaving = MutableStateFlow(false)
val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()
private val _error = MutableStateFlow<Int?>(null)

fun onComplete() {
    if (_isSaving.value) return
    viewModelScope.launch {
        _isSaving.value = true
        runCatching { saveInitialSetupUseCase(...) }
            .onSuccess { _onComplete.value = true }
            .onFailure { _error.value = R.string.setup_save_failed }   // 新增文案
        _isSaving.value = false
    }
}

// Screen
Button(
    onClick = viewModel::onComplete,
    enabled = !isSaving,
    modifier = Modifier.heightIn(min = 56.dp)   // 见可改 6
) {
    if (isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
    else Text(stringResource(R.string.setup_done))
}
// _error 非空时：错误文案 + 重试（复用 M3ResultDialog 或行内 error 文案）
```

跳过（`skip()`，`:62-67`）同样需要 `isSaving` 保护与失败提示。

---

## 5. 应改（8 项）与可改（8 项）

### 应改

**应改 1 · 自适应断点裸写 600dp：Medium 窗被切成两条 ≈302dp 的窄栏，大片留白。**

引导页 `OnboardingM3Screen.kt:136` 用 `maxWidth >= 600.dp || maxHeight < 480.dp`；初始设置 `InitialSetupM3Screen.kt:105` 用 `maxWidth >= 600.dp`。项目已有权威分档 `AppFormFactor.kt:43-69`（Compact <600 / Wide 600–839 / WideCompact 矮窗 / Tablet ≥840），且设置页审查（应改 1）已经得出“Medium 档（典型折叠展开 773dp）并排两栏放不下，应回落单列限宽”的结论。这两页没有接 `LocalAppFormFactorMetrics`，直接把 600dp 以上都当双列：

- 实测 700×970dp（中等窗，素材 08/16）：两页都切成 **≈302dp 两条栏**（`(700−32×2−32)/2`）。引导页插画缩到 ≈209dp，页面上下各留 ≈600px 空白；初始设置的“跳过”落在屏幕中间，Hero 与表单各自垂直居中、基线不齐；
- 实测 1280×800dp 平板（素材 15）：两列各 ≈592dp，Hero/表单被横向拉满，内容垂直居中留下 ≈40% 顶部空白，`跳过` 落在 x≈1190/2560 的屏幕中间。

**改法**：统一读 `LocalAppFormFactorMetrics.current`，双列只在 **Tablet（≥840×≥600）** 或 **WideCompact（矮窗必须横向逃逸）** 成立；Wide（600–839）与 Portrait 回落单列 + `widthIn(max = 560–640.dp)` 居中（与设置页 640 限宽同口径）。同时把“跳过”放进跨窗口的顶栏（见应改 3），不要再挂在左栏内部。

![引导 · 700dp 中等窗被切成 302dp 双列](审查素材-引导与初始设置M3E/08-引导-中等窗700dp-深色.png)

![初始设置 · 700dp 中等窗](审查素材-引导与初始设置M3E/16-初始设置-中等窗700dp-深色.png)

---

**应改 2 · 横屏双列“一屏放尽”不成立：初始设置主 CTA 被切在屏外。**

代码注释（`InitialSetupM3Screen.kt:73-74`）承诺“≥600dp 双列……一屏放尽”，但实测 970×443dp（素材 14）：右栏“日期行 + 2 个滑杆 + 可选说明 + CTA”总高超过可用高度，`完成` 不在 `uiautomator` 可见节点里，截图只露出红色按钮的顶部一条；左栏 Hero 上方与下方大片空白，两栏还各自独立滚动。**主行动不可见**是首启流程不可接受的——用户不知道下一步在哪。

**改法**：`compactHeight` 档单独处理（`AppFormFactor.WideCompact`）：压缩行高/间距（可用项目既有 `isCompactHeight` 度量），把主 CTA 从滚动内容里提出来，放 `Scaffold(bottomBar = ...)` 固定在底部（宽度对齐右栏或整窗限宽），表单区只滚动；或改回单列滚动（Hero 压缩成一行摘要）。验收标准：443dp 高下首帧就能看到完整“完成”按钮。

![初始设置 · 横屏 CTA 被切在屏外](审查素材-引导与初始设置M3E/14-初始设置-横屏双列-浅色.png)

---

**应改 3 · 平板/中窗构图：跳过按钮落在屏幕中间，内容垂直居中留大片空白。**

初始设置把 `SetupHeader`（含跳过）放在左栏内部（`InitialSetupM3Screen.kt:124-137, 214-240`），于是双列时“跳过”落在**左栏右端 = 屏幕中部**（素材 15/16）；引导页的顶层 Row（`OnboardingM3Screen.kt:147-175`）横跨整窗，`跳过` 正确落在窗口右上角，两页行为不一致。平板内容又是 `verticalAlignment = CenterVertically`（`:122`），在 800dp 高里垂直居中，顶部约 40% 空白，Hero 与表单没有共享基线。

**改法**：两页共用同一个“流程脚手架”：透明 `TopAppBar`（导航图标 = 返回，actions = 跳过）横跨整窗、`padding(start = cutout)`；内容区顶部对齐（不要整列垂直居中），Hero 与表单各自 `widthIn(max = 560–640.dp)`，双列时两列 `Arrangement.spacedBy(32.dp)` 且顶部同基线。这样 `跳过` 永远在 M3 顶栏 actions 的位置，不再随列宽漂移。

![初始设置 · 平板跳过按钮落在屏幕中间](审查素材-引导与初始设置M3E/15-初始设置-平板1280-浅色.png)

---

**应改 4 · 页码指示器非当前点对比 1.46:1 / 1.99:1，低于 3:1。**

`OnboardingM3Screen.kt:360-379`：非当前点用 `outlineVariant`（浅 `#D3C3C2` / 深 `#514443`），当前点用 `primary`。脚本复算（第 6 节）：`outlineVariant` / `surface` = **1.46:1（浅）/ 1.99:1（深）**，远低于非文本 UI 的 3:1；素材 01/07 里浅色下四个点几乎看不见。当前状态还靠宽度（8dp vs 28dp）表达，这是好的非颜色通道，但“共有 4 页”这一信息本身在视觉上丢失。

**改法**：非当前点改用 `outline`（3.85:1 / 5.83:1）或 `onSurfaceVariant`（8.00:1 / 10.89:1）并按需降到 12dp；保留当前点的宽度形变。不要用 `primary` 满不透明度去压所有点——页码是辅助信息，不该抢 CTA 的层级。

---

**应改 5 · 深色主题插画的“中性环”变成纯黑圈，明暗两套观感不一致。**

`OnboardingIllustrations.kt:122` 把 `neutral` 设为 `surfaceContainerLowest`，`:156` 用它画花心外环（预测页 `:209` 的旋钮内点同源）。浅色下 `surfaceContainerLowest = #FFFFFF`，压在产品粉花瓣 `#FFB3B3` 上 = 1.7:1，是柔和白环；深色下 `#140C0C`，同样压在 `#FFB3B3` 上 = **11.36:1**，读成一只“黑眼圈/黑环”（素材 02）。同一份品牌插画在明暗两套里语义不一致，深色下还抢了花心的焦点。

**改法**：把插画中性色提成主题角色（如 `IllustrationNeutralLight = #FFFFFF` / `IllustrationNeutralDark = surfaceContainerHighest` 或 `onPrimaryContainer` 的浅色调），或在深色下用 `surfaceBright` 一类中间调；两套都过一遍“环 vs 花瓣”对比（建议 3–6:1，既可见又不刺眼）。同时检查预测页旋钮内点（`OnboardingIllustrations.kt:208-209`）与提醒页波纹（`:337-353`）的深色表现。

---

**应改 6 · 语义收口：标题无 heading、滑杆标签未关联、页码无播报、Hero 读屏碎片化。**

- **标题**：引导页标题（`OnboardingM3Screen.kt:246-250, 283-288`）与初始设置页标题（`InitialSetupM3Screen.kt:228-232`）都是普通 `Text`，读屏无法按标题跳转；补 `Modifier.semantics { heading() }`（参考 `M3SettingsSection` 组头已有做法，`M3SettingsComponents.kt:380-383`）。
- **滑杆**：`M3SliderRow`（`M3SettingsComponents.kt:602-663`）把“平均周期长度 / 28 天”做成两个独立节点，`Slider` 本身没有标签关联，TalkBack 只会念“28，可调整”，用户不知道在调什么；且 21–35 / 3–7 的区间不可见（与设置页审查可改 6 同源）。建议给滑杆行 `semantics(mergeDescendants = true)` + `contentDescription = "$label，$valueText"`，端点在 supporting 文案里写明（如“21–35 天”）。
- **页码**：`OnboardingM3Screen.kt:356-379` 的指示器是纯 `Box`，无 `contentDescription`/`stateDescription`；确认并补“第 X 页，共 4 页”（只在页码变化时播报，避免每帧打断）。`HorizontalPager` 的集合语义在不同版本上表现不一致，不能默认它已经播报。
- **Hero**：`PredictionSummary`（`InitialSetupM3Screen.kt:246-313`）的 kicker / 日期 / 注脚是 3 个独立节点，读屏要停 3 次且“12月23日”与“距下次经期还有 29 天”被拆开；用 `semantics(mergeDescendants = true) { contentDescription = "实时预测：12月23日，距下次经期 29 天，经期约 5 天" }` 合成一个可理解单元（与设置页概览卡必改 5 同一做法）。

> 本次未做 TalkBack 逐节点验收（见第 9 节），上述为代码层审查结论；落地后建议按“引导标题可跳转 / 滑杆念出名称 / 页码播报 / Hero 一次读完”四条实机复核。

---

**应改 7 · 动效没有走主题的 M3E `MotionScheme`，装饰动画永不停止也不响应“减少动态”。**

`Theme.kt:148-153` 已经配置 `MotionScheme.expressive()`，首页/日历/历史/统计都在用 `MaterialTheme.motionScheme`（如 `HistoryExpressiveScreen.kt:276, 394, 673`；`HomeExpressiveScreen.kt:687-689`），但这两页完全没有引用：

- 引导页：`tween(24000, LinearEasing)`（`OnboardingM3Screen.kt:122-128`）、`animateDpAsState` 默认弹簧（`:362`）、`AnimatedContent` 手写 `tween(180)/tween(120)`（`:394`）；
- 初始设置：没有任何显式动效（这本身没问题，但也没有用到主题的 spatial/effects spec）。

此外，第 2–4 页的循环动画（轨道旋转 24s、心电描线 2.8s、铃铛波纹 2.6s：`OnboardingIllustrations.kt:169-228, 284-296, 336-353`）在**所有时间**持续运行（第 1 页 Bloom 是静态的），没有“非当前页暂停”，也没有接项目已有的 `rememberReducedMotion()`（`ui/components/ReducedMotion.kt:31-40`，首页的常驻光晕已经在用）——这是全应用唯一一处**无限循环插画动画没有做减弱动效兜底**的地方。M3E 的动效应解释状态与层级，而不是持续的环境噪声；无障碍设置下更应停。

**改法**：① 页码形变用 `MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()`，CTA 文案切换用 `defaultEffectsSpec<Float>()`；② 用 `pagerState.settledPage` 限定只给当前页传 `timeSec`（或当前页才启动 `rememberInfiniteTransition`），非当前页传固定值；③ 接 `rememberReducedMotion()`（`ui/components/ReducedMotion.kt:31-40`），为 true 时渲染静态插画、禁用循环动画——不要只把动画调快。第 ③ 条对光敏/前庭敏感用户是硬要求。

---

**应改 8 · 令牌纪律与死代码：`AppType`/`AppSpacing` 未接、CTA 字号就地覆盖、VM 死状态、文案死角。**

| 位置 | 问题 | 改法 |
|---|---|---|
| `OnboardingM3Screen.kt:399-402`、`InitialSetupM3Screen.kt:395-401` | CTA 文字 `titleMedium.copy(fontWeight = SemiBold, fontSize = 16.sp)`——`titleMedium` 本身就是 SemiBold/16sp（`Type.kt:81-87`），这层 `copy` 是冗余的就地覆盖，违背 `AppType` 的单一来源规则 | 直接用 `MaterialTheme.typography.titleMedium` 或在 `AppType` 加 `flowCta()`；两页都删掉 `copy(fontSize = …)` |
| `InitialSetupM3Screen.kt` 全文（11 处 `MaterialTheme.typography.*`） | 引导/初始设置是目前**仅有的两页未接 `AppType`**；Hero 的 `headlineLarge/Small` 还按 `compact` 三元分档就地写 | 补 `AppType.onboardingTitle/onboardingBody/setupHeroKicker/setupHeroValue(compact)` 等屏幕角色 |
| `OnboardingM3Screen.kt:150,152,263,352`、`InitialSetupM3Screen.kt:120,163,259,366,392` | 间距字面量 24/20/32/8/4；`AppSpacing`（`Spacing.kt:7-17`）全仓只有 1 处使用 | 两页统一 `AppSpacing` token（与 8dp 体系一致） |
| `OnboardingViewModel.kt:18-22,49-65,79-81` | `currentPage/nextPage()/previousPage()/onPageChanged()/isLastPage()` 全部是死状态（屏幕完全用 `pagerState`）；`resetState()` 反而制造了必改 2 的同类隐患 | 删除死方法；只保留 `onComplete`/`reset`（或直接用 `OnboardingManager`） |
| `PeriodVibeNavHost.kt:396-407` + `OnboardingViewModel.kt:67-72` | 完成/跳过路径会调用两次 `markOnboardingCompleted()`（屏幕 `onGetStarted` 一次、VM `onComplete` 一次） | 只保留一处（建议 NavHost 的 `onGetStarted`，VM 不写库） |
| `InitialSetupM3Screen.kt:66-68` | 注释说“两枚 M3 步进器（−/+ 系统按钮）”，实现却是 `M3SliderRow` 离散滑杆（`:342-360`）——注释与代码相反，会误导下一次改动 | 改成“两枚 M3 离散滑杆（Slider）”并说明为何不用 stepper（M3 无 stepper 组件） |
| `strings.xml:539,550,547,553,555-556` | `setup_no_date_hint` / `setup_hero_note_idle` / `setup_ring_unit` / `setup_sheet_title` / `setup_month_prev/next` 全部**只有定义没有引用**（grep 仅命中资源文件）。其中“不确定也没关系，可以先跳过”正是空态 Hero 最需要的一句安抚文案 | 要么用起来（如空态 Hero 下方 / 日期未选时），要么删除，避免下一轮继续复制死文案 |
| `InitialSetupM3Screen.kt:77-78,345,354` + `InitialSetupData.kt:11-13` | `DEFAULT_CYCLE=28` / `DEFAULT_PERIOD=5` 与滑杆 `range=21..35 / 3..7`、`isValid()` 的区间各写一份 | 抽 `SetupLimits`（默认值 + 区间）单一来源，ViewModel/Screen/校验共用 |
| `InitialSetupM3Screen.kt:80` | `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` 但本文件未使用任何 expressive API（`MaterialExpressiveTheme` 在 Theme.kt） | 删掉多余 opt-in，避免误以为依赖实验 API |
| `OnboardingM3Screen.kt:34,45` | `RoundedCornerShape`、`Surface` 未使用（grep 仅 import 命中） | 清理 import（lint 级别，但两页是“样板页”，应干净） |

---

### 可改

**可改 1 · 空态 Hero 是全页最响的元素，却点不动。** `PredictionSummary` 在 `startDate == null` 时显示大字“选择日期后显示”（`InitialSetupM3Screen.kt:265-281`），但 `Surface` 没有 `onClick`，而真正的输入在下方一行。建议：给 Hero 加点击 → 直接打开日期选择器；或把日期行提到 Hero 上方；或把空态文案改成“选择下方日期后显示”并配一个行内 `TextButton`。这也会顺带用上死字符串 `setup_hero_note_idle`。

**可改 2 · Hero 的日期状态缺三档。** ① `daysUntil == 0` 时 `setup_hero_note_days` 输出“距下次经期还有 0 天”（`InitialSetupM3Screen.kt:297-302`），应为“预计今天开始”；② `daysUntil < 0` 时直接回落到泛化说明（`:303-305`），用户看到的是一个已经过去的日期却仍标“实时预测”，应显示“预测日期已过，请更新最近一次经期”；③ 用户没碰滑杆时 Hero 的“经期约 5 天”来自默认值（`:109-110` 的本地默认），建议标为“默认”或只在用户调整后显示。

**可改 3 · 可选说明重复且位置含糊。** 日期行已写“（可选）”（`strings.xml:538`），表单下方又写“可选 · 不调整将保持自动计算……”（`strings.xml:542`，`InitialSetupM3Screen.kt:362-367`）。同一句“可选”出现两次，而且脚注在两张滑杆卡之后，用户不确定它管哪一项。建议把说明提为两张滑杆的 section supporting text（`M3SettingsSection(title = ...)` 或卡片上方一行），明确“两项都不调 = 按历史自动计算”。

**可改 4 · “清除”入口重复且造成布局跳动。** 表单下方 `清除`（`InitialSetupM3Screen.kt:368-383`）与日期对话框里的 `清除`（`:433-444`）是同一动作；表单下的按钮只在有日期时出现，出现/消失会把“完成”整体往下推。建议只保留对话框内一处，或常驻但禁用态，避免首屏跳动。

**可改 5 · 日期对话框缺上下文标题。** 现在用 M3 默认“选择日期 / 选定的日期”（素材 17），而资源里已有 `setup_sheet_title = 上次经期开始`（`strings.xml:553`）没被使用。给 `DatePicker` 传 `title = { Text(stringResource(R.string.setup_sheet_title)) }`，用户不会在系统日历里忘记自己在选什么。

**可改 6 · CTA 固定 56dp 高度只剩几像素余量。** `OnboardingM3Screen.kt:387-390` 与 `InitialSetupM3Screen.kt:390-393` 都写死 `height(56.dp)`；2.0× 字号实测按钮高 137px（56.2dp）、文字框 97px（≈40dp），上下各约 20px（≈8dp）余量（素材 12/13），当前不裁切，但 Android 允许的字体缩放上限与 OEM 自定义更大时会顶到边缘。改成 `heightIn(min = 56.dp)` + 默认 `contentPadding` 即可，视觉不变、抗缩放更强。

**可改 7 · 主 CTA 在长屏上“浮”在半空。** 竖屏 970dp 高时，“完成”下方还有 ≈130dp 空白（素材 09/11），因为 CTA 只是滚动内容的最后一项。首启流程的主行动更适合固定在底部操作区（`Scaffold(bottomBar)`）或让内容在剩余空间里居中；至少与“跳过”的顶部位置形成上下呼应的固定结构，而不是随内容高度漂移。

**可改 8 · 预览与 RTL/英文覆盖不足。** `OnboardingM3Preview`（`OnboardingM3Screen.kt:417-426`）只预览 2 页；`InitialSetupM3Preview`（`InitialSetupM3Screen.kt:450-465`）只预览 Header + Hero，没有表单/CTA/日期对话框。建议补：空态/已填态、深色、`fontScale = 2f`、RTL、英文（`values-en` 的引导描述约 130 字符，横屏 + 2× 字号下是非滚动固定布局的高风险组合，见第 9 节）。另外 `M3SettingRow` 的 chevron 是 `Icons.Rounded.ChevronRight`（`M3SettingsComponents.kt:524`）不会随 RTL 镜像，建议换 `AutoMirrored` 版本（引导页返回箭头已经用了 `Icons.AutoMirrored.Rounded.ArrowBack`，`OnboardingM3Screen.kt:158`，做法正确）。

---

## 6. 对比度实测（脚本复算，WCAG 2.1 相对亮度）

**文字/容器组合（全部达标）**：

| 组合 | 浅色 | 深色 | 阈值 | 判定 |
|---|---|---|---|---|
| `onSurface` / `surface`（页标题、正文） | 14.75 | 14.38 | 4.5 | ✅ |
| `onSurfaceVariant` / `surface`（副标题、说明、跳过） | 8.00 | 10.89 | 4.5 | ✅ |
| `onSurfaceVariant` / `surfaceContainerLow`（表单行说明） | 9.05 | 9.66 | 4.5 | ✅ |
| `onPrimaryContainer` / `primaryContainer`（Hero 日期与注脚） | 13.28 | 7.23 | 4.5 | ✅ |
| `onPrimary` / `primary`（CTA 文字） | 6.49 | 7.72 | 4.5 | ✅ |
| `primary` / `surface`（当前页码、返回图标） | 5.58 | 10.89 | 3.0（图形） | ✅ |
| `outlineVariant` / `surface`（**非当前页码点**） | **1.46** | **1.99** | 3.0（图形） | ❌ 应改 4 |
| `onSurfaceVariant` / `surfaceContainerHighest`（滑杆行值） | 6.13 | 6.77 | 4.5 | ✅ |

**插画（非文本，品牌观感）**：

| 组合 | 浅色 | 深色 | 判定 |
|---|---|---|---|
| 花心“中性环” vs 花瓣（`surfaceContainerLowest` vs `inversePrimary`→`primary`） | 1.70（柔和白环） | **11.36（黑圈）** | ❌ 应改 5（明暗语义不一致） |
| 花瓣品牌色 vs 页面底色 | 有明确分离 | 有明确分离 | ✅ |
| 轨道点（`outlineVariant`） | 1.46 | 1.99 | ✅（纯装饰，不承载信息） |

结论：**颜色角色的使用是这两页做得最好的部分**——所有文字/容器对全部达标且余量充足，深色也没有翻车；唯一的问题是“状态色”（非当前页码）与插画中性色在深色下的取色，属于实现层而不是色板层。

---

## 7. 自审评分（0 = 缺失/错误，1 = 部分正确需打磨，2 = 可发布）

| 类别 | 分 | 依据 |
|---|---|---|
| 任务清晰 | **2** | 引导页“这是什么 → 下一步/开始使用”、初始设置“填日期/调区间 → 完成”两条主路径直白；跳过/返回位置符合预期（除系统返回，见必改 1） |
| 信息层级 | **1** | 引导页插画→标题→说明→CTA 层级正确；初始设置 Hero 作为唯一焦点也正确。扣分：空态 Hero 抢眼却不可点（可改 1）、Wide/Medium 双列把人拉散（应改 1/3）、CTA 浮空（可改 7） |
| 组件语义 | **1** | Pager/Button/TextButton/IconButton/DatePicker/Slider/List item 选型全对；扣分：系统返回未接流程（必改 1）、日期“确定”可点无动作（必改 3）、Hero 空态无动作（可改 1） |
| 令牌纪律 | **1** | 颜色 100% 角色、形状族清楚；扣分：`AppType`/`AppSpacing` 未接、CTA 就地 `copy(fontSize)`、断点/尺寸/时长大量字面量、VM 死状态与死字符串（应改 8） |
| 自适应行为 | **1** | 双列/矮窗/平板都有分支，2× 字号不裁切；扣分：600dp 断点把 Medium 切成 302dp 窄栏（应改 1）、横屏主 CTA 不可见（应改 2）、平板“跳过”在屏幕中间（应改 3） |
| 状态与反馈 | **1** | 空态/已填态/跳过分流都有；扣分：**缺提交中/失败态**（必改 4）、配置变化丢输入（必改 2）、未来日期/死确认（必改 3）、Hero 缺“今天/已过期”状态（可改 2） |
| 无障碍 | **1** | 目标尺寸、角色、装饰图标 `contentDescription = null`、2× 字号不裁切、明暗对比达标；扣分：非当前页码 1.46:1（应改 4）、标题无 heading、滑杆标签未关联、页码无播报、Hero 读屏碎片（应改 6） |
| 表达克制 | **1** | 引导页 3 个落点、初始设置 1 个 Hero，总体克制；扣分：插画循环动画永不停止/不响应减少动态（应改 7）、深色黑圈破坏观感（应改 5） |
| **合计** | **9 / 16** | 无 0 分项；但**组件语义 / 状态与反馈 / 无障碍三项均为 1** → 按本审查规则**不可放行**，需修完 4 项必改后复审 |

判定说明：与设置页审查同一口径——三项关键类别任一项为 0 直接不通过；本次三项都是 1，且问题集中在“状态/语义收口 + 断点选择”，不需要推翻既有视觉方向。

---

## 8. 建议的一轮改动清单（按性价比排序）

| 顺序 | 改动 | 涉及 | 工作量 |
|---|---|---|---|
| 1 | 引导页补 `BackHandler`，系统返回回到上一页（必改 1） | `OnboardingM3Screen.kt` | 极小 |
| 2 | 去掉配置变化时的 `resetState()`，滑杆草稿改 `rememberSaveable`（必改 2） | `InitialSetupM3Screen.kt`、`OnboardingM3Screen.kt` | 小 |
| 3 | 日期选择器：确认按钮 `enabled` + `selectableDates` 禁止未来 + VM 防御校验（必改 3） | `InitialSetupM3Screen.kt`、`InitialSetupViewModel.kt` | 小 |
| 4 | 初始设置提交中/失败态（`isSaving` + 错误重试，复用 M3 组件）（必改 4） | `InitialSetupViewModel.kt`、`InitialSetupM3Screen.kt`、strings | 小 |
| 5 | 页码非当前点换 `outline`；深色插画中性环提角色（应改 4/5） | `OnboardingM3Screen.kt`、`OnboardingIllustrations.kt`、`Color.kt` | 小 |
| 6 | 语义收口：标题 `heading()`、滑杆标签关联、页码播报、Hero 合并节点（应改 6） | 两页 + `M3SettingsComponents.kt` | 小 |
| 7 | 断点改读 `LocalAppFormFactorMetrics`：双列只在 Tablet/WideCompact；Medium 单列限宽（应改 1） | 两页、`AppFormFactor.kt` | 中 |
| 8 | 横屏 CTA 固定底部 + 平板上/中窗顶栏化“跳过”、顶部对齐与限宽（应改 2/3） | 两页 | 中 |
| 9 | 动效接 `MotionScheme`、插画只驱动当前页、响应减少动态（应改 7） | 两页、`OnboardingIllustrations.kt` | 中 |
| 10 | 令牌收口：`AppType`/`AppSpacing`、删死 VM/死字符串/死 import、注释纠错（应改 8） | 两页、`AppType.kt`、`OnboardingViewModel.kt`、strings | 中 |

验收：改完执行 `./gradlew :app:compileDebugKotlin --console=plain`；第 1、3、4 项涉及状态/导航，补 `:app:testDebugUnitTest`（如已有 ViewModel 测试）；第 7/8 项在模拟器重新出竖屏 / 横屏 / 700dp / 平板四档截图，确认主 CTA 首帧可见、跳过位置一致、无窄栏。

---

## 9. 未纳入本次审查 / 待确认

1. **TalkBack / Switch Access 逐节点验收未做**：本次是代码静态审查 + 截图核对；应改 6 落地后需实机复核：引导标题可按标题跳转、页码变化播报“第 X 页，共 4 页”、滑杆念出“平均周期长度，28 天”、Hero 一次读完不拆句。
2. **英文 / 大字号 / 横屏组合未实测**：`values-en` 的引导描述约 130 字符，引导页是**非滚动固定布局**；横屏 443dp 高 + 2.0× 字号时标题与描述可能挤出 Pager 区域（Compose 会裁剪，没有滚动兜底）。建议把英文 + 2.0× + 横屏列为下一轮必测组合，必要时给 Pager 页加 `verticalScroll` 或 `maxLines` + 自适应字号。
3. **预测性返回动画**：必改 1 用 `BackHandler` 修复行为后，返回手势的“预览上一页”动画是否成立需在 Android 14+ 实机确认（Nav3 `onBack` 与 Pager 的组合不在本次运行时验证范围）。
4. **“跳过”的业务语义**：引导页“跳过”当前标记 onboarding 完成并进入初始设置（不是直接进首页）；初始设置“跳过”把 `autoCalculateCycle` 置 true 后完成。前者符合“先设置再使用”的产品逻辑，后者用户不一定知道“跳过 = 自动计算”。请产品确认是否需要一句 supporting（“将根据历史自动计算周期”）。
5. **700dp / 平板是通过 `wm size` 覆盖模拟的**：折叠屏的真实折痕/悬停姿态、多窗口分屏未覆盖；断点修复后建议在真实折叠设备上复核 `Wide` 档的单列限宽。
6. **算法正确性**：本次只看 UI 呈现；“预测日期是否应允许未来日期”已按“上次经期开始不可能在未来”的常识判定为必改 3，若产品有特殊场景（如补记行经）需另行设计输入类型。

---

## 附：审查素材

全部截图位于 `docs/审查素材-引导与初始设置M3E/`（17 张，手机档 1080×2364 @390dpi / 横屏 2364×1080 / 中等窗 1706×2364 / 平板 2560×1600 @320dpi）：

| 编号 | 文件 | 说明 |
|---|---|---|
| 01 | `01-引导-竖屏-浅色.png` | 引导页基线（浅色，第 1 页） |
| 02 | `02-引导-竖屏-深色.png` | 引导页基线（深色，第 1 页；黑圈问题） |
| 03 | `03-引导-第二页-深色.png` | 第 2 页（系统返回在此退出 App） |
| 04 | `04-引导-末页-深色.png` | 第 4 页（“开始使用”） |
| 05 | `05-引导-字号2x-浅色.png` | 2.0× 字号（标题/描述/CTA 未裁切） |
| 06 | `06-引导-横屏双列-浅色.png` | 横屏 WideCompact 双列 |
| 07 | `07-引导-平板1280-浅色.png` | 平板双列（“跳过”在窗口右上，正确） |
| 08 | `08-引导-中等窗700dp-深色.png` | 700dp 被切成 302dp 双列（应改 1） |
| 09 | `09-初始设置-竖屏-深色.png` | 初始设置空态（深色） |
| 10 | `10-初始设置-已选日期-深色.png` | 选未来日期后的“实时预测”（必改 3） |
| 11 | `11-初始设置-竖屏-浅色.png` | 初始设置空态（浅色） |
| 12 | `12-初始设置-字号2x-浅色.png` | 2.0× 字号顶部 |
| 13 | `13-初始设置-字号2x-底部CTA-浅色.png` | 2.0× 字号底部 CTA（刚好不裁切） |
| 14 | `14-初始设置-横屏双列-浅色.png` | 横屏 CTA 被切在屏外（应改 2） |
| 15 | `15-初始设置-平板1280-浅色.png` | 平板双列：“跳过”在屏幕中间、顶部大片空白（应改 3） |
| 16 | `16-初始设置-中等窗700dp-深色.png` | 700dp 双列窄栏 + 跳过居中（应改 1/3） |
| 17 | `17-日期选择器-深色.png` | 空选择时“确定”可点但无动作（必改 3） |

---

## 10. 实施状态（2026-11-24 落地记录）

### 10.1 必改项对照（4/4 已落地）

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 必改 1 | 引导页系统返回直接退出 | ✅ | `OnboardingM3Screen.kt` 新增 `BackHandler(enabled = pagerState.currentPage > 0, onBack = goPrevious)`，页内箭头与系统返回共用同一个 `goPrevious()`；第 1 页不拦截、交系统退出。**实机复核**：第 2 页按返回 → 回到第 1 页，App 未退出 |
| 必改 2 | 配置变化清空已填内容 | ✅ | 删除两页的 `LaunchedEffect(Unit) { resetState() }`；滑杆草稿改 `rememberSaveable { mutableIntStateOf(...) }`；删掉 `InitialSetupViewModel.resetState()` / `OnboardingViewModel` 死状态。**实机复核**：选好日期后横竖屏切换、`wm size` 改窗口、字号 2× 均保留已选日期与滑杆值（`fix-05`/`fix-06`） |
| 必改 3 | 日期“确定”死按钮 / 未来日期可选 | ✅ | `rememberDatePickerState(selectableDates = …)` 限制 `utcTimeMillis <= 今天` 且年份 ≤ 今年；`confirmButton.enabled = state.selectedDateMillis != null`；`InitialSetupViewModel.updateLastPeriodStartDate` 增加 `date <= LocalDate.now()` 防御校验；对话框标题改用 `setup_sheet_title`（“上次经期开始”）。**实机复核**：明天（11/25）节点 `enabled=false`；空选择时“确定”父节点 `enabled=false`；选今天后确定才可用 |
| 必改 4 | 提交无进行中/失败态 | ✅ | `InitialSetupViewModel` 新增 `isSaving` / `error` StateFlow，写库与跳过都走 `runCatching`，重复提交有 `if (_isSaving.value) return`；CTA 禁用 + 20dp `CircularProgressIndicator`，失败在 CTA 上方显示 `setup_save_failed`（`liveRegion = Polite`），“再点完成”即重试。**编译/安装通过**；失败注入未实测（见 10.5） |

### 10.2 应改项对照（8/8 已落地）

| 编号 | 项目 | 状态 | 落地方式 |
|---|---|---|---|
| 应改 1 | 600dp 裸断点、Medium 窄栏 | ✅ | 两页改读 `LocalAppFormFactorMetrics`：`twoColumn = isTabletForm \|\| isCompactHeight`；Wide（600–839）与竖屏走单列，内容 `widthIn(max = 560.dp)` 居中（引导页单列分支同样限宽）。**实机复核**：700×970dp 两页均为单列（`fix-03`/`fix-04`），横屏/平板仍双列 |
| 应改 2 | 横屏主 CTA 被切在屏外 | ✅ | 矮窗（`isCompactHeight`）双列时 CTA 从滚动列中提出，放到 `Column` 底部固定区 `SetupCtaBar`（`widthIn(max = 480.dp)`、`heightIn(min = 56.dp)`）；普通宽屏/平板仍留在表单列末尾。**实机复核**：970×443dp 下“完成”首帧可见（`fix-05`、`fix-06`） |
| 应改 3 | 平板“跳过”落在屏幕中间、内容垂直居中 | ✅ | 新增跨窗口 `SetupTopActions`（`Row.fillMaxWidth()` + 尾部 TextButton），从 `SetupHeader` 内移出；双列 `Alignment.Top` 顶部对齐，两列内容各限宽 560dp。**实机复核**：平板跳过在窗口右上（`fix-07`），标题/表单顶部同基线 |
| 应改 4 | 页码非当前点对比 1.46/1.99:1 | ✅ | 非当前点改 `colorScheme.outline`（3.85:1 浅 / 5.83:1 深，≥3:1），当前点仍 `primary` + 宽度形变；整行补“第 X 页，共 Y 页”语义播报。**实机复核**：uiautomator 出现 `desc:第 1 页，共 4 页`；`fix-01` 中圆点可读 |
| 应改 5 | 深色插画中性环变纯黑圈 | ✅ | `ExtendedColors` 新增 `illustrationNeutral`（浅 `#FFFFFF` / 深 `#514443` tone 30），`OnboardingIllustrations` 不再用 `surfaceContainerLowest`。**实机复核**：深色花心由 11.36:1 黑圈变为中性灰环（`fix-01`） |
| 应改 6 | 无障碍语义碎片化 | ✅ | 两页标题补 `heading()`；`M3SliderRow` 的 `Slider` 补 `contentDescription = label`（设置页同享）；日期滑杆行显示“21–35 天 / 3–7 天”；页码行补 `contentDescription`；Hero 卡 `semantics(mergeDescendants = true)` 合为一个节点。**实机复核**：滑杆节点 `desc:平均周期长度`、页码节点可读；TalkBack 逐节点验收见 10.5 |
| 应改 7 | 动效未走 MotionScheme / 不响应减少动态 | ✅（部分） | 页码形变改 `MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()`，CTA 文案淡入淡出改 `defaultEffectsSpec<Float>()`；引导页时钟在 `rememberReducedMotion()` 为 true 时传 `0f`（静态插画）。**未做**“仅当前页驱动动画”（见 10.3）。**编译/安装通过** |
| 应改 8 | 令牌纪律与死代码 | ✅（大部分） | `AppType` 新增首启流程角色（onboardingTitle/Body、flowCta、setupHero* 等），两页接令牌；CTA 删掉冗余 `copy(fontSize)`；`OnboardingViewModel` 死状态删除；完成标记只写一次：`OnboardingViewModel` 只发完成事件、NavHost 统一调 `MainViewModel.markOnboardingCompleted()`（同时更新 `showOnboarding` 流），不再屏幕/VM 各写一遍；`SetupLimits` 统一默认值/区间（屏幕/VM/校验共用）；改用 `setup_no_date_hint`、`setup_sheet_title` 并删除 4 条死字符串；修正“步进器”过期注释；删掉多余 expressive opt-in 与未用 import；CTA 改 `heightIn(min = 56.dp)`。**未做**全量 `AppSpacing` 替换（见 10.3） |

### 10.3 与审查建议不同的取舍 / 未落地

1. **可改 8 项未纳入本轮**（空态 Hero 可点击、Hero“今天/已过期”文案、可选说明位置、“清除”去重、长屏 CTA 定位、预览/RTL 覆盖等）。其中**可改 5（日期对话框标题）已随死字符串清理顺带落地**（改用 `setup_sheet_title`）。
2. **“仅当前页驱动插画动画”未做**：如果按 `currentPage` 立即冻结非当前页，翻页过程中正在滑出的那一页会从动画中段跳回 `0`，视觉上会“顿一下”。本轮只做 `rememberReducedMotion()` 门控（系统“移除动画”下静态），保留翻页期间动画连续；若后续要做，建议按 `settledPage` + 每页独立相位实现并在真机逐帧核对。
3. **`AppSpacing` 未全面替换**：两页仍有 24/20/32/8/4 等间距字面量。`AppSpacing` 全仓目前只有 1 处使用，单独把两页切过去会形成“第三套口径”；建议与全站间距迁移一起做，本轮只完成 `AppType` 与常量单一来源（`SetupLimits`）。
4. **两页的跨窗口顶栏只做了“跳过/返回”动作行**，没有引入完整 `TopAppBar`：引导页与初始设置原布局已经是自定义顶行，本轮把初始设置的动作行从栏内提到跨窗口，视觉与引导页一致；若后续要滚动隐藏/折叠行为，再统一抽 `FlowTopBar`。
5. **日期对话框标题**用 `DatePicker(title = …)` 自定义，未使用 `DatePickerDefaults.DatePickerTitle`：当前只求上下文文案，样式沿用默认 `titleLarge`；如需与 M3 默认头部完全一致的间距/字号，再换官方 slot。

### 10.4 改造后复核（模拟器实拍）

| 文件 | 复核点 |
|---|---|
| `fix-01-引导-深色-中性环与页码对比修复.png` | 深色花心中性环不再纯黑；非当前页码点可读（outline） |
| `fix-02-引导-横屏双列.png` | 970×443dp 双列，页码/CTA 正常 |
| `fix-03-引导-700dp单列限宽.png` | 700×970dp 回落单列 560dp 限宽（不再 302dp 窄栏） |
| `fix-04-初始设置-700dp单列限宽.png` | 700×970dp 单列；空态 Hero 使用“不确定也没关系…”；滑杆区间 21–35/3–7 可见 |
| `fix-05-初始设置-横屏CTA固定可见.png` | 443dp 高下“完成”固定在底部、首帧可见；已选日期保留 |
| `fix-06-初始设置-横屏2x字号.png` | 横屏 + 2.0× 字号：无崩溃、日期保留、CTA 仍可见 |
| `fix-07-初始设置-平板顶栏跳过与顶部对齐.png` | 1280×800dp：“跳过”在窗口右上；两列顶部对齐、各限宽 560dp |

### 10.5 仍需人工验收（代码/模拟器无法替代）

1. **TalkBack**：引导标题可按标题跳转；页码变化播报“第 X 页，共 4 页”（已确认节点存在，未听 TTS）；滑杆念出名称 + 值；Hero 一次读完不拆句。
2. **减少动态**：系统“移除动画”下引导插画应静态、CTA 文案切换不应有长动画；本轮只做代码门控，未逐帧确认。
3. **保存失败路径**：注入 Room/IO 异常（或临时让 `saveInitialSetupUseCase` 抛错），确认错误文案 + 重试可恢复，且不会重复创建初始周期。
4. **英文 + 2.0× + 横屏**：本轮复核为中文；`values-en` 的引导描述约 130 字符，非滚动 Pager 页仍需测一次是否裁切。
5. **真折叠设备**：700dp/平板为 `wm size` 覆盖模拟，真机折痕/悬停/多窗口下的 Wide 单列限宽需复核。


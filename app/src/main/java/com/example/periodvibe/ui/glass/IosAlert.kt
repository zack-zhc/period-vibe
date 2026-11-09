package com.example.periodvibe.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.glass.glassShadowLayer
import com.example.periodvibe.ui.glass.appGlassBase
import com.example.periodvibe.ui.glass.LocalPageHazeState

// ============================================================================
// iOS 风格警示框（全站确认/信息弹窗统一入口）——几何与文字按 Figma
// 「iOS and iPadOS 27 (Community) → Alerts」的 Alert 组件逐项实测：
//   卡面 **圆角 32dp**（设计值，不跟设备）；标题 17sp Bold 与正文 17sp/22sp **同用墨色**
//   （设计稿里只有字重差，没有二级灰）、左对齐；
//   动作行 = 等宽**药丸按钮**（高 **48dp**、整行内缩 14dp、间距 8dp、离卡底 14dp）；
//   动作分三档：首选 = 实底 systemBlue + 白字、取消 = 浅玻璃片 + 墨字、
//   破坏性 = 实底 systemRed + 白字（设计稿的"浅片红字"已由产品决定改掉，见
//   IosAlertActionButton）；字 17sp SemiBold，**按压只变色不缩放**。
//
// 「圆角的安全距离」——卡面圆角**取设计定值 32dp，不再跟随设备圆角**：
// 设备上报值在这类机型上可达 ~50dp，而卡角弧的水平跨度就是圆角本身，
// 内嵌控件只内缩 14dp → 卡角弧会横压到动作药丸的圆角上（实测两者最小间隙只剩 ~11dp，
// 再大一点两条弧就相碰）。设计稿那套 32 / 14 / 24 的构成本来就是"贴着但不相碰"的临界关系，
// 所以安全距离靠**固定值**保证，不让它随设备漂移。
//
// 暗 scrim 聚焦 + 居中**玻璃卡**（材质走全站玻璃配方 regular / clear，内缘一圈亮线）；
// 弹簧 0.86→1 缩放进、同路径缩放出（§7 空间一致：中心缩放，进出同路径）。
//
// 玻璃采样源取 LocalPageHazeState（页面滚动体；抽屉/form sheet 同一条链路），
// 页面没提供时（应用锁门这类整屏流程）落回不透明卡面——与 IosFormSheet 同一降级。
// 取消/默认动作色 = iOS systemBlue（色彩体系中的 secondary），破坏性 = error 红（只用于字色）。
// ============================================================================

/** 警示按钮语义角色：决定底与字色（对齐设计稿的 Alert 动作样式） */
enum class IosAlertRole {
    /** 取消/关闭：浅玻璃片（Plain 中性档）+ 主题墨字 */
    Cancel,

    /** 默认/首选动作：systemBlue 实底 + 白字 */
    Default,

    /** 破坏性动作：error 实底 + 白字（与首选同为实底档，靠颜色分轻重） */
    Destructive
}

/** 动作药丸（全圆） */
private val AlertPillShape = RoundedCornerShape(50)

/** 动作药丸高度：设计稿实测 48dp（常量而非方法内字面量，改动要跟设计稿同步） */
private val AlertButtonHeight = 48.dp

/**
 * 卡面圆角：设计稿定值（Alerts 组件实测 32dp）。
 * 不取 `floatingCardCornerRadius()`——设备上报值可达 ~50dp，卡角弧会压到内缩 14dp 的动作药丸上，
 * 详见文件头「圆角的安全距离」。
 */
private val AlertCornerRadius = 32.dp

/**
 * 卡片内嵌分组（清单 / 选项卡）圆角。设计稿的内嵌控件比 iOS 分组列表那一档更圆
 * （Text Field 分组实测 ~24dp，卡面 32dp、内缩 14dp）；这里取两者之间，
 * 同时贴近同心关系：卡面 32 − 内缩 14 = 18。
 */
val IosAlertInnerRadius: Dp = 16.dp

// 退场动画时长：缩放+淡出完成后才真正回调（状态移除 Dialog）
private const val AlertExitMillis = 160

/**
 * 槽内按钮的退场编排：按钮经 [exitThen] 包装 onClick（先播退场动画再回调真动作）。
 * 私有实现细节——仅在 [IosAlert] 的 actions 槽提供域内生效，槽外默认直通。
 */
private class IosAlertExitOrchestrator(
    private val requestExit: (action: () -> Unit) -> Unit
) : IosAlertActionsScope {
    override fun exitThen(action: () -> Unit) = requestExit(action)
}

/**
 * [IosAlert] 的 actions 槽作用域：槽内按钮经 [exitThen] 编排退场——先播缩放/淡出
 * 动画、动画完结才回调真动作。槽内的 [IosAlertActionButton] 已自动接上，只有
 * 自绘动作按钮才需要手动包一层。
 */
interface IosAlertActionsScope {
    /** 先播警示框退场动画（[AlertExitMillis]），完结后执行 [action] */
    fun exitThen(action: () -> Unit)
}


/**
 * iOS 风格警示框外壳。
 *
 * @param title 标题（17sp Bold，默认左对齐）
 * @param onDismissRequest 返回键/点 scrim 取消
 * @param message 正文（17sp/22sp 墨色——设计稿里正文与标题同字号、只有字重差），可空
 * @param width 卡片宽度（iOS 标准 270pt 上下，内容型弹窗可加宽）
 * @param headerIcon 标题上方的图标槽（如关于页应用图标），可空
 * @param headerAlignment 头部水平对齐：默认左对齐（参考稿 Alert 形态）；
 *   关于页那种"macOS 关于本机"式居中头传 [Alignment.CenterHorizontally]
 * @param titleContent 标题槽：非空时用它**替换**默认的 [title] 文本行——
 *   关于弹窗的应用名要 21sp 大字号（警示框标题口径是 17sp，两者不同档），
 *   其余调用方仍走 [title] 文本
 * @param content 正文之下的自定义内容槽（左对齐，自带 14dp 水平内边距，与动作行同口径），可空
 * @param subheader 标题正下方的自定义槽（标签行等）：与 [message] 二选一——
 *   头部需要"标题 + 一行附加信息"分两档排版的弹窗用它，正文型警示框继续走 [message]
 * @param actions 动作按钮槽（[IosAlertActionsScope] 作用域）：槽内用 [IosAlertActionButton]
 *   （整行内缩 14dp 由本件统一给，2 个并排用 [IosAlertActionsPair]，3 个及以上纵向自动
 *   8dp 间隔）；退场动画编排自动生效
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun IosAlert(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    width: Dp = 272.dp,
    headerIcon: (@Composable () -> Unit)? = null,
    headerAlignment: Alignment.Horizontal = Alignment.Start,
    titleContent: (@Composable () -> Unit)? = null,
    subheader: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable IosAlertActionsScope.() -> Unit)? = null
) {
    val isDark = isDarkTheme()

    // 玻璃卡面：页面采样源经 LocalPageHazeState 送进 Dialog 窗口（抽屉/form sheet 同链路），
    // 基材 = 全站单一玻璃基材（见 ui/components/GlassAppearance.kt）
    val hazeState = LocalPageHazeState.current
    val colors = MaterialTheme.colorScheme
    val glassBase = appGlassBase()
    // 卡面圆角取**设计稿定值**（32dp），不跟设备：设备值可达 ~50dp，卡角弧会与内缩 14dp
    // 的动作药丸圆角相碰（见文件头「圆角的安全距离」）
    val alertRadius = AlertCornerRadius
    val alertShape = RoundedCornerShape(alertRadius)
    // 卡面自身的填充：不透明磨砂卡（backgroundColor 全不透明时 haze 走 "source opaque" 分支，
    // 只上玻璃光学、不采样背后内容）——警示框是"浮在页面之上的一块实心玻璃卡"，
    // 底下的页面不该从卡片里透出来
    val glassStyle = remember(hazeState, colors, glassBase, alertShape) {
        glassBase then GlassStyle {
            backgroundColor(colors.surface)
            tint(colors.surface.copy(alpha = 0.14f))
            shape(alertShape)
        }
    }

    // 卡内控件的采样源 = **卡面自己**（同抽屉面板）：动作药丸是玻璃片，要采样它背后的卡面，
    // 而不是卡背后的页面——否则半透明药丸会把页面文字透上来
    val cardSourceState = remember { HazeState() }

    var visible by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { visible = true }

    // 退场先播同路径反向动画，再回调真正关闭（状态翻转移除 Dialog）；期间重复触发忽略
    fun requestExit(action: () -> Unit) {
        if (exiting) return
        exiting = true
        scope.launch {
            kotlinx.coroutines.delay(AlertExitMillis.toLong())
            action()
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (visible && !exiting) 1f else 0f,
        animationSpec = if (exiting) {
            tween(durationMillis = AlertExitMillis, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "iosAlertProgress"
    )

    val titleAlign = if (headerAlignment == Alignment.CenterHorizontally) {
        TextAlign.Center
    } else {
        TextAlign.Start
    }

    // 独立 Dialog 窗口：天然模态（拦截外部触摸、返回键走 onDismissRequest），
    // 去平台 dim 与窗口背景，scrim 由自绘层提供
    Dialog(
        onDismissRequest = { requestExit(onDismissRequest) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setDimAmount(0f)
            dialogWindow?.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
            )
            // 独立窗口同样吃不到 MainActivity 那行，屏底会浮一条系统对比度遮罩
            // （详见 AdaptiveSheetPanel 的注释）
            dialogWindow?.isNavigationBarContrastEnforced = false
            // 导航栏色同样要透（详见 AdaptiveSheetPanel 注释）：不透的话屏底压一条实色带
            @Suppress("DEPRECATION")
            dialogWindow?.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(
                            alpha = (if (isDark) 0.55f else 0.32f) * progress
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { requestExit(onDismissRequest) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 卡面兜底层与卡面本体**放进同一个变换容器**：进/退场时一起缩放、一起淡出。
                // 之前兜底层单独挂在容器外、且没有任何 alpha——退场时"玻璃先缩先淡，后面还留着
                // 一块原尺寸的实色圆角块，等窗口关闭才突然消失"，看上去就是弹窗分两半先后退场，
                // 后半截还会短暂盖住页面内容。
                Box(
                    modifier = Modifier.graphicsLayer {
                        val scale = 0.86f + 0.14f * progress
                        scaleX = scale
                        scaleY = scale
                        alpha = progress
                    },
                    contentAlignment = Alignment.Center
                ) {
                // 卡面兜底层（zIndex = -1）：卡内玻璃件（动作药丸）唯一的采样对象——
                // 卡面这一层是它们的祖先源，Haze 2 的 Behind 选择会排除它，故另铺一版同色平涂。
                // 外层 Box 只按卡片定尺（matchParentSize 不参与定尺），层与卡片同形同尺寸。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .hazeSource(cardSourceState, zIndex = -1f)
                        .background(colors.surface, alertShape)
                )
                Column(
                    modifier = modifier
                        .width(width)
                        // 悬浮投影 = FlClash `glassMenuShadows(colorScheme)` 的两层原值：
                        //   9% 黑 / 模糊 16.5dp / 下移 4dp  ＋  4.5% / 42dp / 8dp（深色档 ×1.5）。
                        // 用 glassShadowLayer 直接给两层实测值（它只落在卡面**外面**，
                        // 与 `_paintShadows` 同一条规则）；原先是 24dp / 30% 的一层重影。
                        .glassShadowLayer(
                            shape = alertShape,
                            color = Color.Black.copy(alpha = if (isDark) 0.135f else 0.09f),
                            blur = 16.5.dp,
                            offsetY = 4.dp
                        )
                        .glassShadowLayer(
                            shape = alertShape,
                            color = Color.Black.copy(alpha = if (isDark) 0.0675f else 0.045f),
                            blur = 42.dp,
                            offsetY = 8.dp
                        )
                        // 玻璃面：源 = 页面（页面没提供采样源时落回不透明卡面，
                        // 保证应用锁门这类整屏流程下文字对比不掉）
                        .then(
                            if (hazeState != null) {
                                Modifier.hazeGlass(
                                    input = HazeInput.Backdrop(hazeState),
                                    style = glassStyle
                                )
                            } else {
                                Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            }
                        )
                        .clip(alertShape)
                        // 卡面登记为源：卡内玻璃件（动作药丸）采样卡面而不是页面
                        .hazeSource(cardSourceState)
                        // 内缘亮线（形状感知版）：圆角卡不能套药丸半径的收边，按卡面实际圆角描
                        .glassRim(cornerRadius = alertRadius)
                        // 卡片自身消费点击，避免穿透到 scrim
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    CompositionLocalProvider(LocalPageHazeState provides cardSourceState) {
                        Column(
                            modifier = Modifier
                                // 撑满卡宽：否则头部按最宽子项包裹，短文案弹窗会整体偏左
                                .fillMaxWidth()
                                .padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 20.dp,
                                    bottom = when {
                                        content != null -> 10.dp
                                        actions != null -> 20.dp
                                        else -> 16.dp
                                    }
                                ),
                            horizontalAlignment = headerAlignment
                        ) {
                            headerIcon?.let { icon ->
                                icon()
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            if (titleContent != null) {
                                titleContent()
                            } else {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        letterSpacing = (-0.17).sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = titleAlign
                                )
                            }
                            if (message != null) {
                                Text(
                                    text = message,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 17.sp,
                                        lineHeight = 22.sp,
                                        letterSpacing = 0.sp
                                    ),
                                    // 设计稿：正文与标题同为墨色（只有字重差），不是二级灰
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = titleAlign,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            if (subheader != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                subheader()
                            }
                        }
                        content?.let { body ->
                            Column(
                                modifier = Modifier.padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    // 设计稿：内嵌分组底 → 药丸顶 18dp；动作行自带 14dp 上边距，这里补 6
                                    bottom = 6.dp
                                )
                            ) { body() }
                        }
                        actions?.let { slot ->
                            // 动作行：整行左右内缩 14dp / 下 14dp（设计稿口径：药丸底离卡底 14）；
                            // 槽作用域给出退场编排（exitThen）——槽内按钮先播缩放/淡出，
                            // 动画完结才回调真动作。纵向多按钮时自动 8dp 间隔
                            // （并排由 IosAlertActionsPair 自带间距）
                            Column(
                                modifier = Modifier.padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 14.dp,
                                    bottom = 14.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                with(IosAlertExitOrchestrator(::requestExit)) { slot() }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

/** 双按钮确认警示框：取消（浅片墨字）| 确认（实底蓝 + 白字，destructive 时实底红 + 白字） */
@Composable
fun IosConfirmAlert(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    modifier: Modifier = Modifier,
    width: Dp = 272.dp,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    IosAlert(
        title = title,
        onDismissRequest = onDismiss,
        modifier = modifier,
        message = message,
        width = width,
        content = content,
        actions = {
            IosAlertActionsPair(
                first = {
                    IosAlertActionButton(text = cancelText, onClick = onDismiss, role = IosAlertRole.Cancel)
                },
                second = {
                    IosAlertActionButton(
                        text = confirmText,
                        onClick = onConfirm,
                        role = if (destructive) IosAlertRole.Destructive else IosAlertRole.Default
                    )
                }
            )
        }
    )
}

/** 单/双按钮信息警示框：主按钮通栏加粗蓝；带 [secondaryAction] 时左关闭右首选 */
@Composable
fun IosInfoAlert(
    title: String,
    message: String?,
    dismissText: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 272.dp,
    headerIcon: (@Composable () -> Unit)? = null,
    headerAlignment: Alignment.Horizontal = Alignment.Start,
    /** 标题槽：非空时替换默认的 [title] 文本行，见 [IosAlert.titleContent] */
    titleContent: (@Composable () -> Unit)? = null,
    /** 标题下的自定义槽（药丸行等）；传了就把 [message] 让出，见 [IosAlert] 的同名参数 */
    subheader: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    /** 右侧首选动作槽（scope = actions 槽作用域，可用 [IosAlertActionsScope.exitThen]） */
    secondaryAction: (@Composable IosAlertActionsScope.() -> Unit)? = null
) {
    IosAlert(
        title = title,
        onDismissRequest = onDismiss,
        modifier = modifier,
        message = message,
        width = width,
        headerIcon = headerIcon,
        headerAlignment = headerAlignment,
        titleContent = titleContent,
        subheader = subheader,
        content = content,
        actions = if (secondaryAction != null) {
            {
                IosAlertActionsPair(
                    first = {
                        IosAlertActionButton(text = dismissText, onClick = onDismiss, role = IosAlertRole.Cancel)
                    },
                    second = secondaryAction
                )
            }
        } else {
            { IosAlertActionButton(text = dismissText, onClick = onDismiss) }
        }
    )
}

/** 警示框发丝分割线（按钮行上沿 / 纵向按钮之间 / 内容区分行） */
@Composable
fun IosAlertHairline(modifier: Modifier = Modifier) {
    val isDark = isDarkTheme()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.14f)
            )
    )
}

/**
 * 警示框动作按钮（actions 槽内专用）：动作样式直接落在 [GlassButton] 的两档上——
 * 主/首选 = **Filled 主色档**（饱和蓝 + 白字）、取消 = **Plain 中性档**（浅玻璃片 + 墨字）、
 * 破坏性 = **Filled 破坏性档**（饱和红 + 白字）。等宽药丸 48dp（设计稿实测），
 * 17sp SemiBold，经槽作用域的 [IosAlertActionsScope.exitThen] 编排退场动画。
 *
 * 破坏性档与设计稿不同：稿里它是"浅片红字"（只换字色不换底），本应用按产品决定改成
 * **实底红 + 白字**——对话框里它是唯一不可逆的那个动作，红底把强度拉满，
 * 与首选动作的蓝底同一档（一眼看出组里两个动作的轻重不同）。
 *
 * **按压反馈只有颜色**（`elastic = false` + `pressScale = 1f` + `pressResponse = false`）：
 * 按下不变形、玻璃也不亮，只把底色换一档——取消片转灰底（[PressedCancelWashAlpha] 的墨色 wash，
 * 与设置行按下的 12% 底色同一支），蓝/红实底按 [pressedDeepen] 各减一档。iOS 警示框就是这种
 * "只暗一下"的反馈：动作按钮是弹窗里最短命的目标，形变会让靠近边缘的手指读成"按钮在躲"。
 *
 * **这条是全站唯一退出弹性档的按钮，两处代码依据**：
 * 1. FlClash 的 `_AlertAction`（lib/ui/dialog.dart）本身就没有 ElasticPress、也没有缩放，
 *    按压反馈就是 `WidgetState.pressed` 改底色 alpha ——与本档做法一致；
 * 2. 警示框动作是**并排两个**（`_AlertActions` 两列布局）。弹性档按件长边取涨幅，动作按钮
 *    约 200dp 宽 → 8% 的膨胀，两个动作会明显怼到一起；而 FlClash 把弹性加在**整张卡**上
 *    （`ElasticPress(pullPastEdges: true, panelOf: _surfaceRectIn)`），不是加在动作上。
 */
@Composable
fun IosAlertActionsScope.IosAlertActionButton(
    text: String,
    onClick: () -> Unit,
    role: IosAlertRole = IosAlertRole.Default,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()

    // 底色：未按下 = 组件默认那一支（Plain 白片 / 实底 blue·red 85%），
    // 按下 = 灰片 / 实底各深一档
    val baseTone = when (role) {
        IosAlertRole.Destructive -> colors.error
        IosAlertRole.Default -> colors.secondary
        IosAlertRole.Cancel -> colors.onSurface
    }
    val idleWash = if (role == IosAlertRole.Cancel) {
        plainGlassWash()
    } else {
        baseTone.copy(alpha = FilledGlassWashAlpha)
    }
    val pressedWash = if (role == IosAlertRole.Cancel) {
        colors.onSurface.copy(alpha = PressedCancelWashAlpha)
    } else {
        baseTone.pressedDeepen().copy(alpha = FilledGlassWashAlpha)
    }
    val wash by animateColorAsState(
        targetValue = if (pressed) pressedWash else idleWash,
        animationSpec = tween(120),
        label = "alertActionWash"
    )

    GlassButton(
        onClick = { exitThen(onClick) },
        // 取消 = 浅玻璃片；首选 / 破坏性 = 实底（蓝 / 红）+ 白字
        variant = if (role == IosAlertRole.Cancel) {
            GlassButtonVariant.Plain
        } else {
            GlassButtonVariant.Filled
        },
        modifier = modifier.fillMaxWidth(),
        tone = when (role) {
            IosAlertRole.Cancel -> GlassButtonTone.Neutral
            IosAlertRole.Destructive -> GlassButtonTone.Destructive
            IosAlertRole.Default -> GlassButtonTone.Accent
        },
        shape = AlertPillShape,
        height = AlertButtonHeight,
        wash = wash,
        // 仅此处退出弹性档（理由见上方 KDoc）；按下不缩放：外层不缩（1f），
        // 材质那层也不响应（玻璃不亮不缩）
        elastic = false,
        pressScale = 1f,
        pressResponse = false,
        interactionSource = source,
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                letterSpacing = (-0.17).sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = LocalGlassButtonContentColor.current,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/** 取消片按下的灰底强度：与设置行按压底色（12% 墨色）同一支 */
private const val PressedCancelWashAlpha = 0.12f

/**
 * 实底档按下的加深：RGB 各乘一档（≈15%），透明度不变——蓝/红按钮按下"颜色变深一点"，
 * 而不是换一支色（换色会读出"另一个按钮"，同一支色加深才是"这一个被按住了"）。
 */
private fun Color.pressedDeepen(factor: Float = 0.85f): Color =
    Color(red * factor, green * factor, blue * factor, alpha)

/** 双按钮并排：左右等宽药丸 + 8dp 间距（整行内缩由 [IosAlert] 统一给）。
 *  槽位继承 actions 槽的作用域——槽内 [IosAlertActionButton] 照常直呼 */
@Composable
fun IosAlertActionsScope.IosAlertActionsPair(
    first: @Composable IosAlertActionsScope.() -> Unit,
    second: @Composable IosAlertActionsScope.() -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) { first() }
        Box(modifier = Modifier.weight(1f)) { second() }
    }
}

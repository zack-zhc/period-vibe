package com.example.periodvibe.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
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
import kotlinx.coroutines.launch
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.theme.isDarkTheme

// ============================================================================
// iOS 风格警示框（全站确认/信息弹窗统一入口）：
// 暗 scrim 聚焦 + 居中**玻璃卡**（28dp 圆角，与 form sheet 同族；材质走全站玻璃配方
// regular / clear，内缘一圈亮线），标题 17sp Bold / 正文 13sp 二级、**左对齐**；
// 动作行 = 等宽**药丸按钮**（次 = 灰底 surfaceVariant / 主 = systemBlue / 破坏性 = error 红，
// 白字 17sp SemiBold，间距 8dp、整行内缩 14dp），按压 0.97 缩放。
// 弹簧 0.86→1 缩放进、同路径缩放出（§7 空间一致：中心缩放，进出同路径）。
//
// 玻璃采样源取 LocalPageHazeState（页面滚动体；抽屉/form sheet 同一条链路），
// 页面没提供时（应用锁门这类整屏流程）落回不透明卡面——与 IosFormSheet 同一降级。
// 取消/默认动作色 = iOS systemBlue（色彩体系中的 secondary），破坏性 = error 红。
// ============================================================================

/** 警示按钮语义角色：决定底与字色（对齐 iOS UIAlert 动作样式） */
enum class IosAlertRole {
    /** 取消/关闭：灰底（surfaceVariant）+ 主题墨字 */
    Cancel,

    /** 默认/首选动作：systemBlue 实底 + 白字 */
    Default,

    /** 破坏性动作：error 红实底 + 白字 */
    Destructive
}

/** 动作药丸（全圆） */
private val AlertPillShape = RoundedCornerShape(50)

// 退场动画时长：缩放+淡出完成后才真正回调（状态移除 Dialog）
private const val AlertExitMillis = 160

/**
 * 槽内按钮的退场编排：按钮经它包装 onClick（先播退场动画再回调真动作）。
 * 私有实现细节——仅在 [IosAlert] 的 actions 槽提供域内生效，槽外默认直通。
 */
private val LocalIosAlertExit =
    compositionLocalOf<(action: () -> Unit) -> Unit> { { action -> action() } }


/**
 * iOS 风格警示框外壳。
 *
 * @param title 标题（17sp Bold，默认左对齐）
 * @param onDismissRequest 返回键/点 scrim 取消
 * @param message 正文（13sp 二级色），可空
 * @param width 卡片宽度（iOS 标准 270pt 上下，内容型弹窗可加宽）
 * @param headerIcon 标题上方的图标槽（如关于页应用图标），可空
 * @param headerAlignment 头部水平对齐：默认左对齐（参考稿 Alert 形态）；
 *   关于页那种"macOS 关于本机"式居中头传 [Alignment.CenterHorizontally]
 * @param content 正文之下的自定义内容槽（左对齐，自带 16dp 水平内边距），可空
 * @param actions 动作按钮槽：槽内用 [IosAlertActionButton]（整行内缩 14dp 由本件统一给，
 *   2 个并排用 [IosAlertActionsPair]，3 个及以上纵向自动 8dp 间隔）；退场动画编排自动生效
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
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable ColumnScope.() -> Unit)? = null
) {
    val isDark = isDarkTheme()

    // 玻璃卡面：页面采样源经 LocalPageHazeState 送进 Dialog 窗口（抽屉/form sheet 同链路），
    // 基材随「设置 → 外观 · 玻璃效果」在 regular / clear 之间切换
    val hazeState = LocalPageHazeState.current
    val colors = MaterialTheme.colorScheme
    val glassBase = appGlassBase()
    // 卡面圆角取**设备真实圆角**（与抽屉同口径：设备值本身，不上报时 28dp）
    val alertRadius = floatingCardCornerRadius()
    val alertShape = RoundedCornerShape(alertRadius)
    // 卡面自身的填充也随档位走——只换基材在这个尺寸上读不出差别：backgroundColor 全不透明时
    // haze 走"source opaque"分支（只上玻璃光学、不采样背后内容），两档卡面几乎同色。
    // 普通档 = 不透明磨砂卡；通透档把填充标成半透明，让材质去采样背后内容——这里的 alpha
    // 只是"要不要透出背后"的开关，具体透到什么程度由 clear 材质自己决定（实测 0.65 / 0.75
    // 渲染逐像素相同，故取 0.7：与 GlassAppearance.kt 里 clear「内容几乎不被糊开」同义）
    val clearGlass = LocalGlassAppearance.current == Settings.GlassAppearance.CLEAR
    val glassStyle = remember(hazeState, colors, glassBase, clearGlass, alertShape) {
        glassBase then GlassStyle {
            backgroundColor(
                if (clearGlass) colors.surface.copy(alpha = 0.7f) else colors.surface
            )
            tint(colors.surface.copy(alpha = if (clearGlass) 0.08f else 0.14f))
            shape(alertShape)
        }
    }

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
                Column(
                    modifier = modifier
                        .width(width)
                        .graphicsLayer {
                            scaleX = 0.86f + 0.14f * progress
                            scaleY = 0.86f + 0.14f * progress
                            alpha = progress
                        }
                        // 悬浮投影与抽屉/form sheet 同档（玻璃面靠投影与内容分离）
                        .shadow(
                            elevation = 24.dp,
                            shape = alertShape,
                            spotColor = Color.Black.copy(alpha = 0.30f),
                            ambientColor = Color.Black.copy(alpha = 0.24f)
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
                        // 内缘亮线（形状感知版）：圆角卡不能套药丸半径的收边，按卡面实际圆角描
                        .glassRim(cornerRadius = alertRadius)
                        // 卡片自身消费点击，避免穿透到 scrim
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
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
                        if (message != null) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    letterSpacing = 0.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = titleAlign,
                                modifier = Modifier.padding(top = 5.dp)
                            )
                        }
                    }
                    content?.let { body ->
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = 16.dp
                            )
                        ) { body() }
                    }
                    actions?.let { slot ->
                        // 动作行：整行左右内缩 14dp / 下 16dp（参考稿药丸行的口径）；
                        // 槽内按钮经退场编排——先播缩放/淡出，动画完结才回调真动作。
                        // 纵向多按钮时自动 8dp 间隔（并排由 IosAlertActionsPair 自带间距）
                        CompositionLocalProvider(
                            LocalIosAlertExit provides { action -> requestExit(action) }
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 14.dp,
                                    bottom = 16.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) { slot() }
                        }
                    }
                }
            }
        }
    }
}

/** 双按钮确认警示框：取消（常规蓝）| 确认（加粗蓝，destructive 时加粗红） */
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
    message: String,
    dismissText: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 272.dp,
    headerIcon: (@Composable () -> Unit)? = null,
    headerAlignment: Alignment.Horizontal = Alignment.Start,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null
) {
    IosAlert(
        title = title,
        onDismissRequest = onDismiss,
        modifier = modifier,
        message = message,
        width = width,
        headerIcon = headerIcon,
        headerAlignment = headerAlignment,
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
 * 警示框动作按钮（actions 槽内专用）：等宽药丸（高 44dp、全圆），17sp SemiBold，
 * 按压 0.97 缩放（与全站实底按钮同一档反馈）；底/字色按角色——取消 = surfaceVariant 灰底
 * + 主题墨字、常规 = systemBlue 实底 + 白字、破坏性 = error 红实底 + 白字。
 * 经 [LocalIosAlertExit] 编排退场动画。
 */
@Composable
fun IosAlertActionButton(
    text: String,
    onClick: () -> Unit,
    role: IosAlertRole = IosAlertRole.Default,
    modifier: Modifier = Modifier
) {
    val requestExit = LocalIosAlertExit.current
    val interaction = remember { MutableInteractionSource() }
    val pressScale = rememberPressScale(interaction, 0.97f, true, tween(100))
    val container = when (role) {
        IosAlertRole.Cancel -> MaterialTheme.colorScheme.surfaceVariant
        IosAlertRole.Destructive -> MaterialTheme.colorScheme.error
        IosAlertRole.Default -> MaterialTheme.colorScheme.secondary
    }
    // 灰底配主题墨字（浅色档是浅灰底，白字读不出来）；实底蓝/红一律白字
    val label = if (role == IosAlertRole.Cancel) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color.White
    }
    Box(
        modifier = modifier
            // 撑满所在格：并排双按钮各占半格，文字在格内居中、点击区覆盖整格
            .fillMaxWidth()
            .height(44.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(AlertPillShape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = { requestExit(onClick) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 17.sp,
                letterSpacing = (-0.17).sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = label,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

/** 双按钮并排：左右等宽药丸 + 8dp 间距（整行内缩由 [IosAlert] 统一给） */
@Composable
fun IosAlertActionsPair(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) { first() }
        Box(modifier = Modifier.weight(1f)) { second() }
    }
}

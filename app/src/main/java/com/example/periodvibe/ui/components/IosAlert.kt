package com.example.periodvibe.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme

// ============================================================================
// iOS 风格警示框（全站确认/信息弹窗统一入口，预览 .alert 同源）：
// 暗 scrim 聚焦 + 居中 272dp 不透明卡（14dp 圆角），标题 17sp Bold / 正文 13sp 二级 /
// 发丝分割的按钮行（取消常规蓝 | 确认加粗蓝 | 破坏性加粗红）；弹簧 0.86→1 缩放进、
// 同路径缩放出（§7 空间一致：中心缩放，进出同路径）。
// 取消/默认动作色 = iOS systemBlue（色彩体系中的 secondary），破坏性 = error 红。
// ============================================================================

/** 警示按钮语义角色：决定文字颜色与字重（对齐 iOS UIAlert 动作样式） */
enum class IosAlertRole {
    /** 取消/关闭：常规字重、主题蓝 */
    Cancel,

    /** 默认/首选动作：加粗、主题蓝 */
    Default,

    /** 破坏性动作：加粗、危险红 */
    Destructive
}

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
 * @param title 居中标题（17sp Bold）
 * @param onDismissRequest 返回键/点 scrim 取消
 * @param message 居中正文（13sp 二级色），可空
 * @param width 卡片宽度（iOS 标准 270pt 上下，内容型弹窗可加宽）
 * @param headerIcon 标题上方的居中图标槽（如关于页应用图标），可空
 * @param content 正文之下的自定义内容槽（左对齐，自带 16dp 水平内边距），可空
 * @param actions 动作按钮槽：槽内用 [IosAlertActionButton]（1 个通栏、2 个横向发丝分割、
 *   3 个及以上纵向发丝分割由槽内自行排布）；退场动画编排自动生效
 */
@Composable
fun IosAlert(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    width: Dp = 272.dp,
    headerIcon: (@Composable () -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable ColumnScope.() -> Unit)? = null
) {
    val isDark = isDarkTheme()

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
                        .clip(RoundedCornerShape(14.dp))
                        // 完全不透明卡面：避免透出背后内容发灰，保证文字对比。
                        // 接主题卡面令牌（浅纯白 / 深 #1C1C1E，Color.kt SurfaceContainerLowest* 同源）
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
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
                                start = 16.dp,
                                end = 16.dp,
                                top = 20.dp,
                                bottom = if (content == null) 16.dp else 10.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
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
                            textAlign = TextAlign.Center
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
                                textAlign = TextAlign.Center,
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
                        IosAlertHairline()
                        // 槽内按钮经退场编排：先播缩放/淡出，动画完结才回调真动作
                        CompositionLocalProvider(
                            LocalIosAlertExit provides { action -> requestExit(action) }
                        ) {
                            slot()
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
 * 警示框动作按钮（actions 槽内专用）：经 [LocalIosAlertExit] 编排退场动画。
 * 1 个按钮时通栏；2 个按钮时用 [IosAlertActionsPair] 并排（发丝分割）；3+ 纵向排。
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
    val pressed = rememberPressState(interaction)
    Box(
        modifier = modifier
            // 撑满所在格：按钮自身不定宽时 Box 只包住文字，并排双按钮又被外层格子按
            // TopStart 摆放，文字会贴着自己半格的左沿（实测 Cancel/Delete 各偏半格中心
            // 约 39px），按压底色也只有文字宽。撑满后文字在格内居中、点击区覆盖整格
            .fillMaxWidth()
            .height(44.dp)
            .background(
                if (pressed) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
            )
            .clickable(interactionSource = interaction, indication = null, onClick = { requestExit(onClick) }),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.5.sp,
                letterSpacing = (-0.16).sp
            ),
            fontWeight = if (role == IosAlertRole.Cancel) {
                FontWeight.Normal
            } else {
                FontWeight.SemiBold
            },
            color = if (role == IosAlertRole.Destructive) {
                MaterialTheme.colorScheme.error
            } else {
                // 取消/默认动作色 = iOS systemBlue（色彩体系中的 secondary）
                MaterialTheme.colorScheme.secondary
            },
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

/** 双按钮并排布局：左右各半、中间竖向发丝分割（iOS 双动作警示框标准形态） */
@Composable
fun IosAlertActionsPair(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth().height(44.dp)) {
        Box(modifier = Modifier.weight(1f)) { first() }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDarkTheme()) 0.16f else 0.14f))
        )
        Box(modifier = Modifier.weight(1f)) { second() }
    }
}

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
import com.example.periodvibe.LocalizedAppContent
import kotlinx.coroutines.launch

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

/** 警示框动作按钮定义（列表顺序即视觉顺序：两按钮时左→右） */
data class IosAlertAction(
    val text: String,
    val onClick: () -> Unit,
    val role: IosAlertRole = IosAlertRole.Default
)

// 退场动画时长：缩放+淡出完成后才真正回调（状态移除 Dialog）
private const val AlertExitMillis = 160

/**
 * iOS 风格警示框外壳。
 *
 * @param title 居中标题（17sp Bold）
 * @param onDismissRequest 返回键/点 scrim 取消
 * @param message 居中正文（13sp 二级色），可空
 * @param width 卡片宽度（iOS 标准 270pt 上下，内容型弹窗可加宽）
 * @param headerIcon 标题上方的居中图标槽（如关于页应用图标），可空
 * @param content 正文之下的自定义内容槽（左对齐，自带 16dp 水平内边距），可空
 * @param actions 动作按钮：1 个通栏、2 个横向发丝分割、3 个及以上纵向发丝分割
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
    actions: List<IosAlertAction> = emptyList()
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val hairline = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.14f)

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
        // Dialog 窗口会用自身 view context 覆盖 LocalContext，包一层本地化容器，
        // 窗口内（含 content 槽）stringResource 才跟随应用语言
        LocalizedAppContent {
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
                            // 完全不透明卡面：避免透出背后内容发灰，保证文字对比
                            .background(
                                if (isDark) Color(0xFF1E1E20) else Color.White
                            )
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
                        if (actions.isNotEmpty()) {
                            IosAlertHairline()
                            when (actions.size) {
                                1 -> IosAlertActionButton(
                                    action = actions[0],
                                    onClick = { requestExit(actions[0].onClick) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                2 -> Row(modifier = Modifier.fillMaxWidth().height(44.dp)) {
                                    IosAlertActionButton(
                                        action = actions[0],
                                        onClick = { requestExit(actions[0].onClick) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .fillMaxHeight()
                                            .background(hairline)
                                    )
                                    IosAlertActionButton(
                                        action = actions[1],
                                        onClick = { requestExit(actions[1].onClick) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                else -> Column {
                                    actions.forEachIndexed { index, action ->
                                        if (index > 0) IosAlertHairline()
                                        IosAlertActionButton(
                                            action = action,
                                            onClick = { requestExit(action.onClick) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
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
        actions = listOf(
            IosAlertAction(text = cancelText, onClick = onDismiss, role = IosAlertRole.Cancel),
            IosAlertAction(
                text = confirmText,
                onClick = onConfirm,
                role = if (destructive) IosAlertRole.Destructive else IosAlertRole.Default
            )
        )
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
    secondaryAction: IosAlertAction? = null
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
            listOf(
                IosAlertAction(text = dismissText, onClick = onDismiss, role = IosAlertRole.Cancel),
                secondaryAction
            )
        } else {
            listOf(IosAlertAction(text = dismissText, onClick = onDismiss))
        }
    )
}

/** 警示框发丝分割线（按钮行上沿 / 纵向按钮之间 / 内容区分行） */
@Composable
fun IosAlertHairline(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.16f else 0.14f)
            )
    )
}

@Composable
private fun IosAlertActionButton(
    action: IosAlertAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    Box(
        modifier = modifier
            .height(44.dp)
            .background(
                if (pressed) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = action.text,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.5.sp,
                letterSpacing = (-0.16).sp
            ),
            fontWeight = if (action.role == IosAlertRole.Cancel) {
                FontWeight.Normal
            } else {
                FontWeight.SemiBold
            },
            color = if (action.role == IosAlertRole.Destructive) {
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

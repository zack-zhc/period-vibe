package com.example.periodvibe.ui.glass

import android.graphics.drawable.ColorDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.example.periodvibe.ui.glass.panelGlass
import com.example.periodvibe.ui.glass.glassShadowLayer
import com.example.periodvibe.ui.glass.LocalPageHazeState


// ============================================================================
// iPad 式居中 form sheet（design-preview/home-adaptive-preview.html 平板机位 .sheet）：
// 大屏上的模态任务从底部抽屉升级为居中限宽卡 —— 四角圆角 28dp、遮罩渐暗、
// 出现缩放 + 上浮 materialize（弹簧 damping 0.8 / response 0.32），关闭下沉淡出；
// 顶部拖拽条仍可抓取中断（§3）：拖拽 1:1 跟手、顶部越界橡皮筋（§9）、
// 松手按速度符号决策收起或弹回（§10）。
// 窗口方案与 IosAlert 同源：独立 Dialog 窗口天然模态，去平台 dim 自绘 scrim。
// ============================================================================

// §4 抽屉弹簧：damping 0.8 / response ≈0.32s → 刚度 ω² = (2π/0.32)² ≈ 386
private val FormSheetSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 386f)

// 速度符号决策阈值（面板高度占比/秒，预览 §10：0.4）
private const val DISMISS_VELOCITY_FRACTION = 0.4f

// 手势速度取样窗口（ms，与环形擦洗一致）
private const val VELOCITY_WINDOW_MS = 110L

// 隐藏态：下沉 72dp + 缩至 0.94 + 透明（materialize 的起点，预览平板 .sheet）
private val SinkOffset = 72.dp
private const val HIDDEN_SCALE = 0.94f

// 遮罩峰值透明度（预览 scrim 0.35）
private const val SCRIM_PEAK_ALPHA = 0.35f

// 卡片四角圆角（预览平板 .sheet border-radius 28px）
private val FormSheetCornerRadius = 28.dp
private val FormSheetShape = RoundedCornerShape(FormSheetCornerRadius)

/**
 * form sheet 收起进度状态：1 = 完全隐藏、0 = 完全展开（与预览 sheetY 同语义）。
 * 拖拽期间 1:1 直写、松手弹簧决策；依赖 [Animatable] 的互斥量：
 * 拖拽 snapTo 会自动取消进行中的弹簧（materialize 入场 / 程序化收起），天然可中断（§3）。
 */
@Stable
class IosFormSheetState internal constructor(internal val scope: CoroutineScope) {
    internal val collapse = Animatable(1f)
    internal var sheetHeightPx by mutableFloatStateOf(0f)

    /** 是否已完全收起（收起动画播完才触发真正的关闭回调，被拖拽打断则不误发） */
    val isClosed: Boolean get() = collapse.value >= 0.999f

    /** materialize 入场：从隐藏态弹簧展开 */
    internal suspend fun show() {
        collapse.animateTo(0f, FormSheetSpring, initialVelocity = collapse.velocity)
    }

    /** 收起：弹簧继承当前速度；挂起至动画播完（被拖拽 snapTo 打断则抛取消） */
    suspend fun hide() {
        collapse.animateTo(1f, FormSheetSpring, initialVelocity = collapse.velocity)
    }
}

@Composable
fun rememberIosFormSheetState(): IosFormSheetState {
    val scope = rememberCoroutineScope()
    return remember { IosFormSheetState(scope) }
}

/**
 * 居中 form sheet 外壳。内容自带滚动时（如记录面板）由 [content] 内部提供
 * verticalScroll；过高时卡片封顶在屏高 - 64dp，内容在卡内滚动。
 *
 * @param state 收起进度状态（rememberIosFormSheetState 创建）
 * @param onDismissRequest 收起动画播完后回调（返回键 / 点遮罩 / 拖拽条甩下）
 * @param width 卡片宽度（预览平板 480dp）
 * @param contentStartInset 卡片居中区起点的横向内缩：
 *   遮罩盖满全窗，卡片可居中在内容区而非全窗中心（大屏导航 chrome 已在顶部，缺省 0）
 * @param content 面板内容（ColumnScope；顶部拖拽条由外壳提供）
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun IosFormSheet(
    state: IosFormSheetState,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 480.dp,
    contentStartInset: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val scrimColor = MaterialTheme.colorScheme.scrim
    val grabberColor = MaterialTheme.colorScheme.surfaceVariant
    val formIsDark = isDarkTheme()

    // materialize 入场：从隐藏态（下沉+缩小+透明）弹簧展开
    LaunchedEffect(state) { state.show() }

    // 关闭回调只广播一次：返回键/遮罩/拖拽收起殊途同归
    var dismissing by remember { mutableStateOf(false) }
    fun dismissNow() {
        if (dismissing) return
        dismissing = true
        onDismissRequest()
    }
    fun requestDismiss() {
        if (dismissing) return
        scope.launch {
            state.hide()
            dismissNow()
        }
    }

    Dialog(
        onDismissRequest = { requestDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setDimAmount(0f)
            dialogWindow?.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            // 与 AdaptiveSheetPanel 同一处修复：MainActivity 关掉的那行只作用于 Activity 窗口，
            // 这里是独立窗口，得自己关一次导航栏对比度遮罩（详见那边注释）
            dialogWindow?.isNavigationBarContrastEnforced = false
            // 导航栏色同样要透（详见 AdaptiveSheetPanel 注释）：不透的话屏底压一条实色带
            @Suppress("DEPRECATION")
            dialogWindow?.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
            // 结构镜像 IosAlert（真机验证过的 Dialog 浮窗形态）：
            // 全屏 BoxWithConstraints → 遮罩 Box（颜色 alpha 渐暗）contentAlignment 居中 → 卡片为其子。
            // 根用 BoxWithConstraints：抽屉窗口盖满全窗，maxHeight 即整窗高，且窗口随
            // 折叠/旋转 resize 时约束驱动重组——配置链路（LocalConfiguration /
            // applicationContext）在 Activity 自处理 configChanges 不重建时不保证刷新
            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                // 封顶屏高 - 64dp：抽屉窗口盖满全窗，maxHeight 即整窗高；
                // Dialog 窗口自身的 LocalConfiguration 是 wrap 初期尺寸（很小）不可用
                val maxHeightCap = maxHeight - 64.dp
                // 卡内控件的采样源 = 卡面自己（同抽屉面板）：玻璃叠玻璃时内层采样真正的背后
                val formSourceState = remember { HazeState() }
                Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        scrimColor.copy(alpha = SCRIM_PEAK_ALPHA * (1f - state.collapse.value))
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { requestDismiss() }
                    ),
                contentAlignment = Alignment.Center
            ) {
                // 居中卡片：下沉 + 缩小 + 淡出（materialize 的逆过程）；
                // 横向内缩使卡片居中在内容区；过高封顶卡内滚动
                val layoutDirection = LocalLayoutDirection.current
                Box(
                    modifier = Modifier
                        .then(
                            if (layoutDirection == LayoutDirection.Ltr) {
                                Modifier.padding(start = contentStartInset)
                            } else {
                                Modifier.padding(end = contentStartInset)
                            }
                        )
                        .width(width)
                        .heightIn(max = maxHeightCap)
                ) {
                // 卡面兜底层（zIndex = -1）：卡内玻璃件（芯片 / 动作圆钮 / CTA）唯一的采样对象
                // ——卡面这一层是它们的祖先源，Haze 2 的 Behind 选择会排除它，故另铺一版同色平涂。
                // 外层 Box 只按卡片定尺（matchParentSize 不参与定尺），层与卡片同形同尺寸
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .hazeSource(formSourceState, zIndex = -1f)
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest, FormSheetShape)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val v = state.collapse.value
                            translationY = v * SinkOffset.toPx()
                            val s = 1f - (1f - HIDDEN_SCALE) * v
                            scaleX = s
                            scaleY = s
                            alpha = (1f - v * 1.7f).coerceIn(0f, 1f)
                        }
                        .onSizeChanged { state.sheetHeightPx = it.height.toFloat() }
                        // 悬浮投影 = FlClash `glassMenuShadows` 的两层原值（与警示框同档）：
                        //   9% 黑 / 16.5dp / 下移 4dp ＋ 4.5% / 42dp / 8dp（深色档 ×1.5）。
                        // 只落在卡面外面（glassShadowLayer），原先是一层 24dp / 30% 的重影。
                        .glassShadowLayer(
                            shape = FormSheetShape,
                            color = Color.Black.copy(alpha = if (formIsDark) 0.135f else 0.09f),
                            blur = 16.5.dp,
                            offsetY = 4.dp
                        )
                        .glassShadowLayer(
                            shape = FormSheetShape,
                            color = Color.Black.copy(alpha = if (formIsDark) 0.0675f else 0.045f),
                            blur = 42.dp,
                            offsetY = 8.dp
                        )
                        // 卡面 = 全站面板表面配方（ui/components/GlassAppearance.kt）：
                        // 不透明容器色 + 内缘收边，背后一律不透
                        .panelGlass(shape = FormSheetShape, cornerRadius = FormSheetCornerRadius)
                        .clip(FormSheetShape)
                        // 卡面登记为源：卡内玻璃件（芯片 / 动作圆钮 / CTA）采样卡面而不是背后的页面
                        .hazeSource(formSourceState)
                    ) {
                        CompositionLocalProvider(LocalPageHazeState provides formSourceState) {
                            FormSheetGrabber(
                                state = state,
                                grabberColor = grabberColor,
                                onDismissed = { dismissNow() }
                            )
                            // weight(fill=false)：内容矮时卡片包裹高度，内容高超顶后在卡内滚动
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                            ) {
                                content()
                            }
                        }
                    }
                }
            }
        }
    }
}

// 拖拽条：iOS grabber 视觉（36×5 半透明灰胶囊）+ 竖向拖拽收起手势。
// 拖拽 1:1 跟手（§1），顶部越界橡皮筋（§9），松手速度符号决策（§10）。
@Composable
private fun FormSheetGrabber(
    state: IosFormSheetState,
    grabberColor: Color,
    onDismissed: () -> Unit
) {
    val currentOnDismissed by rememberUpdatedState(onDismissed)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(state) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // 面板高度做归一化分母；未量到（首帧）时退回 500dp 经验值
                    fun sheetHeight(): Float =
                        state.sheetHeightPx.takeIf { it > 0f } ?: 500.dp.toPx()
                    val startValue = state.collapse.value
                    var totalDy = 0f
                    var lastY = down.position.y
                    val history = mutableListOf(down.uptimeMillis to down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed || change.isConsumed) break
                        totalDy += change.position.y - lastY
                        lastY = change.position.y
                        var v = startValue + totalDy / sheetHeight()
                        // 顶部越界橡皮筋（越拉越沉），底部钳到完全收起
                        if (v < 0f) v = v * 0.55f / (1f + 0.55f * abs(v))
                        v = v.coerceAtMost(1f)
                        // 拖拽期 1:1 直写（打断进行中的弹簧）
                        state.scope.launch { state.collapse.snapTo(v) }
                        history.add(change.uptimeMillis to change.position.y)
                        val cutoff = change.uptimeMillis - VELOCITY_WINDOW_MS
                        while (history.size > 2 && history.first().first < cutoff) history.removeAt(0)
                        change.consume()
                    }
                    // 松手：向下甩 > 0.4/s 收起；向上甩弹回展开；否则按位置就近
                    var velocity = 0f
                    if (history.size >= 2) {
                        val a = history.first()
                        val b = history.last()
                        val dt = (b.first - a.first) / 1000f
                        if (dt > 0.008f) velocity = (b.second - a.second) / dt
                    }
                    val velocityFraction = velocity / sheetHeight()
                    val target = when {
                        velocityFraction > DISMISS_VELOCITY_FRACTION -> 1f
                        velocityFraction < -DISMISS_VELOCITY_FRACTION -> 0f
                        else -> if (state.collapse.value > 0.5f) 1f else 0f
                    }
                    state.scope.launch {
                        state.collapse.animateTo(
                            targetValue = target,
                            animationSpec = FormSheetSpring,
                            initialVelocity = velocityFraction
                        )
                        if (target == 1f && state.isClosed) currentOnDismissed()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(grabberColor)
        )
    }
}

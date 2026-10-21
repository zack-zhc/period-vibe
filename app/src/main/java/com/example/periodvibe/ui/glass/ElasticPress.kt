package com.example.periodvibe.ui.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// ============================================================================
// 弹性按压（FlClash `ElasticPress` 的 Compose 版）：玻璃件在按下时**膨胀**、
// 手指拖动时**跟手拉伸**、松手**回弹**——替代"按下缩小"那套。
//
// 与缩放档的分野：`rememberPressScale` 是"按下缩到 0.96"（把控件压小）；
// 这里是"按下胀起来 + 被手指拽着走"（把玻璃片当一块软的东西）。两者物理相反，
// 同一个件上只能开一个（[GlassButton] 的 elastic 开关即是这个分叉）。
//
// 三条行为都照搬 FlClash（lib/ui/navigation_dock.dart 的 ElasticPress /
// _RenderPressTransform）：
// - **膨胀** = `1 + lift × min(1/4, 16dp/长边)`：涨幅按**绝对 16dp**给、最多 1/4
//   （所以小圆钮胀得明显、大胶囊只微胀一点），lift 由按压弹簧 0→1；
// - **跟手** = 手指相对按下点的位移，经橡皮筋压缩后作为整片的平移，同时按拖动
//   方向把玻璃抻长（`× (1 + |pull| / 边长 × 0.5)`）——不是"拖到哪跟到哪"，
//   而是"被拽出去一点、越拉越拉不动"；
// - **回弹** = 松手后 pull 归零、lift 先**走完膨胀**再落下（轻点也不会在半途被
//   拽回去，UIKit 的 tab bar 透镜就是这么抬的），两者共用同一支带一点回弹的弹簧。
//
// 只影响**绘制**（graphicsLayer）：布局、命中判定、锚定其上的弹窗都不动——
// 与 FlClash 的 "the press only paints" 一致，膨胀出去的边角不接管触摸。
// ============================================================================

/**
 * 膨胀上限 = **16dp**（FlClash `_maxPressGrowth`）。
 *
 * 它是"绝对量"不是"比例"：`膨胀 = 1 + min(1/4, 16dp / 长边)`——44dp 圆钮取到比例上限
 * 1/4（= 1.25×，与全站圆钮原来的 1.2× 基本同档），件的长边越长涨得越少（98dp 的胶囊
 * 按本档是 1.163×）。**件越大越要自己调小 [elasticPress] 的 maxGrowth**：动作组胶囊
 * 传的就是 5dp（见 GlassActionGroup 的 GroupElasticGrowth），涨幅才和它原来的 1.05× 同档。
 */
val ElasticMaxGrowth = 16.dp

/** 膨胀比例上限：FlClash `_pressGrowth × 2` = 1/4 */
private const val ElasticMaxGrowthFraction = 0.25f

/** 拖动方向上的拉伸系数（FlClash `_pullStretch`）：位移占边长的多少就抻长多少 */
private const val ElasticPullStretch = 0.5f

/** 橡皮筋的可拉上限（短边的 7/32，FlClash `_pullLimit`）+ 其中那条曲线的陡度 */
private const val ElasticPullLimit = 7f / 32f
private const val ElasticRubberSteepness = 0.55f

/**
 * 按压弹簧：FlClash `_pressSpring`（mass 1 / stiffness 311 / 阻尼比 0.593）。
 * 阻尼比略低于临界，松手回弹会过冲一下再收住——"弹"的手感就来自这里。
 */
private const val PressDamping = 0.593f
private const val PressStiffness = 311f

/**
 * 拖动跟手的弹簧：FlClash `_trackSpring`（`withDurationAndBounce(duration: 120ms)`，无回弹）。
 * Flutter 那支按 `(2π/T)²` 由时长折刚度，120ms → ≈2742，故这里取临界阻尼 + 同档刚度。
 *
 * 存在的意义是**滞后**：手指每动一下都重新瞄准，弹簧让玻璃片晚一点点跟上，
 * 读作"这块玻璃有惯性"；直接 snapTo 会变成硬邦邦的贴纸。
 */
private const val TrackDamping = 1f
private const val TrackStiffness = 2742f

// 弹簧实例不能跨通道共用（SpringSpec 在 T 上不变），故 Float 通道（lift）与
// Offset 通道（pull）各持一份；跟手只用在 pull 上，故只有 Offset 那一份
private val PressSpring = spring<Float>(PressDamping, PressStiffness)
private val PressSpringOffset = spring<Offset>(PressDamping, PressStiffness)
private val TrackSpring = spring<Offset>(TrackDamping, TrackStiffness)

/**
 * 给玻璃件装上弹性按压：按下膨胀、拖动跟手、松手弹回。
 *
 * 用法 = 接在件的最外层（要连投影、玻璃面一起变换），例：
 * `Modifier.elasticPress().hazeGlassButton(...)`。事件在 **Initial pass 只读不消费**，
 * 件自己的 clickable 照常拿到点击。
 *
 * @param enabled 关掉时不动、也不接事件（禁用档）
 * @param maxGrowth 膨胀上限（见 [ElasticMaxGrowth]）；件越大取值越要小——
 *   组胶囊这种大件传 5dp 左右，涨幅才和原来的"1.05×微胀"同档
 * @param interactionSource 传了就把按下 / 松手连同**按下位置**发出去：玻璃片据此点起
 *   指尖那片光（见 [liquidGlassPane] 的 glow）
 */
@Composable
fun Modifier.elasticPress(
    enabled: Boolean = true,
    maxGrowth: Dp = ElasticMaxGrowth,
    interactionSource: MutableInteractionSource? = null
): Modifier {
    val lift = remember { Animatable(0f) }
    val pull = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val scope = rememberCoroutineScope()
    val growth = with(LocalDensity.current) { maxGrowth.toPx() }

    // 失能（或从失能恢复）时把两个通道收回原位：pointerInput 的循环会随 key 变化被取消，
    // 撤销时来不及走"松手"那条路径，膨胀会卡在半路
    LaunchedEffect(enabled) {
        if (!enabled) {
            lift.animateTo(0f, PressSpring)
            pull.animateTo(Offset.Zero, PressSpringOffset)
        }
    }

    return this
        .graphicsLayer {
            val longest = max(size.width, size.height)
            val swell = 1f + lift.value *
                min(ElasticMaxGrowthFraction, if (longest > 0f) growth / longest else 0f)
            val stretchX =
                if (size.width > 0f) abs(pull.value.x) / size.width * ElasticPullStretch else 0f
            val stretchY =
                if (size.height > 0f) abs(pull.value.y) / size.height * ElasticPullStretch else 0f
            // 缩放以层中心为原点（默认 transformOrigin）＝ FlClash 的"以面板中心放大"，
            // 故这里只补上被拽出去的那段平移
            scaleX = swell * (1f + stretchX)
            scaleY = swell * (1f + stretchY)
            translationX = pull.value.x
            translationY = pull.value.y
        }
        .pointerInput(enabled, interactionSource) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    // Initial pass + 不要求未被消费：槽位自己的 clickable 照常拿到事件，
                    // 这里只旁听（全程不 consume）
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val origin = down.position
                    val pointer = down.id
                    val press = PressInteraction.Press(origin)
                    interactionSource?.tryEmit(press)
                    scope.launch { lift.animateTo(1f, PressSpring) }

                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointer }
                        if (change == null) {
                            pressed = false
                            break
                        }
                        if (change.pressed) {
                            // 手指离按下点多远，玻璃就被拽出去多远（橡皮筋收着）
                            val limit = min(size.width, size.height) * ElasticPullLimit
                            val dragged = change.position - origin
                            scope.launch {
                                pull.animateTo(
                                    Offset(
                                        rubberBand(dragged.x, limit),
                                        rubberBand(dragged.y, limit)
                                    ),
                                    TrackSpring
                                )
                            }
                        } else {
                            pressed = false
                        }
                    }

                    // 松手：先把膨胀走完（FlClash 的 _liftSnap 阈值 0.975，这里等价于
                    // animateTo(1f) 的天然终点），再落回 0；pull 同时归零
                    interactionSource?.tryEmit(PressInteraction.Release(press))
                    scope.launch {
                        lift.animateTo(1f, PressSpring)
                        lift.animateTo(0f, PressSpring)
                    }
                    scope.launch { pull.animateTo(Offset.Zero, PressSpringOffset) }
                }
            }
        }
}

/**
 * FlClash `_rubberBand`：越拉越拉不动——位移总量趋近 [limit]，但永远到不了。
 * `pull = limit × (1 − 1/(|overshoot| × 0.55/limit + 1))`，符号随位移方向。
 */
private fun rubberBand(overshoot: Float, limit: Float): Float {
    if (limit <= 0f) return 0f
    val fraction = 1f - 1f / (abs(overshoot) * ElasticRubberSteepness / limit + 1f)
    return limit * fraction * if (overshoot < 0f) -1f else 1f
}

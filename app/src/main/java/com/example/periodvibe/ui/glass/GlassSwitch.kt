package com.example.periodvibe.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.example.periodvibe.ui.theme.isDarkTheme

// ----------------------------------------------------------------------------
// iOS 开关（按 Figma 组件库「iOS 26 Toggle (Liquid Glass)」逐档实测重制）：
//
// 静止（Selected=假/真, State=Default）：轨道 68×30、旋钮 38×25、内缩 2.5，
// 关位 2.5 / 开位 27.5 —— 折算到本工程沿用的 25dp 轨高即 **轨道 56×25、旋钮 32×21、
// 内缩 2、关位 2 / 开位 22**（比例逐项对齐：轨宽高比 2.27、旋钮高占轨高 0.83、
// 旋钮宽占轨宽 0.56）。旋钮本体是**不透明白**（文件里是 white→white 渐变填充）
// 加一道 0.5px 偏移 / 1px 模糊 / 3% 黑的发丝投影；轨道纯色。
//
// 动态（Selected=真, State=Pressed + 松手帧）：旋钮**原地胀成放大镜玻璃片**——
// 等比 1.56×（38×25 → 60×40，折算 32×21 → 50×33，比轨高还高、上下溢出轨道），
// 填 10% 白→#00FF66 的玻璃 + 白色内辉 + 12%→8% 的暗收边；轨道保持原色，
// 但在旋钮离开的那一侧多一道白色收边高光。松手后玻璃片**边收边滑**向目标侧，
// 落位凝实回不透明白 —— 途中"宽而透"的一帧就是那张动态参考图。
//
// 取色：开态绿仍用本工程既有的 iOS 令牌 sysGreen(#34C759)（与静态参考图实测的
// (52,199,89) 完全一致；文件那支自定义绿 #00CA48 不入令牌体系），关态轨道 = track 灰。
// ----------------------------------------------------------------------------
private val SwitchTrackWidth = 56.dp
private val SwitchTrackHeight = 25.dp
private val SwitchKnobWidth = 32.dp
private val SwitchKnobHeight = 21.dp
private val SwitchKnobInset = 2.dp

/** 触控热区高：视觉轨道只有 25dp，点击区补到 44dp（= 行最小高，不撑高行） */
private val SwitchTouchHeight = 44.dp

/** 按下胀成玻璃片的等比放大（文件 38×25 → 60×40 = 1.56×） */
private const val SWITCH_LENS_SCALE = 1.56f

/** 玻璃片填充不透明度：静止 1（不透明白），满胀 0.42（轨道色透上来读作浅绿玻璃） */
private const val SWITCH_LENS_ALPHA = 0.42f

/** 开关形状（全圆胶囊；轨道与旋钮共用一份，避免逐帧构造 Shape） */
private val SwitchShape = RoundedCornerShape(50)

/** 拨动弹簧：damping 1.0 / stiffness 500（≈ 预览 makeSpring(response 0.28)） */
private val SwitchSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 500f
)

/** 胀起弹簧：damping 0.72（到位带一点回弹，"液体"读感）/ stiffness 700 ≈ response 0.3 */
private val SwitchLensSpring = spring<Float>(
    dampingRatio = 0.72f,
    stiffness = 700f
)

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** 开态轨道色（默认主色；设置页传系统绿） */
    trackColorOn: Color = MaterialTheme.colorScheme.primary,
    /** 关态轨道色（默认 surfaceVariant；设置页传它自己的 track 色） */
    trackColorOff: Color = MaterialTheme.colorScheme.surfaceVariant
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) trackColorOn else trackColorOff,
        animationSpec = tween(200),
        label = "appleSwitchTrack"
    )
    // 按下胀起（玻璃片）：独立进度，松手后 rememberPressState 还会保持 120ms，
    // 正好覆盖 Release → onClick 的间隙——玻璃片收束与旋钮换边同拍，不会先凝实再滑动
    val interaction = remember { MutableInteractionSource() }
    val pressed = rememberPressState(interaction)
    val lensProgress = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        lensProgress.animateTo(
            targetValue = if (pressed) 1f else 0f,
            animationSpec = SwitchLensSpring,
            initialVelocity = lensProgress.velocity
        )
    }
    val lens = lensProgress
    // 单一进度驱动（0 = 关 / 1 = 开）：位置与形变同源；换向时新动画继承当前速度。
    // 所有派生量（行进位置 / 胀形 / 填充淡出 / 边光）都只在布局与绘制期读
    // progress / lensProgress 的值，拨动动画期间整棵开关只重排重绘、不重组
    val progress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        progress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = SwitchSpring,
            initialVelocity = progress.velocity
        )
    }
    // 玻璃片参数（参考稿 Pressed 变体原参数：磨砂柔化——填充乳白、内辉柔、收边一道暗线）。
    // 此前跟随「设置 → 外观 · 玻璃效果」在 regular / clear 间切换，该设置项已取消
    // （全站单一玻璃基材，见 ui/components/GlassAppearance.kt），这里固定用 regular 档参数
    val lensGlowAlpha = 0.35f
    // 玻璃片：等比胀大（围绕旋钮中心——layer 以中心为原点缩放，中心不动、左缘自动
    // 回退半个增量，与"knobLeft 减去胀量一半"的写法逐帧等价）+ 填充转半透明
    Box(
        modifier = modifier
            .size(width = SwitchTrackWidth, height = SwitchTouchHeight)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 轨道与旋钮是**并列的两层**，不是父子：轨道盒只有 25dp 高，若把旋钮放进去，
        // 父约束会把胀起的玻璃片（33dp）夹回 25dp——层高由外层触控盒（44dp）给
        Box(
            modifier = Modifier
                .size(width = SwitchTrackWidth, height = SwitchTrackHeight)
                .align(Alignment.Center)
                .drawBehind {
                    // 轨道色是 animateColorAsState 的值：绘制期读，换色动画期间不重组
                    drawRoundRect(color = trackColor, cornerRadius = CornerRadius(size.height / 2f))
                }
                .drawWithContent {
                    drawContent()
                    // 按下时旋钮离开的那一侧闪过一道白色收边（参考稿 Pressed 变体：
                    // 白→透明的 2.5px 描边），随胀起淡入淡出
                    val lensV = lens.value
                    if (lensV > 0.01f) {
                        val w = size.width
                        drawRoundRect(
                            brush = if (checked) {
                                Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.5f * lensV), Color.Transparent), startX = 0f, endX = w * 0.4f)
                            } else {
                                Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.5f * lensV)), startX = w * 0.6f, endX = w)
                            },
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = CornerRadius(size.height / 2f),
                            topLeft = Offset(0.5f, 0.5f),
                            size = Size(w - 1f, size.height - 1f)
                        )
                    }
                }
        )
        Box(
            modifier = Modifier
                // align(CenterStart) 定死"左缘贴盒左、纵向居中"的基准，offset 才是从
                // 轨道左缘起算的位移；外层触控盒是 Center，不给基准的话旋钮会先居中
                // 再被 offset 推一次（开态会歪出去半个旋钮）。
                // lambda 形态的 offset：位置在**布局期**读 progress，拨动期间只重排
                .align(Alignment.CenterStart)
                .offset {
                    val restLeft = lerp(
                        SwitchKnobInset,
                        SwitchTrackWidth - SwitchKnobInset - SwitchKnobWidth,
                        progress.value
                    )
                    IntOffset(restLeft.roundToPx(), 0)
                }
                .size(width = SwitchKnobWidth, height = SwitchKnobHeight)
                // 胀成玻璃片：等比 1.56× 放大在 layer 里读 lensProgress（绘制期），
                // 投影与填充跟着一起胀
                .graphicsLayer {
                    val lensV = lens.value
                    val scale = 1f + (SWITCH_LENS_SCALE - 1f) * lensV
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = 1.dp,
                    shape = SwitchShape,
                    spotColor = Color.Black.copy(alpha = 0.14f),
                    ambientColor = Color.Black.copy(alpha = 0.14f)
                )
                // 旋钮回到设计稿的白药丸：**不透**的纯白 + 发丝影。
                // 试过玻璃化（半透明白 + 边光）：32×21 的小件一透，白色就被轨道染成淡绿/浅灰，
                // 边缘还多出收边线，整颗旋钮反而糊了一层——小尺寸下"白得干净"比"像玻璃"好看。
                // 按下时整体淡到 42%（原稿的"半透明玻璃片"）——alpha 在绘制期读
                .drawBehind {
                    val lensV = lens.value
                    drawRoundRect(
                        color = Color.White.copy(alpha = 1f - (1f - SWITCH_LENS_ALPHA) * lensV),
                        cornerRadius = CornerRadius(size.height / 2f)
                    )
                }
                .drawWithContent {
                    drawContent()
                    // 玻璃片的白色内辉与收边（参考稿的 inset 0 1px 0 白 + 12%→8% 描边；
                    // 通透档内辉更亮、收边换白亮线——见上面的档位参数）
                    val lensV = lens.value
                    if (lensV > 0.01f) {
                        val topStop = size.height * 0.55f
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = lensGlowAlpha * lensV),
                                1f to Color.Transparent,
                                startY = 0f,
                                endY = topStop
                            ),
                            size = Size(size.width, topStop)
                        )
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.12f * lensV),
                                    Color.Black.copy(alpha = 0.08f * lensV)
                                )
                            ),
                            style = Stroke(width = 1.dp.toPx()),
                            cornerRadius = CornerRadius(size.height / 2f),
                            topLeft = Offset(0.5f, 0.5f),
                            size = Size(size.width - 1f, size.height - 1f)
                        )
                    }
                }
        )
    }
}

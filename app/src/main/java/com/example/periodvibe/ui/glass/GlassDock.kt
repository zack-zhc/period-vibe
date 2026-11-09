package com.example.periodvibe.ui.glass

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassDefaults
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.GlassTransformPivot
import dev.chrisbanes.haze.glass.GlassTransformTarget
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.RefractionProfile
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect

/** 底部栏里所有弹簧量的统一类型（[Animatable] 的 float 特化） */
private typealias FloatAnimation = Animatable<Float, AnimationVector1D>

// ============================================================================
// 宿主底栏（手机）= 悬浮液态玻璃胶囊 + **会放大并点亮内容的滑动透镜**。
//
// 形态按 FlClash 的底栏重做（lib/ui/navigation_dock.dart 的 FloatingNavigationBar），
// 材质仍走本应用的 haze 玻璃（FlClash 那边是它自研的 Impeller 液态玻璃 shader）。
// 逐条对应、参数取 FlClash 原值：
//
// 1. **放大透镜**：选中项不是"一格底色"，而是一枚在栏内滑动的玻璃片——**它把底下那项
//    内容放大 16%（`_lensMagnify`）并染成主色**，栏里其余项照旧素色。内容因此要画
//    **两遍**：一遍裁在透镜之外（原尺寸、正常配色），一遍裁在透镜之内（放大、主色）——
//    即 FlClash 的 items(_LensPart.outside) / items(_LensPart.inside)。
// 2. **按下即出发 + 拖动换项 + 甩手投掷**：按下当帧透镜就从当前项出发（不等抬手）；
//    横向拖动时透镜**跟着手指连续走**（不是一格一格跳），越过项边界就换按压项并给一次
//    触感；快速甩手时按 100ms 的投影（`_flingProjection`）最多多带一格。
// 3. **果冻**：透镜飞行途中按自身速度横向拉伸、纵向压扁（`_jellyStretch` 0.2 /
//    `_jellySquash` 0.15 / 长宽比 1.4），反向刹车时额外压一下。
// 4. **整条膨胀**：按下整条胶囊膨胀 `1 + min(1/4, 16dp/长边)`；手指拖出栏外时按橡皮筋
//    把栏横向拉长一点（`_pullLimit` 7/32、`_pullStretch` 0.5）。
// 5. **指下光晕**：手指处渗出一团光（峰值 6%、半径 28dp），松手时摊平成一层薄光再淡出。
// 6. **手势与语义分离**：整条栏统一接原始指针（FlClash 的 Listener），**各标签不再自己
//    挂手势**——"拖动换项"要求整条栏是一个手势；标签只保留语义（role=Tab / selected / onClick）。
//
// 几何沿用本应用实测档（胶囊高 62 / 内容高 54 / 边距 21 / 距底 0——贴在导航条 inset
// 上沿，即 edge-to-edge 允许的最低位置 / 封顶 275dp），
// 透镜口径改用 FlClash 的规则：**透镜 = 节距 + 两侧各 4dp**（`_dockLayout`）——
// 比原先 Figma 稿的"外扩 2dp"宽一档（稿里 Selection 层是 `inset 0 -2px`）。
//
// 抬起后的透镜在 FlClash 是 `LiquidGlassStyle.lens`（一片**清透镜**，自带折射）。
// 本应用的玻璃走 haze，材质只能折射**页面**（采样源是 Source），没法在栏内部再折一次栏体，
// 故这一档用本地的玻璃语汇近似：内缘亮线 + 极淡底色 + 一层小投影，读作"一枚玻璃片被抬起来"。
// **放大 16% 与染主色这两件事是照搬的**，也是这条栏在 FlClash 里最显眼的特征。
//
// API 31/32 无 AGSL：玻璃自动降级为着色 + 边缘光（无模糊/折射），透镜那层是自绘的，不受影响。
// ============================================================================

/** 胶囊高（FlClash `_barHeight` 62 = 内容 54 + 上下出血各 4） */
private val BarHeight = 62.dp

/** 内容四周留白（FlClash `_barPadding` 4）：同时是透镜相对标签格的外扩量 */
private val BarPadding = 4.dp

/** 胶囊距屏边（FlClash `_edgeMargin` 21） */
private val BarSideMargin = 21.dp

/**
 * 胶囊距底的悬浮间隙：0 = 贴在导航条 inset 的上沿。
 *
 * 这是 edge-to-edge 允许的**最低**位置：inset 之内（手势条 / 三键导航那块）是系统的
 * 手势区，交互元素伸进去既会被系统抢走触摸、又违反"关键 UI 保持可点"的规则；
 * 再往上留白（此前是 12dp）就只是悬浮审美，不是安全边界。玻璃的投影画在栏体之外，
 * 落进 inset 区域不受影响。
 */
private val CapsuleGap = 0.dp

/**
 * 主档胶囊宽度上限 275dp（本应用实测档）。
 *
 * FlClash 的底栏最多 5 项、按屏宽平分也到不了这个宽；本应用只有 3 项，不封顶时 443dp
 * 折叠屏外屏上单元格宽高比会到 1.78，透镜从"椭圆"读成"长胶囊"（端部两个大圆头被稀释）。
 */
private val CapsuleMaxWidth = 275.dp

/** 标签格高（= 62 − 2×4） */
private val TabHeight = 54.dp

/** 标签图标 28dp（Material 字形画幅比 SF Symbol 小一档，28dp 盒才等重） */
private val TabIconSize = 28.dp

/** 标签文案 10.5sp、行高 13sp（Figma 文案 10pt / 行高 12 的比例） */
private val TabLabelSize = 10.5.sp

/** 紧凑档（手机横屏 / 矮窗）：图标与文案横排 */
private val CompactTabHeight = 38.dp

/**
 * 紧凑档的胶囊总高 = 内容 38 + 上下各 4 的出血。
 *
 * 竖屏那档是 62 = 内容 54 + 8；横屏若继续用 62，内容只有 38，选中片上下会各空出
 * 12dp，读起来"栏很高、片子很矮"。高度跟着内容走，栏体才裹得住那枚胶囊。
 */
private val CompactBarHeight = CompactTabHeight + BarPadding * 2
private val CompactIconSize = 18.dp
private val CompactIconLabelGap = 9.dp
private val CompactLabelSize = 13.sp
private val CompactTabHPadding = 11.dp

/** 全圆（半径取半高） */
private val CapsuleShape = RoundedCornerShape(50)

/**
 * 透镜里那份内容相对透镜轮廓的内收量。
 *
 * 透镜玻璃的边缘是羽化的（haze `edgeSoftness`），最后约 4dp 从玻璃色渐隐到栏体；内容若按
 * 硬轮廓裁，就会从这圈羽化边里透出来（放大后的邻项图标在透镜沿上露一条）。内收这一档，
 * 内容刚好停在羽化带以内。
 */
private val LensRimInset = 4.dp

// ---- FlClash 的动力学参数（数值原样搬） ----

/** 透镜抬起时把内容放大多少（`_lensMagnify`） */
private const val LensMagnify = 0.16f

/** 透镜抬起时每侧向外长多少 dp（`_lensGrowth`） */
private const val LensGrowthDp = 8f

/** 果冻长宽比（`_jellyAspect`）：横向拉多少，纵向就压 1.4 倍 */
private const val JellyAspect = 1.4f

/** 整条膨胀的比例上限 1/4 与绝对上限 16dp（`_pressGrowth × 2` / `_maxPressGrowth`） */
private const val PressGrowth = 0.25f
private const val MaxPressGrowth = 16f

/** 拉出栏外的橡皮筋上限（短边 7/32）与拉伸系数（`_pullLimit` / `_pullStretch`） */
private const val PullLimit = 7f / 32f
private const val PullStretch = 0.5f
private const val RubberSteepness = 0.55f

/**
 * 指下光晕：半径 28dp、摊开时长 3 倍、峰值 7%。
 *
 * 配比**不是** FlClash 的 7:3（七成摊平成整条栏的薄光）。原因：本应用浅色档栏体本身压在
 * 243（页面 242），一层 4% 的加色白就能把整条栏顶到 254——按下去读成"一块白板"，
 * 而不是"玻璃被点亮"。所以摊平那成活压到 18%（+3/255，只让整条栏微微暖一下），
 * 亮度主要落在指下热点（中心 +14，28dp 内衰减完）：光留在手指底下才像光。
 * 颜色仍是写死的白光——玻璃上的高光是白光，不跟主题走。
 */
private const val GlowReachDp = 28f
private const val GlowGrowth = 3f
private const val GlowPeak = 0.07f
private const val GlowWash = 0.18f

/** 果冻输入：速度 3 格/秒拉满、刹车 25 格/秒² 压满（`_jellySpeed` / `_jellyBrake`） */
private const val JellySpeed = 3f
private const val JellyStretch = 0.2f
private const val JellyBrake = 25f
private const val JellySquash = 0.15f

/** 甩手投掷的投影时长（`_flingProjection` 100ms） */
private const val FlingProjectionSeconds = 0.1f

/**
 * 抬起落回的门槛（`_liftSnap`）：抬手时若还没升到这个位置，先把升的动作走完再落，
 * 免得"升一半就往下掉"读成抽搐（FlClash 的 `_liftRelease` 在本实现里不需要：
 * `lensCenter.animateTo` 返回即已到位，落地那两行不再额外判距离）。
 */
private const val LiftSnap = 0.975f

/** 拖出栏外的橡皮筋上限系数（`_overdrag`） */
private const val OverDrag = 0.35f

// ---- 透镜 shader 的光学参数（FlClash `LiquidGlassStyle.lens` / `.lensContent` 原值） ----

/** 抬起透镜 = **凸起清透镜**：折射取负（向外折）、斜面 5.5dp、色散 6.5dp */
private const val LensRefractionDp = -4.3f
private const val LensBevelDp = 5.5f
private const val LensDispersionDp = 6.5f
private const val LensRim = 0.75f
private const val LensRimWidthDp = 1.6f
private const val LensHairline = 0.12f
private const val LensEndShade = 0.045f

/** 放大内容那层 = **凸透镜**：折射取正（从边上最深）、斜面 11.2dp、色散 3.6dp */
private const val ContentRefractionDp = 14f
private const val ContentBevelDp = 11.2f
private const val ContentDispersionDp = 3.6f

/** 深色档透镜提亮（`lens` / `lensContent` 在深色档都是 1.33） */
private const val LensBrightnessDark = 1.33f

// ---- 栏体材质：FlClash `LiquidGlassStyle.pill` 档（那个工厂只覆盖这几项，折射/斜面是继承的默认） ----

/** 霜化比例：72% 取自雾化的那一档、另 28% 保留清晰（FlClash `haze: 0.72`） */
private const val HazeShare = 0.72f

/** 雾化那一档的模糊半径（FlClash `hazeBlur: 15.6`） */
private val HazeBlur = 15.6.dp

/** 折射深度 / 斜面宽（FlClash 的默认 60 / 20，pill 档未覆盖、随继承） */
private val PillRefractionDp = 60.dp
private val PillBevelDp = 20.dp

// ---- 弹簧：FlClash 的 SpringDescription → Compose ----
// `withDurationAndBounce(duration: T, bounce: b)` 按 (2π/T)² 折刚度、阻尼比取 (1 − b)。

/** 按压弹簧（`_pressSpring`）：膨胀与拉回共用，带一点回弹 */
private val PressSpring = spring<Float>(dampingRatio = 0.593f, stiffness = 311f)

/** 透镜换项的飞行弹簧（`_travelSpring` 400ms / bounce 0.15） */
private val TravelSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 247f)

/** 透镜跟手弹簧（`_followSpring`）：手指每动一下都重新瞄准，透镜带惯性跟上 */
private val FollowSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 1024f)

/** 抬起弹簧（`_liftSpring` 250ms，无回弹） */
private val LiftSpring = spring<Float>(dampingRatio = 1f, stiffness = 632f)

/** 果冻弹簧（`_jellySpring`：stiffness 100 / damping 0.4）——低阻尼，形变有肉感 */
private val JellySpring = spring<Float>(dampingRatio = 0.4f, stiffness = 100f)

/** 光晕进 / 出（`_glowInSpring` 100ms、`_glowOutSpring` 500ms） */
private val GlowInSpring = spring<Float>(dampingRatio = 1f, stiffness = 3948f)
private val GlowOutSpring = spring<Float>(dampingRatio = 1f, stiffness = 158f)

/** 拉出栏外的跟手弹簧（`_trackSpring` 120ms） */
private val TrackSpring = spring<Float>(dampingRatio = 1f, stiffness = 2742f)

/** materialize 入场：550ms cubic-bezier(0.2, 0, 0, 1) */
private const val BAR_ENTER_MS = 550
private val BarEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** 标签文案的系统字号放大上限（胶囊是固定尺寸图形） */
private const val TAB_LABEL_FONT_SCALE_CAP = 1.3f

private data class DockMetrics(
    val pitch: Float,
    val lens: Float,
    val inset: Float,
    val height: Float
) {
    /** 第 [index] 项（可为小数 = 连续位置）的透镜中心 x */
    fun lensCenter(index: Float): Float = inset + (index + 0.5f) * pitch

    /** 栏内坐标手指 x → 连续项位置；越过两端按橡皮筋收着 */
    fun positionAt(x: Float, count: Int, barPadding: Float): Float {
        val raw = (x - barPadding - inset) / pitch - 0.5f
        val last = (count - 1).toFloat()
        return when {
            raw < 0f -> rubberBand(raw, OverDrag)
            raw > last -> last + rubberBand(raw - last, OverDrag)
            else -> raw
        }
    }

    /** 连续位置 → 项号（四舍五入，夹在两端） */
    fun indexAt(position: Float, count: Int): Int =
        position.roundToInt().coerceIn(0, count - 1)
}

/** FlClash `_dockLayout` */
private fun dockMetrics(span: Float, count: Int, height: Float, padding: Float): DockMetrics {
    if (count <= 0) return DockMetrics(pitch = 1f, lens = 1f, inset = padding, height = height)
    if (count == 1) {
        return DockMetrics(pitch = span - padding * 2, lens = span, inset = padding, height = height)
    }
    val pitch = (span - padding * 2) / count
    return DockMetrics(pitch = pitch, lens = pitch + padding * 2, inset = padding, height = height)
}

/** FlClash `_rubberBand`：越拉越拉不动，位移总量趋近 [limit] 但到不了 */
private fun rubberBand(overshoot: Float, limit: Float): Float {
    if (limit <= 0f) return 0f
    val fraction = 1f - 1f / (abs(overshoot) * RubberSteepness / limit + 1f)
    return limit * fraction * sign(overshoot)
}

/** FlClash `_saturate`：把 [0,∞) 软饱和到 [0,1) */
private fun saturate(value: Float): Float = 1f - 2f / (exp(2f * value) + 1f)

/**
 * 栏体胶囊在"**内容坐标系**"里的轮廓。
 *
 * DockSurface 的内容层比栏体四周各小 [BarPadding]（4dp）——这也是 FlClash 的分法：它的
 * 透镜/标签都放在 `_barPadding` 的内边距里，选中片因此离玻璃边沿还有 4dp 白边，
 * 而不是贴着栏沿（见 `_dockLayout` 与那层 `Padding(EdgeInsets.all(_barPadding))`）。
 * 所以把矩形四周各外扩 [pad]、半径取 (h + 2·pad)/2 就正好是栏体那道胶囊。
 * 栏体不再整块 clip 之后，标签与指下光晕靠它裁回胶囊内。
 */
private fun dockCapsulePath(size: Size, pad: Float): Path = Path().apply {
    if (size.width <= 0f || size.height <= 0f) return@apply
    val rect = Rect(-pad, -pad, size.width + pad, size.height + pad)
    addRoundRect(RoundRect(rect, CornerRadius(rect.height / 2f)))
}

/**
 * 透镜的胶囊路径。
 *
 * [corner] 缺省是"半径 = 高度一半"的正圆胶囊（静止态的透镜底色就是它）；抬起来之后
 * 那枚透镜被 `graphicsLayer` **非等比**放大，圆头变成椭圆，调用方要把同一对半径传进来
 * （见 DockSurface 的 `lensCorner`）。
 */
private fun lensPath(
    rect: Rect,
    corner: CornerRadius = CornerRadius(rect.height / 2f)
): Path = Path().apply {
    if (rect.width <= 0f || rect.height <= 0f) return@apply
    addRoundRect(RoundRect(rect, corner))
}

@OptIn(ExperimentalHazeApi::class)
@Composable
fun GlassDock(
    items: List<GlassDockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    hazeState: HazeState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkTheme()
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    // 栏体材质 = **FlClash 的 pill 档**（lib/ui/liquid_glass.dart 的 `LiquidGlassStyle.pill`）：
    // 半程霜化（72% 取自 15.6dp 的模糊、另 28% 保留清晰）+ 高饱和 + **中性浅灰** tint；
    // 外面再套本应用自己的玻璃基材档——regular / clear 的镜面、边影、剖面不同，两档依旧有意义。
    //
    // 与原来的差别（原来 = appGlassBase + surface 垫底 + surface@16% tint）：
    // - **不再垫 backgroundColor**：垫了实底就等于把栏刷成一条与页面同色的实心条，
    //   "内容从玻璃下滚过"的玻璃感全没了（FlClash 的 pill 也不垫，本应用对悬浮底栏的判断一致）；
    // - **霜化不再全糊**：depth 0.72 保住 28% 的清晰度，栏体因此能透出背后的形——这是它
    //   与"整片模糊"最直观的区别；
    // - **饱和 2.1 / 对比只留 0.15**：FlClash 那条栏在浅底上比周围明显更"浓"，靠的是饱和；
    //   但对比一高（原来 0.4）就会把 242 的页面顶到 255，栏体读成"一片纯白"；
    // - **tint 是灰的、不是白的**：`0x8CD8D7DD`（55% 的 #D8D7DD）。FlClash 的 pill 比页面
    //   **灰一档**——真机实测 (235,233,236) 压 (250,248,249)；我们现在压在 (242,241,246)
    //   页面上是 (234,233,236)，同一个关系。深色档仍取 `surfaceContainerHighest@48%`
    //   （FlClash 深色档 pill 的值，压在纯黑页面上 ≈ (26,26,27)，与原实测 (31,31,31) 同档）。
    //
    // 这一档只属于底栏：其余玻璃件（顶栏 / 按钮 / 警示框 / 抽屉）仍旧走 appGlassBase，
    // 材质、tint、对比都不动。
    // 档位：普通 = FlClash 标准（整片均匀霜化），通透 = FlClash 极致（留 28% 清晰 + 边缘拆色）。
    // 底栏这一层自己写死了 pill 档的 depth/blur，故 depth 单独按档位取——
    // FlClash 的 `_standard` 正是把 haze 摊成"一整个 blur"。
    val tier = LocalGlassTier.current
    val frost = if (tier == Settings.GlassEffect.CLEAR) HazeShare else 1f
    val base = appGlassBase()
    val glassStyle = remember(base, isDark, frost, tier, colors.surfaceContainerHighest) {
        base.then {
            shape(CapsuleShape)
            optics(
                GlassDefaults.optics.copy(
                    depth = OpticalSizeValue.Fixed(frost),
                    blurRadius = OpticalSizeValue.Fixed(HazeBlur),
                    refractionDisplacement = PillRefractionDp,
                    refractionProfile = RefractionProfile.Edge(PillBevelDp)
                )
            )
            // 浅色档：**比页面灰一档的玻璃**，而不是一片白。FlClash 的 pill 压在浅灰页面上
            // 实测 (235,233,236)（页面 (250,248,249)），它靠的是"低 tint + 低对比"，让栏体
            // 跟着页面走；我们原来 58% 白 + 对比 0.4 把 242 的画面直接顶到 255，才显得
            // "纯白、发亮"。这档只属于底栏（其余玻璃件仍走 appGlassBase），tint 换中性浅灰、
            // 对比降到 0.15，白点也不额外提——目标：压在 (242,241,246) 页面上 ≈ (232,231,236)。
            // 栏体要"透"：tint 压到 12%（普通）/ 6%（通透），对比几乎归零，白点也收到 0.05——
            // 之前 55% 的灰 + 对比 0.15 会把栏体刷成一块固定的灰板（页面是 242，栏体恒为 234），
            // 背后的东西一律看不见。现在栏体的色**跟着页面走**：压上去只比页面深 1–2 级，
            // 形靠发丝边 + 投影 + 选中片撑，像一片玻璃而不是一块漆。
            tint(
                when {
                    isDark -> colors.surfaceContainerHighest.copy(alpha = 0.30f)
                    tier == Settings.GlassEffect.CLEAR -> Color(0x0FD8D7DD)
                    else -> Color(0x1FD8D7DD)
                }
            )
            contrast(if (isDark) -0.2f else if (tier == Settings.GlassEffect.CLEAR) 0.01f else 0.02f)
            whitePoint(if (isDark) -0.08f else 0.05f)
            // FlClash 浅色档是 saturation 2.1，haze 的 chromaMultiplier 上限是 2（超了直接抛
            // IllegalArgumentException，实测踩过），故取上限 2；深色档 1.925 原值即可
            chromaMultiplier(if (isDark) 1.925f else 2f)
            // pill 的 rim 0.35（深色）/ hairline 0.35（浅色）都落在"贴边一道收边"上，
            // haze 这边的对应物是 edgeShadow
            edgeShadow(Color.Black.copy(alpha = if (isDark) 0.26f else 0.14f))
        }
    }

    // **AGSL 液态玻璃**（API 33+）：栏体与按钮、动作组走同一套 shader。
    //
    // 材质 = FlClash `LiquidGlassStyle.pill` 原值：
    // - tint 浅色 `0x93F4F4F4`（58% 的 #F4F4F4）/ 深色 `surfaceContainerHighest@0.48`；
    //   注意方向——#F4F4F4 比页面（242）**亮一档**，所以这条栏读作"比页面略亮的玻璃"；
    //   之前用的 12% `#D8D7DD` 比页面暗，栏体反而是"比页面灰一档的一块"，方向就错了；
    // - **72% 雾化 + 28% 清晰**两路混合（`haze: 0.72` / `hazeBlur: 15.6dp`）：
    //   栏下滚过的内容有一成多还能认出字形，这正是 FlClash 那条栏"透"的来源；
    //   标准档按 FlClash `_standard` 摊成整片雾化（sharpShare 0），通透档才留三成清晰；
    // - 饱和 2.1 / 1.925、斜面 20dp、折射 60dp（pill 继承的默认）、边取栏体档；
    // - contrast = 0：pill 档本身不写（= 0），栏里没有正文，字都在标签层上。
    val barPaneStyle = remember(isDark, tier, colors.surfaceContainerHighest) {
        GlassPaneStyle(
            tint = if (isDark) {
                colors.surfaceContainerHighest.copy(alpha = 0.48f)
            } else {
                Color(0x93F4F4F4)
            },
            frost = HazeBlur,
            refraction = PillRefractionDp,
            bevel = PillBevelDp,
            saturation = if (isDark) 1.925f else 2.1f,
            sharpShare = if (tier == Settings.GlassEffect.CLEAR) 0.28f else 0f,
            contrast = 0f,
            dispersion = if (tier == Settings.GlassEffect.CLEAR) 2.dp else 0.dp,
            rim = LiquidGlassRim.bar(isDark)
        )
    }

    // **清透镜**的玻璃材质（FlClash `LiquidGlassStyle.lens`）：栏体是糊的、透镜里是清楚的——
    // 这层"霜化 vs 通透"的对比才是 FlClash 那条底栏的身份（它的 lens 档 blur: 0）。
    // haze 这边的两件事要关掉：
    // 1) **不糊**：blurRadius 固定 0，透镜直接取页面的清晰像素（haze 的玻璃是按件取源，
    //    所以这枚小透镜拿到的是它自己底下那段页面，不是栏体）；
    // 2) **不让 haze 自己折射**：折射 / 色散 / 边缘光全部交给 AGSL 透镜
    //    （参数取 FlClash 原值，见 LensRefractionDp 那一组），两处叠着会互相抵消。
    // backgroundColor 取透明：opaque 的 backgroundColor 会整块顶替掉采样内容（见 FrostedTopBar
    // 的说明），那样就成了一张实色片而不是清透镜。
    val lensGlassStyle = remember(isDark) {
        GlassStyle {
            shape(CapsuleShape)
            backgroundColor(Color.Transparent)
            // 透镜是**栏面之上另一片玻璃**：一点白 tint 让它在白栏上也读得出"多了一层"。
            // 浅色档只留 3%：透镜背后就是 242 的浅页面，10% 白 + whitePoint 0.20 + 0.30 的
            // specular 会把整片推到 254（实测），读成"贴了一块白片"而不是玻璃。
            // 深色档仍要 24%：它采的是**页面**（纯黑），不垫这点白就比栏体还暗，
            // 读成一块凹下去的洞。
            tint(if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.03f))
            optics(
                GlassOptics(
                    refractionStrength = 0f,
                    refractionHeightFraction = 0f,
                    refractionDisplacement = 0.dp,
                    refractionProfile = RefractionProfile.Edge(0.dp),
                    depth = OpticalSizeValue.Fixed(1f),
                    blurRadius = OpticalSizeValue.Fixed(0.dp),
                    refractionDetailIntensity = 0f,
                    refractionFoldStrength = 0f
                )
            )
            // 白点：浅色档归零。透镜内部因此落到 ≈246（栏体同档），"像不像玻璃"
            // 改由边缘（AGSL 发丝线 + 下面这层内影 + 外侧投影）承担，不再靠整片发白。
            whitePoint(if (isDark) 0.10f else 0f)
            chromaMultiplier(1.2f)
            contrast(if (isDark) 0.05f else 0f)
            // 浅色档的边要硬一点：haze 默认 1.4dp 的羽化会把那圈发丝线也一起糊掉。
            edgeSoftness(if (isDark) 1.4.dp else 0.8.dp)
            // 浅色档的 specular / ambient 是另一路"整片提亮"：0.30 / 0.20 在纯色页面上
            // 会均匀加亮 ≈6/255，和 tint、whitePoint 叠起来就是那块白片。收到 0.10 / 0.08，
            // 只留一点点"玻璃有体"的暗示。
            specularIntensity(if (isDark) 0.30f else 0.10f)
            ambientResponse(if (isDark) 0.20f else 0.08f)
            // 贴边内影：透镜是**栏面之上另一片玻璃**，靠这道窄影把它的轮廓从栏体上分出来。
            // 早先按 haze 默认的 ≈10% 黑显式关掉过（那档在实机上是"透镜四周挂一圈灰"）；
            // 浅色档收到 5%、深色档 15%，只做"收边"不做"发灰"。
            edgeShadow(Color.Black.copy(alpha = if (isDark) 0.15f else 0.05f))
        }
    }

    // ---- 透镜 / 交互状态：全部走 Animatable，值时**只在绘制期读**，不触发重组 ----
    val lensCenter = remember { Animatable(0f) }
    val lensWidth = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val jelly = remember { Animatable(0f) }
    val glow = remember { Animatable(0f) }
    val glowSpread = remember { Animatable(1f) }
    val swell = remember { Animatable(0f) }
    val stretch = remember { Animatable(0f) }

    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    var glowAt by remember { mutableStateOf(Offset.Zero) }
    var metrics by remember { mutableStateOf<DockMetrics?>(null) }
    var ready by remember { mutableStateOf(false) }

    // 手势闭包要读**当前**的选中项与导航回调，不能吃创建 pointerInput 那一刻的快照：
    // 那个闭包的 key 只有 metrics，切 tab 不会重建它——实测踩过：启动时停在首页，
    // 之后"点回首页"永远被判成"已经在首页"（提交判断 `target != selectedIndex`）而整条丢掉
    val selectedNow by rememberUpdatedState(selectedIndex)
    val selectNow by rememberUpdatedState(onSelect)

    // 液态透镜（AGSL）：不支持（API 31/32）或编译失败时返回 null，下面落回自绘近似。
    // 两枚独立实例——同一份 AGSL 程序、两套 uniform（栏体那层 / 放大内容那层），
    // 同一个 shader 对象没法在一帧里同时持有两套值。
    val barLens = rememberLiquidLens()
    val lensForContent = rememberLiquidLens()
    // FlClash 里"透镜内那份内容再折一次"只在极致档（navigation_dock.dart 的 `warp: ultra`）：
    // 标准档没有那层透镜，改用提亮补回来。本应用对应成 contentLens = null。
    val contentLens = if (tier == Settings.GlassEffect.CLEAR) lensForContent else null

    // 透镜矩形（**内容坐标系**，px）：绘制期算，不触发重组。
    // 果冻 = 横拉 (1 + jelly)、纵压 (1 − jelly×1.4)；栏体那层用时要往下移一档内容边距
    // （胶囊 62dp 里内容 54dp 居中，差 (62−54)/2 = 4dp = BarPadding）
    val lensRectAt: () -> Rect = {
        val m = metrics
        if (m == null || lensWidth.value <= 0f) {
            Rect.Zero
        } else {
            val growPx = LensGrowthDp * density.density * 2f * lift.value
            val w = (lensWidth.value + growPx) * (1f + jelly.value)
            val h = (m.height + growPx) * (1f - jelly.value * JellyAspect)
            val cx = lensCenter.value
            Rect(cx - w / 2f, (m.height - h) / 2f, cx + w / 2f, (m.height + h) / 2f)
        }
    }

    // materialize 入场（§12）：缩放与不透明度一起到位，读作"一条玻璃到场"而非普通淡入
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterProgress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(BAR_ENTER_MS, easing = BarEnterEasing),
        label = "bottomBarEnter"
    )

    // 换项 / 首帧就位：透镜滑到选中项。首帧 snapTo 不播动画——否则入场会读成
    // "透镜从左侧长出来"。按下期间由手势接管，不抢。
    LaunchedEffect(selectedIndex, metrics) {
        val m = metrics ?: return@LaunchedEffect
        val target = m.lensCenter(selectedIndex.toFloat())
        if (!ready) {
            lensCenter.snapTo(target)
            lensWidth.snapTo(m.lens)
            ready = true
            return@LaunchedEffect
        }
        if (pressedIndex == null) {
            launch { lensWidth.animateTo(m.lens, TravelSpring, initialVelocity = lensWidth.velocity) }
            lensCenter.animateTo(target, TravelSpring, initialVelocity = lensCenter.velocity)
        }
    }

    // 果冻：按透镜自身速度与刹车量驱动（FlClash 在 ticker 里算，这里逐帧采样）。
    // 速度取"格/秒"，与 `_jellySpeed` 同量纲。
    LaunchedEffect(metrics) {
        val m = metrics ?: return@LaunchedEffect
        var lastVelocity = 0f
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val velocity = lensCenter.velocity / m.pitch
                val dt = if (lastNanos == 0L) 0f else (now - lastNanos) / 1e9f
                val accel = if (dt > 0f) (velocity - lastVelocity) / dt else 0f
                val braking = max(0f, -accel * sign(velocity))
                val target = JellyStretch * saturate(abs(velocity) / JellySpeed) -
                    JellySquash * saturate(braking / JellyBrake)
                lastVelocity = velocity
                lastNanos = now
                if (abs(target - jelly.value) > 0.001f) {
                    // 带上当前速度再重新瞄准：不带的话每次换向丢一次速度，
                    // 低阻尼的 JellySpring 会读出发肉（实测换向瞬间偶发）
                    scope.launch { jelly.animateTo(target, JellySpring, initialVelocity = jelly.velocity) }
                }
            }
        }
    }

    // 手势：整条栏一个手势（标签不再自己挂）。按下即出发 → 拖动跟手换项 → 甩手投掷 →
    // 落地确认 / 取消回落。
    val gesture = Modifier.pointerInput(metrics) {
        val m = metrics ?: return@pointerInput
        val count = items.size
        val paddingPx = BarPadding.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            down.consume()
            val pressX = down.position.x
            val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
            var index = m.indexAt(m.positionAt(pressX, count, paddingPx), count)
            pressedIndex = index
            var dragging = false
            glowAt = down.position
            scope.launch { swell.animateTo(1f, PressSpring) }
            scope.launch { glowSpread.snapTo(0f); glow.animateTo(1f, GlowInSpring) }
            scope.launch { lift.animateTo(1f, LiftSpring) }
            scope.launch { lensWidth.animateTo(m.lens, TravelSpring, initialVelocity = lensWidth.velocity) }
            scope.launch {
                lensCenter.animateTo(
                    m.lensCenter(index.toFloat()),
                    TravelSpring,
                    initialVelocity = lensCenter.velocity
                )
            }

            var cancelled = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if (change.isConsumed) {
                    cancelled = true
                    break
                }
                change.consume()
                tracker.addPosition(change.uptimeMillis, change.position)
                if (!dragging && abs(change.position.x - pressX) >= viewConfiguration.touchSlop) {
                    dragging = true
                }
                glowAt = change.position
                // 拖出栏外：栏体按橡皮筋被横向拉长一点（FlClash 的 _stretch）
                val overshoot = change.position.x - change.position.x.coerceIn(0f, size.width.toFloat())
                scope.launch {
                    stretch.animateTo(rubberBand(overshoot, size.height * PullLimit), TrackSpring)
                }
                if (dragging) {
                    val position = m.positionAt(change.position.x, count, paddingPx)
                    scope.launch {
                        lensCenter.animateTo(
                            m.lensCenter(position),
                            FollowSpring,
                            initialVelocity = lensCenter.velocity
                        )
                    }
                    val next = m.indexAt(position, count)
                    if (next != index) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        index = next
                        pressedIndex = next
                    }
                }
            }

            // 甩手投掷：按 100ms 的投影多带一格（最多一格，FlClash `_fling`）
            if (dragging && !cancelled) {
                val lead = tracker.calculateVelocity().x / m.pitch * FlingProjectionSeconds
                val projected = (index + lead).roundToInt().coerceIn(index - 1, index + 1)
                    .coerceIn(0, count - 1)
                if (projected != index) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    index = projected
                }
            }

            // 落地：透镜滑到目标项；抬起的透镜"先升满、到了才落"（FlClash 的 _dropLift）
            val target = if (cancelled) selectedNow else index
            pressedIndex = null
            scope.launch { glow.animateTo(0f, GlowOutSpring) }
            scope.launch { glowSpread.animateTo(1f, GlowOutSpring) }
            scope.launch { swell.animateTo(0f, PressSpring) }
            scope.launch { stretch.animateTo(0f, PressSpring) }
            scope.launch { lensWidth.animateTo(m.lens, TravelSpring, initialVelocity = lensWidth.velocity) }
            scope.launch {
                try {
                    lensCenter.animateTo(
                        m.lensCenter(target.toFloat()),
                        TravelSpring,
                        initialVelocity = lensCenter.velocity
                    )
                    if (lift.value < LiftSnap) lift.animateTo(1f, LiftSpring)
                    lift.animateTo(0f, LiftSpring)
                } finally {
                    // 落回不能只挂在正常路径上。切 tab 时 navigateNow 让 selectedIndex 立刻变，
                    // LaunchedEffect(selectedIndex, metrics) 随即重跑，对**同一枚 lensCenter**
                    // 再开一次动画——同一 Animatable 上的新动画会打断这一支（实测 24ms 后就
                    // 被取消），"落回"那行根本轮不到；而按下去那支 250ms 的升动画还在飞，
                    // 它独自升到 1，透镜就永远停在抬起态：platter 不再出现、选中项一直大 16%
                    // （抬起态下 contentColor 还是主色，图标因此也一直是蓝的）。
                    //
                    // 所以这里补一手，且**不能**按 lift 当前值决定要不要落：抬手那 50ms 里
                    // lift 才 0.0，判断一次就跳过——实测正是这样漏的（drop 在 0.0 发生，
                    // 升动画 0.5s 后才独自到 1）。animateTo(0) 自己会取消仍在飞的那支。
                    // 新按下（pressedIndex 非空）不补，那支会自己抬起；正常走完时 lift 已
                    // 归零，再 animateTo(0) 一步到位、不闪。组合销毁时 scope.launch 直接作废。
                    if (pressedIndex == null) scope.launch { lift.animateTo(0f, LiftSpring) }
                }
            }
            if (!cancelled && target != selectedNow) selectNow(target)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = CapsuleGap)
            .padding(horizontal = if (compact) 0.dp else BarSideMargin)
            .graphicsLayer {
                alpha = enterProgress
                val s = 0.86f + 0.14f * enterProgress
                scaleX = s
                scaleY = s
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .then(if (compact) Modifier else Modifier.widthIn(max = CapsuleMaxWidth).fillMaxWidth())
                .height(if (compact) CompactBarHeight else BarHeight)
                // FlClash：胶囊的外影只在**极致**档投（`shadows: ultra ? dockGlassShadows : const []`），
                // 而且极淡：`dockGlassShadows` 实测 = 1.3% 黑 / 模糊 3.8dp / 下移 6.5dp
                // （.agents/architecture.md："shading only below and by 3/255 at most"）。
                // 标准档整条栏是"贴"在页面上的：没有影，也没有透镜内折。
                // 投影只落在玻璃**外面**（liquidGlassShadow）：haze 会把玻璃自己脚下那片场景
                // 采进材质，形状内那团影从栏体里透上来，白栏会脏一档。
                .liquidGlassShadow(
                    elevation = if (tier == Settings.GlassEffect.CLEAR) 16.dp else 0.dp,
                    shape = CapsuleShape,
                    color = Color.Black.copy(alpha = if (isDark) 0.026f else 0.013f),
                    blur = 3.8.dp,
                    offsetY = 6.5.dp
                )
                // 整条膨胀 + 拉出栏外的拉伸：都在玻璃**之外**（材质与内容一起动）
                .graphicsLayer {
                    val longest = max(size.width, size.height)
                    val grow = min(PressGrowth, if (longest > 0f) MaxPressGrowth / longest else 0f)
                    scaleX = (1f + swell.value * grow) *
                        (1f + abs(stretch.value) / max(size.width, 1f) * PullStretch)
                    scaleY = 1f + swell.value * grow
                    translationX = stretch.value
                }
                .then(if (metrics != null) gesture else Modifier)
                .then(
                    if (isLiquidGlassShaderSupported) {
                        // 栏体走同一套 AGSL：背景逐像素折射 / 色散 / 边光。
                        // 玻璃自身的裁剪在 renderer 里做（胶囊），外面不必再 clip。
                        Modifier.liquidGlassPane(hazeState, barPaneStyle)
                    } else {
                        Modifier
                            .hazeGlass(
                                input = HazeInput.Sources(hazeState),
                                style = glassStyle,
                                interactionTransformTarget = GlassTransformTarget.MaterialAndContent,
                                interactionTransformPivot = GlassTransformPivot.Pointer
                            )
                            // **玻璃的边**（FlClash 的 rim，见 LiquidGlassRim）：贴边暗线（栏体档四边
                            // 等强，浅色 11% 墨）+ 上下两道高光（0.35，1.3dp 内衰减完，1/6 摊进
                            // 4.5dp 的尾巴；栏体是大面积玻璃，按 FlClash 的 pill 档走 screen 为主、
                            // 只留两成加光）。画在 hazeGlass 之后、内容之前：落在内容下层。
                            // （shader 那条路把线和高光画在同一个 pass 里，故这里不再叠。）
                            .liquidGlassRim(LiquidGlassRim.bar(isDark))
                    }
                ),
            // **不再 clip 到胶囊**：抬起后的透镜要像 FlClash 那样**探出栏体上下沿**
            // （70dp 的透镜压 62dp 的栏，各出 4dp）。栏体材质自己按 CapsuleShape 画，
            // 标签与指下光晕在图层里各自裁回胶囊（见 DockSurface 的第 3、5 层）。
            contentAlignment = Alignment.Center
        ) {
            DockSurface(
                items = items,
                compact = compact,
                selectedIndex = selectedIndex,
                lensCenter = lensCenter,
                lensWidth = lensWidth,
                lift = lift,
                jelly = jelly,
                isDark = isDark,
                glow = glow,
                glowSpread = glowSpread,
                glowAt = glowAt,
                lensRectAt = lensRectAt,
                contentLens = contentLens,
                lensShader = barLens,
                lensGlassStyle = lensGlassStyle,
                hazeState = hazeState,
                onMetrics = { if (metrics != it) metrics = it },
                onSelect = onSelect
            )
        }
    }
}

/**
 * 栏体内容：透镜 + 标签（标签画两遍）。
 *
 * 层序照 FlClash 的 Stack：透镜底色 → 抬起后的玻璃片 → 标签（透镜之外）→ 标签（透镜之内：
 * 放大 + 主色）。指下光晕叠在标签**之下**——它是材质上的光，不是内容。
 *
 * [lensRectAt] 由宿主给（透镜 shader 也要用同一个矩形，见 PeriodBottomNavigation）；
 * [contentLens] 非空时，"透镜之内"那份标签会被一枚凸透镜再掰一下（FlClash 的
 * `LiquidGlassStyle.lensContent`）。
 */
@Composable
private fun DockSurface(
    items: List<GlassDockItem>,
    compact: Boolean,
    selectedIndex: Int,
    lensCenter: FloatAnimation,
    lensWidth: FloatAnimation,
    lift: FloatAnimation,
    jelly: FloatAnimation,
    isDark: Boolean,
    glow: FloatAnimation,
    glowSpread: FloatAnimation,
    glowAt: Offset,
    lensRectAt: () -> Rect,
    contentLens: LiquidLens?,
    lensShader: LiquidLens?,
    lensGlassStyle: GlassStyle,
    hazeState: HazeState,
    onMetrics: (DockMetrics) -> Unit,
    onSelect: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val localDensity = LocalDensity.current
    val density = localDensity.density
    val tabHeight = if (compact) CompactTabHeight else TabHeight
    // 透镜底色与主题无关地算一次：它是**静态色**，但下面的 drawBehind 每帧都会走，
    // 逐帧做色彩空间换算 + 色域搜索没有意义（HCT 换算是二次的，一帧两次白烧）
    val platter = remember(isDark) { lensFill(isDark) }
    // 紧凑档胶囊按内容宽包裹：节距取自标签排的实测宽（三项等长，实测宽 / 3 即节距）
    var measuredWidth by remember { mutableFloatStateOf(0f) }

    // 内容四周各让出 BarPadding（FlClash 的 `Padding(EdgeInsets.all(_barPadding))`）：
    // 横向这一档此前漏了，透镜/选中片的端部正好与栏沿相切——实机上"选中片贴边、没有白边"，
    // 与 FlClash 那圈 4dp 的边距对不上。
    BoxWithConstraints(
        modifier = Modifier.padding(horizontal = BarPadding, vertical = BarPadding)
    ) {
        val spanPx = if (compact) measuredWidth else with(localDensity) { maxWidth.toPx() }
        val paddingPx = BarPadding.value * density
        val heightPx = tabHeight.value * density
        val m = remember(spanPx, heightPx, paddingPx) {
            dockMetrics(spanPx, items.size, heightPx, paddingPx)
        }
        if (spanPx > 0f) LaunchedEffect(m) { onMetrics(m) }

        // 透镜矩形（本层坐标 = 内容坐标）：由宿主算，两处（栏体那层 / 这里）共用同一个
        val lensRect = lensRectAt

        // 透镜抬起后是被非等比放大的（x: r.width / 静止宽，y: r.height / 内容高），
        // 圆头因此成了椭圆：横向半径 = (内容高/2)·(r.width/静止宽)，纵向 = r.height/2。
        // 裁剪路径必须用同一对半径——还按正圆画的话，圆头上下两侧会比实际透镜宽出 1–3dp，
        // "透镜之内"那份主色文案就从那道缝里露出来（横屏紧凑档最明显：贴着透镜边一条蓝边）。
        fun lensCorner(r: Rect): CornerRadius {
            val ry = r.height / 2f
            val baseW = lensWidth.value
            val rx = if (baseW > 0f) (heightPx / 2f) * (r.width / baseW) else ry
            return CornerRadius(rx.coerceIn(0f, r.width / 2f), ry.coerceIn(0f, r.height / 2f))
        }

        Box(
            modifier = Modifier
                .then(if (compact) Modifier else Modifier.fillMaxWidth())
                .height(tabHeight)
        ) {
            // 1) 透镜底色（静止态）：一枚比栏体暗一档的灰胶囊，抬起时淡出（FlClash 的 _Lens）。
            //    叠加层一律 matchParentSize：不参与定尺，胶囊的宽由标签排决定（紧凑档要按内容包裹）
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val r = lensRect()
                        if (r.width <= 0f) return@drawBehind
                        drawRoundRect(
                            color = platter.copy(alpha = platter.alpha * (1f - lift.value)),
                            topLeft = r.topLeft,
                            size = r.size,
                            cornerRadius = CornerRadius(r.height / 2f)
                        )
                    }
            ) { }

            // 2) 抬起后的透镜 = **一枚清透镜**（FlClash 的 _GlassLens）：
            //    玻璃材质走 haze 的清档（不糊、不折，直接取页面清晰像素）→ 外面套 AGSL 透镜
            //    （折射 / 色散 / 边缘光 / 发丝线，参数取 FlClash 原值）→ 再一道脱开栏面的影。
            //    层序：graphicsLayer（shader）必须在 hazeGlass **之外**，层里录的才是玻璃的输出。
            //    拿不到采样源（应用锁这类整屏流程）时才落回"极淡底色 + 内缘亮线"的平面近似。
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val r = lensRect()
                        val baseW = lensWidth.value.coerceAtLeast(1f)
                        alpha = lift.value
                        scaleX = r.width / baseW
                        scaleY = r.height / max(m.height, 1f)
                        translationX = r.center.x - baseW / 2f
                        translationY = r.center.y - m.height / 2f
                    }
                    // 宽度动画留在**布局期**（Modifier.layout 里读 Animatable）：
                    // .width(lensWidth.value.toDp()) 是组合期读取，透镜宽度弹簧飞行期间
                    // 会逐帧重组整个 DockSurface；layout 版逐帧只失效测量与绘制。
                    // 语义与原来等价：约束被夹到当前动画宽，graphicsLayer 的缩放/平移照旧。
                    .layout { measurable, constraints ->
                        val w = lensWidth.value.roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(
                            constraints.copy(minWidth = w, maxWidth = w)
                        )
                        layout(placeable.width, placeable.height) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .height(tabHeight)
                    // 只留**向下投**的那道影（FlClash 的 `_lensShadows` 也只有 offset (0,8) 一道），
                    // 而且只落在透镜**外面**（liquidGlassShadow）：这枚透镜是清玻璃、采的又是页面，
                    // 形状内的那团影会被透镜整块折出来，"抬起来"就变成了"糊了一块灰"。
                    // 量值取 FlClash 原值：5.5% 黑（深色档 ×3）、模糊 5dp、下移 8dp，随抬起量淡入
                    // ——抬起量从 alphaFactor 的绘制期读取取（写进 color 是组合期读取，
                    // 透镜升/落两段动画会逐帧重组 DockSurface）。
                    .liquidGlassShadow(
                        elevation = 8.dp,
                        shape = CapsuleShape,
                        color = Color.Black.copy(alpha = if (isDark) 0.165f else 0.055f),
                        blur = 5.dp,
                        offsetY = 8.dp,
                        alphaFactor = { lift.value.coerceIn(0f, 1f) }
                    )
                    .then(
                        if (hazeState != null) {
                            Modifier
                                .then(
                                    if (lensShader != null) {
                                        Modifier.graphicsLayer {
                                            // 这一层的坐标空间**只有透镜自己那块**（lensWidth × 54dp，
                                            // 外面再被 graphicsLayer 缩放/平移到位）。早先这里传的是
                                            // lensRect()（内容坐标，x 从几百 px 起）——shader 的
                                            // inside 判定因此整体落在层外，rim / 发丝线 / 折射全被
                                            // 短路成原样透传，实机上只剩下 haze 那层白蒙蒙的边。
                                            // 透镜在本层里就是整块，故边界取 (0,0,w,h)。
                                            lensShader.size(size.width, size.height)
                                            lensShader.lens(0f, 0f, size.width, size.height)
                                            lensShader.lift(lift.value)
                                            lensShader.optics(
                                                depth = LensRefractionDp * density,
                                                saturation = 1f,
                                                brightness = if (isDark) LensBrightnessDark else 1f
                                            )
                                            lensShader.rim(
                                                LensRim,
                                                LensRimWidthDp * density,
                                                LensHairline
                                            )
                                            lensShader.bevel(LensBevelDp * density)
                                            lensShader.dispersion(LensDispersionDp * density)
                                            lensShader.endShade(LensEndShade)
                                            renderEffect = lensShader.effect
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .hazeGlass(
                                    input = HazeInput.Sources(hazeState),
                                    style = lensGlassStyle
                                )
                                .clip(CapsuleShape)
                                // 透镜的边：AGSL 那条发丝线在浅色档读不出来（白压白），
                                // 这里补一道 Compose 自己画的贴边线——0.6dp、落在形状内侧，
                                // 让"抬起的一块玻璃"有自己的轮廓，而不是靠整片发白来区分。
                                .border(
                                    width = 0.6.dp,
                                    color = if (isDark) {
                                        Color.White.copy(alpha = 0.10f)
                                    } else {
                                        Color.Black.copy(alpha = 0.08f)
                                    },
                                    shape = CapsuleShape
                                )
                        } else {
                            Modifier
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.05f)
                                    else Color.White.copy(alpha = 0.26f),
                                    CapsuleShape
                                )
                                .glassRim(cornerRadius = tabHeight / 2)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) { }

            // 3) 标签：透镜**之外**那一份（原尺寸、**一律素色**，承载语义）。
            //    点亮不归选中项所有，归**透镜压住的那一份**（下一条）——这是 FlClash 的
            //    _LensPart 语义：outside 永远 onSurfaceVariant，只有 inside 会被 _LensTint
            //    染成 primary。所以这里也把 outside 从透镜里挖掉，两者正好拼成整条栏。
            DockItems(
                items = items,
                compact = compact,
                tabHeight = tabHeight,
                selectedOf = { index -> index == selectedIndex },
                contentColorFor = { colors.onSurface.copy(alpha = 0.9f) },
                interactive = true,
                scaleOf = { 1f },
                onSelect = onSelect,
                onMeasured = { measuredWidth = it },
                modifier = Modifier.drawWithContent {
                    val r = lensRect()
                    val capsule = dockCapsulePath(size, BarPadding.toPx())
                    if (r.width <= 0f) {
                        // 还没量到节距（首帧）：整格先画出来，别留一条空白等测量
                        clipPath(capsule) { this@drawWithContent.drawContent() }
                    } else {
                        clipPath(capsule) {
                            clipPath(lensPath(r, lensCorner(r)), clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
                }
            )

            // 4) 标签：透镜**之内**那一份（放大 16% + 主色，裁在透镜里；不接手势 / 不进语义树）。
            //    静止时 lift = 0、放大 1.0，正好盖住选中项 —— 所以"被点亮"这件事在静止态也由
            //    这一份给出（此前是反过来由 outside 按 selectedIndex 染色，按下拖动时旧选中项
            //    会一直蓝着，直到抬手才灭；FlClash 是透镜一走开就退回素色）。
            //    有 AGSL 透镜时再叠一层**凸透镜**（FlClash 的 lensContent 档）：已经放大过的
            //    内容在边缘被掰一下，读作"透过一枚厚玻璃看它"。层序上 graphicsLayer 在
            //    drawWithContent 之外 —— 层里录的就是裁好的内容，shader 的 content 才是对的
            DockItems(
                items = items,
                compact = compact,
                tabHeight = tabHeight,
                selectedOf = { false },
                contentColorFor = { colors.secondary },
                interactive = false,
                scaleOf = { 1f + LensMagnify * lift.value },
                onSelect = {},
                modifier = Modifier
                    .then(
                        if (contentLens != null) {
                            Modifier.graphicsLayer {
                                val r = lensRect()
                                contentLens.size(size.width, size.height)
                                contentLens.lens(r.left, r.top, r.right, r.bottom)
                                contentLens.lift(lift.value)
                                contentLens.optics(
                                    depth = ContentRefractionDp * density,
                                    saturation = 1f,
                                    brightness = if (isDark) LensBrightnessDark else 1f
                                )
                                contentLens.rim(0f, 1f, 0f)
                                contentLens.bevel(ContentBevelDp * density)
                                contentLens.dispersion(ContentDispersionDp * density)
                                contentLens.endShade(0f)
                                // 静止态别挂着 renderEffect：透镜没抬起来时这一层只是
                                // 静态主色文案，没必要每帧过一次 AGSL（也不会多出边缘折射）
                                renderEffect = if (lift.value > 0.01f) contentLens.effect else null
                            }
                        } else {
                            Modifier
                        }
                    )
                    .drawWithContent {
                        val r = lensRect()
                        if (r.width <= 0f) return@drawWithContent
                        // 往里收 [LensRimInset]：透镜那层玻璃的边缘是**羽化**掉的
                        // （haze 的 edgeSoftness，实测最后 ~4dp 从 251 渐隐到栏体 234），
                        // 而这一份内容是按硬轮廓裁的——不收边的话，放大后的邻项图标/文字
                        // 会从那圈羽化边里透出来（横屏紧凑档最明显：贴着透镜右沿一条蓝竖条）。
                        val inner = r.deflate(LensRimInset.toPx())
                        clipPath(lensPath(inner, lensCorner(inner)), clipOp = ClipOp.Intersect) {
                            this@drawWithContent.drawContent()
                        }
                    }
            )

            // 5) 指下光晕：大半落在指下热点、一层很淡的薄光摊平整条栏，加色叠在材质上
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val g = glow.value
                        if (g <= 0.001f) return@drawBehind
                        val peak = GlowPeak * g * g
                        if (peak <= 0.0005f) return@drawBehind
                        val reachPx = GlowReachDp * density * (1f + GlowGrowth * glowSpread.value)
                        // 栏体不再整块 clip，光晕得自己裁回胶囊：它是**材质上的光**，
                        // 溢出栏外就成了栏外的一团白光
                        val capsulePad = BarPadding.toPx()
                        clipPath(dockCapsulePath(size, capsulePad)) {
                            // 摊平那层薄光要铺到**栏体胶囊的四边**：本层尺寸是栏体去掉
                            // BarPadding 之后的内容框，直接 drawRect(默认 size) 只铺到内容框，
                            // 栏沿那一圈（4dp）洗不到——按下去时就是"白底没铺满、边上一圈旧灰"。
                            // 胶囊轮廓由 dockCapsulePath 按内容框外扩 pad 得到，填充矩形跟着外扩即可。
                            drawRect(
                                color = Color.White.copy(alpha = peak * GlowWash),
                                topLeft = Offset(-capsulePad, -capsulePad),
                                size = Size(
                                    size.width + capsulePad * 2f,
                                    size.height + capsulePad * 2f
                                ),
                                blendMode = BlendMode.Plus
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = peak * (1f - GlowWash)),
                                        Color.Transparent
                                    ),
                                    center = glowAt,
                                    radius = reachPx
                                ),
                                radius = reachPx,
                                center = glowAt,
                                blendMode = BlendMode.Plus
                            )
                        }
                    }
            ) { }
        }
    }
}

/** 一排标签（两档共用）：[modifier] 负责裁剪与缩放，这里只管排列 */
@Composable
private fun DockItems(
    items: List<GlassDockItem>,
    compact: Boolean,
    tabHeight: Dp,
    selectedOf: (Int) -> Boolean,
    contentColorFor: (Int) -> Color,
    interactive: Boolean,
    scaleOf: (Int) -> Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onMeasured: (Float) -> Unit = {}
) {
    Row(
        modifier = modifier
            .then(
                // 主档：吃满栏内宽（三格等分）；紧凑档：**按内容包裹**——注意不能只靠"不写宽度"：
                // 带 weight 的格子在有界约束下会把 Row 撑到父级最大宽（实测胶囊会拉满整屏、
                // 三格散到两端），故先用 IntrinsicSize.Max 把 Row 定到内容宽，weight 再等分它
                if (compact) {
                    Modifier
                        .width(IntrinsicSize.Max)
                        .onSizeChanged { onMeasured(it.width.toFloat()) }
                } else {
                    Modifier.fillMaxWidth()
                }
            )
            .height(tabHeight)
            .padding(horizontal = BarPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            DockItem(
                item = item,
                compact = compact,
                selected = selectedOf(index),
                contentColor = contentColorFor(index),
                interactive = interactive,
                onClick = { onSelect(index) },
                modifier = Modifier
                    .weight(1f)
                    .height(tabHeight)
                    .graphicsLayer {
                        // 放大以**本格中心**为原点（FlClash 的 _motion 也是每项各自居中放大）
                        val s = scaleOf(index)
                        scaleX = s
                        scaleY = s
                    }
            )
        }
    }
}

/**
 * 单个标签（两档共用）：图标 + 文案。
 *
 * **图标一律实心**：FlClash 给每一项都传 `fill: 1`（`_FloatingBarItem`），选中 / 未选中
 * 只差**颜色**（选中 = 主色、未选中 = 墨色），不换字形——它的选中态由透镜与主色共同给出。
 * 本应用早先沿用 Material 的"未选中空心 / 选中实心"，那一档会让未选中项在栏里"发轻"，
 * 与 FlClash 那种"四枚实心图标 + 一枚被点亮"的读法不同，故一并去掉。
 *
 * [interactive] = false 是"透镜之内"那一份：只画，不接手势、不进语义树
 * （FlClash 同样把 inside 那份包在 IgnorePointer + ExcludeSemantics 里）。
 */
@Composable
private fun DockItem(
    item: GlassDockItem,
    compact: Boolean,
    selected: Boolean,
    contentColor: Color,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = item.label
    val icon = item.icon
    val semantic = if (interactive) {
        Modifier.semantics(mergeDescendants = true) {
            this.selected = selected
            role = Role.Tab
            onClick(label = label) {
                onClick()
                true
            }
        }
    } else {
        Modifier.clearAndSetSemantics { }
    }

    if (compact) {
        Row(
            modifier = modifier.then(semantic).padding(horizontal = CompactTabHPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(CompactIconSize)
            )
            Spacer(Modifier.width(CompactIconLabelGap))
            DockLabel(item.label, CompactLabelSize, contentColor)
        }
    } else {
        Column(
            modifier = modifier.then(semantic),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(TabIconSize)
            )
            DockLabel(item.label, TabLabelSize, contentColor)
        }
    }
}

/** 标签文案（字号由调用点给）：钳制 fontScale——胶囊是固定尺寸图形（§15 Dynamic Type） */
@Composable
private fun DockLabel(text: String, size: TextUnit, color: Color) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale.coerceAtMost(TAB_LABEL_FONT_SCALE_CAP)
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = size,
                lineHeight = (size.value * 1.24f).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = color,
            maxLines = 1
        )
    }
}

/**
 * 选中透镜的静止底色：**中性灰片**，tone 90（浅）/ tone 4（深），85% 不透明。
 *
 * 选中态读作"这一格的玻璃**厚一档**"而不是"被染色"——比栏体灰、同一种材质，
 * 选中项的主色图标/文案落在它上面反而更读得出（此前照搬 FlClash 的 secondary tone 90
 * 会得到一枚淡蓝片 #DAE2FF：主色文案压在主色片上，实机"首页"两个字几乎看不见）。
 *
 * tone 就是 CIELAB 的 L\*，而 L\* 只由**线性光里的相对亮度 Y** 决定（L\* = 116·f(Y) − 16，
 * Y ≤ 0.008856 时 L\* = 903.3·Y），所以不必绕一遍 Lab 再回来：把**中性灰**送进线性光，
 * 浅档**向白**、深档**向黑**混到 Y 正好落在目标 tone 上即可。灰输入的三个通道同值，
 * 混出来仍无彩色，色域天然不越界。
 *
 * 实测：浅色档 tone 90 → #E2E2E2，85% 压在 (234,233,236) 栏体上 ≈ (227,227,228)
 * ——栏体 234、选中格 227，"灰一档"的明度差，与 FlClash 实机那枚透镜同一档量级；
 * 深色档 tone 4 → (14,14,14)，压在 (35,35,36) 栏体上 ≈ (17,17,17)，方向同
 * iOS 健康深色档（胶囊 31 → 选中格 10）。
 *
 * [GlassTabBar] / [GlassSegmentedTabBar] 的选中底色共用本支（同一套材质、同一种选中语义）。
 */
internal fun lensFill(isDark: Boolean): Color {
    val tone = if (isDark) 4f else 90f
    // 中性灰输入：三通道同值，混色只动明度、不动色相（对 secondary 混会把蓝色带进选中片）
    val gray = linearize(0.5f)
    val luma = gray // 三通道等值时 Y = 该通道的线性值
    val target = lumaOfTone(tone)
    val fill = if (target >= luma) {
        // 浅档：向白混（Y 越大越接近 1，故以 1 − Y 为分母；Y 已是 1 时不动）
        if (luma < 1f) luma + ((target - luma) / (1f - luma)).coerceIn(0f, 1f) * (1f - luma) else luma
    } else {
        // 深档：向黑收，等比缩（Y = 0 时已全黑）
        if (luma > 0f) luma * (target / luma).coerceIn(0f, 1f) else 0f
    }
    return Color(delinearize(fill), delinearize(fill), delinearize(fill), 0.85f)
}

/** sRGB 传递函数 → 线性光 */
private fun linearize(channel: Float): Float =
    if (channel <= 0.04045f) channel / 12.92f
    else ((channel + 0.055f) / 1.055f).pow(2.4f)

/** 线性光 → sRGB 传递函数 */
private fun delinearize(channel: Float): Float =
    if (channel <= 0.0031308f) channel * 12.92f
    else 1.055f * channel.pow(1f / 2.4f) - 0.055f

/** tone（CIELAB 的 L\*）→ 相对亮度 Y */
private fun lumaOfTone(tone: Float): Float =
    if (tone > 8f) ((tone + 16f) / 116f).pow(3f) else tone / 903.3f

/** 一个 dock 项：图标 + 文案；选中态由调用方用 index 表达 */
data class GlassDockItem(
    val icon: ImageVector,
    val label: String,
    val contentDescription: String? = null
)

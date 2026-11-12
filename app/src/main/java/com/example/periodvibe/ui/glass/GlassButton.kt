package com.example.periodvibe.ui.glass

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.glass.rememberPressScale
import com.example.periodvibe.ui.glass.liquidGlassShadow
import com.example.periodvibe.ui.glass.elasticPress
import com.example.periodvibe.ui.glass.LocalGlassTier
import com.example.periodvibe.ui.glass.LiquidGlassRim
import com.example.periodvibe.ui.glass.GlassPaneStyle
import com.example.periodvibe.ui.glass.ElasticMaxGrowth

// ============================================================================
// 通用玻璃按钮（Figma「iOS and iPadOS 27 (Community) → Buttons」稿）：全站按钮的唯一入口。
//
// 设计稿的按钮族 = **两种变体 × 三种色调 × 三档尺寸**（外加纯图标圆钮）：
// - 变体 Filled：实底着色（饱和度优先，只留 5% 透光，白字）；
//   变体 Plain：浅色玻璃片，**字用色调色**（常规 = systemBlue、中性 = 墨字、破坏性 = error 红）
//   ——"Delete"那种"浅片红字"就是它；设计稿里浅片比卡面亮，靠浅灰环读出边界。
// - 色调 Accent / Neutral / Destructive。
// - 尺寸 Small 28 / Medium 34 / Large 50（设计稿三档实测，均为胶囊形）。
// - 形态：纯文字 / 图标 + 文字（[GlassTextButton]）/ 纯图标圆钮（[GlassIconButton]）。
//
// 玻璃本体走 haze（[hazeGlassButton]）：wash 进材质 tint、采样源由外层玻璃容器给
// （抽屉面板 / 警示卡 / form sheet 卡已把自己登记为源）、内缘一圈亮线收边、
// 按压光效与折射由材质自身的交互响应播放；拿不到采样源落回实底 + 同一圈收边。
//
// **按钮不投外影**（FlClash 的做法）：它的 `LiquidGlass.shadows` 缺省是 `const []`，
// 而所有玻璃按钮都走 `LiquidGlass.buttonStyle`（不传 shadows）——按钮靠**边光**收住轮廓；
// 影只给"浮起来的东西"（菜单、警示框、底栏、抬起的透镜）。
// `elevation` 因此缺省 0；真要浮起的件（如一次性主按钮）自己在调用点传。
//
// **按压反馈两套物理**（`elastic` 开关，同一件上只能开一个）：
// - **弹性档（缺省）** = [elasticPress] 的按下膨胀 / 拖动跟手 / 松手弹回。FlClash 里这是
//   **全站按钮的统一反馈**（导航栏 / sheet / 顶栏动作 / 表单行 / 菜单 / 列表行 / 主 CTA
//   全是它），不是玻璃件专属，故本应用也定为缺省档。
// - 缩放档（`elastic = false`）= 按下缩到 [pressScale]（0.92 / 0.968 等）、松手回 1；
//   留给**不适用膨胀**的场合——目前只有警示框动作按钮走它（见 IosAlert 的说明）。
// ============================================================================

/** 按钮变体：实底着色 / 浅色玻璃片 */
enum class GlassButtonVariant { Filled, Plain }

/** 按钮色调：主色 / 中性 / 破坏性（Plain 决定字色，Filled 决定底色） */
enum class GlassButtonTone { Accent, Neutral, Destructive }

/** 设计稿实测的三档尺寸（28 / 34 / 50，胶囊形） */
enum class GlassButtonSize(
    val height: Dp,
    val fontSize: TextUnit,
    val horizontalPadding: Dp,
    val iconSize: Dp
) {
    Small(height = 28.dp, fontSize = 13.sp, horizontalPadding = 12.dp, iconSize = 13.dp),
    Medium(height = 34.dp, fontSize = 15.sp, horizontalPadding = 16.dp, iconSize = 15.dp),
    Large(height = 50.dp, fontSize = 17.sp, horizontalPadding = 22.dp, iconSize = 18.dp)
}

/**
 * 浅玻璃片的 tint：**FlClash `LiquidGlassStyle.regular` 浅色档的原值**
 * `Color(0x8AFDFDFD)`——54% 的 #FDFDFD。
 *
 * 原来是 0xB8FFFFFF（72% 白）：那是"白片"的配方，背后内容只剩两成、再被材质的白点洗白，
 * 压在页面上读 (252,251,255)，与白纸无异——玻璃的折射、饱和、颜色一样都看不见。
 * 54% 之下页面的色与形都从玻璃里透上来，边界改由 [LiquidGlassRim] 那道暗线 / 高光给
 * （FlClash 的玻璃按钮就是这么读出来的：体是透的、边是实的）。
 */
private val PlainWashLight = GlassPaneStyle.lightTint

/**
 * 深色档浅玻璃片的**不透明度**。tint 本体取 `surfaceContainerHighest`——
 * 与 FlClash `LiquidGlassStyle.regular` 深色档的
 * `surfaceContainerHighest.withValues(alpha: 0.62f)` 同一支色、同一档。
 *
 * 原来是白色 14%：纯黑页面上约 (36)，比本应用的卡片（#1F1F1F）还暗，深色档的玻璃片
 * 读起来像"挖了个洞"。surfaceContainerHighest@62%（≈(51)）才是"浮在深色页面上的一层玻璃"。
 */
private val PlainWashDarkAlpha = GlassPaneStyle.darkTintAlpha

/**
 * Plain 片当前档位的底色。调用方要自己接管按压变色（如警示框动作按钮）时取它当"未按下"
 * 那一端的色值——和组件内部算出来的是同一支，传回去等于没传。
 */
@Composable
fun plainGlassWash(): Color = if (isDarkTheme()) {
    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = PlainWashDarkAlpha)
} else {
    PlainWashLight
}

/**
 * 圆钮按下放大到 1.2 倍。**只在 `elastic = false` 时生效**——缺省的弹性档给 44dp 圆钮
 * 算出 1.25×（[ElasticMaxGrowth] 16dp 吃到 1/4 的比例上限），比这档还大一档。
 */
const val CirclePressScale = 1.2f

/** 圆钮按压曲线（`elastic = false` 才用）：带一点回弹的弹簧——放大要"弹"出来再收住 */
val CirclePressAnimationSpec: FiniteAnimationSpec<Float> =
    spring(dampingRatio = 0.55f, stiffness = 800f)

/** 禁用档：设计稿把不可用态整体压淡（形状保留） */
private const val DisabledAlpha = 0.4f

/**
 * 按钮算出的字色，透给内容槽——图标 / 文字不用各自再算一遍，
 * 也不怕调用方与组件各写一份色值走偏。
 */
val LocalGlassButtonContentColor = compositionLocalOf { Color.Unspecified }

/**
 * 通用玻璃按钮。
 *
 * @param variant 实底着色 / 浅色玻璃片
 * @param tone 色调
 * @param size 三档尺寸（[height] / 字号可按页面机位覆盖）
 * @param height 覆盖高度（各页 CTA 用自己的机位度量）
 * @param shape 形状（默认胶囊；圆钮传 `RoundedCornerShape(50)` 即可）
 * @param wash 覆盖 wash——芯片这类要自己弹簧动画填充色的场景传它
 * @param contentColor 覆盖字色
 * @param elevation 投影（**缺省 0 = 不投外影**，与 FlClash 的玻璃按钮一致：按钮靠边光收轮廓；
 *   真要浮起来的件——一次性主按钮之类——自己在调用点传）
 * @param interactionSource 外部交互源（调用方还要拿它驱动别的动画时传）
 * @param elastic 弹性按压档（缺省开）＝ [elasticPress] 的按下膨胀 / 拖动跟手 / 松手弹回；
 *   关掉则回到 [pressScale] 的缩放手感——见文件头"按压反馈两套物理"
 * @param content 内容槽（按钮内已居中排成一行；图标 + 文字自行组合）
 */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    variant: GlassButtonVariant,
    modifier: Modifier = Modifier,
    tone: GlassButtonTone = GlassButtonTone.Accent,
    size: GlassButtonSize = GlassButtonSize.Medium,
    enabled: Boolean = true,
    shape: RoundedCornerShape = PillShape,
    height: Dp = size.height,
    /** 覆盖宽度（圆钮要方形；普通按钮不传 = 随内容/父约束） */
    width: Dp? = null,
    wash: Color? = null,
    contentColor: Color? = null,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = size.horizontalPadding),
    /** 按压缩放（`elastic = false` 才生效；各页曾各有一档：芯片 0.92 / CTA 0.968 等） */
    pressScale: Float = 0.96f,
    /** 按压动画曲线（`elastic = false` 才生效；圆钮原先用带一点回弹的弹簧） */
    pressAnimationSpec: FiniteAnimationSpec<Float> = tween(100),
    /**
     * 材质要不要跟着按压动（亮起 / 折射 / 轻微缩放）。
     *
     * false = 玻璃本体完全不动，按压反馈只剩 [wash] 自己的变色——警示框动作按钮走这条
     * （按下只变底色，不变形、玻璃也不亮）。
     */
    pressResponse: Boolean = true,
    elastic: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    /**
     * 整件玻璃的"在场度"（0..1）：**淡入 / 淡出请走这一档**，不要用 `Modifier.alpha` /
     * `graphicsLayer { alpha }` / `AnimatedVisibility` 的 `fadeOut` 去淡化玻璃件——
     * 外层图层 alpha 会让 AGSL 玻璃的形状在过渡帧塌掉（胶囊先"变方"再消失）。
     *
     * 这一档由材质自己落笔：玻璃图层乘 alpha、字色与柔影一起淡（见 [hazeGlassButton]）。
     */
    presence: Float = 1f,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = isDarkTheme()
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val resolvedWash = wash ?: when (variant) {
        GlassButtonVariant.Filled -> when (tone) {
            GlassButtonTone.Accent -> colors.secondary.copy(alpha = FilledGlassWashAlpha)
            GlassButtonTone.Neutral -> colors.onSurface.copy(alpha = FilledGlassWashAlpha)
            GlassButtonTone.Destructive -> colors.error.copy(alpha = FilledGlassWashAlpha)
        }
        // Plain：三档色调共用同一片浅玻璃，只用字色区分（设计稿的 Delete = 浅片红字）
        GlassButtonVariant.Plain -> if (dark) {
            colors.surfaceContainerHighest.copy(alpha = PlainWashDarkAlpha)
        } else {
            PlainWashLight
        }
    }
    // AGSL 液态玻璃的参数（API 33+ 才生效）：浅片 = FlClash `regular`（饱和 2.08 / 2.84），
    // 实底 = `tinted`（饱和 1.2）；「通透」档再加一点色散（= FlClash 的 ultra）。
    // 与动作组、警示框薄片共用同一支工厂（GlassPaneStyle.plain / tinted），保证"单个圆钮"
    // 和"多动作胶囊"是同一片玻璃。
    val ultra = LocalGlassTier.current == Settings.GlassEffect.CLEAR
    val paneStyle = remember(resolvedWash, variant, dark, ultra) {
        when (variant) {
            GlassButtonVariant.Plain -> GlassPaneStyle.plain(resolvedWash, dark, ultra)
            GlassButtonVariant.Filled -> GlassPaneStyle.tinted(resolvedWash, dark, ultra)
        }
    }
    val resolvedContent = contentColor ?: when (variant) {
        GlassButtonVariant.Filled -> Color.White
        GlassButtonVariant.Plain -> when (tone) {
            GlassButtonTone.Accent -> colors.secondary
            GlassButtonTone.Neutral -> colors.onSurface
            GlassButtonTone.Destructive -> colors.error
        }
    }
    // 在场度：玻璃图层、字色、柔影一起按它落笔（不走图层 alpha，见参数说明）
    val shown = presence.coerceIn(0f, 1f)
    val fadedContent = if (shown >= 0.999f) {
        resolvedContent
    } else {
        resolvedContent.copy(alpha = resolvedContent.alpha * shown)
    }
    val fadedElevation = if (shown >= 0.999f) elevation else elevation * shown

    // 按压变换（两套物理二选一，且都在最外层：投影 / 玻璃面跟着一起动）
    val pressModifier = if (elastic) {
        Modifier
            .elasticPress(enabled = enabled)
            .graphicsLayer { alpha = if (enabled) 1f else DisabledAlpha }
    } else {
        val scale = rememberPressScale(source, pressScale, enabled, pressAnimationSpec)
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else DisabledAlpha
        }
    }
    Box(
        modifier = modifier
            .then(pressModifier)
            .then(
                if (fadedElevation > 0.dp) {
                    // 投影只落在玻璃**外面**：玻璃半透、haze 又采它自己下面那片场景，
                    // 用 Modifier.shadow 会把影子的内部一起采进玻璃里（小圆钮下半部一团灰，
                    // 见 liquidGlassShadow 的说明）。FlClash 同样只画形状外的影。
                    Modifier.liquidGlassShadow(
                        elevation = fadedElevation,
                        shape = shape,
                        color = if (dark) {
                            Color.Black.copy(alpha = 0.22f)
                        } else {
                            colors.onSurface.copy(alpha = 0.14f)
                        }
                    )
                } else {
                    Modifier
                }
            )
            .then(if (width != null) Modifier.width(width) else Modifier)
            .height(height)
            // 玻璃面：两套材质二选一（见 FrostedTopBar.hazeGlassButton）
            // - **AGSL 液态玻璃**（API 33+）：背景逐像素折射 / 色散 / 边光，FlClash 的正体；
            // - haze 的 GlassStyle 近似（低版本兜底）。
            // 边按变体分档——浅片取 regular、实底取 tinted（实底上再打满高光会把色相洗掉）
            .hazeGlassButton(
                shape = shape,
                wash = resolvedWash,
                interactionSource = source,
                pressResponse = pressResponse,
                rim = if (variant == GlassButtonVariant.Plain) {
                    LiquidGlassRim.button(dark)
                } else {
                    LiquidGlassRim.tinted(dark)
                },
                paneStyle = paneStyle,
                opacity = shown
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalGlassButtonContentColor provides fadedContent) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * 纯图标圆钮（设计稿的圆形档）：直径 = [diameter]，其余同 [GlassButton]。
 * 卡头 ✕/✓、导航返回钮、行内动作钮都走它。
 *
 * 圆形档的按压反馈同样是**放大**（不是胶囊/文字钮那种缩小）——缺省走弹性档，44dp 圆钮的
 * 涨幅 1.25×，与它原先的 1.2× 同档；`elastic = false` 时回到 [pressScale] 的缩放手感。
 */
@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    variant: GlassButtonVariant,
    modifier: Modifier = Modifier,
    tone: GlassButtonTone = GlassButtonTone.Accent,
    diameter: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    wash: Color? = null,
    contentColor: Color? = null,
    pressScale: Float = CirclePressScale,
    elastic: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    /** 在场度：淡入 / 淡出走材质（见 [GlassButton.presence]），别用图层 alpha */
    presence: Float = 1f
) {
    GlassButton(
        onClick = onClick,
        variant = variant,
        modifier = modifier,
        tone = tone,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        height = diameter,
        width = diameter,
        wash = wash,
        contentColor = contentColor,
        contentPadding = PaddingValues(0.dp),
        pressScale = pressScale,
        pressAnimationSpec = CirclePressAnimationSpec,
        elastic = elastic,
        interactionSource = interactionSource,
        presence = presence
    ) {
        // 图标换形（编辑态的铅笔 ↔ 垃圾桶、返回 ↔ 关闭）在原地交叉淡入，不"啪"一下换掉：
        // 圆钮的几何不变，换的只是里面那枚字形
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.72f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.72f))
            },
            label = "glassButtonIcon"
        ) { vector ->
            Icon(
                imageVector = vector,
                contentDescription = contentDescription,
                tint = LocalGlassButtonContentColor.current,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * 文字按钮（可带前置图标）：设计稿最常见的形态。
 * 字重固定 SemiBold（设计稿按钮字重），字号随尺寸档、可按页面覆盖。
 * [elastic] 同 [GlassButton]：缺省开（弹性档），关掉才走 [pressScale]。
 */
@Composable
fun GlassTextButton(
    text: String,
    onClick: () -> Unit,
    variant: GlassButtonVariant,
    modifier: Modifier = Modifier,
    tone: GlassButtonTone = GlassButtonTone.Accent,
    size: GlassButtonSize = GlassButtonSize.Medium,
    enabled: Boolean = true,
    shape: RoundedCornerShape = PillShape,
    height: Dp = size.height,
    fontSize: TextUnit = size.fontSize,
    textStyle: TextStyle? = null,
    leadingIcon: ImageVector? = null,
    iconSize: Dp = size.iconSize,
    leadingIconTint: Color? = null,
    wash: Color? = null,
    contentColor: Color? = null,
    elevation: Dp = 0.dp,
    pressScale: Float = 0.96f,
    elastic: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    /** 在场度：淡入 / 淡出走材质（见 [GlassButton.presence]），别用图层 alpha */
    presence: Float = 1f
) {
    GlassButton(
        onClick = onClick,
        variant = variant,
        modifier = modifier,
        tone = tone,
        size = size,
        enabled = enabled,
        shape = shape,
        height = height,
        wash = wash,
        contentColor = contentColor,
        elevation = elevation,
        pressScale = pressScale,
        elastic = elastic,
        interactionSource = interactionSource,
        presence = presence
    ) {
        leadingIcon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = leadingIconTint ?: LocalGlassButtonContentColor.current,
                modifier = Modifier.size(iconSize)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = (textStyle ?: MaterialTheme.typography.labelLarge).copy(
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold
            ),
            color = LocalGlassButtonContentColor.current,
            maxLines = 1
        )
    }
}

package com.example.periodvibe.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.draw.shadow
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
import com.example.periodvibe.ui.theme.PillShape
import com.example.periodvibe.ui.theme.isDarkTheme

// ============================================================================
// 通用玻璃按钮（Figma「iOS and iPadOS 27 (Community) → Buttons」稿）：全站按钮的唯一入口。
//
// 设计稿的按钮族 = **两种变体 × 三种色调 × 三档尺寸**（外加纯图标圆钮）：
// - 变体 Filled：实底着色（饱和度优先，只留 5% 透光，白字）；
//   变体 Plain：浅色玻璃片，**字用色调色**（常规 = systemBlue、中性 = 墨字、破坏性 = error 红）
//   ——"Delete"那种"浅片红字"就是它；设计稿里浅片比卡面亮，靠柔影 + 浅灰环读出边界。
// - 色调 Accent / Neutral / Destructive。
// - 尺寸 Small 28 / Medium 34 / Large 50（设计稿三档实测，均为胶囊形）。
// - 形态：纯文字 / 图标 + 文字（[GlassTextButton]）/ 纯图标圆钮（[GlassIconButton]）。
//
// 玻璃本体走 haze（[hazeGlassButton]）：wash 进材质 tint、采样源由外层玻璃容器给
// （抽屉面板 / 警示卡 / form sheet 卡已把自己登记为源）、内缘一圈亮线收边、
// 按压光效与折射由材质自身的交互响应播放；拿不到采样源落回实底 + 同一圈收边。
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

/** Plain 片的默认投影（设计稿的柔和浮起；浅片落在浅卡上全靠它 + 浅灰环读出边界） */
private val PlainButtonElevation = 8.dp

/** 浅色档白片 / 深色档白片（黑卡上白片亮度低一档，免得整片发白） */
private val PlainWashLight = Color(0xB8FFFFFF)
private val PlainWashDark = Color(0x24FFFFFF)

/**
 * Plain 片当前档位的底色。调用方要自己接管按压变色（如警示框动作按钮）时取它当"未按下"
 * 那一端的色值——和组件内部算出来的是同一支，传回去等于没传。
 */
@Composable
fun plainGlassWash(): Color = if (isDarkTheme()) PlainWashDark else PlainWashLight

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
 * @param elevation 投影（Plain 默认一层浅影；CTA 这类要主色光晕的传自己的）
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
    elevation: Dp = if (variant == GlassButtonVariant.Plain) PlainButtonElevation else 0.dp,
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
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val resolvedWash = wash ?: when (variant) {
        GlassButtonVariant.Filled -> when (tone) {
            GlassButtonTone.Accent -> colors.secondary.copy(alpha = FilledGlassWashAlpha)
            GlassButtonTone.Neutral -> colors.onSurface.copy(alpha = FilledGlassWashAlpha)
            GlassButtonTone.Destructive -> colors.error.copy(alpha = FilledGlassWashAlpha)
        }
        // Plain：三档色调共用同一片浅玻璃，只用字色区分（设计稿的 Delete = 浅片红字）
        GlassButtonVariant.Plain -> if (isDarkTheme()) PlainWashDark else PlainWashLight
    }
    val resolvedContent = contentColor ?: when (variant) {
        GlassButtonVariant.Filled -> Color.White
        GlassButtonVariant.Plain -> when (tone) {
            GlassButtonTone.Accent -> colors.secondary
            GlassButtonTone.Neutral -> colors.onSurface
            GlassButtonTone.Destructive -> colors.error
        }
    }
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
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        spotColor = colors.onSurface.copy(alpha = 0.12f),
                        ambientColor = colors.onSurface.copy(alpha = 0.08f)
                    )
                } else {
                    Modifier
                }
            )
            .then(if (width != null) Modifier.width(width) else Modifier)
            .height(height)
            // 玻璃面（haze）：材质自带形状、镜面与边影；Plain 片另补一道浅灰环（设计稿的边界）
            .hazeGlassButton(
                shape = shape,
                wash = resolvedWash,
                interactionSource = source,
                pressResponse = pressResponse,
                ring = if (variant == GlassButtonVariant.Plain) {
                    colors.onSurface.copy(alpha = 0.06f)
                } else {
                    null
                }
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
        CompositionLocalProvider(LocalGlassButtonContentColor provides resolvedContent) {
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
    interactionSource: MutableInteractionSource? = null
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
        interactionSource = interactionSource
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = LocalGlassButtonContentColor.current,
            modifier = Modifier.size(iconSize)
        )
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
    elevation: Dp = if (variant == GlassButtonVariant.Plain) PlainButtonElevation else 0.dp,
    pressScale: Float = 0.96f,
    elastic: Boolean = true,
    interactionSource: MutableInteractionSource? = null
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
        interactionSource = interactionSource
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

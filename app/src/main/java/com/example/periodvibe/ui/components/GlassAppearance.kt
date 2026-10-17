package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.periodvibe.domain.model.Settings
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.glass.GlassStyle

// ============================================================================
// 全站玻璃基材（两档，设置里可切，切换后立即生效）
//
// 「设置 → 通用 · 玻璃效果」两档直接映射到 haze 的两套**内建材质**：
// - REGULAR（普通，缺省）= GlassStyle.regular：内建 regularLight / regularDark，
//   浅色档 whitePoint 0.55 提亮 + chromaMultiplier 1.5 保住色相（"洗不掉色"的那一档）；
// - CLEAR（通透）= GlassStyle.clear：看得见背后内容的那一档——折射更细、模糊更浅、
//   whitePoint 更低。它与 regular 是两套光学响应，不是同一套的强弱档。
//
// 注入点在 MainActivity（按设置值提供 [LocalGlassBase]），
// 取值出口只有 [appGlassBase] 一个：底栏 / 抽屉 / 动作组 / 玻璃按钮 / 警示框全部经它取基材。
// ============================================================================

/** 当前玻璃基材。缺省 = 普通档（设置还没读出来时按普通渲染，不会闪一帧通透）。 */
val LocalGlassBase: ProvidableCompositionLocal<GlassStyle> = staticCompositionLocalOf {
    GlassStyle.regular
}

/** 应用玻璃基材（全站唯一出口）：随设置档位在 regular / clear 之间切换 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun appGlassBase(): GlassStyle = LocalGlassBase.current

/** 设置里的档位 → 具体基材（MainActivity 注入时用） */
@OptIn(ExperimentalHazeApi::class)
fun glassBaseFor(effect: Settings.GlassEffect): GlassStyle = when (effect) {
    Settings.GlassEffect.REGULAR -> GlassStyle.regular
    Settings.GlassEffect.CLEAR -> GlassStyle.clear
}

// ----------------------------------------------------------------------------
// 面板表面（form sheet 卡片 / 自绘抽屉共用的一处配方）：不透明容器色 + 玻璃内缘收边
//
// 底部抽屉（AdaptiveSheet）已改成 haze 玻璃（Backdrop + GlassStyle），不走这里；
// 这一档留给**页内覆盖层**的面板：它们要"稳定盖住背后"，而 haze 的 backgroundColor
// 画在采样内容背后、盖不住它，故取确定性做法：不透明容器色 + 内缘亮线收边。
// 容器色 = colorScheme.surfaceContainerLowest（浅色 (246,245,250) / 深色 #1F1F1F）。
// ----------------------------------------------------------------------------

/**
 * @param shape 面板形状（顶部圆角抽屉 / 四角卡片）
 * @param cornerRadius 内缘收边的圆角；同 [glassRim]：不传会按高度取半，卡片会被读成胶囊
 * @param rim 是否画内缘亮线；下缘贴屏底的沉浸档不画（收边会把贴底那条边读成一条亮线）
 */
@Composable
fun Modifier.panelGlass(
    shape: RoundedCornerShape,
    cornerRadius: Dp,
    rim: Boolean = true
): Modifier {
    val container = MaterialTheme.colorScheme.surfaceContainerLowest
    return this
        .background(container, shape)
        .then(if (rim) Modifier.glassRim(cornerRadius) else Modifier)
}

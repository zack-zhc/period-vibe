package com.example.periodvibe.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.domain.model.Settings
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.glass.ChromaticAberrationMode
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.OpticalSizePoint
import dev.chrisbanes.haze.glass.OpticalSizeValue
import dev.chrisbanes.haze.glass.RefractionProfile
import com.example.periodvibe.ui.glass.glassRim

// ============================================================================
// 全站玻璃基材（两档，设置里可切，切换后立即生效）
//
// 两档照 FlClash 的「工具 → 主题 → 液态玻璃：**标准 / 极致**」重写
// （lib/ui/liquid_glass.dart 的 `LiquidGlassStyle._standard`）。FlClash 那两个档位
// 的差别其实只有两条：
//   1. **色散**：极致档有 `dispersion`（边缘把光拆成色），标准档直接清零；
//   2. **霜化**：极致档是 `blur 0 + haze 0.72`——三成内容保留清晰、另外七成吃 15.6dp 雾化；
//      标准档把 haze 摊成**一整片** blur（15.6dp），没有"留清"的那一份。
// 另外在 dock 上，只有极致档投外影、透镜内容才走 warp；标准档改用提亮把那点清晰度补回来。
//
// haze 这边的对应物：
// - `GlassOptics.depth` = "雾化那一份占多少"：1 = 整片均匀霜化（标准），0.72 = 留 28% 清晰（极致）；
// - `chromaticAberrationStrength` = 色散：0 = 关（标准），>0 = 边缘拆色（极致，Simple 三采样）；
// - 边缘光 / 内影 / 白点按档位反向配：标准偏平（specular 低、内影重、白点多），
//   极致偏亮（specular 高、内影薄、白点少）。
//
// 注入点在 MainActivity（按设置值提供 [LocalGlassBase]），
// 取值出口只有 [appGlassBase] 一个：底栏 / 抽屉 / 动作组 / 玻璃按钮 / 警示框全部经它取基材。
// ============================================================================

/** 当前玻璃基材。缺省 = 普通档（设置还没读出来时按普通渲染，不会闪一帧通透）。 */
val LocalGlassBase: ProvidableCompositionLocal<GlassStyle> = staticCompositionLocalOf {
    GlassStyle.regular
}

/**
 * 当前档位本身（[LocalGlassBase] 只有材质，读不出是哪一档）。
 *
 * 给那些**自己写死了光学参数**的件用：底栏的胶囊来自 FlClash 的 pill 档
 * （depth 0.72 / blur 15.6），但 FlClash 的 `_standard` 会把它摊成 depth 1——
 * 这一档的差别属于"档位"而不是"材质"，所以单独下发。
 */
val LocalGlassTier: ProvidableCompositionLocal<Settings.GlassEffect> =
    staticCompositionLocalOf { Settings.GlassEffect.REGULAR }

/** 应用玻璃基材（全站唯一出口）：随设置档位在 standard / ultra 之间切换 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun appGlassBase(): GlassStyle = LocalGlassBase.current

/** 设置里的档位 → 具体基材（MainActivity 注入时用） */
@OptIn(ExperimentalHazeApi::class)
fun glassBaseFor(effect: Settings.GlassEffect, dark: Boolean): GlassStyle = when (effect) {
    // 普通 = FlClash 的**标准**档：haze 内建 regular 就是"整片均匀霜化、无色散"的那一档
    // （响应式 depth 0.65→1 / blur 20→25dp，正好是 FlClash `_standard` 把 haze 摊成一片 blur 的读法）。
    Settings.GlassEffect.REGULAR -> GlassStyle.regular
    // 通透 = FlClash 的**极致**档：留三成清晰 + 边缘拆色 + 更亮的边缘光（见 ultraGlass）。
    Settings.GlassEffect.CLEAR -> ultraGlass(dark)
}

/**
 * 通透档 = FlClash 的**极致**：留三成清晰、边缘拆色、边缘光更亮、内影更薄。
 *
 * `depth` 收到 0.72（= 当年 FlClash pill 的 haze 比例，留 28% 清晰），blur 半径同时降到
 * 14dp 左右——这一档要"看得见背后"，而不是"糊得更透"。
 */
@OptIn(ExperimentalHazeApi::class)
private fun ultraGlass(dark: Boolean): GlassStyle = GlassStyle {
    optics(
        GlassOptics(
            depth = OpticalSizeValue.Responsive(
                OpticalSizePoint(64.dp, 0.55f),
                OpticalSizePoint(176.dp, 0.72f),
                OpticalSizePoint(220.dp, 0.72f)
            ),
            blurRadius = OpticalSizeValue.Responsive(
                OpticalSizePoint(64.dp, 11.dp),
                OpticalSizePoint(176.dp, 13.dp),
                OpticalSizePoint(220.dp, 14.dp)
            ),
            refractionDisplacement = 56.dp,
            refractionProfile = RefractionProfile.Edge(24.dp),
            refractionHeightFraction = 0.20f,
            refractionFoldStrength = 0f,
            refractionDetailIntensity = 0.40f
        )
    )
    // 极致档的色散：三采样就够（Full 是七采样，肉眼在这块尺寸上分不出，成本却翻倍）
    chromaticAberrationStrength(if (dark) 0.22f else 0.30f)
    chromaticAberrationMode(ChromaticAberrationMode.Simple)
    specularIntensity(if (dark) 0.46f else 0.58f)
    edgeShadow(Color.Black.copy(alpha = if (dark) 0.18f else 0.04f))
    ambientResponse(if (dark) 0.20f else 0.32f)
    edgeSoftness(0.8.dp)
    contrast(if (dark) 0.10f else 0.07f)
    whitePoint(if (dark) -0.12f else 0.05f)
    chromaMultiplier(if (dark) 1.02f else 1.08f)
    specularExponent(16f)
    fresnelExponent(2.5f)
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

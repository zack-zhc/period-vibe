package com.example.periodvibe.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.periodvibe.domain.model.Settings
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.glass.GlassStyle

// ============================================================================
// 全局玻璃外观（设置 → 外观 · 玻璃效果：普通 / 通透）
//
// 应用内所有玻璃面共用一档外观：导航玻璃件（返回钮 / 动作组）、宿主悬浮底栏、
// 抽屉面板（AdaptiveSheet）与 form sheet 卡片都在同一份基材上再叠自己的
// 形状与着色——换档即全站生效，无需重启。
//
// - 普通 REGULAR（默认）：haze 内建 regular，磨砂柔化（各面另有按预览调校的白化/
//   模糊/边缘参数，见 FrostedTopBar.rememberNavGlassStyle）
// - 通透 CLEAR：haze 内建 clear——浅模糊（1.25dp）+ 更亮的边缘与环光，
//   内容几乎不被糊开，读作"清玻璃"
//
// 值由 MainActivity 从设置流提供；玻璃组件只读不写（默认普通，无提供者时同样成立）。
// ============================================================================

/** 当前玻璃效果档位；默认普通（regular） */
val LocalGlassAppearance: ProvidableCompositionLocal<Settings.GlassAppearance> =
    staticCompositionLocalOf { Settings.GlassAppearance.REGULAR }

/**
 * 应用玻璃基材：按设置返回 haze 内建材质（regular / clear）。
 * 调用方在此基础上再叠自己的 shape / backgroundColor / tint（以及普通档的调校参数）。
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun appGlassBase(): GlassStyle =
    if (LocalGlassAppearance.current == Settings.GlassAppearance.CLEAR) {
        GlassStyle.clear
    } else {
        GlassStyle.regular
    }

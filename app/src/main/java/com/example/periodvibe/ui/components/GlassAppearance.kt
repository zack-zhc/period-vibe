package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.glass.GlassStyle

// ============================================================================
// 全站玻璃基材（单一档）
//
// 应用内所有玻璃面共用一份基材：导航玻璃件（返回钮 / 动作组）、宿主悬浮底栏、
// 抽屉面板（AdaptiveSheet）与 form sheet 卡片都在它之上再叠自己的形状与着色。
//
// 「设置 → 外观 · 玻璃效果（普通 / 通透）」已取消（设置项、持久化列、CompositionLocal
// 一并撤掉；数据库旧列 glass_appearance 留着不动 Room 迁移，见 SettingsMapper）。
// 留下的这一档 = **haze 内建 regular 原参数**（浅色 regularLight / 深色 regularDark，
// 内建材质自己按系统明暗重放参数，调用方不必再判明暗）：
//
// - whitePoint 0.55（浅色）+ chromaMultiplier 1.5 是"提亮 + 保住色相"的那一档：
//   按参考实机（iOS 健康 App 底栏，蓝卡底 (119,223,254)）实测，玻璃把底下的近黑块
//   (14,14,18) 抬到 ≈(147,147,150)，与实机把黑鸟抬到 ≈(148,172,175) 同档。
// - 曾经把浅色档 whitePoint 压到 0.32 想"少洗一点底色"，实测量化后是走反了方向：
//   whitePoint 越低，暗部越抬不起来（0.32 只能把 (14,14,18) 抬到 (92,92,94)），
//   整块玻璃读起来就是"几乎没有材质"的通透玻璃——正是实机里**另一档**（clear）的样子。
//   故这里回到内建值，不再逐面手调。
// ============================================================================

/** 应用玻璃基材：haze 内建 regular（浅色档提亮、深色档压暗，均取内建参数） */
@OptIn(ExperimentalHazeApi::class)
fun appGlassBase(): GlassStyle = GlassStyle.regular

// ----------------------------------------------------------------------------
// 面板表面（抽屉面板 / form sheet 卡片 / 自绘抽屉共用的一处配方）：不透明容器色 + 玻璃内缘收边
//
// 面板**不走 haze 材质**——同一份配方在两种承载下表现不一致：
// - ModalBottomSheet（独立窗口）：跨窗口采样不支持，材质只画出容器色（符合预期）；
// - 页内覆盖层（设置页日期 sheet）：采得到页面，材质把背后内容照画上来，面板照样透；
//   而 haze 的 backgroundColor 画在采样内容**背后**、盖不住它（见 FrostedTopBar 的实测记录）。
//
// 模态面要的是"稳定盖住背后"（sheet 背后常有主色光晕 / CTA，透上来就是"没盖住"），
// 故取确定性做法：不透明容器色 + 内缘亮线收边——与圆钮 / 动作组那类"实心玻璃件"同档。
// 容器色 = colorScheme.surfaceContainerLowest（浅色纯白 / 深色 #1C1C1E，iOS 弹窗卡色）。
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

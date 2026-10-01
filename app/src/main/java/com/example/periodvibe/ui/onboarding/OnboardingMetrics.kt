package com.example.periodvibe.ui.onboarding

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppFormFactorMetrics
import com.example.periodvibe.ui.components.appFormFactorFor
import com.example.periodvibe.ui.components.windowSizeClassFor

// ============================================================================
// 引导页自适应度量（design-preview/onboarding-adaptive-preview.html WSC 驱动方案）：
// 同一套内容、同一个手势引擎，只按 Material Window Size Class 重排（§16 顺序不变）。
// 机位枚举统一在 ui/components/AppFormFactor.kt；WSC → 形态映射见
// appFormFactorFor(WindowSizeClass)：宽 Compact → Portrait 纵向构图；高 Compact →
// WideCompact 页内横排双列 + 底栏合并一行；宽 Medium → Wide 横排双列基础度量；
// 宽 Expanded → Tablet 900 限宽居中 + 放大构图 + CTA 限宽 420。本文件只保留页面专属度量。
// 引导页是全屏流程页（不属于主导航），宽屏各档无 Rail / 底栏，整窗即内容区。
// ============================================================================

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class OnboardingMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    // ---- 页内双列 ----

    /** 插画与文案的间距：宽 48 / 矮 40 / 平板 76 */
    val pageGap: Dp = when (factor) {
        AppFormFactor.WideCompact -> 40.dp
        AppFormFactor.Tablet -> 76.dp
        else -> 48.dp
    }

    /** 插画框（光晕随画框等比放大）：竖屏 240 / 矮 178 / 平板 320 */
    val artSize: Dp = when (factor) {
        AppFormFactor.WideCompact -> 178.dp
        AppFormFactor.Tablet -> 320.dp
        else -> 240.dp
    }

    /** 宽屏文案左对齐（阅读起点固定）；竖屏居中 */
    val copyAlignStart: Boolean = isWide

    /** 大屏页内容限宽 900 居中（HIG：留白即层级）；其余不限 */
    val contentMaxWidth: Dp = if (isTabletForm) 900.dp else Dp.Infinity

    /** 页横向内边距 */
    val pageHPadding: Dp = if (isWide) 32.dp else 30.dp

    /** 竖屏插画顶部留白（现状）；宽屏双列垂直居中，无顶部留白 */
    val artTopSpacer: Dp = if (isWide) 0.dp else 24.dp

    // ---- 文案字号（大标题负字距 -0.022em 不变） ----

    val titleFontSize: TextUnit = when (factor) {
        AppFormFactor.WideCompact -> 24.sp
        AppFormFactor.Tablet -> 34.sp
        else -> 31.sp
    }
    val titleLineHeight: TextUnit = when (factor) {
        AppFormFactor.WideCompact -> 27.sp
        AppFormFactor.Tablet -> 39.sp
        else -> 35.sp
    }
    val descFontSize: TextUnit = when (factor) {
        AppFormFactor.WideCompact -> 14.sp
        AppFormFactor.Tablet -> 17.sp
        else -> 16.sp
    }
    val descLineHeight: TextUnit = when (factor) {
        AppFormFactor.WideCompact -> 22.sp
        AppFormFactor.Tablet -> 26.sp
        else -> 25.sp
    }
    val descMaxWidth: Dp = when (factor) {
        AppFormFactor.WideCompact -> 330.dp
        AppFormFactor.Tablet -> 400.dp
        AppFormFactor.Wide -> 340.dp
        else -> 300.dp
    }

    // ---- 底部：指示器 + CTA ----

    /** 矮高度：底栏合并一行（指示器居左 / CTA 居右）；其余纵向堆叠 */
    val bottomIsRow: Boolean = isCompactHeight

    val bottomHPadding: Dp = when (factor) {
        AppFormFactor.WideCompact -> 30.dp
        AppFormFactor.Tablet -> 32.dp
        else -> 26.dp
    }
    /** 系统 inset 之外的底部附加留白 */
    val bottomBottomPadding: Dp = if (isTabletForm) 40.dp else 22.dp
    /** 指示器与 CTA 的间距（底栏一行时为 0，用 weight 分隔） */
    val indicatorBottomPadding: Dp = when (factor) {
        AppFormFactor.WideCompact -> 0.dp
        AppFormFactor.Tablet -> 24.dp
        else -> 26.dp
    }

    /** CTA 固定宽（仅矮高度 236，居右拇指热区）；其余由 max 约束 */
    val ctaFixedWidth: Dp = if (isCompactHeight) 236.dp else Dp.Unspecified

    /** CTA 限宽：竖屏全宽 / 宽屏与平板 420 居中 */
    val ctaMaxWidth: Dp = if (isWide) 420.dp else Dp.Infinity

    val ctaHeight: Dp = if (isCompactHeight) 46.dp else 56.dp
    val ctaFontSize: TextUnit = if (isCompactHeight) 15.5.sp else 17.sp

    /** 大屏氛围光斑等比放大（画幅变大后色彩浓度不稀释） */
    val glowScale: Float = if (isTabletForm) 1.25f else 1f

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: OnboardingMetrics = OnboardingMetrics(AppFormFactor.Portrait)

        /** 运行时入口：整窗 Material Window Size Class 取档（calculateWindowSizeClass()） */
        fun forWindowSizeClass(windowSizeClass: WindowSizeClass): OnboardingMetrics =
            OnboardingMetrics(appFormFactorFor(windowSizeClass))

        /** 整窗 dp 尺寸取档（@Preview 机位规格入口） */
        fun forWindowSize(windowSize: DpSize): OnboardingMetrics =
            forWindowSizeClass(windowSizeClassFor(windowSize))
    }
}

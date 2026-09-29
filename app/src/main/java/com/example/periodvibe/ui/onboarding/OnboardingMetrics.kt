package com.example.periodvibe.ui.onboarding

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// 引导页自适应度量（design-preview/onboarding-adaptive-preview.html 三机位方案）：
// 同一套内容、同一个手势引擎，只按可用空间重排（§16 顺序不变）。
// 引导页是全屏流程页（不属于主导航），宽屏下没有 Rail / 底栏——只做内容重排。
// - Portrait     手机竖屏 <600dp：每页纵向构图（插画上 / 文案下）+ 全宽 CTA（现状不变）
// - Wide         宽屏 ≥600dp（折叠内屏等）：页内横排双列（插画左 / 文案右左对齐）
// - WideCompact  宽屏 + 矮高度（手机横屏 ≈844×390）：双列 + 纵向度量全压缩，
//                底栏合并一行（指示器居左 / CTA 限宽居右，拇指热区）
// - Tablet       ≥840dp 且高 ≥600dp（平板/大屏）：双列放大、900dp 限宽居中、
//                CTA 限宽 420 居中，不再横贯全屏
// 断点与 MainActivity / HomeMetrics 对齐：窗口宽 ≥600dp 进入宽屏形态。
// ============================================================================

enum class OnboardingFormFactor { Portrait, Wide, WideCompact, Tablet }

/** 按窗口宽高判定机位形态（与 homeFormFactorFor 同断点） */
fun onboardingFormFactorFor(width: Dp, height: Dp): OnboardingFormFactor = when {
    width >= 840.dp && height >= 600.dp -> OnboardingFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> OnboardingFormFactor.WideCompact
    width >= 600.dp -> OnboardingFormFactor.Wide
    else -> OnboardingFormFactor.Portrait
}

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class OnboardingMetrics(val factor: OnboardingFormFactor) {

    /** 页内横排双列（插画左 / 文案右）；false = 纵向堆叠 */
    val isWide: Boolean = factor != OnboardingFormFactor.Portrait

    /** 大屏形态：限宽居中 + 放大构图 */
    val isTabletForm: Boolean = factor == OnboardingFormFactor.Tablet

    /** 矮高度（手机横屏）：纵向度量全压缩 + 底栏合并一行 */
    val isCompactHeight: Boolean = factor == OnboardingFormFactor.WideCompact

    // ---- 页内双列 ----

    /** 插画与文案的间距：宽 48 / 矮 40 / 平板 76 */
    val pageGap: Dp = when (factor) {
        OnboardingFormFactor.WideCompact -> 40.dp
        OnboardingFormFactor.Tablet -> 76.dp
        else -> 48.dp
    }

    /** 插画框（光晕随画框等比放大）：竖屏 240 / 矮 178 / 平板 320 */
    val artSize: Dp = when (factor) {
        OnboardingFormFactor.WideCompact -> 178.dp
        OnboardingFormFactor.Tablet -> 320.dp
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
        OnboardingFormFactor.WideCompact -> 24.sp
        OnboardingFormFactor.Tablet -> 34.sp
        else -> 31.sp
    }
    val titleLineHeight: TextUnit = when (factor) {
        OnboardingFormFactor.WideCompact -> 27.sp
        OnboardingFormFactor.Tablet -> 39.sp
        else -> 35.sp
    }
    val descFontSize: TextUnit = when (factor) {
        OnboardingFormFactor.WideCompact -> 14.sp
        OnboardingFormFactor.Tablet -> 17.sp
        else -> 16.sp
    }
    val descLineHeight: TextUnit = when (factor) {
        OnboardingFormFactor.WideCompact -> 22.sp
        OnboardingFormFactor.Tablet -> 26.sp
        else -> 25.sp
    }
    val descMaxWidth: Dp = when (factor) {
        OnboardingFormFactor.WideCompact -> 330.dp
        OnboardingFormFactor.Tablet -> 400.dp
        OnboardingFormFactor.Wide -> 340.dp
        else -> 300.dp
    }

    // ---- 底部：指示器 + CTA ----

    /** 矮高度：底栏合并一行（指示器居左 / CTA 居右）；其余纵向堆叠 */
    val bottomIsRow: Boolean = isCompactHeight

    val bottomHPadding: Dp = when (factor) {
        OnboardingFormFactor.WideCompact -> 30.dp
        OnboardingFormFactor.Tablet -> 32.dp
        else -> 26.dp
    }
    /** 系统 inset 之外的底部附加留白 */
    val bottomBottomPadding: Dp = if (isTabletForm) 40.dp else 22.dp
    /** 指示器与 CTA 的间距（底栏一行时为 0，用 weight 分隔） */
    val indicatorBottomPadding: Dp = when (factor) {
        OnboardingFormFactor.WideCompact -> 0.dp
        OnboardingFormFactor.Tablet -> 24.dp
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
        val Default: OnboardingMetrics = OnboardingMetrics(OnboardingFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): OnboardingMetrics =
            OnboardingMetrics(onboardingFormFactorFor(width, height))
    }
}

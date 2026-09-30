package com.example.periodvibe.ui.home

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.HomeHeroShape
import com.example.periodvibe.ui.theme.HomeListShape

// ============================================================================
// 首页自适应度量（design-preview/home-adaptive-preview.html 三机位方案）：
// 同一套内容、同一个手势引擎，只按可用空间重排（§16 顺序不变）。
// - Portrait     手机竖屏 <600dp：单列瀑布流（现状不变）+ 半透明底栏
// - Wide         宽屏 ≥600dp（折叠内屏等）：双列，宽屏基础度量
// - WideCompact  宽屏 + 矮高度（手机横屏 ≈844×390）：双列一屏放尽，纵向度量全压缩
// - Tablet       ≥840dp 且高 ≥600dp（平板/大屏）：双列放大、920dp 限宽居中、
//                垂直安全居中，底部抽屉升级为 iPad 式居中 form sheet
// 断点与 MainActivity 对齐：窗口宽 ≥600dp 切左侧 NavigationRail 并隐藏底栏；
// 这里按内容区（Rail 之外）的宽高进一步分档。
// 注意：本文件度量只服务页面内容排布；盖满全窗的模态抽屉（记录/相位详情）
// 形态分档另按整窗宽高取档（HomeScreen sheetMetrics / rememberWindowDpSize），
// 内容区分档在折叠屏展开会掉出 Tablet 档，误把 form sheet 降成底部抽屉。
// ============================================================================

enum class HomeFormFactor { Portrait, Wide, WideCompact, Tablet }

/** 按内容区（Rail 之外）宽高判定机位形态 */
fun homeFormFactorFor(width: Dp, height: Dp): HomeFormFactor = when {
    width >= 840.dp && height >= 600.dp -> HomeFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> HomeFormFactor.WideCompact
    width >= 600.dp -> HomeFormFactor.Wide
    else -> HomeFormFactor.Portrait
}

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class HomeMetrics(val factor: HomeFormFactor) {

    /** 双列（相位环 Hero 左 / 问候·概览·CTA 右）；false = 单列瀑布流 */
    val isWide: Boolean = factor != HomeFormFactor.Portrait

    /** 大屏形态：限宽居中构图 + 居中 form sheet */
    val isTabletForm: Boolean = factor == HomeFormFactor.Tablet

    /** 矮高度（手机横屏）：纵向度量全压缩，环形为可用高度让路 */
    val isCompactHeight: Boolean = factor == HomeFormFactor.WideCompact

    /** 宽屏但非平板（折叠内屏等）：双列 + 宽屏基础度量 */
    private val isWideRegular: Boolean = factor == HomeFormFactor.Wide || isCompactHeight

    // ---- 页面框架 ----

    /** 内容限宽：竖屏 560（现状）/ 平板 920 居中（HIG：行长可读、留白即层级）/ 其余不限 */
    val contentMaxWidth: Dp = when (factor) {
        HomeFormFactor.Portrait -> 560.dp
        HomeFormFactor.Tablet -> 920.dp
        else -> Dp.Unspecified
    }
    val screenStartPadding: Dp = when {
        isCompactHeight -> 16.dp
        isTabletForm -> 32.dp
        else -> AppSpacing.lg + AppSpacing.xs
    }
    val screenEndPadding: Dp = if (isTabletForm) 32.dp else AppSpacing.lg + AppSpacing.xs

    /** 系统 inset 之外的顶部附加留白：矮高度让位内容，其余为悬浮顶栏预留 46dp */
    fun contentTopPadding(statusBarInset: Dp): Dp =
        statusBarInset + if (isCompactHeight) AppSpacing.md else 46.dp + AppSpacing.lg

    fun contentBottomPadding(navBarInset: Dp): Dp =
        navBarInset + if (isCompactHeight) AppSpacing.sm else AppSpacing.md

    // ---- 双列排布 ----

    val columnGap: Dp = if (isTabletForm) 32.dp else 20.dp
    val infoGap: Dp = if (isTabletForm) 14.dp else 10.dp

    // ---- 相位环 Hero ----

    /** 环形直径上限：竖屏仍取 min(列宽×0.92, cap)；横屏由可用高度进一步压缩 */
    val ringSizeCap: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 208.dp
        HomeFormFactor.Tablet -> 300.dp
        else -> 260.dp
    }
    val ringStroke: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 14.dp
        HomeFormFactor.Tablet -> 18.dp
        else -> 16.dp
    }
    val heroShape: Shape = if (isTabletForm) RoundedCornerShape(30.dp) else HomeHeroShape
    val heroPadTop: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 16.dp
        HomeFormFactor.Tablet -> 30.dp
        else -> AppSpacing.xl + AppSpacing.xxs
    }
    val heroPadBottom: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 14.dp
        HomeFormFactor.Tablet -> 26.dp
        else -> AppSpacing.lg + AppSpacing.xxs
    }
    val heroPadH: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 18.dp
        HomeFormFactor.Tablet -> 26.dp
        else -> AppSpacing.lg
    }
    val backToTodayTopPad: Dp = if (isCompactHeight) AppSpacing.sm else AppSpacing.md + AppSpacing.xxs

    // ---- 环心文案 ----

    val bigNumberFontSize: TextUnit = when {
        isTabletForm -> 60.sp
        isWideRegular -> 42.sp
        else -> 56.sp
    }
    val ringLabelFontSize: TextUnit = if (isWideRegular) 10.sp else 11.sp
    val ringSubFontSize: TextUnit = if (isWideRegular) 12.sp else 13.sp

    // ---- 问候区 ----

    val greetingFontSize: TextUnit = if (isWideRegular) 25.sp else 34.sp
    val greetingDateFontSize: TextUnit = if (isWideRegular) 13.sp else 14.sp
    val pillFontSize: TextUnit = if (isWideRegular) 12.5.sp else 13.sp
    val pillPadH: Dp = if (isWideRegular) 12.dp else AppSpacing.lg - 2.dp
    val pillPadV: Dp = if (isWideRegular) 6.dp else 7.dp

    // ---- 今日概览分组列表 ----

    val listShape: Shape = if (isTabletForm) RoundedCornerShape(24.dp) else HomeListShape
    val rowMinHeight: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 44.dp
        HomeFormFactor.Tablet -> 56.dp
        else -> 54.dp
    }
    val rowTextSize: TextUnit = if (isCompactHeight) 14.sp else 15.sp
    val rowIconTileSize: Dp = if (isCompactHeight) 28.dp else 30.dp
    val rowHPadding: Dp = if (isCompactHeight) 16.dp else 18.dp
    val rowVPadding: Dp = if (isCompactHeight) 9.dp else 12.dp
    val rowSpacing: Dp = if (isCompactHeight) 10.dp else AppSpacing.md
    val listHeaderPadTop: Dp = if (isCompactHeight) 12.dp else 14.dp
    val listHeaderPadH: Dp = if (isCompactHeight) 16.dp else 18.dp
    val listHeaderPadBottom: Dp = if (isCompactHeight) 4.dp else 6.dp

    // ---- CTA ----

    val ctaHeight: Dp = when (factor) {
        HomeFormFactor.WideCompact -> 48.dp
        HomeFormFactor.Tablet -> 56.dp
        else -> 54.dp
    }
    val ctaFontSize: TextUnit = when (factor) {
        HomeFormFactor.WideCompact -> 15.sp
        HomeFormFactor.Tablet -> 16.5.sp
        else -> 16.sp
    }

    // ---- 空状态 ----

    val haloSize: Dp = if (isCompactHeight) 120.dp else 176.dp
    val haloImageSize: Dp = if (isCompactHeight) 100.dp else 148.dp
    val emptyTitleFontSize: TextUnit = if (isCompactHeight) 18.sp else 22.sp
    val emptyTitleTopPad: Dp = if (isCompactHeight) 12.dp else AppSpacing.lg
    val emptyMsgFontSize: TextUnit = if (isCompactHeight) 12.5.sp else 13.sp
    val emptyMsgMaxWidth: Dp = if (isCompactHeight) 220.dp else 250.dp

    // ---- 抽屉 / form sheet ----

    /** 大屏：底部抽屉升级为 iPad 式居中 form sheet（模态任务配遮罩渐暗，§12） */
    val useCenteredFormSheet: Boolean = isTabletForm

    /** 宽屏底部抽屉限宽 600 居中（内容区拇指可及）；竖屏维持 M3 默认（640） */
    val bottomSheetMaxWidth: Dp = if (isWide) 600.dp else 640.dp

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: HomeMetrics = HomeMetrics(HomeFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): HomeMetrics =
            HomeMetrics(homeFormFactorFor(width, height))
    }
}

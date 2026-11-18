package com.example.periodvibe.ui.home

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.ui.glass.AppFormFactor
import com.example.periodvibe.ui.glass.AppFormFactorMetrics
import com.example.periodvibe.ui.glass.appFormFactorFor
import com.example.periodvibe.ui.glass.windowSizeClassFor
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.cardShapeFor

// ============================================================================
// 首页自适应度量（design-preview/home-adaptive-preview.html WSC 驱动方案）：
// 同一套内容、同一个手势引擎，只按 Material Window Size Class 重排（§16 顺序不变）。
// 机位枚举统一在 ui/components/AppFormFactor.kt；WSC → 形态的映射见
// appFormFactorFor(WindowSizeClass)（宽 Compact → Portrait；高 Compact → WideCompact；
// 宽 Medium → Wide；宽 Expanded → Tablet），本文件只保留页面专属的视觉度量。
// 档位按整窗计算，与预览帧视口口径一致；折叠展开 851×882 与平板
// 1180×820 同入 Tablet 档（限宽 920 在前者不生效，差异仅放大度量与留白比例）。
// Activity 走系统默认销毁重建（manifest 不声明 configChanges），
// calculateWindowSizeClass() 的配置链路每次重建都是新鲜值。
// ============================================================================

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class HomeMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    /** 宽屏但非平板（折叠内屏等）：双列 + 宽屏基础度量 */
    private val isWideRegular: Boolean = factor == AppFormFactor.Wide || isCompactHeight

    // ---- 页面框架 ----

    /** 内容限宽：竖屏 560（现状）/ 平板 920 居中（HIG：行长可读、留白即层级）/ 其余不限 */
    val contentMaxWidth: Dp = when (factor) {
        AppFormFactor.Portrait -> 560.dp
        AppFormFactor.Tablet -> 920.dp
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
        AppFormFactor.WideCompact -> 208.dp
        AppFormFactor.Tablet -> 300.dp
        else -> 260.dp
    }
    val ringStroke: Dp = when (factor) {
        AppFormFactor.WideCompact -> 14.dp
        AppFormFactor.Tablet -> 18.dp
        else -> 16.dp
    }
    val heroShape: Shape = cardShapeFor(isWide)
    val heroPadTop: Dp = when (factor) {
        AppFormFactor.WideCompact -> 16.dp
        AppFormFactor.Tablet -> 30.dp
        else -> AppSpacing.xl + AppSpacing.xxs
    }
    val heroPadBottom: Dp = when (factor) {
        AppFormFactor.WideCompact -> 14.dp
        AppFormFactor.Tablet -> 26.dp
        else -> AppSpacing.lg + AppSpacing.xxs
    }
    val heroPadH: Dp = when (factor) {
        AppFormFactor.WideCompact -> 18.dp
        AppFormFactor.Tablet -> 26.dp
        else -> AppSpacing.lg
    }
    /** 回到今天插槽高度：胶囊本体（16sp 行高 + 上下 8dp 内距 = 32dp）+ 与环的间距。
     *  常驻占位，胶囊进出不改变卡片高度（擦洗跨过"今天"时下方卡片不跳，§2 直接操控） */
    val backToTodaySlotH: Dp = if (isCompactHeight) 40.dp else 46.dp

    /**
     * Hero 卡底部动作槽里的按钮高度。
     *
     * 那格槽同时装「回到今天」和周期动作（记录 / 开始 / 结束）：按钮比槽矮一点点，
     * 槽高不变，于是"擦洗中 ↔ 平时"切换时卡片高度、下方卡片位置都不动。
     */
    val heroActionHeight: Dp = if (isCompactHeight) 38.dp else 44.dp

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

    // 行式列表卡，圆角同设置组卡（ListCardShape 24，FlClash AppCorner.xl）；
    // hero 环卡（heroShape）仍是内容卡的 34/32，两族各归各位
    val listShape: Shape = ListCardShape
    val rowMinHeight: Dp = when (factor) {
        AppFormFactor.WideCompact -> 44.dp
        AppFormFactor.Tablet -> 56.dp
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
    // 首页所有周期主操作（开始 / 记录 / 编辑）共用 [heroActionHeight] 这一档，
    // 不再有"空态 CTA 高 54/56、卡片内动作 44"两套尺寸（见 HomeScreen 的 CyclePrimaryButton）

    // ---- 空状态 ----

    val haloSize: Dp = if (isCompactHeight) 120.dp else 176.dp
    // 相位绽放花（正方形插画，空状态 Hero，见 PhaseBloom.kt）
    val bloomSize: Dp = if (isCompactHeight) 104.dp else 150.dp
    val emptyTitleFontSize: TextUnit = if (isCompactHeight) 18.sp else 22.sp
    val emptyTitleTopPad: Dp = if (isCompactHeight) 12.dp else AppSpacing.lg
    val emptyMsgFontSize: TextUnit = if (isCompactHeight) 12.5.sp else 13.sp
    val emptyMsgMaxWidth: Dp = if (isCompactHeight) 220.dp else 250.dp

    // 空状态功能预告瓦卡（并列两卡，取代原两行列表）：瓦片比列表行大一档作卡锚点
    val featureTileIconSize: Dp = if (isCompactHeight) 30.dp else 34.dp
    val featureTileIconGlyphSize: Dp = if (isCompactHeight) 17.dp else 19.dp
    val featureTilePadH: Dp = if (isCompactHeight) 14.dp else 16.dp
    val featureTilePadV: Dp = if (isCompactHeight) 12.dp else 14.dp
    val featureTileTitleFontSize: TextUnit = rowTextSize
    val featureTileDescFontSize: TextUnit = if (isCompactHeight) 11.5.sp else 12.5.sp

    // ---- 抽屉 / form sheet：useCenteredFormSheet / bottomSheetMaxWidth 见 AppFormFactorMetrics ----

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: HomeMetrics = HomeMetrics(AppFormFactor.Portrait)

        /** 运行时入口：整窗 Material Window Size Class 取档（calculateWindowSizeClass()） */
        @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
        fun forWindowSizeClass(windowSizeClass: WindowSizeClass): HomeMetrics =
            HomeMetrics(appFormFactorFor(windowSizeClass))

        /** 整窗 dp 尺寸取档（@Preview 机位规格入口） */
        @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
        fun forWindowSize(windowSize: DpSize): HomeMetrics =
            forWindowSizeClass(windowSizeClassFor(windowSize))
    }
}

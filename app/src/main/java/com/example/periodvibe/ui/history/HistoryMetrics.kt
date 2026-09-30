package com.example.periodvibe.ui.history

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppFormFactorMetrics
import com.example.periodvibe.ui.components.appFormFactorFor

// ============================================================================
// 历史记录页自适应度量（design-preview/history-adaptive-preview.html 三机位方案）：
// 同一套内容、同一个手势引擎，只按可用空间重排（§16 顺序不变）。
// 机位枚举与断点判定统一在 ui/components/AppFormFactor.kt，本文件只保留页面专属度量。
// 历史页为 NavDisplay 目的地：导航栏常驻后宽屏 Rail 在场（showRail && chromeVisible），
// 页面级 BoxWithConstraints 的宽度为 Rail 之外的内容区（再扣横向 inset）——断点按该
// 内容区宽高判定。
// 注意：本文件度量只服务页面内容排布；盖满全窗的模态编辑抽屉形态分档另按整窗宽高
// 取档（HistoryScreen sheetMetrics / rememberWindowDpSize），内容区分档在折叠屏
// 展开会掉出 Tablet 档，误把 form sheet 降成底部抽屉。
// ============================================================================

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class HistoryMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    // ---- 页面框架 ----

    /** 双列整体限宽：平板 924 居中（与日历页平板机位同一限宽）/ 其余不限 */
    val contentMaxWidth: Dp = if (isTabletForm) 924.dp else Dp.Unspecified

    /** 双列栏距：横屏 20 / 平板 32 */
    val columnGap: Dp = if (isTabletForm) 32.dp else 20.dp

    /** 左列宽（大标题+统计常驻）：横屏 264 / 平板 340 */
    val sideColumnWidth: Dp = if (isTabletForm) 340.dp else 264.dp

    /** 编辑态：统计/年份头收起，选择行限宽居中 */
    val editListMaxWidth: Dp = 640.dp

    /** 顶栏之下内容起始附加高：竖屏 68（现状）/ 横屏 56 / 平板 62（预览 --nav-h 扣状态栏） */
    val contentTopReserve: Dp = when {
        isCompactHeight -> 56.dp
        isTabletForm -> 62.dp
        else -> 68.dp
    }

    /** 屏幕两侧留白：横屏 20 / 平板 32 / 竖屏 20（现状卡片自带 20，列表层不再加） */
    val screenHPadding: Dp = if (isTabletForm) 32.dp else 20.dp

    // ---- 大标题 ----

    val largeTitleFontSize: TextUnit = if (isCompactHeight) 25.sp else 34.sp
    val largeSubFontSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp

    // ---- 统计 2×2 ----

    val statGridGap: Dp = when {
        isCompactHeight -> 10.dp
        isTabletForm -> 16.dp
        else -> 14.dp
    }
    val statTileShape: Shape = when {
        isCompactHeight -> RoundedCornerShape(16.dp)
        isTabletForm -> RoundedCornerShape(22.dp)
        else -> StatTileShape20
    }
    val statTileTopPadding: Dp = when {
        isCompactHeight -> 10.dp
        isTabletForm -> 16.dp
        else -> 14.dp
    }
    val statTileBottomPadding: Dp = when {
        isCompactHeight -> 12.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val statTileHPadding: Dp = when {
        isCompactHeight -> 12.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val statValueFontSize: TextUnit = if (isCompactHeight) 20.sp else 27.sp
    val statRangeFontSize: TextUnit = if (isCompactHeight) 17.sp else 22.sp
    val statLabelFontSize: TextUnit = if (isCompactHeight) 11.sp else 12.sp
    val statUnitFontSize: TextUnit = if (isCompactHeight) 11.5.sp else 13.sp
    val statValueTopPadding: Dp = if (isCompactHeight) 6.dp else 8.dp

    /** 共享 StatTile 度量投影（ui/components/StatTile.kt；历史页不设跨行最小高 = 现状） */
    fun statTileMetrics() = com.example.periodvibe.ui.components.StatTileMetrics(
        shape = statTileShape,
        hPadding = statTileHPadding,
        topPadding = statTileTopPadding,
        bottomPadding = statTileBottomPadding,
        labelFontSize = statLabelFontSize,
        unitFontSize = statUnitFontSize,
        valueTopPadding = statValueTopPadding
    )

    // ---- 列表（年份头 + 周期卡 / 编辑行） ----

    /** 列表项间距：横屏 12 / 其余 16（现状） */
    val listItemSpacing: Dp = if (isCompactHeight) 12.dp else 16.dp

    /** 卡片横向内边距：竖屏 20（现状）/ 宽屏 0（列已给足留白） */
    val cardHPadding: Dp = if (isWide) 0.dp else 20.dp

    val cycleCardShape: Shape = if (isTabletForm) RoundedCornerShape(24.dp) else CycleCardShape22

    val cardHeadTopPadding: Dp = when {
        isCompactHeight -> 10.dp
        isTabletForm -> 16.dp
        else -> 14.dp
    }
    val cardHeadBottomPadding: Dp = when {
        isCompactHeight -> 8.dp
        isTabletForm -> 12.dp
        else -> 10.dp
    }
    val cardHeadHPadding: Dp = when {
        isCompactHeight -> 14.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val cardIconSize: Dp = if (isCompactHeight) 34.dp else 40.dp
    val cardIconInnerSize: Dp = if (isCompactHeight) 17.dp else 20.dp
    val cardTitleFontSize: TextUnit = if (isCompactHeight) 14.sp else 15.sp

    val dotsHPadding: Dp = when {
        isCompactHeight -> 14.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val dotsBottomPadding: Dp = when {
        isCompactHeight -> 11.dp
        isTabletForm -> 16.dp
        else -> 14.dp
    }

    val recRowVPadding: Dp = when {
        isCompactHeight -> 5.dp
        isTabletForm -> 8.dp
        else -> 7.dp
    }

    val yearFontSize: TextUnit = when {
        isCompactHeight -> 19.sp
        isTabletForm -> 24.sp
        else -> 22.sp
    }

    /** 编辑行卡内边距：横屏 10/14 / 其余 12/16（现状） */
    val editRowVPadding: Dp = if (isCompactHeight) 10.dp else 12.dp
    val editRowHPadding: Dp = if (isCompactHeight) 14.dp else 16.dp

    // ---- 悬浮批量操作条 ----

    val barHeight: Dp = if (isCompactHeight) 54.dp else 60.dp
    val barBottomMargin: Dp = if (isCompactHeight) 12.dp else 16.dp

    /** 宽屏操作条限宽 560 居中；竖屏通栏（现状） */
    val barMaxWidth: Dp = if (isWide) 560.dp else Dp.Unspecified

    // ---- 空状态 ----

    val emptyRingSize: Dp = when {
        isCompactHeight -> 200.dp
        isTabletForm -> 300.dp
        else -> 320.dp
    }
    val emptyTitleFontSize: TextUnit = if (isCompactHeight) 18.sp else 25.sp
    val emptyMsgFontSize: TextUnit = when {
        isCompactHeight -> 13.sp
        isTabletForm -> 15.sp
        else -> 14.sp
    }
    val emptyMsgMaxWidth: Dp = when {
        isCompactHeight -> 220.dp
        isTabletForm -> 280.dp
        else -> 250.dp
    }
    val emptyCtaWidth: Dp = when {
        isCompactHeight -> 200.dp
        isTabletForm -> 280.dp
        else -> 260.dp
    }
    val emptyCtaHeight: Dp = when {
        isCompactHeight -> 48.dp
        isTabletForm -> 56.dp
        else -> 54.dp
    }
    val emptyCtaFontSize: TextUnit = if (isCompactHeight) 14.5.sp else 15.5.sp

    /** 空态 CTA 与文案间距：竖屏 30 / 横屏 20 / 平板 22 */
    val emptyCtaTopPadding: Dp = when {
        isCompactHeight -> 20.dp
        isTabletForm -> 22.dp
        else -> 30.dp
    }

    /** 宽屏空态双列（环左 / 文案+CTA 右）间距：横屏 40 / 平板 64 */
    val emptyColumnGap: Dp = if (isTabletForm) 64.dp else 40.dp

    // ---- 编辑记录抽屉 / form sheet：useCenteredFormSheet / bottomSheetMaxWidth 见 AppFormFactorMetrics ----

    companion object {
        /** 周期卡圆角（预览 .cyc-card 22dp） */
        private val CycleCardShape22 = RoundedCornerShape(22.dp)

        /** 统计瓷砖圆角（预览 .stat-tile 20dp） */
        private val StatTileShape20 = RoundedCornerShape(20.dp)

        /** 默认竖屏度量（参数默认值用） */
        val Default: HistoryMetrics = HistoryMetrics(AppFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): HistoryMetrics =
            HistoryMetrics(appFormFactorFor(width, height))
    }
}

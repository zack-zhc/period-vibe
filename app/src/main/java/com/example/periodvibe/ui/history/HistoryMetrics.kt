package com.example.periodvibe.ui.history

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// 历史记录页自适应度量（design-preview/history-adaptive-preview.html 三机位方案）：
// 同一套内容、同一个手势引擎，只按可用空间重排（§16 顺序不变）。
// - Portrait    内容区 <600dp：单列瀑布流（大标题 → 统计 2×2 → 年份分组 → 周期卡）现状不变
// - Wide        ≥600dp（折叠内屏等）：双列分工（左列大标题+统计固定 / 右列列表独立滚动）
// - WideCompact ≥600dp + 矮高度（手机横屏 ≈844×390）：双列 + 纵向度量全压缩
// - Tablet      ≥840dp 且高 ≥600dp（平板/大屏）：双列放大、924dp 限宽居中，
//               编辑记录抽屉升级为 iPad 式居中 form sheet
// 历史页为 NavDisplay 目的地：导航栏常驻后宽屏 Rail 在场（showRail && chromeVisible），
// 页面级 BoxWithConstraints 的宽度为 Rail 之外的内容区（再扣横向 inset）——断点按该
// 内容区宽高判定，与 HomeMetrics 的 600dp 阈值同档。
// 注意：本文件度量只服务页面内容排布；盖满全窗的模态编辑抽屉形态分档另按整窗宽高
// 取档（HistoryScreen sheetMetrics / rememberWindowDpSize），内容区分档在折叠屏
// 展开会掉出 Tablet 档，误把 form sheet 降成底部抽屉。
// ============================================================================

enum class HistoryFormFactor { Portrait, Wide, WideCompact, Tablet }

/** 按内容区宽高判定机位形态（历史页无 Rail，内容区 = 窗口扣除横向 inset） */
fun historyFormFactorFor(width: Dp, height: Dp): HistoryFormFactor = when {
    width >= 840.dp && height >= 600.dp -> HistoryFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> HistoryFormFactor.WideCompact
    width >= 600.dp -> HistoryFormFactor.Wide
    else -> HistoryFormFactor.Portrait
}

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class HistoryMetrics(val factor: HistoryFormFactor) {

    /** 双列分工（左列大标题+统计 / 右列列表独立滚动）；false = 单列瀑布流 */
    val isWide: Boolean = factor != HistoryFormFactor.Portrait

    /** 大屏形态：限宽居中构图 + 居中 form sheet */
    val isTabletForm: Boolean = factor == HistoryFormFactor.Tablet

    /** 矮高度（手机横屏）：纵向度量全压缩，为可用高度让路 */
    val isCompactHeight: Boolean = factor == HistoryFormFactor.WideCompact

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

    // ---- 编辑记录抽屉 / form sheet ----

    /** 大屏：底部抽屉升级为 iPad 式居中 form sheet（模态任务配遮罩渐暗，§12） */
    val useCenteredFormSheet: Boolean = isTabletForm

    /** 宽屏底部抽屉限宽 600 居中；竖屏维持 M3 默认（640） */
    val bottomSheetMaxWidth: Dp = if (isWide) 600.dp else 640.dp

    companion object {
        /** 周期卡圆角（预览 .cyc-card 22dp） */
        private val CycleCardShape22 = RoundedCornerShape(22.dp)

        /** 统计瓷砖圆角（预览 .stat-tile 20dp） */
        private val StatTileShape20 = RoundedCornerShape(20.dp)

        /** 默认竖屏度量（参数默认值用） */
        val Default: HistoryMetrics = HistoryMetrics(HistoryFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): HistoryMetrics =
            HistoryMetrics(historyFormFactorFor(width, height))
    }
}

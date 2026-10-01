package com.example.periodvibe.ui.statistics

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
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
// 统计页自适应度量（design-preview/statistics-adaptive-preview.html WSC 驱动方案）：
// 同一套内容、同一个手势引擎，只按 Material Window Size Class 重排（§16 顺序不变）。
// 机位枚举统一在 ui/components/AppFormFactor.kt；WSC → 形态映射见
// appFormFactorFor(WindowSizeClass)：宽 Compact → Portrait 单列；高 Compact →
// WideCompact 压缩双列；宽 Medium → Wide 双列（左列 264 / 图表 210）；
// 宽 Expanded → Tablet 924 限宽居中双列（左列 340 / 图表 240）。本文件只保留页面专属度量。
// 档位按整窗判定（与预览帧视口口径一致）；WideCompact 档内的超矮/基础/放松三小档
// 仍按扣除顶栏后的可用高（布局派生，chromeFreeHeight）细分——真实机型横屏高度连续，
// 不按 WSC 高度档一刀切。统计页无盖满全窗的模态抽屉，不需要独立 sheet 链路。
// ============================================================================

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class StatisticsMetrics(
    override val factor: AppFormFactor,
    /** 扣除顶栏/挖孔 inset 后的可用高（chrome-free）：真实机型横屏高度与顶部 inset 都
     *  连续变化（不等同设计稿 390dp / 30dp），矮高度档内按它再做分档压缩 */
    private val chromeFreeHeight: Dp = Dp.Infinity
) : AppFormFactorMetrics {

    /** 超矮可用高（<360dp：小屏机横屏 / 挖孔留顶的大 inset / 分屏 / 窗口缩放）：
     *  左列摘要再压一档并隐藏装饰性副标题与 hero 元信息行，
     *  保证"大标题+规律性+指标"在绝大多数真实横屏高度内不溢出；仍溢出时由左列滚动兜底 */
    val isUltraShort: Boolean = isCompactHeight && chromeFreeHeight < 360.dp

    /** 放松档（可用高 ≥430dp：大屏机横屏等富余于设计稿 390dp 的机位）：
     *  高度富余时适度放大回弹，避免"更富余却用最紧压缩"的局促感 */
    val isRelaxedCompact: Boolean = isCompactHeight && chromeFreeHeight >= 430.dp

    /** 超矮档隐藏 hero 元信息行（"平均 28 天 · 通常 26–31 天"），为左列让出纵向空间 */
    val showHeroMeta: Boolean = !isUltraShort

    // ---- 页面框架 ----

    /** 双列整体限宽：平板 924 居中（与首页/历史页平板机位同一限宽）/ 其余不限 */
    val contentMaxWidth: Dp = if (isTabletForm) 924.dp else Dp.Unspecified

    /** 双列栏距：横屏 20 / 平板 32 */
    val columnGap: Dp = if (isTabletForm) 32.dp else 20.dp

    /** 左列宽（大标题+规律性+指标常驻）：横屏 264 / 平板 340 */
    val sideColumnWidth: Dp = if (isTabletForm) 340.dp else 264.dp

    /** 屏幕两侧留白：横屏 20 / 平板 32 / 竖屏 20（现状） */
    val screenHPadding: Dp = if (isTabletForm) 32.dp else 20.dp

    /** 顶栏之下内容起始附加高：竖屏 54（现状）；宽屏 = 导航行 46 + 材质渐隐带 14 + 呼吸 6，
     *  保证大标题在任何滚动状态下都不压进半透明渐隐带（顶部遮挡正确，与挖孔深浅无关） */
    val contentTopReserve: Dp = if (isWide) 66.dp else 54.dp

    /** 滚动体底部留白：竖屏 34（现状）/ 宽屏 24 */
    val contentBottomReserve: Dp = if (isWide) 24.dp else 34.dp

    /** 列内卡片间距：横屏 10 / 平板 16 / 竖屏 14（现状） */
    val columnItemSpacing: Dp = when {
        isUltraShort -> 8.dp
        isRelaxedCompact -> 12.dp
        isCompactHeight -> 10.dp
        isTabletForm -> 16.dp
        else -> 14.dp
    }

    // ---- 大标题 ----

    /** 大标题区顶部附加 padding：竖屏 18（现状）/ 宽屏 0 / 平板 6（预览 .large-title-wrap） */
    val largeTitleTopPadding: Dp = when {
        !isWide -> 18.dp
        isTabletForm -> 6.dp
        else -> 0.dp
    }
    val largeTitleBottomPadding: Dp = if (isTabletForm) 10.dp else 6.dp
    val largeTitleFontSize: TextUnit = when {
        isUltraShort -> 22.sp
        isRelaxedCompact -> 28.sp
        isCompactHeight -> 25.sp
        else -> 34.sp
    }
    val largeSubFontSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp

    // ---- 卡片族 ----

    val cardShape: Shape = when {
        isCompactHeight -> RoundedCornerShape(18.dp)
        isTabletForm -> RoundedCornerShape(24.dp)
        else -> StatCardShape22
    }
    val cardHPadding: Dp = when {
        isCompactHeight -> 16.dp
        isTabletForm -> 22.dp
        else -> 20.dp
    }
    val cardTopPadding: Dp = when {
        isUltraShort -> 10.dp
        isRelaxedCompact -> 14.dp
        isCompactHeight -> 12.dp
        isTabletForm -> 20.dp
        else -> 18.dp
    }
    val cardBottomPadding: Dp = when {
        isUltraShort -> 10.dp
        isRelaxedCompact -> 14.dp
        isCompactHeight -> 12.dp
        isTabletForm -> 22.dp
        else -> 20.dp
    }

    // ---- 规律性 hero ----

    val heroTopPadding: Dp = when {
        isUltraShort -> 10.dp
        isRelaxedCompact -> 14.dp
        isCompactHeight -> 12.dp
        isTabletForm -> 24.dp
        else -> 22.dp
    }
    val heroHPadding: Dp = when {
        isCompactHeight -> 16.dp
        isTabletForm -> 24.dp
        else -> 22.dp
    }
    val heroBottomPadding: Dp = when {
        isUltraShort -> 10.dp
        isRelaxedCompact -> 14.dp
        isCompactHeight -> 12.dp
        isTabletForm -> 22.dp
        else -> 20.dp
    }
    val heroScoreFontSize: TextUnit = when {
        isUltraShort -> 18.sp
        isRelaxedCompact -> 24.sp
        isCompactHeight -> 20.sp
        isTabletForm -> 32.sp
        else -> 30.sp
    }
    val heroMetaFontSize: TextUnit = when {
        isUltraShort -> 11.5.sp
        isCompactHeight -> 12.sp
        else -> 13.sp
    }
    val dotsTopPadding: Dp = when {
        isUltraShort -> 6.dp
        isCompactHeight -> 8.dp
        else -> 14.dp
    }
    val dotSize: Dp = if (isCompactHeight) 8.dp else 10.dp
    val dotGap: Dp = if (isCompactHeight) 6.dp else 7.dp

    // ---- 指标 2×2 ----

    val statGridGap: Dp = when {
        isUltraShort -> 8.dp
        isRelaxedCompact -> 12.dp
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
        isUltraShort -> 8.dp
        isRelaxedCompact -> 11.dp
        isCompactHeight -> 9.dp
        isTabletForm -> 16.dp
        else -> 14.dp
    }
    val statTileBottomPadding: Dp = when {
        isUltraShort -> 8.dp
        isRelaxedCompact -> 12.dp
        isCompactHeight -> 10.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val statTileHPadding: Dp = when {
        isCompactHeight -> 12.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val statValueFontSize: TextUnit = when {
        isUltraShort -> 17.sp
        isRelaxedCompact -> 23.sp
        isCompactHeight -> 19.sp
        isTabletForm -> 28.sp
        else -> 27.sp
    }
    val statRangeFontSize: TextUnit = when {
        isUltraShort -> 14.sp
        isCompactHeight -> 15.sp
        isTabletForm -> 23.sp
        else -> 22.sp
    }
    val statLabelFontSize: TextUnit = when {
        isUltraShort -> 10.5.sp
        isCompactHeight -> 11.sp
        else -> 12.sp
    }
    val statUnitFontSize: TextUnit = when {
        isUltraShort -> 11.sp
        isCompactHeight -> 11.5.sp
        else -> 13.sp
    }
    val statValueTopPadding: Dp = when {
        isUltraShort -> 4.dp
        isCompactHeight -> 5.dp
        else -> 8.dp
    }

    /** 瓷砖跨行统一最小高（行内再由 IntrinsicSize.Max 拉齐）：竖屏 0 = 维持现状自然高 */
    val statTileMinHeight: Dp = when {
        !isWide -> 0.dp
        isUltraShort -> 60.dp
        isRelaxedCompact -> 72.dp
        isCompactHeight -> 64.dp
        else -> 84.dp
    }

    /** 共享 StatTile 度量投影（ui/components/StatTile.kt） */
    fun statTileMetrics() = com.example.periodvibe.ui.components.StatTileMetrics(
        shape = statTileShape,
        hPadding = statTileHPadding,
        topPadding = statTileTopPadding,
        bottomPadding = statTileBottomPadding,
        labelFontSize = statLabelFontSize,
        unitFontSize = statUnitFontSize,
        valueTopPadding = statValueTopPadding,
        minHeight = statTileMinHeight
    )

    // ---- 范围分段控件 ----

    val segmentedHeight: Dp = when {
        isCompactHeight -> 30.dp
        isTabletForm -> 38.dp
        else -> 34.dp
    }
    val segmentedFontSize: TextUnit = when {
        isCompactHeight -> 13.sp
        isTabletForm -> 14.sp
        else -> 13.5.sp
    }
    val segmentedHPadding: Dp = if (isCompactHeight) 4.dp else 8.dp

    /** 分段控件在列内的上下附加间距（竖屏现状 top 2 / bottom 4） */
    val segmentedTopMargin: Dp = if (isWide) 0.dp else 2.dp
    val segmentedBottomMargin: Dp = when {
        isCompactHeight -> 0.dp
        isTabletForm -> 4.dp
        else -> 4.dp
    }

    // ---- 趋势图 ----

    val chartHeight: Dp = when {
        isUltraShort -> 130.dp
        isRelaxedCompact -> 180.dp
        isCompactHeight -> 150.dp
        isTabletForm -> 240.dp
        else -> 210.dp
    }
    val chartPadTop: Dp = if (isCompactHeight) 18.dp else 26.dp
    val chartPadBottom: Dp = if (isCompactHeight) 26.dp else 30.dp
    val trendReadoutFontSize: TextUnit = when {
        isCompactHeight -> 17.sp
        isTabletForm -> 21.sp
        else -> 20.sp
    }
    val trendHintFontSize: TextUnit = if (isCompactHeight) 11.5.sp else 12.sp
    val legendFontSize: TextUnit = if (isCompactHeight) 11.sp else 11.5.sp
    val legendTopPadding: Dp = if (isCompactHeight) 8.dp else 12.dp
    val legendGap: Dp = if (isCompactHeight) 12.dp else 14.dp

    // ---- 症状 / 情绪卡 ----

    val cardSubFontSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp
    val symRowTopPadding: Dp = if (isCompactHeight) 10.dp else 14.dp
    val symLineFontSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp
    val symBarHeight: Dp = if (isCompactHeight) 6.dp else 8.dp
    val symBarTopPadding: Dp = if (isCompactHeight) 5.dp else 6.dp
    val moodBarHeight: Dp = if (isCompactHeight) 10.dp else 12.dp
    val moodBarTopPadding: Dp = if (isCompactHeight) 10.dp else 14.dp
    val moodRowTopPadding: Dp = if (isCompactHeight) 8.dp else 11.dp
    val moodRowGap: Dp = if (isCompactHeight) 8.dp else 11.dp
    val moodRowFontSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp
    val moodEmojiFontSize: TextUnit = if (isCompactHeight) 15.sp else 16.sp
    val emptyHintFontSize: TextUnit = if (isCompactHeight) 13.sp else 13.5.sp

    // ---- 空状态（竖屏纵向卡 / 宽屏横排卡） ----

    val emptyIconSize: Dp = when {
        isCompactHeight -> 72.dp
        isTabletForm -> 108.dp
        else -> 96.dp
    }
    val emptyIconInnerSize: Dp = when {
        isCompactHeight -> 36.dp
        isTabletForm -> 54.dp
        else -> 48.dp
    }
    val emptyTitleFontSize: TextUnit = when {
        isCompactHeight -> 19.sp
        isTabletForm -> 24.sp
        else -> 22.sp
    }
    val emptyMsgFontSize: TextUnit = when {
        isCompactHeight -> 13.sp
        isTabletForm -> 15.sp
        else -> 14.sp
    }
    val emptyMsgMaxWidth: Dp = when {
        isCompactHeight -> 240.dp
        isTabletForm -> 300.dp
        else -> 260.dp
    }
    val emptyCtaWidth: Dp = when {
        isCompactHeight -> 210.dp
        isTabletForm -> 280.dp
        else -> 260.dp
    }
    val emptyCtaHeight: Dp = when {
        isCompactHeight -> 48.dp
        isTabletForm -> 56.dp
        else -> 54.dp
    }
    val emptyCtaFontSize: TextUnit = if (isCompactHeight) 14.5.sp else 15.5.sp

    /** 引导卡内边距：竖屏 40/32/36 / 横屏 26/30 / 平板 44/48 */
    val emptyCardTopPadding: Dp = when {
        isCompactHeight -> 26.dp
        isTabletForm -> 44.dp
        else -> 40.dp
    }
    val emptyCardHPadding: Dp = when {
        isCompactHeight -> 30.dp
        isTabletForm -> 48.dp
        else -> 32.dp
    }
    val emptyCardBottomPadding: Dp = when {
        isCompactHeight -> 26.dp
        isTabletForm -> 44.dp
        else -> 36.dp
    }

    /** 引导卡限宽：竖屏 400（现状）/ 宽屏横排 640 / 平板 680 */
    val emptyCardMaxWidth: Dp = when {
        isCompactHeight -> 640.dp
        isTabletForm -> 680.dp
        else -> 400.dp
    }

    /** 宽屏横排：图标与文案列间距（横屏 26 / 平板 44） */
    val emptyColumnGap: Dp = if (isTabletForm) 44.dp else 26.dp

    /** 文案列内部间距：竖屏纵向 24/12/26；宽屏横排收紧 */
    val emptyTitleTopPadding: Dp = if (isWide) 0.dp else 24.dp
    val emptyMsgTopPadding: Dp = when {
        isCompactHeight -> 6.dp
        isTabletForm -> 10.dp
        else -> 12.dp
    }
    val emptyCtaTopPadding: Dp = when {
        isCompactHeight -> 16.dp
        isTabletForm -> 22.dp
        else -> 26.dp
    }

    companion object {
        /** 普通卡片圆角（预览 .card 22dp） */
        private val StatCardShape22 = RoundedCornerShape(22.dp)

        /** 指标瓷砖圆角（预览 .stat-tile 20dp） */
        private val StatTileShape20 = RoundedCornerShape(20.dp)

        /** 默认竖屏度量（参数默认值用） */
        val Default: StatisticsMetrics = StatisticsMetrics(AppFormFactor.Portrait)

        /**
         * 运行时入口：整窗 Material Window Size Class 取档（calculateWindowSizeClass()）。
         * @param chromeFreeHeight 扣除顶栏/状态栏 inset 后的可用高（布局派生）：
         *   WideCompact 档内按它再分超矮/基础/放松三小档，使挖孔深浅不同的真实机型
         *   落到各自放得下的档位
         */
        fun forWindowSizeClass(
            windowSizeClass: WindowSizeClass,
            chromeFreeHeight: Dp = Dp.Infinity
        ): StatisticsMetrics = StatisticsMetrics(
            appFormFactorFor(windowSizeClass),
            chromeFreeHeight
        )

        /** 整窗 dp 尺寸取档（@Preview 机位规格入口） */
        fun forWindowSize(windowSize: DpSize): StatisticsMetrics =
            forWindowSizeClass(windowSizeClassFor(windowSize), windowSize.height)
    }
}

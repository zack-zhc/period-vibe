package com.example.periodvibe.ui.calendar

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
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.HomeListShape

// ============================================================================
// 日历页自适应度量（design-preview/calendar-adaptive-preview.html 三机位方案）：
// 同一套内容、同一个手势引擎，只按可用空间重排（§16 顺序不变）。
// 机位枚举与断点判定统一在 ui/components/AppFormFactor.kt，本文件只保留页面专属度量。
// 日历双栏（twoPane）的 Wide 档下限为 700dp（宽于其余页面的 600dp）：网格需要更宽
// 内容区才能双栏放尽；紧凑双栏档下限 600dp = Rail 出现门槛——高密度真机横屏内容区
// 可能仅 ~650dp（< 双栏阈值 700），但仍是"矮高度横屏"，落 WideCompact 档用压缩
// 度量，否则退化为竖屏单栏巨型格子（真机缺陷单）。
// 注意：本文件度量只服务页面内容排布；盖满全窗的模态记录抽屉形态分档另按整窗宽高
// 取档（CalendarScreen sheetMetrics / rememberWindowDpSize），内容区分档在折叠屏
// 展开会掉出 Tablet 档，误把 form sheet 降成底部抽屉。
// ============================================================================

/** 日历页 Wide 档下限：双栏网格需要的最小内容区宽（其余页面 600dp） */
private val WideMinContentWidth = 700.dp

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class CalendarMetrics(
    override val factor: AppFormFactor,
    /** 双栏布局开关：度量档位为宽屏形态且内容区 ≥600dp；窄于该值用同档度量单栏显示 */
    val twoPane: Boolean = factor != AppFormFactor.Portrait
) : AppFormFactorMetrics {

    // ---- 页面框架 ----

    /** 双栏时屏幕两侧留白：横屏 16 / 平板 32 / 其余 24（现状） */
    val screenHPadding: Dp = when {
        isCompactHeight -> 16.dp
        isTabletForm -> 32.dp
        else -> 24.dp
    }

    /** 双栏栏距：紧凑双栏 16 / 平板 24（现状 compactTwoPane 16 / 其余 24） */
    fun columnGap(compactTwoPane: Boolean): Dp = when {
        isTabletForm -> 24.dp
        compactTwoPane -> 16.dp
        else -> 24.dp
    }

    /** 右侧栏宽：横屏 280 / 紧凑双栏 300 / 平板与宽屏 340（现状 300/340） */
    fun sidePanelWidth(compactTwoPane: Boolean): Dp = when {
        isCompactHeight -> 280.dp
        isTabletForm -> 340.dp
        compactTwoPane -> 300.dp
        else -> 340.dp
    }

    /** 右侧栏内图例与详情卡的间距：横屏 12 / 其余 16 */
    val sideColumnGap: Dp = if (isCompactHeight) 12.dp else 16.dp

    /** 日历列宽上限：横屏限宽 332（6 行月份一屏放尽）/ 双栏 560（现状）/ 单栏不限 */
    val calendarColumnMaxWidth: Dp = when {
        twoPane && isCompactHeight -> 332.dp
        twoPane -> 560.dp
        else -> Dp.Unspecified
    }

    /** 平板：双栏在头部以下的可视区内安全居中（内容超高自动回退顶对齐） */
    val verticalSafeCenter: Boolean = isTabletForm

    // ---- 悬浮月份头部 ----

    /** 头部行高：横屏压到 44 为网格让路；其余 52（现状） */
    val headerHeight: Dp = if (isCompactHeight) 44.dp else CALENDAR_HEADER_HEIGHT

    /** 头部底缘渐隐高：横屏 8 / 其余 12（现状） */
    val headerFadeHeight: Dp = if (isCompactHeight) 8.dp else CALENDAR_HEADER_FADE_HEIGHT

    val monthTitleFontSize: TextUnit = when {
        isTabletForm -> 26.sp
        isCompactHeight -> 20.sp
        else -> 24.sp
    }
    val monthYearFontSize: TextUnit = if (isCompactHeight) 13.sp else 15.sp

    // ---- 月历网格 ----

    /** 网格横向内边距：双栏 0（列已给足留白）/ 单栏 12（现状） */
    val gridHPadding: Dp = if (twoPane) 0.dp else 12.dp

    /** 星期行字号：横屏 10 / 平板 12 / 其余 11（现状） */
    val weekdayFontSize: TextUnit = when {
        isTabletForm -> 12.sp
        isCompactHeight -> 10.sp
        else -> 11.sp
    }

    /** 格子行高：横屏固定 44（放弃 1:1，6 行月份零滚动）；null = 维持 aspectRatio 1 */
    val cellHeight: Dp? = if (isCompactHeight) 44.dp else null

    /** 日期气泡直径：横屏 34 / 平板 46 / 其余 38（现状） */
    val bubbleSize: Dp = when {
        isTabletForm -> 46.dp
        isCompactHeight -> 34.dp
        else -> 38.dp
    }
    val bubbleFontSize: TextUnit = when {
        isTabletForm -> 18.sp
        isCompactHeight -> 14.sp
        else -> 16.sp
    }

    /** 相位事件点 / 已记录徽标：随气泡缩放 */
    val dotSize: Dp = when {
        isTabletForm -> 7.dp
        isCompactHeight -> 5.dp
        else -> 6.dp
    }
    val badgeSize: Dp = when {
        isTabletForm -> 15.dp
        isCompactHeight -> 12.dp
        else -> 13.dp
    }
    val badgeIconSize: Dp = when {
        isTabletForm -> 9.dp
        isCompactHeight -> 7.dp
        else -> 8.dp
    }

    // ---- 图例 ----

    val legendFontSize: TextUnit = when {
        isTabletForm -> 12.5.sp
        isCompactHeight -> 11.sp
        else -> 11.5.sp
    }
    val legendDotSize: Dp = if (isCompactHeight) 8.dp else 9.dp

    // ---- 选中日详情卡 ----

    val cardShape: Shape = when {
        isTabletForm -> RoundedCornerShape(24.dp)
        isCompactHeight -> RoundedCornerShape(18.dp)
        else -> HomeListShape
    }
    val headHPadding: Dp = if (isCompactHeight) 14.dp else 18.dp
    val headTopPadding: Dp = if (isCompactHeight) 13.dp else 16.dp
    val headBottomPadding: Dp = if (isCompactHeight) 3.dp else 8.dp
    val detailDateFontSize: TextUnit = when {
        isTabletForm -> 22.sp
        isCompactHeight -> 17.sp
        else -> 20.sp
    }
    val detailSubFontSize: TextUnit = if (isCompactHeight) 12.sp else 13.sp
    val rowMinHeight: Dp = when {
        isTabletForm -> 56.dp
        isCompactHeight -> 44.dp
        else -> 52.dp
    }
    val rowHPadding: Dp = if (isCompactHeight) 14.dp else 18.dp
    val rowVPadding: Dp = if (isCompactHeight) 9.dp else 12.dp
    val rowTextSize: TextUnit = if (isCompactHeight) 14.sp else 15.sp
    val rowIconTileSize: Dp = if (isCompactHeight) 28.dp else 30.dp
    val rowSpacing: Dp = if (isCompactHeight) 10.dp else AppSpacing.md
    val emptyPadV: Dp = if (isCompactHeight) 18.dp else 26.dp
    val emptyPadH: Dp = if (isCompactHeight) 14.dp else 20.dp
    val emptyTitleFontSize: TextUnit = if (isCompactHeight) 15.sp else 16.sp
    val emptyHintFontSize: TextUnit = if (isCompactHeight) 12.sp else 13.sp
    val heroNumSize: Dp = if (isCompactHeight) 44.dp else 52.dp
    val heroNumFontSize: TextUnit = if (isCompactHeight) 19.sp else 22.sp

    // ---- 记录抽屉 / form sheet：useCenteredFormSheet / bottomSheetMaxWidth 见 AppFormFactorMetrics ----

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: CalendarMetrics = CalendarMetrics(AppFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): CalendarMetrics {
            val factor = appFormFactorFor(width, height, wideMinWidth = WideMinContentWidth)
            return CalendarMetrics(
                factor = factor,
                twoPane = factor != AppFormFactor.Portrait && width >= 600.dp
            )
        }
    }
}

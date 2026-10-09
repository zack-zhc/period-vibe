package com.example.periodvibe.ui.calendar

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.windowsizeclass.WindowSizeClass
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
// 日历页自适应度量（design-preview/calendar-adaptive-preview.html WSC 驱动方案）：
// 同一套内容、同一个手势引擎，只按 Material Window Size Class 重排（§16 顺序不变）。
// 机位枚举统一在 ui/components/AppFormFactor.kt；WSC → 形态映射见
// appFormFactorFor(WindowSizeClass)，档位按整窗（含 Rail）计算，与预览帧视口口径一致：
// - 宽 Compact               → Portrait：单列瀑布流 + 半透明底栏
// - 高 Compact（宽 ≥ Medium）→ WideCompact：Rail + 压缩双栏，一屏放尽零滚动
// - 宽 Medium                → Wide（预览 Fold 档）：Rail + 标准双栏
//   （侧栏 260 / 栏距 16 / 页边距 16 / 气泡 36，日历列伸缩填满不限宽）
// - 宽 Expanded              → Tablet：924 限宽居中双栏 + 居中 form sheet
// twoPane = 宽度档非 Compact（整窗 ≥600dp，与 MainActivity Rail 门槛一致）；
// 旧内容区 700dp 下限废弃——折叠内屏（673dp = Medium）从"回退单栏巨型格子"
// 升级为标准双栏，600~700dp 不再有空档。
// 页面内容与盖满全窗的模态记录抽屉共用同一档位（整窗口径天然覆盖抽屉，
// 不再需要单独的 sheetMetrics 链路）。
// ============================================================================

/** 一套机位的全部布局度量（值取自预览稿各档 CSS） */
@Immutable
class CalendarMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    /** 双栏布局开关 = 宽度档非 Compact（Rail 在场即双栏） */
    val twoPane: Boolean get() = isWide

    // ---- 页面框架 ----

    /** 双栏时屏幕两侧留白：平板 32 / 横屏与 Fold 16（预览 .content padding） */
    val screenHPadding: Dp = if (isTabletForm) 32.dp else 16.dp

    /** 双栏栏距：平板 24 / 其余 16（预览 .cols gap） */
    val columnGap: Dp = if (isTabletForm) 24.dp else 16.dp

    /** 右侧栏宽：Fold 260 / 横屏 280 / 平板 340（预览 .col-side width） */
    val sidePanelWidth: Dp = when (factor) {
        AppFormFactor.Wide -> 260.dp
        AppFormFactor.WideCompact -> 280.dp
        else -> 340.dp
    }

    /** 右侧栏内图例与详情卡的间距：横屏 12 / Fold 14 / 平板 16 */
    val sideColumnGap: Dp = when (factor) {
        AppFormFactor.Wide -> 14.dp
        AppFormFactor.WideCompact -> 12.dp
        else -> 16.dp
    }

    /** 日历列宽上限：横屏 332（6 行月份一屏放尽）/ 平板 560（行宽封顶 924 = 560+24+340）/
     *  Fold 伸缩填满不限宽（限宽居中构图只属于 Expanded）/ 单栏不限 */
    val calendarColumnMaxWidth: Dp = when {
        isCompactHeight -> 332.dp
        isTabletForm -> 560.dp
        else -> Dp.Unspecified
    }

    /** 双栏整行宽上限 = 日历列 + 栏距 + 侧栏；Fold 不限宽。
     *  Dp.Unspecified 参与加法会溢出成垃圾值，必须先判再合 */
    val twoPaneRowMaxWidth: Dp =
        if (calendarColumnMaxWidth == Dp.Unspecified) {
            Dp.Unspecified
        } else {
            calendarColumnMaxWidth + columnGap + sidePanelWidth
        }

    /** 平板：双栏在头部以下的可视区内安全居中（内容超高自动回退顶对齐） */
    val verticalSafeCenter: Boolean = isTabletForm

    // ---- 悬浮月份头部 ----

    /** 头部行高（状态栏 inset 之下）：横屏压到 44 为网格让路 / Fold 58 / 平板 74
     * （预览 .cal-header 高减状态栏：74−30 / 92−34 / 108−34）；竖屏 52（现状） */
    val headerHeight: Dp = when (factor) {
        AppFormFactor.WideCompact -> 44.dp
        AppFormFactor.Wide -> 58.dp
        AppFormFactor.Tablet -> 74.dp
        AppFormFactor.Portrait -> CALENDAR_HEADER_HEIGHT
    }

    /** 头部模糊带下探高（原底缘渐隐带高）：横屏 8 / 其余 12（现状） */
    val headerBlurExtension: Dp = if (isCompactHeight) 8.dp else CALENDAR_HEADER_BLUR_EXTENSION

    val monthTitleFontSize: TextUnit = when (factor) {
        AppFormFactor.Tablet -> 26.sp
        AppFormFactor.WideCompact -> 20.sp
        AppFormFactor.Wide -> 22.sp
        AppFormFactor.Portrait -> 24.sp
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

    /** 日期气泡直径：横屏 34 / Fold 36 / 平板 46 / 竖屏 38 */
    val bubbleSize: Dp = when (factor) {
        AppFormFactor.Tablet -> 46.dp
        AppFormFactor.WideCompact -> 34.dp
        AppFormFactor.Wide -> 36.dp
        AppFormFactor.Portrait -> 38.dp
    }
    val bubbleFontSize: TextUnit = when (factor) {
        AppFormFactor.Tablet -> 18.sp
        AppFormFactor.WideCompact -> 14.sp
        AppFormFactor.Wide -> 15.sp
        AppFormFactor.Portrait -> 16.sp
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

    // ---- 记录抽屉 / form sheet ----

    /** 底部抽屉限宽：Fold 520 / 横屏 600（限宽居中在内容区）；竖屏维持 M3 默认 640。
     *  平板走居中 form sheet（useCenteredFormSheet），此值不参与 */
    override val bottomSheetMaxWidth: Dp
        get() = if (factor == AppFormFactor.Wide) 520.dp else super.bottomSheetMaxWidth

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: CalendarMetrics = CalendarMetrics(AppFormFactor.Portrait)

        /** 运行时入口：整窗 Material Window Size Class 取档（calculateWindowSizeClass()） */
        fun forWindowSizeClass(windowSizeClass: WindowSizeClass): CalendarMetrics =
            CalendarMetrics(appFormFactorFor(windowSizeClass))
    }
}

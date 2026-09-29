package com.example.periodvibe.ui.setup

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// 初始设置页自适应度量（design-preview/setup-adaptive-preview.html 三机位方案）：
// 同一套表单、同一套手感引擎，只按可用空间重排（§16 顺序不变）。
// - Portrait    内容区 <600dp：单列瀑布流 + 浮动 CTA + 底部日期 sheet，现状不变
// - Wide        ≥600dp（折叠内屏等）：双列分工（左列大标题+预测环常驻 /
//               右列表单独立滚动 + CTA 钉底），日期 sheet 限宽 600 居中
// - WideCompact ≥600dp + 矮高度（手机横屏 ≈844×390）：双列 + 纵向度量全压缩，
//               两滑杆同一行并排，一屏放尽零滚动
// - Tablet      ≥840dp 且高 ≥600dp（平板/大屏）：双列放大、880dp 限宽居中，
//               右列表单垂直安全居中；日期 sheet 升级为 iPad 式居中 form sheet
// 初始设置是进入主导航前的全屏流程，宽屏下没有 Rail / 底栏，
// 断点直接按窗口（内容区）宽高判定，与 HistoryMetrics 同档阈值。
// ============================================================================

enum class SetupFormFactor { Portrait, Wide, WideCompact, Tablet }

/** 按内容区宽高判定机位形态（设置页无 Rail，内容区 = 窗口扣除横向 inset） */
fun setupFormFactorFor(width: Dp, height: Dp): SetupFormFactor = when {
    width >= 840.dp && height >= 600.dp -> SetupFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> SetupFormFactor.WideCompact
    width >= 600.dp -> SetupFormFactor.Wide
    else -> SetupFormFactor.Portrait
}

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class SetupMetrics(val factor: SetupFormFactor) {

    /** 双列分工（左列大标题+预测环常驻 / 右列表单+CTA 钉底）；false = 单列瀑布流 */
    val isWide: Boolean = factor != SetupFormFactor.Portrait

    /** 大屏形态：限宽居中构图 + 居中 form sheet */
    val isTabletForm: Boolean = factor == SetupFormFactor.Tablet

    /** 矮高度（手机横屏）：纵向度量全压缩，为可用高度让路 */
    val isCompactHeight: Boolean = factor == SetupFormFactor.WideCompact

    // ---- 页面框架 ----

    /** 双列整体限宽：平板 880 居中（表单不拉伸填满宽度，HIG 行长可读）/ 其余不限 */
    val contentMaxWidth: Dp = if (isTabletForm) 880.dp else Dp.Unspecified

    /** 双列栏距：横屏 20 / 平板 40 */
    val columnGap: Dp = if (isTabletForm) 40.dp else 20.dp

    /** 左列宽（大标题+预测环常驻）：横屏 292 / 平板 372 */
    val sideColumnWidth: Dp = if (isTabletForm) 372.dp else 292.dp

    /** 屏幕两侧留白：横屏 20 / 平板 40 / 竖屏由内容自带 20 */
    val screenHPadding: Dp = if (isTabletForm) 40.dp else 20.dp

    /** 顶栏（跳过）行高：竖屏 44（现状）/ 横屏 38 / 平板 48 */
    val topBarHeight: Dp = when {
        isCompactHeight -> 38.dp
        isTabletForm -> 48.dp
        else -> 44.dp
    }

    // ---- 大标题 ----

    val titleFontSize: TextUnit = when {
        isCompactHeight -> 22.sp
        isTabletForm -> 34.sp
        else -> 31.sp
    }
    val titleLineHeight: TextUnit = when {
        isCompactHeight -> 25.sp
        isTabletForm -> 39.sp
        else -> 35.sp
    }
    val subFontSize: TextUnit = if (isCompactHeight) 12.5.sp else 15.sp
    val subLineHeight: TextUnit = if (isCompactHeight) 18.sp else 22.sp
    val subMaxWidth: Dp = when {
        isCompactHeight -> 260.dp
        isTabletForm -> 340.dp
        else -> 300.dp
    }

    /** 标题与预测环间距：竖屏 16 / 横屏 12 / 平板 22 */
    val titleHeroGap: Dp = when {
        isCompactHeight -> 12.dp
        isTabletForm -> 22.dp
        else -> 16.dp
    }

    // ---- 实时预测环 Hero 卡 ----

    val heroShape: Shape = when {
        isCompactHeight -> RoundedCornerShape(20.dp)
        isTabletForm -> RoundedCornerShape(28.dp)
        else -> RoundedCornerShape(26.dp)
    }
    val heroHPadding: Dp = when {
        isCompactHeight -> 14.dp
        isTabletForm -> 24.dp
        else -> 20.dp
    }
    val heroVPadding: Dp = when {
        isCompactHeight -> 12.dp
        isTabletForm -> 22.dp
        else -> 16.dp
    }
    val heroGap: Dp = when {
        isCompactHeight -> 13.dp
        isTabletForm -> 22.dp
        else -> 18.dp
    }
    val ringSize: Dp = when {
        isCompactHeight -> 74.dp
        isTabletForm -> 124.dp
        else -> 104.dp
    }
    val ringStroke: Dp = when {
        isCompactHeight -> 8.5.dp
        isTabletForm -> 14.dp
        else -> 13.dp
    }
    val ringDaysFontSize: TextUnit = when {
        isCompactHeight -> 19.sp
        isTabletForm -> 32.sp
        else -> 27.sp
    }
    val ringDaysLineHeight: TextUnit = when {
        isCompactHeight -> 22.sp
        isTabletForm -> 36.sp
        else -> 30.sp
    }
    val ringLabelFontSize: TextUnit = when {
        isCompactHeight -> 8.5.sp
        isTabletForm -> 11.5.sp
        else -> 10.5.sp
    }
    val heroKickerFontSize: TextUnit = if (isCompactHeight) 10.5.sp else 12.sp
    val heroNextFontSize: TextUnit = when {
        isCompactHeight -> 16.sp
        isTabletForm -> 23.sp
        else -> 21.sp
    }
    val heroNextLineHeight: TextUnit = when {
        isCompactHeight -> 19.sp
        isTabletForm -> 27.sp
        else -> 24.sp
    }
    val heroNoteFontSize: TextUnit = if (isCompactHeight) 11.sp else 12.5.sp
    val heroNoteLineHeight: TextUnit = if (isCompactHeight) 16.sp else 19.sp

    // ---- 分组卡（日期组 / 滑杆组） ----

    /** 组间距：竖屏 14 / 横屏 10 / 平板 18 */
    val groupSpacing: Dp = when {
        isCompactHeight -> 10.dp
        isTabletForm -> 18.dp
        else -> 14.dp
    }
    val groupShape: Shape = when {
        isCompactHeight -> RoundedCornerShape(18.dp)
        isTabletForm -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(22.dp)
    }

    // ---- 日期行 ----

    val dateRowVPadding: Dp = when {
        isCompactHeight -> 11.dp
        isTabletForm -> 19.dp
        else -> 14.dp
    }
    val dateRowHPadding: Dp = when {
        isCompactHeight -> 14.dp
        isTabletForm -> 20.dp
        else -> 18.dp
    }
    val dateIconSize: Dp = if (isCompactHeight) 30.dp else 34.dp
    val dateIconInnerSize: Dp = if (isCompactHeight) 16.dp else 18.dp
    val dateLabelFontSize: TextUnit = if (isCompactHeight) 11.5.sp else 12.5.sp
    val dateValueFontSize: TextUnit = if (isCompactHeight) 15.sp else 17.sp
    val dateValueLineHeight: TextUnit = if (isCompactHeight) 18.sp else 20.sp

    /** 日期行下分隔线起点：竖屏 64（现状）/ 横屏 54 */
    val dateDividerStart: Dp = if (isCompactHeight) 54.dp else 64.dp

    /** 日期组内弱提示：竖屏 10/14 + 12sp / 横屏 7/10 + 11sp */
    val dateHintTopPadding: Dp = if (isCompactHeight) 7.dp else 10.dp
    val dateHintBottomPadding: Dp = if (isCompactHeight) 10.dp else 14.dp
    val dateHintFontSize: TextUnit = if (isCompactHeight) 11.sp else 12.sp
    val dateHintLineHeight: TextUnit = if (isCompactHeight) 16.sp else 18.sp

    // ---- 滑杆 ----

    val sliderCellTopPadding: Dp = when {
        isCompactHeight -> 9.dp
        isTabletForm -> 15.dp
        else -> 13.dp
    }
    val sliderCellBottomPadding: Dp = when {
        isCompactHeight -> 12.dp
        isTabletForm -> 18.dp
        else -> 16.dp
    }
    val sliderCellHPadding: Dp = when {
        isCompactHeight -> 14.dp
        isTabletForm -> 20.dp
        else -> 18.dp
    }
    val sliderLabelFontSize: TextUnit = if (isCompactHeight) 11.5.sp else 12.5.sp
    val sliderValueFontSize: TextUnit = if (isCompactHeight) 17.sp else 20.sp
    val sliderValueLineHeight: TextUnit = if (isCompactHeight) 20.sp else 24.sp

    /** 滑杆手势区高：竖屏 48（现状）/ 横屏压缩 40（刻度/拇指等比收缩） */
    val sliderHeight: Dp = if (isCompactHeight) 40.dp else 48.dp

    /** 矮高度：两条滑杆同一行并排（各占一半 + 竖分隔线），省一整组纵向高度 */
    val slidersSideBySide: Boolean = isCompactHeight

    // ---- 弱提示（滑杆组下） ----

    val optionalHintFontSize: TextUnit = if (isCompactHeight) 11.sp else 12.sp
    val optionalHintLineHeight: TextUnit = if (isCompactHeight) 16.sp else 18.sp

    // ---- CTA ----

    /** 竖屏 = 浮动覆盖层（滚动边缘渐隐）；宽屏 = 右列文档流钉底，渐隐退场 */
    val ctaFloating: Boolean = !isWide
    val ctaHeight: Dp = if (isCompactHeight) 46.dp else 56.dp
    val ctaFontSize: TextUnit = if (isCompactHeight) 15.5.sp else 17.sp

    /** 宽屏 CTA 与表单区间距（预览 .cta-zone padding-top 14） */
    val ctaTopGap: Dp = if (isCompactHeight) 12.dp else 14.dp

    // ---- 日期 sheet ----

    /** 大屏：底部抽屉升级为 iPad 式居中 form sheet（模态任务配遮罩渐暗，§12） */
    val useCenteredFormSheet: Boolean = isTabletForm

    /** 宽屏底部抽屉限宽 600 居中；竖屏通栏（现状） */
    val sheetMaxWidth: Dp = if (isWide) 600.dp else Dp.Unspecified

    /** 横屏日历网格限宽 330 居中 + 格高固定 38（矮高度一屏放尽）；其余随宽自适应 */
    val calGridMaxWidth: Dp = if (isCompactHeight) 330.dp else Dp.Unspecified
    val calDayCellHeight: Dp = if (isCompactHeight) 38.dp else Dp.Unspecified

    /** sheet 横向内边距：竖屏 22 / 横屏 18 / 平板 form sheet 26 */
    val sheetHPadding: Dp = when {
        isCompactHeight -> 18.dp
        isTabletForm -> 26.dp
        else -> 22.dp
    }

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: SetupMetrics = SetupMetrics(SetupFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): SetupMetrics =
            SetupMetrics(setupFormFactorFor(width, height))
    }
}

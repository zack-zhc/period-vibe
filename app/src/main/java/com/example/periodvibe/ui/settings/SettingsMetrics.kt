package com.example.periodvibe.ui.settings

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// 设置页自适应度量（design-preview/settings-adaptive-preview.html 三机位方案）：
// 同一套分组列表内容，只按可用空间重排（§16 顺序不变）。
// - Portrait     手机竖屏 <600dp：单列分组列表（现状不变）+ 半透明底栏
// - Wide         宽屏 ≥600dp（折叠内屏等）：根页双列，宽屏基础度量
// - WideCompact  宽屏 + 矮高度（手机横屏 ≈844×390）：根页双列一屏放尽，纵向度量全压缩
// - Tablet       ≥840dp 且高 ≥600dp（平板/大屏）：根页双列限宽 760 居中 + 光学居中，
//                PIN 设置抽屉升级为 iPad 式居中 form sheet
// 断点与 MainActivity / HomeMetrics 对齐：窗口宽 ≥600dp 切左侧 NavigationRail 并隐藏底栏；
// Rail 常驻在子页也可见，子页按内容区（Rail 之外）宽高分档、沿用 640dp 限宽居中单列，
// 仅压缩/放大度量。
// ============================================================================

enum class SettingsFormFactor { Portrait, Wide, WideCompact, Tablet }

/** 按内容区宽高判定机位形态（与 homeFormFactorFor 同断点） */
fun settingsFormFactorFor(width: Dp, height: Dp): SettingsFormFactor = when {
    width >= 840.dp && height >= 600.dp -> SettingsFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> SettingsFormFactor.WideCompact
    width >= 600.dp -> SettingsFormFactor.Wide
    else -> SettingsFormFactor.Portrait
}

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class SettingsMetrics(val factor: SettingsFormFactor) {

    /** 根页双列（左：大标题+前两组 / 右：后两组+脚注）；false = 单列瀑布流 */
    val isWide: Boolean = factor != SettingsFormFactor.Portrait

    /** 大屏形态：限宽居中构图 + 居中 form sheet */
    val isTabletForm: Boolean = factor == SettingsFormFactor.Tablet

    /** 矮高度（手机横屏）：纵向度量全压缩，为一屏放尽让路 */
    val isCompactHeight: Boolean = factor == SettingsFormFactor.WideCompact

    // ---- 根页双列排布 ----

    /** 根页内容限宽：竖屏 640（现状）/ 平板 760 居中（列表行不拉伸满宽，行长保持扫读效率）/ 其余铺满内容区 */
    val rootMaxWidth: Dp = when (factor) {
        SettingsFormFactor.Portrait -> 640.dp
        SettingsFormFactor.Tablet -> 760.dp
        else -> Dp.Unspecified
    }
    val columnGap: Dp = if (isTabletForm) 36.dp else 24.dp

    /** 右列首行与左列大标题字面顶的光学对齐补偿 */
    val columnBTopPad: Dp = if (isWide) 6.dp else 0.dp

    /** 平板：垂直富余时根页整体下移做光学居中（不依赖 flex 居中，推入/退出过渡零跳动） */
    val rootOpticalTopPad: Dp = if (isTabletForm) 160.dp else 0.dp

    /** 锁门平板档：顶部留白光学居中（稿 gate-body padding-top 150） */
    val lockGateTopPad: Dp = if (isTabletForm) 150.dp else 0.dp

    // ---- 分组与行 ----

    val groupBottomPad: Dp = when (factor) {
        SettingsFormFactor.WideCompact -> 14.dp
        SettingsFormFactor.Tablet -> 28.dp
        else -> 26.dp
    }
    val groupShape: Shape =
        if (isTabletForm) RoundedCornerShape(16.dp) else RoundedCornerShape(14.dp)
    val groupHeaderSize: TextUnit = if (isCompactHeight) 12.sp else 12.5.sp
    val groupHeaderBottomPad: Dp = if (isCompactHeight) 5.dp else 7.dp

    val rowMinHeight: Dp = when (factor) {
        SettingsFormFactor.WideCompact -> 42.dp
        SettingsFormFactor.Tablet -> 52.dp
        else -> 46.dp
    }
    val rowHPad: Dp = 14.dp
    val rowVPad: Dp = if (isCompactHeight) 6.dp else 8.dp
    val rowGap: Dp = if (isCompactHeight) 10.dp else 12.dp
    val labelSize: TextUnit = if (isCompactHeight) 15.sp else 16.sp
    val descSize: TextUnit = if (isCompactHeight) 12.sp else 12.5.sp

    val tileSize: Dp = if (isCompactHeight) 28.dp else 30.dp
    val tileShape: Shape =
        if (isCompactHeight) RoundedCornerShape(7.dp) else RoundedCornerShape(8.dp)

    /** 瓷贴行发丝线缩进 = 行内边距 + 瓷贴 + 间距 + 余量（预览 left:58px / 横屏 54px） */
    val tileDividerInset: Dp = rowHPad + tileSize + rowGap + 2.dp

    val footnoteSize: TextUnit = if (isCompactHeight) 12.sp else 12.5.sp

    // ---- 标题 ----

    val largeTitleSize: TextUnit = if (isCompactHeight) 25.sp else 34.sp
    val largeSubSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp
    val largeTitleWrapTopPad: Dp = when (factor) {
        SettingsFormFactor.WideCompact -> 2.dp
        SettingsFormFactor.Portrait -> 18.dp
        else -> 0.dp
    }
    val largeTitleWrapBottomPad: Dp = when (factor) {
        SettingsFormFactor.WideCompact -> 8.dp
        SettingsFormFactor.Tablet -> 12.dp
        else -> 10.dp
    }

    /** 宽屏根页大标题在左列常驻，不参与滚动收缩（同 StatisticsScreen 处理） */
    val largeTitleShrinksOnScroll: Boolean = !isWide

    val viewTitleSize: TextUnit = when (factor) {
        SettingsFormFactor.WideCompact -> 20.sp
        SettingsFormFactor.Tablet -> 26.sp
        else -> 24.sp
    }
    val viewTitleTopPad: Dp = if (isCompactHeight) 6.dp else 10.dp
    val viewTitleBottomPad: Dp = if (isCompactHeight) 10.dp else 14.dp

    // ---- 滚动体留白 ----

    /** 根页顶部：状态栏 inset + 46dp 导航带 + 档位附加（横屏让路、平板同竖屏） */
    fun rootTopPadding(statusBarInset: Dp): Dp = statusBarInset + when (factor) {
        SettingsFormFactor.WideCompact -> 44.dp
        SettingsFormFactor.Tablet -> 46.dp
        else -> 64.dp
    }

    /** 根页底部：竖屏底栏 overlay 由 Scaffold inset 提供，附加留白按档位 */
    fun rootBottomPadding(navBarInset: Dp): Dp = navBarInset + when (factor) {
        SettingsFormFactor.WideCompact -> 8.dp
        SettingsFormFactor.Tablet -> 28.dp
        else -> 24.dp
    }

    /** 子页顶部：状态栏 inset + 46dp 导航带 + 10dp 页题避让（各档同公式，inset 自适应） */
    fun subTopPadding(statusBarInset: Dp): Dp = statusBarInset + 56.dp

    fun subBottomPadding(navBarInset: Dp): Dp = navBarInset + when (factor) {
        SettingsFormFactor.WideCompact -> 16.dp
        SettingsFormFactor.Tablet -> 28.dp
        else -> 48.dp
    }

    /** 子页限宽：应用现状 640dp 居中（宽屏天然居中，零改动） */
    val subMaxWidth: Dp = 640.dp

    // ---- PIN 设置抽屉三形态 ----

    /** 平板：底部抽屉升级为 iPad 式居中 form sheet（模态任务配遮罩渐暗，§12） */
    val useCenteredFormSheet: Boolean = isTabletForm

    /** 宽屏底部抽屉限宽 600 居中；竖屏维持 M3 默认（640） */
    val bottomSheetMaxWidth: Dp = if (isWide) 600.dp else 640.dp

    /** 横屏矮高度：抽屉内容左文右键盘横排，一行放尽 */
    val pinHorizontalLayout: Boolean = isCompactHeight

    /** PIN 键尺寸上限：竖屏自适应（现状）/ 横屏 46 / 平板 60（预览稿三档） */
    val pinKeySize: Dp? = when (factor) {
        SettingsFormFactor.WideCompact -> 46.dp
        SettingsFormFactor.Tablet -> 60.dp
        else -> null
    }
    val pinKeySpacing: Dp = when (factor) {
        SettingsFormFactor.WideCompact -> 10.dp
        SettingsFormFactor.Tablet -> 12.dp
        else -> 14.dp
    }

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: SettingsMetrics = SettingsMetrics(SettingsFormFactor.Portrait)

        fun forSize(width: Dp, height: Dp): SettingsMetrics =
            SettingsMetrics(settingsFormFactorFor(width, height))
    }
}

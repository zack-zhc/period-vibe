package com.example.periodvibe.ui.settings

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
import com.example.periodvibe.ui.theme.CardContentInset
import com.example.periodvibe.ui.theme.cardShapeFor

// ============================================================================
// 设置页自适应度量（design-preview/settings-adaptive-preview.html WSC 驱动方案）：
// 同一套分组列表内容，只按 Material Window Size Class 重排（§16 顺序不变）。
// 机位枚举统一在 ui/components/AppFormFactor.kt；WSC → 形态映射见
// appFormFactorFor(WindowSizeClass)：宽 Compact → Portrait 单列分组列表；
// 高 Compact → WideCompact 根页双列（原"零滚动"不再成立：卡片圆角改到 34dp 后纵向量
// 按 FlClash 补齐了内边距，见下方"分组与行"，最矮的横屏上根页会开始滚动）
// + PIN 抽屉左文右键盘；
// 宽 Medium → Wide 根页双列基础度量 + PIN 抽屉限宽 600；宽 Expanded → Tablet
// 根页 760 限宽居中双列 + 居中 form sheet。本文件只保留页面专属度量。
// 档位按整窗计算，与预览帧视口口径一致；根页为顶级页，宽屏导航 chrome 在顶部，
// 子页（detail 路由）沿用 640dp 限宽居中单列不重排（§16），仅度量随档压缩。
// 例外：Tablet 档常规大屏下设置页走 list/detail 双栏（见 SettingsListDetailSceneStrategy），
// 此时两侧面板按面板自身宽高取档（forPaneSize）。
// 应用锁门（AppLockScreen）复用本度量，仍走 forSize dp 链路（其设计档另页）。
// ============================================================================

/** 一套机位的全部布局度量（值取自预览稿三机位 CSS） */
@Immutable
class SettingsMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    // ---- 根页双列排布 ----

    /** 根页双列仅服务矮高度横屏（纵向放不下、需横向逃逸一屏放尽）；
     *  Wide/Tablet 单列限宽居中——设置根页是条目少的扁平菜单，双列只会撕出参差
     *  死空间（右列底部约三成留白、组眉与大标题同高抢基线），限宽单列才是可读构图
     *  （留白即层级，与应用子页 640 限宽同一语言） */
    val rootTwoColumn: Boolean = isCompactHeight

    /** 根页内容限宽：双列档铺满内容区 / 其余 640 居中（列表行不拉伸满宽，行长保持扫读效率） */
    val rootMaxWidth: Dp = if (rootTwoColumn) Dp.Unspecified else 640.dp
    val columnGap: Dp = if (isTabletForm) 36.dp else 24.dp

    /** 双列右列首行与左列大标题字面顶的光学对齐补偿 */
    val columnBTopPad: Dp = if (rootTwoColumn) 6.dp else 0.dp

    /** 根页滚动体横向页边距：平板 0——限宽 760 的居中构图由双列块自身完成
     *（预览 tablet .content 横向 padding 0、.cols max-width 760 margin auto；页边距叠加在
     * 限宽之外会把可用宽压到 760 以下使限宽失效），其余档位 20（现状，根页无限宽居中构图） */
    val rootHPadding: Dp = if (isTabletForm) 0.dp else 20.dp

    /** 锁门平板档：顶部留白光学居中（稿 gate-body padding-top 150） */
    val lockGateTopPad: Dp = if (isTabletForm) 150.dp else 0.dp

    // ---- 分组与行 ----
    //
    // 行节奏照 FlClash 的设置列表（lib/views/tools.dart 的 generateSection + lib/ui/list.dart
    // 的 ListItem / lib/ui/metrics.dart 的三个常量）：行内容左右各 **16**（ListItem 默认
    // contentPadding）、垂直 **10**（listRowVerticalPadding）、行最小高 **56**（listRowMinHeight）、
    // 组头下边距 **8**（listHeaderPaddingOf 的 bottom；组头左起 16 本来就同值）。
    //
    // 为什么要比原来的 14 / 8 / 46 大一档：卡片圆角提到 FlClash 首页卡那一档（34）之后，
    // 角的圆弧段占了首行的大部分高度，**首行图标的左上角**到卡边的净空从 12.7dp 掉到
    // 1.9dp（卡边在那一高度的横坐标 ≈ 12.1，图标左沿 14），列表因此读着发挤。
    // 换成下面这一档行距后，图标左上角落在 (16, 13)、卡边 ≈ 7.3 → 净空回到 8.7dp。
    // （FlClash 自己的列表比这还松一点：净空 ≈ 13dp，因为它的列表圆角取 24dp
    //  AppCorner.xl，不是首页卡的 34dp——本应用要更松就把设置组卡的圆角单独降到 24。）
    // 分隔线缩进 tileDividerInset 跟着 rowHPad 一起走，无需另调。

    val groupBottomPad: Dp = when (factor) {
        AppFormFactor.WideCompact -> 14.dp
        AppFormFactor.Tablet -> 28.dp
        else -> 26.dp
    }
    val groupShape: Shape = cardShapeFor(isWide)
    val groupHeaderSize: TextUnit = if (isCompactHeight) 12.sp else 12.5.sp
    val groupHeaderBottomPad: Dp = if (isCompactHeight) 5.dp else 8.dp

    /**
     * 组卡内容层的纵向内缩（[CardContentInset]：大圆角卡的光学边，8dp）。
     *
     * 横屏紧凑档此前取 0（那时候的"一屏放尽"预算是按 14dp 圆角算的）：但角的净空与圆角
     * 挂钩、与档位无关，横屏不缩就只剩 2.3dp（首行图标左上角），比竖屏改之前还挤，
     * 故两档一并取 [CardContentInset]；横屏因此每列多 32dp 高，最矮的横屏上根页会开始滚动
     * （原"零滚动"是旧圆角下的预算，不再成立）。
     */
    val groupContentVPad: Dp = CardContentInset

    val rowMinHeight: Dp = when (factor) {
        // 手机横屏（WideCompact）行高仍收一档：那一档纵向预算最紧（双列 + 大标题 + 底栏胶囊），
        // FlClash 没有对应这一档的列表可对标，按本应用自己的预算留 42。行内边距与组卡内缩
        // 都已按 FlClash 补齐，行高差只是压缩、不再是"贴角"（首行图标净空 9.4dp，与竖屏基线同档）
        AppFormFactor.WideCompact -> 42.dp
        else -> 56.dp
    }
    val rowHPad: Dp = 16.dp
    // 横屏紧凑档的纵向内边距收一档（8，竖屏 10）：那一档仍要顾纵向预算，但 6 太贴边——
    // 42dp 的行配 28dp 的瓦片只剩 7dp 上边距，加上内缩也只到 9.4dp 净空
    val rowVPad: Dp = if (isCompactHeight) 8.dp else 10.dp
    val rowGap: Dp = if (isCompactHeight) 10.dp else 12.dp
    val labelSize: TextUnit = if (isCompactHeight) 15.sp else 16.sp
    val descSize: TextUnit = if (isCompactHeight) 12.sp else 12.5.sp

    val tileSize: Dp = if (isCompactHeight) 28.dp else 30.dp
    val tileShape: Shape =
        if (isCompactHeight) RoundedCornerShape(7.dp) else RoundedCornerShape(8.dp)

    /** 瓷贴行发丝线缩进 = 行内边距 + 瓷贴 + 间距 + 余量（行内边距按 FlClash 调到 16 后为 60dp） */
    val tileDividerInset: Dp = rowHPad + tileSize + rowGap + 2.dp

    val footnoteSize: TextUnit = if (isCompactHeight) 12.sp else 12.5.sp

    // ---- 标题 ----

    val largeTitleSize: TextUnit = if (isCompactHeight) 25.sp else 34.sp
    val largeSubSize: TextUnit = if (isCompactHeight) 13.sp else 14.sp
    val largeTitleWrapTopPad: Dp = when (factor) {
        AppFormFactor.WideCompact -> 2.dp
        AppFormFactor.Portrait -> 18.dp
        else -> 0.dp
    }
    val largeTitleWrapBottomPad: Dp = when (factor) {
        AppFormFactor.WideCompact -> 8.dp
        AppFormFactor.Tablet -> 12.dp
        else -> 10.dp
    }

    /** 双列档大标题在左列常驻不参与滚动收缩；单列档随滚动收进磨砂顶栏（同竖屏） */
    val largeTitleShrinksOnScroll: Boolean = !rootTwoColumn

    val viewTitleSize: TextUnit = when (factor) {
        AppFormFactor.WideCompact -> 20.sp
        AppFormFactor.Tablet -> 26.sp
        else -> 24.sp
    }
    val viewTitleTopPad: Dp = if (isCompactHeight) 6.dp else 10.dp
    val viewTitleBottomPad: Dp = if (isCompactHeight) 10.dp else 14.dp

    // ---- 滚动体留白 ----

    /** 根页顶部：状态栏 inset + 46dp 导航带 + 档位附加（横屏让路、平板同竖屏） */
    fun rootTopPadding(statusBarInset: Dp): Dp = statusBarInset + when (factor) {
        AppFormFactor.WideCompact -> 44.dp
        AppFormFactor.Tablet -> 46.dp
        else -> 64.dp
    }

    /** 根页底部：竖屏底栏 overlay 由 Scaffold inset 提供，附加留白按档位 */
    fun rootBottomPadding(navBarInset: Dp): Dp = navBarInset + when (factor) {
        AppFormFactor.WideCompact -> 8.dp
        AppFormFactor.Tablet -> 28.dp
        else -> 24.dp
    }

    /** 子页顶部：状态栏 inset + 46dp 导航带 + 10dp 页题避让（各档同公式，inset 自适应） */
    fun subTopPadding(statusBarInset: Dp): Dp = statusBarInset + 56.dp

    fun subBottomPadding(navBarInset: Dp): Dp = navBarInset + when (factor) {
        AppFormFactor.WideCompact -> 16.dp
        AppFormFactor.Tablet -> 28.dp
        else -> 48.dp
    }

    /** 子页限宽：应用现状 640dp 居中（宽屏天然居中，零改动） */
    val subMaxWidth: Dp = 640.dp

    // ---- PIN 设置抽屉三形态 ----

    /** 横屏矮高度：抽屉内容左文右键盘横排，一行放尽 */
    val pinHorizontalLayout: Boolean = isCompactHeight

    /** PIN 键尺寸上限：竖屏自适应（现状）/ 横屏 46 / 平板 60（预览稿三档） */
    val pinKeySize: Dp? = when (factor) {
        AppFormFactor.WideCompact -> 46.dp
        AppFormFactor.Tablet -> 60.dp
        else -> null
    }
    val pinKeySpacing: Dp = when (factor) {
        AppFormFactor.WideCompact -> 10.dp
        AppFormFactor.Tablet -> 12.dp
        else -> 14.dp
    }

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: SettingsMetrics = SettingsMetrics(AppFormFactor.Portrait)

        /** 运行时入口：整窗 Material Window Size Class 取档（calculateWindowSizeClass()） */
        fun forWindowSizeClass(windowSizeClass: WindowSizeClass): SettingsMetrics =
            SettingsMetrics(appFormFactorFor(windowSizeClass))

        /**
         * 面板取档入口（list/detail 双栏）：按面板自身宽高取档，而非整窗 WSC——
         * 双栏下面板宽远小于窗口（1180dp 平板的列表栏约 360dp、详情栏约 740dp），
         * 沿用整窗档会把平板度量塞进窄栏（根页横向页边距 0、行高 52dp、组卡 16dp 圆角）。
         * 复用内容区 dp 断点链路 [appFormFactorFor]（宽 600/840 + 高 520/600 分档）。
         */
        fun forPaneSize(size: DpSize): SettingsMetrics =
            SettingsMetrics(appFormFactorFor(size.width, size.height))

        /** 整窗 dp 尺寸取档（@Preview 机位规格入口） */
        fun forWindowSize(windowSize: DpSize): SettingsMetrics =
            forWindowSizeClass(windowSizeClassFor(windowSize))
    }
}

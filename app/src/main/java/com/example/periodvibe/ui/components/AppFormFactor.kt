package com.example.periodvibe.ui.components

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

// ============================================================================
// 全应用自适应机位形态的唯一权威定义（自适应设计体系，design-preview 各预览同源）。
//
// 各页面此前各自定义 XxxFormFactor 枚举与完全相同的断点判定，七份拷贝间靠注释
// 约定"同断点"维持一致；统一到这里后，调整折叠/横屏/平板分档只需改一处。
//
// 形态档位（各页共用）：
// - Portrait     手机竖屏：单列瀑布流（各页现状）
// - Wide         宽屏基础档（首页预览叫 Wide、日历预览叫 Fold）：双列/双栏
// - WideCompact  宽屏 + 矮高度（手机横屏 ≈844×390）：双列 + 纵向度量全压缩
// - Tablet       平板/大屏：双列放大、限宽居中、居中 form sheet
//
// 取档链路有两条：
// 1) 首页 / 日历 —— Material Window Size Class（整窗）：
//    appFormFactorFor(WindowSizeClass)，映射 design-preview 各自适应预览
//    （宽 Compact <600dp ≤ Medium <840dp ≤ Expanded；高 Compact <480dp ≤ Medium
//    <900dp ≤ Expanded）。断点与 MainActivity 对齐（窗口宽 ≥600dp 切大屏 chrome）。
// 2) 其余页面 —— 整窗 dp 断点：appFormFactorFor(width, height)。
// ============================================================================

enum class AppFormFactor { Portrait, Wide, WideCompact, Tablet }

/**
 * 按 Material Window Size Class 判定机位形态（首页/日历，design-preview 各自适应
 * 预览 WSC 驱动方案同源；日历预览的 Fold 档即本映射的 Wide）。档位基于整窗宽高
 * （整窗），与预览帧视口口径一致：
 * - 宽 Compact（<600dp）                    → Portrait：单列 + 半透明底栏
 * - 宽 ≥ Medium × 高 Compact（<480dp）      → WideCompact：底栏紧凑档 + 双列，纵向度量全压缩
 * - 宽 Medium（<840dp）× 高 ≥ Medium        → Wide：顶部胶囊 + 双列基础度量
 * - 宽 Expanded（≥840dp）× 高 ≥ Medium      → Tablet：放大度量 + 限宽居中 + 居中 form sheet
 */
fun appFormFactorFor(windowSizeClass: WindowSizeClass): AppFormFactor = when {
    windowSizeClass.widthSizeClass == WindowWidthSizeClass.Compact -> AppFormFactor.Portrait
    windowSizeClass.heightSizeClass == WindowHeightSizeClass.Compact -> AppFormFactor.WideCompact
    windowSizeClass.widthSizeClass == WindowWidthSizeClass.Medium -> AppFormFactor.Wide
    else -> AppFormFactor.Tablet
}

/**
 * 由整窗 dp 尺寸换算 [WindowSizeClass]（官方 calculateFromSize，断点即 Material
 * 标准：宽 Compact <600dp ≤ Medium <840dp ≤ Expanded；高 Compact <480dp ≤ Medium
 * <900dp ≤ Expanded）。供非组合路径（@Preview 机位规格）使用，与运行时
 * calculateWindowSizeClass() 同一套分桶。
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun windowSizeClassFor(windowSize: DpSize): WindowSizeClass =
    WindowSizeClass.calculateFromSize(windowSize)

/**
 * 按整窗宽高判定机位形态（历史/设置/统计/引导等页走 dp 断点链路；
 * 首页/日历已切整窗 WSC 取档）。
 */
fun appFormFactorFor(width: Dp, height: Dp): AppFormFactor = when {
    width >= 840.dp && height >= 600.dp -> AppFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> AppFormFactor.WideCompact
    width >= 600.dp -> AppFormFactor.Wide
    else -> AppFormFactor.Portrait
}

/**
 * 设置页 list/detail 分栏门限（整窗 WSC 判定）：仅 [AppFormFactor.Tablet] 档
 * （宽 ≥840dp **且** 高 ≥600dp 的常规大屏）分栏，其余档位一律单栏。
 *
 * 为什么宽度够还要卡高度：两栏并排时栏高 = 窗口高，矮窗分栏没有纵向余量；
 * 手机横屏（如 914×411dp）虽然窗宽落 Expanded，但高度是 Compact，本应用在
 * WideCompact 档已有"根页双列零滚动 + 纵向度量全压缩"的专用构图，
 * 分栏会把它换成两个未压缩的窄栏，反而更挤。桌面矮窗（如 1200×450dp）同理。
 */
fun supportsListDetailPanes(windowSizeClass: WindowSizeClass): Boolean =
    appFormFactorFor(windowSizeClass) == AppFormFactor.Tablet

/**
 * 页面度量类的机位形态公共派生属性（各 *Metrics 实现此接口后免去七处雷同声明）。
 * 页面专属的视觉度量仍留在各 *Metrics 类内。
 */
interface AppFormFactorMetrics {

    val factor: AppFormFactor

    /** 双列/双栏布局；false = 竖屏单列瀑布流 */
    val isWide: Boolean get() = factor != AppFormFactor.Portrait

    /** 大屏形态：限宽居中构图 + 居中 form sheet */
    val isTabletForm: Boolean get() = factor == AppFormFactor.Tablet

    /** 矮高度（手机横屏）：纵向度量全压缩 */
    val isCompactHeight: Boolean get() = factor == AppFormFactor.WideCompact

    /** 大屏：底部抽屉升级为 iPad 式居中 form sheet（模态任务配遮罩渐暗，§12） */
    val useCenteredFormSheet: Boolean get() = isTabletForm

    /** 宽屏底部抽屉限宽 600 居中（内容区拇指可及）；竖屏维持 M3 默认（640） */
    val bottomSheetMaxWidth: Dp get() = if (isWide) 600.dp else 640.dp
}

/**
 * [AppFormFactorMetrics] 的最小实现：只给形态，其余派生属性走接口默认值。
 *
 * 组件库（[AdaptiveSheet] 等）要知道"这台设备怎么摆"，但不想强迫每个调用方都传一遍——
 * App 根节点把真实形态 provide 到 [LocalAppFormFactorMetrics]，组件默认取它，
 * 于是 `AdaptiveSheet(onDismissRequest = ...) { ... }` 这样一行就能用。
 */
class SimpleAppFormFactorMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics

/** 没有上层 provide 时的兜底（竖屏）：组件至少要能画出来，而不是崩 */
val DefaultAppFormFactorMetrics: AppFormFactorMetrics =
    SimpleAppFormFactorMetrics(AppFormFactor.Portrait)

/**
 * 当前窗口的形态度量。App 根节点（PeriodVibeNavHost）按真实 WindowSizeClass provide；
 * 未 provide 时退回 [DefaultAppFormFactorMetrics]（竖屏形态）。
 */
val LocalAppFormFactorMetrics = staticCompositionLocalOf { DefaultAppFormFactorMetrics }

package com.example.periodvibe.ui.components

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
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
// 取档链路（Android 推荐的 Window Size Class 口径，全局唯一来源）：
// 1) MainActivity 用 calculateWindowSizeClass() 取**整窗 WSC**，一次 provide 到
//    [LocalWindowSizeClass] 与 [LocalAppFormFactorMetrics]；各页（首页/日历/历史/设置…）
//    读 CompositionLocal，不再各自按 dp 阈值重算。
// 2) 页面形态、list/detail 分栏门限、PIN 度量都从同一个 WSC 派生，不会出现
//    "页面认为 Wide、分栏认为 Tablet" 的双口径。
// 3) @Preview / 无宿主场景由 [currentWindowSizeClass] 回落到 LocalConfiguration 的
//    整窗 dp 尺寸换算（与运行时同一套 WSC 分桶）。
// 4) 日历额外叠加"内容宽 ≥720dp"才分双栏：导航轨在窗口 ≥600dp 就吃掉 80dp，
//    600–799dp 的窗口只剩 520–719dp，硬分栏会把日历列压到 300dp 以下。
//    也就是说窗口类决定"形态"，可用内容宽决定"两栏放不放得下"。
//
// 页面内容宽度（列宽上限 / 换列阈值）不在这里：统一见 ContentWidthPolicy。
// 页面"纵向够不够"（顶栏降级 / 度量压缩）读 isCompactHeightWindow()（WSC 高度 Compact）。
// ============================================================================

enum class AppFormFactor { Portrait, Wide, WideCompact, Tablet }

/**
 * 按 Material Window Size Class 判定机位形态（运行时唯一取档函数）：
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
 * <900dp ≤ Expanded）。供 @Preview 机位规格使用，与运行时
 * calculateWindowSizeClass() 同一套分桶。
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
fun windowSizeClassFor(windowSize: DpSize): WindowSizeClass =
    WindowSizeClass.calculateFromSize(windowSize)

/**
 * 运行时整窗 Window Size Class：由 MainActivity 用 calculateWindowSizeClass() 取一次后
 * provide。null = 无宿主（@Preview / 单独预览组件），由 [currentWindowSizeClass] 回落换算。
 */
val LocalWindowSizeClass = staticCompositionLocalOf<WindowSizeClass?> { null }

/** 当前整窗 WSC：全局唯一的窗口断点来源。 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun currentWindowSizeClass(): WindowSizeClass {
    LocalWindowSizeClass.current?.let { return it }
    val config = LocalConfiguration.current
    return remember(config.screenWidthDp, config.screenHeightDp) {
        windowSizeClassFor(DpSize(config.screenWidthDp.dp, config.screenHeightDp.dp))
    }
}

/**
 * 页面"矮窗"判定：WSC 高度档为 Compact（高 <480dp），与宽度无关。
 *
 * 与 [AppFormFactorMetrics.isCompactHeight] 的区别：后者表示 WideCompact **机位**
 * （宽 ≥600 且高 Compact，用于"横屏双列"这类形态判断）；本函数只回答"纵向够不够"。
 */
@Composable
fun isCompactHeightWindow(): Boolean =
    currentWindowSizeClass().heightSizeClass == WindowHeightSizeClass.Compact

/**
 * list/detail 分栏门限（整窗 WSC）：仅 [AppFormFactor.Tablet] 档分栏，
 * 即宽 Expanded（≥840dp）且高度非 Compact（≥480dp）。
 *
 * 高度 Compact（<480dp）的宽窗落 WideCompact：本应用在那里用"根页双列零滚动 +
 * 纵向度量全压缩"的构图（手机横屏 914×411、桌面矮窗 1200×450），并排两栏反而更挤，
 * 因此不分栏。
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

    /** WideCompact 机位（宽 ≥600 且 WSC 高度 Compact）：纵向度量全压缩 */
    val isCompactHeight: Boolean get() = factor == AppFormFactor.WideCompact

    /** 大屏：底部抽屉升级为 iPad 式居中 form sheet（模态任务配遮罩渐暗，§12） */
    val useCenteredFormSheet: Boolean get() = isTabletForm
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
 * 当前窗口的形态度量。App 根节点（MainActivity）按 calculateWindowSizeClass() 取档后
 * provide；未 provide 时退回 [DefaultAppFormFactorMetrics]（竖屏形态）。
 */
val LocalAppFormFactorMetrics = staticCompositionLocalOf { DefaultAppFormFactorMetrics }

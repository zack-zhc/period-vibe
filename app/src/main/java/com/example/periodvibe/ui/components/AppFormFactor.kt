package com.example.periodvibe.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ============================================================================
// 全应用自适应机位形态的唯一权威定义（自适应设计体系，design-preview 各预览同源）。
//
// 各页面此前各自定义 XxxFormFactor 枚举与完全相同的断点判定（仅日历页 Wide 档
// 下限 700dp 例外），七份拷贝间靠注释约定"同断点"维持一致；统一到这里后，
// 调整折叠/横屏/平板分档只需改一处。
//
// - Portrait     手机竖屏 <600dp：单列瀑布流（各页现状）
// - Wide         宽屏 ≥wideMinWidth（默认 600dp，折叠内屏等）：双列/双栏，宽屏基础度量
// - WideCompact  宽屏 + 矮高度（≥600dp 且高 <520dp，手机横屏 ≈844×390）：双列 + 纵向度量全压缩
// - Tablet       ≥840dp 且高 ≥600dp（平板/大屏）：双列放大、限宽居中、居中 form sheet
// 断点与 MainActivity 对齐（窗口宽 ≥600dp 切 Rail），页面按内容区（Rail 之外）宽高分档。
// ============================================================================

enum class AppFormFactor { Portrait, Wide, WideCompact, Tablet }

/**
 * 按内容区（Rail 之外）宽高判定机位形态。
 * @param wideMinWidth Wide 档下限宽度：日历页为 700dp（双栏网格需要更宽内容区），
 *                     其余页面默认 600dp。WideCompact（≥600 + 矮高度）与 Tablet 各页统一。
 */
fun appFormFactorFor(width: Dp, height: Dp, wideMinWidth: Dp = 600.dp): AppFormFactor = when {
    width >= 840.dp && height >= 600.dp -> AppFormFactor.Tablet
    width >= 600.dp && height < 520.dp -> AppFormFactor.WideCompact
    width >= wideMinWidth -> AppFormFactor.Wide
    else -> AppFormFactor.Portrait
}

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

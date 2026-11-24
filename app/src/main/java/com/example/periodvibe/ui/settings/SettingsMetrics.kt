package com.example.periodvibe.ui.settings

import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.AppFormFactorMetrics
import com.example.periodvibe.ui.components.appFormFactorFor

// ============================================================================
// 设置流程的 PIN / 应用锁门度量。
//
// 历史：本类曾承载设置根页与子页的整套布局度量（根页双列、分组行距、页标题、
// 滚动留白等），那套度量服务的是已删除的 iOS 分组列表实现；M3 Expressive 版
// 根页 / 子页改用 M3 组件自身的度量（见 components/M3SettingsComponents 的
// SettingsContentMaxWidth 等常量与 AppType 排版角色），不再读取本类的根页字段。
// 已删除的字段不会再被复活：设置页断点一律读 LocalAppFormFactorMetrics
// （AppFormFactor 的 600/840 + 520/600 分档），不要再引入第二套断点。
//
// 现在只剩 PIN 输入控件（应用锁门 / PIN 设置抽屉 / 关闭应用锁的验证抽屉）还会
// 用本类：这三处需要按键尺寸上限与横屏左右分栏两档，且按整窗 WSC 取档。
// ============================================================================

/** 一套机位的 PIN 控件度量 */
@Immutable
class SettingsMetrics(override val factor: AppFormFactor) : AppFormFactorMetrics {

    // ---- PIN 设置抽屉三形态 ----

    /** 横屏矮高度：抽屉内容左文右键盘横排，一行放尽 */
    val pinHorizontalLayout: Boolean = isCompactHeight

    /** PIN 键尺寸上限：竖屏自适应（null）/ 横屏 46 / 平板 60 */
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

    /** 锁门平板档：顶部留白光学居中（应用锁门用） */
    val lockGateTopPad: Dp = if (isTabletForm) 150.dp else 0.dp

    companion object {
        /** 默认竖屏度量（参数默认值用） */
        val Default: SettingsMetrics = SettingsMetrics(AppFormFactor.Portrait)

        /** 运行时入口：整窗 Material Window Size Class 取档（calculateWindowSizeClass()） */
        fun forWindowSizeClass(windowSizeClass: WindowSizeClass): SettingsMetrics =
            SettingsMetrics(appFormFactorFor(windowSizeClass))
    }
}

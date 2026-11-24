package com.example.periodvibe.ui.settings

// ============================================================================
// 设置根页（list-detail 的列表栏）里"当前详情项"的稳定标识。
//
// 为什么不在设置页里直接用 navigation.Screen：设置 UI 层不该依赖导航路由类型；
// 由 PeriodVibeNavHost 把当前栈顶路由映射成本枚举再传进来。
// ============================================================================

enum class SettingsDetailItem {
    CycleParameters,
    Reminders,
    Privacy,
    DataManagement
}

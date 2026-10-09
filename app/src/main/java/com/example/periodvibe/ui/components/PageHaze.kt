package com.example.periodvibe.ui.components

import androidx.compose.runtime.compositionLocalOf
import dev.chrisbanes.haze.HazeState

// ============================================================================
// 页面级 haze 采样源
//
// 抽屉 / 表单是独立窗口（M3 ModalBottomSheet 与 IosFormSheet 的 Dialog），而 haze 的
// 采样只能吃同一组合里的源节点。CompositionLocal 会随内容一起进入独立窗口的组合，
// 因此页面把 rememberHazeState() 提供出来，在其之上打开的抽屉就能拿到与页面
// 用于顶栏进度模糊相同的 HazeState —— 一份源、两处消费者（顶栏 + 抽屉面板）。
//
// null = 调用点未提供（页面无滚动体等），抽屉回退为现状不透明面板。
// ============================================================================
val LocalPageHazeState = compositionLocalOf<HazeState?> { null }

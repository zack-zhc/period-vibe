package com.example.periodvibe.ui.setup.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.periodvibe.ui.glass.GlassSlider
import com.example.periodvibe.ui.glass.GlassSliderMetrics
import com.example.periodvibe.ui.setup.SetupMetrics

/**
 * 初始设置页的滑杆 = 玻璃组件库里的 [GlassSlider] + 本页度量映射。
 *
 * 组件本体（玻璃拇指、刻度、吸附、速度投射、按压形变）已经搬到 `ui/glass/GlassSlider.kt`，
 * 这一层只做"SetupMetrics → GlassSliderMetrics"的换算，页面代码不用改。
 */
@Composable
fun DetentSlider(
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    onDetent: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: SetupMetrics = SetupMetrics.Default
) {
    GlassSlider(
        value = value,
        valueRange = valueRange,
        onValueChange = onValueChange,
        onDetent = onDetent,
        modifier = modifier,
        metrics = GlassSliderMetrics(
            height = metrics.sliderHeight,
            compact = metrics.isCompactHeight
        )
    )
}

package com.example.periodvibe.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ============================================================================
// 磨砂顶栏 + iOS 橡皮筋过滚 的组合脚手架（FrostedTopBar × IosRubberBand）：
// 一个 Box 内 = 录制层 + 橡皮筋 + 滚动体（内容槽）+ 悬浮磨砂顶栏。
// 新页面接入示例：
//
//   FrostedScrollScaffold(
//       topInset = topInset,
//       columnModifier = Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp),
//       leading = { … }, title = { … }, trailing = { … },
//   ) { 页面内容 }
//
// 需要自己持有 scrollState（如大标题视差）时改用 rememberScrollState() 传入
// scrollState 参数，或直接用三件套原语（rememberFrostedBackdrop /
// frostedBackdropSource / iosRubberBandSource / FrostedTopBar）自由组合。
// ============================================================================

@Composable
fun FrostedScrollScaffold(
    topInset: Dp,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    backdrop: GraphicsLayer = rememberFrostedBackdrop(),
    rubberBand: IosRubberBandState = rememberIosRubberBand(scrollState),
    contentTopPadding: Dp = topInset + 56.dp,
    contentBottomPadding: Dp = 34.dp,
    columnModifier: Modifier = Modifier,
    leading: @Composable () -> Unit = {},
    title: @Composable () -> Unit = {},
    trailing: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .frostedBackdropSource(backdrop)
                .iosRubberBandSource(rubberBand)
                .verticalScroll(scrollState)
                .then(columnModifier)
                .padding(top = contentTopPadding, bottom = contentBottomPadding),
            content = content
        )
        FrostedTopBar(
            backdrop = backdrop,
            scrollState = scrollState,
            topInset = topInset,
            rubberBand = rubberBand,
            modifier = Modifier.align(Alignment.TopCenter),
            leading = leading,
            title = title,
            trailing = trailing
        )
    }
}

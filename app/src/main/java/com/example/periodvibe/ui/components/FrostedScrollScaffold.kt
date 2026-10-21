package com.example.periodvibe.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.periodvibe.ui.glass.FrostedTopBar

// ============================================================================
// 悬浮顶栏 + iOS 橡皮筋过滚 的组合脚手架（FrostedTopBar × IosRubberBand）：
// 一个 Box 内 = 橡皮筋 + 滚动体（内容槽）+ 悬浮不透明顶栏。
// 新页面接入示例：
//
//   FrostedScrollScaffold(
//       topInset = topInset,
//       columnModifier = Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp),
//       leading = { … }, title = { … }, trailing = { … },
//   ) { 页面内容 }
//
// 需要自己持有 scrollState（如大标题视差）时改用 rememberScrollState() 传入
// scrollState 参数，或直接用原语（iosRubberBandSource / FrostedTopBar）自由组合。
//
// inset 归属规则（顶栏通栏的成因）：横向挖孔 inset 只能由内容/滚动体消费，
// 装顶栏的外层容器不能消费，否则顶栏与材质被挖孔一起推内缩、露出不等宽边带。
// 脚手架已把该规则内置到内容 Column；自定义多列页面（历史/统计/日历）用原语
// 自由组合时，需在每个内容分支自行 windowInsetsPadding(Horizontal)。
// ============================================================================

@Composable
fun FrostedScrollScaffold(
    topInset: Dp,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    rubberBand: IosRubberBandState = rememberIosRubberBand(scrollState),
    // 顶栏进度模糊的采样源随内容列一起建立；调用方若还要用玻璃圆钮，传自己的 state 进来
    hazeState: HazeState = rememberHazeState(),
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
                // 顶栏进度模糊采样源：源节点自带实心底色，保证静止（内容未滚到）时采样层不透明
                .hazeSource(hazeState)
                .background(MaterialTheme.colorScheme.surface)
                // 横向挖孔在内容列消费：顶栏材质通栏贴齐屏边（见文件头 inset 归属规则；
                // 双侧消费；大屏导航 chrome 是顶部悬浮胶囊，横向无常驻栏要扣）
                .horizontalCutoutInsets()
                .iosRubberBandSource(rubberBand)
                .verticalScroll(scrollState)
                .then(columnModifier)
                .padding(top = contentTopPadding, bottom = contentBottomPadding),
            content = content
        )
        FrostedTopBar(
            scrollState = scrollState,
            topInset = topInset,
            hazeState = hazeState,
            rubberBand = rubberBand,
            modifier = Modifier.align(Alignment.TopCenter),
            leading = leading,
            title = title,
            trailing = trailing
        )
    }
}

package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.ExtraLargeShapeRadius
import kotlinx.coroutines.launch

// ============================================================================
// 自适应模态外壳（M3）：手机 / 宽屏 = ModalBottomSheet，平板 = 居中大对话框。
//
// 原来的玻璃抽屉（haze Backdrop + 自绘材质 + form sheet）已换成语义化 M3：
// - 表面：`surfaceContainerLow`（底部抽屉）/ `surfaceContainerHigh` + tonalElevation
//   （居中对话框），不再有背景采样、内缘亮线与玻璃降级路径；
// - 形状：`MaterialTheme.shapes.extraLarge`（Expressive 的大圆角），
//   贴屏态只保留上方两角，浮起态四角同径；
// - 拖拽条：M3 标准 `BottomSheetDefaults.DragHandle`，不再自绘 60×4 胶囊；
// - 动作：`FilledTonalIconButton`（关闭 / 确认），48dp 触控目标、自带状态层与涟漪。
//
// 形态度量仍由 [AppFormFactorMetrics] 决定：`useCenteredFormSheet` 为 true 时
// （Tablet）走居中对话框——M3 的大屏模态惯例；其余档位是底部抽屉。
// ============================================================================

/**
 * 内容槽作用域：暴露"收起动画后回调"助手，替代散落在调用点的
 * `scope.launch { hide() }.invokeOnCompletion { ... }` 样板。
 *
 * 底部抽屉收起动画播完才触发 [after]（被再次拖开打断时不执行）；
 * 对话框没有可观察的收起动画，直接执行。
 */
@OptIn(ExperimentalMaterial3Api::class)
class AdaptiveSheetContentScope internal constructor(
    private val sheetState: SheetState?,
    private val scope: kotlinx.coroutines.CoroutineScope
) {
    fun dismissAfterAnimation(after: () -> Unit) {
        if (sheetState == null) {
            after()
            return
        }
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            if (!sheetState.isVisible) after()
        }
    }
}

/**
 * 手机横屏（矮窗）底部抽屉的顶部让位：面板不顶到屏幕边，顶部留出状态栏 + 8dp，
 * 上圆角与拖拽条因此完整可见；其余形态返回 0.dp（贴屏，内容由系统栏 inset 让位）。
 *
 * 形态度量口径与 [AdaptiveSheet] 一致（[AppFormFactorMetrics.isCompactHeight]）。
 * 记录抽屉、阶段详情抽屉等直接使用 `ModalBottomSheet` 的地方也复用它，
 * 保证同一台设备上所有底部抽屉的顶边规则相同。
 *
 * 用法：`ModalBottomSheet(modifier = Modifier.padding(top = sheetTopGap()), ...)`，
 * 并配套 [sheetContentWindowInsets]。
 */
@Composable
fun sheetTopGap(metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current): Dp =
    if (metrics.isCompactHeight) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    } else {
        0.dp
    }

/**
 * 底部抽屉的内容系统栏 inset：矮窗下顶边已由 [sheetTopGap] 让开状态栏，
 * 这里只保留底部导航条——否则表面已让开状态栏、内容又被状态栏 inset 压一次，
 * 顶端会多出一块空白；其余形态沿用 M3 默认（上下系统栏都让）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun sheetContentWindowInsets(
    metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current
): WindowInsets = if (metrics.isCompactHeight) {
    WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
} else {
    BottomSheetDefaults.windowInsets
}

/**
 * 自适应模态外壳。
 *
 * @param metrics 形态度量；默认取根节点 provide 的 [LocalAppFormFactorMetrics]
 * @param sheetMaxWidthOverride 限宽覆盖（缺省取 metrics.bottomSheetMaxWidth）
 * @param phoneHeightFraction 手机贴屏态占窗高的比例（0..1）；null = 按内容包裹。
 *   1f = 面板顶端停在系统栏之下，余下空间全归面板。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current,
    modifier: Modifier = Modifier,
    sheetMaxWidthOverride: Dp? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    phoneHeightFraction: Float? = null,
    content: @Composable (AdaptiveSheetContentScope) -> Unit
) {
    if (metrics.useCenteredFormSheet) {
        CenteredFormSheet(onDismissRequest = onDismissRequest, modifier = modifier) {
            content(AdaptiveSheetContentScope(sheetState = null, scope = rememberCoroutineScope()))
        }
        return
    }

    val scope = rememberCoroutineScope()
    // 贴屏态（手机竖屏 / 横屏矮窗）：抽屉贴住屏幕下缘，只保留上方两角。
    // 宽屏（600–839dp）：M3 的限宽居中抽屉，四角同径。
    val docked = metrics.factor == AppFormFactor.Portrait || metrics.isCompactHeight
    val radii = MaterialTheme.shapes.extraLarge
    val sheetShape = if (docked) {
        // 贴屏态只保留上方两角：与主题 extraLarge 同一圆角值（单一来源见 Shape.kt）
        RoundedCornerShape(
            topStart = ExtraLargeShapeRadius,
            topEnd = ExtraLargeShapeRadius
        )
    } else {
        radii
    }
    val fixedHeightFraction =
        if (docked) phoneHeightFraction?.coerceIn(0f, 1f) else null

    // 横屏手机（矮窗）：与记录抽屉同一规则——面板不顶到屏幕边，
    // 顶部留出状态栏 + 8dp，上圆角保持可见；系统栏 inset 只留底部导航条，
    // 避免表面已让开状态栏后内容又被 inset 压一次。
    val topGap = sheetTopGap(metrics)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier.padding(top = topGap),
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidthOverride ?: metrics.bottomSheetMaxWidth,
        shape = sheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 1.dp,
        contentWindowInsets = { sheetContentWindowInsets(metrics) },
        // 拖拽条放进内容列：固定高度档（phoneHeightFraction）要连它一起量，
        // 否则 1f 的内容再加一条 M3 手柄会顶出屏幕
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (fixedHeightFraction != null) {
                        Modifier.fillMaxHeight(fixedHeightFraction)
                    } else {
                        Modifier
                    }
                )
        ) {
            BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
            content(AdaptiveSheetContentScope(sheetState = sheetState, scope = scope))
        }
    }
}

/**
 * 平板 / 大屏的居中模态：M3 大对话框（`BasicAlertDialog` + `Surface`），
 * 取代原来的 iPad 式 form sheet。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CenteredFormSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 640.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Top
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * 抽屉左上角的关闭圆钮：M3 `FilledTonalIconButton`（tonal 容器 + 48dp 触控目标）。
 * 自带头部布局的抽屉（PIN 录入 / 验证 PIN）只挂这一枚动作时用它。
 */
@Composable
fun SheetCloseButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription
        )
    }
}

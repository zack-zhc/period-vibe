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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BasicAlertDialog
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.BottomSheetTopShape
import kotlinx.coroutines.launch

// ============================================================================
// 自适应模态外壳（M3）：手机 / 宽屏 = ModalBottomSheet，平板 = 居中大对话框。
//
// 底部抽屉按 m3.material.io/components/bottom-sheets 的 specs / guidelines 收口：
// - 容器：`surfaceContainerLow`；形状只圆上方两角 28dp（见 Shape.kt 的 [BottomSheetTopShape]）；
// - 宽度：满宽，上限 640dp；窗口宽 >640dp 时左右各留至少 56dp；
// - 顶边：≤640dp 窗口留 72dp，>640dp 窗口留 56dp；全屏抽屉与横屏矮窗留「状态栏 + 8dp」，
//   保证面板永远不压到状态栏、上圆角与拖拽条可见（见 [sheetTopGap]）；
// - 拖拽条：交给 ModalBottomSheet 默认槽（居中、32×4、上下各 22dp、48dp 触控 + 展开/收起语义）；
// - 初始高度：按内容高度起始，内容超高时直接贴到顶边以内（72/56dp），不先停在半高。
//   这是对 guidelines「modal bottom sheet 初始位置不超过半屏」的有意偏离：该条的前提是
//   让抽屉上方的 App 内容保持可见（照片分享、筛选等对照场景），而本应用的抽屉都是用户
//   主动点按后进入的聚焦任务；表单类抽屉（记录/编辑）的 CTA 在底部，半屏起始会把
//   "保存"推到屏幕外，反而看不全表单；
// - 关闭：点遮罩 / 下滑 / 返回键都由组件承担，全屏抽屉另带关闭钮；
// - 动作：`FilledTonalIconButton`（关闭 / 确认），48dp 触控目标、自带状态层与涟漪。
//
// 形态度量仍由 [AppFormFactorMetrics] 决定：`useCenteredFormSheet` 为 true 时
// （Tablet）走居中对话框——M3 的大屏模态惯例；其余档位是底部抽屉。
// ============================================================================

private val BottomSheetMaxWidth = 640.dp
private val BottomSheetWideMargin = 56.dp
private val BottomSheetTopMargin = 72.dp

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
 * 抽屉限宽（specs：Width = full width, up to max-width 640dp；窗口宽 >640dp 时
 * 左右至少各 56dp）。上限取 640dp 与"窗宽 - 112dp"的较小者。
 *
 * 记录抽屉、阶段详情抽屉等直接使用 `ModalBottomSheet` 的地方也复用它，
 * 保证同一台设备上所有底部抽屉的宽度规则相同。
 */
@Composable
fun bottomSheetSpecMaxWidth(): Dp {
    val windowWidth = LocalConfiguration.current.screenWidthDp.dp
    return if (windowWidth > BottomSheetMaxWidth) {
        minOf(BottomSheetMaxWidth, windowWidth - BottomSheetWideMargin * 2)
    } else {
        windowWidth
    }
}

/**
 * 抽屉顶部让位（specs：Top margin 72dp；窗口宽 >640dp 时 56dp）。
 * 手机横屏（矮窗）改为状态栏 + 8dp：面板不顶到屏幕边，上圆角与拖拽条因此完整可见。
 *
 * 全屏模态抽屉（`fullScreen = true`，如 PIN 录入/验证）同样保留状态栏距离：
 * 面板不压到状态栏，上方留出状态栏 + 8dp，上圆角与拖拽条完整可见。
 *
 * 用法：`ModalBottomSheet(modifier = Modifier.padding(top = sheetTopGap()), ...)`，
 * 并配套 [sheetContentWindowInsets]。
 */
@Composable
fun sheetTopGap(
    metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current,
    fullScreen: Boolean = false
): Dp = when {
    metrics.isCompactHeight || fullScreen ->
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    LocalConfiguration.current.screenWidthDp.dp > BottomSheetMaxWidth -> BottomSheetWideMargin
    else -> BottomSheetTopMargin
}

/**
 * 底部抽屉的内容系统栏 inset：所有抽屉的顶边都已由 [sheetTopGap] 让开
 * （含状态栏与 8dp 呼吸），这里只保留底部导航条——否则内容会被顶部 inset 再压一次，
 * 顶端多出一块空白。
 */
@Composable
fun sheetContentWindowInsets(): WindowInsets =
    WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)

/**
 * 自适应模态外壳。
 *
 * @param metrics 形态度量；默认取根节点 provide 的 [LocalAppFormFactorMetrics]
 * @param sheetMaxWidthOverride 限宽覆盖（缺省按 specs 取 [bottomSheetSpecMaxWidth]）
 * @param sheetState 抽屉状态；缺省按内容高度起始、内容超高时贴顶（不先停在半高，
 *   原因见文件头注释）。
 * @param phoneHeightFraction 手机贴屏态占窗高的比例（0..1）；null = 按内容包裹。
 *   1f = 面板顶端停在系统栏之下，余下空间全归面板（全屏模态抽屉）。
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
    // 贴屏态（手机竖屏 / 横屏矮窗）才吃固定高度档；其余档按内容包裹。
    val docked = metrics.factor == AppFormFactor.Portrait || metrics.isCompactHeight
    val fixedHeightFraction =
        if (docked) phoneHeightFraction?.coerceIn(0f, 1f) else null
    val fullScreen = phoneHeightFraction != null
    val topGap = sheetTopGap(metrics, fullScreen = fullScreen)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier.padding(top = topGap),
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidthOverride ?: bottomSheetSpecMaxWidth(),
        shape = BottomSheetTopShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        contentWindowInsets = { sheetContentWindowInsets() }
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

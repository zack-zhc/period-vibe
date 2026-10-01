package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.AppSpacing
import kotlinx.coroutines.launch

// ============================================================================
// 自适应抽屉外壳（三形态统一入口）：平板 = iPad 式居中 form sheet（IosFormSheet）；
// 宽屏 = 限宽 600 居中在内容区（补偿 Rail）的 M3 底部抽屉；竖屏 = 通栏底部抽屉。
// 首页记录/相位、日历记录、历史编辑、设置验证 PIN、设置 PIN 抽屉此前各自手抄
// 同一套 if/else + Rail 补偿 + hide-then-callback 样板，统一收敛至此。
//（初始设置日期 sheet 竖屏为自绘弹簧抽屉手势族，不走本外壳，仅复用 IosFormSheet。）
//
// 职责边界：
// - 形态选择与几何（何时 form sheet / 限宽偏移 / contentStartInset）→ 本外壳
// - 面板内容与"确认后做什么"→ 调用方经 onDismissRequest / 内容槽助手提供
//
// 回调时序约定（与原 8 处行为一致）：确认类动作先播收起动画、播完（isClosed）
// 才回调真正状态变更；取消/外点请求直接走 onDismissRequest。提供
// [AdaptiveSheetContentScope.dismissAfterAnimation] 让内容槽拿到统一时序，
// 不必每个调用点再写 scope.launch { hide() }.invokeOnCompletion { ... }。
// ============================================================================

/**
 * 内容槽作用域：暴露与当前形态匹配的"收起动画后回调"助手，
 * 替代散落 8 处的 scope.launch { hide() }.invokeOnCompletion { ... } 样板。
 * 收起动画播完才触发 [after]（form sheet 校验 isClosed，被拖拽打断不误发）。
 */
@OptIn(ExperimentalMaterial3Api::class)
class AdaptiveSheetContentScope internal constructor(
    private val formState: IosFormSheetState?,
    private val sheetState: SheetState?,
    private val scope: kotlinx.coroutines.CoroutineScope
) {
    /** 播完收起动画再执行 [after]；被再次拖开打断时不执行（form sheet 语义） */
    fun dismissAfterAnimation(after: () -> Unit) {
        when {
            formState != null -> scope.launch {
                formState.hide()
            }.invokeOnCompletion {
                if (formState.isClosed) after()
            }
            sheetState != null -> scope.launch {
                sheetState.hide()
            }.invokeOnCompletion {
                if (!sheetState.isVisible) after()
            }
            else -> after()
        }
    }
}

/**
 * 自适应抽屉外壳。
 *
 * @param metrics 调用方机位度量（AppFormFactorMetrics：useCenteredFormSheet /
 *   bottomSheetMaxWidth / isWide 决定形态与几何）。盖满全窗的模态抽屉应按整窗
 *   Window Size Class 取档（各页 calculateWindowSizeClass），页面内容区度量不适用。
 * @param contentStartInset form sheet 居中区起点内缩（Rail 在场 = PeriodRailWidth）；
 *   缺省自动取 railContentStartInset()。无 Rail 的页面（设置子页/初始设置）传 0.dp
 * @param sheetMaxWidthOverride 限宽覆盖（缺省取 metrics.bottomSheetMaxWidth）
 * @param useBottomSheetDragHandle 竖屏底部抽屉是否带自绘拖拽条（记录抽屉族：
 *   36×5 灰胶囊 + 28dp 顶圆角；false = M3 默认拖拽条与面板形态）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    metrics: AppFormFactorMetrics,
    modifier: Modifier = Modifier,
    contentStartInset: Dp? = null,
    sheetMaxWidthOverride: Dp? = null,
    useBottomSheetDragHandle: Boolean = false,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable (AdaptiveSheetContentScope) -> Unit
) {
    if (metrics.useCenteredFormSheet) {
        val formState = rememberIosFormSheetState()
        val scope = rememberCoroutineScope()
        IosFormSheet(
            state = formState,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            // Rail 常驻后居中基准 = 内容区（Rail 之外），遮罩仍盖满全窗
            contentStartInset = contentStartInset ?: railContentStartInset()
        ) {
            content(AdaptiveSheetContentScope(formState, null, scope))
        }
    } else {
        val scope = rememberCoroutineScope()
        if (useBottomSheetDragHandle) {
            // 记录抽屉族：28dp 顶圆角 + 自绘拖拽条（36×5 灰胶囊，原 SheetDragHandle）。
            // 宽屏：限宽 600 居中在内容区（向内容区方向偏移 Rail 宽的一半）；
            // 不给 ModalBottomSheet 挂 fillMaxSize——modifier 作用于面板 Surface
            // 会把抽屉撑成整屏高（遮罩/圆角顶全不可见）
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                sheetState = sheetState,
                sheetMaxWidth = sheetMaxWidthOverride ?: metrics.bottomSheetMaxWidth,
                modifier = modifier.then(
                    if (metrics.isWide) Modifier.railSheetCenterOffset() else Modifier
                ),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp
                ),
                dragHandle = { AdaptiveSheetDragHandle() }
            ) {
                content(AdaptiveSheetContentScope(null, sheetState, scope))
            }
        } else {
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                sheetState = sheetState,
                sheetMaxWidth = sheetMaxWidthOverride ?: metrics.bottomSheetMaxWidth,
                modifier = modifier.then(
                    if (metrics.isWide) Modifier.railSheetCenterOffset() else Modifier
                ),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                content(AdaptiveSheetContentScope(null, sheetState, scope))
            }
        }
    }
}

// M3 拖拽条（原 HomeScreen.SheetDragHandle：36×5 半透明灰胶囊居中）
@Composable
private fun AdaptiveSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = AppSpacing.md, bottom = AppSpacing.sm)
            .width(36.dp)
            .height(5.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    )
}

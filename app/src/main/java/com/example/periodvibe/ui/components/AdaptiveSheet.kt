package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.AppSpacing
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding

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
            // 大屏 form sheet 同样吃页面采样源：面板玻璃材质（同 haze 配方）
            hazeState = LocalPageHazeState.current,
            // Rail 常驻后居中基准 = 内容区（Rail 之外），遮罩仍盖满全窗
            contentStartInset = contentStartInset ?: railContentStartInset()
        ) {
            content(AdaptiveSheetContentScope(formState, null, scope))
        }
    } else {
        val scope = rememberCoroutineScope()
        // 顶圆角（预览 .sheet）：两种面板材质的形状一致
        val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        // 有页面采样源 → 面板玻璃材质（容器透明 + 拖拽条移入内容，示例 BottomSheet.kt 同款）；
        // 无源 → 维持不透明面板与 M3 拖拽条
        val panelHazeState = LocalPageHazeState.current
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            sheetMaxWidth = sheetMaxWidthOverride ?: metrics.bottomSheetMaxWidth,
            modifier = modifier.then(
                if (metrics.isWide) Modifier.railSheetCenterOffset() else Modifier
            ),
            containerColor = if (panelHazeState != null) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            shape = sheetShape,
            // 系统栏 inset 的归属：容器态由 M3 施加（材质本来就铺满整条 Surface）；
            // 玻璃态材质画在面板自己身上、必须通到屏底，故容器不再施加 inset，
            // 改由面板消费底部安全区（导航栏/键盘）——见 AdaptiveSheetHazePanel
            contentWindowInsets = if (panelHazeState != null) {
                { WindowInsets(0, 0, 0, 0) }
            } else {
                { BottomSheetDefaults.modalWindowInsets }
            },
            // 记录抽屉族：28dp 顶圆角 + 自绘拖拽条（36×5 灰胶囊，原 SheetDragHandle）。
            // 宽屏：限宽 600 居中在内容区（向内容区方向偏移 Rail 宽的一半）；
            // 不给 ModalBottomSheet 挂 fillMaxSize——modifier 作用于面板 Surface
            // 会把抽屉撑成整屏高（遮罩/圆角顶全不可见）。
            // 玻璃面板下 M3 拖拽条会把 haze 材质从中间切开，故容器不带拖拽条、改由面板内容自带
            dragHandle = if (panelHazeState != null) {
                null
            } else if (useBottomSheetDragHandle) {
                { AdaptiveSheetDragHandle() }
            } else {
                { BottomSheetDefaults.DragHandle() }
            }
        ) {
            val body: @Composable () -> Unit = {
                content(AdaptiveSheetContentScope(null, sheetState, scope))
            }
            if (panelHazeState != null) {
                AdaptiveSheetHazePanel(
                    hazeState = panelHazeState,
                    shape = sheetShape,
                    customDragHandle = useBottomSheetDragHandle,
                    content = body
                )
            } else {
                body()
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 抽屉玻璃面板（示例 BottomSheet.kt 同款）：M3 容器透明后由面板自己画材质，
// 拖拽条作为面板内容置顶（容器层放拖拽条会把 haze 材质从中间切开）。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalHazeApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveSheetHazePanel(
    hazeState: HazeState,
    shape: RoundedCornerShape,
    customDragHandle: Boolean,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val style = remember(colors, shape) {
        GlassStyle.regular then GlassStyle {
            backgroundColor(colors.surface)
            tint(colors.surface.copy(alpha = 0.14f))
            shape(shape)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hazeGlass(input = HazeInput.Backdrop(hazeState), style = style)
            // 材质铺满整条抽屉（edge-to-edge 到屏底）；内容按底部安全区（导航栏 + 键盘）内缩，
            // 与容器态 M3 的 modalWindowInsets 观感一致（顶部 inset 对非满高抽屉不适用）
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        // 拖拽条：面板是普通 Column（起始对齐），两个分支都要显式居中——
        // 自绘胶囊是包裹宽度；M3 默认拖拽条同样是包裹宽度的 Surface（平台侧把它包在居中容器里）
        if (customDragHandle) {
            AdaptiveSheetDragHandle(Modifier.align(Alignment.CenterHorizontally))
        } else {
            BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
        }
        content()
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

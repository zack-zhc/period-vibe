package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.tween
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
import com.example.periodvibe.ui.components.rememberPressScale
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
        // 卡片形状：四角取**设备真实圆角**（同径档，两条弧与屏幕圆角平行），
        // 设备未上报时回落到 28dp。同心档（设备值 − 边距）会让卡角比设备圆角小一档，
        // 看上去"对不上"，故默认不用
        val cardRadius = floatingCardCornerRadius(inset = AdaptiveSheetMargin)
        val sheetShape = RoundedCornerShape(cardRadius)
        // 有页面采样源 → 面板玻璃材质；无源 → 面板不透明卡（同一套几何，两分支观感一致）
        val panelHazeState = LocalPageHazeState.current
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            sheetMaxWidth = sheetMaxWidthOverride ?: metrics.bottomSheetMaxWidth,
            modifier = modifier.then(
                if (metrics.isWide) Modifier.railSheetCenterOffset() else Modifier
            ),
            // 容器恒透明：材质与不透明底都由面板自己画，容器只负责锚定与拖拽手势，
            // 这样卡片四周才能露出遮罩（与屏幕边缘留边距）
            containerColor = Color.Transparent,
            shape = sheetShape,
            // 系统栏 inset 归面板消费（材质/卡片自己画），容器不再施加
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            // 拖拽条移入面板内容：容器层放拖拽条会把 haze 材质从中间切开
            dragHandle = null
        ) {
            AdaptiveSheetPanel(
                hazeState = panelHazeState,
                shape = sheetShape,
                customDragHandle = useBottomSheetDragHandle,
                content = { content(AdaptiveSheetContentScope(null, sheetState, scope)) }
            )
        }
    }
}

// 卡片到屏幕边缘的边距：左右与底部同一档（圆角据此与屏幕圆角对齐）
private val AdaptiveSheetMargin = 12.dp

/** 顶部动作圆钮：40dp 圈 + 20dp 图标（参考稿实测 40pt） */
private val HeaderButtonSize = 40.dp
private val HeaderButtonIconSize = 20.dp

// ----------------------------------------------------------------------------
// 抽屉面板（参考图 2 的浮起卡片）：四角取设备真实圆角（同径），
// 左右与底部各留 AdaptiveSheetMargin（三边等宽）。
// 材质由面板自己画——有页面采样源走玻璃（regular / clear 随设置），无源落回不透明卡面。
// 手势条 / 键盘安全区在卡片内部消费：卡片玻璃贴到距屏底 12dp，系统手势条浮在卡缘之上。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalHazeApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveSheetPanel(
    hazeState: HazeState?,
    shape: RoundedCornerShape,
    customDragHandle: Boolean,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // 基材随「设置 → 外观 · 玻璃效果」在 regular / clear 之间切换
    val glassBase = appGlassBase()
    val style = remember(colors, shape, glassBase) {
        glassBase then GlassStyle {
            backgroundColor(colors.surface)
            tint(colors.surface.copy(alpha = 0.14f))
            shape(shape)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 卡片边距：左右与底部同一档，卡片嵌进屏幕圆角里（下方两角据此与屏幕同心）
            .padding(start = AdaptiveSheetMargin, end = AdaptiveSheetMargin, bottom = AdaptiveSheetMargin)
            .then(
                if (hazeState != null) {
                    Modifier.hazeGlass(input = HazeInput.Backdrop(hazeState), style = style)
                } else {
                    Modifier.background(colors.surfaceContainerLowest, shape)
                }
            )
            // 圆角收边：面板子项（拖拽条 / 内容）同样被裁在卡片形状内
            .clip(shape)
            // 手势条（键盘同）安全区在**卡片内部**消费：玻璃边贴到距屏底 12dp，
            // 系统手势条浮在卡片下缘之上（iOS inset sheet 同款）——内容仍让开，
            // 但卡片的下缘与左右边距等宽，下方两角才真的与屏幕圆角同心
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

// ----------------------------------------------------------------------------
// 抽屉顶部动作行（参考图 1）：左 ✕ 圆钮（取消）+ 居中标题 + 右 ✓ 圆钮（确认）。
// 两枚圆钮 40dp（参考稿实测 40pt，导航玻璃圆钮同配方）：**玻璃材质**，随
// 「设置 → 外观 · 玻璃效果」在 regular / clear 间切换；✕ = 中性灰玻璃 + 主题墨字、
// ✓ = systemBlue 蓝玻璃 + 白字。
// 注：把操作从底部挪到顶部后，标题行成为固定头，内容在下方独立滚动。
// ----------------------------------------------------------------------------
@Composable
fun SheetActionHeader(
    title: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    cancelContentDescription: String,
    confirmContentDescription: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SheetHeaderCircleButton(
            icon = Icons.Rounded.Close,
            contentDescription = cancelContentDescription,
            wash = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
            onClick = onCancel
        )
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 17.sp,
                letterSpacing = (-0.17).sp
            ),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        SheetHeaderCircleButton(
            icon = Icons.Rounded.Check,
            contentDescription = confirmContentDescription,
            // 蓝玻璃：留 12% 让背后内容透上来，读作液态玻璃而不是实心按钮
            wash = MaterialTheme.colorScheme.secondary.copy(alpha = 0.88f),
            contentColor = Color.White,
            onClick = onConfirm
        )
    }
}

@Composable
private fun SheetHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    wash: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    // 玻璃圆钮（导航返回钮同配方）：材质随「设置 → 外观 · 玻璃效果」在 regular / clear 切换；
    // 底色 wash 画在材质之下——✕ = 中性灰玻璃、✓ = systemBlue 蓝玻璃
    val hazeState = LocalPageHazeState.current
    if (hazeState != null) {
        NavBarGlassButton(
            icon = icon,
            contentDescription = contentDescription,
            hazeState = hazeState,
            onClick = onClick,
            iconSize = HeaderButtonIconSize,
            size = HeaderButtonSize,
            wash = wash,
            iconTint = contentColor
        )
    } else {
        // 兜底（拿不到页面采样源）：实底圆钮，几何与图标一致
        val interaction = remember { MutableInteractionSource() }
        val scale = rememberPressScale(interaction, 0.97f, true, tween(100))
        Box(
            modifier = Modifier
                .size(HeaderButtonSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(50))
                .background(wash)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(HeaderButtonIconSize)
            )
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

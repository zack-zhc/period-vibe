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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.isDarkTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.semantics.Role

// ============================================================================
// 自适应抽屉外壳（三形态统一入口）：平板 = iPad 式居中 form sheet（IosFormSheet）；
// 宽屏 = 限宽 600 居中的 M3 底部抽屉（手机横屏档沉到屏底）；竖屏 = 通栏底部抽屉。
// 首页记录/相位、日历记录、历史编辑、设置验证 PIN、设置 PIN 抽屉此前各自手抄
// 同一套 if/else + hide-then-callback 样板，统一收敛至此。
//（初始设置日期 sheet 竖屏为自绘弹簧抽屉手势族，不走本外壳，仅复用 IosFormSheet。）
//
// 职责边界：
// - 形态选择与几何（何时 form sheet / 是否限宽 / 是否沉底）→ 本外壳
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
 * 竖屏底部抽屉顶部拖拽条的档位。
 * 两档都不影响手势：M3 面板**整面可拖**，拖拽条只是"可拖"的视觉提示。
 */
enum class SheetDragHandleStyle {
    /** Figma 稿手柄：60×4 中性灰胶囊、条上 6dp 贴卡顶（自绘头抽屉用它） */
    Design,

    /** M3 默认拖拽条（32×4，自带上下 22dp 留白）——设置/验证 PIN 这类 M3 形态抽屉沿用 */
    Material
}

/**
 * 自适应抽屉外壳。
 *
 * @param metrics 调用方机位度量（AppFormFactorMetrics：useCenteredFormSheet /
 *   bottomSheetMaxWidth / isWide 决定形态与几何）。盖满全窗的模态抽屉应按整窗
 *   Window Size Class 取档（各页 calculateWindowSizeClass），页面内容区度量不适用。
 * @param sheetMaxWidthOverride 限宽覆盖（缺省取 metrics.bottomSheetMaxWidth）
 * @param dragHandleStyle 竖屏底部抽屉顶部的拖拽条档位（见 [SheetDragHandleStyle]）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    metrics: AppFormFactorMetrics,
    modifier: Modifier = Modifier,
    sheetMaxWidthOverride: Dp? = null,
    dragHandleStyle: SheetDragHandleStyle = SheetDragHandleStyle.Material,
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
        ) {
            content(AdaptiveSheetContentScope(formState, null, scope))
        }
    } else {
        val scope = rememberCoroutineScope()
        // 手机横屏（WideCompact）：抽屉**沉浸到屏底**——去掉下缘两个圆角、底部不再留边距，
        // 卡片玻璃一直画到屏幕最下沿，系统手势条浮在卡缘之上（edge-to-edge）。
        // 竖屏仍保持"浮起卡片"（四角同径 + 三边 6dp 边距），与 iOS inset sheet 同款。
        val dockedBottom = metrics.isCompactHeight
        // 卡片形状：四角取**设备真实圆角**（同径档，两条弧与屏幕圆角平行），
        // 设备未上报时回落到 28dp。同心档（设备值 − 边距）会让卡角比设备圆角小一档，
        // 看上去"对不上"，故默认不用
        val cardRadius = floatingCardCornerRadius(inset = AdaptiveSheetMargin)
        val sheetShape = if (dockedBottom) {
            // 只有上方两角：下缘贴屏底，左下 / 右下不再是圆角
            RoundedCornerShape(topStart = cardRadius, topEnd = cardRadius)
        } else {
            RoundedCornerShape(cardRadius)
        }
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            sheetMaxWidth = sheetMaxWidthOverride ?: metrics.bottomSheetMaxWidth,
            modifier = modifier.then(
                Modifier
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
                shape = sheetShape,
                handleStyle = dragHandleStyle,
                dockedBottom = dockedBottom,
                content = { content(AdaptiveSheetContentScope(null, sheetState, scope)) }
            )
        }
    }
}

// 卡片到屏幕边缘的边距：左右与底部同一档（圆角据此与屏幕圆角对齐）。
// 6dp = 原 12dp 的一半：卡片几乎贴满屏，只留一条细缝露出遮罩
private val AdaptiveSheetMargin = 6.dp

/**
 * 顶部动作圆钮：**44dp 圈 + 图标 28dp 盒**。
 *
 * 按 sheet 稿（Figma iOS and iPadOS 27 Community 的 sheet 组件）实测复核：
 * 帧宽 882px，用同帧标题墨高 30px 反推比例尺（17pt 字号 → 墨高 12.8pt）得 2.352 px/pt，
 * 于是 圆钮 **43.4pt ≈ 44**（本档不变 ✓）、✕ 字形实画 **16.2pt**（笔画宽 3pt）、
 * 标题 17pt、拖拽条 57.4×3.8pt（本档 60×4 同档 ✓）。
 *
 * 图标为什么要 28dp 而不是 16-18：Material 字形只画盒的 ≈0.55（✕ 在 18dp 盒里实测
 * 9.8dp），要落到稿的 16pt 就得 28dp 盒（实画 ≈15-16dp）——与工具栏图标同一口径
 * （见 FrostedTopBar 的 NavGlassActionIconSize）。
 */
private val HeaderButtonSize = 44.dp
private val HeaderButtonIconSize = 28.dp
private val HeaderCloseIconSize = 28.dp

/**
 * 拖拽条（Figma 稿）：60×4 中性灰胶囊，条上 6dp 贴卡顶。
 * 颜色用半透灰而不是写死 #CCCCCC——落在卡面玻璃上 ≈ #CCCCCC（设计稿值），
 * 深色档也读得出来（比卡面亮一档）。
 */
private val DragHandleWidth = 60.dp
private val DragHandleHeight = 4.dp
private val DragHandleTop = 6.dp
private val DragHandleColor = Color(0x59787880) // rgba(120,120,128,0.35) ≈ #CCCCCC 落在卡面上

// 动作圆钮的配色/投影全部由 [GlassButton] 的 Plain / Filled 档给出（见 GlassButton.kt）：
// ✕ = Plain（浅玻璃片 + 浅灰环 + 柔影）、✓ = Filled（饱和主色）。

// ----------------------------------------------------------------------------
// 抽屉面板（参考图 2 的浮起卡片）：四角取设备真实圆角（同径），
// 左右与底部各留 AdaptiveSheetMargin（三边等宽）。
// 材质由面板自己画——有页面采样源走玻璃（regular / clear 随设置），无源落回不透明卡面。
// 手势条 / 键盘安全区在卡片内部消费：卡片玻璃贴到距屏底 6dp，系统手势条浮在卡缘之上。
// ----------------------------------------------------------------------------
@OptIn(ExperimentalHazeApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveSheetPanel(
    shape: RoundedCornerShape,
    handleStyle: SheetDragHandleStyle,
    /** 手机横屏：下缘贴屏底（不留底部边距，玻璃画到屏幕最下沿） */
    dockedBottom: Boolean,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // 面板的玻璃要采样**页面**，而下面会把 LocalPageHazeState 换成面板源（供面板内的玻璃控件
    // 采样面板自己），所以页面源先在这里取出来
    val pageHazeState = LocalPageHazeState.current
    // 面板材质 = **haze 官方 sample（BottomSheet 样例）的配方**：
    //   HazeInput.Backdrop + appGlassBase() { backgroundColor + tint + shape }（基材随设置：普通/通透）
    // 抽屉是独立窗口，普通 Sources 采不到窗口之外的内容，只有 Backdrop（原生 backdrop /
    // Android 12+ 窗口级 blur-behind，已在 Application 里打开）能取到它背后的页面；
    // pageHazeState 作为同窗口回退。实机验证：面板在圆环粉色弧线那一带读 (245,237,242)、
    // 在平色页面那一带读 (248,247,251)——确实在跟随背后内容，只是被材质提亮压淡。
    //
    // 深色档 tint 换成白色 10%：sample 的 `tint = surface@14%` 在深色档是"黑上加黑"，
    // 压在纯黑页面上整块面板会消失（实测栏内只剩 (10,10,10)）；白色 10% 落在 ≈26，
    // 与 iOS 深色档抽屉同档。
    val isDark = isDarkTheme()
    val base = appGlassBase()

    val sheetGlassStyle = remember(base, colors.surface, shape, isDark) {
        base.then {
            backgroundColor(colors.surface)
            tint(
                if (isDark) {
                    Color.White.copy(alpha = 0.10f)
                } else {
                    colors.surface.copy(alpha = 0.14f)
                }
            )
            shape(shape)
        }
    }
    // 面板内控件的采样源 = **面板自己**：玻璃叠玻璃时，内层玻璃片要采样它真正的背后（面板面），
    // 而不是面板背后的页面——否则半透明按钮会把页面文字透上来，读成"在卡片上挖了个洞"。
    // （haze 的 HazeSourceSelection.Behind：取"最近祖先源"，所以这里把面板登记成源即可）
    val panelSourceState = remember { HazeState() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 卡片边距：竖屏三边同档（卡片嵌进屏幕圆角里，下方两角据此与屏幕同心）；
            // 手机横屏底部不留（沉浸到屏底，左右仍留一档细缝露出遮罩）
            .padding(
                start = AdaptiveSheetMargin,
                end = AdaptiveSheetMargin,
                bottom = if (dockedBottom) 0.dp else AdaptiveSheetMargin
            )
            // 面板表面：材质自带形状与收边（折射 / 镜面 / 边影都由材质算），
            // 不再叠不透明容器色 + 手绘内缘亮线
            .hazeGlass(
                input = HazeInput.Backdrop(pageHazeState),
                style = sheetGlassStyle
            )
            // 圆角收边：面板子项（拖拽条 / 内容）同样被裁在卡片形状内
            .clip(shape)
            // 面板登记为源：内部玻璃控件（tab 芯片 / 动作圆钮 / CTA）采样面板而不是页面
            .hazeSource(panelSourceState)
            // 手势条（键盘同）安全区在**卡片内部**消费：玻璃边贴到距屏底 6dp，
            // 系统手势条浮在卡片下缘之上（iOS inset sheet 同款）——内容仍让开，
            // 但卡片的下缘与左右边距等宽，下方两角才真的与屏幕圆角同心
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    ) {
        // 拖拽条：面板是普通 Column（起始对齐），两个分支都要显式居中——
        // 自绘胶囊是包裹宽度；M3 默认拖拽条同样是包裹宽度的 Surface（平台侧把它包在居中容器里）
        when (handleStyle) {
            SheetDragHandleStyle.Design ->
                AdaptiveSheetDragHandle(Modifier.align(Alignment.CenterHorizontally))

            SheetDragHandleStyle.Material ->
                BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
        }
        CompositionLocalProvider(LocalPageHazeState provides panelSourceState) { content() }
    }
}

// ----------------------------------------------------------------------------
// 抽屉顶部动作行（参考图 1）：左 ✕ 圆钮（取消）+ 居中标题 + 右 ✓ 圆钮（确认）。
// 两枚圆钮 44dp（Figma 稿实测 44pt）：**haze 玻璃片**，材质随「设置 → 外观 · 玻璃效果」
// 在 regular / clear 间切换；✕ = 白玻璃片 + 主题墨字、✓ = 饱和 systemBlue + 白字，
// 都靠一层柔和投影 + 一道极浅暗边读出浮起（见 [CloseButtonWashLight]）。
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
        // ✕ = Plain 中性档（浅玻璃片 + 浅灰环 + 柔影），44dp 圆钮
        GlassIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = cancelContentDescription,
            variant = GlassButtonVariant.Plain,
            tone = GlassButtonTone.Neutral,
            onClick = onCancel,
            diameter = HeaderButtonSize,
            iconSize = HeaderCloseIconSize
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
        // ✓ = Filled 主色档（饱和 systemBlue + 白勾）
        GlassIconButton(
            icon = Icons.Rounded.Check,
            contentDescription = confirmContentDescription,
            variant = GlassButtonVariant.Filled,
            tone = GlassButtonTone.Accent,
            onClick = onConfirm,
            diameter = HeaderButtonSize,
            iconSize = HeaderButtonIconSize
        )
    }
}

/**
 * 抽屉左上角的玻璃关闭圆钮（动作行 ✕ 同款）——只读类抽屉（相位详情等）
 * 没有确认动作，只挂它一枚；就是 [GlassIconButton] 的 Plain 中性档。
 */
@Composable
fun SheetGlassCloseButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    GlassIconButton(
        icon = Icons.Rounded.Close,
        contentDescription = contentDescription,
        variant = GlassButtonVariant.Plain,
        tone = GlassButtonTone.Neutral,
        onClick = onClick,
        modifier = modifier,
        diameter = HeaderButtonSize,
        iconSize = HeaderCloseIconSize
    )
}

// M3 拖拽条（原 HomeScreen.SheetDragHandle）：Figma 稿 60×4 中性灰胶囊居中
@Composable
private fun AdaptiveSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = DragHandleTop)
            .width(DragHandleWidth)
            .height(DragHandleHeight)
            .clip(RoundedCornerShape(50))
            .background(DragHandleColor)
    )
}

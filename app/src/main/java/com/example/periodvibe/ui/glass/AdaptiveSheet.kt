package com.example.periodvibe.ui.glass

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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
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
import com.example.periodvibe.ui.glass.appGlassBase
import com.example.periodvibe.ui.glass.LocalPageHazeState

// ============================================================================
// 自适应抽屉外壳（三形态统一入口）：平板 = iPad 式居中 form sheet（IosFormSheet）；
// 宽屏 = 限宽 600 居中的 M3 底部抽屉（浮起卡片，三边留边距 + 四角圆角）；
// 手机（竖屏 / 横屏）= **贴屏抽屉**：通栏贴住屏幕左右、下缘不留圆角，玻璃画到屏幕最下沿。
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
    /**
     * 形态度量：默认取根节点 provide 的 [LocalAppFormFactorMetrics]，
     * 于是新页面直接 `AdaptiveSheet(onDismissRequest = ...) { ... }` 就能按当前窗口摆对；
     * 需要"这一张抽屉用别的档位"时再显式传。
     */
    metrics: AppFormFactorMetrics = LocalAppFormFactorMetrics.current,
    modifier: Modifier = Modifier,
    sheetMaxWidthOverride: Dp? = null,
    dragHandleStyle: SheetDragHandleStyle = SheetDragHandleStyle.Material,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    /**
     * 手机贴屏态（竖屏 / 横屏矮窗）下抽屉占整窗高度的比例（0..1）；null = 按内容包裹。
     *
     * 记录这类"固定几节 + 多行芯片"的抽屉，按内容包裹会随屏幕宽度在 45%~55% 之间跳，
     * 同一个抽屉在窄机上挤成一条、在宽机上又偏矮；给一个固定档（iOS 的 large detent 口径）
     * 高度就稳定了，多出来的高度由内容区的滚动列吃掉（内容仍顶部对齐）。
     * 宽屏（600–839dp 的浮起卡片）与平板居中 form sheet 仍是包裹档，不适用。
     *
     * 横屏同样取这一档：横屏时内容本来就比窗高，包裹态会让抽屉一路顶到屏幕最上沿、
     * 玻璃糊进状态栏；固定档把顶边停在状态栏下沿（见 [AdaptiveSheetPanel] 的
     * belowTopSafeArea），横竖屏的"顶端留白"因此是同一档。
     *
     * **1f = 占满顶部安全区以下的全部纵向空间**（不是"盖满整屏"）：面板顶端停在状态栏
     * （挖孔）下沿，玻璃不画进状态栏区域。
     */
    phoneHeightFraction: Float? = null,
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
        // **贴屏态**（手机竖屏 / 手机横屏）：抽屉完全贴住屏幕——左右不留边距、
        // 下缘不留圆角、玻璃一直画到屏幕最下沿；系统手势条在面板内部消费（edge-to-edge）。
        // 横屏本来就是这个形态（沉浸到屏底），竖屏这次统一过来：手机上再没有"浮起小卡片"
        // 那一档——整宽贴边才是 iOS 底部 sheet 在手机上的样子。
        // 宽屏（600–839dp，限宽 600 居中）与平板（居中 form sheet）仍是浮起卡片：
        // 它们不占满屏宽，留边距 + 四角圆角才读得出"浮起的一张"。
        val docked = metrics.factor == AppFormFactor.Portrait || metrics.isCompactHeight
        // 卡片形状：四角取**设备真实圆角**（同径档，两条弧与屏幕圆角平行），
        // 设备未上报时回落到 28dp。同心档（设备值 − 边距）会让卡角比设备圆角小一档，
        // 看上去"对不上"，故默认不用
        val cardRadius = floatingCardCornerRadius(
            inset = if (docked) 0.dp else AdaptiveSheetMargin
        )
        val sheetShape = if (docked) {
            // 只有上方两角：下缘贴屏底，左下 / 右下不再是圆角
            RoundedCornerShape(topStart = cardRadius, topEnd = cardRadius)
        } else {
            RoundedCornerShape(cardRadius)
        }
        // 固定高度只在**贴屏态**生效（手机竖屏、手机横屏矮窗）；宽屏浮起卡片 / 平板 form sheet
        // 仍按内容包裹
        val fixedHeightFraction =
            if (docked) phoneHeightFraction else null
        // 1f 档 = 占满**顶部安全区以下**的全部纵向空间：面板顶端停在状态栏（挖孔）下沿，
        // 玻璃不画进状态栏区域，其余高度全归面板。不额外让 App 顶栏行——顶栏由遮罩压暗，
        // 抽屉从安全区之下直接铺开。
        // 判定看**实际生效**的档位：宽屏/平板把它降成 null，不能跟着加留白
        val belowTopSafeArea = fixedHeightFraction != null && fixedHeightFraction >= 1f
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
                docked = docked,
                heightFraction = fixedHeightFraction,
                belowTopSafeArea = belowTopSafeArea,
                content = { content(AdaptiveSheetContentScope(null, sheetState, scope)) }
            )
        }
    }
}

// 浮起档（宽屏限宽 / 平板 form sheet）卡片到屏幕边缘的边距：左右与底部同一档
// （圆角据此与屏幕圆角对齐）。贴屏态（手机）不用这个值——三边都是 0。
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
    /** 贴屏态（手机竖屏 / 横屏）：左右与底边都不留边距，玻璃画到屏幕边缘 */
    docked: Boolean,
    /** 非空则面板高度锁到整窗的这个比例（竖屏固定档，见 AdaptiveSheet 的同名参数） */
    heightFraction: Float? = null,
    /**
     * 顶部安全区之下档（[heightFraction] ≥ 1）：面板玻璃的顶端停在顶部安全区下沿——
     * `safeDrawing` 的 top inset（状态栏 / 挖孔）用作面板内边距，玻璃不画进状态栏区域，
     * 其余纵向空间全部归面板。矮档（0.62 这类）够不到屏顶，传 false 不追加。
     */
    belowTopSafeArea: Boolean = false,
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
    // 面板内控件的采样源 = **面板面**：玻璃叠玻璃时，内层玻璃片要采它真正的背后（面板面），
    // 而不是面板背后的页面——否则半透明按钮会把页面文字透上来，读成"在卡片上挖了个洞"。
    // 面板这一层（zIndex 0）是内层件的**祖先源**，Haze 2 的 Behind 选择会把它排除，
    // 故下面另铺一版同色平涂当面板面（zIndex = -1）：内层件取"比面板更靠后的源"拿到的
    // 就是它，玻璃按钮因此不必再垫不透明的 wash 实底。
    val panelSourceState = remember { HazeState() }

    // 抽屉是**独立的 Dialog 窗口**：MainActivity 里关掉的 `isNavigationBarContrastEnforced`
    // 只作用于 Activity 窗口，传不到这儿。不关的话，导航栏色为透明时系统会在手势条那一带
    // 垫一层半透明白的对比度遮罩、且**画在窗口内容之上**——面板玻璃明明画到了屏幕最下沿，
    // 实机却读成"玻璃没盖到底、最底下一条白"。这里给本窗口补上同一行（属性 API 29+，
    // minSdk 31 无需版本判断；Android 15+ 强制 edge-to-edge、该属性被系统忽略，设了也无害）。
    // 取窗口的方式与 IosAlert / IosFormSheet 一致：LocalView 指向 dialog 内部的
    // AndroidComposeView，其 parent 才是实现 DialogWindowProvider 的那个 AbstractComposeView。
    val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        dialogWindow?.isNavigationBarContrastEnforced = false
        // 只关对比度遮罩不够：窗口自己的 navigationBarColor 若为不透明（Dialog 主题默认），
        // 系统同样会把它画在窗口内容之上、盖住贴到屏底的玻璃——Activity 的 enableEdgeToEdge()
        // 只透掉了 Activity 窗口，Dialog 窗口这里要一并透掉。
        // API 35+ 该属性弃用且被系统忽略（强制 edge-to-edge），设了无害
        @Suppress("DEPRECATION")
        dialogWindow?.navigationBarColor = android.graphics.Color.TRANSPARENT
    }

    // 顶部安全区留白：只取 safeDrawing 的 top inset（状态栏 / 挖孔高度），
    // 面板从安全区下沿开始，玻璃不再盖住状态栏。本面板画在 edge-to-edge 的 Dialog 窗里，
    // y = 0 就是屏幕顶边，故直接按整窗坐标量
    val topReserve = if (belowTopSafeArea) {
        with(LocalDensity.current) { WindowInsets.safeDrawing.getTop(this).toDp() }
    } else {
        0.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (heightFraction != null) {
                    Modifier.fillMaxHeight(heightFraction.coerceIn(0f, 1f))
                } else {
                    Modifier
                }
            )
            // 边距：贴屏态三边都不留（卡片就是屏幕的一段，左右贴边、下缘贴底）；
            // 浮起档（宽屏限宽 / 平板 form sheet）三边各留 AdaptiveSheetMargin，
            // 卡片嵌进屏幕圆角里，下方两角据此与屏幕同心。
            // 安全区之下档再在**上边**留出顶部安全区（状态栏 / 挖孔）：面板仍占满整窗高度的 1f，
            // 但玻璃（以及它的两个上圆角）从安全区下沿才开始，而不是连状态栏一起糊掉
            .padding(
                start = if (docked) 0.dp else AdaptiveSheetMargin,
                end = if (docked) 0.dp else AdaptiveSheetMargin,
                top = if (belowTopSafeArea) topReserve else 0.dp,
                bottom = if (docked) 0.dp else AdaptiveSheetMargin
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
    ) {
        // 面板面兜底层（zIndex = -1）：面板内的玻璃件唯一的采样对象（见上）。
        // 不参与定尺（matchParentSize），只按卡片形状平涂面板底色。
        // **铺满整卡（含底部手势条安全区）**：安全区让位放在内容 Column 上
        // （见下）——之前挂在面板 Box 上会把这层 matchParentSize 的面板面一并缩进
        // 安全区，底部手势带只剩玻璃压着被遮罩压暗的页面，读成"sheet 底部一条异色带"
        Box(
            modifier = Modifier
                .matchParentSize()
                .hazeSource(panelSourceState, zIndex = -1f)
                .background(colors.surface, shape)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // 手势条（键盘同）安全区在**内容**上消费：内容让开系统手势条，
                // 面板面与玻璃照旧画到屏幕最下沿（"内容不压手势条、玻璃不被切断"）。
                // 顶部不用再让状态栏：安全区留白已在面板 Box 的 padding 里
                // 消费掉（见 topReserve），那里让的是"整块玻璃 + 内容"
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
        ) {
            // 拖拽条：两个分支都要显式居中——自绘胶囊是包裹宽度；
            // M3 默认拖拽条同样是包裹宽度的 Surface（平台侧把它包在居中容器里）。
            // 安全区之下档同样要画：卡顶（两个上圆角）现在露在状态栏下沿，拖拽条正是
            // "这张卡可以往下拖走"的提示；只有面板贴到屏顶的全屏页才该省掉它
            when (handleStyle) {
                SheetDragHandleStyle.Design ->
                    AdaptiveSheetDragHandle(Modifier.align(Alignment.CenterHorizontally))

                SheetDragHandleStyle.Material ->
                    BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
            }
            CompositionLocalProvider(LocalPageHazeState provides panelSourceState) { content() }
        }
    }
}

// ----------------------------------------------------------------------------
// 抽屉头部（**所有**抽屉共用的那一行）：左 ✕ 圆钮 + 居中标题 +（可选）右 ✓ 圆钮，
// 标题下可挂一行只读副标题。
//
// 以前两处各写一份——记录抽屉用 SheetActionHeader（✕ + 标题 + ✓），相位详情抽屉
// 自己拼 Row（✕ + 标题 + 占位 Spacer）——两边的圆钮大小、标题两侧间距、副标题间距
// 都不一致，同一副抽屉头换个页面就换个手感。现在只有这一个入口：
// 有没有 ✓ 只由 onConfirm 决定，右侧空位用同宽 Spacer 顶住，标题恒居中。
//
// 两枚圆钮 44dp（Figma 稿实测 44pt）：**haze 玻璃片**，材质随「设置 → 外观 · 玻璃效果」
// 在 regular / clear 间切换；✕ = 白玻璃片 + 主题墨字、✓ = 饱和 systemBlue + 白字。
// ----------------------------------------------------------------------------

/** 抽屉内容的水平内边距（22dp，Figma `.sheet` 稿）：头、副标题、正文共用同一档 */
val SheetContentPadding = 22.dp

/**
 * 卡沿 → 圆钮上沿的留白。
 *
 * 稿里是"拖拽条 6pt + 条高 3.8pt + 5.1pt ≈ 15pt"，按 15pt 做出来两枚 44dp 圆钮
 * 几乎贴着拖拽条（实机看"挤在卡顶"）；这里放到 10dp 给圆钮自己的投影留出呼吸。
 */
private val SheetHeaderTopGap = 10.dp

/** 标题与两侧圆钮的最小间距：8dp 时 17sp 标题会被两枚 44dp 圆钮夹住 */
private val SheetHeaderTitleGap = 16.dp

/** 副标题（日期 / 一句说明）与动作行的间距 */
private val SheetHeaderSubtitleGap = 8.dp

/**
 * 抽屉头部：左 ✕（[onClose]）+ 居中标题 +（[onConfirm] 非空时）右 ✓ + 可选副标题。
 *
 * @param subtitle 标题下的只读副标题（记录抽屉的日期、相位抽屉的一句话说明）
 * @param titleColor 标题色（相位详情按相位色走）
 * @param titleStyle 标题字级（记录抽屉 17sp SemiBold、相位详情 20sp Bold）
 */
@Composable
fun SheetHeader(
    title: String,
    closeContentDescription: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    confirmContentDescription: String? = null,
    onConfirm: (() -> Unit)? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(
        fontSize = 17.sp,
        letterSpacing = (-0.17).sp
    ),
    titleWeight: FontWeight = FontWeight.SemiBold
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SheetContentPadding)
    ) {
        Spacer(modifier = Modifier.height(SheetHeaderTopGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ✕ = Plain 中性档（浅玻璃片 + 浅灰环），44dp 圆钮
            SheetGlassCloseButton(
                onClick = onClose,
                contentDescription = closeContentDescription
            )
            Text(
                text = title,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = SheetHeaderTitleGap),
                style = titleStyle,
                fontWeight = titleWeight,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            if (onConfirm != null) {
                // ✓ = Filled 主色档（饱和 systemBlue + 白勾）
                GlassIconButton(
                    icon = Icons.Rounded.Check,
                    contentDescription = confirmContentDescription.orEmpty(),
                    variant = GlassButtonVariant.Filled,
                    tone = GlassButtonTone.Accent,
                    onClick = onConfirm,
                    diameter = HeaderButtonSize,
                    iconSize = HeaderButtonIconSize
                )
            } else {
                // 只读抽屉：右侧留出与 ✕ 等宽的空位，标题才是真的居中
                Spacer(modifier = Modifier.size(HeaderButtonSize))
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = SheetHeaderSubtitleGap),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 抽屉左上角的玻璃关闭圆钮（[SheetHeader] 里那枚 ✕）——自带头部布局的抽屉
 * （PIN 录入、设置子页等）只挂这一枚关闭动作时用它：规格与 SheetHeader 内的 ✕ 完全一致，
 * 不要再自己拼 `GlassIconButton`（直径 / 图标盒 / 材质档三处都要对）。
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

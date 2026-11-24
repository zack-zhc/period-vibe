package com.example.periodvibe.ui.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath
import kotlin.math.min

// ============================================================================
// 全站卡片样式 token：卡面圆角与形状只有这一处定义，各页度量只挑档位、不再各自写数值。
//
// 圆角与形状照 FlClash 的首页卡片（lib/views/dashboard/style.dart 的 DashboardCorner
// 与 lib/ui/card.dart 的 DashboardCard）：
// - **值**：手机 34 / 桌面 32（DashboardCorner.mobileCard / desktopCard，按窗宽 640 分档）；
// - **形**：超椭圆（连续圆角），不是圆弧圆角 —— FlClash 的仓库规则里这是硬性的
//   （`.agents/rules.md` 的 Corner Radius：全站圆角一律走 `AppShape` → Flutter 的
//   `RoundedSuperellipseBorder`，连 pill 都不例外，并有 lint 测试把关）。
// ============================================================================

/**
 * 超椭圆（连续圆角）矩形：边到角的过渡是**曲率连续**的，而不是圆弧圆角那种在切点处
 * 曲率突变的接法——角读作"更软"，直线段到角之间看不出接缝（iOS/SwiftUI 的 `.continuous`
 * 圆角、macOS 窗口角都是这一支）。
 *
 * 实现用 Android 官方的 M3 Expressive 形状库 `androidx.graphics.shapes`（FlClash 那个
 * Flutter 端包 `material_new_shapes` 正是它的移植版），两边的几何对得上：**角的中间都是
 * 半径 = [corner] 的圆弧、弧心都落在角的 (corner, corner) 处**，所以角的最中间那段两边
 * 一模一样，差别只在两侧的过渡曲线取多远（[smoothing]）。
 *
 * @param corner 圆角值（即角中间那段圆弧的半径）。超过短边一半时按短边一半夹住——
 *   库里自己也会夹，但那样会走"圆弧半径按比例缩水"的降级路径，先夹住更可预期。
 * @param smoothing 过渡曲线的长度档：0 = 只有圆弧（等于普通圆角），1 = 中间不留圆弧、
 *   完全由两侧过渡曲线构成。取值见 [ContinuousCornerSmoothing]。
 */
class SuperellipseShape(
    private val corner: Dp,
    private val smoothing: Float = ContinuousCornerSmoothing
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Rectangle(size.toRect())
        val radius = min(with(density) { corner.toPx() }, size.minDimension / 2f)
        if (radius <= 0f) return Outline.Rectangle(size.toRect())
        val polygon = RoundedPolygon.rectangle(
            width = size.width,
            height = size.height,
            rounding = CornerRounding(radius, smoothing),
            centerX = size.width / 2f,
            centerY = size.height / 2f
        )
        return Outline.Generic(polygon.toPath().asComposePath())
    }

    // 同一枚形状要能与自己相等：Surface / Card / clip 的缓存都按键值比形状，
    // 少了这两个方法，等值的两枚形状会被当成两个不同的键而多算一遍路径
    override fun equals(other: Any?): Boolean =
        other is SuperellipseShape && other.corner == corner && other.smoothing == smoothing

    override fun hashCode(): Int = 31 * corner.hashCode() + smoothing.hashCode()
}

/**
 * 平滑档 = 0.5286，来自苹果连续圆角的"切割量"：库里的切割量 = (1 + smoothing) × 半径，
 * 苹果那支的切割量是 **1.5286 × 半径**（直线段到角的过渡在离角 1.5286r 处开始、且与直线相切），
 * 故 (1 + 0.5286) 正是苹果的比值。整条曲线因此 = 苹果连续圆角。
 */
private const val ContinuousCornerSmoothing = 0.5286f

/** 卡片圆角（FlClash `DashboardCorner.mobileCard`） */
val CardCorner: Dp = 34.dp

/** 卡片圆角（FlClash `DashboardCorner.desktopCard`；手机横屏与平板走这一档） */
val CardCornerWide: Dp = 32.dp

/** 手机档卡片形状 */
val CardShape: Shape = SuperellipseShape(CardCorner)

/** 宽屏档卡片形状 */
val CardShapeWide: Shape = SuperellipseShape(CardCornerWide)

/**
 * **行式列表卡**（设置/初始设置的分组卡）圆角：24，FlClash 的 `AppCorner.xl`。
 *
 * FlClash 的圆角是分族的（lib/ui/shape.dart 的 AppCorner + lib/views/dashboard/style.dart）：
 * 首页 hero 大卡 34/32（DashboardCorner），**列表卡一律 24**（lib/ui/list_selected.dart 的
 * DecorationListItem：首末行上下角 `AppCorner.xl`，不分机位）。它的行内容 padding 16 配
 * 24 圆角，首行图标到卡边净空 ≈ 13dp；此前本应用把 hero 的 34 套到列表卡上，同样 16
 * 的 padding 净空只剩 ≈ 6dp（34 的圆弧段吃得深），列表读着发挤。行 padding 已按 FlClash
 * 取齐（16/10/56，见 SettingsMetrics），圆角也回到 FlClash 原值后两族各归各位。
 */
val ListCardCorner: Dp = 24.dp

/** 行式列表卡形状（全机位同值——FlClash 的列表卡不分 mobile/desktop） */
val ListCardShape: Shape = SuperellipseShape(ListCardCorner)

/**
 * **分段式设置项**圆角：外层 16dp / 内层 4dp。
 *
 * 设置页采用 Android 16 Settings / M3 segmented list 的形态：一组设置由多张相邻小卡组成，
 * 组内只有**首行上沿、末行下沿**是 16dp 大圆角；行与行之间的角只有 4dp（看着像一条缝切开的
 * 一整块），组内行距 [SettingsRowGap] = 2dp。
 *
 * 需要"四个角不同值"，所以这一族不用超椭圆（[SuperellipseShape] 只支持统一圆角），
 * 由组件层用 `RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)` 拼。
 */
val SettingsItemOuterCorner: Dp = 16.dp

/** 分段列表内部相邻行之间的小圆角 */
val SettingsItemInnerCorner: Dp = 4.dp

/**
 * 卡片**内容层的纵向内缩**（8dp）：圆角卡的光学边，不是几何边。
 *
 * 出处是 FlClash 对 xl 圆角卡的处理（lib/views/dashboard/widgets/memory_info.dart 的
 * `Padding(EdgeInsets.fromLTRB(_inset, 8, _inset, 0))`，注释原话："按 xl 圆角卡的光学边、
 * 不是它的几何边"）——它取横向 5 / 纵向 8。这里只搬纵向的 8：横向由行自己的 padding 承担，
 * 再把行缩窄会让分隔线与按压底色脱离卡边（iOS 列表不这么干）。
 *
 * **两族通用，不专属大圆角卡**：内容卡（34/32，如 HistoryScreen 周期卡）
 * 与列表卡（24，如首页 GroupedListCard / 初始设置组卡）都用它把首末行内容推离角的圆弧段——
 * 圆弧会一直吃到首末行的高度里，圆角越大吃得越深，这 8dp 让首末行挪出圆弧。
 * 例外是设置页 AppleGroup：它的按压高亮按"整行 = 一整格"画，再内缩会在首末行高亮与卡沿
 * 之间留白边，故不 apply（呼吸感交给行自己的 rowVPad，见 AppleSettingsComponents 处注释）。
 */
val CardContentInset: Dp = 8.dp

/**
 * 按机位取卡片形状：竖屏 34 / 其余档（宽屏、手机横屏、平板）32。
 *
 * FlClash 自己按窗宽 640 分档，本应用对应各页度量里那枚既有的 `isWide` 开关
 * （手机横屏在那边也落桌面档，分法一致）。
 */
fun cardShapeFor(wide: Boolean): Shape = if (wide) CardShapeWide else CardShape

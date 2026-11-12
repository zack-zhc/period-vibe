package com.example.periodvibe.ui.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.theme.isDarkTheme

// ============================================================================
// 顶栏 3 点菜单（FlClash `CommonPopupBox` + `CommonPopupMenu` 的对应物）。
//
// **同一枚玻璃件既是收起态的 3 点圆钮、也是展开态的悬浮菜单**——这是 FlClash 那套
// "按钮变成菜单"的全部秘密：
//
// 1) 一个节点：收起 = 44×44 圆钮（与顶栏其它玻璃钮同一片玻璃），展开 = 196×N 的玻璃卡；
//    两者共用同一颗节点、同一个 [elasticPress]，所以按下时的**膨胀**、拖动时的**跟手**、
//    松手时的**回弹**是连续的——不会出现"按钮先放大一下、然后另起一张卡淡入"；
// 2) **抬手才展开**（FlClash 是按下就开）：按下—抬起整段手势留在按钮自己身上，
//    抬手时菜单才开始长。按下就开会把 up 事件落在刚长出来的第一行上（手指正压着它），
//    一碰就跳「设置」；
// 3) 材质 = **玻璃按钮那一支**（[hazeGlassButton] + [plainGlassWash]，与顶栏圆钮、
//    动作胶囊同一片玻璃）：半透明、背后页面能透上来，而不是不透明的卡；
// 4) 形变：右上角钉住，宽 44→196、高 44→60；24dp 圆角在 44dp 见方的节点上会被形状
//    夹到短边一半（= 22dp，正圆），所以起点天然就是那枚圆钮，圆角不需要插值。
//    图标先淡出、行内容后半程再浮出（卡片没长开时文字不出场）。
//
// 几何取 FlClash 菜单定值：卡宽 196、行圆角 16、卡内缩 8 → 卡圆角 24、行高 44、图标 20。
// ============================================================================

/** 菜单项：字形 + 文案 + 动作（FlClash `CommonPopupMenuItem` 的收敛版，子菜单/勾选未用到） */
@Immutable
data class GlassMenuItem(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/** 卡面宽度：FlClash 菜单 160–280dp，本应用菜单项少，取中间偏窄一档 */
val GlassMenuWidth = 196.dp

/** 卡片右端到屏幕右沿的距离：与顶栏槽位行的 12dp 内边距同档（= 圆钮的右内边距） */
val GlassMenuEndInset = 12.dp

// ---- 内部几何（FlClash 菜单定值：行圆角 AppCorner.md = 16、卡内缩 8 → 卡圆角 24） ----
private val MenuItemRadius = 16.dp
private val MenuCardRadius = 24.dp
private val MenuCardInset = 8.dp
private val MenuRowHeight = 44.dp
private val MenuIconSize = 20.dp
private val MenuRowHPadding = 12.dp
private val MenuIconGap = 12.dp

/** 图标淡出段：长开的前 35% 里，圆钮里的 3 点先让位 */
private const val MenuIconFadeOut = 0.35f

/** 内容浮出段：卡片长到一半之后，行内容才出现（否则会被挤扁/裁断） */
private const val MenuContentFrom = 0.5f

/** 进 / 退场时长：morph 要有"长开"的过程；退场收得更快 */
private const val MenuMorphInMillis = 280
private const val MenuMorphOutMillis = 200

/**
 * 3 点玻璃按钮 + 悬浮菜单（同一条 morph）。
 *
 * 组件**常驻**：收起态就是顶栏右端那枚 3 点圆钮，展开态是同一枚长成的菜单。
 *
 * @param expanded 是否展开
 * @param onExpandedChange 请求展开 / 收起（点外部、返回键、按下圆钮都走这里）
 * @param items 菜单项（自上而下）
 * @param anchorTop 收起态圆钮的**上沿**在屏幕坐标里的 y（= 顶栏行垂直居中的 44dp 位置）
 * @param anchorEndInset 圆钮 / 卡片的右端到屏幕右沿的距离
 * @param icon 收起态圆钮里的字形
 * @param iconDescription 圆钮的无障碍描述
 * @param closeDescription 展开态"点圆钮原位收起"这枚透明热区的无障碍描述
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: List<GlassMenuItem>,
    anchorTop: Dp,
    anchorEndInset: Dp = GlassMenuEndInset,
    icon: ImageVector = Icons.Rounded.MoreVert,
    iconDescription: String = "",
    closeDescription: String = "",
    modifier: Modifier = Modifier
) {
    // 收起 ⇄ 展开的 morph 进度：0 = 圆钮，1 = 完整菜单。
    // 组件常驻，初值直接按当前状态起步（进页面时是收起态，不播动画）
    val progress = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        progress.animateTo(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = if (expanded) {
                tween(durationMillis = MenuMorphInMillis, easing = FastOutSlowInEasing)
            } else {
                tween(durationMillis = MenuMorphOutMillis, easing = FastOutLinearInEasing)
            }
        )
    }

    // 展开才接返回键：收起态它就是一枚普通按钮，不该抢页面的返回
    BackHandler(enabled = expanded) { onExpandedChange(false) }

    // 逐帧读进度：卡片的**尺寸**要跟着长，所以这一层必须重组
    val morph = progress.value

    Box(modifier = modifier.fillMaxSize()) {
        // 展开时才铺捕获层：拦下页面与宿主 chrome 的点击，点它就收起；不画遮罩（≠ 模态框）
        if (expanded || morph > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) }
                    )
            )
        }
        GlassMenuCard(
            items = items,
            progress = morph,
            expanded = expanded,
            onOpen = { onExpandedChange(true) },
            onClose = { onExpandedChange(false) },
            icon = icon,
            iconDescription = iconDescription,
            closeDescription = closeDescription,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -anchorEndInset, y = anchorTop)
        )
    }
}

@Composable
private fun GlassMenuCard(
    items: List<GlassMenuItem>,
    /** morph 进度：0 = 3 点圆钮，1 = 完整菜单 */
    progress: Float,
    expanded: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    icon: ImageVector,
    iconDescription: String,
    closeDescription: String,
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    val ultra = LocalGlassTier.current == Settings.GlassEffect.CLEAR
    val shape = remember { RoundedCornerShape(MenuCardRadius) }
    // 与顶栏圆钮 / 动作胶囊同一片浅玻璃（FlClash `regular`）
    val wash = plainGlassWash()
    val paneStyle = remember(wash, dark, ultra) {
        GlassPaneStyle.plain(wash, dark, ultra).copy(cornerRadius = MenuCardRadius)
    }
    val pressSource = remember { MutableInteractionSource() }
    val colors = MaterialTheme.colorScheme

    // ---- morph：圆钮 → 菜单 ----
    // 右上角固定（= 圆钮的右上角），宽度向左长、高度向下长。圆角不插值：
    // 24dp 在 44dp 见方的起点上会被形状夹到短边一半 = 正圆。
    val fullHeight = MenuCardInset * 2 + MenuRowHeight * items.size
    val cardWidth = lerp(NavGlassActionSize, GlassMenuWidth, progress)
    val cardHeight = lerp(NavGlassActionSize, fullHeight, progress)
    // 圆钮里的 3 点先淡出；行内容后半程再上浮就位
    val iconAlpha = (1f - progress / MenuIconFadeOut).coerceIn(0f, 1f)
    val contentAlpha = ((progress - MenuContentFrom) / (1f - MenuContentFrom)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            // 收起态 = 一枚按钮：**抬手才展开**（点按的 up 事件落在按钮自己身上，
            // 不会漏到展开后才出现的行上——按下即开时，抬手正好落在第一行，会误触"设置"）；
            // 展开态卡面自己吃掉空白处的点击，别穿透到捕获层读成"点菜单也把它关了"。
            // 放在最外层：按钮的点击不经过玻璃 / 弹性那几层事件
            .pointerInput(expanded) {
                detectTapGestures(
                    onTap = { if (!expanded) onOpen() }
                )
            }
            // 玻璃按钮本身就有的物理：按下膨胀、拖动跟手、松手回弹。
            // 收起态圆钮与展开态卡片是同一个节点 → 手指一直按着也不会断手感
            .elasticPress(interactionSource = pressSource)
            // 菜单的两层影只在长开的过程中渐显：收起态是一枚普通玻璃钮（没有菜单影）
            .glassShadowLayer(
                shape = shape,
                color = Color.Black.copy(alpha = if (dark) 0.135f else 0.09f),
                blur = 16.5.dp,
                offsetY = 4.dp,
                alphaFactor = { progress }
            )
            .glassShadowLayer(
                shape = shape,
                color = Color.Black.copy(alpha = if (dark) 0.0675f else 0.045f),
                blur = 42.dp,
                offsetY = 8.dp,
                alphaFactor = { progress }
            )
            // 玻璃面 = 玻璃按钮那一支：半透明、能看见背后的页面（不是不透明卡）
            .hazeGlassButton(
                shape = shape,
                wash = wash,
                interactionSource = pressSource,
                rim = LiquidGlassRim.button(dark),
                // 卡片是圆角矩形：描边按卡圆角走，不套药丸半径
                rimRadius = MenuCardRadius,
                paneStyle = paneStyle
            )
            // 无障碍：收起态读作"更多"按钮
            .then(
                if (expanded) {
                    Modifier
                } else {
                    Modifier.semantics { contentDescription = iconDescription }
                }
            )
    ) {
        // 收起态的 3 点：与顶栏动作图标的盒一样大，居中
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .size(NavGlassActionIconSize)
                .graphicsLayer { alpha = iconAlpha }
        )
        // 展开态的行内容：按当前卡宽排版、整体淡入 + 4dp 上浮收尾。
        // 行只在 morph **走完**后才可点：连点两下按钮时，第二下会落在刚长出来的行上
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    translationY = 4.dp.toPx() * (1f - contentAlpha)
                }
                .padding(MenuCardInset)
        ) {
            if (progress > 0f) {
                items.forEach { item ->
                    GlassMenuRow(
                        item = item,
                        enabled = progress >= 1f
                    )
                }
            }
        }
        // 3 点原位（卡片右上角）留给"收起"：菜单盖住了按钮，**再点按钮原来的位置应当关菜单**，
        // 而不是选中它下面那一行（这枚透明热区盖在行的右端留白上，不改变任何画法）
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(NavGlassActionSize)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClose
                    )
                    .semantics { contentDescription = closeDescription }
            )
        }
    }
}

@Composable
private fun GlassMenuRow(item: GlassMenuItem, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // 按压只变底色（FlClash 菜单行同款）：不缩放——菜单行是"格子"，不是按钮
    val fill by animateColorAsState(
        targetValue = if (pressed && enabled) colors.onSurface.copy(alpha = 0.10f) else Color.Transparent,
        animationSpec = tween(durationMillis = 90),
        label = "glassMenuRowFill"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MenuRowHeight)
            .clip(RoundedCornerShape(MenuItemRadius))
            .background(fill)
            // 只在**可点**时才挂 clickable：`clickable(enabled = false)` 仍会吃指针事件，
            // 会把菜单位于它上层的收起热区 / 展开手势一起挡掉（morph 期间实测点不动）
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = source,
                        indication = null,
                        onClick = item.onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = MenuRowHPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(MenuIconSize)
        )
        Spacer(modifier = Modifier.width(MenuIconGap))
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                letterSpacing = 0.sp
            ),
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

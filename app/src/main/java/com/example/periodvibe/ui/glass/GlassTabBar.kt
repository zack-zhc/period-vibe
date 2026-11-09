package com.example.periodvibe.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.theme.isDarkTheme

// ============================================================================
// 玻璃 Tab 栏（底部 / 顶部分段两档）——组件库里的"tabbar"入口。
//
// 调用方只给 items + 选中项 + 回调；玻璃材质（霜化 / 折射 / 边光 / 深浅色反相）、
// 选中片的淡色透镜、按压反馈全在组件内部，不需要自己写任何 GlassStyle / rim / shadow。
//
// 与 App 里那条底栏的分野：`PeriodBottomNavigation` 是**带业务**的那条（导航图、标签双绘、
// AGSL 透镜 + 指下光晕、手势条 inset）；这里的 [GlassTabBar] 是同一套材质的最小可复用版，
// 新页面要一条玻璃 tab 栏时直接用它，不必复制那条 1200 行的底栏。
// ============================================================================

/** 一个 tab：[icon] 图标 + [label] 文案；[contentDescription] 默认取 label */
data class GlassTabItem(
    val icon: ImageVector,
    val label: String,
    val contentDescription: String? = null
)

/**
 * 底部玻璃 tab 栏：一枚玻璃胶囊，选中项坐在**比栏体更灰一档的中性玻璃透镜**上
 * （[lensFill]，与 GlassDock 的选中透镜同一支——选中态读作"玻璃厚一档"，不引入主题色相），
 * 图标与文案在选中时转主色。
 *
 * @param items tab 列表（图标 + 文案）
 * @param selectedIndex 当前选中项
 * @param onSelect 点击回调（返回下标）
 */
@Composable
fun GlassTabBar(
    items: List<GlassTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val wash = glassBarWash(dark)
    val ultra = LocalGlassTier.current == Settings.GlassEffect.CLEAR
    val paneStyle = remember(wash, dark, ultra) { glassBarPaneStyle(wash, dark, ultra) }
    // 栏本身不可点（点的是里面的 tab），交互源只为满足材质签名
    val barInteraction = remember { MutableInteractionSource() }
    val platter = lensFill(dark)

    Row(
        modifier = modifier
            .hazeGlassButton(
                shape = shape,
                wash = wash,
                interactionSource = barInteraction,
                rim = LiquidGlassRim.bar(dark),
                paneStyle = paneStyle,
                pressResponse = false
            )
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            // 交互源要 remember 在组合里，不能在 forEach 内联直接 new——
            // 每次重组都会换一个新实例，交互状态（按下态等）随之清零
            val itemInteraction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(50))
                    .then(if (selected) Modifier.background(platter) else Modifier)
                    .clickable(
                        interactionSource = itemInteraction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.contentDescription ?: item.label,
                    tint = if (selected) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = item.label,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.primary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * 顶部分段式玻璃 tab 栏：玻璃胶囊里一排文案，选中项是**比栏体更灰一档的中性玻璃透镜片**
 * （[lensFill]，与 [GlassTabBar] / GlassDock 同一支——不引入主题色相，选中=玻璃厚一档）。
 * 宽屏/平板把导航挪到顶部时用它（与 [GlassTabBar] 同一套材质，只是形态横排）。
 */
@Composable
fun GlassSegmentedTabBar(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isDarkTheme()
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val wash = glassBarWash(dark)
    val ultra = LocalGlassTier.current == Settings.GlassEffect.CLEAR
    val paneStyle = remember(wash, dark, ultra) { glassBarPaneStyle(wash, dark, ultra) }
    val barInteraction = remember { MutableInteractionSource() }
    val platter = lensFill(dark)

    Row(
        modifier = modifier
            .hazeGlassButton(
                shape = shape,
                wash = wash,
                interactionSource = barInteraction,
                rim = LiquidGlassRim.bar(dark),
                paneStyle = paneStyle,
                pressResponse = false
            )
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            // 交互源要 remember 在组合里，不能在 forEach 内联直接 new——
            // 每次重组都会换一个新实例，交互状态（按下态等）随之清零
            val itemInteraction = remember { MutableInteractionSource() }
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.primary else colors.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .then(if (selected) Modifier.background(platter) else Modifier)
                    .clickable(
                        interactionSource = itemInteraction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            )
        }
    }
}

/** 栏体 tint：浅色 58% 的 #F4F4F4（FlClash pill 档）、深色 surfaceContainerHighest@48% */
private fun glassBarWash(dark: Boolean): Color = if (dark) {
    Color(0x7A48484A)
} else {
    Color(0x93F4F4F4)
}

/** 栏体材质：饱和 2.1 / 1.925（FlClash pill）、通透档留三成清晰 + 2dp 色散 */
private fun glassBarPaneStyle(wash: Color, dark: Boolean, ultra: Boolean): GlassPaneStyle {
    return GlassPaneStyle(
        tint = wash,
        saturation = if (dark) 1.925f else 2.1f,
        contrast = 0f,
        sharpShare = if (ultra) 0.28f else 0f,
        dispersion = if (ultra) 2.dp else 0.dp,
        rim = LiquidGlassRim.bar(dark)
    )
}

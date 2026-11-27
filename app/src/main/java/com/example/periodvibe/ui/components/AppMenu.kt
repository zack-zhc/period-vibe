package com.example.periodvibe.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

// ============================================================================
// 全站统一菜单（M3 Expressive 样式）
//
// 默认 DropdownMenu 是基线 M3 的小圆角（extraSmall = 8dp）+ 紧凑行高，和本应用
// 24–32dp 的卡片语言放在一起会显得"旧、薄、挤"。这里把它收成一张浮起的小卡片：
// - 形状：`MaterialTheme.shapes.large`（24dp），与列表卡同族
// - 表面：M3 菜单 Standard（surface-based）映射 → `surfaceContainerLow`
//   （临时浮层、低视觉强调；Vibrant/tertiary 映射留给需要高强调的稀有场景，不用）
//   容器角色本身已承载高度语义，因此不再叠 surfaceTint（tonal = 0），浮起感交给 8dp 投影
// - 行：最小 52dp、bodyLarge、前导图标 22dp、左右 16dp 内边距
// - 行色：文字 = `onSurface`；前导图标 = `onSurfaceVariant`（比正文低一档，读得出层次）
// - 破坏性动作走 error 色，同时文案本身写明后果（不靠颜色单独传达）
//
// 首页 / 日历 / 分析页的顶栏溢出菜单与历史记录卡的行内菜单共用这一支，
// 四处样式不会再各自漂移。
// ============================================================================

/**
 * Expressive 菜单容器：与 [AppMenuItem] 搭配使用。
 *
 * @param expanded 是否展开
 * @param onDismissRequest 外点 / 返回键关闭
 * @param offset 相对锚点的偏移。M3 SplitButton 规范要求菜单与按钮间隔 4dp。
 */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
        shape = MaterialTheme.shapes.large,
        // M3 menus · Standard（surface-based）颜色映射：
        //   容器 = Surface container low / 文字 = On surface / 前后图标 = On surface variant
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        // 容器已由 surfaceContainerLow 表达高度；再叠 tonal 会把品牌 surfaceTint 混进中性容器
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        content = content
    )
}

/**
 * Expressive 菜单行：图标 + 文案，最小 52dp 高。
 *
 * @param destructive 删除这类不可逆动作：字色 / 图标走 error，文案仍需写明后果
 */
@Composable
fun AppMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    destructive: Boolean = false,
    enabled: Boolean = true
) {
    // 文字与图标的角色不同（spec：On surface / On surface variant），分开放色
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor
            )
        },
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        contentPadding = PaddingValues(start = 16.dp, end = 20.dp, top = 4.dp, bottom = 4.dp)
    )
}

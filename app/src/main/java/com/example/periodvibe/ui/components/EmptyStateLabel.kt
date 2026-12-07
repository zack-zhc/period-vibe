package com.example.periodvibe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.periodvibe.ui.theme.AppType

/**
 * 空态状态标签：一句「现在为什么是空的」，放在空态大标题上方，历史页与分析页共用。
 *
 * 空态标题与图形都是邀请 / 预告语法（"从今天起…" / "先记一次…"），
 * 只有这一行直接说明状态；读屏进入空态时它也是最先读到的文字。
 */
@Composable
fun EmptyStateLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 18.dp, height = 2.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = AppType.eyebrow(),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

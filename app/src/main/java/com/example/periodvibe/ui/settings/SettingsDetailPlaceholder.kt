package com.example.periodvibe.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.theme.PeriodVibeTheme

// ============================================================================
// 设置页 list/detail 双栏的详情栏空态（由 SettingsListDetailMetadata.ListPane 经
// ListDetailSceneStrategy.listPane(detailPlaceholder = ...) 提供）：
// 宽屏分栏时列表栏未选中任何设置项，详情栏显示本占位。
// 窄窗（Compact/Medium）由 SceneStrategy 落回单栏，本页不会出现。
// ============================================================================

@Composable
fun SettingsDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        // 双栏空态必须自己铺主题底：场景层虽已铺 surface，这里再显式画一层，
        // 保证单独预览/单独复用时也不会露出 windowBackground
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 图标瓷贴：与设置页系统色瓷贴同族，弱化为中性容器色
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = stringResource(R.string.set_detail_placeholder_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                text = stringResource(R.string.set_detail_placeholder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "设置详情栏空态", widthDp = 740, heightDp = 820)
@Composable
private fun SettingsDetailPlaceholderPreview() {
    PeriodVibeTheme {
        SettingsDetailPlaceholder()
    }
}

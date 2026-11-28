package com.example.periodvibe.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.ui.home.PhaseBloomFlower
import com.example.periodvibe.ui.theme.PeriodVibeTheme

// ============================================================================
// 历史页 list/detail 双栏的详情栏空态（由 HistoryListDetailMetadata.ListPane 经
// ListDetailSceneStrategy.listPane(detailPlaceholder = ...) 提供）：
// 宽屏分栏时列表栏未选中任何经期，详情栏显示本占位。
// 窄窗（Compact/Medium）由 SceneStrategy 落回单栏，本页不会出现。
// 插画沿用首页/空态的相位花：这里不是"错误"，只是还没点选。
// ============================================================================

@Composable
fun HistoryDetailPlaceholder(modifier: Modifier = Modifier) {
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
            Box(
                modifier = Modifier.size(148.dp),
                contentAlignment = Alignment.Center
            ) {
                PhaseBloomFlower(size = 132.dp)
            }
            Text(
                text = stringResource(R.string.history_detail_placeholder_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = stringResource(R.string.history_detail_placeholder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Preview(showBackground = true, name = "经期详情栏空态", widthDp = 740, heightDp = 820)
@Composable
private fun HistoryDetailPlaceholderPreview() {
    PeriodVibeTheme {
        HistoryDetailPlaceholder()
    }
}

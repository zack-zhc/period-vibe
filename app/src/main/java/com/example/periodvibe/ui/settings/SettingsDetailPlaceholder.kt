package com.example.periodvibe.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.EmptyStateLabel
import com.example.periodvibe.ui.components.SkeletonBar
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.settings.components.SettingsRowGap
import com.example.periodvibe.ui.settings.components.SettingsRowHPadding
import com.example.periodvibe.ui.settings.components.SettingsRowPosition
import com.example.periodvibe.ui.settings.components.shape
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.PeriodVibeTheme

// ============================================================================
// 设置页 list/detail 双栏的详情栏空态（由 SettingsListDetailMetadata.ListPane 经
// ListDetailSceneStrategy.listPane(detailPlaceholder = ...) 提供）：
// 宽屏分栏时列表栏未选中任何设置项，详情栏显示本占位；窄窗落回单栏，本页不出现。
//
// 形态与历史页详情栏空态同一套：一句引导 + 详情页同构的轻量内容预览
// （开关行 + 带组头的数值 / 滑杆行，行形状直接复用设置分段的 16/4dp）。
// 预览只回答"点选后右侧会长出什么"，用中性容器色、不写数据，并整体从语义树隐藏；
// 它不是加载态（加载有独立的加载指示器/重试）。
// ============================================================================

/** 预览列宽：比设置详情内容列（640dp）窄一档，读作"点选后的缩略预览"而不是真页面 */
private val PlaceholderContentMaxWidth = 420.dp

private val SwitchRowHeight = 64.dp
private val ValueRowHeight = 64.dp
private val SliderRowHeight = 80.dp
private val SwitchTrackWidth = 40.dp
private val SwitchTrackHeight = 22.dp

@Composable
fun SettingsDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        // 双栏空态必须自己铺主题底：场景层虽已铺 surface，这里再显式画一层，
        // 保证单独预览/单独复用时也不会露出 windowBackground
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
            // 最小双栏窗口（480dp 高）放不下时允许滚动而不是裁掉引导文字
            modifier = Modifier
                .widthIn(max = PlaceholderContentMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyStateLabel(text = stringResource(R.string.set_detail_placeholder_status))
            Text(
                text = stringResource(R.string.set_detail_placeholder_title),
                style = AppType.emptyTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .semantics { heading() }
            )
            Text(
                text = stringResource(R.string.set_detail_placeholder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            SettingsPlaceholderSkeleton()
        }
    }
}

/** 设置详情页内容骨架：开关行 / 组头 / 值行 + 滑杆行，行卡形状与真页面同源 */
@Composable
private fun SettingsPlaceholderSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
    ) {
        // 单行成组：开关行（设置详情页最常见的首组形态）
        SettingsSkeletonCard(position = SettingsRowPosition.Only) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(SwitchRowHeight)
                    .padding(horizontal = SettingsRowHPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SkeletonBar(modifier = Modifier.fillMaxWidth(0.46f))
                }
                SkeletonBar(
                    modifier = Modifier.width(SwitchTrackWidth),
                    height = SwitchTrackHeight,
                    shape = CircleShape
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        // 带组头的数值组：普通值行 + 滑杆行（与周期参数页同构）
        SkeletonBar(
            modifier = Modifier
                .padding(start = 4.dp)
                .width(88.dp),
            height = 12.dp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(SettingsRowGap)) {
            SettingsSkeletonCard(position = SettingsRowPosition.First) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ValueRowHeight)
                        .padding(horizontal = SettingsRowHPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SkeletonBar(modifier = Modifier.fillMaxWidth(0.5f))
                    }
                    SkeletonBar(modifier = Modifier.width(32.dp))
                }
            }
            SettingsSkeletonCard(position = SettingsRowPosition.Last) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SliderRowHeight)
                        .padding(
                            start = SettingsRowHPadding,
                            end = SettingsRowHPadding,
                            top = 14.dp,
                            bottom = 12.dp
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            SkeletonBar(modifier = Modifier.fillMaxWidth(0.42f))
                        }
                        SkeletonBar(modifier = Modifier.width(28.dp))
                    }
                    SkeletonSliderTrack()
                }
            }
        }
    }
}

@Composable
private fun SettingsSkeletonCard(
    position: SettingsRowPosition,
    content: @Composable () -> Unit
) {
    Surface(
        shape = position.shape(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

/** 离散滑杆的占位：4dp 轨道 + 14dp 滑块（滑块停在约 38% 处，读作"可调的数值"） */
@Composable
private fun SkeletonSliderTrack() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(4.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = maxWidth * 0.38f)
                .size(14.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
        )
    }
}

@Preview(showBackground = true, name = "设置详情栏空态", widthDp = 740, heightDp = 820)
@Composable
private fun SettingsDetailPlaceholderPreview() {
    PeriodVibeTheme {
        SettingsDetailPlaceholder()
    }
}

@Preview(
    showBackground = true,
    name = "设置详情栏空态 · 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SettingsDetailPlaceholderDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        SettingsDetailPlaceholder()
    }
}

@Preview(showBackground = true, name = "设置详情栏空态 · 最小双栏高度", widthDp = 640, heightDp = 480)
@Composable
private fun SettingsDetailPlaceholderCompactPreview() {
    PeriodVibeTheme {
        SettingsDetailPlaceholder()
    }
}

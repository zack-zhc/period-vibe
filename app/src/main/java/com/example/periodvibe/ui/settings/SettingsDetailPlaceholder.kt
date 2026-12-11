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

private val PlaceholderContentMaxWidth = 420.dp

private val SwitchRowHeight = 64.dp
private val ValueRowHeight = 64.dp
private val SliderRowHeight = 80.dp
private val SwitchTrackWidth = 40.dp
private val SwitchTrackHeight = 22.dp

@Composable
fun SettingsDetailPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .horizontalCutoutInsets()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        Column(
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

@Composable
private fun SettingsPlaceholderSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
    ) {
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

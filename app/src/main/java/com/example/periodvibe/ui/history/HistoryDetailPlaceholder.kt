package com.example.periodvibe.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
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
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme

private val PlaceholderContentMaxWidth = 420.dp

private const val PlaceholderRowCount = 2

private val SkeletonRowHeight = 72.dp

private val SkeletonRowFirstShape = RoundedCornerShape(
    topStart = 16.dp,
    topEnd = 16.dp,
    bottomStart = 4.dp,
    bottomEnd = 4.dp
)
private val SkeletonRowLastShape = RoundedCornerShape(
    topStart = 4.dp,
    topEnd = 4.dp,
    bottomStart = 16.dp,
    bottomEnd = 16.dp
)

@Composable
fun HistoryDetailPlaceholder(modifier: Modifier = Modifier) {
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
            EmptyStateLabel(text = stringResource(R.string.history_detail_placeholder_status))
            Text(
                text = stringResource(R.string.history_detail_placeholder_title),
                style = AppType.emptyTitle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .semantics { heading() }
            )
            Text(
                text = stringResource(R.string.history_detail_placeholder_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            PlaceholderContentPreview()
        }
    }
}

@Composable
private fun PlaceholderContentPreview() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {}
    ) {
        PlaceholderSummaryCard()
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBar(modifier = Modifier.width(76.dp), height = 12.dp)
            Spacer(modifier = Modifier.width(8.dp))
            SkeletonBar(modifier = Modifier.width(36.dp), height = 12.dp)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(HistorySegmentGap)) {
            repeat(PlaceholderRowCount) { index ->
                PlaceholderRecordRow(
                    shape = if (index == 0) SkeletonRowFirstShape else SkeletonRowLastShape
                )
            }
        }
    }
}

@Composable
private fun PlaceholderSummaryCard() {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                SkeletonBar(
                    modifier = Modifier.width(84.dp),
                    height = 28.dp,
                    shape = RoundedCornerShape(8.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                SkeletonBar(modifier = Modifier.width(22.dp), height = 12.dp)
            }
            Spacer(modifier = Modifier.height(10.dp))
            SkeletonBar(modifier = Modifier.width(132.dp), height = 10.dp)
            Spacer(modifier = Modifier.height(10.dp))
            SkeletonBar(modifier = Modifier.fillMaxWidth(0.56f), height = 10.dp)
        }
    }
}

@Composable
private fun PlaceholderRecordRow(shape: Shape) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .height(SkeletonRowHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBar(modifier = Modifier.width(11.dp), height = 11.dp, shape = CircleShape)
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBar(modifier = Modifier.fillMaxWidth(0.42f), height = 10.dp)
                SkeletonBar(modifier = Modifier.fillMaxWidth(0.64f), height = 9.dp)
            }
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

@Preview(
    showBackground = true,
    name = "经期详情栏空态 · 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryDetailPlaceholderDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        HistoryDetailPlaceholder()
    }
}

@Preview(showBackground = true, name = "经期详情栏空态 · 最小双栏高度", widthDp = 640, heightDp = 480)
@Composable
private fun HistoryDetailPlaceholderCompactPreview() {
    PeriodVibeTheme {
        HistoryDetailPlaceholder()
    }
}

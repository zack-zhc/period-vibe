package com.example.periodvibe.ui.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.ui.historyDisplayNameRes
import com.example.periodvibe.ui.theme.CalendarPeriodDark
import com.example.periodvibe.ui.theme.CalendarPeriodLight
import com.example.periodvibe.ui.theme.PillShape
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DailyRecordRow(
    record: DailyRecord,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    darkTheme: Boolean = isSystemInDarkTheme(),
    modifier: Modifier = Modifier
) {
    val locale = LocalConfiguration.current.locales[0]
    val isChinese = locale.language == Locale.CHINESE.language
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(
            if (isChinese) "M月d日" else "MMM d",
            locale
        )
    }
    val periodColor = if (darkTheme) CalendarPeriodDark else CalendarPeriodLight

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (record.isPeriod) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(periodColor)
                )
            } else {
                Box(modifier = Modifier.size(8.dp))
            }
            Text(
                text = record.date.format(formatter),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.widthIn(min = 48.dp)
            )
            if (record.isPeriod) {
                record.flowLevel?.let { flowLevel ->
                    FlowPill(level = flowLevel)
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onEditClick) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.history_edit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.history_delete),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FlowPill(level: FlowLevel) {
    val container = when (level) {
        FlowLevel.LIGHT -> MaterialTheme.colorScheme.primaryFixed.copy(alpha = 0.5f)
        FlowLevel.MEDIUM -> MaterialTheme.colorScheme.primaryFixed.copy(alpha = 0.6f)
        FlowLevel.HEAVY -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
    }
    Surface(
        shape = PillShape,
        color = container,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Text(
            text = stringResource(level.historyDisplayNameRes()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryFixedVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }
}

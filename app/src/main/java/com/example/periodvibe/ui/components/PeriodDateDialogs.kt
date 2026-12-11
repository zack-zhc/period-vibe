package com.example.periodvibe.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.ActivePeriod
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.utils.AppDateFormats
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// ============================================================================
// 经期边界对话框（三个共用同一套日期字段与校验展示）
//
// 1. EndPeriodDialog     —— 结束进行中的经期：结束日可选（默认今天，最晚今天），
//                           实时把"将被记为经期的区间 / 天数 / 自动补记天数"写出来；
// 2. BackfillPeriodDialog—— 补记一次已结束的历史经期（开始日 + 结束日），
//                           入口独立，避免"补记"被误当成"开始新经期"；
// 3. EditPeriodDialog    —— 调整某一次经期的开始日 / 结束日（可改回"进行中"）。
//
// 日期选择统一走 M3 DatePickerDialog；可选范围由调用方给定，非法组合在本地先拦一次
// （领域层仍会二次校验，见 CycleRepository 的 PeriodEditException）。
// ============================================================================

/** 日期 → DatePicker 需要的 UTC 零点毫秒（M3 DatePicker 的约定） */
private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** 对话框草稿（选中日期）在旋转 / 进程重建后保留：LocalDate 不是 Bundle 原生类型，按 epochDay 存 */
private val LocalDateSaver: Saver<LocalDate, Long> = Saver(
    save = { it.toEpochDay() },
    restore = { LocalDate.ofEpochDay(it) }
)

/** 其余经期的占用区间（用于本地先判重叠）；进行中的经期按"到今天"算 */
data class OccupiedPeriodRange(val start: LocalDate, val end: LocalDate)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateInputField(
    label: String,
    date: LocalDate,
    minDate: LocalDate,
    maxDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var showPicker by remember { mutableStateOf(false) }
    val formatter: DateTimeFormatter = AppDateFormats.rememberMonthDayWeekdayFormatter()
    val container = if (enabled) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = container,
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button) { showPicker = true }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = date.format(formatter),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showPicker) {
        val minMillis = minDate.toUtcMillis()
        val maxMillis = maxDate.toUtcMillis()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.toUtcMillis(),
            selectableDates = remember(minMillis, maxMillis) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        val d = utcTimeMillis.toUtcLocalDate()
                        return !d.isBefore(minDate) && !d.isAfter(maxDate)
                    }

                    override fun isSelectableYear(year: Int): Boolean =
                        year in minDate.year..maxDate.year
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateChange(it.toUtcLocalDate()) }
                        showPicker = false
                    }
                ) {
                    Text(text = stringResource(R.string.period_date_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(text = stringResource(R.string.set_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DialogRangeSummary(
    start: LocalDate,
    end: LocalDate,
    supporting: String? = null,
    warning: String? = null
) {
    val formatter = AppDateFormats.rememberMonthDayFormatter()
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(
                R.string.period_range_format,
                start.format(formatter),
                end.format(formatter)
            ),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (supporting != null) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (warning != null) {
            Text(
                text = warning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

private fun daysInclusive(start: LocalDate, end: LocalDate): Int =
    ChronoUnit.DAYS.between(start, end).toInt() + 1

// ============================================================================
// 1. 结束经期
// ============================================================================
@Composable
fun EndPeriodDialog(
    info: ActivePeriod,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val start = info.cycle.startDate
    val minEnd = info.lastRecordedDate.coerceAtLeast(start).coerceAtMost(today)
    var endDate by rememberSaveable(info.cycle.id, stateSaver = LocalDateSaver) {
        mutableStateOf(if (today.isBefore(minEnd)) minEnd else today)
    }
    val days = daysInclusive(start, endDate)
    val recordedInRange = info.recordedDates.count { !it.isBefore(start) && !it.isAfter(endDate) }
    val autoFill = (days - recordedInRange).coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EventAvailable,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = stringResource(R.string.period_end_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.period_end_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateInputField(
                    label = stringResource(R.string.period_end_date_label),
                    date = endDate,
                    minDate = minEnd,
                    maxDate = today,
                    onDateChange = { endDate = it }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DialogRangeSummary(
                    start = start,
                    end = endDate,
                    supporting = buildString {
                        append(pluralStringResource(R.plurals.period_days_format, days, days))
                        if (autoFill > 0) {
                            append(" · ")
                            append(pluralStringResource(R.plurals.period_autofill_format, autoFill, autoFill))
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(endDate) }) {
                Text(text = stringResource(R.string.period_end_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.set_cancel))
            }
        }
    )
}

// ============================================================================
// 2. 补记经期
// ============================================================================
@Composable
fun BackfillPeriodDialog(
    initialDate: LocalDate,
    occupiedRanges: List<OccupiedPeriodRange>,
    onConfirm: (start: LocalDate, end: LocalDate) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val initialStart = initialDate.coerceAtMost(today)
    var startDate by rememberSaveable(stateSaver = LocalDateSaver) {
        mutableStateOf(initialStart)
    }
    var endDate by rememberSaveable(stateSaver = LocalDateSaver) {
        mutableStateOf(initialStart.plusDays(4).coerceAtMost(today))
    }

    val days = daysInclusive(startDate, endDate)
    val overlap = occupiedRanges.any { range ->
        !endDate.isBefore(range.start) && !startDate.isAfter(range.end)
    }
    val invalidRange = startDate.isAfter(endDate)
    val errorText = when {
        invalidRange -> stringResource(R.string.period_edit_error_range)
        overlap -> stringResource(R.string.period_edit_error_overlap)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = stringResource(R.string.period_backfill_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.period_backfill_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateInputField(
                    label = stringResource(R.string.period_start_date_label),
                    date = startDate,
                    minDate = startDate.minusYears(10),
                    maxDate = endDate,
                    onDateChange = {
                        startDate = it
                        if (endDate.isBefore(it)) endDate = it
                    }
                )
                DateInputField(
                    label = stringResource(R.string.period_end_date_label),
                    date = endDate,
                    minDate = startDate,
                    maxDate = today,
                    onDateChange = { endDate = it }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DialogRangeSummary(
                    start = startDate,
                    end = endDate,
                    supporting = pluralStringResource(R.plurals.period_days_format, days, days),
                    warning = errorText
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = errorText == null,
                onClick = { onConfirm(startDate, endDate) }
            ) {
                Text(text = stringResource(R.string.period_backfill_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.set_cancel))
            }
        }
    )
}

// ============================================================================
// 3. 编辑经期起止日
// ============================================================================
@Composable
fun EditPeriodDialog(
    cycle: Cycle,
    records: List<DailyRecord>,
    occupiedRanges: List<OccupiedPeriodRange>,
    onConfirm: (start: LocalDate, end: LocalDate?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    var startDate by rememberSaveable(cycle.id, stateSaver = LocalDateSaver) {
        mutableStateOf(cycle.startDate.coerceAtMost(today))
    }
    var ongoing by rememberSaveable(cycle.id) { mutableStateOf(cycle.endDate == null) }
    var endDate by rememberSaveable(cycle.id, stateSaver = LocalDateSaver) {
        mutableStateOf((cycle.endDate ?: today).coerceAtMost(today))
    }

    val effectiveEnd = if (ongoing) today else endDate
    val days = daysInclusive(startDate, effectiveEnd)
    val overlap = occupiedRanges.any { range ->
        !effectiveEnd.isBefore(range.start) && !startDate.isAfter(range.end)
    }
    val invalidRange = !ongoing && startDate.isAfter(endDate)
    // 区间外、属于这次经期的记录会被删除：先把数量说清楚
    val removedCount = if (ongoing) {
        0
    } else {
        records.count { it.isPeriod && (it.date.isBefore(startDate) || it.date.isAfter(endDate)) }
    }
    val recordedInRange = records.count {
        it.isPeriod && !it.date.isBefore(startDate) &&
            (ongoing || !it.date.isAfter(endDate))
    }
    val autoFill = (days - recordedInRange).coerceAtLeast(0)

    val errorText = when {
        invalidRange -> stringResource(R.string.period_edit_error_range)
        overlap -> stringResource(R.string.period_edit_error_overlap)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        icon = {
            Icon(
                imageVector = Icons.Rounded.EventAvailable,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = stringResource(R.string.period_edit_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.period_edit_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateInputField(
                    label = stringResource(R.string.period_start_date_label),
                    date = startDate,
                    minDate = startDate.minusYears(10),
                    maxDate = effectiveEnd,
                    onDateChange = {
                        startDate = it
                        if (!ongoing && endDate.isBefore(it)) endDate = it
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.period_edit_ongoing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    AppSwitch(
                        checked = ongoing,
                        onCheckedChange = { ongoing = it },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                DateInputField(
                    label = stringResource(R.string.period_end_date_label),
                    date = endDate,
                    minDate = startDate,
                    maxDate = today,
                    onDateChange = {
                        endDate = it
                        ongoing = false
                    },
                    enabled = !ongoing
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DialogRangeSummary(
                    start = startDate,
                    end = if (ongoing) today else endDate,
                    supporting = buildString {
                        append(pluralStringResource(R.plurals.period_days_format, days, days))
                        if (autoFill > 0) {
                            append(" · ")
                            append(pluralStringResource(R.plurals.period_autofill_format, autoFill, autoFill))
                        }
                    },
                    warning = when {
                        errorText != null -> errorText
                        removedCount > 0 -> pluralStringResource(
                            R.plurals.period_edit_remove_warning,
                            removedCount,
                            removedCount
                        )
                        else -> null
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = errorText == null,
                onClick = { onConfirm(startDate, if (ongoing) null else endDate) }
            ) {
                Text(text = stringResource(R.string.period_edit_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.set_cancel))
            }
        }
    )
}

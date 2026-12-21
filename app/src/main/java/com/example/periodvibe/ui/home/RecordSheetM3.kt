package com.example.periodvibe.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.components.AdaptiveSheet
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.recordDisplayNameRes
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AppDateFormats
import java.time.LocalDate

private val FlowLevelOptions: List<FlowLevel?> = listOf(null) + FlowLevel.entries

private val RecordDraftSaver: Saver<RecordDraft, Any> = listSaver(
    save = { draft ->
        listOf(
            draft.flowLevel?.ordinal ?: -1,
            draft.mood?.ordinal ?: -1,
            draft.symptoms.fold(0) { mask, symptom -> mask or (1 shl symptom.ordinal) }
        )
    },
    restore = { saved ->
        RecordDraft(
            flowLevel = saved[0].takeIf { it >= 0 }?.let { FlowLevel.entries[it] },
            mood = saved[1].takeIf { it >= 0 }?.let { Mood.entries[it] },
            symptoms = Symptom.entries.filterIndexed { index, _ ->
                (saved[2] and (1 shl index)) != 0
            }.toSet()
        )
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSheetM3(
    onDismiss: () -> Unit,
    onSave: (
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom>,
        mood: Mood?,
        note: String?
    ) -> Unit,
    modifier: Modifier = Modifier,
    initialDate: LocalDate = LocalDate.now(),
    today: LocalDate = LocalDate.now(),
    initialFlowLevel: FlowLevel? = FlowLevel.LIGHT,
    hasCurrentCycle: Boolean = false,
    existingRecord: DailyRecord? = null
) {
    AdaptiveSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        phoneHeightFraction = RecordSheetHeightFraction,
        contentHandlesScrolling = true
    ) { sheetScope ->
        RecordSheetM3Content(
            initialDate = initialDate,
            today = today,
            initialFlowLevel = initialFlowLevel,
            hasCurrentCycle = hasCurrentCycle,
            existingRecord = existingRecord,
            onSave = { date, flowLevel, symptoms, mood, note ->
                sheetScope.dismissAfterAnimation {
                    onSave(date, flowLevel, symptoms, mood, note)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecordSheetM3Content(
    initialDate: LocalDate,
    today: LocalDate,
    initialFlowLevel: FlowLevel?,
    hasCurrentCycle: Boolean,
    existingRecord: DailyRecord?,
    onSave: (LocalDate, FlowLevel?, Set<Symptom>, Mood?, String?) -> Unit
) {
    val selectedDate = existingRecord?.date ?: initialDate
    var draft by rememberSaveable(stateSaver = RecordDraftSaver) {
        mutableStateOf(draftFromRecord(existingRecord, initialFlowLevel))
    }
    var draftEdited by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(existingRecord, initialFlowLevel) {
        if (!draftEdited) {
            draft = draftFromRecord(existingRecord, initialFlowLevel)
        }
    }

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    val titleRes = when {
        existingRecord != null -> R.string.record_edit_title
        !hasCurrentCycle -> R.string.record_new_cycle_title
        else -> R.string.record_today_title
    }
    val subtitle = if (existingRecord == null && !hasCurrentCycle) {
        stringResource(R.string.record_new_cycle_sub_dated, selectedDate.format(dateFormatter))
    } else {
        selectedDate.format(dateFormatter)
    }
    val moodLabelRes = if (selectedDate == today) {
        R.string.record_mood_label
    } else {
        R.string.record_mood_label_dated
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 4.dp, bottom = 28.dp)
    ) {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        RecordSectionHeader(text = stringResource(R.string.record_flow_label))
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowLevelOptions.forEach { level ->
                val selected = draft.flowLevel == level
                RecordFilterChip(
                    selected = selected,
                    onClick = {
                        draft = draft.copy(flowLevel = level)
                        draftEdited = true
                    },
                    label = stringResource(level.recordDisplayNameRes())
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        RecordSectionHeader(
            text = stringResource(R.string.record_symptoms_label),
            hint = stringResource(R.string.record_symptoms_multi_hint)
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Symptom.entries.forEach { symptom ->
                val selected = symptom in draft.symptoms
                RecordFilterChip(
                    selected = selected,
                    onClick = {
                        draft = draft.copy(
                            symptoms = if (selected) {
                                draft.symptoms - symptom
                            } else {
                                draft.symptoms + symptom
                            }
                        )
                        draftEdited = true
                    },
                    label = stringResource(symptom.displayNameRes())
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        RecordSectionHeader(text = stringResource(moodLabelRes))
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Mood.entries.forEach { entry ->
                val selected = draft.mood == entry
                FilterChip(
                    selected = selected,
                    onClick = {
                        draft = draft.copy(mood = if (selected) null else entry)
                        draftEdited = true
                    },
                    label = {
                        Text(
                            text = stringResource(entry.displayNameRes()),
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Text(
                            text = entry.emoji(),
                            fontSize = 15.sp
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else {
                        null
                    },
                    shape = CircleShape,
                    border = null,
                    colors = recordChipColors()
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = {
                onSave(
                    selectedDate,
                    draft.flowLevel,
                    draft.symptoms,
                    draft.mood,
                    existingRecord?.note
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.record_save),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class RecordDraft(
    val flowLevel: FlowLevel?,
    val symptoms: Set<Symptom>,
    val mood: Mood?
)

private fun draftFromRecord(existingRecord: DailyRecord?, initialFlowLevel: FlowLevel?): RecordDraft =
    RecordDraft(
        flowLevel = existingRecord?.flowLevel ?: initialFlowLevel,
        symptoms = existingRecord?.symptoms ?: emptySet(),
        mood = existingRecord?.mood
    )

@Composable
private fun RecordSectionHeader(text: String, hint: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (hint != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                maxLines = 1
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        } else {
            null
        },
        shape = CircleShape,
        border = null,
        colors = recordChipColors()
    )
}

@Composable
private fun recordChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
)

@Preview(showBackground = true, name = "记录弹窗 M3E · 新建")
@Composable
private fun RecordSheetM3Preview_New() {
    PeriodVibeTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            RecordSheetM3Content(
                initialDate = LocalDate.now(),
                today = LocalDate.now(),
                initialFlowLevel = FlowLevel.LIGHT,
                hasCurrentCycle = false,
                existingRecord = null,
                onSave = { _, _, _, _, _ -> }
            )
        }
    }
}

val RecordSheetHeightFraction = 1f

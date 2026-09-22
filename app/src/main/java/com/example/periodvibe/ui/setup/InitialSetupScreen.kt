package com.example.periodvibe.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitialSetupScreen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InitialSetupViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) {
        viewModel.resetState()
    }

    val setupData by viewModel.setupData.collectAsStateWithLifecycle()
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val date = Instant.ofEpochMilli(utcTimeMillis)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                return date.isBefore(LocalDate.now()) || date == LocalDate.now()
            }
        }
    )

    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) {
            onComplete()
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            viewModel.updateLastPeriodStartDate(date)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.setup_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.setup_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val systemBarPadding = WindowInsets.safeDrawing.asPaddingValues()
    // edge-to-edge：横向挖孔/系统栏为永久遮挡，与 24dp 页边距叠加避开
    val horizontalSafePadding = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal)
        .asPaddingValues()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(
                top = systemBarPadding.calculateTopPadding() + 24.dp,
                bottom = systemBarPadding.calculateBottomPadding() + 24.dp,
                start = horizontalSafePadding.calculateStartPadding(LocalLayoutDirection.current) + 24.dp,
                end = horizontalSafePadding.calculateEndPadding(LocalLayoutDirection.current) + 24.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = stringResource(R.string.setup_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.setup_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(40.dp))

        SetupCard {
            DatePickerField(
                label = stringResource(R.string.setup_last_period_label),
                selectedDate = setupData.lastPeriodStartDate,
                onClick = { showDatePicker = true },
                onClear = { viewModel.clearLastPeriodStartDate() }
            )

            if (setupData.lastPeriodStartDate == null) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.setup_no_date_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            NumberInputField(
                label = stringResource(R.string.setup_cycle_length_label),
                value = setupData.cycleLength,
                onValueChange = viewModel::updateCycleLength,
                range = 21..35,
                hint = stringResource(R.string.setup_cycle_length_hint)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.setup_optional_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            NumberInputField(
                label = stringResource(R.string.setup_period_length_label),
                value = setupData.periodLength,
                onValueChange = viewModel::updatePeriodLength,
                range = 3..7,
                hint = stringResource(R.string.setup_period_length_hint)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.setup_optional_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = viewModel::skip,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                shape = CircleShape
            ) {
                Text(
                    text = stringResource(R.string.setup_skip),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Button(
                onClick = viewModel::onComplete,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                enabled = viewModel.isValid(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                shape = CircleShape
            ) {
                Text(
                    text = stringResource(R.string.setup_done),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun setupFieldColors(): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = cs.surfaceContainerLow,
        unfocusedContainerColor = cs.surfaceContainerLow,
        disabledContainerColor = cs.surfaceContainerLow,
        focusedBorderColor = cs.primary.copy(alpha = 0.5f),
        unfocusedBorderColor = cs.outline.copy(alpha = 0.2f),
        disabledBorderColor = cs.outline.copy(alpha = 0.2f),
        focusedTextColor = cs.onSurface,
        unfocusedTextColor = cs.onSurface,
        focusedPlaceholderColor = cs.onSurfaceVariant.copy(alpha = 0.5f),
        unfocusedPlaceholderColor = cs.onSurfaceVariant.copy(alpha = 0.5f),
        cursorColor = cs.primary,
        errorTextColor = cs.error,
        errorBorderColor = cs.error
    )
}

@Composable
private fun SetupCard(
    content: @Composable () -> Unit
) {
    val cardShape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, cardShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), cardShape)
            .padding(24.dp)
    ) {
        content()
    }
}

@Composable
private fun DatePickerField(
    label: String,
    selectedDate: LocalDate?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null
) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val isChinese = locale.language == java.util.Locale.CHINESE.language
    val dateFormatter = DateTimeFormatter.ofPattern(
        if (isChinese) "yyyy年MM月dd日" else "MMM d, yyyy",
        locale
    )

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = selectedDate?.format(dateFormatter) ?: "",
            onValueChange = {},
            readOnly = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = stringResource(R.string.setup_date_placeholder),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedDate != null && onClear != null) {
                        IconButton(onClick = onClear) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.setup_clear_date),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onClick) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = stringResource(R.string.setup_select_date),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            shape = CircleShape,
            colors = setupFieldColors()
        )
    }
}

@Composable
private fun NumberInputField(
    label: String,
    value: Int?,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    hint: String,
    modifier: Modifier = Modifier
) {
    var textValue by remember(value) { mutableStateOf(value?.toString() ?: "") }
    var isError by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = textValue,
            onValueChange = { newValue ->
                textValue = newValue
                if (newValue.isEmpty()) {
                    isError = false
                } else {
                    newValue.toIntOrNull()?.let { intValue ->
                        if (intValue in range) {
                            isError = false
                            onValueChange(intValue)
                        } else {
                            isError = true
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = {
                Text(
                    text = hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            },
            isError = isError,
            supportingText = if (isError) {
                @Composable {
                    Text(
                        text = stringResource(R.string.setup_range_error, "${range.first}-${range.last}"),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else null,
            shape = CircleShape,
            colors = setupFieldColors()
        )
    }
}

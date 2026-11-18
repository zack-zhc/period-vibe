package com.example.periodvibe.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.components.M3SettingDivider
import com.example.periodvibe.ui.settings.components.M3SettingRow
import com.example.periodvibe.ui.settings.components.M3SettingsSection
import com.example.periodvibe.ui.settings.components.M3SliderRow
import com.example.periodvibe.ui.setup.components.formatSetupDate
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

// ============================================================================
// 初始设置 · Material 3 Expressive（原 iOS 玻璃表单版 InitialSetupScreen.kt 保留）。
//
// 交互从"自绘 detent 滑杆 + 自定义日期 sheet"换成：
// - 两枚 M3 步进器（−/+ 系统按钮），每次增减即写 ViewModel——语义不变：
//   不碰就保持自动计算（hasCycleOrPeriodData 仍是唯一判据）。
// - 日期用 M3 DatePickerDialog（系统日历，自带月份切换、无障碍与输入模式）。
// 顶部"实时预测"卡片保留：它是这一页的 expressive 焦点，用 primaryContainer 承载
// 下次经期日期与倒计时，用户改步进器时这里立即跟着变。
//
// 自适应：窄窗单列（标题 → 预测 → 表单 → CTA）；≥600dp 双列
// （左 = 标题 + 预测常驻，右 = 表单 + CTA），一屏放尽。
// ============================================================================

private const val DEFAULT_CYCLE = 28
private const val DEFAULT_PERIOD = 5

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InitialSetupM3Screen(
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InitialSetupViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.resetState() }
    val setupData by viewModel.setupData.collectAsStateWithLifecycle()
    val onCompleteEvent by viewModel.onComplete.collectAsStateWithLifecycle()
    LaunchedEffect(onCompleteEvent) {
        if (onCompleteEvent) onComplete()
    }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                val wide = maxWidth >= 600.dp
                val compactHeight = maxHeight < 480.dp
                // 滑杆的实时值：拖动只改本地（预测卡跟着变），松手才写库——
                // 一页里拖动几十次而每次都落库没有必要
                var cycle by remember { mutableIntStateOf(setupData.cycleLength ?: DEFAULT_CYCLE) }
                var period by remember { mutableIntStateOf(setupData.periodLength ?: DEFAULT_PERIOD) }
                val selectedDate = setupData.lastPeriodStartDate
                val dateText = selectedDate?.let {
                    formatSetupDate(it, LocalConfiguration.current.locales[0])
                }

                if (wide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            SetupHeader(onSkip = { viewModel.skip() })
                            Spacer(modifier = Modifier.height(24.dp))
                            PredictionSummary(
                                startDate = selectedDate,
                                cycleLength = cycle,
                                periodLength = period,
                                compact = compactHeight
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                        ) {
                            SetupForm(
                                dateText = dateText,
                                hasDate = selectedDate != null,
                                cycle = cycle,
                                period = period,
                                onDateClick = { showDatePicker = true },
                                onClearDate = { viewModel.clearLastPeriodStartDate() },
                                onCycleChange = { cycle = it },
                                onCycleCommit = viewModel::updateCycleLength,
                                onPeriodChange = { period = it },
                                onPeriodCommit = viewModel::updatePeriodLength
                            )
                            SetupCta(onComplete = viewModel::onComplete)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                        ) {
                            SetupHeader(onSkip = { viewModel.skip() })
                            Spacer(modifier = Modifier.height(20.dp))
                            PredictionSummary(
                                startDate = selectedDate,
                                cycleLength = cycle,
                                periodLength = period
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            SetupForm(
                                dateText = dateText,
                                hasDate = selectedDate != null,
                                cycle = cycle,
                                period = period,
                                onDateClick = { showDatePicker = true },
                                onClearDate = { viewModel.clearLastPeriodStartDate() },
                                onCycleChange = { cycle = it },
                                onCycleCommit = viewModel::updateCycleLength,
                                onPeriodChange = { period = it },
                                onPeriodCommit = viewModel::updatePeriodLength
                            )
                            SetupCta(onComplete = viewModel::onComplete)
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        SetupDatePickerDialog(
            selected = setupData.lastPeriodStartDate,
            onSelect = {
                viewModel.updateLastPeriodStartDate(it)
                showDatePicker = false
            },
            onClear = {
                viewModel.clearLastPeriodStartDate()
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun SetupHeader(onSkip: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(modifier = Modifier.weight(1f))
            TextButton(
                onClick = onSkip,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(R.string.setup_skip))
            }
        }
        Text(
            text = stringResource(R.string.setup_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.setup_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * 实时预测卡：这一页唯一的 expressive 焦点。
 * 没有日期时用"选择日期后显示"占位；有日期时给下次经期日期 + 倒计时。
 */
@Composable
private fun PredictionSummary(
    startDate: LocalDate?,
    cycleLength: Int,
    periodLength: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(modifier = Modifier.padding(if (compact) 18.dp else 24.dp)) {
            Text(
                text = stringResource(R.string.setup_hero_kicker),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (startDate == null) {
                Text(
                    text = stringResource(R.string.setup_hero_no_date),
                    style = if (compact) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = if (compact) 8.dp else 12.dp)
                )
                Text(
                    text = stringResource(R.string.setup_hero_note_general),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                val nextStart = startDate.plusDays(cycleLength.toLong())
                val today = LocalDate.now()
                val daysUntil = ChronoUnit.DAYS.between(today, nextStart)
                Text(
                    text = formatSetupDate(nextStart, LocalConfiguration.current.locales[0]),
                    style = if (compact) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = if (daysUntil >= 0) {
                        stringResource(
                            R.string.setup_hero_note_days,
                            daysUntil.toInt(),
                            periodLength
                        )
                    } else {
                        stringResource(R.string.setup_hero_note_general)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SetupForm(
    dateText: String?,
    hasDate: Boolean,
    cycle: Int,
    period: Int,
    onDateClick: () -> Unit,
    onClearDate: () -> Unit,
    onCycleChange: (Int) -> Unit,
    onCycleCommit: (Int) -> Unit,
    onPeriodChange: (Int) -> Unit,
    onPeriodCommit: (Int) -> Unit
) {
    val unit = stringResource(R.string.setup_unit_days)
    M3SettingsSection {
        M3SettingRow(
            title = stringResource(R.string.setup_last_period_label),
            // 日期放 supporting（标题下方）而不是尾部 value：英文标题本身就占两行，
            // 尾值会把标题挤成三行
            supporting = dateText ?: stringResource(R.string.setup_date_placeholder),
            icon = Icons.Rounded.CalendarMonth,
            container = MaterialTheme.colorScheme.tertiaryContainer,
            onIcon = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = onDateClick
        )
        M3SettingDivider()
        M3SliderRow(
            label = stringResource(R.string.setup_cycle_length_label),
            value = cycle,
            range = 21..35,
            valueText = "$cycle $unit",
            onValueChange = onCycleChange,
            onValueChangeFinished = { onCycleCommit(cycle) }
        )
        M3SettingDivider()
        M3SliderRow(
            label = stringResource(R.string.setup_period_length_label),
            value = period,
            range = 3..7,
            valueText = "$period $unit",
            onValueChange = onPeriodChange,
            onValueChangeFinished = { onPeriodCommit(period) }
        )
    }
    Text(
        text = stringResource(R.string.setup_optional_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
    if (hasDate) {
        // 清除是"针对日期"的次要动作：靠右收在表单下方，不与左侧说明混成一条
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onClearDate,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(R.string.setup_sheet_clear))
            }
        }
    }
}

@Composable
private fun SetupCta(onComplete: () -> Unit) {
    Button(
        onClick = onComplete,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp)
            .height(56.dp)
    ) {
        Text(
            text = stringResource(R.string.setup_done),
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        )
    }
}

/** 日期选择：M3 DatePickerDialog（UTC 毫秒 ↔ LocalDate 互转） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupDatePickerDialog(
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onSelect(LocalDate.ofEpochDay(millis / 86_400_000L))
                    }
                }
            ) {
                Text(text = stringResource(R.string.set_confirm))
            }
        },
        dismissButton = {
            Row {
                if (selected != null) {
                    TextButton(onClick = onClear) {
                        Text(text = stringResource(R.string.setup_sheet_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.set_cancel))
                }
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@Preview(showBackground = true, name = "初始设置 · M3E")
@Composable
private fun InitialSetupM3Preview() {
    PeriodVibeTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(20.dp)) {
                SetupHeader(onSkip = {})
                Spacer(modifier = Modifier.height(20.dp))
                PredictionSummary(
                    startDate = LocalDate.now().minusDays(10),
                    cycleLength = 28,
                    periodLength = 5
                )
            }
        }
    }
}

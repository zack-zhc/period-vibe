package com.example.periodvibe.ui.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.periodvibe.R
import com.example.periodvibe.ui.applock.PIN_LENGTH
import com.example.periodvibe.ui.applock.PinDotRow
import com.example.periodvibe.ui.applock.PinKeyboard
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.utils.AppUtils
import java.time.LocalTime

// 对话框/Sheet 统一 28dp 大圆角（与设置卡同族）
private val DlgShape = RoundedCornerShape(28.dp)
private val SheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
// Sheet 内头部卡圆角（iOS 分组卡同族 22dp）
private val SheetCardShape = RoundedCornerShape(22.dp)

// ======================= Dialogs =======================

@Composable
fun CycleParametersDialog(
    cycleLength: Int,
    periodLength: Int,
    cycleLengthRange: IntRange,
    periodLengthRange: IntRange,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    var cycleLengthText by rememberSaveable { mutableStateOf(cycleLength.toString()) }
    var periodLengthText by rememberSaveable { mutableStateOf(periodLength.toString()) }
    var cycleLengthError by rememberSaveable { mutableStateOf(false) }
    var periodLengthError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = { Text(stringResource(R.string.dlg_cycle_parameters_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column {
                OutlinedTextField(
                    value = cycleLengthText,
                    onValueChange = { value ->
                        // 只保留数字，允许任意中间输入，确认时才做范围校验
                        cycleLengthText = value.filter { it.isDigit() }
                        cycleLengthError = false
                    },
                    label = { Text(stringResource(R.string.dlg_cycle_length_label, cycleLengthRange.toString())) },
                    isError = cycleLengthError,
                    supportingText = if (cycleLengthError) {
                        { Text(stringResource(R.string.dlg_range_input_error, cycleLengthRange.toString())) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = periodLengthText,
                    onValueChange = { value ->
                        periodLengthText = value.filter { it.isDigit() }
                        periodLengthError = false
                    },
                    label = { Text(stringResource(R.string.dlg_period_length_label, periodLengthRange.toString())) },
                    isError = periodLengthError,
                    supportingText = if (periodLengthError) {
                        { Text(stringResource(R.string.dlg_range_input_error, periodLengthRange.toString())) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppSpacing.lg)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cycle = cycleLengthText.toIntOrNull()
                    val period = periodLengthText.toIntOrNull()
                    cycleLengthError = cycle == null || cycle !in cycleLengthRange
                    periodLengthError = period == null || period !in periodLengthRange
                    if (!cycleLengthError && !periodLengthError && cycle != null && period != null) {
                        onConfirm(cycle, period)
                    }
                }
            ) {
                Text(stringResource(R.string.set_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationTimeDialog(
    time: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit
) {
    val timePickerState = remember {
        TimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = { Text(stringResource(R.string.dlg_notification_time_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                TimePicker(
                    state = timePickerState
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
            }) {
                Text(stringResource(R.string.set_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    )
}

@Composable
fun ClearDataConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = { Text(stringResource(R.string.dlg_clear_data_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Text(stringResource(R.string.dlg_clear_data_message))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm
            ) {
                Text(
                    stringResource(R.string.dlg_confirm_clear),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportConfirmationDialog(
    cycleCount: Int,
    recordCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (com.example.periodvibe.ui.settings.ImportMode) -> Unit,
    fileName: String? = null,
    warnings: List<String> = emptyList()
) {
    var selectedMode by rememberSaveable {
        mutableStateOf(com.example.periodvibe.ui.settings.ImportMode.OVERWRITE)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = { Text(stringResource(R.string.dlg_import_confirm_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column {
                // 待导入文件信息行
                if (fileName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                }
                Text(
                    stringResource(R.string.dlg_import_summary, cycleCount, recordCount)
                )
                Spacer(modifier = Modifier.height(AppSpacing.lg))
                Text(
                    stringResource(R.string.dlg_import_mode_title),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val modes = listOf(
                        com.example.periodvibe.ui.settings.ImportMode.OVERWRITE to stringResource(R.string.dlg_import_mode_overwrite),
                        com.example.periodvibe.ui.settings.ImportMode.MERGE to stringResource(R.string.dlg_import_mode_merge)
                    )
                    modes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = modes.size
                            )
                        ) {
                            Text(label)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Text(
                    when (selectedMode) {
                        com.example.periodvibe.ui.settings.ImportMode.OVERWRITE ->
                            stringResource(R.string.dlg_import_overwrite_hint)
                        com.example.periodvibe.ui.settings.ImportMode.MERGE ->
                            stringResource(R.string.dlg_import_merge_hint)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // 预览阶段已发现的解析警告（如部分 CSV 行被跳过）
                if (warnings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    Text(
                        text = stringResource(
                            R.string.set_import_warnings,
                            warnings.joinToString("\n")
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedMode) }
            ) {
                // 覆盖模式会删除现有数据，确认按钮用危险色提醒
                Text(
                    stringResource(R.string.dlg_confirm_import),
                    color = if (selectedMode == com.example.periodvibe.ui.settings.ImportMode.OVERWRITE) {
                        MaterialTheme.colorScheme.error
                    } else {
                        Color.Unspecified
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    )
}

@Composable
fun ResultDialog(
    success: Boolean,
    message: String,
    successTitle: String,
    failureTitle: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(
                    imageVector = if (success) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = if (success) successTitle else failureTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_confirm))
            }
        }
    )
}

@Composable
fun ImportResultDialog(
    success: Boolean,
    message: String,
    onDismiss: () -> Unit
) {
    ResultDialog(
        success = success,
        message = message,
        successTitle = stringResource(R.string.dlg_import_success_title),
        failureTitle = stringResource(R.string.dlg_import_failure_title),
        onDismiss = onDismiss
    )
}

@Composable
fun ExportResultDialog(
    success: Boolean,
    message: String,
    onDismiss: () -> Unit,
    onShare: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
                Icon(
                    imageVector = if (success) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    stringResource(
                        if (success) R.string.dlg_export_success_title
                        else R.string.dlg_export_failure_title
                    )
                )
            }
        },
        text = { Text(message) },
        confirmButton = {
            // 成功且有可分享文件时提供分享入口，同时保留关闭
            if (success && onShare != null) {
                TextButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                    Text(stringResource(R.string.dlg_export_share))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_confirm))
            }
        }
    )
}

@Composable
private fun ExportFormatOption(
    icon: ImageVector,
    title: String,
    hint: String,
    recommended: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (recommended) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.dlg_export_recommended),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = AppSpacing.sm, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ExportFormatDialog(
    onDismiss: () -> Unit,
    onFormatSelected: (com.example.periodvibe.data.exportimport.ExportFormat) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = { Text(stringResource(R.string.dlg_export_format_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                ExportFormatOption(
                    icon = Icons.Rounded.DataObject,
                    title = stringResource(R.string.dlg_export_format_json),
                    hint = stringResource(R.string.dlg_export_format_json_hint),
                    recommended = true,
                    onClick = { onFormatSelected(com.example.periodvibe.data.exportimport.ExportFormat.JSON) }
                )
                ExportFormatOption(
                    icon = Icons.Rounded.TableChart,
                    title = stringResource(R.string.dlg_export_format_csv),
                    hint = stringResource(R.string.dlg_export_format_csv_hint),
                    onClick = { onFormatSelected(com.example.periodvibe.data.exportimport.ExportFormat.CSV) }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    )
}

@Composable
fun AboutDialog(
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val versionName = remember { AppUtils.getVersionName(context) }
    // 真实应用图标（自适应图标），与系统"应用信息"页一致的观感
    val appIcon = remember {
        context.packageManager.getApplicationIcon(context.packageName)
            .toBitmap()
            .asImageBitmap()
    }

    // Dialog 窗口会用自身 view context 覆盖本地化 LocalContext，窗口内 stringResource
    // 不跟随应用语言；文本在窗口外解析后再传入弹窗
    val appNameText = stringResource(R.string.app_name)
    val versionText = stringResource(R.string.set_version_format, versionName)
    val descriptionText = stringResource(R.string.set_about_description)
    val cyclePredictionText = stringResource(R.string.set_feature_cycle_prediction)
    val smartRemindersText = stringResource(R.string.set_feature_smart_reminders)
    val privacyText = stringResource(R.string.set_feature_privacy)
    val dataExportText = stringResource(R.string.set_feature_data_export)
    val closeText = stringResource(R.string.set_close)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DlgShape,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    bitmap = appIcon,
                    // 图标旁紧邻应用名文本，属装饰性元素，避免无障碍重复朗读
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(MaterialTheme.shapes.small)
                )
                Spacer(modifier = Modifier.width(AppSpacing.lg))
                Column {
                    Text(
                        text = appNameText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = versionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AboutFeatureItem(
                    icon = Icons.Rounded.CalendarMonth,
                    text = cyclePredictionText
                )
                AboutFeatureItem(
                    icon = Icons.Rounded.Notifications,
                    text = smartRemindersText
                )
                AboutFeatureItem(
                    icon = Icons.Rounded.Lock,
                    text = privacyText
                )
                AboutFeatureItem(
                    icon = Icons.Rounded.FileDownload,
                    text = dataExportText
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(closeText)
            }
        }
    )
}

@Composable
private fun AboutFeatureItem(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ======================= 验证 PIN 全屏 Sheet =======================

/**
 * 验证当前 PIN（关闭应用锁场景）。验证通过回调 [onVerified]，失败提示并清空可重试。
 * 与 PIN 设置一致的全屏 ModalBottomSheet 样式。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyPinSheet(
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val wrongPinText = stringResource(R.string.applock_wrong_pin)

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SheetTopShape,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // 头部 tonal 卡（统一圆角 + 发丝边）：主题色 tonal 底（跟随浅/深主题），主题色盾牌 + 主色标题 + 说明
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            Surface(
                shape = SheetCardShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.22f else 0.10f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.md))
                    Column {
                        Text(
                            text = stringResource(R.string.set_verify_pin_title),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(AppSpacing.xxs))
                        Text(
                            text = stringResource(R.string.set_verify_pin_message),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.lg))
            PinDotRow(entered = pin.length)
            Spacer(modifier = Modifier.height(AppSpacing.lg))
            Box(modifier = Modifier.height(AppSpacing.xl)) {
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.lg))
            PinKeyboard(
                onNumberClick = { digit ->
                    if (pin.length < PIN_LENGTH) {
                        pin += digit
                        if (pin.length == PIN_LENGTH) {
                            if (verify(pin)) {
                                onVerified()
                            } else {
                                error = wrongPinText
                                pin = ""
                            }
                        }
                    }
                },
                onBackspaceClick = { pin = pin.dropLast(1) }
            )
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    }
}

// ======================= Preview =======================

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "应用介绍弹窗 - 原生样式", apiLevel = 34)
@Composable
private fun AboutDialogPreview() {
    com.example.periodvibe.ui.theme.PeriodVibeTheme {
        AboutDialog(onDismiss = { })
    }
}

package com.example.periodvibe.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.periodvibe.R
import com.example.periodvibe.ui.applock.PIN_LENGTH
import com.example.periodvibe.ui.applock.PinDotRow
import com.example.periodvibe.ui.applock.PinKeyboard
import com.example.periodvibe.ui.applock.pinDotShake
import com.example.periodvibe.ui.applock.rememberPinDotShake
import com.example.periodvibe.ui.components.IosAlert
import com.example.periodvibe.ui.components.IosFormSheet
import com.example.periodvibe.ui.components.railContentStartInset
import com.example.periodvibe.ui.components.railSheetCenterOffset
import com.example.periodvibe.ui.components.rememberIosFormSheetState
import com.example.periodvibe.ui.components.IosAlertAction
import com.example.periodvibe.ui.components.IosAlertHairline
import com.example.periodvibe.ui.components.IosAlertRole
import com.example.periodvibe.ui.components.IosConfirmAlert
import com.example.periodvibe.ui.components.IosInfoAlert
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.SecondaryDark
import com.example.periodvibe.ui.theme.SecondaryLight
import com.example.periodvibe.ui.theme.SegPillDark
import com.example.periodvibe.ui.theme.SegPillLight
import com.example.periodvibe.ui.theme.SegTrackDark
import com.example.periodvibe.ui.theme.SegTrackLight
import com.example.periodvibe.ui.theme.SysIndigoDark
import com.example.periodvibe.ui.theme.SysIndigoLight
import com.example.periodvibe.ui.theme.SysOrangeDark
import com.example.periodvibe.ui.theme.SysOrangeLight
import com.example.periodvibe.ui.theme.SysTealDark
import com.example.periodvibe.ui.theme.SysTealLight
import kotlinx.coroutines.launch
import com.example.periodvibe.utils.AppUtils
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.roundToInt

// 对话框/Sheet 统一 28dp 大圆角（与设置卡同族）
private val DlgShape = RoundedCornerShape(28.dp)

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
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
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
            TextButton(
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                onClick = onDismiss
            ) {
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
            TextButton(
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                onClick = {
                    onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
                }
            ) {
                Text(stringResource(R.string.set_confirm))
            }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                onClick = onDismiss
            ) {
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
    IosConfirmAlert(
        title = stringResource(R.string.dlg_clear_data_title),
        message = stringResource(R.string.dlg_clear_data_message),
        confirmText = stringResource(R.string.dlg_confirm_clear),
        cancelText = stringResource(R.string.set_cancel),
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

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

    IosConfirmAlert(
        title = stringResource(R.string.dlg_import_confirm_title),
        message = stringResource(R.string.dlg_import_summary, cycleCount, recordCount),
        confirmText = stringResource(R.string.dlg_confirm_import),
        cancelText = stringResource(R.string.set_cancel),
        // 覆盖模式会删除现有数据，确认按钮用危险色提醒
        destructive = selectedMode == com.example.periodvibe.ui.settings.ImportMode.OVERWRITE,
        onConfirm = { onConfirm(selectedMode) },
        onDismiss = onDismiss,
        width = 300.dp,
        content = {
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
                stringResource(R.string.dlg_import_mode_title),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            IosTwoChoiceSegmented(
                selectedIndex = if (selectedMode == com.example.periodvibe.ui.settings.ImportMode.OVERWRITE) 0 else 1,
                labels = listOf(
                    stringResource(R.string.dlg_import_mode_overwrite),
                    stringResource(R.string.dlg_import_mode_merge)
                ),
                onSelect = { index ->
                    selectedMode = if (index == 0) {
                        com.example.periodvibe.ui.settings.ImportMode.OVERWRITE
                    } else {
                        com.example.periodvibe.ui.settings.ImportMode.MERGE
                    }
                }
            )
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
    )
}

// iOS 分段控件（导入模式二选一）：灰 track + 实底滑块弹簧滑动（与统计页同源令牌）
@Composable
private fun IosTwoChoiceSegmented(
    selectedIndex: Int,
    labels: List<String>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillFraction by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.8f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "segPillFraction"
    )
    // offset 的 lambda 是 Density 作用域拿不到自身尺寸，先记下 track 实测宽再算滑块位移
    var trackWidthPx by remember { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .onSizeChanged { trackWidthPx = it.width }
            .clip(RoundedCornerShape(9.dp))
            .background(if (isDark) SegTrackDark else SegTrackLight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.5f)
                // 滑块占半宽，最大位移为 track 宽的一半
                .offset { IntOffset((pillFraction * trackWidthPx / 2f).roundToInt(), 0) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (isDark) SegPillDark else SegPillLight)
            )
        }
        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelect(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        fontWeight = if (index == selectedIndex) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        },
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun ResultDialog(
    success: Boolean,
    message: String,
    successTitle: String,
    failureTitle: String,
    onDismiss: () -> Unit
) {
    IosInfoAlert(
        title = if (success) successTitle else failureTitle,
        message = message,
        dismissText = stringResource(R.string.set_confirm),
        onDismiss = onDismiss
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
    IosAlert(
        title = stringResource(
            if (success) R.string.dlg_export_success_title
            else R.string.dlg_export_failure_title
        ),
        message = message,
        onDismissRequest = onDismiss,
        actions = if (success && onShare != null) {
            // 成功且有可分享文件时提供分享入口（右首选加粗），同时保留关闭
            listOf(
                IosAlertAction(
                    text = stringResource(R.string.set_confirm),
                    onClick = onDismiss,
                    role = IosAlertRole.Cancel
                ),
                IosAlertAction(
                    text = stringResource(R.string.dlg_export_share),
                    onClick = onShare
                )
            )
        } else {
            listOf(IosAlertAction(text = stringResource(R.string.set_confirm), onClick = onDismiss))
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
        shape = RoundedCornerShape(10.dp),
        // 警示卡为白/深灰卡面，选项行用高一级表面色形成 inset 分组观感
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                tint = MaterialTheme.colorScheme.secondary,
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
    IosAlert(
        title = stringResource(R.string.dlg_export_format_title),
        onDismissRequest = onDismiss,
        width = 300.dp,
        content = {
            ExportFormatOption(
                icon = Icons.Rounded.DataObject,
                title = stringResource(R.string.dlg_export_format_json),
                hint = stringResource(R.string.dlg_export_format_json_hint),
                recommended = true,
                onClick = { onFormatSelected(com.example.periodvibe.data.exportimport.ExportFormat.JSON) }
            )
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            ExportFormatOption(
                icon = Icons.Rounded.TableChart,
                title = stringResource(R.string.dlg_export_format_csv),
                hint = stringResource(R.string.dlg_export_format_csv_hint),
                onClick = { onFormatSelected(com.example.periodvibe.data.exportimport.ExportFormat.CSV) }
            )
        },
        actions = listOf(
            IosAlertAction(
                text = stringResource(R.string.set_cancel),
                onClick = onDismiss,
                role = IosAlertRole.Cancel
            )
        )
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

    IosInfoAlert(
        title = appNameText,
        message = versionText,
        dismissText = closeText,
        onDismiss = onDismiss,
        width = 300.dp,
        headerIcon = {
            Image(
                bitmap = appIcon,
                // 图标旁紧邻应用名文本，属装饰性元素，避免无障碍重复朗读
                contentDescription = null,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        },
        content = {
            Column {
                // 产品简介居中（macOS"关于本机"式头部），与标题/版本同轴
                Text(
                    text = descriptionText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                )
                // 能力清单 = iOS inset 分组列表：系统色瓷贴图标 + 文本对齐发丝分隔
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    AboutFeatureItem(
                        icon = Icons.Rounded.CalendarMonth,
                        tileColor = if (isDark) SysIndigoDark else SysIndigoLight,
                        text = cyclePredictionText
                    )
                    AboutFeatureSeparator()
                    AboutFeatureItem(
                        icon = Icons.Rounded.Notifications,
                        tileColor = if (isDark) SysOrangeDark else SysOrangeLight,
                        text = smartRemindersText
                    )
                    AboutFeatureSeparator()
                    AboutFeatureItem(
                        icon = Icons.Rounded.Lock,
                        tileColor = if (isDark) SecondaryDark else SecondaryLight,
                        text = privacyText
                    )
                    AboutFeatureSeparator()
                    AboutFeatureItem(
                        icon = Icons.Rounded.FileDownload,
                        tileColor = if (isDark) SysTealDark else SysTealLight,
                        text = dataExportText
                    )
                }
            }
        }
    )
}

// 分组行：26dp 系统色瓷贴（白图标）+ 14sp 标签，44dp 行高（iOS 列表同族）
@Composable
private fun AboutFeatureItem(
    icon: ImageVector,
    tileColor: Color,
    text: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(tileColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// 分组内发丝分隔：前缘对齐文本起点（12 内边距 + 26 瓷贴 + 10 间距）
@Composable
private fun AboutFeatureSeparator() {
    IosAlertHairline(modifier = Modifier.padding(start = 48.dp))
}

// ======================= 验证 PIN 抽屉 =======================

/**
 * 验证当前 PIN（关闭应用锁场景）。验证通过回调 [onVerified]，失败提示并清空可重试。
 * 与 PIN 设置抽屉同族（design-preview/settings-adaptive-preview.html）：竖屏底部抽屉 /
 * 横屏限宽 600 / 平板居中 form sheet 三形态；面板题 + 点阵 + 裸键盘 + 取消胶囊，
 * 内容包裹高度不撑满全屏（遮罩与圆角顶可见）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyPinSheet(
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit,
    metrics: SettingsMetrics = SettingsMetrics.Default
) {
    val scope = rememberCoroutineScope()
    if (metrics.useCenteredFormSheet) {
        val formState = rememberIosFormSheetState()
        // Rail 常驻后宽屏居中基准 = 内容区（Rail 之外），遮罩仍盖满全窗
        IosFormSheet(
            state = formState,
            onDismissRequest = onDismiss,
            contentStartInset = railContentStartInset()
        ) {
            VerifyPinContent(
                metrics = metrics,
                verify = verify,
                onVerified = {
                    scope.launch { formState.hide() }.invokeOnCompletion {
                        if (formState.isClosed) onVerified()
                    }
                },
                onCancel = {
                    scope.launch { formState.hide() }.invokeOnCompletion {
                        if (formState.isClosed) onDismiss()
                    }
                }
            )
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            // 宽屏限宽 600 居中在内容区（同 PIN 设置抽屉，Rail 常驻后按 Rail 补偿）；
            // 不给 ModalBottomSheet 挂 fillMaxSize——modifier 作用于面板 Surface
            // 会把抽屉撑成整屏高
            sheetMaxWidth = metrics.bottomSheetMaxWidth,
            modifier = if (metrics.isWide) Modifier.railSheetCenterOffset() else Modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            VerifyPinContent(
                metrics = metrics,
                verify = verify,
                onVerified = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onVerified() }
                },
                onCancel = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                }
            )
        }
    }
}

// 抽屉内容：面板题（验证标题 + 说明）+ 点阵 + 错误位 + 裸键盘 + 取消胶囊（预览竖屏 .sheet 构图）
@Composable
private fun VerifyPinContent(
    metrics: SettingsMetrics,
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onCancel: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    // iOS 式 tips：错码就地顶替副题行转红（非独立错误行），重输第一位恢复
    var error by remember { mutableStateOf<String?>(null) }
    // 取消胶囊底 = seg-track 令牌（预览 .pin-cancel 同值），非 surfaceVariant 洗白
    val cancelBg = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) SegTrackDark else SegTrackLight
    val wrongTip = stringResource(R.string.pin_error_verify)
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()

    // 头部（面板题 + 点阵 + 错误位）在竖排 / 横排两种构图中复用，
    // 与 PinSetupScreen 同结构：横屏左文右键盘一行放尽，竖屏/平板纵向堆叠
    val pinHead = @Composable { horizontal: Boolean ->
        Column(
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.set_verify_pin_title),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            // 副题行 = 解释位兼错误位：错码时就地转红顶替（200ms 交叉淡入），不新增占位行
            val subColor by animateColorAsState(
                targetValue = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
                label = "verifySubTip"
            )
            Text(
                text = error ?: stringResource(R.string.set_verify_pin_message),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = if (error != null) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = subColor,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            PinDotRow(entered = pin.length, modifier = Modifier.pinDotShake(shake))
        }
    }
    val keyboard = @Composable {
        PinKeyboard(
            keySizeCap = metrics.pinKeySize,
            keySpacing = metrics.pinKeySpacing,
            bareKeys = true,
            onNumberClick = { digit ->
                // 重新输入第一位：红 tips 恢复灰副题
                if (error != null && pin.isEmpty()) error = null
                if (pin.length < PIN_LENGTH) {
                    pin += digit
                    if (pin.length == PIN_LENGTH) {
                        if (verify(pin)) {
                            onVerified()
                        } else {
                            error = wrongTip
                            pin = ""
                            scope.launch { shake.play() }
                        }
                    }
                }
            },
            onBackspaceClick = { pin = pin.dropLast(1) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        if (metrics.pinHorizontalLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) { pinHead(true) }
                keyboard()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                pinHead(false)
                Spacer(modifier = Modifier.height(16.dp))
                keyboard()
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(cancelBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel
                )
                .padding(vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.set_cancel),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary
            )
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

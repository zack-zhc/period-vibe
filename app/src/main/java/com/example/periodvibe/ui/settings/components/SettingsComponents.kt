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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.periodvibe.ui.glass.AdaptiveSheet
import com.example.periodvibe.ui.glass.AppFormFactor
import com.example.periodvibe.ui.glass.IosTwoChoiceSegmented
import com.example.periodvibe.ui.glass.SheetDragHandleStyle
import com.example.periodvibe.ui.glass.SheetGlassCloseButton
import com.example.periodvibe.ui.components.PinGateLayout
import com.example.periodvibe.ui.glass.IosAlert
import com.example.periodvibe.ui.glass.IosAlertActionButton
import com.example.periodvibe.ui.glass.IosAlertActionsPair
import com.example.periodvibe.ui.glass.IosAlertHairline
import com.example.periodvibe.ui.glass.IosAlertInnerRadius
import com.example.periodvibe.ui.glass.IosAlertRole
import com.example.periodvibe.ui.glass.IosConfirmAlert
import com.example.periodvibe.ui.glass.IosInfoAlert
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.theme.AppSpacing
import kotlinx.coroutines.launch
import com.example.periodvibe.utils.AppUtils
import java.time.LocalTime
import kotlin.math.roundToInt
import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.extendedColors

// 对话框/Sheet 统一 28dp 圆角（弹层自有的一档，对应 FlClash 的 sheet 圆角 xxl=28；
// 不随列表卡的 24，也不是内容卡的 34/32）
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
            {
                IosAlertActionsPair(
                    first = {
                        IosAlertActionButton(
                            text = stringResource(R.string.set_confirm),
                            onClick = onDismiss,
                            role = IosAlertRole.Cancel
                        )
                    },
                    second = {
                        IosAlertActionButton(
                            text = stringResource(R.string.dlg_export_share),
                            onClick = onShare
                        )
                    }
                )
            }
        } else {
            { IosAlertActionButton(text = stringResource(R.string.set_confirm), onClick = onDismiss) }
        }
    )
}

// 导出格式选项卡（iOS inset 分组行）：
// 图标与标题首行光学对齐；「推荐」徽标与标题同行、描述独占整行。
// 徽标曾放在行尾，把描述压到约 110dp——英文会逐字换行（Recommended 断成 "Recommend/ed"），
// 这是本次优化的直接成因，故徽标不再与描述抢宽度。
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
        shape = RoundedCornerShape(IosAlertInnerRadius),
        // 警示卡为白/深灰卡面，选项行用高一级表面色形成 inset 分组观感
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.md),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                // 与标题首行光学对齐（整行居中会让多行描述的卡片图标偏下）
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.2).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // fill = false：标题只占自身宽度，徽标紧贴其后而不是被推到行尾
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (recommended) {
                        RecommendedBadge()
                    }
                }
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        }
    }
}

/** 「推荐」胶囊徽标：单行不换行，弱底强字 */
@Composable
private fun RecommendedBadge() {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Text(
            text = stringResource(R.string.dlg_export_recommended),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.sp
            ),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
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
        actions = {
            IosAlertActionButton(
                text = stringResource(R.string.set_cancel),
                onClick = onDismiss,
                role = IosAlertRole.Cancel
            )
        }
    )
}

// ============================================================================
// 应用介绍弹窗（设置 → 关于 → 应用介绍）
//
// 一张"应用名片"式的卡，自上而下：
//   1. 图标 —— 64dp（形随设备图标蒙版：圆形 / 方形），背后一层 96dp 的主色径向柔光
//      （只做衬底，不占视觉重量）；
//   2. 应用名（21sp Bold）+ 一行元信息「v1.53.0 · 本地存储」（12sp 二级字）。
//      原先版本号与"本地存储"是两枚药丸（主色实底粉 + 浅灰底），一艳一淡、轻重不等，
//      在 300dp 的卡里像两枚来路不同的标签；并成一行后头部只剩图标 / 名字 / 元信息三档；
//   3. 一句话简介（居中、二级字、行高放宽）；
//   4. 能力清单：小节眉题（与设置分组头同口径：大写、11sp、SemiBold、0.6 字距、三级标签色）
//      + 圆角分组，每行 = 28dp 淡色瓷贴（同色 14% 底 + 同色字形）+ 标题 / 一句说明。
//      原先瓷贴是系统色实底 + 白图标，四行四色整块铺开像调色盘，还和品牌粉对撞；
//      改淡底同色字形后仍能靠颜色区分，但不抢内容的眼。
// 外壳仍是本应用的 iOS 信息弹窗（[IosInfoAlert]），所以玻璃卡面、两层投影、动作药丸都不变；
// 关闭钮沿用动作默认档（systemBlue 实底），不再在卡里另起第三种主色。
// ============================================================================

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
    val metaText = stringResource(R.string.set_version_prefix, versionName) +
        "  ·  " + stringResource(R.string.set_about_pill_local)
    val descriptionText = stringResource(R.string.set_about_description)
    val featuresTitle = stringResource(R.string.set_about_features)
    val cyclePredictionText = stringResource(R.string.set_feature_cycle_prediction)
    val cyclePredictionSub = stringResource(R.string.set_feature_cycle_prediction_sub)
    val smartRemindersText = stringResource(R.string.set_feature_smart_reminders)
    val smartRemindersSub = stringResource(R.string.set_feature_smart_reminders_sub)
    val privacyText = stringResource(R.string.set_feature_privacy)
    val privacySub = stringResource(R.string.set_feature_privacy_sub)
    val dataExportText = stringResource(R.string.set_feature_data_export)
    val dataExportSub = stringResource(R.string.set_feature_data_export_sub)
    val closeText = stringResource(R.string.set_close)

    IosInfoAlert(
        title = appNameText,
        // 应用名改由 titleContent 承担（21sp 大字号，警示框标题口径是 17sp）
        message = null,
        dismissText = closeText,
        onDismiss = onDismiss,
        // 内容卡不是警示框（272dp），比它宽一档才放得下"标题 + 一句说明"两行
        width = 320.dp,
        // 关于页保留"macOS 关于本机"式居中头（与居中简介同轴）；其余警示框走左对齐新样式
        headerAlignment = Alignment.CenterHorizontally,
        titleContent = {
            AboutCardHeader(
                icon = appIcon,
                name = appNameText,
                meta = metaText,
                tagline = descriptionText
            )
        },
        content = {
            Column {
                // 小节眉题：与设置分组头同口径（大写、11sp、SemiBold、0.6 字距、三级标签色）
                Text(
                    text = featuresTitle.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp
                    ),
                    color = textFaint(),
                    modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp)
                )
                // 能力清单 = iOS inset 分组列表：淡色瓷贴图标 + 标题 / 说明两行 + 发丝分隔
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(IosAlertInnerRadius))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    AboutFeatureItem(
                        icon = Icons.Rounded.CalendarMonth,
                        tileColor = extendedColors.sysIndigo,
                        title = cyclePredictionText,
                        subtitle = cyclePredictionSub
                    )
                    AboutFeatureSeparator()
                    AboutFeatureItem(
                        icon = Icons.Rounded.Notifications,
                        tileColor = extendedColors.sysOrange,
                        title = smartRemindersText,
                        subtitle = smartRemindersSub
                    )
                    AboutFeatureSeparator()
                    AboutFeatureItem(
                        icon = Icons.Rounded.Lock,
                        tileColor = MaterialTheme.colorScheme.secondary,
                        title = privacyText,
                        subtitle = privacySub
                    )
                    AboutFeatureSeparator()
                    AboutFeatureItem(
                        icon = Icons.Rounded.FileDownload,
                        tileColor = extendedColors.sysTeal,
                        title = dataExportText,
                        subtitle = dataExportSub
                    )
                }
            }
        }
    )
}

/**
 * 关于卡头部：[图标][应用名][元信息][一句话简介]，整体居中、与下方分组同轴。
 *
 * 图标外的 96dp 圈只画一层主色径向柔光（0.18α → 透明），图标本体仍是 64dp：
 * 柔光把"名片"托起来，又不至于像一枚贴纸；不额外套灰底方片——
 * 原先那圈 80dp 的 raised surface 会让图标看起来缩在一片灰框里。
 */
@Composable
private fun AboutCardHeader(
    icon: ImageBitmap,
    name: String,
    meta: String,
    tagline: String
) {
    val glow = MaterialTheme.colorScheme.primary
    val iconShape = RoundedCornerShape(17.dp)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glow.copy(alpha = 0.18f), Color.Transparent),
                            center = center,
                            radius = size.minDimension / 2f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = icon,
                // 图标旁紧邻应用名文本，属装饰性元素，避免无障碍重复朗读
                contentDescription = null,
                // 只裁圆角、不加描边：自适应图标本身已带设备图标蒙版（圆形/方形随桌面），
                // 再套一圈自绘边框会在深色档露出一条与粉色图标不同形的方框
                modifier = Modifier
                    .size(64.dp)
                    .clip(iconShape)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        // 元信息行：版本 + 本地存储，一个分隔点隔开（纯文本，不再是两枚药丸）
        Text(
            text = meta,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                letterSpacing = 0.1.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tagline,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// 分组行：28dp 淡色瓷贴（同色 14% 底 + 同色字形）+ 标题 / 一句说明
@Composable
private fun AboutFeatureItem(
    icon: ImageVector,
    tileColor: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tileColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tileColor,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // 英文说明比中文长，允许折两行（原先单行会截成半句话）
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// 分组内发丝分隔：前缘对齐文本起点（12 内边距 + 28 瓷贴 + 10 间距）
@Composable
private fun AboutFeatureSeparator() {
    IosAlertHairline(modifier = Modifier.padding(start = 50.dp))
}

// ======================= 验证 PIN 抽屉 =======================

/**
 * 验证当前 PIN（关闭应用锁场景）。验证通过回调 [onVerified]，失败提示并清空可重试。
 * 与 PIN 设置抽屉同族（design-preview/settings-adaptive-preview.html）：竖屏底部抽屉 /
 * 横屏限宽 600 / 平板居中 form sheet 三形态；面板题 + 点阵 + 裸键盘 + 取消胶囊。
 * 竖屏高度与记录抽屉同档（满高，面板顶端停在状态栏下沿），表头贴顶、键盘沉卡底。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyPinSheet(
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit,
    metrics: SettingsMetrics = SettingsMetrics.Default
) {
    AdaptiveSheet(
        onDismissRequest = onDismiss,
        metrics = metrics,
        // 手柄走记录弹窗同档（60×4 中性灰、贴卡顶 6dp）
        dragHandleStyle = SheetDragHandleStyle.Design,
        // 竖屏高度与记录抽屉同档（满高）
        phoneHeightFraction = RecordSheetHeightFraction
    ) { sheetScope ->
        VerifyPinContent(
            metrics = metrics,
            verify = verify,
            onVerified = { sheetScope.dismissAfterAnimation { onVerified() } },
            onCancel = { sheetScope.dismissAfterAnimation { onDismiss() } }
        )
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
    val wrongTip = stringResource(R.string.pin_error_verify)
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()

    // 满高竖屏档（与 AdaptiveSheet 的竖屏固定档同一判定）：✕ 钉在卡左上角不参与居中，
    // 表头 + 点阵 + 键盘整体在卡内竖直居中
    val pinnedClose = metrics.factor == AppFormFactor.Portrait
    // 抽屉满高档：手机贴屏态（竖屏 / 横屏矮窗）都取记录抽屉那一档，内容按满高铺开
    val fillSheetHeight = pinnedClose || metrics.pinHorizontalLayout
    // 头部（面板题 + 点阵 + 错误位）在竖排 / 横排两种构图中复用，
    // 与 PinSetupScreen 同结构：横屏左文右键盘一行放尽，竖屏/平板纵向堆叠
    val pinHead = @Composable { horizontal: Boolean ->
        Column(
            modifier = if (horizontal) Modifier else Modifier.fillMaxWidth(),
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            // 标题：竖屏 = 与左上角玻璃关闭钮同排、标题居中（记录弹窗同款抬头）；
            // 横屏 / 满高竖屏 = ✕ 不跟着居中，由外层钉在抽屉左上角，这里只放标题
            if (horizontal) {
                Text(
                    text = stringResource(R.string.set_verify_pin_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start
                )
            } else if (pinnedClose) {
                // ✕ 已在外层角上：标题按整宽居中（不再需要左右占位配平）
                Text(
                    text = stringResource(R.string.set_verify_pin_title),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetGlassCloseButton(
                        onClick = onCancel,
                        contentDescription = stringResource(R.string.set_cancel)
                    )
                    Text(
                        text = stringResource(R.string.set_verify_pin_title),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    // 右侧同宽占位：标题才是真居中
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }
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

    // 满高竖屏：外层补一层满高 Box，✕ 浮在卡左上角（不占居中块的高度）；
    // 其余档位 Box 按内容包裹
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fillSheetHeight) Modifier.fillMaxHeight() else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (fillSheetHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            // 横屏（矮高度）：关闭钮钉在抽屉左上角——表头在左列竖排居中，
            // ✕ 跟着表头会浮在中间，读不出"角上的关闭钮"
            if (metrics.pinHorizontalLayout) {
                SheetGlassCloseButton(
                    onClick = onCancel,
                    contentDescription = stringResource(R.string.set_cancel)
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            // 横排/竖排容器（共享组件）。贴屏抽屉满高（竖屏 / 横屏矮窗，与 PIN 设置抽屉
            // 同一档，见 AdaptiveSheet 的 phoneHeightFraction）：整块竖直居中
            PinGateLayout(
                horizontal = metrics.pinHorizontalLayout,
                head = pinHead,
                keyboard = keyboard,
                fillHeight = fillSheetHeight
            )
        }
        if (pinnedClose) {
            // 关掉抽屉的 ✕ 固定在卡左上角，不随居中的表头一起下移
            SheetGlassCloseButton(
                onClick = onCancel,
                contentDescription = stringResource(R.string.set_cancel),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 24.dp, top = 8.dp)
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

// 英文说明比中文长一截（能力清单的副题最容易挤成两行）：两种语言各留一张
@androidx.compose.ui.tooling.preview.Preview(
    showBackground = true,
    name = "应用介绍弹窗 - 英文",
    locale = "en",
    apiLevel = 34
)
@Composable
private fun AboutDialogEnglishPreview() {
    com.example.periodvibe.ui.theme.PeriodVibeTheme {
        AboutDialog(onDismiss = { })
    }
}

// 英文是换行回归的现场（Recommended / 徽标挤窄描述列）：两个语言各留一张
@androidx.compose.ui.tooling.preview.Preview(
    showBackground = true,
    name = "导出格式弹窗 - 英文",
    locale = "en",
    apiLevel = 34
)
@Composable
private fun ExportFormatDialogEnglishPreview() {
    com.example.periodvibe.ui.theme.PeriodVibeTheme {
        ExportFormatDialog(onDismiss = { }, onFormatSelected = { })
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, name = "导出格式弹窗", apiLevel = 34)
@Composable
private fun ExportFormatDialogPreview() {
    com.example.periodvibe.ui.theme.PeriodVibeTheme {
        ExportFormatDialog(onDismiss = { }, onFormatSelected = { })
    }
}

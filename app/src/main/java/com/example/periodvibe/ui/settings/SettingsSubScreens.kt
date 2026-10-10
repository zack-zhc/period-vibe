package com.example.periodvibe.ui.settings

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.settings.components.AboutDialog
import com.example.periodvibe.ui.settings.components.AppleCheckRow
import com.example.periodvibe.ui.settings.components.AppleGroup
import com.example.periodvibe.ui.settings.components.AppleGroupFootnote
import com.example.periodvibe.ui.settings.components.AppleNavRow
import com.example.periodvibe.ui.settings.components.AppleRowDivider
import com.example.periodvibe.ui.components.AppleSegmentedBlock
import com.example.periodvibe.data.exportimport.ExportFormat
import com.example.periodvibe.ui.settings.components.AppleStaticRow
import com.example.periodvibe.ui.settings.components.AppleStepperRow
import com.example.periodvibe.ui.settings.components.AppleSubPage
import com.example.periodvibe.ui.settings.components.LocalSettingsMetrics
import com.example.periodvibe.ui.settings.components.AppleSwitchRow
import com.example.periodvibe.ui.settings.components.ClearDataConfirmationDialog
import com.example.periodvibe.ui.settings.components.ExportFormatDialog
import com.example.periodvibe.ui.settings.components.ExportResultDialog
import com.example.periodvibe.ui.settings.components.ImportConfirmationDialog
import com.example.periodvibe.ui.settings.components.ImportResultDialog
import com.example.periodvibe.ui.settings.components.NotificationTimeDialog
import com.example.periodvibe.ui.settings.components.VerifyPinSheet
import com.example.periodvibe.ui.settings.components.sysBlue
import com.example.periodvibe.ui.settings.components.sysGreen
import com.example.periodvibe.ui.settings.components.sysIndigo
import com.example.periodvibe.ui.settings.components.sysOrange
import com.example.periodvibe.ui.settings.components.sysRed
import com.example.periodvibe.ui.settings.components.sysTeal
import com.example.periodvibe.ui.settings.components.textFaint
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AlarmScheduler
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.utils.AppLockGuard
import com.example.periodvibe.utils.BatteryOptimization
import com.example.periodvibe.utils.NotificationPermissions
import java.time.LocalDateTime
import java.time.LocalTime

// ============================================================================
// 设置子页（design-preview/settings-apple-preview.html）：iOS 分组列表风格。
// 每页 = AppleSubPage（悬浮导航 + 24sp 页题 + 滚动分组卡），
// 行控件 = 开关 / 步进器 / 分段 / 单选 / 导航行，依赖组用 dimmed 联动淡出。
// ============================================================================

// 瓷贴行发丝线缩进（预览 left:58px / 横屏 54px）：随行度量档位变化
@Composable
private fun tileDividerInset(): Dp = LocalSettingsMetrics.current.tileDividerInset

@Composable
private fun LoadingBlock() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        BloomLoadingIndicator()
    }
}

// ==================== 周期参数设置页面 ====================
@Composable
fun CycleParametersScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CycleParametersContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onToggleAutoCalculateCycle = { viewModel.toggleAutoCalculateCycle(it) },
        onUpdateCycleLength = { viewModel.updateCycleLength(it) },
        onUpdatePeriodLength = { viewModel.updatePeriodLength(it) },
        onUpdateLutealPhase = { viewModel.updateLutealPhase(it) },
        modifier = modifier
    )
}

@Composable
private fun CycleParametersContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onToggleAutoCalculateCycle: (Boolean) -> Unit,
    onUpdateCycleLength: (Int) -> Unit,
    onUpdatePeriodLength: (Int) -> Unit,
    onUpdateLutealPhase: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AppleSubPage(
        title = stringResource(R.string.set_cycle_parameters),
        onBack = onNavigateBack,
        modifier = modifier
    ) {
        if (uiState !is SettingsUiState.Success) {
            LoadingBlock()
            return@AppleSubPage
        }
        val state = uiState

        AppleGroup {
            AppleSwitchRow(
                label = stringResource(R.string.set_auto_calculate_cycle),
                description = stringResource(R.string.set_auto_calculate_description),
                checked = state.autoCalculateCycle,
                onCheckedChange = onToggleAutoCalculateCycle
            )
        }

        // 手动值组：自动计算开启时整组淡出不可点（值由历史数据推导，手动值不生效）
        AppleGroup(
            header = stringResource(R.string.set_manual_group_header),
            dimmed = state.autoCalculateCycle
        ) {
            AppleStepperRow(
                label = stringResource(R.string.set_avg_cycle_days),
                value = state.cycleLengthDefault,
                range = state.cycleLengthRange,
                valueText = stringResource(R.string.set_days_with_space, state.cycleLengthDefault),
                onValueChange = onUpdateCycleLength
            )
            AppleRowDivider()
            AppleStepperRow(
                label = stringResource(R.string.set_avg_period_days),
                value = state.periodLengthDefault,
                range = state.periodLengthRange,
                valueText = stringResource(R.string.set_days_with_space, state.periodLengthDefault),
                onValueChange = onUpdatePeriodLength
            )
            AppleRowDivider()
            AppleStepperRow(
                label = stringResource(R.string.set_luteal_phase_short),
                description = stringResource(R.string.set_luteal_phase_desc),
                value = state.lutealPhaseDefault,
                range = 10..16,
                valueText = stringResource(R.string.set_days_with_space, state.lutealPhaseDefault),
                onValueChange = onUpdateLutealPhase
            )
        }
    }
}

// ==================== 提醒设置页面 ====================
@Composable
fun RemindersScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showTimeDialog by viewModel.showTimeDialog.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val alarmManager = remember {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }
    val canScheduleExactAlarms = remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        )
    }
    val exactAlarmLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // 用户从系统设置返回后重新检查权限并安排通知，避免提示条陈旧
        canScheduleExactAlarms.value =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        viewModel.rescheduleNotifications()
    }

    // 系统通知是否可用（权限被拒 / 通知被关 / 渠道被关）：回前台重新检查，
    // 用户去系统设置开启后返回，横幅自动消失
    var systemNotificationsEnabled by rememberSystemStateOnResume {
        areNotificationsDeliverable(context)
    }

    // 电池优化白名单：不在白名单时系统可能延迟甚至清理闹钟（详见 BatteryOptimization）
    var batteryUnrestricted by rememberSystemStateOnResume {
        BatteryOptimization.isIgnoringBatteryOptimizations(context)
    }
    val batterySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        batteryUnrestricted = BatteryOptimization.isIgnoringBatteryOptimizations(context)
    }

    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        systemNotificationsEnabled = areNotificationsDeliverable(context)
    }
    // Android 13+ 首次请求；已被拒绝过则系统不再弹窗，直接落到系统通知设置页
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        systemNotificationsEnabled = areNotificationsDeliverable(context)
        if (granted) {
            viewModel.rescheduleNotifications()
        } else {
            notificationSettingsLauncher.launch(appNotificationSettingsIntent(context))
        }
    }
    val onOpenNotificationSettings: () -> Unit = {
        val needsRuntimeRequest =
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (needsRuntimeRequest) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationSettingsLauncher.launch(appNotificationSettingsIntent(context))
        }
    }

    // 下次提醒：来自 ViewModel 的调度快照（重排后刷新），用户可直接看到提醒是否真的排上了
    val scheduledAlarms by viewModel.scheduledAlarms.collectAsStateWithLifecycle()
    val alarmScheduler = remember { AlarmScheduler(context) }

    // 每日维护闹钟丢失时（应用更新、系统清理闹钟）打开本页即补上，
    // 否则"下个周期自动提醒"会静默失效
    LaunchedEffect(uiState, systemNotificationsEnabled) {
        val state = uiState
        if (state is SettingsUiState.Success && state.notificationEnabled &&
            !alarmScheduler.isDailyRescheduleScheduled()
        ) {
            viewModel.rescheduleNotifications()
        }
    }
    val nextReminderFormatter = AppDateFormats.rememberMonthDayTimeFormatter()
    val nextReminderText = remember(scheduledAlarms, nextReminderFormatter) {
        val now = LocalDateTime.now()
        val next = scheduledAlarms.firstOrNull { it.at.isAfter(now) }
            ?: scheduledAlarms.firstOrNull { it.repeating }
        next?.let { alarm ->
            val whenText = if (alarm.repeating && !alarm.at.isAfter(now)) {
                // 每日重复提醒已过首次触发时间：只显示时刻（它每天都响）
                context.getString(
                    R.string.set_next_reminder_daily_at,
                    "%02d:%02d".format(alarm.at.hour, alarm.at.minute)
                )
            } else {
                nextReminderFormatter.format(alarm.at)
            }
            context.getString(
                R.string.set_next_reminder_value,
                whenText,
                context.getString(alarm.type.displayNameRes())
            )
        } ?: context.getString(R.string.set_next_reminder_none)
    }

    RemindersContent(
        uiState = uiState,
        showTimeDialog = showTimeDialog,
        onNavigateBack = onNavigateBack,
        onToggleNotificationEnabled = { viewModel.toggleNotificationEnabled(it) },
        onUpdateNotificationDaysBefore = { viewModel.updateNotificationDaysBefore(it) },
        onShowTimeDialog = { viewModel.showTimeDialog() },
        onHideTimeDialog = { viewModel.hideTimeDialog() },
        onUpdateNotificationTime = { viewModel.updateNotificationTime(it) },
        onTogglePeriodNotification = { viewModel.togglePeriodNotification(it) },
        onToggleOvulationNotification = { viewModel.toggleOvulationNotification(it) },
        onUpdateOvulationDaysBefore = { viewModel.updateOvulationDaysBefore(it) },
        onTogglePadChangeNotification = { viewModel.togglePadChangeNotification(it) },
        onToggleMissedLogNotification = { viewModel.toggleMissedLogNotification(it) },
        onTogglePeriodEndNotification = { viewModel.togglePeriodEndNotification(it) },
        onTogglePeriodDueNotification = { viewModel.togglePeriodDueNotification(it) },
        onToggleFertileStartNotification = { viewModel.toggleFertileStartNotification(it) },
        showExactAlarmHint = !canScheduleExactAlarms.value,
        onRequestExactAlarmPermission = {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            exactAlarmLauncher.launch(intent)
        },
        systemNotificationsEnabled = systemNotificationsEnabled,
        onOpenNotificationSettings = onOpenNotificationSettings,
        nextReminderText = nextReminderText,
        batteryUnrestricted = batteryUnrestricted,
        onOpenBatterySettings = {
            batterySettingsLauncher.launch(BatteryOptimization.settingsIntent(context))
        },
        modifier = modifier
    )
}

/** 系统通知设置页（应用级通知开关）意图 */
private fun appNotificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }

/** 通知能否真正送达：应用通知总开关（含 Android 13+ 权限）+ 提醒渠道开关 */
private fun areNotificationsDeliverable(context: Context): Boolean =
    NotificationPermissions.areNotificationsEnabled(context) &&
        !NotificationPermissions.isChannelBlocked(context)

/**
 * 在系统侧可变的布尔状态（系统通知可用 / 电池优化白名单）：
 * 初值即查询，回到前台（用户从系统设置返回）重新查询。
 */
@Composable
private fun rememberSystemStateOnResume(query: () -> Boolean): MutableState<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember { mutableStateOf(query()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.value = query()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

@Composable
private fun RemindersContent(
    uiState: SettingsUiState,
    showTimeDialog: Boolean,
    onNavigateBack: () -> Unit,
    onToggleNotificationEnabled: (Boolean) -> Unit,
    onUpdateNotificationDaysBefore: (Int) -> Unit,
    onShowTimeDialog: () -> Unit,
    onHideTimeDialog: () -> Unit,
    onUpdateNotificationTime: (LocalTime) -> Unit,
    onTogglePeriodNotification: (Boolean) -> Unit,
    onToggleOvulationNotification: (Boolean) -> Unit,
    onUpdateOvulationDaysBefore: (Int) -> Unit,
    onTogglePadChangeNotification: (Boolean) -> Unit,
    onToggleMissedLogNotification: (Boolean) -> Unit,
    onTogglePeriodEndNotification: (Boolean) -> Unit,
    onTogglePeriodDueNotification: (Boolean) -> Unit,
    onToggleFertileStartNotification: (Boolean) -> Unit,
    showExactAlarmHint: Boolean = false,
    onRequestExactAlarmPermission: () -> Unit = {},
    systemNotificationsEnabled: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
    nextReminderText: String? = null,
    batteryUnrestricted: Boolean = true,
    onOpenBatterySettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AppleSubPage(
        title = stringResource(R.string.set_reminders),
        onBack = onNavigateBack,
        modifier = modifier
    ) {
        if (uiState !is SettingsUiState.Success) {
            LoadingBlock()
            return@AppleSubPage
        }
        val state = uiState

        // 系统通知被关（权限被拒/通知被关/渠道被关）：闹钟照常触发但通知不会显示，
        // 必须明说——否则用户看到的就是"开关都开着，从来没响过"
        if (!systemNotificationsEnabled) {
            ReminderWarningBanner(
                title = stringResource(R.string.set_notif_permission_title),
                message = stringResource(R.string.set_notif_permission_message),
                actionLabel = stringResource(R.string.set_notif_permission_action),
                onAction = onOpenNotificationSettings
            )
        }

        if (showExactAlarmHint) {
            ReminderWarningBanner(
                title = stringResource(R.string.set_exact_alarm_title),
                message = stringResource(R.string.set_exact_alarm_message),
                actionLabel = stringResource(R.string.set_exact_alarm_action),
                onAction = onRequestExactAlarmPermission
            )
        }

        // 主开关 + 下次提醒：开关打开时直接给出"下一次什么时候响"，
        // 提醒是几周后的事情，没有这行用户无法判断到底有没有生效
        AppleGroup {
            AppleSwitchRow(
                label = stringResource(R.string.set_reminders_master),
                description = if (state.notificationEnabled) {
                    stringResource(R.string.set_reminders_master_description)
                } else {
                    stringResource(R.string.set_all_notifications_off)
                },
                checked = state.notificationEnabled,
                onCheckedChange = onToggleNotificationEnabled
            )
            if (state.notificationEnabled && nextReminderText != null) {
                AppleRowDivider()
                AppleStaticRow(
                    label = stringResource(R.string.set_next_reminder),
                    value = nextReminderText
                )
            }
        }

        // 经期组：主开关关闭时整组联动淡出且不可点（预览 dep:master）
        AppleGroup(
            header = stringResource(R.string.set_group_period),
            dimmed = !state.notificationEnabled
        ) {
            AppleSwitchRow(
                label = stringResource(R.string.set_period_start_reminder),
                description = stringResource(R.string.set_period_start_reminder_description),
                checked = state.periodNotificationEnabled,
                onCheckedChange = onTogglePeriodNotification
            )
            AppleRowDivider()
            AppleStepperRow(
                label = stringResource(R.string.set_days_before),
                value = state.notificationDaysBefore,
                range = 1..7,
                valueText = stringResource(R.string.set_days_with_space, state.notificationDaysBefore),
                onValueChange = onUpdateNotificationDaysBefore,
                dimmed = !state.periodNotificationEnabled
            )
            AppleRowDivider()
            AppleSwitchRow(
                label = stringResource(R.string.set_period_due_reminder),
                description = stringResource(R.string.set_period_due_reminder_description),
                checked = state.periodDueNotificationEnabled,
                onCheckedChange = onTogglePeriodDueNotification
            )
            AppleRowDivider()
            AppleSwitchRow(
                label = stringResource(R.string.set_period_end_reminder),
                description = stringResource(R.string.set_period_end_reminder_description),
                checked = state.periodEndNotificationEnabled,
                onCheckedChange = onTogglePeriodEndNotification
            )
            AppleRowDivider()
            AppleSwitchRow(
                label = stringResource(R.string.set_pad_change_reminder),
                description = stringResource(R.string.set_pad_change_reminder_description),
                checked = state.padChangeNotificationEnabled,
                onCheckedChange = onTogglePadChangeNotification
            )
        }

        // 排卵与易孕组
        AppleGroup(
            header = stringResource(R.string.set_group_fertility),
            dimmed = !state.notificationEnabled
        ) {
            AppleSwitchRow(
                label = stringResource(R.string.set_ovulation_reminder),
                description = stringResource(R.string.set_ovulation_reminder_description),
                checked = state.ovulationNotificationEnabled,
                onCheckedChange = onToggleOvulationNotification
            )
            AppleRowDivider()
            AppleStepperRow(
                label = stringResource(R.string.set_days_before),
                value = state.ovulationNotificationDaysBefore,
                range = 1..7,
                valueText = stringResource(R.string.set_days_with_space, state.ovulationNotificationDaysBefore),
                onValueChange = onUpdateOvulationDaysBefore,
                dimmed = !state.ovulationNotificationEnabled
            )
            AppleRowDivider()
            AppleSwitchRow(
                label = stringResource(R.string.set_fertile_start_reminder),
                description = stringResource(R.string.set_fertile_start_reminder_description),
                checked = state.fertileStartNotificationEnabled,
                onCheckedChange = onToggleFertileStartNotification
            )
        }

        // 通用组：每日记录 + 提醒时间（橙色时钟瓷贴行）
        AppleGroup(
            header = stringResource(R.string.set_group_general),
            dimmed = !state.notificationEnabled
        ) {
            AppleSwitchRow(
                label = stringResource(R.string.set_missed_log_reminder),
                description = stringResource(R.string.set_missed_log_reminder_description),
                checked = state.missedLogNotificationEnabled,
                onCheckedChange = onToggleMissedLogNotification
            )
            AppleRowDivider(insetStart = tileDividerInset())
            AppleNavRow(
                label = stringResource(R.string.set_reminder_time),
                icon = Icons.Default.Schedule,
                iconTint = sysOrange(),
                value = "%02d:%02d".format(state.notificationTime.hour, state.notificationTime.minute),
                onClick = onShowTimeDialog
            )
        }

        // 可靠性：电池优化白名单。不在白名单时系统会限制后台、清理闹钟甚至强制停止应用，
        // 那些情况下提醒不会到点响（且应用无法自救）——给状态 + 一键入口
        AppleGroup(header = stringResource(R.string.set_group_reliability)) {
            AppleNavRow(
                label = stringResource(R.string.set_battery_unrestricted),
                description = stringResource(R.string.set_battery_unrestricted_desc),
                icon = Icons.Default.BatteryFull,
                iconTint = if (batteryUnrestricted) sysGreen() else sysOrange(),
                value = if (batteryUnrestricted) {
                    stringResource(R.string.set_battery_allowed)
                } else {
                    stringResource(R.string.set_battery_not_allowed)
                },
                onClick = onOpenBatterySettings
            )
        }
    }

    val state = uiState
    if (showTimeDialog && state is SettingsUiState.Success) {
        NotificationTimeDialog(
            time = state.notificationTime,
            onDismiss = { onHideTimeDialog() },
            onConfirm = { time -> onUpdateNotificationTime(time) }
        )
    }
}

// 提醒页警示横幅（系统通知被关 / 缺精确闹钟权限）：iOS 分组卡同族
// （14dp 圆角白卡 + 红瓷贴 + 主色胶囊按钮）
@Composable
private fun ReminderWarningBanner(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 26.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(sysRed(), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onError,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = textFaint(),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

// ==================== 隐私设置页面 ====================
@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPinSetup: (com.example.periodvibe.ui.applock.PinSetupMode) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDisableAppLockSheet by rememberSaveable { mutableStateOf(false) }

    PrivacyContent(
        uiState = uiState,
        showDisableAppLockSheet = showDisableAppLockSheet,
        onShowDisableAppLockSheet = { showDisableAppLockSheet = true },
        onDismissDisableAppLockSheet = { showDisableAppLockSheet = false },
        onNavigateBack = onNavigateBack,
        onNavigateToPinSetup = onNavigateToPinSetup,
        onTogglePrivacyMode = { viewModel.togglePrivacyMode(it) },
        onToggleAppLock = { viewModel.toggleAppLock(it) },
        onUpdateAppLockDelay = { viewModel.updateAppLockDelay(it) },
        onToggleAppLockBiometric = { viewModel.toggleAppLockBiometric(it) },
        onVerifyCurrentPin = { viewModel.verifyCurrentPin(it) },
        modifier = modifier
    )
}

@OptIn(androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
private fun PrivacyContent(
    uiState: SettingsUiState,
    showDisableAppLockSheet: Boolean,
    onShowDisableAppLockSheet: () -> Unit,
    onDismissDisableAppLockSheet: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToPinSetup: (com.example.periodvibe.ui.applock.PinSetupMode) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onUpdateAppLockDelay: (Int) -> Unit,
    onToggleAppLockBiometric: (Boolean) -> Unit,
    onVerifyCurrentPin: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // 设备是否支持生物识别（指纹等）
    val biometricAvailable = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    AppleSubPage(
        title = stringResource(R.string.set_privacy),
        onBack = onNavigateBack,
        modifier = modifier
    ) {
        if (uiState !is SettingsUiState.Success) {
            LoadingBlock()
            return@AppleSubPage
        }
        val state = uiState

        // 应用锁主开关：开 = 进入 PIN 设置；关 = 弹全屏 PIN 验证单
        AppleGroup {
            AppleSwitchRow(
                label = stringResource(R.string.set_app_lock),
                description = stringResource(R.string.set_app_lock_description),
                checked = state.appLockEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        onNavigateToPinSetup(com.example.periodvibe.ui.applock.PinSetupMode.SETUP)
                    } else {
                        onShowDisableAppLockSheet()
                    }
                }
            )
        }

        // 锁定组：应用锁关闭时整组联动淡出（预览 dep:applock）
        AppleGroup(
            header = stringResource(R.string.set_group_lock),
            dimmed = !state.appLockEnabled
        ) {
            // 自动锁定时机分段（卡内标签 + 分段控件）
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.set_app_lock_delay),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.24).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp)
                )
                val delayOptionsMinutes = listOf(0, 1, 5)
                AppleSegmentedBlock(
                    options = listOf(
                        stringResource(R.string.set_app_lock_delay_immediate),
                        stringResource(R.string.set_app_lock_delay_1min),
                        stringResource(R.string.set_app_lock_delay_5min)
                    ),
                    selectedIndex = delayOptionsMinutes.indexOf(state.appLockDelayMinutes).coerceAtLeast(0),
                    onSelect = { index -> onUpdateAppLockDelay(delayOptionsMinutes[index]) },
                    enabled = state.appLockEnabled
                )
            }
            if (biometricAvailable) {
                AppleRowDivider()
                AppleSwitchRow(
                    label = stringResource(R.string.set_app_lock_biometric),
                    description = stringResource(R.string.set_app_lock_biometric_description),
                    checked = state.appLockBiometricEnabled,
                    onCheckedChange = onToggleAppLockBiometric,
                    dimmed = !state.appLockEnabled
                )
            }
            AppleRowDivider(insetStart = if (biometricAvailable) 14.dp else tileDividerInset())
            AppleNavRow(
                label = stringResource(R.string.set_change_pin),
                icon = Icons.Default.VpnKey,
                iconTint = sysIndigo(),
                onClick = { onNavigateToPinSetup(com.example.periodvibe.ui.applock.PinSetupMode.CHANGE) },
                enabled = state.appLockEnabled
            )
        }

        // 隐私模式
        AppleGroup {
            AppleSwitchRow(
                label = stringResource(R.string.set_privacy_mode),
                description = stringResource(R.string.set_privacy_mode_description),
                checked = state.privacyModeEnabled,
                onCheckedChange = onTogglePrivacyMode
            )
        }
    }

    if (showDisableAppLockSheet) {
        // 验证抽屉三形态度量按整窗 WSC 取档，与 NavHost 中 PIN 设置抽屉同源同档——
        // 整窗口径天然覆盖盖满全窗的模态抽屉；旧内容区分档在折叠屏展开
        // （773dp <840）会掉到 Wide 档，误把 form sheet 降成底部抽屉
        val verifyWindowClass = calculateWindowSizeClass(LocalContext.current as android.app.Activity)
        val verifyMetrics = remember(verifyWindowClass) {
            SettingsMetrics.forWindowSizeClass(verifyWindowClass)
        }
        VerifyPinSheet(
            verify = onVerifyCurrentPin,
            onVerified = {
                onDismissDisableAppLockSheet()
                onToggleAppLock(false)
            },
            onDismiss = onDismissDisableAppLockSheet,
            metrics = verifyMetrics
        )
    }
}

// ==================== 数据管理页面 ====================
@Composable
fun DataManagementScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val showClearDataConfirmationDialog by viewModel.showClearDataConfirmationDialog.collectAsStateWithLifecycle()
    val showImportConfirmationDialog by viewModel.showImportConfirmationDialog.collectAsStateWithLifecycle()
    val showImportResultDialog by viewModel.showImportResultDialog.collectAsStateWithLifecycle()
    val showExportResultDialog by viewModel.showExportResultDialog.collectAsStateWithLifecycle()
    val showExportFormatDialog by viewModel.showExportFormatDialog.collectAsStateWithLifecycle()
    val importResult by viewModel.importResult.collectAsStateWithLifecycle()
    val exportResult by viewModel.exportResult.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessing.collectAsStateWithLifecycle()
    val processingOperation by viewModel.processingOperation.collectAsStateWithLifecycle()
    val lastExportedFile by viewModel.lastExportedFile.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageText = errorMessageRes?.let { stringResource(it) }

    // 清除数据失败等操作通过 Snackbar 反馈
    LaunchedEffect(errorMessageText) {
        errorMessageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeError()
        }
    }

    // 创建导出文件的 launcher
    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        // 返回时清除豁免标记（ON_START 已清除，这里作为双保险）
        AppLockGuard.isSystemPickerActive = false
        uri?.let {
            viewModel.exportData(it)
        }
    }

    // 从 SAF Uri 查询文件显示名（导入确认对话框展示）
    fun queryDisplayName(uri: android.net.Uri): String? {
        return try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 选择导入文件的 launcher
    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        // 返回时清除豁免标记（ON_START 已清除，这里作为双保险）
        AppLockGuard.isSystemPickerActive = false
        uri?.let {
            // 获取持久化权限（部分 provider 不支持时忽略，仅影响下次直接读取）
            try {
                val takeFlags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(it, takeFlags)
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
            viewModel.previewImportData(it, queryDisplayName(it))
        }
    }

    // 分享最近导出的备份文件（SAF Uri 直接走系统分享，无需 FileProvider）
    fun shareExportedFile(uri: android.net.Uri, mimeType: String) {
        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(sendIntent, null))
    }

    DataManagementContent(
        onNavigateBack = onNavigateBack,
        onExportDataClick = { viewModel.showExportFormatDialog() },
        onImportDataClick = {
            // 豁免自动锁定：系统文件选择器打开期间切回 app 不要求重新解锁
            AppLockGuard.isSystemPickerActive = true
            importFileLauncher.launch(arrayOf("*/*"))
        },
        onClearDataClick = { viewModel.showClearDataConfirmationDialog() },
        isProcessing = isProcessing,
        processingLabelRes = when (processingOperation) {
            ProcessingOperation.EXPORT -> R.string.set_processing_export
            ProcessingOperation.IMPORT -> R.string.set_processing_import
            ProcessingOperation.CLEAR -> R.string.set_processing_clear
            null -> null
        },
        snackbarHostState = snackbarHostState,
        modifier = modifier
    )

    if (showClearDataConfirmationDialog) {
        ClearDataConfirmationDialog(
            onDismiss = { viewModel.hideClearDataConfirmationDialog() },
            onConfirm = { viewModel.clearAllData() }
        )
    }

    if (showImportConfirmationDialog) {
        val (cycleCount, recordCount) = viewModel.getPendingImportDataCount()
        ImportConfirmationDialog(
            cycleCount = cycleCount,
            recordCount = recordCount,
            onDismiss = { viewModel.hideImportConfirmationDialog() },
            onConfirm = { mode ->
                viewModel.setImportMode(mode)
                viewModel.confirmImportData()
            },
            fileName = viewModel.getPendingImportFileName(),
            warnings = viewModel.getPendingImportWarnings()
        )
    }

    if (showImportResultDialog && importResult != null) {
        val result = importResult
        val (success, message) = when (result) {
            is com.example.periodvibe.data.exportimport.ImportResult.Success -> {
                val baseMessage = stringResource(R.string.dlg_import_success_message, result.cycles.size, result.dailyRecords.size)
                val autofillInfo = if (result.filledRecordCount > 0) {
                    "\n" + stringResource(R.string.dlg_import_autofill_info, result.filledRecordCount)
                } else {
                    ""
                }
                val fullMessage = if (result.warnings.isNotEmpty()) {
                    baseMessage + autofillInfo + "\n" + stringResource(R.string.set_import_warnings, result.warnings.joinToString("\n"))
                } else {
                    baseMessage + autofillInfo
                }
                Pair(true, fullMessage)
            }
            is com.example.periodvibe.data.exportimport.ImportResult.Failure -> Pair(false, result.errorMessage)
            null -> Pair(false, stringResource(R.string.dlg_unknown_error))
        }
        ImportResultDialog(
            success = success,
            message = message,
            onDismiss = { viewModel.hideImportResultDialog() }
        )
    }

    if (showExportResultDialog && exportResult != null) {
        val (success, message) = exportResult ?: Pair(false, stringResource(R.string.dlg_unknown_error))
        val exportedFile = lastExportedFile
        ExportResultDialog(
            success = success,
            message = message,
            onDismiss = { viewModel.hideExportResultDialog() },
            onShare = if (success && exportedFile != null) {
                { shareExportedFile(exportedFile.first, exportedFile.second.mimeType) }
            } else {
                null
            }
        )
    }

    if (showExportFormatDialog) {
        ExportFormatDialog(
            onDismiss = { viewModel.hideExportFormatDialog() },
            onFormatSelected = { format ->
                viewModel.setSelectedExportFormat(format)
                // 豁免自动锁定：系统文件选择器打开期间切回 app 不要求重新解锁
                AppLockGuard.isSystemPickerActive = true
                exportFileLauncher.launch(generateExportFileName(format))
            }
        )
    }
}

@Composable
private fun DataManagementContent(
    onNavigateBack: () -> Unit,
    onExportDataClick: () -> Unit,
    onImportDataClick: () -> Unit,
    onClearDataClick: () -> Unit,
    isProcessing: Boolean = false,
    processingLabelRes: Int? = null,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        AppleSubPage(
            title = stringResource(R.string.set_data_management),
            onBack = onNavigateBack,
            snackbarHostState = snackbarHostState
        ) {
            AppleGroup {
                AppleNavRow(
                    label = stringResource(R.string.set_export_data),
                    description = stringResource(R.string.set_export_format_hint),
                    icon = Icons.Default.Upload,
                    iconTint = sysBlue(),
                    onClick = onExportDataClick
                )
                AppleRowDivider(insetStart = tileDividerInset())
                AppleNavRow(
                    label = stringResource(R.string.set_import_data),
                    description = stringResource(R.string.set_import_description),
                    icon = Icons.Default.Download,
                    iconTint = sysTeal(),
                    onClick = onImportDataClick
                )
            }

            // 危险区：systemRed 行内警示（预览 destructive 行）
            AppleGroup {
                AppleNavRow(
                    label = stringResource(R.string.set_clear_data),
                    description = stringResource(R.string.set_clear_data_description),
                    icon = Icons.Default.Delete,
                    iconTint = sysRed(),
                    destructive = true,
                    onClick = onClearDataClick
                )
            }
        }

        // 导入/导出/清除数据进行中的悬浮进度指示（文案随操作类型切换）
        if (isProcessing && processingLabelRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.3f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(AppSpacing.xl)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpacing.xxl, vertical = AppSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                    ) {
                        BloomLoadingIndicator()
                        Text(
                            text = stringResource(processingLabelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ==================== 关于页面 ====================
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AboutContent(
        onNavigateBack = onNavigateBack,
        onNavigateToDeveloperOptions = onNavigateToDeveloperOptions,
        modifier = modifier
    )
}

@Composable
private fun AboutContent(
    onNavigateBack: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember { com.example.periodvibe.utils.AppUtils.getVersionName(context) }

    var showDialog by rememberSaveable { mutableStateOf(false) }
    var clickCount by remember { mutableIntStateOf(0) }
    var firstClickTime by remember { mutableLongStateOf(0L) }

    AppleSubPage(
        title = stringResource(R.string.set_about),
        onBack = onNavigateBack,
        modifier = modifier
    ) {
        AppleGroup {
            // 版本行：8 秒内连点 10 次进入开发者选项（隐藏入口，保留原彩蛋）
            AppleStaticRow(
                label = stringResource(R.string.set_version_info),
                value = stringResource(R.string.set_version_prefix, versionName),
                onClick = {
                    val currentTime = System.currentTimeMillis()

                    if (firstClickTime == 0L) {
                        firstClickTime = currentTime
                        clickCount = 1
                    } else {
                        val elapsedTime = currentTime - firstClickTime
                        if (elapsedTime > 8000) {
                            clickCount = 1
                            firstClickTime = currentTime
                        } else {
                            clickCount++
                        }
                    }

                    if (clickCount >= 10) {
                        clickCount = 1
                        firstClickTime = currentTime
                        onNavigateToDeveloperOptions()
                    }
                }
            )
            AppleRowDivider(insetStart = tileDividerInset())
            AppleNavRow(
                label = stringResource(R.string.set_app_intro),
                icon = Icons.Default.Info,
                iconTint = sysIndigo(),
                onClick = { showDialog = true }
            )
        }

        // 页脚注：应用一句话介绍 + 特性清单（预览 about.foot）
        AppleGroupFootnote(
            icon = Icons.Default.Shield,
            iconTint = sysGreen(),
            text = stringResource(R.string.set_about_description) + " · " +
                stringResource(R.string.set_feature_cycle_prediction) + " / " +
                stringResource(R.string.set_feature_smart_reminders) + " / " +
                stringResource(R.string.set_feature_privacy) + " / " +
                stringResource(R.string.set_feature_data_export)
        )
    }

    if (showDialog) {
        AboutDialog(
            onDismiss = { showDialog = false }
        )
    }
}

// ==================== Previews ====================

private fun previewState(
    autoCalculateCycle: Boolean = true,
    notificationEnabled: Boolean = true,
    appLockEnabled: Boolean = false,
    themeMode: com.example.periodvibe.domain.model.Settings.ThemeMode =
        com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM
) = SettingsUiState.Success(
    autoCalculateCycle = autoCalculateCycle,
    cycleLengthDefault = 28,
    periodLengthDefault = 5,
    cycleLengthRange = 21..35,
    periodLengthRange = 3..7,
    lutealPhaseDefault = 14,
    notificationEnabled = notificationEnabled,
    notificationDaysBefore = 2,
    notificationTime = LocalTime.of(9, 0),
    themeMode = themeMode,
    glassAppearance = com.example.periodvibe.domain.model.Settings.GlassAppearance.REGULAR,
    appLockEnabled = appLockEnabled,
    appLockDelayMinutes = 0,
    appLockBiometricEnabled = false,
    privacyModeEnabled = false,
    language = "system",
    periodNotificationEnabled = true,
    ovulationNotificationEnabled = true,
    ovulationNotificationDaysBefore = 1,
    padChangeNotificationEnabled = false,
    missedLogNotificationEnabled = false,
    periodEndNotificationEnabled = false,
    periodDueNotificationEnabled = false,
    fertileStartNotificationEnabled = false
)

@Preview(showBackground = true, name = "提醒设置 - 开启")
@Composable
private fun RemindersScreenEnabledPreview() {
    PeriodVibeTheme {
        RemindersContent(
            uiState = previewState(),
            showTimeDialog = false,
            onNavigateBack = { },
            onToggleNotificationEnabled = { },
            onUpdateNotificationDaysBefore = { },
            onShowTimeDialog = { },
            onHideTimeDialog = { },
            onUpdateNotificationTime = { },
            onTogglePeriodNotification = { },
            onToggleOvulationNotification = { },
            onUpdateOvulationDaysBefore = { },
            onTogglePadChangeNotification = { },
            onToggleMissedLogNotification = { },
            onTogglePeriodEndNotification = { },
            onTogglePeriodDueNotification = { },
            onToggleFertileStartNotification = { }
        )
    }
}

@Preview(showBackground = true, name = "提醒设置 - 关闭")
@Composable
private fun RemindersScreenDisabledPreview() {
    PeriodVibeTheme {
        RemindersContent(
            uiState = previewState(notificationEnabled = false),
            showTimeDialog = false,
            onNavigateBack = { },
            onToggleNotificationEnabled = { },
            onUpdateNotificationDaysBefore = { },
            onShowTimeDialog = { },
            onHideTimeDialog = { },
            onUpdateNotificationTime = { },
            onTogglePeriodNotification = { },
            onToggleOvulationNotification = { },
            onUpdateOvulationDaysBefore = { },
            onTogglePadChangeNotification = { },
            onToggleMissedLogNotification = { },
            onTogglePeriodEndNotification = { },
            onTogglePeriodDueNotification = { },
            onToggleFertileStartNotification = { }
        )
    }
}

@Preview(showBackground = true, name = "提醒设置 - 系统通知被关闭")
@Composable
private fun RemindersScreenSystemNotificationOffPreview() {
    PeriodVibeTheme {
        RemindersContent(
            uiState = previewState(),
            showTimeDialog = false,
            onNavigateBack = { },
            onToggleNotificationEnabled = { },
            onUpdateNotificationDaysBefore = { },
            onShowTimeDialog = { },
            onHideTimeDialog = { },
            onUpdateNotificationTime = { },
            onTogglePeriodNotification = { },
            onToggleOvulationNotification = { },
            onUpdateOvulationDaysBefore = { },
            onTogglePadChangeNotification = { },
            onToggleMissedLogNotification = { },
            onTogglePeriodEndNotification = { },
            onTogglePeriodDueNotification = { },
            onToggleFertileStartNotification = { },
            systemNotificationsEnabled = false,
            nextReminderText = "10月29日 09:00 · 经期提醒",
            batteryUnrestricted = false
        )
    }
}

@Preview(showBackground = true, name = "周期参数 - 自动")
@Composable
private fun CycleParametersScreenAutoPreview() {
    PeriodVibeTheme {
        CycleParametersContent(
            uiState = previewState(),
            onNavigateBack = { },
            onToggleAutoCalculateCycle = { },
            onUpdateCycleLength = { },
            onUpdatePeriodLength = { },
            onUpdateLutealPhase = { }
        )
    }
}

@Preview(showBackground = true, name = "周期参数 - 手动")
@Composable
private fun CycleParametersScreenManualPreview() {
    PeriodVibeTheme {
        CycleParametersContent(
            uiState = previewState(autoCalculateCycle = false),
            onNavigateBack = { },
            onToggleAutoCalculateCycle = { },
            onUpdateCycleLength = { },
            onUpdatePeriodLength = { },
            onUpdateLutealPhase = { }
        )
    }
}

@Preview(showBackground = true, name = "隐私设置")
@Composable
private fun PrivacyScreenPreview() {
    PeriodVibeTheme {
        PrivacyContent(
            uiState = previewState(appLockEnabled = true),
            showDisableAppLockSheet = false,
            onShowDisableAppLockSheet = { },
            onDismissDisableAppLockSheet = { },
            onNavigateBack = { },
            onNavigateToPinSetup = { },
            onTogglePrivacyMode = { },
            onToggleAppLock = { },
            onUpdateAppLockDelay = { },
            onToggleAppLockBiometric = { },
            onVerifyCurrentPin = { false }
        )
    }
}

@Preview(showBackground = true, name = "数据管理")
@Composable
private fun DataManagementScreenPreview() {
    PeriodVibeTheme {
        DataManagementContent(
            onNavigateBack = { },
            onExportDataClick = { },
            onImportDataClick = { },
            onClearDataClick = { },
            snackbarHostState = remember { SnackbarHostState() }
        )
    }
}

@Preview(showBackground = true, name = "关于页面")
@Composable
private fun AboutScreenPreview() {
    PeriodVibeTheme {
        AboutContent(
            onNavigateBack = { },
            onNavigateToDeveloperOptions = { }
        )
    }
}

/**
 * 生成导出备份文件名（SAF CreateDocument 建议名）。
 * 顶层函数：仅在导出格式确认回调里调用，时间戳取调用时刻，不参与组合。
 */
private fun generateExportFileName(format: ExportFormat): String {
    val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    val timestamp = LocalDateTime.now().format(formatter)
    return "period_vibe_backup_$timestamp.${format.extension}"
}

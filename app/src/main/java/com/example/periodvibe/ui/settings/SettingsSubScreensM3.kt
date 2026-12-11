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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.data.exportimport.ExportFormat
import com.example.periodvibe.ui.components.ConfirmDialog
import com.example.periodvibe.ui.components.currentWindowSizeClass
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.settings.components.M3ConnectedButtonGroupSetting
import com.example.periodvibe.ui.settings.components.M3ExportFormatDialog
import com.example.periodvibe.ui.settings.components.M3ProcessingOverlay
import com.example.periodvibe.ui.settings.components.M3ResultDialog
import com.example.periodvibe.ui.settings.components.M3SettingRow
import com.example.periodvibe.ui.settings.components.SettingsIconTone
import com.example.periodvibe.ui.settings.components.M3SettingsPage
import com.example.periodvibe.ui.settings.components.M3SettingsSection
import com.example.periodvibe.ui.settings.components.M3SliderRow
import com.example.periodvibe.ui.settings.components.M3SwitchRow
import com.example.periodvibe.ui.settings.components.M3WarningBanner
import com.example.periodvibe.ui.settings.components.NotificationTimeDialog
import com.example.periodvibe.ui.settings.components.VerifyPinSheet
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AlarmScheduler
import com.example.periodvibe.utils.AppDateFormats
import com.example.periodvibe.utils.AppLockGuard
import com.example.periodvibe.utils.BatteryOptimization
import com.example.periodvibe.utils.NotificationPermissions
import java.time.LocalDateTime
import java.time.LocalTime
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// ============================================================================
// 设置子页 · Material 3 Expressive 版（与 SettingsExpressiveScreen 同一套组件）。
//
// 与 iOS 版 SettingsSubScreens.kt 的对应关系：功能、ViewModel、系统权限跳转一字不改，
// 只换表达层——小顶栏 + section/单卡 + 标准行 + M3 开关/分段/对话框。
// 原实现保留用于对照与逐页回滚。
//
// 三处刻意的 M3 决策：
// 1. 子页用**小顶栏**（TopAppBar）而不是根页的大标题栏：二级页的"返回 + 页题"必须
//    稳定停在同一行，随滚动收起的只有根页。
// 2. 禁用态落在**控件**上（0.38α + 不可点），不是整组蒙一层半透明：M3 的 disabled
//    状态属于组件，读屏也据此跳过；组头与说明保持可读，用户知道"为什么灰了"。
// 3. 危险动作（清除数据）用 error 角色标在文字与图标上，并在确认框里保留 destructive
//    确认色——颜色+文案+确认步骤三处同时表达，不靠颜色单独传达。
// ============================================================================

// ==================== 周期参数 ====================
@Composable
fun CycleParametersM3Screen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = rememberSettingsErrorHost(viewModel)

    M3SettingsPage(
        title = stringResource(R.string.set_cycle_parameters),
        onBack = onNavigateBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    ) {
        val state = uiState
        if (state !is SettingsUiState.Success) {
            if (state is SettingsUiState.Error) {
                M3PageError(onRetry = viewModel::retryLoad)
            } else {
                M3PageLoading()
            }
            return@M3SettingsPage
        }

        M3SettingsSection {
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_auto_calculate_cycle),
                    description = stringResource(R.string.set_auto_calculate_description),
                    checked = state.autoCalculateCycle,
                    onCheckedChange = { viewModel.toggleAutoCalculateCycle(it) }
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.set_manual_values_title)) {
            // 滑杆的实时值先落在本地，松手才写库：拖动时 1:1 跟手，
            // 又不会每滑一格触发一次数据库写入
            item {
                var cycleDraft by rememberSaveable(state.cycleLengthDefault) {
                    mutableIntStateOf(state.cycleLengthDefault)
                }
                M3SliderRow(
                    label = stringResource(R.string.set_avg_cycle_days),
                    value = cycleDraft,
                    range = state.cycleLengthRange,
                    valueText = stringResource(R.string.set_days_with_space, cycleDraft),
                    onValueChange = { cycleDraft = it },
                    onValueChangeFinished = { viewModel.updateCycleLength(cycleDraft) },
                    enabled = !state.autoCalculateCycle
                )
            }
            item {
                var periodDraft by rememberSaveable(state.periodLengthDefault) {
                    mutableIntStateOf(state.periodLengthDefault)
                }
                M3SliderRow(
                    label = stringResource(R.string.set_avg_period_days),
                    value = periodDraft,
                    range = state.periodLengthRange,
                    valueText = stringResource(R.string.set_days_with_space, periodDraft),
                    onValueChange = { periodDraft = it },
                    onValueChangeFinished = { viewModel.updatePeriodLength(periodDraft) },
                    enabled = !state.autoCalculateCycle
                )
            }
            item {
                var lutealDraft by rememberSaveable(state.lutealPhaseDefault) {
                    mutableIntStateOf(state.lutealPhaseDefault)
                }
                M3SliderRow(
                    label = stringResource(R.string.set_luteal_phase_short),
                    description = stringResource(R.string.set_luteal_phase_desc),
                    value = lutealDraft,
                    range = 10..16,
                    valueText = stringResource(R.string.set_days_with_space, lutealDraft),
                    onValueChange = { lutealDraft = it },
                    onValueChangeFinished = { viewModel.updateLutealPhase(lutealDraft) },
                    enabled = !state.autoCalculateCycle
                )
            }
        }

        // 说明为什么禁用：M3 里"灰掉"必须配一句为什么
        if (state.autoCalculateCycle) {
            Text(
                text = stringResource(R.string.set_manual_disabled_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
    }
}

// ==================== 提醒设置 ====================
@Composable
fun RemindersM3Screen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val snackbarHostState = rememberSettingsErrorHost(viewModel)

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
        canScheduleExactAlarms.value =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        viewModel.rescheduleNotifications()
    }

    var systemNotificationsEnabled by rememberSystemStateOnResume {
        areNotificationsDeliverable(context)
    }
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

    val scheduledAlarms by viewModel.scheduledAlarms.collectAsStateWithLifecycle()
    val alarmScheduler = remember { AlarmScheduler(context) }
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

    M3SettingsPage(
        title = stringResource(R.string.set_reminders),
        onBack = onNavigateBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    ) {
        // 系统通知被关 / 缺精确闹钟权限：先说明"为什么收不到"，再给恢复入口
        if (!systemNotificationsEnabled) {
            M3WarningBanner(
                title = stringResource(R.string.set_notif_permission_title),
                message = stringResource(R.string.set_notif_permission_message),
                actionLabel = stringResource(R.string.set_notif_permission_action),
                onAction = onOpenNotificationSettings
            )
        }
        if (!canScheduleExactAlarms.value) {
            M3WarningBanner(
                title = stringResource(R.string.set_exact_alarm_title),
                message = stringResource(R.string.set_exact_alarm_message),
                actionLabel = stringResource(R.string.set_exact_alarm_action),
                onAction = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    exactAlarmLauncher.launch(intent)
                }
            )
        }

        val state = uiState
        if (state !is SettingsUiState.Success) {
            if (state is SettingsUiState.Error) {
                M3PageError(onRetry = viewModel::retryLoad)
            } else {
                M3PageLoading()
            }
            return@M3SettingsPage
        }

        val masterOn = state.notificationEnabled

        M3SettingsSection {
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_reminders_master),
                    description = if (masterOn) {
                        stringResource(R.string.set_reminders_master_description)
                    } else {
                        stringResource(R.string.set_all_notifications_off)
                    },
                    checked = masterOn,
                    onCheckedChange = { viewModel.toggleNotificationEnabled(it) }
                )
            }
            if (masterOn && nextReminderText != null) {
                item {
                    M3SettingRow(
                        title = stringResource(R.string.set_next_reminder),
                        value = nextReminderText,
                        showChevron = false
                    )
                }
            }
        }

        M3SettingsSection(title = stringResource(R.string.set_group_period)) {
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_period_start_reminder),
                    description = stringResource(R.string.set_period_start_reminder_description),
                    checked = state.periodNotificationEnabled,
                    onCheckedChange = { viewModel.togglePeriodNotification(it) },
                    enabled = masterOn
                )
            }
            item {
                var daysBeforeDraft by rememberSaveable(state.notificationDaysBefore) {
                    mutableIntStateOf(state.notificationDaysBefore)
                }
                M3SliderRow(
                    label = stringResource(R.string.set_days_before),
                    value = daysBeforeDraft,
                    range = 1..7,
                    valueText = stringResource(R.string.set_days_with_space, daysBeforeDraft),
                    onValueChange = { daysBeforeDraft = it },
                    onValueChangeFinished = { viewModel.updateNotificationDaysBefore(daysBeforeDraft) },
                    enabled = masterOn && state.periodNotificationEnabled
                )
            }
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_period_due_reminder),
                    description = stringResource(R.string.set_period_due_reminder_description),
                    checked = state.periodDueNotificationEnabled,
                    onCheckedChange = { viewModel.togglePeriodDueNotification(it) },
                    enabled = masterOn
                )
            }
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_period_end_reminder),
                    description = stringResource(R.string.set_period_end_reminder_description),
                    checked = state.periodEndNotificationEnabled,
                    onCheckedChange = { viewModel.togglePeriodEndNotification(it) },
                    enabled = masterOn
                )
            }
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_pad_change_reminder),
                    description = stringResource(R.string.set_pad_change_reminder_description),
                    checked = state.padChangeNotificationEnabled,
                    onCheckedChange = { viewModel.togglePadChangeNotification(it) },
                    enabled = masterOn
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.set_group_fertility)) {
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_ovulation_reminder),
                    description = stringResource(R.string.set_ovulation_reminder_description),
                    checked = state.ovulationNotificationEnabled,
                    onCheckedChange = { viewModel.toggleOvulationNotification(it) },
                    enabled = masterOn
                )
            }
            item {
                var ovulationDaysDraft by rememberSaveable(state.ovulationNotificationDaysBefore) {
                    mutableIntStateOf(state.ovulationNotificationDaysBefore)
                }
                M3SliderRow(
                    label = stringResource(R.string.set_days_before),
                    value = ovulationDaysDraft,
                    range = 1..7,
                    valueText = stringResource(R.string.set_days_with_space, ovulationDaysDraft),
                    onValueChange = { ovulationDaysDraft = it },
                    onValueChangeFinished = {
                        viewModel.updateOvulationDaysBefore(ovulationDaysDraft)
                    },
                    enabled = masterOn && state.ovulationNotificationEnabled
                )
            }
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_fertile_start_reminder),
                    description = stringResource(R.string.set_fertile_start_reminder_description),
                    checked = state.fertileStartNotificationEnabled,
                    onCheckedChange = { viewModel.toggleFertileStartNotification(it) },
                    enabled = masterOn
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.set_group_general)) {
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_missed_log_reminder),
                    description = stringResource(R.string.set_missed_log_reminder_description),
                    checked = state.missedLogNotificationEnabled,
                    onCheckedChange = { viewModel.toggleMissedLogNotification(it) },
                    enabled = masterOn
                )
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.set_reminder_time),
                    icon = Icons.Rounded.Schedule,
                    tone = SettingsIconTone.Reminders,
                    value = "%02d:%02d".format(state.notificationTime.hour, state.notificationTime.minute),
                    enabled = masterOn,
                    onClick = { viewModel.showTimeDialog() }
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.set_group_reliability)) {
            item {
                M3SettingRow(
                    title = stringResource(R.string.set_battery_unrestricted),
                    supporting = stringResource(R.string.set_battery_unrestricted_desc),
                    icon = Icons.Rounded.BatteryFull,
                    // 状态承载语义：当前被限制时用 error 档；正常时回到"提醒/可靠性"的常规档
                    tone = if (batteryUnrestricted) {
                        SettingsIconTone.Reminders
                    } else {
                        SettingsIconTone.Error
                    },
                    value = if (batteryUnrestricted) {
                        stringResource(R.string.set_battery_allowed)
                    } else {
                        stringResource(R.string.set_battery_not_allowed)
                    },
                    onClick = { batterySettingsLauncher.launch(BatteryOptimization.settingsIntent(context)) }
                )
            }
        }
    }

    val state = uiState
    if (screenState.showTimeDialog && state is SettingsUiState.Success) {
        NotificationTimeDialog(
            time = state.notificationTime,
            onDismiss = { viewModel.hideTimeDialog() },
            onConfirm = { time -> viewModel.updateNotificationTime(time) }
        )
    }
}

// ==================== 隐私设置 ====================
@Composable
fun PrivacyM3Screen(
    onNavigateBack: () -> Unit,
    onNavigateToPinSetup: (com.example.periodvibe.ui.applock.PinSetupMode) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = rememberSettingsErrorHost(viewModel)
    var showDisableAppLockSheet by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val biometricAvailable = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }

    M3SettingsPage(
        title = stringResource(R.string.set_privacy),
        onBack = onNavigateBack,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    ) {
        val state = uiState
        if (state !is SettingsUiState.Success) {
            if (state is SettingsUiState.Error) {
                M3PageError(onRetry = viewModel::retryLoad)
            } else {
                M3PageLoading()
            }
            return@M3SettingsPage
        }
        val lockOn = state.appLockEnabled
        // 自动锁定时机：库里只存分钟数，界面固定三档（立即 / 1 分钟 / 5 分钟）
        val lockDelayOptions = listOf(0, 1, 5)

        // 应用锁不是"即时开关"：开启要先走 PIN 设置流程，关闭要先验证 PIN。
        // 用列表行（值显示当前状态）而不是 Switch——Switch 点了不翻转会被读成坏控件。
        M3SettingsSection {
            item {
                M3SettingRow(
                    title = stringResource(R.string.set_app_lock),
                    supporting = stringResource(R.string.set_app_lock_description),
                    value = if (lockOn) {
                        stringResource(R.string.set_state_on)
                    } else {
                        stringResource(R.string.set_state_off)
                    },
                    icon = Icons.Rounded.Lock,
                    tone = SettingsIconTone.Privacy,
                    onClick = {
                        if (lockOn) {
                            showDisableAppLockSheet = true
                        } else {
                            onNavigateToPinSetup(com.example.periodvibe.ui.applock.PinSetupMode.SETUP)
                        }
                    }
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.set_group_lock)) {
            item {
                // 连接式按钮组（Connected button group）：M3 Expressive 的单选控件，
                // 三段共用一条容器轮廓，选中项形变为胶囊
                M3ConnectedButtonGroupSetting(
                    label = stringResource(R.string.set_app_lock_delay),
                    options = listOf(
                        stringResource(R.string.set_app_lock_delay_immediate),
                        stringResource(R.string.set_app_lock_delay_1min),
                        stringResource(R.string.set_app_lock_delay_5min)
                    ),
                    selectedIndex = lockDelayOptions
                        .indexOf(state.appLockDelayMinutes)
                        .coerceAtLeast(0),
                    onSelect = { index ->
                        viewModel.updateAppLockDelay(lockDelayOptions[index])
                    },
                    enabled = lockOn
                )
            }
            if (biometricAvailable) {
                item {
                    M3SwitchRow(
                        label = stringResource(R.string.set_app_lock_biometric),
                        description = stringResource(R.string.set_app_lock_biometric_description),
                        checked = state.appLockBiometricEnabled,
                        onCheckedChange = { viewModel.toggleAppLockBiometric(it) },
                        enabled = lockOn
                    )
                }
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.set_change_pin),
                    // 禁用时把"为什么灰"贴在控件旁边；启用时不加多余说明
                    supporting = if (lockOn) {
                        null
                    } else {
                        stringResource(R.string.set_change_pin_requires_lock)
                    },
                    icon = Icons.Rounded.VpnKey,
                    tone = SettingsIconTone.Privacy,
                    enabled = lockOn,
                    onClick = {
                        onNavigateToPinSetup(com.example.periodvibe.ui.applock.PinSetupMode.CHANGE)
                    }
                )
            }
        }

        if (!lockOn) {
            Text(
                text = stringResource(R.string.set_lock_needs_app_lock),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }

        M3SettingsSection(title = stringResource(R.string.set_group_privacy)) {
            item {
                M3SwitchRow(
                    label = stringResource(R.string.set_privacy_mode),
                    description = stringResource(R.string.set_privacy_mode_description),
                    checked = state.privacyModeEnabled,
                    onCheckedChange = { viewModel.togglePrivacyMode(it) }
                )
            }
        }
    }

    if (showDisableAppLockSheet) {
        // 验证 PIN 复用全站共用的 M3 模态抽屉（AdaptiveSheet：底部抽屉 / 平板居中对话框）
        val verifyWindowClass = currentWindowSizeClass()
        val verifyMetrics = remember(verifyWindowClass) {
            SettingsMetrics.forWindowSizeClass(verifyWindowClass)
        }
        VerifyPinSheet(
            verify = { viewModel.verifyCurrentPin(it) },
            onVerified = {
                showDisableAppLockSheet = false
                viewModel.toggleAppLock(false)
            },
            onDismiss = { showDisableAppLockSheet = false },
            metrics = verifyMetrics
        )
    }
}

// ==================== 数据管理 ====================
@Composable
fun DataManagementM3Screen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageText = errorMessageRes?.let { stringResource(it) }
    LaunchedEffect(errorMessageText) {
        errorMessageText?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeError()
        }
    }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        AppLockGuard.isSystemPickerActive = false
        uri?.let { viewModel.exportData(it) }
    }

    fun queryDisplayName(uri: Uri): String? = try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        AppLockGuard.isSystemPickerActive = false
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
            viewModel.previewImportData(it, queryDisplayName(it))
        }
    }

    fun shareExportedFile(uri: Uri, mimeType: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, null))
    }

    Box(modifier = modifier) {
        M3SettingsPage(
            title = stringResource(R.string.set_data_management),
            onBack = onNavigateBack,
            snackbarHostState = snackbarHostState
        ) {
            M3SettingsSection(title = stringResource(R.string.set_backup_section)) {
                item {
                    M3SettingRow(
                        title = stringResource(R.string.set_export_data),
                        supporting = stringResource(R.string.set_export_format_hint),
                        icon = Icons.Rounded.Upload,
                        tone = SettingsIconTone.Data,
                        onClick = { viewModel.showExportFormatDialog() }
                    )
                }
                item {
                    M3SettingRow(
                        title = stringResource(R.string.set_import_data),
                        supporting = stringResource(R.string.set_import_description),
                        icon = Icons.Rounded.Download,
                        tone = SettingsIconTone.Data,
                        onClick = {
                            AppLockGuard.isSystemPickerActive = true
                            importFileLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }
            }

            M3SettingsSection(title = stringResource(R.string.set_danger_section)) {
                item {
                    M3SettingRow(
                        title = stringResource(R.string.set_clear_data),
                        supporting = stringResource(R.string.set_clear_data_description),
                        icon = Icons.Rounded.Delete,
                        destructive = true,
                        onClick = { viewModel.showClearDataConfirmationDialog() }
                    )
                }
            }

            Text(
                text = stringResource(R.string.set_clear_data_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }

        if (screenState.isProcessing) {
            val labelRes = when (screenState.processingOperation) {
                ProcessingOperation.EXPORT -> R.string.set_processing_export
                ProcessingOperation.IMPORT -> R.string.set_processing_import
                ProcessingOperation.CLEAR -> R.string.set_processing_clear
                null -> null
            }
            if (labelRes != null) {
                M3ProcessingOverlay(label = stringResource(labelRes))
            }
        }
    }

    if (screenState.showClearDataConfirmationDialog) {
        ConfirmDialog(
            title = stringResource(R.string.dlg_clear_data_title),
            message = stringResource(R.string.dlg_clear_data_message),
            confirmText = stringResource(R.string.dlg_confirm_clear),
            cancelText = stringResource(R.string.set_cancel),
            onConfirm = { viewModel.clearAllData() },
            onDismiss = { viewModel.hideClearDataConfirmationDialog() },
            destructive = true
        )
    }

    if (screenState.showImportConfirmationDialog) {
        val (cycleCount, recordCount) = viewModel.getPendingImportDataCount()
        val fileName = viewModel.getPendingImportFileName()
        val warnings = viewModel.getPendingImportWarnings()
        var importMode by rememberSaveable { mutableStateOf(ImportMode.OVERWRITE) }
        val destructive = importMode == ImportMode.OVERWRITE
        ConfirmDialog(
            title = stringResource(R.string.dlg_import_confirm_title),
            message = stringResource(R.string.dlg_import_summary, cycleCount, recordCount),
            confirmText = stringResource(R.string.dlg_confirm_import),
            cancelText = stringResource(R.string.set_cancel),
            onConfirm = {
                viewModel.setImportMode(importMode)
                viewModel.confirmImportData()
            },
            onDismiss = { viewModel.hideImportConfirmationDialog() },
            destructive = destructive
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (fileName != null) {
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = stringResource(R.string.dlg_import_mode_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        stringResource(R.string.dlg_import_mode_overwrite),
                        stringResource(R.string.dlg_import_mode_merge)
                    ).forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = (importMode == ImportMode.OVERWRITE) == (index == 0),
                            onClick = {
                                importMode = if (index == 0) ImportMode.OVERWRITE else ImportMode.MERGE
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                        ) {
                            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Text(
                    text = if (destructive) {
                        stringResource(R.string.dlg_import_overwrite_hint)
                    } else {
                        stringResource(R.string.dlg_import_merge_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (warnings.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.set_import_warnings, warnings.joinToString("\n")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }

    if (screenState.showImportResultDialog && screenState.importResult != null) {
        val result = screenState.importResult
        val (success, message) = when (result) {
            is com.example.periodvibe.data.exportimport.ImportResult.Success -> {
                val baseMessage = stringResource(
                    R.string.dlg_import_success_message,
                    result.cycles.size,
                    result.dailyRecords.size
                )
                val autofillInfo = if (result.filledRecordCount > 0) {
                    "\n" + stringResource(R.string.dlg_import_autofill_info, result.filledRecordCount)
                } else {
                    ""
                }
                val fullMessage = if (result.warnings.isNotEmpty()) {
                    baseMessage + autofillInfo + "\n" +
                        stringResource(R.string.set_import_warnings, result.warnings.joinToString("\n"))
                } else {
                    baseMessage + autofillInfo
                }
                Pair(true, fullMessage)
            }
            is com.example.periodvibe.data.exportimport.ImportResult.Failure ->
                Pair(false, result.errorMessage)
            null -> Pair(false, stringResource(R.string.dlg_unknown_error))
        }
        M3ResultDialog(
            success = success,
            title = stringResource(
                if (success) R.string.dlg_import_success_title else R.string.dlg_import_failure_title
            ),
            message = message,
            onDismiss = { viewModel.hideImportResultDialog() }
        )
    }

    if (screenState.showExportResultDialog && screenState.exportResult != null) {
        val (success, message) = screenState.exportResult
            ?: Pair(false, stringResource(R.string.dlg_unknown_error))
        val exportedFile = screenState.lastExportedFile
        M3ResultDialog(
            success = success,
            title = stringResource(
                if (success) R.string.dlg_export_success_title else R.string.dlg_export_failure_title
            ),
            message = message,
            onDismiss = { viewModel.hideExportResultDialog() },
            actionText = stringResource(R.string.dlg_export_share).takeIf { success && exportedFile != null },
            onAction = if (success && exportedFile != null) {
                { shareExportedFile(exportedFile.first, exportedFile.second.mimeType) }
            } else {
                null
            }
        )
    }

    if (screenState.showExportFormatDialog) {
        M3ExportFormatDialog(
            onDismiss = { viewModel.hideExportFormatDialog() },
            onFormatSelected = { format ->
                viewModel.setSelectedExportFormat(format)
                AppLockGuard.isSystemPickerActive = true
                exportFileLauncher.launch(generateExportFileName(format))
            }
        )
    }
}

/** 设置写入失败的统一出口：写库失败 → 一次性 errorMessage → Snackbar（展示后清空） */
@Composable
private fun rememberSettingsErrorHost(viewModel: SettingsViewModel): SnackbarHostState {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessageRes by viewModel.errorMessage.collectAsStateWithLifecycle()
    val errorText = errorMessageRes?.let { stringResource(it) }
    LaunchedEffect(errorText) {
        if (errorText != null) {
            snackbarHostState.showSnackbar(errorText)
            viewModel.consumeError()
        }
    }
    return snackbarHostState
}

// 子页错误态：与根页同一套恢复路径（错误不能停在没有出口的加载态）
@Composable
private fun M3PageError(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = stringResource(R.string.settings_error_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            text = stringResource(R.string.settings_error_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        FilledTonalButton(
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(text = stringResource(R.string.home_error_retry))
        }
    }
}

// 子页加载态：与根页同一枚 M3 形变指示器
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun M3PageLoading() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xl),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.LoadingIndicator(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

// ==================== 预览 ====================
private fun m3PreviewState(
    autoCalculateCycle: Boolean = true,
    notificationEnabled: Boolean = true,
    appLockEnabled: Boolean = false
) = SettingsUiState.Success(
    autoCalculateCycle = autoCalculateCycle,
    cycleLengthDefault = 28,
    periodLengthDefault = 5,
    cycleLengthRange = 21..35,
    periodLengthRange = 3..7,
    lutealPhaseDefault = 14,
    notificationEnabled = notificationEnabled,
    notificationDaysBefore = 1,
    notificationTime = LocalTime.of(9, 0),
    themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
    dynamicColorEnabled = false,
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

@Preview(showBackground = true, name = "周期参数 · M3")
@Composable
private fun CycleParametersM3Preview() {
    PeriodVibeTheme {
        // 预览只渲染内容，不接 ViewModel：直接复用组件拼同一屏
        M3SettingsPage(title = "周期参数", onBack = {}) {
            M3SettingsSection {
                item {
                    M3SwitchRow(
                        label = "自动计算周期",
                        description = "根据历史数据自动计算",
                        checked = true,
                        onCheckedChange = {}
                    )
                }
            }
            M3SettingsSection(title = "手动值") {
                item {
                    M3SliderRow(
                        label = "平均周期天数",
                        value = 28,
                        range = 21..35,
                        valueText = "28 天",
                        onValueChange = {},
                        onValueChangeFinished = {},
                        enabled = false
                    )
                }
            }
        }
    }
}

// ============================================================================
// 通知权限 / 系统设置跳转 / 导出文件名（设置根页与子页共用）
// ============================================================================

/** 系统通知设置页（应用级通知开关）意图 */
internal fun appNotificationSettingsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    }

/** 通知能否真正送达：应用通知总开关（含 Android 13+ 权限）+ 提醒渠道开关 */
internal fun areNotificationsDeliverable(context: Context): Boolean =
    NotificationPermissions.areNotificationsEnabled(context) &&
        !NotificationPermissions.isChannelBlocked(context)

/**
 * 在系统侧可变的布尔状态（系统通知可用 / 电池优化白名单）：
 * 初值即查询，回到前台（用户从系统设置返回）重新查询。
 */
@Composable
internal fun rememberSystemStateOnResume(query: () -> Boolean): MutableState<Boolean> {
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

/**
 * 生成导出备份文件名（SAF CreateDocument 建议名）。
 * 顶层函数：仅在导出格式确认回调里调用，时间戳取调用时刻，不参与组合。
 */
internal fun generateExportFileName(format: ExportFormat): String {
    val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
    val timestamp = LocalDateTime.now().format(formatter)
    return "period_vibe_backup_$timestamp.${format.extension}"
}

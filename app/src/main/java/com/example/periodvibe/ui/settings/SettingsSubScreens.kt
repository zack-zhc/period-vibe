package com.example.periodvibe.ui.settings

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.components.AboutDialog
import com.example.periodvibe.ui.settings.components.ClearDataConfirmationDialog
import com.example.periodvibe.ui.settings.components.CycleParametersDialog
import com.example.periodvibe.ui.settings.components.ExportFormatDialog
import com.example.periodvibe.ui.settings.components.ExportResultDialog
import com.example.periodvibe.ui.settings.components.ImportConfirmationDialog
import com.example.periodvibe.ui.settings.components.ImportResultDialog
import com.example.periodvibe.ui.settings.components.NotificationTimeDialog
import com.example.periodvibe.ui.settings.components.VerifyPinSheet
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.CalendarLutealLight
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.SettingsCardShape
import com.example.periodvibe.util.AppLockGuard
import com.example.periodvibe.utils.AppUtils
import java.time.LocalDateTime
import java.time.LocalTime

// ==================== 设置子页面共享组件 ====================
// 与设置主页面的设计一致：容器色圆角卡片 + 细分隔线分隔项。

@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = SettingsCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            content()
        }
    }
}

@Composable
internal fun SettingsDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = AppSpacing.xl),
        color = MaterialTheme.colorScheme.surfaceContainer
    )
}

@Composable
internal fun SettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    supporting: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(AppSpacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = titleColor
            )
            if (supporting != null) {
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                supporting()
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(AppSpacing.md))
            trailing()
        }
    }
}

// ==================== 周期参数设置页面 ====================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CycleParametersScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    CycleParametersContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        embedded = embedded,
        onToggleAutoCalculateCycle = { viewModel.toggleAutoCalculateCycle(it) },
        onUpdateCycleLength = { viewModel.updateCycleLength(it) },
        onUpdatePeriodLength = { viewModel.updatePeriodLength(it) },
        onUpdateLutealPhase = { viewModel.updateLutealPhase(it) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CycleParametersContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    onToggleAutoCalculateCycle: (Boolean) -> Unit,
    onUpdateCycleLength: (Int) -> Unit,
    onUpdatePeriodLength: (Int) -> Unit,
    onUpdateLutealPhase: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_cycle_parameters)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
            if (uiState !is SettingsUiState.Success) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = AppSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    BloomLoadingIndicator()
                }
                return@Column
            }
            if (uiState is SettingsUiState.Success) {
                val state = uiState
                SettingsCard {
                    Column(modifier = Modifier.animateContentSize()) {
                        SettingsItem(
                            title = stringResource(R.string.set_auto_calculate_cycle),
                            onClick = { onToggleAutoCalculateCycle(!state.autoCalculateCycle) },
                            supporting = {
                                Text(
                                    text = if (state.autoCalculateCycle) {
                                        stringResource(R.string.set_auto_calculate_description)
                                    } else {
                                        stringResource(R.string.set_manual_values_description)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = {
                                Switch(
                                    checked = state.autoCalculateCycle,
                                    onCheckedChange = { onToggleAutoCalculateCycle(it) }
                                )
                            }
                        )

                        // 滑块条目始终加入卡片，显隐交由 AnimatedVisibility 过渡
                        AnimatedVisibility(
                            visible = !state.autoCalculateCycle,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                SettingsDivider()
                                SettingsItem(
                                    title = stringResource(R.string.set_avg_cycle_days),
                                    supporting = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.set_days_with_space, state.cycleLengthDefault),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(AppSpacing.sm))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.set_days, state.cycleLengthRange.first),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                var cycleLengthValue by remember(state.cycleLengthDefault) {
                                                    mutableFloatStateOf(state.cycleLengthDefault.toFloat())
                                                }
                                                Slider(
                                                    value = cycleLengthValue,
                                                    onValueChange = { cycleLengthValue = it },
                                                    onValueChangeFinished = { onUpdateCycleLength(cycleLengthValue.toInt()) },
                                                    valueRange = state.cycleLengthRange.first.toFloat()..state.cycleLengthRange.last.toFloat(),
                                                    steps = (state.cycleLengthRange.last - state.cycleLengthRange.first - 1).coerceAtLeast(0),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                Text(
                                                    text = stringResource(R.string.set_days, state.cycleLengthRange.last),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = !state.autoCalculateCycle,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                SettingsDivider()
                                SettingsItem(
                                    title = stringResource(R.string.set_avg_period_days),
                                    supporting = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.set_days_with_space, state.periodLengthDefault),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(AppSpacing.sm))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.set_days, state.periodLengthRange.first),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                var periodLengthValue by remember(state.periodLengthDefault) {
                                                    mutableFloatStateOf(state.periodLengthDefault.toFloat())
                                                }
                                                Slider(
                                                    value = periodLengthValue,
                                                    onValueChange = { periodLengthValue = it },
                                                    onValueChangeFinished = { onUpdatePeriodLength(periodLengthValue.toInt()) },
                                                    valueRange = state.periodLengthRange.first.toFloat()..state.periodLengthRange.last.toFloat(),
                                                    steps = (state.periodLengthRange.last - state.periodLengthRange.first - 1).coerceAtLeast(0),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                Text(
                                                    text = stringResource(R.string.set_days, state.periodLengthRange.last),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // 黄体期天数：决定排卵日/易孕窗口的推导基准（始终显示，不依赖自动计算）
                        SettingsDivider()
                        SettingsItem(
                            title = stringResource(R.string.set_luteal_phase),
                            supporting = {
                                Column {
                                    Text(
                                        text = stringResource(R.string.set_days_with_space, state.lutealPhaseDefault),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(AppSpacing.sm))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(R.string.set_days, 10),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.width(AppSpacing.sm))
                                        var lutealPhaseValue by remember(state.lutealPhaseDefault) {
                                            mutableFloatStateOf(state.lutealPhaseDefault.toFloat())
                                        }
                                        Slider(
                                            value = lutealPhaseValue,
                                            onValueChange = { lutealPhaseValue = it },
                                            onValueChangeFinished = { onUpdateLutealPhase(lutealPhaseValue.toInt()) },
                                            valueRange = 10f..16f,
                                            steps = 5,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(AppSpacing.sm))
                                        Text(
                                            text = stringResource(R.string.set_days, 16),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

// ==================== 提醒设置页面 ====================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RemindersScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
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

    RemindersContent(
        uiState = uiState,
        showTimeDialog = showTimeDialog,
        onNavigateBack = onNavigateBack,
        embedded = embedded,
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
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RemindersContent(
    uiState: SettingsUiState,
    showTimeDialog: Boolean,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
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
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_reminders)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
            if (uiState !is SettingsUiState.Success) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = AppSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    BloomLoadingIndicator()
                }
                return@Column
            }
            if (uiState is SettingsUiState.Success) {
                val state = uiState

                if (showExactAlarmHint) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = AppSpacing.lg),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(AppSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.set_exact_alarm_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.height(AppSpacing.xs))
                                Text(
                                    text = stringResource(R.string.set_exact_alarm_message),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            TextButton(onClick = onRequestExactAlarmPermission) {
                                Text(stringResource(R.string.set_exact_alarm_action))
                            }
                        }
                    }
                }

                SettingsCard {
                    Column(modifier = Modifier.animateContentSize()) {
                        SettingsItem(
                            title = stringResource(R.string.set_period_reminder),
                            onClick = { onToggleNotificationEnabled(!state.notificationEnabled) },
                            supporting = {
                                Text(
                                    text = if (state.notificationEnabled) {
                                        stringResource(R.string.set_period_reminder_description)
                                    } else {
                                        stringResource(R.string.set_all_notifications_off)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = {
                                Switch(
                                    checked = state.notificationEnabled,
                                    onCheckedChange = { onToggleNotificationEnabled(it) }
                                )
                            }
                        )

                        if (state.notificationEnabled) {
                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_period_start_reminder),
                                onClick = { onTogglePeriodNotification(!state.periodNotificationEnabled) },
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_period_start_reminder_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.periodNotificationEnabled,
                                        onCheckedChange = { onTogglePeriodNotification(it) }
                                    )
                                }
                            )

                            if (state.periodNotificationEnabled) {
                                SettingsDivider()
                                SettingsItem(
                                    title = stringResource(R.string.set_days_before),
                                    supporting = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.set_days_with_space, state.notificationDaysBefore),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(AppSpacing.sm))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.set_days, 1),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                var daysBeforeValue by remember(state.notificationDaysBefore) {
                                                    mutableFloatStateOf(state.notificationDaysBefore.toFloat())
                                                }
                                                Slider(
                                                    value = daysBeforeValue,
                                                    onValueChange = { daysBeforeValue = it },
                                                    onValueChangeFinished = { onUpdateNotificationDaysBefore(daysBeforeValue.toInt()) },
                                                    valueRange = 1f..7f,
                                                    steps = 5,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                Text(
                                                    text = stringResource(R.string.set_days, 7),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                )
                            }

                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_ovulation_reminder),
                                onClick = { onToggleOvulationNotification(!state.ovulationNotificationEnabled) },
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_ovulation_reminder_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.ovulationNotificationEnabled,
                                        onCheckedChange = { onToggleOvulationNotification(it) }
                                    )
                                }
                            )

                            if (state.ovulationNotificationEnabled) {
                                SettingsDivider()
                                SettingsItem(
                                    title = stringResource(R.string.set_days_before),
                                    supporting = {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.set_days_with_space, state.ovulationNotificationDaysBefore),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(AppSpacing.sm))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.set_days, 1),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                var ovulationDaysValue by remember(state.ovulationNotificationDaysBefore) {
                                                    mutableFloatStateOf(state.ovulationNotificationDaysBefore.toFloat())
                                                }
                                                Slider(
                                                    value = ovulationDaysValue,
                                                    onValueChange = { ovulationDaysValue = it },
                                                    onValueChangeFinished = { onUpdateOvulationDaysBefore(ovulationDaysValue.toInt()) },
                                                    valueRange = 1f..7f,
                                                    steps = 5,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(modifier = Modifier.width(AppSpacing.sm))
                                                Text(
                                                    text = stringResource(R.string.set_days, 7),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                )
                            }

                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_reminder_time),
                                onClick = { onShowTimeDialog() },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                                    ) {
                                        Text(
                                            text = "${state.notificationTime.hour.toString().padStart(2, '0')}:${state.notificationTime.minute.toString().padStart(2, '0')}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            )

                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_pad_change_reminder),
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_pad_change_reminder_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.padChangeNotificationEnabled,
                                        onCheckedChange = { onTogglePadChangeNotification(it) }
                                    )
                                }
                            )

                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_period_end_reminder),
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_period_end_reminder_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.periodEndNotificationEnabled,
                                        onCheckedChange = { onTogglePeriodEndNotification(it) }
                                    )
                                }
                            )

                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_period_due_reminder),
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_period_due_reminder_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.periodDueNotificationEnabled,
                                        onCheckedChange = { onTogglePeriodDueNotification(it) }
                                    )
                                }
                            )

                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_fertile_start_reminder),
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_fertile_start_reminder_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.fertileStartNotificationEnabled,
                                        onCheckedChange = { onToggleFertileStartNotification(it) }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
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

// ==================== 主题设置页面 ====================
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ThemeScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ThemeContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        embedded = embedded,
        onUpdateThemeMode = { viewModel.updateThemeMode(it) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ThemeContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    onUpdateThemeMode: (com.example.periodvibe.domain.model.Settings.ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_theme)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
            if (uiState !is SettingsUiState.Success) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = AppSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    BloomLoadingIndicator()
                }
                return@Column
            }
            if (uiState is SettingsUiState.Success) {
                val state = uiState
                Text(
                    text = stringResource(R.string.set_theme_preference_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = AppSpacing.md)
                )
                val themeOptions = buildList {
                    add(Triple(com.example.periodvibe.domain.model.Settings.ThemeMode.LIGHT, stringResource(R.string.set_theme_light), Icons.Default.LightMode))
                    add(Triple(com.example.periodvibe.domain.model.Settings.ThemeMode.DARK, stringResource(R.string.set_theme_dark), Icons.Default.DarkMode))
                    add(Triple(com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM, stringResource(R.string.set_theme_system), Icons.Default.PhoneAndroid))
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        add(Triple(com.example.periodvibe.domain.model.Settings.ThemeMode.DYNAMIC, stringResource(R.string.set_theme_dynamic), Icons.Default.Brush))
                    }
                }
                SettingsCard {
                    themeOptions.forEachIndexed { index, (mode, label, icon) ->
                        SettingsItem(
                            title = label,
                            onClick = { onUpdateThemeMode(mode) },
                            leading = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = {
                                if (state.themeMode == mode) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                        if (index != themeOptions.lastIndex) {
                            SettingsDivider()
                        }
                    }
                }
            }
        }
        }
    }
}

// ==================== 语言设置页面 ====================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LanguageScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LanguageContent(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        embedded = embedded,
        onSelectLanguage = { language ->
            AppLockGuard.skipNextLockDueToLanguageChange = true
            viewModel.updateLanguage(language)
            // API 31-32 无 LocaleManager，需手动重启 Activity 使新语言生效。
            // 用 finish+startActivity+overridePendingTransition(0,0) 替代 recreate()，
            // 消除重建时的过渡动画（黑屏闪烁）
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                val activity = context as? android.app.Activity
                if (activity != null) {
                    val intent = Intent(activity, activity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    activity.startActivity(intent)
                    activity.finish()
                    @Suppress("DEPRECATION")
                    activity.overridePendingTransition(0, 0)
                }
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LanguageContent(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    onSelectLanguage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_language)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
            if (uiState !is SettingsUiState.Success) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = AppSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    BloomLoadingIndicator()
                }
                return@Column
            }
            if (uiState is SettingsUiState.Success) {
                val state = uiState
                Text(
                    text = stringResource(R.string.set_language_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = AppSpacing.md)
                )
                val languageOptions = listOf(
                    Pair(com.example.periodvibe.util.LanguageManager.LANG_SYSTEM, stringResource(R.string.set_language_system)),
                    Pair(com.example.periodvibe.util.LanguageManager.LANG_ZH, stringResource(R.string.set_language_zh)),
                    Pair(com.example.periodvibe.util.LanguageManager.LANG_EN, stringResource(R.string.set_language_en))
                )
                SettingsCard {
                    languageOptions.forEachIndexed { index, (value, label) ->
                        SettingsItem(
                            title = label,
                            onClick = { onSelectLanguage(value) },
                            trailing = {
                                if (state.language == value) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                        if (index != languageOptions.lastIndex) {
                            SettingsDivider()
                        }
                    }
                }
            }
        }
        }
    }
}

// ==================== 隐私设置页面 ====================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PrivacyScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPinSetup: (com.example.periodvibe.ui.applock.PinSetupMode) -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDisableAppLockSheet by remember { mutableStateOf(false) }

    PrivacyContent(
        uiState = uiState,
        showDisableAppLockSheet = showDisableAppLockSheet,
        onShowDisableAppLockSheet = { showDisableAppLockSheet = true },
        onDismissDisableAppLockSheet = { showDisableAppLockSheet = false },
        onNavigateBack = onNavigateBack,
        embedded = embedded,
        onNavigateToPinSetup = onNavigateToPinSetup,
        onTogglePrivacyMode = { viewModel.togglePrivacyMode(it) },
        onToggleAppLock = { viewModel.toggleAppLock(it) },
        onUpdateAppLockDelay = { viewModel.updateAppLockDelay(it) },
        onToggleAppLockBiometric = { viewModel.toggleAppLockBiometric(it) },
        onVerifyCurrentPin = { viewModel.verifyCurrentPin(it) },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrivacyContent(
    uiState: SettingsUiState,
    showDisableAppLockSheet: Boolean,
    onShowDisableAppLockSheet: () -> Unit,
    onDismissDisableAppLockSheet: () -> Unit,
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    onNavigateToPinSetup: (com.example.periodvibe.ui.applock.PinSetupMode) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onUpdateAppLockDelay: (Int) -> Unit,
    onToggleAppLockBiometric: (Boolean) -> Unit,
    onVerifyCurrentPin: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_privacy)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        val context = LocalContext.current
        // 设备是否支持生物识别（指纹等）
        val biometricAvailable = remember(context) {
            BiometricManager.from(context).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
            if (uiState !is SettingsUiState.Success) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = AppSpacing.xl),
                    contentAlignment = Alignment.Center
                ) {
                    BloomLoadingIndicator()
                }
                return@Column
            }
            if (uiState is SettingsUiState.Success) {
                val state = uiState

                SettingsCard {
                    Column(modifier = Modifier.animateContentSize()) {
                        SettingsItem(
                            title = stringResource(R.string.set_app_lock),
                            onClick = {
                                if (state.appLockEnabled) {
                                    // 关闭应用锁：跳过确认弹窗，直接弹全屏 PIN 验证 Sheet
                                    onShowDisableAppLockSheet()
                                } else {
                                    onNavigateToPinSetup(com.example.periodvibe.ui.applock.PinSetupMode.SETUP)
                                }
                            },
                            supporting = {
                                Text(
                                    text = stringResource(R.string.set_app_lock_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = {
                                Switch(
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
                        )

                        // 自动锁定时机（仅应用锁开启时显示）
                        if (state.appLockEnabled) {
                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_app_lock_delay),
                                supporting = {
                                    SingleChoiceSegmentedButtonRow(
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val delayOptions = listOf(
                                            0 to stringResource(R.string.set_app_lock_delay_immediate),
                                            1 to stringResource(R.string.set_app_lock_delay_1min),
                                            5 to stringResource(R.string.set_app_lock_delay_5min)
                                        )
                                        delayOptions.forEachIndexed { index, (minutes, label) ->
                                            SegmentedButton(
                                                selected = state.appLockDelayMinutes == minutes,
                                                onClick = { onUpdateAppLockDelay(minutes) },
                                                shape = SegmentedButtonDefaults.itemShape(
                                                    index = index,
                                                    count = delayOptions.size
                                                )
                                            ) {
                                                Text(label)
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        // 生物识别解锁（仅应用锁开启且设备支持时显示）
                        if (state.appLockEnabled && biometricAvailable) {
                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_app_lock_biometric),
                                onClick = { onToggleAppLockBiometric(!state.appLockBiometricEnabled) },
                                supporting = {
                                    Text(
                                        text = stringResource(R.string.set_app_lock_biometric_description),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Switch(
                                        checked = state.appLockBiometricEnabled,
                                        onCheckedChange = { onToggleAppLockBiometric(it) }
                                    )
                                }
                            )
                        }

                        SettingsDivider()
                        SettingsItem(
                            title = stringResource(R.string.set_privacy_mode),
                            onClick = { onTogglePrivacyMode(!state.privacyModeEnabled) },
                            supporting = {
                                Text(
                                    text = stringResource(R.string.set_privacy_mode_description),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = {
                                Switch(
                                    checked = state.privacyModeEnabled,
                                    onCheckedChange = { onTogglePrivacyMode(it) }
                                )
                            }
                        )

                        // 修改 PIN（仅应用锁开启时显示）
                        if (state.appLockEnabled) {
                            SettingsDivider()
                            SettingsItem(
                                title = stringResource(R.string.set_change_pin),
                                onClick = { onNavigateToPinSetup(com.example.periodvibe.ui.applock.PinSetupMode.CHANGE) },
                                trailing = {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showDisableAppLockSheet) {
        VerifyPinSheet(
            verify = onVerifyCurrentPin,
            onVerified = {
                onDismissDisableAppLockSheet()
                onToggleAppLock(false)
            },
            onDismiss = onDismissDisableAppLockSheet
        )
    }
}

// ==================== 数据管理页面 ====================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DataManagementScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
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

    // 生成导出文件名
    fun generateExportFileName(): String {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
        val timestamp = LocalDateTime.now().format(formatter)
        val extension = viewModel.getSelectedExportFormat().extension
        return "period_vibe_backup_$timestamp.$extension"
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
        embedded = embedded,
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
        com.example.periodvibe.ui.settings.components.ClearDataConfirmationDialog(
            onDismiss = { viewModel.hideClearDataConfirmationDialog() },
            onConfirm = { viewModel.clearAllData() }
        )
    }

    if (showImportConfirmationDialog) {
        val (cycleCount, recordCount) = viewModel.getPendingImportDataCount()
        com.example.periodvibe.ui.settings.components.ImportConfirmationDialog(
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
        com.example.periodvibe.ui.settings.components.ImportResultDialog(
            success = success,
            message = message,
            onDismiss = { viewModel.hideImportResultDialog() }
        )
    }

    if (showExportResultDialog && exportResult != null) {
        val (success, message) = exportResult ?: Pair(false, stringResource(R.string.dlg_unknown_error))
        val exportedFile = lastExportedFile
        com.example.periodvibe.ui.settings.components.ExportResultDialog(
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
        com.example.periodvibe.ui.settings.components.ExportFormatDialog(
            onDismiss = { viewModel.hideExportFormatDialog() },
            onFormatSelected = { format ->
                viewModel.setSelectedExportFormat(format)
                // 豁免自动锁定：系统文件选择器打开期间切回 app 不要求重新解锁
                AppLockGuard.isSystemPickerActive = true
                exportFileLauncher.launch(generateExportFileName())
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DataManagementContent(
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    onExportDataClick: () -> Unit,
    onImportDataClick: () -> Unit,
    onClearDataClick: () -> Unit,
    isProcessing: Boolean = false,
    processingLabelRes: Int? = null,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_data_management)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
            ) {
            SettingsCard {
                DataManagementActionRow(
                    icon = Icons.Rounded.FileUpload,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    title = stringResource(R.string.set_export_data),
                    supporting = stringResource(R.string.set_export_format_hint),
                    onClick = onExportDataClick
                )

                SettingsDivider()

                DataManagementActionRow(
                    icon = Icons.Rounded.FileDownload,
                    iconTint = CalendarLutealLight,
                    iconContainerColor = CalendarLutealLight.copy(alpha = 0.15f),
                    title = stringResource(R.string.set_import_data),
                    supporting = stringResource(R.string.set_import_description),
                    onClick = onImportDataClick
                )
            }

            // 危险区：删除性操作独立成卡并用错误色警示
            SettingsCard {
                DataManagementActionRow(
                    icon = Icons.Rounded.Delete,
                    iconTint = MaterialTheme.colorScheme.error,
                    iconContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    title = stringResource(R.string.set_clear_data),
                    supporting = stringResource(R.string.set_clear_data_description),
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = onClearDataClick
                )
            }
        }
        }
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

/** 数据管理操作行：彩色圆形图标容器 + 标题/副标题，风格对齐历史页周期卡 */
@Composable
private fun DataManagementActionRow(
    icon: ImageVector,
    iconTint: Color,
    iconContainerColor: Color,
    title: String,
    supporting: String,
    onClick: () -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    SettingsItem(
        title = title,
        onClick = onClick,
        titleColor = titleColor,
        leading = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        supporting = {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailing = {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    )
}

// ==================== 关于页面 ====================
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    modifier: Modifier = Modifier,
    embedded: Boolean = false
) {
    AboutContent(
        onNavigateBack = onNavigateBack,
        embedded = embedded,
        onNavigateToDeveloperOptions = onNavigateToDeveloperOptions,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AboutContent(
    onNavigateBack: () -> Unit,
    embedded: Boolean = false,
    onNavigateToDeveloperOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val versionName = remember { com.example.periodvibe.utils.AppUtils.getVersionName(context) }

    var showDialog by remember { mutableStateOf(false) }
    var clickCount by remember { mutableIntStateOf(0) }
    var firstClickTime by remember { mutableLongStateOf(0L) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (embedded) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentWindowInsets = if (embedded) WindowInsets(0.dp) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.set_about)) },
                colors = if (embedded) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                windowInsets = if (embedded) WindowInsets(0.dp) else TopAppBarDefaults.windowInsets,
                navigationIcon = if (embedded) {
                    {}
                } else {
                    {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.set_back)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        // 大屏：内容居中收窄，避免靠左贴边
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(AppSpacing.lg)
                    .verticalScroll(rememberScrollState())
            ) {
            SettingsCard {
                // 应用介绍
                SettingsItem(
                    title = stringResource(R.string.set_app_intro),
                    onClick = { showDialog = true },
                    trailing = {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                SettingsDivider()

                // 版本信息
                SettingsItem(
                    title = stringResource(R.string.set_version_info),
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
                    },
                    supporting = {
                        Text(
                            text = stringResource(R.string.set_version_prefix, versionName),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailing = {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }
        }
    }

    if (showDialog) {
        AboutDialog(
            onDismiss = { showDialog = false }
        )
    }
}

// ==================== Previews ====================

@Preview(showBackground = true, name = "提醒设置 - 开启")
@Composable
private fun RemindersScreenEnabledPreview() {
    PeriodVibeTheme {
        RemindersContent(
            uiState = SettingsUiState.Success(
                autoCalculateCycle = true,
                cycleLengthDefault = 28,
                periodLengthDefault = 5,
                cycleLengthRange = 21..35,
                periodLengthRange = 3..7,
                lutealPhaseDefault = 14,
                notificationEnabled = true,
                notificationDaysBefore = 2,
                notificationTime = LocalTime.of(9, 0),
                themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
                appLockEnabled = false,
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
            ),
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
            uiState = SettingsUiState.Success(
                autoCalculateCycle = true,
                cycleLengthDefault = 28,
                periodLengthDefault = 5,
                cycleLengthRange = 21..35,
                periodLengthRange = 3..7,
                lutealPhaseDefault = 14,
                notificationEnabled = false,
                notificationDaysBefore = 2,
                notificationTime = LocalTime.of(9, 0),
                themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
                appLockEnabled = false,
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
            ),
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

@Preview(showBackground = true, name = "周期参数 - 自动")
@Composable
private fun CycleParametersScreenAutoPreview() {
    PeriodVibeTheme {
        CycleParametersContent(
            uiState = SettingsUiState.Success(
                autoCalculateCycle = true,
                cycleLengthDefault = 28,
                periodLengthDefault = 5,
                cycleLengthRange = 21..35,
                periodLengthRange = 3..7,
                lutealPhaseDefault = 14,
                notificationEnabled = true,
                notificationDaysBefore = 2,
                notificationTime = LocalTime.of(9, 0),
                themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
                appLockEnabled = false,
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
            ),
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
            uiState = SettingsUiState.Success(
                autoCalculateCycle = false,
                cycleLengthDefault = 30,
                periodLengthDefault = 6,
                cycleLengthRange = 21..35,
                periodLengthRange = 3..7,
                lutealPhaseDefault = 14,
                notificationEnabled = true,
                notificationDaysBefore = 2,
                notificationTime = LocalTime.of(9, 0),
                themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
                appLockEnabled = false,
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
            ),
            onNavigateBack = { },
            onToggleAutoCalculateCycle = { },
            onUpdateCycleLength = { },
            onUpdatePeriodLength = { },
            onUpdateLutealPhase = { }
        )
    }
}

@Preview(showBackground = true, name = "主题设置")
@Composable
private fun ThemeScreenPreview() {
    PeriodVibeTheme {
        ThemeContent(
            uiState = SettingsUiState.Success(
                autoCalculateCycle = true,
                cycleLengthDefault = 28,
                periodLengthDefault = 5,
                cycleLengthRange = 21..35,
                periodLengthRange = 3..7,
                lutealPhaseDefault = 14,
                notificationEnabled = true,
                notificationDaysBefore = 2,
                notificationTime = LocalTime.of(9, 0),
                themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
                appLockEnabled = false,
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
            ),
            onNavigateBack = { },
            onUpdateThemeMode = { }
        )
    }
}

@Preview(showBackground = true, name = "隐私设置")
@Composable
private fun PrivacyScreenPreview() {
    PeriodVibeTheme {
        PrivacyContent(
            uiState = SettingsUiState.Success(
                autoCalculateCycle = true,
                cycleLengthDefault = 28,
                periodLengthDefault = 5,
                cycleLengthRange = 21..35,
                periodLengthRange = 3..7,
                lutealPhaseDefault = 14,
                notificationEnabled = true,
                notificationDaysBefore = 2,
                notificationTime = LocalTime.of(9, 0),
                themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
                appLockEnabled = true,
                appLockDelayMinutes = 0,
                appLockBiometricEnabled = false,
                privacyModeEnabled = true,
                language = "system",

                periodNotificationEnabled = true,
                ovulationNotificationEnabled = true,
                ovulationNotificationDaysBefore = 1,
                padChangeNotificationEnabled = false,
                missedLogNotificationEnabled = false,
                periodEndNotificationEnabled = false,
                periodDueNotificationEnabled = false,
                fertileStartNotificationEnabled = false
            ),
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

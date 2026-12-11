package com.example.periodvibe.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.isCompactHeightWindow
import com.example.periodvibe.ui.settings.components.LocalSettingsListDetailPane
import com.example.periodvibe.ui.settings.components.M3SettingIcon
import com.example.periodvibe.ui.settings.components.M3SettingRow
import com.example.periodvibe.ui.settings.components.M3SettingsSection
import com.example.periodvibe.ui.settings.components.M3SwitchRow
import com.example.periodvibe.ui.settings.components.SettingsContentHPadding
import com.example.periodvibe.ui.settings.components.SettingsContentMaxWidth
import com.example.periodvibe.ui.settings.components.SettingsIconTone
import com.example.periodvibe.ui.settings.components.containerColor
import com.example.periodvibe.ui.settings.components.contentColor
import com.example.periodvibe.ui.settings.components.SettingsWideContentHPadding
import com.example.periodvibe.ui.settings.components.SettingsWideContentMaxWidth
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AppUtils

@Composable
fun SettingsExpressiveScreen(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    selectedItem: SettingsDetailItem? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsExpressiveScaffold(
        onNavigateBack = onNavigateBack,
        contentPadding = contentPadding,
        modifier = modifier
    ) { bodyPadding, contentWidth, compactHeight ->
        when (val state = uiState) {
            is SettingsUiState.Loading -> SettingsExpressiveLoading(bodyPadding)
            is SettingsUiState.Error -> SettingsExpressiveError(
                innerPadding = bodyPadding,
                onRetry = { viewModel.retryLoad() }
            )
            is SettingsUiState.Success -> SettingsExpressiveContent(
                state = state,
                selectedItem = selectedItem,
                compactHeight = compactHeight,
                contentWidth = contentWidth,
                innerPadding = bodyPadding,
                onNavigateToCycleParameters = onNavigateToCycleParameters,
                onNavigateToReminders = onNavigateToReminders,
                onNavigateToPrivacy = onNavigateToPrivacy,
                onNavigateToDataManagement = onNavigateToDataManagement,
                onNavigateToDeveloperOptions = onNavigateToDeveloperOptions,
                onToggleDynamicColor = { viewModel.toggleDynamicColor(it) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsExpressiveScaffold(
    onNavigateBack: (() -> Unit)?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    body: @Composable (PaddingValues, Dp, Boolean) -> Unit
) {
    val title = stringResource(R.string.set_title)
    val listDetailPane = LocalSettingsListDetailPane.current
    val compactHeight = isCompactHeightWindow()
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior: TopAppBarScrollBehavior = if (compactHeight) {
        TopAppBarDefaults.pinnedScrollBehavior(topAppBarState)
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topAppBarState)
    }
    val backIcon: @Composable () -> Unit = {
        if (onNavigateBack != null && !listDetailPane) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.set_back),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (compactHeight) {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = backIcon,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    scrollBehavior = scrollBehavior
                )
            } else {
                LargeFlexibleTopAppBar(
                    title = {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    subtitle = {
                        Text(
                            text = stringResource(R.string.set_large_sub),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = backIcon,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        }
    ) { innerPadding ->
        val bodyPadding = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            bottom = innerPadding.calculateBottomPadding() +
                contentPadding.calculateBottomPadding() + 32.dp
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            body(bodyPadding, maxWidth, compactHeight)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsExpressiveLoading(
    innerPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding()),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SettingsExpressiveError(
    innerPadding: PaddingValues,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = innerPadding.calculateTopPadding() + 48.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = stringResource(R.string.settings_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(R.string.settings_error_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        FilledTonalButton(
            onClick = onRetry,
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp)
            )
            Text(text = stringResource(R.string.home_error_retry))
        }
    }
}

@Composable
private fun SettingsExpressiveContent(
    state: SettingsUiState.Success,
    selectedItem: SettingsDetailItem?,
    compactHeight: Boolean,
    contentWidth: Dp,
    innerPadding: PaddingValues,
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val versionName = remember { AppUtils.getVersionName(context) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    var versionClickCount by remember { mutableIntStateOf(0) }
    var versionFirstClickAt by remember { mutableLongStateOf(0L) }
    val scrollState = rememberScrollState()
    val listDetailPane = LocalSettingsListDetailPane.current
    val selection = if (listDetailPane) selectedItem else null
    val twoColumn = compactHeight && contentWidth >= SettingsContentMaxWidth
    val onVersionClick: () -> Unit = {
        val now = System.currentTimeMillis()
        if (versionFirstClickAt == 0L || now - versionFirstClickAt > 8000) {
            versionClickCount = 1
            versionFirstClickAt = now
        } else {
            versionClickCount++
        }
        if (versionClickCount >= 10) {
            versionClickCount = 1
            versionFirstClickAt = now
            onNavigateToDeveloperOptions()
        }
    }

    val hero: @Composable () -> Unit = {
        CycleOverviewCard(
            cycleDays = state.cycleLengthDefault,
            periodDays = state.periodLengthDefault,
            lutealDays = state.lutealPhaseDefault,
            onAdjust = onNavigateToCycleParameters,
            selected = selection == SettingsDetailItem.CycleParameters,
            compact = compactHeight
        )
    }
    val appearance: @Composable () -> Unit = {
        AppearanceSection(
            dynamicColorEnabled = state.dynamicColorEnabled,
            onToggleDynamicColor = onToggleDynamicColor
        )
    }
    val reminders: @Composable () -> Unit = {
        RemindersSection(
            remindersEnabled = state.notificationEnabled,
            selected = selection == SettingsDetailItem.Reminders,
            onNavigateToReminders = onNavigateToReminders
        )
    }
    val data: @Composable () -> Unit = {
        DataSection(
            appLockEnabled = state.appLockEnabled,
            privacyModeEnabled = state.privacyModeEnabled,
            selectedPrivacy = selection == SettingsDetailItem.Privacy,
            selectedDataManagement = selection == SettingsDetailItem.DataManagement,
            onNavigateToPrivacy = onNavigateToPrivacy,
            onNavigateToDataManagement = onNavigateToDataManagement
        )
    }
    val about: @Composable () -> Unit = {
        AboutSection(
            versionName = versionName,
            showAboutDialog = { showAboutDialog = true },
            onVersionClick = onVersionClick
        )
    }
    val promise: @Composable () -> Unit = { PrivacyPromise() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .horizontalCutoutInsets()
            .padding(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding()
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(
                    max = if (twoColumn) SettingsWideContentMaxWidth else SettingsContentMaxWidth
                )
                .fillMaxWidth()
                .padding(
                    horizontal = if (twoColumn) SettingsWideContentHPadding else SettingsContentHPadding
                )
        ) {
            if (twoColumn) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SettingsWideContentHPadding),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        hero()
                        appearance()
                        reminders()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 8.dp)
                    ) {
                        data()
                        about()
                        promise()
                    }
                }
            } else {
                hero()
                appearance()
                reminders()
                data()
                about()
                promise()
            }
        }
    }

    if (showAboutDialog) {
        ExpressiveAboutDialog(onDismiss = { showAboutDialog = false })
    }
}

@Composable
private fun ExpressiveAboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val appName = stringResource(R.string.app_name)
    val versionName = remember { AppUtils.getVersionName(context) }
    val appIcon = remember {
        context.packageManager.getApplicationIcon(context.packageName)
            .toBitmap()
            .asImageBitmap()
    }
    val features = listOf(
        Icons.Rounded.CalendarMonth to (
            stringResource(R.string.set_feature_cycle_prediction) to
                stringResource(R.string.set_feature_cycle_prediction_sub)
            ),
        Icons.Rounded.Notifications to (
            stringResource(R.string.set_feature_smart_reminders) to
                stringResource(R.string.set_feature_smart_reminders_sub)
            ),
        Icons.Rounded.Lock to (
            stringResource(R.string.set_feature_privacy) to
                stringResource(R.string.set_feature_privacy_sub)
            ),
        Icons.Rounded.Folder to (
            stringResource(R.string.set_feature_data_export) to
                stringResource(R.string.set_feature_data_export_sub)
            )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        icon = {
            Image(
                bitmap = appIcon,
                contentDescription = null,
                modifier = Modifier.size(48.dp)
            )
        },
        title = {
            Column {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.set_version_prefix, versionName) +
                        " · " + stringResource(R.string.set_about_pill_local),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(R.string.set_about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                features.forEach { (icon, text) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        M3SettingIcon(
                            icon = icon,
                            container = SettingsIconTone.Info.containerColor(),
                            content = SettingsIconTone.Info.contentColor()
                        )
                        Column {
                            Text(
                                text = text.first,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = text.second,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.set_close))
            }
        }
    )
}

@Composable
private fun CycleOverviewCard(
    cycleDays: Int,
    periodDays: Int,
    lutealDays: Int,
    onAdjust: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = if (compact) 4.dp else 8.dp,
                bottom = if (compact) 16.dp else 24.dp
            )
            .then(
                if (selected) {
                    Modifier.border(
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimaryContainer),
                        shape = CardShape
                    )
                } else {
                    Modifier
                }
            )
            .semantics(mergeDescendants = false) {
                if (selected) this.selected = true
            },
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(modifier = Modifier.padding(if (compact) 20.dp else 24.dp)) {
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.set_cycle_overview),
                    style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.2.sp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (!compact) {
                    Text(
                        text = stringResource(R.string.set_cycle_overview_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (compact) 8.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverviewMetric(
                    value = cycleDays,
                    label = stringResource(R.string.set_group_cycle),
                    numberSize = if (compact) 32.sp else 40.sp,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetric(
                    value = periodDays,
                    label = stringResource(R.string.set_group_period),
                    numberSize = if (compact) 32.sp else 40.sp,
                    modifier = Modifier.weight(1f)
                )
                OverviewMetric(
                    value = lutealDays,
                    label = stringResource(R.string.set_luteal_phase_short),
                    numberSize = if (compact) 32.sp else 40.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = onAdjust,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    contentColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier.padding(top = if (compact) 4.dp else 12.dp)
            ) {
                Text(text = stringResource(R.string.set_cycle_parameters))
                Icon(
                    imageVector = if (selected) {
                        Icons.Rounded.Check
                    } else {
                        Icons.AutoMirrored.Rounded.ArrowForward
                    },
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OverviewMetric(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    numberSize: androidx.compose.ui.unit.TextUnit = 40.sp
) {
    val unit = stringResource(R.string.set_days_unit_short)
    val a11yDescription = stringResource(R.string.set_metric_description, label, value)
    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = a11yDescription
        }
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value.toString(),
                style = AppType.settingsHeroValue(numberSize),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
            Text(
                text = unit,
                style = AppType.settingsHeroUnit(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
            )
        }
        Text(
            text = label,
            style = AppType.settingsHeroLabel(),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1
        )
    }
}

@Composable
private fun AppearanceSection(
    dynamicColorEnabled: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit
) {
    M3SettingsSection(title = stringResource(R.string.set_group_appearance)) {
        item {
            M3SwitchRow(
                label = stringResource(R.string.set_dynamic_color),
                description = stringResource(R.string.set_dynamic_color_description),
                checked = dynamicColorEnabled,
                onCheckedChange = onToggleDynamicColor,
                icon = Icons.Rounded.Palette,
                tone = SettingsIconTone.Info
            )
        }
    }
}

@Composable
private fun RemindersSection(
    remindersEnabled: Boolean,
    selected: Boolean?,
    onNavigateToReminders: () -> Unit
) {
    M3SettingsSection(title = stringResource(R.string.set_group_reminders)) {
        item {
            M3SettingRow(
                title = stringResource(R.string.set_reminders),
                supporting = if (remindersEnabled) {
                    stringResource(R.string.set_state_on)
                } else {
                    stringResource(R.string.set_state_off)
                },
                icon = Icons.Rounded.Notifications,
                tone = SettingsIconTone.Reminders,
                selected = selected,
                onClick = onNavigateToReminders
            )
        }
    }
}

@Composable
private fun DataSection(
    appLockEnabled: Boolean,
    privacyModeEnabled: Boolean,
    selectedPrivacy: Boolean?,
    selectedDataManagement: Boolean?,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit
) {
    M3SettingsSection(title = stringResource(R.string.set_group_data)) {
        item {
            M3SettingRow(
                title = stringResource(R.string.set_privacy),
                supporting = privacySummary(appLockEnabled, privacyModeEnabled),
                icon = Icons.Rounded.Lock,
                tone = SettingsIconTone.Privacy,
                selected = selectedPrivacy,
                onClick = onNavigateToPrivacy
            )
        }
        item {
            M3SettingRow(
                title = stringResource(R.string.set_data_management),
                supporting = stringResource(R.string.set_data_management_summary),
                icon = Icons.Rounded.Folder,
                tone = SettingsIconTone.Data,
                selected = selectedDataManagement,
                onClick = onNavigateToDataManagement
            )
        }
    }
}

@Composable
private fun AboutSection(
    versionName: String,
    showAboutDialog: () -> Unit,
    onVersionClick: () -> Unit
) {
    M3SettingsSection(title = stringResource(R.string.set_about)) {
        item {
            M3SettingRow(
                title = stringResource(R.string.set_version_info),
                value = stringResource(R.string.set_version_prefix, versionName),
                showChevron = false,
                onClick = onVersionClick
            )
        }
        item {
            M3SettingRow(
                title = stringResource(R.string.set_app_intro),
                supporting = stringResource(R.string.set_about_row_summary),
                icon = Icons.Rounded.Info,
                tone = SettingsIconTone.Info,
                onClick = showAboutDialog
            )
        }
    }
}

@Composable
private fun PrivacyPromise(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )
            Text(
                text = stringResource(R.string.set_local_data_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun privacySummary(appLockEnabled: Boolean, privacyModeEnabled: Boolean): String {
    val lock = stringResource(
        if (appLockEnabled) R.string.set_app_lock_on else R.string.set_app_lock_off
    )
    if (!privacyModeEnabled) return lock
    return lock + " · " + stringResource(R.string.set_privacy_mode_on)
}

private fun settingsPreviewState(): SettingsUiState.Success = SettingsUiState.Success(
    autoCalculateCycle = true,
    cycleLengthDefault = 28,
    periodLengthDefault = 5,
    cycleLengthRange = 21..35,
    periodLengthRange = 3..7,
    lutealPhaseDefault = 14,
    notificationEnabled = true,
    notificationDaysBefore = 1,
    notificationTime = java.time.LocalTime.of(9, 0),
    themeMode = com.example.periodvibe.domain.model.Settings.ThemeMode.SYSTEM,
    dynamicColorEnabled = false,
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
)

@Composable
private fun SettingsExpressivePreviewFrame(state: SettingsUiState.Success) {
    SettingsExpressiveScaffold(
        onNavigateBack = {},
        contentPadding = PaddingValues(0.dp)
    ) { bodyPadding, contentWidth, compactHeight ->
        SettingsExpressiveContent(
            state = state,
            selectedItem = null,
            compactHeight = compactHeight,
            contentWidth = contentWidth,
            innerPadding = bodyPadding,
            onNavigateToCycleParameters = {},
            onNavigateToReminders = {},
            onNavigateToPrivacy = {},
            onNavigateToDataManagement = {},
            onNavigateToDeveloperOptions = {},
            onToggleDynamicColor = {}
        )
    }
}

@Preview(showBackground = true, name = "设置 · 竖屏")
@Composable
private fun SettingsExpressivePreview() {
    PeriodVibeTheme {
        SettingsExpressivePreviewFrame(settingsPreviewState())
    }
}

@Preview(
    showBackground = true,
    name = "设置 · 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SettingsExpressiveDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        SettingsExpressivePreviewFrame(settingsPreviewState())
    }
}

@Preview(showBackground = true, name = "设置 · 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun SettingsExpressiveLandscapePreview() {
    PeriodVibeTheme {
        SettingsExpressivePreviewFrame(settingsPreviewState())
    }
}

@Preview(showBackground = true, name = "设置 · 平板", widthDp = 1180, heightDp = 820)
@Composable
private fun SettingsExpressiveTabletPreview() {
    PeriodVibeTheme {
        SettingsExpressivePreviewFrame(settingsPreviewState())
    }
}

@Preview(showBackground = true, name = "设置 · 错误态", widthDp = 400, heightDp = 800)
@Composable
private fun SettingsExpressiveErrorPreview() {
    PeriodVibeTheme {
        SettingsExpressiveScaffold(
            onNavigateBack = {},
            contentPadding = PaddingValues(0.dp)
        ) { bodyPadding, _, _ ->
            SettingsExpressiveError(innerPadding = bodyPadding, onRetry = {})
        }
    }
}

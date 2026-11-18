package com.example.periodvibe.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.graphics.drawable.toBitmap
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.home.topTabBarInset
import com.example.periodvibe.ui.settings.components.LocalSettingsListDetailPane
import com.example.periodvibe.ui.theme.CardShape
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AppUtils

// ============================================================================
// 设置主页 · Material 3 Expressive 版（实验性重构）。
//
// 原 iOS 分组列表实现仍保留在 SettingsScreen.kt 里用于对照与回滚：
// PeriodVibeNavHost 只改了一行（SettingsScreen → SettingsExpressiveScreen）。
//
// 重构要点（不是"把圆角调大"，而是信息结构与组件语义换成 M3）：
// 1. 顶栏用 M3 的 LargeFlexibleTopAppBar（大标题 + 副标题，随滚动收起）；
//    高度紧凑的窗口（手机横屏等）自动降级为单行 TopAppBar，避免顶栏吃掉四成高度。
// 2. "周期参数"从一行导航升级为概览卡（primaryContainer）：周期 / 经期 / 黄体期
//    三个关键数字在设置页就能读到——全页唯一的高饱和表达，其余内容保持平静。
// 3. 分组 = section header + 单张列表卡（surfaceContainerLow，超椭圆圆角），
//    行是标准列表行：前导色调图标 + 标题/说明 + chevron，不再给每一行套卡片。
// 4. 二选一（玻璃效果）用 M3 的 SingleChoiceSegmentedButtonRow：单选语义、
//    选中态自带形状形变，不再自绘 iOS 分段控件。
// 5. 自适应：≥720dp 双列（左 = 概览/提醒/外观，右 = 数据与隐私/关于/承诺），
//    窄窗单列限宽 640dp；宽屏/横屏双列一屏放得下。
// 6. 无障碍：行高 ≥64dp、分段控件 ≥48dp、装饰图标 contentDescription = null、
//    行用 Role.Button、返回钮有可读名称；颜色全部走 MaterialTheme 语义角色，
//    深浅色两套主题都能直接成立。
// ============================================================================

@Composable
fun SettingsExpressiveScreen(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    // 关于已并进本页：只剩"版本行连点 10 次"这个隐藏入口要去开发者选项
    onNavigateToDeveloperOptions: () -> Unit,
    // 设置从首页/日历 3 点菜单压栈进入：传入返回回调即在顶栏左侧出返回钮
    // （宽屏 list/detail 的列表栏里自动隐藏）
    onNavigateBack: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is SettingsUiState.Loading -> SettingsExpressiveLoading(modifier = modifier)
        is SettingsUiState.Success -> SettingsExpressiveContent(
            onNavigateToCycleParameters = onNavigateToCycleParameters,
            onNavigateToReminders = onNavigateToReminders,
            onNavigateToPrivacy = onNavigateToPrivacy,
            onNavigateToDataManagement = onNavigateToDataManagement,
            onNavigateToDeveloperOptions = onNavigateToDeveloperOptions,
            onNavigateBack = onNavigateBack,
            glassEffect = state.glassEffect,
            onGlassEffectChange = viewModel::setGlassEffect,
            cycleDays = state.cycleLengthDefault,
            periodDays = state.periodLengthDefault,
            lutealDays = state.lutealPhaseDefault,
            remindersEnabled = state.notificationEnabled,
            appLockEnabled = state.appLockEnabled,
            privacyModeEnabled = state.privacyModeEnabled,
            contentPadding = contentPadding,
            modifier = modifier
        )
    }
}

/** 加载态：M3 Expressive 的形变加载指示器 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsExpressiveLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        LoadingIndicator(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsExpressiveContent(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToDeveloperOptions: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    glassEffect: Settings.GlassEffect = Settings.GlassEffect.REGULAR,
    onGlassEffectChange: (Settings.GlassEffect) -> Unit = {},
    cycleDays: Int = 28,
    periodDays: Int = 5,
    lutealDays: Int = 14,
    remindersEnabled: Boolean = true,
    appLockEnabled: Boolean = false,
    privacyModeEnabled: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val title = stringResource(R.string.set_title)
    val context = LocalContext.current
    val versionName = remember { AppUtils.getVersionName(context) }
    var showAboutDialog by rememberSaveable { mutableStateOf(false) }
    // 版本行的隐藏入口：8 秒内连点 10 次进开发者选项（彩蛋随版本行一起保留）
    var versionClickCount by remember { mutableIntStateOf(0) }
    var versionFirstClickAt by remember { mutableLongStateOf(0L) }
    val scrollState = rememberScrollState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    // 双栏的列表栏里不出返回钮（返回语义交给详情栏与系统返回）
    val listDetailPane = LocalSettingsListDetailPane.current
    // 高度紧凑的窗口（手机横屏等）不放大标题栏
    val compactHeight = LocalConfiguration.current.screenHeightDp < 520
    // 大屏 chrome（宽 ≥600dp 且高 ≥480dp，见 MainActivity）把导航收在顶部悬浮胶囊里：
    // 本页的 M3 顶栏要让到胶囊下沿，否则（大标题收起后）标题会钻到胶囊底下。
    // list/detail 的列表栏里胶囊由宿主让位，这里不再重复让。
    val reserveTopTabBar = !listDetailPane &&
        LocalConfiguration.current.screenWidthDp >= 600 &&
        LocalConfiguration.current.screenHeightDp >= 480
    val topBarExtraTop = if (reserveTopTabBar) topTabBarInset(0.dp) else 0.dp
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

    MaterialExpressiveTheme(
        colorScheme = MaterialTheme.colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MaterialTheme.shapes,
        typography = MaterialTheme.typography
    ) {
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surface,
            // inset 由顶栏与滚动体各自消费，这里不再裁一层视口
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (compactHeight) {
                    // 矮窗：单行顶栏。M3 的大标题栏在紧凑高度下会把正文挤到导航条下面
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
                        scrollBehavior = scrollBehavior,
                        modifier = Modifier.padding(top = topBarExtraTop)
                    )
                } else {
                    LargeFlexibleTopAppBar(
                        // 标题/副标题不写死字号：大标题栏自己按展开/收起插值文本样式，
                        // 外部覆盖 style 会让收起态停在 32sp（读作"没缩进去"）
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
                        scrollBehavior = scrollBehavior,
                        modifier = Modifier.padding(top = topBarExtraTop)
                    )
                }
            }
        ) { innerPadding ->
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val twoColumn = maxWidth >= 720.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        // 内容让开横向挖孔；顶栏材质由顶栏自己处理
                        .horizontalCutoutInsets()
                        .padding(
                            top = innerPadding.calculateTopPadding(),
                            bottom = contentPadding.calculateBottomPadding() + 32.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = if (twoColumn) 1080.dp else 640.dp)
                            .fillMaxWidth()
                            .padding(horizontal = if (twoColumn) 24.dp else 16.dp)
                    ) {
                        if (twoColumn) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    CycleOverviewCard(
                                        cycleDays = cycleDays,
                                        periodDays = periodDays,
                                        lutealDays = lutealDays,
                                        onAdjust = onNavigateToCycleParameters,
                                        compact = compactHeight
                                    )
                                    RemindersSection(
                                        remindersEnabled = remindersEnabled,
                                        onNavigateToReminders = onNavigateToReminders
                                    )
                                    AppearanceSection(
                                        glassEffect = glassEffect,
                                        onGlassEffectChange = onGlassEffectChange
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 8.dp)
                                ) {
                                    DataSection(
                                        appLockEnabled = appLockEnabled,
                                        privacyModeEnabled = privacyModeEnabled,
                                        onNavigateToPrivacy = onNavigateToPrivacy,
                                        onNavigateToDataManagement = onNavigateToDataManagement
                                    )
                                    AboutSection(
                                        versionName = versionName,
                                        showAboutDialog = { showAboutDialog = true },
                                        onVersionClick = {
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
                                    )
                                    PrivacyPromise()
                                }
                            }
                        } else {
                            CycleOverviewCard(
                                cycleDays = cycleDays,
                                periodDays = periodDays,
                                lutealDays = lutealDays,
                                onAdjust = onNavigateToCycleParameters,
                                compact = compactHeight
                            )
                            RemindersSection(
                                remindersEnabled = remindersEnabled,
                                onNavigateToReminders = onNavigateToReminders
                            )
                            AppearanceSection(
                                glassEffect = glassEffect,
                                onGlassEffectChange = onGlassEffectChange
                            )
                            DataSection(
                                appLockEnabled = appLockEnabled,
                                privacyModeEnabled = privacyModeEnabled,
                                onNavigateToPrivacy = onNavigateToPrivacy,
                                onNavigateToDataManagement = onNavigateToDataManagement
                            )
                            AboutSection(
                                versionName = versionName,
                                showAboutDialog = { showAboutDialog = true },
                                onVersionClick = {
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
                            )
                            PrivacyPromise()
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        ExpressiveAboutDialog(onDismiss = { showAboutDialog = false })
    }
}

// ----------------------------------------------------------------------------
// 关于卡：M3 对话框（原 AboutDialog 是 iOS 玻璃弹窗，留在设置子页共用）。
// 内容与原来一致：应用图标 / 名称 / 版本 / 一句简介 / 能力清单，收尾一枚文字按钮。
// ----------------------------------------------------------------------------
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
        Triple(
            Icons.Rounded.CalendarMonth,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        ) to (stringResource(R.string.set_feature_cycle_prediction) to
            stringResource(R.string.set_feature_cycle_prediction_sub)),
        Triple(
            Icons.Rounded.Notifications,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        ) to (stringResource(R.string.set_feature_smart_reminders) to
            stringResource(R.string.set_feature_smart_reminders_sub)),
        Triple(
            Icons.Rounded.Lock,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        ) to (stringResource(R.string.set_feature_privacy) to
            stringResource(R.string.set_feature_privacy_sub)),
        Triple(
            Icons.Rounded.Folder,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        ) to (stringResource(R.string.set_feature_data_export) to
            stringResource(R.string.set_feature_data_export_sub))
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier.size(52.dp)
                    )
                    Column {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.set_version_prefix, versionName) +
                                " · " + stringResource(R.string.set_about_pill_local),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.set_about_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp)
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                features.forEach { (style, text) ->
                    val (icon, container, onIcon) = style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = container, modifier = Modifier.size(32.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = onIcon,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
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
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp)
                ) {
                    Text(text = stringResource(R.string.set_close))
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 概览卡：全页唯一的 M3E 高饱和表达。三个关键数字直接可读，入口是卡内文字按钮。
// ----------------------------------------------------------------------------
@Composable
private fun CycleOverviewCard(
    cycleDays: Int,
    periodDays: Int,
    lutealDays: Int,
    onAdjust: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compact) 4.dp else 8.dp, bottom = if (compact) 16.dp else 24.dp),
        shape = CardShape,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(modifier = Modifier.padding(if (compact) 20.dp else 24.dp)) {
            Text(
                text = stringResource(R.string.set_cycle_overview),
                style = MaterialTheme.typography.titleSmall.copy(letterSpacing = 0.2.sp),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            // 矮窗不再放这句说明：横屏时每一行的高度都直接换成"能不能一屏看完"
            if (!compact) {
                Text(
                    text = stringResource(R.string.set_cycle_overview_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.padding(top = 2.dp)
                )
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
            TextButton(
                onClick = onAdjust,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier.padding(top = if (compact) 0.dp else 8.dp)
            ) {
                Text(
                    text = stringResource(R.string.set_cycle_parameters),
                    style = MaterialTheme.typography.labelLarge
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 6.dp)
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
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = numberSize,
                    lineHeight = numberSize * 1.1f,
                    letterSpacing = 0.sp
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )
            Text(
                text = stringResource(R.string.set_days_unit_short),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}

// ----------------------------------------------------------------------------
// 分组：section header + 单张列表卡。行与行之间用 outlineVariant 发丝线。
// ----------------------------------------------------------------------------
@Composable
private fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column { content() }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * 列表行：前导色调图标 + 标题/说明 + 可选尾部值 + chevron。
 *
 * 点击区覆盖整行（≥64dp 高，满足 48dp 最小可点区）；图标是装饰性的，
 * 语义由整行的文字承担——读屏念的是标题与说明，不是图标。
 */
@Composable
private fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    value: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    container: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondaryContainer,
    onIcon: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSecondaryContainer,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (icon != null) {
            Surface(shape = CircleShape, color = container, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = onIcon,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showChevron && onClick != null) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

// ----------------------------------------------------------------------------
// 各分组：抽成独立函数，双列/单列两条分支共用同一份内容与顺序
// ----------------------------------------------------------------------------
@Composable
private fun RemindersSection(
    remindersEnabled: Boolean,
    onNavigateToReminders: () -> Unit
) {
    SettingsSection(title = stringResource(R.string.set_group_cycle)) {
        SettingRow(
            title = stringResource(R.string.set_reminders),
            supporting = if (remindersEnabled) {
                stringResource(R.string.set_state_on)
            } else {
                stringResource(R.string.set_state_off)
            },
            icon = Icons.Rounded.Notifications,
            container = MaterialTheme.colorScheme.secondaryContainer,
            onIcon = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onNavigateToReminders
        )
    }
}

@Composable
private fun AppearanceSection(
    glassEffect: Settings.GlassEffect,
    onGlassEffectChange: (Settings.GlassEffect) -> Unit
) {
    SettingsSection(title = stringResource(R.string.set_group_appearance)) {
        GlassEffectItem(
            glassEffect = glassEffect,
            onGlassEffectChange = onGlassEffectChange
        )
    }
}

@Composable
private fun DataSection(
    appLockEnabled: Boolean,
    privacyModeEnabled: Boolean,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit
) {
    SettingsSection(title = stringResource(R.string.set_group_data)) {
        SettingRow(
            title = stringResource(R.string.set_privacy),
            supporting = privacySummary(appLockEnabled, privacyModeEnabled),
            icon = Icons.Rounded.Lock,
            container = MaterialTheme.colorScheme.primaryContainer,
            onIcon = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onNavigateToPrivacy
        )
        SettingRowDivider()
        SettingRow(
            title = stringResource(R.string.set_data_management),
            supporting = stringResource(R.string.set_data_management_summary),
            icon = Icons.Rounded.Folder,
            container = MaterialTheme.colorScheme.secondaryContainer,
            onIcon = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = onNavigateToDataManagement
        )
    }
}

@Composable
private fun AboutSection(
    versionName: String,
    showAboutDialog: () -> Unit,
    onVersionClick: () -> Unit
) {
    SettingsSection(title = stringResource(R.string.set_about)) {
        SettingRow(
            title = stringResource(R.string.set_version_info),
            value = stringResource(R.string.set_version_prefix, versionName),
            showChevron = false,
            onClick = onVersionClick
        )
        SettingRowDivider()
        SettingRow(
            title = stringResource(R.string.set_app_intro),
            supporting = stringResource(R.string.set_about_description),
            icon = Icons.Rounded.Info,
            container = MaterialTheme.colorScheme.tertiaryContainer,
            onIcon = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = showAboutDialog
        )
    }
}

// ----------------------------------------------------------------------------
// 玻璃效果：M3 的 SingleChoiceSegmentedButtonRow（二选一的标准控件）
// ----------------------------------------------------------------------------
@Composable
private fun GlassEffectItem(
    glassEffect: Settings.GlassEffect,
    onGlassEffectChange: (Settings.GlassEffect) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = if (glassEffect == Settings.GlassEffect.CLEAR) 1 else 0
    val options = listOf(
        stringResource(R.string.set_glass_effect_regular),
        stringResource(R.string.set_glass_effect_clear)
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.set_glass_effect),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = stringResource(R.string.set_glass_effect_description),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 56.dp, top = 4.dp, bottom = 12.dp)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            options.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = selectedIndex == index,
                    onClick = {
                        onGlassEffectChange(
                            if (index == 1) Settings.GlassEffect.CLEAR else Settings.GlassEffect.REGULAR
                        )
                    },
                    // M3 分段按钮容器高 40dp，这里补到 48dp 的可点区
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
                ) {
                    Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// 隐私承诺：页面末尾的一枚低饱和容器（secondaryContainer）
// ----------------------------------------------------------------------------
@Composable
private fun PrivacyPromise(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(16.dp),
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

// ----------------------------------------------------------------------------
// 预览：手机竖屏 / 深色 / 横屏双列 / 平板
// ----------------------------------------------------------------------------
@Preview(showBackground = true, name = "设置 · M3E 竖屏")
@Composable
private fun SettingsExpressivePreview() {
    PeriodVibeTheme {
        SettingsExpressiveContent(
            onNavigateToCycleParameters = {},
            onNavigateToReminders = {},
            onNavigateToPrivacy = {},
            onNavigateToDataManagement = {},
            onNavigateToDeveloperOptions = {}
        )
    }
}

@Preview(
    showBackground = true,
    name = "设置 · M3E 深色",
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SettingsExpressiveDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        SettingsExpressiveContent(
            onNavigateToCycleParameters = {},
            onNavigateToReminders = {},
            onNavigateToPrivacy = {},
            onNavigateToDataManagement = {},
            onNavigateToDeveloperOptions = {}
        )
    }
}

@Preview(showBackground = true, name = "设置 · M3E 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun SettingsExpressiveLandscapePreview() {
    PeriodVibeTheme {
        SettingsExpressiveContent(
            onNavigateToCycleParameters = {},
            onNavigateToReminders = {},
            onNavigateToPrivacy = {},
            onNavigateToDataManagement = {},
            onNavigateToDeveloperOptions = {}
        )
    }
}

@Preview(showBackground = true, name = "设置 · M3E 平板", widthDp = 1180, heightDp = 820)
@Composable
private fun SettingsExpressiveTabletPreview() {
    PeriodVibeTheme {
        SettingsExpressiveContent(
            onNavigateToCycleParameters = {},
            onNavigateToReminders = {},
            onNavigateToPrivacy = {},
            onNavigateToDataManagement = {},
            onNavigateToDeveloperOptions = {}
        )
    }
}

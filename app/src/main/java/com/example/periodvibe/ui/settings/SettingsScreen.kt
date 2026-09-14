package com.example.periodvibe.ui.settings

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.ui.theme.SettingsCardShape
import kotlinx.coroutines.delay

// 设置主页在大屏（rail 可见）下的双栏模式：
// 左栏固定宽度导航列表 + 右栏内嵌当前选中的子页面内容，避免大屏整页跳转。
// 小屏完全维持原单栏跳转行为。

// 大屏双栏时左侧导航列表的固定宽度
private val SettingsNavPaneWidth = 320.dp

// 当前选中的双栏子页备份：语言切换触发 key() 重启会销毁 SaveableStateHolder 中的状态，
// 用它作为恢复来源，保证右侧栏停留在原页面
private var selectedDetailBackup: SettingsDetailKey? = null

// 小屏→大屏切换时，导航层弹栈前记录待恢复的 detail key，供 SettingsContent 消费
private var pendingDetailKey: SettingsDetailKey? = null

/** 小屏→大屏切换时，导航层在弹栈前调用，记录需要恢复的右栏子页 */
internal fun setPendingSettingsDetail(key: SettingsDetailKey) {
    pendingDetailKey = key
}

/** 消费待恢复的 detail key（读取后清空，避免重复使用） */
private fun consumePendingSettingsDetail(): SettingsDetailKey? {
    val v = pendingDetailKey
    pendingDetailKey = null
    return v
}

// 双栏模式下的子页面 key，与 Screen.CycleParameters 等导航目的地一一对应
enum class SettingsDetailKey {
    CYCLE_PARAMETERS,
    REMINDERS,
    THEME,
    LANGUAGE,
    PRIVACY,
    DATA_MANAGEMENT,
    ABOUT;

    companion object {
        fun fromScreen(screen: Screen): SettingsDetailKey? = when (screen) {
            Screen.CycleParameters -> CYCLE_PARAMETERS
            Screen.Reminders -> REMINDERS
            Screen.Theme -> THEME
            Screen.Language -> LANGUAGE
            Screen.Privacy -> PRIVACY
            Screen.DataManagement -> DATA_MANAGEMENT
            Screen.About -> ABOUT
            else -> null
        }
    }

    fun toScreen(): Screen = when (this) {
        CYCLE_PARAMETERS -> Screen.CycleParameters
        REMINDERS -> Screen.Reminders
        THEME -> Screen.Theme
        LANGUAGE -> Screen.Language
        PRIVACY -> Screen.Privacy
        DATA_MANAGEMENT -> Screen.DataManagement
        ABOUT -> Screen.About
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToLanguage: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToAbout: () -> Unit,
    modifier: Modifier = Modifier,
    // 大屏双栏：右栏内嵌的子页面内容（由 NavHost 按当前选中项提供），null 时单栏跳转模式
    detailContent: (@Composable (SettingsDetailKey) -> Unit)? = null,
    // 初始选中的子页（从小屏展开到大屏时，保持当前子页面不丢失）
    initialDetail: SettingsDetailKey? = null,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsContent(
        uiState = uiState,
        onNavigateToCycleParameters = onNavigateToCycleParameters,
        onNavigateToReminders = onNavigateToReminders,
        onNavigateToTheme = onNavigateToTheme,
        onNavigateToLanguage = onNavigateToLanguage,
        onNavigateToPrivacy = onNavigateToPrivacy,
        onNavigateToDataManagement = onNavigateToDataManagement,
        onNavigateToAbout = onNavigateToAbout,
        detailContent = detailContent,
        initialDetail = initialDetail,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsContent(
    uiState: SettingsUiState,
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToLanguage: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToAbout: () -> Unit,
    detailContent: (@Composable (SettingsDetailKey) -> Unit)? = null,
    initialDetail: SettingsDetailKey? = null,
    modifier: Modifier = Modifier
) {
    when (uiState) {
        is SettingsUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                BloomLoadingIndicator()
            }
        }
        is SettingsUiState.Success -> {
            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                val twoPane = detailContent != null && maxWidth >= 700.dp
                // 双栏下当前选中的子页：优先级依次为
                // 小屏→大屏的 pending key > 语言切换备份 > initialDetail > 默认第一个
                var selectedDetail by rememberSaveable {
                    mutableStateOf(
                        consumePendingSettingsDetail()
                            ?: selectedDetailBackup?.also { selectedDetailBackup = null }
                            ?: initialDetail
                            ?: SettingsDetailKey.CYCLE_PARAMETERS
                    )
                }
                // 保持备份同步，确保语言切换后 key() 重启时能恢复右侧栏当前选中项
                SideEffect {
                    selectedDetailBackup = selectedDetail
                }
                // 小屏→大屏：若 rememberSaveable 恢复了旧值（初始化器未执行），
                // 这里用导航层记录的 pending key 修正选中项
                val pendingDetail = consumePendingSettingsDetail()
                if (pendingDetail != null && selectedDetail != pendingDetail) {
                    selectedDetail = pendingDetail
                }
                // 如果 initialDetail 与当前值不同（小屏→大屏时），更新选中项
                if (initialDetail != null && selectedDetail != initialDetail) {
                    selectedDetail = initialDetail
                }

                // 大屏→小屏切换：将当前选中的子页同步到导航
                // 仅在 twoPane 从 true 变为 false 时触发一次，避免小屏初始加载误跳转
                var wasTwoPane by remember { mutableStateOf(false) }
                if (!twoPane && wasTwoPane) {
                    LaunchedEffect(selectedDetail) {
                        when (selectedDetail) {
                            SettingsDetailKey.CYCLE_PARAMETERS -> onNavigateToCycleParameters()
                            SettingsDetailKey.REMINDERS -> onNavigateToReminders()
                            SettingsDetailKey.THEME -> onNavigateToTheme()
                            SettingsDetailKey.LANGUAGE -> onNavigateToLanguage()
                            SettingsDetailKey.PRIVACY -> onNavigateToPrivacy()
                            SettingsDetailKey.DATA_MANAGEMENT -> onNavigateToDataManagement()
                            SettingsDetailKey.ABOUT -> onNavigateToAbout()
                        }
                    }
                }
                wasTwoPane = twoPane

                if (twoPane) {
                    SettingsTwoPaneContent(
                        selectedDetail = selectedDetail,
                        onDetailSelected = { selectedDetail = it },
                        detailContent = detailContent,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(AppSpacing.lg)
                        ) {
                            SettingsNavCard(
                                selectedItem = null,
                                onItemSelected = { key ->
                                    when (key) {
                                        SettingsDetailKey.CYCLE_PARAMETERS -> onNavigateToCycleParameters()
                                        SettingsDetailKey.REMINDERS -> onNavigateToReminders()
                                        SettingsDetailKey.THEME -> onNavigateToTheme()
                                        SettingsDetailKey.LANGUAGE -> onNavigateToLanguage()
                                        SettingsDetailKey.PRIVACY -> onNavigateToPrivacy()
                                        SettingsDetailKey.DATA_MANAGEMENT -> onNavigateToDataManagement()
                                        SettingsDetailKey.ABOUT -> onNavigateToAbout()
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(AppSpacing.xl))

                            SettingsPrivacyCard()
                        }
                    }
                }
            }
        }
    }
}

// 双栏主体：左栏固定宽导航列表（带选中高亮），右栏内嵌子页面内容
@Composable
private fun SettingsTwoPaneContent(
    selectedDetail: SettingsDetailKey,
    onDetailSelected: (SettingsDetailKey) -> Unit,
    detailContent: @Composable (SettingsDetailKey) -> Unit,
    modifier: Modifier = Modifier
) {
    // 记录左栏高度，使右栏与之等高
    var leftColumnHeightDp by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(AppSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xl),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .width(SettingsNavPaneWidth)
                .onGloballyPositioned { coordinates ->
                    leftColumnHeightDp = with(density) { coordinates.size.height.toDp() }
                },
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xl)
        ) {
            SettingsNavCard(
                selectedItem = selectedDetail,
                onItemSelected = onDetailSelected
            )
            // 左栏下方保留隐私说明卡，右栏空态时也复用
            SettingsPrivacyCard()
        }

        // 右栏：与左栏等高 + 顶部对齐的内嵌子页面
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (leftColumnHeightDp > 0.dp) Modifier.height(leftColumnHeightDp) else Modifier),
            contentAlignment = Alignment.TopCenter
        ) {
            detailContent(selectedDetail)
        }
    }
}

// 设置项导航卡（单栏=全部跳转；双栏=选中高亮）
@Composable
private fun SettingsNavCard(
    selectedItem: SettingsDetailKey?,
    onItemSelected: (SettingsDetailKey) -> Unit
) {
    val items = listOf(
        Triple(Icons.Default.DataUsage, stringResource(R.string.set_cycle_parameters), SettingsDetailKey.CYCLE_PARAMETERS),
        Triple(Icons.Default.Notifications, stringResource(R.string.set_reminders), SettingsDetailKey.REMINDERS),
        Triple(Icons.Default.Palette, stringResource(R.string.set_theme), SettingsDetailKey.THEME),
        Triple(Icons.Default.Language, stringResource(R.string.set_language), SettingsDetailKey.LANGUAGE),
        Triple(Icons.Default.Lock, stringResource(R.string.set_privacy), SettingsDetailKey.PRIVACY),
        Triple(Icons.Default.Folder, stringResource(R.string.set_data_management), SettingsDetailKey.DATA_MANAGEMENT),
        Triple(Icons.Default.Info, stringResource(R.string.set_about), SettingsDetailKey.ABOUT)
    )

    // 列表入场动效：淡入 + 轻微缩放（与首页 Hero 动效同款：tween 淡入，spring 弹性收尾）
    var heroEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { heroEntered = true }
    val heroAlpha by animateFloatAsState(
        targetValue = if (heroEntered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 350,
            easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
        ),
        label = "settingsNavAlpha"
    )
    val heroScale by animateFloatAsState(
        targetValue = if (heroEntered) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "settingsNavScale"
    )

    // 单张容器色圆角卡片（非纯白，更易读），内部用细分隔线分隔各设置项
    Surface(
        shape = SettingsCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = heroScale
                scaleY = heroScale
                alpha = heroAlpha
            }
    ) {
        Column {
            items.forEachIndexed { index, item ->
                SettingsRow(
                    icon = item.first,
                    label = item.second,
                    selected = selectedItem == item.third,
                    // 双栏时右栏已展示内容，行尾箭头无意义；单栏保留跳转指示
                    showChevron = selectedItem == null,
                    onClick = { onItemSelected(item.third) }
                )
                if (index != items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = AppSpacing.xl),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    )
                }
            }
        }
    }
}

// 隐私说明卡：主色圆形徽章 + 居中说明文字（容器色更深的层级以与列表卡区分）
@Composable
private fun SettingsPrivacyCard() {
    // 入场动效：与列表卡同款淡入 + 轻微缩放，但延迟 120ms，形成先后出现的层次感
    var heroEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120)
        heroEntered = true
    }
    val heroAlpha by animateFloatAsState(
        targetValue = if (heroEntered) 1f else 0f,
        animationSpec = tween(
            durationMillis = 350,
            easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
        ),
        label = "settingsPrivacyAlpha"
    )
    val heroScale by animateFloatAsState(
        targetValue = if (heroEntered) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "settingsPrivacyScale"
    )

    Surface(
        shape = SettingsCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = heroScale
                scaleY = heroScale
                alpha = heroAlpha
            }
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = SettingsCardShape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.set_local_data_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 200.dp)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean = false,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    // 双栏选中态：次级容器色背景块（M3 选中指示，与导航栏选中色一致）
                    Modifier.background(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(
                            topStart = if (selected) 12.dp else 0.dp,
                            bottomStart = if (selected) 12.dp else 0.dp,
                            topEnd = 0.dp,
                            bottomEnd = 0.dp
                        )
                    )
                } else {
                    Modifier
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg)
            .semantics { if (selected) this.selected = true },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(AppSpacing.lg))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f)
        )
        if (showChevron) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, name = "设置页面")
@Composable
private fun SettingsScreenPreview() {
    PeriodVibeTheme {
        androidx.compose.material3.Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                androidx.compose.material3.TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.set_title),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        ) { paddingValues ->
            SettingsContent(
                uiState = SettingsUiState.Success(
                    autoCalculateCycle = true,
                    cycleLengthDefault = 28,
                    periodLengthDefault = 5,
                    cycleLengthRange = 21..35,
                    periodLengthRange = 3..7,
                    lutealPhaseDefault = 14,
                    notificationEnabled = true,
                    notificationDaysBefore = 2,
                    notificationTime = java.time.LocalTime.of(9, 0),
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
                onNavigateToCycleParameters = { },
                onNavigateToReminders = { },
                onNavigateToTheme = { },
                onNavigateToLanguage = { },
                onNavigateToPrivacy = { },
                onNavigateToDataManagement = { },
                onNavigateToAbout = { },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

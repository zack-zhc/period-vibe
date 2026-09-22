package com.example.periodvibe.ui.settings

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.navigation.Screen
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PhaseFollicularDark
import com.example.periodvibe.ui.theme.PhaseFollicularLight
import com.example.periodvibe.ui.theme.PhaseLutealDark
import com.example.periodvibe.ui.theme.PhaseLutealLight
import com.example.periodvibe.ui.theme.PhaseOvulationDark
import com.example.periodvibe.ui.theme.PhaseOvulationLight
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import kotlinx.coroutines.delay

// 设置主页分组 tonal 卡：CYCLE / PERSONALIZE / DATA & PRIVACY 三组 + 隐私承诺卡，
// 手机单列堆叠；大屏（≥600dp）2×2 tile 网格、限宽 760dp 居中。
// 导航栈不随屏幕尺寸变化：设置子页一律整页跳转（与手机一致）。

// 分组卡统一 28dp 大圆角（统计卡同族）
private val GroupCutA = RoundedCornerShape(28.dp)
private val GroupCutB = RoundedCornerShape(28.dp)
private val GroupCutC = RoundedCornerShape(28.dp)
private val GroupCutD = RoundedCornerShape(28.dp)

// 大屏 2×2 网格限宽
private val WideGridMaxWidth = 760.dp

// 设置项 key，与导航目的地一一对应（仅页内分组使用）
private enum class SettingsItemKey {
    CYCLE_PARAMETERS, REMINDERS, THEME, LANGUAGE, PRIVACY, DATA_MANAGEMENT, ABOUT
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
    // edge-to-edge：Scaffold insets 交给滚动体 contentPadding，不在外层裁剪视口
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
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
        contentPadding = contentPadding,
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
    contentPadding: PaddingValues = PaddingValues(0.dp),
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
            val navigate: (SettingsItemKey) -> Unit = { key ->
                when (key) {
                    SettingsItemKey.CYCLE_PARAMETERS -> onNavigateToCycleParameters()
                    SettingsItemKey.REMINDERS -> onNavigateToReminders()
                    SettingsItemKey.THEME -> onNavigateToTheme()
                    SettingsItemKey.LANGUAGE -> onNavigateToLanguage()
                    SettingsItemKey.PRIVACY -> onNavigateToPrivacy()
                    SettingsItemKey.DATA_MANAGEMENT -> onNavigateToDataManagement()
                    SettingsItemKey.ABOUT -> onNavigateToAbout()
                }
            }

            BoxWithConstraints(
                // edge-to-edge：横向挖孔/系统栏为永久遮挡，在滚动体外消费；纵向 inset 交给滚动体
                modifier = modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                // 宽窗（含手机横屏）统一 2×2 tile 网格；竖屏窄窗单列。
                // 垂直方向靠 align(Center) 自适应：内容矮于视口时整体居中（大屏观感），
                // 高于视口（手机横屏矮窗）时滚动 Column 撑满视口、贴顶可完整滚到首行
                val twoColumns = maxWidth >= 600.dp
                if (twoColumns) {
                    // 大屏：2×2 tile 网格，限宽居中；矮窗可滚动兜底。
                    // 居中用 align(Center) 而非 contentAlignment：内容矮于视口时整体居中，
                    // 高于视口时 Column 撑满视口从顶部开始滚，首行不会被裁到滚不到的区域
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .widthIn(max = WideGridMaxWidth)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                // edge-to-edge：顶/底 inset 挂进 verticalScroll 之后的 padding，静止避开顶栏、滚到底贴屏幕底边
                                .padding(
                                    start = AppSpacing.lg,
                                    top = contentPadding.calculateTopPadding() + AppSpacing.lg,
                                    end = AppSpacing.lg,
                                    bottom = AppSpacing.lg + contentPadding.calculateBottomPadding()
                                ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                SettingsGroupCard(
                                    caption = stringResource(R.string.set_group_cycle),
                                    containerColor = groupFollicular(),
                                    shape = GroupCutA,
                                    iconSize = 38.dp,
                                    delayIndex = 0,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    rows = groupRows(navigate).take(2)
                                )
                                SettingsGroupCard(
                                    caption = stringResource(R.string.set_group_personalize),
                                    containerColor = groupOvulation(),
                                    shape = GroupCutB,
                                    iconSize = 38.dp,
                                    delayIndex = 1,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    rows = groupRows(navigate).drop(2).take(2)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                SettingsGroupCard(
                                    caption = stringResource(R.string.set_group_data),
                                    containerColor = groupLuteal(),
                                    shape = GroupCutC,
                                    iconSize = 38.dp,
                                    delayIndex = 2,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    rows = groupRows(navigate).drop(4)
                                )
                                SettingsPrivacyCard(
                                    textMaxWidth = 280.dp,
                                    modifier = Modifier.weight(1f).fillMaxHeight()
                                )
                            }
                        }
                    }
                } else {
                    // 手机：单列堆叠，限宽 560dp 居中（沿用现版）
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                // edge-to-edge：顶/底 inset 挂进 verticalScroll 之后的 padding，静止避开顶栏、滚到底贴屏幕底边
                                .padding(
                                    start = AppSpacing.lg,
                                    top = contentPadding.calculateTopPadding() + AppSpacing.lg,
                                    end = AppSpacing.lg,
                                    bottom = AppSpacing.lg + contentPadding.calculateBottomPadding()
                                ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SettingsGroupCard(
                                caption = stringResource(R.string.set_group_cycle),
                                containerColor = groupFollicular(),
                                shape = GroupCutA,
                                delayIndex = 0,
                                modifier = Modifier.fillMaxWidth(),
                                rows = groupRows(navigate).take(2)
                            )
                            SettingsGroupCard(
                                caption = stringResource(R.string.set_group_personalize),
                                containerColor = groupOvulation(),
                                shape = GroupCutB,
                                delayIndex = 1,
                                modifier = Modifier.fillMaxWidth(),
                                rows = groupRows(navigate).drop(2).take(2)
                            )
                            SettingsGroupCard(
                                caption = stringResource(R.string.set_group_data),
                                containerColor = groupLuteal(),
                                shape = GroupCutC,
                                delayIndex = 2,
                                modifier = Modifier.fillMaxWidth(),
                                rows = groupRows(navigate).drop(4)
                            )
                            SettingsPrivacyCard(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

// 分组相色 tonal 底（与统计卡/日历同族）
@Composable
internal fun groupFollicular(): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return (if (isDark) PhaseFollicularDark else PhaseFollicularLight)
        .copy(alpha = if (isDark) 0.20f else 0.30f)
}

@Composable
internal fun groupOvulation(): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return (if (isDark) PhaseOvulationDark else PhaseOvulationLight)
        .copy(alpha = if (isDark) 0.20f else 0.26f)
}

@Composable
internal fun groupLuteal(): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return (if (isDark) PhaseLutealDark else PhaseLutealLight)
        .copy(alpha = if (isDark) 0.18f else 0.30f)
}

private data class SettingsRowData(
    val icon: ImageVector,
    val labelRes: Int,
    val onClick: () -> Unit
)

@Composable
private fun groupRows(navigate: (SettingsItemKey) -> Unit): List<SettingsRowData> = listOf(
    SettingsRowData(Icons.Default.DataUsage, R.string.set_cycle_parameters) { navigate(SettingsItemKey.CYCLE_PARAMETERS) },
    SettingsRowData(Icons.Default.Notifications, R.string.set_reminders) { navigate(SettingsItemKey.REMINDERS) },
    SettingsRowData(Icons.Default.Palette, R.string.set_theme) { navigate(SettingsItemKey.THEME) },
    SettingsRowData(Icons.Default.Language, R.string.set_language) { navigate(SettingsItemKey.LANGUAGE) },
    SettingsRowData(Icons.Default.Lock, R.string.set_privacy) { navigate(SettingsItemKey.PRIVACY) },
    SettingsRowData(Icons.Default.Folder, R.string.set_data_management) { navigate(SettingsItemKey.DATA_MANAGEMENT) },
    SettingsRowData(Icons.Default.Info, R.string.set_about) { navigate(SettingsItemKey.ABOUT) }
)

// 分组 tonal 卡：caption + 行列表（组内 hairline 与图标左缘对齐、两端等缩进）
@Composable
private fun SettingsGroupCard(
    caption: String,
    containerColor: Color,
    shape: androidx.compose.ui.graphics.Shape,
    delayIndex: Int,
    rows: List<SettingsRowData>,
    modifier: Modifier = Modifier,
    iconSize: Dp = 36.dp
) {
    val entered = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered.value = true }
    val alpha by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0f,
        animationSpec = tween(350, delayIndex * 70, CubicBezierEasing(0.4f, 0f, 0.2f, 1f)),
        label = "groupAlpha$delayIndex"
    )
    val scale by animateFloatAsState(
        targetValue = if (entered.value) 1f else 0.95f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "groupScale$delayIndex"
    )

    Surface(
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(
                text = caption.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
            )
            rows.forEachIndexed { index, row ->
                SettingsRow(
                    icon = row.icon,
                    label = stringResource(row.labelRes),
                    iconSize = iconSize,
                    onClick = row.onClick
                )
                if (index != rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

// 隐私承诺卡：盾牌 + 文案，与分组卡同族（统一圆角 + 发丝边框）
@Composable
private fun SettingsPrivacyCard(
    modifier: Modifier = Modifier,
    textMaxWidth: Dp = 260.dp
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var heroEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(210)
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
        shape = GroupCutD,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.22f else 0.10f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.graphicsLayer {
            scaleX = heroScale
            scaleY = heroScale
            alpha = heroAlpha
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    shape = GroupCutD
                )
                .padding(AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = stringResource(R.string.set_local_data_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = textMaxWidth)
            )
        }
    }
}

// 设置行：主题色裸图标（无圆底）+ 15px/600 标签 + chevron
@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    iconSize: Dp,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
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

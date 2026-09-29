package com.example.periodvibe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.settings.components.AppleGroup
import com.example.periodvibe.ui.settings.components.AppleGroupFootnote
import com.example.periodvibe.ui.settings.components.AppleNavRow
import com.example.periodvibe.ui.settings.components.AppleRowDivider
import com.example.periodvibe.ui.settings.components.AppleSettingsNav
import com.example.periodvibe.ui.settings.components.LocalSettingsMetrics
import com.example.periodvibe.ui.settings.components.sysBlue
import com.example.periodvibe.ui.settings.components.sysGreen
import com.example.periodvibe.ui.settings.components.sysIndigo
import com.example.periodvibe.ui.settings.components.sysPurple
import com.example.periodvibe.ui.settings.components.sysRed
import com.example.periodvibe.ui.settings.components.sysTeal
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PeriodVibeTheme

// ============================================================================
// 设置主页（design-preview/settings-adaptive-preview.html）：iOS 分组列表——
// 大标题滚动收进悬浮导航，四组白卡分组（周期/个性化/数据与隐私/通用），
// 行 = 30dp 系统色图标瓷贴 + 标签 + chevron，组内发丝分隔，底部隐私承诺脚注。
// 横屏/大屏：根页双列（左 = 大标题+前两组 / 右 = 后两组+脚注），横屏一屏放尽、
// 平板限宽 760 居中 + 顶部留白光学居中；度量由 SettingsMetrics 四档提供。
// ============================================================================

@Composable
fun SettingsScreen(
    onNavigateToCycleParameters: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToLanguage: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToDataManagement: () -> Unit,
    onNavigateToAbout: () -> Unit,
    // edge-to-edge：Scaffold insets 交给滚动体 padding，不在外层裁剪视口
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
            SettingsContent(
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
    }
}

@Composable
private fun SettingsContent(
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
    val title = stringResource(R.string.set_title)
    val scrollState = rememberScrollState()
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()
    // 悬浮顶栏渐显驱动 + iOS 橡皮筋过滚（共享组件）
    val rubberBand = rememberIosRubberBand(scrollState)

    // 大标题滚动收起（预览 large-title-wrap：视差上移 + 缩小 + 淡出）；
    // 宽屏根页大标题移入左列常驻，不参与滚动收缩（同 StatisticsScreen 处理）
    val density = LocalDensity.current
    val px64 = with(density) { 64.dp.toPx() }
    val px20 = with(density) { 20.dp.toPx() }
    val px52 = with(density) { 52.dp.toPx() }
    // 底部过滚时内容整体上移，大标题收缩需跟手（等效滚动量）
    val y = scrollState.value.toFloat() + rubberBand.bottomOverPx
    val t = (y / px64).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        // 机位形态由内容区宽高决定：竖屏单列 / 横屏双列压缩 / 平板双列限宽居中
        val metrics = remember(maxWidth, maxHeight) { SettingsMetrics.forSize(maxWidth, maxHeight) }

        // 四组分组卡与脚注：双列分支与单列分支共用，DOM 级顺序不变（§16 Familiarity）
        val cycleGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_cycle)) {
                AppleNavRow(
                    label = stringResource(R.string.set_cycle_parameters),
                    icon = Icons.Default.BarChart,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToCycleParameters
                )
                AppleRowDivider(insetStart = metrics.tileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_reminders),
                    icon = Icons.Default.Notifications,
                    iconTint = sysRed(),
                    onClick = onNavigateToReminders
                )
            }
        }
        val personalizeGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_personalize)) {
                AppleNavRow(
                    label = stringResource(R.string.set_theme),
                    icon = Icons.Default.Palette,
                    iconTint = sysPurple(),
                    onClick = onNavigateToTheme
                )
                AppleRowDivider(insetStart = metrics.tileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_language),
                    icon = Icons.Default.Language,
                    iconTint = sysBlue(),
                    onClick = onNavigateToLanguage
                )
            }
        }
        val dataGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_data)) {
                AppleNavRow(
                    label = stringResource(R.string.set_privacy),
                    icon = Icons.Default.Lock,
                    iconTint = sysIndigo(),
                    onClick = onNavigateToPrivacy
                )
                AppleRowDivider(insetStart = metrics.tileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_data_management),
                    icon = Icons.Default.Folder,
                    iconTint = sysTeal(),
                    onClick = onNavigateToDataManagement
                )
            }
        }
        val generalGroup = @Composable {
            AppleGroup(header = stringResource(R.string.set_group_general)) {
                AppleNavRow(
                    label = stringResource(R.string.set_about),
                    icon = Icons.Default.Info,
                    iconTint = sysGreen(),
                    onClick = onNavigateToAbout
                )
            }
        }
        val privacyFootnote = @Composable {
            // 隐私承诺脚注（预览 .gfoot：盾牌 + 弱文本）
            AppleGroupFootnote(
                icon = Icons.Default.Shield,
                iconTint = sysGreen(),
                text = stringResource(R.string.set_local_data_privacy)
            )
        }
        // iOS 大标题 + 副标题（预览 .large-title 34px/700 负字距）
        val largeTitle = @Composable {
            Column(
                modifier = Modifier
                    .padding(start = 4.dp, bottom = 18.dp)
                    .graphicsLayer {
                        if (metrics.largeTitleShrinksOnScroll) {
                            translationY = y * 0.35f - y * t * 0.55f
                            scaleX = 1f - t * 0.22f
                            scaleY = 1f - t * 0.22f
                            alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
                        }
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = metrics.largeTitleSize,
                        lineHeight = metrics.largeTitleSize * 1.09f,
                        letterSpacing = (-0.75).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.set_large_sub),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = metrics.largeSubSize,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        CompositionLocalProvider(LocalSettingsMetrics provides metrics) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = metrics.rootMaxWidth)
                    // 撑满视口：内容下方的空白区也属于滚动体，任意位置拖拽都有橡皮筋
                    .fillMaxSize()
                    .iosRubberBandSource(rubberBand)
                    .verticalScroll(scrollState)
                    .padding(
                        start = 20.dp,
                        // edge-to-edge：顶 inset 让位悬浮导航（46dp 导航带），底 inset 随内容滚动
                        top = metrics.rootTopPadding(topInset) + metrics.rootOpticalTopPad,
                        end = 20.dp,
                        bottom = metrics.rootBottomPadding(bottomInset)
                    )
            ) {
                if (metrics.isWide) {
                    // 宽屏根页双列：左 = 大标题 + 周期 + 个性化 / 右 = 数据与隐私 + 通用 + 脚注。
                    // 横屏一屏放尽零滚动；平板限宽居中（rootMaxWidth）+ 顶部留白光学居中。
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(metrics.columnGap),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            largeTitle()
                            cycleGroup()
                            personalizeGroup()
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = metrics.columnBTopPad)
                        ) {
                            dataGroup()
                            generalGroup()
                            privacyFootnote()
                        }
                    }
                } else {
                    // 竖屏：单列瀑布流（现状不变）
                    largeTitle()
                    cycleGroup()
                    personalizeGroup()
                    dataGroup()
                    generalGroup()
                    privacyFootnote()
                }
            }
        }

        // 悬浮导航层：不透明纯色材质与标题随滚动渐显（无返回钮，顶级页）；
        // 宽屏材质通栏铺满内容区（预览 html.wide .nav），竖屏维持 640 限宽
        AppleSettingsNav(
            scrollY = scrollState.value,
            topInset = topInset,
            title = title,
            rubberBand = rubberBand,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .then(
                    if (metrics.isWide) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.widthIn(max = 640.dp)
                    }
                )
        )
    }
}


@Preview(showBackground = true, name = "设置主页")
@Composable
private fun SettingsScreenPreview() {
    PeriodVibeTheme {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToTheme = { },
            onNavigateToLanguage = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToAbout = { }
        )
    }
}

@Preview(showBackground = true, name = "设置主页 - 横屏", widthDp = 844, heightDp = 390)
@Composable
private fun SettingsScreenLandscapePreview() {
    PeriodVibeTheme {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToTheme = { },
            onNavigateToLanguage = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToAbout = { }
        )
    }
}

@Preview(showBackground = true, name = "设置主页 - 平板", widthDp = 1180, heightDp = 820)
@Composable
private fun SettingsScreenTabletPreview() {
    PeriodVibeTheme {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToTheme = { },
            onNavigateToLanguage = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToAbout = { }
        )
    }
}

@Preview(showBackground = true, name = "设置主页 - 平板暗色", widthDp = 1180, heightDp = 820, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsScreenTabletDarkPreview() {
    PeriodVibeTheme(darkTheme = true) {
        SettingsContent(
            onNavigateToCycleParameters = { },
            onNavigateToReminders = { },
            onNavigateToTheme = { },
            onNavigateToLanguage = { },
            onNavigateToPrivacy = { },
            onNavigateToDataManagement = { },
            onNavigateToAbout = { }
        )
    }
}

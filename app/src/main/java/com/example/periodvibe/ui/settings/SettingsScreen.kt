package com.example.periodvibe.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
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
import com.example.periodvibe.ui.components.frostedBackdropSource
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import com.example.periodvibe.ui.components.rememberFrostedBackdrop
import com.example.periodvibe.ui.settings.components.AppleGroup
import com.example.periodvibe.ui.settings.components.AppleGroupFootnote
import com.example.periodvibe.ui.settings.components.AppleNavRow
import com.example.periodvibe.ui.settings.components.AppleRowDivider
import com.example.periodvibe.ui.settings.components.AppleSettingsNav
import com.example.periodvibe.ui.settings.components.sysBlue
import com.example.periodvibe.ui.settings.components.sysGreen
import com.example.periodvibe.ui.settings.components.sysIndigo
import com.example.periodvibe.ui.settings.components.sysPurple
import com.example.periodvibe.ui.settings.components.sysRed
import com.example.periodvibe.ui.settings.components.sysTeal
import com.example.periodvibe.ui.theme.BloomLoadingIndicator
import com.example.periodvibe.ui.theme.PeriodVibeTheme

// ============================================================================
// 设置主页（design-preview/settings-apple-preview.html）：iOS 分组列表——
// 大标题滚动收进悬浮导航，四组白卡分组（周期/个性化/数据与隐私/通用），
// 行 = 30dp 系统色图标瓷贴 + 标签 + chevron，组内发丝分隔，底部隐私承诺脚注。
// ============================================================================

// 瓷贴行发丝线缩进：14dp 行内边距 + 30dp 瓷贴 + 12dp 间距 + 2dp 余量（预览 left:58px）
private val TileDividerInset = 58.dp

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
    // 磨砂顶栏录制层 + iOS 橡皮筋过滚（共享组件）
    val backdrop = rememberFrostedBackdrop()
    val rubberBand = rememberIosRubberBand(scrollState)

    // 大标题滚动收起（预览 large-title-wrap：视差上移 + 缩小 + 淡出）
    val density = LocalDensity.current
    val px64 = with(density) { 64.dp.toPx() }
    val px20 = with(density) { 20.dp.toPx() }
    val px52 = with(density) { 52.dp.toPx() }
    // 底部过滚时内容整体上移，大标题收缩需跟手（等效滚动量）
    val y = scrollState.value.toFloat() + rubberBand.bottomOverPx
    val t = (y / px64).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                // 撑满视口：内容下方的空白区也属于滚动体，任意位置拖拽都有橡皮筋
                .fillMaxSize()
                .frostedBackdropSource(backdrop)
                .iosRubberBandSource(rubberBand)
                .verticalScroll(scrollState)
                // edge-to-edge：顶 inset 让位悬浮导航（46dp 导航带），底 inset 随内容滚动
                .padding(
                    start = 20.dp,
                    top = topInset + 64.dp,
                    end = 20.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                )
        ) {
            // iOS 大标题 + 副标题（预览 .large-title 34px/700 负字距）
            Column(
                modifier = Modifier
                    .padding(start = 4.dp, bottom = 18.dp)
                    .graphicsLayer {
                        translationY = y * 0.35f - y * t * 0.55f
                        scaleX = 1f - t * 0.22f
                        scaleY = 1f - t * 0.22f
                        alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                    }
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 34.sp,
                        lineHeight = 37.sp,
                        letterSpacing = (-0.75).sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.set_large_sub),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 14.sp,
                        letterSpacing = 0.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 周期
            AppleGroup(header = stringResource(R.string.set_group_cycle)) {
                AppleNavRow(
                    label = stringResource(R.string.set_cycle_parameters),
                    icon = Icons.Default.BarChart,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToCycleParameters
                )
                AppleRowDivider(insetStart = TileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_reminders),
                    icon = Icons.Default.Notifications,
                    iconTint = sysRed(),
                    onClick = onNavigateToReminders
                )
            }

            // 个性化
            AppleGroup(header = stringResource(R.string.set_group_personalize)) {
                AppleNavRow(
                    label = stringResource(R.string.set_theme),
                    icon = Icons.Default.Palette,
                    iconTint = sysPurple(),
                    onClick = onNavigateToTheme
                )
                AppleRowDivider(insetStart = TileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_language),
                    icon = Icons.Default.Language,
                    iconTint = sysBlue(),
                    onClick = onNavigateToLanguage
                )
            }

            // 数据与隐私
            AppleGroup(header = stringResource(R.string.set_group_data)) {
                AppleNavRow(
                    label = stringResource(R.string.set_privacy),
                    icon = Icons.Default.Lock,
                    iconTint = sysIndigo(),
                    onClick = onNavigateToPrivacy
                )
                AppleRowDivider(insetStart = TileDividerInset)
                AppleNavRow(
                    label = stringResource(R.string.set_data_management),
                    icon = Icons.Default.Folder,
                    iconTint = sysTeal(),
                    onClick = onNavigateToDataManagement
                )
            }

            // 通用
            AppleGroup(header = stringResource(R.string.set_group_general)) {
                AppleNavRow(
                    label = stringResource(R.string.set_about),
                    icon = Icons.Default.Info,
                    iconTint = sysGreen(),
                    onClick = onNavigateToAbout
                )
            }

            // 隐私承诺脚注（预览 .gfoot：盾牌 + 弱文本）
            AppleGroupFootnote(
                icon = Icons.Default.Shield,
                iconTint = sysGreen(),
                text = stringResource(R.string.set_local_data_privacy)
            )
        }


        // 悬浮导航层：磨砂材质与标题随滚动渐显（无返回钮，顶级页）
        AppleSettingsNav(
            backdrop = backdrop,
            scrollY = scrollState.value,
            topInset = topInset,
            title = title,
            rubberBand = rubberBand,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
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

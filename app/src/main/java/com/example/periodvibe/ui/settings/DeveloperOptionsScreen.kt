package com.example.periodvibe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberIosRubberBand
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.periodvibe.domain.model.Settings
import com.example.periodvibe.ui.components.AppleSegmentedBlock
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.components.AppleGroup
import com.example.periodvibe.ui.settings.components.AppleNavRow
import com.example.periodvibe.ui.settings.components.AppleRowDivider
import com.example.periodvibe.ui.theme.AppSpacing
import com.example.periodvibe.ui.components.LocalBottomBarInset
import com.example.periodvibe.ui.components.iosLargeTitleCollapse
import com.example.periodvibe.ui.components.GlassIconButton
import com.example.periodvibe.ui.components.NavGlassActionIconSize
import com.example.periodvibe.ui.components.NavGlassActionSize
import com.example.periodvibe.ui.components.GlassButtonVariant
import com.example.periodvibe.ui.components.GlassButtonTone
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun DeveloperOptionsScreen(
    // edge-to-edge：顶/底 inset 挂进 verticalScroll 之后的 padding，静止避开顶栏、内容可滑到屏幕底边
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onResetOnboarding: () -> Unit,
    viewModel: DeveloperOptionsViewModel = hiltViewModel()
) {
    // 玻璃效果档位：分段控件的选中态（改动经 ViewModel 落库，立即可见）
    val glassEffect by viewModel.glassEffect.collectAsStateWithLifecycle()

    // 悬浮顶栏 + iOS 橡皮筋过滚（与其余子页同源）
    val devScroll = rememberScrollState()
    val devBand = rememberIosRubberBand(devScroll)
    // 玻璃返回钮的采样源：本页滚动体（见下方 Column 的 hazeSource）
    val hazeState = rememberHazeState()
    // 无 Scaffold：状态栏 inset 自行消费（材质自屏幕顶边起）
    val statusInset = contentTopInset +
        with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    Box(
        modifier = modifier
            .fillMaxSize()
            // 底色用主题 surface 实心填充：windowBackground 跟随系统深浅，
            // 应用内浅色 + 系统深色时本页无底色会露出黑色窗口背景（其余子页由 Scaffold containerColor 提供）
            .background(MaterialTheme.colorScheme.surface)
            // edge-to-edge：横向挖孔/系统栏为永久遮挡，在滚动体外消费
            .horizontalCutoutInsets()
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            // 玻璃返回钮采样源：源节点自带实心底色，静止时采样层不透明
            .hazeSource(hazeState)
            .background(MaterialTheme.colorScheme.surface)
            .iosRubberBandSource(devBand)
            .verticalScroll(devScroll)
            .padding(
                start = 20.dp,
                top = AppSpacing.lg + statusInset + 46.dp,
                end = 20.dp,
                // 本页无 Scaffold：悬浮底栏占位直接取 CompositionLocal（内容从玻璃下滚过）
                bottom = AppSpacing.lg + contentBottomInset + LocalBottomBarInset.current
            )
    ) {
        // 页题（与其余子页同款 24sp + 共享收缩公式收进磨砂顶栏）
        Column(
            modifier = Modifier
                .padding(start = 4.dp, bottom = 10.dp)
                .iosLargeTitleCollapse(devScroll)
        ) {
            Text(
                text = stringResource(R.string.set_dev_options),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.43).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = stringResource(R.string.dev_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.md)
        )

        // 重置欢迎引导页
        AppleGroup {
            AppleNavRow(
                label = stringResource(R.string.dev_reset_onboarding),
                description = stringResource(R.string.dev_reset_onboarding_desc),
                showChevron = false,
                onClick = onResetOnboarding
            )
        }

        // 通知测试
        AppleGroup(header = stringResource(R.string.dev_section_notifications)) {
            AppleNavRow(
                label = stringResource(R.string.dev_test_immediate),
                description = stringResource(R.string.dev_test_immediate_desc),
                showChevron = false,
                onClick = { viewModel.sendTestNotification() }
            )
            AppleRowDivider()
            AppleNavRow(
                label = stringResource(R.string.dev_test_privacy),
                description = stringResource(R.string.dev_test_privacy_desc),
                showChevron = false,
                onClick = { viewModel.sendTestPrivacyNotification() }
            )
            AppleRowDivider()
            AppleNavRow(
                label = stringResource(R.string.dev_test_delayed_period),
                description = stringResource(R.string.dev_test_delayed_period_desc),
                showChevron = false,
                onClick = { viewModel.sendTestDelayedNotification(10) }
            )
            AppleRowDivider()
            AppleNavRow(
                label = stringResource(R.string.dev_test_delayed_ovulation),
                description = stringResource(R.string.dev_test_delayed_ovulation_desc),
                showChevron = false,
                onClick = { viewModel.sendTestOvulationNotification(10) }
            )
            AppleRowDivider()
            AppleNavRow(
                label = stringResource(R.string.dev_reschedule),
                description = stringResource(R.string.dev_reschedule_desc),
                showChevron = false,
                onClick = { viewModel.rescheduleNotification() }
            )
        }

        // 设置快速切换
        AppleGroup(header = stringResource(R.string.dev_section_quick_switch)) {
            AppleNavRow(
                label = stringResource(R.string.dev_enable_privacy),
                description = stringResource(R.string.dev_privacy_mode_desc),
                showChevron = false,
                onClick = { viewModel.togglePrivacyMode(true) }
            )
            AppleRowDivider()
            AppleNavRow(
                label = stringResource(R.string.dev_disable_privacy),
                description = stringResource(R.string.dev_privacy_mode_desc),
                showChevron = false,
                onClick = { viewModel.togglePrivacyMode(false) }
            )
        }

        // 外观：玻璃效果档位（普通 / 通透）——开发者选项里唯一的全局外观开关
        AppleGroup(header = stringResource(R.string.set_group_appearance)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.set_glass_effect),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.24).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp)
                )
                AppleSegmentedBlock(
                    options = listOf(
                        stringResource(R.string.set_glass_effect_regular),
                        stringResource(R.string.set_glass_effect_clear)
                    ),
                    selectedIndex = if (glassEffect == Settings.GlassEffect.CLEAR) 1 else 0,
                    onSelect = { index ->
                        viewModel.setGlassEffect(
                            if (index == 1) Settings.GlassEffect.CLEAR else Settings.GlassEffect.REGULAR
                        )
                    }
                )
                Text(
                    text = stringResource(R.string.set_glass_effect_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                )
            }
        }
    }

        // 悬浮顶栏：返回 + 滚动渐显居中标题（不透明纯色材质）
        FrostedTopBar(
            scrollState = devScroll,
            topInset = statusInset,
            hazeState = hazeState,
            rubberBand = devBand,
            modifier = Modifier.align(Alignment.TopCenter),
            leading = {
                GlassIconButton(
                    variant = GlassButtonVariant.Plain,
                    tone = GlassButtonTone.Neutral,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.set_back),
                    onClick = onNavigateBack,
                    diameter = NavGlassActionSize,
                    iconSize = NavGlassActionIconSize
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.set_dev_options),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        letterSpacing = (-0.17).sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        )
    }
}

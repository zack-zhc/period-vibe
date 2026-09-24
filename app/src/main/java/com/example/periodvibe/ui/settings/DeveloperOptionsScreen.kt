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
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import com.example.periodvibe.ui.components.FrostedTopBar
import com.example.periodvibe.ui.components.NavBarRoundButton
import com.example.periodvibe.ui.components.frostedBackdropSource
import com.example.periodvibe.ui.components.iosRubberBandSource
import com.example.periodvibe.ui.components.rememberFrostedBackdrop
import com.example.periodvibe.ui.components.rememberIosRubberBand
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
    // 磨砂顶栏三件套（与其余子页同源）
    val devScroll = rememberScrollState()
    val devBackdrop = rememberFrostedBackdrop()
    val devBand = rememberIosRubberBand(devScroll)
    // 无 Scaffold：状态栏 inset 自行消费（材质与模糊自屏幕顶边起）
    val statusInset = contentTopInset +
        with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    Box(
        modifier = modifier
            .fillMaxSize()
            // 底色用主题 surface 实心填充：windowBackground 跟随系统深浅，
            // 应用内浅色 + 系统深色时本页无底色会露出黑色窗口背景（其余子页由 Scaffold containerColor 提供）
            .background(MaterialTheme.colorScheme.surface)
            // edge-to-edge：横向挖孔/系统栏为永久遮挡，在滚动体外消费
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .frostedBackdropSource(devBackdrop)
            .iosRubberBandSource(devBand)
            .verticalScroll(devScroll)
            .padding(
                start = 20.dp,
                top = AppSpacing.lg + statusInset + 46.dp,
                end = 20.dp,
                bottom = AppSpacing.lg + contentBottomInset
            )
    ) {
        // 页题（与其余子页同款 24sp + 收缩收进磨砂顶栏）
        val devDensity = LocalDensity.current
        Column(
            modifier = Modifier
                .padding(start = 4.dp, bottom = 10.dp)
                .graphicsLayer {
                    val y = devScroll.value.toFloat()
                    val px64 = with(devDensity) { 64.dp.toPx() }
                    val px20 = with(devDensity) { 20.dp.toPx() }
                    val px52 = with(devDensity) { 52.dp.toPx() }
                    val t = (y / px64).coerceIn(0f, 1f)
                    translationY = y * 0.35f - y * t * 0.55f
                    scaleX = 1f - t * 0.22f
                    scaleY = 1f - t * 0.22f
                    alpha = 1f - ((y - px20) / px52).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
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
    }

        // 磨砂顶栏：返回 + 滚动渐显居中标题
        FrostedTopBar(
            backdrop = devBackdrop,
            scrollState = devScroll,
            topInset = statusInset,
            rubberBand = devBand,
            modifier = Modifier.align(Alignment.TopCenter),
            leading = {
                NavBarRoundButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBackIos,
                    contentDescription = stringResource(R.string.set_back),
                    onClick = onNavigateBack,
                    iconSize = 20.dp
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

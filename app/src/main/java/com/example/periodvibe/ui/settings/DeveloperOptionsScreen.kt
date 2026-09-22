package com.example.periodvibe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.ui.theme.AppSpacing

@Composable
fun DeveloperOptionsScreen(
    // edge-to-edge：顶/底 inset 挂进 verticalScroll 之后的 padding，静止避开顶栏、内容可滑到屏幕底边
    contentTopInset: Dp = 0.dp,
    contentBottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    onResetOnboarding: () -> Unit,
    viewModel: DeveloperOptionsViewModel = hiltViewModel()
) {
    Column(
        modifier = modifier
            // edge-to-edge：横向挖孔/系统栏为永久遮挡，在滚动体外消费
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(
                start = AppSpacing.lg,
                top = AppSpacing.lg + contentTopInset,
                end = AppSpacing.lg,
                bottom = AppSpacing.lg + contentBottomInset
            )
    ) {
        Text(
            text = stringResource(R.string.dev_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.md)
        )

        // 重置欢迎引导页
        SettingsCard(
            containerColor = groupLuteal(),
            shape = SubCutA,
            delayIndex = 0
        ) {
            SettingsItem(
                title = stringResource(R.string.dev_reset_onboarding),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_reset_onboarding_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onResetOnboarding
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.xl))

        // 通知测试
        SettingsCard(
            containerColor = groupLuteal(),
            shape = SubCutA,
            caption = stringResource(R.string.dev_section_notifications),
            delayIndex = 1
        ) {
            SettingsItem(
                title = stringResource(R.string.dev_test_immediate),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_test_immediate_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.sendTestNotification() }
            )
            SettingsDivider()
            SettingsItem(
                title = stringResource(R.string.dev_test_privacy),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_test_privacy_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.sendTestPrivacyNotification() }
            )
            SettingsDivider()
            SettingsItem(
                title = stringResource(R.string.dev_test_delayed_period),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_test_delayed_period_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.sendTestDelayedNotification(10) }
            )
            SettingsDivider()
            SettingsItem(
                title = stringResource(R.string.dev_test_delayed_ovulation),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_test_delayed_ovulation_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.sendTestOvulationNotification(10) }
            )
            SettingsDivider()
            SettingsItem(
                title = stringResource(R.string.dev_reschedule),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_reschedule_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.rescheduleNotification() }
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.xl))

        // 设置快速切换
        SettingsCard(
            containerColor = groupLuteal(),
            shape = SubCutA,
            caption = stringResource(R.string.dev_section_quick_switch),
            delayIndex = 2
        ) {
            SettingsItem(
                title = stringResource(R.string.dev_enable_privacy),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_privacy_mode_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.togglePrivacyMode(true) }
            )
            SettingsDivider()
            SettingsItem(
                title = stringResource(R.string.dev_disable_privacy),
                supporting = {
                    Text(
                        text = stringResource(R.string.dev_privacy_mode_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { viewModel.togglePrivacyMode(false) }
            )
        }
    }
}

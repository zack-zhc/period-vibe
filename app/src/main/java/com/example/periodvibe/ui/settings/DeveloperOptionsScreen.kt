package com.example.periodvibe.ui.settings

import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.ui.theme.AppSpacing

@Composable
fun DeveloperOptionsScreen(
    modifier: Modifier = Modifier,
    onResetOnboarding: () -> Unit,
    viewModel: DeveloperOptionsViewModel = hiltViewModel()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.lg)
    ) {
        Text(
            text = stringResource(R.string.dev_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.md)
        )

        // 重置欢迎引导页
        SettingsCard {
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
        Text(
            text = stringResource(R.string.dev_section_notifications),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.md)
        )
        SettingsCard {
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
        Text(
            text = stringResource(R.string.dev_section_quick_switch),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = AppSpacing.md)
        )
        SettingsCard {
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

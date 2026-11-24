package com.example.periodvibe.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.components.M3SettingRow
import com.example.periodvibe.ui.settings.components.M3SettingsPage
import com.example.periodvibe.ui.settings.components.M3SettingsSection

// ============================================================================
// 开发者选项 · Material 3 版（原 DeveloperOptionsScreen 的 iOS 悬浮顶栏版保留）。
//
// 这一页全是"执行一次"的命令行，不是开关也不是导航：
// 用无 chevron 的标准行承载，点击即执行；分组只按语义切三块，
// 顶部一句话说明这是调试入口（dev_intro），避免误触后被当成正式功能。
// ============================================================================

@Composable
fun DeveloperOptionsM3Screen(
    onNavigateBack: () -> Unit,
    onResetOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeveloperOptionsViewModel = hiltViewModel()
) {
    M3SettingsPage(
        title = stringResource(R.string.set_dev_options),
        onBack = onNavigateBack,
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.dev_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 16.dp)
        )

        M3SettingsSection {
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_reset_onboarding),
                    supporting = stringResource(R.string.dev_reset_onboarding_desc),
                    showChevron = false,
                    onClick = onResetOnboarding
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.dev_section_notifications)) {
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_test_immediate),
                    supporting = stringResource(R.string.dev_test_immediate_desc),
                    showChevron = false,
                    onClick = { viewModel.sendTestNotification() }
                )
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_test_privacy),
                    supporting = stringResource(R.string.dev_test_privacy_desc),
                    showChevron = false,
                    onClick = { viewModel.sendTestPrivacyNotification() }
                )
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_test_delayed_period),
                    supporting = stringResource(R.string.dev_test_delayed_period_desc),
                    showChevron = false,
                    onClick = { viewModel.sendTestDelayedNotification(10) }
                )
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_test_delayed_ovulation),
                    supporting = stringResource(R.string.dev_test_delayed_ovulation_desc),
                    showChevron = false,
                    onClick = { viewModel.sendTestOvulationNotification(10) }
                )
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_reschedule),
                    supporting = stringResource(R.string.dev_reschedule_desc),
                    showChevron = false,
                    onClick = { viewModel.rescheduleNotification() }
                )
            }
        }

        M3SettingsSection(title = stringResource(R.string.dev_section_quick_switch)) {
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_enable_privacy),
                    supporting = stringResource(R.string.dev_privacy_mode_desc),
                    showChevron = false,
                    onClick = { viewModel.togglePrivacyMode(true) }
                )
            }
            item {
                M3SettingRow(
                    title = stringResource(R.string.dev_disable_privacy),
                    supporting = stringResource(R.string.dev_privacy_mode_desc),
                    showChevron = false,
                    onClick = { viewModel.togglePrivacyMode(false) }
                )
            }
        }
    }
}

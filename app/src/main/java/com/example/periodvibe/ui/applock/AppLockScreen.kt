package com.example.periodvibe.ui.applock

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.periodvibe.R
import com.example.periodvibe.ui.components.ConfirmDialog
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.utils.AppLockGuard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme

/**
 * 沿 ContextWrapper 链向上查找 FragmentActivity。
 * 全屏 Modal（ModalBottomSheet）会包裹 ContextThemeWrapper，
 * LocalContext.current 不再是 Activity，直接强转会 ClassCastException。
 */
private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return null
}

// ============================================================================
// 应用锁门（design-preview/applock-adaptive-preview.html 交互稿）：
// 门是页不是抽屉——全屏不透明铺盖、返回键吞掉；生物识别双通道：
// 进入时系统 BiometricPrompt 自动弹（设置开启且设备支持），取消后键盘下方
// 仍保留指纹标识可手动重试（系统提示是唯一验证 UI，不自建识别面板）。
// 三机位排布复用 SettingsMetrics：竖屏纵向居中 / 横屏左身份右
// 键盘横排 / 平板限宽 360 光学居中。错码摇晃摇完即清；输满 4 位 hold 150ms 再校验
// （completion 节拍）；锁定期键盘 dim 0.3。开门揭示由 NavHost 的
// LockTransitionMetadata 同帧交叉（门 fadeOut+scaleOut / 内容 fadeIn+scaleIn）。
// ============================================================================

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun AppLockScreen(
    onUnlock: () -> Unit,
    // 设置中的"生物识别解锁"开关（默认关闭，需用户手动开启）
    biometricEnabled: Boolean = false,
    // 忘记 PIN：破坏性确认通过后回调（清数据 + 重置锁 + 回引导页，NavHost 实现）
    onForgotPin: () -> Unit = {},
    viewModel: AppLockViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lockoutRemainingSeconds by viewModel.lockoutRemainingSeconds.collectAsStateWithLifecycle()
    val pin by viewModel.pin.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // 进入锁屏页时若残留 Unlocked（AppLock 的 ViewModel 可能被复用，携带上次解锁状态），
    // 重置为 Idle 显示 PIN 页，避免"自动锁定后被秒解"
    var staleUnlockedOnEntry by remember { mutableStateOf(uiState is AppLockUiState.Unlocked) }
    if (staleUnlockedOnEntry) {
        staleUnlockedOnEntry = false
        LaunchedEffect(Unit) {
            viewModel.resetToIdle()
        }
    }

    // 解锁跳转：仅当状态由"非解锁"变为"解锁"（本次会话内用户验证成功）才触发，
    // 排除进入时即残留 Unlocked 的情况
    var previousWasUnlocked by remember { mutableStateOf(uiState is AppLockUiState.Unlocked) }
    LaunchedEffect(uiState) {
        val unlockedNow = uiState is AppLockUiState.Unlocked
        if (unlockedNow && !previousWasUnlocked) {
            onUnlock()
        }
        previousWasUnlocked = unlockedNow
    }

    when (uiState) {
        is AppLockUiState.Unlocked -> {
            // 不做任何事：Unlocked 只用于触发 onUnlock（见上方 LaunchedEffect），
            // 残留状态已在进入时重置
        }
        else -> {
            // 设备是否支持生物识别（指纹等），组合期间不会变化
            val biometricAvailable = remember {
                BiometricManager.from(context.applicationContext).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG
                ) == BiometricManager.BIOMETRIC_SUCCESS
            }

            // 自动弹生物识别：等 Activity 进入 RESUMED 后再弹，
            // 避免自动锁定（切后台）场景在 STOP 状态弹窗失败；取消/失败后不重复自动弹，
            // 仅当再次回前台（生命周期重新进入 RESUMED）时才会重新弹出；
            // 键盘下方的指纹标识是取消后的手动重试入口。
            LaunchedEffect(biometricEnabled, biometricAvailable) {
                val activity = context.findFragmentActivity() ?: return@LaunchedEffect
                val shouldPrompt = AppLockGuard.shouldPromptBiometric(
                    biometricEnabled = biometricEnabled,
                    biometricAvailable = biometricAvailable,
                    hasPin = viewModel.hasPin(),
                    lockoutActive = viewModel.isLockoutActive()
                )
                if (shouldPrompt) {
                    lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        viewModel.showBiometricPrompt(activity)
                    }
                }
            }

            val scope = rememberCoroutineScope()
            var committing by remember { mutableStateOf(false) }
            var showForgot by remember { mutableStateOf(false) }
            val lockedOut = lockoutRemainingSeconds > 0

            // 键盘下方指纹标识：设置开启且设备已录入生物识别（BIOMETRIC_STRONG）时出现，
            // 点击重新唤起系统 BiometricPrompt——自动弹被取消后的手动通道。
            // 锁定倒计时期间不禁用：PIN 锁定只约束 PIN 暴力尝试，生物识别由系统自行判定/锁定。
            val showBiometricEntry = biometricEnabled && biometricAvailable

            // 错码摇晃（与设置/验证抽屉共用 PinDotShake）；摇完立刻清空（因果同拍）
            val shake = rememberPinDotShake()
            LaunchedEffect(uiState) {
                if (uiState is AppLockUiState.Error) {
                    shake.play()
                    viewModel.clearError()
                    viewModel.onPinChange("")
                }
            }

            // 锁门是流的起点：吞掉返回键（§16 Wayfinding：无出处可回，不做陷阱式退出）
            BackHandler { }

            // 外层不透明铺满全窗（含挖孔带）；内层消费横向安全 inset——门在
            // ChromeHiddenScreens 里没有任何常驻栏兜底挖孔区，
            // 横屏左侧挖孔会压住左列文案，必须让开（horizontalCutoutInsets 双侧消费）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalCutoutInsets()
            ) {
                // 锁门三机位排布复用 SettingsMetrics 四档，按整窗 WSC 取档
                //（design-preview/applock-adaptive-preview.html：竖屏纵向居中 / 横屏左文右键盘 /
                // 平板限宽 360 居中 + 光学留白）；门在 ChromeHiddenScreens 中无常驻栏，整窗即内容区
                val lockWindowClass =
                    calculateWindowSizeClass(LocalContext.current as android.app.Activity)
                val metrics = remember(lockWindowClass) {
                    SettingsMetrics.forWindowSizeClass(lockWindowClass)
                }
                val isDark = isDarkTheme()

                // 身份块：标识瓷贴 + 标题 + 副题 + 点阵（摇晃）+ 状态位
                val gateHead = @Composable { horizontal: Boolean ->
                    val align = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
                    val textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
                    Column(horizontalAlignment = align) {
                        Box(
                            modifier = Modifier
                                .size(if (horizontal) 40.dp else 56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isDark) 0.16f else 0.10f
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(if (horizontal) 20.dp else 26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(if (horizontal) 10.dp else 18.dp))
                        Text(
                            text = stringResource(R.string.applock_enter_pin_title),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = if (horizontal) 22.sp else 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.52).sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = textAlign
                        )
                        Spacer(modifier = Modifier.height(if (horizontal) 3.dp else 6.dp))
                        Text(
                            text = stringResource(R.string.pin_privacy_hint),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = if (horizontal) 12.5.sp else 13.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = textAlign
                        )
                        Spacer(modifier = Modifier.height(if (horizontal) 14.dp else 28.dp))
                        PinDotRow(
                            entered = pin.length,
                            modifier = Modifier.pinDotShake(shake)
                        )
                        Spacer(modifier = Modifier.height(if (horizontal) 8.dp else 14.dp))
                        Box(modifier = Modifier.height(20.dp)) {
                            if (lockedOut) {
                                Text(
                                    text = stringResource(
                                        R.string.applock_lockout_message,
                                        lockoutRemainingSeconds
                                    ),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = textAlign
                                )
                            } else if (uiState is AppLockUiState.Error) {
                                val error = uiState as AppLockUiState.Error
                                Text(
                                    text = error.messageRes?.let { stringResource(it) }
                                        ?: error.message ?: "",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = textAlign
                                )
                            }
                        }
                    }
                }
                // 忘记 PIN：弱文字入口（§16 Agency：给被锁在自己数据外的人一条明示出路）
                val forgotEntry = @Composable {
                    Text(
                        text = stringResource(R.string.applock_forgot_pin),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showForgot = true }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                val keyboard = @Composable {
                    // 锁定期键盘 dim 0.3（稿 .keypad.locked）；生物识别不受倒计时限制（系统提示）
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = if (lockedOut) 0.3f else 1f
                        }
                    ) {
                        PinKeyboard(
                            enabled = !lockedOut && !committing,
                            keySizeCap = metrics.pinKeySize,
                            keySpacing = metrics.pinKeySpacing,
                            onNumberClick = { digit ->
                                if (viewModel.pin.value.length < PIN_LENGTH) {
                                    viewModel.onPinChange(viewModel.pin.value + digit)
                                    // 输满 4 位：hold 150ms（completion 节拍）再校验
                                    if (viewModel.pin.value.length == PIN_LENGTH) {
                                        committing = true
                                        scope.launch {
                                            delay(150)
                                            committing = false
                                            viewModel.onPinEntered()
                                        }
                                    }
                                }
                            },
                            onBackspaceClick = {
                                viewModel.onPinChange(viewModel.pin.value.dropLast(1))
                            }
                        )
                    }
                }

                // 指纹标识：纯文字按钮（图标 + 文案），点击唤起系统 BiometricPrompt；
                // PIN 校验节拍（committing）期间禁用，避免与 150ms 后的 PIN 校验抢状态
                val biometricEntry = @Composable {
                    TextButton(
                        onClick = {
                            context.findFragmentActivity()?.let { activity ->
                                viewModel.showBiometricPrompt(activity)
                            }
                        },
                        enabled = !committing
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.applock_unlock_with_fingerprint),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (metrics.pinHorizontalLayout) {
                    // 横屏矮高度（稿 landscape gate-body）：身份列贴左、键盘贴右的两端构图，
                    // 左右边距 = 挖孔 inset（horizontalCutoutInsets）+ 40dp，两侧对称让孔
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 40.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(36.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            gateHead(true)
                            forgotEntry()
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            keyboard()
                            if (showBiometricEntry) {
                                Spacer(modifier = Modifier.height(6.dp))
                                biometricEntry()
                            }
                        }
                    }
                } else {
                    // 竖屏纵向居中（现状构图）；平板限宽 360 居中 + 顶部留白光学居中。
                    // 顶部让出状态栏：门是全窗不透明铺盖，但内容不能压到状态栏/挖孔；
                    // 矮屏（≈640dp 高）加上指纹标识后内容可能超过一屏：滚动兜底，
                    // heightIn(min = 视口高) 保证内容不足一屏时仍按原样纵向居中
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .heightIn(min = maxHeight)
                                .then(
                                    if (metrics.isTabletForm) Modifier
                                    else Modifier.statusBarsPadding()
                                )
                                .padding(
                                    top = metrics.lockGateTopPad,
                                    start = 28.dp,
                                    end = 28.dp,
                                    bottom = 24.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (metrics.isTabletForm) {
                                Arrangement.Top
                            } else {
                                Arrangement.Center
                            }
                        ) {
                            Column(
                                modifier = if (metrics.isTabletForm) {
                                    Modifier.widthIn(max = 360.dp)
                                } else {
                                    Modifier
                                },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                gateHead(false)
                                forgotEntry()
                                Spacer(modifier = Modifier.height(if (showBiometricEntry) 10.dp else 22.dp))
                                keyboard()
                                if (showBiometricEntry) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    biometricEntry()
                                }
                            }
                        }
                    }
                }
            }
            }

            // 忘记 PIN 破坏性确认（iOS 经典居中 alert，§16 确认只用于真不可逆）
            if (showForgot) {
                ConfirmDialog(
                    title = stringResource(R.string.applock_forgot_alert_title),
                    message = stringResource(R.string.applock_forgot_alert_message),
                    confirmText = stringResource(R.string.applock_forgot_alert_confirm),
                    cancelText = stringResource(R.string.set_cancel),
                    destructive = true,
                    onConfirm = {
                        showForgot = false
                        onForgotPin()
                    },
                    onDismiss = { showForgot = false }
                )
            }
        }
    }
}

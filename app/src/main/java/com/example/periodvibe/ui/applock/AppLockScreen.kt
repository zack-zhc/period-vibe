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
import com.example.periodvibe.ui.components.currentWindowSizeClass
import com.example.periodvibe.ui.components.horizontalCutoutInsets
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.utils.AppLockGuard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.periodvibe.ui.theme.isDarkTheme

private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return null
}

@Composable
fun AppLockScreen(
    onUnlock: () -> Unit,
    biometricEnabled: Boolean = false,
    onForgotPin: () -> Unit = {},
    viewModel: AppLockViewModel = hiltViewModel()
) {
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    val uiState = screenState.uiState
    val lockoutRemainingSeconds = screenState.lockoutRemainingSeconds
    val pin = screenState.pin
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val unlockedOnEntry = remember(viewModel) {
        viewModel.currentUiState is AppLockUiState.Unlocked
    }
    LaunchedEffect(Unit) {
        if (unlockedOnEntry) viewModel.resetToIdle()
    }

    var previousWasUnlocked by remember(viewModel) {
        mutableStateOf(uiState is AppLockUiState.Unlocked)
    }
    LaunchedEffect(uiState) {
        val unlockedNow = uiState is AppLockUiState.Unlocked
        if (unlockedNow && !previousWasUnlocked) {
            onUnlock()
        }
        previousWasUnlocked = unlockedNow
    }

    when (uiState) {
        is AppLockUiState.Unlocked -> {
        }
        else -> {
            val biometricAvailable = remember {
                BiometricManager.from(context.applicationContext).canAuthenticate(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG
                ) == BiometricManager.BIOMETRIC_SUCCESS
            }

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

            val showBiometricEntry = biometricEnabled && biometricAvailable

            val shake = rememberPinDotShake()
            LaunchedEffect(uiState) {
                if (uiState is AppLockUiState.Error) {
                    shake.play()
                    viewModel.clearError()
                    viewModel.onPinChange("")
                }
            }

            BackHandler { }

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
                val lockWindowClass = currentWindowSizeClass()
                val metrics = remember(lockWindowClass) {
                    SettingsMetrics.forWindowSizeClass(lockWindowClass)
                }
                val isDark = isDarkTheme()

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
                                if (viewModel.currentPin.length < PIN_LENGTH) {
                                    viewModel.onPinChange(viewModel.currentPin + digit)
                                    if (viewModel.currentPin.length == PIN_LENGTH) {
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
                                viewModel.onPinChange(viewModel.currentPin.dropLast(1))
                            }
                        )
                    }
                }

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

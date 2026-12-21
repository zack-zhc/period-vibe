package com.example.periodvibe.ui.applock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.settings.components.sysGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.components.SheetCloseButton
import com.example.periodvibe.ui.components.PinGateLayout
import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.rememberReducedMotion

enum class PinSetupMode { SETUP, CHANGE }

private enum class PinStage { VERIFY, NEW, CONFIRM }

@Composable
fun PinSetupScreen(
    onPinSet: () -> Unit,
    viewModel: PinSetupViewModel,
    mode: PinSetupMode = PinSetupMode.SETUP,
    metrics: SettingsMetrics = SettingsMetrics.Default,
    onCancel: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pin by viewModel.pin.collectAsStateWithLifecycle()
    val confirmPin by viewModel.confirmPin.collectAsStateWithLifecycle()
    val verifyPin by viewModel.verifyPin.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()
    val reducedMotion = rememberReducedMotion()
    val checkScaleSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val subColorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val cancelBg = extendedColors.segTrack
    var stage by remember { mutableStateOf(if (mode == PinSetupMode.CHANGE) PinStage.VERIFY else PinStage.NEW) }
    var subErrorRes by remember { mutableStateOf<Int?>(null) }
    var showSuccess by remember { mutableStateOf(false) }
    val checkScale = remember { Animatable(if (reducedMotion) 1f else 0.3f) }

    LaunchedEffect(uiState) {
        if (uiState is PinSetupUiState.PinSet) {
            showSuccess = true
        } else if (uiState is PinSetupUiState.Error) {
            shake.play()
            subErrorRes = (uiState as PinSetupUiState.Error).messageRes
            viewModel.resetPin()
            stage = PinStage.NEW
            viewModel.resetErrorState()
        }
    }
    LaunchedEffect(showSuccess) {
        if (showSuccess) {
            if (reducedMotion) {
                checkScale.snapTo(1f)
            } else {
                checkScale.animateTo(1f, checkScaleSpec)
            }
            delay(1100)
            onPinSet()
        }
    }

    val stageTitle = when (stage) {
        PinStage.VERIFY -> stringResource(R.string.pin_verify_title)
        PinStage.NEW -> if (mode == PinSetupMode.CHANGE) {
            stringResource(R.string.pin_new_title)
        } else {
            stringResource(R.string.pin_set_title)
        }
        PinStage.CONFIRM -> stringResource(R.string.pin_confirm_title)
    }
    val enteredCount = when (stage) {
        PinStage.VERIFY -> verifyPin.length
        PinStage.NEW -> pin.length
        PinStage.CONFIRM -> confirmPin.length
    }
    val keyboard = @Composable {
        PinKeyboard(
            keySizeCap = metrics.pinKeySize,
            keySpacing = metrics.pinKeySpacing,
            onNumberClick = { digit ->
                if (subErrorRes != null) {
                    val curLen = when (stage) {
                        PinStage.VERIFY -> viewModel.verifyPin.value.length
                        PinStage.NEW -> viewModel.pin.value.length
                        PinStage.CONFIRM -> viewModel.confirmPin.value.length
                    }
                    if (curLen == 0) subErrorRes = null
                }
                when (stage) {
                    PinStage.VERIFY -> {
                        if (viewModel.verifyPin.value.length < PIN_LENGTH) {
                            viewModel.onVerifyPinChange(viewModel.verifyPin.value + digit)
                            if (viewModel.verifyPin.value.length == PIN_LENGTH) {
                                if (viewModel.verifyCurrentPin()) {
                                    subErrorRes = null
                                    viewModel.resetVerifyPin()
                                    stage = PinStage.NEW
                                } else {
                                    subErrorRes = R.string.pin_error_verify
                                    viewModel.resetVerifyPin()
                                    scope.launch { shake.play() }
                                }
                            }
                        }
                    }
                    PinStage.NEW -> {
                        if (viewModel.pin.value.length < PIN_LENGTH) {
                            viewModel.onPinChange(viewModel.pin.value + digit)
                            if (viewModel.pin.value.length == PIN_LENGTH) {
                                stage = PinStage.CONFIRM
                                subErrorRes = null
                            }
                        }
                    }
                    PinStage.CONFIRM -> {
                        if (viewModel.confirmPin.value.length < PIN_LENGTH) {
                            viewModel.onConfirmPinChange(viewModel.confirmPin.value + digit)
                            if (viewModel.confirmPin.value.length == PIN_LENGTH) {
                                viewModel.onSetPin()
                            }
                        }
                    }
                }
            },
            onBackspaceClick = {
                when (stage) {
                    PinStage.VERIFY -> viewModel.onVerifyPinChange(viewModel.verifyPin.value.dropLast(1))
                    PinStage.NEW -> viewModel.onPinChange(viewModel.pin.value.dropLast(1))
                    PinStage.CONFIRM -> viewModel.onConfirmPinChange(viewModel.confirmPin.value.dropLast(1))
                }
            }
        )
    }
    val pinnedClose = metrics.factor == AppFormFactor.Portrait
    val fillSheetHeight = pinnedClose || metrics.pinHorizontalLayout
    val pinHead = @Composable { horizontal: Boolean ->
        Column(
            modifier = if (horizontal) Modifier else Modifier.fillMaxWidth(),
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            if (horizontal) {
                Text(
                    text = stageTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start
                )
            } else if (pinnedClose) {
                Text(
                    text = stageTitle,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetCloseButton(
                        onClick = onCancel,
                        contentDescription = stringResource(R.string.set_cancel)
                    )
                    Text(
                        text = stageTitle,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            val subErrorText = subErrorRes?.let { stringResource(it) }
            val subColor by animateColorAsState(
                targetValue = if (subErrorText != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = subColorSpec,
                label = "pinSubTip"
            )
            Text(
                text = subErrorText ?: if (stage == PinStage.CONFIRM) {
                    stringResource(R.string.pin_confirm_sub)
                } else {
                    stringResource(R.string.pin_sheet_sub)
                },
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = if (subErrorText != null) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = subColor,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            PinDotRow(entered = enteredCount, modifier = Modifier.pinDotShake(shake))
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (showSuccess) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (mode == PinSetupMode.CHANGE) {
                        stringResource(R.string.pin_change_done)
                    } else {
                        stringResource(R.string.pin_set_done)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = sysGreen()
                )
                Spacer(modifier = Modifier.height(32.dp))
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer {
                            val s = checkScale.value
                            scaleX = s
                            scaleY = s
                        }
                        .background(sysGreen(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = extendedColors.onSysGreen,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (fillSheetHeight) Modifier.fillMaxHeight() else Modifier)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fillSheetHeight) Modifier.fillMaxHeight() else Modifier)
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    if (metrics.pinHorizontalLayout) {
                        SheetCloseButton(
                            onClick = onCancel,
                            contentDescription = stringResource(R.string.set_cancel)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    PinGateLayout(
                        horizontal = metrics.pinHorizontalLayout,
                        head = pinHead,
                        keyboard = keyboard,
                        fillHeight = fillSheetHeight
                    )
                }
                if (pinnedClose) {
                    SheetCloseButton(
                        onClick = onCancel,
                        contentDescription = stringResource(R.string.set_cancel),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 24.dp, top = 8.dp)
                    )
                }
            }
        }
    }
}

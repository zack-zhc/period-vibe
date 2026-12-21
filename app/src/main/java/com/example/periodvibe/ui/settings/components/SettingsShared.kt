package com.example.periodvibe.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.ui.applock.PIN_LENGTH
import com.example.periodvibe.ui.applock.PinDotRow
import com.example.periodvibe.ui.applock.PinKeyboard
import com.example.periodvibe.ui.applock.pinDotShake
import com.example.periodvibe.ui.applock.rememberPinDotShake
import com.example.periodvibe.ui.components.PinGateLayout
import com.example.periodvibe.ui.components.AdaptiveSheet
import com.example.periodvibe.ui.components.AppFormFactor
import com.example.periodvibe.ui.components.SheetCloseButton
import com.example.periodvibe.ui.home.RecordSheetHeightFraction
import com.example.periodvibe.ui.settings.SettingsMetrics
import com.example.periodvibe.ui.theme.extendedColors
import kotlinx.coroutines.launch
import java.time.LocalTime
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

val LocalSettingsListDetailPane = staticCompositionLocalOf { false }

@Composable
fun sysGreen(): Color = extendedColors.sysGreen

private val DlgShape = RoundedCornerShape(28.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationTimeDialog(
    time: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
    modifier: Modifier = Modifier
) {
    val timePickerState = rememberTimePickerState(
        initialHour = time.hour,
        initialMinute = time.minute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = DlgShape,
        title = { Text(stringResource(R.string.dlg_notification_time_title), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                TimePicker(
                    state = timePickerState
                )
            }
        },
        confirmButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                onClick = {
                    onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
                }
            ) {
                Text(stringResource(R.string.set_confirm))
            }
        },
        dismissButton = {
            TextButton(
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.secondary
                ),
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.set_cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyPinSheet(
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    metrics: SettingsMetrics = SettingsMetrics.Default
) {
    AdaptiveSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        metrics = metrics,
        phoneHeightFraction = RecordSheetHeightFraction
    ) { sheetScope ->
        VerifyPinContent(
            metrics = metrics,
            verify = verify,
            onVerified = { sheetScope.dismissAfterAnimation { onVerified() } },
            onCancel = { sheetScope.dismissAfterAnimation { onDismiss() } }
        )
    }
}

@Composable
private fun VerifyPinContent(
    metrics: SettingsMetrics,
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onCancel: () -> Unit
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val wrongTip = stringResource(R.string.pin_error_verify)
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()
    val subColorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    val pinnedClose = metrics.factor == AppFormFactor.Portrait
    val fillSheetHeight = pinnedClose || metrics.pinHorizontalLayout
    val pinHead = @Composable { horizontal: Boolean ->
        Column(
            modifier = if (horizontal) Modifier else Modifier.fillMaxWidth(),
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            if (horizontal) {
                Text(
                    text = stringResource(R.string.set_verify_pin_title),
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
                    text = stringResource(R.string.set_verify_pin_title),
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
                        text = stringResource(R.string.set_verify_pin_title),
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
            val subColor by animateColorAsState(
                targetValue = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = subColorSpec,
                label = "verifySubTip"
            )
            Text(
                text = error ?: stringResource(R.string.set_verify_pin_message),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = if (error != null) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = subColor,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            PinDotRow(entered = pin.length, modifier = Modifier.pinDotShake(shake))
        }
    }
    val keyboard = @Composable {
        PinKeyboard(
            keySizeCap = metrics.pinKeySize,
            keySpacing = metrics.pinKeySpacing,
            onNumberClick = { digit ->
                if (error != null && pin.isEmpty()) error = null
                if (pin.length < PIN_LENGTH) {
                    pin += digit
                    if (pin.length == PIN_LENGTH) {
                        if (verify(pin)) {
                            onVerified()
                        } else {
                            error = wrongTip
                            pin = ""
                            scope.launch { shake.play() }
                        }
                    }
                }
            },
            onBackspaceClick = { pin = pin.dropLast(1) }
        )
    }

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

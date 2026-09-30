package com.example.periodvibe.ui.applock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

/** PIN 设置模式：SETUP=首次设置，CHANGE=修改（先验证当前 PIN） */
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
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pin by viewModel.pin.collectAsStateWithLifecycle()
    val confirmPin by viewModel.confirmPin.collectAsStateWithLifecycle()
    val verifyPin by viewModel.verifyPin.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()
    val wrongPinText = stringResource(R.string.applock_wrong_pin)
    var stage by remember { mutableStateOf(if (mode == PinSetupMode.CHANGE) PinStage.VERIFY else PinStage.NEW) }
    var verifyError by remember { mutableStateOf<String?>(null) }
    var showSuccess by remember { mutableStateOf(false) }
    // 成功绿勾 pop 入（预览 finish()：scale 0.3 → 1，damping 0.55）
    val checkScale = remember { Animatable(0.3f) }

    LaunchedEffect(uiState) {
        if (uiState is PinSetupUiState.PinSet) {
            // 抽屉内先展示成功态，约 1s 后自动收起（与预览同序）
            showSuccess = true
        } else if (uiState is PinSetupUiState.Error) {
            shake.play()
            snackbarHostState.showSnackbar(
                context.getString((uiState as PinSetupUiState.Error).messageRes)
            )
            // 两次输入不一致：清空并从首次输入重新开始
            viewModel.resetPin()
            stage = PinStage.NEW
            viewModel.resetErrorState()
        }
    }
    LaunchedEffect(showSuccess) {
        if (showSuccess) {
            checkScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 195f))
            delay(1100)
            onPinSet()
        }
    }

    // 标题 / 点阵 / 键盘在竖排与横排两种构图中复用。
    // 本页只存在于抽屉内（NavHost 三形态 sheet）：面板题样式
    // （预览 .sheet-title 20sp 黑体 + .sheet-sub 13sp 弱文）+ 裸数字键。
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
            bareKeys = true,
            onNumberClick = { digit ->
                when (stage) {
                    PinStage.VERIFY -> {
                        if (viewModel.verifyPin.value.length < PIN_LENGTH) {
                            viewModel.onVerifyPinChange(viewModel.verifyPin.value + digit)
                            if (viewModel.verifyPin.value.length == PIN_LENGTH) {
                                if (viewModel.verifyCurrentPin()) {
                                    verifyError = null
                                    viewModel.resetVerifyPin()
                                    stage = PinStage.NEW
                                } else {
                                    verifyError = wrongPinText
                                    viewModel.resetVerifyPin()
                                    scope.launch { shake.play() }
                                }
                            }
                        }
                    }
                    PinStage.NEW -> {
                        if (viewModel.pin.value.length < PIN_LENGTH) {
                            viewModel.onPinChange(viewModel.pin.value + digit)
                            // 输满 4 位自动进入确认阶段
                            if (viewModel.pin.value.length == PIN_LENGTH) {
                                stage = PinStage.CONFIRM
                            }
                        }
                    }
                    PinStage.CONFIRM -> {
                        if (viewModel.confirmPin.value.length < PIN_LENGTH) {
                            viewModel.onConfirmPinChange(viewModel.confirmPin.value + digit)
                            // 输满 4 位自动提交校验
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
    // 横屏矮高度抽屉：左文右键盘横排一行放尽（预览 landscape .pin-body）；
    // 竖屏 / 平板 form sheet：纵向堆叠包裹高度（预览竖屏 .sheet）
    val pinHead = @Composable { horizontal: Boolean ->
        Column(
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Text(
                text = stageTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (stage == PinStage.CONFIRM) {
                    stringResource(R.string.pin_confirm_sub)
                } else {
                    stringResource(R.string.pin_sheet_sub)
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (horizontal) TextAlign.Start else TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            PinDotRow(entered = enteredCount, modifier = Modifier.pinDotShake(shake))
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.height(20.dp)) {
                verifyError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (showSuccess) {
            // 成功态（预览 finish()）：绿色面板题 + 绿勾 pop，键盘/点阵/取消全部隐藏，
            // 抽屉包裹高度自然收缩
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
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
                        .scale(checkScale.value)
                        .background(sysGreen(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                if (metrics.pinHorizontalLayout) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) { pinHead(true) }
                    keyboard()
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    pinHead(false)
                    Spacer(modifier = Modifier.height(16.dp))
                    keyboard()
                }
            }
            // 取消 = 放弃设置（预览 .pin-cancel：seg 轨道底胶囊）；
            // NavHost 收起抽屉并回退应用锁开关
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onCancel
                    )
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.set_cancel),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

package com.example.periodvibe.ui.applock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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

import com.example.periodvibe.ui.theme.isDarkTheme
import com.example.periodvibe.ui.theme.extendedColors
import com.example.periodvibe.ui.glass.SheetGlassCloseButton
import com.example.periodvibe.ui.components.PinGateLayout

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
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pin by viewModel.pin.collectAsStateWithLifecycle()
    val confirmPin by viewModel.confirmPin.collectAsStateWithLifecycle()
    val verifyPin by viewModel.verifyPin.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()
    // 取消胶囊底 = seg-track 令牌（预览 .pin-cancel 同值：浅 12% / 深 24% 灰），非 surfaceVariant 洗白
    val cancelBg = extendedColors.segTrack
    var stage by remember { mutableStateOf(if (mode == PinSetupMode.CHANGE) PinStage.VERIFY else PinStage.NEW) }
    // iOS 式 tips：错误就地顶替副题行转红（非 Snackbar / 独立错误行），重输第一位恢复；
    // 存资源 id：赋值点多在协程/回调（非 composable 上下文），解析放到组合期
    var subErrorRes by remember { mutableStateOf<Int?>(null) }
    var showSuccess by remember { mutableStateOf(false) }
    // 成功绿勾 pop 入（预览 finish()：scale 0.3 → 1，damping 0.55）
    val checkScale = remember { Animatable(0.3f) }

    LaunchedEffect(uiState) {
        if (uiState is PinSetupUiState.PinSet) {
            // 抽屉内先展示成功态，约 1s 后自动收起（与预览同序）
            showSuccess = true
        } else if (uiState is PinSetupUiState.Error) {
            // 两次输入不一致等：摇晃 + 副题行转红顶替（iOS tips），清空并从首次输入重新开始
            shake.play()
            subErrorRes = (uiState as PinSetupUiState.Error).messageRes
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
            onNumberClick = { digit ->
                // 重新输入第一位：红 tips 恢复为当前阶段的灰副题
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
                            // 输满 4 位自动进入确认阶段
                            if (viewModel.pin.value.length == PIN_LENGTH) {
                                stage = PinStage.CONFIRM
                                subErrorRes = null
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
            modifier = if (horizontal) Modifier else Modifier.fillMaxWidth(),
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            // 标题：竖屏 = 与左上角玻璃关闭钮同排、标题居中（记录弹窗同款抬头）；
            // 横屏 = 表头在左列竖排居中的窄列里，✕ 不跟着居中，由外层钉在抽屉左上角（见下）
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
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SheetGlassCloseButton(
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
                    // 右侧同宽占位：标题才是真居中
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            // 副题行 = 解释位兼错误位：错码时就地转红顶替（200ms 交叉淡入），不新增占位行
            val subErrorText = subErrorRes?.let { stringResource(it) }
            val subColor by animateColorAsState(
                targetValue = if (subErrorText != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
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
                        // 弹入缩放读放绘制期：✓ 的入场弹簧每帧只重绘本格、不重组整段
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
                // 横屏（矮高度）：关闭钮钉在抽屉左上角——表头在左列竖排居中，
                // ✕ 跟着表头会浮在中间，读不出"角上的关闭钮"
                if (metrics.pinHorizontalLayout) {
                    SheetGlassCloseButton(
                        onClick = onCancel,
                        contentDescription = stringResource(R.string.set_cancel)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                // 横排/竖排容器（共享组件）
                PinGateLayout(
                    horizontal = metrics.pinHorizontalLayout,
                    head = pinHead,
                    keyboard = keyboard
                )
            }
        }
    }
}

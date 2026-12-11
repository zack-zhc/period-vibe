package com.example.periodvibe.ui.settings.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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

// ============================================================================
// 设置流程共用的两个 M3 对话框 + 验证 PIN 抽屉 + List/Detail 标记与系统色助手。
// 原 iOS 设置组件库（AppleSettingsComponents）与 SettingsComponents 的其余部分已随
// 旧玻璃页面一起删除；这里只留运行路径（设置子页 / 应用锁 / PIN 设置）仍在用的件。
// ============================================================================

/** 设置页是否运行在 list/detail 双栏场景（仅 Tablet 档常规大屏，由 PeriodVibeNavHost 提供） */
val LocalSettingsListDetailPane = staticCompositionLocalOf { false }

@Composable
fun sysGreen(): Color = extendedColors.sysGreen

// 对话框统一 28dp 圆角（弹层自有的一档）
private val DlgShape = RoundedCornerShape(28.dp)

// ======================= Dialogs =======================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationTimeDialog(
    time: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
    modifier: Modifier = Modifier
) {
    // rememberTimePickerState 自带 rememberSaveable：对话框可见性在 ViewModel，
    // 旋转后草稿（选到的小时/分钟）必须跟着恢复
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
        // 竖屏高度与记录抽屉同档（满高）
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

// 抽屉内容：面板题（验证标题 + 说明）+ 点阵 + 错误位 + 裸键盘 + 取消胶囊（预览竖屏 .sheet 构图）
@Composable
private fun VerifyPinContent(
    metrics: SettingsMetrics,
    verify: (String) -> Boolean,
    onVerified: () -> Unit,
    onCancel: () -> Unit
) {
    var pin by rememberSaveable { mutableStateOf("") }
    // iOS 式 tips：错码就地顶替副题行转红（非独立错误行），重输第一位恢复
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    // 取消胶囊底 = seg-track 令牌（预览 .pin-cancel 同值），非 surfaceVariant 洗白
    val wrongTip = stringResource(R.string.pin_error_verify)
    val scope = rememberCoroutineScope()
    val shake = rememberPinDotShake()

    // 满高竖屏档（与 AdaptiveSheet 的竖屏固定档同一判定）：✕ 钉在卡左上角不参与居中，
    // 表头 + 点阵 + 键盘整体在卡内竖直居中
    val pinnedClose = metrics.factor == AppFormFactor.Portrait
    // 抽屉满高档：手机贴屏态（竖屏 / 横屏矮窗）都取记录抽屉那一档，内容按满高铺开
    val fillSheetHeight = pinnedClose || metrics.pinHorizontalLayout
    // 头部（面板题 + 点阵 + 错误位）在竖排 / 横排两种构图中复用，
    // 与 PinSetupScreen 同结构：横屏左文右键盘一行放尽，竖屏/平板纵向堆叠
    val pinHead = @Composable { horizontal: Boolean ->
        Column(
            modifier = if (horizontal) Modifier else Modifier.fillMaxWidth(),
            horizontalAlignment = if (horizontal) Alignment.Start else Alignment.CenterHorizontally
        ) {
            // 标题：竖屏 = 与左上角玻璃关闭钮同排、标题居中（记录弹窗同款抬头）；
            // 横屏 / 满高竖屏 = ✕ 不跟着居中，由外层钉在抽屉左上角，这里只放标题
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
                // ✕ 已在外层角上：标题按整宽居中（不再需要左右占位配平）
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
                    // 右侧同宽占位：标题才是真居中
                    Spacer(modifier = Modifier.size(44.dp))
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            // 副题行 = 解释位兼错误位：错码时就地转红顶替（200ms 交叉淡入），不新增占位行
            val subColor by animateColorAsState(
                targetValue = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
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
                // 重新输入第一位：红 tips 恢复灰副题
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

    // 满高竖屏：外层补一层满高 Box，✕ 浮在卡左上角（不占居中块的高度）；
    // 其余档位 Box 按内容包裹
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
            // 横屏（矮高度）：关闭钮钉在抽屉左上角——表头在左列竖排居中，
            // ✕ 跟着表头会浮在中间，读不出"角上的关闭钮"
            if (metrics.pinHorizontalLayout) {
                SheetCloseButton(
                    onClick = onCancel,
                    contentDescription = stringResource(R.string.set_cancel)
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            // 横排/竖排容器（共享组件）。贴屏抽屉满高（竖屏 / 横屏矮窗，与 PIN 设置抽屉
            // 同一档，见 AdaptiveSheet 的 phoneHeightFraction）：整块竖直居中
            PinGateLayout(
                horizontal = metrics.pinHorizontalLayout,
                head = pinHead,
                keyboard = keyboard,
                fillHeight = fillSheetHeight
            )
        }
        if (pinnedClose) {
            // 关掉抽屉的 ✕ 固定在卡左上角，不随居中的表头一起下移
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

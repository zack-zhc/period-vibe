package com.example.periodvibe.ui.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.data.exportimport.ExportFormat
import com.example.periodvibe.ui.home.topTabBarInset
import com.example.periodvibe.ui.settings.ImportMode
import com.example.periodvibe.ui.theme.ListCardShape

// ============================================================================
// 设置流程的 M3 组件库（根页 SettingsExpressiveScreen 与各子页共用）。
//
// 与 iOS 版（AppleSettingsComponents）的分工：这一支只做 Material 3 的形状/状态/
// 语义——section header + 单卡分组、标准列表行、Switch、分段按钮、M3 对话框；
// 不提供 iOS 的瓷贴实底/自绘分段/玻璃弹窗。
//
// 组件自带状态：pressed（ripple）、disabled（内容 0.38α + 不响应）、selected
// （分段按钮的形状形变）都由 Material 本身承担，页面只负责语义与文案。
// ============================================================================

/** 列表行左侧色调图标：40dp 圆形容器，图标 20dp */
@Composable
fun M3SettingIcon(
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = CircleShape, color = container, modifier = modifier.size(40.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * 大屏 chrome（顶部悬浮胶囊）占用的高度：宽 ≥600dp 且高 ≥480dp 时，页面的顶栏要让到
 * 胶囊下沿——大屏导航胶囊是**整窗**浮层，list/detail 的列表栏与详情栏同样在它下面，
 * 所以这里不区分面板，统一让位（否则小顶栏会与胶囊同排）。
 */
@Composable
fun settingsTopBarExtraTop(): androidx.compose.ui.unit.Dp {
    val config = LocalConfiguration.current
    val reserve = config.screenWidthDp >= 600 && config.screenHeightDp >= 480
    return if (reserve) topTabBarInset(0.dp) else 0.dp
}

/**
 * 设置子页脚手架：M3 小顶栏（返回 + 页题）+ 单列内容（限宽 640dp）。
 *
 * 子页用**小顶栏**而不是根页的大标题栏：M3 的大标题栏属于顶层目的地，
 * 二级页用 TopAppBar 才能让"返回 + 页题"稳定停在同一行（滚动时不跳动）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun M3SettingsPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val listDetailPane = LocalSettingsListDetailPane.current
    val extraTop = settingsTopBarExtraTop()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    // 双栏详情栏不出返回箭头：返回语义交给列表栏与系统返回
                    if (!listDetailPane) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.set_back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.padding(top = extraTop)
            )
        },
        snackbarHost = { if (snackbarHostState != null) SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding() + 32.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

/** 分组：section header（可空）+ 单张列表卡（surfaceContainerLow + 超椭圆圆角） */
@Composable
fun M3SettingsSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ListCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column { content() }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * 标准设置行（导航 / 静态 / 危险操作）。
 *
 * @param destructive 文字与图标走 error 角色（"清除数据"这类不可逆动作）
 * @param enabled false = 内容 0.38α、不可点（M3 的 disabled 观感）
 */
@Composable
fun M3SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    onIcon: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    showChevron: Boolean = true,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.38f
    val titleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (onClick != null && enabled) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (icon != null) {
            if (enabled) {
                val iconContainer = if (destructive) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    container
                }
                val iconTint = if (destructive) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    onIcon
                }
                M3SettingIcon(icon = icon, container = iconContainer, content = iconTint)
            } else {
                // 禁用行不画色调底：M3 的 disabled list item 只把前导图标调淡，
                // 留一枚灰底圆会读成"一个空按钮"
                Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = titleColor
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = if (destructive && enabled) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
                    },
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha)
            )
        }
        if (showChevron && onClick != null && enabled) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * 行间发丝线：默认从行文字起点（16dp）开始；前导图标行传 72dp，
 * 让线与文字同轴（图标 40 + 行内边距 16 + 间距 16）。
 */
@Composable
fun M3SettingDivider(startInset: androidx.compose.ui.unit.Dp = 16.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startInset),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

/**
 * 开关行：整行可点（Role.Switch），Switch 自身不重复接收点击。
 * 这是 M3 列表 + 开关的标准做法：可点区 64dp，读屏只念一次"…，开关，已开启"。
 */
@Composable
fun M3SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(
                value = checked,
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled
        )
    }
}

/**
 * 步进器行：−/+ 两枚 FilledTonalIconButton 夹住数值。
 *
 * M3 没有 stepper 组件；这里用系统按钮 + 系统形状拼出来，按下/禁用/聚焦
 * 状态与图标按钮完全一致，读屏经 Role.Button 与数值文本得到"减少/增加"。
 */
@Composable
fun M3StepperRow(
    label: String,
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
            )
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onValueChange((value - 1).coerceIn(range)) },
                enabled = enabled && value > range.first,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.m3_stepper_decrease),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                modifier = Modifier.widthIn(min = 56.dp),
                maxLines = 1
            )
            FilledTonalIconButton(
                onClick = { onValueChange((value + 1).coerceIn(range)) },
                enabled = enabled && value < range.last,
                modifier = Modifier.size(40.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.m3_stepper_increase),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * 分段选择行：标签 + 副标题在上，整宽 SingleChoiceSegmentedButtonRow 在下。
 * 2–5 个互斥选项的标准控件（M3 语义是单选，不是一排开关）。
 */
@Composable
fun M3SegmentedSetting(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
        )
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .heightIn(min = 48.dp)
                // 禁用时整枚控件再压到 0.38：分段控件的选中底不会被 M3 自动去色，
                // 不收会读成"还能点"
                .alpha(if (enabled) 1f else 0.38f)
        ) {
            options.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = selectedIndex == index,
                    onClick = { onSelect(index) },
                    enabled = enabled,
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size)
                ) {
                    Text(text = option, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * 行内警示条（系统通知被关 / 缺精确闹钟权限 / 电池限制）：
 * errorContainer 承载"这件事现在不工作"，恢复动作以 TextButton 给出。
 */
@Composable
fun M3WarningBanner(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            TextButton(
                onClick = onAction,
                modifier = Modifier.align(Alignment.End),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

/** 处理中遮罩（导入/导出/清除数据）：M3 加载指示器 + 操作名 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3ProcessingOverlay(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                androidx.compose.material3.LoadingIndicator(
                    modifier = Modifier.size(48.dp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// M3 对话框（替代 iOS 玻璃警示框）
// ----------------------------------------------------------------------------

/**
 * 确认框：标题 + 说明 + 取消/确认。
 * [destructive] 时确认按钮走 error 角色（清除数据、覆盖导入）。
 */
@Composable
fun M3ConfirmDialog(
    title: String,
    message: String?,
    confirmText: String,
    cancelText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(text = title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (message != null) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                content?.invoke(this)
            }
        },
        confirmButton = {
            if (destructive) {
                // 危险确认用**实底 error 按钮**：本应用 primary 与 error 同属红粉色相，
                // 只靠文字色区分不出来，靠"实底 vs 文字"这层形状/权重大小才读得开
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = confirmText)
                }
            } else {
                TextButton(onClick = onConfirm) {
                    Text(text = confirmText)
                }
            }
        },
        dismissButton = {
            // 取消走中性色：本应用 primary 与 error 同属红粉，若取消也用 primary，
            // 危险确认框里两个动作会读成"两个红色按钮"
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = cancelText)
            }
        }
    )
}

/** 结果框：成功/失败图标 + 标题 + 说明（+ 可选额外动作，如"分享"） */
@Composable
fun M3ResultDialog(
    success: Boolean,
    title: String,
    message: String,
    onDismiss: () -> Unit,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        icon = {
            Icon(
                imageVector = if (success) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                contentDescription = null,
                tint = if (success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        },
        title = { Text(text = title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.set_confirm))
            }
        },
        dismissButton = if (actionText != null && onAction != null) {
            {
                TextButton(onClick = onAction) { Text(text = actionText) }
            }
        } else {
            null
        }
    )
}

/** 导入确认：文件信息 + 覆盖/合并二选一 + 各自后果说明 + 解析警告 */
@Composable
fun M3ImportConfirmDialog(
    cycleCount: Int,
    recordCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (ImportMode) -> Unit,
    fileName: String? = null,
    warnings: List<String> = emptyList()
) {
    var selectedMode by rememberSaveable { mutableStateOf(ImportMode.OVERWRITE) }
    val destructive = selectedMode == ImportMode.OVERWRITE
    M3ConfirmDialog(
        title = stringResource(R.string.dlg_import_confirm_title),
        message = stringResource(R.string.dlg_import_summary, cycleCount, recordCount),
        confirmText = stringResource(R.string.dlg_confirm_import),
        cancelText = stringResource(R.string.set_cancel),
        destructive = destructive,
        onConfirm = { onConfirm(selectedMode) },
        onDismiss = onDismiss
    ) {
        if (fileName != null) {
            Text(
                text = fileName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.dlg_import_mode_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf(
                stringResource(R.string.dlg_import_mode_overwrite),
                stringResource(R.string.dlg_import_mode_merge)
            ).forEachIndexed { index, label ->
                SegmentedButton(
                    selected = (selectedMode == ImportMode.OVERWRITE) == (index == 0),
                    onClick = {
                        selectedMode = if (index == 0) ImportMode.OVERWRITE else ImportMode.MERGE
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                ) {
                    Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Text(
            text = if (destructive) {
                stringResource(R.string.dlg_import_overwrite_hint)
            } else {
                stringResource(R.string.dlg_import_merge_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (warnings.isNotEmpty()) {
            Text(
                text = stringResource(R.string.set_import_warnings, warnings.joinToString("\n")),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** 导出格式：两枚单选卡（JSON 推荐 / CSV），选中状态由 RadioButton 明示 */
@Composable
fun M3ExportFormatDialog(
    onDismiss: () -> Unit,
    onFormatSelected: (ExportFormat) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text(text = stringResource(R.string.dlg_export_format_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                M3FormatOption(
                    title = stringResource(R.string.dlg_export_format_json),
                    hint = stringResource(R.string.dlg_export_format_json_hint),
                    icon = Icons.Rounded.DataObject,
                    recommended = true,
                    onClick = { onFormatSelected(ExportFormat.JSON) }
                )
                M3FormatOption(
                    title = stringResource(R.string.dlg_export_format_csv),
                    hint = stringResource(R.string.dlg_export_format_csv_hint),
                    icon = Icons.Rounded.TableChart,
                    recommended = false,
                    onClick = { onFormatSelected(ExportFormat.CSV) }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Text(text = stringResource(R.string.set_cancel))
            }
        }
    )
}

@Composable
private fun M3FormatOption(
    title: String,
    hint: String,
    icon: ImageVector,
    recommended: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        // 对话框底是 surfaceContainerHigh，选项卡再用低一档（近白/近黑）才浮得出来
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (recommended) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (recommended) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            // 徽标独立成行（与标题文字同轴）：挤在标题行里时，英文
            // "JSON format + Recommended" 会把标题截成 "JSON for…"
            if (recommended) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(start = 48.dp, top = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.dlg_export_recommended),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

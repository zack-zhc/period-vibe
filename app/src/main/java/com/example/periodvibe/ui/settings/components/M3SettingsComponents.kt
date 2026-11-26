package com.example.periodvibe.ui.settings.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.data.exportimport.ExportFormat
import com.example.periodvibe.ui.components.LocalTopBarInset
import com.example.periodvibe.ui.settings.ImportMode
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.SettingsItemInnerCorner
import com.example.periodvibe.ui.theme.SettingsItemOuterCorner
import kotlin.math.roundToInt

// ============================================================================
// 设置流程的 M3 组件库（根页 SettingsExpressiveScreen 与各子页共用）。
//
// 与 iOS 版（AppleSettingsComponents）的分工：这一支只做 Material 3 的形状/状态/
// 语义——section header + 单卡分组、标准列表行、Switch、连接式按钮组、M3 对话框；
// 不提供 iOS 的瓷贴实底/自绘分段/玻璃弹窗。
//
// 组件自带状态：pressed（ripple）、disabled（内容 0.38α + 不响应）、selected
// （连接式按钮组的形状形变）都由 Material 本身承担，页面只负责语义与文案。
// ============================================================================

// ----------------------------------------------------------------------------
// 设置页布局常量（单一来源）
//
// 根页与子页共用同一套限宽/边距/行高；屏幕层不再出现 640/1080/24/16/72 这类字面量。
// 断点不在这里：形态一律读 LocalAppFormFactorMetrics（AppFormFactor 的窗口分档）。
// ----------------------------------------------------------------------------
val SettingsContentMaxWidth = 640.dp

/** 子页/窄窗内容区左右边距 */
val SettingsContentHPadding = 16.dp

/** 双列（矮窗）内容总限宽 */
val SettingsWideContentMaxWidth = 1080.dp

/** 双列（矮窗）左右边距 */
val SettingsWideContentHPadding = 24.dp

/** 列表行：左右内边距 */
val SettingsRowHPadding = 16.dp

/** 列表行：最小行高（M3 两行列表项 72dp 档的紧凑下限） */
val SettingsRowMinHeight = 64.dp

/** 列表行：前导图标容器尺寸 */
val SettingsRowIconSize = 40.dp

/** 列表行：图标容器与文字列的间距 */
val SettingsRowIconGap = 16.dp

/**
 * 分段式设置项的卡片间距：2dp。
 *
 * 设置页采用 Android 16 Settings / M3 segmented list 的形态——一组设置由多张相邻小卡组成，
 * 卡间留一条 2dp 窄缝（不是发丝线，也不再是一张分组大卡 + 分隔线）。
 */
val SettingsRowGap = 2.dp

/**
 * 一行设置在一组里的位置：决定四个角的半径。
 *
 * 视觉规则（与 Android 16 Settings / M3 segmented list 一致）：
 * - [Only]   单行成组：四角都是外层大圆角
 * - [First]  组内首行：上两角大、下两角小
 * - [Middle] 组内中间行：四角都小
 * - [Last]   组内末行：上两角小、下两角大
 */
enum class SettingsRowPosition { Only, First, Middle, Last }

/** 当前行在组内的位置：由 [M3SettingsSection] 按组内顺序下发；组外单独使用时默认 [SettingsRowPosition.Only] */
internal val LocalSettingsRowPosition = compositionLocalOf { SettingsRowPosition.Only }

/** 按位置取四个角的形状：外层 16dp / 内层 4dp（token 见 `ui/theme/CardStyles.kt`） */
fun SettingsRowPosition.shape(): Shape = when (this) {
    SettingsRowPosition.Only -> RoundedCornerShape(SettingsItemOuterCorner)
    SettingsRowPosition.First -> RoundedCornerShape(
        topStart = SettingsItemOuterCorner,
        topEnd = SettingsItemOuterCorner,
        bottomEnd = SettingsItemInnerCorner,
        bottomStart = SettingsItemInnerCorner
    )
    SettingsRowPosition.Middle -> RoundedCornerShape(SettingsItemInnerCorner)
    SettingsRowPosition.Last -> RoundedCornerShape(
        topStart = SettingsItemInnerCorner,
        topEnd = SettingsItemInnerCorner,
        bottomEnd = SettingsItemOuterCorner,
        bottomStart = SettingsItemOuterCorner
    )
}

/**
 * 分段设置的"行登记表"：调用方用 `item { ... }` 登记每一行，
 * [M3SettingsSection] 按登记顺序算出行数与首/中/末位置，并通过
 * [LocalSettingsRowPosition] 下发给行卡。
 */
class SettingsRowsScope internal constructor(
    private val sink: MutableList<@Composable () -> Unit>
) {
    /** 登记一行设置（本身不组合，由分组容器按顺序组合） */
    fun item(content: @Composable () -> Unit) {
        sink.add(content)
    }
}

/**
 * 设置项图标瓷贴的色相档：**颜色 = 分区语义**，不是逐行随手挑色。
 *
 * 映射（根页 / 子页 / 关于弹窗全站一致）：
 * - [Reminders] 提醒与通知（铃铛 / 时间）
 * - [Privacy]   隐私与安全（应用锁 / PIN）
 * - [Data]      数据与备份（导出 / 导入）
 * - [Info]      关于与说明
 * - [Cycle]     周期数据本身（上次经期日期等）
 * - [Error]     当前状态异常（如电池优化未授权）
 *
 * 说明：本主题的 primary / secondary 容器在浅色下色相接近（同为品牌粉），
 * 所以"提醒"与"隐私"看起来会近色；这是品牌色相族的限制，不是随手配色。
 */
enum class SettingsIconTone { Reminders, Privacy, Data, Info, Cycle, Error }

@Composable
internal fun SettingsIconTone.containerColor(): Color = when (this) {
    SettingsIconTone.Reminders -> MaterialTheme.colorScheme.secondaryContainer
    SettingsIconTone.Privacy -> MaterialTheme.colorScheme.primaryContainer
    SettingsIconTone.Data -> MaterialTheme.colorScheme.tertiaryContainer
    SettingsIconTone.Info -> MaterialTheme.colorScheme.secondaryContainer
    SettingsIconTone.Cycle -> MaterialTheme.colorScheme.primaryContainer
    SettingsIconTone.Error -> MaterialTheme.colorScheme.errorContainer
}

@Composable
internal fun SettingsIconTone.contentColor(): Color = when (this) {
    SettingsIconTone.Reminders -> MaterialTheme.colorScheme.onSecondaryContainer
    SettingsIconTone.Privacy -> MaterialTheme.colorScheme.onPrimaryContainer
    SettingsIconTone.Data -> MaterialTheme.colorScheme.onTertiaryContainer
    SettingsIconTone.Info -> MaterialTheme.colorScheme.onSecondaryContainer
    SettingsIconTone.Cycle -> MaterialTheme.colorScheme.onPrimaryContainer
    SettingsIconTone.Error -> MaterialTheme.colorScheme.onErrorContainer
}

/**
 * 分段式设置项卡片：一行一张小卡，四个角按 [SettingsRowPosition] 取半径
 * （首行上大下小、末行上小下大、中间行四角都小——拼起来就是一条被切开的整组）。
 *
 * [highlighted] = 分栏列表的当前选中项（底色换 `secondaryContainer`），
 * 仍由行内 `selectable` 提供 selected 语义。
 */
@Composable
private fun SettingsItemCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = LocalSettingsRowPosition.current.shape(),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        content = content
    )
}

/** 列表行左侧色调图标：40dp 圆形容器，图标 20dp */
@Composable
fun M3SettingIcon(
    icon: ImageVector,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    Surface(shape = CircleShape, color = container, modifier = modifier.size(SettingsRowIconSize)) {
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
 * 顶部 chrome 占位：宽屏已改为左侧导航轨，顶部不再有悬浮胶囊（恒为 0）。
 * 设置根页与各子页共用同一个入口，将来若恢复顶部 chrome 只需改这里。
 */
@Composable
fun settingsTopBarExtraTop(): androidx.compose.ui.unit.Dp = LocalTopBarInset.current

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
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                // 内容列在宽栏里限宽居中，标题必须跟同一列起点对齐：
                // 否则列表栏标题在左、详情栏内容在中间（平板实测差 ≈ (栏宽−640)/2）
                val titleStart = ((maxWidth - SettingsContentMaxWidth) / 2).coerceAtLeast(0.dp)
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = titleStart)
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
            }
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
                    .widthIn(max = SettingsContentMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = SettingsContentHPadding)
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

/**
 * 分组：section header（可空）+ **分段式行卡组**。
 *
 * 组内每行通过 `item { }` 登记；组件按顺序给每行下发 [SettingsRowPosition]：
 * 首行只有上沿 16dp 大圆角、末行只有下沿 16dp，中间行四角 4dp，行距 2dp——
 * 整组读起来是一块被细缝切开的卡，而不是一堆各自独立的圆角胶囊。
 */
@Composable
fun M3SettingsSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: SettingsRowsScope.() -> Unit
) {
    val rows = remember { mutableListOf<@Composable () -> Unit>() }
    // 登记本轮的行：content 只允许调用 item { }（不能直接组合控件），
    // 每行的 remember 放在 item 的 composable lambda 里，按组内位置稳定。
    rows.clear()
    SettingsRowsScope(rows).content()
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // 分组头是页面结构的一部分：读屏可按标题跳转（M3 settings 的常规做法）
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .semantics { heading() }
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(SettingsRowGap)) {
            rows.forEachIndexed { index, row ->
                val position = when {
                    rows.size == 1 -> SettingsRowPosition.Only
                    index == 0 -> SettingsRowPosition.First
                    index == rows.lastIndex -> SettingsRowPosition.Last
                    else -> SettingsRowPosition.Middle
                }
                key(index) {
                    CompositionLocalProvider(LocalSettingsRowPosition provides position) {
                        row()
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * 标准设置行（导航 / 静态 / 危险操作 / 分栏选中项）——本身是一张分段式小卡。
 *
 * @param tone 图标瓷贴色相档（颜色 = 分区语义，见 [SettingsIconTone]）
 * @param selected null = 普通可点行（单栏）；true/false = list-detail 列表项，
 *   会带 `selected` 语义并画 `secondaryContainer` 选中底——分栏时"当前详情属于哪一项"
 *   必须能看见、也必须能被读屏念出来
 * @param destructive 文字与图标走 error 角色（"清除数据"这类不可逆动作）
 * @param enabled false = 内容 0.38α；**仍保留行语义与 disabled 语义**，读屏会播报"已禁用"
 *   （此前把 clickable 整个摘掉，禁用行对辅助技术等于不存在）
 */
@Composable
fun M3SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    value: String? = null,
    icon: ImageVector? = null,
    tone: SettingsIconTone = SettingsIconTone.Reminders,
    showChevron: Boolean = true,
    destructive: Boolean = false,
    enabled: Boolean = true,
    selected: Boolean? = null,
    onClick: (() -> Unit)? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.38f
    val isSelected = selected == true
    val titleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    SettingsItemCard(
        modifier = modifier,
        highlighted = isSelected && enabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingsRowMinHeight)
                .then(
                    when {
                        // 静态行（无点击）：不加任何交互修饰符
                        onClick == null -> Modifier
                        // 分栏列表项：selected 语义 + 选中动作（禁用时也保留，读屏据此播报 disabled）
                        selected != null -> Modifier.selectable(
                            selected = isSelected,
                            interactionSource = interaction,
                            indication = ripple(),
                            enabled = enabled,
                            onClick = onClick
                        )
                        // 单栏行：普通按钮动作
                        else -> Modifier.clickable(
                            interactionSource = interaction,
                            indication = ripple(),
                            role = Role.Button,
                            enabled = enabled,
                            onClick = onClick
                        )
                    }
                )
                .padding(horizontal = SettingsRowHPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SettingsRowIconGap)
        ) {
        if (icon != null) {
            if (enabled) {
                // 危险动作的瓷贴强制 error（语义优先），其余按 tone 的分区映射取色
                val iconTone = if (destructive) SettingsIconTone.Error else tone
                M3SettingIcon(
                    icon = icon,
                    container = iconTone.containerColor(),
                    content = iconTone.contentColor()
                )
            } else {
                // 禁用行不画色调底：M3 的 disabled list item 只把前导图标调淡，
                // 留一枚灰底圆会读成"一个空按钮"
                Box(
                    modifier = Modifier.size(SettingsRowIconSize),
                    contentAlignment = Alignment.Center
                ) {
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
                style = AppType.settingsRowTitle(),
                color = titleColor
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = AppType.settingsRowSupporting(),
                    color = if (destructive && enabled) {
                        MaterialTheme.colorScheme.error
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
        }   // Row
    }       // SettingsItemCard
}

/**
 * 开关行：整行可点（Role.Switch），Switch 自身不重复接收点击。
 * 这是 M3 列表 + 开关的标准做法：可点区 64dp，读屏只念一次"…，开关，已开启"。
 *
 * @param icon 可选前导图标瓷贴。设置根页的其它行都带图标，单独一枚"裸"开关行会显得脱节；
 *   子页里连续的开关组可以不给图标（组内一致即可）。
 * @param tone 图标瓷贴色相档（颜色 = 分区语义，见 [SettingsIconTone]）
 */
@Composable
fun M3SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tone: SettingsIconTone = SettingsIconTone.Info
) {
    val interaction = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.38f
    SettingsItemCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SettingsRowMinHeight)
                .toggleable(
                    value = checked,
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange
                )
                .padding(horizontal = SettingsRowHPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SettingsRowIconGap)
        ) {
            if (icon != null) {
                if (enabled) {
                    M3SettingIcon(
                        icon = icon,
                        container = tone.containerColor(),
                        content = tone.contentColor()
                    )
                } else {
                    // 与 M3SettingRow 一致：禁用行不画色调底，只把图标调淡
                    Box(
                        modifier = Modifier.size(SettingsRowIconSize),
                        contentAlignment = Alignment.Center
                    ) {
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
                    text = label,
                    style = AppType.settingsRowTitle(),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = AppType.settingsRowSupporting(),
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
}

/**
 * 数值滑杆行：标签 + 当前值在上一行，整宽离散 Slider 在下一行。
 *
 * 为什么是 Slider 而不是 ± 步进器：Material 3 没有 stepper 组件，一个"在小区间里取值"的
 * 数字属于 range 语义——离散 Slider（steps）就是 M3 的对应控件。它同时只占一个焦点
 * （读屏可用"调整"手势按步进走），比两枚 40dp 图标钮更容易点中；精确值由右侧常显的
 * [valueText] 兜住，拖动时 1:1 跟手、松手才落库（[onValueChangeFinished]）。
 *
 * @param onValueChange 拖动过程中的实时值（只改本地显示）
 * @param onValueChangeFinished 松手/键盘调整结束：调用方在这里持久化，避免每滑一格写一次库
 */
@Composable
fun M3SliderRow(
    label: String,
    value: Int,
    range: IntRange,
    valueText: String,
    onValueChange: (Int) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    SettingsItemCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = SettingsRowHPadding,
                    end = SettingsRowHPadding,
                    top = 12.dp,
                    bottom = 4.dp
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = AppType.settingsRowTitle(),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                    )
                    if (description != null) {
                        Text(
                            text = description,
                            style = AppType.settingsRowSupporting(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                }
                Text(
                    text = valueText,
                    style = AppType.settingsSliderValue(),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
            Slider(
                value = value.toFloat(),
                onValueChange = { onValueChange(it.roundToInt()) },
                onValueChangeFinished = onValueChangeFinished,
                valueRange = range.first.toFloat()..range.last.toFloat(),
                // 两端之外每格一个停靠点：拖动按"天"吸附，读屏也按步进朗读
                steps = (range.last - range.first - 1).coerceAtLeast(0),
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    // 标签与滑杆关联：读屏聚焦滑杆时会播报"平均周期长度"，
                    // 而不是只有一句无名的"可调整"
                    .semantics { contentDescription = label }
            )
        }
    }
}

/**
 * 连接式按钮组（connected button group）设置行：标签 + 副标题在上，整宽单选按钮组在下。
 *
 * 2–5 个互斥选项的 M3 Expressive 标准控件。组内按钮共用一条容器轮廓：首尾外侧是大圆角、
 * 相邻内侧是小圆角，按钮之间只留 [ButtonGroupDefaults.ConnectedSpaceBetween]（2dp）的连接缝，
 * 选中项形变为全圆角胶囊。
 *
 * 语义仍是"单选"而不是"一排独立开关"：每个按钮声明 [Role.RadioButton]，
 * 整组用 `selectableGroup()` 让读屏把它当作一组单选按钮来朗读。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3ConnectedButtonGroupSetting(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    SettingsItemCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsRowHPadding, vertical = 16.dp)
        ) {
            Text(
                text = label,
                style = AppType.settingsRowTitle(),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
            )
            if (description != null) {
                Text(
                    text = description,
                    style = AppType.settingsRowSupporting(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                options.forEachIndexed { index, option ->
                    ToggleButton(
                        checked = selectedIndex == index,
                        // 单选组不允许点空：选中项再点一下（回调 false）时保持原选中
                        onCheckedChange = { checked -> if (checked) onSelect(index) },
                        modifier = Modifier
                            .weight(1f)
                            .semantics { role = Role.RadioButton },
                        enabled = enabled,
                        shapes = when {
                            // 单选项没有"首/尾"之分，用中性小圆角；选中态仍是全圆角胶囊
                            options.size == 1 -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            index == options.lastIndex ->
                                ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        // 默认 16dp 侧内边距会在窄屏三档文字里挤掉字，收到 12dp
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(text = option, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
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
                        style = AppType.settingsRowSupporting(),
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

/**
 * 处理中遮罩（导入 / 导出 / 清除数据）：M3 加载指示器 + 操作名。
 *
 * 这是**模态**过程：期间不允许返回离开（离开后界面没了、操作还在继续，用户会以为失败），
 * 也必须让读屏知道"正在做什么"——所以补 BackHandler 拦截与 liveRegion+paneTitle 语义，
 * 而不只是画一层能挡住触摸的 scrim。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3ProcessingOverlay(label: String, modifier: Modifier = Modifier) {
    BackHandler(enabled = true) { /* 处理中吞掉返回：操作未完成前不允许离开本页 */ }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .semantics(mergeDescendants = true) {
                paneTitle = label
                liveRegion = LiveRegionMode.Polite
            },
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

/** 导出格式：两枚即点即走的选项卡（JSON 推荐 / CSV），不需要额外选中态 */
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
        // 本对话框唯一的按钮就是"取消"：放进 dismissButton 槽（语义上它不是确认动作）；
        // confirmButton 是 AlertDialog 的必填槽，留空即可
        confirmButton = {},
        dismissButton = {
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
                    // 推荐项用 primaryContainer 承载"推荐"这一语义（徽标同时明示）；
                    // 另一项回落中性容器，不再引入第三种装饰性色相
                    color = if (recommended) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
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
                                MaterialTheme.colorScheme.onSurfaceVariant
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

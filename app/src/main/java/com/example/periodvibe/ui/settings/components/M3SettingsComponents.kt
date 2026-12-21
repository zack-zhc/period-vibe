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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.example.periodvibe.ui.components.AppSwitch
import com.example.periodvibe.ui.components.ConnectedButtonGroup
import com.example.periodvibe.ui.components.ContentWidthPolicy
import com.example.periodvibe.ui.theme.AppType
import com.example.periodvibe.ui.theme.ListCardShape
import com.example.periodvibe.ui.theme.SettingsItemInnerCorner
import com.example.periodvibe.ui.theme.SettingsItemOuterCorner
import kotlin.math.roundToInt

val SettingsContentMaxWidth = ContentWidthPolicy.ReadingMaxWidth

val SettingsContentHPadding = 16.dp

val SettingsWideContentMaxWidth = ContentWidthPolicy.SettingsTwoColumnMaxWidth

val SettingsWideContentHPadding = 24.dp

val SettingsRowHPadding = 16.dp

val SettingsRowMinHeight = 64.dp

val SettingsRowIconSize = 40.dp

val SettingsRowIconGap = 16.dp

val SettingsRowGap = 2.dp

enum class SettingsRowPosition { Only, First, Middle, Last }

internal val LocalSettingsRowPosition = compositionLocalOf { SettingsRowPosition.Only }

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

class SettingsRowsScope internal constructor(
    private val sink: MutableList<@Composable () -> Unit>
) {
    fun item(content: @Composable () -> Unit) {
        sink.add(content)
    }
}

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

@Composable
fun M3SettingIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant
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
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val titleStart = if (listDetailPane) {
                    ((maxWidth - SettingsContentMaxWidth) / 2).coerceAtLeast(0.dp)
                } else {
                    0.dp
                }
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
                    scrollBehavior = scrollBehavior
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

@Composable
fun M3SettingsSection(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: SettingsRowsScope.() -> Unit
) {
    val rows = remember { mutableListOf<@Composable () -> Unit>() }
    rows.clear()
    SettingsRowsScope(rows).content()
    Column(modifier = modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        onClick == null -> Modifier
                        selected != null -> Modifier.selectable(
                            selected = isSelected,
                            interactionSource = interaction,
                            indication = ripple(),
                            enabled = enabled,
                            onClick = onClick
                        )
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
                val iconTone = if (destructive) SettingsIconTone.Error else tone
                M3SettingIcon(
                    icon = icon,
                    container = iconTone.containerColor(),
                    content = iconTone.contentColor()
                )
            } else {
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
        }
    }
}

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
            AppSwitch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                interactionSource = interaction
            )
        }
    }
}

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
    val sliderSteps = (range.last - range.first - 1).coerceAtLeast(0)
    val sliderRange = range.first.toFloat()..range.last.toFloat()
    val sliderState = remember(sliderSteps, sliderRange) {
        SliderState(value = value.toFloat(), steps = sliderSteps, trackRange = sliderRange)
    }
    SideEffect {
        val target = value.toFloat()
        if (sliderState.value != target) sliderState.value = target
    }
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
                state = sliderState,
                onValueChange = { onValueChange(it.roundToInt()) },
                onValueChangeFinished = onValueChangeFinished,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .semantics { contentDescription = label }
            )
        }
    }
}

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
            ConnectedButtonGroup(
                options = options,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
        }
    }
}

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

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun M3ProcessingOverlay(label: String, modifier: Modifier = Modifier) {
    BackHandler(enabled = true) { }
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

@Composable
fun M3ResultDialog(
    success: Boolean,
    title: String,
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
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

@Composable
fun M3ExportFormatDialog(
    onDismiss: () -> Unit,
    onFormatSelected: (ExportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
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

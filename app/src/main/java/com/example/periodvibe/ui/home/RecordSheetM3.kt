package com.example.periodvibe.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.ui.displayNameRes
import com.example.periodvibe.ui.emoji
import com.example.periodvibe.ui.recordDisplayNameRes
import com.example.periodvibe.ui.theme.PeriodVibeTheme
import com.example.periodvibe.utils.AppDateFormats
import kotlinx.coroutines.launch
import java.time.LocalDate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// ============================================================================
// 记录 / 编辑 / 开始新周期 · Material 3 Expressive 底部弹窗
//（旧的玻璃版 RecordBottomSheetContent 已删除）
//
// 结构（按 M3 底部弹窗的阅读顺序）：
//   1. 拖动条 → 标题（headlineSmall）+ 只读日期副标题 + 右上 ✕；
//   2. 经量：单选 FilterChip（无 / 轻微 / 中等 / 较多）；
//   3. 身体症状：多选 FilterChip（选中带勾）；
//   4. 今日情绪：emoji + 文案的 FilterChip（选中带勾、再点取消）；
//   5. 底部主操作：全宽 Filled Button「保存记录」。
//
// 与旧版的差异：玻璃外壳 / 居中 ✕✓ 顶部动作行 / track 底自绘芯片 → M3 ModalBottomSheet +
// M3 FilterChip + 底部主操作；日期仍是只读（记录=今天、编辑=原记录日期），备注原样透传。
// 颜色：选中 = primaryContainer 药丸 + onPrimaryContainer 图文；未选中 = surfaceContainerHigh
// 实底（本主题 outline 过淡，实底比描边更清楚），选中态同时用勾选图标表达，不只靠颜色。
// ============================================================================

/** 弹窗顶部两角（M3 expanded sheet 口径，与全局 32/34 圆角卡同一档） */
private val RecordSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

/** 经量选项：无（null）+ 全部档位 */
private val FlowLevelOptions: List<FlowLevel?> = listOf(null) + FlowLevel.entries

/**
 * 记录/编辑底部弹窗（M3）。
 *
 * @param initialDate 新建记录时的日期（今天 / 历史页选中的日期）
 * @param initialFlowLevel 新建时的默认经量
 * @param hasCurrentCycle 是否存在进行中的周期（决定标题与保存模式）
 * @param existingRecord 非空 = 编辑已有记录（日期锁定原记录日期，备注原样透传）
 * @param onDismiss 关闭（取消 / 下滑 / 点遮罩）
 * @param onSave 保存：收起动画播完后回调，避免面板瞬间消失
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordSheetM3(
    initialDate: LocalDate = LocalDate.now(),
    /** 逻辑层的"今天"：日期标签用它判断是否补记历史日期，UI 不再自己读系统时钟 */
    today: LocalDate = LocalDate.now(),
    initialFlowLevel: FlowLevel? = FlowLevel.LIGHT,
    hasCurrentCycle: Boolean = false,
    existingRecord: DailyRecord? = null,
    onDismiss: () -> Unit,
    onSave: (
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom>,
        mood: Mood?,
        note: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

        // 横屏手机（矮窗）：面板不顶到屏幕边——顶部留出状态栏 + 8dp 呼吸，
        // 两个上圆角因此可见；此时系统栏 inset 换成就地处理（底部导航条），
        // 否则表面已让开状态栏、内容又被状态栏 inset 压一次，顶端会多一块空白。
        val isCompactHeight = LocalConfiguration.current.screenHeightDp < 520
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val sheetTopGap = if (isCompactHeight) statusBarTop + 8.dp else 0.dp

        ModalBottomSheet(
            onDismissRequest = onDismiss,
            modifier = Modifier.padding(top = sheetTopGap),
            sheetState = sheetState,
            // 平板上限宽居中，手机满宽；内容只有三节，不收成半高
            sheetMaxWidth = 640.dp,
            shape = RecordSheetShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentWindowInsets = {
                if (isCompactHeight) {
                    WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)
                } else {
                    BottomSheetDefaults.windowInsets
                }
            },
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            RecordSheetM3Content(
                initialDate = initialDate,
                today = today,
                initialFlowLevel = initialFlowLevel,
                hasCurrentCycle = hasCurrentCycle,
                existingRecord = existingRecord,
                onClose = onDismiss,
                onSave = { date, flowLevel, symptoms, mood, note ->
                    // 先收起再落库：列表/首页在保存后立刻刷新，面板已滑出不会闪
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) {
                            onSave(date, flowLevel, symptoms, mood, note)
                        }
                    }
                }
            )
        }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecordSheetM3Content(
    initialDate: LocalDate,
    today: LocalDate,
    initialFlowLevel: FlowLevel?,
    hasCurrentCycle: Boolean,
    existingRecord: DailyRecord?,
    onClose: () -> Unit,
    onSave: (LocalDate, FlowLevel?, Set<Symptom>, Mood?, String?) -> Unit
) {
    val selectedDate = existingRecord?.date ?: initialDate
    // 以 existingRecord 为 key：首页的 existingRecord 是异步取回来的（先弹面板、后到记录），
    // 记录到达时要按它重新初始化选中态，否则会停在"新建"的默认值上
    var flowLevel by remember(existingRecord) {
        mutableStateOf(existingRecord?.flowLevel ?: initialFlowLevel)
    }
    var symptoms by remember(existingRecord) {
        mutableStateOf(existingRecord?.symptoms ?: emptySet())
    }
    var mood by remember(existingRecord) { mutableStateOf(existingRecord?.mood) }

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) { AppDateFormats.monthDayWeekdayFormatter(locale) }
    val titleRes = when {
        existingRecord != null -> R.string.record_edit_title
        !hasCurrentCycle -> R.string.record_new_cycle_title
        else -> R.string.record_today_title
    }
    // 日期只读：记录/编辑显示「9月22日 · 星期二」；开始新周期显示「日期 · 一句说明」，
    // 从日历回填到过去日期时必须能确认是哪一天。
    val subtitle = if (existingRecord == null && !hasCurrentCycle) {
        stringResource(R.string.record_new_cycle_sub_dated, selectedDate.format(dateFormatter))
    } else {
        selectedDate.format(dateFormatter)
    }
    // 补记历史日期时不能再用「今日情绪」
    val moodLabelRes = if (selectedDate == today) {
        R.string.record_mood_label
    } else {
        R.string.record_mood_label_dated
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 4.dp, bottom = 28.dp)
    ) {
        // 标题 + 日期 + 关闭
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.set_close),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 经量：单选
        RecordSectionHeader(text = stringResource(R.string.record_flow_label))
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowLevelOptions.forEach { level ->
                val selected = flowLevel == level
                RecordFilterChip(
                    selected = selected,
                    onClick = { flowLevel = level },
                    label = stringResource(level.recordDisplayNameRes())
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 身体症状：多选
        RecordSectionHeader(
            text = stringResource(R.string.record_symptoms_label),
            hint = stringResource(R.string.record_symptoms_multi_hint)
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Symptom.entries.forEach { symptom ->
                val selected = symptom in symptoms
                RecordFilterChip(
                    selected = selected,
                    onClick = {
                        symptoms = if (selected) symptoms - symptom else symptoms + symptom
                    },
                    label = stringResource(symptom.displayNameRes())
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 情绪：emoji + 文案；再点一次取消
        RecordSectionHeader(text = stringResource(moodLabelRes))
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Mood.entries.forEach { entry ->
                val selected = mood == entry
                FilterChip(
                    selected = selected,
                    onClick = { mood = if (selected) null else entry },
                    label = {
                        Text(
                            text = stringResource(entry.displayNameRes()),
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Text(
                            text = entry.emoji(),
                            fontSize = 15.sp
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else {
                        null
                    },
                    shape = CircleShape,
                    border = null,
                    colors = recordChipColors()
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // 底部主操作：全宽保存（拇指区、唯一实心 CTA）
        Button(
            onClick = {
                onSave(
                    selectedDate,
                    flowLevel,
                    symptoms,
                    mood,
                    existingRecord?.note
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = CircleShape
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.record_save),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** 小节标题 + 可选提示（多选），与页面的 section header 同一档 */
@Composable
private fun RecordSectionHeader(text: String, hint: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (hint != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 单选/多选共用芯片：选中 = 主色药丸 + 勾选图标（不只靠颜色） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                maxLines = 1
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        } else {
            null
        },
        shape = CircleShape,
        border = null,
        colors = recordChipColors()
    )
}

@Composable
private fun recordChipColors() = FilterChipDefaults.filterChipColors(
    // 未选中用实底容器而不是描边：芯片在密集表单里需要一块稳定的可点面
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
)

// ============================================================================
// 预览
// ============================================================================

@Preview(showBackground = true, name = "记录弹窗 M3E · 新建")
@Composable
private fun RecordSheetM3Preview_New() {
    PeriodVibeTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            RecordSheetM3Content(
                initialDate = LocalDate.now(),
                today = LocalDate.now(),
                initialFlowLevel = FlowLevel.LIGHT,
                hasCurrentCycle = false,
                existingRecord = null,
                onClose = {},
                onSave = { _, _, _, _, _ -> }
            )
        }
    }
}

/**
 * 表单类抽屉在手机竖屏下的高度档（占整窗比例，iOS detent 口径）。
 *
 * **满高（1f）**：记录 / 新建周期 / 编辑 / PIN 键盘共用这张表单，
 * 面板顶端停在顶部安全区（状态栏）下沿，玻璃不画进状态栏区域。
 */
val RecordSheetHeightFraction = 1f


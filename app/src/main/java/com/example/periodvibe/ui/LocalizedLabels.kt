package com.example.periodvibe.ui

import com.example.periodvibe.R
import com.example.periodvibe.data.exportimport.ExportFormat
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.CycleStatistics
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.NotificationType
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.Symptom

/** 领域模型展示名的资源映射（domain 层保持数据/颜色，文案由 UI 层按语言解析） */

fun CyclePhase.displayNameRes(): Int {
    return when (this) {
        CyclePhase.MENSTRATION -> R.string.phase_menstruation
        CyclePhase.FOLLICULAR -> R.string.phase_follicular
        CyclePhase.OVULATION -> R.string.phase_ovulation
        CyclePhase.LUTEAL -> R.string.phase_luteal
        CyclePhase.FERTILE -> R.string.phase_fertile
        CyclePhase.SAFE -> R.string.phase_safe
    }
}

/** 记录弹窗/日历的经量名（经量少/中/大） */
fun FlowLevel.displayNameRes(): Int {
    return when (this) {
        FlowLevel.LIGHT -> R.string.flow_label_light
        FlowLevel.MEDIUM -> R.string.flow_label_medium
        FlowLevel.HEAVY -> R.string.flow_label_heavy
    }
}

/** 记录弹窗的经量短名（设计稿 4 档：无/轻微/中等/较多，"无"对应 flowLevel = null） */
fun FlowLevel?.recordDisplayNameRes(): Int {
    return when (this) {
        null -> R.string.record_flow_none
        FlowLevel.LIGHT -> R.string.record_flow_light
        FlowLevel.MEDIUM -> R.string.record_flow_medium
        FlowLevel.HEAVY -> R.string.record_flow_heavy
    }
}

/** 历史记录行的经量名（少量/中等/大量） */
fun FlowLevel.historyDisplayNameRes(): Int {
    return when (this) {
        FlowLevel.LIGHT -> R.string.history_flow_light
        FlowLevel.MEDIUM -> R.string.history_flow_medium
        FlowLevel.HEAVY -> R.string.history_flow_heavy
    }
}

/** 记录弹窗/历史行的症状名 */
fun Symptom.displayNameRes(): Int {
    return when (this) {
        Symptom.CRAMPS -> R.string.symptom_cramps
        Symptom.HEADACHE -> R.string.symptom_headache
        Symptom.BLOATING -> R.string.symptom_bloating
        Symptom.BREAST_TENDERNESS -> R.string.symptom_breast_tenderness
        Symptom.ACNE -> R.string.symptom_acne
        Symptom.BACKACHE -> R.string.symptom_backache
        Symptom.INSOMNIA -> R.string.symptom_insomnia
        Symptom.FATIGUE -> R.string.symptom_fatigue
        Symptom.FOOD_CRAVINGS -> R.string.symptom_food_cravings
        Symptom.NAUSEA -> R.string.symptom_nausea
        Symptom.DIARRHEA -> R.string.symptom_diarrhea
        Symptom.CONSTIPATION -> R.string.symptom_constipation
    }
}

/** 记录弹窗/历史行的情绪名 */
fun Mood.displayNameRes(): Int {
    return when (this) {
        Mood.HAPPY -> R.string.mood_happy
        Mood.CALM -> R.string.mood_calm
        Mood.IRRITABLE -> R.string.mood_irritable
        Mood.ANXIOUS -> R.string.mood_anxious
        Mood.SAD -> R.string.mood_sad
    }
}

/** 情绪对应的展示 emoji（记录弹窗选择器与历史行共用） */
fun Mood.emoji(): String = when (this) {
    Mood.HAPPY -> "😊"
    Mood.CALM -> "😌"
    Mood.IRRITABLE -> "😠"
    Mood.ANXIOUS -> "😟"
    Mood.SAD -> "😢"
}

fun ExportFormat.displayNameRes(): Int {
    return when (this) {
        ExportFormat.JSON -> R.string.dlg_export_format_json
        ExportFormat.CSV -> R.string.dlg_export_format_csv
    }
}

/** 提醒类型的展示名（提醒设置页"下次提醒"行；与通知标题同源，避免两套文案） */
fun NotificationType.displayNameRes(): Int {
    return when (this) {
        NotificationType.PERIOD_START -> R.string.notif_period_title
        NotificationType.OVULATION -> R.string.notif_ovulation_title
        NotificationType.PAD_CHANGE -> R.string.notif_pad_change_title
        NotificationType.MISSED_LOG -> R.string.notif_missed_log_title
        NotificationType.PERIOD_END -> R.string.notif_period_end_title
        NotificationType.PERIOD_DUE -> R.string.notif_period_due_title
        NotificationType.FERTILE_START -> R.string.notif_fertile_start_title
    }
}

/** 统计页的周期规律性评分名（五级） */
fun CycleStatistics.RegularityScore.displayNameRes(): Int {
    return when (this) {
        CycleStatistics.RegularityScore.VERY_REGULAR -> R.string.stat_regularity_very_regular
        CycleStatistics.RegularityScore.REGULAR -> R.string.stat_regularity_regular
        CycleStatistics.RegularityScore.SOMEWHAT_REGULAR -> R.string.stat_regularity_somewhat_regular
        CycleStatistics.RegularityScore.IRREGULAR -> R.string.stat_regularity_irregular
        CycleStatistics.RegularityScore.VERY_IRREGULAR -> R.string.stat_regularity_very_irregular
    }
}

/** 首页"预测可信度"的档位名（高 / 中 / 低） */
fun Prediction.ConfidenceLevel.displayNameRes(): Int {
    return when (this) {
        Prediction.ConfidenceLevel.HIGH -> R.string.home_confidence_high
        Prediction.ConfidenceLevel.MEDIUM -> R.string.home_confidence_medium
        Prediction.ConfidenceLevel.LOW -> R.string.home_confidence_low
    }
}


package com.example.periodvibe.domain.model

import androidx.compose.runtime.Immutable

/**
 * 生理期常见症状（多选）。
 * 序号即持久化顺序，新增项只能追加在尾部，不得插入/改名。
 */
@Immutable
enum class Symptom {
    CRAMPS,            // 痉挛
    HEADACHE,          // 头痛
    BLOATING,          // 腹胀
    BREAST_TENDERNESS, // 胸胀
    ACNE,              // 痤疮
    BACKACHE,          // 背痛
    INSOMNIA,          // 失眠
    FATIGUE,           // 疲劳
    FOOD_CRAVINGS,     // 食欲旺盛
    NAUSEA,            // 恶心
    DIARRHEA,          // 腹泻
    CONSTIPATION       // 便秘
}

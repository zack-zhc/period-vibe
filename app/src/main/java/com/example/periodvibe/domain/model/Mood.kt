package com.example.periodvibe.domain.model

import androidx.compose.runtime.Immutable

/**
 * 每日情绪（单选，可不选）。
 * 序号即持久化顺序，新增项只能追加在尾部，不得插入/改名。
 */
@Immutable
enum class Mood {
    HAPPY,     // 开心
    CALM,      // 平静
    IRRITABLE, // 烦躁
    ANXIOUS,   // 焦虑
    SAD        // 低落
}

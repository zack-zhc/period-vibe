package com.example.periodvibe.ui.settings

/**
 * 导入模式
 */
enum class ImportMode {
    MERGE,  // 合并模式：跳过已存在的日期
    OVERWRITE  // 覆盖模式：删除所有现有数据后导入
}

/**
 * 数据管理中正在执行的耗时操作（用于进度遮罩区分文案）
 */
enum class ProcessingOperation {
    EXPORT,
    IMPORT,
    CLEAR
}

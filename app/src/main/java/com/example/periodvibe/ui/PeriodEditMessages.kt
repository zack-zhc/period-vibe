package com.example.periodvibe.ui

import com.example.periodvibe.R
import com.example.periodvibe.domain.model.PeriodEditError
import com.example.periodvibe.domain.model.PeriodEditException

/**
 * 经期相关写入失败的统一文案映射。
 * 领域层抛 [PeriodEditException]（只带原因枚举），这里翻成用户能读的一句。
 */
fun periodEditErrorRes(throwable: Throwable): Int = when ((throwable as? PeriodEditException)?.error) {
    PeriodEditError.FUTURE_DATE -> R.string.period_edit_error_future
    PeriodEditError.INVALID_RANGE -> R.string.period_edit_error_range
    PeriodEditError.OVERLAP -> R.string.period_edit_error_overlap
    PeriodEditError.START_NOT_AFTER_LATEST -> R.string.period_edit_error_start_order
    PeriodEditError.NO_ACTIVE_PERIOD -> R.string.period_edit_error_no_active
    null -> R.string.error_save_failed
}

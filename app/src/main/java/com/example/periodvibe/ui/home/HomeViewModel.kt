package com.example.periodvibe.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.ActivePeriod
import com.example.periodvibe.domain.model.CyclePhase
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.HomeWeekBar
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Prediction
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.EndCycleUseCase
import com.example.periodvibe.domain.usecase.GetActivePeriodUseCase
import com.example.periodvibe.domain.usecase.GetDailyRecordByDateUseCase
import com.example.periodvibe.domain.usecase.GetHomeDataUseCase
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * 首页逻辑层：数据编排、提交、错误/提示事件都在这里。
 *
 * 约定：
 *   · 不 import 任何 Compose / Android View 类型（只依赖 lifecycle + coroutines + Hilt）；
 *   · 数据访问全部走 UseCase，不直接注入 Repository；
 *   · `today` 由 [getHomeDataUseCase] 一次算出并随状态下发，跨零点在这里重新取数，
 *     UI 不再自己读系统时钟（旧实现里 UI 每 30 秒轮询 LocalDateTime.now()）。
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeDataUseCase: GetHomeDataUseCase,
    private val getDailyRecordByDateUseCase: GetDailyRecordByDateUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val endCycleUseCase: EndCycleUseCase,
    private val getActivePeriodUseCase: GetActivePeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val _homeData = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val homeData: StateFlow<HomeUiState> = _homeData.asStateFlow()

    private val _showRecordSheet = MutableStateFlow(false)
    val showRecordSheet: StateFlow<Boolean> = _showRecordSheet.asStateFlow()

    private val _showNewCycleSheet = MutableStateFlow(false)
    val showNewCycleSheet: StateFlow<Boolean> = _showNewCycleSheet.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _recordMode = MutableStateFlow(RecordMode.AUTO)
    val recordMode: StateFlow<RecordMode> = _recordMode.asStateFlow()

    private val _existingRecord = MutableStateFlow<DailyRecord?>(null)
    val existingRecord: StateFlow<DailyRecord?> = _existingRecord.asStateFlow()

    /** 结束经期对话框的上下文（开始日 + 已记录经期日）；非空即显示对话框 */
    private val _endPeriodInfo = MutableStateFlow<ActivePeriod?>(null)
    val endPeriodInfo: StateFlow<ActivePeriod?> = _endPeriodInfo.asStateFlow()

    private val _showNewCycleConfirmation = MutableStateFlow(false)
    val showNewCycleConfirmation: StateFlow<Boolean> = _showNewCycleConfirmation.asStateFlow()

    private var pendingNewCycleDate: LocalDate? = null
    private var pendingNewCycleFlowLevel: FlowLevel? = null
    private var pendingNewCycleSymptoms: Set<Symptom> = emptySet()
    private var pendingNewCycleMood: Mood? = null
    private var pendingNewCycleNote: String? = null

    private var loadJob: Job? = null

    /** 提交进行中（保存记录 / 开始新周期 / 结束经期）：按钮据此禁用，避免重复提交 */
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    // 一次性成功提示（保存 / 结束经期）：与错误分开，Snackbar 用不同语义呈现
    private val _messageRes = MutableStateFlow<Int?>(null)
    val messageRes: StateFlow<Int?> = _messageRes.asStateFlow()

    init {
        loadHomeData()
        // 跨零点自动换日：首页所有日期派生都依赖 HomeData.today，
        // 由逻辑层定时重取，UI 不需要再自己轮询系统时间
        scheduleDateRolloverRefresh()
    }

    private fun loadHomeData() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            getHomeDataUseCase()
                // 读失败不能停在 Loading：首页会给"重试"出口，Duration 状态机因此有终态
                .catch { e ->
                    e.printStackTrace()
                    _homeData.value = HomeUiState.Error(R.string.error_load_failed)
                }
                .collect { data ->
                    _homeData.value = if (data.cycleInfo != null) {
                        HomeUiState.Success(
                            today = data.today,
                            cycleDay = data.cycleInfo.dayInCycle,
                            daysUntilPeriod = data.cycleInfo.daysUntilNextPeriod ?: 0,
                            phase = data.cycleInfo.phase,
                            hasCurrentCycle = data.cycleInfo.cycle.isCurrentCycle,
                            cycleLength = data.cycleLength,
                            periodLength = data.periodLength,
                            phaseStartDay = data.phaseStartDay,
                            phaseLength = (data.phaseEndDay - data.phaseStartDay + 1).coerceAtLeast(1),
                            lutealPhase = data.lutealPhase,
                            ovulationDate = data.ovulationDate,
                            overdueDays = data.overdueDays,
                            hasTodayRecord = data.hasTodayRecord,
                            weekBars = data.weekBars,
                            weekRecords = data.weekRecords,
                            confidence = data.confidence,
                            confidenceSampleCount = data.confidenceSampleCount,
                            suggestEndPeriod = data.suggestEndPeriod
                        )
                    } else {
                        HomeUiState.NoData(today = data.today)
                    }
                }
        }
    }

    /** 到下一个零点重新取数：让 `today`、相位天数、贴士在不重启的情况下换日。 */
    private fun scheduleDateRolloverRefresh() {
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val waitMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(waitMillis)
                loadHomeData()
            }
        }
    }

    fun showRecordSheet(date: LocalDate = LocalDate.now()) {
        _selectedDate.value = date
        viewModelScope.launch {
            val record = getDailyRecordByDateUseCase(date)
            _existingRecord.value = record
            _recordMode.value = if (record != null) RecordMode.EDIT else RecordMode.AUTO
        }
        _showRecordSheet.value = true
    }

    fun hideRecordSheet() {
        _showRecordSheet.value = false
        _existingRecord.value = null
    }

    fun showNewCycleSheet(date: LocalDate = LocalDate.now()) {
        _selectedDate.value = date
        _existingRecord.value = null // 新周期不应该显示为编辑记录
        _showNewCycleSheet.value = true
    }

    fun hideNewCycleSheet() {
        _showNewCycleSheet.value = false
        _existingRecord.value = null
    }

    fun saveDailyRecord(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            try {
                saveRecordUseCase(date, _recordMode.value, flowLevel, symptoms, mood, note, _existingRecord.value)
                    .onSuccess {
                        hideRecordSheet()
                        refresh()
                        notificationScheduler.rescheduleAllNotifications()
                        _messageRes.value = R.string.home_record_saved
                    }
                    .onFailure { e ->
                        e.printStackTrace()
                        _errorMessage.value = periodEditErrorRes(e)
                    }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun saveNewCycle(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        if (_isSaving.value) return
        viewModelScope.launch {
            // "是否已有进行中经期"是领域事实，走 UseCase 而不是直接查 Repository
            val hasActiveCycle = getActivePeriodUseCase() != null
            if (hasActiveCycle) {
                pendingNewCycleDate = date
                pendingNewCycleFlowLevel = flowLevel
                pendingNewCycleSymptoms = symptoms
                pendingNewCycleMood = mood
                pendingNewCycleNote = note
                _showNewCycleConfirmation.value = true
            } else {
                saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            }
        }
    }

    fun confirmNewCycle() {
        if (_isSaving.value) return
        val date = pendingNewCycleDate ?: return
        val flowLevel = pendingNewCycleFlowLevel
        val symptoms = pendingNewCycleSymptoms
        val mood = pendingNewCycleMood
        val note = pendingNewCycleNote
        viewModelScope.launch {
            saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            _showNewCycleConfirmation.value = false
            pendingNewCycleDate = null
            pendingNewCycleFlowLevel = null
            pendingNewCycleSymptoms = emptySet()
            pendingNewCycleMood = null
            pendingNewCycleNote = null
        }
    }

    fun cancelNewCycle() {
        _showNewCycleConfirmation.value = false
        pendingNewCycleDate = null
        pendingNewCycleFlowLevel = null
        pendingNewCycleSymptoms = emptySet()
        pendingNewCycleMood = null
        pendingNewCycleNote = null
    }

    private suspend fun saveNewCycleInternal(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        _isSaving.value = true
        try {
            saveRecordUseCase(date, RecordMode.NEW_CYCLE, flowLevel, symptoms, mood, note)
                .onSuccess {
                    hideNewCycleSheet()
                    refresh()
                    notificationScheduler.rescheduleAllNotifications()
                    _messageRes.value = R.string.home_cycle_started
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        } finally {
            _isSaving.value = false
        }
    }

    fun showEndCycleDialog() {
        viewModelScope.launch {
            _endPeriodInfo.value = getActivePeriodUseCase()
        }
    }

    fun hideEndCycleDialog() {
        _endPeriodInfo.value = null
    }

    /** @param endDate 用户选定的经期结束日（默认今天，最晚今天） */
    fun endCycle(endDate: LocalDate) {
        if (_isSaving.value) return
        _isSaving.value = true
        viewModelScope.launch {
            try {
                endCycleUseCase(endDate)
                    .onSuccess {
                        hideEndCycleDialog()
                        refresh()
                        notificationScheduler.rescheduleAllNotifications()
                        _messageRes.value = R.string.home_cycle_ended
                    }
                    .onFailure { e ->
                        e.printStackTrace()
                        _errorMessage.value = R.string.error_end_cycle_failed
                    }
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun refresh() {
        loadHomeData()
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun consumeMessage() {
        _messageRes.value = null
    }
}

/**
 * 首页 UI 状态：只放 UI 真正会读的字段（不再镜像 domain 的整张表）。
 *
 * `today` / 阶段起止天 / 可信度都由逻辑层算好，UI 只做纯展示。
 */
sealed class HomeUiState {
    object Loading : HomeUiState()

    /** 读不到数据（数据库/IO 异常）：给"重试"，不停在 Loading */
    data class Error(val messageRes: Int) : HomeUiState()

    data class NoData(val today: LocalDate) : HomeUiState()

    data class Success(
        /** 本屏统一使用的"今天"：日期文案、补记昨天、贴士轮换都基于它 */
        val today: LocalDate,
        val cycleDay: Int,
        val daysUntilPeriod: Int,
        val phase: CyclePhase,
        val hasCurrentCycle: Boolean,
        val cycleLength: Int,
        val periodLength: Int,
        /** 当前阶段第几天（从 1 开始）及总天数：域层算好，UI 不再自己切相位 */
        val phaseStartDay: Int,
        val phaseLength: Int,
        /** 设置里的黄体期天数（时间线未来相位投影用） */
        val lutealPhase: Int,
        val ovulationDate: LocalDate?,
        // 预测已过经期开始日的推迟天数（>0 有效）
        val overdueDays: Int? = null,
        // 今天是否已有记录（记录入口的图标据此在 + / 铅笔之间换形）
        val hasTodayRecord: Boolean = false,
        // 以今天为中心、前后各三天的每日事实（首页 Hero 柱状图）
        val weekBars: List<HomeWeekBar> = emptyList(),
        // 窗口内已有的完整日常记录：点选某一天时展示症状/情绪/备注
        val weekRecords: Map<LocalDate, DailyRecord> = emptyMap(),
        // 预测可信度（样本不足时为 null，首页不展示）
        val confidence: Prediction.ConfidenceLevel? = null,
        val confidenceSampleCount: Int = 0,
        // 经期已超过预测长度 +2 天：首页提示"是否已结束"
        val suggestEndPeriod: Boolean = false
    ) : HomeUiState()
}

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
import com.example.periodvibe.domain.usecase.GetHomeDataUseCase.HomeData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getHomeDataUseCase: GetHomeDataUseCase,
    private val getDailyRecordByDateUseCase: GetDailyRecordByDateUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val endCycleUseCase: EndCycleUseCase,
    private val getActivePeriodUseCase: GetActivePeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val refreshRequests = MutableStateFlow(0L)

    // 数据流交给 WhileSubscribed 托管：页面不可见时释放 Room 订阅，回来时重订阅；
    // 保存后 / 跨零点的刷新通过 refreshRequests 触发重新取数。
    val homeData: StateFlow<HomeUiState> = refreshRequests
        .flatMapLatest {
            getHomeDataUseCase()
                .map { data -> data.toUiState() }
                // 读失败不能停在 Loading：首页会给"重试"出口，Duration 状态机因此有终态
                .catch { e ->
                    e.printStackTrace()
                    emit(HomeUiState.Error(R.string.error_load_failed))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    // 面板 / 对话框 / 选中的日期 / 提交中：收成一个不可变快照，页面一次 collect 拿到一致状态
    private val _screenState = MutableStateFlow(HomeScreenState())
    val screenState: StateFlow<HomeScreenState> = _screenState.asStateFlow()

    private var pendingNewCycleDate: LocalDate? = null
    private var pendingNewCycleFlowLevel: FlowLevel? = null
    private var pendingNewCycleSymptoms: Set<Symptom> = emptySet()
    private var pendingNewCycleMood: Mood? = null
    private var pendingNewCycleNote: String? = null

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    // 一次性成功提示（保存 / 结束经期）：与错误分开，Snackbar 用不同语义呈现
    private val _messageRes = MutableStateFlow<Int?>(null)
    val messageRes: StateFlow<Int?> = _messageRes.asStateFlow()

    init {
        // 跨零点自动换日：首页所有日期派生都依赖 HomeData.today，
        // 由逻辑层定时重取，UI 不需要再自己轮询系统时间
        scheduleDateRolloverRefresh()
    }

    private fun HomeData.toUiState(): HomeUiState = if (cycleInfo != null) {
        HomeUiState.Success(
            today = today,
            cycleDay = cycleInfo.dayInCycle,
            daysUntilPeriod = cycleInfo.daysUntilNextPeriod ?: 0,
            phase = cycleInfo.phase,
            hasCurrentCycle = cycleInfo.cycle.isCurrentCycle,
            cycleLength = cycleLength,
            periodLength = periodLength,
            phaseStartDay = phaseStartDay,
            phaseLength = (phaseEndDay - phaseStartDay + 1).coerceAtLeast(1),
            lutealPhase = lutealPhase,
            ovulationDate = ovulationDate,
            overdueDays = overdueDays,
            hasTodayRecord = hasTodayRecord,
            weekBars = weekBars,
            weekRecords = weekRecords,
            confidence = confidence,
            confidenceSampleCount = confidenceSampleCount,
            suggestEndPeriod = suggestEndPeriod
        )
    } else {
        HomeUiState.NoData(today = today)
    }

    private fun requestHomeData() {
        refreshRequests.update { it + 1 }
    }

    /** 到下一个零点重新取数：让 `today`、相位天数、贴士在不重启的情况下换日。 */
    private fun scheduleDateRolloverRefresh() {
        viewModelScope.launch {
            while (isActive) {
                val now = LocalDateTime.now()
                val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
                val waitMillis = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(waitMillis)
                requestHomeData()
            }
        }
    }

    fun showRecordSheet(date: LocalDate = LocalDate.now()) {
        _screenState.update {
            it.copy(
                selectedDate = date,
                showRecordSheet = true,
                existingRecord = null,
                recordMode = RecordMode.AUTO
            )
        }
        viewModelScope.launch {
            val record = getDailyRecordByDateUseCase(date)
            // 结果是异步回来的：用户可能已经关掉/换了日期，过期结果不能盖掉当前面板
            _screenState.update { current ->
                if (current.showRecordSheet && current.selectedDate == date) {
                    current.copy(
                        existingRecord = record,
                        recordMode = if (record != null) RecordMode.EDIT else RecordMode.AUTO
                    )
                } else {
                    current
                }
            }
        }
    }

    fun hideRecordSheet() {
        _screenState.update { it.copy(showRecordSheet = false, existingRecord = null) }
    }

    fun showNewCycleSheet(date: LocalDate = LocalDate.now()) {
        // 新周期不应该显示为编辑记录
        _screenState.update {
            it.copy(selectedDate = date, existingRecord = null, showNewCycleSheet = true)
        }
    }

    fun hideNewCycleSheet() {
        _screenState.update { it.copy(showNewCycleSheet = false, existingRecord = null) }
    }

    fun saveDailyRecord(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        if (_screenState.value.isSaving) return
        _screenState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val current = _screenState.value
                saveRecordUseCase(
                    date,
                    current.recordMode,
                    flowLevel,
                    symptoms,
                    mood,
                    note,
                    current.existingRecord
                )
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
                _screenState.update { it.copy(isSaving = false) }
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
        if (_screenState.value.isSaving) return
        viewModelScope.launch {
            // "是否已有进行中经期"是领域事实，走 UseCase 而不是直接查 Repository
            val hasActiveCycle = getActivePeriodUseCase() != null
            if (hasActiveCycle) {
                pendingNewCycleDate = date
                pendingNewCycleFlowLevel = flowLevel
                pendingNewCycleSymptoms = symptoms
                pendingNewCycleMood = mood
                pendingNewCycleNote = note
                _screenState.update { it.copy(showNewCycleConfirmation = true) }
            } else {
                saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            }
        }
    }

    fun confirmNewCycle() {
        if (_screenState.value.isSaving) return
        val date = pendingNewCycleDate ?: return
        val flowLevel = pendingNewCycleFlowLevel
        val symptoms = pendingNewCycleSymptoms
        val mood = pendingNewCycleMood
        val note = pendingNewCycleNote
        viewModelScope.launch {
            saveNewCycleInternal(date, flowLevel, symptoms, mood, note)
            _screenState.update { it.copy(showNewCycleConfirmation = false) }
            pendingNewCycleDate = null
            pendingNewCycleFlowLevel = null
            pendingNewCycleSymptoms = emptySet()
            pendingNewCycleMood = null
            pendingNewCycleNote = null
        }
    }

    fun cancelNewCycle() {
        _screenState.update { it.copy(showNewCycleConfirmation = false) }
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
        _screenState.update { it.copy(isSaving = true) }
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
            _screenState.update { it.copy(isSaving = false) }
        }
    }

    fun showEndCycleDialog() {
        viewModelScope.launch {
            val info = getActivePeriodUseCase()
            _screenState.update { it.copy(endPeriodInfo = info) }
        }
    }

    fun hideEndCycleDialog() {
        _screenState.update { it.copy(endPeriodInfo = null) }
    }

    /** @param endDate 用户选定的经期结束日（默认今天，最晚今天） */
    fun endCycle(endDate: LocalDate) {
        if (_screenState.value.isSaving) return
        _screenState.update { it.copy(isSaving = true) }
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
                _screenState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun refresh() {
        requestHomeData()
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    fun consumeMessage() {
        _messageRes.value = null
    }
}

/** 首页的非数据型 UI 状态：一次快照拿全（面板 / 对话框 / 选中日期 / 提交中） */
data class HomeScreenState(
    val showRecordSheet: Boolean = false,
    val showNewCycleSheet: Boolean = false,
    val showNewCycleConfirmation: Boolean = false,
    val selectedDate: LocalDate = LocalDate.now(),
    val recordMode: RecordMode = RecordMode.AUTO,
    val existingRecord: DailyRecord? = null,
    val endPeriodInfo: ActivePeriod? = null,
    val isSaving: Boolean = false
)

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

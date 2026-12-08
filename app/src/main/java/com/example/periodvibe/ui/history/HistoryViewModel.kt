package com.example.periodvibe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.periodvibe.R
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.RecordMode
import com.example.periodvibe.domain.model.Symptom
import com.example.periodvibe.domain.usecase.BackfillPeriodUseCase
import com.example.periodvibe.domain.usecase.CycleWithRecords
import com.example.periodvibe.domain.usecase.GetHistoryDataUseCase
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * 历史记录列表页：只负责"列出经期 + 单次删除 + 补记"。
 *
 * 列表行左滑删除一次经期（连同它的每日记录）；每日记录、调整起止日等细节在
 * [HistoryDetailViewModel]，通过 [com.example.periodvibe.navigation.Screen.HistoryDetail] 进入。
 */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val backfillPeriodUseCase: BackfillPeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val _historyData = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val historyData: StateFlow<HistoryUiState> = _historyData.asStateFlow()

    // 待删除的单次经期（左滑删除后的确认框）
    private val _pendingDeleteCycleId = MutableStateFlow<Long?>(null)
    val pendingDeleteCycleId: StateFlow<Long?> = _pendingDeleteCycleId.asStateFlow()

    // 补记经期对话框（独立入口：开始日 + 结束日）
    private val _showBackfillDialog = MutableStateFlow(false)
    val showBackfillDialog: StateFlow<Boolean> = _showBackfillDialog.asStateFlow()

    // 空态"去记录"就地弹的记录抽屉（不再回首页）
    private val _showRecordSheet = MutableStateFlow(false)
    val showRecordSheet: StateFlow<Boolean> = _showRecordSheet.asStateFlow()

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    // 删除中的忙态：确认框按钮据此禁用，避免重复提交删除
    private val _isDeleting = MutableStateFlow(false)
    val isDeleting: StateFlow<Boolean> = _isDeleting.asStateFlow()

    // 删除失败的原因：落在确认框内而不是 Snackbar
    private val _deleteError = MutableStateFlow<Int?>(null)
    val deleteError: StateFlow<Int?> = _deleteError.asStateFlow()

    init {
        loadHistoryData()
    }

    /**
     * 订阅历史数据。
     *
     * 失败必须落到 [HistoryUiState.Error]：没有 catch 时，Room/IO 异常会在
     * viewModelScope 里变成未捕获异常（崩），或者让状态永远停在 Loading（转圈不动）。
     */
    private fun loadHistoryData() {
        _historyData.value = HistoryUiState.Loading
        viewModelScope.launch {
            getHistoryDataUseCase()
                .catch { e ->
                    e.printStackTrace()
                    _historyData.value = HistoryUiState.Error(R.string.error_load_failed)
                }
                .collect { data ->
                    _historyData.value = HistoryUiState.Success(
                        cycles = data.cycles,
                        totalCycles = data.totalCycles,
                        hasData = data.hasData,
                        avgCycleLength = data.avgCycleLength,
                        longestCycle = data.longestCycle,
                        shortestCycle = data.shortestCycle,
                        avgPeriodLength = data.avgPeriodLength
                    )
                }
        }
    }

    /** 错误态里的「重试」 */
    fun retry() = loadHistoryData()

    fun showRecordSheet() {
        _showRecordSheet.value = true
    }

    fun hideRecordSheet() {
        _showRecordSheet.value = false
    }

    /**
     * 空态"去记录"保存：AUTO 模式——空态没有任何周期，use case 会先开新周期再落记录
     * （与首页缺省记录路径同一条）。历史数据是 Flow 订阅，落库后列表自动刷新。
     */
    fun saveDailyRecord(
        date: LocalDate,
        flowLevel: FlowLevel?,
        symptoms: Set<Symptom> = emptySet(),
        mood: Mood? = null,
        note: String? = null
    ) {
        viewModelScope.launch {
            saveRecordUseCase(date, RecordMode.AUTO, flowLevel, symptoms, mood, note)
                .onSuccess {
                    hideRecordSheet()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    hideRecordSheet()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }

    // ==================== 删除单次经期 ====================

    fun requestDeleteCycle(cycleId: Long) {
        _deleteError.value = null
        _pendingDeleteCycleId.value = cycleId
    }

    fun hideDeleteCycleDialog() {
        _deleteError.value = null
        _pendingDeleteCycleId.value = null
    }

    fun confirmDeleteCycle() {
        if (_isDeleting.value) return
        val cycleId = _pendingDeleteCycleId.value ?: return
        viewModelScope.launch {
            _isDeleting.value = true
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteCycle(cycleId)
                _pendingDeleteCycleId.value = null
            } catch (e: Exception) {
                e.printStackTrace()
                // 失败时保留确认框与目标：清掉会让用户重新左滑一次
                _deleteError.value = R.string.error_delete_failed
            } finally {
                _isDeleting.value = false
            }
        }
    }

    // ==================== 补记经期 ====================

    fun showBackfillDialog() {
        _showBackfillDialog.value = true
    }

    fun hideBackfillDialog() {
        _showBackfillDialog.value = false
    }

    fun backfillPeriod(startDate: LocalDate, endDate: LocalDate) {
        viewModelScope.launch {
            backfillPeriodUseCase(startDate, endDate)
                .onSuccess {
                    hideBackfillDialog()
                    notificationScheduler.rescheduleAllNotifications()
                }
                .onFailure { e ->
                    e.printStackTrace()
                    _errorMessage.value = periodEditErrorRes(e)
                }
        }
    }

    /** 补记对话框的默认开始日（往前看 30 天）：口径留在状态层，屏幕不再写魔法天数 */
    fun defaultBackfillStartDate(): LocalDate = LocalDate.now().minusDays(DefaultBackfillLookbackDays)

    fun consumeError() {
        _errorMessage.value = null
    }
}

sealed class HistoryUiState {
    object Loading : HistoryUiState()

    /**
     * 读取失败。M3 要求错误态必须给出恢复路径：错误体提供「重试」
     * （[HistoryViewModel.retry]）+「补记过去的经期」备用出口。
     */
    data class Error(val messageRes: Int) : HistoryUiState()

    data class Success(
        val cycles: List<CycleWithRecords>,
        val totalCycles: Int,
        val hasData: Boolean,
        val avgCycleLength: Int? = null,
        val longestCycle: Int? = null,
        val shortestCycle: Int? = null,
        val avgPeriodLength: Int? = null
    ) : HistoryUiState()
}

/** 补记经期的默认回看天数（对话框初始开始日 = 今天 − 本值） */
private const val DefaultBackfillLookbackDays = 30L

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
import com.example.periodvibe.domain.usecase.HistoryData
import com.example.periodvibe.domain.usecase.SaveRecordUseCase
import com.example.periodvibe.ui.periodEditErrorRes
import com.example.periodvibe.utils.NotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * 历史记录列表页：只负责"列出经期 + 单次删除 + 补记"。
 *
 * 列表行左滑删除一次经期（连同它的每日记录）；每日记录、调整起止日等细节在
 * [HistoryDetailViewModel]，通过 [com.example.periodvibe.navigation.Screen.HistoryDetail] 进入。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val getHistoryDataUseCase: GetHistoryDataUseCase,
    private val saveRecordUseCase: SaveRecordUseCase,
    private val backfillPeriodUseCase: BackfillPeriodUseCase,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    /**
     * 订阅历史数据。
     *
     * 失败必须落到 [HistoryUiState.Error]：没有 catch 时，Room/IO 异常会在
     * viewModelScope 里变成未捕获异常（崩），或者让状态永远停在 Loading（转圈不动）。
     */
    val historyData: StateFlow<HistoryUiState> = refreshTrigger
        .flatMapLatest { refreshCount ->
            getHistoryDataUseCase()
                .map { data -> data.toUiState() }
                // 首帧由 stateIn 的 initial 承担；只有重试才回到 Loading，
                // 避免 WhileSubscribed 重新订阅（切回本页）时闪一下转圈
                .onStart { if (refreshCount > 0) emit(HistoryUiState.Loading) }
                .catch { e ->
                    e.printStackTrace()
                    emit(HistoryUiState.Error(R.string.error_load_failed))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState.Loading
        )

    private val _screenState = MutableStateFlow(HistoryScreenState())
    val screenState: StateFlow<HistoryScreenState> = _screenState.asStateFlow()

    // 错误消息资源 ID，用于 Snackbar 反馈
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    // 删除失败的原因：落在确认框内而不是 Snackbar
    private val _deleteError = MutableStateFlow<Int?>(null)
    val deleteError: StateFlow<Int?> = _deleteError.asStateFlow()

    /** 错误态里的「重试」 */
    fun retry() {
        refreshTrigger.update { it + 1 }
    }

    fun showRecordSheet() {
        _screenState.update { it.copy(showRecordSheet = true) }
    }

    fun hideRecordSheet() {
        _screenState.update { it.copy(showRecordSheet = false) }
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
        _screenState.update { it.copy(pendingDeleteCycleId = cycleId) }
    }

    fun hideDeleteCycleDialog() {
        _deleteError.value = null
        _screenState.update { it.copy(pendingDeleteCycleId = null) }
    }

    fun confirmDeleteCycle() {
        val state = _screenState.value
        if (state.isDeleting) return
        val cycleId = state.pendingDeleteCycleId ?: return
        viewModelScope.launch {
            _screenState.update { it.copy(isDeleting = true) }
            _deleteError.value = null
            try {
                getHistoryDataUseCase.deleteCycle(cycleId)
                _screenState.update { it.copy(pendingDeleteCycleId = null) }
            } catch (e: Exception) {
                e.printStackTrace()
                // 失败时保留确认框与目标：清掉会让用户重新左滑一次
                _deleteError.value = R.string.error_delete_failed
            } finally {
                _screenState.update { it.copy(isDeleting = false) }
            }
        }
    }

    // ==================== 补记经期 ====================

    fun showBackfillDialog() {
        _screenState.update { it.copy(showBackfillDialog = true) }
    }

    fun hideBackfillDialog() {
        _screenState.update { it.copy(showBackfillDialog = false) }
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

    private fun HistoryData.toUiState(): HistoryUiState = HistoryUiState.Success(
        cycles = cycles,
        totalCycles = totalCycles,
        hasData = hasData,
        avgCycleLength = avgCycleLength,
        longestCycle = longestCycle,
        shortestCycle = shortestCycle,
        avgPeriodLength = avgPeriodLength
    )
}

/**
 * 列表页的瞬时 UI 状态（对话框 / 抽屉 / 删除忙态）。
 *
 * 与 [HistoryUiState] 分开：数据状态走 Room 流，这里只存用户交互产生的瞬时快照，
 * 两者合流会让每次交互都重建整份列表状态。
 */
data class HistoryScreenState(
    // 待删除的单次经期（左滑删除后的确认框）
    val pendingDeleteCycleId: Long? = null,
    // 补记经期对话框（独立入口：开始日 + 结束日）
    val showBackfillDialog: Boolean = false,
    // 空态"去记录"就地弹的记录抽屉（不再回首页）
    val showRecordSheet: Boolean = false,
    // 删除中的忙态：确认框不可关闭，避免重复提交删除
    val isDeleting: Boolean = false
)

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

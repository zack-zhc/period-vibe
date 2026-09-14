package com.example.periodvibe.data.exportimport

import android.content.Context
import android.net.Uri
import com.example.periodvibe.data.local.entity.CycleEntity
import com.example.periodvibe.data.local.entity.DailyRecordEntity
import com.example.periodvibe.data.mapper.CycleMapper
import com.example.periodvibe.data.mapper.DailyRecordMapper
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * LocalDate 序列化器
 */
private class LocalDateSerializer : JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
    override fun serialize(
        src: LocalDate?,
        typeOfSrc: Type?,
        context: JsonSerializationContext?
    ): JsonElement {
        return JsonPrimitive(src.toString())
    }

    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): LocalDate {
        return LocalDate.parse(json?.asString)
    }
}

/**
 * LocalDateTime 序列化器
 */
private class LocalDateTimeSerializer : JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
    override fun serialize(
        src: LocalDateTime?,
        typeOfSrc: Type?,
        context: JsonSerializationContext?
    ): JsonElement {
        return JsonPrimitive(src.toString())
    }

    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): LocalDateTime {
        return LocalDateTime.parse(json?.asString)
    }
}

/**
 * 数据导出导入服务
 */
@Singleton
class DataExportImportService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cycleMapper: CycleMapper,
    private val dailyRecordMapper: DailyRecordMapper
) {
    private val gson: Gson by lazy {
        GsonBuilder()
            .registerTypeAdapter(LocalDate::class.java, LocalDateSerializer())
            .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeSerializer())
            .setPrettyPrinting()
            .create()
    }

    /**
     * 将周期和日常记录数据导出为 JSON 字符串
     */
    suspend fun exportToJson(cycles: List<Cycle>, dailyRecords: List<DailyRecord>): String {
        return withContext(Dispatchers.IO) {
            val cycleDtos = cycles.map { cycleToDto(it) }
            val recordDtos = dailyRecords.map { dailyRecordToDto(it, cycles) }

            val data = ExportImportData(
                cycles = cycleDtos,
                dailyRecords = recordDtos
            )

            gson.toJson(data)
        }
    }

    /**
     * 从 JSON 字符串导入数据
     */
    suspend fun importFromJson(jsonString: String): ImportResult {
        return withContext(Dispatchers.IO) {
            try {
                val data = gson.fromJson(jsonString, ExportImportData::class.java)

                // 验证数据
                val validationErrors = validateData(data)
                if (validationErrors.isNotEmpty()) {
                    return@withContext ImportResult.Failure(validationErrors.joinToString("\n"))
                }

                // 转换为实体 - 先赋临时唯一 ID，确保日常记录能关联到正确的周期
                val cycles = data.cycles.map { dtoToCycle(it) }
                    .mapIndexed { index, cycle -> cycle.copy(id = index + 1L) }
                val dailyRecords = data.dailyRecords.map { dtoToDailyRecord(it, cycles) }

                // 补录/迁移的历史周期可能只有周期实体没有逐日记录，导入时自动补齐
                val (filledRecords, filledRecordCount) =
                    synthesizeMissingPeriodRecords(cycles, dailyRecords)

                ImportResult.Success(cycles, filledRecords, filledRecordCount = filledRecordCount)
            } catch (e: Exception) {
                ImportResult.Failure(context.getString(com.example.periodvibe.R.string.import_error_parse, e.message))
            }
        }
    }

    /**
     * 将数据写入文件
     */
    suspend fun writeToFile(context: Context, uri: Uri, content: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val outputStream = context.contentResolver.openOutputStream(uri)
                    ?: return@withContext false
                outputStream.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    /**
     * 从文件读取数据
     */
    suspend fun readFromFile(context: Context, uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader(Charsets.UTF_8).readText()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    private fun cycleToDto(cycle: Cycle): CycleDto {
        return CycleDto(
            id = null, // 导出时不包含 ID，导入时重新生成
            startDate = cycle.startDate,
            endDate = cycle.endDate,
            cycleLength = cycle.cycleLength,
            periodLength = cycle.periodLength,
            averageFlowLevel = cycle.averageFlowLevel?.name,
            isCompleted = cycle.isCompleted,
            createdAt = cycle.createdAt,
            updatedAt = cycle.updatedAt
        )
    }

    private fun dailyRecordToDto(record: DailyRecord, cycles: List<Cycle>): DailyRecordDto {
        // 找到对应的周期，记录周期的开始日期而不是 ID
        val cycleDate = record.cycleId?.let { cycleId ->
            cycles.find { it.id == cycleId }?.startDate
        }

        return DailyRecordDto(
            id = null,
            date = record.date,
            cycleDate = cycleDate,
            isPeriod = record.isPeriod,
            flowLevel = record.flowLevel?.name,
            symptoms = record.symptoms.takeIf { it.isNotEmpty() }?.map { it.name },
            mood = record.mood?.name,
            note = record.note,
            createdAt = record.createdAt,
            updatedAt = record.updatedAt
        )
    }

    private fun dtoToCycle(dto: CycleDto): Cycle {
        val startDate = requireNotNull(dto.startDate) { "cycle missing start_date field" }
        return Cycle(
            id = 0, // 导入时使用 0，让数据库自动生成 ID
            startDate = startDate,
            endDate = dto.endDate,
            cycleLength = dto.cycleLength,
            periodLength = dto.periodLength,
            averageFlowLevel = dto.averageFlowLevel?.let { FlowLevel.valueOf(it) },
            isCompleted = dto.isCompleted,
            createdAt = dto.createdAt ?: LocalDateTime.now(),
            updatedAt = dto.updatedAt ?: LocalDateTime.now()
        )
    }

    private fun dtoToDailyRecord(dto: DailyRecordDto, cycles: List<Cycle>): DailyRecord {
        val date = requireNotNull(dto.date) { "daily record missing date field" }

        // 根据周期开始日期找到对应的周期 ID（导入后生成的新 ID）
        val cycleId = dto.cycleDate?.let { cycleDate ->
            cycles.find { it.startDate == cycleDate }?.id
        }

        return DailyRecord(
            id = 0,
            date = date,
            cycleId = cycleId,
            isPeriod = dto.isPeriod,
            flowLevel = dto.flowLevel?.let { FlowLevel.valueOf(it) },
            // 未知症状名逐项跳过（前向兼容旧备份/枚举变动）
            symptoms = dto.symptoms
                ?.mapNotNull { runCatching { Symptom.valueOf(it.trim()) }.getOrNull() }
                ?.toSet()
                ?: emptySet(),
            mood = dto.mood?.let { runCatching { Mood.valueOf(it) }.getOrNull() },
            note = dto.note,
            createdAt = dto.createdAt ?: LocalDateTime.now(),
            updatedAt = dto.updatedAt ?: LocalDateTime.now()
        )
    }

    /**
     * 为已完成周期补齐缺失的经期每日记录，返回（补齐后的记录列表, 新增记录数）。
     *
     * 补录/迁移来的历史周期往往只有周期实体（起止日期）而没有逐日记录，
     * 而历史页的天数与展开列表完全依赖每日记录。
     *
     * 仅当 [startDate, endDate] 区间天数等于 periodLength 时才补齐——区间不符说明
     * 结束日期是"以新周期开始前一天收尾"之类的异常区间，整段补齐会误标大量非经期日。
     * 该前提同时意味着整个区间就是经期（startDate 即经期第一天），因此从 startDate 补齐到 endDate，
     * 已存在的日期（无论属于哪个周期）保持原样、不再生成重复记录。
     */
    private fun synthesizeMissingPeriodRecords(
        cycles: List<Cycle>,
        records: List<DailyRecord>
    ): Pair<List<DailyRecord>, Int> {
        val existingDates = records.mapTo(mutableSetOf()) { it.date }
        val synthesized = mutableListOf<DailyRecord>()

        cycles.forEach { cycle ->
            val endDate = cycle.endDate ?: return@forEach
            if (!cycle.isCompleted) return@forEach
            val spanDays = ChronoUnit.DAYS.between(cycle.startDate, endDate) + 1
            if (cycle.periodLength == null || spanDays != cycle.periodLength.toLong()) return@forEach

            var date = cycle.startDate
            while (!date.isAfter(endDate)) {
                // 全局按日期去重：该日期已有记录（无论属于哪个周期）就不重复生成
                if (existingDates.add(date)) {
                    synthesized += DailyRecord(
                        date = date,
                        cycleId = cycle.id,
                        isPeriod = true,
                        flowLevel = null
                    )
                }
                date = date.plusDays(1)
            }
        }

        return Pair(records + synthesized, synthesized.size)
    }

    private fun validateData(data: ExportImportData): List<String> {
        val errors = mutableListOf<String>()

        // 验证版本
        if (data.version != 1) {
            errors.add(context.getString(com.example.periodvibe.R.string.import_error_version, data.version))
        }

        // 验证周期数据
        val cycleDates = mutableSetOf<LocalDate>()
        data.cycles.forEach { cycle ->
            if (cycleDates.contains(cycle.startDate)) {
                errors.add(context.getString(com.example.periodvibe.R.string.import_error_cycle_duplicate, cycle.startDate.toString()))
            }
            cycleDates.add(cycle.startDate)

            // 验证 FlowLevel
            cycle.averageFlowLevel?.let { flowLevelName ->
                if (!isValidFlowLevel(flowLevelName)) {
                    errors.add(context.getString(com.example.periodvibe.R.string.import_error_invalid_flow_cycle, flowLevelName, cycle.startDate.toString()))
                }
            }
        }

        // 验证日常记录数据
        val recordDates = mutableSetOf<LocalDate>()
        data.dailyRecords.forEach { record ->
            if (recordDates.contains(record.date)) {
                errors.add(context.getString(com.example.periodvibe.R.string.import_error_record_duplicate, record.date.toString()))
            }
            recordDates.add(record.date)

            // 验证 FlowLevel
            record.flowLevel?.let { flowLevelName ->
                if (!isValidFlowLevel(flowLevelName)) {
                    errors.add(context.getString(com.example.periodvibe.R.string.import_error_invalid_flow_record, flowLevelName, record.date.toString()))
                }
            }
        }

        return errors
    }

    private fun isValidFlowLevel(flowLevelName: String): Boolean {
        return runCatching { FlowLevel.valueOf(flowLevelName) }.isSuccess
    }
}

/**
 * 导入结果
 */
sealed class ImportResult {
    data class Success(
        val cycles: List<Cycle>,
        val dailyRecords: List<DailyRecord>,
        val warnings: List<String> = emptyList(),
        // 导入时为缺少逐日记录的历史周期自动补齐的记录数（0 表示无需补齐）
        val filledRecordCount: Int = 0
    ) : ImportResult()

    data class Failure(val errorMessage: String) : ImportResult()
}

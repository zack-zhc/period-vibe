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

    suspend fun importFromJson(jsonString: String): ImportResult {
        return withContext(Dispatchers.IO) {
            try {
                val data = gson.fromJson(jsonString, ExportImportData::class.java)

                val validationErrors = validateData(data)
                if (validationErrors.isNotEmpty()) {
                    return@withContext ImportResult.Failure(validationErrors.joinToString("\n"))
                }

                val cycles = data.cycles.map { dtoToCycle(it) }
                    .mapIndexed { index, cycle -> cycle.copy(id = index + 1L) }
                val dailyRecords = data.dailyRecords.map { dtoToDailyRecord(it, cycles) }

                val (filledRecords, filledRecordCount) =
                    synthesizeMissingPeriodRecords(cycles, dailyRecords)

                ImportResult.Success(cycles, filledRecords, filledRecordCount = filledRecordCount)
            } catch (e: Exception) {
                ImportResult.Failure(context.getString(com.example.periodvibe.R.string.import_error_parse, e.message))
            }
        }
    }

    suspend fun writeToFile(context: Context, uri: Uri, content: String): Boolean =
        SafFileIo.writeText(context, uri, content)

    suspend fun readFromFile(context: Context, uri: Uri): String? =
        SafFileIo.readText(context, uri)

    private fun cycleToDto(cycle: Cycle): CycleDto {
        return CycleDto(
            id = null,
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
            id = 0,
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

        val cycleId = dto.cycleDate?.let { cycleDate ->
            cycles.find { it.startDate == cycleDate }?.id
        }

        return DailyRecord(
            id = 0,
            date = date,
            cycleId = cycleId,
            isPeriod = dto.isPeriod,
            flowLevel = dto.flowLevel?.let { FlowLevel.valueOf(it) },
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

        if (data.version != 1) {
            errors.add(context.getString(com.example.periodvibe.R.string.import_error_version, data.version))
        }

        val cycleDates = mutableSetOf<LocalDate>()
        data.cycles.forEach { cycle ->
            if (cycleDates.contains(cycle.startDate)) {
                errors.add(context.getString(com.example.periodvibe.R.string.import_error_cycle_duplicate, cycle.startDate.toString()))
            }
            cycleDates.add(cycle.startDate)

            cycle.averageFlowLevel?.let { flowLevelName ->
                if (!isValidFlowLevel(flowLevelName)) {
                    errors.add(context.getString(com.example.periodvibe.R.string.import_error_invalid_flow_cycle, flowLevelName, cycle.startDate.toString()))
                }
            }
        }

        val recordDates = mutableSetOf<LocalDate>()
        data.dailyRecords.forEach { record ->
            if (recordDates.contains(record.date)) {
                errors.add(context.getString(com.example.periodvibe.R.string.import_error_record_duplicate, record.date.toString()))
            }
            recordDates.add(record.date)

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

sealed class ImportResult {
    data class Success(
        val cycles: List<Cycle>,
        val dailyRecords: List<DailyRecord>,
        val warnings: List<String> = emptyList(),
        val filledRecordCount: Int = 0
    ) : ImportResult()

    data class Failure(val errorMessage: String) : ImportResult()
}

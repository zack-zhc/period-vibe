package com.example.periodvibe.data.exportimport

import android.content.Context
import com.example.periodvibe.data.mapper.CycleMapper
import com.example.periodvibe.data.mapper.DailyRecordMapper
import com.example.periodvibe.domain.model.Cycle
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DataExportImportServiceTest {

    private lateinit var service: DataExportImportService

    @Before
    fun setup() {
        val context = mockk<Context>(relaxed = true)
        every { context.getString(com.example.periodvibe.R.string.import_error_version, *anyVararg()) } returns "unsupported version"
        every { context.getString(com.example.periodvibe.R.string.import_error_cycle_duplicate, *anyVararg()) } returns "duplicate cycle"
        every { context.getString(com.example.periodvibe.R.string.import_error_record_duplicate, *anyVararg()) } returns "duplicate record"
        every { context.getString(com.example.periodvibe.R.string.import_error_invalid_flow_cycle, *anyVararg()) } returns "invalid flow: HUGE"
        every { context.getString(com.example.periodvibe.R.string.import_error_invalid_flow_record, *anyVararg()) } returns "invalid flow: HUGE"
        every { context.getString(com.example.periodvibe.R.string.import_error_parse, *anyVararg()) } returns "parse failed"
        service = DataExportImportService(context, CycleMapper(), DailyRecordMapper())
    }

    @Test
    fun `export and import roundtrip preserves cycles and records with correct cycle associations`() = runTest {
        val cycle1 = Cycle(
            id = 10,
            startDate = LocalDate.of(2024, 1, 1),
            endDate = LocalDate.of(2024, 1, 5),
            cycleLength = 28,
            periodLength = 5,
            averageFlowLevel = FlowLevel.MEDIUM,
            isCompleted = true,
            createdAt = LocalDateTime.of(2024, 1, 1, 8, 0),
            updatedAt = LocalDateTime.of(2024, 1, 6, 8, 0)
        )
        val cycle2 = Cycle(
            id = 20,
            startDate = LocalDate.of(2024, 2, 1),
            endDate = LocalDate.of(2024, 2, 4),
            cycleLength = 31,
            periodLength = 4,
            averageFlowLevel = FlowLevel.LIGHT,
            isCompleted = true,
            createdAt = LocalDateTime.of(2024, 2, 1, 8, 0),
            updatedAt = LocalDateTime.of(2024, 2, 5, 8, 0)
        )
        val recordForCycle1 = DailyRecord(
            id = 100,
            date = LocalDate.of(2024, 1, 3),
            cycleId = 10,
            isPeriod = true,
            flowLevel = FlowLevel.HEAVY,
            createdAt = LocalDateTime.of(2024, 1, 3, 9, 0),
            updatedAt = LocalDateTime.of(2024, 1, 3, 9, 0)
        )
        val recordForCycle2 = DailyRecord(
            id = 101,
            date = LocalDate.of(2024, 2, 3),
            cycleId = 20,
            isPeriod = true,
            flowLevel = FlowLevel.LIGHT,
            createdAt = LocalDateTime.of(2024, 2, 3, 9, 0),
            updatedAt = LocalDateTime.of(2024, 2, 3, 9, 0)
        )
        val recordWithoutCycle = DailyRecord(
            id = 102,
            date = LocalDate.of(2024, 3, 1),
            cycleId = null,
            isPeriod = false,
            flowLevel = null,
            createdAt = LocalDateTime.of(2024, 3, 1, 9, 0),
            updatedAt = LocalDateTime.of(2024, 3, 1, 9, 0)
        )

        val json = service.exportToJson(
            listOf(cycle1, cycle2),
            listOf(recordForCycle1, recordForCycle2, recordWithoutCycle)
        )
        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(2, success.cycles.size)
        // 补录逻辑生效：两个周期各缺 4 天 / 3 天经期记录，导入时自动补齐
        assertEquals(10, success.dailyRecords.size)
        assertEquals(7, success.filledRecordCount)
        assertEquals(0, success.warnings.size)

        // 导入后周期应获得不同的临时 ID（1、2）
        val cycleIds = success.cycles.map { it.id }.toSet()
        assertEquals(setOf(1L, 2L), cycleIds)

        // 关键回归测试：日常记录必须关联到其对应的周期，而不是第一个周期
        val cycleByStartDate = success.cycles.associateBy { it.startDate }
        val recordForC1 = success.dailyRecords.first { it.date == LocalDate.of(2024, 1, 3) }
        val recordForC2 = success.dailyRecords.first { it.date == LocalDate.of(2024, 2, 3) }
        val recordNoCycle = success.dailyRecords.first { it.date == LocalDate.of(2024, 3, 1) }

        assertEquals(cycleByStartDate[LocalDate.of(2024, 1, 1)]?.id, recordForC1.cycleId)
        assertEquals(cycleByStartDate[LocalDate.of(2024, 2, 1)]?.id, recordForC2.cycleId)
        assertTrue(recordForC2.cycleId != recordForC1.cycleId)
        assertEquals(null, recordNoCycle.cycleId)

        // 字段完整性检查
        val importedCycle1 = cycleByStartDate.getValue(LocalDate.of(2024, 1, 1))
        assertEquals(LocalDate.of(2024, 1, 5), importedCycle1.endDate)
        assertEquals(28, importedCycle1.cycleLength)
        assertEquals(5, importedCycle1.periodLength)
        assertEquals(FlowLevel.MEDIUM, importedCycle1.averageFlowLevel)
        assertEquals(true, importedCycle1.isCompleted)
        assertEquals(LocalDateTime.of(2024, 1, 1, 8, 0), importedCycle1.createdAt)
        assertEquals(FlowLevel.HEAVY, recordForC1.flowLevel)
        assertEquals(true, recordForC1.isPeriod)
    }

    @Test
    fun `export and import roundtrip preserves symptoms mood and note`() = runTest {
        val cycle = Cycle(
            id = 10,
            startDate = LocalDate.of(2024, 1, 1),
            endDate = LocalDate.of(2024, 1, 5),
            cycleLength = 28,
            periodLength = 5,
            isCompleted = true,
            createdAt = LocalDateTime.of(2024, 1, 1, 8, 0),
            updatedAt = LocalDateTime.of(2024, 1, 6, 8, 0)
        )
        val record = DailyRecord(
            id = 100,
            date = LocalDate.of(2024, 1, 3),
            cycleId = 10,
            isPeriod = true,
            flowLevel = FlowLevel.HEAVY,
            symptoms = setOf(Symptom.CRAMPS, Symptom.INSOMNIA),
            mood = Mood.ANXIOUS,
            note = "备注 with, comma and 中文",
            createdAt = LocalDateTime.of(2024, 1, 3, 9, 0),
            updatedAt = LocalDateTime.of(2024, 1, 3, 9, 0)
        )

        val json = service.exportToJson(listOf(cycle), listOf(record))
        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val imported = (result as ImportResult.Success).dailyRecords.first { it.date == record.date }
        assertEquals(setOf(Symptom.CRAMPS, Symptom.INSOMNIA), imported.symptoms)
        assertEquals(Mood.ANXIOUS, imported.mood)
        assertEquals("备注 with, comma and 中文", imported.note)
    }

    @Test
    fun `import accepts legacy json without symptom fields`() = runTest {
        // 旧版本导出的 JSON 没有 symptoms/mood/note 字段，导入应按默认值处理
        val legacyJson = """
            {
              "version": 1,
              "exported_at": "2024-01-06T08:00:00",
              "cycles": [
                {
                  "start_date": "2024-01-01",
                  "end_date": "2024-01-05",
                  "cycle_length": 28,
                  "period_length": 5,
                  "is_completed": true
                }
              ],
              "daily_records": [
                {
                  "date": "2024-01-03",
                  "cycle_date": "2024-01-01",
                  "is_period": true,
                  "flow_level": "MEDIUM"
                }
              ]
            }
        """.trimIndent()

        val result = service.importFromJson(legacyJson)

        assertTrue(result is ImportResult.Success)
        val imported = (result as ImportResult.Success).dailyRecords.first { it.date == LocalDate.of(2024, 1, 3) }
        assertEquals(emptySet<Symptom>(), imported.symptoms)
        assertEquals(null, imported.mood)
        assertEquals(null, imported.note)
    }

    @Test
    fun `import fills missing period records for completed cycles without daily records`() = runTest {
        // 模拟补录/迁移数据：周期实体完整（区间天数 = periodLength）但没有逐日记录
        val json = """
            {"version":1,"cycles":[
                {"start_date":"2026-02-04","end_date":"2026-02-09","period_length":6,"is_completed":true}
            ],"daily_records":[]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(6, success.dailyRecords.size)
        assertEquals(6, success.filledRecordCount)
        val cycleId = success.cycles.single().id
        success.dailyRecords.forEachIndexed { index, record ->
            assertEquals(cycleId, record.cycleId)
            assertTrue(record.isPeriod)
            assertEquals(null, record.flowLevel)
            assertEquals(LocalDate.of(2026, 2, 4).plusDays(index.toLong()), record.date)
        }
    }

    @Test
    fun `import does not fill when span does not match period length`() = runTest {
        // 区间 10 天但 periodLength=5：结束日期可能是"以下个周期前一天收尾"，整段补齐会误标非经期日
        val json = """
            {"version":1,"cycles":[
                {"start_date":"2024-01-01","end_date":"2024-01-10","period_length":5,"is_completed":true}
            ],"daily_records":[]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(0, success.dailyRecords.size)
        assertEquals(0, success.filledRecordCount)
    }

    @Test
    fun `import does not fill active cycles`() = runTest {
        val json = """
            {"version":1,"cycles":[
                {"start_date":"2024-01-01","end_date":"2024-01-05","period_length":5,"is_completed":false}
            ],"daily_records":[]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(0, success.dailyRecords.size)
        assertEquals(0, success.filledRecordCount)
    }

    @Test
    fun `import skips dates that already have records outside the cycle`() = runTest {
        // 2024-01-02 已有无周期归属的记录，补齐时应跳过而不是生成重复日期
        val json = """
            {"version":1,"cycles":[
                {"start_date":"2024-01-01","end_date":"2024-01-05","period_length":5,"is_completed":true}
            ],"daily_records":[
                {"date":"2024-01-02","is_period":false}
            ]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(5, success.dailyRecords.size)
        assertEquals(4, success.filledRecordCount)
        assertEquals(1, success.dailyRecords.count { it.date == LocalDate.of(2024, 1, 2) })
    }

    @Test
    fun `import rejects unsupported version`() = runTest {
        val json = """{"version":2,"cycles":[],"daily_records":[]}"""

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("unsupported version"))
    }

    @Test
    fun `import rejects duplicate cycle start dates`() = runTest {
        val json = """
            {"version":1,"cycles":[
                {"start_date":"2024-01-01"},
                {"start_date":"2024-01-01"}
            ],"daily_records":[]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("duplicate cycle"))
    }

    @Test
    fun `import rejects duplicate daily record dates`() = runTest {
        val json = """
            {"version":1,"cycles":[],"daily_records":[
                {"date":"2024-01-01","is_period":true},
                {"date":"2024-01-01","is_period":true}
            ]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("duplicate record"))
    }

    @Test
    fun `import rejects invalid flow level in daily record`() = runTest {
        val json = """
            {"version":1,"cycles":[],"daily_records":[
                {"date":"2024-01-01","is_period":true,"flow_level":"HUGE"}
            ]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("invalid flow: HUGE"))
    }

    @Test
    fun `import rejects invalid flow level in cycle`() = runTest {
        val json = """
            {"version":1,"cycles":[
                {"start_date":"2024-01-01","average_flow_level":"HUGE"}
            ],"daily_records":[]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("invalid flow: HUGE"))
    }

    @Test
    fun `import fails on garbage input`() = runTest {
        val result = service.importFromJson("this is not json")

        assertTrue(result is ImportResult.Failure)
    }

    @Test
    fun `import fails with clear message when cycle is missing start_date`() = runTest {
        val json = """
            {"version":1,"cycles":[
                {"end_date":"2024-01-05"}
            ],"daily_records":[]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("parse failed"))
    }

    @Test
    fun `import fails with clear message when record is missing date`() = runTest {
        val json = """
            {"version":1,"cycles":[],"daily_records":[
                {"is_period":true}
            ]}
        """.trimIndent()

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Failure)
        assertTrue((result as ImportResult.Failure).errorMessage.contains("parse failed"))
    }

    @Test
    fun `import succeeds with empty data`() = runTest {
        val json = """{"version":1,"cycles":[],"daily_records":[]}"""

        val result = service.importFromJson(json)

        assertTrue(result is ImportResult.Success)
        val success = result as ImportResult.Success
        assertEquals(0, success.cycles.size)
        assertEquals(0, success.dailyRecords.size)
    }
}

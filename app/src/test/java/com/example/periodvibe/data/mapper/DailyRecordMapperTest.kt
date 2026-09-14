package com.example.periodvibe.data.mapper

import com.example.periodvibe.data.local.entity.DailyRecordEntity
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DailyRecordMapperTest {

    private val mapper = DailyRecordMapper()
    private val now = LocalDateTime.of(2026, 9, 15, 10, 0)

    private fun entity(
        symptoms: String? = null,
        mood: String? = null,
        note: String? = null
    ) = DailyRecordEntity(
        id = 1L,
        date = LocalDate.of(2026, 9, 15),
        cycleId = 10L,
        isPeriod = true,
        flowLevel = "MEDIUM",
        symptoms = symptoms,
        mood = mood,
        note = note,
        createdAt = now,
        updatedAt = now
    )

    @Test
    fun `toDomain 空症状字符串映射为空集`() {
        val domain = mapper.toDomain(entity(symptoms = null))
        assertEquals(emptySet<Symptom>(), domain.symptoms)
        assertNull(domain.mood)
        assertNull(domain.note)
    }

    @Test
    fun `toDomain 逗号分隔症状名解析为集合`() {
        val domain = mapper.toDomain(entity(symptoms = "CRAMPS,HEADACHE,FATIGUE"))
        assertEquals(setOf(Symptom.CRAMPS, Symptom.HEADACHE, Symptom.FATIGUE), domain.symptoms)
        assertEquals(Mood.IRRITABLE, mapper.toDomain(entity(mood = "IRRITABLE")).mood)
        assertEquals("今天疼得厉害", mapper.toDomain(entity(note = "今天疼得厉害")).note)
    }

    @Test
    fun `toDomain 未知枚举名逐项跳过`() {
        val domain = mapper.toDomain(entity(symptoms = "CRAMPS,UNKNOWN_FUTURE,BLOATING,"))
        assertEquals(setOf(Symptom.CRAMPS, Symptom.BLOATING), domain.symptoms)
    }

    @Test
    fun `toEntity 空症状集存 null`() {
        val entity = mapper.toEntity(
            DailyRecord(
                id = 1L,
                date = LocalDate.of(2026, 9, 15),
                cycleId = 10L,
                isPeriod = true,
                flowLevel = FlowLevel.MEDIUM,
                symptoms = emptySet(),
                createdAt = now,
                updatedAt = now
            )
        )
        assertNull(entity.symptoms)
    }

    @Test
    fun `往返一致：domain 与 entity 双向映射无损`() {
        val original = DailyRecord(
            id = 1L,
            date = LocalDate.of(2026, 9, 15),
            cycleId = 10L,
            isPeriod = true,
            flowLevel = FlowLevel.HEAVY,
            symptoms = setOf(Symptom.CRAMPS, Symptom.INSOMNIA),
            mood = Mood.SAD,
            note = "备注 with, comma",
            createdAt = now,
            updatedAt = now
        )
        val roundTrip = mapper.toDomain(mapper.toEntity(original))
        assertEquals(original, roundTrip)
    }
}

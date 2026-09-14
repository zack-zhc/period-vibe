package com.example.periodvibe.data.mapper

import com.example.periodvibe.data.local.entity.DailyRecordEntity
import com.example.periodvibe.domain.model.DailyRecord
import com.example.periodvibe.domain.model.FlowLevel
import com.example.periodvibe.domain.model.Mood
import com.example.periodvibe.domain.model.Symptom
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyRecordMapper @Inject constructor() {

    fun toDomain(entity: DailyRecordEntity): DailyRecord {
        return DailyRecord(
            id = entity.id,
            date = entity.date,
            cycleId = entity.cycleId,
            isPeriod = entity.isPeriod,
            flowLevel = entity.flowLevel?.let { FlowLevel.valueOf(it) },
            symptoms = entity.symptoms.toSymptomSet(),
            mood = entity.mood?.let { Mood.valueOf(it) },
            note = entity.note,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }

    fun toEntity(domain: DailyRecord): DailyRecordEntity {
        return DailyRecordEntity(
            id = domain.id,
            date = domain.date,
            cycleId = domain.cycleId,
            isPeriod = domain.isPeriod,
            flowLevel = domain.flowLevel?.name,
            symptoms = domain.symptoms.takeIf { it.isNotEmpty() }
                ?.joinToString(",") { it.name },
            mood = domain.mood?.name,
            note = domain.note,
            createdAt = domain.createdAt,
            updatedAt = domain.updatedAt
        )
    }

    private companion object {
        // 逗号分隔的枚举名 → Set<Symptom>；未知名称逐项跳过（兼容旧备份/枚举变动）
        fun String?.toSymptomSet(): Set<Symptom> {
            if (isNullOrBlank()) return emptySet()
            return split(',')
                .mapNotNull { name ->
                    runCatching { Symptom.valueOf(name.trim()) }.getOrNull()
                }
                .toSet()
        }
    }

    fun toDomainList(entities: List<DailyRecordEntity>): List<DailyRecord> {
        return entities.map { toDomain(it) }
    }

    fun toEntityList(domains: List<DailyRecord>): List<DailyRecordEntity> {
        return domains.map { toEntity(it) }
    }
}

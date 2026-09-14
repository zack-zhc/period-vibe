package com.example.periodvibe.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(
    tableName = "daily_records",
    foreignKeys = [
        ForeignKey(
            entity = CycleEntity::class,
            parentColumns = ["id"],
            childColumns = ["cycle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["date"], unique = true),
        Index(value = ["cycle_id"]),
        Index(value = ["is_period"])
    ]
)
data class DailyRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "date")
    val date: LocalDate,

    @ColumnInfo(name = "cycle_id")
    val cycleId: Long?,

    @ColumnInfo(name = "is_period")
    val isPeriod: Boolean,

    @ColumnInfo(name = "flow_level")
    val flowLevel: String?,

    // 症状枚举名集合，逗号分隔（CRAMPS,HEADACHE），空集存 null
    @ColumnInfo(name = "symptoms")
    val symptoms: String? = null,

    @ColumnInfo(name = "mood")
    val mood: String? = null,

    @ColumnInfo(name = "note")
    val note: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: LocalDateTime,

    @ColumnInfo(name = "updated_at")
    val updatedAt: LocalDateTime
)

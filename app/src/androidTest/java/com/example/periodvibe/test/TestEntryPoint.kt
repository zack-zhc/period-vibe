package com.example.periodvibe.test

import com.example.periodvibe.data.local.dao.CycleDao
import com.example.periodvibe.data.local.dao.DailyRecordDao
import com.example.periodvibe.data.local.dao.SettingsDao
import com.example.periodvibe.data.repository.SecurityRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TestEntryPoint {

    fun settingsDao(): SettingsDao

    fun cycleDao(): CycleDao

    fun recordDao(): DailyRecordDao

    fun securityRepository(): SecurityRepository
}

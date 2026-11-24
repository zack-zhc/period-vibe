package com.example.periodvibe.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.periodvibe.data.local.AppDatabase
import com.example.periodvibe.data.local.dao.CycleDao
import com.example.periodvibe.data.local.dao.DailyRecordDao
import com.example.periodvibe.data.local.dao.SettingsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN onboarding_version INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE cycles_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    start_date TEXT NOT NULL,
                    end_date TEXT,
                    cycle_length INTEGER,
                    period_length INTEGER,
                    average_flow_level TEXT,
                    is_completed INTEGER NOT NULL DEFAULT 0,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                )
                """.trimIndent()
            )

            database.execSQL(
                """
                INSERT INTO cycles_new (id, start_date, end_date, cycle_length, period_length, average_flow_level, created_at, updated_at)
                SELECT id, start_date, end_date, cycle_length, period_length, average_flow_level, created_at, updated_at
                FROM cycles
                """.trimIndent()
            )

            database.execSQL("DROP TABLE cycles")
            database.execSQL("ALTER TABLE cycles_new RENAME TO cycles")

            database.execSQL("CREATE INDEX IF NOT EXISTS index_cycles_start_date ON cycles(start_date)")
            database.execSQL("CREATE INDEX IF NOT EXISTS index_cycles_end_date ON cycles(end_date)")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN auto_calculate_cycle INTEGER NOT NULL DEFAULT 1"
            )
        }
    }

    private val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN period_notification_enabled INTEGER NOT NULL DEFAULT 1"
            )
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN ovulation_notification_enabled INTEGER NOT NULL DEFAULT 1"
            )
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN ovulation_notification_days_before INTEGER NOT NULL DEFAULT 1"
            )
        }
    }

    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE daily_records_new (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    date TEXT NOT NULL,
                    cycle_id INTEGER,
                    is_period INTEGER NOT NULL,
                    flow_level TEXT,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL,
                    FOREIGN KEY(cycle_id) REFERENCES cycles(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )

            database.execSQL(
                """
                INSERT INTO daily_records_new (id, date, cycle_id, is_period, flow_level, created_at, updated_at)
                SELECT id, date, cycle_id, is_period, flow_level, created_at, updated_at
                FROM daily_records
                """.trimIndent()
            )

            database.execSQL("DROP TABLE daily_records")
            database.execSQL("ALTER TABLE daily_records_new RENAME TO daily_records")

            database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_daily_records_date ON daily_records(date)")
            database.execSQL("CREATE INDEX IF NOT EXISTS index_daily_records_cycle_id ON daily_records(cycle_id)")
            database.execSQL("CREATE INDEX IF NOT EXISTS index_daily_records_is_period ON daily_records(is_period)")
        }
    }

    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN app_lock_delay_minutes INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // 通知类型精简后移除废弃的 notifications 表（原表及其 DAO/Mapper 均为死代码）
            database.execSQL("DROP TABLE IF EXISTS notifications")
        }
    }

    private val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN app_lock_biometric_enabled INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    private val MIGRATION_9_10 = object : Migration(9, 10) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN luteal_phase_default INTEGER NOT NULL DEFAULT 14"
            )
        }
    }

    private val MIGRATION_10_11 = object : Migration(10, 11) {
        override fun migrate(database: SupportSQLiteDatabase) {
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN pad_change_notification_enabled INTEGER NOT NULL DEFAULT 0"
            )
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN missed_log_notification_enabled INTEGER NOT NULL DEFAULT 0"
            )
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN period_end_notification_enabled INTEGER NOT NULL DEFAULT 0"
            )
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN period_due_notification_enabled INTEGER NOT NULL DEFAULT 0"
            )
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN fertile_start_notification_enabled INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    private val MIGRATION_11_12 = object : Migration(11, 12) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // 每日记录新增症状/情绪/备注，全部可空，旧行默认 NULL（无数据）
            database.execSQL(
                "ALTER TABLE daily_records ADD COLUMN symptoms TEXT"
            )
            database.execSQL(
                "ALTER TABLE daily_records ADD COLUMN mood TEXT"
            )
            database.execSQL(
                "ALTER TABLE daily_records ADD COLUMN note TEXT"
            )
        }
    }

    private val MIGRATION_12_13 = object : Migration(12, 13) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // 玻璃效果档位：普通（REGULAR，默认）/ 通透（CLEAR）
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN glass_appearance TEXT NOT NULL DEFAULT 'REGULAR'"
            )
        }
    }

    private val MIGRATION_13_14 = object : Migration(13, 14) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // 底栏液态透镜的 AGSL 开关（默认 1 = 开，沿用既有观感）
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN liquid_lens INTEGER NOT NULL DEFAULT 1"
            )
        }
    }

    private val MIGRATION_14_15 = object : Migration(14, 15) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // Android 系统动态取色（Material You）开关，默认 0 = 关闭（保持品牌配色）
            database.execSQL(
                "ALTER TABLE settings ADD COLUMN dynamic_color_enabled INTEGER NOT NULL DEFAULT 0"
            )
        }
    }

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "period_vibe_database"
        ).addMigrations(
            MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15
        ).build()
    }

    @Provides
    fun provideCycleDao(database: AppDatabase): CycleDao {
        return database.cycleDao()
    }

    @Provides
    fun provideDailyRecordDao(database: AppDatabase): DailyRecordDao {
        return database.dailyRecordDao()
    }

    @Provides
    fun provideSettingsDao(database: AppDatabase): SettingsDao {
        return database.settingsDao()
    }
}

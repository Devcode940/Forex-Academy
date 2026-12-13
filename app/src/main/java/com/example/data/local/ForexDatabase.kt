package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CourseEntity::class,
        ModuleEntity::class,
        LessonEntity::class,
        QuizQuestionEntity::class,
        MediaAssetEntity::class,
        ChatMessageEntity::class,
        SubscriptionPlanEntity::class,
        UserSessionEntity::class,
        TradingAccountEntity::class,
        TradingPositionEntity::class,
        TradingPendingOrderEntity::class,
        TradingClosedTradeEntity::class,
        TradingSettingsEntity::class,
    ],
    version = 2,
    exportSchema = false
)
abstract class ForexDatabase : RoomDatabase() {
    abstract fun forexDao(): ForexDao
    abstract fun tradingDao(): TradingDao

    companion object {
        @Volatile
        private var INSTANCE: ForexDatabase? = null

        fun getInstance(context: Context): ForexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ForexDatabase::class.java,
                    "forex_academy.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

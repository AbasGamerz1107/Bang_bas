package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DiagnosticSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class YdtDatabase : RoomDatabase() {
    abstract fun diagnosticDao(): DiagnosticDao

    companion object {
        @Volatile
        private var INSTANCE: YdtDatabase? = null

        fun getInstance(context: Context): YdtDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    YdtDatabase::class.java,
                    "ydt_diagnostic_logs.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

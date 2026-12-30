package com.streak5.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskEntity::class, CompletionLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class Streak5Database : RoomDatabase() {
    abstract fun dao(): Streak5Dao

    companion object {
        private const val DB_NAME = "streak5.db"

        @Volatile
        private var INSTANCE: Streak5Database? = null

        fun getInstance(context: Context): Streak5Database {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    Streak5Database::class.java,
                    DB_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}

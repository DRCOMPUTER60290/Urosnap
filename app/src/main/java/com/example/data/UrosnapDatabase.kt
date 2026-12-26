package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VoidingEntryEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = false
)
abstract class UrosnapDatabase : RoomDatabase() {
    abstract fun urosnapDao(): UrosnapDao

    companion object {
        @Volatile
        private var INSTANCE: UrosnapDatabase? = null

        fun getInstance(context: Context): UrosnapDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UrosnapDatabase::class.java,
                    "urosnap_local.db"
                ).build().also { INSTANCE = it }
            }
    }
}

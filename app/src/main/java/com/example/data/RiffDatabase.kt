package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedRiffEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RiffDatabase : RoomDatabase() {
    abstract fun savedRiffDao(): SavedRiffDao

    companion object {
        @Volatile
        private var instance: RiffDatabase? = null

        fun getInstance(context: Context): RiffDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RiffDatabase::class.java,
                    "riff_sketch_db"
                ).build().also { instance = it }
            }
        }
    }
}

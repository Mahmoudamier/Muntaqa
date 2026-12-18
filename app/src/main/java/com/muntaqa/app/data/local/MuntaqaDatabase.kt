package com.muntaqa.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [VideoEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MuntaqaDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao

    companion object {
        const val NAME = "muntaqa.db"
    }
}

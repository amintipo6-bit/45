package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CloneEntity::class, CloneLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class XCloneDatabase : RoomDatabase() {
    abstract fun cloneDao(): CloneDao
    abstract fun cloneLogDao(): CloneLogDao

    companion object {
        private const val DB_NAME = "xclone_pro_local.db"

        @Volatile
        private var instance: XCloneDatabase? = null

        fun getInstance(context: Context): XCloneDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    XCloneDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
        }
    }
}

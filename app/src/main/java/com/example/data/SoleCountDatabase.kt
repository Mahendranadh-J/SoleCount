package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FootwearSizeEntity::class, LedgerMetadataEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SoleCountDatabase : RoomDatabase() {
    abstract fun footwearDao(): FootwearDao

    companion object {
        @Volatile
        private var INSTANCE: SoleCountDatabase? = null

        fun getInstance(context: Context): SoleCountDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SoleCountDatabase::class.java,
                    "solecount_inventory.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

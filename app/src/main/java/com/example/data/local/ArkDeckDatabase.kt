package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [FeedEntity::class, RomItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ArkDeckDatabase : RoomDatabase() {
    abstract fun feedDao(): FeedDao
    abstract fun romDao(): RomDao

    companion object {
        @Volatile
        private var instance: ArkDeckDatabase? = null

        fun getInstance(context: Context): ArkDeckDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArkDeckDatabase::class.java,
                    "arkdeck.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

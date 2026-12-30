package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "feeds",
    indices = [Index(value = ["sourceUrl"], unique = true)]
)
data class FeedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val sourceUrl: String,
    val thumbnailUrl: String = "",
    val itemCount: Int = 0,
    val rawJson: String = "",
    val isLocalFile: Boolean = false,
    val lastSyncedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "roms",
    indices = [Index(value = ["sourceKey"], unique = true)]
)
data class RomItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceKey: String,
    val title: String,
    val description: String = "",
    val systemId: String,
    val thumbnailUrl: String = "",
    val backgroundUrl: String = "",
    val sourceUrl: String = "",
    val feedTitle: String = "",
    val localFilePath: String,
    val fileName: String,
    val fileSizeBytes: Long = 0L,
    val md5Hash: String = "",
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val raGameId: Int? = null
)

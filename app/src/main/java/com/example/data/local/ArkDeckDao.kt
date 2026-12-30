package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedDao {
    @Query("SELECT * FROM feeds ORDER BY lastSyncedAt DESC")
    fun observeAllFeeds(): Flow<List<FeedEntity>>

    @Query("SELECT * FROM feeds WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FeedEntity?

    @Query("SELECT * FROM feeds WHERE sourceUrl = :sourceUrl LIMIT 1")
    suspend fun getBySourceUrl(sourceUrl: String): FeedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFeed(feed: FeedEntity): Long

    @Query("DELETE FROM feeds WHERE id = :id")
    suspend fun deleteFeedById(id: Long)
}

@Dao
interface RomDao {
    @Query("SELECT * FROM roms ORDER BY isFavorite DESC, lastPlayedAt DESC, addedAt DESC")
    fun observeAllRoms(): Flow<List<RomItemEntity>>

    @Query("SELECT * FROM roms WHERE sourceKey = :sourceKey LIMIT 1")
    suspend fun getBySourceKey(sourceKey: String): RomItemEntity?

    @Query("SELECT * FROM roms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): RomItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRom(rom: RomItemEntity): Long

    @Update
    suspend fun updateRom(rom: RomItemEntity)

    @Query("UPDATE roms SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE roms SET lastPlayedAt = :timestamp, playCount = playCount + 1 WHERE id = :id")
    suspend fun markPlayed(id: Long, timestamp: Long)

    @Query("UPDATE roms SET raGameId = :raGameId WHERE id = :id")
    suspend fun setRaGameId(id: Long, raGameId: Int?)

    @Query("DELETE FROM roms WHERE id = :id")
    suspend fun deleteRomById(id: Long)
}

package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
  @Query("SELECT * FROM tracks ORDER BY importedAtMillis DESC")
  fun observeAllTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE mediaType = 'VIDEO' ORDER BY importedAtMillis DESC")
  fun observeVideoTracks(): Flow<List<TrackEntity>>

  @Query(
    "SELECT * FROM tracks ORDER BY COALESCE(lastPlayedAtMillis, importedAtMillis) DESC LIMIT 20"
  )
  fun observeRecentTracks(): Flow<List<TrackEntity>>

  @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY importedAtMillis DESC")
  fun observeFavoriteTracks(): Flow<List<TrackEntity>>

  @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM tracks")
  fun observeTotalStorageBytes(): Flow<Long>

  @Query("SELECT COUNT(*) FROM tracks")
  fun observeTrackCount(): Flow<Int>

  @Query("SELECT * FROM tracks ORDER BY importedAtMillis DESC")
  suspend fun getAllTracksOnce(): List<TrackEntity>

  @Query("SELECT COUNT(*) FROM tracks")
  suspend fun getTrackCountOnce(): Int

  @Query("SELECT * FROM tracks WHERE contentHash = :hash LIMIT 1")
  suspend fun findByHash(hash: String): TrackEntity?

  @Query(
    "SELECT * FROM tracks WHERE LOWER(originalFileName) = LOWER(:fileName) AND fileSizeBytes = :fileSize LIMIT 1"
  )
  suspend fun findByFileNameAndSize(fileName: String, fileSize: Long): TrackEntity?

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertTrack(track: TrackEntity): Long

  @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :id")
  suspend fun updateFavorite(id: String, isFavorite: Boolean)

  @Query("UPDATE tracks SET lastPlayedAtMillis = :timestamp WHERE id = :id")
  suspend fun updateLastPlayed(id: String, timestamp: Long)

  @Query("DELETE FROM tracks WHERE id = :id")
  suspend fun deleteTrackById(id: String)
}

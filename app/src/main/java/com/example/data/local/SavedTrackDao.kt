package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedTrackDao {
  @Query("SELECT * FROM saved_tracks ORDER BY createdAt DESC")
  fun observeAllTracks(): Flow<List<SavedTrackEntity>>

  @Query("SELECT * FROM saved_tracks WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): SavedTrackEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(track: SavedTrackEntity): Long

  @Update
  suspend fun update(track: SavedTrackEntity)

  @Query("DELETE FROM saved_tracks WHERE id = :id")
  suspend fun deleteById(id: Long)
}

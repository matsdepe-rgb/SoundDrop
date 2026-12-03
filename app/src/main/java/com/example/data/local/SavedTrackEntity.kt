package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_tracks")
data class SavedTrackEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val artist: String,
  val album: String,
  val creatorHandle: String,
  val sourceUrl: String,
  val mediaStoreUri: String,
  val relativePath: String,
  val coverFilePath: String?,
  val durationMs: Long,
  val sizeBytes: Long,
  val isMp3: Boolean,
  val createdAt: Long = System.currentTimeMillis(),
)

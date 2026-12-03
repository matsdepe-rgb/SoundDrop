package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SavedTrackEntity::class], version = 1, exportSchema = false)
abstract class SoundDropDatabase : RoomDatabase() {
  abstract fun savedTrackDao(): SavedTrackDao

  companion object {
    @Volatile
    private var INSTANCE: SoundDropDatabase? = null

    fun getInstance(context: Context): SoundDropDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          SoundDropDatabase::class.java,
          "sounddrop.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}

package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [TrackEntity::class], version = 2, exportSchema = false)
abstract class NexifyDatabase : RoomDatabase() {
  abstract fun trackDao(): TrackDao

  companion object {
    @Volatile private var INSTANCE: NexifyDatabase? = null

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE tracks ADD COLUMN mediaType TEXT NOT NULL DEFAULT 'AUDIO'"
          )
        }
      }

    fun getInstance(context: Context): NexifyDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                NexifyDatabase::class.java,
                "nexify_music_permanent.db",
              )
              .addMigrations(MIGRATION_1_2)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}

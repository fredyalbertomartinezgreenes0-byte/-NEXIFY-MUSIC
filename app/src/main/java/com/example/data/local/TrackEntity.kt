package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "tracks",
  indices = [Index(value = ["contentHash"], unique = true)],
)
data class TrackEntity(
  @PrimaryKey val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val originalFileName: String,
  val mimeType: String,
  val extension: String,
  val filePath: String,
  val coverArtPath: String?,
  val durationMs: Long,
  val fileSizeBytes: Long,
  val contentHash: String,
  val importedAtMillis: Long,
  val lastPlayedAtMillis: Long? = null,
  val isFavorite: Boolean = false,
  @ColumnInfo(defaultValue = "'AUDIO'") val mediaType: String = MEDIA_TYPE_AUDIO,
) {
  val isVideo: Boolean
    get() = mediaType == MEDIA_TYPE_VIDEO

  companion object {
    const val MEDIA_TYPE_AUDIO = "AUDIO"
    const val MEDIA_TYPE_VIDEO = "VIDEO"
  }
}

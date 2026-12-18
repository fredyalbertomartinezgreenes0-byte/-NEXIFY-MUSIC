package com.example.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import com.example.data.local.TrackEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

sealed class StorageImportOutcome {
  data class Imported(val track: TrackEntity) : StorageImportOutcome()

  data class Duplicate(val existingTrack: TrackEntity, val fileName: String) :
    StorageImportOutcome()

  data class UnsupportedFormat(val fileName: String) : StorageImportOutcome()

  data class LimitReached(val limit: Int) : StorageImportOutcome()

  data class StorageFull(val message: String) : StorageImportOutcome()

  data class Failed(val fileName: String, val reason: String) : StorageImportOutcome()
}

data class AudioMetadata(
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val coverArtBytes: ByteArray?,
)

class AudioFileManager(private val context: Context) {

  val tracksDir: File by lazy {
    File(context.filesDir, "nexify_music/tracks").apply { mkdirs() }
  }

  val videosDir: File by lazy {
    File(context.filesDir, "nexify_music/videos").apply { mkdirs() }
  }

  val artDir: File by lazy {
    File(context.filesDir, "nexify_music/art").apply { mkdirs() }
  }

  private val stagingDir: File by lazy {
    File(context.filesDir, "nexify_music/staging").apply { mkdirs() }
  }

  fun isSupportedAudioExtension(extension: String): Boolean {
    return extension.lowercase(Locale.ROOT) in SUPPORTED_AUDIO_EXTENSIONS
  }

  fun isSupportedVideoExtension(extension: String): Boolean {
    return extension.lowercase(Locale.ROOT) in SUPPORTED_VIDEO_EXTENSIONS
  }

  fun isSupportedExtension(extension: String): Boolean {
    val ext = extension.lowercase(Locale.ROOT)
    return ext in SUPPORTED_AUDIO_EXTENSIONS || ext in SUPPORTED_VIDEO_EXTENSIONS
  }

  fun mediaTypeForExtension(extension: String): String {
    return if (isSupportedVideoExtension(extension)) {
      TrackEntity.MEDIA_TYPE_VIDEO
    } else {
      TrackEntity.MEDIA_TYPE_AUDIO
    }
  }

  fun extractExtension(fileName: String, mimeType: String? = null): String {
    val fromName = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (fromName in SUPPORTED_AUDIO_EXTENSIONS || fromName in SUPPORTED_VIDEO_EXTENSIONS) {
      return fromName
    }
    return when (mimeType?.lowercase(Locale.ROOT)) {
      "audio/mpeg", "audio/mp3" -> "mp3"
      "audio/wav", "audio/x-wav", "audio/vnd.wave" -> "wav"
      "audio/ogg", "application/ogg" -> "ogg"
      "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
      "audio/aac", "audio/aacp" -> "aac"
      "video/mp4" -> "mp4"
      "video/x-m4v" -> "m4v"
      "video/x-matroska" -> "mkv"
      "video/webm" -> "webm"
      "video/quicktime" -> "mov"
      "video/3gpp" -> "3gp"
      else -> fromName
    }
  }

  fun mimeTypeForExtension(extension: String): String {
    return when (extension.lowercase(Locale.ROOT)) {
      "mp3" -> "audio/mpeg"
      "wav" -> "audio/wav"
      "ogg" -> "audio/ogg"
      "m4a" -> "audio/mp4"
      "aac" -> "audio/aac"
      "mp4" -> "video/mp4"
      "m4v" -> "video/x-m4v"
      "mkv" -> "video/x-matroska"
      "webm" -> "video/webm"
      "mov" -> "video/quicktime"
      "3gp" -> "video/3gpp"
      else -> "application/octet-stream"
    }
  }

  fun getAvailableStorageBytes(): Long {
    val statBytes =
      runCatching {
          val stat = StatFs(context.filesDir.absolutePath)
          stat.availableBytes
        }
        .getOrDefault(0L)
    if (statBytes > 0L) return statBytes
    val usable = runCatching { context.filesDir.usableSpace }.getOrDefault(0L)
    return if (usable > 0L) usable else Long.MAX_VALUE
  }

  fun hasEnoughSpaceFor(requiredBytes: Long): Boolean {
    val available = getAvailableStorageBytes()
    return available > requiredBytes + MIN_FREE_MARGIN_BYTES
  }

  fun resolveDisplayName(uri: Uri, fallbackIsVideo: Boolean = false): String {
    var name: String? = null
    runCatching {
      context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) {
              name = cursor.getString(idx)
            }
          }
        }
    }
    val raw =
      name?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')
        ?: if (fallbackIsVideo) "video_${System.currentTimeMillis()}.mp4"
        else "pista_${System.currentTimeMillis()}.mp3"

    // Photo Picker URIs sometimes lack an extension in lastPathSegment; append from MIME if needed
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val hasValidExt = raw.substringAfterLast('.', "").lowercase(Locale.ROOT).let {
      it in SUPPORTED_AUDIO_EXTENSIONS || it in SUPPORTED_VIDEO_EXTENSIONS
    }
    return if (hasValidExt) {
      raw
    } else {
      val inferredExt = extractExtension(raw, mime)
      if (inferredExt.isNotBlank() && isSupportedExtension(inferredExt)) "$raw.$inferredExt"
      else if (fallbackIsVideo) "$raw.mp4"
      else raw
    }
  }

  fun copyStreamToStagingAndHash(inputStream: InputStream): Pair<File, String> {
    val tempFile = File(stagingDir, "tmp_${UUID.randomUUID()}")
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 2)
    FileOutputStream(tempFile).use { out ->
      var bytesRead = inputStream.read(buffer)
      while (bytesRead >= 0) {
        if (bytesRead > 0) {
          digest.update(buffer, 0, bytesRead)
          out.write(buffer, 0, bytesRead)
        }
        bytesRead = inputStream.read(buffer)
      }
      out.flush()
    }
    val hashHex = digest.digest().joinToString("") { "%02x".format(it) }
    return tempFile to hashHex
  }

  fun promoteStagingToPermanent(
    stagingFile: File,
    trackId: String,
    extension: String,
  ): File {
    val destDir = if (isSupportedVideoExtension(extension)) videosDir else tracksDir
    val targetFile = File(destDir, "$trackId.$extension")
    if (stagingFile.renameTo(targetFile)) {
      return targetFile
    }
    FileInputStream(stagingFile).use { input ->
      FileOutputStream(targetFile).use { output -> input.copyTo(output) }
    }
    stagingFile.delete()
    return targetFile
  }

  fun saveCoverArt(artBytes: ByteArray?, contentHash: String): String? {
    if (artBytes == null || artBytes.isEmpty()) return null
    return runCatching {
        val artFile = File(artDir, "$contentHash.jpg")
        if (!artFile.exists()) {
          FileOutputStream(artFile).use { it.write(artBytes) }
        }
        artFile.absolutePath
      }
      .getOrNull()
  }

  fun extractMediaMetadata(
    filePath: String,
    fallbackFileName: String,
    isVideo: Boolean,
  ): AudioMetadata {
    val cleanFallbackTitle = fallbackFileName.substringBeforeLast('.').ifBlank { fallbackFileName }
    val retriever = MediaMetadataRetriever()
    return try {
      retriever.setDataSource(filePath)
      val title =
        retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
          ?.trim()
          ?.takeIf { it.isNotEmpty() }
          ?: cleanFallbackTitle
      val artist =
        retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
          ?.trim()
          ?.takeIf { it.isNotEmpty() }
          ?: if (isVideo) "Video MP4" else "Artista desconocido"
      val album =
        retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
          ?.trim()
          ?.takeIf { it.isNotEmpty() }
          ?: if (isVideo) "Videos NEXIFY" else "Biblioteca NEXIFY"
      val durationMs =
        retriever
          .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
          ?.toLongOrNull()
          ?.coerceAtLeast(0L)
          ?: 0L

      val artBytes =
        if (isVideo) {
          runCatching {
              val frame =
                retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                  ?: retriever.getFrameAtTime(0L)
              frame?.let { bmp ->
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                bmp.recycle()
                out.toByteArray()
              }
            }
            .getOrNull() ?: runCatching { retriever.embeddedPicture }.getOrNull()
        } else {
          runCatching { retriever.embeddedPicture }.getOrNull()
        }

      AudioMetadata(
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        coverArtBytes = artBytes,
      )
    } catch (_: Exception) {
      AudioMetadata(
        title = cleanFallbackTitle,
        artist = if (isVideo) "Video MP4" else "Artista desconocido",
        album = if (isVideo) "Videos NEXIFY" else "Biblioteca NEXIFY",
        durationMs = 0L,
        coverArtBytes = null,
      )
    } finally {
      runCatching { retriever.release() }
    }
  }

  fun deleteTrackFiles(track: TrackEntity, isArtShared: Boolean) {
    runCatching {
      val mediaFile = File(track.filePath)
      if (mediaFile.exists()) {
        mediaFile.delete()
      }
    }
    if (!isArtShared && !track.coverArtPath.isNullOrBlank()) {
      runCatching {
        val artFile = File(track.coverArtPath)
        if (artFile.exists()) {
          artFile.delete()
        }
      }
    }
  }

  fun clearStagingLeftovers() {
    stagingDir.listFiles()?.forEach { runCatching { it.delete() } }
  }

  fun fileExists(path: String): Boolean = File(path).exists()

  @Throws(IOException::class)
  fun computeFileSha256(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 2)
    FileInputStream(file).use { input ->
      var read = input.read(buffer)
      while (read >= 0) {
        if (read > 0) digest.update(buffer, 0, read)
        read = input.read(buffer)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  companion object {
    val SUPPORTED_AUDIO_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "aac")
    val SUPPORTED_VIDEO_EXTENSIONS = setOf("mp4", "m4v", "mkv", "webm", "mov", "3gp")
    private const val MIN_FREE_MARGIN_BYTES = 15L * 1024L * 1024L
  }
}

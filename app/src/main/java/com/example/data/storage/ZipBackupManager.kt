package com.example.data.storage

import android.content.Context
import android.net.Uri
import com.example.data.local.TrackDao
import com.example.data.local.TrackEntity
import com.example.data.preferences.PlayerSettings
import com.example.data.preferences.StoragePreferences
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class ImportProgressState(
  val isActive: Boolean = false,
  val modeLabel: String = "",
  val currentFileName: String = "",
  val processedCount: Int = 0,
  val totalCount: Int = 0,
  val importedCount: Int = 0,
  val duplicateCount: Int = 0,
  val unsupportedCount: Int = 0,
  val limitReached: Boolean = false,
  val storageFullMessage: String? = null,
) {
  val fraction: Float
    get() =
      if (totalCount > 0) (processedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
      else 0f
}

data class BackupManifestEntry(
  val title: String,
  val artist: String,
  val album: String,
  val originalFileName: String,
  val contentHash: String,
  val importedAtMillis: Long,
  val isFavorite: Boolean,
  val zipEntryPath: String,
  val mediaType: String,
)

class ZipBackupManager(
  private val context: Context,
  private val trackDao: TrackDao,
  private val fileManager: AudioFileManager,
  private val preferences: StoragePreferences,
) {

  suspend fun importIndividualUris(
    uris: List<Uri>,
    isVideoImport: Boolean = false,
    onProgress: (ImportProgressState) -> Unit,
  ): ImportProgressState =
    withContext(Dispatchers.IO) {
      fileManager.clearStagingLeftovers()
      var imported = 0
      var duplicates = 0
      var unsupported = 0
      var limitReached = false
      var storageFullMsg: String? = null
      val total = uris.size
      val modeTitle = if (isVideoImport) "Importando videos" else "Importando archivos"

      onProgress(
        ImportProgressState(
          isActive = true,
          modeLabel = modeTitle,
          totalCount = total,
        )
      )

      for ((index, uri) in uris.withIndex()) {
        val displayName = fileManager.resolveDisplayName(uri, fallbackIsVideo = isVideoImport)
        val mimeType = context.contentResolver.getType(uri)
        val ext = fileManager.extractExtension(displayName, mimeType)

        onProgress(
          ImportProgressState(
            isActive = true,
            modeLabel = modeTitle,
            currentFileName = displayName,
            processedCount = index,
            totalCount = total,
            importedCount = imported,
            duplicateCount = duplicates,
            unsupportedCount = unsupported,
          )
        )

        if (!fileManager.isSupportedExtension(ext)) {
          unsupported++
          continue
        }

        val currentLimit = preferences.getMaxTrackLimitOnce()
        val currentCount = trackDao.getTrackCountOnce()
        if (currentLimit != PlayerSettings.UNLIMITED_TRACKS && currentCount >= currentLimit) {
          limitReached = true
          break
        }

        val outcome =
          importSingleStream(
            openStream = { context.contentResolver.openInputStream(uri) },
            originalFileName = displayName,
            extension = ext,
            mimeType = mimeType ?: fileManager.mimeTypeForExtension(ext),
            manifestOverride = null,
          )

        when (outcome) {
          is StorageImportOutcome.Imported -> imported++
          is StorageImportOutcome.Duplicate -> duplicates++
          is StorageImportOutcome.UnsupportedFormat -> unsupported++
          is StorageImportOutcome.LimitReached -> {
            limitReached = true
            break
          }
          is StorageImportOutcome.StorageFull -> {
            storageFullMsg = outcome.message
            break
          }
          is StorageImportOutcome.Failed -> unsupported++
        }
      }

      val finalState =
        ImportProgressState(
          isActive = false,
          modeLabel = "Importación completada",
          processedCount = if (limitReached || storageFullMsg != null) imported + duplicates else total,
          totalCount = total,
          importedCount = imported,
          duplicateCount = duplicates,
          unsupportedCount = unsupported,
          limitReached = limitReached,
          storageFullMessage = storageFullMsg,
        )
      onProgress(finalState)
      finalState
    }

  suspend fun importFromZipUri(
    zipUri: Uri,
    isBackupRestore: Boolean,
    onProgress: (ImportProgressState) -> Unit,
  ): ImportProgressState =
    withContext(Dispatchers.IO) {
      fileManager.clearStagingLeftovers()
      val zipDisplayName = fileManager.resolveDisplayName(zipUri)
      val modeLabel =
        if (isBackupRestore) "Restaurando copia de seguridad" else "Extrayendo archivo ZIP"

      onProgress(
        ImportProgressState(
          isActive = true,
          modeLabel = modeLabel,
          currentFileName = zipDisplayName,
          processedCount = 0,
          totalCount = 0,
        )
      )

      val manifestByHash = mutableMapOf<String, BackupManifestEntry>()
      val manifestByPath = mutableMapOf<String, BackupManifestEntry>()
      var totalMediaEntries = 0

      // Pass 1: count valid audio/video entries & read optional nexify_manifest.json
      runCatching {
        context.contentResolver.openInputStream(zipUri)?.use { rawIn ->
          ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
              if (!entry.isDirectory && !isIgnoredZipEntry(entry.name)) {
                if (entry.name.equals(MANIFEST_FILE_NAME, ignoreCase = true)) {
                  val jsonText = zis.readBytes().toString(Charsets.UTF_8)
                  parseManifest(jsonText).forEach { meta ->
                    if (meta.contentHash.isNotBlank()) manifestByHash[meta.contentHash] = meta
                    if (meta.zipEntryPath.isNotBlank()) manifestByPath[meta.zipEntryPath] = meta
                  }
                } else {
                  val fileName = entry.name.substringAfterLast('/')
                  val ext = fileManager.extractExtension(fileName)
                  if (fileManager.isSupportedExtension(ext)) {
                    totalMediaEntries++
                  }
                }
              }
              zis.closeEntry()
              entry = zis.nextEntry
            }
          }
        }
      }

      var imported = 0
      var duplicates = 0
      var unsupported = 0
      var processed = 0
      var limitReached = false
      var storageFullMsg: String? = null

      try {
        val rawStream =
          context.contentResolver.openInputStream(zipUri)
            ?: throw IOException("No se pudo abrir el archivo ZIP.")

        rawStream.use { rawIn ->
          ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
              val currentEntry = entry
              if (!currentEntry.isDirectory && !isIgnoredZipEntry(currentEntry.name)) {
                if (!currentEntry.name.equals(MANIFEST_FILE_NAME, ignoreCase = true)) {
                  val fileName = currentEntry.name.substringAfterLast('/')
                  val ext = fileManager.extractExtension(fileName)

                  if (!fileManager.isSupportedExtension(ext)) {
                    unsupported++
                  } else {
                    processed++
                    onProgress(
                      ImportProgressState(
                        isActive = true,
                        modeLabel = modeLabel,
                        currentFileName = fileName,
                        processedCount = (processed - 1).coerceAtLeast(0),
                        totalCount = totalMediaEntries,
                        importedCount = imported,
                        duplicateCount = duplicates,
                        unsupportedCount = unsupported,
                      )
                    )

                    val currentLimit = preferences.getMaxTrackLimitOnce()
                    val currentCount = trackDao.getTrackCountOnce()
                    if (
                      currentLimit != PlayerSettings.UNLIMITED_TRACKS && currentCount >= currentLimit
                    ) {
                      limitReached = true
                      zis.closeEntry()
                      break
                    }

                    val outcome =
                      importNonClosingZipEntry(
                        zis = zis,
                        originalFileName = fileName,
                        extension = ext,
                        entryPath = currentEntry.name,
                        manifestByHash = manifestByHash,
                        manifestByPath = manifestByPath,
                      )

                    when (outcome) {
                      is StorageImportOutcome.Imported -> imported++
                      is StorageImportOutcome.Duplicate -> duplicates++
                      is StorageImportOutcome.UnsupportedFormat -> unsupported++
                      is StorageImportOutcome.LimitReached -> {
                        limitReached = true
                        zis.closeEntry()
                        break
                      }
                      is StorageImportOutcome.StorageFull -> {
                        storageFullMsg = outcome.message
                        zis.closeEntry()
                        break
                      }
                      is StorageImportOutcome.Failed -> unsupported++
                    }
                  }
                }
              }
              zis.closeEntry()
              entry = zis.nextEntry
            }
          }
        }
      } catch (e: IOException) {
        val msg =
          if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
            "Almacenamiento del dispositivo lleno. Libera espacio e inténtalo de nuevo."
          } else {
            e.message ?: "Error leyendo el archivo ZIP."
          }
        storageFullMsg = msg
      }

      val finalState =
        ImportProgressState(
          isActive = false,
          modeLabel =
            if (isBackupRestore) "Restauración finalizada" else "Extracción ZIP finalizada",
          processedCount = processed,
          totalCount = totalMediaEntries.coerceAtLeast(processed),
          importedCount = imported,
          duplicateCount = duplicates,
          unsupportedCount = unsupported,
          limitReached = limitReached,
          storageFullMessage = storageFullMsg,
        )
      onProgress(finalState)
      finalState
    }

  suspend fun exportBackupZip(
    outputUri: Uri,
    onProgress: (ImportProgressState) -> Unit,
  ): ImportProgressState =
    withContext(Dispatchers.IO) {
      val tracks = trackDao.getAllTracksOnce()
      val total = tracks.size
      if (total == 0) {
        val empty =
          ImportProgressState(
            isActive = false,
            modeLabel = "No hay archivos para exportar",
            totalCount = 0,
          )
        onProgress(empty)
        return@withContext empty
      }

      var exportedCount = 0
      var errorMsg: String? = null
      val manifestArray = JSONArray()
      val usedNames = mutableSetOf<String>()

      try {
        val outStream =
          context.contentResolver.openOutputStream(outputUri)
            ?: throw IOException("No se pudo crear el archivo de copia de seguridad.")

        outStream.use { rawOut ->
          ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
            tracks.forEachIndexed { index, track ->
              onProgress(
                ImportProgressState(
                  isActive = true,
                  modeLabel = "Exportando copia de seguridad",
                  currentFileName = track.originalFileName,
                  processedCount = index,
                  totalCount = total,
                  importedCount = exportedCount,
                )
              )

              val mediaFile = File(track.filePath)
              if (mediaFile.exists()) {
                val folder = if (track.isVideo) "video" else "audio"
                val uniqueEntryName = makeUniqueEntryName(track.originalFileName, usedNames)
                val zipPath = "$folder/$uniqueEntryName"
                zos.putNextEntry(ZipEntry(zipPath))
                FileInputStream(mediaFile).use { input -> input.copyTo(zos) }
                zos.closeEntry()

                manifestArray.put(
                  JSONObject().apply {
                    put("title", track.title)
                    put("artist", track.artist)
                    put("album", track.album)
                    put("originalFileName", track.originalFileName)
                    put("contentHash", track.contentHash)
                    put("importedAtMillis", track.importedAtMillis)
                    put("isFavorite", track.isFavorite)
                    put("zipEntryPath", zipPath)
                    put("mediaType", track.mediaType)
                  }
                )
                exportedCount++
              }
            }

            val rootManifest =
              JSONObject().apply {
                put("app", "NEXIFY MUSIC")
                put("version", 2)
                put("exportedAtMillis", System.currentTimeMillis())
                put("tracks", manifestArray)
              }
            zos.putNextEntry(ZipEntry(MANIFEST_FILE_NAME))
            zos.write(rootManifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.flush()
          }
        }
      } catch (e: IOException) {
        errorMsg =
          if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
            "Espacio insuficiente para guardar la copia de seguridad."
          } else {
            e.message ?: "Error al exportar la copia de seguridad."
          }
      }

      val finalState =
        ImportProgressState(
          isActive = false,
          modeLabel = "Copia de seguridad exportada",
          processedCount = exportedCount,
          totalCount = total,
          importedCount = exportedCount,
          storageFullMessage = errorMsg,
        )
      onProgress(finalState)
      finalState
    }

  private suspend fun importSingleStream(
    openStream: () -> java.io.InputStream?,
    originalFileName: String,
    extension: String,
    mimeType: String,
    manifestOverride: BackupManifestEntry?,
  ): StorageImportOutcome {
    var stagingFile: File? = null
    return try {
      val input =
        openStream() ?: return StorageImportOutcome.Failed(originalFileName, "Archivo inaccesible")
      val (tempFile, hash) = input.use { fileManager.copyStreamToStagingAndHash(it) }
      stagingFile = tempFile
      finalizeStagedMedia(
        stagingFile = tempFile,
        contentHash = hash,
        originalFileName = originalFileName,
        extension = extension,
        mimeType = mimeType,
        manifestOverride = manifestOverride,
      )
    } catch (e: IOException) {
      stagingFile?.delete()
      if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
        StorageImportOutcome.StorageFull(
          "Almacenamiento lleno: no hay suficiente espacio en el dispositivo."
        )
      } else {
        StorageImportOutcome.Failed(originalFileName, e.message ?: "Error de lectura/escritura")
      }
    }
  }

  private suspend fun importNonClosingZipEntry(
    zis: ZipInputStream,
    originalFileName: String,
    extension: String,
    entryPath: String,
    manifestByHash: Map<String, BackupManifestEntry>,
    manifestByPath: Map<String, BackupManifestEntry>,
  ): StorageImportOutcome {
    var stagingFile: File? = null
    return try {
      val tempFile =
        File(
          File(context.filesDir, "nexify_music/staging").apply { mkdirs() },
          "zip_${UUID.randomUUID()}",
        )
      stagingFile = tempFile
      val digest = java.security.MessageDigest.getInstance("SHA-256")
      val buffer = ByteArray(16384)
      tempFile.outputStream().use { out ->
        var read = zis.read(buffer)
        while (read >= 0) {
          if (read > 0) {
            digest.update(buffer, 0, read)
            out.write(buffer, 0, read)
          }
          read = zis.read(buffer)
        }
        out.flush()
      }
      val hash = digest.digest().joinToString("") { "%02x".format(it) }
      val manifestEntry = manifestByHash[hash] ?: manifestByPath[entryPath]
      finalizeStagedMedia(
        stagingFile = tempFile,
        contentHash = hash,
        originalFileName = manifestEntry?.originalFileName ?: originalFileName,
        extension = extension,
        mimeType = fileManager.mimeTypeForExtension(extension),
        manifestOverride = manifestEntry,
      )
    } catch (e: IOException) {
      stagingFile?.delete()
      if (e.message?.contains("ENOSPC", ignoreCase = true) == true) {
        StorageImportOutcome.StorageFull(
          "Almacenamiento lleno: no se pudo extraer el archivo del ZIP."
        )
      } else {
        StorageImportOutcome.Failed(originalFileName, e.message ?: "Error al descomprimir")
      }
    }
  }

  private suspend fun finalizeStagedMedia(
    stagingFile: File,
    contentHash: String,
    originalFileName: String,
    extension: String,
    mimeType: String,
    manifestOverride: BackupManifestEntry?,
  ): StorageImportOutcome {
    val fileSize = stagingFile.length()
    if (fileSize <= 0L) {
      stagingFile.delete()
      return StorageImportOutcome.Failed(originalFileName, "Archivo vacío")
    }

    val existingByHash = trackDao.findByHash(contentHash)
    if (existingByHash != null && fileManager.fileExists(existingByHash.filePath)) {
      stagingFile.delete()
      return StorageImportOutcome.Duplicate(existingByHash, originalFileName)
    }

    val existingByName = trackDao.findByFileNameAndSize(originalFileName, fileSize)
    if (existingByName != null && fileManager.fileExists(existingByName.filePath)) {
      stagingFile.delete()
      return StorageImportOutcome.Duplicate(existingByName, originalFileName)
    }

    if (!fileManager.hasEnoughSpaceFor(fileSize)) {
      stagingFile.delete()
      return StorageImportOutcome.StorageFull(
        "Almacenamiento interno casi lleno. Libera espacio antes de guardar más archivos."
      )
    }

    val currentLimit = preferences.getMaxTrackLimitOnce()
    val currentCount = trackDao.getTrackCountOnce()
    if (currentLimit != PlayerSettings.UNLIMITED_TRACKS && currentCount >= currentLimit) {
      stagingFile.delete()
      return StorageImportOutcome.LimitReached(currentLimit)
    }

    val trackId = UUID.randomUUID().toString()
    val resolvedMediaType =
      manifestOverride?.mediaType?.takeIf {
        it == TrackEntity.MEDIA_TYPE_AUDIO || it == TrackEntity.MEDIA_TYPE_VIDEO
      } ?: fileManager.mediaTypeForExtension(extension)
    val isVideo = resolvedMediaType == TrackEntity.MEDIA_TYPE_VIDEO

    val permanentFile = fileManager.promoteStagingToPermanent(stagingFile, trackId, extension)
    val meta = fileManager.extractMediaMetadata(permanentFile.absolutePath, originalFileName, isVideo)
    val artPath = fileManager.saveCoverArt(meta.coverArtBytes, contentHash)

    val entity =
      TrackEntity(
        id = trackId,
        title = manifestOverride?.title?.takeIf { it.isNotBlank() } ?: meta.title,
        artist = manifestOverride?.artist?.takeIf { it.isNotBlank() } ?: meta.artist,
        album = manifestOverride?.album?.takeIf { it.isNotBlank() } ?: meta.album,
        originalFileName = originalFileName,
        mimeType = mimeType,
        extension = extension,
        filePath = permanentFile.absolutePath,
        coverArtPath = artPath,
        durationMs = meta.durationMs,
        fileSizeBytes = fileSize,
        contentHash = contentHash,
        importedAtMillis = manifestOverride?.importedAtMillis ?: System.currentTimeMillis(),
        lastPlayedAtMillis = null,
        isFavorite = manifestOverride?.isFavorite ?: false,
        mediaType = resolvedMediaType,
      )
    trackDao.insertTrack(entity)
    return StorageImportOutcome.Imported(entity)
  }

  private fun isIgnoredZipEntry(name: String): Boolean {
    val clean = name.trim()
    val base = clean.substringAfterLast('/')
    return clean.contains("__MACOSX", ignoreCase = true) ||
      base.startsWith("._") ||
      base.startsWith(".")
  }

  private fun makeUniqueEntryName(original: String, used: MutableSet<String>): String {
    if (used.add(original.lowercase())) return original
    val base = original.substringBeforeLast('.')
    val ext = original.substringAfterLast('.', "")
    var counter = 2
    while (true) {
      val candidate = if (ext.isNotEmpty()) "${base}_$counter.$ext" else "${base}_$counter"
      if (used.add(candidate.lowercase())) return candidate
      counter++
    }
  }

  private fun parseManifest(json: String): List<BackupManifestEntry> {
    val result = mutableListOf<BackupManifestEntry>()
    runCatching {
      val root = JSONObject(json)
      val arr = root.optJSONArray("tracks") ?: return emptyList()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        result.add(
          BackupManifestEntry(
            title = obj.optString("title", ""),
            artist = obj.optString("artist", ""),
            album = obj.optString("album", ""),
            originalFileName = obj.optString("originalFileName", ""),
            contentHash = obj.optString("contentHash", ""),
            importedAtMillis = obj.optLong("importedAtMillis", System.currentTimeMillis()),
            isFavorite = obj.optBoolean("isFavorite", false),
            zipEntryPath = obj.optString("zipEntryPath", ""),
            mediaType = obj.optString("mediaType", TrackEntity.MEDIA_TYPE_AUDIO),
          )
        )
      }
    }
    return result
  }

  companion object {
    private const val MANIFEST_FILE_NAME = "nexify_manifest.json"
  }
}

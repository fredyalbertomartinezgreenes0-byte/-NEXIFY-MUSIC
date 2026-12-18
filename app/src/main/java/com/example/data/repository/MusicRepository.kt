package com.example.data.repository

import android.net.Uri
import com.example.data.local.TrackDao
import com.example.data.local.TrackEntity
import com.example.data.preferences.PlayerSettings
import com.example.data.preferences.RepeatMode
import com.example.data.preferences.StoragePreferences
import com.example.data.storage.AudioFileManager
import com.example.data.storage.ImportProgressState
import com.example.data.storage.ZipBackupManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class MusicRepository(
  private val trackDao: TrackDao,
  private val preferences: StoragePreferences,
  private val fileManager: AudioFileManager,
  private val zipBackupManager: ZipBackupManager,
) {
  val allTracks: Flow<List<TrackEntity>> = trackDao.observeAllTracks()
  val videoTracks: Flow<List<TrackEntity>> = trackDao.observeVideoTracks()
  val recentTracks: Flow<List<TrackEntity>> = trackDao.observeRecentTracks()
  val favoriteTracks: Flow<List<TrackEntity>> = trackDao.observeFavoriteTracks()
  val totalStorageBytes: Flow<Long> = trackDao.observeTotalStorageBytes()
  val trackCount: Flow<Int> = trackDao.observeTrackCount()
  val settings: Flow<PlayerSettings> = preferences.settingsFlow

  suspend fun verifyLibraryIntegrity(): Int =
    withContext(Dispatchers.IO) {
      fileManager.clearStagingLeftovers()
      val tracks = trackDao.getAllTracksOnce()
      tracks.count { fileManager.fileExists(it.filePath) }
    }

  fun getAvailableDeviceBytes(): Long = fileManager.getAvailableStorageBytes()

  suspend fun importIndividualFiles(
    uris: List<Uri>,
    isVideoImport: Boolean = false,
    onProgress: (ImportProgressState) -> Unit,
  ): ImportProgressState =
    zipBackupManager.importIndividualUris(uris, isVideoImport = isVideoImport, onProgress = onProgress)

  suspend fun importZipArchive(
    uri: Uri,
    isBackupRestore: Boolean = false,
    onProgress: (ImportProgressState) -> Unit,
  ): ImportProgressState =
    zipBackupManager.importFromZipUri(uri, isBackupRestore = isBackupRestore, onProgress = onProgress)

  suspend fun exportBackup(
    outputUri: Uri,
    onProgress: (ImportProgressState) -> Unit,
  ): ImportProgressState = zipBackupManager.exportBackupZip(outputUri, onProgress)

  suspend fun toggleFavorite(track: TrackEntity) {
    trackDao.updateFavorite(track.id, !track.isFavorite)
  }

  suspend fun markTrackPlayed(trackId: String) {
    trackDao.updateLastPlayed(trackId, System.currentTimeMillis())
  }

  /**
   * Deletes a track/video permanently from both Room database and internal disk storage.
   * Should ONLY be invoked after explicit user confirmation.
   */
  suspend fun deleteTrackConfirmed(track: TrackEntity) =
    withContext(Dispatchers.IO) {
      val remainingWithSameArt =
        trackDao
          .getAllTracksOnce()
          .count { it.id != track.id && it.coverArtPath == track.coverArtPath }
      trackDao.deleteTrackById(track.id)
      fileManager.deleteTrackFiles(track, isArtShared = remainingWithSameArt > 0)
    }

  suspend fun updateMaxTrackLimit(newLimit: Int) {
    preferences.setMaxTrackLimit(newLimit)
  }

  suspend fun saveVolume(volume: Float) {
    preferences.setVolume(volume)
  }

  suspend fun saveShuffleEnabled(enabled: Boolean) {
    preferences.setShuffleEnabled(enabled)
  }

  suspend fun saveRepeatMode(mode: RepeatMode) {
    preferences.setRepeatMode(mode)
  }

  suspend fun saveGameModeEnabled(enabled: Boolean) {
    preferences.setGameModeEnabled(enabled)
  }

  suspend fun saveGameMixVolume(volume: Float) {
    preferences.setGameMixVolume(volume)
  }

  suspend fun saveKeepPlayingDuringGameFocus(enabled: Boolean) {
    preferences.setKeepPlayingDuringGameFocus(enabled)
  }
}

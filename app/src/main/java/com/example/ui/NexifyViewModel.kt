package com.example.ui

import android.app.Application
import android.net.Uri
import android.view.SurfaceHolder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.TrackEntity
import com.example.data.preferences.PlayerSettings
import com.example.data.preferences.RepeatMode
import com.example.data.repository.MusicRepository
import com.example.data.storage.ImportProgressState
import com.example.games.DeviceGamesSnapshot
import com.example.games.InstalledGamesManager
import com.example.player.NexifyAudioEngine
import com.example.player.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LibraryTab {
  ALL,
  VIDEOS,
  RECENT,
  FAVORITES,
}

enum class BannerSeverity {
  INFO,
  SUCCESS,
  WARNING,
  ERROR,
}

data class StatusBanner(
  val title: String,
  val message: String,
  val severity: BannerSeverity,
)

data class NexifyUiState(
  val allTracks: List<TrackEntity> = emptyList(),
  val videoTracks: List<TrackEntity> = emptyList(),
  val recentTracks: List<TrackEntity> = emptyList(),
  val favoriteTracks: List<TrackEntity> = emptyList(),
  val visibleTracks: List<TrackEntity> = emptyList(),
  val selectedTab: LibraryTab = LibraryTab.ALL,
  val searchQuery: String = "",
  val totalStorageBytes: Long = 0L,
  val availableDeviceBytes: Long = 0L,
  val maxTrackLimit: Int = PlayerSettings.DEFAULT_INITIAL_TRACK_LIMIT,
  val playerState: PlayerUiState = PlayerUiState(),
  val importProgress: ImportProgressState = ImportProgressState(),
  val pendingDeleteTrack: TrackEntity? = null,
  val statusBanner: StatusBanner? = null,
  val isLibraryReady: Boolean = false,
  val gamesSnapshot: DeviceGamesSnapshot =
    DeviceGamesSnapshot(emptyList(), emptyList(), emptyList()),
  val gameSearchQuery: String = "",
  val isLoadingGames: Boolean = false,
) {
  val totalTracksCount: Int
    get() = allTracks.size

  val isAtCapacity: Boolean
    get() =
      maxTrackLimit != PlayerSettings.UNLIMITED_TRACKS && totalTracksCount >= maxTrackLimit
}

class NexifyViewModel(
  application: Application,
  private val repository: MusicRepository,
  private val audioEngine: NexifyAudioEngine,
  private val gamesManager: InstalledGamesManager,
) : AndroidViewModel(application) {

  private val selectedTabFlow = MutableStateFlow(LibraryTab.ALL)
  private val searchQueryFlow = MutableStateFlow("")
  private val importProgressFlow = MutableStateFlow(ImportProgressState())
  private val pendingDeleteFlow = MutableStateFlow<TrackEntity?>(null)
  private val statusBannerFlow = MutableStateFlow<StatusBanner?>(null)
  private val libraryReadyFlow = MutableStateFlow(false)
  private val availableBytesFlow = MutableStateFlow(repository.getAvailableDeviceBytes())
  private val gamesSnapshotFlow =
    MutableStateFlow(DeviceGamesSnapshot(emptyList(), emptyList(), emptyList()))
  private val gameSearchQueryFlow = MutableStateFlow("")
  private val isLoadingGamesFlow = MutableStateFlow(false)

  private val libraryMediaFlow =
    combine(
      repository.allTracks,
      repository.videoTracks,
      repository.recentTracks,
      repository.favoriteTracks,
    ) { all, videos, recent, favs ->
      LibraryMediaTuple(all, videos, recent, favs)
    }

  private val libraryDataFlow =
    combine(
      libraryMediaFlow,
      repository.totalStorageBytes,
      repository.settings,
    ) { media, totalBytes, settings ->
      LibrarySnapshot(
        all = media.all,
        videos = media.videos,
        recent = media.recent,
        favorites = media.favorites,
        totalBytes = totalBytes,
        settings = settings,
      )
    }

  private val uiControlFlow =
    combine(
      selectedTabFlow,
      searchQueryFlow,
      importProgressFlow,
      pendingDeleteFlow,
      statusBannerFlow,
    ) { tab, query, progress, pendingDelete, banner ->
      UiControlSnapshot(tab, query, progress, pendingDelete, banner)
    }

  private val gameControlFlow =
    combine(gamesSnapshotFlow, gameSearchQueryFlow, isLoadingGamesFlow) {
      snapshot,
      gameQuery,
      loading ->
      GameControlSnapshot(snapshot, gameQuery, loading)
    }

  val uiState: StateFlow<NexifyUiState> =
    combine(
        libraryDataFlow,
        uiControlFlow,
        audioEngine.state,
        libraryReadyFlow,
        availableBytesFlow,
        gameControlFlow,
      ) { values ->
        val lib = values[0] as LibrarySnapshot
        val ctrl = values[1] as UiControlSnapshot
        val player = values[2] as PlayerUiState
        val ready = values[3] as Boolean
        val availBytes = values[4] as Long
        val gameCtrl = values[5] as GameControlSnapshot

        val baseList =
          when (ctrl.tab) {
            LibraryTab.ALL -> lib.all
            LibraryTab.VIDEOS -> lib.videos
            LibraryTab.RECENT -> lib.recent
            LibraryTab.FAVORITES -> lib.favorites
          }
        val query = ctrl.query.trim()
        val filtered =
          if (query.isEmpty()) baseList
          else {
            baseList.filter { track ->
              track.title.contains(query, ignoreCase = true) ||
                track.artist.contains(query, ignoreCase = true) ||
                track.originalFileName.contains(query, ignoreCase = true) ||
                track.album.contains(query, ignoreCase = true)
            }
          }

        NexifyUiState(
          allTracks = lib.all,
          videoTracks = lib.videos,
          recentTracks = lib.recent,
          favoriteTracks = lib.favorites,
          visibleTracks = filtered,
          selectedTab = ctrl.tab,
          searchQuery = ctrl.query,
          totalStorageBytes = lib.totalBytes,
          availableDeviceBytes = availBytes,
          maxTrackLimit = lib.settings.maxTrackLimit,
          playerState = player,
          importProgress = ctrl.progress,
          pendingDeleteTrack = ctrl.pendingDelete,
          statusBanner = ctrl.banner,
          isLibraryReady = ready,
          gamesSnapshot = gameCtrl.snapshot,
          gameSearchQuery = gameCtrl.query,
          isLoadingGames = gameCtrl.loading,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = NexifyUiState(),
      )

  init {
    viewModelScope.launch {
      repository.verifyLibraryIntegrity()
      availableBytesFlow.value = repository.getAvailableDeviceBytes()
      libraryReadyFlow.value = true
    }

    refreshInstalledGames()

    viewModelScope.launch {
      repository.allTracks.collect { tracks -> audioEngine.syncLibraryQueue(tracks) }
    }

    viewModelScope.launch {
      repository.settings.collect { settings ->
        audioEngine.applySavedSettings(
          volume = settings.volume,
          shuffleEnabled = settings.shuffleEnabled,
          repeatMode = settings.repeatMode,
          gameModeEnabled = settings.gameModeEnabled,
          gameMixVolume = settings.gameMixVolume,
          keepPlayingDuringGameFocus = settings.keepPlayingDuringGameFocus,
        )
      }
    }
  }

  fun attachVideoSurface(holder: SurfaceHolder?) {
    audioEngine.attachVideoSurface(holder)
  }

  fun refreshInstalledGames() {
    viewModelScope.launch {
      isLoadingGamesFlow.value = true
      val snapshot = withContext(Dispatchers.IO) { gamesManager.loadInstalledGames() }
      gamesSnapshotFlow.value = snapshot
      isLoadingGamesFlow.value = false
    }
  }

  fun updateGameSearchQuery(query: String) {
    gameSearchQueryFlow.value = query
  }

  fun setGameModeEnabled(enabled: Boolean) {
    audioEngine.setGameModeEnabled(enabled)
    viewModelScope.launch { repository.saveGameModeEnabled(enabled) }
  }

  fun setGameMixVolume(volume: Float) {
    audioEngine.setGameMixVolume(volume)
    viewModelScope.launch { repository.saveGameMixVolume(volume) }
  }

  fun setKeepPlayingDuringGameFocus(enabled: Boolean) {
    audioEngine.setKeepPlayingDuringGameFocus(enabled)
    viewModelScope.launch { repository.saveKeepPlayingDuringGameFocus(enabled) }
  }

  fun launchGameWithMusic(packageName: String, displayName: String) {
    if (!audioEngine.state.value.gameModeEnabled) {
      setGameModeEnabled(true)
    }
    if (uiState.value.allTracks.isNotEmpty()) {
      audioEngine.ensurePlayingForGameMode()
    }
    val launched = gamesManager.launchApp(packageName)
    if (!launched) {
      statusBannerFlow.value =
        StatusBanner(
          title = "No se pudo abrir $displayName",
          message = "Verifica que la aplicación esté instalada y habilitada en tu dispositivo.",
          severity = BannerSeverity.WARNING,
        )
    }
  }

  fun openGameInStore(packageName: String, title: String) {
    val opened = gamesManager.openPlayStoreListing(packageName)
    if (!opened) {
      statusBannerFlow.value =
        StatusBanner(
          title = "Tienda no disponible",
          message = "No se pudo abrir Play Store para $title en este dispositivo.",
          severity = BannerSeverity.WARNING,
        )
    }
  }

  fun selectTab(tab: LibraryTab) {
    selectedTabFlow.value = tab
  }

  fun updateSearchQuery(query: String) {
    searchQueryFlow.value = query
  }

  fun importIndividualSongs(uris: List<Uri>) {
    if (uris.isEmpty() || importProgressFlow.value.isActive) return
    viewModelScope.launch {
      val result =
        repository.importIndividualFiles(uris, isVideoImport = false) { progress ->
          importProgressFlow.value = progress
        }
      availableBytesFlow.value = repository.getAvailableDeviceBytes()
      emitImportResultBanner(result, isRestore = false, isVideo = false)
    }
  }

  fun importVideos(uris: List<Uri>) {
    if (uris.isEmpty() || importProgressFlow.value.isActive) return
    viewModelScope.launch {
      val result =
        repository.importIndividualFiles(uris, isVideoImport = true) { progress ->
          importProgressFlow.value = progress
        }
      availableBytesFlow.value = repository.getAvailableDeviceBytes()
      emitImportResultBanner(result, isRestore = false, isVideo = true)
    }
  }

  fun importZipArchive(uri: Uri) {
    if (importProgressFlow.value.isActive) return
    viewModelScope.launch {
      val result =
        repository.importZipArchive(uri, isBackupRestore = false) { progress ->
          importProgressFlow.value = progress
        }
      availableBytesFlow.value = repository.getAvailableDeviceBytes()
      emitImportResultBanner(result, isRestore = false, isVideo = false)
    }
  }

  fun exportBackupZip(outputUri: Uri) {
    if (importProgressFlow.value.isActive) return
    viewModelScope.launch {
      val result =
        repository.exportBackup(outputUri) { progress ->
          importProgressFlow.value = progress
        }
      if (result.storageFullMessage != null) {
        statusBannerFlow.value =
          StatusBanner(
            title = "Error al exportar",
            message = result.storageFullMessage,
            severity = BannerSeverity.ERROR,
          )
      } else if (result.importedCount > 0) {
        statusBannerFlow.value =
          StatusBanner(
            title = "Copia de seguridad guardada",
            message =
              "Se exportaron ${result.importedCount} archivos completos en formato ZIP.",
            severity = BannerSeverity.SUCCESS,
          )
      } else {
        statusBannerFlow.value =
          StatusBanner(
            title = "Biblioteca vacía",
            message = "Importa al menos una canción o video antes de crear una copia de seguridad.",
            severity = BannerSeverity.WARNING,
          )
      }
    }
  }

  fun restoreBackupZip(uri: Uri) {
    if (importProgressFlow.value.isActive) return
    viewModelScope.launch {
      val result =
        repository.importZipArchive(uri, isBackupRestore = true) { progress ->
          importProgressFlow.value = progress
        }
      availableBytesFlow.value = repository.getAvailableDeviceBytes()
      emitImportResultBanner(result, isRestore = true, isVideo = false)
    }
  }

  fun updateMaxTrackLimit(newLimit: Int) {
    viewModelScope.launch {
      repository.updateMaxTrackLimit(newLimit)
      val label =
        if (newLimit == PlayerSettings.UNLIMITED_TRACKS) "Ilimitada"
        else "$newLimit archivos"
      statusBannerFlow.value =
        StatusBanner(
          title = "Capacidad actualizada",
          message = "Límite de biblioteca ajustado a: $label.",
          severity = BannerSeverity.INFO,
        )
    }
  }

  fun playTrack(track: TrackEntity) {
    val currentVisible = uiState.value.visibleTracks
    val queue = if (currentVisible.any { it.id == track.id }) currentVisible else uiState.value.allTracks
    audioEngine.playTrack(track, queue)
  }

  fun togglePlayPause() {
    audioEngine.togglePlayPause()
  }

  fun playNext() {
    audioEngine.playNext(fromUserAction = true)
  }

  fun playPrevious() {
    audioEngine.playPrevious()
  }

  fun seekTo(positionMs: Long) {
    audioEngine.seekTo(positionMs)
  }

  fun setVolume(volume: Float) {
    audioEngine.setVolume(volume)
    viewModelScope.launch { repository.saveVolume(volume) }
  }

  fun toggleShuffle() {
    val next = !audioEngine.state.value.shuffleEnabled
    audioEngine.setShuffleEnabled(next)
    viewModelScope.launch { repository.saveShuffleEnabled(next) }
  }

  fun cycleRepeatMode() {
    val next =
      when (audioEngine.state.value.repeatMode) {
        RepeatMode.OFF -> RepeatMode.ALL
        RepeatMode.ALL -> RepeatMode.ONE
        RepeatMode.ONE -> RepeatMode.OFF
      }
    audioEngine.setRepeatMode(next)
    viewModelScope.launch { repository.saveRepeatMode(next) }
  }

  fun toggleFavorite(track: TrackEntity) {
    viewModelScope.launch { repository.toggleFavorite(track) }
  }

  fun requestDeleteTrack(track: TrackEntity) {
    pendingDeleteFlow.value = track
  }

  fun cancelDeleteTrack() {
    pendingDeleteFlow.value = null
  }

  fun confirmDeleteTrack() {
    val target = pendingDeleteFlow.value ?: return
    pendingDeleteFlow.value = null
    audioEngine.onTrackDeleted(target.id)
    viewModelScope.launch {
      repository.deleteTrackConfirmed(target)
      availableBytesFlow.value = repository.getAvailableDeviceBytes()
      statusBannerFlow.value =
        StatusBanner(
          title = if (target.isVideo) "Video eliminado" else "Canción eliminada",
          message = "'${target.title}' se eliminó permanentemente del dispositivo.",
          severity = BannerSeverity.INFO,
        )
    }
  }

  fun dismissStatusBanner() {
    statusBannerFlow.value = null
  }

  private fun emitImportResultBanner(
    result: ImportProgressState,
    isRestore: Boolean,
    isVideo: Boolean,
  ) {
    val noun = if (isVideo) "video(s)" else "archivo(s)"
    when {
      result.storageFullMessage != null -> {
        statusBannerFlow.value =
          StatusBanner(
            title = "Almacenamiento lleno",
            message = result.storageFullMessage,
            severity = BannerSeverity.ERROR,
          )
      }
      result.limitReached -> {
        val currentLimit = uiState.value.maxTrackLimit
        statusBannerFlow.value =
          StatusBanner(
            title = "Límite inicial de $currentLimit archivos alcanzado",
            message =
              "Se guardaron ${result.importedCount} nuevos $noun (${result.duplicateCount} duplicados omitidos). Amplía la capacidad abajo para guardar más.",
            severity = BannerSeverity.WARNING,
          )
      }
      result.importedCount > 0 -> {
        val dupPart =
          if (result.duplicateCount > 0)
            " • ${result.duplicateCount} duplicado(s) omitido(s)"
          else ""
        val unsupportedPart =
          if (result.unsupportedCount > 0)
            " • ${result.unsupportedCount} no compatible(s)"
          else ""
        statusBannerFlow.value =
          StatusBanner(
            title =
              when {
                isRestore -> "Copia restaurada"
                isVideo -> "Videos guardados permanentemente"
                else -> "Archivos guardados permanentemente"
              },
            message =
              "${result.importedCount} $noun guardado(s) en almacenamiento interno$dupPart$unsupportedPart.",
            severity = BannerSeverity.SUCCESS,
          )
      }
      result.duplicateCount > 0 -> {
        statusBannerFlow.value =
          StatusBanner(
            title = "Sin duplicados",
            message =
              "Se omitieron ${result.duplicateCount} $noun porque ya existían en tu biblioteca.",
            severity = BannerSeverity.INFO,
          )
      }
      else -> {
        statusBannerFlow.value =
          StatusBanner(
            title = "Sin archivos compatibles",
            message =
              if (isVideo) "Selecciona videos MP4, MKV, WEBM, MOV o 3GP."
              else "Selecciona archivos MP3, WAV, OGG, M4A, AAC, MP4 o un ZIP.",
            severity = BannerSeverity.WARNING,
          )
      }
    }
  }

  private data class LibraryMediaTuple(
    val all: List<TrackEntity>,
    val videos: List<TrackEntity>,
    val recent: List<TrackEntity>,
    val favorites: List<TrackEntity>,
  )

  private data class LibrarySnapshot(
    val all: List<TrackEntity>,
    val videos: List<TrackEntity>,
    val recent: List<TrackEntity>,
    val favorites: List<TrackEntity>,
    val totalBytes: Long,
    val settings: PlayerSettings,
  )

  private data class UiControlSnapshot(
    val tab: LibraryTab,
    val query: String,
    val progress: ImportProgressState,
    val pendingDelete: TrackEntity?,
    val banner: StatusBanner?,
  )

  private data class GameControlSnapshot(
    val snapshot: DeviceGamesSnapshot,
    val query: String,
    val loading: Boolean,
  )

  class Factory(
    private val application: Application,
    private val repository: MusicRepository,
    private val audioEngine: NexifyAudioEngine,
    private val gamesManager: InstalledGamesManager,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return NexifyViewModel(application, repository, audioEngine, gamesManager) as T
    }
  }
}

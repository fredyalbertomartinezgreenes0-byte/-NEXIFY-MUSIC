package com.example.player

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.PowerManager
import android.view.SurfaceHolder
import com.example.data.local.TrackEntity
import com.example.data.preferences.RepeatMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
  val currentTrack: TrackEntity? = null,
  val queue: List<TrackEntity> = emptyList(),
  val isPlaying: Boolean = false,
  val currentPositionMs: Long = 0L,
  val durationMs: Long = 0L,
  val volume: Float = 0.85f,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.ALL,
  val gameModeEnabled: Boolean = false,
  val gameMixVolume: Float = 0.55f,
  val keepPlayingDuringGameFocus: Boolean = true,
  val videoWidth: Int = 0,
  val videoHeight: Int = 0,
  val errorMessage: String? = null,
) {
  val effectivePlaybackVolume: Float
    get() = if (gameModeEnabled) gameMixVolume.coerceIn(0.05f, 1f) else volume.coerceIn(0f, 1f)
}

class NexifyAudioEngine(
  private val context: Context,
  private val onTrackStarted: (TrackEntity) -> Unit,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  private val _state = MutableStateFlow(PlayerUiState())
  val state: StateFlow<PlayerUiState> = _state.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null
  private var focusRequest: AudioFocusRequest? = null
  private var videoSurfaceHolder: SurfaceHolder? = null

  private val audioFocusListener =
    AudioManager.OnAudioFocusChangeListener { change ->
      val current = _state.value
      val ignoreLossInGameMode = current.gameModeEnabled && current.keepPlayingDuringGameFocus
      when (change) {
        AudioManager.AUDIOFOCUS_LOSS,
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          if (!ignoreLossInGameMode) {
            pause()
          }
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          if (!ignoreLossInGameMode) {
            val duck = (current.effectivePlaybackVolume * 0.35f).coerceIn(0f, 1f)
            runCatching { mediaPlayer?.setVolume(duck, duck) }
          }
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          val v = current.effectivePlaybackVolume
          runCatching { mediaPlayer?.setVolume(v, v) }
        }
      }
    }

  fun attachVideoSurface(holder: SurfaceHolder?) {
    videoSurfaceHolder = holder
    val mp = mediaPlayer ?: return
    if (_state.value.currentTrack?.isVideo != true) return
    runCatching {
      if (holder != null && holder.surface?.isValid == true) {
        mp.setDisplay(holder)
      } else {
        mp.setDisplay(null)
      }
    }
  }

  fun syncLibraryQueue(tracks: List<TrackEntity>) {
    _state.update { current ->
      val currentId = current.currentTrack?.id
      val updatedCurrent =
        if (currentId != null) tracks.find { it.id == currentId } ?: current.currentTrack else null
      val updatedQueue =
        if (current.queue.isEmpty()) tracks
        else {
          val trackMap = tracks.associateBy { it.id }
          val preserved = current.queue.mapNotNull { trackMap[it.id] }
          val newOnes = tracks.filter { t -> preserved.none { it.id == t.id } }
          preserved + newOnes
        }
      current.copy(currentTrack = updatedCurrent, queue = updatedQueue)
    }
  }

  fun applySavedSettings(
    volume: Float,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    gameModeEnabled: Boolean,
    gameMixVolume: Float,
    keepPlayingDuringGameFocus: Boolean,
  ) {
    _state.update {
      it.copy(
        volume = volume,
        shuffleEnabled = shuffleEnabled,
        repeatMode = repeatMode,
        gameModeEnabled = gameModeEnabled,
        gameMixVolume = gameMixVolume,
        keepPlayingDuringGameFocus = keepPlayingDuringGameFocus,
      )
    }
    applyEffectiveVolume()
  }

  fun playTrack(track: TrackEntity, queue: List<TrackEntity>) {
    val file = File(track.filePath)
    if (!file.exists()) {
      _state.update {
        it.copy(errorMessage = "El archivo '${track.originalFileName}' no se encontró.")
      }
      return
    }

    releasePlayer()
    if (queue.isNotEmpty()) {
      _state.update { it.copy(queue = queue) }
    }

    try {
      requestAudioFocus()
      val mp =
        MediaPlayer().apply {
          setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
          setAudioAttributes(
            AudioAttributes.Builder()
              .setContentType(
                if (track.isVideo) AudioAttributes.CONTENT_TYPE_MOVIE
                else AudioAttributes.CONTENT_TYPE_MUSIC
              )
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .build()
          )
          setDataSource(file.absolutePath)
          if (track.isVideo) {
            val holder = videoSurfaceHolder
            if (holder != null && holder.surface?.isValid == true) {
              setDisplay(holder)
            }
            setOnVideoSizeChangedListener { _, w, h ->
              _state.update { it.copy(videoWidth = w, videoHeight = h) }
            }
          }
          prepare()
          val vol = _state.value.effectivePlaybackVolume
          setVolume(vol, vol)
          setOnCompletionListener { handleTrackCompleted() }
          setOnErrorListener { _, what, extra ->
            _state.update {
              it.copy(
                isPlaying = false,
                errorMessage = "Error de reproducción ($what/$extra) en ${track.title}",
              )
            }
            NexifyPlaybackService.syncNotification(context)
            true
          }
          start()
        }
      mediaPlayer = mp
      val realDuration = mp.duration.toLong().takeIf { it > 0L } ?: track.durationMs
      val initialW = if (track.isVideo) runCatching { mp.videoWidth }.getOrDefault(0) else 0
      val initialH = if (track.isVideo) runCatching { mp.videoHeight }.getOrDefault(0) else 0
      _state.update {
        it.copy(
          currentTrack = track,
          isPlaying = true,
          currentPositionMs = 0L,
          durationMs = realDuration,
          videoWidth = initialW,
          videoHeight = initialH,
          errorMessage = null,
        )
      }
      startProgressTicker()
      NexifyPlaybackService.startOrUpdate(context)
      onTrackStarted(track)
    } catch (e: Exception) {
      releasePlayer()
      _state.update {
        it.copy(
          isPlaying = false,
          errorMessage =
            "No se pudo reproducir '${track.title}': ${e.localizedMessage ?: "formato incompatible"}",
        )
      }
    }
  }

  fun ensurePlayingForGameMode() {
    val currentState = _state.value
    if (currentState.isPlaying) {
      NexifyPlaybackService.startOrUpdate(context)
      return
    }
    if (currentState.currentTrack != null && mediaPlayer != null) {
      togglePlayPause()
      return
    }
    val candidate = currentState.currentTrack ?: currentState.queue.firstOrNull()
    if (candidate != null) {
      playTrack(candidate, currentState.queue)
    }
  }

  fun togglePlayPause() {
    val mp = mediaPlayer
    val current = _state.value.currentTrack
    if (mp == null) {
      val fallback = current ?: _state.value.queue.firstOrNull()
      if (fallback != null) {
        playTrack(fallback, _state.value.queue)
      }
      return
    }
    if (_state.value.isPlaying) {
      pause()
    } else {
      requestAudioFocus()
      runCatching {
        if (current?.isVideo == true) {
          val holder = videoSurfaceHolder
          if (holder != null && holder.surface?.isValid == true) {
            mp.setDisplay(holder)
          }
        }
        mp.start()
        _state.update { it.copy(isPlaying = true, errorMessage = null) }
        startProgressTicker()
        NexifyPlaybackService.startOrUpdate(context)
      }
    }
  }

  fun pause() {
    runCatching {
      if (mediaPlayer?.isPlaying == true) {
        mediaPlayer?.pause()
      }
    }
    progressJob?.cancel()
    _state.update { it.copy(isPlaying = false) }
    NexifyPlaybackService.syncNotification(context)
  }

  fun stopPlaybackAndService() {
    releasePlayer()
    _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
    NexifyPlaybackService.stopService(context)
  }

  fun seekTo(positionMs: Long) {
    val mp = mediaPlayer ?: return
    val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
    runCatching {
      mp.seekTo(clamped.toInt())
      _state.update { it.copy(currentPositionMs = clamped) }
    }
  }

  fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    _state.update { it.copy(volume = clamped) }
    applyEffectiveVolume()
  }

  fun setGameModeEnabled(enabled: Boolean) {
    _state.update { it.copy(gameModeEnabled = enabled) }
    applyEffectiveVolume()
    if (_state.value.currentTrack != null) {
      NexifyPlaybackService.syncNotification(context)
    }
  }

  fun setGameMixVolume(volume: Float) {
    val clamped = volume.coerceIn(0.05f, 1f)
    _state.update { it.copy(gameMixVolume = clamped) }
    applyEffectiveVolume()
  }

  fun setKeepPlayingDuringGameFocus(enabled: Boolean) {
    _state.update { it.copy(keepPlayingDuringGameFocus = enabled) }
  }

  fun setShuffleEnabled(enabled: Boolean) {
    _state.update { it.copy(shuffleEnabled = enabled) }
  }

  fun setRepeatMode(mode: RepeatMode) {
    _state.update { it.copy(repeatMode = mode) }
  }

  fun playNext(fromUserAction: Boolean = true) {
    val currentState = _state.value
    val queue = currentState.queue
    if (queue.isEmpty()) return

    val currentTrack = currentState.currentTrack
    if (currentState.repeatMode == RepeatMode.ONE && !fromUserAction && currentTrack != null) {
      playTrack(currentTrack, queue)
      return
    }

    val nextTrack =
      if (currentState.shuffleEnabled && queue.size > 1) {
        val candidates = queue.filter { it.id != currentTrack?.id }
        candidates.random()
      } else {
        val idx = queue.indexOfFirst { it.id == currentTrack?.id }
        if (idx < 0) {
          queue.first()
        } else if (idx + 1 < queue.size) {
          queue[idx + 1]
        } else if (currentState.repeatMode == RepeatMode.ALL || fromUserAction) {
          queue.first()
        } else {
          null
        }
      }

    if (nextTrack != null) {
      playTrack(nextTrack, queue)
    } else {
      pause()
      seekTo(0L)
    }
  }

  fun playPrevious() {
    val currentState = _state.value
    val queue = currentState.queue
    if (queue.isEmpty()) return

    if (currentState.currentPositionMs > 3000L && mediaPlayer != null) {
      seekTo(0L)
      return
    }

    val currentTrack = currentState.currentTrack
    val prevTrack =
      if (currentState.shuffleEnabled && queue.size > 1) {
        queue.filter { it.id != currentTrack?.id }.random()
      } else {
        val idx = queue.indexOfFirst { it.id == currentTrack?.id }
        if (idx <= 0) queue.last() else queue[idx - 1]
      }
    playTrack(prevTrack, queue)
  }

  fun onTrackDeleted(trackId: String) {
    val wasCurrent = _state.value.currentTrack?.id == trackId
    if (wasCurrent) {
      releasePlayer()
      NexifyPlaybackService.stopService(context)
    }
    _state.update { state ->
      val newQueue = state.queue.filterNot { it.id == trackId }
      state.copy(
        queue = newQueue,
        currentTrack = if (wasCurrent) null else state.currentTrack,
        isPlaying = if (wasCurrent) false else state.isPlaying,
        currentPositionMs = if (wasCurrent) 0L else state.currentPositionMs,
        durationMs = if (wasCurrent) 0L else state.durationMs,
        videoWidth = if (wasCurrent) 0 else state.videoWidth,
        videoHeight = if (wasCurrent) 0 else state.videoHeight,
      )
    }
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  private fun applyEffectiveVolume() {
    val v = _state.value.effectivePlaybackVolume
    runCatching { mediaPlayer?.setVolume(v, v) }
  }

  private fun handleTrackCompleted() {
    playNext(fromUserAction = false)
  }

  private fun startProgressTicker() {
    progressJob?.cancel()
    progressJob =
      scope.launch {
        while (isActive) {
          val mp = mediaPlayer
          if (mp != null && _state.value.isPlaying) {
            val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
            val dur = runCatching { mp.duration.toLong() }.getOrDefault(_state.value.durationMs)
            _state.update {
              it.copy(
                currentPositionMs = pos.coerceAtLeast(0L),
                durationMs = dur.coerceAtLeast(it.durationMs),
              )
            }
          }
          delay(250L)
        }
      }
  }

  private fun requestAudioFocus() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req =
        focusRequest
          ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            )
            .setOnAudioFocusChangeListener(audioFocusListener)
            .build()
            .also { focusRequest = it }
      audioManager.requestAudioFocus(req)
    } else {
      @Suppress("DEPRECATION")
      audioManager.requestAudioFocus(
        audioFocusListener,
        AudioManager.STREAM_MUSIC,
        AudioManager.AUDIOFOCUS_GAIN,
      )
    }
  }

  private fun releasePlayer() {
    progressJob?.cancel()
    runCatching {
      mediaPlayer?.apply {
        setDisplay(null)
        if (isPlaying) stop()
        reset()
        release()
      }
    }
    mediaPlayer = null
  }

  fun destroy() {
    releasePlayer()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    }
    scope.cancel()
  }
}

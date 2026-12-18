package com.example.ui.screens

import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.TrackEntity
import com.example.data.preferences.RepeatMode
import com.example.player.PlayerUiState
import com.example.ui.LibraryTab
import com.example.ui.NexifyUiState
import com.example.ui.components.DeleteConfirmationDialog
import com.example.ui.components.NeonAlbumArt
import com.example.ui.components.NeonEqualizerBars
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.StatusBannerCard
import com.example.ui.components.formatBytes
import com.example.ui.components.formatDuration
import com.example.ui.components.formatImportDate
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonError
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NexifyBlack
import com.example.ui.theme.NexifyObsidian
import com.example.ui.theme.NexifySurface
import com.example.ui.theme.NexifySurfaceBorder
import com.example.ui.theme.NexifySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * VER MÚSICA screen:
 * Displays the futuristic Music & MP4 Video Player and Saved Library
 * (Todas / Videos / Recientes / Favoritos) with search, playlist queue, volume,
 * shuffle, repeat, fullscreen video dialog, and confirmed-only deletion.
 * Intentionally contains ZERO upload/import file buttons as requested.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerLibraryScreen(
  uiState: NexifyUiState,
  onBack: () -> Unit,
  onSelectTab: (LibraryTab) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onPlayTrack: (TrackEntity) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPlayNext: () -> Unit,
  onPlayPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleFavorite: (TrackEntity) -> Unit,
  onRequestDeleteTrack: (TrackEntity) -> Unit,
  onConfirmDeleteTrack: () -> Unit,
  onCancelDeleteTrack: () -> Unit,
  onAttachVideoSurface: (SurfaceHolder?) -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var showQueueSheet by remember { mutableStateOf(false) }
  var isFullscreenVideo by remember { mutableStateOf(false) }

  DeleteConfirmationDialog(
    track = uiState.pendingDeleteTrack,
    onConfirm = onConfirmDeleteTrack,
    onDismiss = onCancelDeleteTrack,
  )

  if (showQueueSheet) {
    ModalBottomSheet(
      onDismissRequest = { showQueueSheet = false },
      containerColor = NexifySurfaceElevated,
      contentColor = TextPrimary,
    ) {
      PlaylistQueueContent(
        queue = uiState.playerState.queue,
        currentTrackId = uiState.playerState.currentTrack?.id,
        isPlaying = uiState.playerState.isPlaying,
        onSelectTrack = { track ->
          onPlayTrack(track)
          showQueueSheet = false
        },
      )
    }
  }

  if (isFullscreenVideo && uiState.playerState.currentTrack?.isVideo == true) {
    FullscreenVideoDialog(
      playerState = uiState.playerState,
      onDismiss = { isFullscreenVideo = false },
      onTogglePlayPause = onTogglePlayPause,
      onPlayNext = onPlayNext,
      onPlayPrevious = onPlayPrevious,
      onSeekTo = onSeekTo,
      onAttachVideoSurface = onAttachVideoSurface,
    )
  }

  Column(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
    // Top Navigation Bar (NO upload button!)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("player_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.nav_back),
            tint = NeonCyan,
          )
        }
        Spacer(Modifier.width(6.dp))
        Column {
          Text(
            text = stringResource(R.string.menu_library_title),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "${uiState.totalTracksCount} archivos • ${formatBytes(uiState.totalStorageBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
          )
        }
      }

      IconButton(
        onClick = { showQueueSheet = true },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_queue_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.QueueMusic,
          contentDescription = "Lista de reproducción",
          tint = NeonPurple,
          modifier = Modifier.size(26.dp),
        )
      }
    }

    Spacer(Modifier.height(8.dp))
    StatusBannerCard(banner = uiState.statusBanner, onDismiss = onDismissBanner)
    if (uiState.statusBanner != null) {
      Spacer(Modifier.height(8.dp))
    }

    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
      val isWideScreen = maxWidth >= 820.dp
      if (isWideScreen) {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Column(
            modifier = Modifier.weight(0.44f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            FuturisticPlayerDeck(
              playerState = uiState.playerState,
              onTogglePlayPause = onTogglePlayPause,
              onPlayNext = onPlayNext,
              onPlayPrevious = onPlayPrevious,
              onSeekTo = onSeekTo,
              onVolumeChange = onVolumeChange,
              onToggleShuffle = onToggleShuffle,
              onCycleRepeat = onCycleRepeat,
              onOpenQueue = { showQueueSheet = true },
              onAttachVideoSurface = { holder ->
                if (!isFullscreenVideo) onAttachVideoSurface(holder)
              },
              onOpenFullscreen = { isFullscreenVideo = true },
              compact = false,
            )
          }
          Column(
            modifier = Modifier.weight(0.56f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            LibrarySearchAndTabs(
              searchQuery = uiState.searchQuery,
              selectedTab = uiState.selectedTab,
              allCount = uiState.allTracks.size,
              videosCount = uiState.videoTracks.size,
              recentCount = uiState.recentTracks.size,
              favoritesCount = uiState.favoriteTracks.size,
              onSearchQueryChange = onSearchQueryChange,
              onSelectTab = onSelectTab,
            )
            LibraryTrackList(
              tracks = uiState.visibleTracks,
              currentTrackId = uiState.playerState.currentTrack?.id,
              isPlaying = uiState.playerState.isPlaying,
              totalLibraryCount = uiState.totalTracksCount,
              onPlayTrack = onPlayTrack,
              onToggleFavorite = onToggleFavorite,
              onRequestDelete = onRequestDeleteTrack,
              modifier = Modifier.weight(1f),
            )
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FuturisticPlayerDeck(
            playerState = uiState.playerState,
            onTogglePlayPause = onTogglePlayPause,
            onPlayNext = onPlayNext,
            onPlayPrevious = onPlayPrevious,
            onSeekTo = onSeekTo,
            onVolumeChange = onVolumeChange,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onOpenQueue = { showQueueSheet = true },
            onAttachVideoSurface = { holder ->
              if (!isFullscreenVideo) onAttachVideoSurface(holder)
            },
            onOpenFullscreen = { isFullscreenVideo = true },
            compact = true,
          )
          LibrarySearchAndTabs(
            searchQuery = uiState.searchQuery,
            selectedTab = uiState.selectedTab,
            allCount = uiState.allTracks.size,
            videosCount = uiState.videoTracks.size,
            recentCount = uiState.recentTracks.size,
            favoritesCount = uiState.favoriteTracks.size,
            onSearchQueryChange = onSearchQueryChange,
            onSelectTab = onSelectTab,
          )
          LibraryTrackList(
            tracks = uiState.visibleTracks,
            currentTrackId = uiState.playerState.currentTrack?.id,
            isPlaying = uiState.playerState.isPlaying,
            totalLibraryCount = uiState.totalTracksCount,
            onPlayTrack = onPlayTrack,
            onToggleFavorite = onToggleFavorite,
            onRequestDelete = onRequestDeleteTrack,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun FuturisticPlayerDeck(
  playerState: PlayerUiState,
  onTogglePlayPause: () -> Unit,
  onPlayNext: () -> Unit,
  onPlayPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onOpenQueue: () -> Unit,
  onAttachVideoSurface: (SurfaceHolder?) -> Unit,
  onOpenFullscreen: () -> Unit,
  compact: Boolean,
) {
  val track = playerState.currentTrack
  val isVideo = track?.isVideo == true
  val duration = playerState.durationMs.coerceAtLeast(1L)
  val position = playerState.currentPositionMs.coerceIn(0L, duration)

  NeonGlassCard(
    modifier = Modifier.fillMaxWidth(),
    borderColors = listOf(NeonCyan.copy(alpha = 0.7f), NeonPurple.copy(alpha = 0.7f)),
    containerColor = NexifyObsidian.copy(alpha = 0.94f),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (isVideo) {
        VideoViewport(
          videoWidth = playerState.videoWidth,
          videoHeight = playerState.videoHeight,
          onAttachVideoSurface = onAttachVideoSurface,
          onOpenFullscreen = onOpenFullscreen,
          modifier =
            Modifier.fillMaxWidth()
              .height(if (compact) 168.dp else 220.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(NexifyBlack)
              .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = track.title,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Video ${track.extension.uppercase()} • ${track.originalFileName}",
              style = MaterialTheme.typography.labelSmall,
              color = NeonCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          NeonEqualizerBars(
            isPlaying = playerState.isPlaying,
            modifier = Modifier.width(24.dp).height(16.dp),
            barCount = 4,
          )
        }
      } else if (compact) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          NeonAlbumArt(
            coverArtPath = track?.coverArtPath,
            isPlaying = playerState.isPlaying,
            size = 64.dp,
            circular = true,
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = track?.title ?: "Listo para reproducir",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                track?.let { "${it.artist} • ${it.originalFileName}" }
                  ?: "Selecciona una canción o video MP4",
              style = MaterialTheme.typography.bodyMedium,
              color = NeonCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          NeonEqualizerBars(
            isPlaying = playerState.isPlaying,
            modifier = Modifier.width(26.dp).height(20.dp),
            barCount = 4,
          )
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          NeonAlbumArt(
            coverArtPath = track?.coverArtPath,
            isPlaying = playerState.isPlaying,
            size = 156.dp,
            circular = true,
          )
          Text(
            text = track?.title ?: "Listo para reproducir",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = track?.artist ?: "Selecciona una pista o video",
            style = MaterialTheme.typography.bodyMedium,
            color = NeonCyan,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          NeonEqualizerBars(
            isPlaying = playerState.isPlaying,
            modifier = Modifier.width(90.dp).height(22.dp),
            barCount = 7,
          )
        }
      }

      AnimatedVisibility(visible = playerState.errorMessage != null) {
        Text(
          text = playerState.errorMessage.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = NeonError,
        )
      }

      // Seek / Progress Bar
      Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
          value = if (track != null) position.toFloat() else 0f,
          onValueChange = { if (track != null) onSeekTo(it.toLong()) },
          valueRange = 0f..duration.toFloat(),
          enabled = track != null,
          colors =
            SliderDefaults.colors(
              thumbColor = NeonCyan,
              activeTrackColor = NeonCyan,
              inactiveTrackColor = NexifySurfaceBorder,
            ),
          modifier = Modifier.fillMaxWidth().testTag("player_seek_slider"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = formatDuration(if (track != null) position else 0L),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          Text(
            text = formatDuration(track?.durationMs ?: 0L),
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      }

      // Transport Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onToggleShuffle,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("shuffle_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Shuffle,
            contentDescription = "Reproducción aleatoria",
            tint = if (playerState.shuffleEnabled) NeonCyan else TextMuted,
          )
        }

        IconButton(
          onClick = onPlayPrevious,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("previous_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipPrevious,
            contentDescription = "Anterior",
            tint = TextPrimary,
            modifier = Modifier.size(34.dp),
          )
        }

        Box(
          modifier =
            Modifier.size(62.dp)
              .clip(CircleShape)
              .background(Brush.linearGradient(listOf(NeonCyan, NeonBlue, NeonPurple)))
              .clickable(onClick = onTogglePlayPause)
              .testTag("play_pause_button"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (playerState.isPlaying) "Pausar" else "Reproducir",
            tint = NexifyBlack,
            modifier = Modifier.size(34.dp),
          )
        }

        IconButton(
          onClick = onPlayNext,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("next_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.SkipNext,
            contentDescription = "Siguiente",
            tint = TextPrimary,
            modifier = Modifier.size(34.dp),
          )
        }

        IconButton(
          onClick = onCycleRepeat,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("repeat_button"),
        ) {
          val (icon, tint) =
            when (playerState.repeatMode) {
              RepeatMode.OFF -> Icons.Filled.Repeat to TextMuted
              RepeatMode.ALL -> Icons.Filled.Repeat to NeonPurple
              RepeatMode.ONE -> Icons.Filled.RepeatOne to NeonCyan
            }
          Icon(
            imageVector = icon,
            contentDescription = "Modo repetición: ${playerState.repeatMode.name}",
            tint = tint,
          )
        }
      }

      // Volume Control Row + Queue shortcut
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { onVolumeChange(if (playerState.volume > 0f) 0f else 0.85f) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("mute_button"),
        ) {
          Icon(
            imageVector =
              if (playerState.volume <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff
              else Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Control de volumen",
            tint = if (playerState.volume <= 0.01f) TextMuted else NeonCyan,
          )
        }
        Slider(
          value = playerState.volume,
          onValueChange = onVolumeChange,
          valueRange = 0f..1f,
          colors =
            SliderDefaults.colors(
              thumbColor = NeonPurple,
              activeTrackColor = NeonPurple,
              inactiveTrackColor = NexifySurfaceBorder,
            ),
          modifier = Modifier.weight(1f).testTag("volume_slider"),
        )
        Text(
          text = "${(playerState.volume * 100).toInt()}%",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
          modifier = Modifier.width(38.dp),
          textAlign = TextAlign.End,
        )
        IconButton(
          onClick = onOpenQueue,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
            contentDescription = "Ver lista de reproducción",
            tint = NeonBlue,
          )
        }
      }
    }
  }
}

@Composable
private fun VideoViewport(
  videoWidth: Int,
  videoHeight: Int,
  onAttachVideoSurface: (SurfaceHolder?) -> Unit,
  onOpenFullscreen: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  DisposableEffect(Unit) {
    onDispose { onAttachVideoSurface(null) }
  }

  val ratio =
    if (videoWidth > 0 && videoHeight > 0) {
      (videoWidth.toFloat() / videoHeight.toFloat()).coerceIn(0.45f, 2.4f)
    } else {
      16f / 9f
    }

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    AndroidView(
      factory = { ctx ->
        SurfaceView(ctx).apply {
          holder.addCallback(
            object : SurfaceHolder.Callback {
              override fun surfaceCreated(holder: SurfaceHolder) {
                onAttachVideoSurface(holder)
              }

              override fun surfaceChanged(
                holder: SurfaceHolder,
                format: Int,
                width: Int,
                height: Int,
              ) {
                onAttachVideoSurface(holder)
              }

              override fun surfaceDestroyed(holder: SurfaceHolder) {
                onAttachVideoSurface(null)
              }
            }
          )
        }
      },
      modifier = Modifier.fillMaxHeight().aspectRatio(ratio),
    )

    if (onOpenFullscreen != null) {
      IconButton(
        onClick = onOpenFullscreen,
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(6.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(NexifyBlack.copy(alpha = 0.65f))
            .testTag("video_fullscreen_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Fullscreen,
          contentDescription = "Pantalla completa",
          tint = NeonCyan,
        )
      }
    }
  }
}

@Composable
private fun FullscreenVideoDialog(
  playerState: PlayerUiState,
  onDismiss: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onPlayNext: () -> Unit,
  onPlayPrevious: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onAttachVideoSurface: (SurfaceHolder?) -> Unit,
) {
  val track = playerState.currentTrack ?: return
  val duration = playerState.durationMs.coerceAtLeast(1L)
  val position = playerState.currentPositionMs.coerceIn(0L, duration)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier.fillMaxSize().background(NexifyBlack),
    ) {
      VideoViewport(
        videoWidth = playerState.videoWidth,
        videoHeight = playerState.videoHeight,
        onAttachVideoSurface = onAttachVideoSurface,
        onOpenFullscreen = null,
        modifier = Modifier.fillMaxSize().padding(bottom = 110.dp),
      )

      // Top Close Bar
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .align(Alignment.TopCenter)
            .background(NexifyBlack.copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_fullscreen_video"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Salir de pantalla completa",
            tint = NeonCyan,
          )
        }
      }

      // Bottom Controls Bar
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .align(Alignment.BottomCenter)
            .background(NexifyObsidian.copy(alpha = 0.88f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        Slider(
          value = position.toFloat(),
          onValueChange = { onSeekTo(it.toLong()) },
          valueRange = 0f..duration.toFloat(),
          colors =
            SliderDefaults.colors(
              thumbColor = NeonCyan,
              activeTrackColor = NeonCyan,
              inactiveTrackColor = NexifySurfaceBorder,
            ),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${formatDuration(position)} / ${formatDuration(track.durationMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onPlayPrevious,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.SkipPrevious,
                contentDescription = "Anterior",
                tint = TextPrimary,
              )
            }
            IconButton(
              onClick = onTogglePlayPause,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector =
                  if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playerState.isPlaying) "Pausar" else "Reproducir",
                tint = NeonCyan,
                modifier = Modifier.size(32.dp),
              )
            }
            IconButton(
              onClick = onPlayNext,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = "Siguiente",
                tint = TextPrimary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LibrarySearchAndTabs(
  searchQuery: String,
  selectedTab: LibraryTab,
  allCount: Int,
  videosCount: Int,
  recentCount: Int,
  favoritesCount: Int,
  onSearchQueryChange: (String) -> Unit,
  onSelectTab: (LibraryTab) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchQueryChange,
      placeholder = {
        Text(
          text = stringResource(R.string.search_placeholder),
          color = TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      },
      leadingIcon = {
        Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = NeonCyan)
      },
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedBorderColor = NeonCyan,
          unfocusedBorderColor = NexifySurfaceBorder,
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
          focusedContainerColor = NexifySurface.copy(alpha = 0.85f),
          unfocusedContainerColor = NexifySurface.copy(alpha = 0.7f),
          cursorColor = NeonCyan,
        ),
      modifier = Modifier.fillMaxWidth().testTag("library_search_input"),
    )

    val tabIndex =
      when (selectedTab) {
        LibraryTab.ALL -> 0
        LibraryTab.VIDEOS -> 1
        LibraryTab.RECENT -> 2
        LibraryTab.FAVORITES -> 3
      }
    ScrollableTabRow(
      selectedTabIndex = tabIndex,
      containerColor = Color.Transparent,
      contentColor = NeonCyan,
      edgePadding = 4.dp,
      indicator = { tabPositions ->
        SecondaryIndicator(
          modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
          color = NeonCyan,
        )
      },
    ) {
      Tab(
        selected = selectedTab == LibraryTab.ALL,
        onClick = { onSelectTab(LibraryTab.ALL) },
        text = { Text("${stringResource(R.string.tab_all)} ($allCount)") },
        selectedContentColor = NeonCyan,
        unselectedContentColor = TextSecondary,
        modifier = Modifier.testTag("tab_all"),
      )
      Tab(
        selected = selectedTab == LibraryTab.VIDEOS,
        onClick = { onSelectTab(LibraryTab.VIDEOS) },
        text = { Text("${stringResource(R.string.tab_videos)} ($videosCount)") },
        selectedContentColor = NeonCyan,
        unselectedContentColor = TextSecondary,
        modifier = Modifier.testTag("tab_videos"),
      )
      Tab(
        selected = selectedTab == LibraryTab.RECENT,
        onClick = { onSelectTab(LibraryTab.RECENT) },
        text = { Text("${stringResource(R.string.tab_recent)} ($recentCount)") },
        selectedContentColor = NeonCyan,
        unselectedContentColor = TextSecondary,
        modifier = Modifier.testTag("tab_recent"),
      )
      Tab(
        selected = selectedTab == LibraryTab.FAVORITES,
        onClick = { onSelectTab(LibraryTab.FAVORITES) },
        text = { Text("${stringResource(R.string.tab_favorites)} ($favoritesCount)") },
        selectedContentColor = NeonCyan,
        unselectedContentColor = TextSecondary,
        modifier = Modifier.testTag("tab_favorites"),
      )
    }
  }
}

@Composable
private fun LibraryTrackList(
  tracks: List<TrackEntity>,
  currentTrackId: String?,
  isPlaying: Boolean,
  totalLibraryCount: Int,
  onPlayTrack: (TrackEntity) -> Unit,
  onToggleFavorite: (TrackEntity) -> Unit,
  onRequestDelete: (TrackEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (tracks.isEmpty()) {
    Box(modifier = modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Headphones,
          contentDescription = null,
          tint = NeonPurple.copy(alpha = 0.7f),
          modifier = Modifier.size(52.dp),
        )
        Text(
          text =
            if (totalLibraryCount == 0) stringResource(R.string.empty_library_title)
            else "No se encontraron archivos",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text =
            if (totalLibraryCount == 0) stringResource(R.string.empty_library_hint)
            else "Prueba con otro término de búsqueda o cambia de pestaña.",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }
    }
  } else {
    LazyColumn(
      modifier = modifier.fillMaxWidth(),
      contentPadding = PaddingValues(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(tracks, key = { it.id }) { track ->
        val isCurrent = track.id == currentTrackId
        TrackItemRow(
          track = track,
          isCurrent = isCurrent,
          isPlaying = isCurrent && isPlaying,
          onPlay = { onPlayTrack(track) },
          onToggleFavorite = { onToggleFavorite(track) },
          onDelete = { onRequestDelete(track) },
        )
      }
    }
  }
}

@Composable
private fun TrackItemRow(
  track: TrackEntity,
  isCurrent: Boolean,
  isPlaying: Boolean,
  onPlay: () -> Unit,
  onToggleFavorite: () -> Unit,
  onDelete: () -> Unit,
) {
  val borderBrush =
    if (isCurrent) Brush.linearGradient(listOf(NeonCyan, NeonPurple))
    else Brush.linearGradient(listOf(NexifySurfaceBorder, NexifySurfaceBorder))

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .border(1.dp, borderBrush, RoundedCornerShape(16.dp))
        .clickable(onClick = onPlay)
        .testTag("track_card_${track.id}"),
    shape = RoundedCornerShape(16.dp),
    color =
      if (isCurrent) NexifySurfaceElevated.copy(alpha = 0.95f)
      else NexifySurface.copy(alpha = 0.85f),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.BottomEnd) {
        NeonAlbumArt(
          coverArtPath = track.coverArtPath,
          isPlaying = isPlaying,
          size = 52.dp,
          circular = false,
        )
        if (track.isVideo) {
          Box(
            modifier =
              Modifier.padding(2.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NeonPurple)
                .padding(horizontal = 4.dp, vertical = 1.dp)
          ) {
            Icon(
              imageVector = Icons.Filled.Videocam,
              contentDescription = "Video",
              tint = TextPrimary,
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isCurrent) {
            NeonEqualizerBars(
              isPlaying = isPlaying,
              modifier = Modifier.width(18.dp).height(12.dp),
              barCount = 4,
            )
            Spacer(Modifier.width(6.dp))
          }
          Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isCurrent) NeonCyan else TextPrimary,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = track.originalFileName,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val kindTag = if (track.isVideo) "VIDEO ${track.extension.uppercase()}" else track.extension.uppercase()
        Text(
          text =
            "${formatDuration(track.durationMs)} • ${formatImportDate(track.importedAtMillis)} • $kindTag",
          style = MaterialTheme.typography.labelSmall,
          color = if (track.isVideo) NeonPurple else TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("favorite_button_${track.id}"),
      ) {
        Icon(
          imageVector =
            if (track.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
          contentDescription =
            if (track.isFavorite) "Quitar de favoritos" else "Agregar a favoritos",
          tint = if (track.isFavorite) NeonMagenta else TextSecondary,
        )
      }

      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_button_${track.id}"),
      ) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = "Eliminar archivo",
          tint = NeonError.copy(alpha = 0.85f),
        )
      }
    }
  }
}

@Composable
private fun PlaylistQueueContent(
  queue: List<TrackEntity>,
  currentTrackId: String?,
  isPlaying: Boolean,
  onSelectTrack: (TrackEntity) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = "Lista de Reproducción (${queue.size})",
      style = MaterialTheme.typography.headlineSmall,
      color = NeonCyan,
    )
    if (queue.isEmpty()) {
      Text(
        text = "No hay canciones ni videos en la lista actual.",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
        modifier = Modifier.padding(vertical = 24.dp),
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(340.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(queue, key = { it.id }) { item ->
          val active = item.id == currentTrackId
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSelectTrack(item) },
            color = if (active) NeonBlue.copy(alpha = 0.22f) else NexifySurface,
            border =
              if (active) BorderStroke(1.dp, NeonCyan) else BorderStroke(1.dp, NexifySurfaceBorder),
            shape = RoundedCornerShape(14.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (active) {
                NeonEqualizerBars(
                  isPlaying = isPlaying,
                  modifier = Modifier.width(20.dp).height(14.dp),
                  barCount = 4,
                )
                Spacer(Modifier.width(10.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (active) NeonCyan else TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = item.originalFileName,
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = formatDuration(item.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }
        }
      }
    }
    Spacer(Modifier.height(12.dp))
  }
}

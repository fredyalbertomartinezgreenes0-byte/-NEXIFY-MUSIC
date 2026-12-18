package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.PlayerSettings
import com.example.ui.NexifyUiState
import com.example.ui.components.NeonAlbumArt
import com.example.ui.components.NeonEqualizerBars
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.formatBytes
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonSuccess
import com.example.ui.theme.NexifyBlack
import com.example.ui.theme.NexifyObsidian
import com.example.ui.theme.NexifySurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
  uiState: NexifyUiState,
  onOpenUpload: () -> Unit,
  onOpenLibraryPlayer: () -> Unit,
  onOpenGameMode: () -> Unit,
  onTogglePlayPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 900.dp)
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Hero NEXIFY MUSIC Banner using user's uploaded artwork
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(
              width = 1.5.dp,
              brush = Brush.linearGradient(colors = listOf(NeonCyan, NeonBlue, NeonPurple)),
              shape = RoundedCornerShape(24.dp),
            )
            .background(NexifyBlack)
      ) {
        Image(
          painter = painterResource(id = R.drawable.nexify_banner),
          contentDescription = "NEXIFY MUSIC - Tu música, siempre contigo",
          modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
          contentScale = ContentScale.Crop,
        )
      }

      // Permanent Storage Status Strip
      NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = listOf(NeonBlue.copy(alpha = 0.5f), NeonCyan.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            Box(
              modifier =
                Modifier.size(40.dp)
                  .clip(CircleShape)
                  .background(NeonSuccess.copy(alpha = 0.14f))
                  .border(1.dp, NeonSuccess.copy(alpha = 0.5f), CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Almacenamiento permanente activo",
                tint = NeonSuccess,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = "Almacenamiento Permanente Activo",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val limitLabel =
                if (uiState.maxTrackLimit == PlayerSettings.UNLIMITED_TRACKS) "Ilimitado"
                else "${uiState.maxTrackLimit} máx."
              Text(
                text =
                  "${uiState.totalTracksCount} canciones ($limitLabel) • ${formatBytes(uiState.totalStorageBytes)}",
                style = MaterialTheme.typography.bodyMedium,
                color = NeonCyan,
              )
            }
          }
          Icon(
            imageVector = Icons.Filled.Storage,
            contentDescription = null,
            tint = NeonCyan.copy(alpha = 0.75f),
            modifier = Modifier.size(22.dp),
          )
        }
      }

      // Two Independent Main Menu Buttons: SUBIR MÚSICA & VER MÚSICA
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 600.dp
        if (isWide) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            MainMenuActionTile(
              title = stringResource(R.string.menu_upload_title),
              subtitle = stringResource(R.string.menu_upload_subtitle),
              badgeText = "ZIP • AUDIO • BACKUP",
              icon = Icons.Filled.FolderOpen,
              accentColors = listOf(NeonCyan, NeonBlue),
              onClick = onOpenUpload,
              modifier = Modifier.weight(1f).testTag("menu_upload_button"),
            )
            MainMenuActionTile(
              title = stringResource(R.string.menu_library_title),
              subtitle = stringResource(R.string.menu_library_subtitle),
              badgeText = "${uiState.totalTracksCount} GUARDADAS",
              icon = Icons.Filled.Headphones,
              accentColors = listOf(NeonPurple, NeonCyan),
              onClick = onOpenLibraryPlayer,
              modifier = Modifier.weight(1f).testTag("menu_view_music_button"),
            )
          }
        } else {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            MainMenuActionTile(
              title = stringResource(R.string.menu_upload_title),
              subtitle = stringResource(R.string.menu_upload_subtitle),
              badgeText = "ZIP • AUDIO • BACKUP",
              icon = Icons.Filled.FolderOpen,
              accentColors = listOf(NeonCyan, NeonBlue),
              onClick = onOpenUpload,
              modifier = Modifier.fillMaxWidth().testTag("menu_upload_button"),
            )
            MainMenuActionTile(
              title = stringResource(R.string.menu_library_title),
              subtitle = stringResource(R.string.menu_library_subtitle),
              badgeText = "${uiState.totalTracksCount} GUARDADAS",
              icon = Icons.Filled.Headphones,
              accentColors = listOf(NeonPurple, NeonCyan),
              onClick = onOpenLibraryPlayer,
              modifier = Modifier.fillMaxWidth().testTag("menu_view_music_button"),
            )
          }
        }
      }

      // Game Fusion Hub Card: ROBLOX, FREE FIRE & OTHER GAMES
      MainMenuActionTile(
        title = stringResource(R.string.menu_game_mode_title),
        subtitle = stringResource(R.string.menu_game_mode_subtitle),
        badgeText =
          if (uiState.playerState.gameModeEnabled) "MODO GAMER ACTIVO"
          else "ROBLOX • FREE FIRE • JUEGOS",
        icon = androidx.compose.material.icons.Icons.Filled.SportsEsports,
        accentColors = listOf(NeonBlue, NeonPurple),
        onClick = onOpenGameMode,
        modifier = Modifier.fillMaxWidth().testTag("menu_game_mode_button"),
      )

      // Now Playing Quick Resume Mini-Bar (only shown when a track is loaded)
      val currentTrack = uiState.playerState.currentTrack
      AnimatedVisibility(visible = currentTrack != null) {
        if (currentTrack != null) {
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(
                  1.dp,
                  Brush.horizontalGradient(listOf(NeonPurple, NeonCyan)),
                  RoundedCornerShape(20.dp),
                )
                .clickable(onClick = onOpenLibraryPlayer),
            color = NexifySurfaceElevated.copy(alpha = 0.92f),
            shape = RoundedCornerShape(20.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              NeonAlbumArt(
                coverArtPath = currentTrack.coverArtPath,
                isPlaying = uiState.playerState.isPlaying,
                size = 48.dp,
              )
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = currentTrack.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                  NeonEqualizerBars(
                    isPlaying = uiState.playerState.isPlaying,
                    modifier = Modifier.width(20.dp).height(12.dp),
                    barCount = 4,
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = currentTrack.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeonCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("mini_play_pause_button"),
              ) {
                Icon(
                  imageVector =
                    if (uiState.playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                  contentDescription =
                    if (uiState.playerState.isPlaying) "Pausar" else "Reproducir",
                  tint = NeonCyan,
                  modifier = Modifier.size(30.dp),
                )
              }
            }
          }
        }
      }

      // Supported Formats Footer Pill
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Filled.MusicNote,
          contentDescription = null,
          tint = NeonPurple,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = "Offline 100% • MP3 • WAV • OGG • M4A • AAC • MP4 • ZIP",
          style = MaterialTheme.typography.labelSmall,
          color = TextSecondary,
        )
      }
    }
  }
}

@Composable
private fun MainMenuActionTile(
  title: String,
  subtitle: String,
  badgeText: String,
  icon: ImageVector,
  accentColors: List<Color>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .height(138.dp)
        .clip(RoundedCornerShape(24.dp))
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(24.dp),
    color = NexifyObsidian.copy(alpha = 0.92f),
    border = BorderStroke(1.5.dp, Brush.linearGradient(accentColors)),
    tonalElevation = 6.dp,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.linearGradient(
              colors = listOf(accentColors.first().copy(alpha = 0.16f), Color.Transparent)
            )
          )
          .padding(20.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Brush.linearGradient(accentColors)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = NexifyBlack,
            modifier = Modifier.size(34.dp),
          )
        }
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = badgeText,
            style = MaterialTheme.typography.labelSmall,
            color = accentColors.first(),
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = accentColors.first(),
          modifier = Modifier.size(26.dp),
        )
      }
    }
  }
}

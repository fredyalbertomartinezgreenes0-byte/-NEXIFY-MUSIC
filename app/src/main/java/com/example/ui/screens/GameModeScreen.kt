package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.games.FeaturedGameShortcut
import com.example.games.InstalledGameApp
import com.example.ui.NexifyUiState
import com.example.ui.components.NeonAlbumArt
import com.example.ui.components.NeonEqualizerBars
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.StatusBannerCard
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonSuccess
import com.example.ui.theme.NexifyBlack
import com.example.ui.theme.NexifyObsidian
import com.example.ui.theme.NexifySurface
import com.example.ui.theme.NexifySurfaceBorder
import com.example.ui.theme.NexifySurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameModeScreen(
  uiState: NexifyUiState,
  onBack: () -> Unit,
  onToggleGameMode: (Boolean) -> Unit,
  onGameMixVolumeChange: (Float) -> Unit,
  onToggleKeepPlayingDuringFocus: (Boolean) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPlayNext: () -> Unit,
  onPlayPrevious: () -> Unit,
  onToggleShuffle: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onRefreshGames: () -> Unit,
  onLaunchGame: (packageName: String, displayName: String) -> Unit,
  onOpenStore: (packageName: String, title: String) -> Unit,
  onDismissBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val context = LocalContext.current
  var hasNotifPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }
  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted
    }

  var showAllDeviceApps by remember { mutableStateOf(false) }
  val scrollState = rememberScrollState()
  val playerState = uiState.playerState
  val currentTrack = playerState.currentTrack
  val query = uiState.gameSearchQuery.trim()

  val filteredDetectedGames =
    remember(uiState.gamesSnapshot.detectedGames, query) {
      if (query.isEmpty()) uiState.gamesSnapshot.detectedGames
      else
        uiState.gamesSnapshot.detectedGames.filter {
          it.displayName.contains(query, ignoreCase = true) ||
            it.packageName.contains(query, ignoreCase = true)
        }
    }

  val filteredOtherApps =
    remember(uiState.gamesSnapshot.otherLaunchableApps, query) {
      if (query.isEmpty()) uiState.gamesSnapshot.otherLaunchableApps
      else
        uiState.gamesSnapshot.otherLaunchableApps.filter {
          it.displayName.contains(query, ignoreCase = true) ||
            it.packageName.contains(query, ignoreCase = true)
        }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 880.dp)
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(horizontal = 18.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("game_mode_back_button"),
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
              text = stringResource(R.string.menu_game_mode_title),
              style = MaterialTheme.typography.headlineMedium,
              color = TextPrimary,
            )
            Text(
              text = "Fusión de música en segundo plano para juegos",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(
          onClick = onRefreshGames,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_games_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = "Actualizar lista de juegos",
            tint = NeonCyan,
          )
        }
      }

      StatusBannerCard(banner = uiState.statusBanner, onDismiss = onDismissBanner)

      // Notification Permission Card on Android 13+ so controls stay visible in-game
      AnimatedVisibility(
        visible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission
      ) {
        NeonGlassCard(
          modifier = Modifier.fillMaxWidth(),
          borderColors = listOf(NeonCyan, NeonMagenta),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Controles sobre Roblox / Free Fire",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text =
                  "Permite notificaciones para pausar o cambiar canción desde la barra sin salir del juego.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NexifyBlack),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("grant_notif_button"),
            ) {
              Text("Activar")
            }
          }
        }
      }

      // Quick Audio Deck & Gamer Audio Mixer Card
      NeonGlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColors = listOf(NeonPurple, NeonCyan),
        containerColor = NexifyObsidian.copy(alpha = 0.94f),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Mini soundtrack control
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NeonAlbumArt(
              coverArtPath = currentTrack?.coverArtPath,
              isPlaying = playerState.isPlaying,
              size = 54.dp,
              circular = true,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text =
                  currentTrack?.title
                    ?: if (uiState.allTracks.isEmpty()) "Sin canciones guardadas"
                    else "Listo para sonar en tu juego",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (playerState.isPlaying) {
                  NeonEqualizerBars(
                    isPlaying = true,
                    modifier = Modifier.width(18.dp).height(12.dp),
                    barCount = 4,
                  )
                  Spacer(Modifier.width(6.dp))
                }
                Text(
                  text =
                    currentTrack?.artist
                      ?: "${uiState.allTracks.size} pistas disponibles en biblioteca",
                  style = MaterialTheme.typography.bodyMedium,
                  color = NeonCyan,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            IconButton(
              onClick = onToggleShuffle,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Shuffle,
                contentDescription = "Aleatorio",
                tint = if (playerState.shuffleEnabled) NeonCyan else TextMuted,
              )
            }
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
            Box(
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(NeonCyan, NeonPurple)))
                  .clickable(enabled = uiState.allTracks.isNotEmpty(), onClick = onTogglePlayPause)
                  .testTag("game_mode_play_pause"),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector =
                  if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (playerState.isPlaying) "Pausar" else "Reproducir",
                tint = NexifyBlack,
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

          // Gamer Audio Mode Switch
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Modo Audio Gamer",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = "Equilibra el volumen de la música para escuchar efectos del juego",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
              checked = playerState.gameModeEnabled,
              onCheckedChange = onToggleGameMode,
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = NexifyBlack,
                  checkedTrackColor = NeonCyan,
                  uncheckedThumbColor = TextSecondary,
                  uncheckedTrackColor = NexifySurfaceElevated,
                ),
              modifier = Modifier.testTag("game_mode_switch"),
            )
          }

          // Game Mix Volume Slider
          Column(modifier = Modifier.fillMaxWidth()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Mezcla de música durante el juego",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
              Text(
                text = "${(playerState.gameMixVolume * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = NeonCyan,
              )
            }
            Slider(
              value = playerState.gameMixVolume,
              onValueChange = onGameMixVolumeChange,
              valueRange = 0.1f..1f,
              colors =
                SliderDefaults.colors(
                  thumbColor = NeonCyan,
                  activeTrackColor = NeonPurple,
                  inactiveTrackColor = NexifySurfaceBorder,
                ),
              modifier = Modifier.fillMaxWidth().testTag("game_mix_volume_slider"),
            )
          }

          // Keep Playing During Game Focus Steal Switch
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "No pausar al abrir Roblox / Free Fire",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text =
                  "Evita que el juego silencie NEXIFY MUSIC cuando inicia con sus propios efectos",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
              checked = playerState.keepPlayingDuringGameFocus,
              onCheckedChange = onToggleKeepPlayingDuringFocus,
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = NexifyBlack,
                  checkedTrackColor = NeonPurple,
                  uncheckedThumbColor = TextSecondary,
                  uncheckedTrackColor = NexifySurfaceElevated,
                ),
              modifier = Modifier.testTag("keep_playing_focus_switch"),
            )
          }
        }
      }

      // Search Installed Games & Apps
      OutlinedTextField(
        value = uiState.gameSearchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
          Text(
            text = "Buscar juego o app (Roblox, Free Fire, Minecraft…)",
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
        modifier = Modifier.fillMaxWidth().testTag("game_search_input"),
      )

      // Featured Popular Games (Roblox, Free Fire, Minecraft, COD)
      Text(
        text = "Juegos Populares Compatibles",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
      val visibleFeatured =
        remember(uiState.gamesSnapshot.featuredGames, query) {
          if (query.isEmpty()) uiState.gamesSnapshot.featuredGames
          else
            uiState.gamesSnapshot.featuredGames.filter {
              it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
            }
        }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        visibleFeatured.forEach { featured ->
          FeaturedGameCard(
            featured = featured,
            onLaunch = { app -> onLaunchGame(app.packageName, app.displayName) },
            onOpenStore = { onOpenStore(featured.primaryStorePackage, featured.title) },
          )
        }
      }

      // All Detected Games on Device
      Text(
        text = "Juegos Instalados en tu Dispositivo (${filteredDetectedGames.size})",
        style = MaterialTheme.typography.titleLarge,
        color = TextPrimary,
      )
      if (filteredDetectedGames.isEmpty()) {
        NeonGlassCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.SportsEsports,
              contentDescription = null,
              tint = NeonPurple,
              modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
              text =
                "No se detectaron juegos instalados automáticamente aquí. Puedes abrir cualquier otra app abajo o iniciar tu música en segundo plano y abrir tu juego normalmente.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          filteredDetectedGames.forEach { game ->
            InstalledAppLaunchRow(
              app = game,
              onLaunch = { onLaunchGame(game.packageName, game.displayName) },
            )
          }
        }
      }

      // Expandable Other Installed Apps ("o otro juego")
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, NexifySurfaceBorder, RoundedCornerShape(16.dp))
            .clickable { showAllDeviceApps = !showAllDeviceApps }
            .testTag("toggle_other_apps_button"),
        color = NexifySurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(imageVector = Icons.Filled.Apps, contentDescription = null, tint = NeonBlue)
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "Otros juegos o apps del dispositivo (${filteredOtherApps.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = "Lanza cualquier otro juego instalado junto a tu música",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }
          Icon(
            imageVector =
              if (showAllDeviceApps) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = NeonCyan,
          )
        }
      }

      AnimatedVisibility(visible = showAllDeviceApps || query.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          filteredOtherApps.take(40).forEach { app ->
            InstalledAppLaunchRow(
              app = app,
              onLaunch = { onLaunchGame(app.packageName, app.displayName) },
            )
          }
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun FeaturedGameCard(
  featured: FeaturedGameShortcut,
  onLaunch: (InstalledGameApp) -> Unit,
  onOpenStore: () -> Unit,
) {
  val installed = featured.installedApp
  val borderColors =
    if (installed != null) listOf(NeonSuccess, NeonCyan)
    else listOf(NexifySurfaceBorder, NeonBlue.copy(alpha = 0.5f))

  NeonGlassCard(
    modifier = Modifier.fillMaxWidth(),
    borderColors = borderColors,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AppIconThumbnail(drawable = installed?.icon)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = featured.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text =
            if (installed != null) "Instalado • Listo para jugar con música"
            else featured.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = if (installed != null) NeonSuccess else TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(10.dp))
      if (installed != null) {
        Button(
          onClick = { onLaunch(installed) },
          colors =
            ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = NexifyBlack),
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize().testTag("launch_game_${installed.packageName}"),
        ) {
          Icon(
            imageVector = Icons.Filled.SportsEsports,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Jugar", fontWeight = FontWeight.Bold)
        }
      } else {
        OutlinedButton(
          onClick = onOpenStore,
          border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.7f)),
          shape = RoundedCornerShape(12.dp),
          modifier =
            Modifier.minimumInteractiveComponentSize()
              .testTag("store_game_${featured.primaryStorePackage}"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = NeonCyan,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Instalar", color = TextPrimary)
        }
      }
    }
  }
}

@Composable
private fun InstalledAppLaunchRow(
  app: InstalledGameApp,
  onLaunch: () -> Unit,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .border(1.dp, NexifySurfaceBorder, RoundedCornerShape(16.dp))
        .clickable(onClick = onLaunch)
        .testTag("installed_app_${app.packageName}"),
    shape = RoundedCornerShape(16.dp),
    color = NexifySurface.copy(alpha = 0.85f),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AppIconThumbnail(drawable = app.icon)
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = app.displayName,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (app.isCategorizedGame) "Juego detectado" else app.packageName,
          style = MaterialTheme.typography.labelSmall,
          color = if (app.isCategorizedGame) NeonCyan else TextMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Button(
        onClick = onLaunch,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = NeonPurple.copy(alpha = 0.28f),
            contentColor = NeonCyan,
          ),
        border = BorderStroke(1.dp, NeonPurple),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text("Jugar + Música")
      }
    }
  }
}

@Composable
private fun AppIconThumbnail(drawable: Drawable?) {
  val bitmap =
    remember(drawable) {
      drawable?.let { d ->
        runCatching {
            if (d is BitmapDrawable && d.bitmap != null) {
              d.bitmap
            } else {
              val w = d.intrinsicWidth.coerceAtLeast(1).coerceAtMost(128)
              val h = d.intrinsicHeight.coerceAtLeast(1).coerceAtMost(128)
              val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
              val canvas = Canvas(bmp)
              d.setBounds(0, 0, canvas.width, canvas.height)
              d.draw(canvas)
              bmp
            }
          }
          .getOrNull()
      }
    }

  Box(
    modifier =
      Modifier.size(46.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(NexifySurfaceElevated)
        .border(1.dp, NexifySurfaceBorder, RoundedCornerShape(12.dp)),
    contentAlignment = Alignment.Center,
  ) {
    if (bitmap != null) {
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = null,
        modifier = Modifier.fillMaxSize().padding(4.dp),
      )
    } else {
      Icon(
        imageVector = Icons.Filled.SportsEsports,
        contentDescription = null,
        tint = NeonCyan,
        modifier = Modifier.size(24.dp),
      )
    }
  }
}

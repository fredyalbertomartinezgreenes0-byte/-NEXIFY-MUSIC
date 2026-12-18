package com.example.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.NexifyAmbientBackground
import com.example.ui.screens.GameModeScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PlayerLibraryScreen
import com.example.ui.screens.UploadAndBackupScreen

const val ROUTE_MAIN_MENU = "main_menu"
const val ROUTE_UPLOAD_MUSIC = "upload_music"
const val ROUTE_VIEW_MUSIC = "view_music"
const val ROUTE_GAME_MODE = "game_mode"

@Composable
fun NexifyApp(viewModel: NexifyViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val navController = rememberNavController()

  NexifyAmbientBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
      NavHost(
        navController = navController,
        startDestination = ROUTE_MAIN_MENU,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        composable(ROUTE_MAIN_MENU) {
          MainMenuScreen(
            uiState = uiState,
            onOpenUpload = {
              viewModel.dismissStatusBanner()
              navController.navigate(ROUTE_UPLOAD_MUSIC) { launchSingleTop = true }
            },
            onOpenLibraryPlayer = {
              viewModel.dismissStatusBanner()
              navController.navigate(ROUTE_VIEW_MUSIC) { launchSingleTop = true }
            },
            onOpenGameMode = {
              viewModel.dismissStatusBanner()
              viewModel.refreshInstalledGames()
              navController.navigate(ROUTE_GAME_MODE) { launchSingleTop = true }
            },
            onTogglePlayPause = viewModel::togglePlayPause,
          )
        }

        composable(ROUTE_UPLOAD_MUSIC) {
          UploadAndBackupScreen(
            uiState = uiState,
            onBack = { navController.popBackStack() },
            onImportSongs = viewModel::importIndividualSongs,
            onImportVideos = viewModel::importVideos,
            onImportZip = viewModel::importZipArchive,
            onExportBackup = viewModel::exportBackupZip,
            onRestoreBackup = viewModel::restoreBackupZip,
            onChangeTrackLimit = viewModel::updateMaxTrackLimit,
            onDismissBanner = viewModel::dismissStatusBanner,
          )
        }

        composable(ROUTE_VIEW_MUSIC) {
          PlayerLibraryScreen(
            uiState = uiState,
            onBack = { navController.popBackStack() },
            onSelectTab = viewModel::selectTab,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onPlayTrack = viewModel::playTrack,
            onTogglePlayPause = viewModel::togglePlayPause,
            onPlayNext = viewModel::playNext,
            onPlayPrevious = viewModel::playPrevious,
            onSeekTo = viewModel::seekTo,
            onVolumeChange = viewModel::setVolume,
            onToggleShuffle = viewModel::toggleShuffle,
            onCycleRepeat = viewModel::cycleRepeatMode,
            onToggleFavorite = viewModel::toggleFavorite,
            onRequestDeleteTrack = viewModel::requestDeleteTrack,
            onConfirmDeleteTrack = viewModel::confirmDeleteTrack,
            onCancelDeleteTrack = viewModel::cancelDeleteTrack,
            onAttachVideoSurface = viewModel::attachVideoSurface,
            onDismissBanner = viewModel::dismissStatusBanner,
          )
        }

        composable(ROUTE_GAME_MODE) {
          GameModeScreen(
            uiState = uiState,
            onBack = { navController.popBackStack() },
            onToggleGameMode = viewModel::setGameModeEnabled,
            onGameMixVolumeChange = viewModel::setGameMixVolume,
            onToggleKeepPlayingDuringFocus = viewModel::setKeepPlayingDuringGameFocus,
            onTogglePlayPause = viewModel::togglePlayPause,
            onPlayNext = viewModel::playNext,
            onPlayPrevious = viewModel::playPrevious,
            onToggleShuffle = viewModel::toggleShuffle,
            onSearchQueryChange = viewModel::updateGameSearchQuery,
            onRefreshGames = viewModel::refreshInstalledGames,
            onLaunchGame = viewModel::launchGameWithMusic,
            onOpenStore = viewModel::openGameInStore,
            onDismissBanner = viewModel::dismissStatusBanner,
          )
        }
      }
    }
  }
}

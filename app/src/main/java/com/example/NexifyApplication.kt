package com.example

import android.app.Application
import com.example.data.local.NexifyDatabase
import com.example.data.preferences.StoragePreferences
import com.example.data.repository.MusicRepository
import com.example.data.storage.AudioFileManager
import com.example.data.storage.ZipBackupManager
import com.example.games.InstalledGamesManager
import com.example.player.NexifyAudioEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val database = NexifyDatabase.getInstance(application)
  private val preferences = StoragePreferences(application)
  private val fileManager = AudioFileManager(application)
  private val zipBackupManager =
    ZipBackupManager(
      context = application,
      trackDao = database.trackDao(),
      fileManager = fileManager,
      preferences = preferences,
    )

  val musicRepository =
    MusicRepository(
      trackDao = database.trackDao(),
      preferences = preferences,
      fileManager = fileManager,
      zipBackupManager = zipBackupManager,
    )

  val audioEngine =
    NexifyAudioEngine(application.applicationContext) { track ->
      appScope.launch { musicRepository.markTrackPlayed(track.id) }
    }

  val installedGamesManager = InstalledGamesManager(application.applicationContext)
}

class NexifyApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }
}

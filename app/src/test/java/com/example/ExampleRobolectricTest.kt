package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.NexifyDatabase
import com.example.data.local.TrackEntity
import com.example.data.preferences.StoragePreferences
import com.example.data.storage.AudioFileManager
import com.example.data.storage.ZipBackupManager
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var context: Context
  private lateinit var database: NexifyDatabase
  private lateinit var fileManager: AudioFileManager
  private lateinit var preferences: StoragePreferences
  private lateinit var zipManager: ZipBackupManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    database =
      Room.inMemoryDatabaseBuilder(context, NexifyDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    fileManager = AudioFileManager(context)
    preferences = StoragePreferences(context)
    zipManager =
      ZipBackupManager(
        context = context,
        trackDao = database.trackDao(),
        fileManager = fileManager,
        preferences = preferences,
      )
  }

  @After
  fun tearDown() {
    database.close()
  }

  @Test
  fun `app name matches NEXIFY MUSIC`() {
    val appName = context.getString(R.string.app_name)
    assertEquals("NEXIFY MUSIC", appName)
  }

  @Test
  fun `zip import deduplicates identical audio files and preserves tracks`() = runTest {
    val sampleZip = File(context.cacheDir, "test_music.zip")
    ZipOutputStream(FileOutputStream(sampleZip)).use { zos ->
      zos.putNextEntry(ZipEntry("album/track_one.mp3"))
      zos.write(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
      zos.closeEntry()

      // Duplicate content under another entry name
      zos.putNextEntry(ZipEntry("album/track_one_copy.mp3"))
      zos.write(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8))
      zos.closeEntry()

      // Non-audio file should be counted unsupported
      zos.putNextEntry(ZipEntry("album/readme.txt"))
      zos.write("notes".toByteArray())
      zos.closeEntry()
    }

    val result =
      zipManager.importFromZipUri(Uri.fromFile(sampleZip), isBackupRestore = false) {}

    assertEquals(1, result.importedCount)
    assertEquals(1, result.duplicateCount)
    assertEquals(1, result.unsupportedCount)

    val savedTracks = database.trackDao().getAllTracksOnce()
    assertEquals(1, savedTracks.size)
    assertEquals("track_one.mp3", savedTracks.first().originalFileName)
    assertTrue(File(savedTracks.first().filePath).exists())
  }

  @Test
  fun `backup export and restore preserves existing tracks without duplicates`() = runTest {
    val audioFile = File(fileManager.tracksDir, "existing_1.wav")
    val bytes = byteArrayOf(10, 20, 30, 40, 50)
    audioFile.writeBytes(bytes)
    val hash = fileManager.computeFileSha256(audioFile)

    database.trackDao().insertTrack(
      TrackEntity(
        id = "track-1",
        title = "Cyber Pulse",
        artist = "Nexify",
        album = "Neon",
        originalFileName = "cyber_pulse.wav",
        mimeType = "audio/wav",
        extension = "wav",
        filePath = audioFile.absolutePath,
        coverArtPath = null,
        durationMs = 12000L,
        fileSizeBytes = bytes.size.toLong(),
        contentHash = hash,
        importedAtMillis = 1700000000000L,
        isFavorite = true,
      )
    )

    val backupZip = File(context.cacheDir, "nexify_backup_test.zip")
    val exportResult = zipManager.exportBackupZip(Uri.fromFile(backupZip)) {}
    assertEquals(1, exportResult.importedCount)
    assertTrue(backupZip.exists() && backupZip.length() > 0)

    // Restoring while track already exists must skip duplicate and keep existing track
    val restoreSameResult =
      zipManager.importFromZipUri(Uri.fromFile(backupZip), isBackupRestore = true) {}
    assertEquals(0, restoreSameResult.importedCount)
    assertEquals(1, restoreSameResult.duplicateCount)
    assertEquals(1, database.trackDao().getTrackCountOnce())

    // Delete track and restore from backup ZIP: must recover favorite & metadata
    database.trackDao().deleteTrackById("track-1")
    audioFile.delete()
    assertEquals(0, database.trackDao().getTrackCountOnce())

    val restoreAfterDelete =
      zipManager.importFromZipUri(Uri.fromFile(backupZip), isBackupRestore = true) {}
    assertEquals(1, restoreAfterDelete.importedCount)
    val restored = database.trackDao().getAllTracksOnce().first()
    assertEquals("Cyber Pulse", restored.title)
    assertTrue(restored.isFavorite)
  }

  @Test
  fun `game mode volume mix and popular game package detection work accurately`() {
    val gamesManager = com.example.games.InstalledGamesManager(context)
    assertTrue(gamesManager.isGameApplication("com.roblox.client", null))
    assertTrue(gamesManager.isGameApplication("com.dts.freefireth", null))
    assertTrue(gamesManager.isGameApplication("com.dts.freefiremax", null))

    val normalState =
      com.example.player.PlayerUiState(
        volume = 0.90f,
        gameModeEnabled = false,
        gameMixVolume = 0.45f,
      )
    assertEquals(0.90f, normalState.effectivePlaybackVolume, 0.001f)

    val gameState = normalState.copy(gameModeEnabled = true)
    assertEquals(0.45f, gameState.effectivePlaybackVolume, 0.001f)
  }

  @Test
  fun `mp4 video import stores video permanently and preserves mediaType in backup`() = runTest {
    val videoFile = File(context.cacheDir, "clip_neon.mp4")
    val fakeMp4Bytes = byteArrayOf(0, 0, 0, 24, 102, 116, 121, 112, 109, 112, 52, 50)
    videoFile.writeBytes(fakeMp4Bytes)

    val importResult =
      zipManager.importIndividualUris(
        uris = listOf(Uri.fromFile(videoFile)),
        isVideoImport = true,
      ) {}

    assertEquals(1, importResult.importedCount)
    val saved = database.trackDao().getAllTracksOnce().first()
    assertEquals(TrackEntity.MEDIA_TYPE_VIDEO, saved.mediaType)
    assertEquals("mp4", saved.extension)
    assertTrue(File(saved.filePath).exists())
    assertTrue(saved.filePath.contains("nexify_music/videos"))

    // Duplicate video import must be skipped
    val dupResult =
      zipManager.importIndividualUris(
        uris = listOf(Uri.fromFile(videoFile)),
        isVideoImport = true,
      ) {}
    assertEquals(0, dupResult.importedCount)
    assertEquals(1, dupResult.duplicateCount)

    // Export and restore must keep MEDIA_TYPE_VIDEO
    val backupZip = File(context.cacheDir, "video_backup.zip")
    val exportResult = zipManager.exportBackupZip(Uri.fromFile(backupZip)) {}
    assertEquals(1, exportResult.importedCount)

    database.trackDao().deleteTrackById(saved.id)
    File(saved.filePath).delete()

    val restoreResult =
      zipManager.importFromZipUri(Uri.fromFile(backupZip), isBackupRestore = true) {}
    assertEquals(1, restoreResult.importedCount)
    val restored = database.trackDao().getAllTracksOnce().first()
    assertEquals(TrackEntity.MEDIA_TYPE_VIDEO, restored.mediaType)
  }
}

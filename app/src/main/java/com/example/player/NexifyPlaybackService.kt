package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NexifyApplication
import com.example.R

class NexifyPlaybackService : Service() {

  private lateinit var mediaSession: MediaSession
  private var isForegroundActive = false

  private val audioEngine: NexifyAudioEngine?
    get() = (application as? NexifyApplication)?.container?.audioEngine

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    mediaSession =
      MediaSession(this, "NexifyMusicSession").apply {
        setCallback(
          object : MediaSession.Callback() {
            override fun onPlay() {
              audioEngine?.togglePlayPause()
            }

            override fun onPause() {
              audioEngine?.pause()
            }

            override fun onSkipToNext() {
              audioEngine?.playNext(fromUserAction = true)
            }

            override fun onSkipToPrevious() {
              audioEngine?.playPrevious()
            }

            override fun onSeekTo(pos: Long) {
              audioEngine?.seekTo(pos)
            }

            override fun onStop() {
              audioEngine?.stopPlaybackAndService()
            }
          }
        )
        isActive = true
      }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_TOGGLE_PLAY_PAUSE -> audioEngine?.togglePlayPause()
      ACTION_NEXT -> audioEngine?.playNext(fromUserAction = true)
      ACTION_PREVIOUS -> audioEngine?.playPrevious()
      ACTION_STOP -> {
        audioEngine?.pause()
        stopForegroundCompat()
        stopSelf()
        return START_NOT_STICKY
      }
    }

    val state = audioEngine?.state?.value
    if (state?.currentTrack == null && state?.isPlaying != true) {
      // Ensure Android doesn't throw ForegroundServiceDidNotStartInTimeException if started from foreground
      val placeholder = buildNotification(state)
      startForegroundCompat(placeholder)
      stopForegroundCompat()
      stopSelf()
      return START_NOT_STICKY
    }

    updateMediaSession(state)
    val notification = buildNotification(state)
    startForegroundCompat(notification)
    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    runCatching {
      mediaSession.isActive = false
      mediaSession.release()
    }
    super.onDestroy()
  }

  private fun startForegroundCompat(notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
    isForegroundActive = true
  }

  private fun stopForegroundCompat() {
    if (isForegroundActive) {
      stopForeground(STOP_FOREGROUND_REMOVE)
      isForegroundActive = false
    } else {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.cancel(NOTIFICATION_ID)
    }
  }

  private fun updateMediaSession(state: PlayerUiState?) {
    val track = state?.currentTrack
    if (track != null) {
      val artBitmap =
        track.coverArtPath?.let { path -> runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
      val metaBuilder =
        MediaMetadata.Builder()
          .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
          .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist)
          .putString(MediaMetadata.METADATA_KEY_ALBUM, track.album)
          .putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs)
      if (artBitmap != null) {
        metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artBitmap)
      }
      mediaSession.setMetadata(metaBuilder.build())
    }

    val pbState =
      if (state?.isPlaying == true) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
    val playbackState =
      PlaybackState.Builder()
        .setActions(
          PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        )
        .setState(pbState, state?.currentPositionMs ?: 0L, 1.0f)
        .build()
    mediaSession.setPlaybackState(playbackState)
  }

  private fun buildNotification(state: PlayerUiState?): Notification {
    val track = state?.currentTrack
    val isPlaying = state?.isPlaying == true
    val gameModeSuffix = if (state?.gameModeEnabled == true) " • Modo Juego" else ""
    val title = track?.title ?: getString(R.string.app_name)
    val subtitle =
      if (track != null) "${track.artist}$gameModeSuffix" else getString(R.string.tagline)

    val launchIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentIntent =
      PendingIntent.getActivity(
        this,
        0,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val prevAction =
      NotificationCompat.Action(
        android.R.drawable.ic_media_previous,
        "Anterior",
        servicePendingIntent(ACTION_PREVIOUS, 1),
      )
    val playPauseAction =
      NotificationCompat.Action(
        if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
        if (isPlaying) "Pausar" else "Reproducir",
        servicePendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 2),
      )
    val nextAction =
      NotificationCompat.Action(
        android.R.drawable.ic_media_next,
        "Siguiente",
        servicePendingIntent(ACTION_NEXT, 3),
      )
    val stopAction =
      NotificationCompat.Action(
        android.R.drawable.ic_menu_close_clear_cancel,
        "Detener",
        servicePendingIntent(ACTION_STOP, 4),
      )

    val largeIcon =
      track?.coverArtPath?.let { path ->
        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
      }

    val builder =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(subtitle)
        .setContentIntent(contentIntent)
        .setOngoing(isPlaying)
        .setOnlyAlertOnce(true)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .addAction(prevAction)
        .addAction(playPauseAction)
        .addAction(nextAction)
        .addAction(stopAction)

    if (largeIcon != null) {
      builder.setLargeIcon(largeIcon)
    }

    val style = Notification.MediaStyle().setMediaSession(mediaSession.sessionToken)
    style.setShowActionsInCompactView(0, 1, 2)
    val platformNotif = builder.build()
    // Apply MediaStyle cleanly on framework Notification.Builder when API >= 26
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(subtitle)
        .setContentIntent(contentIntent)
        .setOngoing(isPlaying)
        .setOnlyAlertOnce(true)
        .setVisibility(Notification.VISIBILITY_PUBLIC)
        .setStyle(style)
        .apply {
          if (largeIcon != null) setLargeIcon(largeIcon)
          addAction(
            Notification.Action.Builder(
                android.R.drawable.ic_media_previous,
                "Anterior",
                servicePendingIntent(ACTION_PREVIOUS, 1),
              )
              .build()
          )
          addAction(
            Notification.Action.Builder(
                if (isPlaying) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play,
                if (isPlaying) "Pausar" else "Reproducir",
                servicePendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 2),
              )
              .build()
          )
          addAction(
            Notification.Action.Builder(
                android.R.drawable.ic_media_next,
                "Siguiente",
                servicePendingIntent(ACTION_NEXT, 3),
              )
              .build()
          )
          addAction(
            Notification.Action.Builder(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Detener",
                servicePendingIntent(ACTION_STOP, 4),
              )
              .build()
          )
        }
        .build()
    } else {
      platformNotif
    }
  }

  private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, NexifyPlaybackService::class.java).apply { this.action = action }
    return PendingIntent.getService(
      this,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "Reproducción en Segundo Plano NEXIFY",
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = "Mantiene la música sonando mientras juegas Roblox, Free Fire y otros juegos"
            setShowBadge(false)
          }
      nm.createNotificationChannel(channel)
    }
  }

  companion object {
    private const val CHANNEL_ID = "nexify_playback_channel"
    private const val NOTIFICATION_ID = 1042

    const val ACTION_UPDATE = "com.example.player.ACTION_UPDATE"
    const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.player.ACTION_TOGGLE_PLAY_PAUSE"
    const val ACTION_NEXT = "com.example.player.ACTION_NEXT"
    const val ACTION_PREVIOUS = "com.example.player.ACTION_PREVIOUS"
    const val ACTION_STOP = "com.example.player.ACTION_STOP"

    fun startOrUpdate(context: Context) {
      val intent = Intent(context, NexifyPlaybackService::class.java).apply {
        action = ACTION_UPDATE
      }
      runCatching { ContextCompat.startForegroundService(context, intent) }
    }

    fun syncNotification(context: Context) {
      val intent = Intent(context, NexifyPlaybackService::class.java).apply {
        action = ACTION_UPDATE
      }
      runCatching { context.startService(intent) }
    }

    fun stopService(context: Context) {
      val intent = Intent(context, NexifyPlaybackService::class.java).apply {
        action = ACTION_STOP
      }
      runCatching { context.stopService(intent) }
    }
  }
}

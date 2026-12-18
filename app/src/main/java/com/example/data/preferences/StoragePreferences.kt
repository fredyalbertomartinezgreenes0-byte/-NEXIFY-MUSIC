package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.nexifyDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "nexify_settings")

enum class RepeatMode {
  OFF,
  ALL,
  ONE,
}

data class PlayerSettings(
  val maxTrackLimit: Int = DEFAULT_INITIAL_TRACK_LIMIT,
  val volume: Float = 0.85f,
  val shuffleEnabled: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.ALL,
  val gameModeEnabled: Boolean = false,
  val gameMixVolume: Float = 0.55f,
  val keepPlayingDuringGameFocus: Boolean = true,
) {
  companion object {
    const val DEFAULT_INITIAL_TRACK_LIMIT = 16
    const val UNLIMITED_TRACKS = -1
  }
}

class StoragePreferences(private val context: Context) {
  private object Keys {
    val MAX_TRACK_LIMIT = intPreferencesKey("max_track_limit")
    val VOLUME = floatPreferencesKey("player_volume")
    val SHUFFLE = booleanPreferencesKey("player_shuffle")
    val REPEAT_MODE = stringPreferencesKey("player_repeat_mode")
    val GAME_MODE_ENABLED = booleanPreferencesKey("game_mode_enabled")
    val GAME_MIX_VOLUME = floatPreferencesKey("game_mix_volume")
    val KEEP_PLAYING_IN_GAME = booleanPreferencesKey("keep_playing_in_game")
  }

  val settingsFlow: Flow<PlayerSettings> =
    context.nexifyDataStore.data.map { prefs ->
      val repeatStr = prefs[Keys.REPEAT_MODE] ?: RepeatMode.ALL.name
      val repeat =
        runCatching { RepeatMode.valueOf(repeatStr) }.getOrDefault(RepeatMode.ALL)
      PlayerSettings(
        maxTrackLimit = prefs[Keys.MAX_TRACK_LIMIT] ?: PlayerSettings.DEFAULT_INITIAL_TRACK_LIMIT,
        volume = (prefs[Keys.VOLUME] ?: 0.85f).coerceIn(0f, 1f),
        shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
        repeatMode = repeat,
        gameModeEnabled = prefs[Keys.GAME_MODE_ENABLED] ?: false,
        gameMixVolume = (prefs[Keys.GAME_MIX_VOLUME] ?: 0.55f).coerceIn(0.05f, 1f),
        keepPlayingDuringGameFocus = prefs[Keys.KEEP_PLAYING_IN_GAME] ?: true,
      )
    }

  suspend fun getMaxTrackLimitOnce(): Int {
    return settingsFlow.first().maxTrackLimit
  }

  suspend fun setMaxTrackLimit(limit: Int) {
    context.nexifyDataStore.edit { it[Keys.MAX_TRACK_LIMIT] = limit }
  }

  suspend fun setVolume(volume: Float) {
    context.nexifyDataStore.edit { it[Keys.VOLUME] = volume.coerceIn(0f, 1f) }
  }

  suspend fun setShuffleEnabled(enabled: Boolean) {
    context.nexifyDataStore.edit { it[Keys.SHUFFLE] = enabled }
  }

  suspend fun setRepeatMode(mode: RepeatMode) {
    context.nexifyDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
  }

  suspend fun setGameModeEnabled(enabled: Boolean) {
    context.nexifyDataStore.edit { it[Keys.GAME_MODE_ENABLED] = enabled }
  }

  suspend fun setGameMixVolume(volume: Float) {
    context.nexifyDataStore.edit { it[Keys.GAME_MIX_VOLUME] = volume.coerceIn(0.05f, 1f) }
  }

  suspend fun setKeepPlayingDuringGameFocus(enabled: Boolean) {
    context.nexifyDataStore.edit { it[Keys.KEEP_PLAYING_IN_GAME] = enabled }
  }
}

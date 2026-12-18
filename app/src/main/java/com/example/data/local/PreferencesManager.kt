package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "dompetku_prefs")

data class AppPreferences(
  val themeKey: String = "pastel",
  val accentHex: String = "",
  val hideBalance: Boolean = false,
  val soundEnabled: Boolean = true,
  val reminderTime: String = "",
  val reminderLastDate: String = "",
  val pinHash: String = "",
  val pinSalt: String = "",
  val pinFailCount: Int = 0,
  val pinLockedUntil: Long = 0L,
  val biometricEnabled: Boolean = false,
  val autoBackupEnabled: Boolean = true,
  val lastAutoBackupAt: Long = 0L,
  val tourDone: Boolean = false,
) {
  val hasPin: Boolean get() = pinHash.isNotEmpty() && pinSalt.isNotEmpty()
}

class PreferencesManager(private val context: Context) {
  private object Keys {
    val THEME = stringPreferencesKey("theme")
    val ACCENT = stringPreferencesKey("accent_hex")
    val HIDE_BAL = booleanPreferencesKey("hide_balance")
    val SOUND = booleanPreferencesKey("sound_enabled")
    val REM_TIME = stringPreferencesKey("reminder_time")
    val REM_LAST = stringPreferencesKey("reminder_last_date")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
    val PIN_FAIL = intPreferencesKey("pin_fail_count")
    val PIN_UNTIL = longPreferencesKey("pin_locked_until")
    val KURS_CACHE = stringPreferencesKey("kurs_cache_json")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
    val LAST_AUTO_BACKUP_AT = longPreferencesKey("last_auto_backup_at")
    val TOUR_DONE = booleanPreferencesKey("tour_done")
  }

  val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
    AppPreferences(
      themeKey = prefs[Keys.THEME] ?: "pastel",
      accentHex = prefs[Keys.ACCENT] ?: "",
      hideBalance = prefs[Keys.HIDE_BAL] ?: false,
      soundEnabled = prefs[Keys.SOUND] ?: true,
      reminderTime = prefs[Keys.REM_TIME] ?: "",
      reminderLastDate = prefs[Keys.REM_LAST] ?: "",
      pinHash = prefs[Keys.PIN_HASH] ?: "",
      pinSalt = prefs[Keys.PIN_SALT] ?: "",
      pinFailCount = prefs[Keys.PIN_FAIL] ?: 0,
      pinLockedUntil = prefs[Keys.PIN_UNTIL] ?: 0L,
      biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
      autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
      lastAutoBackupAt = prefs[Keys.LAST_AUTO_BACKUP_AT] ?: 0L,
      tourDone = prefs[Keys.TOUR_DONE] ?: false,
    )
  }

  suspend fun getCurrent(): AppPreferences = preferencesFlow.first()

  suspend fun setTheme(themeKey: String) {
    context.dataStore.edit { it[Keys.THEME] = themeKey }
  }

  suspend fun setAccentHex(hex: String) {
    context.dataStore.edit { it[Keys.ACCENT] = hex }
  }

  suspend fun setHideBalance(hide: Boolean) {
    context.dataStore.edit { it[Keys.HIDE_BAL] = hide }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SOUND] = enabled }
  }

  suspend fun setReminderTime(time: String) {
    context.dataStore.edit { it[Keys.REM_TIME] = time }
  }

  suspend fun setReminderLastDate(date: String) {
    context.dataStore.edit { it[Keys.REM_LAST] = date }
  }

  suspend fun setPin(salt: String, hash: String) {
    context.dataStore.edit {
      it[Keys.PIN_SALT] = salt
      it[Keys.PIN_HASH] = hash
      it[Keys.PIN_FAIL] = 0
      it[Keys.PIN_UNTIL] = 0L
    }
  }

  suspend fun clearPin() {
    context.dataStore.edit {
      it[Keys.PIN_SALT] = ""
      it[Keys.PIN_HASH] = ""
      it[Keys.PIN_FAIL] = 0
      it[Keys.PIN_UNTIL] = 0L
      it[Keys.BIOMETRIC_ENABLED] = false
    }
  }

  suspend fun setPinLockout(failCount: Int, lockedUntilMillis: Long) {
    context.dataStore.edit {
      it[Keys.PIN_FAIL] = failCount
      it[Keys.PIN_UNTIL] = lockedUntilMillis
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setAutoBackupEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
  }

  suspend fun setLastAutoBackupAt(millis: Long) {
    context.dataStore.edit { it[Keys.LAST_AUTO_BACKUP_AT] = millis }
  }

  suspend fun setTourDone(done: Boolean) {
    context.dataStore.edit { it[Keys.TOUR_DONE] = done }
  }

  suspend fun saveKursCache(json: String) {
    context.dataStore.edit { it[Keys.KURS_CACHE] = json }
  }

  suspend fun loadKursCache(): String? = context.dataStore.data.first()[Keys.KURS_CACHE]
}

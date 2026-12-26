package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.security.CryptoHelper
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.urosnapDataStore: DataStore<Preferences> by preferencesDataStore(name = "urosnap_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScale: Float = 1.0f,
    val aiConsentGranted: Boolean = false,
    val pinLockEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val autoLockDelaySeconds: Int = 0,
    val hideInRecents: Boolean = true,
    val appLanguage: String = "fr",
    val patientName: String = "",
    val patientBirthDate: String = "",
    val doctorName: String = "",
    val nightStartHour: Int = 22,
    val nightEndHour: Int = 7,
    val demoSeededOnce: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val AI_CONSENT = booleanPreferencesKey("ai_consent_granted")
        val PIN_ENABLED = booleanPreferencesKey("pin_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_delay_seconds")
        val HIDE_IN_RECENTS = booleanPreferencesKey("hide_in_recents")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val PATIENT_NAME = stringPreferencesKey("patient_name_enc")
        val PATIENT_DOB = stringPreferencesKey("patient_dob_enc")
        val DOCTOR_NAME = stringPreferencesKey("doctor_name_enc")
        val NIGHT_START = intPreferencesKey("night_start_hour")
        val NIGHT_END = intPreferencesKey("night_end_hour")
        val DEMO_SEEDED = booleanPreferencesKey("demo_seeded_once")
    }

    val preferences: Flow<UserPreferences> = context.urosnapDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            aiConsentGranted = prefs[Keys.AI_CONSENT] ?: false,
            pinLockEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            autoLockDelaySeconds = prefs[Keys.AUTO_LOCK_SECONDS] ?: 0,
            hideInRecents = prefs[Keys.HIDE_IN_RECENTS] ?: true,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "fr",
            patientName = CryptoHelper.decrypt(prefs[Keys.PATIENT_NAME]).orEmpty(),
            patientBirthDate = CryptoHelper.decrypt(prefs[Keys.PATIENT_DOB]).orEmpty(),
            doctorName = CryptoHelper.decrypt(prefs[Keys.DOCTOR_NAME]).orEmpty(),
            nightStartHour = prefs[Keys.NIGHT_START] ?: 22,
            nightEndHour = prefs[Keys.NIGHT_END] ?: 7,
            demoSeededOnce = prefs[Keys.DEMO_SEEDED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.urosnapDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTextScale(scale: Float) {
        context.urosnapDataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.9f, 1.4f) }
    }

    suspend fun setAiConsent(granted: Boolean) {
        context.urosnapDataStore.edit { it[Keys.AI_CONSENT] = granted }
    }

    suspend fun setAutoLockDelaySeconds(seconds: Int) {
        context.urosnapDataStore.edit { it[Keys.AUTO_LOCK_SECONDS] = seconds.coerceIn(0, 600) }
    }

    suspend fun setHideInRecents(enabled: Boolean) {
        context.urosnapDataStore.edit { it[Keys.HIDE_IN_RECENTS] = enabled }
    }

    suspend fun setAppLanguage(langTag: String) {
        context.urosnapDataStore.edit { it[Keys.APP_LANGUAGE] = langTag }
    }

    suspend fun setPin(pin: String) {
        val salt = CryptoHelper.generateSaltBase64()
        val hash = CryptoHelper.hashPin(pin, salt)
        context.urosnapDataStore.edit {
            it[Keys.PIN_SALT] = salt
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_ENABLED] = true
        }
    }

    suspend fun disablePin() {
        context.urosnapDataStore.edit {
            it[Keys.PIN_ENABLED] = false
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
        }
    }

    suspend fun savePatientIdentity(name: String, birthDate: String, doctorName: String) {
        context.urosnapDataStore.edit {
            it[Keys.PATIENT_NAME] = CryptoHelper.encrypt(name.trim()).orEmpty()
            it[Keys.PATIENT_DOB] = CryptoHelper.encrypt(birthDate.trim()).orEmpty()
            it[Keys.DOCTOR_NAME] = CryptoHelper.encrypt(doctorName.trim()).orEmpty()
        }
    }

    suspend fun setNightHours(startHour: Int, endHour: Int) {
        context.urosnapDataStore.edit {
            it[Keys.NIGHT_START] = startHour.coerceIn(18, 23)
            it[Keys.NIGHT_END] = endHour.coerceIn(4, 10)
        }
    }

    suspend fun markDemoSeeded() {
        context.urosnapDataStore.edit { it[Keys.DEMO_SEEDED] = true }
    }

    suspend fun clearAllPersonalData() {
        context.urosnapDataStore.edit {
            it.clear()
            // Keep demoSeededOnce = true so wiped diary stays cleanly empty
            it[Keys.DEMO_SEEDED] = true
        }
    }
}

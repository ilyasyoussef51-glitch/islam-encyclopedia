package com.islamencyclopedia.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "islam_encyclopedia_prefs")

data class UserPrefs(
    val themeMode: String = "system", // system, light, dark
    val fontScale: Float = 1.0f,
    val language: String = "ar", // ar, fr, en
    val lastReadSurah: Int = 1,
    val lastReadAyah: Int = 1,
    val quranRiwayah: String = "warsh", // warsh, hafs
    val selectedReciter: String = "ar.alafasy",
    val selectedWarshReciter: String = "warsh.kazabri",
    val lastWarshPage: Int = 1,
    val tajweedColorsEnabled: Boolean = true,
    val showMushafMargin: Boolean = true,
    val selectedTafsir: String = "ar-tafsir-muyassar",
    val calculationMethod: String = "MOROCCO_HABOUS",
    val asrJuristic: String = "STANDARD",
    val cityName: String = "الرباط",
    val latitude: Double = 34.0209,
    val longitude: Double = -6.8416,
    val timeZoneId: String = "Africa/Casablanca",
    val hijriOffset: Int = 0,
    val notifyFajr: Boolean = true,
    val notifyDhuhr: Boolean = true,
    val notifyAsr: Boolean = true,
    val notifyMaghrib: Boolean = true,
    val notifyIsha: Boolean = true,
    val dailyRemindersEnabled: Boolean = true,
    val tasbihCount: Int = 0,
    val tasbihTotalLifetime: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPreset: String = "سبحان الله",
    val userName: String = "",
    val userEmail: String = "",
    val lastSyncEpoch: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val LANGUAGE = stringPreferencesKey("language")
        val LAST_READ_SURAH = intPreferencesKey("last_read_surah")
        val LAST_READ_AYAH = intPreferencesKey("last_read_ayah")
        val QURAN_RIWAYAH = stringPreferencesKey("quran_riwayah")
        val SELECTED_RECITER = stringPreferencesKey("selected_reciter")
        val SELECTED_WARSH_RECITER = stringPreferencesKey("selected_warsh_reciter")
        val LAST_WARSH_PAGE = intPreferencesKey("last_warsh_page")
        val TAJWEED_COLORS = booleanPreferencesKey("tajweed_colors_enabled")
        val SHOW_MUSHAF_MARGIN = booleanPreferencesKey("show_mushaf_margin")
        val SELECTED_TAFSIR = stringPreferencesKey("selected_tafsir")
        val CALC_METHOD = stringPreferencesKey("calc_method")
        val ASR_JURISTIC = stringPreferencesKey("asr_juristic")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val NOTIFY_FAJR = booleanPreferencesKey("notify_fajr")
        val NOTIFY_DHUHR = booleanPreferencesKey("notify_dhuhr")
        val NOTIFY_ASR = booleanPreferencesKey("notify_asr")
        val NOTIFY_MAGHRIB = booleanPreferencesKey("notify_maghrib")
        val NOTIFY_ISHA = booleanPreferencesKey("notify_isha")
        val DAILY_REMINDERS = booleanPreferencesKey("daily_reminders")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TOTAL = intPreferencesKey("tasbih_total_lifetime")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_PRESET = stringPreferencesKey("tasbih_preset")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val LAST_SYNC_EPOCH = longPreferencesKey("last_sync_epoch")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            themeMode = p[Keys.THEME_MODE] ?: "system",
            fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
            language = p[Keys.LANGUAGE] ?: "ar",
            lastReadSurah = p[Keys.LAST_READ_SURAH] ?: 1,
            lastReadAyah = p[Keys.LAST_READ_AYAH] ?: 1,
            quranRiwayah = p[Keys.QURAN_RIWAYAH] ?: "warsh",
            selectedReciter = p[Keys.SELECTED_RECITER] ?: "ar.alafasy",
            selectedWarshReciter = p[Keys.SELECTED_WARSH_RECITER] ?: "warsh.kazabri",
            lastWarshPage = p[Keys.LAST_WARSH_PAGE] ?: 1,
            tajweedColorsEnabled = p[Keys.TAJWEED_COLORS] ?: true,
            showMushafMargin = p[Keys.SHOW_MUSHAF_MARGIN] ?: true,
            selectedTafsir = p[Keys.SELECTED_TAFSIR] ?: "ar-tafsir-muyassar",
            calculationMethod = p[Keys.CALC_METHOD] ?: "MOROCCO_HABOUS",
            asrJuristic = p[Keys.ASR_JURISTIC] ?: "STANDARD",
            cityName = p[Keys.CITY_NAME] ?: "الرباط",
            latitude = p[Keys.LATITUDE] ?: 34.0209,
            longitude = p[Keys.LONGITUDE] ?: -6.8416,
            timeZoneId = p[Keys.TIMEZONE_ID] ?: "Africa/Casablanca",
            hijriOffset = p[Keys.HIJRI_OFFSET] ?: 0,
            notifyFajr = p[Keys.NOTIFY_FAJR] ?: true,
            notifyDhuhr = p[Keys.NOTIFY_DHUHR] ?: true,
            notifyAsr = p[Keys.NOTIFY_ASR] ?: true,
            notifyMaghrib = p[Keys.NOTIFY_MAGHRIB] ?: true,
            notifyIsha = p[Keys.NOTIFY_ISHA] ?: true,
            dailyRemindersEnabled = p[Keys.DAILY_REMINDERS] ?: true,
            tasbihCount = p[Keys.TASBIH_COUNT] ?: 0,
            tasbihTotalLifetime = p[Keys.TASBIH_TOTAL] ?: 0,
            tasbihTarget = p[Keys.TASBIH_TARGET] ?: 33,
            tasbihPreset = p[Keys.TASBIH_PRESET] ?: "سبحان الله",
            userName = p[Keys.USER_NAME] ?: "",
            userEmail = p[Keys.USER_EMAIL] ?: "",
            lastSyncEpoch = p[Keys.LAST_SYNC_EPOCH] ?: 0L
        )
    }

    suspend fun setThemeMode(mode: String) = context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    suspend fun setFontScale(scale: Float) = context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.6f) }
    suspend fun setLanguage(lang: String) = context.dataStore.edit { it[Keys.LANGUAGE] = lang }
    suspend fun setLastRead(surah: Int, ayah: Int) = context.dataStore.edit {
        it[Keys.LAST_READ_SURAH] = surah
        it[Keys.LAST_READ_AYAH] = ayah
    }
    suspend fun setQuranRiwayah(riwayah: String) = context.dataStore.edit { it[Keys.QURAN_RIWAYAH] = riwayah }
    suspend fun setReciter(reciter: String) = context.dataStore.edit { it[Keys.SELECTED_RECITER] = reciter }
    suspend fun setWarshReciter(reciter: String) = context.dataStore.edit { it[Keys.SELECTED_WARSH_RECITER] = reciter }
    suspend fun setLastWarshPage(page: Int) = context.dataStore.edit { it[Keys.LAST_WARSH_PAGE] = page.coerceIn(1, 604) }
    suspend fun setTajweedColorsEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.TAJWEED_COLORS] = enabled }
    suspend fun setShowMushafMargin(show: Boolean) = context.dataStore.edit { it[Keys.SHOW_MUSHAF_MARGIN] = show }
    suspend fun setSelectedTafsir(key: String) = context.dataStore.edit { it[Keys.SELECTED_TAFSIR] = key }
    suspend fun setCalculationMethod(id: String) = context.dataStore.edit { it[Keys.CALC_METHOD] = id }
    suspend fun setAsrJuristic(id: String) = context.dataStore.edit { it[Keys.ASR_JURISTIC] = id }
    suspend fun setLocation(name: String, lat: Double, lon: Double, tz: String) = context.dataStore.edit {
        it[Keys.CITY_NAME] = name
        it[Keys.LATITUDE] = lat
        it[Keys.LONGITUDE] = lon
        it[Keys.TIMEZONE_ID] = tz
    }
    suspend fun setHijriOffset(offset: Int) = context.dataStore.edit { it[Keys.HIJRI_OFFSET] = offset.coerceIn(-2, 2) }
    suspend fun setPrayerNotification(prayerKey: String, enabled: Boolean) = context.dataStore.edit {
        when (prayerKey) {
            "fajr" -> it[Keys.NOTIFY_FAJR] = enabled
            "dhuhr" -> it[Keys.NOTIFY_DHUHR] = enabled
            "asr" -> it[Keys.NOTIFY_ASR] = enabled
            "maghrib" -> it[Keys.NOTIFY_MAGHRIB] = enabled
            "isha" -> it[Keys.NOTIFY_ISHA] = enabled
        }
    }
    suspend fun setDailyReminders(enabled: Boolean) = context.dataStore.edit { it[Keys.DAILY_REMINDERS] = enabled }
    suspend fun updateTasbih(count: Int, total: Int, target: Int, preset: String) = context.dataStore.edit {
        it[Keys.TASBIH_COUNT] = count
        it[Keys.TASBIH_TOTAL] = total
        it[Keys.TASBIH_TARGET] = target
        it[Keys.TASBIH_PRESET] = preset
    }
    suspend fun setUserProfile(name: String, email: String) = context.dataStore.edit {
        it[Keys.USER_NAME] = name
        it[Keys.USER_EMAIL] = email
    }
    suspend fun setLastSyncEpoch(epoch: Long) = context.dataStore.edit {
        it[Keys.LAST_SYNC_EPOCH] = epoch
    }
}

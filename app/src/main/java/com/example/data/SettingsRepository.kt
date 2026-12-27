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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.gioAmLichDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "gio_am_lich_prefs"
)

/**
 * Offline DataStore Preferences repository for user settings and the 8 most recent announcement logs.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val IS_24_HOUR_DISPLAY = booleanPreferencesKey("is_24_hour_display")
        val AUTO_ANNOUNCE_ENABLED = booleanPreferencesKey("auto_announce_enabled")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val SPEECH_STYLE = stringPreferencesKey("speech_style")
        val INCLUDE_LUNAR_HOUR = booleanPreferencesKey("include_lunar_hour")
        val INCLUDE_LUNAR_DATE_TOP_HOUR = booleanPreferencesKey("include_lunar_date_top_hour")
        val CHIME_STYLE = stringPreferencesKey("chime_style")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val USE_ALARM_STREAM = booleanPreferencesKey("use_alarm_stream")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_START_MINUTE = intPreferencesKey("quiet_start_minute")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val QUIET_END_MINUTE = intPreferencesKey("quiet_end_minute")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val RECENT_LOGS = stringPreferencesKey("recent_logs_v1")
    }

    val settingsFlow: Flow<AppSettings> = context.gioAmLichDataStore.data.map { prefs ->
        mapToSettings(prefs)
    }

    val logsFlow: Flow<List<AnnouncementLogEntry>> = context.gioAmLichDataStore.data.map { prefs ->
        decodeLogs(prefs[Keys.RECENT_LOGS].orEmpty())
    }

    suspend fun getCurrentSettings(): AppSettings {
        return mapToSettings(context.gioAmLichDataStore.data.first())
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.gioAmLichDataStore.edit { prefs ->
            val current = mapToSettings(prefs)
            val updated = transform(current)
            prefs[Keys.IS_24_HOUR_DISPLAY] = updated.is24HourDisplay
            prefs[Keys.AUTO_ANNOUNCE_ENABLED] = updated.autoAnnounceEnabled
            prefs[Keys.INTERVAL_MINUTES] = updated.intervalOption.minutes
            prefs[Keys.SPEECH_STYLE] = updated.speechStyle.key
            prefs[Keys.INCLUDE_LUNAR_HOUR] = updated.includeLunarHour
            prefs[Keys.INCLUDE_LUNAR_DATE_TOP_HOUR] = updated.includeLunarDateOnTopHour
            prefs[Keys.CHIME_STYLE] = updated.chimeStyle.key
            prefs[Keys.SPEECH_RATE] = updated.speechRate.coerceIn(0.6f, 1.6f)
            prefs[Keys.USE_ALARM_STREAM] = updated.useAlarmStream
            prefs[Keys.QUIET_HOURS_ENABLED] = updated.quietHoursEnabled
            prefs[Keys.QUIET_START_HOUR] = updated.quietStartHour.coerceIn(0, 23)
            prefs[Keys.QUIET_START_MINUTE] = updated.quietStartMinute.coerceIn(0, 59)
            prefs[Keys.QUIET_END_HOUR] = updated.quietEndHour.coerceIn(0, 23)
            prefs[Keys.QUIET_END_MINUTE] = updated.quietEndMinute.coerceIn(0, 59)
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.THEME_MODE] = updated.themeMode.key
        }
    }

    suspend fun appendLog(entry: AnnouncementLogEntry) {
        context.gioAmLichDataStore.edit { prefs ->
            val existing = decodeLogs(prefs[Keys.RECENT_LOGS].orEmpty())
            val updated = (listOf(entry) + existing).take(MAX_LOGS)
            prefs[Keys.RECENT_LOGS] = encodeLogs(updated)
        }
    }

    suspend fun clearLogs() {
        context.gioAmLichDataStore.edit { prefs ->
            prefs[Keys.RECENT_LOGS] = ""
        }
    }

    private fun mapToSettings(prefs: Preferences): AppSettings {
        return AppSettings(
            is24HourDisplay = prefs[Keys.IS_24_HOUR_DISPLAY] ?: true,
            autoAnnounceEnabled = prefs[Keys.AUTO_ANNOUNCE_ENABLED] ?: false,
            intervalOption = IntervalOption.fromMinutes(prefs[Keys.INTERVAL_MINUTES] ?: 15),
            speechStyle = SpeechStyle.fromKey(prefs[Keys.SPEECH_STYLE]),
            includeLunarHour = prefs[Keys.INCLUDE_LUNAR_HOUR] ?: true,
            includeLunarDateOnTopHour = prefs[Keys.INCLUDE_LUNAR_DATE_TOP_HOUR] ?: true,
            chimeStyle = ChimeStyle.fromKey(prefs[Keys.CHIME_STYLE]),
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 1.0f).coerceIn(0.6f, 1.6f),
            useAlarmStream = prefs[Keys.USE_ALARM_STREAM] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartHour = prefs[Keys.QUIET_START_HOUR] ?: 22,
            quietStartMinute = prefs[Keys.QUIET_START_MINUTE] ?: 0,
            quietEndHour = prefs[Keys.QUIET_END_HOUR] ?: 6,
            quietEndMinute = prefs[Keys.QUIET_END_MINUTE] ?: 0,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME_MODE])
        )
    }

    companion object {
        const val MAX_LOGS = 8
        private const val ENTRY_SEP = "\u001E"
        private const val FIELD_SEP = "\u001F"

        internal fun encodeLogs(entries: List<AnnouncementLogEntry>): String {
            return entries.take(MAX_LOGS).joinToString(ENTRY_SEP) { e ->
                val cleanTrigger = e.triggerLabel.replace(ENTRY_SEP, " ").replace(FIELD_SEP, " ")
                val cleanText = e.spokenText.replace(ENTRY_SEP, " ").replace(FIELD_SEP, " ")
                listOf(
                    e.timestampMillis.toString(),
                    e.formattedTime,
                    cleanTrigger,
                    cleanText,
                    e.success.toString()
                ).joinToString(FIELD_SEP)
            }
        }

        internal fun decodeLogs(raw: String): List<AnnouncementLogEntry> {
            if (raw.isBlank()) return emptyList()
            return raw.split(ENTRY_SEP).mapNotNull { row ->
                val fields = row.split(FIELD_SEP)
                if (fields.size < 5) return@mapNotNull null
                val ts = fields[0].toLongOrNull() ?: return@mapNotNull null
                AnnouncementLogEntry(
                    timestampMillis = ts,
                    formattedTime = fields[1],
                    triggerLabel = fields[2],
                    spokenText = fields[3],
                    success = fields[4].toBooleanStrictOrNull() ?: true
                )
            }.take(MAX_LOGS)
        }
    }
}

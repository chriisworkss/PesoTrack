package com.chriisworkss.pesotrack.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.preferences by preferencesDataStore("settings")
enum class ThemeMode { System, Light, Dark }
enum class Relock { Immediate, OneMinute, FiveMinutes }
data class Settings(val theme: ThemeMode = ThemeMode.System, val code: Boolean = false,
    val monday: Boolean = true, val reminders: Boolean = false, val biometric: Boolean = false,
    val relock: Relock = Relock.Immediate, val pin: Boolean = false)

class SettingsRepository(context: Context) {
    private val store = context.preferences
    private val theme = stringPreferencesKey("theme")
    private val code = booleanPreferencesKey("currency_code")
    private val monday = booleanPreferencesKey("monday")
    private val reminders = booleanPreferencesKey("reminders")
    private val biometric = booleanPreferencesKey("biometric")
    private val relock = stringPreferencesKey("relock")

    fun values(pin: Boolean) = store.data.map {
        Settings(ThemeMode.entries.firstOrNull { mode -> mode.name == it[theme] } ?: ThemeMode.System,
            it[code] ?: false, it[monday] ?: true, it[reminders] ?: false, it[biometric] ?: false,
            Relock.entries.firstOrNull { mode -> mode.name == it[relock] } ?: Relock.Immediate, pin)
    }
    suspend fun save(value: Settings) {
        store.edit {
            it[theme] = value.theme.name; it[code] = value.code; it[monday] = value.monday
            it[reminders] = value.reminders; it[biometric] = value.biometric; it[relock] = value.relock.name
        }
    }
}

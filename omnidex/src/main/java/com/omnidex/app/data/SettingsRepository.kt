package com.omnidex.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * Non-secret user preferences (themes, layout, interaction).
 * Stored as a single JSON string; the vault's encrypted store is untouched.
 */
class SettingsRepository private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    val current: AppSettings get() = _settings.value

    /** Conflated background writer so slider drags don't encode JSON per frame. */
    private val writes = kotlinx.coroutines.channels.Channel<String>(
        kotlinx.coroutines.channels.Channel.CONFLATED
    )
    private val writeScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )

    init {
        writeScope.launch {
            for (raw in writes) {
                if (raw == CLEAR_MARKER) {
                    prefs.edit().clear().apply()
                } else {
                    prefs.edit().putString(KEY, raw).apply()
                }
            }
        }
    }

    private fun load(): AppSettings {
        val raw = prefs.getString(KEY, null) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        if (next == _settings.value) return
        _settings.value = next
        // Encoding happens on the writer thread, not in the frame that changed it.
        writes.trySend(json.encodeToString(next))
    }

    fun set(next: AppSettings) = update { next }

    /** Wipes every UI preference; used by "Reset vault". */
    fun reset() {
        _settings.value = AppSettings()
        // Queued snapshots are dropped, and the clear runs after any in-flight write.
        writes.trySend(CLEAR_MARKER)
    }

    companion object {
        private const val PREFS = "ipafetch_settings"
        private const val KEY = "settings_json"
        private const val CLEAR_MARKER = "\u0000clear"

        @Volatile
        private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(context).also { instance = it }
            }
    }
}

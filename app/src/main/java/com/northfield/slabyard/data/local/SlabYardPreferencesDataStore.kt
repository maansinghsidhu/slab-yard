package com.northfield.slabyard.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.northfield.slabyard.domain.model.SlabElementInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.slabYardDataStore: DataStore<Preferences> by preferencesDataStore(name = "slabyard_prefs")

data class SlabYardUserPreferences(
    val activeProjectId: String = DEFAULT_PROJECT_ID,
    val activeClipboardInput: SlabElementInput = SlabElementInput(),
    val useDynamicColor: Boolean = false,
    val darkThemeOverride: Boolean? = null,
    val companyName: String = "Northfield Concrete & Flatwork",
    val companyLicense: String = "LIC #CA-884120",
    val bidTerms: String = "Includes form, rebar tie, 4000 PSI placement & broom finish. Pump fee billed if >150 ft.",
    val isDebugPreviewPro: Boolean = false,
    val pourTimerEndEpochMs: Long = 0L,
    val pourTimerTruckIndex: Int = 1,
) {
    companion object {
        const val DEFAULT_PROJECT_ID = "default-job-site"
    }
}

class SlabYardPreferencesDataStore(context: Context) {
    private val dataStore = context.applicationContext.slabYardDataStore
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private object Keys {
        val activeProjectId = stringPreferencesKey("active_project_id")
        val activeClipboardJson = stringPreferencesKey("active_clipboard_json")
        val useDynamicColor = booleanPreferencesKey("use_dynamic_color")
        val darkThemeMode = stringPreferencesKey("dark_theme_mode")
        val companyName = stringPreferencesKey("company_name")
        val companyLicense = stringPreferencesKey("company_license")
        val bidTerms = stringPreferencesKey("bid_terms")
        val isDebugPreviewPro = booleanPreferencesKey("is_debug_preview_pro")
        val pourTimerEndEpochMs = longPreferencesKey("pour_timer_end_epoch_ms")
        val pourTimerTruckIndex = longPreferencesKey("pour_timer_truck_index")
    }

    val preferencesFlow: Flow<SlabYardUserPreferences> =
        dataStore.data
            .map { prefs -> prefs.toModel() }
            .flowOn(Dispatchers.IO)

    suspend fun getSnapshot(): SlabYardUserPreferences =
        withContext(Dispatchers.IO) {
            dataStore.data.first().toModel()
        }

    suspend fun saveActiveClipboard(input: SlabElementInput) {
        withContext(Dispatchers.IO) {
            val encoded = json.encodeToString(input)
            dataStore.edit { it[Keys.activeClipboardJson] = encoded }
        }
    }

    suspend fun setActiveProjectId(projectId: String) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.activeProjectId] = projectId }
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.useDynamicColor] = enabled }
        }
    }

    suspend fun setDarkThemeOverride(dark: Boolean?) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                when (dark) {
                    null -> prefs.remove(Keys.darkThemeMode)
                    true -> prefs[Keys.darkThemeMode] = "dark"
                    false -> prefs[Keys.darkThemeMode] = "light"
                }
            }
        }
    }

    suspend fun setDebugPreviewPro(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            dataStore.edit { it[Keys.isDebugPreviewPro] = enabled }
        }
    }

    suspend fun saveLetterhead(
        companyName: String,
        companyLicense: String,
        bidTerms: String,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                prefs[Keys.companyName] = companyName.take(80)
                prefs[Keys.companyLicense] = companyLicense.take(40)
                prefs[Keys.bidTerms] = bidTerms.take(280)
            }
        }
    }

    suspend fun savePourTimer(
        endEpochMs: Long,
        truckIndex: Int,
    ) {
        withContext(Dispatchers.IO) {
            dataStore.edit { prefs ->
                prefs[Keys.pourTimerEndEpochMs] = endEpochMs
                prefs[Keys.pourTimerTruckIndex] = truckIndex.toLong()
            }
        }
    }

    private fun Preferences.toModel(): SlabYardUserPreferences {
        val rawClipboard = this[Keys.activeClipboardJson]
        val parsedClipboard =
            if (rawClipboard.isNullOrBlank()) {
                SlabElementInput()
            } else {
                runCatching { json.decodeFromString<SlabElementInput>(rawClipboard) }
                    .getOrDefault(SlabElementInput())
            }
        val darkOverride =
            when (this[Keys.darkThemeMode]) {
                "dark" -> true
                "light" -> false
                else -> null
            }
        return SlabYardUserPreferences(
            activeProjectId = this[Keys.activeProjectId] ?: SlabYardUserPreferences.DEFAULT_PROJECT_ID,
            activeClipboardInput = parsedClipboard,
            useDynamicColor = this[Keys.useDynamicColor] ?: false,
            darkThemeOverride = darkOverride,
            companyName = this[Keys.companyName] ?: "Northfield Concrete & Flatwork",
            companyLicense = this[Keys.companyLicense] ?: "LIC #CA-884120",
            bidTerms =
                this[Keys.bidTerms]
                    ?: "Includes form, rebar tie, 4000 PSI placement & broom finish. Pump fee billed if >150 ft.",
            isDebugPreviewPro = this[Keys.isDebugPreviewPro] ?: false,
            pourTimerEndEpochMs = this[Keys.pourTimerEndEpochMs] ?: 0L,
            pourTimerTruckIndex = (this[Keys.pourTimerTruckIndex] ?: 1L).toInt().coerceAtLeast(1),
        )
    }
}

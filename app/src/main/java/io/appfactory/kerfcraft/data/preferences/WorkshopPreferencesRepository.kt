package io.appfactory.kerfcraft.data.preferences

import android.content.Context
import androidx.annotation.StringRes
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Birch Light"),
    DARK("Shou-Sugi-Ban Dark"),
    ;

    @get:StringRes
    val labelRes: Int
        get() = when (this) {
            SYSTEM -> R.string.theme_system
            LIGHT -> R.string.theme_light
            DARK -> R.string.theme_dark
        }
}

data class WorkshopPreferences(
    val unitSystem: UnitSystem = UnitSystem.IMPERIAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val defaultKerfMm: Double = 3.175,
    val defaultEdgeTrimMm: Double = 6.35,
    val defaultGrainLock: GrainDirection = GrainDirection.NONE,
    val useOffcutsFirst: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val activeProjectId: Long = 1L,
    val onboardingDismissed: Boolean = false,
)

private val Context.workshopPrefsDataStore by preferencesDataStore(
    name = "kerf_craft_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal object WorkshopPrefKeys {
    val UNIT_SYSTEM = stringPreferencesKey("unit_system")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    val DEFAULT_KERF_MM = doublePreferencesKey("default_kerf_mm")
    val DEFAULT_TRIM_MM = doublePreferencesKey("default_trim_mm")
    val DEFAULT_GRAIN = stringPreferencesKey("default_grain")
    val USE_OFFCUTS_FIRST = booleanPreferencesKey("use_offcuts_first")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val ACTIVE_PROJECT_ID = longPreferencesKey("active_project_id")
    val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
}

class WorkshopPreferencesRepository(internal val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.workshopPrefsDataStore)

    val preferences: Flow<WorkshopPreferences> =
        dataStore.data
            .catch { err ->
                if (err is IOException) emit(emptyPreferences()) else throw err
            }
            .map { prefs ->
                WorkshopPreferences(
                    unitSystem =
                    runCatching { UnitSystem.valueOf(prefs[WorkshopPrefKeys.UNIT_SYSTEM] ?: UnitSystem.IMPERIAL.name) }
                        .getOrDefault(UnitSystem.IMPERIAL),
                    themeMode =
                    runCatching { ThemeMode.valueOf(prefs[WorkshopPrefKeys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
                        .getOrDefault(ThemeMode.SYSTEM),
                    dynamicColor = prefs[WorkshopPrefKeys.DYNAMIC_COLOR] ?: false,
                    defaultKerfMm = prefs[WorkshopPrefKeys.DEFAULT_KERF_MM] ?: 3.175,
                    defaultEdgeTrimMm = prefs[WorkshopPrefKeys.DEFAULT_TRIM_MM] ?: 6.35,
                    defaultGrainLock =
                    runCatching {
                        GrainDirection.valueOf(prefs[WorkshopPrefKeys.DEFAULT_GRAIN] ?: GrainDirection.NONE.name)
                    }.getOrDefault(GrainDirection.NONE),
                    useOffcutsFirst = prefs[WorkshopPrefKeys.USE_OFFCUTS_FIRST] ?: false,
                    hapticsEnabled = prefs[WorkshopPrefKeys.HAPTICS_ENABLED] ?: true,
                    activeProjectId = prefs[WorkshopPrefKeys.ACTIVE_PROJECT_ID] ?: 1L,
                    onboardingDismissed = prefs[WorkshopPrefKeys.ONBOARDING_DISMISSED] ?: false,
                )
            }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { it[WorkshopPrefKeys.UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[WorkshopPrefKeys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[WorkshopPrefKeys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDefaultKerfMm(kerfMm: Double) {
        dataStore.edit { it[WorkshopPrefKeys.DEFAULT_KERF_MM] = kerfMm.coerceIn(0.0, 12.7) }
    }

    suspend fun setDefaultEdgeTrimMm(trimMm: Double) {
        dataStore.edit { it[WorkshopPrefKeys.DEFAULT_TRIM_MM] = trimMm.coerceIn(0.0, 50.0) }
    }

    suspend fun setDefaultGrainLock(grain: GrainDirection) {
        dataStore.edit { it[WorkshopPrefKeys.DEFAULT_GRAIN] = grain.name }
    }

    suspend fun setUseOffcutsFirst(enabled: Boolean) {
        dataStore.edit { it[WorkshopPrefKeys.USE_OFFCUTS_FIRST] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[WorkshopPrefKeys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setActiveProjectId(projectId: Long) {
        dataStore.edit { it[WorkshopPrefKeys.ACTIVE_PROJECT_ID] = projectId }
    }

    suspend fun dismissOnboarding() {
        dataStore.edit { it[WorkshopPrefKeys.ONBOARDING_DISMISSED] = true }
    }
}

suspend fun WorkshopPreferencesRepository.applyCloudPreferences(map: Map<String, String>) {
    dataStore.edit { prefs ->
        map["unitSystem"]?.let { raw ->
            runCatching { UnitSystem.valueOf(raw) }.getOrNull()?.let { prefs[WorkshopPrefKeys.UNIT_SYSTEM] = it.name }
        }
        map["themeMode"]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()?.let { prefs[WorkshopPrefKeys.THEME_MODE] = it.name }
        }
        map["dynamicColor"]?.toBooleanStrictOrNull()?.let { prefs[WorkshopPrefKeys.DYNAMIC_COLOR] = it }
        map["hapticsEnabled"]?.toBooleanStrictOrNull()?.let { prefs[WorkshopPrefKeys.HAPTICS_ENABLED] = it }
        map["useOffcutsFirst"]?.toBooleanStrictOrNull()?.let { prefs[WorkshopPrefKeys.USE_OFFCUTS_FIRST] = it }
        map["defaultKerfMm"]?.toDoubleOrNull()?.let {
            if (it.isFinite()) prefs[WorkshopPrefKeys.DEFAULT_KERF_MM] = it.coerceIn(0.0, 12.7)
        }
        map["defaultEdgeTrimMm"]?.toDoubleOrNull()?.let {
            if (it.isFinite()) prefs[WorkshopPrefKeys.DEFAULT_TRIM_MM] = it.coerceIn(0.0, 50.0)
        }
        map["defaultGrainLock"]?.let { raw ->
            runCatching { GrainDirection.valueOf(raw) }
                .getOrNull()
                ?.let { prefs[WorkshopPrefKeys.DEFAULT_GRAIN] = it.name }
        }
    }
}

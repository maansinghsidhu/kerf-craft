package io.appfactory.kerfcraft.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Birch Light"),
    DARK("Shou-Sugi-Ban Dark"),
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

private val Context.workshopPrefsDataStore by preferencesDataStore(name = "kerf_craft_prefs")

class WorkshopPreferencesRepository(private val dataStore: DataStore<Preferences>) {
    constructor(context: Context) : this(context.workshopPrefsDataStore)

    private object Keys {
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

    val preferences: Flow<WorkshopPreferences> =
        dataStore.data.map { prefs ->
            WorkshopPreferences(
                unitSystem =
                runCatching { UnitSystem.valueOf(prefs[Keys.UNIT_SYSTEM] ?: UnitSystem.IMPERIAL.name) }
                    .getOrDefault(UnitSystem.IMPERIAL),
                themeMode =
                runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name) }
                    .getOrDefault(ThemeMode.SYSTEM),
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                defaultKerfMm = prefs[Keys.DEFAULT_KERF_MM] ?: 3.175,
                defaultEdgeTrimMm = prefs[Keys.DEFAULT_TRIM_MM] ?: 6.35,
                defaultGrainLock =
                runCatching { GrainDirection.valueOf(prefs[Keys.DEFAULT_GRAIN] ?: GrainDirection.NONE.name) }
                    .getOrDefault(GrainDirection.NONE),
                useOffcutsFirst = prefs[Keys.USE_OFFCUTS_FIRST] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                activeProjectId = prefs[Keys.ACTIVE_PROJECT_ID] ?: 1L,
                onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false,
            )
        }

    suspend fun setUnitSystem(unitSystem: UnitSystem) {
        dataStore.edit { it[Keys.UNIT_SYSTEM] = unitSystem.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDefaultKerfMm(kerfMm: Double) {
        dataStore.edit { it[Keys.DEFAULT_KERF_MM] = kerfMm.coerceIn(0.0, 12.7) }
    }

    suspend fun setDefaultEdgeTrimMm(trimMm: Double) {
        dataStore.edit { it[Keys.DEFAULT_TRIM_MM] = trimMm.coerceIn(0.0, 50.0) }
    }

    suspend fun setDefaultGrainLock(grain: GrainDirection) {
        dataStore.edit { it[Keys.DEFAULT_GRAIN] = grain.name }
    }

    suspend fun setUseOffcutsFirst(enabled: Boolean) {
        dataStore.edit { it[Keys.USE_OFFCUTS_FIRST] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setActiveProjectId(projectId: Long) {
        dataStore.edit { it[Keys.ACTIVE_PROJECT_ID] = projectId }
    }

    suspend fun dismissOnboarding() {
        dataStore.edit { it[Keys.ONBOARDING_DISMISSED] = true }
    }

    suspend fun applyCloudPreferences(map: Map<String, String>) {
        dataStore.edit { prefs ->
            map["unitSystem"]?.let { raw ->
                runCatching { UnitSystem.valueOf(raw) }.getOrNull()?.let { prefs[Keys.UNIT_SYSTEM] = it.name }
            }
            map["themeMode"]?.let { raw ->
                runCatching { ThemeMode.valueOf(raw) }.getOrNull()?.let { prefs[Keys.THEME_MODE] = it.name }
            }
            map["dynamicColor"]?.toBooleanStrictOrNull()?.let { prefs[Keys.DYNAMIC_COLOR] = it }
            map["hapticsEnabled"]?.toBooleanStrictOrNull()?.let { prefs[Keys.HAPTICS_ENABLED] = it }
            map["useOffcutsFirst"]?.toBooleanStrictOrNull()?.let { prefs[Keys.USE_OFFCUTS_FIRST] = it }
            map["defaultKerfMm"]?.toDoubleOrNull()?.let {
                if (it.isFinite()) prefs[Keys.DEFAULT_KERF_MM] = it.coerceIn(0.0, 12.7)
            }
            map["defaultEdgeTrimMm"]?.toDoubleOrNull()?.let {
                if (it.isFinite()) prefs[Keys.DEFAULT_TRIM_MM] = it.coerceIn(0.0, 50.0)
            }
            map["defaultGrainLock"]?.let { raw ->
                runCatching { GrainDirection.valueOf(raw) }.getOrNull()?.let { prefs[Keys.DEFAULT_GRAIN] = it.name }
            }
        }
    }
}

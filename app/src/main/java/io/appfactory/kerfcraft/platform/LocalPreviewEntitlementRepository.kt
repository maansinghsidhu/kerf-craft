package io.appfactory.kerfcraft.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.kerfcraft.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.entitlementDataStore by preferencesDataStore(name = "entitlements")

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val dataStore: DataStore<Preferences>,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    constructor(
        context: Context,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    ) : this(context.entitlementDataStore, scope)

    private val tierKey = stringPreferencesKey("preview_tier")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch { refreshEntitlements() }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        dataStore.edit { prefs ->
            prefs[tierKey] = tier.name
        }
        applyTier(tier)
    }

    override suspend fun refreshEntitlements() {
        val saved = dataStore.data.first()[tierKey]
        val parsed = runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
        applyTier(parsed)
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}

package io.appfactory.kerfcraft.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import io.appfactory.kerfcraft.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

private const val BILLING_CONNECT_TIMEOUT_MS = 12_000L

private val Context.playBillingCacheStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_billing_cache",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor EntitlementRepository backed by Google Play Billing Library v8.
 * Supports monthly (`kerfcraft_pro_monthly`) and annual (`kerfcraft_pro_yearly`) subscriptions
 * with localized PPP pricing and optional introductory offers, plus one-time lifetime unlock
 * (`kerfcraft_pro_lifetime`), with automatic purchase acknowledgement and offline DataStore caching.
 * Delegates to [LocalPreviewEntitlementRepository] in Robolectric host tests.
 */
class PlatformEntitlementRepository(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    private val appContext = context.applicationContext
    private val isRobolectricHost: Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    private val useLocalFallback = isRobolectricHost || !BuildConfig.BILLING_ENABLED
    private val fallbackDelegate: LocalPreviewEntitlementRepository? =
        if (useLocalFallback) LocalPreviewEntitlementRepository(appContext, scope) else null

    private val cachedProKey = booleanPreferencesKey("play_pro_active")
    private val selectedPlanKey = stringPreferencesKey("play_selected_plan")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val _selectedPlan = MutableStateFlow(BillingPlanOption.YEARLY)
    private val _billingCatalog = MutableStateFlow(BillingCatalogState())
    private val productDetailsByPlan = ConcurrentHashMap<BillingPlanOption, ProductDetails>()
    private val connectionMutex = Mutex()
    private val purchaseMutex = Mutex()
    private val billingScope =
        CoroutineScope(
            scope.coroutineContext +
                CoroutineExceptionHandler { _, err ->
                    if (err is CancellationException) throw err
                },
        )

    override val tier: StateFlow<AppTier>
        get() = fallbackDelegate?.tier ?: _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource>
        get() = fallbackDelegate?.source ?: _source.asStateFlow()
    override val selectedPlan: StateFlow<BillingPlanOption>
        get() = fallbackDelegate?.selectedPlan ?: _selectedPlan.asStateFlow()
    override val billingCatalog: StateFlow<BillingCatalogState>
        get() = fallbackDelegate?.billingCatalog ?: _billingCatalog.asStateFlow()
    override val isBillingLive: Boolean = !useLocalFallback

    private val purchasesUpdatedListener =
        PurchasesUpdatedListener { billingResult, purchases ->
            when (billingResult.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    billingScope.launch { processPurchases(purchases.orEmpty()) }
                }
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                    billingScope.launch { queryAllActivePurchases() }
                }
                else -> Unit
            }
        }

    private val billingClient: BillingClient? =
        if (useLocalFallback) {
            null
        } else {
            BillingClient
                .newBuilder(appContext)
                .setListener(purchasesUpdatedListener)
                .enablePendingPurchases(
                    PendingPurchasesParams
                        .newBuilder()
                        .enableOneTimeProducts()
                        .enablePrepaidPlans()
                        .build(),
                ).build()
        }

    init {
        if (!useLocalFallback) {
            billingScope.launch {
                restoreCachedState()
                refreshEntitlements()
            }
        }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        if (fallbackDelegate != null) {
            fallbackDelegate.setPreviewTier(tier)
            return
        }
        if (BuildConfig.DEBUG) {
            _tier.value = tier
            _source.value =
                if (tier == AppTier.PRO) {
                    EntitlementSource.LOCAL_PREVIEW_UNLOCK
                } else {
                    EntitlementSource.DEFAULT_FREE
                }
        }
    }

    override suspend fun selectPlan(plan: BillingPlanOption) {
        if (fallbackDelegate != null) {
            fallbackDelegate.selectPlan(plan)
            return
        }
        _selectedPlan.value = plan
        runCatching { appContext.playBillingCacheStore.edit { it[selectedPlanKey] = plan.name } }
    }

    override suspend fun refreshEntitlements() {
        if (fallbackDelegate != null) {
            fallbackDelegate.refreshEntitlements()
            return
        }
        if (!ensureConnected()) return
        queryCatalogDetails()
        queryAllActivePurchases()
    }

    override suspend fun restorePurchases(): Result<AppTier> {
        if (fallbackDelegate != null) {
            return fallbackDelegate.restorePurchases()
        }
        if (!ensureConnected()) {
            return Result.failure(IllegalStateException("Unable to connect to Google Play. Check your connection."))
        }
        queryCatalogDetails()
        queryAllActivePurchases()
        return Result.success(_tier.value)
    }

    override suspend fun purchaseOrPreviewUpgrade(plan: BillingPlanOption, activity: Activity?): Result<AppTier> {
        if (fallbackDelegate != null) {
            return fallbackDelegate.purchaseOrPreviewUpgrade(plan, activity)
        }
        selectPlan(plan)
        val client = billingClient ?: return Result.failure(IllegalStateException("Billing is unavailable."))
        val resolvedActivity =
            activity ?: unwrapActivity(context)
                ?: return Result.failure(IllegalStateException("Unable to open Google Play checkout right now."))
        if (!ensureConnected()) {
            return Result.failure(IllegalStateException("Unable to connect to Google Play. Check your connection."))
        }
        if (productDetailsByPlan[plan] == null) {
            queryCatalogDetails()
        }
        val details =
            productDetailsByPlan[plan]
                ?: return Result.failure(
                    IllegalStateException("This plan is not yet active on Google Play."),
                )
        val productParams =
            buildProductParams(plan, details)
                ?: return Result.failure(IllegalStateException("No eligible Google Play offer found."))
        val flowParams =
            BillingFlowParams
                .newBuilder()
                .setProductDetailsParamsList(listOf(productParams))
                .build()
        val result = withContext(Dispatchers.Main) { client.launchBillingFlow(resolvedActivity, flowParams) }
        return mapBillingFlowResult(result)
    }

    private fun buildProductParams(
        plan: BillingPlanOption,
        details: ProductDetails,
    ): BillingFlowParams.ProductDetailsParams? {
        val builder = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
        if (plan.isSubscription) {
            val offerToken = selectPreferredOffer(details)?.offerToken ?: return null
            builder.setOfferToken(offerToken)
        }
        return builder.build()
    }

    private suspend fun mapBillingFlowResult(result: BillingResult): Result<AppTier> = when (result.responseCode) {
        BillingClient.BillingResponseCode.OK -> Result.success(_tier.value)
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
            queryAllActivePurchases()
            Result.success(AppTier.PRO)
        }
        BillingClient.BillingResponseCode.USER_CANCELED ->
            Result.failure(IllegalStateException("Purchase canceled."))
        else ->
            Result.failure(
                IllegalStateException(
                    result.debugMessage.ifBlank { "Google Play checkout could not start." },
                ),
            )
    }

    private suspend fun restoreCachedState() {
        val prefs = runCatching { appContext.playBillingCacheStore.data.first() }.getOrNull() ?: return
        val savedPlan = prefs[selectedPlanKey]
        if (savedPlan != null) {
            _selectedPlan.value =
                runCatching { BillingPlanOption.valueOf(savedPlan) }.getOrDefault(BillingPlanOption.YEARLY)
        }
        if (prefs[cachedProKey] == true) {
            _tier.value = AppTier.PRO
            _source.value = EntitlementSource.PLAY_BILLING
        }
    }

    private suspend fun persistCachedEntitlement(isPro: Boolean) {
        runCatching { appContext.playBillingCacheStore.edit { it[cachedProKey] = isPro } }
    }

    private suspend fun ensureConnected(): Boolean {
        val client = billingClient ?: return false
        if (client.isReady) return true
        return connectionMutex.withLock {
            if (client.isReady) return@withLock true
            withTimeoutOrNull(BILLING_CONNECT_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    cont.invokeOnCancellation {
                        _billingCatalog.value = _billingCatalog.value.copy(isConnected = client.isReady)
                    }
                    client.startConnection(
                        object : BillingClientStateListener {
                            override fun onBillingSetupFinished(billingResult: BillingResult) {
                                val connected = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                                _billingCatalog.value = _billingCatalog.value.copy(isConnected = connected)
                                if (cont.isActive) cont.resume(connected)
                            }

                            override fun onBillingServiceDisconnected() {
                                _billingCatalog.value = _billingCatalog.value.copy(isConnected = false)
                                if (cont.isActive) cont.resume(false)
                            }
                        },
                    )
                }
            } ?: false
        }
    }

    private suspend fun queryCatalogDetails() {
        purchaseMutex.withLock {
            val client = billingClient ?: return@withLock
            val offers = mutableMapOf<BillingPlanOption, BillingProductOffer>()
            querySubscriptionCatalog(client, offers)
            queryInAppCatalog(client, offers)
            _billingCatalog.value = _billingCatalog.value.copy(isConnected = true, offers = offers)
        }
    }

    private suspend fun querySubscriptionCatalog(
        client: BillingClient,
        offers: MutableMap<BillingPlanOption, BillingProductOffer>,
    ) {
        val products =
            BillingPlanOption.entries
                .filter { it.isSubscription }
                .map { plan ->
                    QueryProductDetailsParams.Product
                        .newBuilder()
                        .setProductId(plan.id)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                }
        val result = client.queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(products).build())
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return
        result.productDetailsList.orEmpty().forEach { details ->
            val plan = BillingPlanOption.fromProductId(details.productId) ?: return@forEach
            productDetailsByPlan[plan] = details
            val selectedOffer = selectPreferredOffer(details)
            val phases = selectedOffer?.pricingPhases?.pricingPhaseList.orEmpty()
            val recurringPhase = phases.lastOrNull() ?: return@forEach
            val introPhase = if (phases.size > 1) phases.firstOrNull() else null
            val formattedBase = recurringPhase.formattedPrice
            if (formattedBase.isNotBlank()) {
                offers[plan] =
                    BillingProductOffer(
                        plan = plan,
                        formattedPrice = formattedBase,
                        introFormattedPrice = introPhase?.formattedPrice?.takeIf { it.isNotBlank() },
                        introPeriodIso = introPhase?.billingPeriod?.takeIf { it.isNotBlank() },
                    )
            }
        }
    }

    private suspend fun queryInAppCatalog(
        client: BillingClient,
        offers: MutableMap<BillingPlanOption, BillingProductOffer>,
    ) {
        val products =
            BillingPlanOption.entries
                .filter { !it.isSubscription }
                .map { plan ->
                    QueryProductDetailsParams.Product
                        .newBuilder()
                        .setProductId(plan.id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                }
        val result = client.queryProductDetails(QueryProductDetailsParams.newBuilder().setProductList(products).build())
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return
        result.productDetailsList.orEmpty().forEach { details ->
            val plan = BillingPlanOption.fromProductId(details.productId) ?: return@forEach
            productDetailsByPlan[plan] = details
            val price = details.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty()
            if (price.isNotBlank()) {
                offers[plan] = BillingProductOffer(plan = plan, formattedPrice = price)
            }
        }
    }

    private suspend fun queryAllActivePurchases() {
        purchaseMutex.withLock {
            val client = billingClient ?: return@withLock
            val subsResult =
                client.queryPurchasesAsync(
                    QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build(),
                )
            val inAppResult =
                client.queryPurchasesAsync(
                    QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
                )
            val combined = buildList {
                if (subsResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    addAll(subsResult.purchasesList)
                }
                if (inAppResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    addAll(inAppResult.purchasesList)
                }
            }
            val anyOk =
                subsResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK ||
                    inAppResult.billingResult.responseCode == BillingClient.BillingResponseCode.OK
            if (anyOk) {
                processPurchasesLocked(combined)
            }
        }
    }

    private suspend fun processPurchases(purchases: List<Purchase>) {
        purchaseMutex.withLock {
            processPurchasesLocked(purchases)
        }
    }

    private suspend fun processPurchasesLocked(purchases: List<Purchase>) {
        val client = billingClient ?: return
        val relevant = purchases.filter { p -> p.products.any { it in BillingPlanOption.allProductIds } }
        val activeProPurchases = relevant.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        var hasAcknowledgedPro = false
        activeProPurchases.forEach { purchase ->
            if (purchase.isAcknowledged) {
                hasAcknowledgedPro = true
            } else {
                val ackParams = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                val ackResult = client.acknowledgePurchase(ackParams)
                if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    hasAcknowledgedPro = true
                }
            }
        }
        val hasPendingOnly =
            !hasAcknowledgedPro && relevant.any { it.purchaseState == Purchase.PurchaseState.PENDING }
        _billingCatalog.value = _billingCatalog.value.copy(hasPendingPurchase = hasPendingOnly)
        if (hasPendingOnly) return
        persistCachedEntitlement(hasAcknowledgedPro)
        _tier.value = if (hasAcknowledgedPro) AppTier.PRO else AppTier.FREE
        _source.value = if (hasAcknowledgedPro) EntitlementSource.PLAY_BILLING else EntitlementSource.DEFAULT_FREE
    }

    private fun selectPreferredOffer(details: ProductDetails): ProductDetails.SubscriptionOfferDetails? {
        val offers = details.subscriptionOfferDetails.orEmpty()
        val introOffer =
            offers
                .filter { it.pricingPhases.pricingPhaseList.size > 1 }
                .minByOrNull { it.pricingPhases.pricingPhaseList.first().priceAmountMicros }
        return introOffer ?: offers.firstOrNull()
    }

    private tailrec fun unwrapActivity(ctx: Context): Activity? = when (ctx) {
        is Activity -> ctx
        is ContextWrapper -> unwrapActivity(ctx.baseContext)
        else -> null
    }
}

package io.appfactory.kerfcraft.platform

import android.app.Activity
import androidx.annotation.StringRes
import io.appfactory.kerfcraft.R
import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class BillingPlanOption(
    val id: String,
    val tag: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val priceRes: Int,
    @param:StringRes val subtitleRes: Int,
    @param:StringRes val badgeRes: Int?,
) {
    MONTHLY(
        id = "kerfcraft_pro_monthly",
        tag = "plan_card_monthly",
        titleRes = R.string.plan_monthly_title,
        priceRes = R.string.plan_monthly_price,
        subtitleRes = R.string.plan_monthly_note,
        badgeRes = null,
    ),
    YEARLY(
        id = "kerfcraft_pro_yearly",
        tag = "plan_card_yearly",
        titleRes = R.string.plan_yearly_title,
        priceRes = R.string.plan_yearly_price,
        subtitleRes = R.string.plan_yearly_note,
        badgeRes = R.string.plan_yearly_badge,
    ),
    LIFETIME(
        id = "kerfcraft_pro_lifetime",
        tag = "plan_card_lifetime",
        titleRes = R.string.plan_lifetime_title,
        priceRes = R.string.plan_lifetime_price,
        subtitleRes = R.string.plan_lifetime_note,
        badgeRes = R.string.plan_lifetime_badge,
    ),
    ;

    val isSubscription: Boolean
        get() = this != LIFETIME

    companion object {
        val allProductIds: Set<String> = entries.mapTo(mutableSetOf()) { it.id }

        fun fromProductId(productId: String): BillingPlanOption? = entries.firstOrNull { it.id == productId }
    }
}

data class BillingProductOffer(
    val plan: BillingPlanOption,
    val formattedPrice: String,
    val introFormattedPrice: String? = null,
    val introPeriodIso: String? = null,
) {
    val hasIntroOffer: Boolean
        get() = !introFormattedPrice.isNullOrBlank()
}

data class BillingCatalogState(
    val isConnected: Boolean = false,
    val offers: Map<BillingPlanOption, BillingProductOffer> = emptyMap(),
    val hasPendingPurchase: Boolean = false,
)

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] and [billingCatalog] only, keeping FOSS 100% open-source
 * while Play builds use Google Play Billing Library v8 in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val selectedPlan: StateFlow<BillingPlanOption>
    val billingCatalog: StateFlow<BillingCatalogState>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun selectPlan(plan: BillingPlanOption)

    suspend fun purchaseOrPreviewUpgrade(plan: BillingPlanOption, activity: Activity? = null): Result<AppTier>

    suspend fun restorePurchases(): Result<AppTier>

    suspend fun refreshEntitlements()
}

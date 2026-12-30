package com.fileflow.app.core.billing

/** The Play Console product id of the one-time "Remove ads" purchase. */
const val REMOVE_ADS_PRODUCT_ID = "remove_ads"

enum class PurchaseKind { PURCHASED, PENDING, OTHER }

/** The few facts about a Play purchase that the entitlement decision needs. */
data class PurchaseSnapshot(
    val productIds: List<String>,
    val kind: PurchaseKind,
    val acknowledged: Boolean,
    val token: String,
)

data class EntitlementDecision(
    /** True only for a completed (not pending) purchase of the product. */
    val adsRemoved: Boolean,
    /** A purchase of the product exists but the payment has not cleared yet. */
    val pending: Boolean,
    /** Purchased but not yet acknowledged: Play refunds these after three days. */
    val tokensToAcknowledge: List<String>,
)

/**
 * The whole entitlement rule, free of the billing library so it can be tested
 * on the JVM.
 *
 * It is only ever applied to a *successful* purchase query. A failed query
 * (offline, Play unavailable) keeps whatever was stored, so ads stay off for
 * someone who paid; a successful query with no matching purchase clears it,
 * which is how a refund takes effect.
 */
object EntitlementLogic {

    fun decide(
        purchases: List<PurchaseSnapshot>,
        productId: String = REMOVE_ADS_PRODUCT_ID,
    ): EntitlementDecision {
        val mine = purchases.filter { productId in it.productIds }
        val completed = mine.filter { it.kind == PurchaseKind.PURCHASED }
        return EntitlementDecision(
            adsRemoved = completed.isNotEmpty(),
            pending = completed.isEmpty() && mine.any { it.kind == PurchaseKind.PENDING },
            tokensToAcknowledge = completed.filter { !it.acknowledged }.map { it.token },
        )
    }

    /** Ads need an answer on both questions; "unknown" never shows an ad. */
    fun mayRequestAds(adsRemoved: Boolean?, consentAllows: Boolean): Boolean =
        mayRequestAds(adsRemoved, consentAllows, adFreeUntilMs = 0L, nowMs = 0L)

    /**
     * As above, and also false while a rewarded "1 hour ad-free" is running:
     * [adFreeUntilMs] is the epoch millisecond the reward ends (0 = none).
     */
    fun mayRequestAds(
        adsRemoved: Boolean?,
        consentAllows: Boolean,
        adFreeUntilMs: Long,
        nowMs: Long,
    ): Boolean =
        adsRemoved == false && consentAllows && nowMs >= adFreeUntilMs

    /**
     * The rewarded "watch an ad for 1 hour ad-free" offer is only for someone
     * who has not bought Remove ads; unknown means not yet, so no offer.
     */
    fun mayOfferRewarded(adsRemoved: Boolean?): Boolean = adsRemoved == false
}
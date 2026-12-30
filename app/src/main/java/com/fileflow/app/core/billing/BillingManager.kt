package com.fileflow.app.core.billing

import android.app.Activity
import android.content.Context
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
import com.fileflow.app.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** One-off outcomes the UI turns into a short message. */
enum class BillingEvent {
    PURCHASED, PENDING, CANCELLED, UNAVAILABLE, ERROR, RESTORED, NOTHING_TO_RESTORE,
}

data class BillingUiState(
    /** Localised price from Play (for example "$4.99"); null until Play answered. */
    val price: String? = null,
    /** A purchase or a restore is in flight. */
    val busy: Boolean = false,
    /** The payment has not cleared yet; ads stay on until it does. */
    val pending: Boolean = false,
)

/**
 * Everything that talks to Google Play Billing, and the only place that does.
 *
 * Rules it keeps:
 *  - Nothing here may throw into the UI or block file management. Every Play
 *    call is wrapped; a failure becomes an event or a no-op.
 *  - The connection is opened on first use, not at process start.
 *  - Ads are only ever *off* on evidence: [adsRemoved] is null until the stored
 *    answer is read, and a failed purchase query never clears a stored
 *    purchase (see [EntitlementLogic]).
 */
@Singleton
class BillingManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: EntitlementStore,
    @ApplicationScope private val scope: CoroutineScope,
) : PurchasesUpdatedListener {

    private val _adsRemoved = MutableStateFlow<Boolean?>(null)

    /** null = not known yet (treated as "do not show ads"), true/false afterwards. */
    val adsRemoved: StateFlow<Boolean?> = _adsRemoved.asStateFlow()

    // Hidden until the stored value is read, so a running ad-free hour never flashes an ad.
    private val _adFreeUntil = MutableStateFlow(Long.MAX_VALUE)

    /**
     * Epoch ms until which a rewarded ad keeps every ad hidden; 0 when none
     * was earned. Kept in the entitlement store so it survives a restart.
     */
    val adFreeUntil: StateFlow<Long> = _adFreeUntil.asStateFlow()

    private val _ui = MutableStateFlow(BillingUiState())
    val ui: StateFlow<BillingUiState> = _ui.asStateFlow()

    private val _events = MutableSharedFlow<BillingEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<BillingEvent> = _events.asSharedFlow()

    private var client: BillingClient? = null
    private var productDetails: ProductDetails? = null
    private val connectLock = Mutex()
    private val refreshLock = Mutex()

    init {
        scope.launch {
            _adsRemoved.value = runCatching { store.adsRemoved.first() }.getOrDefault(false)
            _adFreeUntil.value = runCatching { store.adFreeUntil.first() }.getOrDefault(0L)
        }
    }

    /** Reward earned from a rewarded ad: no ads for the next hour. */
    suspend fun grantAdFreeHour(nowMs: Long = System.currentTimeMillis()) {
        val until = nowMs + AD_FREE_REWARD_MS
        store.setAdFreeUntil(until)
        _adFreeUntil.value = until
    }

    /** Startup and resume: re-reads purchases from Play and the price if missing. */
    fun refresh() {
        scope.launch { runCatching { refreshInternal() } }
    }

    /** The "Restore purchases" button. */
    fun restore() {
        scope.launch {
            _ui.update { it.copy(busy = true) }
            val ok = runCatching { refreshInternal() }.getOrDefault(false)
            _ui.update { it.copy(busy = false) }
            when {
                !ok -> _events.tryEmit(BillingEvent.UNAVAILABLE)
                _adsRemoved.value == true -> _events.tryEmit(BillingEvent.RESTORED)
                _ui.value.pending -> _events.tryEmit(BillingEvent.PENDING)
                else -> _events.tryEmit(BillingEvent.NOTHING_TO_RESTORE)
            }
        }
    }

    /** The "Remove ads" button. The result arrives through [onPurchasesUpdated]. */
    fun purchase(activity: Activity) {
        scope.launch {
            _ui.update { it.copy(busy = true) }
            try {
                val c = connect()
                val details = c?.let { productDetails ?: loadProduct(it) }
                if (c == null || details == null) {
                    _events.tryEmit(BillingEvent.UNAVAILABLE)
                    return@launch
                }
                val flow = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(
                        listOf(
                            BillingFlowParams.ProductDetailsParams.newBuilder()
                                .setProductDetails(details)
                                .build()
                        )
                    )
                    .build()
                // launchBillingFlow has to be called on the main thread.
                val result = withContext(Dispatchers.Main) { c.launchBillingFlow(activity, flow) }
                when (result.responseCode) {
                    BillingClient.BillingResponseCode.OK -> Unit
                    BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
                    BillingClient.BillingResponseCode.USER_CANCELED ->
                        _events.tryEmit(BillingEvent.CANCELLED)
                    BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
                    BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
                    BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
                    BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED,
                    BillingClient.BillingResponseCode.NETWORK_ERROR ->
                        _events.tryEmit(BillingEvent.UNAVAILABLE)
                    else -> _events.tryEmit(BillingEvent.ERROR)
                }
            } catch (e: Exception) {
                _events.tryEmit(BillingEvent.ERROR)
            } finally {
                _ui.update { it.copy(busy = false) }
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        scope.launch {
            runCatching {
                when (result.responseCode) {
                    BillingClient.BillingResponseCode.OK -> {
                        val c = connect()
                        val decision = apply(c, purchases.orEmpty().map { it.toSnapshot() })
                        _events.tryEmit(
                            when {
                                decision.adsRemoved -> BillingEvent.PURCHASED
                                decision.pending -> BillingEvent.PENDING
                                else -> BillingEvent.ERROR
                            }
                        )
                    }
                    BillingClient.BillingResponseCode.USER_CANCELED ->
                        _events.tryEmit(BillingEvent.CANCELLED)
                    BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restore()
                    BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
                    BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
                    BillingClient.BillingResponseCode.NETWORK_ERROR ->
                        _events.tryEmit(BillingEvent.UNAVAILABLE)
                    else -> _events.tryEmit(BillingEvent.ERROR)
                }
            }.onFailure { _events.tryEmit(BillingEvent.ERROR) }
            _ui.update { it.copy(busy = false) }
        }
    }

    // --- internals ---------------------------------------------------------

    /** Returns true when Play answered the purchase query (whatever the answer). */
    private suspend fun refreshInternal(): Boolean = refreshLock.withLock {
        val c = connect() ?: return false
        if (productDetails == null) loadProduct(c)
        val result = c.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return false
        }
        apply(c, result.purchasesList.map { it.toSnapshot() })
        true
    }

    private suspend fun apply(c: BillingClient?, purchases: List<PurchaseSnapshot>): EntitlementDecision {
        val decision = EntitlementLogic.decide(purchases)
        // Entitlement first, acknowledgement second: the user paid, so ads go
        // off even if Play is slow to take the acknowledgement. An
        // unacknowledged purchase is retried on the next refresh and is only
        // refunded by Play after three days.
        store.setAdsRemoved(decision.adsRemoved)
        _adsRemoved.value = decision.adsRemoved
        _ui.update { it.copy(pending = decision.pending) }
        if (c != null) {
            for (token in decision.tokensToAcknowledge) {
                runCatching {
                    c.acknowledgePurchase(
                        AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
                    )
                }
            }
        }
        return decision
    }

    private suspend fun loadProduct(c: BillingClient): ProductDetails? = runCatching {
        val query = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(REMOVE_ADS_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        val result = c.queryProductDetails(query)
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return@runCatching null
        }
        val details = result.productDetailsList?.firstOrNull { it.productId == REMOVE_ADS_PRODUCT_ID }
        productDetails = details
        _ui.update { it.copy(price = details?.oneTimePurchaseOfferDetails?.formattedPrice) }
        details
    }.getOrNull()

    /** Connects on first use; returns null when Play Billing is not available. */
    private suspend fun connect(): BillingClient? = connectLock.withLock {
        val c = client ?: runCatching {
            BillingClient.newBuilder(context.applicationContext)
                .setListener(this)
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
                )
                .enableAutoServiceReconnection()
                .build()
        }.getOrNull()?.also { client = it } ?: return null
        if (c.isReady) return c
        suspendCancellableCoroutine { cont ->
            val started = runCatching {
                c.startConnection(object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (cont.isActive) {
                            cont.resume(
                                if (result.responseCode == BillingClient.BillingResponseCode.OK) c else null
                            )
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        // The next call reconnects; nothing is waiting on this.
                    }
                })
            }
            if (started.isFailure && cont.isActive) cont.resume(null)
        }
    }

    private fun Purchase.toSnapshot() = PurchaseSnapshot(
        productIds = products,
        kind = when (purchaseState) {
            Purchase.PurchaseState.PURCHASED -> PurchaseKind.PURCHASED
            Purchase.PurchaseState.PENDING -> PurchaseKind.PENDING
            else -> PurchaseKind.OTHER
        },
        acknowledged = isAcknowledged,
        token = purchaseToken,
    )
}

/** How long one rewarded ad keeps ads away. */
const val AD_FREE_REWARD_MS = 60 * 60 * 1000L

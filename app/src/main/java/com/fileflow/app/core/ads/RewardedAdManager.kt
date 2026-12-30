package com.fileflow.app.core.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.fileflow.app.BuildConfig
import com.fileflow.app.core.billing.BillingManager
import com.fileflow.app.di.ApplicationScope
import com.fileflow.app.ui.components.AdsConsent
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The optional "Watch an ad for 1 hour ad-free" reward.
 *
 * Loaded only after the Mobile Ads SDK started (consent given) and only for
 * someone who has not bought Remove ads. The reward is granted solely from the
 * SDK's reward callback, never for merely opening or closing the ad.
 */
@Singleton
class RewardedAdManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val billing: BillingManager,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val main = Handler(Looper.getMainLooper())

    private var sdkReady = false
    private var loading = false
    private var showing = false
    private var ad: RewardedAd? = null

    fun onSdkReady() = onMain {
        sdkReady = true
        preload()
    }

    /** Someone who paid to remove ads is never offered, or shown, a rewarded ad. */
    private fun mayOffer(): Boolean =
        sdkReady && billing.adsRemoved.value == false && AdsConsent.adsAllowed.value

    private fun preload() {
        if (!mayOffer() || loading || ad != null || showing) return
        loading = true
        runCatching {
            RewardedAd.load(
                context,
                BuildConfig.ADMOB_REWARDED_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(loaded: RewardedAd) {
                        loading = false
                        ad = loaded
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loading = false
                        ad = null
                    }
                },
            )
        }.onFailure { loading = false }
    }

    /**
     * Shows the rewarded ad if one is ready. [onNotReady] runs when none is
     * loaded (or ads may not be offered), so the caller can say so.
     */
    fun show(activity: Activity, onNotReady: () -> Unit) = onMain {
        val ready = ad
        if (!mayOffer() || showing || ready == null || activity.isFinishing || activity.isDestroyed) {
            if (ready == null) preload()
            onNotReady()
            return@onMain
        }
        ad = null
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showing = false
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showing = false
                preload()
            }
        }
        showing = true
        val started = runCatching {
            ready.show(activity) {
                // Earned: one hour without banner or interstitial ads.
                scope.launch { runCatching { billing.grantAdFreeHour() } }
            }
        }.isSuccess
        if (!started) {
            showing = false
            preload()
            onNotReady()
        }
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else main.post(block)
    }
}

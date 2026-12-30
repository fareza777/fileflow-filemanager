package com.fileflow.app.core.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.fileflow.app.BuildConfig
import com.fileflow.app.core.billing.BillingManager
import com.fileflow.app.core.billing.EntitlementLogic
import com.fileflow.app.ui.components.AdsConsent
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads and shows interstitial ads, and nothing else decides when one appears.
 *
 * An ad is requested only once the Mobile Ads SDK has started (which happens
 * only after consent allows requests) and only while ads may be shown at all:
 * not purchased away, consent given, and no rewarded ad-free hour running.
 * Every failure is silent; a missing ad must never get in the way of managing
 * files.
 */
@Singleton
class InterstitialAdManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val billing: BillingManager,
) {
    private val main = Handler(Looper.getMainLooper())
    private val pacing = InterstitialPacing(startedAtMs = SystemClock.elapsedRealtime())

    private var sdkReady = false
    private var loading = false
    private var showing = false
    private var ad: InterstitialAd? = null

    /** Called after MobileAds.initialize, and only when consent allows ads. */
    fun onSdkReady() = onMain {
        sdkReady = true
        preload()
    }

    /** Touch point so the application can create this manager at process start. */
    fun warmUp() = Unit

    private fun mayShowAds(): Boolean = EntitlementLogic.mayRequestAds(
        adsRemoved = billing.adsRemoved.value,
        consentAllows = AdsConsent.adsAllowed.value,
        adFreeUntilMs = billing.adFreeUntil.value,
        nowMs = System.currentTimeMillis(),
    )

    private fun preload() {
        if (!sdkReady || loading || ad != null || showing) return
        if (!mayShowAds()) return
        loading = true
        runCatching {
            InterstitialAd.load(
                context,
                BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(loaded: InterstitialAd) {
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
     * A user-initiated operation finished successfully. Shows an interstitial
     * only if the pacing rules allow it and one is loaded; otherwise nothing
     * happens. Must be called while [activity] is in the foreground.
     */
    fun onOperationSucceeded(activity: Activity) = onMain {
        if (!pacing.onQualifyingMoment(SystemClock.elapsedRealtime())) return@onMain
        if (!mayShowAds() || showing) return@onMain
        if (activity.isFinishing || activity.isDestroyed) return@onMain
        val ready = ad
        if (ready == null) {
            // Not loaded yet: skip silently and make sure the next chance has one.
            preload()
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
        val shown = runCatching { ready.show(activity) }.isSuccess
        if (shown) {
            pacing.onShown(SystemClock.elapsedRealtime())
        } else {
            showing = false
            preload()
        }
    }

    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else main.post(block)
    }
}

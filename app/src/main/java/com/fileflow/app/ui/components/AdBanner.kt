package com.fileflow.app.ui.components

import android.app.Activity
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fileflow.app.BuildConfig
import com.fileflow.app.R
import com.fileflow.app.core.ads.AdsEntryPoint
import com.fileflow.app.core.billing.EntitlementLogic
import dagger.hilt.android.EntryPointAccessors
import com.fileflow.app.ui.theme.monoStyle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Consent has to be gathered before the first ad request inside the EEA, and
 * it has to be resilient: an ad SDK problem must never stop someone from
 * managing their files. Every call here is wrapped, so failure means "no ads"
 * rather than "crash".
 *
 * Nothing here is called for someone who removed ads: MainActivity checks the
 * entitlement first, so neither UMP nor the Mobile Ads SDK is started.
 */
object AdsConsent {

    /**
     * Whether an ad request is permitted right now. Starts false so nothing is
     * requested before consent has been resolved; UMP flips it once the answer
     * is known.
     */
    val adsAllowed = androidx.compose.runtime.mutableStateOf(false)

    /**
     * Whether Google requires a "privacy options" entry point for this user
     * (EEA, UK and some US states). Only then does Settings show the row.
     */
    val privacyOptionsRequired = androidx.compose.runtime.mutableStateOf(false)

    @Volatile
    private var initialized = false

    @Volatile
    private var sdkInitialized = false

    fun ensureConsent(activity: Activity, onReady: () -> Unit) {
        if (initialized) {
            onReady()
            return
        }
        val information: ConsentInformation = runCatching {
            UserMessagingPlatform.getConsentInformation(activity)
        }.getOrNull() ?: run {
            // No consent information means no consent, so no ads. This branch
            // used to set the flag to true, which served personalised ads in
            // the EEA with nothing recorded - the opposite of what the comment
            // above promises, and a direct breach of the UMP requirements.
            initialized = true
            adsAllowed.value = false
            onReady()
            return
        }

        val parameters = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        fun finish() {
            initialized = true
            adsAllowed.value = runCatching { information.canRequestAds() }.getOrDefault(false)
            privacyOptionsRequired.value = runCatching {
                information.privacyOptionsRequirementStatus ==
                    PrivacyOptionsRequirementStatus.REQUIRED
            }.getOrDefault(false)
            // The SDK is started only once ads are allowed.
            if (adsAllowed.value) startSdk(activity)
            onReady()
        }

        runCatching {
            information.requestConsentInfoUpdate(
                activity,
                parameters,
                {
                    runCatching {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                            finish()
                        }
                    }.onFailure { finish() }
                },
                { finish() },
            )
        }.onFailure { finish() }
    }

    fun canRequestAds(activity: Activity): Boolean = runCatching {
        UserMessagingPlatform.getConsentInformation(activity).canRequestAds()
    }.getOrDefault(false)

    /** Needed by the "privacy options" entry point required in some regions. */
    fun showPrivacyOptions(activity: Activity) {
        runCatching {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) {
                // The choice may have changed what can be requested.
                adsAllowed.value = runCatching {
                    UserMessagingPlatform.getConsentInformation(activity).canRequestAds()
                }.getOrDefault(false)
                // Consent may have just been given: start the SDK and preload.
                if (adsAllowed.value) startSdk(activity)
            }
        }
    }

    /**
     * Starts Mobile Ads once, then lets the interstitial and rewarded managers
     * preload. Both are told only after initialization and only while consent
     * allows requests; they check the purchase and the ad-free hour themselves.
     */
    private fun startSdk(activity: Activity) {
        val appContext = activity.applicationContext
        val preload = {
            runCatching {
                val entry = EntryPointAccessors.fromApplication(appContext, AdsEntryPoint::class.java)
                entry.interstitialAdManager().onSdkReady()
                entry.rewardedAdManager().onSdkReady()
            }
            Unit
        }
        if (sdkInitialized) {
            preload()
            return
        }
        sdkInitialized = true
        runCatching { MobileAds.initialize(appContext) { preload() } }
            .onFailure { sdkInitialized = false }
    }

    fun reset(activity: Activity) {
        runCatching {
            UserMessagingPlatform.getConsentInformation(activity).reset()
            initialized = false
            adsAllowed.value = false
        }
    }
}

/**
 * The single banner slot. Placement belongs to the caller - this exists so no
 * screen ever talks to the ad SDK directly. It renders nothing until consent
 * allows a request, and nothing at all once ads are removed.
 *
 * The creative is a white rectangle, so it is framed as a labelled sponsored
 * strip instead of dropped raw onto the canvas.
 */
@Composable
fun AdBanner(
    modifier: Modifier = Modifier,
    showRemoveLink: Boolean = true,
    viewModel: AdsViewModel = hiltViewModel(),
) {
    // Ads need both answers: not purchased (null = not known yet = no ad) and
    // consent. When either is missing nothing is composed, so no AdView exists
    // and no request is made.
    val adsRemoved by viewModel.adsRemoved.collectAsStateWithLifecycle()
    val adFreeUntil by viewModel.adFreeUntil.collectAsStateWithLifecycle()
    // Re-checks the clock so the banner comes back by itself when a rewarded
    // ad-free hour ends, without waiting for the next recomposition.
    val now = rememberAdGateNow(adFreeUntil)
    if (!EntitlementLogic.mayRequestAds(adsRemoved, AdsConsent.adsAllowed.value, adFreeUntil, now)) return
    Column(modifier = modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text(
            text = stringResource(R.string.ad_label).uppercase(),
            style = monoStyle(size = 11.sp, weight = androidx.compose.ui.text.font.FontWeight.Medium, letterSpacing = 0.8.sp, lineHeight = 15.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(6.dp),
                )
                .padding(1.dp),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                onRelease = { it.destroy() },
                factory = { context ->
                    AdView(context).apply {
                        // The banner's own size, not a fixed height: AdMob serves
                        // a 50dp banner on a phone and a 90dp one on a large
                        // screen, and a hard-coded 52dp box cropped the taller
                        // one.
                        setAdSize(AdSize.BANNER)
                        adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
                        runCatching { loadAd(AdRequest.Builder().build()) }
                    }
                },
            )
        }
        if (showRemoveLink) RemoveAdsLink(viewModel)
    }
}
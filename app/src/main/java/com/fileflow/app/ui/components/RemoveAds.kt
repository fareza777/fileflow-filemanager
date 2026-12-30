package com.fileflow.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fileflow.app.R
import com.fileflow.app.core.ads.AdsEntryPoint
import com.fileflow.app.core.billing.EntitlementLogic
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.delay
import com.fileflow.app.core.billing.BillingEvent
import com.fileflow.app.core.billing.BillingManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** A thin window onto [BillingManager] for composables. */
@HiltViewModel
class AdsViewModel @Inject constructor(
    private val billing: BillingManager,
) : ViewModel() {
    val adsRemoved = billing.adsRemoved
    val adFreeUntil = billing.adFreeUntil
    val billingState = billing.ui
    val events = billing.events

    fun buy(activity: Activity) = billing.purchase(activity)
    fun restore() = billing.restore()
    fun refresh() = billing.refresh()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * The current wall-clock time, refreshed when a rewarded ad-free hour ends so
 * the ad gate is re-evaluated and ads come back without user interaction.
 */
@Composable
fun rememberAdGateNow(adFreeUntil: Long): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(adFreeUntil) {
        now = System.currentTimeMillis()
        while (adFreeUntil > now) {
            delay((adFreeUntil - now).coerceAtMost(30_000L) + 250L)
            now = System.currentTimeMillis()
        }
    }
    return now
}

private fun remainingLabel(remainingMs: Long): String {
    val minutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
    return if (minutes >= 60L) "1 h" else "$minutes min"
}

/**
 * The optional "Watch an ad for 1 hour ad-free" action. Shown only to someone
 * who has not bought Remove ads and only where consent allows ad requests.
 * While the hour runs it shows the remaining time instead.
 */
@Composable
fun RewardedAdFreeAction(viewModel: AdsViewModel = hiltViewModel(), modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val removed by viewModel.adsRemoved.collectAsStateWithLifecycle()
    if (!EntitlementLogic.mayOfferRewarded(removed) || !AdsConsent.adsAllowed.value) return
    val adFreeUntil by viewModel.adFreeUntil.collectAsStateWithLifecycle()
    val now = rememberAdGateNow(adFreeUntil)
    val remaining = adFreeUntil - now
    if (remaining > 0) {
        Text(
            text = stringResource(R.string.rewarded_ad_free_active, remainingLabel(remaining)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.padding(vertical = 6.dp),
        )
        return
    }
    val notReady = stringResource(R.string.rewarded_ad_not_ready)
    TextButton(
        onClick = {
            val host = activity
            if (host == null) {
                Toast.makeText(context, notReady, Toast.LENGTH_SHORT).show()
            } else {
                runCatching {
                    EntryPointAccessors.fromApplication(host.applicationContext, AdsEntryPoint::class.java)
                        .rewardedAdManager()
                        .show(host) { Toast.makeText(host, notReady, Toast.LENGTH_SHORT).show() }
                }.onFailure { Toast.makeText(host, notReady, Toast.LENGTH_SHORT).show() }
            }
        },
        enabled = activity != null,
        modifier = modifier,
    ) {
        Text(stringResource(R.string.rewarded_ad_free_action))
    }
}

/** The small, quiet link shown under the banner. */
@Composable
fun RemoveAdsLink(viewModel: AdsViewModel = hiltViewModel()) {
    val activity = LocalContext.current.findActivity()
    val state by viewModel.billingState.collectAsStateWithLifecycle()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RewardedAdFreeAction(viewModel)
        Text(
            text = stringResource(
                if (state.price != null) R.string.remove_ads_link_price else R.string.remove_ads_link,
                state.price ?: "",
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .clickable(enabled = activity != null && !state.busy) { activity?.let(viewModel::buy) }
                .padding(vertical = 6.dp),
        )
    }
}

/** The body of the "Remove ads" card in Settings. */
@Composable
fun RemoveAdsSection(viewModel: AdsViewModel = hiltViewModel()) {
    val activity = LocalContext.current.findActivity()
    val removed by viewModel.adsRemoved.collectAsStateWithLifecycle()
    val state by viewModel.billingState.collectAsStateWithLifecycle()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (removed == true) {
            Text(
                text = stringResource(R.string.remove_ads_done),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            Text(
                text = stringResource(R.string.remove_ads_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.pending) {
                Text(
                    text = stringResource(R.string.billing_pending),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Button(
                onClick = { activity?.let(viewModel::buy) },
                enabled = activity != null && !state.busy && !state.pending,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        if (state.price != null) R.string.remove_ads_button_price
                        else R.string.remove_ads_button,
                        state.price ?: "",
                    )
                )
            }
        }
        // Next to Remove ads: an optional rewarded ad for one ad-free hour.
        if (removed != true) RewardedAdFreeAction(viewModel)
        TextButton(onClick = viewModel::restore, enabled = !state.busy) {
            Text(stringResource(R.string.remove_ads_restore))
        }
    }
}

/** The message for a billing outcome; shown once, from the activity. */
fun BillingEvent.messageRes(): Int = when (this) {
    BillingEvent.PURCHASED -> R.string.billing_purchased
    BillingEvent.PENDING -> R.string.billing_pending
    BillingEvent.CANCELLED -> R.string.billing_cancelled
    BillingEvent.UNAVAILABLE -> R.string.billing_unavailable
    BillingEvent.ERROR -> R.string.billing_error
    BillingEvent.RESTORED -> R.string.billing_restored
    BillingEvent.NOTHING_TO_RESTORE -> R.string.billing_nothing_to_restore
}
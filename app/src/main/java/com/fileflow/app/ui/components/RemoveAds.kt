package com.fileflow.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fileflow.app.R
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

/** The small, quiet link shown under the banner. */
@Composable
fun RemoveAdsLink(viewModel: AdsViewModel = hiltViewModel()) {
    val activity = LocalContext.current.findActivity()
    val state by viewModel.billingState.collectAsStateWithLifecycle()
    Text(
        text = stringResource(
            if (state.price != null) R.string.remove_ads_link_price else R.string.remove_ads_link,
            state.price ?: "",
        ),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = activity != null && !state.busy) { activity?.let(viewModel::buy) }
            .padding(vertical = 6.dp),
    )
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
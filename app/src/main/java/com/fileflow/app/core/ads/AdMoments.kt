package com.fileflow.app.core.ads

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Where a screen reports "the user just finished something successfully".
 *
 * ViewModels have no Activity, and an interstitial needs one, so they only
 * report the moment here; MainActivity collects it while it is resumed and
 * asks [InterstitialAdManager] whether an ad may be shown. Nothing is buffered
 * for later: a moment that nobody is listening to (the app in the background)
 * is dropped rather than shown when the user comes back.
 */
@Singleton
class AdMoments @Inject constructor() {

    private val _moments = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val moments: SharedFlow<Unit> = _moments.asSharedFlow()

    /**
     * Call only after a user-initiated operation completed successfully, never
     * on failures, cancellations, navigation or background work.
     */
    fun operationSucceeded() {
        _moments.tryEmit(Unit)
    }
}

/**
 * The interstitial frequency rules, free of the ad SDK and the clock so they
 * can be tested on the JVM:
 *  - never in the first [startupGraceMs] after the app started,
 *  - only on every [everyNth] qualifying moment,
 *  - at most one interstitial per [minIntervalMs].
 */
class InterstitialPacing(
    private val startedAtMs: Long,
    private val startupGraceMs: Long = 60_000L,
    private val minIntervalMs: Long = 3 * 60_000L,
    private val everyNth: Int = 2,
) {
    private var qualifyingMoments = 0
    private var lastShownAtMs: Long? = null

    /** Counts one qualifying moment and says whether an ad may be shown now. */
    @Synchronized
    fun onQualifyingMoment(nowMs: Long): Boolean {
        qualifyingMoments++
        if (qualifyingMoments % everyNth != 0) return false
        if (nowMs - startedAtMs < startupGraceMs) return false
        val last = lastShownAtMs
        if (last != null && nowMs - last < minIntervalMs) return false
        return true
    }

    /** Recorded only when an ad was actually shown. */
    @Synchronized
    fun onShown(nowMs: Long) {
        lastShownAtMs = nowMs
    }
}

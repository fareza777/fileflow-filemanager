package com.fileflow.app.core.ads

import com.fileflow.app.core.billing.EntitlementLogic
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InterstitialPacingTest {

    private val start = 1_000_000L
    private val minute = 60_000L

    @Test
    fun `only every second qualifying moment may show an ad`() {
        val pacing = InterstitialPacing(startedAtMs = start)
        val t = start + 2 * minute
        assertFalse(pacing.onQualifyingMoment(t))
        assertTrue(pacing.onQualifyingMoment(t))
        pacing.onShown(t)
        assertFalse(pacing.onQualifyingMoment(t + 10 * minute))
        assertTrue(pacing.onQualifyingMoment(t + 10 * minute))
    }

    @Test
    fun `nothing in the first minute after app start`() {
        val pacing = InterstitialPacing(startedAtMs = start)
        assertFalse(pacing.onQualifyingMoment(start + 10_000L))
        assertFalse("second moment, but still inside the first minute", pacing.onQualifyingMoment(start + 30_000L))
    }

    @Test
    fun `at most one interstitial per three minutes`() {
        val pacing = InterstitialPacing(startedAtMs = start)
        val t = start + 2 * minute
        pacing.onQualifyingMoment(t)
        assertTrue(pacing.onQualifyingMoment(t))
        pacing.onShown(t)
        pacing.onQualifyingMoment(t + minute)
        assertFalse("only one minute since the last interstitial", pacing.onQualifyingMoment(t + 2 * minute))
        pacing.onQualifyingMoment(t + 3 * minute)
        assertTrue(pacing.onQualifyingMoment(t + 4 * minute))
    }

    @Test
    fun `a moment that did not show an ad does not start the interval`() {
        val pacing = InterstitialPacing(startedAtMs = start)
        pacing.onQualifyingMoment(start + 10_000L)
        pacing.onQualifyingMoment(start + 20_000L) // blocked by the startup grace
        pacing.onQualifyingMoment(start + 2 * minute)
        assertTrue(pacing.onQualifyingMoment(start + 2 * minute))
    }

    @Test
    fun `rewarded ad-free hour hides ads until it ends`() {
        val now = 10_000_000L
        val until = now + 60 * minute
        assertFalse(EntitlementLogic.mayRequestAds(false, true, until, now))
        assertFalse(EntitlementLogic.mayRequestAds(false, true, until, until - 1))
        assertTrue(EntitlementLogic.mayRequestAds(false, true, until, until))
        assertTrue("no reward earned", EntitlementLogic.mayRequestAds(false, true, 0L, now))
        assertFalse("purchase still wins", EntitlementLogic.mayRequestAds(true, true, 0L, now))
        assertFalse("unknown entitlement still hides ads", EntitlementLogic.mayRequestAds(null, true, 0L, now))
    }

    @Test
    fun `rewarded offer only for someone who has not bought Remove ads`() {
        assertTrue(EntitlementLogic.mayOfferRewarded(false))
        assertFalse(EntitlementLogic.mayOfferRewarded(true))
        assertFalse(EntitlementLogic.mayOfferRewarded(null))
    }
}

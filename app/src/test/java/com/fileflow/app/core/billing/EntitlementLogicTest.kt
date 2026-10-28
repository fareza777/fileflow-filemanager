package com.fileflow.app.core.billing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementLogicTest {

    private fun purchase(
        kind: PurchaseKind,
        acknowledged: Boolean = false,
        id: String = REMOVE_ADS_PRODUCT_ID,
        token: String = "t-$kind-$acknowledged-$id",
    ) = PurchaseSnapshot(listOf(id), kind, acknowledged, token)

    @Test fun noPurchases_adsStay() {
        val d = EntitlementLogic.decide(emptyList())
        assertFalse(d.adsRemoved)
        assertFalse(d.pending)
        assertTrue(d.tokensToAcknowledge.isEmpty())
    }

    @Test fun completedPurchase_removesAds_andAcknowledgesOnce() {
        val p = purchase(PurchaseKind.PURCHASED, acknowledged = false, token = "abc")
        val d = EntitlementLogic.decide(listOf(p))
        assertTrue(d.adsRemoved)
        assertFalse(d.pending)
        assertEquals(listOf("abc"), d.tokensToAcknowledge)
    }

    @Test fun alreadyAcknowledged_isNotAcknowledgedAgain() {
        val d = EntitlementLogic.decide(listOf(purchase(PurchaseKind.PURCHASED, acknowledged = true)))
        assertTrue(d.adsRemoved)
        assertTrue(d.tokensToAcknowledge.isEmpty())
    }

    @Test fun pendingPurchase_doesNotRemoveAds_andIsNotAcknowledged() {
        val d = EntitlementLogic.decide(listOf(purchase(PurchaseKind.PENDING)))
        assertFalse(d.adsRemoved)
        assertTrue(d.pending)
        assertTrue(d.tokensToAcknowledge.isEmpty())
    }

    @Test fun otherProducts_areIgnored() {
        val d = EntitlementLogic.decide(listOf(purchase(PurchaseKind.PURCHASED, id = "something_else")))
        assertFalse(d.adsRemoved)
        assertFalse(d.pending)
        assertTrue(d.tokensToAcknowledge.isEmpty())
    }

    @Test fun unspecifiedState_neverGrants() {
        val d = EntitlementLogic.decide(listOf(purchase(PurchaseKind.OTHER)))
        assertFalse(d.adsRemoved)
        assertFalse(d.pending)
    }

    @Test fun purchasedWins_overStalePending() {
        val d = EntitlementLogic.decide(
            listOf(purchase(PurchaseKind.PENDING, token = "p"), purchase(PurchaseKind.PURCHASED, token = "q"))
        )
        assertTrue(d.adsRemoved)
        assertFalse(d.pending)
        assertEquals(listOf("q"), d.tokensToAcknowledge)
    }

    @Test fun bundleContainingTheProduct_counts() {
        val p = PurchaseSnapshot(listOf("other", REMOVE_ADS_PRODUCT_ID), PurchaseKind.PURCHASED, true, "x")
        assertTrue(EntitlementLogic.decide(listOf(p)).adsRemoved)
    }

    @Test fun adsNeedBothAnswers() {
        assertFalse("unknown entitlement must not show ads", EntitlementLogic.mayRequestAds(null, true))
        assertFalse("purchased", EntitlementLogic.mayRequestAds(true, true))
        assertFalse("no consent", EntitlementLogic.mayRequestAds(false, false))
        assertTrue(EntitlementLogic.mayRequestAds(false, true))
    }
}
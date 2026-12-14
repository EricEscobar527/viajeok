package cloud.doublee.viajeok.reader

import cloud.doublee.viajeok.reader.BillingSync.Companion.DAY
import cloud.doublee.viajeok.reader.BillingSync.Companion.HOUR
import cloud.doublee.viajeok.reader.BillingSync.Entitlement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The service's own billing re-check must lock exactly like the app does. */
class BillingSyncTest {
    private val now = 1_765_000_000_000L

    @Test
    fun billingOffNeverLocks() {
        assertEquals(0L, BillingSync.decideLock(false, null, now - 1, now))
        assertEquals(0L, BillingSync.decideLock(false, Entitlement(false, null), now + DAY, now))
    }

    @Test
    fun renewalMovesTheLockPastTheNewExpiry() {
        // Trial ended and Google charged: the backend returns the next period.
        val nextExpiry = now + 30 * DAY
        assertEquals(nextExpiry + DAY, BillingSync.decideLock(true, Entitlement(true, nextExpiry), now - HOUR, now))
    }

    @Test
    fun inactiveOrExpiredSubscriptionLocksNow() {
        assertEquals(now, BillingSync.decideLock(true, Entitlement(false, now + DAY), now + 2 * DAY, now))
        assertEquals(now, BillingSync.decideLock(true, Entitlement(true, now - 1), now + 2 * DAY, now))
    }

    @Test
    fun activeWithoutExpiryNeverLocks() {
        assertEquals(0L, BillingSync.decideLock(true, Entitlement(true, null), now, now))
    }

    @Test
    fun noPurchaseLocksSomeoneWhoNeverReopenedTheApp() {
        // Last opened while billing was off: no lock was ever set.
        assertEquals(now, BillingSync.decideLock(true, null, 0L, now))
    }

    @Test
    fun noPurchaseKeepsALockTheAppAlreadySet() {
        // A subscriber verified by an older app that never sent its token.
        assertEquals(now + 3 * DAY, BillingSync.decideLock(true, null, now + 3 * DAY, now))
        // Already locked: stays locked.
        assertEquals(now - DAY, BillingSync.decideLock(true, null, now - DAY, now))
    }

    @Test
    fun checksEveryTwelveHoursAndHourlyNearTheLock() {
        assertTrue(BillingSync.isDue(now, 0L, 0L))
        assertFalse(BillingSync.isDue(now, now - 11 * HOUR, 0L))
        assertTrue(BillingSync.isDue(now, now - 12 * HOUR, 0L))
        // A day before the lock (and after it), every hour.
        assertFalse(BillingSync.isDue(now, now - 30 * 60_000L, now + 10 * HOUR))
        assertTrue(BillingSync.isDue(now, now - HOUR, now + 10 * HOUR))
        assertTrue(BillingSync.isDue(now, now - HOUR, now - 5 * HOUR))
        assertFalse(BillingSync.isDue(now, now - HOUR, now + 3 * DAY))
        // Clock moved back: check.
        assertTrue(BillingSync.isDue(now, now + HOUR, 0L))
    }

    @Test
    fun readsTheBackendsTimes() {
        assertEquals(1_765_711_162_000L, BillingSync.parseTime("2025-12-14T11:19:22.000000Z"))
        assertEquals(1_765_711_162_000L, BillingSync.parseTime("2025-12-14T05:19:22-06:00"))
        assertEquals(null, BillingSync.parseTime(""))
    }

    @Test
    fun aCheckThatRacedANewPurchaseIsDropped() {
        // Seen on the owner's phone: locked with a lapsed tester purchase, a
        // check was in flight when they bought again; it must not lock again.
        val now = 1_000_000_000_000L
        assertTrue(BillingSync.changedMeanwhile(now, "old", now + 3 * DAY, "new"))
        assertTrue(BillingSync.changedMeanwhile(now, "old", now + 3 * DAY, "old"))
        assertTrue(BillingSync.changedMeanwhile(now, null, now, "new"))
        assertFalse(BillingSync.changedMeanwhile(now, "old", now, "old"))
        assertFalse(BillingSync.changedMeanwhile(0L, null, 0L, null))
    }
}

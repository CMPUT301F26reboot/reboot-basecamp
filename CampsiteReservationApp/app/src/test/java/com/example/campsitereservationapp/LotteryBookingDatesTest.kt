/**
 * Test for the booking date rules in OwnerLotteryCreationScreen:
 * blockedBookingDays and bookingStartsAfterLottery
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.ui.owner.blockedBookingDays
import com.example.campsitereservationapp.ui.owner.bookingStartsAfterLottery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Booking days for a lottery must all come after the lottery's last day. */
class LotteryBookingDatesTest {

    private val lotteryEnd = day(2027, 5, 31)

    @Test
    fun blockedBookingDays_shouldBlockTodayThroughLotteryEnd() {
        val blocked = blockedBookingDays(lotteryEnd, today = day(2027, 5, 29))

        assertEquals(listOf(day(2027, 5, 29), day(2027, 5, 30), day(2027, 5, 31)), blocked)
    }

    @Test
    fun blockedBookingDays_lotteryEndsToday_shouldBlockOnlyToday() {
        assertEquals(listOf(lotteryEnd), blockedBookingDays(lotteryEnd, today = lotteryEnd))
    }

    @Test
    fun bookingStartsAfterLottery_daysAfterEnd_shouldBeTrue() {
        assertTrue(bookingStartsAfterLottery(listOf(day(2027, 7, 9), day(2027, 7, 10)), lotteryEnd))
    }

    @Test
    fun bookingStartsAfterLottery_lotteryEndWithTime_shouldStillBlockThatDay() {
        // Saved lotteries end at 23:59:59, not midnight
        val savedEnd = java.util.Date(lotteryEnd.time + 23 * 60 * 60 * 1000L)

        assertFalse(bookingStartsAfterLottery(listOf(day(2027, 5, 31)), savedEnd))
        assertTrue(bookingStartsAfterLottery(listOf(day(2027, 6, 1)), savedEnd))
    }
}

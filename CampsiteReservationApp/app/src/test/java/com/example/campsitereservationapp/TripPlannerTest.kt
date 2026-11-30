/**
 * This file tests TripPlanner.kt, the logic behind the Trip Overview: check-in and check-out
 * times, the trip's phase, the countdown, the reminders, the forecast days and directions.
 *
 * AI use:
 * - Q: Which model and control classes are missing tests? Keep them simple.
 *   A: TripPlanner, the weather, Message and CampsiteQrLink; these tests were written using
 *      Claude's output.
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.entrant.TripOverview.Countdown
import com.example.campsitereservationapp.ui.entrant.TripOverview.TripPhase
import com.example.campsitereservationapp.ui.entrant.TripOverview.checkInTime
import com.example.campsitereservationapp.ui.entrant.TripOverview.checkOutTime
import com.example.campsitereservationapp.ui.entrant.TripOverview.countdown
import com.example.campsitereservationapp.ui.entrant.TripOverview.directionsUri
import com.example.campsitereservationapp.ui.entrant.TripOverview.forecastDays
import com.example.campsitereservationapp.ui.entrant.TripOverview.tripNotifications
import com.example.campsitereservationapp.ui.entrant.TripOverview.tripPhase
import com.example.campsitereservationapp.utils.appCalendar
import com.google.firebase.firestore.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date

/** Tests for TripPlanner.kt. The sample stay is the nights of July 10 and 11, 2027. */
class TripPlannerTest {

    private val stay = Reservation(dates = listOf(day(2027, 7, 11), day(2027, 7, 10)))

    /** [hour]:00 on the given day in the app's time zone. [month] is 1-based. */
    private fun at(year: Int, month: Int, day: Int, hour: Int): Date {
        val cal = appCalendar()
        cal.clear()
        cal.set(year, month - 1, day, hour, 0)
        return cal.time
    }

    @Test
    fun checkInAndOut_shouldBe2pmFirstDay_and11amAfterLastNight() {
        assertEquals(at(2027, 7, 10, 14), checkInTime(stay))
        assertEquals(at(2027, 7, 12, 11), checkOutTime(stay))
    }

    @Test
    fun tripPhase_shouldFollowCheckInAndCheckOut_andBeNullWhenCancelled() {
        assertEquals(TripPhase.Upcoming, tripPhase(stay, at(2027, 7, 10, 13)))
        assertEquals(TripPhase.InProgress, tripPhase(stay, at(2027, 7, 11, 9)))
        assertEquals(TripPhase.Ended, tripPhase(stay, at(2027, 7, 12, 11)))
        assertNull(tripPhase(Reservation(dates = stay.dates, status = "cancelled"), at(2027, 7, 1, 9)))
    }

    @Test
    fun countdown_shouldSplitIntoDaysHoursMinutes() {
        assertEquals(Countdown(1, 3, 0), countdown(at(2027, 7, 9, 11), at(2027, 7, 10, 14)))
        assertEquals(Countdown(0, 0, 0), countdown(at(2027, 7, 11, 9), at(2027, 7, 10, 14)))
    }

    @Test
    fun tripNotifications_shouldGiveDayBeforeAndCheckInMorning_leavingOutPastOnes() {
        val before = tripNotifications(stay, "Two Jack Lakeside", at(2027, 7, 1, 9))
        val afterFirst = tripNotifications(stay, "Two Jack Lakeside", at(2027, 7, 9, 15))

        assertEquals(listOf(at(2027, 7, 9, 14), at(2027, 7, 10, 8)), before.map { it.time })
        assertEquals(listOf("check-in-day"), afterFirst.map { it.kind })
    }
}

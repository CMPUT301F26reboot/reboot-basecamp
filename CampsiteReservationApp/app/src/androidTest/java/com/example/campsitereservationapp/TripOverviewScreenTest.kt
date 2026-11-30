/* File for Intent (Screen) tests for the TripOverviewScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for TripOverviewScreen. Similar to UserSignUpScreen"
* although, it looks like most of the logic is handled in other files and its pretty much just a display file."
* One or two tests would be sufficient.
*
* A. "Yes. Since TripOverviewScreen reads everything from the ViewModel and its logic is in helper functions that
* are covered by unit tests, there is only one test you can do:
*
* Test	What it checks
* unknownReservation_shouldCloseScreen	A reservation that doesn't exist closes the screen instead of crashing"
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import com.example.campsitereservationapp.ui.entrant.TripOverview.TripOverviewScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Intent test for the Trip Overview screen: a reservation that doesn't exist closes the screen.
 */
class TripOverviewScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun unknownReservation_shouldCloseScreen() {
        var timesWentBack = 0

        composeRule.setContent {
            TripOverviewScreen(
                reservationId = "reservation-that-does-not-exist",
                onBack = { timesWentBack++ }
            )
        }

        composeRule.waitUntil(timeoutMillis = 10_000) { timesWentBack > 0 }
        assertEquals(1, timesWentBack)
    }
}
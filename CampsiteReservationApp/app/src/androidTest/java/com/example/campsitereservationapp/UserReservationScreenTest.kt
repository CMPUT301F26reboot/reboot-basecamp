/* File for Intent (Screen) tests for the UserReservationsScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserReservationsScreen. Similar to ReservationDetailScreen"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself. Keep it short.
* please give some test data I can use as well"
*
* A. "UserReservationsScreen is already split into Screen and Content, so test UserReservationContent.
* Here are the tests you can do:
*
* Test	What it checks
* activeReservation_shouldShowCampsiteAndReserved	An active reservation shows its campsite, Cancel and Details
* activeReservation_tapCancel_shouldStartCancelling	Cancel starts cancelling that reservation
* cancelDialog_tapYesCancel_shouldConfirmCancel	The confirm dialog shows, and "Yes, cancel" confirms it
* pastReservation_tapReviews_shouldOpenReviews	A past reservation shows "Past reservation", no Cancel, and Reviews opens its reviews"
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ReservationFilter
import com.example.campsitereservationapp.ui.entrant.Reservations.UserReservationContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Date

/**
 * Intent tests for the entrant's Reservations screen: active reservations show and can be
 * cancelled after confirming, and past reservations show and can be reviewed.
 */
class UserReservationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val entrantId = "entrant-device-a81c4e07"
    private val oneDay = 24L * 60 * 60 * 1000

    private val twoJack = Listing(
        name = "Two Jack Lakeside",
        address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
        maxOccupancy = 6
    ).apply { id = "listing-two-jack" }

    /** A stay 30 days from now. */
    private val upcoming = Reservation(listOf(Date(System.currentTimeMillis() + 30 * oneDay)), entrantId, "listing-two-jack")
        .apply { id = "reservation-upcoming" }

    /** A stay that ended 60 days ago. */
    private val past = Reservation(listOf(Date(System.currentTimeMillis() - 60 * oneDay)), entrantId, "listing-two-jack")
        .apply { id = "reservation-past" }

    @Test
    fun activeReservation_shouldShowCampsiteAndReserved() {
        composeRule.setContent {
            UserReservationContent(
                filter = ReservationFilter.All,
                rows = listOf(upcoming to twoJack),
                isCancelling = false,
                pendingCancelId = null,
                onFilterChange = {},
                onBack = {},
                onOpen = {},
                onCancel = {},
                onDismissCancel = {},
                onConfirmCancel = {},
                onLeaveReview = {}
            )
        }

        composeRule.onNodeWithText("Two Jack Lakeside").assertExists()
        composeRule.onNodeWithText("Cancel").assertExists()
        composeRule.onNodeWithText("Details").assertExists()
    }

    @Test
    fun activeReservation_tapCancel_shouldStartCancelling() {
        var cancelled: Reservation? = null

        composeRule.setContent {
            UserReservationContent(
                filter = ReservationFilter.All,
                rows = listOf(upcoming to twoJack),
                isCancelling = false,
                pendingCancelId = null,
                onFilterChange = {},
                onBack = {},
                onOpen = {},
                onCancel = { cancelled = it },
                onDismissCancel = {},
                onConfirmCancel = {},
                onLeaveReview = {}
            )
        }

        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals("reservation-upcoming", cancelled?.id)
    }

    @Test
    fun cancelDialog_tapYesCancel_shouldConfirmCancel() {
        var confirmed = false

        composeRule.setContent {
            UserReservationContent(
                filter = ReservationFilter.All,
                rows = listOf(upcoming to twoJack),
                isCancelling = false,
                pendingCancelId = "reservation-upcoming",
                onFilterChange = {},
                onBack = {},
                onOpen = {},
                onCancel = {},
                onDismissCancel = {},
                onConfirmCancel = { confirmed = true },
                onLeaveReview = {}
            )
        }

        composeRule.onNodeWithText("Cancel this reservation?").assertExists()
        composeRule.onNodeWithText("Yes, cancel").performClick()

        assertTrue(confirmed)
    }

    @Test
    fun pastReservation_tapReviews_shouldOpenReviews() {
        var reviewed: String? = null

        composeRule.setContent {
            UserReservationContent(
                filter = ReservationFilter.Past,
                rows = listOf(past to twoJack),
                isCancelling = false,
                pendingCancelId = null,
                onFilterChange = {},
                onBack = {},
                onOpen = {},
                onCancel = {},
                onDismissCancel = {},
                onConfirmCancel = {},
                onLeaveReview = { reviewed = it }
            )
        }

        composeRule.onNodeWithText("Past reservation").assertExists()
        composeRule.onNodeWithText("Cancel").assertDoesNotExist()
        composeRule.onNodeWithText("Reviews").performClick()

        assertEquals("reservation-past", reviewed)
    }
}
/* File for Intent (Screen) tests for the ReservationDetailScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for ReservationDetailScreen. Similar to UserNotifications"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself. Keep it short.
* please give some test data I can use as well"
*
* A. "Split the screen into ReservationDetailScreen and ReservationDetailContent like your other screens,
* then test ReservationDetailContent. Here are the tests you can do:
*
* Test	What it checks
* bookedReservation_shouldShowConfirmationAndCsvButton	A booked reservation shows "Reservation Booked" and Download CSV
* cancelledReservation_shouldShowCancelledAndNoMessageOwner	A cancelled reservation shows "Reservation Cancelled" and no Message Owner
* tapMessageOwner_shouldOpenChatWithOwner	Message Owner opens the chat with the entrant and owner IDs
* tapDownloadCsv_shouldDownloadCsv	Download CSV starts the CSV download"
*
* Q. "So I need to create a ReservationDetailContent function and call it after all the viewModel functions in ReservationDetailScreen? "
* keep answer short."
*
* A. "Yes. You can pass the onClick function for the download csv button as something like onDownloadCsv..."
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.entrant.ReservationDetails.ReservationDetailContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Date

/**
 * Intent tests for the entrant's Reservation Details screen: booked and cancelled reservations
 * show the right status, Message Owner opens the chat, and Download CSV starts the download.
 */
class UserReservationDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val entrantId = "entrant-device-a81c4e07"
    private val ownerId = "owner-device-22be0d14"
    private val thirtyDaysFromNow = Date(System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000)

    private val twoJack = Listing(
        name = "Two Jack Lakeside",
        address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
        ownerID = ownerId
    ).apply { id = "listing-two-jack" }

    private val booked = Reservation(listOf(thirtyDaysFromNow), entrantId, "listing-two-jack")
        .apply { id = "reservation-booked" }

    private val cancelled = Reservation(listOf(thirtyDaysFromNow), entrantId, "listing-two-jack", status = "cancelled")
        .apply { id = "reservation-cancelled" }

    @Test
    fun bookedReservation_shouldShowConfirmationAndCsvButton() {
        composeRule.setContent {
            ReservationDetailContent(
                reservation = booked,
                listing = twoJack,
                onTripOverview = {},
                onBack = {},
                onChat = { _, _ -> },
                onDownloadCsv = {}
            )
        }

        composeRule.onNodeWithText("Two Jack Lakeside").assertExists()
        composeRule.onNodeWithText("Reservation Booked").assertExists()
        composeRule.onNodeWithText("Download CSV").assertExists()
    }

    @Test
    fun cancelledReservation_shouldShowCancelledAndNoMessageOwner() {
        composeRule.setContent {
            ReservationDetailContent(
                reservation = cancelled,
                listing = twoJack,
                onTripOverview = {},
                onBack = {},
                onChat = { _, _ -> },
                onDownloadCsv = {}
            )
        }

        composeRule.onNodeWithText("Reservation Cancelled").assertExists()
        composeRule.onNodeWithText("Message Owner").assertDoesNotExist()
    }

    @Test
    fun tapMessageOwner_shouldOpenChatWithOwner() {
        var chattedWith: String? = null

        composeRule.setContent {
            ReservationDetailContent(
                reservation = booked,
                listing = twoJack,
                onTripOverview = {},
                onBack = {},
                onChat = { _, otherId -> chattedWith = otherId },
                onDownloadCsv = {}
            )
        }

        composeRule.onNodeWithText("Message Owner").performScrollTo().performClick()

        assertEquals(ownerId, chattedWith)
    }

    @Test
    fun tapDownloadCsv_shouldDownloadCsv() {
        var downloaded = false

        composeRule.setContent {
            ReservationDetailContent(
                reservation = booked,
                listing = twoJack,
                onTripOverview = {},
                onBack = {},
                onChat = { _, _ -> },
                onDownloadCsv = { downloaded = true }
            )
        }

        composeRule.onNodeWithText("Download CSV").performScrollTo().performClick()

        assertTrue(downloaded)
    }
}
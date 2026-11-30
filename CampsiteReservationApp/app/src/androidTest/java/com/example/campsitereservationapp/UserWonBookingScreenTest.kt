/* File for Intent (Screen) tests for the UserWonBookingScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserWonBookingScreen. Similar to UserHomeScreen"
* can you please give me 3-4 tests I can do for this screen? please give some test data I can use as well.
* Keep it short."
*
* A. "UserWonBookingScreen is already split into Screen and Content, so test UserWonBookingContent.
* Here are the tests you can do:
*
* Test	What it checks
* noDatesAvailable_shouldShowMessageAndDisableBook	With no dates left, the message shows and Book is disabled
* tapBook_thenConfirm_shouldBook	Book opens the confirm dialog, and confirming books the stay
* tapDecline_thenConfirm_shouldDecline	Decline Offer opens the confirm dialog, and confirming declines
* rules_tapAccept_shouldAcceptRules	The campsite's rules show, and tapping accept accepts them""
*
* */

package com.example.campsitereservationapp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.campsitereservationapp.ui.entrant.WonBooking.UserWonBookingContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Won Booking screen (US 01.04.01 view reservable dates,
 * US 01.05.01 book, US 01.04.03 decline, US 02.11.01 accept rules).
 */
class UserWonBookingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val twoJackRules = "Quiet hours 10 PM - 7 AM\nNo glass bottles"

    @Test
    fun noDatesAvailable_shouldShowMessageAndDisableBook() {
        composeRule.setContent {
            UserWonBookingContent(
                isLoading = false,
                name = "Two Jack Lakeside",
                address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
                rating = 4.7,
                reviewNum = 23,
                maxOccupancy = 6,
                ownerName = "Sam Owner",
                description = "Lakeside sites with mountain views.",
                tags = emptyList(),
                photoUrls = emptyList(),
                rules = "",
                rulesAccepted = false,
                onRulesAcceptedChange = {},
                bookableDays = emptySet(),
                selectedDays = emptySet(),
                initialMonth = null,
                noDatesAvailable = true,
                canBook = false,
                isDeclining = false,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onDayClick = {},
                onBook = {},
                onDecline = {}
            )
        }

        composeRule.onNodeWithText("No dates are available for this campsite right now.")
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithText("Book").assertIsNotEnabled()
    }

    @Test
    fun tapBook_thenConfirm_shouldBook() {
        var booked = false

        composeRule.setContent {
            UserWonBookingContent(
                isLoading = false,
                name = "Two Jack Lakeside",
                address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
                rating = 4.7,
                reviewNum = 23,
                maxOccupancy = 6,
                ownerName = "Sam Owner",
                description = "Lakeside sites with mountain views.",
                tags = emptyList(),
                photoUrls = emptyList(),
                rules = "",
                rulesAccepted = false,
                onRulesAcceptedChange = {},
                bookableDays = emptySet(),
                selectedDays = emptySet(),
                initialMonth = null,
                noDatesAvailable = false,
                canBook = true,
                isDeclining = false,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onDayClick = {},
                onBook = { booked = true },
                onDecline = {}
            )
        }

        composeRule.onNodeWithText("Book").performClick()
        composeRule.onNodeWithText("Book Two Jack Lakeside?").assertExists()
        composeRule.onNode(hasText("Book") and hasAnyAncestor(isDialog())).performClick()

        assertTrue(booked)
    }

    @Test
    fun tapDecline_thenConfirm_shouldDecline() {
        var declined = false

        composeRule.setContent {
            UserWonBookingContent(
                isLoading = false,
                name = "Two Jack Lakeside",
                address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
                rating = 4.7,
                reviewNum = 23,
                maxOccupancy = 6,
                ownerName = "Sam Owner",
                description = "Lakeside sites with mountain views.",
                tags = emptyList(),
                photoUrls = emptyList(),
                rules = "",
                rulesAccepted = false,
                onRulesAcceptedChange = {},
                bookableDays = emptySet(),
                selectedDays = emptySet(),
                initialMonth = null,
                noDatesAvailable = false,
                canBook = false,
                isDeclining = false,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onDayClick = {},
                onBook = {},
                onDecline = { declined = true }
            )
        }

        composeRule.onNodeWithText("Decline Offer").performClick()
        composeRule.onNodeWithText("Decline this offer?").assertExists()
        composeRule.onNodeWithText("Decline offer").performClick()

        assertTrue(declined)
    }

    @Test
    fun rules_tapAccept_shouldAcceptRules() {
        var accepted: Boolean? = null

        composeRule.setContent {
            UserWonBookingContent(
                isLoading = false,
                name = "Two Jack Lakeside",
                address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
                rating = 4.7,
                reviewNum = 23,
                maxOccupancy = 6,
                ownerName = "Sam Owner",
                description = "Lakeside sites with mountain views.",
                tags = emptyList(),
                photoUrls = emptyList(),
                rules = twoJackRules,
                rulesAccepted = false,
                onRulesAcceptedChange = { accepted = it },
                bookableDays = emptySet(),
                selectedDays = emptySet(),
                initialMonth = null,
                noDatesAvailable = false,
                canBook = false,
                isDeclining = false,
                snackbarHostState = SnackbarHostState(),
                onBack = {},
                onDayClick = {},
                onBook = {},
                onDecline = {}
            )
        }

        composeRule.onNodeWithText("Quiet hours 10 PM - 7 AM").performScrollTo().assertExists()
        composeRule.onNodeWithText("Accept rules & policies").performScrollTo().performClick()

        assertEquals(true, accepted)
    }
}
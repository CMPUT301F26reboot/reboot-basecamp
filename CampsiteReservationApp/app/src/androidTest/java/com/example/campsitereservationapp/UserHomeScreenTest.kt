/* File for Intent (Screen) tests for the UserHomeScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserHomeScreen. Similar to TripOverviewScreen"
* can you please give me 3-4 tests I can do for this screen? please give some test data I can use as well"
*
* A. "UserHomeScreen is already split into Screen and Content, so test UserHomeContent.
* Here are the tests you can do:
*
* Test	What it checks
* homeScreen_shouldShowAllButtons	Search Campsites, My Lotteries, My Reservations and Notifications are shown
* tapSearchCampsites_shouldOpenSearch	Search Campsites opens campsite search
* tapMyLotteriesAndReservations_shouldOpenThem	My Lotteries and My Reservations open their screens
* tapProfile_shouldOpenProfile	The profile button opens the profile"
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.ui.entrant.UserHomeContent
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Home screen: every button is shown and opens its screen.
 */
class UserHomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val entrantId = "entrant-device-a81c4e07"

    @Test
    fun homeScreen_shouldShowAllButtons() {
        composeRule.setContent {
            UserHomeContent(
                profileId = entrantId,
                onBack = {},
                onSearchCampsites = {},
                onMyLotteries = {},
                onMyReservations = {},
                onNotifications = {},
                onProfile = {}
            )
        }

        composeRule.onNodeWithText("Search Campsites").assertExists()
        composeRule.onNodeWithText("My Lotteries").assertExists()
        composeRule.onNodeWithText("My Reservations").assertExists()
        composeRule.onNodeWithText("Notifications").assertExists()
    }

    @Test
    fun tapSearchCampsites_shouldOpenSearch() {
        var openedSearch = false

        composeRule.setContent {
            UserHomeContent(
                profileId = entrantId,
                onBack = {},
                onSearchCampsites = { openedSearch = true },
                onMyLotteries = {},
                onMyReservations = {},
                onNotifications = {},
                onProfile = {}
            )
        }

        composeRule.onNodeWithText("Search Campsites").performClick()

        assertTrue(openedSearch)
    }

    @Test
    fun tapMyLotteriesAndReservations_shouldOpenThem() {
        var openedLotteries = false
        var openedReservations = false

        composeRule.setContent {
            UserHomeContent(
                profileId = entrantId,
                onBack = {},
                onSearchCampsites = {},
                onMyLotteries = { openedLotteries = true },
                onMyReservations = { openedReservations = true },
                onNotifications = {},
                onProfile = {}
            )
        }

        composeRule.onNodeWithText("My Lotteries").performClick()
        composeRule.onNodeWithText("My Reservations").performClick()

        assertTrue(openedLotteries)
        assertTrue(openedReservations)
    }

    @Test
    fun tapProfile_shouldOpenProfile() {
        var openedProfile = false

        composeRule.setContent {
            UserHomeContent(
                profileId = entrantId,
                onBack = {},
                onSearchCampsites = {},
                onMyLotteries = {},
                onMyReservations = {},
                onNotifications = {},
                onProfile = { openedProfile = true }
            )
        }

        composeRule.onNodeWithContentDescription("Profile").performClick()

        assertTrue(openedProfile)
    }
}
/* File for Intent (Screen) tests for the UserWonSelectionScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserWonSelectionScreen. Similar to UserWonBookingScreen"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself.
* please give some test data I can use as well. Keep it short."
*
* A. "UserWonSelectionScreen isn't split into Screen and Content, so test UserWonSelectionCampsiteCard,
* plus the Book button on the screen. Here are the tests you can do:
*
* Test	What it checks
* campsiteCard_shouldShowCampsiteDetails	A won campsite shows its name, address and guests
* campsiteCard_tap_shouldSelectCampsite	Tapping a campsite selects it
* fullyBookedCampsite_shouldNotBeSelectable	A fully booked campsite says so and can't be selected
* nothingSelected_bookButtonShouldBeDisabled	Book Campsite is disabled until a campsite is selected""
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.ui.entrant.WonSelection.UserWonSelectionCampsiteCard
import com.example.campsitereservationapp.ui.entrant.WonSelection.UserWonSelectionScreen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Won Selection screen: won campsites show their details and can be
 * selected, fully booked ones can't, and Book Campsite needs a selection.
 */
class UserWonSelectionScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val twoJack = Listing(
        name = "Two Jack Lakeside",
        address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
        maxOccupancy = 6
    ).apply { id = "listing-two-jack" }

    @Test
    fun campsiteCard_shouldShowCampsiteDetails() {
        composeRule.setContent {
            UserWonSelectionCampsiteCard(listing = twoJack)
        }

        composeRule.onNodeWithText("Two Jack Lakeside").assertExists()
        composeRule.onNodeWithText("Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2").assertExists()
        composeRule.onNodeWithText("Up to 6 guests").assertExists()
        composeRule.onNodeWithText("Select campsite").assertExists()
    }

    @Test
    fun campsiteCard_tap_shouldSelectCampsite() {
        var selected = false

        composeRule.setContent {
            UserWonSelectionCampsiteCard(
                listing = twoJack,
                onSelect = { selected = true }
            )
        }

        composeRule.onNodeWithText("Two Jack Lakeside").performClick()

        assertTrue(selected)
    }

    @Test
    fun fullyBookedCampsite_shouldNotBeSelectable() {
        var selected = false

        composeRule.setContent {
            UserWonSelectionCampsiteCard(
                listing = twoJack,
                isFullyBooked = true,
                onSelect = { selected = true }
            )
        }

        composeRule.onNodeWithText("Fully booked, no dates left").assertExists()
        composeRule.onNodeWithText("Two Jack Lakeside").performClick()

        assertFalse(selected)
    }

    @Test
    fun nothingSelected_bookButtonShouldBeDisabled() {
        composeRule.setContent {
            UserWonSelectionScreen(
                lotteryId = "lottery-that-does-not-exist",
                onBack = {},
                onFinished = {}
            )
        }

        composeRule.onNodeWithText("Book Campsite").assertIsNotEnabled()
    }
}
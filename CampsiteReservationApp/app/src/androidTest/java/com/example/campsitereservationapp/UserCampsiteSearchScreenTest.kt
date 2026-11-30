/* File for intent (Screen) tests for the UserCampsiteSearchScreen
*
* AI Use:
*
* Claude Opus 5.5, 2026/11/30
* Q. "Hey Claude, I am trying to write the users screen tests. I completed UserCampsiteDetailsScreenTest (pasted)
* but am unsure how to do UserCampsiteSearchScreenTest (files pasted). Should I simply test the CampsiteCard because that's
* the only thing I can pass any values into? Please provide 3 or so tests I can do."
*
* A. "Yes, testing the card is the right idea, and you can also add one test for the screen itself.
* Because the screen isn't split into Screen and Content, the search results can't be tested without a real database.
* But the card is what shows each result, so testing it covers what matters to the user:
*
* Test	What it checks
* searchResult_shouldShowCampsiteDetails	A result shows the campsite's name, address and number of guests
* searchResult_tapDetails_shouldOpenCampsite	Tapping Details opens that campsite
* tapDates_shouldOpenDatePicker	Tapping the Dates field opens the calendar to pick dates
*
* The third test draws the real screen, so its ViewModel connects to your real Firebase while the test runs.
* It only checks the date picker and doesn't depend on what's in the database, so that's fine. It just needs the emulator to
* have internet, like when you run the app."
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.ui.entrant.CampsiteSearch.CampsiteCard
import com.example.campsitereservationapp.ui.entrant.CampsiteSearch.UserCampsiteSearchScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Browse Campsites screen: search results show each campsite's
 * details, Details opens the campsite, and the Dates field opens the date picker.
 */
class UserCampsiteSearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val twoJack = Listing(
        name = "Two Jack Lakeside",
        address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
        maxOccupancy = 6
    ).apply { id = "listing-two-jack" }

    @Test
    fun searchResult_shouldShowCampsiteDetails() {

        composeRule.setContent { CampsiteCard(listing = twoJack, onDetailsClick = {}) }
        composeRule.onNodeWithText("Two Jack Lakeside").assertExists()
        composeRule.onNodeWithText("Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2").assertExists()
        composeRule.onNodeWithText("Up to 6 Guests").assertExists()
    }

    @Test
    fun searchResult_tapDetails_shouldOpenCampsite() {
        var opened = false

        composeRule.setContent { CampsiteCard(listing = twoJack, onDetailsClick = { opened = true }) }
        composeRule.onNodeWithText("Details").performClick()

        assertTrue(opened)
    }

    @Test
    fun tapDates_shouldOpenDatePicker() {

        composeRule.setContent { UserCampsiteSearchScreen(onBack = {}, onToDetails = { _, _, _ -> }) }
        composeRule.onNodeWithContentDescription("Select Dates").performClick()
        composeRule.onNodeWithText("Select Dates").assertExists() // the calendar dialog's title
    }
}
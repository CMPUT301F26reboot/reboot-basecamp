/* File for Intent (Screen) tests for the UserReviewsScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserReviewsScreen. Similar to UserReservationsScreen"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself. Keep it short.
* Please give test data as well. This one seems small, with few tests I imagine, most are covered by the ViewModel test anyway"
*
* A. "UserReviewsScreen reads everything from the ViewModel and isn't split into Screen and Content,
* so only test what doesn't depend on the database. Here are the tests you can do:
*
* Test	What it checks
* unknownCampsite_shouldShowOnlyBackButton	A campsite that doesn't exist shows just the back button instead of crashing
* backButton_clicked_shouldGoBack	The back button goes back"
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.ui.entrant.Reviews.UserReviewsScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Reviews screen: a missing campsite shows only the back button,
 * and the back button goes back.
 */
class UserReviewsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun unknownCampsite_shouldShowOnlyBackButton() {
        composeRule.setContent {
            UserReviewsScreen(
                listingId = "listing-does-not-exist",
                onBack = {}
            )
        }

        composeRule.onNodeWithContentDescription("Back").assertExists()
        composeRule.onNodeWithText("Reviews").assertDoesNotExist()
    }

    @Test
    fun backButton_clicked_shouldGoBack() {
        var wentBack = false

        composeRule.setContent {
            UserReviewsScreen(
                listingId = "listing-does-not-exist",
                onBack = { wentBack = true }
            )
        }

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(wentBack)
    }
}
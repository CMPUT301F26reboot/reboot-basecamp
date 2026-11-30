/* File for Intent (Screen) tests for the UserNotificationsScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserNotificationsScreen. Similar to UserCurrentLotteries"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself. Keep it short.
* Please give some test data I can use as well."
*
* A. "Since UserNotificationsContent takes the whole ViewModel, test the parts of the screen that don't
* depend on what's in the database. Here are the tests you can do:
*
* Test	What it checks
* notificationsScreen_shouldShowHeaderToggleAndSearch	The header, notifications toggle and search bar are shown
* typingInSearch_shouldShowSearchText	Typing in the search bar updates the search text
* backButton_clicked_shouldGoBack	The back button goes back"
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.campsitereservationapp.ui.entrant.Notifications.UserNotificationsScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Notifications screen: the header, notifications toggle and
 * search bar are shown, and searching updates the search text.
 */
class UserNotificationsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val entrantId = "entrant-device-a81c4e07"

    @Test
    fun notificationsScreen_shouldShowHeaderToggleAndSearch() {
        composeRule.setContent {
            UserNotificationsScreen(
                profileId = entrantId,
                onBack = {},
                onOpenNotif = { _, _, _ -> }
            )
        }

        composeRule.onNodeWithText("Notifications").assertExists()
        composeRule.onNodeWithText("Receive Notifications").assertExists()
        composeRule.onNodeWithText("Search Notifications").assertExists()
    }

    @Test
    fun typingInSearch_shouldShowSearchText() {
        composeRule.setContent {
            UserNotificationsScreen(
                profileId = entrantId,
                onBack = {},
                onOpenNotif = { _, _, _ -> }
            )
        }

        composeRule.onNodeWithText("Search Notifications").performTextInput("Reservation")

        composeRule.onNodeWithText("Reservation").assertExists()
    }

    @Test
    fun backButton_clicked_shouldGoBack() {
        var wentBack = false

        composeRule.setContent {
            UserNotificationsScreen(
                profileId = entrantId,
                onBack = { wentBack = true },
                onOpenNotif = { _, _, _ -> }
            )
        }

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(wentBack)
    }
}

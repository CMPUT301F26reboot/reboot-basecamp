/* File for Intent (Screen) tests for the UserCurrentLotteriesScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserCurrentLotteries and LotteryCard. Similar to UserCampsiteSearch"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself. Keep it short."
*
* A. "Since this screen also isn't split into Screen and Content, test UserLotteryCard. Here are the tests you can do:
*
* Test	What it checks
* lotteryCard_shouldShowTitleAndEntrantsJoined	A lottery shows its name and "2 / 50" entrants joined
* ongoingLottery_tapLeave_shouldLeaveThatLottery	Leave sends the right lottery and the entrant's ID
* wonLottery_tapClaim_shouldClaimThatLottery	Claim sends the won lottery, which opens booking
* lotteryWithoutTitleOrDates_shouldShowPlaceholders	Missing data shows "Untitled lottery" and "No dates set" instead of crashing"
*
* Q. "Can you please give some test data I can use as well"
*
* */

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Lottery
import com.example.campsitereservationapp.ui.entrant.CurrentLotteries.UserLotteryCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Current Lotteries Screen: lotteries show their name,
 * entrants joined vs capacity, and a Claim or Leave Lottery button depending on whether
 * the entrant won or is still waiting.
 */
class UserCurrentLotteriesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val entrantId = "entrant-device-a81c4e07"

    /** The entrant is on this waitlist. */
    private val julyLottery = Lottery(campsiteIDs = listOf("listing-tunnel-mtn")).apply {
        id = "lottery-jul-2027-banff"
        title = "July Long Weekend - Banff"
        waitlist = listOf("entrant-device-0c9d55e1", entrantId)
        waitlistCapacity = 50
    }

    /** The entrant was selected in this one. */
    private val augustLottery = Lottery(campsiteIDs = listOf("listing-two-jack")).apply {
        id = "lottery-aug-2027-banff"
        title = "August Banff Weekend"
        selectedlist = listOf(entrantId)
    }

    @Test
    fun lotteryCard_shouldShowTitleAndEntrantsJoined() {
        composeRule.setContent {
            UserLotteryCard(
                lottery = julyLottery,
                imageURL = "",
                profileId = entrantId,
                buttonLabel = "Leave Lottery",
                onClick = {_, _ ->}
            )
        }

        composeRule.onNodeWithText("July Long Weekend - Banff").assertExists()
        composeRule.onNodeWithText("Entrants Joined").assertExists()
        composeRule.onNodeWithText("2 / 50").assertExists()
    }

    @Test
    fun ongoingLottery_tapLeave_shouldLeaveThatLottery() {
        var leaveLottery: Lottery? = null
        var givenProfileId: String? = null

        composeRule.setContent {
            UserLotteryCard(
                lottery = julyLottery,
                imageURL = "",
                profileId = entrantId,
                buttonLabel = "Leave Lottery",
                onClick = { lottery, profileId ->
                    leaveLottery = lottery
                    givenProfileId = profileId
                }
            )
        }

        composeRule.onNodeWithText("Leave Lottery").performClick()

        assertEquals("lottery-jul-2027-banff", leaveLottery?.id)
        assertEquals(entrantId, givenProfileId)
    }

    @Test
    fun wonLottery_tapClaim_shouldClaimThatLottery() {
        var claimedLottery: Lottery? = null

        composeRule.setContent {
            UserLotteryCard(
                lottery = augustLottery,
                imageURL = "",
                profileId = entrantId,
                buttonLabel = "Claim",
                onClick = { lottery, _ ->
                    claimedLottery = lottery
                }
            )
        }

        composeRule.onNodeWithText("Claim").performClick()

        assertEquals("lottery-aug-2027-banff", claimedLottery?.id)
    }

    @Test
    fun lotteryWithoutTitleOrDates_shouldShowPlaceholders() {
        val bare = Lottery().apply { id = "lottery-bare" }

        composeRule.setContent {
            UserLotteryCard(
                lottery = bare,
                imageURL = "",
                profileId = entrantId,
                buttonLabel = "Leave Lottery",
                onClick = { _, _ -> }
            )
        }

        composeRule.onNodeWithText("Untitled lottery").assertExists()
        composeRule.onNodeWithText("No dates set").assertExists()
    }
}
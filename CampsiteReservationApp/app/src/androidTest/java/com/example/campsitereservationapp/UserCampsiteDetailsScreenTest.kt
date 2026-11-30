/* File for intent (Screen) tests for the UserCampsiteDetails Screen */

package com.example.campsitereservationapp

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.campsitereservationapp.ui.entrant.CampsiteDetails.LotteryCardInfo
import com.example.campsitereservationapp.ui.entrant.CampsiteDetails.UserCampsiteDetailsContent
import com.google.firebase.firestore.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Campsite Details screen
 * (US 01.01.05 view campsite details, US 01.01.06 view its lotteries, US 01.02.01 join a waitlist).
 * Uses the stateless content so no database is needed.
 */
class UserCampsiteDetailsScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val julyLottery = LotteryCardInfo(
        id = "lottery-july",
        title = "July Long Weekend - Banff",
        lotteryRange = "Jul 9, 2027 - Jul 11, 2027",
        waitlistCount = 12,
        waitlistCapacity = 50,
        imageUrl = null
    )

    /** Shows Two Jack Lakeside with the given selection and capacity. */
    private fun showTwoJack(
        selectedLotteryId: String? = null,
        hasCapacity: Boolean = true,
        onSelectLottery: (String) -> Unit = {},
        onJoin: (String) -> Unit = {}
    ) {
        composeRule.setContent {
            UserCampsiteDetailsContent(
                isLoading = false,
                name = "Two Jack Lakeside",
                address = "Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2",
                rating = 4.7,
                reviewNum = 23,
                maxOccupancy = 6,
                ownerName = "Sam Owner",
                description = "Lakeside sites with mountain views and fire pits.",
                tags = listOf("Fire Pit", "Lake View"),
                photoUrls = emptyList(),
                geolocation = GeoPoint(0.0, 0.0), // skips the map
                lotteryDays = emptySet(),
                desiredDaysRange = "No date chosen: all lotteries",
                initialMonth = null,
                lotteries = listOf(julyLottery),
                selectedLotteryId = selectedLotteryId,
                hasCapacity = hasCapacity,
                onSelectLottery = onSelectLottery,
                onJoin = onJoin,
                onBack = {},
                onReviewClick = {}
            )
        }
    }

    @Test
    fun showsCampsiteDetails() {
        showTwoJack()

        composeRule.onNodeWithText("Two Jack Lakeside").assertExists()
        composeRule.onNodeWithText("Lake Minnewanka Scenic Dr, Banff, AB T1L 1K2").assertExists()
        composeRule.onNodeWithText("4.7 (23 reviews)").assertExists()
        composeRule.onNodeWithText("Sam Owner").assertExists()
    }

    @Test
    fun tappingLottery_shouldSelectIt() {
        var selected: String? = null
        showTwoJack(onSelectLottery = { selected = it })

        composeRule.onNodeWithText("July Long Weekend - Banff").performScrollTo().performClick()

        assertEquals("lottery-july", selected)
    }

    @Test
    fun joinLottery_withLotterySelected_shouldJoinIt() {
        var joined: String? = null
        showTwoJack(selectedLotteryId = "lottery-july", onJoin = { joined = it })

        composeRule.onNodeWithText("Join lottery").assertIsEnabled().performClick()

        assertEquals("lottery-july", joined)
    }

    @Test
    fun joinLottery_waitlistFull_shouldBeDisabled() {
        showTwoJack(selectedLotteryId = "lottery-july", hasCapacity = false)

        composeRule.onNodeWithText("Join lottery").assertIsNotEnabled()
    }
}
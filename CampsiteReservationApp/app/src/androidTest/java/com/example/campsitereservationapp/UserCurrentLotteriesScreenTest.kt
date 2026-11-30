/* File for Intent (Screen) tests for the UserCurrentLotteriesScreen*/

package com.example.campsitereservationapp

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Lottery
import com.example.campsitereservationapp.ui.entrant.CurrentLotteries.UserLotteryCard
import com.example.campsitereservationapp.ui.entrant.CampsiteSearch.UserCampsiteSearchScreen
import com.example.campsitereservationapp.ui.entrant.CurrentLotteries.UserCurrentLotteriesScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the entrant's Current Lotteries Screen: lotteries show image, name
 * registration window, booking stay, entrants joined vs capacity, and claim/leave button depending on
 * if its active or not
 */
class UserCurrentLotteriesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val entrantId = "entrant-device-a81c4e07"

    private val twoJack = Listing(name = "Two Jack Lakeside", photoUrls = listOf("/9j/4AAQSkZJRgABAQ-twojack"))
        .apply { id = "listing-two-jack" }
    private val tunnelMountain = Listing(name = "Tunnel Mountain Village II", photoUrls = listOf("/9j/4AAQSkZJRgABAQ-tunnel"))
        .apply { id = "listing-tunnel-mtn" }

    /** The entrant is on this waitlist. */
    private val julyLottery = Lottery(campsiteIDs = listOf("listing-tunnel-mtn")).apply {
        id = "lottery-jul-2027-banff"
        waitlist = listOf("entrant-device-0c9d55e1", entrantId)
    }

    /** The entrant was selected in this one. */
    private val augustLottery = Lottery(campsiteIDs = listOf("listing-two-jack")).apply {
        id = "lottery-aug-2027-banff"
        selectedlist = listOf(entrantId)
    }

    /** The entrant isn't in this one at all. */
    private val septemberLottery = Lottery(campsiteIDs = listOf("listing-two-jack")).apply {
        id = "lottery-sep-2027-banff"
        waitlist = listOf("entrant-device-5be2f310")
    }
}
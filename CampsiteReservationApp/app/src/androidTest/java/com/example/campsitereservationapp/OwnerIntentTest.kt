/**
 * Intent tests for the most important owner flows: seeing their campsites, editing one, showing
 * its QR code, registering a campsite, creating a lottery, and answering another owner's lottery
 * invitation. Each test shows
 * the screen's stateless Content, so no Firestore is needed.
 *
 * AI use:
 * - Q: As a senior automation tester, which owner intent tests are the most important that cover
 *      all aspects of the code?
 *   A: One test per core owner user story: viewing campsites and opening their details,
 *      registering a campsite (Publish only when the form is valid), creating a lottery, and
 *      accepting or declining another owner's invitation. The rest of the owner logic is
 *      covered by the ViewModel unit tests.
 * - Q: Can you confirm there are no other very important tests I am missing from my user stories
 *      apart from the ones you've covered?
 *   A: Editing a campsite and its QR code (US 02.02.01) were added. The waitlist, reservation
 *      details/reject and sending notifications have no intent tests because their screens
 *      read their ViewModels directly (Firestore)
 */
package com.example.campsitereservationapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.ui.owner.CampsiteList.OwnerListingsContent
import com.example.campsitereservationapp.ui.owner.CampsiteRegister.OwnerCampDetailsContent
import com.example.campsitereservationapp.ui.owner.Lotterylist.LotteryFilter
import com.example.campsitereservationapp.ui.owner.Lotterylist.LotteryInvite
import com.example.campsitereservationapp.ui.owner.Lotterylist.OwnerLotteryInvitationsContent
import com.example.campsitereservationapp.ui.owner.Lotterylist.OwnerLotteryListContent
import com.google.firebase.firestore.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

@RunWith(AndroidJUnit4::class)
class OwnerIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val twoJack = Listing(name = "Two Jack Lakeside", maxOccupancy = 6).apply { id = "listing-two-jack" }

    /** The owner sees their campsites and Details opens the one tapped. */
    @Test
    fun ownerListings_showsCampsite_andDetailsOpensIt() {
        var opened: Listing? = null
        composeRule.setContent {
            OwnerListingsContent(listOf(twoJack), onBack = {}, onRegisterNew = {}, onDetails = { opened = it }, onEdit = {})
        }

        composeRule.onNodeWithText("Two Jack Lakeside").assertExists()
        composeRule.onNodeWithText("Details").performClick()

        assertEquals(twoJack, opened)
    }

    /** The edit icon opens the edit form for that campsite. */
    @Test
    fun ownerListings_editOpensThatCampsite() {
        var edited: Listing? = null
        composeRule.setContent {
            OwnerListingsContent(listOf(twoJack), onBack = {}, onRegisterNew = {}, onDetails = {}, onEdit = { edited = it })
        }

        composeRule.onNodeWithContentDescription("Edit").performClick()

        assertEquals(twoJack, edited)
    }

    /** The QR icon shows the campsite's QR code with a Download button (US 02.02.01). */
    @Test
    fun ownerListings_qrCodeShowsDialogWithDownload() {
        composeRule.setContent {
            OwnerListingsContent(listOf(twoJack), onBack = {}, onRegisterNew = {}, onDetails = {}, onEdit = {})
        }

        composeRule.onNodeWithContentDescription("QR code").performClick()

        composeRule.onNodeWithText("Download PNG").assertIsDisplayed()
    }

    /** Publish Listing is disabled until the form is valid, then publishes (US 02.01.01). */
    @Test
    fun registerCampsite_publishOnlyWhenFormIsValid() {
        registerScreen(canPublish = false)
        composeRule.onNodeWithText("Publish Listing").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun registerCampsite_validForm_publishes() {
        var published = false
        registerScreen(canPublish = true, onPublish = { published = true })

        composeRule.onNodeWithText("Publish Listing").performScrollTo().assertIsEnabled().performClick()

        assertTrue(published)
    }

    /** The owner can start creating a new lottery from their lottery list. */
    @Test
    fun lotteryList_createNewLottery_opensCreation() {
        var creating = false
        composeRule.setContent {
            OwnerLotteryListContent(emptyList(), LotteryFilter.ALL, onSelectFilter = {}, onBack = {},
                onCreateLottery = { creating = true }, onViewEntrants = {}, onEditLottery = {})
        }

        composeRule.onNodeWithText("Create New Lottery Event").performClick()

        assertTrue(creating)
    }

    /** An invited owner can accept or decline adding their campsite to a lottery (US 02.04.08). */
    @Test
    fun invitations_acceptAndDecline_answerThatInvite() {
        val invite = LotteryInvite("lottery-1", "Summer Draw", "Priya", "listing-two-jack", "Two Jack Lakeside",
            Date(), Date(), null, null)
        val answers = mutableListOf<String>()
        composeRule.setContent {
            OwnerLotteryInvitationsContent(listOf(invite), enabled = true, onBack = {},
                onAccept = { answers += "accept:${it.lotteryId}" }, onDecline = { answers += "decline:${it.lotteryId}" })
        }

        composeRule.onNodeWithText("Accept").performClick()
        composeRule.onNodeWithText("Decline").performClick()

        assertEquals(listOf("accept:lottery-1", "decline:lottery-1"), answers)
    }

    /** Shows the Register Campsite screen with a filled-in name and address. */
    private fun registerScreen(canPublish: Boolean, onPublish: () -> Unit = {}) {
        composeRule.setContent {
            OwnerCampDetailsContent(
                isEditing = false, existingPhotos = emptyList(), onRemoveExistingPhoto = {},
                photos = emptyList(), onAddPhotos = {}, onRemovePhoto = {},
                siteName = "Two Jack Lakeside", onSiteNameChange = {},
                location = if (canPublish) "Banff, AB" else "", onLocationChange = {},
                maxOccupancy = 2, onIncrementOccupancy = {}, onDecrementOccupancy = {},
                overview = "", onOverviewChange = {}, rules = "", onRulesChange = {},
                rulesAcceptanceRequired = true, onRulesAcceptanceRequiredChange = {},
                tags = emptyList(), onAddTag = {}, onRemoveTag = {},
                geoLocation = GeoPoint(0.0, 0.0), onLocationPicked = { _, _ -> },
                canPublish = canPublish, isPublishing = false, onPublish = onPublish, onBack = {}
            )
        }
    }
}

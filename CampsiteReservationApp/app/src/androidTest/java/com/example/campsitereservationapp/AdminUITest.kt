/**
 * UI tests for the admin side of the app:
 * - AdminHomeScreen: each button opens the right part of the admin side, and Role Switch reveals
 *   the Entrant and Campsite Owner options.
 * - ProfileCard: the profile's details, its role badge, and the delete buttons.
 * - CampsiteCard: the campsite's details, and the delete, images and reviews buttons.
 * - ConfirmDeleteDialog and DeleteDialog: asking before a delete, and showing whether it worked.
 * - ReviewCard: a review's details, and the Remove Rating and Remove Review buttons.
 *
 * Each test shows only the piece of UI it checks, with test data, so nothing reads or writes
 * Firestore. The screens that load their own ViewModel are covered by the ViewModel unit tests.
 *
 * User stories: US 03.01.01, US 03.02.01, US 03.03.01, US 03.04.01, US 03.05.01, US 03.06.01,
 * US 03.07.01, US 03.08.01, US 03.09.01, US 03.10.01, US 03.11.01, US 03.12.01
 */
package com.example.campsitereservationapp

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.ui.Admin.AdminHomeScreen
import com.example.campsitereservationapp.ui.Admin.BrowseCampsites.CampsiteCard
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.ConfirmDeleteDialog
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.DeleteDialog
import com.example.campsitereservationapp.ui.Admin.BrowseProfile.ProfileCard
import com.example.campsitereservationapp.ui.Admin.Reviews.ReviewCard
import com.example.campsitereservationapp.utils.appDateFormat
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI tests for the admin home screen, profile, campsite and review cards, and delete dialogs. */
@RunWith(AndroidJUnit4::class)
class AdminUITest {

    @get:Rule
    val composeRule = createComposeRule()

    // which actions were called, in order, like the navigation or ViewModel would receive them
    private val clicked = mutableListOf<String>()

    // a 1x1 PNG, so a profile has a real picture to show a delete button for
    private val tinyPhoto = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="

    private val lakeside = Listing(
        name = "Two Jack Lakeside",
        address = "Lake Minnewanka Rd, Banff, AB",
        maxOccupancy = 4
    ).apply { id = "listing-lakeside" }

    // ---------- helpers ----------

    private fun showHome() {
        composeRule.setContent {
            AdminHomeScreen(
                onBack = { clicked += "back" },
                onManageCampsites = { clicked += "campsites" },
                onManageProfiles = { clicked += "profiles" },
                onNotificationLogs = { clicked += "notifications" },
                onMessageLogs = { clicked += "messages" },
                onUserRoleSwitch = { clicked += "entrant" },
                onOwnerRoleSwitch = { clicked += "owner" },
                onProfile = { clicked += "profile" }
            )
        }
    }

    private fun profile(role: String, picture: String = "") = Profile(name = "Jane Doe", deviceId = "device-jane").apply {
        id = "device-jane"
        email = "jane@example.com"
        phoneNumber = "780-555-0199"
        profilePicture = picture
        this.role = role
    }

    private fun showProfile(profile: Profile, canDelete: Boolean = true) {
        composeRule.setContent {
            ProfileCard(
                profile = profile,
                onDeleteProfile = { clicked += "profile" },
                onDeleteProfilePicture = { clicked += "picture" },
                canDeleteProfile = canDelete
            )
        }
    }

    private fun showCampsite(listing: Listing = lakeside) {
        composeRule.setContent {
            CampsiteCard(
                listing = listing,
                onDelete = { clicked += "delete" },
                onImages = { clicked += "images" },
                onReviews = { clicked += "reviews" }
            )
        }
    }

    private fun showConfirm(type: String, name: String, warning: String = "") {
        composeRule.setContent {
            ConfirmDeleteDialog(
                deletedType = type,
                name = name,
                onConfirm = { clicked += "delete" },
                onDismiss = { clicked += "cancel" },
                warning = warning
            )
        }
    }

    private fun review(text: String, name: String = "Jane Doe") = Review(
        listingId = "listing-lakeside",
        entrantName = name,
        rating = 4,
        text = text,
        timestamp = Date()
    ).apply { id = "review-jane" }

    private fun showReview(review: Review) {
        composeRule.setContent {
            ReviewCard(
                review = review,
                onRemoveRating = { clicked += "rating" },
                onRemoveReview = { clicked += "review" }
            )
        }
    }

    // ---------- admin home screen ----------

    @Test
    fun home_showsAllAdminButtons() {
        showHome()

        composeRule.onNodeWithText("Manage Campsites").assertIsDisplayed()
        composeRule.onNodeWithText("Manage Profiles").assertIsDisplayed()
        composeRule.onNodeWithText("Notification Logs").assertIsDisplayed()
        composeRule.onNodeWithText("Message Logs").assertIsDisplayed()
        composeRule.onNodeWithText("Role Switch").assertIsDisplayed()
    }

    @Test
    fun home_manageButtons_callTheirActions() {
        showHome()

        composeRule.onNodeWithText("Manage Campsites").performClick()
        composeRule.onNodeWithText("Manage Profiles").performClick()

        assertEquals(listOf("campsites", "profiles"), clicked)
    }

    @Test
    fun home_logButtons_callTheirActions() {
        showHome()

        composeRule.onNodeWithText("Notification Logs").performClick()
        composeRule.onNodeWithText("Message Logs").performClick()

        assertEquals(listOf("notifications", "messages"), clicked)
    }

    @Test
    fun home_roleSwitch_hidesRolesUntilTapped() {
        showHome()

        // the role options only appear after tapping Role Switch
        composeRule.onNodeWithText("Entrant").assertDoesNotExist()
        composeRule.onNodeWithText("Role Switch").performClick()

        composeRule.onNodeWithText("Entrant").assertIsDisplayed()
        composeRule.onNodeWithText("Campsite Owner").assertIsDisplayed()
    }

    @Test
    fun home_roleSwitch_entrantAndOwner_callTheirActions() {
        showHome()

        composeRule.onNodeWithText("Role Switch").performClick()
        composeRule.onNodeWithText("Entrant").performClick()
        composeRule.onNodeWithText("Campsite Owner").performClick()

        assertEquals(listOf("entrant", "owner"), clicked)
    }

    @Test
    fun home_profileButton_callsOnProfile() {
        showHome()

        composeRule.onNodeWithContentDescription("Profile").performClick()

        assertEquals(listOf("profile"), clicked)
    }

    // ---------- profile card ----------

    @Test
    fun profileCard_showsNameEmailAndPhone() {
        showProfile(profile("Entrant"))

        composeRule.onNodeWithText("Jane Doe").assertIsDisplayed()
        composeRule.onNodeWithText("jane@example.com").assertIsDisplayed()
        composeRule.onNodeWithText("780-555-0199").assertIsDisplayed()
    }

    @Test
    fun profileCard_owner_showsOwnerBadge() {
        showProfile(profile("Owner"))

        composeRule.onNodeWithText("Owner").assertIsDisplayed()
    }

    @Test
    fun profileCard_admin_showsAdminBadge() {
        showProfile(profile("admin"), canDelete = false)

        composeRule.onNodeWithText("Admin").assertIsDisplayed()
    }

    @Test
    fun profileCard_noRole_showsEntrantBadge() {
        // profiles made before roles were added
        showProfile(profile(""))

        composeRule.onNodeWithText("Entrant").assertIsDisplayed()
    }

    @Test
    fun profileCard_deleteProfile_callsOnDeleteProfile() {
        showProfile(profile("Entrant"))

        composeRule.onNodeWithContentDescription("Delete profile").performClick()

        assertEquals(listOf("profile"), clicked)
    }

    @Test
    fun profileCard_cantDelete_hidesDeleteButton() {
        showProfile(profile("Admin"), canDelete = false)

        composeRule.onNodeWithContentDescription("Delete profile").assertDoesNotExist()
    }

    @Test
    fun profileCard_noPicture_hidesDeletePictureButton() {
        showProfile(profile("Entrant"))

        composeRule.onNodeWithContentDescription("Delete profile picture").assertDoesNotExist()
    }

    @Test
    fun profileCard_withPicture_deletePictureCallsOnDeleteProfilePicture() {
        showProfile(profile("Entrant", picture = tinyPhoto))

        composeRule.onNodeWithContentDescription("Delete profile picture").performClick()

        assertEquals(listOf("picture"), clicked)
    }

    // ---------- campsite card ----------

    @Test
    fun campsiteCard_showsNameAddressAndOccupancy() {
        showCampsite()

        composeRule.onNodeWithText("Two Jack Lakeside").assertIsDisplayed()
        composeRule.onNodeWithText("Lake Minnewanka Rd, Banff, AB").assertIsDisplayed()
        composeRule.onNodeWithText("Up to 4 Guests").assertIsDisplayed()
    }

    @Test
    fun campsiteCard_noRatings_showsNotYetRated() {
        showCampsite()

        composeRule.onNodeWithText("Not yet rated").assertIsDisplayed()
    }

    @Test
    fun campsiteCard_deleteButton_callsOnDelete() {
        showCampsite()

        composeRule.onNodeWithContentDescription("Delete campsite").performClick()

        assertEquals(listOf("delete"), clicked)
    }

    @Test
    fun campsiteCard_imagesButton_callsOnImages() {
        showCampsite()

        composeRule.onNodeWithContentDescription("View Images").performClick()

        assertEquals(listOf("images"), clicked)
    }

    @Test
    fun campsiteCard_reviewsButton_callsOnReviews() {
        showCampsite()

        composeRule.onNodeWithContentDescription("View Reviews").performClick()

        assertEquals(listOf("reviews"), clicked)
    }

    // ---------- delete dialogs ----------

    @Test
    fun deleteDialog_showsTitleNameAndWarning() {
        showConfirm("Profile", "Jane Doe", warning = "Any campsites they own will also be deleted.")

        composeRule.onNodeWithText("Delete Profile?").assertIsDisplayed()
        composeRule.onNodeWithText("\"Jane Doe\"", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Any campsites they own will also be deleted.", substring = true).assertIsDisplayed()
    }

    @Test
    fun deleteDialog_noName_saysThisCampsite() {
        showConfirm("Campsite", "")

        composeRule.onNodeWithText("delete this campsite?", substring = true).assertIsDisplayed()
    }

    @Test
    fun deleteDialog_deleteButton_callsOnConfirm() {
        showConfirm("Image", "")

        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(listOf("delete"), clicked)
    }

    @Test
    fun deleteDialog_cancelButton_callsOnDismiss() {
        showConfirm("Image", "")

        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(listOf("cancel"), clicked)
    }

    @Test
    fun deleteDialog_deleted_showsSuccessAndDoneClosesIt() {
        val deleted = mutableStateOf(true)
        val failed = mutableStateOf(false)
        composeRule.setContent { DeleteDialog("Profile", deleted, failed) }

        composeRule.onNodeWithText("Profile deleted").assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()

        // tapping Done turns the popup off
        assertFalse(deleted.value)
    }

    @Test
    fun deleteDialog_failed_showsErrorMessage() {
        val deleted = mutableStateOf(false)
        val failed = mutableStateOf(true)
        composeRule.setContent { DeleteDialog("Campsite", deleted, failed) }

        composeRule.onNodeWithText("Error: Deletion Unsuccessful").assertIsDisplayed()
    }

    // ---------- review card ----------

    @Test
    fun reviewCard_showsNameDateAndText() {
        val review = review("Great spot by the water")
        showReview(review)

        composeRule.onNodeWithText("Jane Doe").assertIsDisplayed()
        composeRule.onNodeWithText(appDateFormat("MMM d, yyyy").format(review.timestamp)).assertIsDisplayed()
        composeRule.onNodeWithText("Great spot by the water").assertIsDisplayed()
    }

    @Test
    fun reviewCard_noName_showsEntrant() {
        showReview(review("Nice", name = ""))

        composeRule.onNodeWithText("Entrant").assertIsDisplayed()
    }

    @Test
    fun reviewCard_removeRating_callsOnRemoveRating() {
        showReview(review("Great spot by the water"))

        composeRule.onNodeWithText("Remove Rating").performClick()

        assertEquals(listOf("rating"), clicked)
    }

    @Test
    fun reviewCard_withText_removeReviewCallsOnRemoveReview() {
        showReview(review("Great spot by the water"))

        composeRule.onNodeWithText("Remove Review").performClick()

        assertEquals(listOf("review"), clicked)
    }

    @Test
    fun reviewCard_noText_hidesRemoveReview() {
        // a rating with no written review has nothing to remove but the rating
        showReview(review(""))

        composeRule.onNodeWithText("Remove Review").assertDoesNotExist()
        composeRule.onNodeWithText("Remove Rating").assertIsDisplayed()
    }
}

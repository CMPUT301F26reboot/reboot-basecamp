/**
 * UI tests for the most important admin flows:
 * - AdminHomeScreen: each button opens the right part of the admin side, and Role Switch reveals
 *   the Entrant and Campsite Owner options.
 * - ProfileCard: the role badge, and deleting a profile (hidden for admins).
 * - ConfirmDeleteDialog: the warning before deleting an owner.
 * - CampsiteCard: the delete, images and reviews buttons.
 * - ReviewCard: the Remove Rating and Remove Review buttons.
 *
 * Each test shows only the piece of UI it checks, with test data, so nothing reads or writes
 * Firestore. The screens that load their own ViewModel are covered by the ViewModel unit tests.
 *
 * User stories: US 03.01.01, US 03.02.01, US 03.04.01, US 03.05.01, US 03.06.01, US 03.07.01,
 * US 03.08.01, US 03.09.01, US 03.10.01, US 03.11.01, US 03.12.01
 */
package com.example.campsitereservationapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.ui.admin.AdminHomeScreen
import com.example.campsitereservationapp.ui.admin.BrowseCampsites.CampsiteCard
import com.example.campsitereservationapp.ui.admin.BrowseComponents.ConfirmDeleteDialog
import com.example.campsitereservationapp.ui.admin.BrowseProfile.ProfileCard
import com.example.campsitereservationapp.ui.admin.Reviews.ReviewCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

/** UI tests for the admin home screen, profile, campsite and review cards, and the delete warning. */
@RunWith(AndroidJUnit4::class)
class AdminUITest {

    @get:Rule
    val composeRule = createComposeRule()

    // which actions were called, in order, like the navigation or ViewModel would receive them
    private val clicked = mutableListOf<String>()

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

    private fun profile(role: String) = Profile(name = "Jane Doe", deviceId = "device-jane").apply {
        id = "device-jane"
        email = "jane@example.com"
        phoneNumber = "780-555-0199"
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

    private fun review(text: String) = Review(
        listingId = "listing-lakeside",
        entrantName = "Jane Doe",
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
    fun home_roleSwitch_showsAndOpensEntrantAndOwner() {
        showHome()

        // the role options only appear after tapping Role Switch
        composeRule.onNodeWithText("Entrant").assertDoesNotExist()
        composeRule.onNodeWithText("Role Switch").performClick()
        composeRule.onNodeWithText("Entrant").performClick()
        composeRule.onNodeWithText("Campsite Owner").performClick()

        assertEquals(listOf("entrant", "owner"), clicked)
    }

    // ---------- profile card ----------

    @Test
    fun profileCard_owner_showsOwnerBadge() {
        showProfile(profile("Owner"))

        composeRule.onNodeWithText("Owner").assertIsDisplayed()
    }

    @Test
    fun profileCard_deleteProfile_callsOnDeleteProfile() {
        showProfile(profile("Entrant"))

        composeRule.onNodeWithContentDescription("Delete profile").performClick()

        assertEquals(listOf("profile"), clicked)
    }

    @Test
    fun profileCard_admin_hidesDeleteButton() {
        showProfile(profile("Admin"), canDelete = false)

        composeRule.onNodeWithContentDescription("Delete profile").assertDoesNotExist()
    }

    // ---------- delete warning ----------

    @Test
    fun deleteDialog_showsNameAndCampsiteWarning() {
        composeRule.setContent {
            ConfirmDeleteDialog(
                deletedType = "Profile",
                name = "Jane Doe",
                onConfirm = { clicked += "delete" },
                onDismiss = { clicked += "cancel" },
                warning = "Any campsites they own will also be deleted."
            )
        }

        composeRule.onNodeWithText("\"Jane Doe\"", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Any campsites they own will also be deleted.", substring = true).assertIsDisplayed()
    }

    // ---------- campsite card ----------

    @Test
    fun campsiteCard_deleteImagesAndReviews_callTheirActions() {
        val lakeside = Listing(name = "Two Jack Lakeside", address = "Banff, AB", maxOccupancy = 4).apply { id = "listing-lakeside" }
        composeRule.setContent {
            CampsiteCard(
                listing = lakeside,
                onDelete = { clicked += "delete" },
                onImages = { clicked += "images" },
                onReviews = { clicked += "reviews" }
            )
        }

        composeRule.onNodeWithContentDescription("Delete campsite").performClick()
        composeRule.onNodeWithContentDescription("View Images").performClick()
        composeRule.onNodeWithContentDescription("View Reviews").performClick()

        assertEquals(listOf("delete", "images", "reviews"), clicked)
    }

    // ---------- review card ----------

    @Test
    fun reviewCard_removeRating_callsOnRemoveRating() {
        showReview(review("Great spot by the water"))

        composeRule.onNodeWithText("Remove Rating").performClick()

        assertEquals(listOf("rating"), clicked)
    }

    @Test
    fun reviewCard_noText_hidesRemoveReview() {
        // a rating with no written review has nothing to remove but the rating
        showReview(review(""))

        composeRule.onNodeWithText("Remove Review").assertDoesNotExist()
        composeRule.onNodeWithText("Remove Rating").assertIsDisplayed()
    }
}

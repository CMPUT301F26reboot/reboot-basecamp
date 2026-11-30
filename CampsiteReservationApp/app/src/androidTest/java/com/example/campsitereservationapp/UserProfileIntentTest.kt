/**
 * Intent tests for the most important profile flows: editing a detail, adding or removing the
 * profile picture, turning notifications off, viewing the policies and deleting the profile. Each
 * test shows the screen's stateless Content, so no Firestore is needed.
 *
 * AI use:
 * - Q: Please give me some possible tests I can implement for this screen
 *      as well as some test data for it. I will implement it myself
 *   A: Suggested tests for delete confirmation, the admin view, the photo controls and editing a
 *      field, with sample test data.
 *
 */
package com.example.campsitereservationapp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.campsitereservationapp.ui.entrant.UserProfile.ProfileField
import com.example.campsitereservationapp.ui.entrant.UserProfile.UserProfileContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserProfileIntentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val email = "jordan.test@example.com"

    private val picture =
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="

    /** The user can edit a detail and save it (US 01.07.03). */
    @Test
    fun profile_editEmail_savesNewValue() {
        var saved: Pair<ProfileField, String>? = null
        profileScreen(onSave = { field, text -> saved = field to text })

        composeRule.onNodeWithContentDescription("Edit ${ProfileField.EMAIL.label}")
            .performScrollTo()
            .performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("new.address@example.com")
        composeRule.onNodeWithContentDescription("Save ${ProfileField.EMAIL.label}").performClick()

        assertEquals(ProfileField.EMAIL to "new.address@example.com", saved)
    }

    /** A user without a picture can add one (US 01.08.02). */
    @Test
    fun profile_addPhoto_opensPicker() {
        var picking = false
        profileScreen(onEditPicture = { picking = true })

        composeRule.onNodeWithText("Remove Photo").assertDoesNotExist()
        composeRule.onNodeWithText("Add Photo").performClick()

        assertTrue(picking)
    }

    /** The picture is only removed once the user confirms (US 01.08.02). */
    @Test
    fun profile_removePhoto_requiresConfirmation() {
        var removed = 0
        profileScreen(profilePicture = picture, onRemovePicture = { removed++ })

        composeRule.onNodeWithText("Remove Photo").performClick()
        assertEquals(0, removed)
        composeRule.onNodeWithText("Remove").performClick()

        assertEquals(1, removed)
    }

    /** The user can turn notifications off (US 01.10.01). */
    @Test
    fun profile_notificationsToggle_turnsOff() {
        var enabled: Boolean? = null
        profileScreen(onNotificationsChange = { enabled = it })

        composeRule.onNode(isToggleable()).performScrollTo().assertIsOn().performClick()

        assertEquals(false, enabled)
    }

    /** The user can open the policies (US 01.11.01). */
    @Test
    fun profile_policiesLink_opensPolicies() {
        var opened = false
        profileScreen(onPolicies = { opened = true })

        composeRule.onNodeWithText("Policies & Guidelines").performScrollTo().performClick()

        assertTrue(opened)
    }

    /** The profile is only deleted once the user confirms (US 01.08.01). */
    @Test
    fun profile_delete_requiresConfirmation() {
        var deleted = 0
        profileScreen(onDelete = { deleted++ })

        composeRule.onNodeWithText("Delete Profile").performScrollTo().performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(0, deleted)

        composeRule.onNodeWithText("Delete Profile").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(1, deleted)
    }

    /** An administrator sees their badge and cannot delete their profile. */
    @Test
    fun profile_admin_cannotDelete() {
        profileScreen(isAdmin = true)

        composeRule.onNodeWithText("Administrator").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Profile").assertDoesNotExist()
    }

    /** Shows the Profile screen, keeping track of the field being edited and its text. */
    private fun profileScreen(
        profilePicture: String = "",
        isAdmin: Boolean = false,
        onSave: (ProfileField, String) -> Unit = { _, _ -> },
        onEditPicture: () -> Unit = {},
        onRemovePicture: () -> Unit = {},
        onNotificationsChange: (Boolean) -> Unit = {},
        onPolicies: () -> Unit = {},
        onDelete: () -> Unit = {}
    ) {
        composeRule.setContent {
            var editing by remember { mutableStateOf<ProfileField?>(null) }
            var draft by remember { mutableStateOf("") }
            UserProfileContent(
                valueOf = { if (it == ProfileField.EMAIL) email else "" },
                profilePicture = profilePicture, notificationsEnabled = true,
                editingField = editing, draft = draft, onDraftChange = { draft = it },
                fieldError = null, isSaving = false,
                onEdit = { editing = it }, onSaveEdit = { editing?.let { onSave(it, draft) } },
                onNotificationsChange = onNotificationsChange, onEditPicture = onEditPicture,
                onRemovePicture = onRemovePicture, onDelete = onDelete, onBack = {},
                onPolicies = onPolicies, snackbarHostState = remember { SnackbarHostState() },
                isAdmin = isAdmin
            )
        }
    }

}
/* File for Intent (Screen) tests for the UserSignUpScreen
*
* AI use:
*
* Claude Opus 5.5, 11/30/2026
*
* Q. "I've attached the relevant files for UserSignUpScreen. Similar to UserReviewsScreen"
* can you please give me 3-4 tests I can do for this screen? Again, I will impliment them myself. Keep it short."
*
* A. "UserSignUpScreen is already split into Screen and Content, so test UserSignUpContent.
* Here are the tests you can do:
*
* Test	What it checks
* signUpForm_tapCreateAccount_shouldCreateEntrantAccount	The form shows its fields, and Create Entrant Account creates the account
* signUpForm_withErrors_shouldShowErrorMessages	Error messages show under the fields
* tapHere_shouldSwitchToOwnerSignUp	"here" switches the form, and owner mode shows Create Owner Account
* tapPolicies_shouldOpenPolicies	Policies & Guidelines opens the policies"
*
* Q. "Can you please give some test data I can use as well"
*/

/* Note: PoliciesScreen has no intent test. It shows the same fixed text for every user and has no
 * logic, so there is nothing that could behave differently to test. Opening it is tested here.
 */

package com.example.campsitereservationapp

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.campsitereservationapp.ui.entrant.SignUp.UserSignUpContent
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Intent tests for the Sign Up screen (US 01.09.01 sign up with device, US 01.11.01 policies):
 * the form creates an account, shows errors, switches to owner sign up, and links to the policies.
 */
class UserSignUpScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun signUpForm_tapCreateAccount_shouldCreateEntrantAccount() {
        var created = false

        composeRule.setContent {
            UserSignUpContent(
                name = "Alex Tremblay",
                onNameChange = {},
                nameError = null,
                email = "alex@example.com",
                onEmailChange = {},
                emailError = null,
                phoneNumber = "",
                onPhoneNumberChange = {},
                phoneNumberError = null,
                isSaving = false,
                onCreateAccount = { created = true },
                isOwnerSignUp = false,
                onToggleOwnerSignUp = {},
                onPolicies = {},
                snackbarHostState = SnackbarHostState()
            )
        }

        composeRule.onNodeWithText("Name").assertExists()
        composeRule.onNodeWithText("Email Address").assertExists()
        composeRule.onNodeWithText("Phone Number").assertExists()
        composeRule.onNodeWithText("Create Entrant Account").performScrollTo().performClick()

        assertTrue(created)
    }

    @Test
    fun signUpForm_withErrors_shouldShowErrorMessages() {
        composeRule.setContent {
            UserSignUpContent(
                name = "",
                onNameChange = {},
                nameError = "Please enter your name",
                email = "alex@",
                onEmailChange = {},
                emailError = "Please enter a valid email",
                phoneNumber = "",
                onPhoneNumberChange = {},
                phoneNumberError = null,
                isSaving = false,
                onCreateAccount = {},
                isOwnerSignUp = false,
                onToggleOwnerSignUp = {},
                onPolicies = {},
                snackbarHostState = SnackbarHostState()
            )
        }

        composeRule.onNodeWithText("Please enter your name").assertExists()
        composeRule.onNodeWithText("Please enter a valid email").assertExists()
    }

    @Test
    fun tapHere_shouldSwitchToOwnerSignUp() {
        var toggled = false

        composeRule.setContent {
            UserSignUpContent(
                name = "",
                onNameChange = {},
                nameError = null,
                email = "",
                onEmailChange = {},
                emailError = null,
                phoneNumber = "",
                onPhoneNumberChange = {},
                phoneNumberError = null,
                isSaving = false,
                onCreateAccount = {},
                isOwnerSignUp = true,
                onToggleOwnerSignUp = { toggled = true },
                onPolicies = {},
                snackbarHostState = SnackbarHostState()
            )
        }

        composeRule.onNodeWithText("Create Owner Account").assertExists()
        composeRule.onNodeWithText("here").performScrollTo().performClick()

        assertTrue(toggled)
    }

    @Test
    fun tapPolicies_shouldOpenPolicies() {
        var openedPolicies = false

        composeRule.setContent {
            UserSignUpContent(
                name = "",
                onNameChange = {},
                nameError = null,
                email = "",
                onEmailChange = {},
                emailError = null,
                phoneNumber = "",
                onPhoneNumberChange = {},
                phoneNumberError = null,
                isSaving = false,
                onCreateAccount = {},
                isOwnerSignUp = false,
                onToggleOwnerSignUp = {},
                onPolicies = { openedPolicies = true },
                snackbarHostState = SnackbarHostState()
            )
        }

        composeRule.onNodeWithText("Policies & Guidelines").performScrollTo().performClick()

        assertTrue(openedPolicies)
    }
}
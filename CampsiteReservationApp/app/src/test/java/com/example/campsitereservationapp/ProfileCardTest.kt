/**
 * This file tests the role badge shown on the admin's profile cards
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.ui.admin.BrowseProfile.canDeleteProfile
import com.example.campsitereservationapp.ui.admin.BrowseProfile.roleLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for [roleLabel], which decides if a profile shows as an entrant, owner, or admin. */
class ProfileCardTest {

    @Test
    fun roleLabel_ownerShouldShowOwner() {
        assertEquals("Owner", roleLabel("Owner"))
    }

    @Test
    fun roleLabel_adminAnyCaseShouldShowAdmin() {
        assertEquals("Admin", roleLabel("admin"))
    }

    @Test
    fun roleLabel_entrantShouldShowEntrant() {
        assertEquals("Entrant", roleLabel("Entrant"))
    }

    @Test
    fun roleLabel_noRoleShouldShowEntrant() {
        // profiles made before roles were added
        assertEquals("Entrant", roleLabel(""))
    }

    @Test
    fun canDeleteProfile_adminShouldBeFalse() {
        assertFalse(canDeleteProfile(Profile().apply { role = "Admin" }))
    }
}

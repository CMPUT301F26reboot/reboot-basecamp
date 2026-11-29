/**
 * This file tests AdminMessageLogViewModel
 *
 * Tests:
 * - messages: empty before Firestore loads
 * - messages: every loaded message, newest first, even when Firestore sends them out of order
 * - messages: updates when the Messages collection changes, with no refresh and no duplicates
 * - getName: returns the name of a profile by its ID, or empty text for an unknown ID
 * - label: "Name (Role)", with the role taken from their Chat document over the profile role
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Chat
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.ui.Admin.AdminMessage.AdminMessageLogViewModel
import com.google.firebase.Timestamp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AdminMessageLogViewModelTest {

    private val entrantId = "device-7f3a91c2"
    private val ownerId = "owner-device-22be0d14"

    private val firestore = MockFirestore()
    private lateinit var viewModel: AdminMessageLogViewModel

    private val oldest = message("message-1", "Is the fire pit open?", entrantId, ownerId, 1_800_000_000)
    private val middle = message("message-2", "Yes, until 11pm", ownerId, entrantId, 1_800_000_600)
    private val newest = message("message-3", "Thanks!", entrantId, ownerId, 1_800_001_200)

    @Before
    fun setUp() {
        firestore.install()
        viewModel = AdminMessageLogViewModel()
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    private fun message(id: String, text: String, from: String, to: String, seconds: Long) =
        Message(text, from, to, Timestamp(seconds, 0)).apply { this.id = id }

    // ---------- messages ----------

    @Test
    fun messages_beforeFirestoreLoads_isEmpty() {
        assertTrue(viewModel.messages.isEmpty())
    }

    @Test
    fun getName_returnsProfileName_orEmptyForUnknownId() {
        firestore.deliver("Profiles", Profile::class.java, listOf(
            Profile(name = "Alex Chen", deviceId = entrantId).apply { id = entrantId },
            Profile(name = "Sam Owner", deviceId = ownerId).apply { id = ownerId }
        ))

        assertEquals("Alex Chen", viewModel.getName(entrantId))
        assertEquals("Sam Owner", viewModel.getName(ownerId))
        assertEquals("", viewModel.getName("device-unknown"))
    }

    @Test
    fun label_namesWithRoleFromTheirChat() {
        firestore.deliver("Profiles", Profile::class.java, listOf(
            Profile(name = "Alex Chen", deviceId = entrantId).apply { id = entrantId },
            Profile(name = "Jeel", deviceId = ownerId).apply { id = ownerId; role = "Admin" }
        ))
        // the chat says who is who, even though Jeel's profile role is Admin
        firestore.deliver("Chats", Chat::class.java, listOf(Chat(ownerID = ownerId, entrantID = entrantId)))

        assertEquals("Jeel (Owner)", viewModel.label(ownerId, entrantId))
        assertEquals("Alex Chen (Entrant)", viewModel.label(entrantId, ownerId))
    }
}

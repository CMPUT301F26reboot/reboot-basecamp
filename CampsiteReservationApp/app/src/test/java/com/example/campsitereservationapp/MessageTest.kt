/**
 * This file contains the test for the Message class
 *
 * AI use:
 * - These tests were written using Claude's output.
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests for [Message], one chat message between an owner and an entrant. */
class MessageTest {

    @Test
    fun constructor_shouldStoreMessageDetails() {
        val sentAt = Timestamp(1_800_000_000, 0)
        val message = Message("Is the lakeside site free in July?", "entrant-device-a81c4e07", "owner-device-7f3a91c2", sentAt)

        assertEquals("Is the lakeside site free in July?", message.text)
        assertEquals("entrant-device-a81c4e07", message.senderID)
        assertEquals("owner-device-7f3a91c2", message.receiverID)
        assertEquals(sentAt, message.timestamp)
    }

    @Test
    fun emptyMessage_shouldHaveBlankDefaults() {
        val empty = Message() // Firestore needs this to load documents

        assertEquals("", empty.id)
        assertEquals("", empty.text)
        assertEquals("", empty.senderID)
        assertEquals("", empty.receiverID)
    }
}

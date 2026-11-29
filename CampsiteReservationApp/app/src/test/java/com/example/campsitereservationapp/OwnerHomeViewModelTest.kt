/*
 * Test for OwnerHomeViewModel to see if deleting the profile works properly
 *
 * AI use:
 * Claude Opus 5.5, 11/29/2026
 *
 * Q. "For the function of the OwnerHomeViewModel you just gave me a few tips on, I would like to write some tests for
 * I have pasted an example of past tests I have made. Please follow this same style, however for the sake of time I would like
 * the following: 1) Your recomendation for 2 of the most important tests. 2) Write the values and mock data that I need for the tests.
 * Do NOT write the tests. Thanks!"
 *
 * Q. "I think I've seen it before but forget. How can I test that a certain execution/method did not happen? Like if I want to test that the
 * lottery for a multi-owner lottery was not deleted?"
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Lottery
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.owner.OwnerHomeViewModel
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.firestore
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * Mock tests for [OwnerHomeViewModel.deleteOwner], which deletes an owner and cleans up
 * their campsites, lotteries and reservations in one batch.
 */
class OwnerHomeViewModelTest {

    private val ownerId = "owner-device-22be0d14"

    private val firestore = MockFirestore()
    private val batch = mockk<WriteBatch>(relaxed = true)
    private lateinit var viewModel: OwnerHomeViewModel

    // this owner's campsite, and another owner's campsite
    private val twoJack = Listing(name = "Two Jack Lakeside", ownerID = ownerId).apply { id = "listing-two-jack" }
    private val tunnelMtn = Listing(name = "Tunnel Mountain", ownerID = "owner-other").apply { id = "listing-tunnel-mtn" }

    private val soloLottery = Lottery().apply {
        id = "lottery-solo"
        title = "July Long Weekend - Two Jack"
        campsiteIDs = listOf("listing-two-jack")
    }
    private val sharedLottery = Lottery().apply {
        id = "lottery-shared"
        title = "August Banff Weekend"
        campsiteIDs = listOf("listing-two-jack", "listing-tunnel-mtn")
    }
    private val otherLottery = Lottery().apply {
        id = "lottery-other"
        title = "September Tunnel Mountain"
        campsiteIDs = listOf("listing-tunnel-mtn")
    }

    private val futureStay = Reservation(listOf(daysFromNow(30)), "device-7f3a91c2", "listing-two-jack")
        .apply { id = "reservation-future" }
    private val currentStay = Reservation(listOf(daysFromNow(-1), daysFromNow(1)), "device-0c9d55e1", "listing-two-jack")
        .apply { id = "reservation-current" }
    private val otherOwnersStay = Reservation(listOf(daysFromNow(30)), "device-5be2f310", "listing-tunnel-mtn")
        .apply { id = "reservation-other-owner" }

    /** Makes [collection].document([id]) return its own mock so the test can check what the batch did to it. */
    private fun doc(collection: String, id: String): DocumentReference {
        val ref = mockk<DocumentReference>(relaxed = true)
        every { firestore.collection(collection).document(id) } returns ref
        return ref
    }

    @Before
    fun setUp() {
        firestore.install()
        val db = Firebase.firestore
        every { db.batch() } returns batch
        viewModel = OwnerHomeViewModel()
        firestore.deliver("Listings", Listing::class.java, listOf(twoJack, tunnelMtn))
        firestore.deliver("Lotteries", Lottery::class.java, listOf(soloLottery, sharedLottery, otherLottery))
        firestore.deliver("Reservations", Reservation::class.java, listOf(futureStay, currentStay, otherOwnersStay))
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    @Test
    fun deleteOwner_shouldDeleteCampsitesAndProfile_andCleanUpLotteries() {
        val twoJackDoc = doc("Listings", "listing-two-jack")
        val tunnelMtnDoc = doc("Listings", "listing-tunnel-mtn")
        val profileDoc = doc("Profiles", ownerId)
        val soloDoc = doc("Lotteries", "lottery-solo")
        val sharedDoc = doc("Lotteries", "lottery-shared")
        val otherDoc = doc("Lotteries", "lottery-other")

        viewModel.deleteOwner(ownerId, onSuccess = {}, onFailure = {})

        verify { batch.delete(twoJackDoc) }
        verify { batch.delete(profileDoc) }
        verify { batch.delete(soloDoc) }  // only had this owner's campsite
        verify { batch.update(sharedDoc, "campsiteIDs", listOf("listing-tunnel-mtn"), *anyVararg()) }  // just trimmed
        verify(exactly = 0) { batch.delete(tunnelMtnDoc) }
        verify(exactly = 0) { batch.delete(otherDoc) }
        verify { batch.commit() }
    }

    @Test
    fun deleteOwner_shouldCancelOnlyFutureStaysAtTheOwnersCampsites() {
        val futureDoc = doc("Reservations", "reservation-future")
        val currentDoc = doc("Reservations", "reservation-current")
        val otherOwnerDoc = doc("Reservations", "reservation-other-owner")

        viewModel.deleteOwner(ownerId, onSuccess = {}, onFailure = {})

        verify { batch.update(futureDoc, "status", "cancelled", *anyVararg()) }
        verify(exactly = 0) { batch.update(currentDoc, any<String>(), any(), *anyVararg()) }  // stay happening now is left alone
        verify(exactly = 0) { batch.update(otherOwnerDoc, any<String>(), any(), *anyVararg()) }
    }
}

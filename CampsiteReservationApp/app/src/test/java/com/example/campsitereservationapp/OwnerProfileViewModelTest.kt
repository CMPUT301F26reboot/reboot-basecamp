/**
 * Test for OwnerProfileViewModel, covering loading, editing, and deleting the owner's account.
 *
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
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Notifications
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.entrant.UserProfile.ProfileField
import com.example.campsitereservationapp.ui.owner.OwnerProfile.OwnerProfileViewModel
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.firestore
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Mock tests for [OwnerProfileViewModel]: editing the owner's profile, and deleting the owner
 * along with their campsites, lotteries and reservations in one batch.
 */
class OwnerProfileViewModelTest {

    private val ownerId = "owner-device-22be0d14"

    private val firestore = MockFirestore()
    private val batch = mockk<WriteBatch>(relaxed = true)
    private val commit = MockTask<Void>()
    private lateinit var profileDoc: DocumentReference
    private lateinit var viewModel: OwnerProfileViewModel

    // this owner's campsite, and another owner's campsite
    private val twoJack = Listing(name = "Two Jack Lakeside", ownerID = ownerId).apply { id = "listing-two-jack" }
    private val tunnelMtn = Listing(name = "Tunnel Mountain", ownerID = "owner-other").apply { id = "listing-tunnel-mtn" }

    private val soloLottery = Lottery().apply {
        id = "lottery-solo"
        title = "July Long Weekend - Two Jack"
        campsiteIDs = listOf("listing-two-jack")
        waitlist = listOf("device-9a8b7c6d")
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

    /** Makes [collection].document([id]) return its own mock so the test can check what was done to it. */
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
        every { batch.commit() } returns commit.task
        profileDoc = doc("Profiles", ownerId)
        viewModel = OwnerProfileViewModel()
        firestore.deliver("Listings", Listing::class.java, listOf(twoJack, tunnelMtn))
        firestore.deliver("Lotteries", Lottery::class.java, listOf(soloLottery, sharedLottery, otherLottery))
        firestore.deliver("Reservations", Reservation::class.java, listOf(futureStay, currentStay, otherOwnersStay))
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    /** Loads a saved owner profile into the ViewModel. */
    private fun loadProfile() {
        val profile = Profile(name = "Sam Okafor", deviceId = ownerId)
        profile.email = "sam@example.com"
        profile.phoneNumber = "+1 (403) 555-0199"

        val read = MockTask<DocumentSnapshot>()
        every { profileDoc.get() } returns read.task
        viewModel.load(ownerId)
        read.succeed(mockk { every { toObject(Profile::class.java) } returns profile })
    }

    /** Types [value] into [field] and saves it. */
    private fun edit(field: ProfileField, value: String) {
        viewModel.startEditing(field)
        viewModel.draft = value
        viewModel.saveEdit()
    }

    // test load

    @Test
    fun load_success_showsSavedValues() {
        loadProfile()

        assertFalse(viewModel.isLoading)
        assertEquals("Sam Okafor", viewModel.name)
        assertEquals("sam@example.com", viewModel.email)
        assertEquals("+1 (403) 555-0199", viewModel.phoneNumber)
    }

    @Test
    fun load_failure_showsMessageThatCanBeCleared() {
        val read = MockTask<DocumentSnapshot>()
        every { profileDoc.get() } returns read.task

        viewModel.load(ownerId)
        read.fail()

        assertFalse(viewModel.isLoading)
        assertNotNull(viewModel.message)

        viewModel.clearMessage()

        assertNull(viewModel.message)
    }

    // test startEditing and saveEdit

    @Test
    fun startEditing_startsWithSavedValue() {
        loadProfile()

        viewModel.startEditing(ProfileField.EMAIL)

        assertEquals(ProfileField.EMAIL, viewModel.editingField)
        assertEquals("sam@example.com", viewModel.draft)
    }

    @Test
    fun saveEdit_newName_updatesProfileAndOwnersCampsites() {
        val twoJackDoc = doc("Listings", "listing-two-jack")
        val tunnelMtnDoc = doc("Listings", "listing-tunnel-mtn")
        loadProfile()

        edit(ProfileField.NAME, "  Sam Okoro ")
        assertTrue(viewModel.isSaving)
        commit.succeed(null)

        verify { batch.update(profileDoc, "name", "Sam Okoro", *anyVararg()) }
        verify { batch.update(twoJackDoc, "ownerName", "Sam Okoro", *anyVararg()) }
        verify(exactly = 0) { batch.update(tunnelMtnDoc, any<String>(), any(), *anyVararg()) }  // another owner's
        assertEquals("Sam Okoro", viewModel.name)
        assertNull(viewModel.editingField)
        assertFalse(viewModel.isSaving)
        assertEquals("Changes saved", viewModel.message)
    }

    @Test
    fun saveEdit_newEmail_doesNotUpdateCampsites() {
        val twoJackDoc = doc("Listings", "listing-two-jack")
        loadProfile()

        edit(ProfileField.EMAIL, "okafor@example.com")
        commit.succeed(null)

        verify { batch.update(profileDoc, "email", "okafor@example.com", *anyVararg()) }
        verify(exactly = 0) { batch.update(twoJackDoc, any<String>(), any(), *anyVararg()) }
        assertEquals("okafor@example.com", viewModel.email)
    }

    @Test
    fun saveEdit_invalidValues_showErrorAndDoNotWrite() {
        loadProfile()
        val invalid = mapOf(
            ProfileField.NAME to "  ",
            ProfileField.EMAIL to "not an email",
            ProfileField.PHONE_NUMBER to "12345"
        )

        for ((field, value) in invalid) {
            edit(field, value)

            assertNotNull(field.label, viewModel.fieldError)
            assertEquals(field, viewModel.editingField)
        }
        verify(exactly = 0) { batch.commit() }
    }

    @Test
    fun saveEdit_unchangedValue_closesWithoutWriting() {
        loadProfile()

        viewModel.startEditing(ProfileField.NAME)
        viewModel.saveEdit()

        assertNull(viewModel.editingField)
        verify(exactly = 0) { batch.commit() }
    }

    @Test
    fun saveEdit_writeFails_keepsOldValueAndShowsMessage() {
        loadProfile()

        edit(ProfileField.NAME, "Sam Okoro")
        commit.fail()

        assertEquals("Sam Okafor", viewModel.name)
        assertEquals(ProfileField.NAME, viewModel.editingField)
        assertFalse(viewModel.isSaving)
        assertNotNull(viewModel.message)
    }

    // test deleteProfile

    @Test
    fun deleteProfile_success_marksProfileDeleted() {
        loadProfile()

        viewModel.deleteProfile()
        assertFalse(viewModel.isDeleted)
        commit.succeed(null)

        verify { batch.delete(profileDoc) }
        assertTrue(viewModel.isDeleted)
        assertFalse(viewModel.isSaving)
    }

    @Test
    fun deleteProfile_commitFails_showsMessageAndKeepsProfile() {
        loadProfile()

        viewModel.deleteProfile()
        commit.fail()

        assertFalse(viewModel.isDeleted)
        assertFalse(viewModel.isSaving)
        assertNotNull(viewModel.message)
    }

    @Test
    fun deleteProfile_doubleTap_shouldOnlyDeleteOnce() {
        loadProfile()

        viewModel.deleteProfile()
        viewModel.deleteProfile()

        verify(exactly = 1) { batch.commit() }
    }

    // test deleteOwner

    @Test
    fun deleteOwner_shouldDeleteCampsitesAndProfile_andCleanUpLotteries() {
        val twoJackDoc = doc("Listings", "listing-two-jack")
        val tunnelMtnDoc = doc("Listings", "listing-tunnel-mtn")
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

    @Test
    fun deleteOwner_shouldNotifyWaitlistAndCancelledGuests() {
        val sent = mutableListOf<Any>()

        viewModel.deleteOwner(ownerId, onSuccess = {}, onFailure = {})

        verify { batch.set(any(), capture(sent)) }
        val notifications = sent.filterIsInstance<Notifications>()
        assertEquals(
            listOf(listOf("device-9a8b7c6d"), listOf("device-7f3a91c2")),
            notifications.map { it.recipientIds }
        )
        assertEquals(listOf("lostLottery", "reserveCancel"), notifications.map { it.type })
    }

    @Test
    fun deleteOwner_shouldRemoveCampsitesFromPendingList() {
        val pendingLottery = Lottery(campsiteIDs = listOf("listing-tunnel-mtn")).apply {
            id = "lottery-pending"
            pendingCampsiteIDs = listOf("listing-two-jack")
        }
        firestore.deliver("Lotteries", Lottery::class.java, listOf(pendingLottery))
        val pendingDoc = doc("Lotteries", "lottery-pending")

        viewModel.deleteOwner(ownerId, onSuccess = {}, onFailure = {})

        verify { batch.update(pendingDoc, "pendingCampsiteIDs", emptyList<String>(), *anyVararg()) }
        verify(exactly = 0) { batch.delete(pendingDoc) }
    }

    @Test
    fun deleteOwner_shouldHandOverSharedLotteryTheOwnerCreated() {
        sharedLottery.ownerID = ownerId
        val sharedDoc = doc("Lotteries", "lottery-shared")

        viewModel.deleteOwner(ownerId, onSuccess = {}, onFailure = {})

        verify { batch.update(sharedDoc, "ownerID", "owner-other", *anyVararg()) }
        verify(exactly = 0) { batch.delete(sharedDoc) }
    }
}
 
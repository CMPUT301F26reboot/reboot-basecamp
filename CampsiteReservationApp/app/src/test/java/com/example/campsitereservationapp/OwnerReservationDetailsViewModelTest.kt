/** File to test OwnerReservationDetailsViewModel */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Notifications
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.owner.Reservations.OwnerReservationDetailsViewModel
import com.example.campsitereservationapp.utils.toDayOnly
import com.google.firebase.firestore.DocumentReference
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Mock tests for [OwnerReservationDetailsViewModel] Obtaining guest profile and rejecting reservations
 */

class OwnerReservationDetailsViewModelTest {

    private val entrantId = "entrant-device-a81c4e07"

    private val twoJack = Listing(name = "Two Jack Lakeside", rating = 4.7, numOfReviews = 23)
        .apply { id = "listing-two-jack" }

    private val guest = Profile(name = "Sam Rivers")
        .apply { id = "entrant-device-a81c4e07" }

    private val upcoming = Reservation(listOf(daysFromNow(30), daysFromNow(31)), entrantId, "listing-two-jack")
        .apply { id = "reservation-upcoming" }
    private val endsToday = Reservation(listOf(daysFromNow(0).toDayOnly()), entrantId, "listing-two-jack")
        .apply { id = "reservation-ends-today" }
    private val past = Reservation(listOf(daysFromNow(-60)), entrantId, "listing-two-jack")
        .apply { id = "reservation-past" }
    private val cancelled = Reservation(listOf(daysFromNow(10)), entrantId, "listing-two-jack", status = "cancelled")
        .apply { id = "reservation-cancelled" }
    private val otherCampsite = Reservation(listOf(daysFromNow(20)), entrantId, "listing-other")
        .apply { id = "reservation-other-campsite" }

    private val noDates = Reservation(emptyList(), entrantId, "listing-two-jack")
        .apply { id = "reservation-no-dates" }

    private val firestore = MockFirestore()
    private lateinit var viewModel: OwnerReservationDetailsViewModel

    @Before
    fun setUp() {
        firestore.install()
        viewModel = OwnerReservationDetailsViewModel()
        firestore.deliver("Listings", Listing::class.java, listOf(twoJack))
        firestore.deliver("Profiles", Profile::class.java, listOf(guest))
        firestore.deliver("Reservations", Reservation::class.java, listOf(upcoming, endsToday, past, cancelled, otherCampsite, noDates))
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    // test getGuestProfile

    @Test
    fun getGuestProfile_shouldReturnTheMatchingProfile() {
        val otherGuest = Profile(name = "Alex Chen").apply { id = "entrant-other" }
        firestore.deliver("Profiles", Profile::class.java, listOf(otherGuest, guest))

        assertEquals(guest, viewModel.getGuestProfile(entrantId))
    }

    @Test
    fun getGuestProfile_shouldIncludeContactDetails() {
        val contact = Profile(name = "Jordan Ellis").apply {
            id = "entrant-contact"
            email = "jordan.ellis@example.com"
            phoneNumber = "+1 (202) 555-0148"
        }
        firestore.deliver("Profiles", Profile::class.java, listOf(contact))

        val result = viewModel.getGuestProfile("entrant-contact")

        assertEquals("jordan.ellis@example.com", result?.email)
        assertEquals("+1 (202) 555-0148", result?.phoneNumber)
    }

    @Test
    fun getGuestProfile_unknownId_shouldReturnNull() {
        assertNull(viewModel.getGuestProfile("entrant-unknown"))
    }
    // test rejectReservation
    private fun reservationDoc(id: String, update: MockTask<Void>): DocumentReference {
        val doc = mockk<DocumentReference>(relaxed = true)
        every { doc.update("status", "cancelled") } returns update.task
        every { firestore.collection("Reservations").document(id) } returns doc
        return doc
    }

    @Test
    fun rejectReservation_shouldMarkReservationCancelled() {
        val doc = reservationDoc("reservation-upcoming", MockTask())

        viewModel.rejectReservation(upcoming)

        verify { doc.update("status", "cancelled") }
    }

    @Test
    fun rejectReservation_shouldNotifyTheGuest() {
        reservationDoc("reservation-upcoming", MockTask())
        val sent = slot<Any>()
        every { firestore.collection("Notifications").add(capture(sent)) } returns mockk(relaxed = true)
        upcoming.campName = "Two Jack Lakeside"
        viewModel.rejectReservation(upcoming)

        val notification = sent.captured as Notifications
        assertEquals(listOf(entrantId), notification.recipientIds)
        assertEquals("reserveCancel", notification.type)
        assertEquals("Reservation Rejected", notification.subject)
        assertEquals("reservation-upcoming", notification.reservationId)
        assertTrue(notification.message.contains("Two Jack Lakeside was rejected by the owner"))
    }

    @Test
    fun rejectReservation_doubleTap_shouldOnlyCancelAndNotifyOnce() {
        val doc = reservationDoc("reservation-upcoming", MockTask())
        viewModel.rejectReservation(upcoming)
        viewModel.rejectReservation(upcoming)

        verify(exactly = 1) { doc.update("status", "cancelled") }
        verify(exactly = 1) { firestore.collection("Notifications").add(any()) }
    }

    @Test
    fun rejectReservation_failedUpdate_shouldAllowTryingAgain() {
        val update = MockTask<Void>()
        val doc = reservationDoc("reservation-upcoming", update)

        viewModel.rejectReservation(upcoming)
        update.fail()

        assertFalse(viewModel.isCancelling)
        viewModel.rejectReservation(upcoming)
        verify(exactly = 2) { doc.update("status", "cancelled") }
    }
}
/**
 * This file contains the tests for the ReviewViewModel
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ReviewViewModel
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.WriteBatch
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
 * Mock tests for [ReviewViewModel]: listing a campsite's reviews and posting a new one.
 */
class ReviewViewModelTest {

    private val entrantId = "entrant-device-a81c4e07"

    private val twoJack = Listing(name = "Two Jack Lakeside", rating = 4.7, numOfReviews = 23)
        .apply { id = "listing-two-jack" }

    private val past = Reservation(listOf(daysFromNow(-60)), entrantId, "listing-two-jack")
        .apply { id = "reservation-past" }
    private val upcoming = Reservation(listOf(daysFromNow(30)), entrantId, "listing-two-jack")
        .apply { id = "reservation-upcoming" }
    private val cancelled = Reservation(listOf(daysFromNow(-30)), entrantId, "listing-two-jack", status = "cancelled")
        .apply { id = "reservation-cancelled" }
    private val alreadyRated = Reservation(listOf(daysFromNow(-90)), entrantId, "listing-two-jack", rated = true)
        .apply { id = "reservation-rated" }

    private val alex = Profile(name = "Alex Chen", deviceId = entrantId).apply {
        id = entrantId
        profilePicture = "base64-picture"
    }

    private val firestore = MockFirestore()
    private lateinit var viewModel: ReviewViewModel
    private lateinit var batch: WriteBatch
    private val commit = MockTask<Void>()
    private val reviewDoc = mockk<DocumentReference>(relaxed = true)
    private val reservationDoc = mockk<DocumentReference>(relaxed = true)
    private val listingDoc = mockk<DocumentReference>(relaxed = true)

    @Before
    fun setUp() {
        firestore.install()
        batch = firestore.mockBatch()
        every { batch.commit() } returns commit.task
        every { firestore.collection("Reviews").document("reservation-past") } returns reviewDoc
        every { firestore.collection("Reservations").document("reservation-past") } returns reservationDoc
        every { firestore.collection("Listings").document("listing-two-jack") } returns listingDoc
        viewModel = ReviewViewModel()
        firestore.deliver("Listings", Listing::class.java, listOf(twoJack))
        firestore.deliver("Reservations", Reservation::class.java, listOf(past, upcoming, cancelled, alreadyRated))
        firestore.deliver("Profiles", Profile::class.java, listOf(alex))
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    /** Fills in the form the way a user would. */
    private fun typeReview() {
        viewModel.onRatingChanged(5)
        viewModel.onTextChanged("  Great spot  ")
    }

    // test hasStayed

    @Test
    fun hasStayed_pastStay_shouldBeTrue() {
        assertTrue(viewModel.hasStayed(past))
    }

    @Test
    fun hasStayed_upcomingCancelledOrNoDates_shouldBeFalse() {
        assertFalse(viewModel.hasStayed(upcoming))
        assertFalse(viewModel.hasStayed(cancelled))
        assertFalse(viewModel.hasStayed(Reservation()))
    }

    // test onRatingChanged and onTextChanged

    @Test
    fun formChanges_shouldUpdateRatingAndText() {
        viewModel.onRatingChanged(3)
        viewModel.onTextChanged("Nice")

        assertEquals(3, viewModel.rating)
        assertEquals("Nice", viewModel.reviewText)
    }

    // test reviewsFor

    @Test
    fun reviewsFor_shouldShowOnlyThisCampsiteNewestFirst() {
        val older = Review(listingId = "listing-two-jack", timestamp = daysFromNow(-10))
        val newer = Review(listingId = "listing-two-jack", timestamp = daysFromNow(-1))
        val other = Review(listingId = "listing-other")
        firestore.deliver("Reviews", Review::class.java, listOf(older, other, newer))

        assertEquals(listOf(newer, older), viewModel.reviewsFor("listing-two-jack"))
    }

    @Test
    fun reviewsFor_noReviews_shouldBeEmpty() {
        assertTrue(viewModel.reviewsFor("listing-two-jack").isEmpty())
    }

    // test photoFor

    @Test
    fun photoFor_shouldReturnReviewersPicture() {
        assertEquals("base64-picture", viewModel.photoFor(entrantId))
    }

    @Test
    fun photoFor_unknownReviewer_shouldBeBlank() {
        assertEquals("", viewModel.photoFor("nobody"))
    }

    // test listingById

    @Test
    fun listingById_shouldReturnTheCampsiteWithoutAReservation() {
        assertEquals(twoJack, viewModel.listingById("listing-two-jack"))
    }

    @Test
    fun listingById_unknownId_shouldBeNull() {
        assertNull(viewModel.listingById("listing-missing"))
    }

    // test postReview

    @Test
    fun postReview_shouldSaveReviewWithReviewersName() {
        val saved = slot<Any>()
        typeReview()

        viewModel.postReview("reservation-past")

        verify { batch.set(reviewDoc, capture(saved)) }
        val review = saved.captured as Review
        assertEquals("listing-two-jack", review.listingId)
        assertEquals("Alex Chen", review.entrantName)
        assertEquals(5, review.rating)
        assertEquals("Great spot", review.text) // extra spaces are trimmed
    }

    @Test
    fun postReview_shouldMarkRatedAndUpdateCampsiteAverage() {
        typeReview()

        viewModel.postReview("reservation-past")

        verify { batch.update(reservationDoc, "rated", true) }
        // (4.7 * 23 + 5) / 24 = 4.7125, rounded to one decimal place = 4.7
        verify { batch.update(listingDoc, "rating", 4.7, "numOfReviews", 24) }
        verify { batch.commit() }
    }

    @Test
    fun postReview_success_shouldClearForm() {
        typeReview()

        viewModel.postReview("reservation-past")
        commit.succeed(null)

        assertEquals(0, viewModel.rating)
        assertEquals("", viewModel.reviewText)
        assertFalse(viewModel.isPosting)
    }

    @Test
    fun postReview_failure_shouldKeepTextAndShowError() {
        typeReview()

        viewModel.postReview("reservation-past")
        commit.fail()

        assertEquals("  Great spot  ", viewModel.reviewText)
        assertNotNull(viewModel.errorMessage)
        assertFalse(viewModel.isPosting)
    }

    @Test
    fun postReview_missingStarsOrText_shouldNotSave() {
        viewModel.onTextChanged("No stars")
        viewModel.postReview("reservation-past")

        viewModel.onRatingChanged(5)
        viewModel.onTextChanged("   ")
        viewModel.postReview("reservation-past")

        verify(exactly = 0) { batch.commit() }
    }

    @Test
    fun postReview_upcomingOrAlreadyRated_shouldNotSave() {
        typeReview()

        viewModel.postReview("reservation-upcoming")
        viewModel.postReview("reservation-rated")

        verify(exactly = 0) { batch.commit() }
    }

    @Test
    fun postReview_doubleTap_shouldOnlySaveOnce() {
        typeReview()

        viewModel.postReview("reservation-past")
        viewModel.postReview("reservation-past")

        verify(exactly = 1) { batch.commit() }
    }
}
 
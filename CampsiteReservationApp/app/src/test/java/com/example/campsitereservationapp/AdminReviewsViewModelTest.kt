/**
 * This file tests AdminReviewsViewModel
 *
 * Tests:
 * - A campsite's reviews are shown newest first, without other campsites' reviews.
 * - Removing a rating deletes the review and takes its stars out of the campsite's average.
 * - Removing the only rating sets the campsite back to not rated.
 * - A failed rating removal leaves the campsite's average alone and calls onFailure.
 * - Removing a review clears its text but keeps the rating and the average.
 * - A review with no text is never sent to Firestore.
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.ui.admin.Reviews.AdminReviewsViewModel
import com.google.firebase.firestore.DocumentReference
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Mock tests for [AdminReviewsViewModel], which lets an admin remove ratings and reviews. */
class AdminReviewsViewModelTest {

    // 3 ratings that average 4.0: 5, 4 and 3 stars
    private val lakeside = Listing(name = "Two Jack Lakeside", rating = 4.0, numOfReviews = 3).apply { id = "listing-lakeside" }

    private val fiveStars = Review(listingId = "listing-lakeside", entrantName = "Jane Doe", rating = 5,
        text = "Great spot by the water", timestamp = day(2026, 11, 20)).apply { id = "review-five" }
    private val threeStars = Review(listingId = "listing-lakeside", entrantName = "John Smith", rating = 3,
        text = "", timestamp = day(2026, 11, 25)).apply { id = "review-three" }
    private val otherCampsite = Review(listingId = "listing-other", entrantName = "Alex Chen", rating = 1,
        text = "Too loud", timestamp = day(2026, 11, 22)).apply { id = "review-other" }

    private val firestore = MockFirestore()
    private val reviewDoc = mockk<DocumentReference>()
    private val listingDoc = mockk<DocumentReference>()
    private val deletion = MockTask<Void>()
    private val listingUpdate = MockTask<Void>()
    private lateinit var viewModel: AdminReviewsViewModel

    @Before
    fun setUp() {
        firestore.install()
        every { firestore.collection("Reviews").document(any()) } returns reviewDoc
        every { reviewDoc.delete() } returns deletion.task
        every { firestore.collection("Listings").document("listing-lakeside") } returns listingDoc
        every { listingDoc.update(any<String>(), any(), *anyVararg()) } returns listingUpdate.task

        viewModel = AdminReviewsViewModel()
        firestore.deliver("Listings", Listing::class.java, listOf(lakeside))
        firestore.deliver("Reviews", Review::class.java, listOf(fiveStars, threeStars, otherCampsite))
    }

    @After
    fun tearDown() {
        firestore.uninstall()
    }

    @Test
    fun reviewsFor_shouldShowOnlyThisCampsitesReviewsNewestFirst() {
        assertEquals(listOf(threeStars, fiveStars), viewModel.reviewsFor("listing-lakeside"))
    }

    @Test
    fun removeRating_success_shouldDeleteReviewAndUpdateCampsiteRating() {
        var succeeded = false

        viewModel.removeRating(fiveStars, onSuccess = { succeeded = true })
        deletion.succeed(null)
        listingUpdate.succeed(null)

        verify { reviewDoc.delete() }
        // (5 + 4 + 3 - 5) / 2 = 3.5
        verify { listingDoc.update("rating", 3.5, "numOfReviews", 2) }
        assertTrue(succeeded)
    }

    @Test
    fun removeRating_onlyRating_shouldSetCampsiteBackToNotRated() {
        assertEquals(Pair(0.0, 0), viewModel.ratingWithout(5.0, 1, 5))
    }

    @Test
    fun removeRating_deleteFails_shouldKeepCampsiteRatingAndCallOnFailure() {
        var failed = false

        viewModel.removeRating(fiveStars, onFailure = { failed = true })
        deletion.fail()

        verify(exactly = 0) { listingDoc.update(any<String>(), any(), *anyVararg()) }
        assertTrue(failed)
    }

    @Test
    fun removeReview_success_shouldClearTextAndKeepRating() {
        var succeeded = false
        val clearText = MockTask<Void>()
        every { reviewDoc.update("text", "") } returns clearText.task

        viewModel.removeReview(fiveStars, onSuccess = { succeeded = true })
        clearText.succeed(null)

        verify { reviewDoc.update("text", "") }
        verify(exactly = 0) { reviewDoc.delete() }                                         // stars are kept
        verify(exactly = 0) { listingDoc.update(any<String>(), any(), *anyVararg()) }       // average unchanged
        assertEquals("", fiveStars.text)
        assertEquals(5, fiveStars.rating)
        assertTrue(succeeded)
    }

    @Test
    fun removeReview_noText_shouldNotTouchFirestore() {
        var called = false

        viewModel.removeReview(threeStars, onSuccess = { called = true }, onFailure = { called = true })

        verify(exactly = 0) { reviewDoc.update(any<String>(), any()) }
        assertFalse(called)
    }
}

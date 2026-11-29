/**
 * This file contains the test for Review Class
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Tests for [Review], the model shown on the User Reviews screen.
 */
class ReviewTest {

    private lateinit var review: Review

    @Before
    fun setUp() {
        review = Review(
            listingId = "listing-two-jack",
            reservationId = "reservation-past",
            entrantId = "entrant-device-a81c4e07",
            entrantName = "Alex Chen",
            rating = 4,
            text = "Great spot by the lake.",
            timestamp = day(2027, 7, 11)
        )
    }

    @Test
    fun constructor_shouldStoreReviewDetails() {
        assertEquals("listing-two-jack", review.listingId)
        assertEquals("reservation-past", review.reservationId)
        assertEquals("entrant-device-a81c4e07", review.entrantId)
        assertEquals("Alex Chen", review.entrantName)
        assertEquals(4, review.rating)
        assertEquals("Great spot by the lake.", review.text)
        assertEquals(day(2027, 7, 11), review.timestamp)
    }

    @Test
    fun emptyReview_shouldHaveBlankDefaults() {
        val empty = Review() // Firestore needs this to load documents

        assertEquals("", empty.id)
        assertEquals("", empty.listingId)
        assertEquals("", empty.reservationId)
        assertEquals("", empty.entrantId)
        assertEquals("", empty.entrantName)
        assertEquals(0, empty.rating)
        assertEquals("", empty.text)
    }

    @Test
    fun setRatingAndText_shouldChangeReview() {
        review.rating = 2
        review.text = "Too many mosquitoes."

        assertEquals(2, review.rating)
        assertEquals("Too many mosquitoes.", review.text)
    }
}
 
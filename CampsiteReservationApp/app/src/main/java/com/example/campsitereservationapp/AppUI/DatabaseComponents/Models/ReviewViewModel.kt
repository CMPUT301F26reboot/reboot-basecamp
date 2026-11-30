/**
 * This file holds the ViewModel for UserReviewsScreen
*/
package com.example.campsitereservationapp.AppUI.DatabaseComponents.Models

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.utils.endOfDay
import java.util.Date
import kotlin.math.round

/**
 * Holds the review being typed, lists a campsite's reviews, and posts new ones.
 *
 * Outstanding issues:
 *  - The average is calculated from the local copy of the listing. If two people post at
 *    the same time, it could be slightly off.
 */
class ReviewViewModel : ReservationsViewModel() {

    /** The number of stars picked, 1 to 5, or 0 before the user picks. */
    var rating by mutableIntStateOf(0)

    /** The review text being typed. */
    var reviewText by mutableStateOf("")

    /** True while a review is being saved, so it can't be posted twice. */
    var isPosting by mutableStateOf(false)

    /** Message to show if posting failed, or null if there's nothing to report. */
    var errorMessage by mutableStateOf<String?>(null)

    /**
     * Checks whether a stay is over, meaning its last booked day has gone by.
     *
     * @param reservation the stay to check
     * @return true if the stay is over. False for cancelled reservations and ones with no dates.
     */
    fun hasStayed(reservation: Reservation): Boolean {
        val lastDate = reservation.dates.maxOrNull() ?: return false
        return reservation.status != "cancelled" && lastDate.endOfDay().before(Date())
    }

    /**
     * Finds a campsite by its ID.
     *
     * @param listingId the campsite's document ID
     * @return the listing, or null if it doesn't exist
     */
    fun listingById(listingId: String): Listing? =
        _listings.firstOrNull { it.id == listingId }

    /**
     * Called when the user taps a star.
     *
     * @param newRating the number of stars picked, 1 to 5
     */
    fun onRatingChanged(newRating: Int) {
        rating = newRating
    }

    /**
     * Called when the user types in the text box.
     *
     * @param newText everything currently in the text box
     */
    fun onTextChanged(newText: String) {
        reviewText = newText
    }

    /**
     * Finds the reviews for one campsite.
     *
     * @param listingId the campsite's document ID
     * @return the campsite's reviews, newest first
     */
    fun reviewsFor(listingId: String): List<Review> =
        _reviews.filter { it.listingId == listingId }.sortedByDescending { it.timestamp }

    /**
     * Finds a reviewer's profile picture.
     *
     * @param entrantId the reviewer's profile ID
     * @return the Base64 picture, or "" if there is no profile or picture
     */
    fun photoFor(entrantId: String): String =
        _profiles.firstOrNull { it.id == entrantId }?.profilePicture.orEmpty()

    /**
     * Saves the review, marks the reservation as rated and updates the campsite's average.
     * The three writes are in one batch, so either all of them happen or none do.
     *
     * Does nothing if a post is already in progress, the stars or text are missing, the
     * stay isn't over, it has already been reviewed, or the listing no longer exists.
     *
     * @param reservationId the stay being reviewed
     */
    fun postReview(reservationId: String) {
        if (isPosting || rating !in 1..5) return
        val reservation: Reservation =
            allReservations.firstOrNull { it.id == reservationId } ?: return
        if (reservation.rated || !hasStayed(reservation)) return
        val listing = listingFor(reservation) ?: return

        val review = Review(
            listingId = listing.id,
            reservationId = reservation.id,
            entrantId = reservation.entrantID,
            entrantName = _profiles.firstOrNull { it.id == reservation.entrantID }?.name.orEmpty(),
            rating = rating,
            text = reviewText.trim()
        )
        val newCount = listing.numOfReviews + 1
        val rawAverage = ((listing.rating * listing.numOfReviews) + rating) / newCount
        val newAverage = round(rawAverage * 10) / 10.0

        isPosting = true
        errorMessage = null

        val batch = db.batch()
        batch.set(reviewsRef.document(reservation.id), review)
        batch.update(reservationsRef.document(reservation.id), "rated", true)
        batch.update(
            listingsRef.document(listing.id),
            "rating", newAverage,
            "numOfReviews", newCount
        )
        batch.commit()
            .addOnSuccessListener {
                isPosting = false
                rating = 0
                reviewText = ""
            }
            .addOnFailureListener {
                isPosting = false
                errorMessage = "Couldn't post your review. Please try again."
            }
    }
}
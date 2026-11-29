/**
 * This file contains the viewModel of AdminReviewsScreen, lets an admin remove a rating or a
 * review from a campsite.
 */
package com.example.campsitereservationapp.ui.Admin.Reviews

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import kotlin.math.round

/**
 * ViewModel for the admin's reviews of one campsite. Removes a whole rating (US 03.09.01) or just
 * the written part of a review (US 03.10.01).
 *
 * Outstanding issues:
 *  - Ratings given before reviews were saved to the Reviews collection only exist in the
 *    campsite's average, so they can't be listed or removed one by one.
 */
class AdminReviewsViewModel: DatabaseModel() {

    /**
     * Gets the listing given the ID
     *
     * @param listingId the Firestore document ID of the campsite.
     * @return the campsite, or null if it isn't loaded or was deleted.
     */
    fun getListing(listingId: String): Listing? {
        return _listings.firstOrNull { it.id == listingId }
    }

    /**
     * Gets the reviews of a campsite, newest first.
     *
     * @param listingId the Firestore document ID of the campsite.
     * @return the campsite's reviews, or an empty list if it has none.
     */
    fun reviewsFor(listingId: String): List<Review> {
        return _reviews
            .filter { it.listingId == listingId }
            .sortedByDescending { it.timestamp }
    }

    /**
     * Removes a rating: deletes the review, then takes its stars out of the campsite's average.
     *
     * @param review the review whose rating is being removed.
     * @param onSuccess action after the rating is removed
     * @param onFailure action if removing the rating fails
     */
    fun removeRating(
        review: Review,
        onSuccess: () -> Unit = {},
        onFailure: () -> Unit = {}
    ) {
        if (review.id.isBlank()) return

        reviewsRef.document(review.id).delete()
            .addOnSuccessListener {
                // campsite was deleted, so there's no average left to fix
                val listing = getListing(review.listingId)
                if (listing == null) {
                    onSuccess()
                    return@addOnSuccessListener
                }

                val (newRating, newCount) = ratingWithout(listing.rating, listing.numOfReviews, review.rating)
                listingsRef.document(listing.id)
                    .update(
                        "rating", newRating,
                        "numOfReviews", newCount
                    )
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { onFailure() }
            }
            .addOnFailureListener {
                onFailure()
            }
    }

    /**
     * Removes a review: clears what the entrant wrote but keeps their stars, so the campsite's
     * average doesn't change.
     *
     * @param review the review whose text is being removed.
     * @param onSuccess action after the review is removed
     * @param onFailure action if removing the review fails
     */
    fun removeReview(
        review: Review,
        onSuccess: () -> Unit = {},
        onFailure: () -> Unit = {}
    ) {
        if (review.id.isBlank() || review.text.isBlank()) return

        reviewsRef.document(review.id)
            .update("text", "")
            .addOnSuccessListener {
                review.text = ""
                onSuccess()
            }
            .addOnFailureListener {
                onFailure()
            }
    }

    /**
     * Works out a campsite's average once one rating is taken out. Uses the current average and
     * count instead of the reviews, since ratings from before reviews were saved aren't in the
     * Reviews collection.
     *
     * @param rating the campsite's current average.
     * @param numOfReviews how many ratings make up [rating].
     * @param removed the stars being taken out.
     * @return the new average, rounded to one decimal like when a rating is added, and the new count.
     */
    internal fun ratingWithout(rating: Double, numOfReviews: Int, removed: Int): Pair<Double, Int> {
        // removing the only rating, so the campsite goes back to "Not yet rated"
        if (numOfReviews <= 1)
            return Pair(0.0, 0)

        val newCount = numOfReviews - 1
        val rawAverage = ((rating * numOfReviews) - removed) / newCount
        // the saved average is rounded, so keep the result between 1 and 5 stars
        val newRating = (round(rawAverage * 10) / 10.0).coerceIn(1.0, 5.0)
        return Pair(newRating, newCount)
    }
}

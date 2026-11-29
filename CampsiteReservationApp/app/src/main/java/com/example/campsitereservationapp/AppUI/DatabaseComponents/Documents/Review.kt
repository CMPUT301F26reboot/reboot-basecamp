/**
 * This file is for the review data class, stored in the "Reviews" collection
 */
package com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents

import com.google.firebase.firestore.DocumentId
import java.util.Date

/**
 * One entrant's review of a campsite.
 *
 * @param listingId the campsite being reviewed
 * @param reservationId the stay the review is about
 * @param entrantId ID of the user who wrote it
 * @param entrantName name shown next to the review
 * @param rating stars, 1 to 5
 * @param text what the user typed
 * @param timestamp when it was posted
 */
class Review(
    var listingId: String = "",
    var reservationId: String = "",
    var entrantId: String = "",
    var entrantName: String = "",
    var rating: Int = 0,
    var text: String = "",
    var timestamp: Date = Date()
) {
    @DocumentId
    var id = ""
}
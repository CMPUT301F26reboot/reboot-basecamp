// View model for owner home. Handles account deletion (that's it)
package com.example.campsitereservationapp.ui.owner

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Notifications
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.startsAfterToday
import java.util.Date

/**
 * Deletes owner profile of [ownerId] by deleting it from firebase. All campsites belonging to the owner are deleted.
 * Lotteries that hold just this owner's campsites are deleted, and their waitlists are notified. Shared lotteries
 * of other owners that hold these campsites simply have the respective campsites removed. Future reservations at
 * the deleted campsites are cancelled and their guests are notified. Everything is done in one batch, so either
 * all of it is deleted or none of it is.
 *
 * User Stories:
 *
 * None
 */
class OwnerHomeViewModel: DatabaseModel() {

    /**
     * deleteOwner
     *
     * Deletes owner profile of [entrantId] by deleting it from firebase. All campsites belonging to the owner are deleted.
     * lotteries that hold just this owners campsites are deleted. Shared lotteries of other owners that hold these campsites
     * simply have the respective campsites removed.
     *
     * @param ownerId the identifying document/device id of the owner.
     * @param onSuccess event call after the profile is cancelled
     * @param onFailure event call after the profile fails to be cancelled
     */
    fun deleteOwner(ownerId: String, onSuccess: () -> Unit, onFailure: () -> Unit) {
        val batch = db.batch()

        // the owners campsites
        val ownerCampsiteIds = _listings
            .filter { it.ownerID == ownerId }
            .map { it.id }

        // lotteries with any of the owners campsites
        for (lottery in _lotteries) {
            if (lottery.campsiteIDs.none { it in ownerCampsiteIds }) continue

            val remaining = lottery.campsiteIDs.filter { it !in ownerCampsiteIds }
            if (remaining.isEmpty()) {
                // only had this owners campsites, so delete the whole lottery and send notif if not drawn and not empty
                batch.delete(lotteriesRef.document(lottery.id))
                if (!lottery.drawn && lottery.waitlist.isNotEmpty()) {
                    batch.set(
                        notificationsRef.document(),
                        Notifications(
                            recipientIds = lottery.waitlist,
                            type = "lostLottery",
                            subject = "Lottery deleted",
                            message = "${lottery.title} was deleted because the campsite is no longer available."
                        )
                    )
                }
            } else {
                // shared lottery, just take this owners campsites out
                batch.update(lotteriesRef.document(lottery.id), "campsiteIDs", remaining)
            }
        }

        // delete the campsites
        for (campsiteId in ownerCampsiteIds) {
            batch.delete(listingsRef.document(campsiteId))
        }

        batch.delete(profilesRef.document(ownerId))

        // cancel future reservations at the deleted campsites and let the guests know

        // AI USE:
        // Claude Opus 5.5, 11/28/2026
        // Q. "This is my deleteOwner method so far which deletes the owners profile and everything tied to it. Right now it deletes
        // the campsites, the lotteries, and finally the profile. However, I am not sure the best way to delete all reservations. I have attached
        // ReservationCleanup.kt from the admin side to give an idea how it is supposed to work. Additionally, if you see anything that might break
        // please let me know."
        val now = Date()
        for (reservation in _reservations) {
            if (reservation.campsiteID !in ownerCampsiteIds || !startsAfterToday(reservation, now)) continue

            batch.update(reservationsRef.document(reservation.id), "status", "cancelled")
            batch.set(
                notificationsRef.document(),
                Notifications(
                    recipientIds = listOf(reservation.entrantID),
                    type = "reserveCancel",
                    subject = "Reservation Cancelled",
                    message = "Your reservation ${reservation.campName} was cancelled because the campsite " +
                            "is no longer available. Please click this notification to view the cancelled " +
                            "reservation or download the CSV",
                    reservationId = reservation.id
                )
            )
        }

        batch.commit()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure() }
    }

}
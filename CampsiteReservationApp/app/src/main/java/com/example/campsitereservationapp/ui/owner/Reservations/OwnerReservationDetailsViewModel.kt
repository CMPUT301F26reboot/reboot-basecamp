/*
 * OwnerReservationsDetailsViewModel.kt
 *
 * Role: ViewModel (MVVM) behind OwnerReservationDetailsScreen. It extends the shared
 * ReservationsViewModel (which holds the Firestore-backed list) and adds the owner-specific queries the screen needs:
 * find a guests name and profile.
 */

package com.example.campsitereservationapp.ui.owner.Reservations

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Notifications
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ReservationsViewModel

/**
 * View model for the owner's "Campsite reservation details" screen.
 *
 * Searches through profile documents for matching document Ids to obtain profile
 * and name through getGuestName and getGuestProfile. Also cancels reservation and creates
 * notification to the user making them aware their reservation has been cancelled in rejectReservation
 */

class OwnerReservationDetailsViewModel: ReservationsViewModel() {

    /**
     * Resolves the name to show for a guest.
     *
     * @param entrantId id of the guest's profile.
     * @return the profile name, or [entrantId] itself when the profile is unknown or
     *   its name is blank.
     */
    fun getGuestName(entrantId: String): String {
        val name = _profiles.firstOrNull { it.id == entrantId }?.name
        return if (name.isNullOrBlank()) entrantId else name
    }

    /**
     * Finds a guest's profile, used for their picture and contact details.
     *
     * @param entrantId id of the guest's profile.
     * @return the matching profile, or null if no loaded profile has that id.
     */
    fun getGuestProfile(entrantId: String): Profile? =
        _profiles.firstOrNull { it.id == entrantId }

    /**
     * Rejects a reservation and notifies the guest.
     *
     * @param reservation the reservation to reject.
     */
    fun rejectReservation(reservation: Reservation) {
        if (isCancelling) return
        cancelReservation(reservation.id)

        notificationsRef.add(
            Notifications(
                recipientIds = listOf(reservation.entrantID),
                type = "reserveCancel",
                subject = "Reservation Rejected",
                message = "Your reservation ${reservation.campName} was rejected by the owner. " +
                        "Please click this notification to view the cancelled reservation " +
                        "or download the CSV",
                reservationId = reservation.id
            )
        )
    }
}
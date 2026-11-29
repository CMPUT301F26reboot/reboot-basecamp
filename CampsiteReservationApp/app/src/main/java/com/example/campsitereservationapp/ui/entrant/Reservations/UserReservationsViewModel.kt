/**
 * This file holds the ViewModel for UserReservationsScreen
 */
package com.example.campsitereservationapp.ui.entrant.Reservations

import com.example.campsitereservationapp.utils.endOfDay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ReservationFilter
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ReservationsViewModel
import java.util.Date


/**
 * Entrant version of the reservations ViewModel.
 *
 * Adds the entrant-specific stuff on top of ReservationsViewModel:
 *  - Filtering by entrant id, hiding cancelled reservations.
 *  - The cancel confirmation dialog state.
 *
 */
class UserReservationsViewModel : ReservationsViewModel() {

    /**
     * Returns this entrant's reservations, with cancelled ones removed and the current filter
     * applied.
     *
     * "Reserved" means the last booked day is today or later. "Past" means the last booked day
     * has already gone by. We compare timestamps directly.
     */
    fun filteredReservations(entrantId: String): List<Reservation> {
        val today = Date()
        val all = allReservations
            .filter{
                it.entrantID == entrantId && it.status != "cancelled"
            }
        return when (filter) {

            ReservationFilter.Reserved -> all.filter {
                val lastDate = it.dates.maxOrNull()
                lastDate == null || !lastDate.endOfDay().before(today)
            }

            ReservationFilter.Past -> all.filter {
                val lastDate = it.dates.maxOrNull()
                lastDate != null && lastDate.endOfDay().before(today)
            }
            else -> all
        }
    }

    /** This tracks which reservation the user tapped "Cancel" on*/
    var pendingCancelId by mutableStateOf<String?>(null)
        private set

    /** The reservation that was selected to be cancelled */
    var selectedReservation by mutableStateOf<Reservation?>(null)
        private set

    /**  The UI calls this when the user taps the "Cancel" button on a card*/
    fun onCancelClicked(reservation: Reservation) {
        selectedReservation = reservation
        pendingCancelId = reservation.id
    }

    /** The UI calls this if the user taps "Keep it"*/
    fun dismissCancelDialog() {
        pendingCancelId = null
    }

    /** The UI calls this when the user taps "Yes, cancel" in the dialog*/
    fun confirmCancel() {
        val id = pendingCancelId ?: return
        cancelReservation(id)

        // NOTIFICATION: create notification for reservation cancellation
        val campName = selectedReservation?.campName.orEmpty()
        val changes = mapOf(
            "lotteryId" to "",
            "message" to "Your reservation $campName was cancelled. Please click this notification to view " +
                    "the cancelled reservation or download the CSV",
            "recipientIds" to listOf(selectedReservation?.entrantID.orEmpty()),
            "reservationId" to pendingCancelId,
            "senderId" to "",
            "subject" to "Reservation Cancelled",
            "timestamp" to Date(),
            "type" to "reserveCancel",
            "viewedBy" to emptyList<String>()
        )
        notificationsRef.add(changes)

        pendingCancelId = null // Close the dialog
    }
}

/**
 * This file holds ReservationsViewModel, the shared base ViewModel for the reservation screens
 * (entrant reservations and their details, owner campsite reservations, and reviews).
 */
package com.example.campsitereservationapp.AppUI.DatabaseComponents.Models

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import java.io.File
import com.example.campsitereservationapp.utils.appDateFormat

/** The filter tabs on the reservation lists: every reservation, current, past, or cancelled. */
enum class ReservationFilter { All, Reserved, Past, Cancelled }

/**
 * Backs the reservation screens (US 01.06.01, 01.06.02, 01.07.01).
 *
 * Holds the shared list, the filter selection, the cancel logic and the CSV export.
 * UserReservationsViewModel, OwnerCampsiteDetailsViewModel, OwnerReservationDetailsViewModel
 * and ReviewViewModel extend it and add their own filtering and actions.
 */
open class ReservationsViewModel: DatabaseModel() {

    /** The filter tab currently selected. */
    var filter by mutableStateOf(ReservationFilter.All)

    /** State tracking whether the reservation is being cancelled */
    var isCancelling by mutableStateOf(false)

    /** Called by the filter buttons when the user picks a new filter. */
    fun onFilterSelected(f: ReservationFilter) {
        filter = f
    }

    /** Every reservation in Firestore, kept up to date by DatabaseModel. */
    val allReservations: List<Reservation>
        get() = _reservations

    /** Finds the Listing a reservation points at, or null if it was deleted. */
    fun listingFor(reservation: Reservation): Listing? =
        _listings.firstOrNull { it.id == reservation.campsiteID }

    /**
     * Flips the reservation's status to "cancelled" in Firestore
     */
    fun cancelReservation(reservationId: String) {
        if (isCancelling) return
        isCancelling = true
        reservationsRef.document(reservationId)
            .update("status", "cancelled")
            .addOnSuccessListener { isCancelling = false }
            .addOnFailureListener { isCancelling = false }
    }

    // Gemini 2026/11/25
    // Q. "I want to print all the information in a reservation document to a csv in kotlin android studio.
    // Just say we pass reservation as type Reservation where a databasemodel syncs firestore data of the
    // reservation document into reservation of type Reservation. one of the fields is reservation.dates, which
    // which is an array of timestamps, how can I format them to just yyyy-MM-dd so they are not too long in the
    // csv file?

    /**
     * one reservation to a CSV file: a header row, then a row with its details. Several
     * dates are joined with "; " so they stay in one cell.
     *
     * @param reservation the reservation to export.
     * @param outputFile the file to write; it is replaced if it already exists.
     */
    fun exportToCsv(reservation: Reservation, outputFile: File) {
        val dateFormat = appDateFormat("yyyy-MM-dd")

        // Join multiple dates with a semicolon so they stay cleanly inside one CSV cell
        val formattedDates = reservation.dates.joinToString("; ") { date ->
            dateFormat.format(date)
        }

        val headers = listOf(
            "Reservation ID",
            "Camp Name",
            "Campsite ID",
            "Entrant ID",
            "Dates",
            "Status",
            "Rated"
        )

        val row = listOf(
            reservation.id,
            reservation.campName,
            reservation.campsiteID,
            reservation.entrantID,
            formattedDates,
            reservation.status,
            reservation.rated.toString()
        )

        csvWriter().writeAll(listOf(headers, row), outputFile)
    }

}


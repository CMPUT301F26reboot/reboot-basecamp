/**
 * This file contains the ViewModel for the UserWonSelectionScreen
 *
 * AI Reference: AI Use Logs - Jacob/Claude-Chat-Log_2026-11-03_UserWonSelectionScreen.md
 */
package com.example.campsitereservationapp.ui.entrant.WonSelection

import com.example.campsitereservationapp.utils.appDateFormat
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Lottery
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.ui.entrant.WonBooking.computeBookableDays
import com.example.campsitereservationapp.utils.toDayOnly
import java.util.Date


/**
 * ViewModel of UserWonSelectionScreen. Accesses database and converts data into proper format used
 * in Screen
 */
class UserWonSelectionViewModel(
) : DatabaseModel() {


    /** Takes in lottery ID and returns lottery dates and lottery campsite information */
    fun getLotteryDateAndListings(lotteryID: String): Pair<String, MutableList<Listing>>? {
        val lottery = _lotteries.find { it.id == lotteryID } ?: return null
        return Pair(lotteryDatesToString(lottery), getLotteryListings(lottery))
    }

    /** Takes a lottery as input and returns start and end date as a formatted string */
    fun lotteryDatesToString(lottery: Lottery): String {
        val monthFormat = appDateFormat("MMM")
        val dayFormat = appDateFormat("d")
        val yearFormat = appDateFormat("yyyy")

        val startMonth = monthFormat.format(lottery.start)
        val endMonth = monthFormat.format(lottery.end)
        val startDay = dayFormat.format(lottery.start)
        val endDay = dayFormat.format(lottery.end)
        val startYear = yearFormat.format(lottery.start)
        val endYear = yearFormat.format(lottery.end)

        return when {
            startYear != endYear   -> "$startMonth $startDay, $startYear - $endMonth $endDay, $endYear"
            startMonth != endMonth -> "$startMonth $startDay - $endMonth $endDay, $startYear"
            startDay != endDay     -> "$startMonth $startDay-$endDay, $startYear"
            else                   -> "$startMonth $startDay, $startYear"
        }
    }
    /** Takes in lottery as input and returns the listings under it*/
    fun getLotteryListings(lottery: Lottery): MutableList<Listing> {
        val listings = mutableListOf<Listing>()
        for (campsiteID in lottery.campsiteIDs){
            for (listing in _listings){
                if (listing.id == campsiteID){
                    listings.add(listing)
                }
            }
        }
        return listings
    }

    /**
     * IDs of the campsites in lottery [lotteryID] with no days left to book, because every day the
     * lottery offers is already reserved there. Uses the same rule as UserWonBookingScreen, so a
     * campsite listed here would show no selectable dates on that screen.
     */
    fun fullyBookedCampsiteIDs(lotteryID: String): Set<String> {
        val lottery = _lotteries.find { it.id == lotteryID } ?: return emptySet()
        val lotteryDays = lottery.dates.map { it.toDayOnly() }.toSet()
        return lottery.campsiteIDs.filter { campsiteID ->
            computeBookableDays(lotteryDays, reservedDays(campsiteID)).isEmpty()
        }.toSet()
    }

    /** Days already reserved at the campsite with id [campsiteID]. */
    private fun reservedDays(campsiteID: String): Set<Date> =
        _reservations
            .filter { it.campsiteID == campsiteID && it.status == "reserved" }
            .flatMap { it.dates }
            .map { it.toDayOnly() }
            .toSet()

}

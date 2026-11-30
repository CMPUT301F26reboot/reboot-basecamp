/**
 * This file holds the ViewModel for User Campsite Search
 */
package com.example.campsitereservationapp.ui.entrant.CampsiteSearch

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateSetOf
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ListingViewModel
import com.example.campsitereservationapp.utils.appCalendar
import com.example.campsitereservationapp.utils.toDayOnly
import java.util.Calendar
import java.util.Date

/**
 * Filters the campsites for the entrant's search by keyword, location, guest count and selected
 * dates, and tracks which dates are selected.
 * The search list starts empty; the entrant needs to press Search to view the campsites.
 */
class UserCampsiteSearchViewModel: ListingViewModel() {
    /** The campsites that match the current search. */
     var _searchResults = mutableStateListOf<Listing>()

    /** The days the entrant has selected on the calendar. */
     var _selectedDates = mutableStateSetOf<Date>()


    init {
        for(listing in _listings){
            _searchResults.add(listing)
        }
    }

    /**
     * Searches for campsites based on criteria
     *
     * Queries database based on keyword, then filters results based on [selectedDates], [location], and [capacity]
     * Adds these filtered results to _searchResults
     *
     * [keyword] is string typed into search bar which is used to do a prefix query on the names of each campsite
     * [selectedDates] is set of dates the entrant wished to book
     * [location] is location of campsite
     * [capacity] is minimum MaxOccupancy of each campsite
     */
    fun doSearch(keyword: String, location: String, capacity: Int){
        _searchResults.clear()
        for (listing in _listings){
            if(meetsDateRequirements(_selectedDates, listing) &&
                meetsKeywordRequirements(keyword, listing) &&
                meetsLocationRequirements(location, listing) &&
                listing.maxOccupancy >= capacity
                )
            {
                _searchResults.add(listing)
            }
        }
    }


    private fun meetsDateRequirements(selectedDates: Set<Date>, listing: Listing): Boolean{
        if(selectedDates.isEmpty()){
            return true
        }
        return (selectedDates - getAvailability(listing)).isEmpty() //if all selected dates are in available dates then requirement satisfied
    }

    /**
     * Shows if a listing meets the keyword requirements
     *
     * Compares the keyword with the listing name using compareTo
     */
    private fun meetsKeywordRequirements(keyword: String, listing: Listing): Boolean{
        if(keyword.isEmpty())
            return true

        return (listing.name.contains(keyword, ignoreCase = true))
    }

    private fun meetsLocationRequirements(location: String, listing: Listing): Boolean{
        if(location.isEmpty())
            return true
        return (listing.address.contains(location, ignoreCase = true))
    }

    /**
     * Adds or removes a date from _selected dates
     *
     * @param [date] is a date that should be toggled. If it's already in _selectedDates, it should be removed and vice versa
     */
    fun toggleDate(rawdate: Date){
        val date = rawdate.toDayOnly()
        if(date in _selectedDates){
            _selectedDates.remove(date)
        }else{
            _selectedDates.add(date)
        }
    }

    /** Today and the next 364 days, each at local midnight, which the search calendar can offer. */
    fun get365Dates(): Set<Date>{
        val calendar = appCalendar() // Starts at today
        val dates = mutableSetOf<Date>()

        for (i in 1..365) {
            dates.add(calendar.time.toDayOnly())
            calendar.add(Calendar.DAY_OF_YEAR, 1) // Move to the next day
        }

        return dates
    }
}

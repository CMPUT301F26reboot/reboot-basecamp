/**
 * This file holds the ViewModel for the TripOverviewScreen: it finds the reservation and its
 * campsite, and loads the weather forecast for the stay.
 *
 * AI use:
 * - Q: Does the weather update as the trip gets closer?
 *   A: Yes, it's fetched fresh each time the screen opens, for booked days within 14 days.
 * - Claude helped write this file and its KDoc comments.
 */
package com.example.campsitereservationapp.ui.entrant.TripOverview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.utils.toDayOnly
import java.util.Date

/** What the weather section shows. */
sealed class WeatherState {
    /** The forecast is being fetched. */
    object Loading : WeatherState()

    /** The trip is more than [FORECAST_DAYS_AHEAD] days away, so there's no forecast yet. */
    object NotYet : WeatherState()

    /** No forecast could be loaded (no API yet, no location, or the call failed). */
    object Unavailable : WeatherState()

    /** The forecast for each booked day that has one. */
    data class Ready(val days: List<DailyForecast>) : WeatherState()
}

/**
 * ViewModel for the Trip Overview of one reservation.
 *
 * The reservation and campsite are read from the live Firestore copies, so if the reservation
 * is cancelled while the screen is open, [reservation] changes and the screen closes the trip.
 *
 * @param weatherProvider where forecasts come from; [OpenMeteoWeatherProvider] by default.
 *   Can be replaced for testing.
 */
class TripOverviewViewModel(
    private val weatherProvider: WeatherProvider = OpenMeteoWeatherProvider
) : DatabaseModel() {

    /** What the weather section shows; [WeatherState.Loading] until [loadWeather] runs. */
    var weather by mutableStateOf<WeatherState>(WeatherState.Loading)
        private set

    /** The reservation the forecast was loaded for, so it's only fetched once per screen. */
    private var weatherLoadedFor: String? = null

    /**
     * Finds a reservation by its ID.
     *
     * @return the reservation, or null if it isn't loaded or doesn't exist.
     */
    fun reservation(reservationId: String): Reservation? =
        _reservations.firstOrNull { it.id == reservationId }

    /**
     * Finds the campsite a reservation is for.
     *
     * @return the campsite, or null if it was deleted or isn't loaded yet.
     */
    fun listingFor(reservation: Reservation): Listing? =
        _listings.firstOrNull { it.id == reservation.campsiteID }

    /** True once Firestore has sent the reservations, so a missing one really is missing. */
    val reservationsLoaded: Boolean
        get() = _reservations.isNotEmpty()

    /**
     * Loads the forecast for the booked days that are within [FORECAST_DAYS_AHEAD] days.
     * Only runs once per reservation.
     *
     * @param now the current time.
     */
    fun loadWeather(reservation: Reservation, listing: Listing, now: Date = Date()) {
        if (weatherLoadedFor == reservation.id) return
        weatherLoadedFor = reservation.id

        val days = forecastDays(reservation, now)
        // no day in the forecast window: either the trip is too far away, or (on check-out
        // morning) every booked night has already passed
        val today = now.toDayOnly()
        val tooFarAway = reservation.dates.any { !it.toDayOnly().before(today) }
        when {
            days.isEmpty() -> weather = if (tooFarAway) WeatherState.NotYet else WeatherState.Unavailable
            !hasCoordinates(listing) -> weather = WeatherState.Unavailable
            else -> {
                weather = WeatherState.Loading
                weatherProvider.forecast(
                    listing.geoLocation.latitude,
                    listing.geoLocation.longitude,
                    days
                ) { result ->
                    weather = if (result.isNullOrEmpty()) WeatherState.Unavailable
                    else WeatherState.Ready(result.sortedBy { it.date })
                }
            }
        }
    }
}

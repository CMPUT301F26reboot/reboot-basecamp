/**
 * This file holds the weather forecast slot for the Trip Overview. The app talks to weather only
 * through [WeatherProvider], so the weather API can be swapped by changing one class. The app
 * uses [OpenMeteoWeatherProvider]; [PlaceholderWeatherProvider] answers "no forecast", for tests
 * or for turning weather off.
 *
 * AI use:
 * - Q: Which weather details are worth showing without crowding the screen?
 *   A: Add rain chance and wind to the high/low, and one packing tip (rain, then wind, then cold).
 * - Claude helped write this file and its KDoc comments.
 */
package com.example.campsitereservationapp.ui.entrant.TripOverview

import java.util.Date

/**
 * The forecast for one day.
 *
 * @property date the day, at midnight.
 * @property highC the day's high, in °C.
 * @property lowC the day's low, in °C.
 * @property summary a short description, e.g. "Partly cloudy".
 * @property code the WMO weather code, used to pick the day's icon; -1 if unknown.
 * @property rainChance the highest chance of rain or snow during the day, 0 to 100, or null if not sent.
 * @property windKmh the strongest wind of the day, in km/h, or null if not sent.
 */
data class DailyForecast(
    val date: Date,
    val highC: Double,
    val lowC: Double,
    val summary: String,
    val code: Int = -1,
    val rainChance: Int? = null,
    val windKmh: Double? = null
)

/** A rain chance at or above this (in %) counts as "rain likely". */
const val RAIN_LIKELY_PERCENT = 50

/** Wind at or above this (in km/h) counts as strong enough to secure the tent. */
const val STRONG_WIND_KMH = 40.0

/**
 * One short packing tip for the stay, picked from the most important thing in the forecast:
 * rain first, then strong wind, then freezing nights.
 *
 * @param days the forecast for the booked days.
 * @return the tip, or null if nothing stands out.
 */
fun weatherTip(days: List<DailyForecast>): String? = when {
    days.any { (it.rainChance ?: 0) >= RAIN_LIKELY_PERCENT } -> "Rain likely, pack a rain jacket."
    days.any { (it.windKmh ?: 0.0) >= STRONG_WIND_KMH } -> "Strong winds, stake your tent down well."
    days.any { it.lowC <= 0.0 } -> "Freezing at night, bring warm layers."
    else -> null
}

/**
 * Gets weather forecasts for a place.
 *
 * To plug in a real weather API, write a class that implements this and pass it to
 * TripOverviewViewModel (or make it the default there). It must:
 * - make the network call off the main thread (the app has the INTERNET permission already);
 * - call [forecast]'s `onResult` back on the main thread, since it updates the screen;
 * - pass null if the call fails, so the screen shows "Forecast unavailable" instead of crashing.
 *
 * For example, Open-Meteo (https://open-meteo.com) is free and needs no API key; an API that
 * needs a key should read it from local.properties / BuildConfig, never from the code.
 */
interface WeatherProvider {
    /**
     * Gets the forecast for [days] at a location.
     *
     * @param latitude the campsite's latitude.
     * @param longitude the campsite's longitude.
     * @param days the days wanted, at midnight, all within the next [FORECAST_DAYS_AHEAD] days.
     * @param onResult called once with the forecasts found, or null if none could be loaded.
     */
    fun forecast(
        latitude: Double,
        longitude: Double,
        days: List<Date>,
        onResult: (List<DailyForecast>?) -> Unit
    )
}

/**
 * A provider that always answers "no forecast", so the screen shows "Forecast unavailable".
 * Used in tests, or to turn weather off by passing it to TripOverviewViewModel.
 */
object PlaceholderWeatherProvider : WeatherProvider {
    override fun forecast(
        latitude: Double,
        longitude: Double,
        days: List<Date>,
        onResult: (List<DailyForecast>?) -> Unit
    ) {
        onResult(null)
    }
}

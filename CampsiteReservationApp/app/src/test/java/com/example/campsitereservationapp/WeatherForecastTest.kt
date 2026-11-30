/**
 * This file tests the Trip Overview's weather: the packing tip, and reading Open-Meteo's answer.
 * No network is used.
 *
 * AI use:
 * - Q: How do I test the weather without calling Open-Meteo?
 *   A: Pass a sample JSON answer to parseOpenMeteo; these tests were written using Claude's output.
 */
package com.example.campsitereservationapp

import com.example.campsitereservationapp.ui.entrant.TripOverview.DailyForecast
import com.example.campsitereservationapp.ui.entrant.TripOverview.parseOpenMeteo
import com.example.campsitereservationapp.ui.entrant.TripOverview.weatherTip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests for [weatherTip] and [parseOpenMeteo]. */
class WeatherForecastTest {

    private fun forecast(rainChance: Int = 10, windKmh: Double = 15.0, lowC: Double = 8.0) =
        DailyForecast(day(2027, 7, 10), 22.0, lowC, "Clear", rainChance = rainChance, windKmh = windKmh)

    @Test
    fun weatherTip_shouldPickRainThenWindThenCold() {
        assertEquals("Rain likely, pack a rain jacket.", weatherTip(listOf(forecast(rainChance = 80, windKmh = 60.0))))
        assertEquals("Strong winds, stake your tent down well.", weatherTip(listOf(forecast(windKmh = 40.0))))
        assertEquals("Freezing at night, bring warm layers.", weatherTip(listOf(forecast(lowC = 0.0))))
        assertNull(weatherTip(listOf(forecast())))
    }

    @Test
    fun parseOpenMeteo_shouldKeepOnlyBookedDays() {
        val json = """{"daily": {
            "time": ["2027-07-10", "2027-07-11"],
            "weather_code": [0, 61],
            "temperature_2m_max": [24.5, 18.0],
            "temperature_2m_min": [9.0, 7.5],
            "precipitation_probability_max": [5, 70],
            "wind_speed_10m_max": [12.3, 20.0]
        }}"""

        val days = parseOpenMeteo(json, listOf(day(2027, 7, 10)))!!

        assertEquals(listOf(DailyForecast(day(2027, 7, 10), 24.5, 9.0, "Clear", 0, 5, 12.3)), days)
    }
}

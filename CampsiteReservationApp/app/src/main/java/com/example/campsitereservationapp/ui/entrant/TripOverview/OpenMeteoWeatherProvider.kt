/**
 * This file holds the Open-Meteo weather provider for the Trip Overview. Open-Meteo
 * (https://open-meteo.com) is free for non-commercial use and needs no API key.
 *
 * The network call runs in [OpenMeteoWeatherProvider]; building the link, reading the answer,
 * and naming the weather are plain functions so they can be unit tested without the network.
 *
 * AI use:
 * - Q: Where do I get a weather API for the campsite forecast?
 *   A: Open-Meteo is free and needs no API key; ask for daily weather_code, high, low, rain
 *      chance and wind with timezone=auto.
 * - Claude helped  write the KDoc comments.
 */
package com.example.campsitereservationapp.ui.entrant.TripOverview

import android.os.Handler
import android.os.Looper
import com.example.campsitereservationapp.utils.appDateFormat
import com.example.campsitereservationapp.utils.toDayOnly
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import java.util.concurrent.Executors

/** Open-Meteo's daily forecast endpoint. */
private const val OPEN_METEO_URL = "https://api.open-meteo.com/v1/forecast"

/** How long to wait for Open-Meteo before giving up, in milliseconds. */
private const val TIMEOUT_MS = 10_000

/**
 * The Open-Meteo link for the daily high, low, weather, rain chance and wind of [days] at a location.
 * `timezone=auto` makes each day the campsite's own local day.
 *
 * @param days the days wanted; the link asks for the first through the last.
 * @return the link, or null if [days] is empty.
 */
internal fun openMeteoUrl(latitude: Double, longitude: Double, days: List<Date>): String? {
    if (days.isEmpty()) return null
    val format = appDateFormat("yyyy-MM-dd")
    return "$OPEN_METEO_URL?latitude=$latitude&longitude=$longitude" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min," +
        "precipitation_probability_max,wind_speed_10m_max" +
        "&timezone=auto" +
        "&start_date=${format.format(days.min())}&end_date=${format.format(days.max())}"
}

/**
 * Reads Open-Meteo's answer into one [DailyForecast] per wanted day.
 *
 * Days Open-Meteo didn't send, days not in [days] (e.g. the nights between two booked ones
 * aren't booked), and days missing the weather or temperatures are left out. Rain chance and wind
 * are extras: if they're missing the day is kept without them.
 *
 * @param json the response body.
 * @param days the booked days wanted, at midnight.
 * @return the forecasts in date order, or null if the answer can't be read.
 */
internal fun parseOpenMeteo(json: String, days: List<Date>): List<DailyForecast>? = try {
    val daily = JSONObject(json).getJSONObject("daily")
    val times = daily.getJSONArray("time")
    val codes = daily.getJSONArray("weather_code")
    val highs = daily.getJSONArray("temperature_2m_max")
    val lows = daily.getJSONArray("temperature_2m_min")
    val rain = daily.optJSONArray("precipitation_probability_max")
    val wind = daily.optJSONArray("wind_speed_10m_max")
    val wanted = days.map { it.toDayOnly() }.toSet()
    val format = appDateFormat("yyyy-MM-dd")

    (0 until times.length()).mapNotNull { i ->
        val date = format.parse(times.getString(i))?.toDayOnly() ?: return@mapNotNull null
        if (date !in wanted) return@mapNotNull null
        val code = numberOrNull(codes, i) ?: return@mapNotNull null
        val high = numberOrNull(highs, i) ?: return@mapNotNull null
        val low = numberOrNull(lows, i) ?: return@mapNotNull null
        DailyForecast(
            date, high, low, weatherSummary(code.toInt()),
            code = code.toInt(),
            rainChance = numberOrNull(rain, i)?.toInt(),
            windKmh = numberOrNull(wind, i)
        )
    }.sortedBy { it.date }
} catch (e: Exception) {
    null
}

/** The number at [index], or null if it's missing or null (Open-Meteo sends null for gaps). */
private fun numberOrNull(array: JSONArray?, index: Int): Double? =
    if (array == null || index >= array.length() || array.isNull(index)) null else array.getDouble(index)

/**
 * A short name for a WMO weather code, as used by Open-Meteo
 * (https://open-meteo.com/en/docs, "WMO Weather interpretation codes").
 *
 * @param code the day's `weather_code`.
 * @return e.g. "Partly cloudy", or "Unknown" for a code not in the list.
 */
fun weatherSummary(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mostly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63 -> "Rain"
    65 -> "Heavy rain"
    66, 67 -> "Freezing rain"
    71, 73 -> "Snow"
    75 -> "Heavy snow"
    77 -> "Snow grains"
    80, 81 -> "Rain showers"
    82 -> "Heavy showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm, hail"
    else -> "Unknown"
}

/**
 * Gets forecasts from Open-Meteo. The request runs on a background thread and the answer is
 * passed back on the main thread; any failure (no internet, timeout, bad answer) gives null,
 * so the screen shows "Forecast unavailable".
 *
 * Outstanding issues:
 * - Open-Meteo's free tier is for non-commercial use; a released app would need their paid plan
 *   or another API.
 */
object OpenMeteoWeatherProvider : WeatherProvider {

    /** One background thread is enough: the screen asks once per trip. */
    private val background by lazy { Executors.newSingleThreadExecutor() }

    /** Posts results back to the main thread; made on first use so unit tests can load this class. */
    private val mainThread by lazy { Handler(Looper.getMainLooper()) }

    override fun forecast(
        latitude: Double,
        longitude: Double,
        days: List<Date>,
        onResult: (List<DailyForecast>?) -> Unit
    ) {
        val url = openMeteoUrl(latitude, longitude, days)
        if (url == null) {
            onResult(null)
            return
        }
        background.execute {
            val result = download(url)?.let { parseOpenMeteo(it, days) }
            mainThread.post { onResult(result) }
        }
    }

    /**
     * Downloads [url].
     *
     * @return the response body, or null if the request failed or didn't answer 200 OK.
     */
    private fun download(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                requestMethod = "GET"
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) null
            else connection.inputStream.bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}

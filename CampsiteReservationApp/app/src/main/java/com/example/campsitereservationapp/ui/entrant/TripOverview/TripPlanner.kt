/**
 * This file holds the logic behind the Trip Overview (the trip companion for a booked stay):
 * when the trip starts and ends, whether the overview can be shown, the countdown, notification
 * times, the calendar event, and the directions link. It has no Android or Firestore code, so
 * it can be unit tested on its own.
 *
 * AI use:
 * - Q: Should TripPlanner.kt be a class, or is it fine as functions?
 *   A: Top-level functions are fine in Kotlin; they hold no state and are easy to test.
 * - Claude helped write this file and its KDoc comments.
 */
package com.example.campsitereservationapp.ui.entrant.TripOverview

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.utils.appCalendar
import com.example.campsitereservationapp.utils.toDayOnly
import java.net.URLEncoder
import java.util.Calendar
import java.util.Date

/** Check-in time on the first booked day, 24-hour clock (2:00 PM). Same for every campsite. */
const val CHECK_IN_HOUR = 14

/** Check-out time on the morning after the last booked night, 24-hour clock (11:00 AM). */
const val CHECK_OUT_HOUR = 11

/** Hour of the "check-in today" notification on the first day of the trip (8:00 AM). */
const val MORNING_NOTIFICATION_HOUR = 8

/** How many days ahead a weather forecast is available; later trip days show "closer to your trip". */
const val FORECAST_DAYS_AHEAD = 14

/** Where a booked trip is in time. */
enum class TripPhase { Upcoming, InProgress, Ended }

/** Time left until something, split into whole days, hours and minutes. */
data class Countdown(val days: Long, val hours: Long, val minutes: Long)

/**
 * One notification about a trip, shown at a set time.
 *
 * @property kind short name of the notification, unique per reservation (used for its alarm slot).
 * @property time when to show it.
 */
data class TripNotification(val kind: String, val title: String, val text: String, val time: Date)

/** What goes into the phone's calendar for a trip; times are milliseconds since 1970. */
data class TripCalendarEvent(
    val title: String,
    val location: String,
    val description: String,
    val beginMillis: Long,
    val endMillis: Long
)

/**
 * [day] at [hour]:00 in the app's time zone, moved [addDays] days.
 *
 * @param day any time on the day.
 * @param hour the hour, 0 to 23.
 * @param addDays days to move forward (or back, if negative).
 */
internal fun atHour(day: Date, hour: Int, addDays: Int = 0): Date {
    val cal = appCalendar()
    cal.time = day.toDayOnly()
    cal.add(Calendar.DAY_OF_MONTH, addDays)
    cal.set(Calendar.HOUR_OF_DAY, hour)
    return cal.time
}

/**
 * When the trip starts: [CHECK_IN_HOUR] on the first booked day.
 *
 * @return the check-in time, or null if the reservation has no dates.
 */
fun checkInTime(reservation: Reservation): Date? =
    reservation.dates.minOrNull()?.let { atHour(it, CHECK_IN_HOUR) }

/**
 * When the trip ends: [CHECK_OUT_HOUR] the morning after the last booked night.
 *
 * @return the check-out time, or null if the reservation has no dates.
 */
fun checkOutTime(reservation: Reservation): Date? =
    reservation.dates.maxOrNull()?.let { atHour(it, CHECK_OUT_HOUR, addDays = 1) }

/**
 * Where the trip is in time.
 *
 * @param now the current time.
 * @return null if the reservation isn't booked ("reserved") or has no dates; otherwise
 *   [TripPhase.Upcoming] before check-in, [TripPhase.InProgress] until check-out, then
 *   [TripPhase.Ended].
 */
fun tripPhase(reservation: Reservation, now: Date): TripPhase? {
    if (reservation.status != "reserved") return null
    val checkIn = checkInTime(reservation) ?: return null
    val checkOut = checkOutTime(reservation) ?: return null
    return when {
        !now.before(checkOut) -> TripPhase.Ended
        !now.before(checkIn) -> TripPhase.InProgress
        else -> TripPhase.Upcoming
    }
}

/**
 * True if the Trip Overview should be offered: the reservation is booked ("reserved") and the
 * stay hasn't ended. Cancelled and past stays never show it.
 *
 * @param now the current time.
 */
fun canShowTripOverview(reservation: Reservation, now: Date = Date()): Boolean {
    val phase = tripPhase(reservation, now)
    return phase == TripPhase.Upcoming || phase == TripPhase.InProgress
}

/**
 * Time left from [now] until [target], rounded down to the minute. Zero once [target] has passed.
 */
fun countdown(now: Date, target: Date): Countdown {
    val totalMinutes = maxOf(0L, (target.time - now.time) / 60_000)
    return Countdown(
        days = totalMinutes / (24 * 60),
        hours = (totalMinutes / 60) % 24,
        minutes = totalMinutes % 60
    )
}

/** A countdown as text, e.g. "3 days, 1 hour, 12 minutes". */
fun countdownText(countdown: Countdown): String {
    fun part(amount: Long, unit: String) = "$amount $unit" + if (amount == 1L) "" else "s"
    return listOf(
        part(countdown.days, "day"),
        part(countdown.hours, "hour"),
        part(countdown.minutes, "minute")
    ).joinToString(", ")
}

/**
 * An hour of the day as shown to the user, e.g. 14 becomes "2:00 PM". Written by hand so it
 * reads the same on every phone, whatever its language.
 */
fun hourText(hour: Int): String {
    val shown = if (hour % 12 == 0) 12 else hour % 12
    return "$shown:00 " + if (hour < 12) "AM" else "PM"
}

/**
 * The notifications for a booked trip that are still in the future: the day before check-in (at
 * the check-in hour) and the morning of check-in.
 *
 * @param campName the campsite's name, used in the notification text.
 * @param now the current time; notifications at or before it are left out.
 * @return the notifications, soonest first; empty if the trip isn't booked or both have passed.
 */
fun tripNotifications(reservation: Reservation, campName: String, now: Date): List<TripNotification> {
    if (reservation.status != "reserved") return emptyList()
    val checkIn = checkInTime(reservation) ?: return emptyList()
    val checkInAt = hourText(CHECK_IN_HOUR)
    return listOf(
        TripNotification(
            kind = "day-before",
            title = "Your trip is tomorrow",
            text = "Your stay at $campName starts tomorrow. Check-in opens at $checkInAt.",
            time = atHour(checkIn, CHECK_IN_HOUR, addDays = -1)
        ),
        TripNotification(
            kind = "check-in-day",
            title = "Your trip starts today",
            text = "Check-in at $campName opens at $checkInAt today. Have a great trip!",
            time = atHour(checkIn, MORNING_NOTIFICATION_HOUR)
        )
    ).filter { it.time.after(now) }
}

/**
 * The calendar event for a trip, from check-in to check-out.
 *
 * @return the event, or null if the reservation has no dates.
 */
fun tripCalendarEvent(reservation: Reservation, listing: Listing): TripCalendarEvent? {
    val checkIn = checkInTime(reservation) ?: return null
    val checkOut = checkOutTime(reservation) ?: return null
    return TripCalendarEvent(
        title = "Camping at ${listing.name}",
        location = listing.address.ifBlank { coordinatesText(listing) },
        description = "Your Basecamp reservation at ${listing.name}. " +
            "Check-in ${hourText(CHECK_IN_HOUR)}, check-out ${hourText(CHECK_OUT_HOUR)}.",
        beginMillis = checkIn.time,
        endMillis = checkOut.time
    )
}

/** True if the campsite has a real location; 0, 0 is the default for "not set". */
fun hasCoordinates(listing: Listing): Boolean =
    listing.geoLocation.latitude != 0.0 || listing.geoLocation.longitude != 0.0

/** The campsite's coordinates as text, e.g. "51.1784,-115.5708", or empty if not set. */
private fun coordinatesText(listing: Listing): String =
    if (hasCoordinates(listing)) "${listing.geoLocation.latitude},${listing.geoLocation.longitude}" else ""

/** Encodes text for a link, with spaces as %20. */
private fun encode(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

/**
 * A `geo:` link that opens any maps app at the campsite, using its coordinates, or its address
 * if the coordinates aren't set.
 *
 * @return the link, or null if the campsite has neither.
 */
fun directionsUri(listing: Listing): String? {
    val coords = coordinatesText(listing)
    return when {
        coords.isNotEmpty() -> "geo:$coords?q=$coords(${encode(listing.name)})"
        listing.address.isNotBlank() -> "geo:0,0?q=${encode(listing.address)}"
        else -> null
    }
}

/**
 * A Google Maps directions web link, used when the phone has no maps app.
 *
 * @return the link, or null if the campsite has no coordinates or address.
 */
fun directionsWebUrl(listing: Listing): String? {
    val destination = coordinatesText(listing).ifEmpty { listing.address }
    if (destination.isBlank()) return null
    return "https://www.google.com/maps/dir/?api=1&destination=${encode(destination)}"
}

/**
 * The booked days a weather forecast can cover: from today up to [FORECAST_DAYS_AHEAD] days
 * ahead. Days already past are left out.
 *
 * @param now the current time.
 * @return those days at midnight, in order.
 */
fun forecastDays(reservation: Reservation, now: Date): List<Date> {
    val today = now.toDayOnly()
    val lastForecastDay = atHour(today, 0, addDays = FORECAST_DAYS_AHEAD)
    return reservation.dates
        .map { it.toDayOnly() }
        .distinct()
        .sorted()
        .filter { !it.before(today) && !it.after(lastForecastDay) }
}

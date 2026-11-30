/**
 * This file holds the TripOverviewScreen, the trip companion for a booked stay: a countdown,
 * the weather for the stay, directions, adding the trip to the calendar, and trip notifications.
 *
 * AI use:
 * - Q: How do I make the weather section simple and eye-catching 0 give me ideas?
 *   A: A row of day tiles with an icon, high/low, rain chance and wind, plus one packing tip.
 * - Q: How do I add the trip to the phone's calendar?
 *   A: Open the calendar app with an Intent.ACTION_INSERT event; it needs no permission.
 */
package com.example.campsitereservationapp.ui.entrant.TripOverview

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.components.BackButtonAndHeaderScreenComponent
import com.example.campsitereservationapp.utils.appDateFormat
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.roundToInt

/**
 * The trip companion for one booked reservation.
 *
 * Only shows for a booked ("reserved") stay that hasn't ended. If the reservation is cancelled
 * or the stay ends while the screen is open, or it doesn't exist, the screen closes itself.
 *
 * Outstanding issues:
 * - Weather comes from Open-Meteo, which needs internet; offline it shows "Forecast unavailable".
 *
 * @param reservationId the Firestore document ID of the reservation.
 * @param onBack called when the back button is tapped, or when the trip can't be shown.
 * @param viewModel the screen's ViewModel; can be replaced for testing.
 */
@Composable
fun TripOverviewScreen(
    reservationId: String,
    onBack: () -> Unit,
    viewModel: TripOverviewViewModel = viewModel()
) {
    // ticks so the countdown stays current while the screen is open
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Date()
        }
    }

    val reservation = viewModel.reservation(reservationId)
    val listing = reservation?.let { viewModel.listingFor(it) }

    // cancelled, finished, or missing: leave the screen
    val closed = reservation != null && !canShowTripOverview(reservation, now)
    val missing = reservation == null && viewModel.reservationsLoaded
    if (closed || missing) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    if (reservation == null || listing == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    LaunchedEffect(reservation.id, listing.id) {
        viewModel.loadWeather(reservation, listing)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BackButtonAndHeaderScreenComponent(title = "Trip Overview", subHeader = listing.name, onBack = onBack)
        CountdownCard(reservation, now)
        WeatherSection(viewModel.weather)
        GettingThereSection(reservation, listing)
        NotificationsSection(reservation, listing, now)
    }
}

/**
 * The big card at the top: time left until check-in (or check-out once the trip has started),
 * with the stay's dates and times under it.
 */
@Composable
private fun CountdownCard(reservation: Reservation, now: Date) {
    val checkIn = checkInTime(reservation) ?: return
    val checkOut = checkOutTime(reservation) ?: return
    val inProgress = tripPhase(reservation, now) == TripPhase.InProgress
    val left = countdown(now, if (inProgress) checkOut else checkIn)
    val format = appDateFormat("MMM d")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (inProgress) "You're on your trip! Check-out in" else "Your trip starts in",
                style = MaterialTheme.typography.titleMedium
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                CountdownNumber(left.days, "days")
                CountdownNumber(left.hours, "hours")
                CountdownNumber(left.minutes, "mins")
            }
            Text(
                "${format.format(checkIn)} – ${format.format(checkOut)}  ·  " +
                    "In ${hourText(CHECK_IN_HOUR)}  ·  Out ${hourText(CHECK_OUT_HOUR)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** One number of the countdown with its unit under it. */
@Composable
private fun CountdownNumber(amount: Long, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$amount", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text(unit, style = MaterialTheme.typography.labelMedium)
    }
}

/** The forecast for the booked days as a row of day tiles, or why there isn't one. */
@Composable
private fun WeatherSection(weather: WeatherState) {
    SectionCard(icon = Icons.Filled.WbSunny, title = "Weather for your stay") {
        when (weather) {
            WeatherState.Loading -> CircularProgressIndicator(Modifier.size(24.dp))
            WeatherState.NotYet -> Text(
                "Forecast available closer to your trip (within $FORECAST_DAYS_AHEAD days).",
                style = MaterialTheme.typography.bodyMedium
            )
            WeatherState.Unavailable -> Text("Forecast unavailable.", style = MaterialTheme.typography.bodyMedium)
            is WeatherState.Ready -> {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    weather.days.forEach { DayTile(it) }
                }
                weatherTip(weather.days)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Weather data by Open-Meteo.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** One day of the forecast: the day, an icon, high / low, and the rain chance and wind if known. */
@Composable
private fun DayTile(day: DailyForecast) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(
            Modifier
                .width(92.dp)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(appDateFormat("EEE d").format(day.date), style = MaterialTheme.typography.labelLarge)
            Icon(
                weatherIcon(day.code),
                contentDescription = day.summary,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Text(
                "${day.highC.roundToInt()}° / ${day.lowC.roundToInt()}°",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            day.rainChance?.let { IconText(Icons.Filled.WaterDrop, "$it%") }
            day.windKmh?.let { IconText(Icons.Filled.Air, "${it.roundToInt()} km/h") }
        }
    }
}

/** A tiny icon next to a short value, e.g. a drop and "40%". */
@Composable
private fun IconText(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

/** The icon for a WMO weather code (see [weatherSummary] for the codes). */
private fun weatherIcon(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Filled.WbSunny
    2 -> Icons.Filled.WbCloudy
    in 51..67, in 80..82 -> Icons.Filled.Umbrella
    in 71..77, 85, 86 -> Icons.Filled.AcUnit
    in 95..99 -> Icons.Filled.Thunderstorm
    else -> Icons.Filled.Cloud
}

/** The address with one-tap buttons for directions and for adding the stay to the calendar. */
@Composable
private fun GettingThereSection(reservation: Reservation, listing: Listing) {
    val context = LocalContext.current
    val canNavigate = directionsUri(listing) != null
    val event = tripCalendarEvent(reservation, listing)

    SectionCard(icon = Icons.Filled.Directions, title = "Getting there") {
        Text(listing.address.ifBlank { "No address listed" }, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { openDirections(context, listing) },
                enabled = canNavigate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Directions")
            }
            OutlinedButton(
                onClick = { event?.let { openCalendar(context, it) } },
                enabled = event != null,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Calendar")
            }
        }
    }
}

/**
 * Switch for the trip notifications (the day before and the morning of check-in). Asks for the
 * notification permission first if needed, and re-sets the alarms each time the screen opens,
 * in case the phone restarted.
 */
@Composable
private fun NotificationsSection(reservation: Reservation, listing: Listing, now: Date) {
    val context = LocalContext.current
    val notifications = tripNotifications(reservation, listing.name, now)
    var notificationsOn by remember { mutableStateOf(TripNotificationScheduler.isOn(context, reservation.id)) }
    var permissionDenied by remember { mutableStateOf(false) }

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) {
            TripNotificationScheduler.turnOn(context, reservation, listing.name)
            notificationsOn = true
        }
    }

    // alarms are cleared when the phone restarts, so set them again
    LaunchedEffect(reservation.id) {
        if (notificationsOn) TripNotificationScheduler.turnOn(context, reservation, listing.name)
    }

    fun onToggle(turnOn: Boolean) = when {
        !turnOn -> {
            TripNotificationScheduler.turnOff(context, reservation.id)
            notificationsOn = false
        }
        needsNotificationPermission(context) -> askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else -> {
            TripNotificationScheduler.turnOn(context, reservation, listing.name)
            notificationsOn = true
        }
    }

    SectionCard(
        icon = Icons.Filled.Notifications,
        title = "Trip notifications",
        trailing = if (notifications.isEmpty()) null else {
            { Switch(checked = notificationsOn, onCheckedChange = ::onToggle) }
        }
    ) {
        val next = notifications.firstOrNull()
        if (next == null) {
            Text("There are no more notifications for this trip.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                "Get notified the day before your trip and on the morning of check-in.",
                style = MaterialTheme.typography.bodyMedium
            )
            if (notificationsOn) {
                Text(
                    "Next notification: ${appDateFormat("EEE, MMM d 'at' h:mm a").format(next.time)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (permissionDenied) {
            Text(
                "Notifications are turned off for this app. Turn them on in your phone's Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * A bordered card with an icon and title, used for each section.
 *
 * @param trailing optional control shown at the end of the title row, e.g. a switch.
 */
@Composable
private fun SectionCard(
    icon: ImageVector,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }
            content()
        }
    }
}

/** True on Android 13+ when the user hasn't allowed notifications yet. */
private fun needsNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/** Opens a maps app at the campsite; falls back to Google Maps in the browser if there's none. */
private fun openDirections(context: Context, listing: Listing) {
    val mapsLink = directionsUri(listing) ?: return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsLink)))
    } catch (e: ActivityNotFoundException) {
        val web = directionsWebUrl(listing) ?: return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(web)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No maps app or browser found", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Opens the phone's calendar app with the trip filled in; the user taps Save there. */
private fun openCalendar(context: Context, event: TripCalendarEvent) {
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.beginMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
        .putExtra(CalendarContract.Events.TITLE, event.title)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
        .putExtra(CalendarContract.Events.DESCRIPTION, event.description)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No calendar app found", Toast.LENGTH_SHORT).show()
    }
}

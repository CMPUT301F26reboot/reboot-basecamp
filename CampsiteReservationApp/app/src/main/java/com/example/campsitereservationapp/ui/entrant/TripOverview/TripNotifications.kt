/**
 * This file schedules the Trip Overview's notifications (the day before check-in and
 * the morning of check-in) with Android's AlarmManager, and shows them when they go off.
 *
 * AI use:
 * - Q: How do I send a reminder before the trip even if the app is closed?
 *   A: Set an AlarmManager alarm with a PendingIntent to a BroadcastReceiver, and check the
 *      reservation is still booked before showing it.
 * - Q: Does the notification wording sound right?
 *   A: Reworded to "Your trip is tomorrow" and "Your trip starts today" with the check-in time.
 * - Claude helped write the KDoc comments.
 */
package com.example.campsitereservationapp.ui.entrant.TripOverview

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.ui.entrant.Notifications.LocalNotifier
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import java.util.Date

/**
 * Turns a trip's notifications on and off. Whether they're on is saved on the phone, so the switch
 * on the Trip Overview remembers it.
 *
 * Outstanding issues:
 * - Alarms are cleared when the phone restarts; they come back the next time the user opens
 *   the Trip Overview (WorkManager would avoid this but adds a library).
 * - Alarms are inexact, so Android may show a notification a few minutes late to save battery.
 */
object TripNotificationScheduler {
    private const val PREFS = "trip_notifications"
    private const val KINDS = "day-before,check-in-day"

    /** True if the user turned notifications on for this reservation. */
    fun isOn(context: Context, reservationId: String): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(reservationId, false)

    /**
     * Turns notifications on and sets an alarm for each notification still in the future.
     * Calling it again (e.g. each time the screen opens) just resets the same alarms.
     *
     * @param campName the campsite's name, for the notification text.
     */
    fun turnOn(context: Context, reservation: Reservation, campName: String, now: Date = Date()) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(reservation.id, true).apply()

        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        tripNotifications(reservation, campName, now).forEach { notification ->
            val intent = Intent(context, TripNotificationReceiver::class.java)
                .putExtra(TripNotificationReceiver.RESERVATION_ID, reservation.id)
                .putExtra(TripNotificationReceiver.KIND, notification.kind)
                .putExtra(TripNotificationReceiver.TITLE, notification.title)
                .putExtra(TripNotificationReceiver.TEXT, notification.text)
            alarms.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                notification.time.time,
                pendingIntent(context, reservation.id, notification.kind, intent)
            )
        }
    }

    /** Turns notifications off and removes any alarms set for this reservation. */
    fun turnOff(context: Context, reservationId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(reservationId).apply()

        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        KINDS.split(",").forEach { kind ->
            alarms.cancel(pendingIntent(context, reservationId, kind, Intent(context, TripNotificationReceiver::class.java)))
        }
    }

    /** One alarm slot per reservation and notification kind, so setting it again replaces it. */
    private fun pendingIntent(context: Context, reservationId: String, kind: String, intent: Intent) =
        PendingIntent.getBroadcast(
            context,
            "$reservationId-$kind".hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
}

/**
 * Shows a trip notification when its alarm goes off, but only if the reservation is still booked,
 * so a trip that was cancelled after the notification was set never sends one.
 */
class TripNotificationReceiver : BroadcastReceiver() {

    companion object {
        const val RESERVATION_ID = "reservationId"
        const val KIND = "kind"
        const val TITLE = "title"
        const val TEXT = "text"
    }

    /**
     * Reads the reservation from Firestore and shows the notification if it's still "reserved".
     * Nothing is shown if the read fails.
     */
    override fun onReceive(context: Context, intent: Intent) {
        val reservationId = intent.getStringExtra(RESERVATION_ID) ?: return
        val kind = intent.getStringExtra(KIND).orEmpty()
        val title = intent.getStringExtra(TITLE).orEmpty()
        val text = intent.getStringExtra(TEXT).orEmpty()
        val appContext = context.applicationContext

        // keeps the receiver alive while Firestore answers
        val pending = goAsync()
        Firebase.firestore.collection("Reservations").document(reservationId).get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.getString("status") == "reserved") {
                    LocalNotifier.createChannel(appContext)
                    LocalNotifier.show(appContext, "trip-$reservationId-$kind", title, text)
                }
                pending.finish()
            }
            .addOnFailureListener { pending.finish() }
    }
}

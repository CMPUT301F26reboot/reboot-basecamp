/**
 * This file contains the viewModel for the owner profile screen,
 * loads the user's profile and saves their changes to Firestore.
 */
package com.example.campsitereservationapp.ui.owner.OwnerProfile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Notifications
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.ui.admin.BrowseComponents.startsAfterToday
import com.example.campsitereservationapp.ui.entrant.UserProfile.ProfileField
import com.example.campsitereservationapp.utils.isValidEmail
import com.example.campsitereservationapp.utils.isValidPhoneNumber
import java.util.Date

/**
 * ViewModel of [OwnerProfileScreen]. Loads the owner's profile and gives the screen the ability to
 * change its details and delete the account.
 */
class OwnerProfileViewModel : DatabaseModel() {

    /** The Firestore document ID of the loaded profile. */
    private var profileId = ""

    /** The user's saved name. */
    var name by mutableStateOf("")
        private set

    /** The user's saved email address. */
    var email by mutableStateOf("")
        private set

    /** The user's saved phone number. */
    var phoneNumber by mutableStateOf("")
        private set

    /** The field being edited, or null if there isn't one. */
    var editingField by mutableStateOf<ProfileField?>(null)
        private set

    /** The text typed into [editingField]. */
    var draft by mutableStateOf("")

    /** The message to show under [editingField], or null if it is valid. */
    var fieldError by mutableStateOf<String?>(null)
        private set

    /** True until the profile has loaded. */
    var isLoading by mutableStateOf(true)
        private set

    /** True while a change is being written. */
    var isSaving by mutableStateOf(false)
        private set

    /** True once the profile has been deleted. */
    var isDeleted by mutableStateOf(false)
        private set

    /** Message to show in a snackbar, or null if there's nothing to report. */
    var message by mutableStateOf<String?>(null)
        private set

    /** Clears [message] once the snackbar has shown it. */
    fun clearMessage() {
        message = null
    }

    /**
     * Loads the profile with the document ID [id].
     *
     * @param id the Firestore document ID of the profile, which is the device ID.
     */
    fun load(id: String) {
        profileId = id
        profilesRef.document(id).get()
            .addOnSuccessListener { document ->
                document.toObject(Profile::class.java)?.let { profile ->
                    name = profile.name
                    email = profile.email
                    phoneNumber = profile.phoneNumber
                }
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
                message = "Couldn't load your profile. Please try again."
            }
    }

    /**
     * Returns the saved value of [field].
     *
     * @param field the field to look up.
     */
    fun valueOf(field: ProfileField): String = when (field) {
        ProfileField.NAME -> name
        ProfileField.EMAIL -> email
        ProfileField.PHONE_NUMBER -> phoneNumber
    }

    /**
     * Starts editing [field], beginning with its saved value.
     *
     * @param field the field to edit.
     */
    fun startEditing(field: ProfileField) {
        editingField = field
        draft = valueOf(field)
        fieldError = null
    }

    /**
     * Validates [draft] and, if it is valid, saves it to [editingField]. A new name is also saved
     * on all of the owner's campsites, in the same batch.
     */
    fun saveEdit() {
        val field = editingField ?: return
        if (isSaving) return
        val value = draft.trim()

        fieldError = errorFor(field, value)
        if (fieldError != null) return

        if (value == valueOf(field)) {
            editingField = null
            return
        }

        isSaving = true
        val batch = db.batch()
        batch.update(profilesRef.document(profileId), field.key, value)

        // Campsites keep their own copy of the owner's name, so change those too
        if (field == ProfileField.NAME) {
            _listings
                .filter { it.ownerID == profileId }
                .forEach { listing ->
                    batch.update(listingsRef.document(listing.id), "ownerName", value)
                }
        }

        batch.commit()
            .addOnSuccessListener {
                isSaving = false
                setValue(field, value)
                editingField = null
                message = "Changes saved"
            }
            .addOnFailureListener {
                isSaving = false
                message = "Couldn't save your changes. Please try again."
            }
    }

    /** Deletes the loaded owner's account. */
    fun deleteProfile() {
        if (isSaving) return
        isSaving = true
        deleteOwner(
            profileId,
            onSuccess = {
                isSaving = false
                isDeleted = true
            },
            onFailure = {
                isSaving = false
                message = "Couldn't delete your account. Please try again."
            }
        )
    }

    /**
     * deleteOwner
     *
     * Deletes owner profile of [ownerId] by deleting it from firebase. All campsites belonging to the owner are deleted.
     * Lotteries that hold just this owners campsites are deleted. Shared lotteries that hold these campsites have them
     * removed, including from the pending campsites. A shared lottery this owner created is handed to the owner of one of
     * its remaining campsites.
     *
     * @param ownerId the identifying document/device id of the owner.
     * @param onSuccess event call after the profile is cancelled
     * @param onFailure event call after the profile fails to be cancelled
     */
    fun deleteOwner(ownerId: String, onSuccess: () -> Unit, onFailure: () -> Unit) {
        val batch = db.batch()

        // the owners campsites
        val ownerCampsiteIds = _listings
            .filter { it.ownerID == ownerId }
            .map { it.id }

        // lotteries that include the owner's campsites, or were created by this owner
        for (lottery in _lotteries) {
            val hasCampsite = lottery.campsiteIDs.any { it in ownerCampsiteIds }
            val hasPending = lottery.pendingCampsiteIDs.any { it in ownerCampsiteIds }
            val createdByOwner = lottery.ownerID == ownerId
            if (!hasCampsite && !hasPending && !createdByOwner) continue

            val lotteryDoc = lotteriesRef.document(lottery.id)
            val remaining = lottery.campsiteIDs.filter { it !in ownerCampsiteIds }

            if (remaining.isEmpty() && (hasCampsite || createdByOwner)) {
                // nothing left in it, so delete it and notify the waitlist if it wasn't drawn
                batch.delete(lotteryDoc)
                if (!lottery.drawn && lottery.waitlist.isNotEmpty()) {
                    batch.set(
                        notificationsRef.document(),
                        Notifications(
                            recipientIds = lottery.waitlist,
                            type = "lostLottery",
                            subject = "Lottery deleted",
                            message = "${lottery.title} was deleted because the campsite is no longer available."
                        )
                    )
                }
                continue
            }

            // shared lottery, take this owner's campsites out
            if (hasCampsite) {
                batch.update(lotteryDoc, "campsiteIDs", remaining)
            }

            // take them out of the pending campsites too
            if (hasPending) {
                batch.update(
                    lotteryDoc,
                    "pendingCampsiteIDs",
                    lottery.pendingCampsiteIDs.filter { it !in ownerCampsiteIds }
                )
            }

            // hand the lottery to the owner of a remaining campsite so someone can still manage it
            if (createdByOwner) {
                val newOwnerId = _listings.firstOrNull { it.id in remaining }?.ownerID
                if (newOwnerId != null) {
                    batch.update(lotteryDoc, "ownerID", newOwnerId)
                }
            }
        }

        // delete the campsites
        for (campsiteId in ownerCampsiteIds) {
            batch.delete(listingsRef.document(campsiteId))
        }

        batch.delete(profilesRef.document(ownerId))

        // cancel future reservations at the deleted campsites and let the guests know

        // AI USE:
        // Claude Opus 5.5, 11/28/2026
        // Q. "This is my deleteOwner method so far which deletes the owners profile and everything tied to it. Right now it deletes
        // the campsites, the lotteries, and finally the profile. However, I am not sure the best way to delete all reservations. I have attached
        // ReservationCleanup.kt from the admin side to give an idea how it is supposed to work. Additionally, if you see anything that might break
        // please let me know."
        val now = Date()
        for (reservation in _reservations) {
            if (reservation.campsiteID !in ownerCampsiteIds || !startsAfterToday(reservation, now)) continue

            batch.update(reservationsRef.document(reservation.id), "status", "cancelled")
            batch.set(
                notificationsRef.document(),
                Notifications(
                    recipientIds = listOf(reservation.entrantID),
                    type = "reserveCancel",
                    subject = "Reservation Cancelled",
                    message = "Your reservation ${reservation.campName} was cancelled because the campsite " +
                            "is no longer available. Please click this notification to view the cancelled " +
                            "reservation or download the CSV",
                    reservationId = reservation.id
                )
            )
        }

        batch.commit()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure() }
    }

    /** Stores [value] as the saved value of [field]. */
    private fun setValue(field: ProfileField, value: String) {
        when (field) {
            ProfileField.NAME -> name = value
            ProfileField.EMAIL -> email = value
            ProfileField.PHONE_NUMBER -> phoneNumber = value
        }
    }

    /** Returns the message to show if [value] isn't valid for [field], or null if it is. */
    private fun errorFor(field: ProfileField, value: String): String? = when (field) {
        ProfileField.NAME -> if (value.isBlank()) "Enter your name" else null
        ProfileField.EMAIL -> if (isValidEmail(value)) null else "Enter a valid email address"
        ProfileField.PHONE_NUMBER ->
            if (isValidPhoneNumber(value)) null else "Enter a valid phone number"
    }
}
 
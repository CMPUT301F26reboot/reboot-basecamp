/**
 * This file contains the ViewModel for the Owner Campsite Registration screen, used to register a
 * new campsite or edit an existing one
 * AI use:
 * - Q: How do I keep Publish disabled until the form is valid?
 *   A: A computed canPublish (name and address filled, not already publishing) bound to enabled.
 * - Q: Firebase Storage or keep photos in the document?
 *   A: Storage is standard. Base64 in the document works only if images are compressed and few,
 *      because of the 1 MiB document limit.
 * - Q: Should screens connect to Firebase directly, or use getters and setters? I was worried my
 *      changes might crash Firebase (it hasn't happened).
 *   A: Go through the ViewModel. Screens read its state (getters) and call its functions, and only
 *      the ViewModel/DatabaseModel touches Firestore. Keep default values on every model field so
 *      Firestore can rebuild the objects.
 * - AI code assist in Android Studio was used while coding, mainly tab autocomplete.
 */
package com.example.campsitereservationapp.ui.owner.CampsiteRegister

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.utils.encodePhotoToBase64
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds the campsite form (photos, name, address, guests, description, rules, tags and map
 * location), fills it from an existing listing when editing, and publishes it as a new Listing or
 * saves the changes to the existing one.
 */
class OwnerCampsiteRegistrationViewModel : DatabaseModel() {

    /** The ID of the listing being edited, or null when registering a new campsite. */
    var editingListingId by mutableStateOf<String?>(null)
        private set

    /** True when editing an existing listing rather than registering a new one. */
    val isEditing: Boolean
        get() = editingListingId != null

    /** True while the listing being edited is loading from Firestore. */
    var isLoading by mutableStateOf(false)
        private set

    /** Photos already saved on the listing being edited (Base64 text). */
    var existingPhotos by mutableStateOf<List<String>>(emptyList())
        private set

    /** Locally picked photo URIs, in upload order. The first is the cover photo. */
    var photos by mutableStateOf<List<Uri>>(emptyList())
        private set

    /** The campsite's name. */
    var siteName by mutableStateOf("")

    /** The campsite's address. */
    var location by mutableStateOf("")

    /** The most guests allowed, at least [MIN_OCCUPANCY]. */
    var maxOccupancy by mutableStateOf(MIN_OCCUPANCY)
        private set

    /** The campsite's description. */
    var overview by mutableStateOf("")

    /** The campsite's rules. */
    var rules by mutableStateOf("")

    /** True if entrants must accept the rules before booking. */
    var rulesAcceptanceRequired by mutableStateOf(true)

    /** The campsite's tags, e.g. "Lakeside". */
    var tags by mutableStateOf<List<String>>(emptyList())
        private set

    /** The campsite's map location; 0, 0 means not set. */
    var geoLocation by mutableStateOf(Listing().geoLocation)
        private set

    /** Updates [geoLocation] from a point picked on the map (search or dropped pin). */
    fun setLocation(latitude: Double, longitude: Double) {
        geoLocation = GeoPoint(latitude, longitude)
    }

    /** True while photos are uploading and the listing document is being written. */
    var isPublishing by mutableStateOf(false)
        private set

    /** True once the listing document has been written successfully. */
    var isPublished by mutableStateOf(false)
        private set

    /** Message to show in a snackbar, or null if there's nothing to report. */
    var errorMessage by mutableStateOf<String?>(null)
        private set

    /** True once [siteName] and [location] are filled in and nothing is already in flight. */
    val canPublish: Boolean
        get() = siteName.isNotBlank() && location.isNotBlank() && !isPublishing && !isLoading

    /**
     * Switches the form to editing [listingId] and fills it from Firestore.
     *
     * @param listingId the listing to edit.
     */
    fun loadListing(listingId: String) {
        if (editingListingId == listingId) return
        editingListingId = listingId
        isLoading = true

        listingsRef.document(listingId).get()
            .addOnSuccessListener { document ->
                val listing = document.toObject(Listing::class.java)
                if (listing != null) fillFrom(listing) else errorMessage = "Couldn't find this campsite."
                isLoading = false
            }
            .addOnFailureListener {
                isLoading = false
                errorMessage = "Couldn't load this campsite. Please try again."
            }
    }

    /** Copies [listing]'s details into the form. */
    private fun fillFrom(listing: Listing) {
        siteName = listing.name
        location = listing.address
        maxOccupancy = listing.maxOccupancy.coerceAtLeast(MIN_OCCUPANCY)
        overview = listing.description
        rules = listing.rules
        rulesAcceptanceRequired = listing.rulesAcceptanceRequired
        tags = listing.tags
        existingPhotos = listing.photoUrls
        photos = emptyList()
        geoLocation = listing.geoLocation
    }

    /** Adds [uris] to [photos], de-duplicated and capped at [MAX_PHOTOS]. */
    fun addPhotos(uris: List<Uri>) {
        photos = (photos + uris).distinct().take(MAX_PHOTOS - existingPhotos.size)
    }

    /** Removes a newly picked photo. */
    fun removePhoto(uri: Uri) {
        photos = photos - uri
    }

    /** Removes a photo already saved on the listing being edited. */
    fun removeExistingPhoto(photo: String) {
        existingPhotos = existingPhotos - photo
    }

    /** Adds one to the max guests. */
    fun incrementOccupancy() {
        maxOccupancy += 1
    }

    /** Takes one off the max guests, but not below [MIN_OCCUPANCY]. */
    fun decrementOccupancy() {
        if (maxOccupancy > MIN_OCCUPANCY) maxOccupancy -= 1
    }

    /** Adds a tag, trimmed; blank tags and repeats are ignored. */
    fun addTag(tag: String) {
        val trimmed = tag.trim()
        if (trimmed.isNotEmpty() && trimmed !in tags) tags = tags + trimmed
    }

    /** Removes a tag. */
    fun removeTag(tag: String) {
        tags = tags - tag
    }

    /** Clears [errorMessage] once the screen has shown it. */
    fun clearError() {
        errorMessage = null
    }

    /**
     * Turns the new photos into Base64 text, then saves the form: as a new Listing, or as changes
     * to the listing being edited. Does nothing unless [canPublish].
     *
     * @param ownerId the owner's profile ID, saved on a new listing.
     * @param context used to read the picked photos.
     */
    fun publish(ownerId: String, context: Context) {
        if (!canPublish) return
        isPublishing = true
        errorMessage = null

        viewModelScope.launch {
            val encodedPhotos = withContext(Dispatchers.IO) {
                photos.mapNotNull { uri -> encodePhotoToBase64(context, uri) }
            }

            if (encodedPhotos.size != photos.size) {
                isPublishing = false
                errorMessage = "Couldn't read one of the photos. Please try again."
                return@launch
            }

            val allPhotos = existingPhotos + encodedPhotos
            val listingId = editingListingId
            if (listingId == null) saveListing(ownerId, allPhotos) else updateListing(listingId, allPhotos, ownerId)
        }
    }

    /**
     * The owner's name from their profile, shown as "Owner" on the entrant's campsite screens.
     *
     * @param ownerId the owner's profile ID.
     * @return the name, or "" if the profile hasn't loaded or doesn't exist.
     */
    private fun ownerNameFor(ownerId: String): String =
        _profiles.firstOrNull { it.id == ownerId || it.deviceId == ownerId }?.name.orEmpty()

    /** Adds the form to Firestore as a new Listing. */
    private fun saveListing(ownerId: String, encodedPhotos: List<String>) {
        val listing = Listing(
            name = siteName.trim(),
            address = location.trim(),
            maxOccupancy = maxOccupancy,
            description = overview.trim(),
            ownerID = ownerId,
            ownerName = ownerNameFor(ownerId),
            tags = tags,
            photoUrls = encodedPhotos,
            geoLocation = geoLocation,
            rules = rules.trim(),
            rulesAcceptanceRequired = rulesAcceptanceRequired
        )

        listingsRef.add(listing)
            .addOnSuccessListener {
                isPublishing = false
                isPublished = true
            }
            .addOnFailureListener {
                isPublishing = false
                errorMessage = "Couldn't publish the listing. Please try again."
            }
    }

    /** Saves the form's fields to the existing listing, keeping its owner, rating and reviews. */
    private fun updateListing(listingId: String, photoUrls: List<String>, ownerId: String) {
        val changes = mutableMapOf<String, Any>(
            "name" to siteName.trim(),
            "address" to location.trim(),
            "maxOccupancy" to maxOccupancy,
            "description" to overview.trim(),
            "tags" to tags,
            "photoUrls" to photoUrls,
            "geoLocation" to geoLocation,
            "rules" to rules.trim(),
            "rulesAcceptanceRequired" to rulesAcceptanceRequired
        )
        // fills in the name on campsites saved before it was stored; skipped if the profile isn't loaded
        val ownerName = ownerNameFor(ownerId)
        if (ownerName.isNotBlank()) changes["ownerName"] = ownerName

        listingsRef.document(listingId).update(changes)
            .addOnSuccessListener {
                isPublishing = false
                isPublished = true
            }
            .addOnFailureListener {
                isPublishing = false
                errorMessage = "Couldn't save your changes. Please try again."
            }
    }

    private companion object {
        const val MAX_PHOTOS = 4
        const val MIN_OCCUPANCY = 1
    }
}

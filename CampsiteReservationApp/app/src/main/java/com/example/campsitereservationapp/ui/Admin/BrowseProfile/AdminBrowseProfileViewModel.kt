/**
 * This file contains the AdminBrowseProfileViewModel, which lets an admin search profiles, show
 * only campsite owners, and delete a profile or its picture.
 */
package com.example.campsitereservationapp.ui.Admin.BrowseProfile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.ui.Admin.BrowseCampsites.AdminBrowseCampsiteViewModel
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.notFinished
import com.google.firebase.firestore.FieldValue
import java.util.Date

/**
 * ViewModel for Browsing Profiles, basically a copy of AdminBrowseCampsiteViewModel
 * UserCampsiteSearchViewModel as for how search is done
 *
 * Deleting a campsite owner also deletes their campsites, so policy violators are fully
 * removed (US 03.07.01).
 *
 * @param campsiteModel used to delete a removed owner's campsites the same way an admin
 *   deleting a campsite does; can be replaced for testing.
 */
class AdminBrowseProfileViewModel(
    val campsiteModel: AdminBrowseCampsiteViewModel = AdminBrowseCampsiteViewModel()
): DatabaseModel() {

    //access viewmodel modified variables
    val _searchResults = mutableStateListOf<Profile>()

    /** The last search, so the list can be refreshed with it when profiles load or change. */
    private var lastKeyword = ""

    /** How many profiles are loaded; the screen re-runs the search when this changes. */
    val profileCount: Int
        get() = _profiles.size

    /** True when only campsite owner profiles are shown (the Owners tab). */
    var ownersOnly by mutableStateOf(false)
        private set

    /** True when only entrant profiles are shown (the Entrants tab). */
    var entrantsOnly by mutableStateOf(false)
        private set

    /** Runs the last search again, e.g. once profiles have loaded from Firestore. */
    fun refreshSearch() {
        profileSearch(lastKeyword)
    }

    /**
     * Switches between showing every profile and only campsite owners.
     *
     * @param enabled true to show only owners, false to show everyone.
     */
    fun showOwnersOnly(enabled: Boolean) {
        ownersOnly = enabled
        entrantsOnly = false // only one tab can be on at a time
        refreshSearch()
    }

    /**
     * Switches between showing every profile and only entrants.
     *
     * @param enabled true to show only entrants, false to show everyone.
     */
    fun showEntrantsOnly(enabled: Boolean) {
        entrantsOnly = enabled
        ownersOnly = false // only one tab can be on at a time
        refreshSearch()
    }

    /**
     * Searches for profiles based on name. While [ownersOnly] or [entrantsOnly] is on, only campsite
     * owners or only entrants are shown.
     *
     * @param [keyword] string typed into search bar which is used to do a prefix query on the names of each profile
     */
    fun profileSearch(keyword:String){
        lastKeyword = keyword
        _searchResults.clear()
        for (profile in _profiles){
            // roleLabel matches the badge, so old profiles with no role count as entrants and admins are in neither tab
            if(meetsKeywordRequirements(keyword, profile) && (!ownersOnly || roleLabel(profile.role) == Profile.ROLE_OWNER)
                && (!entrantsOnly || roleLabel(profile.role) == Profile.ROLE_ENTRANT))
            {
                _searchResults.add(profile)
            }
        }
    }

    /**
     * Deletes profile, then takes them off waitlists, cancels their unfinished reservations, and
     * deletes any campsites they own. Does nothing for admin profiles.
     * @param profile what Profile is being deleted
     * @param onSuccess action if deletion successful
     * @param onFailure action if deletion not successful
     */
    fun profileDelete(
        profile: Profile,
        onSuccess: () -> Unit,
        onFailure: () -> Unit
    ) {
        // admins can't be deleted (the button is hidden too)
        if (profile.id.isBlank() || !canDeleteProfile(profile)) return

        profilesRef.document(profile.id).delete()
            .addOnSuccessListener {
                _searchResults.remove(profile)
                removeFromWaitlists(profile.id)
                cancelReservations(profile.id)
                removeListings(profile.id)
                onSuccess()
            }
            .addOnFailureListener {
                onFailure()
            }
    }

    /**
     * Cancels every reservation of a deleted profile that hasn't finished, upcoming or happening
     * now, as if the account never existed. Finished stays are left as the owner's history.
     * No notification is sent, since the profile no longer exists.
     *
     * @param profileId the deleted profile.
     * @param now the current time.
     */
    internal fun cancelReservations(profileId: String, now: Date = Date()) {
        _reservations
            .filter { it.entrantID == profileId && notFinished(it, now) }
            .forEach { reservation ->
                reservationsRef.document(reservation.id).update("status", "cancelled")
            }
    }

    /**
     * Takes a deleted profile off every lottery waitlist, like a user deleting their own profile
     * does, so they can't be drawn as a winner.
     *
     * @param profileId the deleted profile.
     */
    private fun removeFromWaitlists(profileId: String) {
        _lotteries.filter { profileId in it.waitlist }.forEach { lottery ->
            lotteriesRef.document(lottery.id).update("waitlist", FieldValue.arrayRemove(profileId))
        }
    }

    /**
     * Deletes every campsite the deleted profile owns, so a removed owner's campsites no longer
     * show to entrants (US 03.07.01).
     *
     * @param profileId the deleted profile.
     */
    private fun removeListings(profileId: String) {
        // uses the campsite delete so their lotteries and upcoming reservations get cleaned up too
        _listings.filter { it.ownerID == profileId }.forEach { listing ->
            campsiteModel.campsiteDelete(listing, onSuccess = {}, onFailure = {})
        }
    }

    /**
     * Deletes Profile Picture
     * @param profile what profile pfp belongs to
     * @param onSuccess action if deletion successful
     * @param onFailure action if deletion not successful
     */
    fun profilePictureDelete(
        profile: Profile,
        onSuccess: () -> Unit,
        onFailure: () -> Unit
    ) {
        if (profile.id.isBlank() || profile.profilePicture.isBlank()) return

        profilesRef.document(profile.id)
            .update("profilePicture", "")
            .addOnSuccessListener {
                // The search results keep their own copy of the profile, so clear the picture
                // there too and replace the item, so the card stops showing the old photo.
                profile.profilePicture = ""
                val position = _searchResults.indexOfFirst { it.id == profile.id }
                if (position >= 0) {
                    _searchResults.removeAt(position)
                    _searchResults.add(position, profile)
                }
                onSuccess()
            }
            .addOnFailureListener {
                onFailure()
            }
    }


    /**
     * Copied from UserCampsiteSearchViewModel
     * Shows if a listing meets the keyword requirements
     *
     * Compares the keyword with the listing name using compareTo
     */
    internal fun meetsKeywordRequirements(keyword: String, profile: Profile): Boolean{
        return keyword.isEmpty() || (keyword.compareTo(profile.name, ignoreCase = true) <= 0                 //keyword is a prefix or comes before
                && profile.name.compareTo(keyword + '\uffff', ignoreCase = true) < 0) //keyword + large character is larger
    }



}
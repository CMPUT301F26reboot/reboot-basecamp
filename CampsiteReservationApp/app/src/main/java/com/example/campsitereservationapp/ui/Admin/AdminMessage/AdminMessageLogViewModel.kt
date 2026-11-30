/**
 * Provides all backend functionality for the AdminMessageLogScreen
 */

package com.example.campsitereservationapp.ui.Admin.AdminMessage

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel

/**
 * ViewModel for the admin message log. Shows every message between owners and entrants,
 * newest first.
 */
class AdminMessageLogViewModel: DatabaseModel() {

    /**
     * Every message, newest first. Read straight from the live Messages copy, so the list
     * fills in once Firestore loads and updates when a message is sent, with no refresh needed.
     */
    val messages: List<Message>
        get() = _messages.sortedByDescending { it.timestamp }

    /**
     * Gets the name of a profile based on a profile id
     *
     * @param [profileID] document id of the profile you want to get the name of
     * @return the profile's name, or empty text if there is no such profile
     */
    fun getName(profileID: String): String{
        for(profile in _profiles){
            if(profile.id == profileID){
                return profile.name
            }
        }
        return ""
    }

    /**
     * A person's name labelled with their role in the chat, e.g. "Test (Owner)".
     * See [chatRoleOf] for how the role is decided.
     *
     * @param [profileID] the person to label
     * @param [otherID] the other person in the message
     */
    fun label(profileID: String, otherID: String): String =
        nameWithRole(getName(profileID), chatRoleOf(profileID, otherID, _chats))
}
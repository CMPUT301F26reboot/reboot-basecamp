/**
 * This file works out whether a person in a chat is the owner or the entrant, so the admin
 * message log and conversation screens can label names, e.g. "Jeel (Owner)".
 */
package com.example.campsitereservationapp.ui.Admin.AdminMessage

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Chat

/**
 * The role [profileID] has in their chat with [otherID], read from the Chat document's
 * `ownerID` and `entrantID`. The profile's role field isn't used.
 *
 * @param profileID the person to label.
 * @param otherID the other person in the chat.
 * @param chats every loaded chat.
 * @return "Owner" if [profileID] is the chat's ownerID, "Entrant" if they are its entrantID,
 *   or empty text if the two have no chat.
 */
internal fun chatRoleOf(profileID: String, otherID: String, chats: List<Chat>): String {
    if (profileID.isBlank()) return ""

    val chat = chats.firstOrNull {
        (it.ownerID == profileID && it.entrantID == otherID) ||
            (it.ownerID == otherID && it.entrantID == profileID)
    } ?: return ""

    return if (chat.ownerID == profileID) "Owner" else "Entrant"
}

/**
 * A name with its role in brackets, e.g. "Jeel (Owner)".
 *
 * @param name the profile name; blank shows as "Unknown user".
 * @param role from [chatRoleOf]; blank shows the name alone.
 */
internal fun nameWithRole(name: String, role: String): String {
    val shown = name.ifBlank { "Unknown user" }
    return if (role.isBlank()) shown else "$shown ($role)"
}

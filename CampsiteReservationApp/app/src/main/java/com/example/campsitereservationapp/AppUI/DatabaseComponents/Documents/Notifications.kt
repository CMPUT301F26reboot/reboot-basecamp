/**
 * This file holds the notifications data class, it holds all information for a notification
 */
package com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents

import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile.Companion.ROLE_ADMIN
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile.Companion.ROLE_ENTRANT
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile.Companion.ROLE_OWNER
import com.google.firebase.firestore.DocumentId
import java.util.Date

/**
 * all notifications stored in the Notifications collection. The document ID is the notification id
 *
 * @property senderId the id of the sender ("" for no sender aka system)
 * @property recipientIds List if IDs of the recipient(s)
 * @property type indicates the type of notification sent. wonLottery, lostLottery, reserveConfirm, reserveCancel,  or ownerNotif.
 * @property subject the title of the notification to the recipient
 * @property message the message of the notification to the recipient
 * @property lotteryId id of the lottery that may or may not ("") be associated with the notif
 * @property reservationId id of the reservation that may or may not ("") be associated with the notif
 * @property timestamp Time and Date the notification was sent
 * @property viewedBy list of Ids of individuals who have viewed the notification.
 */
class Notifications(
    var senderId: String = "",
    var recipientIds: List<String> = emptyList(),
    var type: String = "",
    var subject: String = "",
    var message: String = "",
    var lotteryId: String = "",
    var reservationId: String = "",
    var timestamp: Date = Date(),
    var viewedBy: List<String> = emptyList()
) {
    @DocumentId
    var id = ""
}
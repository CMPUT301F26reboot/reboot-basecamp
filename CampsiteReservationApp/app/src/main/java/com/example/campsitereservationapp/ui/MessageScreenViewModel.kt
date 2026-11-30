/**
 * This file contains the View Model functionality for the MessagesScreen
 */
package com.example.campsitereservationapp.ui

import androidx.compose.runtime.mutableStateListOf
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Chat
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.example.campsitereservationapp.ui.admin.AdminMessage.chatRoleOf
import com.example.campsitereservationapp.ui.admin.AdminMessage.nameWithRole
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration

/**
 * View Model for the message screen
 *
 * Finds the appropriate chat or creates one if one does not exist
 * Holds a list of messages is [messages]
 * Provides ability to send a message and find name of a chatter
 * Automatically updates [messages] when a message is sent
 */
class MessageScreenViewModel: DatabaseModel() {

    var myChat = chatsRef.document()
    var messages = mutableStateListOf<Message>()

    private var listener: ListenerRegistration? = null


    /**
     * sets up the viewmodel
     *
     * Finds if you are the owner or the other is
     * Sets myChat to the document reference of the chat between the owner and entrant if it exists,
     * otherwise create a new reference and add it to the database
     * Loads the messages in the chat into [messages]
     * Adds a listener on myChat to update [messages]
     */
    fun start(yourID: String, otherID: String){
        var ownerID = otherID
        var entrantID = yourID
        profilesRef                                     //checks if you are the owner or not
            .document(yourID)
            .get()
            .addOnSuccessListener { snapshot ->
                val profile = snapshot.toObject(Profile::class.java)
                if(profile != null && profile.role == Profile.ROLE_OWNER){
                    ownerID = yourID
                    entrantID = otherID
                }

                configureChat(ownerID, entrantID)       //gets the right chat or makes a new one
            }
    }

    /**
     * Opens an existing chat to read only, for the admin message log.
     *
     * The admin doesn't know which of the two users is the owner, and the role on a profile
     * can be missing or "Admin", so the chat is looked up both ways round. Unlike [start], no
     * chat is ever created, so an admin viewing a conversation never writes to Firestore.
     * If no chat is found, [messages] stays empty.
     *
     * @param [firstID] one user in the chat, e.g. the sender of the message the admin opened
     * @param [secondID] the other user in the chat
     */
    fun viewChat(firstID: String, secondID: String){
        findChat(ownerID = firstID, entrantID = secondID) {
            findChat(ownerID = secondID, entrantID = firstID) {}
        }
    }

    /**
     * Removes the listener for myChat
     *
     * Keeping unnecessary listeners lowers performance so we must remove them
     * when the composable is disposed of
     */
    fun end(){
        listener?.remove()
    }

    /**
     * Looks up the chat between [ownerID] and [entrantID]; if found, shows its messages.
     *
     * @param [onNotFound] called if there is no such chat
     */
    private fun findChat(ownerID: String, entrantID: String, onNotFound: () -> Unit){
        chatsRef
            .whereEqualTo("ownerID", ownerID)
            .whereEqualTo("entrantID", entrantID)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val found = querySnapshot.documents.firstOrNull()?.reference
                if(found != null){
                    myChat = found
                    addChatListener()
                }else{
                    onNotFound()
                }
            }
    }

    /**
     * Sends a message
     *
     * Creates a message and saves it to the Messages collection,
     * then adds the id of that message to the messageIDList of the chat
     * triggering a recomposition
     *
     * @param [senderID] is the document id for the sender's profile document
     * @param [receiverID] is the document id for the receiver's profile document
     * @param [text] is the text of the message
     */
    fun sendMessage(senderID: String, receiverID: String, text: String){
        var myMessage = messagesRef.document()
        val newMessage = Message(text, senderID, receiverID, Timestamp.now())
        myMessage.set(newMessage)
        myChat.update("messageIDList", FieldValue.arrayUnion(myMessage.id))
    }

    /**
     * Gets the name of a profile based on a profile id
     *
     * @param [profileID] document id of the profile you want to get the name of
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
     * A person's name labelled with their role in this chat, e.g. "Jeel (Owner)", for the
     * admin's read-only view. See [chatRoleOf] for how the role is decided.
     *
     * @param [profileID] the person to label
     * @param [otherID] the other person in the chat
     */
    fun label(profileID: String, otherID: String): String =
        nameWithRole(getName(profileID), chatRoleOf(profileID, otherID, _chats))

    private fun configureChat(ownerID: String, entrantID: String){
        chatsRef
            .whereEqualTo("ownerID", ownerID)
            .whereEqualTo("entrantID", entrantID)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val temp = querySnapshot.documents.firstOrNull()?.reference
                if(temp != null){
                    myChat = temp
                }else{
                    var tempChat = Chat(ownerID = ownerID, entrantID = entrantID)
                    tempChat.id = myChat.id
                    myChat.set(tempChat)
                }

                addChatListener()           //adds a listener for changes in the chat

            }
    }

    private fun getMessage(messageID: String): Message{
        for(message in _messages){
            if(message.id == messageID){
                return message
            }
        }
        return Message()
    }


    private fun addChatListener(){
        listener = myChat.addSnapshotListener { snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            messages.clear()
            var tempChat = snapshot?.toObject(Chat::class.java)
            if(tempChat != null){
                for(messageID in tempChat.messageIDList){
                    val message = getMessage(messageID)
                    if(message.id.isNotEmpty()){
                        messages.add(message)
                    }
                }
                messages.sortBy { it.timestamp }
            }
        }
    }

}
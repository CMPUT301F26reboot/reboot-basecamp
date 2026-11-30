/**
 * This file is the main database class. It interacts with firebase and almost all ViewModels inherit it
 */
package com.example.campsitereservationapp.AppUI.DatabaseComponents.Models

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Chat
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Notifications
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Lottery
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Message
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Reservation
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlin.jvm.java


/**
 * Main database, hold all data classes, classes that interact with firebase inherit this class
 *
 */
open class DatabaseModel :ViewModel() {
    protected var db = Firebase.firestore

    //Every collection
    protected var listingsRef = db.collection("Listings")
    protected var lotteriesRef = db.collection("Lotteries")
    protected var profilesRef = db.collection("Profiles")
    protected var reservationsRef = db.collection("Reservations")
    protected var notificationsRef = db.collection("Notifications")
    protected var chatsRef = db.collection("Chats")
    protected var adminsRef = db.collection("Admins")
    protected var messagesRef = db.collection("Messages")

    protected var reviewsRef = db.collection("Reviews")

    //Every local copy of each collection
    protected var _listings = mutableStateListOf<Listing>()
    protected var _lotteries = mutableStateListOf<Lottery>()
    protected var _profiles = mutableStateListOf<Profile>()
    protected var _reservations = mutableStateListOf<Reservation>()
    protected var _notifications = mutableStateListOf<Notifications>()
    protected var _chats = mutableStateListOf<Chat>()
    protected var _messages = mutableStateListOf<Message>()
    protected var _reviews = mutableStateListOf<Review>()




    open val reservations: List<Reservation> get() = _reservations

    //Adding a listener to each collection to update local copies
    init{
        listingsRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _listings.clear()
            snapshot?.documents?.forEach{document ->
                val listing = document.toObject(Listing::class.java)
                if(listing != null){
                    _listings.add(listing)
                }
            }
        }

        lotteriesRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _lotteries.clear()
            snapshot?.documents?.forEach{document ->
                val lottery = document.toObject(Lottery::class.java)
                if(lottery != null){
                    _lotteries.add(lottery)
                }
            }
        }

        profilesRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _profiles.clear()
            snapshot?.documents?.forEach{document ->
                val profile = document.toObject(Profile::class.java)
                if(profile != null){
                    _profiles.add(profile)
                }
            }
        }

        reservationsRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _reservations.clear()
            snapshot?.documents?.forEach{document ->
                val reservation = document.toObject(Reservation::class.java)
                if(reservation != null){
                    _reservations.add(reservation)
                }
            }
        }

        notificationsRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _notifications.clear()
            snapshot?.documents?.forEach{document ->
                val notification = document.toObject(Notifications::class.java)
                if(notification != null){
                    _notifications.add(notification)
                }
            }
        }

        chatsRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _chats.clear()
            snapshot?.documents?.forEach{document ->
                val chat = document.toObject(Chat::class.java)
                if(chat != null){
                    _chats.add(chat)
                }
            }
        }

        messagesRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _messages.clear()
            snapshot?.documents?.forEach{document ->
                val message = document.toObject(Message::class.java)
                if(message != null){
                    _messages.add(message)
                }
            }
        }
        reviewsRef.addSnapshotListener{ snapshot, error ->
            if(error != null){
                return@addSnapshotListener
            }

            _reviews.clear()
            snapshot?.documents?.forEach{document ->
                val review = document.toObject(Review::class.java)
                if(review != null){
                    _reviews.add(review)
                }
            }
        }
    }

    /** Adds [listing] to the Listings collection; Firestore creates its ID. */
    fun addListing(listing: Listing){
        listingsRef.add(listing)
    }

    /** Adds [lottery] to the Lotteries collection; Firestore creates its ID. */
    fun addLottery(lottery: Lottery){
        lotteriesRef.add(lottery)
    }





}
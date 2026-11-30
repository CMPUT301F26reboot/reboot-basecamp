/**
 * This file holds the ViewModel for User Current Lotteries
 */
package com.example.campsitereservationapp.ui.entrant.CurrentLotteries


import androidx.compose.runtime.mutableStateListOf
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Lottery
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.DatabaseModel
import com.google.firebase.firestore.FieldValue

/**
 * Provides data and functionality to UserCurrentLotteriesScreen
 *
 * Manages a list of ongoing and won lotteries.
 * Also provides functions to get an image for a lottery and to leave a lottery
 *
 */
class UserCurrentLotteriesViewModel: DatabaseModel() {

    /** Lotteries the entrant is waiting in that haven't been drawn or cancelled. */
    var ongoingLotteries = mutableStateListOf<Lottery>()

    /** Lotteries the entrant has won. */
    var wonLotteries = mutableStateListOf<Lottery>()

    /** Every lottery, kept up to date by DatabaseModel; the screen re-runs [start] when it changes. */
    val lotteries: List<Lottery>
        get() = _lotteries

    /**
     * Initializes lottery lists
     *
     * Called by the screen when it opens and whenever [lotteries] changes, to fill the
     * ongoingLotteries and wonLotteries lists
     *
     * @param [profileID] is profileID of the entrant used to look up which lotteries they're in
     */
    fun start(profileID: String){
        getOngoingLotteries(profileID)
        getWonLotteries(profileID)
    }

    /**
     * Obtain a list of the lotteries
     *
     * Obtain from _lotteries where the waitlist contains the [profileID], the lottery is not cancelled
     * and the lottery has not been drawn yet.
     *
     * @param profileID the id of the entrant. To be used to filter the lotteries to only theirs
     */
    internal fun getOngoingLotteries(profileID: String){
        ongoingLotteries.clear()
        for(lottery in _lotteries){
            if(profileID in lottery.waitlist && !lottery.cancelled && !lottery.drawn){
                ongoingLotteries.add(lottery)
            }
        }
    }

    /**
     * Obtain a list of the won lotteries
     *
     * Obtain from _lotteries where the selectedlist contains profileID and it has not been cancelled
     * (Has to have been drawn and so that condition is not neccessary)
     *
     * @param profileID the id of the entrant. Used to filter the won lotteries to only theirs
     */
    internal fun getWonLotteries(profileID: String){
        wonLotteries.clear()
        for(lottery in _lotteries){
            if(profileID in lottery.selectedlist && !lottery.cancelled){
                wonLotteries.add(lottery)
            }
        }
    }

    /**
     * Gets an image for the lottery
     *
     * Gets the first image from the first listing encountered in the db
     * that is also within the lottery. Campsites without photos are skipped, and an empty string
     * is returned if none of the lottery's campsites have a photo (photos are optional).
     *
     * @param [lottery] is the lottery to get an image for
     */
    fun getLotteryImage(lottery: Lottery): String{
        var listingImg = ""
        for(listing in _listings){
            if(listing.id in lottery.campsiteIDs){
                listingImg = listing.photoUrls.firstOrNull() ?: ""
                if(listingImg.isNotEmpty())
                    break
            }
        }
        return listingImg
    }

    /**
     * Leaves the waitlist of a lottery
     *
     * Accesses the lottery document in the db and removes the entrant's
     * profileID from the waitlist
     *
     * @param [lottery] is the lottery to leave
     * @param [profileID] is the document id of the entrant's profile (not deviceID)
     */
    fun leaveLottery(lottery: Lottery, profileID: String){
        lotteriesRef.document(lottery.id).update(
            "waitlist", FieldValue.arrayRemove(profileID)
        )
    }

}
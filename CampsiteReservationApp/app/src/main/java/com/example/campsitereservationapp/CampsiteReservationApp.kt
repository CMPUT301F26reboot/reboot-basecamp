/**
 * This file contains the navigation of the app
 */
package com.example.campsitereservationapp

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.qrcode.CampsiteQrLink
import com.example.campsitereservationapp.ui.Admin.AdminSetup.AdminAccessViewModel
import com.example.campsitereservationapp.ui.Admin.AdminSetup.AdminGate
import com.example.campsitereservationapp.ui.Admin.AdminHomeScreen
import com.example.campsitereservationapp.ui.Admin.AdminMessage.AdminMessageLogScreen
import com.example.campsitereservationapp.ui.owner.Notifications.OwnerNotifLogScreen
import com.example.campsitereservationapp.ui.owner.Notifications.OwnerSendNotificationScreen
import com.example.campsitereservationapp.ui.Admin.BrowseCampsites.AdminBrowseCampsitesScreen
import com.example.campsitereservationapp.ui.Admin.BrowseProfile.AdminBrowseProfilesScreen
import com.example.campsitereservationapp.ui.Admin.CampsiteImages.CampsiteImagesScreen
import com.example.campsitereservationapp.ui.Admin.Notifications.AdminNotificationLogsScreen
import com.example.campsitereservationapp.ui.MessageScreen
import com.example.campsitereservationapp.ui.owner.Reservations.OwnerReservationDetailsScreen
import com.example.campsitereservationapp.ui.owner.CampsiteDetails.OwnerCampsiteDetailsScreen
import com.example.campsitereservationapp.ui.owner.OwnerLotteryCreationScreen
import com.example.campsitereservationapp.ui.TempNavigationScreen
import com.example.campsitereservationapp.ui.entrant.CampsiteDetails.UserCampsiteDetailsScreen
import com.example.campsitereservationapp.ui.entrant.UserHomeScreen
import com.example.campsitereservationapp.ui.entrant.SignUp.PoliciesScreen
import com.example.campsitereservationapp.ui.entrant.SignUp.UserSignUpScreen
import com.example.campsitereservationapp.ui.entrant.UserProfile.UserProfileScreen
import com.example.campsitereservationapp.ui.entrant.CampsiteSearch.UserCampsiteSearchScreen
import com.example.campsitereservationapp.ui.entrant.CurrentLotteries.UserCurrentLotteriesScreen
import com.example.campsitereservationapp.ui.entrant.Notifications.UserNotificationsScreen
import com.example.campsitereservationapp.ui.entrant.ReservationDetails.ReservationDetailScreen
import com.example.campsitereservationapp.ui.entrant.Reservations.UserReservationsScreen
import com.example.campsitereservationapp.ui.entrant.WonBooking.UserWonBookingScreen
import com.example.campsitereservationapp.ui.entrant.WonSelection.UserWonSelectionScreen
import com.example.campsitereservationapp.ui.owner.CampsiteRegister.OwnerCampDetailsScreen
import com.example.campsitereservationapp.ui.owner.OwnerHomeScreen
import com.example.campsitereservationapp.ui.owner.CampsiteList.OwnerListingsScreen
import com.example.campsitereservationapp.ui.owner.Lotterylist.OwnerLotteryInvitationsScreen
import com.example.campsitereservationapp.ui.owner.Lotterylist.OwnerLotteryListScreen
import com.example.campsitereservationapp.ui.owner.WaitList.OwnerWaitlistScreen
import com.example.campsitereservationapp.utils.getDeviceId
import java.util.Date

// We do not have Compasables for the navController.navigate's that are in comments
// They are just commented there as placeholders, the route name may change depending on
// what the respective composable route name is.

// OWNER_ID is hardcoded for now since no owner signup/device setup yet.
private const val OWNER_ID = "test-owner"

/**
 * Sign-up route. Sign-up forwards at once when the device already has a profile.
 *  - next: where to go after sign-up. The Admin button passes next=adminHome, so an admin
 *    without a profile signs up first and an admin with one goes straight to Admin Home.
 *  - listingId: filled in by the campsite QR deep link (basecamp://campsite/{listingId}), so a
 *    scanned code opens that campsite's details after the sign-up check.
 * With neither, sign-up goes to userHome.
 */
private const val SIGN_UP_ROUTE = "userSignUp?next={next}&listingId={listingId}"

@Composable
fun CampsiteReservationApp() {
    val navController = rememberNavController()

    // get the users deviceID
    val context = LocalContext.current
    val deviceId = remember { getDeviceId(context) }

    NavHost(navController = navController, startDestination = "tempNav") {
        composable(
            route = "tempNav"
        ) {
            val adminAccess: AdminAccessViewModel = viewModel()
            LaunchedEffect(deviceId) {
                adminAccess.check(deviceId)
            }

            TempNavigationScreen(
                profileId = deviceId,
                showAdmin = adminAccess.isAdmin,
                onUser = {
                    navController.navigate("userSignUp")
                },
                onOwner = {
                    navController.navigate("ownerHome")
                },
                onAdmin = {
                    navController.navigate("userSignUp?next=adminHome")
                }
            )
        }

        // ------------------------ User/Entrant ------------------------- ///

        composable(
            route = SIGN_UP_ROUTE,
            arguments = listOf(
                navArgument("next") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("listingId") { type = NavType.StringType; nullable = true; defaultValue = null }
            ),
            deepLinks = listOf(navDeepLink { uriPattern = CampsiteQrLink.URI_PATTERN })
        ){ entry ->
            val next = entry.arguments?.getString("next")
            val scannedListingId = entry.arguments?.getString("listingId")
            UserSignUpScreen(
                onSignedUp = {
                    val destination = next
                        ?: scannedListingId?.let { "campsiteDetails/$it" }
                        ?: "userHome"
                    navController.navigate(destination) {
                        popUpTo(SIGN_UP_ROUTE) { inclusive = true }
                    }
                },
                onOwnerSignUp = {
                    //navController.navigate("ownerSignUp")
                },
                onPolicies = {
                    navController.navigate("policies")
                }
            )
        }

        composable(
            route = "policies"
        ){
            PoliciesScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "userHome"
        ){
            UserHomeScreen(
                profileId = deviceId,
                onBack = {
                    navController.navigate("tempNav")
                },
                onSearchCampsites = {
                    navController.navigate("userSearchCampsites")
                },
                onMyLotteries = {
                    navController.navigate("userLotteries")
                },
                onMyReservations = {
                    navController.navigate("userReservations")
                },
                onNotifications = {
                    navController.navigate("userNotifications")
                },
                onProfile = {
                    navController.navigate("userProfile")
                }
            )
        }

        composable(
            route = "userProfile"
        ){
            val adminAccess: AdminAccessViewModel = viewModel()
            LaunchedEffect(deviceId) {
                adminAccess.check(deviceId)
            }

            UserProfileScreen(
                profileId = deviceId,
                isAdmin = adminAccess.isAdmin,
                onBack = {
                    navController.popBackStack()
                },
                onPolicies = {
                    navController.navigate("policies")
                },
                onDeleted = {
                    navController.navigate("userSignUp") {
                        popUpTo("tempNav")
                    }
                }
            )
        }

        composable(
            route = "userSearchCampsites"
        ){
            UserCampsiteSearchScreen(
                onBack = {
                    navController.popBackStack()
                },
                onToDetails = { listingId, start, end ->
                    val dates = if (start != null && end !=null)
                            "?start=${start.time}&end=${end.time}" else ""
                    navController.navigate("campsiteDetails/$listingId$dates")
                }
            )
        }

        composable(
            route = "campsiteDetails/{listingId}?start={start}&end={end}",
            arguments = listOf(
                navArgument("listingId") { type = NavType.StringType },
                navArgument("start") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("end") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { entry ->
            UserCampsiteDetailsScreen(
                listingId = entry.arguments?.getString("listingId").orEmpty(),
                profileId = deviceId,
                searchStart = entry.arguments?.getString("start")?.toLongOrNull()?.let(::Date),
                searchEnd = entry.arguments?.getString("end")?.toLongOrNull()?.let(::Date),
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "userReservations"
        ){
            UserReservationsScreen(
                profileId = deviceId,
                onBack  = {
                    navController.navigate("userHome")
                },
                onOpenReservation = { reservationId->
                    navController.navigate("userReservationDetails/$reservationId")
                }
            )
        }

        composable(
            route = "userReservationDetails/{reservationId}",
            arguments = listOf(
                navArgument("reservationId") {
                    type = NavType.StringType
                }
            )

        ){ entry ->
            ReservationDetailScreen(
                reservationId = entry.arguments?.getString("reservationId").orEmpty(),
                onChat = {yourID, otherID ->
                    navController.navigate("message/$yourID/$otherID")
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "userLotteries"
        ){
            UserCurrentLotteriesScreen(
                profileId = deviceId,
                onBack = {
                    navController.navigate("userHome")
                },
                onToBooking = { lotteryId ->
                    navController.navigate("userWonSelection/$lotteryId")
                },
            )
        }

        composable(
            route = "userWonSelection/{lotteryId}",
            arguments = listOf(
                navArgument("lotteryId"){
                    type = NavType.StringType
                }
            )
        ){ entry ->
            val lotteryId = entry.arguments?.getString("lotteryId").orEmpty()
            UserWonSelectionScreen(
                lotteryId = lotteryId,
                onBack = {
                    navController.popBackStack()
                },
                onFinished = { campsiteName ->
                    navController.navigate("userWonBooking/$lotteryId/$campsiteName")
                },
            )
        }

        composable(
            route = "userWonBooking/{lotteryId}/{campsiteName}",
            arguments = listOf(
                navArgument("lotteryId") {
                    type = NavType.StringType
                },
                navArgument("campsiteName") {
                    type = NavType.StringType
                }
            )
        ){ entry ->
            UserWonBookingScreen(
                lotteryId = entry.arguments?.getString("lotteryId").orEmpty(),
                campsiteName = entry.arguments?.getString("campsiteName").orEmpty(),
                profileId = deviceId,
                onBack = {
                    navController.popBackStack()
                },
                onFinished = {
                    //keep the user home at the top of the stack
                    navController.popBackStack("userHome", inclusive = false)
                },
            )
        }

        // User Notifications
        composable(
            route = "userNotifications"
        ){
            UserNotificationsScreen(
                profileId = deviceId,
                onBack = { navController.navigate("userHome") },
                onOpenNotif= {notifType, reservationId, lotteryId ->
                    // notification types: wonLottery, lostLottery, reserveConfirm, reserveCancel, ownerNotif
                    if (notifType == "wonLottery" && lotteryId != ""){
                        navController.navigate("userWonSelection/$lotteryId")
                    }
                    else if((notifType == "reserveConfirm" || notifType == "reserveCancel") && reservationId != ""){
                        navController.navigate("userReservationDetails/$reservationId")
                    }
                },
            )
        }


        // ------------------------ Owner ------------------------ //

        composable(
            route = "ownerHome"
        ){
            OwnerHomeScreen(
                profileId = OWNER_ID,
                onBack = {
                    navController.navigate("tempNav")
                },
                onManageLotteries = {
                    navController.navigate("ownerLotteries")
                },
                onManageCampsites = {
                    navController.navigate("ownerListings")
                },
                onNotificationHistory = {
                    navController.navigate("ownerNotifLog")
                },
                onProfile = {
                    //navController.navigate("ownerProfile")
                }
            )
        }

        composable(
            route = "ownerListings"
        ){
            OwnerListingsScreen(
                ownerId = OWNER_ID,
                onBack = {
                    navController.popBackStack()
                },
                onRegisterNew = {
                    navController.navigate("ownerCampDetails")
                },
                onDetails = { listing ->
                    navController.navigate("ownerCampView/${listing.id}")
                },
                onEdit = { listing ->
                    navController.navigate("ownerCampEdit/${listing.id}")
                }
            )
        }

        composable(
            route = "ownerLotteries"
        ){
            OwnerLotteryListScreen(
                ownerId = OWNER_ID,
                onBack = {
                    navController.popBackStack()
                },
                onCreateLottery = {
                    navController.navigate("createLottery")
                },
                onViewEntrants = { lotteryId ->
                    navController.navigate("ownerWaitlist/$lotteryId")
                },
                onEditLottery = { lotteryId ->
                    navController.navigate("editLottery/$lotteryId")
                },
                onViewResults = { lotteryId ->
                    //navController.navigate("lotteryResults/$lotteryId")
                },
                onViewInvitations = {
                    navController.navigate("ownerLotteryInvitations")
                }
            )
        }

        composable(
            route = "ownerLotteryInvitations"
        ){
            OwnerLotteryInvitationsScreen(
                ownerId = OWNER_ID,
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "createLottery"
        ){
            OwnerLotteryCreationScreen(
                onBack = {
                    navController.popBackStack()
                },
                onCreate = {
                    navController.popBackStack()
                },
                ownerID = OWNER_ID,
            )
        }

        composable(
            route = "editLottery/{lotteryId}",
            arguments = listOf(
                navArgument("lotteryId") {
                    type = NavType.StringType
                }
            )
        ){ entry ->
            OwnerLotteryCreationScreen(
                onBack = {
                    navController.popBackStack()
                },
                onCreate = {
                    navController.popBackStack()
                },
                ownerID = OWNER_ID,
                lotteryId = entry.arguments?.getString("lotteryId").orEmpty(),
                onCancelled = {
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = "ownerCampDetails"
        ){
            OwnerCampDetailsScreen(
                ownerId= OWNER_ID,
                onBack = {
                    navController.popBackStack()
                },
                onPublished = {
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = "ownerCampEdit/{listingId}",
            arguments = listOf(
                navArgument("listingId") {
                    type = NavType.StringType
                }
            )
        ){ entry ->
            OwnerCampDetailsScreen(
                ownerId = OWNER_ID,
                listingId = entry.arguments?.getString("listingId").orEmpty(),
                onBack = {
                    navController.popBackStack()
                },
                onPublished = {
                    navController.popBackStack()
                },
            )
        }
        composable(
            route = "ownerCampView/{listingId}",
            arguments = listOf(
                navArgument("listingId") {
                    type = NavType.StringType
                }
            )
        ) { entry ->
            OwnerCampsiteDetailsScreen(
                listingId = entry.arguments?.getString("listingId").orEmpty(),
                onBack = {
                    navController.popBackStack()
                },
                onOpenReservation = {reservation ->
                    navController.navigate("ownerReservationDetails/${reservation.id}")
                }
            )
        }
        composable(
            route = "ownerReservationDetails/{reservationId}",
            arguments = listOf(
                navArgument("reservationId") {
                    type = NavType.StringType
                }
            )
        ) { entry ->
            OwnerReservationDetailsScreen(
                reservationId = entry.arguments?.getString("reservationId").orEmpty(),
                onBack = {
                    navController.popBackStack()
                },
                onMessageGuest = { guestId ->
                    navController.navigate("ownerChat/$guestId")
                }
            )
        }
        composable(
            route = "ownerChat/{guestId}",
            arguments = listOf(
                navArgument("guestId") {
                    type = NavType.StringType
                }
            )
        ) { entry ->
            MessageScreen(
                yourID = OWNER_ID,
                otherID = entry.arguments?.getString("guestId").orEmpty(),
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "ownerWaitlist/{lotteryId}"
        ){ entry ->
            val lotteryId = entry.arguments?.getString("lotteryId").orEmpty()
            OwnerWaitlistScreen(
                lotteryID = lotteryId,
                onBack = {
                    navController.popBackStack()
                },
                onSendNotification = { navController.navigate("ownerSendNotif/$lotteryId")},
            )
        }

        composable(
            route = "ownerNotifLog"
        ){
            OwnerNotifLogScreen(
                profileId = OWNER_ID,
                onBack = {
                    navController.navigate("ownerHome")
                },
                onOpenNotif = { lotteryId ->
                    navController.navigate( "ownerSendNotif/$lotteryId")
                }
            )

        }

        composable(
            route = "ownerSendNotif/{lotteryId}"
        ){ entry ->
            OwnerSendNotificationScreen(
                profileId = OWNER_ID,
                lotteryId = entry.arguments?.getString("lotteryId").orEmpty(),
                onBack = {
                    navController.popBackStack()
                }
            )
        }


        // ------------------------ Chat ------------------------- ///
        composable(
            route = "message/{yourID}/{otherID}",
            arguments = listOf(
                navArgument("yourID") {
                    type = NavType.StringType
                },
                navArgument("otherID") {
                    type = NavType.StringType
                }
            )
        ){ entry ->
            MessageScreen(
                yourID = entry.arguments?.getString("yourID").orEmpty(),
                otherID = entry.arguments?.getString("otherID").orEmpty(),
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // ------------------------ Admin ------------------------- ///

        composable(
            route = "adminHome"
        ){
            AdminGate(
                deviceId = deviceId,
                onDenied = {
                    navController.popBackStack()
                }
            ) {
                AdminHomeScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onManageCampsites = {
                        navController.navigate("adminBrowseCampsites")
                    },
                    onManageProfiles = {
                        navController.navigate("adminBrowseProfiles")
                    },
                    onNotificationLogs = {
                        navController.navigate("adminNotificationLogs")
                    },
                    onMessageLogs = {
                        navController.navigate("adminMessageLogs")
                    },
                    onUserRoleSwitch = {
                        navController.navigate("userHome")
                    },
                    onOwnerRoleSwitch = {
                        navController.navigate("ownerHome")
                    },
                    onProfile = {
                        navController.navigate("userProfile")
                    }
                )
            }
        }

        composable(
            route = "adminBrowseCampsites"
        ){
            AdminBrowseCampsitesScreen(
                onBack = {
                    navController.popBackStack()
                },
                onImages = {navController.navigate("adminBrowseCampsiteImage/$it")}
            )
        }

        composable(
            route = "adminBrowseCampsiteImage/{listingId}",
            arguments = listOf(
                navArgument("listingId") {
                    type = NavType.StringType
                }
            )
        ) { entry ->
            CampsiteImagesScreen(
                listingID = entry.arguments?.getString("listingId").orEmpty(),
                onBack = {
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = "adminBrowseProfiles"
        ){
            AdminBrowseProfilesScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "adminNotificationLogs"
        ){
            AdminNotificationLogsScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = "adminMessageLogs"
        ){
            AdminMessageLogScreen(
                onBack = {
                    navController.popBackStack()
                },
                onConvo = { yourID, otherID ->
                    navController.navigate(route = "adminMessage/$yourID/$otherID")
                }
            )
        }

        composable(
            route = "adminMessage/{yourID}/{otherID}",
            arguments = listOf(
                navArgument("yourID") {
                    type = NavType.StringType
                },
                navArgument("otherID") {
                    type = NavType.StringType
                }
            )
        ){ entry ->
            MessageScreen(
                yourID = entry.arguments?.getString("yourID").orEmpty(),
                otherID = entry.arguments?.getString("otherID").orEmpty(),
                canMessage = false,
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}


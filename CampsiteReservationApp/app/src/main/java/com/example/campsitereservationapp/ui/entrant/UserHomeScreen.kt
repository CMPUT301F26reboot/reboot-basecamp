/**
 * This file contains the Home Screen for the User, has no viewmodel because all it
 * does is navigate and doesn't touch db
 */
package com.example.campsitereservationapp.ui.entrant

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.campsitereservationapp.R

/**
 * The entrant's home screen, with buttons to search campsites and open their lotteries,
 * reservations, notifications and profile.
 *
 * @param profileId the entrant's profile ID.
 * @param onBack called when the back button is tapped.
 * @param onSearchCampsites opens campsite search.
 * @param onMyLotteries opens the entrant's lotteries.
 * @param onMyReservations opens the entrant's reservations.
 * @param onNotifications opens the entrant's notifications.
 * @param onProfile opens the entrant's profile.
 */
@Composable
fun UserHomeScreen(
    profileId: String,
    onBack: () -> Unit,
    onSearchCampsites: () -> Unit,
    onMyLotteries: () -> Unit,
    onMyReservations: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
){
    UserHomeContent(
        profileId = profileId,
        onBack = onBack,
        onSearchCampsites = onSearchCampsites,
        onMyLotteries = onMyLotteries,
        onMyReservations = onMyReservations,
        onNotifications = onNotifications,
        onProfile = onProfile
    )

}

/** The layout of [UserHomeScreen]; takes the same parameters. */
@Composable
internal fun UserHomeContent(
    profileId: String,
    onBack: () -> Unit,
    onSearchCampsites: () -> Unit,
    onMyLotteries: () -> Unit,
    onMyReservations: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,

){
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        FilledTonalIconButton(
            onClick = onBack,
            modifier = Modifier.padding(start = 16.dp, top = 8.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
    }


    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {

        Image(
            painter = painterResource(id = R.drawable.reboot_basecamp_logo),
            contentDescription = "Reboot Campsite Lottery logo",
            modifier = Modifier.size(200.dp),
            contentScale = ContentScale.Fit
        )

        Button(
            onClick = onSearchCampsites,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Search Campsites", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onMyLotteries,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseOnSurface,
                contentColor = MaterialTheme.colorScheme.inverseSurface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.List, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("My Lotteries", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onMyReservations,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseOnSurface,
                contentColor = MaterialTheme.colorScheme.inverseSurface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.Bookmark, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("My Reservations", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onNotifications,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseOnSurface,
                contentColor = MaterialTheme.colorScheme.inverseSurface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Notifications", fontWeight = FontWeight.Bold)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(26.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        FilledTonalIconButton(
            onClick = onProfile,
            modifier = Modifier.size(55.dp),
        ) {
            Icon(
                Icons.Filled.Person,
                contentDescription = "Profile",
                modifier = Modifier.size(35.dp)
            )
        }
    }
}
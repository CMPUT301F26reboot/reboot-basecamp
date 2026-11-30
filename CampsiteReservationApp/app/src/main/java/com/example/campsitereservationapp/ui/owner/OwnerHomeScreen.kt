/**
 * This file contains the Owner Home Screen UI, it doesn't have a viewmodel
 * because it's just navigation functionality
 */
package com.example.campsitereservationapp.ui.owner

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
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.R
import com.example.campsitereservationapp.ui.components.CustomDialogScreenComponent

/**
 * The camp owner's home screen: links to their lotteries, campsite listings and notification
 * history, and a button to delete their account.
 *
 * @param ownerId the device ID of the owner, which is also their profile's ID.
 * @param onBack called when the user taps the back button.
 * @param onManageLotteries called when the user taps "Manage Lotteries".
 * @param onManageCampsites called when the user taps "Manage Campsite Listings".
 * @param onNotificationHistory called when the user taps "Notification History".
 * @param onDeleteProfile called once the owner's account has been deleted.
 * @param canDeleteProfile false hides the delete button, e.g. for an admin who reached this screen
 *  through Role Switch, so an admin can't delete their own account from here.
 * @param viewModel deletes the owner's account.
 */
@Composable
fun OwnerHomeScreen(
    ownerId: String,
    onBack: () -> Unit,
    onManageLotteries: () -> Unit,
    onManageCampsites: () -> Unit,
    onNotificationHistory: () -> Unit,
    onDeleteProfile: () -> Unit,
    canDeleteProfile: Boolean = true,
    viewModel: OwnerHomeViewModel = viewModel()
){
    OwnerHomeContent(
        ownerId = ownerId,
        onBack = onBack,
        onManageLotteries = onManageLotteries,
        onManageCampsites = onManageCampsites,
        onNotificationHistory = onNotificationHistory,
        onDeleteProfile = onDeleteProfile,
        canDeleteProfile = canDeleteProfile,
        viewModel = viewModel
    )

}

/**
 * Stateless UI for [OwnerHomeScreen]; the parameters are the same.
 */
@Composable
internal fun OwnerHomeContent(
    ownerId: String,
    onBack: () -> Unit,
    onManageLotteries: () -> Unit,
    onManageCampsites: () -> Unit,
    onNotificationHistory: () -> Unit,
    onDeleteProfile: () -> Unit,
    canDeleteProfile: Boolean,
    viewModel: OwnerHomeViewModel,
    ){

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCancelFailedDialog by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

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
            onClick = onManageLotteries,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.Queue, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Manage Lotteries", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onManageCampsites,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseOnSurface,
                contentColor = MaterialTheme.colorScheme.inverseSurface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.List, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Manage Campsite Listings", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onNotificationHistory,
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.inverseOnSurface,
                contentColor = MaterialTheme.colorScheme.inverseSurface
            ),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 32.dp)
        ) {
            Icon(Icons.Filled.Notifications, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Notification History", fontWeight = FontWeight.Bold)
        }
    }

    if (canDeleteProfile) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(26.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f))
            FilledTonalIconButton(
                onClick = {
                    showDeleteDialog = true
                },
                enabled = !isDeleting,
                modifier = Modifier.size(55.dp),
            ) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = "Delete Profile",
                    modifier = Modifier.size(35.dp)
                )
            }
        }
    }

    if(showDeleteDialog && canDeleteProfile){
        DeleteProfileDialog(
            onConfirm = {
                showDeleteDialog = false
                isDeleting = true
                viewModel.deleteOwner(
                    ownerId,
                    onSuccess = onDeleteProfile,
                    onFailure = {
                        isDeleting = false
                        showCancelFailedDialog = true
                    }
                )
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
    else if(showCancelFailedDialog){
        CustomDialogScreenComponent(
            onDismissRequest = { showCancelFailedDialog = false },
            title = "Couldn't delete account",
            description = "Please try again."
        )
    }
}

/**
 * Asks the owner to confirm before they delete their profile.
 * @param onConfirm event call when the owner confirms; deletes the profile
 * @param onDismiss event call when the owner cancels or taps outside
 */
@Composable
internal fun DeleteProfileDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Delete Your Account?") },
        text = {
            Text(
                "Warning: This action cannot be undone. You will not be able to access your account."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text("DELETE ACCOUNT", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge
    )
}
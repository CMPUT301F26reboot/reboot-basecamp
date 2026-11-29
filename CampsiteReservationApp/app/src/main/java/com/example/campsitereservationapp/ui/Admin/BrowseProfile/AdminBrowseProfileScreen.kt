/**
 * This file holds the UI for the Admin Browse Profile Screen, where an admin can search profiles,
 * switch to the Owners tab, and delete a profile or its picture.
 */
package com.example.campsitereservationapp.ui.Admin.BrowseProfile

import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Profile
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.ConfirmDeleteDialog
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.DeleteDialog
import com.example.campsitereservationapp.ui.Admin.BrowseComponents.SearchBarComponent
import com.example.campsitereservationapp.ui.components.BackButtonAndHeaderScreenComponent
import com.example.campsitereservationapp.utils.getDeviceId

@Composable
        /**
         * The Screen for Admin Browsing Profile,
         * basically a copy of AdminBrowseScreenProfile with modified card
         *
         * The Owners tab shows only campsite owners, and deleting a profile warns the admin that
         * any campsites they own will be deleted too (US 03.07.01).
         *
         * @param onBack navigate to previous screen
         * @param viewModel holds the search results and does the deleting
         */
fun AdminBrowseProfilesScreen(
    onBack:() -> Unit,
    viewModel: AdminBrowseProfileViewModel = viewModel(),
){
    val profiles = viewModel._searchResults
    val deletionType = remember { mutableStateOf("") }
    val showDeletedDialog = remember { mutableStateOf(false) }
    val showDeletedFailedDialog = remember { mutableStateOf(false) }
    // what is waiting for the admin to confirm: "Profile" or "Profile Picture", and whose
    val confirmDelete = remember { mutableStateOf<Pair<String, Profile>?>(null) }

    // show every profile once they load, and refresh the list when one is added or removed
    LaunchedEffect(viewModel.profileCount) {
        viewModel.refreshSearch()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        BackButtonAndHeaderScreenComponent(
            title = "Browse Profiles",
            onBack = onBack
        )

        Spacer(Modifier.height(24.dp))

        SearchBarComponent(
            onSearch = { query ->
                viewModel.profileSearch(query)
            }
        )

        Spacer(Modifier.height(12.dp))

        // Owners tab so the admin can find campsite owners that break policy (US 03.07.01)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !viewModel.ownersOnly,
                onClick = { viewModel.showOwnersOnly(false) },
                label = { Text("All") }
            )
            FilterChip(
                selected = viewModel.ownersOnly,
                onClick = { viewModel.showOwnersOnly(true) },
                label = { Text("Owners") }
            )
        }

        Spacer(Modifier.height(24.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(profiles, key = {it.id}) { profile ->
                if (profile.deviceId != getDeviceId(context = LocalContext.current)){
                    ProfileCard(
                        profile = profile,
                        onDeleteProfile = { confirmDelete.value = "Profile" to profile },
                        onDeleteProfilePicture = { confirmDelete.value = "Profile Picture" to profile }
                    )
                }
            }

        }

        confirmDelete.value?.let { (type, profile) ->
            ConfirmDeleteDialog(
                deletedType = type,
                name = if (type == "Profile") profile.name else "",
                warning = if (type == "Profile") "Any campsites they own will also be deleted and their upcoming reservations cancelled." else "",
                onConfirm = {
                    confirmDelete.value = null
                    deletionType.value = type
                    if (type == "Profile") {
                        viewModel.profileDelete(
                            profile = profile,
                            onSuccess = { showDeletedDialog.value = true },
                            onFailure = { showDeletedFailedDialog.value = true },
                        )
                    } else {
                        viewModel.profilePictureDelete(
                            profile = profile,
                            onSuccess = { showDeletedDialog.value = true },
                            onFailure = { showDeletedFailedDialog.value = true },
                        )
                    }
                },
                onDismiss = { confirmDelete.value = null }
            )
        }

        //popup dialog on successful or failure on listing deletion
        DeleteDialog(
            deletedType = deletionType.value,
            showDeletedDialog = showDeletedDialog,
            showDeletedFailedDialog = showDeletedFailedDialog
        )

    }

}
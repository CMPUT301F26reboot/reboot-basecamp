/**
 * This file contains the owner's profile screen, where they can edit their details and delete
 * their account.
 */
package com.example.campsitereservationapp.ui.owner.OwnerProfile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.ui.components.BackButtonAndHeaderScreenComponent
import com.example.campsitereservationapp.ui.components.StatusBadge
import com.example.campsitereservationapp.ui.entrant.UserProfile.ProfileField
import com.example.campsitereservationapp.ui.theme.DeleteRed

/**
 * The camp owner's profile. Looks and edits like the entrant's profile screen, but deleting
 * also removes the owner's campsites.
 *
 * @param ownerId the device ID of the owner, which is also their profile's ID.
 * @param onBack called when the user taps the back button.
 * @param onPolicies called when the user taps "Policies & Guidelines".
 * @param onDeleted called once the owner's account has been deleted.
 * @param isAdmin true when this device is an administrator, which hides Delete Profile.
 * @param isCheckingAdmin true until we know whether this device is an administrator.
 * @param viewModel holds the profile, saves changes to it and deletes the account.
 */
@Composable
fun OwnerProfileScreen(
    ownerId: String,
    onBack: () -> Unit,
    onPolicies: () -> Unit,
    onDeleted: () -> Unit,
    isAdmin: Boolean = false,
    isCheckingAdmin: Boolean = false,
    viewModel: OwnerProfileViewModel = viewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(ownerId) {
        viewModel.load(ownerId)
    }

    LaunchedEffect(viewModel.isDeleted) {
        if (viewModel.isDeleted) onDeleted()
    }

    LaunchedEffect(viewModel.message) {
        viewModel.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    if (viewModel.isLoading || viewModel.isDeleted || isCheckingAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    OwnerProfileContent(
        valueOf = viewModel::valueOf,
        editingField = viewModel.editingField,
        draft = viewModel.draft,
        onDraftChange = { viewModel.draft = it },
        fieldError = viewModel.fieldError,
        isSaving = viewModel.isSaving,
        onEdit = viewModel::startEditing,
        onSaveEdit = viewModel::saveEdit,
        onDelete = viewModel::deleteProfile,
        onBack = onBack,
        onPolicies = onPolicies,
        snackbarHostState = snackbarHostState,
        isAdmin = isAdmin
    )
}

/**
 * The UI for the owner profile screen. Everything it shows comes from its parameters, and every tap goes
 * back out through a callback.
 *
 * @param valueOf returns the saved value of a field.
 * @param editingField the field being edited, or null if there isn't one.
 * @param draft the text typed into [editingField].
 * @param onDraftChange called when the user types in [editingField].
 * @param fieldError the message to show under [editingField], or null if there isn't one.
 * @param isSaving true while a change is being written, which disables the buttons.
 * @param onEdit called with a field when the user taps its pencil.
 * @param onSaveEdit called when the user confirms their edit.
 * @param onDelete called once the user has confirmed that they want to delete their profile.
 * @param onBack called when the user taps the back button.
 * @param onPolicies called when the user taps "Policies & Guidelines".
 * @param snackbarHostState shows confirmation and error messages.
 * @param isAdmin shows the "Administrator" badge and hides Delete Profile.
 */
@Composable
internal fun OwnerProfileContent(
    valueOf: (ProfileField) -> String,
    editingField: ProfileField?,
    draft: String,
    onDraftChange: (String) -> Unit,
    fieldError: String?,
    isSaving: Boolean,
    onEdit: (ProfileField) -> Unit,
    onSaveEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onPolicies: () -> Unit,
    snackbarHostState: SnackbarHostState,
    isAdmin: Boolean = false
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog && !isAdmin) {
        DeleteProfileDialog(
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            BackButtonAndHeaderScreenComponent(onBack = onBack)
            Spacer(modifier = Modifier.height(16.dp))

            if (isAdmin) {
                StatusBadge(
                    text = "Administrator",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = "Profile Information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            ProfileField.entries.forEach { field ->
                ProfileFieldRow(
                    field = field,
                    value = valueOf(field),
                    isEditing = field == editingField,
                    draft = draft,
                    onDraftChange = onDraftChange,
                    error = if (field == editingField) fieldError else null,
                    isSaving = isSaving,
                    onEdit = { onEdit(field) },
                    onSave = onSaveEdit
                )
            }

            if (!isAdmin) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { showDeleteDialog = true },
                    enabled = !isSaving,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeleteRed,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = "Delete Profile", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
            Text(
                text = "Policies & Guidelines",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clickable(onClick = onPolicies)
            )
        }
    }
}

/**
 * One field of the profile. Tapping the pencil turns its value into a text box.
 *
 * @param field the field this row shows.
 * @param value the saved value of the field.
 * @param isEditing true if this field is being edited.
 * @param draft the text typed into the text box.
 * @param onDraftChange called when the user types in the text box.
 * @param error the message to show under the field, or null if there isn't one.
 * @param isSaving true while a change is being written, which disables the buttons.
 * @param onEdit called when the user taps the pencil.
 * @param onSave called when the user confirms their edit.
 */
@Composable
private fun ProfileFieldRow(
    field: ProfileField,
    value: String,
    isEditing: Boolean,
    draft: String,
    onDraftChange: (String) -> Unit,
    error: String?,
    isSaving: Boolean,
    onEdit: () -> Unit,
    onSave: () -> Unit
) {
    val valueStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End)
    val focusRequester = remember { FocusRequester() }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = field.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))

            if (isEditing) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        singleLine = true,
                        textStyle = valueStyle,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = keyboardTypeOf(field),
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { onSave() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onSave, enabled = !isSaving) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Save ${field.label}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
            } else {
                Text(
                    text = value,
                    style = valueStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit, enabled = !isSaving) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit ${field.label}",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 48.dp)
            )
        }
    }
}

/**
 * Asks the owner to confirm before their account is deleted.
 *
 * @param onConfirm called when the user taps "Delete".
 * @param onDismiss called when the user taps "Cancel" or closes the dialog.
 */
@Composable
private fun DeleteProfileDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Profile?") },
        text = {
            Text(
                "This deletes your account and campsites, and cancels upcoming reservations " +
                        "at them. This can't be undone."
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Delete", color = DeleteRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/** Returns the keyboard to show when editing [field]. */
private fun keyboardTypeOf(field: ProfileField): KeyboardType = when (field) {
    ProfileField.EMAIL -> KeyboardType.Email
    ProfileField.PHONE_NUMBER -> KeyboardType.Phone
    else -> KeyboardType.Text
}
 
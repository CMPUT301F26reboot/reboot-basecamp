/**
 * This file contains the screen where an admin views a campsite's reviews and removes ratings or
 * reviews that break the app's policies.
 */
package com.example.campsitereservationapp.ui.admin.Reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.ui.admin.BrowseComponents.ConfirmDeleteDialog
import com.example.campsitereservationapp.ui.admin.BrowseComponents.DeleteDialog
import com.example.campsitereservationapp.ui.owner.CampsiteDetails.CampsiteDetailsCard
import com.example.campsitereservationapp.ui.theme.DeleteRed
import com.example.campsitereservationapp.ui.theme.RatingAmber
import com.example.campsitereservationapp.utils.appDateFormat

@Composable
        /**
         * Screen to view the reviews of a campsite and remove a rating (US 03.09.01) or a
         * review (US 03.10.01), code is a modified version of CampsiteImagesScreen
         *
         * @param listingID ID of listing/campsite clicked
         * @param onBack navigate to previous screen
         * @param viewModel holds the campsite's reviews and does the removing
         */
fun AdminReviewsScreen(
    listingID: String,
    onBack: () -> Unit,
    viewModel: AdminReviewsViewModel = viewModel()
) {
    val listingDoc = viewModel.getListing(listingID)
    val reviews = viewModel.reviewsFor(listingID)
    val deletionType = remember { mutableStateOf("") }
    val showDeletedDialog = remember { mutableStateOf(false) }
    val showDeletedFailedDialog = remember { mutableStateOf(false) }
    // what is waiting for the admin to confirm: "Rating" or "Review", and which review
    val confirmRemove = remember { mutableStateOf<Pair<String, Review>?>(null) }

    //top header, taken from CampsiteImagesScreen
    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        "Campsite reviews",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                if (listingDoc != null){
                    CampsiteDetailsCard(listingDoc, onReviewClick = {})
                }
            }

            if (reviews.isEmpty()) {
                item {
                    Text(
                        "No reviews yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(reviews, key = { it.id }) { review ->
                ReviewCard(
                    review = review,
                    onRemoveRating = { confirmRemove.value = "Rating" to review },
                    onRemoveReview = { confirmRemove.value = "Review" to review }
                )
            }
        }

        confirmRemove.value?.let { (type, review) ->
            ConfirmDeleteDialog(
                deletedType = type,
                name = "",
                // say what happens to the rest of the review, since only one part is removed
                warning = if (type == "Rating") "The review is removed and the campsite's rating is updated."
                          else "Their star rating is kept.",
                onConfirm = {
                    confirmRemove.value = null
                    deletionType.value = type
                    if (type == "Rating") {
                        viewModel.removeRating(
                            review = review,
                            onSuccess = { showDeletedDialog.value = true },
                            onFailure = { showDeletedFailedDialog.value = true }
                        )
                    } else {
                        viewModel.removeReview(
                            review = review,
                            onSuccess = { showDeletedDialog.value = true },
                            onFailure = { showDeletedFailedDialog.value = true }
                        )
                    }
                },
                onDismiss = { confirmRemove.value = null }
            )
        }

        //popup dialog on successful or failure on removal
        DeleteDialog(
            deletedType = deletionType.value,
            showDeletedDialog = showDeletedDialog,
            showDeletedFailedDialog = showDeletedFailedDialog
        )
    }
}

/**
 * One review: who wrote it, their stars, when, and what they wrote, with buttons to remove the
 * rating or the review. "Remove Review" only shows when there is written text to remove.
 *
 * @param review the review to show.
 * @param onRemoveRating called when the admin taps "Remove Rating".
 * @param onRemoveReview called when the admin taps "Remove Review".
 */
@Composable
internal fun ReviewCard(
    review: Review,
    onRemoveRating: () -> Unit,
    onRemoveReview: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    review.entrantName.ifBlank { "Entrant" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    appDateFormat("MMM d, yyyy").format(review.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // filled stars for the rating, outlined for the rest out of 5
            Row {
                for (i in 1..5) {
                    Icon(
                        imageVector = if (i <= review.rating) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = null,
                        tint = if (i <= review.rating) RatingAmber else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (review.text.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(review.text, style = MaterialTheme.typography.bodyMedium)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (review.text.isNotBlank()) {
                    TextButton(onClick = onRemoveReview) {
                        Text("Remove Review", color = DeleteRed, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = onRemoveRating) {
                    Text("Remove Rating", color = DeleteRed, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

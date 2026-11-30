/**
* This file holds the User UserReviewsScreen
*/
package com.example.campsitereservationapp.ui.entrant.Reviews

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Review
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Models.ReviewViewModel
import com.example.campsitereservationapp.utils.appDateFormat
import com.example.campsitereservationapp.utils.decodeBase64Image

/**
 * Shows the campsite's rating and its reviews, newest first. Once the stay is over, the
 * entrant can also pick a star rating, type a review and post it. Each stay can only be
 * reviewed once. (US 01.13.02)
 * @param reservationId the stay to review. optional, set to null if only viewing reviews.
 * @param listingId the campsite to show when there is no reservation
 * @param onBack called when the back button is tapped.
 * @param viewModel defaults to the real [ReviewViewModel].
 */
@Composable
fun UserReviewsScreen(
    reservationId: String? = null,
    listingId: String = "",
    onBack: () -> Unit,
    viewModel: ReviewViewModel = viewModel()
) {
    val reservation = viewModel.allReservations.firstOrNull { it.id == reservationId }
    val listing = reservation?.let { viewModel.listingFor(it) }
        ?: viewModel.listingById(listingId)
    val reviews = listing?.let { viewModel.reviewsFor(it.id) }.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FilledTonalIconButton(onClick = onBack, modifier = Modifier.padding(top = 8.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        }

        // Nothing else to show until the data has loaded
        if (listing == null) return@LazyColumn

        item {
            Text(
                listing.name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${listing.rating} out of 5 (${listing.numOfReviews} reviews)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (reservation != null) {
            item {
                if (reservation.rated) {
                    Text("You've reviewed this stay.", style = MaterialTheme.typography.bodyMedium)
                } else if (!viewModel.hasStayed(reservation)) {
                    Text(
                        "You can leave a review after your stay.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Rate your experience",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Stars(
                            rating = viewModel.rating,
                            size = 40.dp,
                            onClick = viewModel::onRatingChanged
                        )
                        OutlinedTextField(
                            value = viewModel.reviewText,
                            onValueChange = viewModel::onTextChanged,
                            label = { Text("Your review (optional)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        viewModel.errorMessage?.let {
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            onClick = { viewModel.postReview(reservation.id) },
                            enabled = viewModel.rating > 0 &&
                                    !viewModel.isPosting,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Post review", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Reviews",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (reviews.isEmpty()) {
            item { Text("No written reviews yet.") }
        }

        items(reviews, key = { it.id }) { review ->
            ReviewCard(review, viewModel.photoFor(review.entrantId)) }
    }
}

/**
 * A row of five stars.
 *
 * @param rating how many stars are filled in.
 * @param size the size of each star.
 * @param onClick called with the tapped star number, or null if the stars are display only.
 */
@Composable
private fun Stars(rating: Int, size: Dp, onClick: ((Int) -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = if (onClick != null) "Rate $i" else null,
                tint = if (i <= rating) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .size(size)
                    .then(if (onClick != null) Modifier.clickable { onClick(i) } else Modifier)
            )
        }
    }
}

/**
 * One posted review: photo, name, date, stars and text.
 *
 * @param review the review to show.
 * @param photo the reviewer's profile picture, or "" if they don't have one.
 */
@Composable
private fun ReviewCard(review: Review, photo: String) {
    val name = review.entrantName.ifBlank { "Anonymous" }
    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically){
                ReviewerPicture(name, photo)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(name, fontWeight = FontWeight.Bold)
                    Text(
                        appDateFormat("MMM d, yyyy").format(review.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Stars(rating = review.rating, size = 16.dp)
            if (review.text.isNotBlank()) {
                Text(review.text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * Round profile picture, or the reviewer's initials if there isn't one.
 *
 * @param name the reviewer's name, used for the initials.
 * @param photo the Base64 profile picture, or "".
 */
@Composable
private fun ReviewerPicture(name: String, photo: String) {
    val initials = name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
    val image = remember(photo) {
        if (photo.isBlank()) null else decodeBase64Image(photo)
    }

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (image != null) {
            AsyncImage(
                model = image,
                contentDescription = "Photo of $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(initials, fontWeight = FontWeight.Bold)
        }
    }
}
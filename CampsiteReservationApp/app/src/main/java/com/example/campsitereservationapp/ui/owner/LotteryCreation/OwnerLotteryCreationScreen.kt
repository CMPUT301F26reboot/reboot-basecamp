/**
 * This file contains the UI Screen for the Owner Lottery Creation Screen
 *
 * AI Reference: AI Use Logs - Jacob/Claude-Chat-Log_2026-11-03_OwnerLotteryCreation.md
 * AI Reference: AI Use Logs - Jacob/Claude-Chat-Log_2026-11-04_OwnerLotteryCreationScreen.md
 * AI Reference: AI Use Logs - Jacob/Claude-Chat-Log_2026-11-04_OwnerLotteryCreationP2.md
 */
package com.example.campsitereservationapp.ui.owner

import com.example.campsitereservationapp.utils.endOfDay
import com.example.campsitereservationapp.utils.toDayOnly
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campsitereservationapp.AppUI.DatabaseComponents.Documents.Listing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.mutableIntStateOf
import com.example.campsitereservationapp.ui.components.formatDateRange
import com.example.campsitereservationapp.ui.components.nextDateRange
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.window.PopupProperties
import com.example.campsitereservationapp.ui.components.BackButtonAndHeaderScreenComponent
import com.example.campsitereservationapp.ui.components.CustomDialogScreenComponent
import com.example.campsitereservationapp.ui.components.InputDateScreenComponent
import com.example.campsitereservationapp.ui.components.IntInputScreenComponent
import com.example.campsitereservationapp.utils.decodeBase64Image
import java.util.Date
import com.example.campsitereservationapp.ui.theme.PillShape
import androidx.compose.material.icons.filled.Check
import com.example.campsitereservationapp.ui.components.datesBetween
import com.example.campsitereservationapp.ui.components.StatusBadge

/**
 * Creates a new lottery, or edits an existing one when [lotteryId] is given. In edit mode the
 * form starts filled with the lottery's values, a summary card is shown at the top, and a Danger
 * section below the fields lets the owner cancel the lottery.
 * @param onCreate event call after the lottery is created or saved and the dialog is closed
 * @param ownerID the device ID of the owner, used to list only their campsites
 * @param lotteryId the lottery to edit, or null to create a new one
 * @param onCancelled event call after the lottery has been cancelled
 */
@Composable
fun OwnerLotteryCreationScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onCreate: () -> Unit = {},
    ownerID: String,
    lotteryId: String? = null,
    onCancelled: () -> Unit = {},
    viewModel: OwnerLotteryCreationViewModel = viewModel()
){
    var lotteryDates by remember { mutableStateOf(listOf<Date>()) }
    val dates = remember  {mutableStateListOf<Date>()}
    var selectedListingIDs by remember { mutableStateOf(listOf<String>()) }
    var winnersToDraw by remember { mutableIntStateOf(0) }
    var waitlistCap by remember { mutableIntStateOf(0) }
    var showCreatedDialog by remember { mutableStateOf(false) }
    var showFailedDialog by remember { mutableStateOf(false) }
    var lotteryName by remember { mutableStateOf("") }
    var showCancelDialog by remember { mutableStateOf(false) }
    var showCancelFailedDialog by remember { mutableStateOf(false) }
    var isCancelling by remember { mutableStateOf(false) }
    var prefilled by remember { mutableStateOf(false) }

    val isEditing = lotteryId != null
    val editingLottery = lotteryId?.let { viewModel.getLottery(it) }
    val enrolled = editingLottery?.let(::enrolledCount) ?: 0

    LaunchedEffect(editingLottery) {
        if (!prefilled && editingLottery != null) {
            lotteryName = editingLottery.title
            lotteryDates = datesBetween(editingLottery.start, editingLottery.end)
            dates.clear()
            dates.addAll(editingLottery.dates.sorted())
            selectedListingIDs = editingLottery.campsiteIDs + editingLottery.pendingCampsiteIDs
            winnersToDraw = editingLottery.lotteryWinners ?: 0
            waitlistCap = editingLottery.waitlistCapacity ?: 0
            prefilled = true
        }
    }

    val ownerListings = viewModel.getOwnerListings(ownerID)
    val selectedListings = ownerListings.filter { it.id in selectedListingIDs }
    val otherListings = viewModel.getOtherOwnersListings(ownerID)
    val invitedListings = otherListings.filter { it.id in selectedListingIDs }
    val acceptedIDs = editingLottery?.campsiteIDs.orEmpty()
    // Campsites entrants can see: the owner's own, plus invited ones already accepted.
    val lotteryListings = selectedListings + invitedListings.filter { it.id in acceptedIDs }
    val pendingInvites = invitedListings.filter { it.id !in acceptedIDs }

    val lotteryEnd = lotteryDates.maxOrNull()
    val blockedBookingDays = lotteryEnd?.let { blockedBookingDays(it) }.orEmpty()

    val canCreate = lotteryEnd != null &&
            selectedListings.isNotEmpty() &&
            dates.isNotEmpty() &&
            bookingStartsAfterLottery(dates, lotteryEnd) &&
            winnersToDraw > 0 &&
            winnersToDraw < waitlistCap &&
            waitlistCap >= enrolled &&
            (!isEditing || prefilled) &&
            !isCancelling

    Scaffold(modifier = modifier) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            BackButtonAndHeaderScreenComponent(
                title = if (isEditing) "Edit Lottery Details" else "Create Lottery",
                subHeader = if (isEditing) "Update your lottery, or cancel it below."
                    else "Choose your campsites and lottery dates.",
                onBack = onBack
            )

            if (editingLottery != null) {
                LotterySummaryCard(lottery = editingLottery, campsites = lotteryListings)
            }

            // Input lottery title:
            OutlinedTextField(
                value = lotteryName,
                onValueChange = { lotteryName = it },
                placeholder = { Text("Lottery Title") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )



            //lottery start and end dates
            InputDateScreenComponent(
                title = "Lottery dates",
                subheader = "Set when the lottery starts and ends.",
                infoDescription = "These dates apply to all selected campsites.",
                dates = lotteryDates,
                onSelection = { day ->
                    lotteryDates = nextDateRange(lotteryDates, day)
                    // A new lottery end can overlap booking days chosen before
                    if (!bookingStartsAfterLottery(dates, lotteryDates.max())) dates.clear()
                },
                modifier = Modifier.fillMaxWidth()
            )

            //campsites
            ListingDropDownSelection(
                title = "Campsites",
                subHeader = "Select one or more of your campsites.",
                listingsHeader = "Selected campsites",
                listings = ownerListings,
                selectedListings = selectedListings,
                onSelect = { selectedListingIDs = selectedListingIDs + it.id },
                onRemove = { selectedListingIDs = selectedListingIDs - it.id },
                modifier = Modifier
            )

            //other owners' campsites, invited until their owner accepts
            ListingDropDownSelection(
                title = "Invite other campsites",
                subHeader = "Optional. Other owners' campsites join once their owner accepts.",
                listingsHeader = "Invited campsites",
                listings = otherListings,
                selectedListings = invitedListings,
                onSelect = { selectedListingIDs = selectedListingIDs + it.id },
                onRemove = { selectedListingIDs = selectedListingIDs - it.id },
                statusLabel = { listing ->
                    when {
                        listing.id in acceptedIDs -> "Joined"
                        isEditing && listing.id in editingLottery?.pendingCampsiteIDs.orEmpty() -> "Invite pending"
                        else -> "Will be invited"
                    }
                },
                modifier = Modifier
            )

            //availability, one input for all campsites, stored in Lottery.dates
            InputDateScreenComponent(
                title = "Availability for all campsites",
                subheader = "Booking days start after the lottery ends.",
                dates = dates,
                removedDates = blockedBookingDays,
                enabled = lotteryEnd != null,
                disabledText = "Choose the lottery dates first",
                onSelection = { day ->
                    val newDates = nextDateRange(dates, day)
                    dates.clear()
                    dates.addAll(newDates)
                },
                modifier = Modifier.fillMaxWidth()
            )

            //lottery quotas
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column {
                        Text(
                            text = "Lottery quotas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Set the number of winners and the waitlist capacity.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IntInputScreenComponent(
                        title = "Winners to Draw",
                        num = winnersToDraw,
                        onNumChange = { winnersToDraw = it }
                    )
                    IntInputScreenComponent(
                        title = "Waitlist Capacity Cap",
                        subHeader = if (isEditing) "Maximum entrants allowed ($enrolled enrolled)"
                            else "Maximum entrants allowed",
                        num = waitlistCap,
                        onNumChange = { waitlistCap = it }
                    )
                }
            }

            if (editingLottery != null) {
                CancelLotterySection(
                    enrolledCount = enrolled,
                    onCancelClick = { showCancelDialog = true },
                    enabled = !isCancelling
                )
            }

            //create button
            Button(
                onClick = {
                    val (campsiteIDs, pendingIDs) = splitCampsites(
                        ownIDs = selectedListings.map { it.id },
                        invitedIDs = invitedListings.map { it.id },
                        acceptedIDs = acceptedIDs
                    )
                    if (lotteryId != null) {
                        viewModel.updateLottery(
                            lotteryId = lotteryId,
                            title = lotteryName,
                            dates = dates.toList(),
                            start = lotteryDates[0],
                            end = lotteryDates[lotteryDates.lastIndex].endOfDay(),
                            campsiteIDs = campsiteIDs,
                            winnersToDraw = winnersToDraw,
                            waitlistCap = waitlistCap,
                            onSuccess = { showCreatedDialog = true },
                            onFailure = { showFailedDialog = true },
                            pendingCampsiteIDs = pendingIDs
                        )
                    } else {
                        viewModel.createAndAddLottery(
                            title = lotteryName,
                            dates = dates.toList(),
                            start = lotteryDates[0],
                            end = lotteryDates[lotteryDates.lastIndex].endOfDay(),
                            campsiteIDs = campsiteIDs,
                            winnersToDraw = winnersToDraw,
                            waitlistCap = waitlistCap,
                            onSuccess = { showCreatedDialog = true},
                            onFailure = { showFailedDialog = true},
                            ownerID = ownerID,
                            invitedCampsiteIDs = pendingIDs
                        )
                    }
                },
                enabled = canCreate,
                shape = PillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Icon(if (isEditing) Icons.Filled.Check else Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isEditing) "Save Changes" else "Create", fontWeight = FontWeight.Bold)
            }
        }
    }

    //popup dialog on successful or failure on listing addition
    if (showCreatedDialog) {
        val names = lotteryListings.joinToString(" and ") { it.name }
        val end = lotteryDates[lotteryDates.lastIndex]
        val inviteNote = when (pendingInvites.size) {
            0 -> ""
            1 -> " 1 invited campsite joins once its owner accepts."
            else -> " ${pendingInvites.size} invited campsites join once their owners accept."
        }
        CustomDialogScreenComponent(
            onDismissRequest = {
                showCreatedDialog = false
                onCreate()
            },
            title = if (isEditing) "Changes saved" else "Lottery created",
            description = (if (isEditing) "Your lottery for $names has been updated."
                else "Your lottery for $names is live. " +
                    "Campers can enter until ${formatDateRange(listOf(end))}.") + inviteNote
        )
    } else if (showFailedDialog)
     {
        CustomDialogScreenComponent(
            onDismissRequest = {
                showFailedDialog = false
            },
            title = if (isEditing) "Couldn't save changes" else "Lottery creation Failed",

        )
    } else if (showCancelDialog && lotteryId != null) {
        CancelLotteryDialog(
            lotteryTitle = lotteryName,
            enrolledCount = enrolled,
            onConfirm = {
                showCancelDialog = false
                isCancelling = true
                viewModel.cancelLottery(
                    lotteryId = lotteryId,
                    onSuccess = onCancelled,
                    onFailure = {
                        isCancelling = false
                        showCancelFailedDialog = true
                    }
                )
            },
            onDismiss = { showCancelDialog = false }
        )
    } else if (showCancelFailedDialog) {
        CustomDialogScreenComponent(
            onDismissRequest = { showCancelFailedDialog = false },
            title = "Couldn't cancel the lottery",
            description = "Please try again."
        )
    }
}



//==================================================================================================
//============================Components Specific to this Screen====================================
//==================================================================================================
/** Drop down selection for a list of <Listing>, then displays them below the dropdown
 * @param title optional bolded title string
 * @param subHeader optional grey subheader string
 * @param listingsHeader optional grey header shown above the selected listings
 * @param listings list of listings from owner ID
 * @param selectedListings listings that are currently selected
 * @param onSelect event call with the listing picked from the dropdown
 * @param onRemove event call with the listing whose x was clicked
 * @param statusLabel optional small label shown on each selected listing's card, e.g. "Invite pending"
 * @param modifier modifier of parent compose
 */
@Composable
fun ListingDropDownSelection(
    title: String? = null,
    subHeader: String? = null,
    listingsHeader: String? = null,
    listings: List<Listing>,
    selectedListings: List<Listing>,
    onSelect: (Listing) -> Unit,
    onRemove: (Listing) -> Unit,
    statusLabel: (Listing) -> String? = { null },
    modifier: Modifier
){
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {

            //optional title and header
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (subHeader != null) {
                Text(
                    text = subHeader,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (title != null || subHeader != null) {
                Spacer(Modifier.height(12.dp))
            }

            //dropdown menu
            ListingDropDownMenu(
                listings = listings,
                selectedListings = selectedListings,
                onSelect = onSelect
            )

            //optional listings header
            if (listingsHeader != null && selectedListings.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = listingsHeader,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            //listing cards
            selectedListings.forEach { listing ->
                Spacer(Modifier.height(8.dp))
                ListingCard(
                    listing = listing,
                    onDelete = { onRemove(listing) },
                    statusLabel = statusLabel(listing),
                    modifier = Modifier
                )
            }
        }
    }
}
/**Cards shown under Selected Campsites,
 * @param listing listing of <Listing> object to be shown
 * @param onDelete event call after clicking x in top right of card
 * @param statusLabel optional small badge under the name, e.g. "Joined" or "Invite pending"
 * @param modifier modifier from parent compose
 */
@Composable
fun ListingCard(
    listing: Listing,
    onDelete: () -> Unit,
    statusLabel: String? = null,
    modifier: Modifier
){
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(8.dp)) {
            AsyncImage(
                model = decodeBase64Image(listing.photoUrls.firstOrNull()),
                contentDescription = "Photo of ${listing.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(76.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )

            Spacer(Modifier.width(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = listing.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                ListingDetail(
                    icon = Icons.Outlined.LocationOn,
                    text = listing.address
                )
                ListingDetail(
                    icon = Icons.Outlined.Person,
                    text = "Up to ${listing.maxOccupancy} guests"
                )
                if (statusLabel != null) {
                    StatusBadge(
                        text = statusLabel,
                        containerColor = if (statusLabel == "Joined") MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (statusLabel == "Joined") MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Icon(
                Icons.Filled.Close,
                contentDescription = "Remove ${listing.name}",
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onDelete)
            )
        }
    }
}

/** A small icon next to one line of listing detail text.
 * @param icon icon shown before the text
 * @param text detail text to show
 */
@Composable
private fun ListingDetail(
    icon: ImageVector,
    text: String
){
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


/** Searchable drop down of listings. Listings that are already selected are greyed out.
 * @param listings all listings that can be chosen
 * @param selectedListings listings that are already selected
 * @param onSelect event call with the listing that was clicked
 */
@Composable
fun ListingDropDownMenu(
    listings: List<Listing>,
    selectedListings: List<Listing>,
    onSelect: (Listing) -> Unit,
){
    var searchText by rememberSaveable { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }

    val filteredListings = listings.filter { it.name.contains(searchText, ignoreCase = true) }
    val expanded = menuOpen && filteredListings.isNotEmpty()

    // Opens the menu when the field is tapped.
    val fieldInteraction = remember { MutableInteractionSource() }
    val fieldPressed by fieldInteraction.collectIsPressedAsState()
    LaunchedEffect(fieldPressed) {
        if (fieldPressed) {
            menuOpen = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val menuWidth = maxWidth
        Box {
            OutlinedTextField(
                value = searchText,
                onValueChange = {
                    searchText = it
                    menuOpen = true
                },
                placeholder = { Text("Search campsites by name") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    Icon(
                        if (expanded) Icons.Filled.KeyboardArrowUp
                        else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null
                    )
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                interactionSource = fieldInteraction,
                modifier = Modifier.fillMaxWidth()
            )

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { menuOpen = false },
                // Not focusable, so the keyboard stays on the field while typing.
                properties = PopupProperties(focusable = false),
                modifier = Modifier.width(menuWidth)
            ) {
                filteredListings.forEach { listing ->
                    val isSelected = selectedListings.any { it.id == listing.id }

                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = listing.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = listing.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) Color.Unspecified
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            onSelect(listing)
                            searchText = ""
                            menuOpen = false
                        },
                        enabled = !isSelected,
                        modifier = if (isSelected) {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }
    }
}

/**
 * Days the owner can't pick for booking: today through the last day of the lottery. Entrants book
 * only after the draw, which happens once the lottery ends.
 *
 * @param lotteryEnd the last day of the lottery.
 * @param today the current day, the first day blocked.
 */
internal fun blockedBookingDays(lotteryEnd: Date, today: Date = Date()): List<Date> =
    datesBetween(today, lotteryEnd)

/** True when every day in [bookingDays] falls after [lotteryEnd]. */
internal fun bookingStartsAfterLottery(bookingDays: List<Date>, lotteryEnd: Date): Boolean =
    bookingDays.all { it.toDayOnly().after(lotteryEnd.toDayOnly()) }

package com.example.utopia_campsite.owner

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 *
 * Determines whether a campsite is past its availability period
 * Compares the campsite's available end date against the current date
 *
 * @param campsite: the campsite whose availability date is being checked
 * @return true if the campsite's availability has ended, false otherwise
 */
fun isPastCampsite(campsite: Campsites): Boolean {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    dateFormat.isLenient = false

    return try {
        val today = dateFormat.parse(dateFormat.format(Date()))!!
        val endDate = dateFormat.parse(campsite.availableEndDate)!!

        today.after(endDate)
    } catch (e: Exception) {
        false
    }
}

/**
 *
 * Determines the current registration or booking status of a campsite
 * Compares the current date against the campsite's registration and booking date ranges
 *
 * @param campsite: the campsite whose status is being determined
 * @return the campsite's current status, an invalid date or an empty string if neither period is active
 */
fun determineCampsiteStatus(campsite: Campsites): String {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    dateFormat.isLenient = false
    val today = dateFormat.parse(dateFormat.format(Date()))!!

    // Split registration and booking date ranges, handling edge case
    val registrationDates = campsite.registrationDate.split("-")
    val bookingDates = campsite.bookingDate.split("-")
    if (registrationDates.size != 2 || bookingDates.size != 2) {
        return "Invalid Dates"
    }

    // Convert strings into Date objects
    val registrationStart = dateFormat.parse(registrationDates[0].trim())
    val registrationEnd = dateFormat.parse(registrationDates[1].trim())
    val bookingStart = dateFormat.parse(bookingDates[0].trim())
    val bookingEnd = dateFormat.parse(bookingDates[1].trim())
    // Campsites made before available dates were saved have them empty, which can't be parsed
    val availableEndDate = try {
        dateFormat.parse(campsite.availableEndDate)
    } catch (e: Exception) {
        null
    }

    if (registrationStart == null || registrationEnd == null ||
        bookingStart == null || bookingEnd == null) {
        return "Invalid Dates"
    }

    // Determine current status
    if (!today.before(registrationStart) &&
        !today.after(registrationEnd)) {
        return "Registration Period"
    }
    else if (!today.before(bookingStart) &&
        !today.after(bookingEnd)) {
        return "Booking Period"
    }
    else if (availableEndDate != null && today.after(availableEndDate)) {
        return "Not Active(Last active at: ${campsite.availableStartDate} to ${campsite.availableEndDate})"  //a campsite is in past reservations
    }
    else {
        return "" // Returning nothing as this campsite is not applicable to have a status string
    }
}
/**
 * Displays the owner's campsite listings with search and filtering functionality
 * Retrieves campsites belonging to the owner from the repository
 * Separates campsites into active, past, and canceled reservation tabs
 * Allows the owner to view campsite details, waitlists, and booked spots
 * @param modifier: modifier used to customize the screen's layout
 * @param owner: the owner whose campsite listings are displayed
 * @param onCampsiteClick: callback function called when a campsite is selected
 * @param onFilterClick: callback function called when the filter button is clicked
 * @param onWaitListClick: callback function called when the view waitlist button is clicked
 * @param onViewUsersBookedClick : callback function called when the view users booked is clicked in past reservation tab campsites
 * @param onBookedSpotsClick: callback function called when the view booked spots button is clicked
 * @param onHostSharedLotteryClick: callback function called when the host-with-other-owners button is clicked (US 02.04.02)
 * @param onInviteClick: callback function called with a shared lottery's ID when one of the owner's invites is clicked (US 02.04.02)
 * @param onRegisterClick called when the owner chooses to register a campsite
 * @param onMultipleLotteryScreen called when creating a combined lottery
 */
@Composable
fun OwnerCampsiteListScreen(
    modifier: Modifier,
    owner: Owner,
    onCampsiteClick: (Campsites) -> Unit,
    onFilterClick: () -> Unit,
    onWaitListClick: (Campsites) -> Unit,
    onBookedSpotsClick: (Campsites) -> Unit,
    onViewUsersBookedClick: (Campsites) -> Unit,
    onRegisterClick: () -> Unit,
    onMultipleLotteryScreen: () -> Unit = {},
    onHostSharedLotteryClick: () -> Unit = {},
    onInviteClick: (String) -> Unit = {}
) {
    var invites by remember { mutableStateOf<List<Campsites>>(emptyList()) }
    // shared lotteries other owners invited this owner to (US 02.04.02)
    LaunchedEffect(owner.deviceID) {
        if (owner.deviceID.isNotBlank()) {
            SharedLotteryRepository().getInvitesFor(
                ownerId = owner.deviceID,
                onSuccess = { invites = it },
                onFailure = { exception ->
                    Log.e("OwnerCampsiteListScreen", "Error Loading Invites", exception)
                }
            )
        }
    }
    var campsites by remember { mutableStateOf<List<Campsites>>(emptyList()) }
    val repository = remember { CampsiteRepository() }
    var searchQuery by remember { mutableStateOf("") }
    var submittedQuery by remember{ mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Active Reservations", "Past Reservations", "Cancelled Reservations")
    var showQrScanner by remember { mutableStateOf(false) }
    var showQrFailedAlert by remember { mutableStateOf(false) }

    LaunchedEffect(owner.deviceID, owner.postedCampsitesId.toList()) {
        repository.getOwnerCampsites(
            owner = owner,
            onSuccess = { campsites = it },
            onFailure = { exception ->
                Log.e("OwnerCampsiteListScreen", "Error Loading Campsites", exception)
            }
        )
    }

    val selectedCampsites = when (selectedTab) {
        0 -> campsites.filter { !isPastCampsite(it) }
        1 -> campsites.filter { isPastCampsite(it) }
        else -> emptyList()
    }

    val searchedCampsites = selectedCampsites.filter {
        it.name.contains(submittedQuery, ignoreCase = true)
    }

    Column(modifier = modifier
        .fillMaxSize()
        .padding(16.dp)) {

        // Search Bar
        TextField(
            modifier = modifier.fillMaxWidth().padding(top = 16.dp),
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search") },
            leadingIcon = {
                IconButton(
                    onClick = {
                        submittedQuery = searchQuery
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Icon"
                    )
                }
            },
            trailingIcon = {
                Row {
                    IconButton(onClick = { showQrScanner = true }) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan QR Code"
                        )
                    }
                    IconButton(onClick = onFilterClick) {
                        Icon(
                            imageVector = Icons.Default.FilterAlt,
                            contentDescription = "Filter Icon"
                        )
                    }
                }
            },
            singleLine = true

        )

        if (showQrScanner) {
            Dialog(
                onDismissRequest = { showQrScanner = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    qrScanner(
                        onScanResult = { scannedText ->
                            showQrScanner = false
                            val matched = campsites.find { it.id == scannedText }
                            if (matched != null) {
                                onCampsiteClick(matched)
                            } else {
                                showQrFailedAlert = true
                            }
                        }
                    )
                    IconButton(
                        onClick = { showQrScanner = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .testTag("closeQrScanner")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Scanner",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        if (showQrFailedAlert) {
            AlertDialog(
                onDismissRequest = { showQrFailedAlert = false },
                title = { Text(text = "Error") },
                text = { Text("Campsite not found.") },
                confirmButton = {
                    TextButton(onClick = { showQrFailedAlert = false }) {
                        Text("Dismiss")
                    }
                }
            )
        }

        Spacer(modifier = modifier.padding(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Your Listings",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )

            Button(
                onClick = onRegisterClick
            ) {
                Text("Register Campsite")
            }
        }

        Spacer(modifier = Modifier.padding(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onMultipleLotteryScreen) {
                Text("Create shared lottery")
            }
            Button(onClick = onHostSharedLotteryClick) {
                Text("Host with other owners")
            }
        }

        // Invites from other owners to add a campsite to their shared lottery (US 02.04.02)
        LotteryInvitesSection(invites = invites, onInviteClick = onInviteClick)

        // Active, Past, Cancelled Reservations

        SecondaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 12.sp
                        )
                    }
                )
            }
        }

        // Campsite List
        if (selectedTab == 2) {
            CampsiteCancelledReservationsScreen(owner = owner)
        } else if (searchedCampsites.isEmpty()) {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("No campsites found")
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = searchedCampsites,
                    key = { it.id }
                ) { campsite ->

                    val status = determineCampsiteStatus(campsite)
                    OwnerCampsiteCard(
                        modifier = modifier,
                        campsite = campsite,
                        status = status,
                        buttonText = when (status) {
                            "Registration Period" -> "View Waitlist"
                            "Booking Period" -> "View Booked Slots"
                            "Not Active(Last active at: ${campsite.availableStartDate} to ${campsite.availableEndDate})" -> "View Users Booked"
                            else -> "View Details"
                        },
                        onActionClick = {
                            when (status) {
                                "Registration Period" -> onWaitListClick(campsite)
                                "Booking Period" -> onBookedSpotsClick(campsite)
                                "Not Active(Last active at: ${campsite.availableStartDate} to ${campsite.availableEndDate})" -> onViewUsersBookedClick(campsite)
                                else -> onCampsiteClick(campsite)
                            }
                        },
                        onCampsiteClick = {
                            onCampsiteClick(campsite)
                        }
                    )

                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 *
 * Displays an individual campsite's information within the owner's listing screen
 * Shows the campsite name, status, image placeholder, and description
 * Provides buttons to view campsite details and perform status-specific actions
 *
 * @param modifier: modifier used to customize the campsite card's layout
 * @param campsite: the campsite whose information is displayed
 * @param status: the current registration or booking status of the campsite
 * @param buttonText: the text displayed on the campsite's action button
 * @param onActionClick: callback function called when the action button is clicked
 * @param onCampsiteClick: callback function called when the campsite name is selected
 */
@Composable
fun OwnerCampsiteCard(
    modifier: Modifier,
    campsite: Campsites,
    status: String,
    buttonText: String,
    onActionClick: () -> Unit,
    onCampsiteClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Clickable Text instead of a TextButton, so short names line up on the left;
        // the vertical padding keeps the 40dp height the TextButton had
        Text(
            text = campsite.name,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .testTag("ownerCampsiteName")
                .clickable(onClick = onCampsiteClick)
                .padding(vertical = 8.dp)
        )

        Text(
            text = "Status: $status",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.testTag("ownerCampsiteStatus")
        )

        Spacer(modifier = modifier.height(8.dp))

        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Placeholder for campsite image
            Icon(
                imageVector = Icons.Default.Image,
                contentDescription = "Campsite image",
                modifier = modifier.size(42.dp)
            )

            Text(
                text = campsite.description,
                fontSize = 12.sp,
                maxLines = 3,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier.weight(1f)
            )
        }

        Spacer(modifier = modifier.height(8.dp))

        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Button(
                modifier = Modifier.testTag("ownerCampsiteActionButton"),
                onClick = onActionClick,
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 4.dp
                )
            ) {
                Text(
                    text = buttonText,
                    fontSize = 11.sp
                )
            }
        }
    }
}

/**
 *
 * Provides an Android Studio preview of the owner's campsite listing screen
 * Uses a sample owner and empty callback functions for preview purposes
 */
@Preview(showBackground = true)
@Composable
fun OwnerCampsiteListScreenPreview() {
    OwnerCampsiteListScreen(
        modifier = Modifier,
        owner = Owner(
            postedCampsitesId = mutableListOf(),
            deviceID = "",
            photoUrl = null,
            email = "",
            firstName = "",
            lastName = "",
            notificationsEnabled = false,
            phone = "",
            policyViolated = false
        ),
        onCampsiteClick = {},
        onFilterClick = {},
        onWaitListClick = {},
        onBookedSpotsClick = {},
        onViewUsersBookedClick = {},
        onRegisterClick = {}
    )
}
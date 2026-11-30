/**
 * Owner details UI for US 02.01.04, based on the owner-specific Figma view.
 */

package com.example.utopia_campsite.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.utopia_campsite.user.UserRepository
import com.google.firebase.auth.FirebaseAuth

/**
 * Displays the selected campsite's details and switches to the editing form
 * when the owner clicks "Edit campsite".
 *
 * Implements US 02.01.04 and provides access to US 02.01.03.
 * Updates the displayed details only after saving succeeds.
 *
 * @param campsite the selected campsite whose details are displayed
 * @param onBack called when the owner clicks the Back button
 * @param onSave called with the edited campsite and a completion callback;
 *               the caller saves the changes and invokes the callback with
 *               null on success or an error message on failure
 * @param canEdit false hides the edit buttons, e.g. for an owner who joined
 *                someone else's shared lottery (US 02.04.02)
 * @param onInviteOwners when not null, shows an "Invite owners" button for the
 *                       host of a shared lottery (US 02.04.02)
 */

@Composable
fun CampsiteScreens(
    campsite: Campsites,
    onBack: () -> Unit,
    onSave: (Campsites, (String?) -> Unit) -> Unit,
    onSaveLottery: (Campsites, (String?) -> Unit) -> Unit,
    canEdit: Boolean = true,
    onInviteOwners: (() -> Unit)? = null
) {
    // Switch between the details screen and the editing form.
    var editing by rememberSaveable(campsite.id) { mutableStateOf(false) }
    var editingLottery by rememberSaveable(campsite.id) { mutableStateOf(false) }
    var lotteryError by remember { mutableStateOf<String?>(null) }
    var showNotificationDialog by remember { mutableStateOf(false)}
    var showQrCode by remember { mutableStateOf(false) }

    // Keep the displayed details updated after a successful save.
    var displayedCampsite by remember(campsite) { mutableStateOf(campsite) }
    if (editingLottery) {
        Column {
            TextButton(onClick = { editingLottery = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                Text("Back")
            }

            lotteryError?.let { Text(it) }

            UpdateLotteryListingScreen(
                campsite = displayedCampsite,
                onSave = { updated ->
                    onSaveLottery(updated) { error ->
                        if (error == null) {
                            displayedCampsite = updated
                            editingLottery = false
                        } else {
                            lotteryError = error
                        }
                    }
                }
            )
        }
    } else if (editing) {
        EditCampsiteScreen(
            campsite = displayedCampsite,
            onCancel = { editing = false },
            onSave = { updated, finished ->
                onSave(updated) { error ->
                    // Close the editor only when saving succeeds.
                    if (error == null) {
                        displayedCampsite = updated
                        editing = false
                    }
                    // Pass the result back to the editor.
                    finished(error)
                }
            }
        )
    } else {
        // Display the campsite information in a scrollable column.
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                Text("Back")
            }

            Text("Campsite details")
            Text(
                text = displayedCampsite.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text("Address: ${displayedCampsite.address}")
            Text("Description: ${displayedCampsite.description}")
            Text("Maximum occupants: ${displayedCampsite.maximumOccupants}")
            Text("Lottery winners: ${displayedCampsite.lotteryWinners}")
            Text("Tags: ${displayedCampsite.tags.joinToString(", ")}")
            Text("Latitude: ${displayedCampsite.latitude}")
            Text("Longitude: ${displayedCampsite.longitude}")
            // Periods are saved as "start-end", e.g. 10/10/2026-20/10/2026.
            Text("Registration period: ${displayedCampsite.registrationDate.replace("-", " - ")}")
            Text("Booking period: ${displayedCampsite.bookingDate.replace("-", " - ")}")

            Text(
                "Available: ${displayedCampsite.availableStartDate}" +
                        " - ${displayedCampsite.availableEndDate}"
            )

            if (displayedCampsite.isSharedLottery()) {
                Text("Campsites in this shared lottery: ${displayedCampsite.campsiteIds.size}")
            }

            if (canEdit) {
                Button(onClick = { editing = true }) { Text("Edit campsite")}
                Button(onClick = { lotteryError = null
                        editingLottery = true
                    }
                ) {
                    Text("Edit Lottery")
                }
            } else {
                Text("Only the lottery's host can change its details or periods.")
            }

            onInviteOwners?.let { invite ->
                Button(onClick = invite) { Text("Invite owners") }
            }

            Button(
                onClick = {
                    showNotificationDialog = true
                }
            ) { Text("Send Notification") }

            Button(
                onClick = {
                    showQrCode = true
                }
            ) {
                Text("Generate QR Code")
            }

            if (showQrCode) {
                Dialog(
                    onDismissRequest = { showQrCode = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(350.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                qrGenerator(campsite.id)
                            }
                        }
                        IconButton(
                            onClick = { showQrCode = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close QR Code"
                            )
                        }
                    }
                }
            }

            if (showNotificationDialog) {
                var title by remember { mutableStateOf("") }
                var body by remember { mutableStateOf("") }
                var sending by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }
                var successMessage by remember { mutableStateOf<String?>(null) }

                AlertDialog(
                    onDismissRequest = { showNotificationDialog = false },
                    title = { Text("Send Notification to Waitlist") },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Title") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = body,
                                onValueChange = { body = it },
                                label = { Text("Message Body") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            error?.let { Text(it, color = Color.Red) }
                            successMessage?.let { Text(it, color = Color.Green) }
                        }
                    },
                    confirmButton = {
                        Button(
                            enabled = !sending,
                            onClick = {
                                if (title.isBlank() || body.isBlank()) {
                                    error = "Title and body cannot be blank."
                                    return@Button
                                }
                                sending = true
                                error = null

                                CampsiteRepository().getCampsite(
                                    campsiteId = displayedCampsite.id,
                                    onSuccess = { freshCampsite ->
                                        if (freshCampsite.lotteryWaitlist.isEmpty()) {
                                            sending = false
                                            error = "The lottery waitlist is empty."
                                            return@getCampsite
                                        }
                                        UserRepository().getUsers(
                                            onSuccess = { allUsers ->
                                                val recipients = allUsers.filter { it.deviceID in freshCampsite.lotteryWaitlist }
                                                NotificationRepository().send(
                                                    ownerId = FirebaseAuth.getInstance().currentUser?.uid ?: "",
                                                    campsiteId = freshCampsite.id,
                                                    title = title.trim(),
                                                    body = body.trim(),
                                                    recipients = recipients,
                                                    onSuccess = {
                                                        sending = false
                                                        successMessage = "Notification sent successfully!"
                                                    },
                                                    onFailure = { err ->
                                                        sending = false
                                                        error = "Failed to send: ${err.message}"
                                                    }
                                                )
                                            },
                                            onFailure = { e ->
                                                sending = false
                                                error = "Failed to load waitlist users: ${e.message}"
                                            }
                                        )
                                    },
                                    onFailure = { e ->
                                        sending = false
                                        error = "Failed to load campsite details: ${e.message}"
                                    }
                                )
                            }
                        ) {
                            Text(if (sending) "Sending..." else "Send")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            enabled = !sending,
                            onClick = { showNotificationDialog = false },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                        ) {
                            Text("Close")
                        }
                    }
                )
            }
        }
    }
}

/**
 * Shows a form pre-filled with the selected campsite's existing details.
 *
 * Implements US 02.01.03.
 * Validates required text, maximum occupancy, and geographic coordinates
 * before submitting changes. Preserves fields that are not being edited.
 * Disables the inputs and buttons while a save request is pending.
 *
 * @param campsite the existing campsite used to populate the input fields
 * @param onCancel called when the owner cancels editing without saving
 * @param onSave called with the updated campsite and a completion callback;
 *               the callback stops the saving state and supplies an error
 *               message if the save fails
 */

@Composable
private fun EditCampsiteScreen(
    campsite: Campsites,
    onCancel: () -> Unit,
    onSave: (Campsites, (String?) -> Unit) -> Unit
) {
    // Pre-fill the inputs and retain their values during screen recreation.
    var name by rememberSaveable(campsite.id) { mutableStateOf(campsite.name) }
    var address by rememberSaveable(campsite.id) { mutableStateOf(campsite.address) }
    var description by rememberSaveable(campsite.id) { mutableStateOf(campsite.description) }

    // Text fields require Strings, so convert numeric values to text.
    var occupancy by rememberSaveable(campsite.id) { mutableStateOf(campsite.maximumOccupants.toString()) }
    var tags by rememberSaveable(campsite.id) { mutableStateOf(campsite.tags.joinToString(", ")) }
    var latitude by rememberSaveable(campsite.id) { mutableStateOf(campsite.latitude.toString()) }
    var longitude by rememberSaveable(campsite.id) { mutableStateOf(campsite.longitude.toString()) }

    // Track the pending save request and any error message.
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Edit campsite")

        // Disable inputs while saving to prevent further changes.
        CampsiteInput("Name", name, !saving) { name = it }
        CampsiteInput("Address", address, !saving) { address = it }
        CampsiteInput("Description", description, !saving) { description = it }
        CampsiteInput("Maximum occupants", occupancy, !saving) { occupancy = it }
        CampsiteInput("Tags, separated by commas", tags, !saving) { tags = it }
        CampsiteInput("Latitude", latitude, !saving) { latitude = it }
        CampsiteInput("Longitude", longitude, !saving) { longitude = it }

        // Display an error only when a message exists.
        error?.let { Text(it) }

        Button(
            enabled = !saving,
            onClick = {
                // Convert numeric inputs safely; invalid text produces null.
                val number = occupancy.trim().toIntOrNull()
                val lat = latitude.trim().toDoubleOrNull()
                val lon = longitude.trim().toDoubleOrNull()

                // Check required fields, occupancy, and coordinate ranges.
                val validationError = when {
                    name.isBlank() || address.isBlank() ||
                            description.isBlank() ->
                        "Please enter a name, address and description."

                    number == null || number <= 0 ->
                        "Maximum occupants must be a positive whole number."

                    lat == null || !lat.isFinite() ||
                            lat !in -90.0..90.0 ->
                        "Latitude must be between -90 and 90."

                    lon == null || !lon.isFinite() ||
                            lon !in -180.0..180.0 ->
                        "Longitude must be between -180 and 180."

                    else -> null
                }

                if (validationError != null) {
                    error = validationError
                } else {
                    // Replace editable fields while preserving all other data.
                    val updated = campsite.copy(
                        name = name.trim(),
                        address = address.trim(),
                        description = description.trim(),
                        maximumOccupants = number!!,

                        // Convert comma-separated tags into a clean, unique list.
                        tags = tags.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinct(),

                        latitude = lat!!,
                        longitude = lon!!
                    )

                    saving = true
                    error = null

                    // Request saving and wait for the caller's result.
                    onSave(updated) { saveError ->
                        saving = false
                        error = saveError
                    }
                }
            }
        ) {
            Text(if (saving) "Saving..." else "Save changes")
        }

        // Cancel editing without submitting the changes.
        TextButton(
            enabled = !saving,
            onClick = onCancel,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
        ) {
            Text("Cancel")
        }
    }
}

/**
 * Shows one labelled text box using the available screen width.
 *
 * Displays the supplied value and reports text changes to the caller.
 * The caller is responsible for storing the updated value.
 *
 * @param label the label shown on the text box
 * @param value the current text displayed in the text box
 * @param enabled whether the owner can edit the text box
 * @param onChange called with the new text whenever the owner changes it
 */

@Composable
private fun CampsiteInput(
    label: String,
    value: String,
    enabled: Boolean,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    )
}
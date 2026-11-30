package com.example.utopia_campsite.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.utopia_campsite.owner.Campsites
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.ui.Alignment

/**
 * Displays a lottery winner's reservation opportunity.
 *
 * Implements:
 * - US 01.04.01: Display the remaining dates the winner can reserve.
 * - US 01.04.03: Allow the winner to decline their opportunity.
 *
 * This file handles the UI and temporary screen state. The caller supplies
 * the lottery result and available dates, and saves declines through
 * [onDecline]. This screen does not access Firebase directly.
 *
 * Decline flow:
 * 1. The user selects "Decline opportunity".
 * 2. A dialog asks the user to confirm.
 * 3. The screen calls [onDecline] and waits for its result.
 * 4. Success displays a confirmation message; failure displays an error
 *    and allows the user to try again.
 *
 * @param campsite The campsite associated with the lottery opportunity.
 * @param opportunityId Unique ID of this lottery invitation, rather than
 * just the campsite ID. A new invitation must have its own ID.
 * @param isWinner Whether the current user has an active winning opportunity.
 * @param availableDates Display-ready dates or date ranges that can still
 * be reserved. The caller must exclude unavailable or booked dates.
 * @param onBack Called when the user selects Back.
 * @param onDecline Suspended function that saves the decline for the supplied
 * opportunity ID. Returns null on success or an error message on failure.
 * The repository must verify the current user's ownership and eligibility.
 * @param isLoading Whether the caller is loading the opportunity.
 * @param loadError Error from loading the opportunity, or null if none.
 * @param campsiteOptions For a shared lottery (US 02.04.02), the campsites the
 * winner can still choose from. Empty for a normal campsite.
 * @param onChooseCampsite For a shared lottery, saves the winner's choice for the
 * given campsite ID. Returns null on success or an error message on failure.
 * When null, no choice is shown.
 * @param chosenCampsiteName The campsite the winner already chose, or null if none.
 * @param onAccept Saves the winner's reservation from the start date, end date, guest count
 * and whether they confirmed the campsite rules and app policy (US 02.11.01).
 * Returns null on success or an error message on failure. When null, no accept form is shown.
 */
@Composable
fun LotteryWinnerScreen(
    campsite: Campsites,
    opportunityId: String,
    isWinner: Boolean,
    availableDates: List<String>,
    onBack: () -> Unit,
    onDecline: suspend (String) -> String?,
    isLoading: Boolean = false,
    loadError: String? = null,
    campsiteOptions: List<Campsites> = emptyList(),
    onChooseCampsite: (suspend (String) -> String?)? = null,
    chosenCampsiteName: String? = null,
    onAccept: (suspend (String, String, Int, Boolean) -> String?)? = null
) {
    // Keep state separate for each campsite and lottery invitation.
    // Switching to another invitation resets this part of the UI.
    key(campsite.id, opportunityId) {
        // Controls whether the decline confirmation dialog is visible.
        var showConfirmation by remember { mutableStateOf(false) }
        // Prevents repeated submissions while saving is in progress.
        var declining by remember { mutableStateOf(false) }
        // Retains the successful decline state during screen recreation.
        // The database remains the source of truth when reopening the screen.
        var declined by rememberSaveable { mutableStateOf(false) }
        // Stores a decline error so the user can see it and retry.
        var declineError by remember { mutableStateOf<String?>(null) }
        // Shared lottery choice (US 02.04.02): the campsite the winner booked,
        // whether a choice is being saved, and any error from saving it.
        var chosenName by rememberSaveable { mutableStateOf(chosenCampsiteName) }
        var choosing by remember { mutableStateOf(false) }
        var chooseError by remember { mutableStateOf<String?>(null) }
        // Information entered by the winner.
        var startDate by rememberSaveable { mutableStateOf("") }
        var endDate by rememberSaveable { mutableStateOf("") }
        var guests by rememberSaveable { mutableStateOf("") }
        // US 02.11.01: the winner must confirm the rules and policy before accepting
        var policyRead by rememberSaveable { mutableStateOf(false) }

// Track the accept request and its result.
        var accepting by remember { mutableStateOf(false) }
        var accepted by rememberSaveable { mutableStateOf(false) }
        var acceptError by remember { mutableStateOf<String?>(null) }
        // Runs the suspend callback without blocking the UI.
        // The coroutine is cancelled when this part of the UI is removed.
        val scope = rememberCoroutineScope()

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(
                onClick = onBack,
                enabled = !declining && !accepting,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) {
                Text("Back")
            }

            Text(
                text = "Lottery result",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(campsite.name)

            // Show one screen state at a time.
            when {
                accepted -> {
                    Text("Reservation confirmed. View it in Current Reservations.")
                }
                declined -> { Text("You have declined this reservation opportunity.") }
                isLoading -> { Text("Loading your lottery opportunity...") }

                loadError != null -> {
                    Text(text = loadError, color = MaterialTheme.colorScheme.error)
                }

                chosenName != null -> {
                    Text("You won the lottery!")
                    Text("You booked $chosenName for ${campsite.bookingDate.replace("-", " - ")}.")
                }

                !isWinner || opportunityId.isBlank() -> {
                    Text("You do not have an active winning opportunity.")
                }

                onChooseCampsite != null -> {
                    // US 02.04.02: a shared lottery winner picks which campsite to stay at.
                    Text("You won the lottery!")
                    Text("Booking period: ${campsite.bookingDate.replace("-", " - ")}")
                    Text(
                        text = "Choose your campsite",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (campsiteOptions.isEmpty()) {
                        Text("All campsites in this lottery have been taken.")
                    }
                    campsiteOptions.forEach { option ->
                        Text("${option.name}\n${option.address}")
                        Button(
                            enabled = !choosing && !declining,
                            modifier = Modifier.testTag("choose_${option.id}"),
                            onClick = {
                                choosing = true
                                chooseError = null
                                scope.launch {
                                    try {
                                        val error = onChooseCampsite(option.id)
                                        if (error == null) chosenName = option.name else chooseError = error
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        chooseError = "Unable to book. Please try again."
                                    } finally {
                                        choosing = false
                                    }
                                }
                            }
                        ) {
                            Text(if (choosing) "Booking..." else "Stay here")
                        }
                    }
                    chooseError?.let { Text(text = it, color = MaterialTheme.colorScheme.error) }
                    declineError?.let { Text(text = it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        enabled = !declining && !choosing,
                        onClick = { showConfirmation = true }
                    ) {
                        Text(if (declining) "Declining..." else "Decline opportunity")
                    }
                }

                else -> {
                    Text("You won the lottery!")

                    // US 01.04.01:
                    // Display the remaining dates supplied by the caller.
                    Text(text = "Booking period",
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (availableDates.isEmpty()) {
                        Text("No booking period is available.")
                    } else {
                        availableDates.forEach { date ->
                            Text(date)
                        }
                    }
                    if (onAccept != null) {
                        Text("Availability is checked when you accept.")

                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text("Start date (DD/MM/YYYY)") },
                            enabled = !accepting && !declining,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            label = { Text("End date (DD/MM/YYYY)") },
                            enabled = !accepting && !declining,
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = guests,
                            onValueChange = { guests = it },
                            label = { Text("Number of guests") },
                            enabled = !accepting && !declining,
                            singleLine = true
                        )

                        // US 02.11.01: confirm the campsite rules and app policy before reserving
                        PolicyConfirmation(
                            checked = policyRead,
                            enabled = !accepting && !declining,
                            onCheckedChange = { policyRead = it }
                        )

                        acceptError?.let { message ->
                            Text(
                                text = message,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Button(
                            enabled = policyRead && !accepting && !declining,
                            onClick = {
                                val count = guests.toIntOrNull()

                                val validation = if (count == null) {
                                    "Enter a positive whole number of guests."
                                } else {
                                    validateMultipleLotteryChoice(
                                        startDate.trim(),
                                        endDate.trim(),
                                        campsite.bookingDate,
                                        count,
                                        campsite.maximumOccupants.toLong()
                                    )
                                }

                                if (validation != null) {
                                    acceptError = validation
                                } else if (count != null) {
                                    accepting = true
                                    acceptError = null

                                    scope.launch {
                                        try {
                                            val error = onAccept(
                                                startDate.trim(),
                                                endDate.trim(),
                                                count,
                                                policyRead
                                            )

                                            if (error == null) {
                                                accepted = true
                                            } else {
                                                acceptError = error
                                            }
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            acceptError =
                                                "Unable to save reservation. Please try again."
                                        } finally {
                                            accepting = false
                                        }
                                    }
                                }
                            }
                        ) {
                            Text(if (accepting) "Saving..." else "Accept Offer")
                        }
                    }

                    // Keep the opportunity visible after a failed decline.
                    declineError?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // US 01.04.03:
                    // Open a confirmation dialog before submitting a decline.
                    // Winners can decline even when no dates remain.
                    Button(
                        enabled = !declining && !accepting,
                        onClick = { showConfirmation = true }
                    ) {
                        Text(
                            if (declining) "Declining..."
                            else "Decline opportunity"
                        )
                    }
                }
            }
        }

        // Only display the dialog for an active, loaded opportunity.
        if (
            showConfirmation && isWinner && !declined &&
            !isLoading && loadError == null &&
            opportunityId.isNotBlank()
        ) {
            AlertDialog(
                // Tapping outside the dialog or pressing system Back
                // closes it without submitting a decline.
                onDismissRequest = { showConfirmation = false },

                title = {
                    Text("Decline opportunity?")
                },

                text = {
                    Text(
                        "You will give up this opportunity to reserve " +
                                "${campsite.name}."
                    )
                },

                confirmButton = {
                    TextButton(
                        enabled = !declining,
                        onClick = {
                            showConfirmation = false
                            declining = true
                            declineError = null

                            scope.launch {
                                try {
                                    // Ask the caller to persist the decline.
                                    // Do not mark it successful before saving.
                                    val error = onDecline(opportunityId)

                                    if (error == null) {
                                        declined = true
                                    } else {
                                        declineError = error
                                    }
                                } catch (cancelled: CancellationException) {
                                    // Preserve coroutine cancellation when
                                    // the user leaves this screen.
                                    throw cancelled
                                } catch (_: Exception) {
                                    // Handle unexpected failures and allow retry.
                                    declineError =
                                        "Unable to decline. Please try again."
                                } finally {
                                    // Restore controls after the request ends.
                                    declining = false
                                }
                            }
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text("Yes, decline")
                    }
                },

                dismissButton = {
                    TextButton(
                        // Close the dialog and keep the opportunity.
                        onClick = { showConfirmation = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text("Keep opportunity")
                    }
                }
            )
        }
    }
}

/**
 * Checkbox the winner ticks to confirm they have read the campsite rules and app policy
 * before their reservation is saved (US 02.11.01). Tapping the text also toggles it.
 * The app policy can be read from the Me tab of the profile.
 *
 * @param checked: whether the box is ticked
 * @param enabled: whether the box can be changed, false while saving
 * @param onCheckedChange: called with the new value when the box is toggled
 */
@Composable
internal fun PolicyConfirmation(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .testTag("policyCheckbox"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
        Text("I have read the campsite rules and the app policy.")
    }
} //end PolicyConfirmation

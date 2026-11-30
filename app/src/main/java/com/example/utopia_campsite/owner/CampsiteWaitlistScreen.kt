package com.example.utopia_campsite.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.utopia_campsite.user.User
import com.example.utopia_campsite.user.UserRepository

/**
 * Displays the entrants registered for a campsite's lottery waitlist.
 *
 * Retrieves each entrant's information from Firebase and displays
 * their name and email address. Also shows the total number of
 * registered entrants and an empty message when the waitlist is empty.
 *
 * @param campsite the campsite whose waitlist is displayed
 * @param onBack callback invoked when the Back button is pressed
 */
@Composable
fun CampsiteWaitlistScreen(
    campsite: Campsites,
    onBack: () -> Unit
) {
    var entrants by remember(campsite.id) { mutableStateOf<List<User>>(emptyList()) }
    var error by remember(campsite.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(campsite.id, campsite.lotteryWaitlist.toList()) {
        entrants = emptyList()
        error = null

        campsite.lotteryWaitlist.forEach { userId ->
            UserRepository().getUser(
                userId = userId,
                onSuccess = { user ->
                    entrants = entrants + user
                },
                onFailure = {
                    error = it.message ?: "Failed to load entrant."
                }
            )
        }
    }

    Column(modifier = Modifier.padding(16.dp)) {
        TextButton(onClick = onBack, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
            Text("Back")
        }

        Text(
            text = "Lottery Waitlist: ${campsite.name}",
            modifier = Modifier.testTag("waitlistTitle")
        )
        Text(
            text = "Total Entrants: ${campsite.lotteryWaitlist.size}",
            modifier = Modifier.testTag("waitlistEntrantCount")
        )

        HorizontalDivider()

        when {
            error != null -> Text(error!!)

            campsite.lotteryWaitlist.isEmpty() ->
                Text(
                    text = "No entrants have joined the waitlist.",
                    modifier = Modifier.testTag("waitlistEmptyMessage")
                )

            else -> LazyColumn {
                items(entrants, key = { it.deviceID }) { user ->
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "${user.firstName} ${user.lastName}",
                            modifier = Modifier.testTag("waitlistEntrantName")
                        )
                        Text(
                            text = user.email,
                            modifier = Modifier.testTag("waitlistEntrantEmail")
                        )

                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
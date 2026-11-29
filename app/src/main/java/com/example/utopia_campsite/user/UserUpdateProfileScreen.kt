/**
 * This is where the user will enter details to update

 */

package com.example.utopia_campsite.user

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.utopia_campsite.ui.theme.UtopiacampsiteTheme
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect

/**
 * This screen will allow the user to update their profile details.
 * @param user: the user to update
 * @param onSave: a callback function to save the updated user
 * @param onCancel: a callback function to cancel the update
 * @param onDeleteProfile: a callback function to delete the user's profile
 */

@Composable
fun UserUpdateProfileScreen(
    user: User,
    onSave: (User) -> Unit = {},
    onCancel: () -> Unit = {},
    onDeleteProfile: () -> Unit = {}
) {
    val context = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current

    fun hasNotificationPermission(): Boolean {
        return NotificationManagerCompat.from(context)
            .areNotificationsEnabled() &&
                (Build.VERSION.SDK_INT < 33 ||
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED)
    }

    var hasPermission by remember {
        mutableStateOf(hasNotificationPermission())
    }

    var notificationsEnabled by remember(user) {
        mutableStateOf(
            user.notificationsEnabled && hasNotificationPermission()
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = hasNotificationPermission()

        // Only enable the switch if permission was granted.
        notificationsEnabled = granted && hasPermission

        Log.d("FCM", "Notification permission: $hasPermission")
    }

// Check again when returning from Android Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = hasNotificationPermission()

                if (!hasPermission) {
                    notificationsEnabled = false
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }


    // Text fields start empty; the user's current values show as placeholders
    var firstName by remember(user) { mutableStateOf("") }
    var lastName by remember(user) { mutableStateOf("") }
    var email by remember(user) { mutableStateOf("") }
    var phone by remember(user) { mutableStateOf("") }
    var photoUrl by remember(user) { mutableStateOf("") }
    // Only the Clear button removes the photo; held until Apply so Cancel undoes it
    var photoCleared by remember(user) { mutableStateOf(false) }

    // Whether the "are you sure?" popup for deleting the profile is showing
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = firstName,
            onValueChange = { firstName = it },
            label = { Text("First name") },
            placeholder = { Text(user.firstName) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("firstNameTextField")
        )
        OutlinedTextField(
            value = lastName,
            onValueChange = { lastName = it },
            label = { Text("Last name") },
            placeholder = { Text(user.lastName) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lastNameTextField")
        )
        OutlinedTextField(
            value = photoUrl,
            onValueChange = { photoUrl = it },
            label = { Text("Photo URL") },
            placeholder = { Text(if (photoCleared) "" else user.photoUrl ?: "") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("photoUrlTextField")
        )
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            placeholder = { Text(user.email) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("emailTextField")
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone number") },
            placeholder = { Text(user.phone) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("phoneTextField")
        )


        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Notifications",
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = notificationsEnabled && hasPermission,
                onCheckedChange = { isChecked ->
                    if (!isChecked) {
                        notificationsEnabled = false
                    } else if (hasNotificationPermission()) {
                        hasPermission = true
                        notificationsEnabled = true
                    } else if (Build.VERSION.SDK_INT >= 33) {
                        permissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    } else {
                        // Notifications are blocked in Android Settings.
                        hasPermission = false
                        notificationsEnabled = false
                    }
                },
                modifier = Modifier.testTag("notificationsSwitch")
            )
        }


        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onSave(
                        user.copy(
                            // blank field = keep the existing value
                            firstName = firstName.ifBlank { user.firstName },
                            lastName = lastName.ifBlank { user.lastName },
                            photoUrl = photoUrl.ifBlank { if (photoCleared) "" else user.photoUrl },
                            email = email.ifBlank { user.email },
                            phone = phone.ifBlank { user.phone },
                            notificationsEnabled = notificationsEnabled
                        )
                    )
                },
                modifier = Modifier.testTag("applyChangesButton")
            ) { Text("Apply Changes") }

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancelButton"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
            ) { Text("Cancel") }
        }//end row

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { photoCleared = true; photoUrl = "" },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("clearProfilePictureButton")
            ) { Text("Clear Profile Picture") } // end button

            Button(
                onClick = { showDeleteDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("deleteProfileButton")
            ) { Text("Delete Profile") } //end button
        }
    }//end column



    // Ask for confirmation first, since deleting a profile can't be undone
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false }, // tapping outside cancels
            title = { Text("Delete profile?") },
            text = { Text("This will permanently delete your profile, your reservations and remove you from every lottery waitlist.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteProfile()
                    },
                    modifier = Modifier.testTag("confirmDeleteButton"),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancelDeleteButton"),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                ) { Text("Cancel") }
            }
        )
    } //end if showDeleteDialog
}

@Preview(showBackground = true)
@Composable
fun UserUpdateProfileScreenPreview() {
    val sampleUser = User(
        deviceID = "sample_device_id",
        photoUrl = "",
        email = "john.doe@example.com",
        firstName = "John",
        lastName = "Doe",
        notificationsEnabled = true,
        phone = "123-456-7890",
        currentReservations = mutableListOf(),
        pastReservations = mutableListOf()
    )
    UtopiacampsiteTheme {
        UserUpdateProfileScreen(user = sampleUser)
    }
}
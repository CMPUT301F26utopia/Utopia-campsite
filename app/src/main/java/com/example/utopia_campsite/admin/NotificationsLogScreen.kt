/**
 *Shows all notifications made by owner to a user
 *all notifications shows who created it and who
 * received it, with the contents and timestamp
 *  Utopia 03.08.01
*/
package com.example.utopia_campsite.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.utopia_campsite.owner.Notification
import com.example.utopia_campsite.owner.NotificationCard
import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.owner.allNotificationsScreen
import com.example.utopia_campsite.user.User

@Composable
fun NotificationsLogScreen(
    notifications: MutableList<Notification> ,
    userList: MutableList<User>,
    ownerList: MutableList<Owner>
) {

    Column(
        modifier = Modifier.fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        ) {
            Text(text = "All Notifications", fontWeight = FontWeight.Bold, fontSize = 24.sp)

        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(notifications) { notification ->
                AdminNotificationCard(
                    notification,
                    userList.find { it.deviceID == notification.recipientId },
                    ownerList.find { it.deviceID == notification.ownerId }
                )
            }
        }
    }
}

@Composable
fun AdminNotificationCard (
    notification: Notification,
    user: User?,
    owner: Owner?
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = notification.title,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            // Only shown if the recipient user was found
            user?.let {
                Text(
                    text = "To: ${it.firstName} ${it.lastName}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            // Only shown if the owner was found
            owner?.let {
                Text(
                    text = "From: ${it.firstName} ${it.lastName}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Text(text = notification.body)

            Text(
                text = "${notification.date} ${notification.time}",
                style = MaterialTheme.typography.bodySmall
            )

            Text(
                text = "Campsite ID: ${notification.campsiteId}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
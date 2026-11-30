/**
 displays all profiles in a list
 */
package com.example.utopia_campsite.admin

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.OnMultiWindowModeChangedProvider
import coil3.compose.AsyncImage
import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.owner.OwnerRepository
import com.example.utopia_campsite.owner.UserBookedSummaryRow
import com.example.utopia_campsite.user.User
import com.example.utopia_campsite.user.UserRepository
import com.example.utopia_campsite.user.UserReservationSummaryRow

@Composable
fun AllProfilesScreen(
    ownersList: MutableList<Owner>,
    usersList: MutableList<User>,
    adminsList: MutableList<User>) {

    val ownersListDisplayed = remember { mutableStateListOf<Owner>() }
    val usersListDisplayed = remember { mutableStateListOf<User>() }
    val adminsListDisplayed = remember { mutableStateListOf<User>() }

    //next 6 lines is copying all lists for ui display
    ownersListDisplayed.clear()
    ownersListDisplayed.addAll(ownersList)
    usersListDisplayed.clear()
    usersListDisplayed.addAll(usersList)
    adminsListDisplayed.clear()
    adminsListDisplayed.addAll(adminsList)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp) // Slightly tighter spacing for lists
    ) {
        items(ownersListDisplayed) { owner ->
           OwnerProfileSummaryRow(
               owner,
               onRemoveClick = {
                   ownersListDisplayed.remove(it) //updates ui
                   ownersList.remove(it) //remove owner locally
                   //code below deletes the owner in firebase
                   OwnerRepository().deleteOwner(
                       owner,
                       onSuccess = {},
                       onFailure = {}
                   )
               }
           )
        }

        items(usersListDisplayed) { user ->
            UserProfileSummaryRow(
                user,
                onRemoveClick = {
                    usersListDisplayed.remove(it) //updates ui
                    usersListDisplayed.remove(it) //remove user locally
                    // code below deletes the user in firebase
                    UserRepository().deleteUser(
                        user.deviceID,
                        onSuccess = {},
                        onFailure = {}
                    )
                }
            )
        }

        items(adminsListDisplayed) { admin ->
            AdminProfileSummaryRow(
                admin,
                onRemoveClick = {
                    adminsListDisplayed.remove(it) //updates ui
                    adminsListDisplayed.remove(it) //remove admin locally
                    //code below deletes the admin in firebase, also uses delete user since admin is saved in user collections
                    UserRepository().deleteUser(
                        admin.deviceID,
                        onSuccess = {},
                        onFailure = {}
                    )
                }
            )
        }
    } //end LazyColumn
} //end AllProfilesScreen

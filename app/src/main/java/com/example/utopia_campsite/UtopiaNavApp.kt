package com.example.utopia_campsite

import android.os.Build
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalContext
import com.example.utopia_campsite.user.UserUpdateProfileScreen
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

import com.example.utopia_campsite.admin.AdminCampsiteDetailScreen
import com.example.utopia_campsite.admin.AdminCampsiteListScreen
import com.example.utopia_campsite.admin.AdminCampsiteReviewsScreen
import com.example.utopia_campsite.admin.NotificationsLogScreen
import com.example.utopia_campsite.admin.AdminCampsiteRatingsScreen
import com.example.utopia_campsite.admin.AdminConversationListRoute
import com.example.utopia_campsite.admin.AdminConversationRoute
import com.example.utopia_campsite.admin.AdminImageScreen
import com.example.utopia_campsite.admin.AllProfilesScreen
import com.example.utopia_campsite.admin.BrowseProfileScreen

import com.example.utopia_campsite.auth.SignUpScreen
import com.example.utopia_campsite.auth.WelcomeScreen
import com.example.utopia_campsite.owner.CampsiteRepository
import com.example.utopia_campsite.owner.toOwner
import com.example.utopia_campsite.owner.CampsiteReservedUsersScreen
import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.owner.OwnerCampsiteListScreen
import com.example.utopia_campsite.owner.OwnerRepository
import com.example.utopia_campsite.user.CampsiteDetailsScreen
import com.example.utopia_campsite.user.CampsiteMapScreen
import com.example.utopia_campsite.user.User
import com.example.utopia_campsite.user.UserCampsiteFilterViewModel
import com.example.utopia_campsite.user.UserCampsiteListScreen
import com.example.utopia_campsite.user.UserFilterScreen
import com.example.utopia_campsite.user.UserFilterResultScreen
import com.example.utopia_campsite.user.UserProfileMeScreen
import com.example.utopia_campsite.user.UserProfileScreen
import com.example.utopia_campsite.user.UserNotificationsScreen
import com.example.utopia_campsite.user.UserRepository

import com.example.utopia_campsite.messaging.Conversation
import com.example.utopia_campsite.messaging.ChatRoute
import com.example.utopia_campsite.user.util.BottomNavigationBar
import com.example.utopia_campsite.owner.CampsiteScreens
import com.example.utopia_campsite.owner.CampsiteWaitlistScreen
import com.example.utopia_campsite.owner.RegisterCampsiteScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.example.utopia_campsite.user.LotteryWinnerScreen
import com.example.utopia_campsite.owner.MultipleLotteryScreen
import com.example.utopia_campsite.owner.AcceptInviteScreen
import com.example.utopia_campsite.owner.HostSharedLotteryScreen
import com.example.utopia_campsite.owner.InviteOwnersScreen
import com.example.utopia_campsite.owner.Notification
import com.example.utopia_campsite.owner.NotificationRepository
import com.example.utopia_campsite.owner.SharedLotteryRepository
import com.example.utopia_campsite.owner.SharedLotteryRules
import com.example.utopia_campsite.owner.isSharedLottery
import com.example.utopia_campsite.user.MultipleLotteryWinnerScreen
import com.example.utopia_campsite.user.acceptSingleLotteryOffer
/**
 * Defines the navigation routes between the application's screens
 * Initializes a shared campsite filtering ViewModel for the filter and results screens
 * Uses NavController to handle navigation between registered destinations
 */
@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun UtopiaNavApp() {
    var activeMode by remember { mutableStateOf<String?>(null) }

    val showUserNavigation = activeMode == "user"
    val showOwnerNavigation = activeMode == "owner"
    val showAdminNavigation = activeMode == "admin"

    // Tracks the authenticated user's role for admin switching
    var userRole by remember { mutableStateOf("user") }
    val navController = rememberNavController()

    // Initializing home screen routes and profile routes for navigation bar
    val homeScreenRoute = when {
        showUserNavigation -> "user/campsites"
        showOwnerNavigation -> "owner/campsites"
        showAdminNavigation -> "admin/campsites"
        else -> "user/campsites"
    }
    val profileScreenRoute = "user/profile" // For now, profile screen is set to already implemented user/profile route

    // Observing the current Screen
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    //change the route to the admin which shows all notifications created by owner to a user
    val notificationsScreenRoute = if (showAdminNavigation) "admin/allnotifications" else "user/notifications"
    val allProfilesRoute = "admin/allprofiles"
    val showBottomNavigationBar = currentRoute == homeScreenRoute || currentRoute == profileScreenRoute || currentRoute == notificationsScreenRoute || currentRoute == allProfilesRoute


    val filterViewModel: UserCampsiteFilterViewModel = viewModel() // Shared instance of filter-view-model for filter screens
    val userRepository = remember { UserRepository() }
    val ownerRepository = remember { OwnerRepository() }
    val currentUser = FirebaseAuth.getInstance().currentUser
    val startPage = if (currentUser != null) "role_loading" else "welcome"
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(currentUser?.uid) {
        val uid = currentUser?.uid ?: return@LaunchedEffect

        fun openHome(role: String) {
            // rotated before the profile loaded: this screen is gone, the new one opens the home page
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) return
            userRole = role
            activeMode = role

            val destination = when (role) {
                "owner" -> "owner/campsites"
                "admin" -> "admin/campsites"
                else -> "user/campsites"
            }

            navController.navigate(destination) {
                popUpTo("role_loading") {
                    inclusive = true
                }
            }
        }

        userRepository.getUser(
            userId = uid,
            onSuccess = { user ->
                openHome(user.role.lowercase())
            },
            onFailure = {
                ownerRepository.getOwner(
                    ownerId = uid,
                    onSuccess = {
                        openHome("owner")
                    },
                    onFailure = {
                        if (lifecycleOwner.lifecycle.currentState != Lifecycle.State.DESTROYED) { // same as in openHome
                            navController.navigate("welcome") {
                                popUpTo("role_loading") {
                                    inclusive = true
                                }
                            }
                        }
                    }
                )
            }
        )
    }

    Scaffold(
        bottomBar = {
            if (showBottomNavigationBar) {
                BottomNavigationBar(
                    navController = navController,
                    homeScreenRoute = homeScreenRoute,
                    profileScreenRoute = profileScreenRoute,
                    notificationsScreenRoute = notificationsScreenRoute,
                    adminAllProfilesRoute = allProfilesRoute,
                    onSwitchRole = if (userRole == "admin") { newRole ->
                        if (newRole in listOf("user", "owner", "admin")) {
                            activeMode = newRole
                            navController.navigate("$newRole/campsites") { popUpTo(navController.graph.id) {
                                    inclusive = true
                                }
                            }
                        }
                    } else null
                )
            }
        }
    ) { innerPadding ->
        NavHost(navController = navController, startDestination = startPage, modifier = Modifier.padding(innerPadding)) {
            // ================================================================================================================================================================================
            // AUTHENTICATION ROUTES
            // ================================================================================================================================================================================

            composable("role_loading") {
                CircularProgressIndicator()
            }

            composable("welcome") {
                WelcomeScreen(
                    modifier = Modifier,
                    onSignUp = { navController.navigate("sign_up") }
                )
            }

            composable("sign_up") {
                SignUpScreen(
                    modifier = Modifier,
                    navController = navController,
                    onAccountCreated = { role ->
                        userRole = role
                        activeMode = role

                        val destination = when (role) {
                            "owner" -> "owner/campsites"
                            else -> "user/campsites"
                        }

                        navController.navigate(destination) {
                            popUpTo("sign_up") {
                                inclusive = true
                            }
                        }
                    }
                )
            }

            // ================================================================================================================================================================================
            // USER ROUTES
            // ================================================================================================================================================================================

            composable("user/campsites") {
                UserCampsiteListScreen(
                    filterViewModel = filterViewModel,
                    onFilterClick = { navController.navigate("user/filter") },
                    navController = navController
                )
            }

            composable("user/campsite/{campsiteId}") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsites(
                        onSuccess = { campsites ->
                            val found = campsites.find { it.id == campsiteId }
                            if (found != null) campsite = found else loadFailed = true
                        },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                when {
                    campsite != null -> CampsiteDetailsScreen(
                        campsite = campsite!!,
                        onBack = { navController.popBackStack() },
                        onViewMap = { navController.navigate("campsite/${campsite!!.id}/map") },
                        onPostReview = { reviewText, onSuccess, onFailure ->
                            CampsiteRepository().addReview(
                                campsiteId = campsite!!.id,
                                reviewText = reviewText,
                                onSuccess = { review ->
                                    // show the new review right away without reloading from firebase
                                    campsite = campsite?.let { it.copy(reviews = it.reviews + review) }
                                    onSuccess()
                                },
                                onFailure = onFailure
                            )
                        },
                        onSubmitRating = { rating, onSuccess, onFailure ->
                            CampsiteRepository().addRating(
                                campsiteId = campsite!!.id,
                                rating = rating,
                                onSuccess = {
                                    // Update the displayed average after Firebase succeeds and put the user as a map, and the rating they gave as the value
                                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                                    if (uid != null) {
                                        campsite = campsite?.let {
                                            it.copy(ratings = it.ratings + (uid to rating))
                                        }
                                    }
                                    onSuccess()
                                },
                                onFailure = onFailure
                            )
                        }

                    )
                    loadFailed -> Text("Campsite not found")
                    else -> CircularProgressIndicator()
                }
            }

            composable("user/profile") {
                var profileUser by remember { mutableStateOf<User?>(null) }
                var profileOwner by remember { mutableStateOf<Owner?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                val uid = FirebaseAuth.getInstance().currentUser?.uid

                LaunchedEffect(uid, userRole) {
                    when {
                        uid == null -> loadFailed = true
                        // owners live in the "owners" collection, not "users"
                        userRole == "owner" -> ownerRepository.getOwner(
                            ownerId = uid,
                            onSuccess = { profileOwner = it },
                            onFailure = { loadFailed = true }
                        )
                        else -> userRepository.getUser(
                            userId = uid,
                            onSuccess = { profileUser = it },
                            onFailure = { loadFailed = true }
                        )
                    }
                }

                var editingProfile by remember { mutableStateOf(false) }
                val context = LocalContext.current
                val loaded = profileUser
                val owner = profileOwner
                // owners, and admins switched to owner, get the owner-style profile instead of reservations
                val ownerProfile = owner?.let {
                    User(
                        deviceID = it.deviceID,
                        firstName = it.firstName,
                        lastName = it.lastName,
                        email = it.email,
                        phone = it.phone,
                        photoUrl = it.photoUrl,
                        notificationsEnabled = it.notificationsEnabled,
                        role = it.role
                    )
                } ?: loaded?.takeIf { showOwnerNavigation }
                val onSaveFailed: (Exception) -> Unit = {
                    Toast.makeText(context, "Couldn't save: ${it.message}", Toast.LENGTH_SHORT).show()
                }
                val finishDeletion = {
                    // Reset the role so the next account starts
                    // with a clean navigation state.
                    userRole = "user"
                    activeMode = null

                    // Clear navigation history and return to Welcome.
                    navController.navigate("welcome") {
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                    }
                }

                val onDeleted: () -> Unit = {
                    val auth = FirebaseAuth.getInstance()
                    val account = auth.currentUser

                    if (account == null) {
                        finishDeletion()
                    } else {
                        account.delete().addOnCompleteListener { result ->
                            if (!result.isSuccessful) {
                                Toast.makeText(
                                    context,
                                    "Profile deleted, but account deletion failed. Please contact support.",
                                    Toast.LENGTH_LONG
                                ).show()

                                auth.signOut()
                            }

                            finishDeletion()
                        }
                    }
                }
                when {
                    ownerProfile != null && editingProfile -> UserUpdateProfileScreen(
                        user = ownerProfile,
                        onSave = { updated ->
                            if (owner != null) {
                                val updatedOwner = owner.copy(
                                    firstName = updated.firstName,
                                    lastName = updated.lastName,
                                    email = updated.email,
                                    phone = updated.phone,
                                    photoUrl = updated.photoUrl,
                                    notificationsEnabled = updated.notificationsEnabled
                                )
                                ownerRepository.updateOwner(updatedOwner, { profileOwner = updatedOwner; editingProfile = false }, onSaveFailed)
                            } else {
                                // admin in owner mode: their profile lives in "users"
                                userRepository.updateUser(updated, { profileUser = updated; editingProfile = false }, onSaveFailed)
                            }
                        },
                        onCancel = { editingProfile = false },
                        onDeleteProfile = {
                            val onDeleteFailed: (Exception) -> Unit = {
                                Toast.makeText(context, "Couldn't delete: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                            // admin in owner mode: build an Owner from their user profile so their campsites go too
                            ownerRepository.deleteOwner(owner ?: Owner(deviceID = ownerProfile.deviceID), onDeleted, onDeleteFailed)
                        }
                    )
                    ownerProfile != null -> UserProfileMeScreen(user = ownerProfile, onEditProfileClick = { editingProfile = true })
                    loaded != null -> UserProfileScreen(
                        user = loaded,
                        saveUser = { updatedUser, onSuccess, onFailure -> userRepository.updateUser(updatedUser, onSuccess, onFailure) },
                        deleteUser = { _, onFailure ->
                            // admins may have registered campsites in owner mode, so delete those too
                            if (userRole == "admin") ownerRepository.deleteOwner(Owner(deviceID = loaded.deviceID), onDeleted, onFailure)
                            else userRepository.deleteUser(
                                userId = loaded.deviceID,
                                onSuccess = onDeleted,
                                onFailure =  onFailure
                            )
                        },
                        onMessageClick = { campsiteId -> navController.navigate("chat/$campsiteId/${loaded.deviceID}") }
                    )
                    loadFailed -> Text("Couldn't load your profile")
                    else -> CircularProgressIndicator()
                }
            }

            composable("user/notifications") {
                val uid = FirebaseAuth.getInstance().currentUser?.uid

                if (uid != null) {
                    UserNotificationsScreen(
                        userId = uid,
                        onWinnerClick = { campsiteId ->
                            navController.navigate("user/lottery-winner/${android.net.Uri.encode(campsiteId)}"
                            )
                        }
                    )
                } else { Text("Couldn't load your notifications") }
            }

            composable("user/lottery-winner/{campsiteId}") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember(campsiteId) { mutableStateOf<Campsites?>(null) }
                var loadError by remember(campsiteId) { mutableStateOf<String?>(null) }
                var isLotteryWinner by remember(campsiteId) { mutableStateOf<Boolean?>(null) }
                var isCombinedLottery by remember(campsiteId) { mutableStateOf<Boolean?>(null) }
                // every campsite, so a shared lottery winner can see the campsites in it (US 02.04.02)
                var allCampsites by remember(campsiteId) { mutableStateOf<List<Campsites>>(emptyList()) }

                LaunchedEffect(campsiteId) {
                    if (campsiteId.isNullOrBlank()) {
                        loadError = "Campsite not found"
                    } else {
                        CampsiteRepository().getCampsites(
                            onSuccess = { campsites ->
                                val found = campsites.find { it.id == campsiteId }
                                allCampsites = campsites

                                if (found != null) {
                                    campsite = found
                                } else {
                                    loadError = "Campsite not found"
                                }
                            },
                            onFailure = {
                                loadError = "Couldn't load the campsite"
                            }
                        )
                    }
                }

                when {
                    loadError != null -> {
                        Text(loadError!!)
                    }

                    campsite == null || isLotteryWinner == null || isCombinedLottery == null -> {
                        CircularProgressIndicator()
                    }

                    // shared lotteries are also combined, but use the campsite-choice screen below
                    // only shared lotteries have member owners; isSharedLottery() is also true for
                    // combined lotteries (both have campsiteIds), so it can't tell them apart here
                    isLotteryWinner == true && isCombinedLottery == true && campsite!!.memberOwnerIds.isEmpty() -> {
                        MultipleLotteryWinnerScreen(
                            lotteryId = campsiteId!!,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    isLotteryWinner == true -> {
                        LotteryWinnerScreen(
                            campsite = campsite!!,
                            opportunityId = "test-${campsite!!.id}",
                            isWinner = true,
                            availableDates = if (campsite!!.bookingDate.isNotBlank()) {
                                listOf(campsite!!.bookingDate)
                            } else {
                                emptyList()
                            },
                            onBack = { navController.popBackStack() },
                            onDecline = {
                                CampsiteRepository().declineLotteryOffer(campsite!!.id)
                            },
                            onAccept = if (!campsite!!.isSharedLottery()) {
                                { start, end, guests, appPolicyRead ->
                                    acceptSingleLotteryOffer(
                                        campsite!!.id,
                                        start,
                                        end,
                                        guests,
                                        appPolicyRead
                                    )
                                }
                            } else null,
                            // US 02.04.02: a shared lottery winner chooses which campsite to stay at
                            campsiteOptions = SharedLotteryRules.availableChoices(campsite!!, allCampsites),
                            onChooseCampsite = if (campsite!!.isSharedLottery()) {
                                { chosenId -> SharedLotteryRepository().chooseCampsite(campsite!!.id, chosenId) }
                            } else null,
                            chosenCampsiteName = FirebaseAuth.getInstance().currentUser?.uid
                                ?.let { campsite!!.winnerChoices[it] }
                                ?.let { chosenId -> allCampsites.find { it.id == chosenId }?.name ?: "your campsite" }
                        )
                    }

                    else -> {
                        Text("You are not a winner for this campsite")
                    }
                }


                LaunchedEffect(campsiteId) {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid

                    if (campsiteId.isNullOrBlank() || uid == null) {
                        loadError = "Couldn't check lottery result"
                    } else {
                        FirebaseFirestore.getInstance()
                            .collection("campsites")
                            .document(campsiteId)
                            .get()
                            .addOnSuccessListener { document ->
                                isCombinedLottery = document.getBoolean("isCombinedLottery") == true
                                val winners = document.get("lotteryWinnerList") as? List<*>

                                isLotteryWinner = winners
                                    ?.filterIsInstance<com.google.firebase.firestore.DocumentReference>()
                                    ?.any { it.path == "users/$uid" }
                                    ?: false
                            }
                            .addOnFailureListener {
                                loadError = "Couldn't check lottery result"
                            }
                    }
                }
            }

            composable("user/filter") {
                UserFilterScreen(
                    modifier = Modifier,
                    filterViewModel = filterViewModel,
                    navController = navController
                )
            }

            composable("user/filter/result") {
                UserFilterResultScreen(modifier = Modifier,
                    filterViewModel = filterViewModel,
                    navController = navController,
                    onCampsiteClick = { navController.navigate("user/campsite/${it.id}") }
                )
            }


            // ================================================================================================================================================================================
            // OWNER ROUTES
            // ================================================================================================================================================================================

            // Composable routers for Campsite Owner
            composable("owner/campsites") {

                var profileOwner by remember { mutableStateOf<Owner?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                val uid = FirebaseAuth.getInstance().currentUser?.uid

                LaunchedEffect(uid, userRole) {
                    when {
                        uid == null -> loadFailed = true
                        // admins have no "owners" doc; build an Owner from their "users" doc
                        userRole == "admin" -> userRepository.getUser(
                            userId = uid,
                            onSuccess = { profileOwner = it.toOwner() },
                            onFailure = { loadFailed = true }
                        )
                        else -> ownerRepository.getOwner(
                            ownerId = uid,
                            onSuccess = { profileOwner = it },
                            onFailure = { loadFailed = true }
                        )
                    }
                }

                val loaded = profileOwner

                when {
                    loaded != null -> OwnerCampsiteListScreen(
                        modifier = Modifier,
                        owner = loaded,

                        onMultipleLotteryScreen = {
                            navController.navigate("owner/combined-lottery/create")
                        },

                        onCampsiteClick = { campsite ->
                            navController.navigate("owner/campsite/${campsite.id}")
                        },
                        onFilterClick = {
                            navController.navigate("user/filter")
                        },
                        onWaitListClick = { campsite ->
                            navController.navigate("owner/waitlist/${campsite.id}")
                        },

                        onBookedSpotsClick = { campsite ->
                            navController.navigate("owner/usersBooked/${campsite.id}")
                        },

                        onViewUsersBookedClick = { campsite ->
                            navController.navigate("owner/usersBooked/${campsite.id}")
                        },

                        onRegisterClick = {
                            navController.navigate("owner/register")
                        },

                        onHostSharedLotteryClick = {
                            navController.navigate("owner/shared-lottery/create")
                        },

                        onInviteClick = { lotteryId ->
                            navController.navigate("owner/shared-lottery/$lotteryId/accept")
                        }
                    )
                    loadFailed -> Text("Couldn't load campsites")

                    else -> CircularProgressIndicator()
                }
            }

            // display the selected campsite's owner details.
            composable("owner/campsite/{campsiteId}") { entry ->
                val campsiteId = entry.arguments?.getString("campsiteId")
                val repository = remember { CampsiteRepository() }

                var campsite by remember(campsiteId) {
                    mutableStateOf<Campsites?>(null)
                }

                var error by remember(campsiteId) {
                    mutableStateOf<String?>(null)
                }

                // Load the selected campsite when this route opens.
                LaunchedEffect(campsiteId) {
                    if (campsiteId.isNullOrBlank()) {
                        error = "Campsite not found."
                    } else {
                        repository.getCampsites(
                            onSuccess = { campsites ->
                                campsite = campsites.find { it.id == campsiteId }

                                if (campsite == null) {
                                    error = "Campsite not found."
                                }
                            },
                            onFailure = {
                                error = it.message ?: "Couldn't load campsite."
                            }
                        )
                    }
                }

                // In a shared lottery only the host can edit or invite (US 02.04.02)
                val myUid = FirebaseAuth.getInstance().currentUser?.uid
                val isHost = campsite?.let { !it.isSharedLottery() || it.ownerId == myUid } ?: false

                when {
                    campsite != null -> CampsiteScreens(
                        campsite = campsite!!,
                        canEdit = isHost,
                        onInviteOwners = if (campsite!!.isSharedLottery() && isHost) {
                            { navController.navigate("owner/shared-lottery/${campsite!!.id}/invite") }
                        } else null,

                        onBack = {
                            navController.popBackStack()
                        },

                        // Connect the screen's edit form to Firestore.
                        onSave = { updated, finished ->
                            repository.updateCampsiteDetails(
                                campsite = updated,
                                onSuccess = {
                                    campsite = updated
                                    finished(null)
                                },
                                onFailure = {
                                    finished(it.message ?: "Couldn't save campsite.")
                                }
                            )
                        },
                        onSaveLottery = { updated, finished ->
                            repository.updateLotteryListing(
                                campsite = updated,
                                onSuccess = {
                                    campsite = updated
                                    finished(null)
                                },
                                onFailure = {
                                    finished(it.message ?: "Couldn't update lottery.")
                                }
                            )
                        }
                    )

                    error != null -> Text(error!!)

                    else -> CircularProgressIndicator()
                }
            }

            composable("owner/register") {
                RegisterCampsiteScreen(
                    onRegistered = {
                        navController.popBackStack()
                    }
                )
            }

            //composable route for booked slots and past users booked in a non-active campsites
            composable("owner/usersBooked/{campsiteId}") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsite(
                        campsiteId = campsiteId!!,
                        onSuccess = {campsite = it },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                when {
                    campsite != null -> CampsiteReservedUsersScreen(
                        campsite = campsite!!,
                        onBack = {navController.popBackStack()},
                        onMessageClick = { userId -> navController.navigate("chat/${campsite!!.id}/$userId") }

                    )
                    loadFailed -> Text("Campsite not found")
                    else -> CircularProgressIndicator()
                }

            }

            composable("owner/waitlist/{campsiteId}") { entry ->
                val campsiteId = entry.arguments?.getString("campsiteId")

                var campsite by remember(campsiteId) {
                    mutableStateOf<Campsites?>(null)
                }

                LaunchedEffect(campsiteId) {
                    if (campsiteId != null) {
                        CampsiteRepository().getCampsites(
                            onSuccess = { campsites ->
                                campsite = campsites.find { it.id == campsiteId }
                            },
                            onFailure = {}
                        )
                    }
                }

                campsite?.let {
                    CampsiteWaitlistScreen(
                        campsite = it,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable("owner/combined-lottery/create") {
                MultipleLotteryScreen (
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            // Shared lotteries with other owners (US 02.04.02)
            composable("owner/shared-lottery/create") {
                HostSharedLotteryScreen(
                    onBack = { navController.popBackStack() },
                    // go straight to inviting owners; Back from there returns to the listings
                    onCreated = { lotteryId ->
                        navController.navigate("owner/shared-lottery/$lotteryId/invite") {
                            popUpTo("owner/shared-lottery/create") { inclusive = true }
                        }
                    }
                )
            }

            composable("owner/shared-lottery/{lotteryId}/invite") { entry ->
                InviteOwnersScreen(
                    lotteryId = entry.arguments?.getString("lotteryId").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }

            composable("owner/shared-lottery/{lotteryId}/accept") { entry ->
                AcceptInviteScreen(
                    lotteryId = entry.arguments?.getString("lotteryId").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }

            // ================================================================================================================================================================================
            // ADMIN ROUTES
            // ================================================================================================================================================================================

            composable("admin/campsites") {
                AdminCampsiteListScreen(
                    onFilterClick = { navController.navigate("admin/filter") },
                    navController = navController
                )
            }

            composable("admin/campsite/{campsiteId}") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember {mutableStateOf(false)}
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsites(
                        onSuccess = { campsites ->
                            val found = campsites.find { it.id == campsiteId }
                            if (found != null) campsite = found else loadFailed = true
                        },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                when {
                    campsite != null -> AdminCampsiteDetailScreen(campsite = campsite!!, navController = navController)
                    loadFailed -> Text("Couldn't load campsite")
                    else -> CircularProgressIndicator()
                }
            }

            composable("admin/campsite/{campsiteId}/reviews") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsites(
                        onSuccess = { campsites ->
                            val found = campsites.find { it.id == campsiteId }
                            if (found != null) campsite = found else loadFailed = true
                        },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                when {
                    campsite != null -> AdminCampsiteReviewsScreen(campsite = campsite!!, navController = navController)
                    loadFailed -> Text("Couldn't load campsite")
                    else -> CircularProgressIndicator()
                }
            }

            composable("admin/campsite/{campsiteId}/ratings") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsites(
                        onSuccess = { campsites ->
                            val found = campsites.find { it.id == campsiteId }
                            if (found != null) campsite = found else loadFailed = true
                        },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                when {
                    campsite != null -> AdminCampsiteRatingsScreen(campsite = campsite!!, navController = navController)
                    loadFailed -> Text("Couldn't load campsite")
                    else -> CircularProgressIndicator()
                }
            }

            composable("admin/filter") {
                UserFilterScreen(
                    modifier = Modifier,
                    filterViewModel = filterViewModel,
                    navController = navController,
                    resultRoute = "admin/filter/result"
                )
            }

            composable("admin/filter/result") {
                UserFilterResultScreen(
                    modifier = Modifier,
                    filterViewModel = filterViewModel,
                    navController = navController,
                    onCampsiteClick = { navController.navigate("admin/campsite/${it.id}") }
                )
            }

            composable("admin/images") {
                if (userRole != "admin") {
                    Text("Only admins can manage images")
                } else {
                    AdminImageScreen(onBack = { navController.popBackStack() })
                }
            }

            composable("admin/conversations") {
                if (userRole != "admin") {
                    Text("Only admins can review conversations")
                } else {
                    AdminConversationListRoute(
                        onConversationClick = { navController.navigate("admin/conversation/${it.id}") },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable("admin/conversation/{conversationId}") { backStackEntry ->
                val conversationId = backStackEntry.arguments?.getString("conversationId")
                when {
                    userRole != "admin" -> Text("Only admins can review conversations")
                    conversationId == null -> Text("Couldn't open the conversation")
                    else -> AdminConversationRoute(
                        conversationId = conversationId,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable("admin/allnotifications") {
                val ownersList = remember { mutableStateListOf<Owner>() }
                val usersList = remember { mutableStateListOf<User>() }
                val notificationsList = remember { mutableStateListOf<Notification>() }

                LaunchedEffect(Unit) {
                    UserRepository().getUsers(
                        onSuccess = { userList ->
                            usersList.clear()
                            usersList.addAll(userList)
                        },
                        onFailure = {}
                    )

                    OwnerRepository().getOwners(
                        onSuccess = { ownerList ->
                            ownersList.clear()
                            ownersList.addAll(ownerList)
                        },
                        onFailure = {}
                    )

                    NotificationRepository().getNotifications(
                        onSuccess = { notificationList ->
                            notificationsList.clear()
                            notificationsList.addAll(notificationList)
                        },
                        onFailure = {}
                    )

                }//end launched effect

                NotificationsLogScreen(notificationsList, usersList, ownersList)
            } //end composable

            composable("admin/allprofiles") {
                val adminDeviceId = FirebaseAuth.getInstance().currentUser?.uid
                val ownersList = remember { mutableStateListOf<Owner>() }
                val usersList = remember { mutableStateListOf<User>() }
                val adminsList = remember { mutableStateListOf<User>() }

                LaunchedEffect(Unit) {
                    UserRepository().getUsers(
                        onSuccess = { userList ->
                            usersList.clear()
                            usersList.addAll(userList.filter { it.role == "user" })
                            adminsList.addAll(userList.filter { it.role == "admin" && it.deviceID != adminDeviceId }) //profiles of other admins excluding the one viewing the profiles
                        },
                        onFailure = {}
                    )

                    OwnerRepository().getOwners(
                        onSuccess = { ownerList ->
                            ownersList.clear()
                            ownersList.addAll(ownerList.filter { it.role == "owner" })
                        },
                        onFailure = {}
                    )
                }//end launched effect

                BrowseProfileScreen(ownersList, usersList, adminsList)
            } //end composable


            // ================================================================================================================================================================================
            // SHARED ROUTES
            // ================================================================================================================================================================================

            // Composable route for viewing a campsite on a map, used by entrants and admins
            composable("campsite/{campsiteId}/map") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsites(
                        onSuccess = { campsites ->
                            val found = campsites.find { it.id == campsiteId }
                            if (found != null) campsite = found else loadFailed = true
                        },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                when {
                    campsite != null -> CampsiteMapScreen(
                        campsite = campsite!!,
                        onBack = { navController.popBackStack() }
                    )
                    loadFailed -> Text("Campsite not found")
                    else -> CircularProgressIndicator()
                }
            }
            // Composable route for a conversation between a campsite's owner and an entrant who reserved it
            // chat/{campsiteId}/{userId}: userId is the entrant, both people open the same route
            composable("chat/{campsiteId}/{userId}") { backStackEntry ->
                val campsiteId = backStackEntry.arguments?.getString("campsiteId")
                val userId = backStackEntry.arguments?.getString("userId")
                val myId = FirebaseAuth.getInstance().currentUser?.uid
                var campsite by remember { mutableStateOf<Campsites?>(null) }
                var loadFailed by remember { mutableStateOf(false) }
                // loads fresh from the database each time this screen opens
                LaunchedEffect(campsiteId) {
                    CampsiteRepository().getCampsites(
                        onSuccess = { campsites ->
                            val found = campsites.find { it.id == campsiteId }
                            if (found != null) campsite = found else loadFailed = true
                        },
                        onFailure = { loadFailed = true }
                    )
                }//end launched effect
                val loaded = campsite
                when {
                    myId == null || userId == null -> Text("Couldn't open the conversation")
                    loaded != null -> {
                        val conversation = Conversation.forCampsite(loaded, userId)
                        // only the owner and the entrant can open it
                        if (myId != conversation.ownerId && myId != userId) {
                            Text("You can't view this conversation")
                        } else {
                            ChatRoute(
                                conversation = conversation,
                                myId = myId,
                                onBack = { navController.popBackStack() },
                                // read only once the entrant is no longer booked at the campsite
                                readOnly = userId !in loaded.usersBooked
                            )
                        }
                    }
                    loadFailed -> Text("Campsite not found")
                    else -> CircularProgressIndicator()
                }
            }

        } //end NavHost
    } //end Scaffold
} //end UtopiaNavApp
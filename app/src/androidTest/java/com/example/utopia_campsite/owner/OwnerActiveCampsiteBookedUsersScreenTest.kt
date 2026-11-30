package com.example.utopia_campsite.owner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.utopia_campsite.user.User
import com.example.utopia_campsite.user.UserRepository
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import io.mockk.verify
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * UI tests for the owner's campsite list and booked users screens.
 * Opens an active campsite from the list, views the booked users, deletes a user,
 * and checks that the UI updates.
 */
@RunWith(AndroidJUnit4::class)
class OwnerActiveCampsiteBookedUsersScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val users = mapOf(
        "user-1" to User(deviceID = "user-1", firstName = "Alice", lastName = "Smith"),
        "user-2" to User(deviceID = "user-2", firstName = "Bob", lastName = "Jones")
    )

    // blank deviceID so the screen skips the shared-lottery invites lookup
    private val owner = Owner(
        postedCampsitesId = mutableListOf(),
        deviceID = "",
        photoUrl = null,
        email = "owner@example.com",
        firstName = "Olive",
        lastName = "Owner",
        notificationsEnabled = false,
        phone = "555-0100",
        policyViolated = false
    )

    private lateinit var campsite: Campsites

    @Before
    fun setUp() {
        // Booking period = today, so the card status is "Booking Period" and the
        // button reads "View Booked Slots". Available until 2099, so it is an active campsite.
        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        campsite = Campsites(
            id = "camp-1",
            name = "Lakeview Site",
            address = "1 Lake Road",
            description = "A quiet lakeside site",
            lotteryWinners = 2,
            registrationDate = "01/01/2000-02/01/2000",
            bookingDate = "$today-$today",
            availableStartDate = "01/01/2000",
            availableEndDate = "31/12/2099",
            usersBooked = mutableListOf("user-1", "user-2"),
            ownerId = "owner-1"
        )

        mockkConstructor(CampsiteRepository::class)
        mockkConstructor(UserRepository::class)
        mockkConstructor(OwnerRepository::class)

        every {
            anyConstructed<CampsiteRepository>().getOwnerCampsites(
                owner = any(),
                onSuccess = any(),
                onFailure = any()
            )
        } answers {
            val onSuccess = arg<(List<Campsites>) -> Unit>(1)
            onSuccess(listOf(campsite))
        }

        every {
            anyConstructed<UserRepository>().getUser(
                userId = any(),
                onSuccess = any(),
                onFailure = any()
            )
        } answers {
            val id = firstArg<String>()
            val onSuccess = arg<(User) -> Unit>(1)
            val onFailure = arg<(Exception) -> Unit>(2)
            users[id]?.let(onSuccess) ?: onFailure(Exception("User $id does not exist"))
        }

        every {
            anyConstructed<UserRepository>().getReservationDate(
                user = any(),
                campsiteId = any()
            )
        } returns "2026-01-01 to 2026-01-05"

        // Don't hit Firebase when a user is deleted
        every {
            anyConstructed<OwnerRepository>().cancelUserReservation(
                userId = any(),
                campsite = any()
            )
        } just Runs
    }

    @After
    fun tearDown() {
        unmockkConstructor(CampsiteRepository::class)
        unmockkConstructor(UserRepository::class)
        unmockkConstructor(OwnerRepository::class)
    }

    // ---------- helpers ----------

    /** List screen that switches to the booked users screen when "View Booked Slots" is clicked. */
    private fun setScreenContent() {
        composeRule.setContent {
            var selectedCampsite by remember { mutableStateOf<Campsites?>(null) }
            val selected = selectedCampsite

            if (selected == null) {
                OwnerCampsiteListScreen(
                    modifier = Modifier,
                    owner = owner,
                    onCampsiteClick = {},
                    onFilterClick = {},
                    onWaitListClick = {},
                    onBookedSpotsClick = { selectedCampsite = it },
                    onViewUsersBookedClick = {},
                    onRegisterClick = {}
                )
            } else {
                CampsiteReservedUsersScreen(
                    campsite = selected,
                    onBack = { selectedCampsite = null }
                )
            }
        }
    }

    private fun openBookedUsers() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("View Booked Slots").performClick()
        composeRule.waitForIdle()
    }

    //tabs switch between active and past campsites

    @Test
    fun tabs_activeCampsiteShowsUnderActiveAndNotUnderPast() {
        setScreenContent()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Active Reservations").assertIsDisplayed()
        composeRule.onNodeWithText("Past Reservations").assertIsDisplayed()
        composeRule.onNodeWithText("Cancelled Reservations").assertIsDisplayed()

        // Active tab (default) shows the campsite
        composeRule.onNodeWithText("Lakeview Site").assertIsDisplayed()

        // Past tab does not
        composeRule.onNodeWithText("Past Reservations").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Lakeview Site").assertCountEquals(0)
        composeRule.onNodeWithText("No campsites found").assertIsDisplayed()
    }

    //Test 2: booked users are shown

    @Test
    fun clickingViewBookedSlots_showsBookedUsers() {
        setScreenContent()
        openBookedUsers()

        composeRule.onNodeWithText("Booked Slots").assertIsDisplayed()
        composeRule.onNodeWithText("Alice Smith").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Jones").assertIsDisplayed()
        composeRule.onAllNodesWithText("No Users Booked").assertCountEquals(0)
    }

    //Test 3: deleting a user updates the UI

    @Test
    fun deletingBookedUser_userIsRemovedFromUi() {
        setScreenContent()
        openBookedUsers()

        composeRule.onNodeWithText("Alice Smith").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Jones").assertIsDisplayed()

        // First delete icon belongs to the first row (Alice)
        composeRule.onAllNodesWithContentDescription("Delete")[0].performClick()
        composeRule.waitForIdle()

        // Confirmation dialog appears
        composeRule.onNodeWithText("Delete Reserved User?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDeleteButton").performClick()
        composeRule.waitForIdle()

        // Dialog closed, Alice gone, Bob still there
        composeRule.onAllNodesWithText("Delete Reserved User?").assertCountEquals(0)
        composeRule.onAllNodesWithText("Alice Smith").assertCountEquals(0)
        composeRule.onNodeWithText("Bob Jones").assertIsDisplayed()
        composeRule.onAllNodesWithText("No Users Booked").assertCountEquals(0)

        // Local campsite data matches the screen
        assertEquals(listOf("user-2"), campsite.usersBooked)

        verify(exactly = 1) {
            anyConstructed<OwnerRepository>().cancelUserReservation(
                userId = "user-1",
                campsite = campsite
            )
        }
    }

    //Test 4: deleting the last user shows the empty message

    @Test
    fun deletingAllBookedUsers_showsNoUsersBookedMessage() {
        setScreenContent()
        openBookedUsers()

        repeat(2) {
            composeRule.onAllNodesWithContentDescription("Delete")[0].performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("confirmDeleteButton").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onAllNodesWithText("Alice Smith").assertCountEquals(0)
        composeRule.onAllNodesWithText("Bob Jones").assertCountEquals(0)
        composeRule.onNodeWithText("No Users Booked").assertIsDisplayed()
        assertEquals(emptyList<String>(), campsite.usersBooked)
    }

    //Test 5: cancelling the dialog keeps the use

    @Test
    fun cancellingDeleteDialog_userIsStillShown() {
        setScreenContent()
        openBookedUsers()

        composeRule.onAllNodesWithContentDescription("Delete")[0].performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cancelDeleteButton").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Delete Reserved User?").assertCountEquals(0)
        composeRule.onNodeWithText("Alice Smith").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Jones").assertIsDisplayed()
        assertEquals(listOf("user-1", "user-2"), campsite.usersBooked)

        verify(exactly = 0) {
            anyConstructed<OwnerRepository>().cancelUserReservation(any(), any())
        }
    }
}
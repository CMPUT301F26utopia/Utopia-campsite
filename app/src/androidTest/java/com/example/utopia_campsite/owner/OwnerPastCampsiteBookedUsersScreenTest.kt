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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.utopia_campsite.user.User
import com.example.utopia_campsite.user.UserRepository
import io.mockk.every
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the owner's past campsites.
 * Opens the Past Reservations tab, checks that only past campsites are listed,
 * opens the users booked for a past campsite, and checks that users can
 * be messaged but not deleted.
 */
@RunWith(AndroidJUnit4::class)
class OwnerPastCampsiteBookedUsersScreenTest {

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

    // Ended in 2020, so it is listed under Past Reservations
    private val pastCampsite = Campsites(
        id = "camp-past",
        name = "Lakeview Site",
        address = "1 Lake Road",
        description = "A quiet lakeside site",
        lotteryWinners = 2,
        registrationDate = "01/01/2020-02/01/2020",
        bookingDate = "03/01/2020-04/01/2020",
        availableStartDate = "01/02/2020",
        availableEndDate = "31/12/2020",
        usersBooked = mutableListOf("user-1", "user-2"),
        ownerId = "owner-1"
    )

    // Available until 2099, so it is listed under Active Reservations
    private val activeCampsite = Campsites(
        id = "camp-active",
        name = "Forest Ridge",
        address = "2 Forest Road",
        description = "A shady forest site",
        lotteryWinners = 2,
        registrationDate = "01/01/2000-02/01/2000",
        bookingDate = "03/01/2000-04/01/2000",
        availableStartDate = "01/02/2000",
        availableEndDate = "31/12/2099",
        usersBooked = mutableListOf(),
        ownerId = "owner-1"
    )

    @Before
    fun setUp() {
        mockkConstructor(CampsiteRepository::class)
        mockkConstructor(UserRepository::class)

        every {
            anyConstructed<CampsiteRepository>().getOwnerCampsites(
                owner = any(),
                onSuccess = any(),
                onFailure = any()
            )
        } answers {
            val onSuccess = arg<(List<Campsites>) -> Unit>(1)
            onSuccess(listOf(pastCampsite, activeCampsite))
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
        } returns "2020-06-01 to 2020-06-05"
    }

    @After
    fun tearDown() {
        unmockkConstructor(CampsiteRepository::class)
        unmockkConstructor(UserRepository::class)
    }

    // ---------- helpers ----------

    /**
     * List screen that switches to the booked users screen when "View Users Booked" is clicked.
     * messagedUserId records which user's message icon was clicked.
     */
    private fun setScreenContent(onMessage: (String) -> Unit = {}) {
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
                    onBookedSpotsClick = {},
                    onViewUsersBookedClick = { selectedCampsite = it },
                    onRegisterClick = {}
                )
            } else {
                CampsiteReservedUsersScreen(
                    campsite = selected,
                    onBack = { selectedCampsite = null },
                    onMessageClick = onMessage
                )
            }
        }
    }

    private fun openPastTab() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Past Reservations").performClick()
        composeRule.waitForIdle()
    }

    private fun openUsersBooked() {
        openPastTab()
        composeRule.onNodeWithText("View Users Booked").performClick()
        composeRule.waitForIdle()
    }

    // ---------- Test 1: past tab shows only past campsites ----------

    @Test
    fun pastTab_showsOnlyPastCampsites() {
        setScreenContent()
        composeRule.waitForIdle()

        // Active tab (default): active campsite only
        composeRule.onNodeWithText("Forest Ridge").assertIsDisplayed()
        composeRule.onAllNodesWithText("Lakeview Site").assertCountEquals(0)

        // Past tab: past campsite only
        composeRule.onNodeWithText("Past Reservations").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Lakeview Site").assertIsDisplayed()
        composeRule.onAllNodesWithText("Forest Ridge").assertCountEquals(0)
        composeRule.onAllNodesWithText("No campsites found").assertCountEquals(0)
    }

    // ---------- Test 2: past campsite shows its inactive status and button ----------

    @Test
    fun pastCampsite_showsNotActiveStatusAndViewUsersBookedButton() {
        setScreenContent()
        openPastTab()

        composeRule.onNodeWithText(
            "Status: Not Active(Last active at: 01/02/2020 to 31/12/2020)"
        ).assertIsDisplayed()
        composeRule.onNodeWithText("View Users Booked").assertIsDisplayed()
    }

    // ---------- Test 3: users booked in a past campsite are shown ----------

    @Test
    fun clickingViewUsersBooked_showsBookedUsers() {
        setScreenContent()
        openUsersBooked()

        composeRule.onNodeWithText("Booked Slots").assertIsDisplayed()
        composeRule.onNodeWithText("Alice Smith").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Jones").assertIsDisplayed()
        composeRule.onAllNodesWithText("No Users Booked").assertCountEquals(0)
    }

    // ---------- Test 4: past campsite users can't be deleted ----------

    @Test
    fun pastCampsiteUsers_haveMessageIconButNoDeleteIcon() {
        setScreenContent()
        openUsersBooked()

        composeRule.onAllNodesWithContentDescription("Message").assertCountEquals(2)
        composeRule.onAllNodesWithContentDescription("Delete").assertCountEquals(0)
    }

    // ---------- Test 5: message icon opens the chat for that user ----------

    @Test
    fun clickingMessageIcon_messagesThatUser() {
        var messagedUserId: String? = null
        setScreenContent(onMessage = { messagedUserId = it })
        openUsersBooked()

        composeRule.onAllNodesWithContentDescription("Message")[0].performClick()
        composeRule.waitForIdle()

        assertEquals("user-1", messagedUserId)
        // Still on the booked users screen, nothing was removed
        composeRule.onNodeWithText("Alice Smith").assertIsDisplayed()
        composeRule.onNodeWithText("Bob Jones").assertIsDisplayed()
        assertEquals(listOf("user-1", "user-2"), pastCampsite.usersBooked)
    }

    // ---------- Test 6: back returns to the campsite list ----------

    @Test
    fun clickingBack_returnsToCampsiteList() {
        setScreenContent()
        openUsersBooked()

        composeRule.onNodeWithText("View other listings").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Booked Slots").assertCountEquals(0)
        composeRule.onNodeWithText("Your Listings").assertIsDisplayed()
    }
}
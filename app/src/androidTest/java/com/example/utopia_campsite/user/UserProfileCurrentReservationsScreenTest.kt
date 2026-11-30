package com.example.utopia_campsite.user

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.utopia_campsite.owner.CampsiteRepository
import com.example.utopia_campsite.owner.Campsites
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockkConstructor
import io.mockk.unmockkConstructor
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for viewing a user's current reservations.
 * Checks that a reservation is displayed when one exists, and that the
 * "No Current Reservations" message is shown when none exist.
 * Also clicks on a reservation, cancels it, and checks that the
 * current reservations UI is updated correctly.
 */
@RunWith(AndroidJUnit4::class)
class UserProfileCurrentReservationScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val campsites = listOf(
        Campsites(id = "camp-1", name = "Lakeview Site", photoUrl = null),
        Campsites(id = "camp-2", name = "Forest Ridge", photoUrl = null)
    )

    @Before
    fun setUp() {
        mockkConstructor(CampsiteRepository::class)
        mockkConstructor(UserRepository::class)

        // Look up the campsite by the id that was requested
        every {
            anyConstructed<CampsiteRepository>().getCampsite(
                campsiteId = any(),
                onSuccess = any(),
                onFailure = any()
            )
        } answers {
            val id = firstArg<String>()
            val onSuccess = arg<(Campsites) -> Unit>(1)
            val onFailure = arg<(Exception) -> Unit>(2)
            campsites.find { it.id == id }
                ?.let(onSuccess)
                ?: onFailure(Exception("Campsite $id does not exist"))
        }

        // Don't hit Firebase when Delete is clicked
        every {
            anyConstructed<UserRepository>().deleteCurrentReservation(
                userId = any(),
                reservationId = any(),
                onSuccess = any(),
                onFailure = any()
            )
        } just Runs
    }

    @After
    fun tearDown() {
        unmockkConstructor(CampsiteRepository::class)
        unmockkConstructor(UserRepository::class)
    }

    private fun createReservation(id: String, campsiteId: String) = Reservation(
        reservationId = id,
        campsiteId = campsiteId,
        startReservedDate = "2026-01-01",
        endReservedDate = "2026-01-05",
        numOfGuests = 2,
        appPolicyRead = true
    )

    private fun createUser(reservations: List<Reservation> = emptyList()) = User(
        deviceID = "user-1",
        photoUrl = null,
        email = "test@example.com",
        firstName = "Test",
        lastName = "User",
        notificationsEnabled = false,
        phone = "555-0100",
        currentReservations = reservations.toMutableList(),
        pastReservations = mutableListOf(),
        cancelledReservations = mutableListOf(),
        role = "user"
    )

    //Test 1: reservation exists, so it is displayed
    @Test
    fun withReservation_reservationIsDisplayed() {
        val user = createUser(listOf(createReservation("r1", "camp-1")))

        composeRule.setContent {
            UserProfileCurrentReservationScreen(user = user)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("No Current Reservations").assertCountEquals(0)
    }

    //Test 2: no reservations, so the message is shown
    @Test
    fun noReservations_showsNoCurrentReservationsMessage() {
        val user = createUser()

        composeRule.setContent {
            UserProfileCurrentReservationScreen(user = user)
        }

        composeRule.onNodeWithText("No Current Reservations").assertIsDisplayed()
    }

    //Test 3: deleted reservation is gone from the current reservations screen

    @Test
    fun cancellingOneOfTwoReservations_deletedOneIsGoneFromCurrentReservationsScreen() {
        val reservation1 = createReservation("r1", "camp-1")
        val reservation2 = createReservation("r2", "camp-2")
        val user = createUser(listOf(reservation1, reservation2))

        composeRule.setContent {
            UserProfileCurrentReservationScreen(user = user)
        }
        composeRule.waitForIdle()

        // 1. Current reservations screen shows both reservations
        composeRule.onNodeWithText("Lakeview Site", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Forest Ridge", substring = true).assertIsDisplayed()

        // 2. Click the reservation to open its details
        composeRule.onNodeWithText("Lakeview Site", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Reservation Details").assertIsDisplayed()

        // 3. Click Delete Reservation
        composeRule.onNodeWithText("Delete Reservation").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 4. Back on the current reservations screen (details screen is gone)
        composeRule.onAllNodesWithText("Reservation Details").assertCountEquals(0)
        composeRule.onAllNodesWithText("Delete Reservation").assertCountEquals(0)

        // 5. The deleted reservation is gone, the other one is still there
        composeRule.onAllNodesWithText("Lakeview Site", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("Forest Ridge", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("No Current Reservations").assertCountEquals(0)

        // 6. Local user data matches the screen
        assertEquals(listOf(reservation2), user.currentReservations)
        assertEquals(listOf(reservation1), user.cancelledReservations)
    }
}
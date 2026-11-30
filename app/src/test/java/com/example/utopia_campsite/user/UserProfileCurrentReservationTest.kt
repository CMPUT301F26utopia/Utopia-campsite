package com.example.utopia_campsite.user

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.utopia_campsite.owner.CampsiteRepository
import com.example.utopia_campsite.owner.Campsites
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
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
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Local unit tests (Robolectric) for UserProfileCurrentReservationScreen.
 * Checks that a current reservation is displayed when one exists, that the
 * "No Current Reservations" message is shown when none exist, and that
 * cancelling a reservation updates the screen and the user's data.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UserProfileCurrentReservationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val campsites = listOf(
        Campsites(id = "camp-1", name = "Lakeview Site", photoUrl = null),
        Campsites(id = "camp-2", name = "Forest Ridge", photoUrl = null)
    )

    @Before
    fun setUp() {
        // Robolectric has no google-services setup, so create a fake default Firebase app.
        val context = RuntimeEnvironment.getApplication()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setApiKey("fake-api-key")
                    .setProjectId("fake-project")
                    .build()
            )
        }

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

        // Don't hit Firebase when Delete is clicked. onSuccess is never invoked,
        // so NotificationRepository().send(...) is not called either.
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

    private fun createUser(currentReservations: List<Reservation> = emptyList()) = User(
        deviceID = "user-1",
        photoUrl = null,
        email = "test@example.com",
        firstName = "Test",
        lastName = "User",
        notificationsEnabled = false,
        phone = "555-0100",
        currentReservations = currentReservations.toMutableList(),
        pastReservations = mutableListOf(),
        cancelledReservations = mutableListOf(),
        role = "user"
    )

    //Test 1: current reservation exists, so it is displayed

    @Test
    fun withCurrentReservation_reservationIsDisplayed() {
        val user = createUser(listOf(createReservation("r1", "camp-1")))

        composeRule.setContent { UserProfileCurrentReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("No Current Reservations").assertCountEquals(0)
    }

    //Test 2: no current reservations, so the message is shown

    @Test
    fun noCurrentReservations_showsNoCurrentReservationsMessage() {
        val user = createUser()

        composeRule.setContent { UserProfileCurrentReservationScreen(user = user) }

        composeRule.onNodeWithText("No Current Reservations").assertIsDisplayed()
    }

    //Test 3: tapping a reservation opens the details screen

    @Test
    fun clickingCurrentReservation_showsDetailsWithDeleteButton() {
        val user = createUser(listOf(createReservation("r1", "camp-1")))

        composeRule.setContent { UserProfileCurrentReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Reservation Details").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Reservation").performScrollTo().assertIsDisplayed()
    }

    //Test 4: cancelling the only reservation shows the empty message

    @Test
    fun cancellingOnlyCurrentReservation_showsNoCurrentReservationsMessage() {
        val reservation = createReservation("r1", "camp-1")
        val user = createUser(listOf(reservation))

        composeRule.setContent { UserProfileCurrentReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete Reservation").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Reservation Details").assertCountEquals(0)
        composeRule.onNodeWithText("No Current Reservations").assertIsDisplayed()
        composeRule.onAllNodesWithText("Lakeview Site", substring = true).assertCountEquals(0)

        // Moved from current to cancelled locally
        assertEquals(emptyList<Reservation>(), user.currentReservations)
        assertEquals(listOf(reservation), user.cancelledReservations)
    }

    //Test 5: canceled reservation is gone, the other remains

    @Test
    fun cancellingOneOfTwoCurrentReservations_cancelledOneIsGone() {
        val reservation1 = createReservation("r1", "camp-1")
        val reservation2 = createReservation("r2", "camp-2")
        val user = createUser(listOf(reservation1, reservation2))

        composeRule.setContent { UserProfileCurrentReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Forest Ridge", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Lakeview Site", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete Reservation").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Reservation Details").assertCountEquals(0)
        composeRule.onAllNodesWithText("Lakeview Site", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("Forest Ridge", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("No Current Reservations").assertCountEquals(0)

        assertEquals(listOf(reservation2), user.currentReservations)
        assertEquals(listOf(reservation1), user.cancelledReservations)

        verify(exactly = 1) {
            anyConstructed<UserRepository>().deleteCurrentReservation(
                userId = "user-1",
                reservationId = "r1",
                onSuccess = any(),
                onFailure = any()
            )
        }
    }
}
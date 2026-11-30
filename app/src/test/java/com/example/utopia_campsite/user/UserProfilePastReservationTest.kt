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
import org.robolectric.annotation.Config
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.robolectric.RuntimeEnvironment

/**
 * Local unit tests (Robolectric) for UserProfilePastReservationScreen.
 * Checks that a past reservation is displayed when one exists, that the
 * "No Past Reservations" message is shown when none exist, and that
 * deleting a reservation updates the screen and the user's data.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UserProfilePastReservationTest {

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

        every {
            anyConstructed<UserRepository>().deletePastReservation(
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

    // ---------- helpers ----------

    private fun createReservation(id: String, campsiteId: String) = Reservation(
        reservationId = id,
        campsiteId = campsiteId,
        startReservedDate = "2025-01-01",
        endReservedDate = "2025-01-05",
        numOfGuests = 2,
        appPolicyRead = true
    )

    private fun createUser(pastReservations: List<Reservation> = emptyList()) = User(
        deviceID = "user-1",
        photoUrl = null,
        email = "test@example.com",
        firstName = "Test",
        lastName = "User",
        notificationsEnabled = false,
        phone = "555-0100",
        currentReservations = mutableListOf(),
        pastReservations = pastReservations.toMutableList(),
        cancelledReservations = mutableListOf(),
        role = "user"
    )

    //past reservation exists, so it is displayed

    @Test
    fun withPastReservation_reservationIsDisplayed() {
        val user = createUser(listOf(createReservation("r1", "camp-1")))

        composeRule.setContent { UserProfilePastReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).assertIsDisplayed()
        composeRule.onAllNodesWithText("No Past Reservations").assertCountEquals(0)
    }

    //Test 2: no past reservations, so the message is shown

    @Test
    fun noPastReservations_showsNoPastReservationsMessage() {
        val user = createUser()

        composeRule.setContent { UserProfilePastReservationScreen(user = user) }

        composeRule.onNodeWithText("No Past Reservations").assertIsDisplayed()
    }

    //Test 3: tapping a reservation opens the details screen

    @Test
    fun clickingPastReservation_showsDetailsWithDeleteButton() {
        val user = createUser(listOf(createReservation("r1", "camp-1")))

        composeRule.setContent { UserProfilePastReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Reservation Details").assertIsDisplayed()
        composeRule.onNodeWithText("Delete Reservation").performScrollTo().assertIsDisplayed()
    }

    //Test 4: deleting the only reservation shows the empty message

    @Test
    fun deletingOnlyPastReservation_showsNoPastReservationsMessage() {
        val user = createUser(listOf(createReservation("r1", "camp-1")))

        composeRule.setContent { UserProfilePastReservationScreen(user = user) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Lakeview Site", substring = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete Reservation").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Reservation Details").assertCountEquals(0)
        composeRule.onNodeWithText("No Past Reservations").assertIsDisplayed()
        composeRule.onAllNodesWithText("Lakeview Site", substring = true).assertCountEquals(0)
        assertEquals(emptyList<Reservation>(), user.pastReservations)
    }

    //Test 5: deleted reservation is gone, the other remains

    @Test
    fun deletingOneOfTwoPastReservations_deletedOneIsGone() {
        val reservation1 = createReservation("r1", "camp-1")
        val reservation2 = createReservation("r2", "camp-2")
        val user = createUser(listOf(reservation1, reservation2))

        composeRule.setContent { UserProfilePastReservationScreen(user = user) }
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
        composeRule.onAllNodesWithText("No Past Reservations").assertCountEquals(0)

        assertEquals(listOf(reservation2), user.pastReservations)

        verify(exactly = 1) {
            anyConstructed<UserRepository>().deletePastReservation(
                userId = "user-1",
                reservationId = "r1",
                onSuccess = any(),
                onFailure = any()
            )
        }
    }
}
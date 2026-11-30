package com.example.utopia_campsite.admin

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.user.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for BrowseProfileScreen, AllProfilesScreen, UserProfilesScreen,
 * OwnerProfilesScreen and AdminProfilesScreen.
 *
 *
 * NOTE: Clicking "Remove Profile" also calls the real Firebase repositories.
 * The fake profiles use fake deviceIDs so no real documents are affected,
 * but run these on an emulator / test Firebase project.
 */
@RunWith(AndroidJUnit4::class)
class AdminBrowseDeleteProfilesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun fakeUser(first: String, last: String, id: String, role: String = "user") =
        User(
            deviceID = id,
            firstName = first,
            lastName = last,
            role = role
        )

    private fun fakeOwner(
        first: String,
        last: String,
        id: String,
        violated: Boolean = false
    ) = Owner(
        deviceID = id,
        firstName = first,
        lastName = last,
        policyViolated = violated
    )

    private fun owners() = mutableListOf(
        fakeOwner("Olivia", "Owner", "test-owner-1"),
        fakeOwner("Oscar", "Violator", "test-owner-2", violated = true)
    )

    private fun users() = mutableListOf(
        fakeUser("Uma", "User", "test-user-1"),
        fakeUser("Ulysses", "Camper", "test-user-2")
    )

    private fun admins() = mutableListOf(
        fakeUser("Ada", "Admin", "test-admin-1", role = "admin"),
        fakeUser("Adam", "Boss", "test-admin-2", role = "admin")
    )

    private fun removeButtons() = composeRule.onAllNodesWithText("Remove Profile")

    // DISPLAY TESTS
    @Test
    fun browseScreen_showsTitleTabs_andStartsOnAll() {
        composeRule.setContent { BrowseProfileScreen(owners(), users(), admins()) }

        composeRule.onNodeWithText("Browse Profiles").assertIsDisplayed()
        composeRule.onNodeWithText("All").assertIsDisplayed()
        composeRule.onNodeWithText("Owners").assertIsDisplayed()
        composeRule.onNodeWithText("Users").assertIsDisplayed()
        composeRule.onNodeWithText("Admins").assertIsDisplayed()

        // All view shows every role
        composeRule.onNodeWithText("Olivia Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Uma User").assertIsDisplayed()
        composeRule.onNodeWithText("Ada Admin").assertIsDisplayed()
    }

    @Test
    fun allProfilesScreen_displaysOwnersUsersAndAdmins() {
        composeRule.setContent { AllProfilesScreen(owners(), users(), admins()) }

        composeRule.onNodeWithText("Olivia Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Oscar Violator").assertIsDisplayed()
        composeRule.onNodeWithText("Owner(violated app policy)").assertIsDisplayed()
        composeRule.onNodeWithText("Uma User").assertIsDisplayed()
        composeRule.onNodeWithText("Ulysses Camper").assertIsDisplayed()
        composeRule.onNodeWithText("Ada Admin").assertIsDisplayed()
        composeRule.onNodeWithText("Adam Boss").assertIsDisplayed()

        // 2 owners + 2 users + 2 admins
        removeButtons().assertCountEquals(6)
    }

    @Test
    fun userProfilesScreen_displaysOnlyUsers() {
        composeRule.setContent { UserProfilesScreen(users()) }

        composeRule.onNodeWithText("Uma User").assertIsDisplayed()
        composeRule.onNodeWithText("Ulysses Camper").assertIsDisplayed()
        composeRule.onAllNodesWithText("User").assertCountEquals(2) // role labels
        composeRule.onAllNodesWithText("Olivia Owner").assertCountEquals(0)
        composeRule.onAllNodesWithText("Ada Admin").assertCountEquals(0)
        removeButtons().assertCountEquals(2)
    }

    @Test
    fun ownerProfilesScreen_displaysOnlyOwners() {
        composeRule.setContent { OwnerProfilesScreen(owners()) }

        composeRule.onNodeWithText("Olivia Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Oscar Violator").assertIsDisplayed()
        composeRule.onNodeWithText("Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Owner(violated app policy)").assertIsDisplayed()
        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)
        composeRule.onAllNodesWithText("Ada Admin").assertCountEquals(0)
        removeButtons().assertCountEquals(2)
    }

    @Test
    fun adminProfilesScreen_displaysOnlyAdmins() {
        composeRule.setContent { AdminProfilesScreen(admins()) }

        composeRule.onNodeWithText("Ada Admin").assertIsDisplayed()
        composeRule.onNodeWithText("Adam Boss").assertIsDisplayed()
        composeRule.onAllNodesWithText("Admin").assertCountEquals(2) // role labels
        composeRule.onAllNodesWithText("Olivia Owner").assertCountEquals(0)
        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)
        removeButtons().assertCountEquals(2)
    }


    // TAB TOGGLING (BrowseProfileScreen)
    @Test
    fun browseScreen_tabsFilterByRole() {
        composeRule.setContent { BrowseProfileScreen(owners(), users(), admins()) }

        composeRule.onNodeWithText("Owners").performClick()
        composeRule.onNodeWithText("Olivia Owner").assertIsDisplayed()
        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)
        composeRule.onAllNodesWithText("Ada Admin").assertCountEquals(0)

        composeRule.onNodeWithText("Users").performClick()
        composeRule.onNodeWithText("Uma User").assertIsDisplayed()
        composeRule.onAllNodesWithText("Olivia Owner").assertCountEquals(0)
        composeRule.onAllNodesWithText("Ada Admin").assertCountEquals(0)

        composeRule.onNodeWithText("Admins").performClick()
        composeRule.onNodeWithText("Ada Admin").assertIsDisplayed()
        composeRule.onAllNodesWithText("Olivia Owner").assertCountEquals(0)
        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)

        composeRule.onNodeWithText("All").performClick()
        composeRule.onNodeWithText("Olivia Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Uma User").assertIsDisplayed()
        composeRule.onNodeWithText("Ada Admin").assertIsDisplayed()
    }


    // DELETE TESTS - check the UI AND the backing list
    @Test
    fun userScreen_removeProfile_removesFromUiAndList() {
        val list = users()
        composeRule.setContent { UserProfilesScreen(list) }

        removeButtons().onFirst().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)
        composeRule.onNodeWithText("Ulysses Camper").assertIsDisplayed()
        removeButtons().assertCountEquals(1)
        assertEquals(1, list.size)
    }

    @Test
    fun ownerScreen_removeProfile_removesFromUiAndList() {
        val list = owners()
        composeRule.setContent { OwnerProfilesScreen(list) }

        removeButtons().onFirst().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Olivia Owner").assertCountEquals(0)
        composeRule.onNodeWithText("Oscar Violator").assertIsDisplayed()
        removeButtons().assertCountEquals(1)
        assertEquals(1, list.size)
    }

    @Test
    fun adminScreen_removeProfile_removesFromUiAndList() {
        val list = admins()
        composeRule.setContent { AdminProfilesScreen(list) }

        removeButtons().onFirst().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Ada Admin").assertCountEquals(0)
        composeRule.onNodeWithText("Adam Boss").assertIsDisplayed()
        removeButtons().assertCountEquals(1)
        assertEquals(1, list.size)
    }

    @Test
    fun allScreen_removeOwner_removesFromUiAndOwnersList() {
        val o = owners(); val u = users(); val a = admins()
        composeRule.setContent { AllProfilesScreen(o, u, a) }

        // Owners are listed first, so the first button belongs to Olivia
        removeButtons().onFirst().performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Olivia Owner").assertCountEquals(0)
        composeRule.onNodeWithText("Oscar Violator").assertIsDisplayed()
        removeButtons().assertCountEquals(5)
        assertEquals(1, o.size)
        assertEquals(2, u.size)
        assertEquals(2, a.size)
    }

    @Test
    fun allScreen_removeUser_removesFromUiAndUsersList() {
        val o = owners(); val u = users(); val a = admins()
        composeRule.setContent { AllProfilesScreen(o, u, a) }

        // index 2 = first user (2 owners come first)
        removeButtons()[2].performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)
        composeRule.onNodeWithText("Ulysses Camper").assertIsDisplayed()
        removeButtons().assertCountEquals(5)
        // FAILS with the current code: AllProfilesScreen calls
        // usersListDisplayed.remove(it) twice instead of usersList.remove(it).
        assertEquals(1, u.size)
        assertEquals(2, o.size)
        assertEquals(2, a.size)
    }

    @Test
    fun allScreen_removeAdmin_removesFromUiAndAdminsList() {
        val o = owners(); val u = users(); val a = admins()
        composeRule.setContent { AllProfilesScreen(o, u, a) }

        // index 4 = first admin (2 owners + 2 users come first)
        removeButtons()[4].performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Ada Admin").assertCountEquals(0)
        composeRule.onNodeWithText("Adam Boss").assertIsDisplayed()
        removeButtons().assertCountEquals(5)
        // FAILS with the current code (same double-remove bug for admins)
        assertEquals(1, a.size)
        assertEquals(2, o.size)
        assertEquals(2, u.size)
    }

    @Test
    fun browseScreen_removeOnUsersTab_thenSwitchToAll_userStaysGone() {
        val o = owners(); val u = users(); val a = admins()
        composeRule.setContent { BrowseProfileScreen(o, u, a) }

        composeRule.onNodeWithText("Users").performClick()
        removeButtons().onFirst().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("All").performClick()
        composeRule.waitForIdle()

        assertFalse(u.any { it.firstName == "Uma" })
        composeRule.onAllNodesWithText("Uma User").assertCountEquals(0)
    }
}
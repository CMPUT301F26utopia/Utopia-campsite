package com.example.utopia_campsite.admin

import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.user.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Plain unit tests for the profiles the admin browses and removes.
 * Checks the Owner and User objects that are created (roles, defaults, policy flag),
 * that the role lists hold the right profiles, and that removing a profile from a list
 * (the same remove(it) the delete button uses) only removes that profile.
 */
class AdminBrowseDeleteTest {

    private fun createUser(
        first: String = "Uma",
        last: String = "User",
        id: String = "user-1"
    ) = User(deviceID = id, firstName = first, lastName = last)

    private fun createAdmin(
        first: String = "Ada",
        last: String = "Admin",
        id: String = "admin-1"
    ) = User(deviceID = id, firstName = first, lastName = last, role = "admin")

    private fun createOwner(
        first: String = "Olivia",
        last: String = "Owner",
        id: String = "owner-1",
        violated: Boolean = false
    ) = Owner(deviceID = id, firstName = first, lastName = last, policyViolated = violated)

    @Test
    fun createdUser_holdsTheGivenValues() {
        val user = createUser()

        assertEquals("user-1", user.deviceID)
        assertEquals("Uma", user.firstName)
        assertEquals("User", user.lastName)
    }

    @Test
    fun createdOwner_holdsTheGivenValues() {
        val owner = createOwner(violated = true)

        assertEquals("owner-1", owner.deviceID)
        assertEquals("Olivia", owner.firstName)
        assertEquals("Owner", owner.lastName)
        assertTrue(owner.policyViolated)
    }

    @Test
    fun createdAdmin_holdsTheGivenValues() {
        val admin = createAdmin()

        assertEquals("admin-1", admin.deviceID)
        assertEquals("Ada", admin.firstName)
        assertEquals("Admin", admin.lastName)
    }

    @Test
    fun user_defaultRoleIsUser() {
        assertEquals("user", createUser().role)
    }

    @Test
    fun admin_roleIsAdmin() {
        assertEquals("admin", createAdmin().role)
    }

    @Test
    fun owner_defaultRoleIsOwner() {
        assertEquals("owner", createOwner().role)
    }

    @Test
    fun owner_defaultsToNoPolicyViolation() {
        assertFalse(createOwner().policyViolated)
    }

    @Test
    fun owner_withNoCampsites_hasEmptyPostedCampsitesId() {
        assertTrue(createOwner().postedCampsitesId.isEmpty())
    }

    @Test
    fun profileWithoutPhoto_hasBlankPhotoUrl() {
        // The summary rows show the default avatar when photoUrl is null or blank
        assertTrue(createUser().photoUrl.isNullOrBlank())
        assertTrue(createOwner().photoUrl.isNullOrBlank())
    }

    @Test
    fun profileWithPhoto_hasNonBlankPhotoUrl() {
        val user = createUser().apply { photoUrl = "https://example.com/uma.png" }

        assertFalse(user.photoUrl.isNullOrBlank())
    }

    @Test
    fun adminsAndUsersAreSeparatedByRole() {
        val everyone = listOf(createUser(), createAdmin(), createUser("Ulysses", "Camper", "user-2"))

        val admins = everyone.filter { it.role == "admin" }
        val users = everyone.filter { it.role == "user" }

        assertEquals(1, admins.size)
        assertEquals(2, users.size)
        assertEquals("Ada", admins[0].firstName)
    }

    @Test
    fun fullNameShownInRow_isFirstAndLastName() {
        val user = createUser("Uma", "User")

        assertEquals("Uma User", "${user.firstName} ${user.lastName}")
    }

    // Removing a profile from a list
    @Test
    fun removingUser_removesOnlyThatUser() {
        val uma = createUser("Uma", "User", "user-1")
        val ulysses = createUser("Ulysses", "Camper", "user-2")
        val users = mutableListOf(uma, ulysses)

        users.remove(uma)

        assertEquals(listOf(ulysses), users)
    }

    @Test
    fun removingOwner_removesOnlyThatOwner() {
        val olivia = createOwner("Olivia", "Owner", "owner-1")
        val oscar = createOwner("Oscar", "Violator", "owner-2", violated = true)
        val owners = mutableListOf(olivia, oscar)

        owners.remove(olivia)

        assertEquals(listOf(oscar), owners)
    }

    @Test
    fun removingAdmin_removesOnlyThatAdmin() {
        val ada = createAdmin("Ada", "Admin", "admin-1")
        val adam = createAdmin("Adam", "Boss", "admin-2")
        val admins = mutableListOf(ada, adam)

        admins.remove(ada)

        assertEquals(listOf(adam), admins)
    }

    @Test
    fun removingLastProfile_leavesEmptyList() {
        val users = mutableListOf(createUser())

        users.remove(users[0])

        assertTrue(users.isEmpty())
    }

    @Test
    fun removingProfileNotInList_changesNothing() {
        val users = mutableListOf(createUser("Uma", "User", "user-1"))

        val removed = users.remove(createUser("Nobody", "Here", "user-99"))

        assertFalse(removed)
        assertEquals(1, users.size)
    }

    @Test
    fun removingFromTheDisplayedCopy_doesNotChangeTheSourceList() {
        // The screens copy the source list for display, so both lists must be updated.
        // This is why AllProfilesScreen must call usersList.remove(it), not displayed.remove(it) twice.
        val uma = createUser()
        val source = mutableListOf(uma)
        val displayed = source.toMutableList()

        displayed.remove(uma)

        assertTrue(displayed.isEmpty())
        assertEquals(1, source.size)
    }

    @Test
    fun removingFromBothLists_removesTheProfileEverywhere() {
        val uma = createUser()
        val source = mutableListOf(uma)
        val displayed = source.toMutableList()

        displayed.remove(uma)
        source.remove(uma)

        assertTrue(displayed.isEmpty())
        assertTrue(source.isEmpty())
    }

    //Equality (remove(it) matches by equals)

    @Test
    fun usersWithDifferentDeviceIds_areNotEqual() {
        assertNotEquals(createUser(id = "user-1"), createUser(id = "user-2"))
    }

    @Test
    fun identicalUsers_areEqual_soRemoveTakesOnlyTheFirstMatch() {
        // Data classes compare by value, so two identical profiles are interchangeable
        val users = mutableListOf(createUser(), createUser())

        users.remove(createUser())

        assertEquals(1, users.size)
    }

    @Test
    fun copyWithDeviceId_keepsTheOtherFields() {
        // The repositories do document.toObject(...).copy(deviceID = document.id)
        val loaded = User(firstName = "Uma", lastName = "User").copy(deviceID = "doc-1")

        assertEquals("doc-1", loaded.deviceID)
        assertEquals("Uma", loaded.firstName)
        assertEquals("User", loaded.lastName)
    }
}
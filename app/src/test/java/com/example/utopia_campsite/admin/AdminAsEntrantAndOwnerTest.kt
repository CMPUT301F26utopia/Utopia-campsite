package com.example.utopia_campsite.admin

import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.owner.buildCampsite
import com.example.utopia_campsite.owner.toOwner
import com.example.utopia_campsite.user.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests that an admin can act as an entrant and an owner with their admin profile (US 03.11.01)
 * Nothing here touches Firebase, only the local objects are changed
 */
class AdminAsEntrantAndOwnerTest {

    private lateinit var admin: User
    private lateinit var campsite: Campsites

    @Before
    fun setup() {
        admin = User(
            deviceID = "admin_001",
            email = "admin@utopia.com",
            firstName = "Ada",
            lastName = "Admin",
            phone = "555-555-5555",
            role = "admin"
        )

        campsite = Campsites(
            id = "camp_001",
            name = "Banff Mountain Campground",
            photoUrl = null,
            address = "Banff, Alberta, Canada",
            lotteryWaitlist = mutableListOf("user_001", "user_002"),
            description = "Mountain campsite"
        )
    }//end setup

    @Test
    fun testAdminCanJoinLottery() {
        val sampleCampsite = campsite.copy(
            id = "",
            lotteryWaitlist = campsite.lotteryWaitlist.toMutableList()
        )
        admin.joinLottery(sampleCampsite)
        assertTrue(sampleCampsite.lotteryWaitlist.contains("admin_001"))
        assertEquals(3, sampleCampsite.lotteryWaitlist.size)
    }//end testAdminCanJoinLottery

    @Test
    fun testAdminCanLeaveLottery() {
        admin.joinLottery(campsite)
        admin.leaveLottery(campsite)

        assertFalse(campsite.lotteryWaitlist.contains("admin_001"))
        assertEquals(listOf("user_001", "user_002"), campsite.lotteryWaitlist)
    }//end testAdminCanLeaveLottery

    @Test
    fun testAdminKeepsAdminRoleAfterJoiningLottery() {
        admin.joinLottery(campsite)

        assertEquals("admin", admin.role)
    }//end testAdminKeepsAdminRoleAfterJoiningLottery

    @Test
    fun testAdminCanCreateCampsite() {
        // same form input an owner would give, campsite creation doesn't depend on the user's role
        val created = buildCampsite(
            name = "Admin's Lakeside",
            address = "74 St NW",
            description = "Quiet spot by the lake",
            maxOccupancy = "6",
            latitude = "53.5",
            longitude = "-113.5",
            photoUrl = "",
            tags = "lake, hiking",
            lotteryWinners = "2",
            registrationStart = "10/10/2026",
            registrationEnd = "20/10/2026",
            bookingStart = "01/11/2026",
            bookingEnd = "10/11/2026"
        )

        assertNotNull(created)
        assertEquals("Admin's Lakeside", created!!.name)
    }//end testAdminCanCreateCampsite

    @Test
    fun testAdminToOwnerKeepsDetails() {
        val owner = admin.toOwner()

        assertEquals("admin_001", owner.deviceID)
        assertEquals("admin@utopia.com", owner.email)
        assertEquals("Ada", owner.firstName)
        assertEquals("Admin", owner.lastName)
        assertEquals("555-555-5555", owner.phone)
        assertEquals("admin", owner.role)
        assertTrue(owner.postedCampsitesId.isEmpty())
    }//end testAdminToOwnerKeepsDetails

    @Test
    fun testAdminOwnsCampsiteTheyRegistered() {
        // admins have no "owners" doc, so the campsite is only linked through ownerId
        val registered = campsite.copy(ownerId = "admin_001")

        assertTrue(admin.toOwner().owns(registered))
    }//end testAdminOwnsCampsiteTheyRegistered

    @Test
    fun testAdminDoesNotOwnOtherOwnersCampsite() {
        val someoneElses = campsite.copy(ownerId = "owner_999")

        assertFalse(admin.toOwner().owns(someoneElses))
    }//end testAdminDoesNotOwnOtherOwnersCampsite

    @Test
    fun testAdminOwnsLotteryTheyHosted() {
        // combined and shared lotteries are saved as campsites with the host's ownerId
        val lottery = Campsites(
            id = "lottery_001",
            name = "Banff Mountain Campground & Admin's Lakeside",
            ownerId = "admin_001",
            campsiteIds = listOf("camp_001", "camp_002"),
            memberOwnerIds = listOf("admin_001")
        )

        assertTrue(admin.toOwner().owns(lottery))
    }//end testAdminOwnsLotteryTheyHosted

    @Test
    fun testOwnerStillOwnsCampsiteThroughPostedCampsitesId() {
        // real owners keep working the old way, even for a campsite without an ownerId
        val owner = Owner(deviceID = "owner_001", postedCampsitesId = mutableListOf("camp_001"))

        assertTrue(owner.owns(campsite))
    }//end testOwnerStillOwnsCampsiteThroughPostedCampsitesId
}

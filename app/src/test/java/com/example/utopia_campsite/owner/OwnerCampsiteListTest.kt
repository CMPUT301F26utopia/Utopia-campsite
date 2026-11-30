package com.example.utopia_campsite.owner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Tests owner campsite ownership and list filtering (logic side)
 */
class OwnerCampsiteListTest {

    private lateinit var owner: Owner
    private lateinit var campsites: List<Campsites>

    @Before
    fun setup() {
        owner = Owner(
            deviceID = "owner_001",
            postedCampsitesId = mutableListOf("camp_001", "camp_002")
        )
        campsites = listOf(
            Campsites(
                id = "camp_001",
                name = "Banff Campground",
                ownerId = "owner_001"
            ),
            Campsites(
                id = "camp_002",
                name = "Jasper Campground",
                ownerId = "owner_001"
            ),
            Campsites(
                id = "camp_003",
                name = "Elk Island Campground",
                ownerId = "owner_002"
            )
        )
    }

    @Test
    fun testOwnerHasCorrectCampsites() {
        val results = campsites.filter { owner.owns(it) }

        assertEquals(2, results.size)
        assertEquals(
            setOf("camp_001", "camp_002"),
            results.map { it.id }.toSet()
        )
    }

    @Test
    fun testOtherOwnersCampsitesExcluded() {
        val results = campsites.filter { owner.owns(it) }

        assertFalse(results.any { it.id == "camp_003" })
    }

    @Test
    fun testOwnerWithNoCampsites() {
        val emptyOwner = Owner(deviceID = "owner_004")

        val results = campsites.filter { emptyOwner.owns(it) }

        assertTrue(results.isEmpty())
    }

    @Test
    fun testOwnerMatchesByCampsiteId() {
        val campsite = Campsites(
            id = "camp_001",
            ownerId = ""
        )

        assertTrue(owner.owns(campsite))
    }

    @Test
    fun testOwnerMatchesByOwnerId() {
        val campsite = Campsites(
            id = "camp_004",
            ownerId = "owner_001"
        )

        assertTrue(owner.owns(campsite))
    }

    @Test
    fun testOwnerDoesNotOwnUnrelatedCampsite() {
        val campsite = Campsites(
            id = "camp_005",
            ownerId = "owner_999"
        )

        assertFalse(owner.owns(campsite))
    }
}
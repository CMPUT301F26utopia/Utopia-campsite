package com.example.utopia_campsite.owner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests lottery listing data updates using sample campsites.
 */
class UpdateLotteryListingTest {

    private val campsite = Campsites(
        id = "camp_001",
        name = "Banff Campground",
        ownerId = "owner_001",
        lotteryWinners = 2,
        waitlistCapacity = 10,
        registrationDate = "01/10/2026-10/10/2026",
        bookingDate = "15/10/2026-20/10/2026",
        availableStartDate = "15/10/2026",
        availableEndDate = "20/10/2026"
    )

    @Test
    fun testUpdateNumberOfWinners() {
        val updated = campsite.copy(lotteryWinners = 5)

        assertEquals(5, updated.lotteryWinners)
    }

    @Test
    fun testUpdateRegistrationPeriod() {
        val updated = campsite.copy(
            registrationDate = "05/11/2026-15/11/2026"
        )

        assertEquals(
            "05/11/2026-15/11/2026",
            updated.registrationDate
        )
    }

    @Test
    fun testUpdateBookingPeriod() {
        val updated = campsite.copy(
            bookingDate = "20/11/2026-30/11/2026",
            availableStartDate = "20/11/2026",
            availableEndDate = "30/11/2026"
        )

        assertEquals(
            "20/11/2026-30/11/2026",
            updated.bookingDate
        )
        assertEquals("20/11/2026", updated.availableStartDate)
        assertEquals("30/11/2026", updated.availableEndDate)
    }

    @Test
    fun testRemoveOptionalCapacity() {
        val updated = campsite.copy(waitlistCapacity = null)

        assertNull(updated.waitlistCapacity)
    }

    @Test
    fun testPreserveUnchangedDetails() {
        val updated = campsite.copy(lotteryWinners = 5)

        assertEquals(campsite.id, updated.id)
        assertEquals(campsite.name, updated.name)
        assertEquals(campsite.ownerId, updated.ownerId)
        assertEquals(campsite.bookingDate, updated.bookingDate)
        assertEquals(campsite.waitlistCapacity, updated.waitlistCapacity)
    }
}
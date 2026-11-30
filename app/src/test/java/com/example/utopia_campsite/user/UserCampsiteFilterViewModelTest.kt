package com.example.utopia_campsite.user

import com.example.utopia_campsite.owner.Campsites
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tests campsite filtering logic using sample campsite data.
 * No Firebase connection or Android UI is required.
 */
class UserCampsiteFilterViewModelTest {

    private lateinit var campsites: List<Campsites>

    @Before
    fun setup() {
        campsites = listOf(
            Campsites(
                id = "camp_001",
                name = "Banff Mountain Campground",
                photoUrl = null,
                address = "Banff, Alberta, Canada",
                latitude = 51.1784,
                longitude = -115.5708,
                ratings = mapOf("user1" to 5, "user2" to 4),
                tags = mutableListOf("Hiking"),
                lotteryWinners = 10,
                lotteryWaitlist = mutableListOf(),
                description = "Mountain campsite",
                registrationDate = "01/10/2026-10/10/2026",
                bookingDate = "15/10/2026-20/10/2026",
                availableStartDate = "15/10/2026",
                availableEndDate = "20/10/2026",
                maximumOccupants = 4,
                usersBooked = mutableListOf()
            ),
            Campsites(
                id = "camp_002",
                name = "Jasper Lakeside Campground",
                photoUrl = null,
                address = "Jasper, Alberta, Canada",
                latitude = 52.8737,
                longitude = -118.0814,
                ratings = mapOf("user1" to 4, "user2" to 5),
                tags = mutableListOf("Fishing"),
                lotteryWinners = 10,
                lotteryWaitlist = mutableListOf(),
                description = "Lakeside campsite",
                registrationDate = "01/10/2026-10/10/2026",
                bookingDate = "15/10/2026-20/10/2026",
                availableStartDate = "15/10/2026",
                availableEndDate = "20/10/2026",
                maximumOccupants = 8,
                usersBooked = mutableListOf()
            )
        )
    }

    /**
     * Converts a DD/MM/YYYY string to a Date.
     *
     * @param date Date string to parse.
     * @return Parsed date, or null if invalid.
     */
    private fun parseDate(date: String): Date? {
        return try {
            SimpleDateFormat("dd/MM/yyyy", Locale.CANADA).apply {
                isLenient = false
            }.parse(date)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Filters sample campsites by location, guest count, and dates.
     *
     * @param location Requested location.
     * @param guests Requested number of guests.
     * @param startDate Requested start date.
     * @param endDate Requested end date.
     * @return Campsites matching all supplied criteria.
     */
    private fun filterCampsites(
        location: String,
        guests: String,
        startDate: String,
        endDate: String
    ): List<Campsites> {

        val guestCount = guests.toIntOrNull()
        val start = if (startDate.isBlank()) null else parseDate(startDate)
        val end = if (endDate.isBlank()) null else parseDate(endDate)

        if (
            (guests.isNotBlank() && (guestCount == null || guestCount <= 0)) ||
            (startDate.isNotBlank() && start == null) ||
            (endDate.isNotBlank() && end == null) ||
            (start != null && end != null && start.after(end))
        ) {
            return emptyList()
        }

        return campsites.filter { campsite ->
            val matchesLocation = location.isBlank() ||
                    campsite.address.contains(location, ignoreCase = true)

            val matchesGuests = guestCount == null ||
                    campsite.maximumOccupants >= guestCount

            val availableStart = parseDate(campsite.availableStartDate)
            val availableEnd = parseDate(campsite.availableEndDate)

            val matchesStart = start == null ||
                    (availableStart != null && !start.before(availableStart))

            val matchesEnd = end == null ||
                    (availableEnd != null && !end.after(availableEnd))

            matchesLocation && matchesGuests && matchesStart && matchesEnd
        }
    }

    @Test
    fun testInvalidFilters() {
        val results = filterCampsites("wrong", "wrong", "wrong", "wrong")
        assertEquals(0, results.size)
    }

    @Test
    fun testEmptyFilters() {
        val results = filterCampsites("", "", "", "")
        assertEquals(2, results.size)
    }

    @Test
    fun testFilterByLocation() {
        val results = filterCampsites("Banff", "", "", "")
        assertEquals(1, results.size)
        assertEquals("camp_001", results[0].id)
    }

    @Test
    fun testFiltersByGuests() {
        val results = filterCampsites("", "6", "", "")
        assertEquals(1, results.size)
        assertEquals("camp_002", results[0].id)
    }

    @Test
    fun testFilterByDates() {
        val results = filterCampsites(
            "", "", "16/10/2026", "19/10/2026"
        )
        assertEquals(2, results.size)
    }

    @Test
    fun testInvalidInputs() {
        val results = filterCampsites("", "hello", "", "")
        assertEquals(0, results.size)
    }
}
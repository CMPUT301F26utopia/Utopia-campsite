package com.example.utopia_campsite.owner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Plain unit tests for a past campsite.
 * Checks the Campsites object that is created, that it is classified as past,
 * that its status is "Not Active", and that its usersBooked data is kept intact.
 * No UI is involved.
 */
class PastCampsiteUsersBookedTest {

    /** Today shifted by [days], in the same dd/MM/yyyy format the app uses. */
    private fun dateString(days: Int = 0): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.time)
    }

    private fun createPastCampsite(
        registrationDate: String = "01/01/2020-02/01/2020",
        bookingDate: String = "03/01/2020-04/01/2020",
        availableStartDate: String = "01/02/2020",
        availableEndDate: String = "31/12/2020",
        usersBooked: MutableList<String> = mutableListOf("user-1", "user-2", "user-3")
    ) = Campsites(
        id = "camp-past",
        name = "Lakeview Site",
        address = "1 Lake Road",
        description = "A quiet lakeside site",
        lotteryWinners = 3,
        maximumOccupants = 6,
        registrationDate = registrationDate,
        bookingDate = bookingDate,
        availableStartDate = availableStartDate,
        availableEndDate = availableEndDate,
        usersBooked = usersBooked,
        ownerId = "owner-1"
    )

    @Test
    fun createdPastCampsite_holdsTheGivenValues() {
        val campsite = createPastCampsite()

        assertEquals("camp-past", campsite.id)
        assertEquals("Lakeview Site", campsite.name)
        assertEquals("1 Lake Road", campsite.address)
        assertEquals("owner-1", campsite.ownerId)
        assertEquals(3, campsite.lotteryWinners)
        assertEquals("01/02/2020", campsite.availableStartDate)
        assertEquals("31/12/2020", campsite.availableEndDate)
        assertEquals(listOf("user-1", "user-2", "user-3"), campsite.usersBooked)
    }

    //Active / past classification
    @Test
    fun campsiteThatEndedIn2020_isPast() {
        assertTrue(isPastCampsite(createPastCampsite()))
    }

    @Test
    fun campsiteThatEndedYesterday_isPast() {
        assertTrue(isPastCampsite(createPastCampsite(availableEndDate = dateString(-1))))
    }

    @Test
    fun campsiteEndingToday_isNotPast() {
        assertFalse(isPastCampsite(createPastCampsite(availableEndDate = dateString(0))))
    }

    @Test
    fun campsiteEndingTomorrow_isNotPast() {
        assertFalse(isPastCampsite(createPastCampsite(availableEndDate = dateString(1))))
    }

    @Test
    fun campsiteWithEmptyEndDate_isNotPast() {
        assertFalse(isPastCampsite(createPastCampsite(availableEndDate = "")))
    }

    @Test
    fun campsiteWithMalformedEndDate_isNotPast() {
        assertFalse(isPastCampsite(createPastCampsite(availableEndDate = "not-a-date")))
    }

    // ---------- Status of a past campsite ----------

    @Test
    fun pastCampsite_statusIsNotActiveWithItsDates() {
        val status = determineCampsiteStatus(createPastCampsite())

        assertEquals("Not Active(Last active at: 01/02/2020 to 31/12/2020)", status)
    }

    @Test
    fun pastCampsite_statusUsesTheCampsitesOwnAvailableDates() {
        val campsite = createPastCampsite(
            availableStartDate = "05/05/2019",
            availableEndDate = "06/06/2019"
        )

        assertEquals(
            "Not Active(Last active at: 05/05/2019 to 06/06/2019)",
            determineCampsiteStatus(campsite)
        )
    }

    @Test
    fun campsiteThatEndedYesterday_statusIsNotActive() {
        val campsite = createPastCampsite(
            availableStartDate = dateString(-30),
            availableEndDate = dateString(-1)
        )

        assertTrue(determineCampsiteStatus(campsite).startsWith("Not Active"))
    }

    @Test
    fun pastCampsiteWithMalformedDateRanges_statusIsInvalidDates() {
        val campsite = createPastCampsite(registrationDate = "", bookingDate = "")

        assertEquals("Invalid Dates", determineCampsiteStatus(campsite))
    }

    @Test
    fun campsiteWithEmptyEndDate_statusIsEmptyNotNotActive() {
        // Older campsites saved without available dates can't be parsed, so they are never "Not Active"
        val campsite = createPastCampsite(availableEndDate = "")

        assertEquals("", determineCampsiteStatus(campsite))
    }

    //Users booked on a past campsite
    @Test
    fun pastCampsite_keepsAllUsersBooked() {
        val campsite = createPastCampsite()

        assertTrue(isPastCampsite(campsite))
        assertEquals(3, campsite.usersBooked.size)
        assertTrue(campsite.usersBooked.containsAll(listOf("user-1", "user-2", "user-3")))
    }

    @Test
    fun pastCampsiteWithNoUsers_hasEmptyUsersBooked() {
        val campsite = createPastCampsite(usersBooked = mutableListOf())

        assertTrue(isPastCampsite(campsite))
        assertTrue(campsite.usersBooked.isEmpty())
    }

    @Test
    fun campsiteBecomingPast_keepsItsUsersBooked() {
        // Same campsite, same users, only the end date moves into the past
        val users = mutableListOf("user-1", "user-2")
        val active = createPastCampsite(availableEndDate = "31/12/2099", usersBooked = users)
        val ended = active.copy(availableEndDate = dateString(-1))

        assertFalse(isPastCampsite(active))
        assertTrue(isPastCampsite(ended))
        assertEquals(listOf("user-1", "user-2"), ended.usersBooked)
    }
}
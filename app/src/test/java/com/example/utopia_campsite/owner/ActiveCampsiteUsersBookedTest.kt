package com.example.utopia_campsite.owner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Plain unit tests for an active campsite.
 * Checks the Campsites object that is created, that it is classified as active,
 * and that removing a booked user updates the usersBooked field as intended.
 * No UI is involved.
 */
class ActiveCampsiteUsersBookedTest {

    /** Today shifted by [days], in the same dd/MM/yyyy format the app uses. */
    private fun dateString(days: Int = 0): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.time)
    }

    private fun createActiveCampsite(
        registrationDate: String = "01/01/2000-02/01/2000",
        bookingDate: String = "03/01/2000-04/01/2000",
        availableEndDate: String = "31/12/2099",
        usersBooked: MutableList<String> = mutableListOf("user-1", "user-2", "user-3")
    ) = Campsites(
        id = "camp-1",
        name = "Lakeview Site",
        address = "1 Lake Road",
        description = "A quiet lakeside site",
        lotteryWinners = 3,
        maximumOccupants = 6,
        registrationDate = registrationDate,
        bookingDate = bookingDate,
        availableStartDate = "01/01/2000",
        availableEndDate = availableEndDate,
        usersBooked = usersBooked,
        ownerId = "owner-1"
    )

    @Test
    fun createdCampsite_holdsTheGivenValues() {
        val campsite = createActiveCampsite()

        assertEquals("camp-1", campsite.id)
        assertEquals("Lakeview Site", campsite.name)
        assertEquals("1 Lake Road", campsite.address)
        assertEquals("owner-1", campsite.ownerId)
        assertEquals(3, campsite.lotteryWinners)
        assertEquals(6, campsite.maximumOccupants)
        assertEquals(listOf("user-1", "user-2", "user-3"), campsite.usersBooked)
    }

    @Test
    fun createdCampsite_withNoArguments_hasEmptyDefaults() {
        val campsite = Campsites()

        assertEquals("", campsite.id)
        assertTrue(campsite.usersBooked.isEmpty())
        assertTrue(campsite.lotteryWaitlist.isEmpty())
    }

    //Active / past classification
    @Test
    fun campsiteAvailableUntilFuture_isNotPast() {
        assertFalse(isPastCampsite(createActiveCampsite(availableEndDate = "31/12/2099")))
    }

    @Test
    fun campsiteAvailableUntilToday_isNotPast() {
        assertFalse(isPastCampsite(createActiveCampsite(availableEndDate = dateString(0))))
    }

    @Test
    fun campsiteThatEndedYesterday_isPast() {
        assertTrue(isPastCampsite(createActiveCampsite(availableEndDate = dateString(-1))))
    }

    @Test
    fun campsiteWithEmptyEndDate_isNotPast() {
        assertFalse(isPastCampsite(createActiveCampsite(availableEndDate = "")))
    }

    //Status of an active campsite
    @Test
    fun todayInsideRegistrationDates_statusIsRegistrationPeriod() {
        val campsite = createActiveCampsite(registrationDate = "${dateString(-1)}-${dateString(1)}")

        assertEquals("Registration Period", determineCampsiteStatus(campsite))
    }

    @Test
    fun todayInsideBookingDates_statusIsBookingPeriod() {
        val campsite = createActiveCampsite(bookingDate = "${dateString(-1)}-${dateString(1)}")

        assertEquals("Booking Period", determineCampsiteStatus(campsite))
    }

    @Test
    fun todayOutsideBothPeriods_statusIsEmpty() {
        // default dates are in 2000 and it is available until 2099
        assertEquals("", determineCampsiteStatus(createActiveCampsite()))
    }

    @Test
    fun malformedDateRanges_statusIsInvalidDates() {
        val campsite = createActiveCampsite(registrationDate = "", bookingDate = "")

        assertEquals("Invalid Dates", determineCampsiteStatus(campsite))
    }

    //Removing a booked user
    @Test
    fun removingBookedUser_userIsNoLongerInUsersBooked() {
        val campsite = createActiveCampsite()

        val removed = campsite.usersBooked.remove("user-1")

        assertTrue(removed)
        assertFalse(campsite.usersBooked.contains("user-1"))
        assertEquals(listOf("user-2", "user-3"), campsite.usersBooked)
        assertEquals(2, campsite.usersBooked.size)
    }

    @Test
    fun removingBookedUser_leavesOtherUsersUntouched() {
        val campsite = createActiveCampsite()

        campsite.usersBooked.remove("user-2")

        assertTrue(campsite.usersBooked.contains("user-1"))
        assertTrue(campsite.usersBooked.contains("user-3"))
        assertFalse(campsite.usersBooked.contains("user-2"))
    }

    @Test
    fun removingUserNotBooked_changesNothing() {
        val campsite = createActiveCampsite()

        val removed = campsite.usersBooked.remove("user-99")

        assertFalse(removed)
        assertEquals(listOf("user-1", "user-2", "user-3"), campsite.usersBooked)
    }

    @Test
    fun removingEveryBookedUser_leavesUsersBookedEmpty() {
        val campsite = createActiveCampsite()

        listOf("user-1", "user-2", "user-3").forEach { campsite.usersBooked.remove(it) }

        assertTrue(campsite.usersBooked.isEmpty())
    }

    @Test
    fun removingSameUserTwice_onlyRemovesThemOnce() {
        val campsite = createActiveCampsite()

        assertTrue(campsite.usersBooked.remove("user-1"))
        assertFalse(campsite.usersBooked.remove("user-1"))
        assertEquals(listOf("user-2", "user-3"), campsite.usersBooked)
    }
}
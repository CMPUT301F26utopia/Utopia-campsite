package com.example.utopia_campsite.admin

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Unit tests for the helpers in AdminConversationScreens.kt that don't need Firebase:
 * shortening uids, choosing a name or a fallback, and formatting times
 * (Utopia 03.12.01)
 */
class AdminConversationHelpersTest {

    private lateinit var savedLocale: Locale
    private lateinit var savedTimeZone: TimeZone

    // formatTime uses the device's locale and time zone, so fix them for the tests
    @Before
    fun setUp() {
        savedLocale = Locale.getDefault()
        savedTimeZone = TimeZone.getDefault()
        Locale.setDefault(Locale.US)
        TimeZone.setDefault(TimeZone.getTimeZone("America/Edmonton"))
    }

    @After
    fun tearDown() {
        Locale.setDefault(savedLocale)
        TimeZone.setDefault(savedTimeZone)
    }

    //shortId tests
    @Test
    fun shortId_keepsTheFirstSixCharacters() {
        assertEquals("abcdef", shortId("abcdefghij"))
    }

    @Test
    fun shortId_keepsAShortIdAsIs() {
        assertEquals("abc", shortId("abc"))
    }

    @Test
    fun shortId_showsAQuestionMarkForABlankId() {
        assertEquals("?", shortId(""))
    }

    //displayName tests
    @Test
    fun displayName_usesTheNameWhenItHasLoaded() {
        val names = mapOf("owner_001" to "Jane Doe")
        assertEquals("Jane Doe", displayName("owner_001", names))
    }

    @Test
    fun displayName_fallsBackToTheShortIdWhenTheNameIsMissing() {
        val names = mapOf("owner_001" to "Jane Doe")
        assertEquals("user_0", displayName("user_001", names))
    }

    @Test
    fun displayName_fallsBackWhenNoNamesHaveLoaded() {
        assertEquals("owner_", displayName("owner_001", emptyMap()))
    }

    //formatTime tests
    @Test
    fun formatTime_showsMonthDayAndTime() {
        val date = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.NOVEMBER, 28, 15, 45)
        }.time
        assertEquals("Nov 28, 3:45 PM", formatTime(date))
    }

    @Test
    fun formatTime_showsMorningTimes() {
        val date = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.JANUARY, 5, 9, 5)
        }.time
        assertEquals("Jan 5, 9:05 AM", formatTime(date))
    }
}

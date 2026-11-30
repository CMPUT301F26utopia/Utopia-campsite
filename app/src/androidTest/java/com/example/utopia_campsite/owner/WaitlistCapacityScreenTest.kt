package com.example.utopia_campsite.owner

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * Tests optional waitlist capacity input and validation.
 * Uses sample campsite data without Firebase.
 */
class WaitlistCapacityScreenTest {

    @get:Rule
    val composeTestRule =
        createAndroidComposeRule<ComponentActivity>()

    private val campsite = Campsites(
        id = "camp_001",
        name = "Banff Campground",
        lotteryWinners = 2,
        waitlistCapacity = 5,
        lotteryWaitlist = mutableListOf(
            "user1", "user2", "user3"
        ),
        registrationDate = "01/10/2026-10/10/2026",
        bookingDate = "15/10/2026-20/10/2026",
        availableStartDate = "15/10/2026",
        availableEndDate = "20/10/2026"
    )

    @Test
    fun testCapacityBelowWaitlistDisablesSave() {
        composeTestRule.setContent {
            UpdateLotteryListingScreen(campsite = campsite)
        }

        composeTestRule
            .onNodeWithTag("lotteryCapacityInput")
            .performTextReplacement("2")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .assertIsNotEnabled()
    }

    @Test
    fun testValidCapacityEnablesSave() {
        composeTestRule.setContent {
            UpdateLotteryListingScreen(campsite = campsite)
        }

        composeTestRule
            .onNodeWithTag("lotteryCapacityInput")
            .performTextReplacement("4")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .assertIsEnabled()
    }

    @Test
    fun testRemoveCapacityAllowsUnlimited() {
        var updated: Campsites? = null

        composeTestRule.setContent {
            UpdateLotteryListingScreen(
                campsite = campsite,
                onSave = { updated = it }
            )
        }

        composeTestRule
            .onNodeWithTag("lotteryCapacityInput")
            .performTextReplacement("")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(null, updated?.waitlistCapacity)
        }
    }
}
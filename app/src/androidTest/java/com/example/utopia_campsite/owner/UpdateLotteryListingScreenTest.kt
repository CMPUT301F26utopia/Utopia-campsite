package com.example.utopia_campsite.owner

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
/**
 * Tests updating a campsite lottery listing through the UI.
 */
class UpdateLotteryListingScreenTest {

    @get:Rule
    val composeTestRule =
        createAndroidComposeRule<ComponentActivity>()

    private val campsite = Campsites(
        id = "camp_001",
        name = "Banff Campground",
        lotteryWinners = 2,
        waitlistCapacity = 10,
        lotteryWaitlist = mutableListOf("user_001"),
        registrationDate = "01/10/2026-10/10/2026",
        bookingDate = "15/10/2026-20/10/2026",
        availableStartDate = "15/10/2026",
        availableEndDate = "20/10/2026"
    )

    @Test
    fun testSaveValidLotteryChanges() {
        var updated: Campsites? = null

        composeTestRule.setContent {
            UpdateLotteryListingScreen(
                campsite = campsite,
                onSave = { updated = it }
            )
        }

        composeTestRule
            .onNodeWithTag("lotteryWinnersInput")
            .performTextReplacement("4")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .performClick()

        composeTestRule.runOnIdle {
            assertNotNull(updated)
            assertEquals(4, updated!!.lotteryWinners)
            assertEquals(campsite.id, updated!!.id)
        }
    }

    @Test
    fun testInvalidWinnersDisablesSave() {
        composeTestRule.setContent {
            UpdateLotteryListingScreen(campsite = campsite)
        }

        composeTestRule
            .onNodeWithTag("lotteryWinnersInput")
            .performTextReplacement("0")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .assertIsNotEnabled()
    }

    @Test
    fun testValidWinnersEnablesSave() {
        composeTestRule.setContent {
            UpdateLotteryListingScreen(campsite = campsite)
        }

        composeTestRule
            .onNodeWithTag("lotteryWinnersInput")
            .performTextReplacement("5")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .assertIsEnabled()
    }

    @Test
    fun testInvalidCapacityDisablesSave() {
        composeTestRule.setContent {
            UpdateLotteryListingScreen(campsite = campsite)
        }

        composeTestRule
            .onNodeWithTag("lotteryCapacityInput")
            .performTextReplacement("0")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .assertIsNotEnabled()
    }

    @Test
    fun testNoSaveForInvalidInput() {
        var updated: Campsites? = null

        composeTestRule.setContent {
            UpdateLotteryListingScreen(
                campsite = campsite,
                onSave = { updated = it }
            )
        }

        composeTestRule
            .onNodeWithTag("lotteryWinnersInput")
            .performTextReplacement("-1")

        composeTestRule
            .onNodeWithTag("saveLotteryButton")
            .assertIsNotEnabled()

        composeTestRule.runOnIdle {
            assertNull(updated)
        }
    }
}
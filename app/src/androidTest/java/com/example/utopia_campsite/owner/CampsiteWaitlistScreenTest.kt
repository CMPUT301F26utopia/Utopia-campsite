package com.example.utopia_campsite.owner

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CampsiteWaitlistScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val campsite = Campsites(
        id = "camp_001",
        name = "Banff Campground",
        lotteryWaitlist = mutableListOf()
    )

    @Test
    fun waitlistTitleIsDisplayed() {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteWaitlistScreen(
                    campsite = campsite,
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("waitlistTitle")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Lottery Waitlist: Banff Campground")
            .assertIsDisplayed()
    }

    @Test
    fun emptyWaitlistShowsZeroEntrants() {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteWaitlistScreen(
                    campsite = campsite,
                    onBack = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("waitlistEntrantCount")
            .assertIsDisplayed()

        composeTestRule.onNodeWithText("Total Entrants: 0")
            .assertIsDisplayed()

        composeTestRule.onNodeWithTag("waitlistEmptyMessage")
            .assertIsDisplayed()
    }

    @Test
    fun backButtonCallsCallback() {
        var backClicked = false

        composeTestRule.setContent {
            MaterialTheme {
                CampsiteWaitlistScreen(
                    campsite = campsite,
                    onBack = { backClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Back")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(backClicked)
        }
    }
}
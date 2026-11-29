package com.example.utopia_campsite.user

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.utopia_campsite.owner.Campsites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * UI tests for:
 *
 * US 01.04.01: A lottery winner sees available reservation dates.
 * US 01.04.03: A lottery winner can decline an opportunity.
 */
class LotteryWinnerScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val campsite = Campsites(
        id = "campsite-1",
        name = "Test Campsite"
    )

    /**
     * US 01.04.01
     *
     * Checks that the dates supplied to the screen are displayed.
     */
    @Test
    fun winner_canSeeAvailableDates() {
        composeTestRule.setContent {
            LotteryWinnerScreen(
                campsite = campsite,
                opportunityId = "opportunity-1",
                isWinner = true,
                availableDates = listOf(
                    "01/12/2026",
                    "02/12/2026"
                ),
                onBack = {},
                onDecline = { null }
            )
        }

        composeTestRule
            .onNodeWithText("Available reservation dates")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("01/12/2026")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("02/12/2026")
            .assertIsDisplayed()
    }

    /**
     * US 01.04.01
     *
     * Checks the message shown when no dates remain.
     */
    @Test
    fun winner_noAvailableDates_showsMessage() {
        composeTestRule.setContent {
            LotteryWinnerScreen(
                campsite = campsite,
                opportunityId = "opportunity-1",
                isWinner = true,
                availableDates = emptyList(),
                onBack = {},
                onDecline = { null }
            )
        }

        composeTestRule
            .onNodeWithText("There are no remaining dates available.")
            .assertIsDisplayed()
    }

    /**
     * US 01.04.03
     *
     * Checks that confirming a decline sends the correct opportunity ID
     * and displays the success message.
     */
    @Test
    fun winner_confirmsDecline_showsSuccess() {
        var declinedOpportunityId: String? = null

        composeTestRule.setContent {
            LotteryWinnerScreen(
                campsite = campsite,
                opportunityId = "opportunity-1",
                isWinner = true,
                availableDates = listOf("01/12/2026"),
                onBack = {},
                onDecline = { opportunityId ->
                    declinedOpportunityId = opportunityId
                    null // Simulates a successful save.
                }
            )
        }

        composeTestRule
            .onNodeWithText("Decline opportunity")
            .performClick()

        composeTestRule
            .onNodeWithText("Decline opportunity?")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Yes, decline")
            .performClick()

        composeTestRule
            .onNodeWithText("You have declined this reservation opportunity.")
            .assertIsDisplayed()

        assertEquals("opportunity-1", declinedOpportunityId)
    }

    /**
     * US 01.04.03
     *
     * Checks that cancelling the confirmation does not send a decline.
     */
    @Test
    fun winner_keepsOpportunity_doesNotDecline() {
        var declinedOpportunityId: String? = null

        composeTestRule.setContent {
            LotteryWinnerScreen(
                campsite = campsite,
                opportunityId = "opportunity-1",
                isWinner = true,
                availableDates = listOf("01/12/2026"),
                onBack = {},
                onDecline = { opportunityId ->
                    declinedOpportunityId = opportunityId
                    null
                }
            )
        }

        composeTestRule
            .onNodeWithText("Decline opportunity")
            .performClick()

        composeTestRule
            .onNodeWithText("Keep opportunity")
            .performClick()

        assertNull(declinedOpportunityId)

        composeTestRule
            .onNodeWithText("Decline opportunity")
            .assertIsDisplayed()
    }

    /**
     * US 01.04.03
     *
     * Checks that an error is shown if saving the decline fails.
     */
    @Test
    fun winner_declineFails_showsErrorAndAllowsRetry() {
        composeTestRule.setContent {
            LotteryWinnerScreen(
                campsite = campsite,
                opportunityId = "opportunity-1",
                isWinner = true,
                availableDates = listOf("01/12/2026"),
                onBack = {},
                onDecline = { "Could not save decline." }
            )
        }

        composeTestRule
            .onNodeWithText("Decline opportunity")
            .performClick()

        composeTestRule
            .onNodeWithText("Yes, decline")
            .performClick()

        composeTestRule
            .onNodeWithText("Could not save decline.")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Decline opportunity")
            .assertIsDisplayed()
    }
}
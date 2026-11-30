package com.example.utopia_campsite.user

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.utopia_campsite.owner.Campsites
import org.junit.Rule
import org.junit.Test

/**
 * UI tests for a campsite's card in the campsite list:
 * it shows the name, location, maximum occupancy and rating (US 01.01.04)
 */
class CampsiteSummaryRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun summaryRow_withRatings_showsAllFourDetails(){
        val campsite = Campsites(
            name = "Lakeside",
            address = "Banff, AB",
            maximumOccupants = 8,
            ratings = mapOf("user1" to 4, "user2" to 5)
        )
        composeTestRule.setContent { CampsiteSummaryRow(campsite) }

        composeTestRule.onNodeWithText("Lakeside").assertIsDisplayed()
        composeTestRule.onNodeWithText("Banff, AB").assertIsDisplayed()
        composeTestRule.onNodeWithText("Max occupancy: 8").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rating: 4.50").assertIsDisplayed() // (4 + 5) / 2
    } //end summaryRow_withRatings_showsAllFourDetails

    @Test
    fun summaryRow_noRatings_showsNoRatingsYet(){
        composeTestRule.setContent { CampsiteSummaryRow(Campsites(name = "Lakeside")) }

        composeTestRule.onNodeWithText("Rating: No ratings yet").assertIsDisplayed()
    } //end summaryRow_noRatings_showsNoRatingsYet
}

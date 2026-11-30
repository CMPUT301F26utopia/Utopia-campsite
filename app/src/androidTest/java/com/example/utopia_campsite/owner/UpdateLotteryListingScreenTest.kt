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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/**
 * UI tests for listing a campsite in a lottery for a period (US 02.04.01, 02.04.03)
 * and setting the number of winners (US 02.04.05)
 * onSave only keeps the campsite, so the tests don't write to firebase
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
    val composeTestRule = createComposeRule()

    private val campsite = Campsites(
        id = "campsite1",
        name = "Lakeside",
        lotteryWinners = 2,
        registrationDate = "10/11/2026-20/11/2026",
        bookingDate = "10/12/2026-12/12/2026"
    )

    /**
     * Replaces the text in one of the screen's text fields
     * @param field: the text field's position on the screen, counted from the top starting at 0
     * @param text: the new text
     */
    private fun replace(field: Int, text: String){
        composeTestRule.onAllNodes(hasSetTextAction())[field].performTextReplacement(text)
    } //end replace

    @Test
    fun lotteryListing_newPeriod_isSaved(){
        var saved = campsite
        composeTestRule.setContent { UpdateLotteryListingScreen(campsite = campsite, onSave = { saved = it }) }

        replace(2, "01/12/2026") // registration start
        replace(3, "05/12/2026") // registration end
        composeTestRule.onNodeWithText("Save Changes").performClick()

        assertEquals("01/12/2026-05/12/2026", saved.registrationDate)
    } //end lotteryListing_newPeriod_isSaved

    @Test
    fun lotteryListing_startAfterEnd_showsError(){
        composeTestRule.setContent { UpdateLotteryListingScreen(campsite = campsite) }

        replace(2, "06/12/2026") // registration start, one day after the end
        replace(3, "05/12/2026") // registration end

        composeTestRule.onNodeWithText("Enter a valid registration period.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()
    } //end lotteryListing_startAfterEnd_showsError

    @Test
    fun lotteryListing_newWinners_isSaved(){
        var saved = campsite
        composeTestRule.setContent { UpdateLotteryListingScreen(campsite = campsite, onSave = { saved = it }) }

        replace(0, "5") // number of winners
        composeTestRule.onNodeWithText("Save Changes").performClick()

        assertEquals(5, saved.lotteryWinners)
    } //end lotteryListing_newWinners_isSaved

    @Test
    fun lotteryListing_zeroWinners_cannotSave(){
        composeTestRule.setContent { UpdateLotteryListingScreen(campsite = campsite) }

        replace(0, "0") // number of winners

        composeTestRule.onNodeWithText("Save Changes").assertIsNotEnabled()
    } //end lotteryListing_zeroWinners_cannotSave
}

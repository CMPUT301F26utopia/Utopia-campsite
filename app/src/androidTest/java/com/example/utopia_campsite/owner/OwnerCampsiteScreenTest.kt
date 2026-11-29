package com.example.utopia_campsite.owner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * UI tests for:
 *
 * US 02.01.03: An owner can update campsite details.
 * US 02.01.04: An owner can view campsite details.
 */
class OwnerCampsiteScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val campsite = Campsites(
        id = "campsite-1",
        name = "Original Campsite",
        address = "Edmonton",
        description = "A quiet campsite",
        maximumOccupants = 10,
        latitude = 53.5,
        longitude = -113.5
    )

    /**
     * US 02.01.04
     *
     * Checks that the owner can see the selected campsite's details.
     */
    @Test
    fun owner_canSeeCampsiteDetails() {
        composeTestRule.setContent {
            CampsiteScreens(
                campsite = campsite,
                onBack = {},
                onSave = { _, _ -> },
                onSaveLottery = { _, _ -> }
            )
        }

        composeTestRule
            .onNodeWithText("Original Campsite")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Address: Edmonton")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Description: A quiet campsite")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Maximum occupants: 10")
            .assertIsDisplayed()
    }

    /**
     * US 02.01.03
     *
     * Checks that saving an edited name sends the updated campsite
     * to the save callback and displays the new name after success.
     */
    @Test
    fun owner_editsCampsiteName_savesAndDisplaysNewName() {
        var savedCampsite: Campsites? = null

        composeTestRule.setContent {
            CampsiteScreens(
                campsite = campsite,
                onBack = {},
                onSave = { updated, finished ->
                    savedCampsite = updated
                    finished(null) // Simulates a successful save.
                },
                onSaveLottery = { _, _ -> }
            )
        }

        composeTestRule
            .onNodeWithText("Edit campsite")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Original Campsite")
            .performTextClearance()

        composeTestRule
            .onNodeWithText("Name")
            .performTextInput("Updated Campsite")

        composeTestRule
            .onNodeWithText("Save changes")
            .performScrollTo()
            .performClick()

        assertEquals("Updated Campsite", savedCampsite?.name)

        composeTestRule
            .onNodeWithText("Updated Campsite")
            .assertIsDisplayed()
    }

    /**
     * US 02.01.03
     *
     * Checks that an empty name is rejected before the save callback runs.
     */
    @Test
    fun owner_emptyName_showsErrorWithoutSaving() {
        var savedCampsite: Campsites? = null

        composeTestRule.setContent {
            CampsiteScreens(
                campsite = campsite,
                onBack = {},
                onSave = { updated, finished ->
                    savedCampsite = updated
                    finished(null)
                },
                onSaveLottery = { _, _ -> }
            )
        }

        composeTestRule
            .onNodeWithText("Edit campsite")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Original Campsite")
            .performTextClearance()

        composeTestRule
            .onNodeWithText("Save changes")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Please enter a name, address and description.")
            .performScrollTo()
            .assertIsDisplayed()

        assertNull(savedCampsite)
    }

    /**
     * US 02.01.03
     *
     * Checks that a failed save leaves the edit form open
     * and displays the error.
     */
    @Test
    fun owner_saveFails_showsError() {
        composeTestRule.setContent {
            CampsiteScreens(
                campsite = campsite,
                onBack = {},
                onSave = { _, finished ->
                    finished("Could not save campsite.")
                },
                onSaveLottery = { _, _ -> }
            )
        }

        composeTestRule
            .onNodeWithText("Edit campsite")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Save changes")
            .performScrollTo()
            .performClick()

        composeTestRule
            .onNodeWithText("Could not save campsite.")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
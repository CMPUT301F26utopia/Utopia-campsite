package com.example.utopia_campsite.owner

import androidx.activity.ComponentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Tests owner campsite card rendering and interactions (UI side)
 */
class OwnerCampsiteListScreenTest {

    @get:Rule
    val composeTestRule =
        createAndroidComposeRule<ComponentActivity>()

    private val sampleCampsite = Campsites(
        id = "camp_001",
        name = "Banff Campground",
        ownerId = "owner_001",
        description = "Mountain campsite"
    )

    @Test
    fun testCampsiteNameDisplayed() {
        composeTestRule.setContent {
            OwnerCampsiteCard(
                modifier = Modifier,
                campsite = sampleCampsite,
                status = "Registration Period",
                buttonText = "View Waitlist",
                onActionClick = {},
                onCampsiteClick = {}
            )
        }

        composeTestRule
            .onNodeWithTag("ownerCampsiteName")
            .assertTextEquals("Banff Campground")
    }

    @Test
    fun testCampsiteStatusDisplayed() {
        composeTestRule.setContent {
            OwnerCampsiteCard(
                modifier = Modifier,
                campsite = sampleCampsite,
                status = "Registration Period",
                buttonText = "View Waitlist",
                onActionClick = {},
                onCampsiteClick = {}
            )
        }

        composeTestRule
            .onNodeWithTag("ownerCampsiteStatus")
            .assertTextEquals("Status: Registration Period")
    }

    @Test
    fun testCampsiteActionButtonDisplayed() {
        composeTestRule.setContent {
            OwnerCampsiteCard(
                modifier = Modifier,
                campsite = sampleCampsite,
                status = "Registration Period",
                buttonText = "View Waitlist",
                onActionClick = {},
                onCampsiteClick = {}
            )
        }

        composeTestRule
            .onNodeWithTag("ownerCampsiteActionButton")
            .assertExists()
    }

    @Test
    fun testClickCampsiteName() {
        var clicked = false

        composeTestRule.setContent {
            OwnerCampsiteCard(
                modifier = Modifier,
                campsite = sampleCampsite,
                status = "",
                buttonText = "View Details",
                onActionClick = {},
                onCampsiteClick = { clicked = true }
            )
        }

        composeTestRule
            .onNodeWithTag("ownerCampsiteName")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(clicked)
        }
    }

    @Test
    fun testClickCampsiteActionButton() {
        var actionCount = 0

        composeTestRule.setContent {
            OwnerCampsiteCard(
                modifier = Modifier,
                campsite = sampleCampsite,
                status = "Registration Period",
                buttonText = "View Waitlist",
                onActionClick = { actionCount++ },
                onCampsiteClick = {}
            )
        }

        composeTestRule
            .onNodeWithTag("ownerCampsiteActionButton")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(1, actionCount)
        }
    }
}
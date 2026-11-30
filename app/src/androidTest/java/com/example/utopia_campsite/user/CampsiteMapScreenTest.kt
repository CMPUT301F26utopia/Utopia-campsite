package com.example.utopia_campsite.user

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.utopia_campsite.admin.AdminCampsiteDetailScreen
import com.example.utopia_campsite.owner.Campsites
import com.example.utopia_campsite.user.util.CampsiteDetailsContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for viewing a campsite on a map
 *
 * The map screen is only tested with campsites that have no location, so no map is drawn
 * and no tiles are downloaded from OpenStreetMap during tests.
 * The "View on map" button is tested on the shared details content and the admin details screen
 */
@RunWith(AndroidJUnit4::class)
class CampsiteMapScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val withLocation = Campsites(
        id = "camp_001",
        name = "Banff Mountain Campground",
        address = "Banff, Alberta",
        latitude = 51.1784,
        longitude = -115.5708
    )
    private val noLocation = Campsites(
        id = "camp_002",
        name = "Unmapped Campground",
        address = ""
    )

    private var backClicks = 0
    private var mapClicks = 0

    // ---------- Map screen ----------

    private fun setMapScreen(campsite: Campsites) {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteMapScreen(campsite = campsite, onBack = { backClicks++ })
            }
        }
    } //end setMapScreen

    @Test
    fun testNoLocationShowsMessage() {
        setMapScreen(noLocation)
        composeTestRule.onNodeWithText("No location for this campsite").assertIsDisplayed()
    }

    @Test
    fun testTitleIsCampsiteName() {
        setMapScreen(noLocation)
        composeTestRule.onNodeWithText("Unmapped Campground").assertIsDisplayed()
    }

    @Test
    fun testBlankNameShowsCampsite() {
        setMapScreen(noLocation.copy(name = ""))
        composeTestRule.onNodeWithText("Campsite").assertIsDisplayed()
    }

    @Test
    fun testBackArrowCallsOnBack() {
        setMapScreen(noLocation)
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backClicks)
    }

    // ---------- "View on map" on the details screen ----------

    private fun setDetails(campsite: Campsites, onViewMap: (() -> Unit)?) {
        composeTestRule.setContent {
            MaterialTheme {
                CampsiteDetailsContent(campsite = campsite, onViewMap = onViewMap)
            }
        }
    } //end setDetails

    @Test
    fun testViewOnMapShownWithLocationAndCallback() {
        setDetails(withLocation, onViewMap = { mapClicks++ })
        composeTestRule.onNodeWithText("View on map").assertIsDisplayed()
    }

    @Test
    fun testViewOnMapCallsOnViewMap() {
        setDetails(withLocation, onViewMap = { mapClicks++ })
        composeTestRule.onNodeWithText("View on map").performClick()
        assertEquals(1, mapClicks)
    }

    @Test
    fun testViewOnMapHiddenWithoutLocation() {
        setDetails(noLocation, onViewMap = { mapClicks++ })
        composeTestRule.onNodeWithText("View on map").assertDoesNotExist()
    }

    @Test
    fun testViewOnMapHiddenWithoutCallback() {
        setDetails(withLocation, onViewMap = null)
        composeTestRule.onNodeWithText("View on map").assertDoesNotExist()
    }

    // ---------- "View on map" on the admin details screen ----------

    @Test
    fun testAdminDetailsShowsViewOnMap() {
        composeTestRule.setContent {
            MaterialTheme {
                AdminCampsiteDetailScreen(withLocation, rememberNavController())
            }
        }
        // not tapped: the test NavController has no map route to go to
        composeTestRule.onNodeWithText("View on map").assertIsDisplayed()
    }

    @Test
    fun testAdminDetailsHidesViewOnMapWithoutLocation() {
        composeTestRule.setContent {
            MaterialTheme {
                AdminCampsiteDetailScreen(noLocation, rememberNavController())
            }
        }
        composeTestRule.onNodeWithText("View on map").assertDoesNotExist()
    }
}
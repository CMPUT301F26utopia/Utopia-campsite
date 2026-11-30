package com.example.utopia_campsite.owner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class OwnerViewNotificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testOwnerCanViewSentNotifications() {
        composeTestRule.setContent {
            allNotificationsScreen()
            AllNotificationsDialog(ownerId = "owner_001")
        }

        composeTestRule.onNodeWithText("All Sent Notifications").assertIsDisplayed()
        composeTestRule.onNodeWithText("Close").performClick()
    }
}

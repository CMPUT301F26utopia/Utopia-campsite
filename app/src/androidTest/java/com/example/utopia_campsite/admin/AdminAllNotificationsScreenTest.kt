
package com.example.utopia_campsite.admin

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import org.junit.Rule
import org.junit.Test
import com.example.utopia_campsite.owner.Notification
import com.example.utopia_campsite.owner.Owner
import com.example.utopia_campsite.user.User
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals


/**
 * UI tests for NotificationsLogScreen and AdminNotificationCard.
 *
 * Tests verify that notifications are displayed when they exist,
 * and that recipient and owner information is only displayed
 * when the corresponding user or owner is found.
 *
 * Also tests that no notification is displayed when the
 * notifications list is empty.
 *
 * NOTE: These tests use fake notification, user and owner data.
 * No real Firebase operations are performed.
 */
class AdminAllNotificationsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val notification = Notification(
        notificationId = "notification1",
        title = "Important Announcement",
        body = "The campsite will close early.",
        ownerId = "owner1",
        campsiteId = "camp1",
        recipientId = "user1",
        date = "2026-11-30",
        time = "10:30:00"
    )

    private val user = User(
        deviceID = "user1",
        firstName = "John",
        lastName = "Doe"
    )

    private val owner = Owner(
        deviceID = "owner1",
        firstName = "Jane",
        lastName = "Smith"
    )

    // Test 1: Notification is displayed when user and owner exist
    @Test
    fun notificationDisplayedWhenUserAndOwnerExist() {

        composeTestRule.setContent {
            AdminNotificationCard(
                notification = notification,
                user = user,
                owner = owner
            )
        }

        composeTestRule.onNodeWithText(
            "Important Announcement"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "The campsite will close early."
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "To: John Doe"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "From: Jane Smith"
        ).assertIsDisplayed()
    }

    // Test 2: Notification is displayed when user is null
    @Test
    fun notificationDisplayedWhenUserIsNull() {

        composeTestRule.setContent {
            AdminNotificationCard(
                notification = notification,
                user = null,
                owner = owner
            )
        }

        composeTestRule.onNodeWithText(
            "Important Announcement"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "The campsite will close early."
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "From: Jane Smith"
        ).assertIsDisplayed()

        composeTestRule.onAllNodesWithText(
            "To: John Doe"
        ).assertCountEquals(0)
    }

    // Test 3: Notification is displayed when owner is null
    @Test
    fun notificationDisplayedWhenOwnerIsNull() {

        composeTestRule.setContent {
            AdminNotificationCard(
                notification = notification,
                user = user,
                owner = null
            )
        }

        composeTestRule.onNodeWithText(
            "Important Announcement"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "The campsite will close early."
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "To: John Doe"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "From: Jane Smith"
        ).assertDoesNotExist()
    }

    // Test 4: Neither user nor owner exists
    @Test
    fun notificationDisplayedWhenUserAndOwnerAreNull() {

        composeTestRule.setContent {
            AdminNotificationCard(
                notification = notification,
                user = null,
                owner = null
            )
        }

        composeTestRule.onNodeWithText(
            "Important Announcement"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "The campsite will close early."
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "To: John Doe"
        ).assertDoesNotExist()

        composeTestRule.onNodeWithText(
            "From: Jane Smith"
        ).assertDoesNotExist()
    }

    // Test 5: No notification is displayed when list is empty
    @Test
    fun noNotificationDisplayedWhenListIsEmpty() {

        composeTestRule.setContent {
            NotificationsLogScreen(
                notifications = mutableListOf(),
                userList = mutableListOf(user),
                ownerList = mutableListOf(owner)
            )
        }

        composeTestRule.onNodeWithText(
            "All Notifications"
        ).assertIsDisplayed()

        composeTestRule.onNodeWithText(
            "Important Announcement"
        ).assertDoesNotExist()
    }
}

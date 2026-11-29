package com.example.utopia_campsite.admin

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.utopia_campsite.messaging.ChatScreen
import com.example.utopia_campsite.messaging.Conversation
import com.example.utopia_campsite.messaging.Message
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Date

/**
 * UI tests for admins reviewing conversations (Utopia 03.12.01)
 *
 * AdminConversationListScreen is tested directly with fake conversations and names.
 * The read only viewer is tested through ChatScreen with readOnly = true and senderNames,
 * which is what AdminConversationRoute shows once the conversation has loaded.
 * No test touches Firestore
 */
@RunWith(AndroidJUnit4::class)
class AdminConversationScreensTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sentAt = Date()

    private val banff = Conversation(
        id = "camp_001_user_001",
        campsiteId = "camp_001",
        campsiteName = "Banff Mountain Campground",
        ownerId = "owner_001",
        userId = "user_001",
        lastMessage = "Thanks, is firewood included?",
        lastMessageAt = sentAt
    )
    private val unnamed = Conversation(
        id = "camp_002_user_002",
        campsiteId = "camp_002",
        campsiteName = "",
        ownerId = "owner_002",
        userId = "user_002",
        lastMessage = "See you Friday"
    )

    private val names = mapOf("owner_001" to "Jane Doe", "user_001" to "Sam Lee")

    private val clicked = mutableListOf<Conversation>()
    private var backClicks = 0

    private fun setList(
        conversations: List<Conversation> = listOf(banff),
        errorMessage: String? = null,
        names: Map<String, String> = this.names
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                AdminConversationListScreen(
                    conversations = conversations,
                    onConversationClick = { clicked.add(it) },
                    onBack = { backClicks++ },
                    errorMessage = errorMessage,
                    names = names
                )
            }
        }
    } //end setList

    // ---------- Conversation list ----------

    @Test
    fun testTitleIsShown() {
        setList()
        composeTestRule.onNodeWithText("Conversations").assertIsDisplayed()
    }

    @Test
    fun testNoConversationsShowsEmptyState() {
        setList(conversations = emptyList())
        composeTestRule.onNodeWithText("No conversations yet.").assertIsDisplayed()
    }

    @Test
    fun testRowShowsCampsiteAndLastMessage() {
        setList()
        composeTestRule.onNodeWithText("Banff Mountain Campground").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thanks, is firewood included?").assertIsDisplayed()
        composeTestRule.onNodeWithText("No conversations yet.").assertDoesNotExist()
    }

    @Test
    fun testRowShowsOwnerAndEntrantNames() {
        setList()
        composeTestRule.onNodeWithText("Owner: Jane Doe · Entrant: Sam Lee").assertIsDisplayed()
    }

    @Test
    fun testRowFallsBackToShortIdsBeforeNamesLoad() {
        setList(names = emptyMap())
        composeTestRule.onNodeWithText("Owner: owner_ · Entrant: user_0").assertIsDisplayed()
    }

    @Test
    fun testRowShowsTheTimeOfTheLastMessage() {
        setList()
        composeTestRule.onNodeWithText(formatTime(sentAt)).assertIsDisplayed()
    }

    @Test
    fun testBlankCampsiteNameShowsUnnamedCampsite() {
        setList(conversations = listOf(unnamed))
        composeTestRule.onNodeWithText("Unnamed campsite").assertIsDisplayed()
    }

    @Test
    fun testEveryConversationIsListed() {
        setList(conversations = listOf(banff, unnamed))
        composeTestRule.onNodeWithText("Banff Mountain Campground").assertIsDisplayed()
        composeTestRule.onNodeWithText("See you Friday").assertIsDisplayed()
    }

    @Test
    fun testErrorMessageIsShown() {
        setList(conversations = emptyList(), errorMessage = "Couldn't load conversations: offline")
        composeTestRule.onNodeWithText("Couldn't load conversations: offline").assertIsDisplayed()
    }

    @Test
    fun testTappingARowPassesThatConversation() {
        setList(conversations = listOf(banff, unnamed))
        composeTestRule.onNodeWithText("See you Friday").performClick()
        assertEquals(listOf(unnamed), clicked)
    }

    @Test
    fun testBackArrowCallsOnBack() {
        setList()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backClicks)
    }

    // ---------- Read only viewer ----------

    private val fromOwner = Message(id = "1", senderId = "owner_001", text = "Check-in is after 3 PM.")
    private val fromEntrant = Message(id = "2", senderId = "user_001", text = "Thanks, is firewood included?")

    private val sent = mutableListOf<String>()

    private fun setViewer(
        messages: List<Message> = listOf(fromOwner, fromEntrant),
        senderNames: Map<String, String> = mapOf(
            "owner_001" to "Owner: Jane Doe",
            "user_001" to "Entrant: Sam Lee"
        )
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                // same arguments AdminConversationRoute passes through ChatRoute
                ChatScreen(
                    title = banff.campsiteName,
                    myId = banff.ownerId,
                    messages = messages,
                    onSend = { sent.add(it) },
                    onBack = { backClicks++ },
                    readOnly = true,
                    senderNames = senderNames
                )
            }
        }
    } //end setViewer

    @Test
    fun testViewerShowsReadOnlyNotice() {
        setViewer()
        composeTestRule.onNodeWithText("This conversation is read only").assertIsDisplayed()
    }

    @Test
    fun testViewerHasNoMessageBoxOrSendButton() {
        setViewer()
        composeTestRule.onNodeWithContentDescription("Send").assertDoesNotExist()
        composeTestRule.onNodeWithText("Message").assertDoesNotExist()
        assertTrue(sent.isEmpty())
    }

    @Test
    fun testViewerLabelsEachMessageWithItsSender() {
        setViewer()
        composeTestRule.onNodeWithText("Owner: Jane Doe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Entrant: Sam Lee").assertIsDisplayed()
    }

    @Test
    fun testViewerShowsBothSidesOfTheConversation() {
        setViewer()
        composeTestRule.onNodeWithText("Check-in is after 3 PM.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thanks, is firewood included?").assertIsDisplayed()
    }

    @Test
    fun testViewerEmptyStateIsForReadOnly() {
        setViewer(messages = emptyList())
        composeTestRule.onNodeWithText("No messages in this conversation.").assertIsDisplayed()
        composeTestRule.onNodeWithText("No messages yet. Say hello!").assertDoesNotExist()
    }

    @Test
    fun testNoLabelsWithoutSenderNames() {
        setViewer(senderNames = emptyMap())
        composeTestRule.onNodeWithText("Owner: Jane Doe").assertDoesNotExist()
        composeTestRule.onNodeWithText("Entrant: Sam Lee").assertDoesNotExist()
    }
}

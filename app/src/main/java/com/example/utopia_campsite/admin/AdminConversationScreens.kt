/**
 * Lets admins review the conversations between entrants and owners, read only
 *
 * AdminConversationListRoute lists every conversation, newest first
 * AdminConversationRoute opens one conversation in ChatRoute with readOnly = true,
 * so admins can't send messages. The owner's messages are on the right, the entrant's on the left
 */
package com.example.utopia_campsite.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.utopia_campsite.messaging.ChatRoute
import com.example.utopia_campsite.messaging.Conversation
import com.example.utopia_campsite.messaging.MessageRepository
import kotlinx.coroutines.flow.catch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Loads every conversation and shows the list
 *
 * @param onConversationClick: called with the conversation the admin tapped
 * @param onBack: called when the back arrow is pressed
 * @param repository: the repository to read conversations with
 */
@Composable
fun AdminConversationListRoute(
    onConversationClick: (Conversation) -> Unit,
    onBack: () -> Unit,
    repository: MessageRepository = remember { MessageRepository() }
) {
    var loadError by remember { mutableStateOf<String?>(null) }

    // keeps listening while the screen is open
    val conversations by remember {
        repository.observeAllConversations().catch {
            loadError = "Couldn't load conversations: ${it.message}"
            emit(emptyList())
        }
    }.collectAsState(initial = emptyList())

    AdminConversationListScreen(
        conversations = conversations,
        onConversationClick = onConversationClick,
        onBack = onBack,
        errorMessage = loadError
    )
} //end AdminConversationListRoute

/**
 * Shows the list of conversations, newest first
 *
 * @param conversations: the conversations to show
 * @param onConversationClick: called with the conversation the admin tapped
 * @param onBack: called when the back arrow is pressed
 * @param errorMessage: shown in red above the list if not null
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConversationListScreen(
    conversations: List<Conversation>,
    onConversationClick: (Conversation) -> Unit,
    onBack: () -> Unit,
    errorMessage: String? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Conversations") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            if (errorMessage != null) {
                Text(text = errorMessage, color = Color.Red, modifier = Modifier.padding(16.dp))
            }
            if (conversations.isEmpty()) {
                Text("No conversations yet.", modifier = Modifier.padding(16.dp))
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(conversations, key = { it.id }) { conversation ->
                        ConversationRow(conversation, onClick = { onConversationClick(conversation) })
                    }
                }
            }
        }
    }
} //end AdminConversationListScreen

/**
 * One row of the list: the campsite, the newest message and who is talking
 *
 * @param conversation: the conversation to show
 * @param onClick: called when the row is tapped
 */
@Composable
private fun ConversationRow(conversation: Conversation, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = conversation.campsiteName.ifBlank { "Unnamed campsite" },
                fontWeight = FontWeight.Bold
            )
            Text(
                text = conversation.lastMessage,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Owner ${shortId(conversation.ownerId)} · Entrant ${shortId(conversation.userId)}",
                style = MaterialTheme.typography.labelSmall
            )
            conversation.lastMessageAt?.let {
                Text(text = formatTime(it), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
} //end ConversationRow

/**
 * Loads one conversation by its id, then shows it in the chat screen, read only
 * The admin is shown as the owner (myId = ownerId) so the owner's messages are on the right
 * and the entrant's on the left. Nothing is sent because readOnly is true
 *
 * @param conversationId: the id of the conversation, see conversationId in Conversation.kt
 * @param onBack: called when the back arrow is pressed
 * @param repository: the repository to load the conversation with
 */
@Composable
fun AdminConversationRoute(
    conversationId: String,
    onBack: () -> Unit,
    repository: MessageRepository = remember { MessageRepository() }
) {
    var conversation by remember(conversationId) { mutableStateOf<Conversation?>(null) }
    var loadError by remember(conversationId) { mutableStateOf<String?>(null) }

    LaunchedEffect(conversationId) {
        repository.getConversation(
            conversationId = conversationId,
            onSuccess = { conversation = it },
            onFailure = { loadError = "Couldn't load the conversation: ${it.message}" }
        )
    }

    val loaded = conversation
    when {
        loaded != null -> ChatRoute(
            conversation = loaded,
            myId = loaded.ownerId,
            onBack = onBack,
            readOnly = true
        )
        loadError != null -> Text(loadError!!, color = Color.Red, modifier = Modifier.padding(16.dp))
        else -> CircularProgressIndicator()
    }
} //end AdminConversationRoute

/** The first 6 characters of a uid, enough to tell people apart in a list */
private fun shortId(id: String): String = id.take(6).ifBlank { "?" }

private fun formatTime(date: Date): String =
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(date)
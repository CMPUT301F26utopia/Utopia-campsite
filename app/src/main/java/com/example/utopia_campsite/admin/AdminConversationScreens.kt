/**
 * Lets admins review the conversations between entrants and owners, read only
 *
 * AdminConversationListRoute lists every conversation, newest first, with the owner's and entrant's names
 * AdminConversationRoute opens one conversation in ChatRoute with readOnly = true,
 * so admins can't send messages. The owner's messages are on the right, the entrant's on the left,
 * and each message is labelled with who sent it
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
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.utopia_campsite.owner.OwnerRepository
import com.example.utopia_campsite.user.UserRepository
import kotlinx.coroutines.flow.catch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Looks up a person's full name from their uid
 * Entrants are in "users" and owners in "owners", so it tries "users" first, then "owners"
 * Calls onName only if a non-blank name is found
 *
 * @param uid: the uid of the person
 * @param onName: called with the person's full name
 */
fun lookUpName(uid: String, onName: (String) -> Unit) {
    UserRepository().getUser(
        userId = uid,
        onSuccess = { user ->
            val name = "${user.firstName} ${user.lastName}".trim()
            if (name.isNotBlank()) onName(name)
        },
        onFailure = {
            OwnerRepository().getOwner(
                ownerId = uid,
                onSuccess = { owner ->
                    val name = "${owner.firstName} ${owner.lastName}".trim()
                    if (name.isNotBlank()) onName(name)
                },
                onFailure = {}
            )
        }
    )
} //end lookUpName

/**
 * Loads every conversation and the names of the people in them, then shows the list
 *
 * @param onConversationClick: called with the conversation the admin tapped
 * @param onBack: called when the back arrow is pressed
 * @param repository: the repository to read conversations with
 * @param getName: looks up a person's name from their uid; passed in so tests can use a fake
 */
@Composable
fun AdminConversationListRoute(
    onConversationClick: (Conversation) -> Unit,
    onBack: () -> Unit,
    repository: MessageRepository = remember { MessageRepository() },
    getName: (String, (String) -> Unit) -> Unit = ::lookUpName
) {
    var loadError by remember { mutableStateOf<String?>(null) }
    // uid -> full name, filled in as lookups come back
    val names = remember { mutableStateMapOf<String, String>() }
    // uids already looked up, so each person is only fetched once
    val requested = remember { mutableSetOf<String>() }

    // keeps listening while the screen is open
    val conversations by remember {
        repository.observeAllConversations().catch {
            loadError = "Couldn't load conversations: ${it.message}"
            emit(emptyList())
        }
    }.collectAsState(initial = emptyList())

    LaunchedEffect(conversations) {
        conversations.flatMap { it.participants }
            .filter { it.isNotBlank() && requested.add(it) }
            .forEach { uid -> getName(uid) { name -> names[uid] = name } }
    }

    AdminConversationListScreen(
        conversations = conversations,
        onConversationClick = onConversationClick,
        onBack = onBack,
        errorMessage = loadError,
        names = names
    )
} //end AdminConversationListRoute

/**
 * Shows the list of conversations, newest first
 *
 * @param conversations: the conversations to show
 * @param onConversationClick: called with the conversation the admin tapped
 * @param onBack: called when the back arrow is pressed
 * @param errorMessage: shown in red above the list if not null
 * @param names: full names keyed by uid; a shortened uid is shown for anyone missing
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConversationListScreen(
    conversations: List<Conversation>,
    onConversationClick: (Conversation) -> Unit,
    onBack: () -> Unit,
    errorMessage: String? = null,
    names: Map<String, String> = emptyMap(),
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
                        ConversationRow(
                            conversation = conversation,
                            ownerName = displayName(conversation.ownerId, names),
                            entrantName = displayName(conversation.userId, names),
                            onClick = { onConversationClick(conversation) }
                        )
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
 * @param ownerName: the owner's name, or a shortened uid
 * @param entrantName: the entrant's name, or a shortened uid
 * @param onClick: called when the row is tapped
 */
@Composable
private fun ConversationRow(
    conversation: Conversation,
    ownerName: String,
    entrantName: String,
    onClick: () -> Unit
) {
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
                text = "Owner: $ownerName · Entrant: $entrantName",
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
 * and the entrant's on the left. Each message is labelled "Owner: name" or "Entrant: name".
 * Nothing is sent because readOnly is true
 *
 * @param conversationId: the id of the conversation, see conversationId in Conversation.kt
 * @param onBack: called when the back arrow is pressed
 * @param repository: the repository to load the conversation with
 * @param getName: looks up a person's name from their uid; passed in so tests can use a fake
 */
@Composable
fun AdminConversationRoute(
    conversationId: String,
    onBack: () -> Unit,
    repository: MessageRepository = remember { MessageRepository() },
    getName: (String, (String) -> Unit) -> Unit = ::lookUpName
) {
    var conversation by remember(conversationId) { mutableStateOf<Conversation?>(null) }
    var loadError by remember(conversationId) { mutableStateOf<String?>(null) }
    var ownerName by remember(conversationId) { mutableStateOf<String?>(null) }
    var entrantName by remember(conversationId) { mutableStateOf<String?>(null) }

    LaunchedEffect(conversationId) {
        repository.getConversation(
            conversationId = conversationId,
            onSuccess = { loaded ->
                conversation = loaded
                if (loaded.ownerId.isNotBlank()) getName(loaded.ownerId) { ownerName = it }
                if (loaded.userId.isNotBlank()) getName(loaded.userId) { entrantName = it }
            },
            onFailure = { loadError = "Couldn't load the conversation: ${it.message}" }
        )
    }

    val loaded = conversation
    when {
        loaded != null -> ChatRoute(
            conversation = loaded,
            myId = loaded.ownerId,
            onBack = onBack,
            readOnly = true,
            senderNames = mapOf(
                loaded.ownerId to "Owner: ${ownerName ?: shortId(loaded.ownerId)}",
                loaded.userId to "Entrant: ${entrantName ?: shortId(loaded.userId)}"
            )
        )
        loadError != null -> Text(loadError!!, color = Color.Red, modifier = Modifier.padding(16.dp))
        else -> CircularProgressIndicator()
    }
} //end AdminConversationRoute

/** A person's name if it has loaded, otherwise the first 6 characters of their uid */
internal fun displayName(uid: String, names: Map<String, String>): String = names[uid] ?: shortId(uid)

/** The first 6 characters of a uid, enough to tell people apart in a list */
internal fun shortId(id: String): String = id.take(6).ifBlank { "?" }

internal fun formatTime(date: Date): String =
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(date)
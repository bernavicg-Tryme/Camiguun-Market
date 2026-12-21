package ph.camiguin.market.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Chat
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.EmptyBox
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.LoadingBox

class ChatListViewModel : ViewModel() {
    var chats by mutableStateOf<List<Chat>>(emptyList())
        private set
    var otherNames by mutableStateOf<Map<String, String>>(emptyMap())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    private var started = false
    private val jobs = mutableListOf<Job>()
    private var uid = ""
    private var allChats: List<Chat> = emptyList()
    private var blockedIds: Set<String> = emptySet()

    // Hide chats with users this user blocked.
    private fun applyFilter() {
        chats = allChats.filter { chat ->
            val otherId = chat.participants.firstOrNull { it != uid }.orEmpty()
            otherId !in blockedIds
        }
    }

    fun start() {
        if (started) return
        started = true
        uid = Repos.auth.currentUser?.uid ?: run {
            loading = false
            return
        }
        jobs += viewModelScope.launch {
            try {
                Repos.blocks.blockedIdsFlow(uid).collect { ids ->
                    blockedIds = ids
                    applyFilter()
                }
            } catch (_: Exception) {
                // If the block list cannot load, show all chats.
            }
        }
        jobs += viewModelScope.launch {
            try {
                Repos.chats.chatsFlow(uid).collect { list ->
                    allChats = list
                    loading = false
                    applyFilter()
                    list.forEach { chat ->
                        val otherId = chat.participants.firstOrNull { it != uid }
                        if (otherId != null && otherNames[otherId] == null) {
                            val profile = runCatching { Repos.users.getProfile(otherId) }.getOrNull()
                            if (profile != null) {
                                otherNames = otherNames + (otherId to profile.name)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                error = "Wala ma-load ang mga mensahe. Susiha ang internet."
                loading = false
            }
        }
    }

    fun restart() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        started = false
        loading = true
        error = null
        start()
    }
}

@Composable
fun ChatListScreen(
    onChatClick: (String) -> Unit,
    vm: ChatListViewModel = viewModel()
) {
    val uid = Repos.auth.currentUser?.uid ?: ""
    LaunchedEffect(Unit) { vm.start() }
    ChatListContent(
        chats = vm.chats,
        otherNames = vm.otherNames,
        loading = vm.loading,
        error = vm.error,
        uid = uid,
        onChatClick = onChatClick,
        onRetry = vm::restart
    )
}

/** The chat list without the ViewModel, so the previews show the real screen layout. */
@Composable
fun ChatListContent(
    chats: List<Chat>,
    otherNames: Map<String, String>,
    loading: Boolean,
    error: String?,
    uid: String,
    onChatClick: (String) -> Unit,
    onRetry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Mensahe",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )
        when {
            loading -> LoadingBox("Nag-load ang mga mensahe...")
            error != null -> ErrorBox(error, onRetry)
            chats.isEmpty() -> EmptyBox(
                title = "Wala pa'y mensahe.",
                hint = "Sugdi ang istorya gikan sa usa ka baligya.",
                icon = Icons.Default.Email
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(chats, key = { it.id }) { chat ->
                    val otherId = chat.participants.firstOrNull { it != uid }.orEmpty()
                    Card(
                        onClick = { onChatClick(chat.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = otherNames[otherId] ?: "User",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = chat.listingTitle,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = if (chat.lastMessage.isBlank()) "Wala pa'y mensahe." else chat.lastMessage,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

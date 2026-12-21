package ph.camiguin.market.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Chat
import ph.camiguin.market.data.Message
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.EmptyBox
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.LoadingBox
import ph.camiguin.market.ui.components.ReportDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatRoomViewModel : ViewModel() {
    var chat by mutableStateOf<Chat?>(null)
    var messages by mutableStateOf<List<Message>>(emptyList())
    var otherName by mutableStateOf("")
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var sendError by mutableStateOf<String?>(null)
    var otherId by mutableStateOf("")
    var blockedOther by mutableStateOf(false)
    var blocking by mutableStateOf(false)
    var blockError by mutableStateOf<String?>(null)
    var reportMessage by mutableStateOf<String?>(null)

    private var startedFor: String? = null
    private var watchingBlocksFor: String? = null
    private var myUid: String = ""
    private val jobs = mutableListOf<Job>()

    private fun watchBlock(otherUserId: String) {
        if (otherUserId.isEmpty() || watchingBlocksFor == otherUserId) return
        watchingBlocksFor = otherUserId
        val uid = myUid
        jobs += viewModelScope.launch {
            try {
                Repos.blocks.blockedIdsFlow(uid).collect { blockedOther = otherUserId in it }
            } catch (_: Exception) {
                // If the block list cannot load, keep the default (not blocked).
            }
        }
    }

    fun setBlock(block: Boolean) {
        val other = otherId
        if (other.isEmpty() || myUid.isEmpty()) return
        blocking = true
        blockError = null
        viewModelScope.launch {
            try {
                if (block) Repos.blocks.block(myUid, other) else Repos.blocks.unblock(myUid, other)
            } catch (e: Exception) {
                blockError = "Wala na-save ang block. Susiha ang internet."
            } finally {
                blocking = false
            }
        }
    }

    fun report(reason: String) {
        val other = otherId
        if (other.isEmpty()) return
        reportMessage = null
        viewModelScope.launch {
            try {
                Repos.reports.send("user", other, other, reason)
                reportMessage = "Nadawat ang report. Salamat."
            } catch (e: Exception) {
                reportMessage = "Wala naipadala ang report. Susiha ang internet."
            }
        }
    }

    fun start(chatId: String, uid: String) {
        if (startedFor == chatId) return
        startedFor = chatId
        myUid = uid
        watchingBlocksFor = null
        jobs.forEach { it.cancel() }
        jobs.clear()
        loading = true
        error = null

        jobs += viewModelScope.launch {
            try {
                val c = Repos.chats.getChat(chatId)
                chat = c
                if (c != null) {
                    val other = c.participants.firstOrNull { it != uid }.orEmpty()
                    otherId = other
                    otherName = Repos.users.getProfile(other)?.name ?: "User"
                    watchBlock(other)
                }
                loading = false
            } catch (e: Exception) {
                error = "Wala ma-load ang mensahe. Susiha ang internet."
                loading = false
            }
        }

        jobs += viewModelScope.launch {
            try {
                Repos.chats.messagesFlow(chatId).collect { list ->
                    messages = list
                    loading = false
                }
            } catch (e: Exception) {
                if (error == null) error = "Wala ma-load ang mensahe. Susiha ang internet."
                loading = false
            }
        }
    }

    fun retry(chatId: String, uid: String) {
        startedFor = null
        start(chatId, uid)
    }

    fun send(chatId: String, uid: String, text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        sendError = null
        viewModelScope.launch {
            try {
                Repos.chats.sendMessage(chatId, uid, t)
            } catch (e: Exception) {
                sendError = "Wala naipadala ang mensahe. Susiha ang internet o basin gi-block ka."
            }
        }
    }
}

@Composable
fun ChatRoomScreen(
    chatId: String,
    onBack: () -> Unit,
    vm: ChatRoomViewModel = viewModel()
) {
    val uid = Repos.auth.currentUser?.uid ?: ""
    LaunchedEffect(chatId) { vm.start(chatId, uid) }
    var text by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(vm.messages.size) {
        if (vm.messages.isNotEmpty()) {
            listState.animateScrollToItem(vm.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Balik")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (vm.otherName.isBlank()) "Mensahe" else vm.otherName,
                    style = MaterialTheme.typography.titleMedium
                )
                vm.chat?.listingTitle?.let {
                    if (it.isNotBlank()) {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Uban pang opsiyon")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("I-report ang User") },
                    onClick = {
                        menuOpen = false
                        showReportDialog = true
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (vm.blockedOther) "I-unblock ang User" else "I-block ang User") },
                    onClick = {
                        menuOpen = false
                        showBlockDialog = true
                    }
                )
            }
        }
        HorizontalDivider()

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                vm.loading -> LoadingBox("Nag-load ang mensahe...")
                vm.error != null -> ErrorBox(vm.error ?: "") { vm.retry(chatId, uid) }
                vm.messages.isEmpty() -> EmptyBox(
                    title = "Wala pa'y mensahe karon.",
                    hint = "Isulat ang una nga mensahe sa ubos.",
                    icon = Icons.Default.Email
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(vm.messages, key = { it.id }) { msg ->
                        MessageBubble(message = msg, mine = msg.senderId == uid)
                    }
                }
            }
        }

        if (vm.blockedOther) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Text(
                    text = "Gi-block nimo si ${vm.otherName.ifBlank { "User" }}.",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Dili ka makadala og mensahe kaniya.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showBlockDialog = true },
                    enabled = !vm.blocking,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("I-unblock ang User")
                }
            }
        } else {
            vm.sendError?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Mensahe...") },
                    maxLines = 4,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (text.isNotBlank()) {
                            vm.send(chatId, uid, text)
                            text = ""
                        }
                    }
                ) {
                    Text("Ipadala")
                }
            }
        }
        vm.blockError?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        vm.reportMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { if (!vm.blocking) showBlockDialog = false },
            title = { Text(if (vm.blockedOther) "I-unblock ang user?" else "I-block ang user?") },
            text = {
                Text(
                    if (vm.blockedOther) "Makadala na usab ka og mensahe niya."
                    else "Dili ka na makadala og mensahe niya ug dili na makita ang iyang mga baligya."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockDialog = false
                        vm.setBlock(!vm.blockedOther)
                    },
                    enabled = !vm.blocking
                ) {
                    Text(if (vm.blockedOther) "I-unblock" else "I-block")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) {
                    Text("Dili")
                }
            }
        )
    }

    if (showReportDialog) {
        ReportDialog(
            title = "Ngano i-report ang user?",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                showReportDialog = false
                vm.report(reason)
            }
        )
    }
}

@Composable
private fun MessageBubble(message: Message, mine: Boolean) {
    val time = remember(message.createdAt) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.createdAt))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
            contentColor = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(message.text)
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

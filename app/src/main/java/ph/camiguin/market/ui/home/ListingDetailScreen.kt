package ph.camiguin.market.ui.home

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Listing
import ph.camiguin.market.data.Repos
import ph.camiguin.market.data.formatPeso
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.LoadingBox
import ph.camiguin.market.ui.components.ReportDialog

class ListingDetailViewModel : ViewModel() {
    var listing by mutableStateOf<Listing?>(null)
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var openingChat by mutableStateOf(false)
    var chatError by mutableStateOf<String?>(null)
    var deleting by mutableStateOf(false)
    var deleteError by mutableStateOf<String?>(null)
    var blockedSeller by mutableStateOf(false)
    var reporting by mutableStateOf(false)
    var reportMessage by mutableStateOf<String?>(null)

    private var loadedId: String? = null
    private var lastId: String? = null
    private var watchingSeller: String? = null

    private fun watchBlock(sellerId: String) {
        if (watchingSeller == sellerId) return
        watchingSeller = sellerId
        val uid = Repos.auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                Repos.blocks.blockedIdsFlow(uid).collect { blockedSeller = sellerId in it }
            } catch (_: Exception) {
                // If the block list cannot load, keep the default (not blocked).
            }
        }
    }

    fun report(reason: String) {
        val l = listing ?: return
        reporting = true
        reportMessage = null
        viewModelScope.launch {
            try {
                Repos.reports.send("listing", l.id, l.sellerId, reason)
                reportMessage = "Nadawat ang report. Salamat."
            } catch (e: Exception) {
                reportMessage = "Wala naipadala ang report. Susiha ang internet."
            } finally {
                reporting = false
            }
        }
    }

    fun load(id: String) {
        lastId = id
        if (loadedId == id) return
        loadedId = id
        loading = true
        error = null
        viewModelScope.launch {
            try {
                val l = Repos.listings.getListing(id)
                listing = l
                if (l == null) {
                    error = "Wala makita ang baligya."
                } else {
                    watchBlock(l.sellerId)
                }
            } catch (e: Exception) {
                error = "Wala ma-load ang baligya. Susiha ang internet."
            } finally {
                loading = false
            }
        }
    }

    fun retry() {
        loadedId = null
        lastId?.let { load(it) }
    }

    fun messageSeller(onOpened: (String) -> Unit) {
        val l = listing ?: return
        val uid = Repos.auth.currentUser?.uid ?: return
        openingChat = true
        chatError = null
        viewModelScope.launch {
            try {
                val chatId = Repos.chats.ensureChat(l, uid)
                onOpened(chatId)
            } catch (e: Exception) {
                chatError = "Wala maabli ang mensahe. Susiha ang internet."
            } finally {
                openingChat = false
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val l = listing ?: return
        val uid = Repos.auth.currentUser?.uid ?: return
        deleting = true
        deleteError = null
        viewModelScope.launch {
            try {
                Repos.listings.deleteListing(l.id, uid)
                onDeleted()
            } catch (e: Exception) {
                deleteError = "Wala na-delete ang baligya. Susiha ang internet ug sulayi usab."
            } finally {
                deleting = false
            }
        }
    }
}

@Composable
fun ListingDetailScreen(
    listingId: String,
    onBack: () -> Unit,
    onSellerClick: (String) -> Unit,
    onChatOpened: (String) -> Unit,
    onEdit: (String) -> Unit = {},
    vm: ListingDetailViewModel = viewModel()
) {
    LaunchedEffect(listingId) { vm.load(listingId) }
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Balik")
            }
            Text(
                text = "Detalye sa Baligya",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Tan-awa kini nga baligya sa Camiguin Market: camiguinmarket://product/$listingId"
                        )
                    }
                    context.startActivity(Intent.createChooser(share, "I-share ang baligya"))
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = "I-share")
            }
        }

        when {
            vm.loading -> LoadingBox("Nag-load ang baligya...")
            vm.error != null -> ErrorBox(vm.error ?: "", vm::retry)
            vm.listing == null -> ErrorBox("Wala makita ang baligya.") { vm.retry() }
            else -> {
                val listing = vm.listing!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    if (listing.imageUrl != null) {
                        AsyncImage(
                            model = listing.imageUrl,
                            contentDescription = listing.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(16.dp))
                    }

                    Text(listing.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatPeso(listing.price),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("${listing.category} · ${listing.municipality}")
                    Spacer(Modifier.height(12.dp))
                    Text(listing.description, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSellerClick(listing.sellerId) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Seller", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    if (listing.sellerName.isBlank()) "Seller" else listing.sellerName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text("Tan-awa ang seller profile", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    val myUid = Repos.auth.currentUser?.uid
                    if (myUid != listing.sellerId) {
                        if (vm.blockedSeller) {
                            Text(
                                "Gi-block nimo ang seller. Dili ka makadala og mensahe.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Button(
                                onClick = { vm.messageSeller(onChatOpened) },
                                enabled = !vm.openingChat,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                if (vm.openingChat) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Mensahe ang Seller")
                                }
                            }
                            vm.chatError?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(it, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        var showReportDialog by remember { mutableStateOf(false) }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { showReportDialog = true },
                            enabled = !vm.reporting,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("I-report ang Baligya", color = MaterialTheme.colorScheme.error)
                        }
                        vm.reportMessage?.let {
                            Spacer(Modifier.height(4.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                        if (showReportDialog) {
                            ReportDialog(
                                title = "Ngano i-report ang baligya?",
                                onDismiss = { showReportDialog = false },
                                onSubmit = { reason ->
                                    showReportDialog = false
                                    vm.report(reason)
                                }
                            )
                        }
                    } else {
                        var showDeleteDialog by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = { onEdit(listing.id) },
                            enabled = !vm.deleting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("I-edit ang Baligya")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            enabled = !vm.deleting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            if (vm.deleting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Delete ang Baligya", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        vm.deleteError?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, color = MaterialTheme.colorScheme.error)
                        }

                        if (showDeleteDialog) {
                            AlertDialog(
                                onDismissRequest = { showDeleteDialog = false },
                                title = { Text("Sigurado ka?") },
                                text = {
                                    Text("Mautang ang baligya ug ang picture. Dili na kini mabalik.")
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showDeleteDialog = false
                                            vm.delete(onBack)
                                        }
                                    ) {
                                        Text("Delete ang Baligya", color = MaterialTheme.colorScheme.error)
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showDeleteDialog = false }) {
                                        Text("Dili")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

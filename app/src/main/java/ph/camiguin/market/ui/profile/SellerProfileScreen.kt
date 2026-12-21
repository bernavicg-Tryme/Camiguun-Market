package ph.camiguin.market.ui.profile

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Listing
import ph.camiguin.market.data.NotificationSettings
import ph.camiguin.market.data.Repos
import ph.camiguin.market.data.UserProfile
import ph.camiguin.market.ui.components.EmptyBox
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.ListingCard
import ph.camiguin.market.ui.components.LoadingBox
import ph.camiguin.market.ui.components.ReportDialog

class SellerProfileViewModel : ViewModel() {
    var profile by mutableStateOf<UserProfile?>(null)
    var listings by mutableStateOf<List<Listing>>(emptyList())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    var deleting by mutableStateOf(false)
    var deleteError by mutableStateOf<String?>(null)
    var blocked by mutableStateOf(false)
    var blocking by mutableStateOf(false)
    var blockError by mutableStateOf<String?>(null)
    var reportMessage by mutableStateOf<String?>(null)

    private var loadedId: String? = null
    private var loadingId: String? = null
    private var watching: String? = null

    private fun watchBlock(sellerId: String) {
        if (watching == sellerId) return
        watching = sellerId
        val uid = Repos.auth.currentUser?.uid ?: return
        viewModelScope.launch {
            try {
                Repos.blocks.blockedIdsFlow(uid).collect { blocked = sellerId in it }
            } catch (_: Exception) {
                // If the block list cannot load, keep the default (not blocked).
            }
        }
    }

    fun setBlock(sellerId: String, block: Boolean) {
        val uid = Repos.auth.currentUser?.uid ?: return
        blocking = true
        blockError = null
        viewModelScope.launch {
            try {
                if (block) Repos.blocks.block(uid, sellerId) else Repos.blocks.unblock(uid, sellerId)
            } catch (e: Exception) {
                blockError = "Wala na-save ang block. Susiha ang internet."
            } finally {
                blocking = false
            }
        }
    }

    fun report(sellerId: String, reason: String) {
        reportMessage = null
        viewModelScope.launch {
            try {
                Repos.reports.send("user", sellerId, sellerId, reason)
                reportMessage = "Nadawat ang report. Salamat."
            } catch (e: Exception) {
                reportMessage = "Wala naipadala ang report. Susiha ang internet."
            }
        }
    }

    // Always reload when the screen opens, so a new profile picture and name show right away.
    fun load(sellerId: String) {
        if (loadingId == sellerId) return
        loadingId = sellerId
        watchBlock(sellerId)
        val isRefresh = loadedId == sellerId && profile != null
        loadedId = sellerId
        if (!isRefresh) loading = true
        error = null
        viewModelScope.launch {
            try {
                val p = Repos.users.getProfile(sellerId)
                profile = p
                if (p == null) {
                    error = "Wala makita ang seller."
                } else {
                    listings = Repos.listings.getSellerListings(sellerId)
                }
            } catch (e: Exception) {
                error = "Wala ma-load ang profile. Susiha ang internet."
            } finally {
                loading = false
                loadingId = null
            }
        }
    }

    fun retry(sellerId: String) {
        loadedId = null
        load(sellerId)
    }

    fun deleteAccount() {
        val uid = Repos.auth.currentUser?.uid ?: return
        deleting = true
        deleteError = null
        viewModelScope.launch {
            try {
                Repos.account.deleteAccount(uid)
            } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                deleteError = "Palihog logout ug sulod usab, unya sulayi ang pag-delete sa account."
            } catch (e: Exception) {
                deleteError = "Wala na-delete ang account. Susiha ang internet ug sulayi usab."
            } finally {
                deleting = false
            }
        }
    }

    fun logout() {
        Repos.auth.logout()
    }
}

@Composable
fun SellerProfileScreen(
    sellerId: String,
    onListingClick: (String) -> Unit,
    onEditProfile: () -> Unit,
    onBack: (() -> Unit)? = null,
    vm: SellerProfileViewModel = viewModel()
) {
    LaunchedEffect(sellerId) { vm.load(sellerId) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isMe = Repos.auth.currentUser?.uid == sellerId
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    // Chat notification switch (own profile only).
    var notificationsOn by remember { mutableStateOf(NotificationSettings.isEnabled(context)) }
    var systemAllows by remember { mutableStateOf(NotificationSettings.systemAllows(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        systemAllows = NotificationSettings.systemAllows(context)
        if (NotificationSettings.isEnabled(context)) Repos.push.syncToken()
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsOn = NotificationSettings.isEnabled(context)
                systemAllows = NotificationSettings.systemAllows(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (onBack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Balik")
                }
                Text("Seller Profile", style = MaterialTheme.typography.titleMedium)
            }
        }

        when {
            vm.loading -> LoadingBox("Nag-load ang profile...")
            vm.error != null -> ErrorBox(vm.error ?: "") { vm.retry(sellerId) }
            vm.profile == null -> ErrorBox("Wala makita ang seller.") { vm.retry(sellerId) }
            else -> {
                val profile = vm.profile!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (profile.photoUrl != null) {
                                AsyncImage(
                                    model = profile.photoUrl,
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(96.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (profile.name.isBlank()) "User" else profile.name,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(text = profile.municipality, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            val phone = profile.phone
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = phone,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable {
                                        clipboard.setText(AnnotatedString(phone))
                                        Toast.makeText(context, "Nakopya ang numero.", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                            if (!isMe) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = { showBlockDialog = true },
                                    enabled = !vm.blocking,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (vm.blocked) "I-unblock ang User" else "I-block ang User")
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showReportDialog = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "I-report ang User",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                vm.blockError?.let {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = it,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                vm.reportMessage?.let {
                                    Spacer(Modifier.height(4.dp))
                                    Text(text = it, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (isMe) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(
                                    onClick = onEditProfile,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("I-edit ang Profile")
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { vm.logout() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Logout")
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showDeleteDialog = true },
                                    enabled = !vm.deleting,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Delete Account", color = MaterialTheme.colorScheme.error)
                                }
                                vm.deleteError?.let {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = it,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    "Mga Notipikasyon sa Mensahe",
                                                    style = MaterialTheme.typography.titleMedium
                                                )
                                                Text(
                                                    "Pahibaloon ka kung naa'y bag-ong mensahe.",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                            Switch(
                                                checked = notificationsOn,
                                                onCheckedChange = { checked ->
                                                    notificationsOn = checked
                                                    NotificationSettings.setEnabled(context, checked)
                                                    if (checked && Build.VERSION.SDK_INT >= 33 &&
                                                        ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.POST_NOTIFICATIONS
                                                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                                    ) {
                                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                    systemAllows = NotificationSettings.systemAllows(context)
                                                }
                                            )
                                        }
                                        if (notificationsOn && !systemAllows) {
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                "Naka-off ang notification niini nga phone.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            OutlinedButton(
                                                onClick = { NotificationSettings.openSystemSettings(context) },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Ablihi ang Notification Settings")
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Mga Baligya (${vm.listings.size})",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    if (vm.listings.isEmpty()) {
                        item {
                            EmptyBox(
                                title = if (isMe) "Wala ka pa'y baligya." else "Wala pa'y baligya kini nga seller.",
                                hint = if (isMe) "Mag-post gikan sa Mga Baligya tab." else null,
                                icon = Icons.Default.ShoppingCart
                            )
                        }
                    } else {
                        items(vm.listings, key = { it.id }) { listing ->
                            ListingCard(listing = listing) { onListingClick(listing.id) }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!vm.deleting) showDeleteDialog = false },
            title = { Text("Sigurado ka?") },
            text = {
                Text("Mautang ang imong profile, mga baligya, ug mga mensahe. Dili na kini mabalik.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        vm.deleteAccount()
                    },
                    enabled = !vm.deleting
                ) {
                    Text("Delete Account", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !vm.deleting
                ) {
                    Text("Dili")
                }
            }
        )
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { if (!vm.blocking) showBlockDialog = false },
            title = { Text(if (vm.blocked) "I-unblock ang user?" else "I-block ang user?") },
            text = {
                Text(
                    if (vm.blocked) "Mobalik ang iyang mga baligya ug makadala na usab ka og mensahe niya."
                    else "Dili na makita ang iyang mga baligya ug dili ka na makadala og mensahe niya."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockDialog = false
                        vm.setBlock(sellerId, !vm.blocked)
                    },
                    enabled = !vm.blocking
                ) {
                    Text(if (vm.blocked) "I-unblock" else "I-block")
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
                vm.report(sellerId, reason)
            }
        )
    }
}

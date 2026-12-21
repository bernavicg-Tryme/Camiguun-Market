package ph.camiguin.market.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Listing
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.EmptyBox
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.ListingCard
import ph.camiguin.market.ui.components.LoadingBox

class HomeViewModel : ViewModel() {
    var listings by mutableStateOf<List<Listing>>(emptyList())
        private set
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    private var allListings: List<Listing> = emptyList()
    private var blockedIds: Set<String> = emptySet()

    init {
        val uid = Repos.auth.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                try {
                    Repos.blocks.blockedIdsFlow(uid).collect { ids ->
                        blockedIds = ids
                        applyFilter()
                    }
                } catch (_: Exception) {
                    // If the block list cannot load, show all listings.
                }
            }
        }
        refresh()
    }

    // Hide listings from sellers this user blocked.
    private fun applyFilter() {
        listings = allListings.filter { it.sellerId !in blockedIds }
    }

    fun refresh() {
        loading = true
        error = null
        viewModelScope.launch {
            try {
                allListings = Repos.listings.getListings()
                applyFilter()
            } catch (e: Exception) {
                error = "Wala ma-load ang mga baligya. Susiha ang internet."
            } finally {
                loading = false
            }
        }
    }
}

@Composable
fun HomeScreen(
    onListingClick: (String) -> Unit,
    onCreate: () -> Unit,
    vm: HomeViewModel = viewModel()
) {
    HomeContent(
        listings = vm.listings,
        loading = vm.loading,
        error = vm.error,
        onRefresh = vm::refresh,
        onListingClick = onListingClick,
        onCreate = onCreate
    )
}

/** The home screen without the ViewModel, so the previews show the real screen layout. */
@Composable
fun HomeContent(
    listings: List<Listing>,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onListingClick: (String) -> Unit,
    onCreate: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mga Baligya",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = "I-refresh")
            }
            Button(onClick = onCreate) { Text("Mag-post") }
        }

        when {
            loading -> LoadingBox("Nag-load ang mga baligya...")
            error != null -> ErrorBox(error, onRefresh)
            listings.isEmpty() -> EmptyBox(
                title = "Wala pa'y baligya karon.",
                hint = "Mag-post ka og una nga baligya.",
                actionLabel = "Mag-post",
                onAction = onCreate
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(listings, key = { it.id }) { listing ->
                    ListingCard(listing = listing) { onListingClick(listing.id) }
                }
            }
        }
    }
}

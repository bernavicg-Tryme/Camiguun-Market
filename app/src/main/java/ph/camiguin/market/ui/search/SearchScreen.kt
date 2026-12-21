package ph.camiguin.market.ui.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ph.camiguin.market.data.CATEGORIES
import ph.camiguin.market.data.Listing
import ph.camiguin.market.data.MUNICIPALITIES
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.EmptyBox
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.ListingCard
import ph.camiguin.market.ui.components.LoadingBox

class SearchViewModel : ViewModel() {
    var all by mutableStateOf<List<Listing>>(emptyList())
    var query by mutableStateOf("")
    var category by mutableStateOf("")
    var municipality by mutableStateOf("")
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var blockedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    init {
        val uid = Repos.auth.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                try {
                    Repos.blocks.blockedIdsFlow(uid).collect { blockedIds = it }
                } catch (_: Exception) {
                    // If the block list cannot load, show all listings.
                }
            }
        }
        refresh()
    }

    fun refresh() {
        loading = true
        error = null
        viewModelScope.launch {
            try {
                all = Repos.listings.getListings()
            } catch (e: Exception) {
                error = "Wala ma-load ang mga baligya. Susiha ang internet."
            } finally {
                loading = false
            }
        }
    }

    fun clearFilters() {
        query = ""
        category = ""
        municipality = ""
    }

    val results: List<Listing>
        get() {
            val q = query.trim().lowercase()
            return all.filter { l ->
                l.sellerId !in blockedIds &&
                    (q.isEmpty() || l.title.lowercase().contains(q) || l.description.lowercase().contains(q)) &&
                    (category.isEmpty() || l.category == category) &&
                    (municipality.isEmpty() || l.municipality == municipality)
            }
        }
}

@Composable
fun SearchScreen(
    onListingClick: (String) -> Unit,
    vm: SearchViewModel = viewModel()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(
                "Pangitaa",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.refresh() }) {
                Icon(Icons.Default.Refresh, contentDescription = "I-refresh")
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = vm.query,
            onValueChange = { vm.query = it },
            label = { Text("Pangitaa ang produkto") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CATEGORIES.forEach { c ->
                FilterChip(
                    selected = vm.category == c,
                    onClick = { vm.category = if (vm.category == c) "" else c },
                    label = { Text(c) }
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MUNICIPALITIES.forEach { m ->
                FilterChip(
                    selected = vm.municipality == m,
                    onClick = { vm.municipality = if (vm.municipality == m) "" else m },
                    label = { Text(m) }
                )
            }
        }
        if (vm.query.isNotBlank() || vm.category.isNotEmpty() || vm.municipality.isNotEmpty()) {
            OutlinedButton(onClick = { vm.clearFilters() }) {
                Text("Limpyohan ang filter")
            }
        }
        Spacer(Modifier.height(8.dp))

        when {
            vm.loading -> LoadingBox("Nag-load ang mga baligya...")
            vm.error != null -> ErrorBox(vm.error ?: "", vm::refresh)
            vm.results.isEmpty() -> {
                val hasFilter = vm.query.isNotBlank() || vm.category.isNotEmpty() || vm.municipality.isNotEmpty()
                if (hasFilter) {
                    EmptyBox(
                        title = "Wala'y nakit-an nga baligya.",
                        hint = "Usba ang gipangita o limpyohan ang filter.",
                        actionLabel = "Limpyohan ang filter",
                        onAction = { vm.clearFilters() }
                    )
                } else {
                    EmptyBox(
                        title = "Wala pa'y baligya karon.",
                        hint = "I-refresh unya kung naa nay bag-ong baligya."
                    )
                }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(vm.results, key = { it.id }) { listing ->
                    ListingCard(listing = listing) { onListingClick(listing.id) }
                }
            }
        }
    }
}

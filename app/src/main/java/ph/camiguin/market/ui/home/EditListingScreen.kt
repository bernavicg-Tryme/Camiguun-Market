package ph.camiguin.market.ui.home

import android.app.Application
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.ErrorBox
import ph.camiguin.market.ui.components.LoadingBox

class EditListingViewModel(app: Application) : AndroidViewModel(app) {
    var title by mutableStateOf("")
    var description by mutableStateOf("")
    var price by mutableStateOf("")
    var category by mutableStateOf("")
    var municipality by mutableStateOf("")
    var photoUri by mutableStateOf<Uri?>(null)
    var existingImageUrl by mutableStateOf<String?>(null)
    var loading by mutableStateOf(true)
    var saving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var canEdit by mutableStateOf(false)

    private var listingId = ""
    private var sellerId = ""
    private var loadedFor: String? = null

    fun load(id: String) {
        if (loadedFor == id) return
        loadedFor = id
        listingId = id
        loading = true
        error = null
        canEdit = false
        viewModelScope.launch {
            try {
                val uid = Repos.auth.currentUser?.uid
                val l = Repos.listings.getListing(id)
                when {
                    l == null -> error = "Wala makita ang baligya."
                    uid == null || l.sellerId != uid -> error = "Dili nimo mabag-o kini nga baligya."
                    else -> {
                        sellerId = l.sellerId
                        title = l.title
                        description = l.description
                        price = if (l.price % 1.0 == 0.0) l.price.toLong().toString() else l.price.toString()
                        category = l.category
                        municipality = l.municipality
                        existingImageUrl = l.imageUrl
                        canEdit = true
                    }
                }
            } catch (e: Exception) {
                error = "Wala ma-load ang baligya. Susiha ang internet."
            } finally {
                loading = false
            }
        }
    }

    fun retry() {
        loadedFor = null
        if (listingId.isNotEmpty()) load(listingId)
    }

    fun save(onSaved: () -> Unit) {
        val priceValue = price.trim().toDoubleOrNull()
        if (title.isBlank() || description.isBlank() || price.isBlank() ||
            category.isEmpty() || municipality.isEmpty()
        ) {
            error = "Palihog butangi kini nga field."
            return
        }
        if (priceValue == null || priceValue <= 0.0) {
            error = "Palihog butangi ang husto nga presyo."
            return
        }
        saving = true
        error = null
        viewModelScope.launch {
            try {
                Repos.listings.updateListing(
                    listingId = listingId,
                    sellerId = sellerId,
                    title = title,
                    description = description,
                    price = priceValue,
                    category = category,
                    municipality = municipality,
                    photoUri = photoUri,
                    context = getApplication()
                )
                onSaved()
            } catch (e: Exception) {
                error = "Wala na-save ang kausaban. Susiha ang internet ug sulayi usab."
            } finally {
                saving = false
            }
        }
    }
}

@Composable
fun EditListingScreen(
    listingId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    vm: EditListingViewModel = viewModel()
) {
    LaunchedEffect(listingId) { vm.load(listingId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Balik")
            }
            Text("I-edit ang Baligya", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(12.dp))
        when {
            vm.loading -> LoadingBox("Nag-load ang baligya...")
            !vm.canEdit -> ErrorBox(vm.error ?: "Wala makita ang baligya.") { vm.retry() }
            else -> ListingForm(
                title = vm.title,
                onTitleChange = { vm.title = it },
                description = vm.description,
                onDescriptionChange = { vm.description = it },
                price = vm.price,
                onPriceChange = { vm.price = it },
                category = vm.category,
                onCategoryChange = { vm.category = it },
                municipality = vm.municipality,
                onMunicipalityChange = { vm.municipality = it },
                photoModel = vm.photoUri ?: vm.existingImageUrl,
                onPhotoPicked = { vm.photoUri = it },
                saving = vm.saving,
                error = vm.error,
                submitLabel = "I-save ang Kausaban",
                savingLabel = "Nag-upload...",
                onSubmit = { vm.save(onSaved) }
            )
        }
    }
}

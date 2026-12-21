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

class CreateListingViewModel(app: Application) : AndroidViewModel(app) {
    var title by mutableStateOf("")
    var description by mutableStateOf("")
    var price by mutableStateOf("")
    var category by mutableStateOf("")
    var municipality by mutableStateOf("")
    var photoUri by mutableStateOf<Uri?>(null)
    var saving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private var sellerName = ""

    init {
        viewModelScope.launch {
            try {
                val uid = Repos.auth.currentUser?.uid
                if (uid != null) {
                    val p = Repos.users.getProfile(uid)
                    if (p != null) {
                        sellerName = p.name
                        if (municipality.isEmpty()) municipality = p.municipality
                    }
                }
            } catch (_: Exception) {
                // The form still works. The seller name stays empty.
            }
        }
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
        val uid = Repos.auth.currentUser?.uid ?: return
        saving = true
        error = null
        viewModelScope.launch {
            try {
                Repos.listings.createListing(
                    sellerId = uid,
                    sellerName = sellerName,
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
                error = "Wala na-post ang baligya. Susiha ang internet ug sulayi usab."
            } finally {
                saving = false
            }
        }
    }
}

@Composable
fun CreateListingScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    vm: CreateListingViewModel = viewModel()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Balik")
            }
            Text("Mag-post og Baligya", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(12.dp))
        ListingForm(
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
            photoModel = vm.photoUri,
            onPhotoPicked = { vm.photoUri = it },
            saving = vm.saving,
            error = vm.error,
            submitLabel = "I-post ang Baligya",
            savingLabel = "Nag-upload...",
            onSubmit = { vm.save(onSaved) }
        )
    }
}

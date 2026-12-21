package ph.camiguin.market.ui.profile

import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import ph.camiguin.market.data.MUNICIPALITIES
import ph.camiguin.market.data.Repos
import ph.camiguin.market.data.UserProfile
import ph.camiguin.market.ui.components.DropdownField
import ph.camiguin.market.ui.components.LoadingBox
import ph.camiguin.market.ui.components.LoadingButton

class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var municipality by mutableStateOf("")
    var photoUri by mutableStateOf<Uri?>(null)
    var existingPhotoUrl by mutableStateOf<String?>(null)
    var loading by mutableStateOf(true)
    var saving by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private var loaded = false
    private var createdAt = System.currentTimeMillis()

    fun load() {
        if (loaded) return
        loading = true
        error = null
        viewModelScope.launch {
            try {
                val uid = Repos.auth.currentUser?.uid
                if (uid != null) {
                    val p = Repos.users.getProfile(uid)
                    if (p != null) {
                        name = p.name
                        phone = p.phone
                        municipality = p.municipality
                        existingPhotoUrl = p.photoUrl
                        createdAt = p.createdAt
                    }
                }
                loaded = true
            } catch (e: Exception) {
                error = "Wala ma-load ang profile. Susiha ang internet."
            } finally {
                loading = false
            }
        }
    }

    fun save(onSaved: () -> Unit) {
        if (name.isBlank() || phone.isBlank() || municipality.isBlank()) {
            error = "Palihog butangi kini nga field."
            return
        }
        val uid = Repos.auth.currentUser?.uid ?: return
        saving = true
        error = null
        viewModelScope.launch {
            try {
                val profile = UserProfile(
                    name = name.trim(),
                    phone = phone.trim(),
                    municipality = municipality,
                    photoUrl = existingPhotoUrl,
                    createdAt = if (createdAt == 0L) System.currentTimeMillis() else createdAt
                )
                Repos.users.saveProfile(uid, profile, photoUri, getApplication())
                onSaved()
            } catch (e: Exception) {
                error = "Wala na-save. Susiha ang internet ug sulayi usab."
            } finally {
                saving = false
            }
        }
    }
}

@Composable
fun ProfileSetupScreen() {
    val vm: ProfileViewModel = viewModel()
    LaunchedEffect(Unit) { vm.load() }
    ProfileContent(vm = vm, onSaved = {}, onBack = null)
}

@Composable
fun ProfileEditScreen(onBack: () -> Unit) {
    val vm: ProfileViewModel = viewModel()
    LaunchedEffect(Unit) { vm.load() }
    ProfileContent(vm = vm, onSaved = onBack, onBack = onBack)
}

@Composable
private fun ProfileContent(
    vm: ProfileViewModel,
    onSaved: () -> Unit,
    onBack: (() -> Unit)?
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.photoUri = uri
    }

    if (vm.loading) {
        LoadingBox()
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Balik")
                }
            }
            Text(
                text = if (onBack == null) "Unsa imong impormasyon?" else "I-edit ang Profile",
                style = MaterialTheme.typography.titleLarge
            )
        }
        Spacer(Modifier.height(16.dp))

        val imageModel: Any? = vm.photoUri ?: vm.existingPhotoUrl
        if (imageModel != null) {
            AsyncImage(
                model = imageModel,
                contentDescription = "Profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedButton(
            onClick = {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
        ) {
            Text("Usba ang Picture (opsyonal)")
        }
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = vm.name,
            onValueChange = { vm.name = it },
            label = { Text("Ngaran") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = vm.phone,
            onValueChange = { vm.phone = it },
            label = { Text("Numero sa telepono") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        DropdownField(
            label = "Lungsod",
            options = MUNICIPALITIES,
            selected = vm.municipality,
            onSelect = { vm.municipality = it }
        )

        vm.error?.let {
            Spacer(Modifier.height(12.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(20.dp))
        LoadingButton(
            text = "I-save",
            loading = vm.saving,
            onClick = { vm.save(onSaved) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

package ph.camiguin.market.ui.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import ph.camiguin.market.data.CATEGORIES
import ph.camiguin.market.data.MUNICIPALITIES
import ph.camiguin.market.ui.components.DropdownField
import ph.camiguin.market.ui.components.LoadingButton

/** The listing form, shared by Mag-post (create) and I-edit (edit). */
@Composable
fun ListingForm(
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    municipality: String,
    onMunicipalityChange: (String) -> Unit,
    photoModel: Any?,
    onPhotoPicked: (Uri) -> Unit,
    saving: Boolean,
    error: String?,
    submitLabel: String,
    savingLabel: String,
    onSubmit: () -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPhotoPicked(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
    ) {
        if (photoModel != null) {
            AsyncImage(
                model = photoModel,
                contentDescription = "Product photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedButton(
            onClick = {
                picker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (photoModel == null) "Kuha og Picture (opsyonal)" else "Usba ang Picture")
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Titulo sa produkto") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = { Text("Deskripsiyon") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = price,
            onValueChange = onPriceChange,
            label = { Text("Presyo (₱)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        DropdownField(
            label = "Kategorya",
            options = CATEGORIES,
            selected = category,
            onSelect = onCategoryChange
        )
        Spacer(Modifier.height(12.dp))
        DropdownField(
            label = "Lungsod",
            options = MUNICIPALITIES,
            selected = municipality,
            onSelect = onMunicipalityChange
        )

        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(text = error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(20.dp))
        LoadingButton(
            text = submitLabel,
            loadingText = savingLabel,
            loading = saving,
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
    }
}

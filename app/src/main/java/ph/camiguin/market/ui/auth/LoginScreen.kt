package ph.camiguin.market.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.LoadingButton

class AuthViewModel : ViewModel() {
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun submit(register: Boolean) {
        val e = email.trim()
        val p = password
        if (e.isEmpty() || p.isEmpty()) {
            error = "Palihog butangi ang email ug password."
            return
        }
        if (!e.contains("@")) {
            error = "Palihog butangi ang husto nga email."
            return
        }
        if (p.length < 6) {
            error = "Ang password kinahanglan 6 o daghan pa ka letra."
            return
        }
        loading = true
        error = null
        viewModelScope.launch {
            try {
                if (register) Repos.auth.register(e, p) else Repos.auth.login(e, p)
            } catch (ex: Exception) {
                error = "Sayop ang email o password."
            } finally {
                loading = false
            }
        }
    }
}

@Composable
fun LoginScreen(viewModel: AuthViewModel = viewModel()) {
    var registerMode by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Camiguin Market",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (registerMode) "Maghimo og bag-ong account." else "Sulod sa imong account."
        )
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = viewModel.email,
            onValueChange = { viewModel.email = it },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = viewModel.password,
            onValueChange = { viewModel.password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth()
        )

        viewModel.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(16.dp))
        LoadingButton(
            text = if (registerMode) "Maghimo og Account" else "Sulod",
            loading = viewModel.loading,
            onClick = { viewModel.submit(registerMode) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = {
                registerMode = !registerMode
                viewModel.error = null
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (registerMode) "Naa na ka'y account? Sulod"
                else "Wala pa'y account? Maghimo og Account"
            )
        }
    }
}

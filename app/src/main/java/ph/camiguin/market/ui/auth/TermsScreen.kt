package ph.camiguin.market.ui.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ph.camiguin.market.data.Repos
import ph.camiguin.market.ui.components.LoadingButton

const val PRIVACY_POLICY_URL = "https://camiguin-market-privacy-1jvpm6.freebuff.site/privacy"

private val TERMS = listOf(
    "Dili mag-post og dautan, bakak, o malaw-ay nga sulod.",
    "Dili manglimbong o mangilad sa uban.",
    "Dili magbaligya og pinagbawal nga produkto, sama sa droga, armas, o ilegal nga butang.",
    "Igalang ang uban ug pakig-istorya nga maayo.",
    "Pwede ka mo-report o mo-block sa ubang user. Ang paglapas sa mga termino mahimong hinungdan sa pagtangtang sa imong baligya o account."
)

/** Terms of Use screen. The user must accept before using the app (Google Play UGC policy). */
@Composable
fun TermsScreen() {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = "Termino sa Paggamit",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Text("Sa dili pa gamiton ang Camiguin Market, palihog basaha ug sangyodi kini nga mga termino.")
        Spacer(Modifier.height(16.dp))

        TERMS.forEach { line ->
            Text("• $line")
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Ang paggamit sa app nagpasabot nga miuyon ka sa among Privacy Policy.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Basaha ang Privacy Policy")
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(20.dp))
        LoadingButton(
            text = "Sangyod ug Magpadayon",
            loadingText = "Nag-save...",
            loading = saving,
            onClick = {
                val uid = Repos.auth.currentUser?.uid ?: return@LoadingButton
                saving = true
                error = null
                scope.launch {
                    try {
                        Repos.users.acceptTerms(uid)
                    } catch (e: Exception) {
                        error = "Wala na-save. Susiha ang internet ug sulayi usab."
                    } finally {
                        saving = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = { Repos.auth.logout() },
            enabled = !saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Dili")
        }
    }
}

package ph.camiguin.market

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import ph.camiguin.market.ui.MainApp
import ph.camiguin.market.ui.MainViewModel
import ph.camiguin.market.ui.RootState
import ph.camiguin.market.ui.auth.LoginScreen
import ph.camiguin.market.ui.auth.TermsScreen
import ph.camiguin.market.push.MarketMessagingService
import ph.camiguin.market.ui.components.LoadingBox
import ph.camiguin.market.ui.profile.ProfileSetupScreen
import ph.camiguin.market.ui.theme.CamiguinMarketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MarketMessagingService.createChannel(this)
        setContent {
            CamiguinMarketTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
private fun AppRoot(vm: MainViewModel = viewModel()) {
    val state by vm.rootState.collectAsState()
    when (state) {
        RootState.Loading -> LoadingBox()
        RootState.SignedOut -> LoginScreen()
        RootState.NeedsProfile -> ProfileSetupScreen()
        RootState.NeedsTerms -> TermsScreen()
        RootState.SignedIn -> MainApp()
    }
}

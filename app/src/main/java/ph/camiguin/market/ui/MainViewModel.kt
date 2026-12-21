package ph.camiguin.market.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ph.camiguin.market.data.Repos

enum class RootState { Loading, SignedOut, NeedsProfile, NeedsTerms, SignedIn }

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel : ViewModel() {
    val rootState: StateFlow<RootState> = Repos.auth.authStateFlow()
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(RootState.SignedOut)
            } else {
                Repos.users.profileFlow(user.uid).map { profile ->
                    when {
                        profile == null -> RootState.NeedsProfile
                        profile.termsAcceptedAt <= 0L -> RootState.NeedsTerms
                        else -> RootState.SignedIn
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RootState.Loading)
}

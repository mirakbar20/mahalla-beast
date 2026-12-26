package uz.mahalla.beast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.analytics.AnalyticsTracker
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.network.AuthDeepLinkHandler
import uz.mahalla.beast.core.network.AuthDeepLinkType
import uz.mahalla.beast.domain.model.AuthSessionState
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.PushRepository
import uz.mahalla.beast.domain.usecase.GetCachedContextUseCase
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.ObserveAuthStateUseCase
import javax.inject.Inject

enum class AccountState { UNKNOWN, CHECKING, ONBOARDING, READY }

@HiltViewModel
class MainViewModel @Inject constructor(
    observeAuthState: ObserveAuthStateUseCase,
    private val getMyContext: GetMyContextUseCase,
    private val getCachedContext: GetCachedContextUseCase,
    private val preferences: PreferencesRepository,
    private val pushRepository: PushRepository,
    deepLinkHandler: AuthDeepLinkHandler,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = observeAuthState()
        .stateIn(viewModelScope, SharingStarted.Eagerly, AuthSessionState.Loading)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    val language: Flow<Language> = preferences.language.distinctUntilChanged()

    val graphicsMode: StateFlow<GraphicsMode> = preferences.graphicsMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, GraphicsMode.BALANCED)

    private val _accountState = MutableStateFlow(AccountState.UNKNOWN)
    val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    private val _inRecovery = MutableStateFlow(false)
    val inRecovery: StateFlow<Boolean> = _inRecovery.asStateFlow()

    init {
        viewModelScope.launch {
            deepLinkHandler.events.collect { type ->
                if (type == AuthDeepLinkType.RECOVERY) {
                    _inRecovery.value = true
                }
            }
        }
        viewModelScope.launch {
            combine(sessionState, _inRecovery) { session, recovery -> session to recovery }
                .distinctUntilChanged()
                .collect { (session, recovery) ->
                    when (session) {
                        is AuthSessionState.Authenticated -> {
                            analytics.setUserId(session.userId)
                            if (!recovery) {
                                refreshAccountState()
                                viewModelScope.launch {
                                    runCatching { pushRepository.syncCurrentToken() }
                                }
                            }
                        }

                        AuthSessionState.Unauthenticated -> {
                            analytics.reset()
                            _accountState.value = AccountState.UNKNOWN
                        }

                        AuthSessionState.Loading -> Unit
                    }
                }
        }
    }

    fun refreshAccountState() {
        viewModelScope.launch {
            // Known accounts go straight in, also without a connection; Home then brings fresh data.
            if (getCachedContext()?.isReady == true) {
                _accountState.value = AccountState.READY
                return@launch
            }
            _accountState.value = AccountState.CHECKING
            getMyContext().fold(
                onSuccess = { context ->
                    if (context.isReady) {
                        preferences.setOnboardingCompleted(true)
                        _accountState.value = AccountState.READY
                    } else {
                        _accountState.value = AccountState.ONBOARDING
                    }
                },
                onFailure = { error ->
                    val stored = preferences.onboardingCompleted.first()
                    val notConfigured = (error as? AppError)?.key == AppErrorKey.NOT_CONFIGURED
                    _accountState.value = if (notConfigured || stored) AccountState.READY else AccountState.ONBOARDING
                },
            )
        }
    }

    fun onOnboardingFinished() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
            _accountState.value = AccountState.READY
        }
    }

    fun onRecoveryCompleted() {
        _inRecovery.value = false
        refreshAccountState()
    }
}

private val MyContext.isReady: Boolean
    get() = onboarded && district != null

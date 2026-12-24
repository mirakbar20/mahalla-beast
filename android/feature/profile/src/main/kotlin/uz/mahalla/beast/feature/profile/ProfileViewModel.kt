package uz.mahalla.beast.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.common.LanguageManager
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetProfileStatsUseCase
import uz.mahalla.beast.domain.usecase.SignOutUseCase
import uz.mahalla.beast.domain.usecase.UpdateProfileUseCase
import uz.mahalla.beast.domain.usecase.UpdateSettingsUseCase
import javax.inject.Inject

data class ProfileUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val context: MyContext? = null,
    val stats: ProfileStats? = null,
    val language: Language = Language.RU,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val graphics: GraphicsMode = GraphicsMode.BALANCED,
    val error: AppError? = null,
    val settingsBusy: Boolean = false,
    val profileBusy: Boolean = false,
    val savedRes: Int? = null,
    val loggingOut: Boolean = false,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getMyContext: GetMyContextUseCase,
    private val getProfileStats: GetProfileStatsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val updateProfile: UpdateProfileUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val preferences: PreferencesRepository,
    private val languageManager: LanguageManager,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.language.collect { language -> _state.update { it.copy(language = language) } }
        }
        viewModelScope.launch {
            preferences.themeMode.collect { mode -> _state.update { it.copy(theme = mode) } }
        }
        viewModelScope.launch {
            preferences.graphicsMode.collect { mode -> _state.update { it.copy(graphics = mode) } }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            fetch(initial = true)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            if (_state.value.refreshing) return@launch
            _state.update { it.copy(refreshing = true, error = null) }
            fetch(initial = false)
        }
    }

    private suspend fun fetch(initial: Boolean) {
        val contextResult = getMyContext()
        val context = contextResult.getOrNull()
        if (context == null) {
            val error = contextResult.exceptionOrNull() as? AppError
                ?: AppError(AppErrorKey.UNKNOWN, contextResult.exceptionOrNull()?.message)
            _state.update { it.copy(loading = false, refreshing = false, error = error) }
            return
        }
        val stats = getProfileStats().getOrNull()
        _state.update {
            it.copy(
                loading = false,
                refreshing = false,
                context = context,
                stats = stats ?: it.stats,
                language = context.settings.language.takeIf { initial } ?: it.language,
                theme = context.settings.theme.takeIf { initial } ?: it.theme,
                graphics = context.settings.graphicsMode.takeIf { initial } ?: it.graphics,
                error = null,
            )
        }
    }

    fun setLanguage(language: Language) {
        languageManager.apply(language.code)
        viewModelScope.launch { preferences.setLanguage(language) }
        applySettings { it.copy(language = language) }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
        applySettings { it.copy(theme = mode) }
    }

    fun setGraphics(mode: GraphicsMode) {
        viewModelScope.launch { preferences.setGraphicsMode(mode) }
        applySettings { it.copy(graphicsMode = mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        applySettings { it.copy(notificationsEnabled = enabled) }
    }

    fun setNotifyTasks(enabled: Boolean) = applySettings { it.copy(notifyTasks = enabled) }

    fun setNotifyEvents(enabled: Boolean) = applySettings { it.copy(notifyEvents = enabled) }

    fun setNotifyDistrict(enabled: Boolean) = applySettings { it.copy(notifyDistrict = enabled) }

    private fun applySettings(transform: (UserSettings) -> UserSettings) {
        val context = _state.value.context ?: return
        if (_state.value.settingsBusy) return
        val desired = transform(context.settings)
        _state.update { it.copy(settingsBusy = true, savedRes = null, error = null) }
        viewModelScope.launch {
            updateSettings(desired).fold(
                onSuccess = { saved ->
                    _state.update { current ->
                        current.copy(
                            settingsBusy = false,
                            savedRes = R.string.profile_saved,
                            context = current.context?.copy(settings = saved),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            settingsBusy = false,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun setProfilePublic(isPublic: Boolean) {
        val context = _state.value.context ?: return
        if (_state.value.profileBusy) return
        _state.update { it.copy(profileBusy = true, savedRes = null, error = null) }
        viewModelScope.launch {
            updateProfile(isProfilePublic = isPublic).fold(
                onSuccess = { profile ->
                    _state.update { current ->
                        current.copy(
                            profileBusy = false,
                            savedRes = R.string.profile_saved,
                            context = current.context?.copy(profile = profile),
                        )
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            profileBusy = false,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun logout() {
        if (_state.value.loggingOut) return
        viewModelScope.launch {
            _state.update { it.copy(loggingOut = true, error = null) }
            signOutUseCase().onFailure { error ->
                _state.update {
                    it.copy(
                        loggingOut = false,
                        error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                    )
                }
            }
        }
    }

    fun consumeSaved() = _state.update { it.copy(savedRes = null) }
    fun consumeError() = _state.update { it.copy(error = null) }
}

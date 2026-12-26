package uz.mahalla.beast.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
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
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val settingsLock = Mutex()
    private var confirmedSettings: UserSettings? = null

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

    /** The user came back: XP and coins may have grown. A setting that is being saved must not be overwritten. */
    fun refreshQuietly() {
        val current = _state.value
        if (current.context == null || current.refreshing || current.loggingOut) return
        if (settingsLock.isLocked || current.profileBusy) return
        viewModelScope.launch { fetch(initial = false, quiet = true) }
    }

    private suspend fun fetch(initial: Boolean, quiet: Boolean = false) {
        val contextResult = getMyContext()
        val context = contextResult.getOrNull()
        if (context == null) {
            if (quiet) return
            val error = contextResult.exceptionOrNull() as? AppError
                ?: AppError(AppErrorKey.UNKNOWN, contextResult.exceptionOrNull()?.message)
            _state.update { it.copy(loading = false, refreshing = false, error = error) }
            return
        }
        confirmedSettings = context.settings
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

    /** The switch moves at once; the server is asked in turn and a refused change is taken back. */
    private fun applySettings(transform: (UserSettings) -> UserSettings) {
        val context = _state.value.context ?: return
        showSettings(transform(context.settings))
        _state.update { it.copy(savedRes = null, error = null) }
        viewModelScope.launch {
            settingsLock.withLock {
                val desired = _state.value.context?.settings ?: return@withLock
                if (desired == confirmedSettings) return@withLock
                updateSettings(desired).fold(
                    onSuccess = {
                        confirmedSettings = desired
                        _state.update { it.copy(savedRes = R.string.profile_saved) }
                    },
                    onFailure = { error ->
                        confirmedSettings?.let(::showSettings)
                        _state.update { it.copy(error = error.toAppError()) }
                    },
                )
            }
        }
    }

    private fun showSettings(settings: UserSettings) = _state.update { current ->
        current.copy(context = current.context?.copy(settings = settings))
    }

    fun setProfilePublic(isPublic: Boolean) {
        if (_state.value.context == null || _state.value.profileBusy) return
        showProfilePublic(isPublic)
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
                    showProfilePublic(!isPublic)
                    _state.update { it.copy(profileBusy = false, error = error.toAppError()) }
                },
            )
        }
    }

    private fun showProfilePublic(isPublic: Boolean) = _state.update { current ->
        current.copy(context = current.context?.let { it.copy(profile = it.profile.copy(isProfilePublic = isPublic)) })
    }

    private fun Throwable.toAppError() = this as? AppError ?: AppError(AppErrorKey.UNKNOWN, message)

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

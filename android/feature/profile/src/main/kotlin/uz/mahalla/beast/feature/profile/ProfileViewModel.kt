package uz.mahalla.beast.feature.profile

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.common.Validators
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetProfileStatsUseCase
import uz.mahalla.beast.domain.usecase.SignOutUseCase
import uz.mahalla.beast.domain.usecase.UpdateProfileUseCase
import uz.mahalla.beast.domain.usecase.UpdateSettingsUseCase

data class ProfileUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val context: MyContext? = null,
    val stats: ProfileStats? = null,
    val language: Language = Language.RU,
    val graphics: GraphicsMode = GraphicsMode.BALANCED,
    val error: AppError? = null,
    val profileBusy: Boolean = false,
    val savedRes: Int? = null,
    val loggingOut: Boolean = false,
    /** Not null while the person is changing how neighbours see them. */
    val editor: ProfileEditor? = null,
)

data class ProfileEditor(
    val name: String,
    val username: String,
    val avatar: String?,
    val saving: Boolean = false,
    @StringRes val nameError: Int? = null,
    @StringRes val usernameError: Int? = null,
    val error: AppError? = null,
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
        if (settingsLock.isLocked || current.profileBusy || current.editor?.saving == true) return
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
                graphics = context.settings.graphicsMode.takeIf { initial } ?: it.graphics,
                error = null,
            )
        }
    }

    fun setLanguage(language: Language) {
        viewModelScope.launch { preferences.setLanguage(language) }
        applySettings { it.copy(language = language) }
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

    fun openEditor() = _state.update { current ->
        val profile = current.context?.profile ?: return@update current
        current.copy(editor = ProfileEditor(profile.displayName, profile.username, profile.avatarUrl), savedRes = null, error = null)
    }

    fun closeEditor() = _state.update { if (it.editor?.saving == true) it else it.copy(editor = null) }

    fun editName(value: String) = edit { it.copy(name = value, nameError = null, error = null) }

    fun editUsername(value: String) =
        edit { it.copy(username = Validators.normalizeUsername(value), usernameError = null, error = null) }

    fun editAvatar(code: String) = edit { it.copy(avatar = code, error = null) }

    private fun edit(change: (ProfileEditor) -> ProfileEditor) = _state.update { current ->
        current.copy(editor = current.editor?.let { if (it.saving) it else change(it) })
    }

    fun saveProfile() {
        val profile = _state.value.context?.profile ?: return
        val editor = _state.value.editor?.takeUnless { it.saving } ?: return
        val name = editor.name.trim()
        val nameError = R.string.profile_edit_error_name.takeUnless { Validators.isDisplayNameValid(name) }
        val usernameError = R.string.profile_edit_error_username.takeUnless { Validators.isUsernameValid(editor.username) }
        if (nameError != null || usernameError != null) {
            edit { it.copy(nameError = nameError, usernameError = usernameError) }
            return
        }
        edit { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            updateProfile(
                username = editor.username.takeIf { it != profile.username },
                displayName = name.takeIf { it != profile.displayName },
                avatarUrl = editor.avatar.takeIf { it != profile.avatarUrl },
            ).fold(
                onSuccess = { saved ->
                    _state.update {
                        it.copy(editor = null, savedRes = R.string.profile_saved, context = it.context?.copy(profile = saved))
                    }
                },
                onFailure = { refused(it.toAppError()) },
            )
        }
    }

    private fun refused(error: AppError) = _state.update { current ->
        val editor = current.editor?.copy(saving = false)
        current.copy(
            editor = if (error.key == AppErrorKey.USER_ALREADY_EXISTS) {
                editor?.copy(usernameError = R.string.profile_edit_error_username_taken)
            } else {
                editor?.copy(error = error)
            },
        )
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

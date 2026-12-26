package uz.mahalla.beast.feature.auth

import android.content.Context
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
import uz.mahalla.beast.core.common.Validators
import uz.mahalla.beast.domain.model.SignUpOutcome
import uz.mahalla.beast.domain.usecase.ResendConfirmationUseCase
import uz.mahalla.beast.domain.usecase.ResetPasswordUseCase
import uz.mahalla.beast.domain.usecase.SignInUseCase
import uz.mahalla.beast.domain.usecase.SignInWithGoogleUseCase
import uz.mahalla.beast.domain.usecase.SignUpUseCase
import uz.mahalla.beast.domain.usecase.UpdatePasswordUseCase
import javax.inject.Inject

data class AuthFormState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val loading: Boolean = false,
    val googleLoading: Boolean = false,
    val error: AppError? = null,
    val fieldErrors: Map<String, Int> = emptyMap(),
    val infoMessageRes: Int? = null,
    val resetLinkSent: Boolean = false,
    val passwordUpdated: Boolean = false,
    val needsEmailConfirmation: Boolean = false,
    val googleConfigured: Boolean = false,
    val backendConfigured: Boolean = false,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val signInUseCase: SignInUseCase,
    private val signUpUseCase: SignUpUseCase,
    private val googleUseCase: SignInWithGoogleUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase,
    private val updatePasswordUseCase: UpdatePasswordUseCase,
    private val resendConfirmationUseCase: ResendConfirmationUseCase,
    private val googleSignInManager: GoogleSignInManager,
    private val authRepository: uz.mahalla.beast.domain.repository.AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        AuthFormState(
            googleConfigured = googleSignInManager.isAvailable(),
            backendConfigured = authRepository.isConfigured(),
        ),
    )
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null, fieldErrors = it.fieldErrors - EMAIL_FIELD) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null, fieldErrors = it.fieldErrors - PASSWORD_FIELD) }
    fun onConfirmPasswordChange(value: String) = _state.update { it.copy(confirmPassword = value, error = null, fieldErrors = it.fieldErrors - CONFIRM_FIELD) }
    fun clearMessages() = _state.update { it.copy(error = null, infoMessageRes = null, resetLinkSent = false, passwordUpdated = false, needsEmailConfirmation = false) }

    fun signIn() {
        val current = _state.value
        val errors = mutableMapOf<String, Int>()
        if (!Validators.isEmailValid(current.email)) errors[EMAIL_FIELD] = R.string.auth_error_email_invalid
        if (current.password.isBlank()) errors[PASSWORD_FIELD] = R.string.auth_error_password_required
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, fieldErrors = emptyMap()) }
            signInUseCase(current.email, current.password).fold(
                onSuccess = { _state.update { it.copy(loading = false) } },
                onFailure = { error ->
                    val appError = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)
                    // The next step is the letter, and the screen about it can send a new one.
                    val unconfirmed = appError.key == AppErrorKey.EMAIL_NOT_CONFIRMED
                    _state.update {
                        it.copy(loading = false, needsEmailConfirmation = unconfirmed, error = appError.takeUnless { unconfirmed })
                    }
                },
            )
        }
    }

    fun signUp() {
        val current = _state.value
        val errors = mutableMapOf<String, Int>()
        if (!Validators.isEmailValid(current.email)) errors[EMAIL_FIELD] = R.string.auth_error_email_invalid
        if (!Validators.isPasswordValid(current.password)) errors[PASSWORD_FIELD] = R.string.auth_error_password_weak
        if (current.password != current.confirmPassword) errors[CONFIRM_FIELD] = R.string.auth_error_passwords_mismatch
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, fieldErrors = emptyMap()) }
            signUpUseCase(current.email, current.password).fold(
                onSuccess = { outcome ->
                    _state.update {
                        it.copy(
                            loading = false,
                            needsEmailConfirmation = outcome == SignUpOutcome.NEEDS_EMAIL_CONFIRMATION,
                        )
                    }
                },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    fun signInWithGoogle(context: Context) {
        if (_state.value.googleLoading || _state.value.loading) return
        viewModelScope.launch {
            _state.update { it.copy(googleLoading = true, error = null) }
            val tokenResult = googleSignInManager.requestIdToken(context)
            tokenResult.fold(
                onSuccess = { token ->
                    googleUseCase(token).fold(
                        onSuccess = { _state.update { it.copy(googleLoading = false) } },
                        onFailure = { error ->
                            _state.update {
                                it.copy(
                                    googleLoading = false,
                                    error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                                )
                            }
                        },
                    )
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            googleLoading = false,
                            error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message),
                        )
                    }
                },
            )
        }
    }

    fun sendResetLink() {
        val email = _state.value.email
        if (!Validators.isEmailValid(email)) {
            _state.update { it.copy(fieldErrors = mapOf(EMAIL_FIELD to R.string.auth_error_email_invalid)) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, fieldErrors = emptyMap()) }
            resetPasswordUseCase(email).fold(
                onSuccess = { _state.update { it.copy(loading = false, resetLinkSent = true) } },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    fun updatePassword() {
        val current = _state.value
        val errors = mutableMapOf<String, Int>()
        if (!Validators.isPasswordValid(current.password)) errors[PASSWORD_FIELD] = R.string.auth_error_password_weak
        if (current.password != current.confirmPassword) errors[CONFIRM_FIELD] = R.string.auth_error_passwords_mismatch
        if (errors.isNotEmpty()) {
            _state.update { it.copy(fieldErrors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, fieldErrors = emptyMap()) }
            updatePasswordUseCase(current.password).fold(
                onSuccess = { _state.update { it.copy(loading = false, passwordUpdated = true) } },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    fun resendConfirmation(email: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, infoMessageRes = null) }
            resendConfirmationUseCase(email).fold(
                onSuccess = { _state.update { it.copy(loading = false, infoMessageRes = R.string.auth_info_confirmation_resent) } },
                onFailure = { error ->
                    _state.update { it.copy(loading = false, error = error as? AppError ?: AppError(AppErrorKey.UNKNOWN, error.message)) }
                },
            )
        }
    }

    companion object {
        const val EMAIL_FIELD = "email"
        const val PASSWORD_FIELD = "password"
        const val CONFIRM_FIELD = "confirm"
    }
}

package uz.mahalla.beast.domain.usecase

import kotlinx.coroutines.flow.Flow
import uz.mahalla.beast.domain.model.AuthSessionState
import uz.mahalla.beast.domain.model.SignUpOutcome
import uz.mahalla.beast.domain.repository.AuthRepository
import javax.inject.Inject

class ObserveAuthStateUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    operator fun invoke(): Flow<AuthSessionState> = repository.sessionState
}

class SignInUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): Result<Unit> =
        repository.signIn(email.trim(), password)
}

class SignUpUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): Result<SignUpOutcome> =
        repository.signUp(email.trim(), password)
}

class SignInWithGoogleUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(idToken: String, nonce: String): Result<Unit> = repository.signInWithGoogleIdToken(idToken, nonce)
}

class OpenAppleSignInUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.openAppleSignIn()
}

class ResetPasswordUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String): Result<Unit> = repository.resetPassword(email.trim())
}

class UpdatePasswordUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(newPassword: String): Result<Unit> = repository.updatePassword(newPassword)
}

class ResendConfirmationUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String): Result<Unit> = repository.resendConfirmation(email.trim())
}

class SignOutUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.signOut()
}

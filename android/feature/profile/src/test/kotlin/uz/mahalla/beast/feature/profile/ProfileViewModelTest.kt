package uz.mahalla.beast.feature.profile

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.MyContext
import uz.mahalla.beast.domain.model.ProfileStats
import uz.mahalla.beast.domain.model.UserProfile
import uz.mahalla.beast.domain.model.UserSettings
import uz.mahalla.beast.domain.model.Wallet
import uz.mahalla.beast.domain.repository.PreferencesRepository
import uz.mahalla.beast.domain.repository.UserRepository
import uz.mahalla.beast.domain.usecase.GetMyContextUseCase
import uz.mahalla.beast.domain.usecase.GetProfileStatsUseCase
import uz.mahalla.beast.domain.usecase.SignOutUseCase
import uz.mahalla.beast.domain.usecase.UpdateProfileUseCase
import uz.mahalla.beast.domain.usecase.UpdateSettingsUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val profile = UserProfile(id = "u", username = "malika", displayName = "Малика")
    private val users = mockk<UserRepository> {
        coEvery { getMyContext() } returns Result.success(MyContext(profile, UserSettings(), Wallet()))
        coEvery { getProfileStats() } returns Result.success(ProfileStats())
    }
    private val preferences = mockk<PreferencesRepository> {
        every { language } returns flowOf(Language.RU)
        every { graphicsMode } returns flowOf(GraphicsMode.BALANCED)
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun editing() = ProfileViewModel(
        getMyContext = GetMyContextUseCase(users),
        getProfileStats = GetProfileStatsUseCase(users),
        updateSettings = UpdateSettingsUseCase(users),
        updateProfile = UpdateProfileUseCase(users),
        signOutUseCase = SignOutUseCase(mockk()),
        preferences = preferences,
    ).apply { openEditor() }

    private val ProfileViewModel.editor get() = state.value.editor

    @Test
    fun `only what has changed is sent, and the page shows it`() {
        val saved = profile.copy(displayName = "Малика К.", avatarUrl = "beast:irbis")
        coEvery { users.updateProfile(any(), any(), any(), any()) } returns Result.success(saved)
        val viewModel = editing()

        viewModel.editName("  Малика К. ")
        viewModel.editAvatar("beast:irbis")
        viewModel.saveProfile()

        coVerify(exactly = 1) { users.updateProfile(null, "Малика К.", "beast:irbis", null) }
        assertNull(viewModel.editor)
        assertEquals(saved, viewModel.state.value.context?.profile)
        assertEquals(R.string.profile_saved, viewModel.state.value.savedRes)
    }

    @Test
    fun `a wrong name and nickname are not sent`() {
        val viewModel = editing()
        viewModel.editName("М")
        viewModel.editUsername("Малика")
        viewModel.saveProfile()

        assertEquals(R.string.profile_edit_error_name, viewModel.editor?.nameError)
        assertEquals(R.string.profile_edit_error_username, viewModel.editor?.usernameError)
        coVerify(exactly = 0) { users.updateProfile(any(), any(), any(), any()) }

        viewModel.editName("Малика")
        assertNull(viewModel.editor?.nameError)
    }

    @Test
    fun `a taken nickname keeps what was typed`() {
        coEvery { users.updateProfile(any(), any(), any(), any()) } returns Result.failure(AppError(AppErrorKey.USER_ALREADY_EXISTS))
        val viewModel = editing()
        viewModel.editUsername("Aziz 1990")
        viewModel.saveProfile()

        val editor = viewModel.editor
        assertEquals("aziz_1990", editor?.username)
        assertEquals(R.string.profile_edit_error_username_taken, editor?.usernameError)
        assertFalse(editor?.saving ?: true)
        assertEquals("malika", viewModel.state.value.context?.profile?.username)
    }

    @Test
    fun `nothing changes or closes while saving`() {
        val answer = CompletableDeferred<Result<UserProfile>>()
        coEvery { users.updateProfile(any(), any(), any(), any()) } coAnswers { answer.await() }
        val viewModel = editing()
        viewModel.editName("Малика К.")
        viewModel.saveProfile()
        viewModel.saveProfile()
        viewModel.editName("Другое имя")
        viewModel.closeEditor()

        assertEquals("Малика К.", viewModel.editor?.name)
        coVerify(exactly = 1) { users.updateProfile(any(), any(), any(), any()) }

        answer.complete(Result.failure(AppError(AppErrorKey.NETWORK)))
        assertEquals(AppErrorKey.NETWORK, viewModel.editor?.error?.key)
        assertNotNull(viewModel.editor)
        viewModel.closeEditor()
        assertNull(viewModel.editor)
    }
}

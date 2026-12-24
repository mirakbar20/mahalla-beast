package uz.mahalla.beast.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uz.mahalla.beast.core.datastore.UserPreferencesStore
import uz.mahalla.beast.domain.model.GraphicsMode
import uz.mahalla.beast.domain.model.Language
import uz.mahalla.beast.domain.model.ThemeMode
import uz.mahalla.beast.domain.repository.PreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val store: UserPreferencesStore,
) : PreferencesRepository {

    override val language: Flow<Language> = store.preferences.map { Language.fromCode(it.language) }
    override val themeMode: Flow<ThemeMode> = store.preferences.map { ThemeMode.fromWire(it.theme) }
    override val graphicsMode: Flow<GraphicsMode> = store.preferences.map { GraphicsMode.fromWire(it.graphicsMode) }
    override val onboardingCompleted: Flow<Boolean> = store.preferences.map { it.onboardingCompleted }
    override val lastDistrictId: Flow<String?> = store.preferences.map { it.lastDistrictId }

    override suspend fun setLanguage(language: Language) = store.setLanguage(language.code)
    override suspend fun setThemeMode(mode: ThemeMode) = store.setTheme(mode.wire)
    override suspend fun setGraphicsMode(mode: GraphicsMode) = store.setGraphicsMode(mode.wire)
    override suspend fun setOnboardingCompleted(completed: Boolean) = store.setOnboardingCompleted(completed)
    override suspend fun setLastDistrictId(districtId: String?) = store.setLastDistrictId(districtId)
}

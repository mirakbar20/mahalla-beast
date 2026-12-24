package uz.mahalla.beast.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class StoredPreferences(
    val language: String = "ru",
    val theme: String = "system",
    val graphicsMode: String = "balanced",
    val onboardingCompleted: Boolean = false,
    val lastDistrictId: String? = null,
)

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("user_preferences") },
    )

    val preferences: Flow<StoredPreferences> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            StoredPreferences(
                language = prefs[KEY_LANGUAGE] ?: "ru",
                theme = prefs[KEY_THEME] ?: "system",
                graphicsMode = prefs[KEY_GRAPHICS] ?: "balanced",
                onboardingCompleted = prefs[KEY_ONBOARDING] ?: false,
                lastDistrictId = prefs[KEY_DISTRICT],
            )
        }

    suspend fun setLanguage(code: String) {
        dataStore.edit { it[KEY_LANGUAGE] = code }
    }

    suspend fun setTheme(mode: String) {
        dataStore.edit { it[KEY_THEME] = mode }
    }

    suspend fun setGraphicsMode(mode: String) {
        dataStore.edit { it[KEY_GRAPHICS] = mode }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING] = completed }
    }

    suspend fun setLastDistrictId(districtId: String?) {
        dataStore.edit { prefs ->
            if (districtId == null) prefs.remove(KEY_DISTRICT) else prefs[KEY_DISTRICT] = districtId
        }
    }

    private companion object {
        val KEY_LANGUAGE = stringPreferencesKey("language")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_GRAPHICS = stringPreferencesKey("graphics_mode")
        val KEY_ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val KEY_DISTRICT = stringPreferencesKey("last_district_id")
    }
}

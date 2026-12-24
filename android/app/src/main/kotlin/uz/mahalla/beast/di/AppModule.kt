package uz.mahalla.beast.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uz.mahalla.beast.BuildConfig
import uz.mahalla.beast.core.common.AppCompatLanguageManager
import uz.mahalla.beast.core.common.LanguageManager
import uz.mahalla.beast.core.network.SupabaseConfig
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSupabaseConfig(): SupabaseConfig = SupabaseConfig(
        url = BuildConfig.SUPABASE_URL,
        anonKey = BuildConfig.SUPABASE_ANON_KEY,
        googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
        redirectScheme = BuildConfig.AUTH_REDIRECT_SCHEME,
        redirectHost = BuildConfig.AUTH_REDIRECT_HOST,
    )

    @Provides
    @Singleton
    fun provideLanguageManager(@ApplicationContext context: Context): LanguageManager =
        AppCompatLanguageManager(context)
}

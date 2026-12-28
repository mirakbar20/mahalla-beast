package uz.mahalla.beast.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uz.mahalla.beast.BuildConfig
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
        isAppleSignInConfigured = BuildConfig.APPLE_SIGN_IN,
        redirectScheme = BuildConfig.AUTH_REDIRECT_SCHEME,
        redirectHost = BuildConfig.AUTH_REDIRECT_HOST,
    )
}

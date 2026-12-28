package uz.mahalla.beast.core.network

data class SupabaseConfig(
    val url: String = "",
    val anonKey: String = "",
    val googleWebClientId: String = "",
    val isAppleSignInConfigured: Boolean = false,
    val redirectScheme: String = "mahallabeast",
    val redirectHost: String = "auth-callback",
) {
    val isConfigured: Boolean
        get() = url.isNotBlank() && anonKey.isNotBlank() && url.startsWith("https://")

    val isGoogleSignInConfigured: Boolean
        get() = googleWebClientId.isNotBlank()

    val redirectUrl: String
        get() = "$redirectScheme://$redirectHost"
}

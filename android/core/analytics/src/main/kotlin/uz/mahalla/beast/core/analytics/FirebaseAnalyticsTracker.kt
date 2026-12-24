package uz.mahalla.beast.core.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAnalyticsTracker @Inject constructor(
    @ApplicationContext private val context: Context,
) : AnalyticsTracker {

    private val firebaseReady: Boolean = runCatching {
        FirebaseApp.getApps(context).isNotEmpty()
    }.getOrDefault(false)

    private val analytics: FirebaseAnalytics? = if (firebaseReady) {
        runCatching { FirebaseAnalytics.getInstance(context) }.getOrNull()
    } else {
        null
    }

    override fun track(event: String, params: Map<String, String>) {
        val client = analytics
        if (client == null) {
            Log.d(TAG, "event=$event params=$params (firebase disabled)")
            return
        }
        val bundle = Bundle().apply {
            params.forEach { (key, value) -> putString(key, value) }
        }
        client.logEvent(event, bundle)
    }

    override fun screen(name: String) {
        val client = analytics
        if (client == null) {
            Log.d(TAG, "screen=$name (firebase disabled)")
            return
        }
        client.logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply { putString(FirebaseAnalytics.Param.SCREEN_NAME, name) },
        )
    }

    override fun setUserId(userId: String?) {
        analytics?.setUserId(userId)
        if (firebaseReady) {
            runCatching { FirebaseCrashlytics.getInstance().setUserId(userId.orEmpty()) }
        }
    }

    override fun reset() {
        analytics?.setUserId(null)
        if (firebaseReady) {
            runCatching { FirebaseCrashlytics.getInstance().setUserId("") }
        }
    }

    override fun recordError(error: Throwable, contextInfo: Map<String, String>) {
        Log.w(TAG, "error recorded: ${error.message}", error)
        if (!firebaseReady) return
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            contextInfo.forEach { (key, value) -> crashlytics.setCustomKey(key, value) }
            crashlytics.recordException(error)
        }
    }

    private companion object {
        const val TAG = "MahallaAnalytics"
    }
}

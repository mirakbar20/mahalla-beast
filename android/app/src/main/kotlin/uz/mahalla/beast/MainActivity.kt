package uz.mahalla.beast

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import uz.mahalla.beast.core.common.switchAppLanguage
import uz.mahalla.beast.core.designsystem.theme.MahallaBeastTheme
import uz.mahalla.beast.core.network.AuthDeepLinkHandler
import uz.mahalla.beast.domain.model.GraphicsMode

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var deepLinkHandler: AuthDeepLinkHandler

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // No screenshots, no screen recording and an empty card among the recent apps. Dialogs and sheets inherit it.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        deepLinkHandler.handle(intent)
        // The only place that applies the language, wherever it comes from: a choice, the account or the phone.
        lifecycleScope.launch {
            viewModel.language.collect { language -> resources.configuration.switchAppLanguage(language.code) }
        }
        setContent {
            val graphicsMode by viewModel.graphicsMode.collectAsStateWithLifecycle()
            MahallaBeastTheme(
                reduceMotion = graphicsMode == GraphicsMode.PERFORMANCE || !ValueAnimator.areAnimatorsEnabled(),
            ) {
                MahallaBeastRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkHandler.handle(intent)
    }
}

package uz.mahalla.beast.core.uitest

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uz.mahalla.beast.core.designsystem.art.backdrop
import uz.mahalla.beast.core.designsystem.theme.MahallaBeastTheme
import java.io.File

/** Renders a real screen. With `-Dscreenshots=<dir>` every state is also saved as a picture to look at. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ru-w390dp-h1500dp-xhdpi")
abstract class ScreenTest {

    @get:Rule
    val compose = createComposeRule()

    protected fun show(name: String, content: @Composable () -> Unit) {
        compose.setContent {
            // A breathing beast never comes to rest, and the test would wait for it forever.
            MahallaBeastTheme(reduceMotion = true) {
                Surface(Modifier.backdrop(), color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground) { content() }
            }
        }
        compose.waitForIdle()
        val dir = System.getProperty("screenshots") ?: return
        File(dir).mkdirs()
        val view = (compose.onRoot().fetchSemanticsNode().root as ViewRootForTest).view
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(bitmap)) }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

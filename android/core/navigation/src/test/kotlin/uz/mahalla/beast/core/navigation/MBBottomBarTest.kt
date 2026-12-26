package uz.mahalla.beast.core.navigation

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.uitest.ScreenTest

@Config(sdk = [34], qualifiers = "ru-w390dp-h120dp-xhdpi")
class MBBottomBarTest : ScreenTest() {

    @Test
    fun `tabs have names for screen readers and open on tap`() {
        val opened = mutableListOf<MainTab>()
        show("bottom-bar", dark = true) { MBBottomBar(selected = MainTab.HOME, onSelect = { opened += it }) }
        compose.onNodeWithContentDescription("Главная").assertIsSelected()
        compose.onNodeWithContentDescription("Рейтинг").performClick()
        assertEquals(listOf(MainTab.RANKING), opened)
    }
}

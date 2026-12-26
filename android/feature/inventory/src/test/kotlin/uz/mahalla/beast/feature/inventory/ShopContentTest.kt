package uz.mahalla.beast.feature.inventory

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.uitest.ScreenTest
import uz.mahalla.beast.domain.model.CatalogItem
import uz.mahalla.beast.domain.model.Currency
import uz.mahalla.beast.domain.model.InventoryItem
import uz.mahalla.beast.domain.model.ItemCategory
import uz.mahalla.beast.domain.model.LocalizedText
import uz.mahalla.beast.domain.model.ShopData
import uz.mahalla.beast.domain.model.Wallet

class ShopContentTest : ScreenTest() {

    private val done = mutableListOf<String>()
    private val actions = ShopActions(
        back = { done += "back" },
        buy = { done += "buy ${it.code}" },
        equip = { done += "equip ${it.id}" },
        unequip = { done += "unequip ${it.id}" },
        buyPack = { done += "pack ${it.productId}" },
        refresh = { done += "refresh" },
        retry = { done += "retry" },
        dismissMessages = { done += "dismiss" },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ru-w1280dp-h800dp-land-hdpi")
    fun `a tablet on its side`() {
        show(state, "tablet-land")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w800dp-h1280dp-hdpi")
    fun `a tablet held upright`() {
        show(state, "tablet-port")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ru-w764dp-h390dp-land-xhdpi")
    fun `a phone on its side`() {
        show(state, "phone-land")
    }

    @Test
    fun `items show their price and only affordable ones can be bought`() {
        show(state, "items")
        compose.onNodeWithContentDescription("Купить «Полосатый платок» за 120 монет").performClick()
        compose.onNodeWithContentDescription("Купить «Венец махалли» за 45 кристаллов").assertIsNotEnabled()
        compose.onNodeWithText("Куплено").assertIsDisplayed()
        assertEquals(listOf("buy acc_scarf"), done)
    }

    @Test
    fun `tabs lead to crystals and to own items`() {
        show(state, "tabs", dark = true)
        compose.onNodeWithText("Кристаллы").performClick()
        compose.onAllNodesWithText("Купить").onFirst().assertIsEnabled().performClick()
        compose.onNodeWithText("Мои").performClick()
        compose.onNodeWithText("Убрать").performClick()
        assertEquals(listOf("pack p50", "unequip i1"), done)
    }

    @Test
    fun `crystals wait for the server`() {
        show(state.copy(verifyingProductId = "p50"), "crystals", tab = ShopTab.CRYSTALS)
        compose.onNodeWithText("Подтверждаем покупку у сервера…").assertIsDisplayed()
        compose.onNodeWithText("Купить").assertIsNotEnabled()
    }

    @Test
    fun `own items can be put on`() {
        show(state.copy(infoRes = R.string.shop_unequipped_toast), "mine", tab = ShopTab.MINE)
        compose.onNodeWithText("Использовать").performClick()
        assertEquals(listOf("equip i2"), done)
    }

    @Test
    fun `clothes are put on the beast`() {
        val clothes = listOf(InventoryItem("i3", crown))
        show(state.copy(shop = state.shop?.copy(inventory = clothes)), "clothes", tab = ShopTab.MINE)
        compose.onNodeWithText("Надеть").performClick()
        assertEquals(listOf("equip i3"), done)
    }

    @Test
    fun `a shop that does not open offers to try again`() {
        show(ShopUiState(loading = false, error = AppError(AppErrorKey.NETWORK)), "error")
        compose.onNodeWithText("Повторить").performClick()
        assertEquals(listOf("retry"), done)
    }

    @Test
    @Config(sdk = [34], qualifiers = "uz-w320dp-h1500dp-xhdpi", fontScale = 1.3f)
    fun `cards fit a narrow phone with large text`() {
        show(state, "narrow")
        compose.onNodeWithText("Buyumlar").assertIsDisplayed()
    }

    private fun show(state: ShopUiState, name: String, dark: Boolean = false, tab: ShopTab = ShopTab.ITEMS) =
        show("shop-$name", dark) { ShopContent(state, packs, actions, tab) }

    private val packs = listOf(CrystalPack("p50", 50), CrystalPack("p120", 120))

    private val crown = item("acc_crown", "Венец махалли", ItemCategory.ACCESSORY, "legendary", 45, Currency.CRYSTALS)
    private val lantern = item("decor_lantern", "Фонарь у ворот", ItemCategory.DECORATION, "common", 100)
    private val sparkle = item("effect_sparkle", "Искры радости", ItemCategory.EFFECT, "epic", 25, Currency.CRYSTALS)

    private val state = ShopUiState(
        loading = false,
        shop = ShopData(
            wallet = Wallet(coins = 240, crystals = 12),
            inventory = listOf(InventoryItem("i1", lantern, equipped = true), InventoryItem("i2", sparkle)),
            catalog = listOf(
                item("skin_sand", "Песчаный узор", ItemCategory.SKIN, "common", 150),
                item("skin_emerald", "Изумрудная аура", ItemCategory.SKIN, "rare", 320),
                item("acc_scarf", "Полосатый платок", ItemCategory.ACCESSORY, "common", 120),
                crown,
                lantern,
            ),
        ),
        billing = BillingState(connected = true, products = mapOf("p50" to "12 000 сум", "p120" to "25 000 сум")),
    )

    private fun item(
        code: String,
        name: String,
        category: ItemCategory,
        rarity: String,
        price: Int,
        currency: Currency = Currency.COINS,
    ) = CatalogItem(code, code, category, rarity, LocalizedText(ru = name), currency = currency, price = price)
}

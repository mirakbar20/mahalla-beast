package uz.mahalla.beast.data.repository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.mahalla.beast.core.common.AppError
import uz.mahalla.beast.core.common.AppErrorKey
import uz.mahalla.beast.core.database.AccountContextDao
import uz.mahalla.beast.core.database.AccountContextEntity
import uz.mahalla.beast.core.datastore.UserPreferencesStore
import uz.mahalla.beast.core.network.SupabaseGateway
import uz.mahalla.beast.core.network.toAppError

@OptIn(ExperimentalSerializationApi::class)
class UserRepositoryImplTest {

    private var currentUser: String? = "user-1"
    private var onboarded = true
    private var serverError: AppErrorKey? = null

    private val gateway = mockk<SupabaseGateway> {
        coEvery { currentUserId() } answers { currentUser }
        coEvery { rpcRaw("get_my_context") } answers {
            serverError?.let { throw AppError(it) }
            """{"profile":{"id":"$currentUser","username":"dilnoza","display_name":"Дилноза"},"onboarded":$onboarded}"""
        }
    }
    private val dao = object : AccountContextDao {
        val rows = mutableMapOf<String, AccountContextEntity>()
        override suspend fun get(userId: String) = rows[userId]
        override suspend fun upsert(entity: AccountContextEntity) {
            rows[entity.userId] = entity
        }

        override suspend fun clear() = rows.clear()
    }
    private val preferences = mockk<UserPreferencesStore>(relaxed = true)
    private val repository = UserRepositoryImpl(
        gateway = gateway,
        json = Json {
            ignoreUnknownKeys = true
            namingStrategy = JsonNamingStrategy.SnakeCase
        },
        preferencesStore = preferences,
        contextDao = dao,
    )

    @Test
    fun `without a connection the last known account is used`() = runTest {
        assertTrue(repository.getMyContext().isSuccess)
        for (key in listOf(AppErrorKey.NETWORK, AppErrorKey.TIMEOUT, AppErrorKey.UNAUTHORIZED)) {
            serverError = key
            assertEquals("dilnoza", repository.getMyContext().getOrThrow().profile.username)
        }
    }

    @Test
    fun `an answer of the server is never hidden behind the saved account`() = runTest {
        repository.getMyContext()
        serverError = AppErrorKey.SERVER
        assertEquals(AppErrorKey.SERVER, repository.getMyContext().exceptionOrNull()?.toAppError()?.key)
    }

    @Test
    fun `another account does not see the saved one`() = runTest {
        repository.getMyContext()
        currentUser = "user-2"
        assertNull(repository.getCachedContext())
        currentUser = null
        assertNull(repository.getCachedContext())
    }

    @Test
    fun `defaults of a new account do not replace the language chosen on the phone`() = runTest {
        onboarded = false
        repository.getMyContext()
        coVerify(exactly = 0) { preferences.setLanguage(any()) }

        onboarded = true
        repository.getMyContext()
        coVerify { preferences.setLanguage("ru") }
    }

    @Test
    fun `first start without a connection reports the error`() = runTest {
        serverError = AppErrorKey.NETWORK
        assertEquals(AppErrorKey.NETWORK, repository.getMyContext().exceptionOrNull()?.toAppError()?.key)
    }
}

package uz.mahalla.beast.core.network

import io.github.jan.supabase.exceptions.BadRequestRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.UnauthorizedRestException
import io.github.jan.supabase.exceptions.UnknownRestException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.url
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.mahalla.beast.core.common.AppErrorKey
import java.io.IOException

class ErrorMapperTest {

    @Test
    fun `connection failure is a network error whatever the url contains`() {
        val request = HttpRequestBuilder().apply { url("https://example.com/task-proofs/429-404-500.jpg") }

        val error = HttpRequestException("Unable to resolve host", request).toAppError()

        assertEquals(AppErrorKey.NETWORK, error.key)
    }

    @Test
    fun `plain io failure is a network error`() {
        assertEquals(AppErrorKey.NETWORK, IOException("broken pipe").toAppError().key)
    }

    @Test
    fun `server text decides the key and request headers are not kept`() {
        val rest = mockk<BadRequestRestException> {
            every { error } returns "already submitted for this period"
            every { description } returns null
            every { message } returns "already submitted for this period, Headers: Bearer secret-429"
        }

        val error = rest.toAppError()

        assertEquals(AppErrorKey.ALREADY_COMPLETED, error.key)
        assertEquals("already submitted for this period", error.detail)
        assertNull(error.cause)
    }

    @Test
    fun `unrecognised server text falls back to the response type`() {
        val unauthorized = mockk<UnauthorizedRestException> {
            every { error } returns "nope"
            every { description } returns null
        }
        val unknown = mockk<UnknownRestException> {
            every { error } returns "nope"
            every { description } returns null
        }

        assertEquals(AppErrorKey.UNAUTHORIZED, unauthorized.toAppError().key)
        assertEquals(AppErrorKey.SERVER, unknown.toAppError().key)
    }

    @Test
    fun `a letter that cannot be sent yet is not mistaken for tapping too fast`() {
        assertEquals(AppErrorKey.EMAIL_LIMIT, classifyErrorText("email rate limit exceeded"))
        assertEquals(
            AppErrorKey.EMAIL_LIMIT,
            classifyErrorText("For security purposes, you can only request this after 10 seconds."),
        )
        assertEquals(AppErrorKey.RATE_LIMITED, classifyErrorText("Request rate limit reached"))
    }
}

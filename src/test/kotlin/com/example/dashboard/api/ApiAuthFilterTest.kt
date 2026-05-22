package com.example.dashboard.api

import com.example.dashboard.model.AppRole
import com.example.dashboard.service.AuthService
import com.example.dashboard.service.CurrentUser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.nio.charset.StandardCharsets
import java.util.Base64

class ApiAuthFilterTest {
    private val authService: AuthService = mock()
    private val filter = ApiAuthFilter(authService)

    @Test
    fun `api request without credentials is rejected`() {
        val request = MockHttpServletRequest("GET", "/api/users")
        val response = MockHttpServletResponse()

        filter.doFilter(request, response, MockFilterChain())

        assertEquals(401, response.status)
    }

    @Test
    fun `api request with valid basic credentials continues chain`() {
        val user = CurrentUser(1, "Admin", "admin@example.com", AppRole.ADMIN)
        whenever(authService.authenticateApi("admin@example.com", "admin")).thenReturn(user)
        whenever(authService.withApiUser(eq(user), any<() -> Unit>())).thenAnswer {
            it.getArgument<() -> Unit>(1).invoke()
        }
        val request = MockHttpServletRequest("GET", "/api/users").apply {
            addHeader("Authorization", "Basic ${basic("admin@example.com", "admin")}")
        }
        val response = MockHttpServletResponse()
        val chain = MockFilterChain()

        filter.doFilter(request, response, chain)

        assertEquals(200, response.status)
        verify(authService).withApiUser(eq(user), any<() -> Unit>())
    }

    private fun basic(username: String, password: String): String =
        Base64.getEncoder().encodeToString("$username:$password".toByteArray(StandardCharsets.UTF_8))
}

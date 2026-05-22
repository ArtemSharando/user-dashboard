package com.example.dashboard.api

import com.example.dashboard.service.AuthService
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.nio.charset.StandardCharsets
import java.util.Base64

@Component
class ApiAuthFilter(
    private val authService: AuthService,
) : OncePerRequestFilter() {
    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        !request.requestURI.startsWith("/api/")

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val credentials = parseBasicAuth(request.getHeader("Authorization"))
        val user = credentials?.let { (email, password) -> authService.authenticateApi(email, password) }
        if (user == null) {
            response.setHeader("WWW-Authenticate", "Basic realm=\"User Dashboard API\"")
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED)
            return
        }

        authService.withApiUser(user) {
            filterChain.doFilter(request, response)
        }
    }

    private fun parseBasicAuth(header: String?): Pair<String, String>? {
        if (header == null || !header.startsWith("Basic ")) {
            return null
        }
        val decoded = runCatching {
            String(Base64.getDecoder().decode(header.removePrefix("Basic ").trim()), StandardCharsets.UTF_8)
        }.getOrNull() ?: return null
        val separator = decoded.indexOf(':')
        if (separator <= 0) {
            return null
        }
        return decoded.substring(0, separator) to decoded.substring(separator + 1)
    }
}

package com.example.dashboard.service

import com.example.dashboard.model.AppRole
import com.example.dashboard.model.AppUser
import com.example.dashboard.repository.AppUserRepository
import com.vaadin.flow.server.VaadinSession
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

data class CurrentUser(
    val id: Long,
    val name: String,
    val email: String,
    val role: AppRole,
) {
    val admin: Boolean = role == AppRole.ADMIN
}

@Service
class AuthService(
    private val users: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    private val apiCurrentUser = ThreadLocal<CurrentUser?>()

    fun login(email: String, password: String): Boolean {
        val user = users.findByEmailIgnoreCase(email.trim()) ?: return false
        if (!passwordEncoder.matches(password, user.passwordHash)) {
            return false
        }
        VaadinSession.getCurrent().setAttribute(
            CurrentUser::class.java,
            CurrentUser(user.id ?: error("Persisted user has no id"), user.name, user.email, user.role),
        )
        return true
    }

    fun logout() {
        VaadinSession.getCurrent().close()
    }

    fun currentUser(): CurrentUser? =
        apiCurrentUser.get() ?: VaadinSession.getCurrent()?.getAttribute(CurrentUser::class.java)

    fun requireUser(): CurrentUser = currentUser() ?: throw IllegalStateException("User is not authenticated")

    fun requireAdmin(): CurrentUser = requireUser().also {
        require(it.admin) { "Admin role is required" }
    }

    fun authenticateApi(email: String, password: String): CurrentUser? {
        val user = users.findByEmailIgnoreCase(email.trim()) ?: return null
        if (!passwordEncoder.matches(password, user.passwordHash)) {
            return null
        }
        return CurrentUser(user.id ?: error("Persisted user has no id"), user.name, user.email, user.role)
    }

    fun <T> withApiUser(user: CurrentUser, block: () -> T): T {
        apiCurrentUser.set(user)
        return try {
            block()
        } finally {
            apiCurrentUser.remove()
        }
    }
}

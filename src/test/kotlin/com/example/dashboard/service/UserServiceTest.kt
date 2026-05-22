package com.example.dashboard.service

import com.example.dashboard.model.AppRole
import com.example.dashboard.model.AppUser
import com.example.dashboard.repository.AppUserRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.jpa.domain.Specification
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import java.util.Optional

class UserServiceTest {
    private val users: AppUserRepository = mock()
    private val authService: AuthService = mock()
    private val auditService: AuditService = mock()
    private val passwordEncoder = BCryptPasswordEncoder()
    private val service = UserService(users, passwordEncoder, authService, auditService)

    @Test
    fun `create hashes password and writes audit log`() {
        whenever(authService.requireAdmin()).thenReturn(CurrentUser(1, "Admin", "admin@example.com", AppRole.ADMIN))
        whenever(users.findByEmailIgnoreCase("new@example.com")).thenReturn(null)
        whenever(users.save(any())).thenAnswer {
            it.getArgument<AppUser>(0).apply { id = 10 }
        }

        val created = service.create(UserCommand("New User", "NEW@example.com", "secret", AppRole.USER))

        assertEquals("new@example.com", created.email)
        assertTrue(passwordEncoder.matches("secret", created.passwordHash))
        verify(auditService).log(any(), any(), any())
    }

    @Test
    fun `findUsers delegates pageable query`() {
        val pageable = PageRequest.of(1, 25)
        whenever(users.findAll(any<Specification<AppUser>>(), any<PageRequest>())).thenReturn(PageImpl(emptyList(), pageable, 0))

        service.findUsers("alice", pageable)

        verify(users).findAll(any<Specification<AppUser>>(), any<PageRequest>())
    }

    @Test
    fun `delete prevents deleting current account`() {
        whenever(authService.requireAdmin()).thenReturn(CurrentUser(7, "Admin", "admin@example.com", AppRole.ADMIN))
        whenever(authService.requireUser()).thenReturn(CurrentUser(7, "Admin", "admin@example.com", AppRole.ADMIN))

        val result = runCatching { service.delete(AppUser(id = 7, email = "admin@example.com")) }

        assertTrue(result.isFailure)
    }

    @Test
    fun `update changes password only when provided`() {
        val existing = AppUser(
            id = 9,
            name = "Old",
            email = "old@example.com",
            passwordHash = passwordEncoder.encode("old") ?: error("Password encoder returned null"),
        )
        whenever(authService.requireAdmin()).thenReturn(CurrentUser(1, "Admin", "admin@example.com", AppRole.ADMIN))
        whenever(users.findById(9)).thenReturn(Optional.of(existing))
        whenever(users.findByEmailIgnoreCase("updated@example.com")).thenReturn(null)
        whenever(users.save(any())).thenAnswer { it.getArgument<AppUser>(0) }

        val updated = service.update(existing, UserCommand("Updated", "updated@example.com", null, AppRole.ADMIN))

        assertTrue(passwordEncoder.matches("old", updated.passwordHash))
        assertEquals(AppRole.ADMIN, updated.role)
    }
}

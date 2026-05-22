package com.example.dashboard.service

import com.example.dashboard.model.AppRole
import com.example.dashboard.model.AppUser
import com.example.dashboard.model.AuditAction
import com.example.dashboard.repository.AppUserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class UserCommand(
    val name: String,
    val email: String,
    val password: String?,
    val role: AppRole,
)

@Service
class UserService(
    private val users: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val authService: AuthService,
    private val auditService: AuditService,
) {
    @Transactional(readOnly = true)
    fun findUsers(search: String, pageable: Pageable): Page<AppUser> =
        users.findAll(searchSpec(search), pageable)

    @Transactional(readOnly = true)
    fun findUsers(search: String): List<AppUser> {
        val sort = Sort.by(Sort.Order.asc("name").ignoreCase(), Sort.Order.asc("email").ignoreCase())
        return users.findAll(searchSpec(search), sort)
    }

    private fun searchSpec(search: String): Specification<AppUser> {
        val trimmed = search.trim()
        if (trimmed.isBlank()) {
            return Specification { _, _, cb -> cb.conjunction() }
        }

        return Specification { root, _, cb ->
            val like = "%${trimmed.lowercase()}%"
            cb.or(
                cb.like(cb.lower(root.get<String>("name")), like),
                cb.like(cb.lower(root.get<String>("email")), like),
            )
        }
    }

    @Transactional
    fun create(command: UserCommand): AppUser {
        authService.requireAdmin()
        validate(command)
        require(command.password?.isNotBlank() == true) { "Password is required" }
        val password = command.password
        ensureUniqueEmail(command.email, null)
        val created = users.save(
            AppUser(
                name = command.name.trim(),
                email = command.email.trim().lowercase(),
                passwordHash = passwordEncoder.encode(password) ?: error("Password encoder returned null"),
                role = command.role,
            ),
        )
        auditService.log(AuditAction.CREATE, created, "Created user ${created.email} with role ${created.role}")
        return created
    }

    @Transactional
    fun update(user: AppUser, command: UserCommand): AppUser {
        authService.requireAdmin()
        val id = user.id ?: error("User id is required")
        val persisted = users.findById(id).orElseThrow()
        validate(command)
        ensureUniqueEmail(command.email, id)
        persisted.name = command.name.trim()
        persisted.email = command.email.trim().lowercase()
        persisted.role = command.role
        val password = command.password
        if (!password.isNullOrBlank()) {
            persisted.passwordHash = passwordEncoder.encode(password) ?: error("Password encoder returned null")
        }
        val updated = users.save(persisted)
        auditService.log(AuditAction.UPDATE, updated, "Updated user ${updated.email} with role ${updated.role}")
        return updated
    }

    @Transactional
    fun delete(user: AppUser) {
        authService.requireAdmin()
        val current = authService.requireUser()
        val id = user.id ?: return
        require(current.id != id) { "You cannot delete your own account" }
        val persisted = users.findById(id).orElseThrow()
        users.deleteById(id)
        auditService.log(AuditAction.DELETE, persisted, "Deleted user ${persisted.email}")
    }

    private fun ensureUniqueEmail(email: String, currentId: Long?) {
        val existing = users.findByEmailIgnoreCase(email.trim())
        require(existing == null || existing.id == currentId) { "Email is already used" }
    }

    private fun validate(command: UserCommand) {
        require(command.name.isNotBlank()) { "Name is required" }
        require(command.email.isNotBlank()) { "Email is required" }
    }
}

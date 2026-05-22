package com.example.dashboard.service

import com.example.dashboard.model.AppRole
import com.example.dashboard.model.AppUser
import com.example.dashboard.repository.AppUserRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class DataInitializer(
    private val users: AppUserRepository,
    private val passwordEncoder: PasswordEncoder,
    @param:Value("\${app.admin.email}") private val adminEmail: String,
    @param:Value("\${app.admin.password}") private val adminPassword: String,
    @param:Value("\${app.user.email}") private val userEmail: String,
    @param:Value("\${app.user.password}") private val userPassword: String,
) : ApplicationRunner {
    @Transactional
    override fun run(args: ApplicationArguments) {
        upsertLoginUser("Administrator", adminEmail, adminPassword, AppRole.ADMIN)
        upsertLoginUser("Demo User", userEmail, userPassword, AppRole.USER)

        if (users.count() >= 502) {
            return
        }

        val existingEmails = users.findAll().mapTo(mutableSetOf()) { it.email.lowercase() }
        val seeded = mutableListOf<AppUser>()
        for (index in 1..500) {
            val email = "test.user.$index@example.com"
            if (email in existingEmails) {
                continue
            }
            seeded += AppUser(
                name = "Test User $index",
                email = email,
                passwordHash = passwordEncoder.encode("password$index") ?: error("Password encoder returned null"),
                role = AppRole.USER,
            )
        }
        users.saveAll(seeded)
    }

    private fun upsertLoginUser(name: String, email: String, password: String, role: AppRole) {
        val existing = users.findByEmailIgnoreCase(email)
        if (existing == null) {
            users.save(
                AppUser(
                    name = name,
                    email = email.lowercase(),
                    passwordHash = passwordEncoder.encode(password) ?: error("Password encoder returned null"),
                    role = role,
                ),
            )
        } else if (existing.role != role || existing.name != name) {
            existing.name = name
            existing.role = role
            users.save(existing)
        }
    }
}

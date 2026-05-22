package com.example.dashboard.service

import com.example.dashboard.model.AuditAction
import com.example.dashboard.model.AppUser
import com.example.dashboard.model.UserAuditLog
import com.example.dashboard.repository.UserAuditLogRepository
import org.springframework.stereotype.Service

@Service
class AuditService(
    private val auditLogs: UserAuditLogRepository,
    private val authService: AuthService,
) {
    fun log(action: AuditAction, target: AppUser, details: String) {
        val actor = authService.currentUser()
        auditLogs.save(
            UserAuditLog(
                action = action,
                actorUserId = actor?.id,
                actorEmail = actor?.email ?: "system",
                targetUserId = target.id,
                targetEmail = target.email,
                details = details.take(1000),
            ),
        )
    }
}

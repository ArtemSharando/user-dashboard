package com.example.dashboard.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "user_audit_logs")
class UserAuditLog(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var action: AuditAction = AuditAction.CREATE,

    @Column(name = "actor_user_id")
    var actorUserId: Long? = null,

    @Column(name = "actor_email", nullable = false)
    var actorEmail: String = "system",

    @Column(name = "target_user_id")
    var targetUserId: Long? = null,

    @Column(name = "target_email", nullable = false)
    var targetEmail: String = "",

    @Column(nullable = false, length = 1000)
    var details: String = "",

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),
)

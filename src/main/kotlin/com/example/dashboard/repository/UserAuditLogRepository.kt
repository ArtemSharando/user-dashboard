package com.example.dashboard.repository

import com.example.dashboard.model.UserAuditLog
import org.springframework.data.jpa.repository.JpaRepository

interface UserAuditLogRepository : JpaRepository<UserAuditLog, Long>

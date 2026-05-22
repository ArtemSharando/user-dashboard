package com.example.dashboard.repository

import com.example.dashboard.model.AppUser
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor

interface AppUserRepository : JpaRepository<AppUser, Long>, JpaSpecificationExecutor<AppUser> {
    fun findByEmailIgnoreCase(email: String): AppUser?
    fun existsByEmailIgnoreCase(email: String): Boolean
}

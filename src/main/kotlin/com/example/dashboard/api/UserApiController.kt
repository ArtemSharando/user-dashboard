package com.example.dashboard.api

import com.example.dashboard.model.AppRole
import com.example.dashboard.model.AppUser
import com.example.dashboard.service.AuthService
import com.example.dashboard.service.UserCommand
import com.example.dashboard.service.UserService
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

data class UserResponse(
    val id: Long,
    val name: String,
    val email: String,
    val role: AppRole,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class UserPageResponse(
    val content: List<UserResponse>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
)

data class CreateUserRequest(
    @field:NotBlank val name: String,
    @field:Email @field:NotBlank val email: String,
    @field:NotBlank val password: String,
    val role: AppRole = AppRole.USER,
)

data class UpdateUserRequest(
    @field:NotBlank val name: String,
    @field:Email @field:NotBlank val email: String,
    val password: String? = null,
    val role: AppRole = AppRole.USER,
)

@RestController
@RequestMapping("/api/users")
class UserApiController(
    private val userService: UserService,
    private val authService: AuthService,
) {
    @GetMapping
    fun list(
        @RequestParam(defaultValue = "") search: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "25") size: Int,
        @RequestParam(defaultValue = "name") sort: String,
        @RequestParam(defaultValue = "asc") direction: String,
    ): UserPageResponse {
        authService.requireUser()
        val pageable = PageRequest.of(
            page.coerceAtLeast(0),
            size.coerceIn(1, 100),
            Sort.by(sortDirection(direction), sortProperty(sort)),
        )
        return userService.findUsers(search, pageable).toResponse()
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateUserRequest): UserResponse =
        runServiceCall {
            userService.create(UserCommand(request.name, request.email, request.password, request.role)).toResponse()
        }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: UpdateUserRequest): UserResponse =
        runServiceCall {
            val user = AppUser(id = id)
            userService.update(user, UserCommand(request.name, request.email, request.password, request.role)).toResponse()
        }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: Long) {
        runServiceCall {
            userService.delete(AppUser(id = id))
        }
    }

    private fun <T> runServiceCall(block: () -> T): T =
        try {
            block()
        } catch (ex: IllegalArgumentException) {
            if (ex.message == "Admin role is required") {
                throw ResponseStatusException(HttpStatus.FORBIDDEN, ex.message, ex)
            }
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, ex.message, ex)
        } catch (ex: NoSuchElementException) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "User not found", ex)
        }

    private fun Page<AppUser>.toResponse() = UserPageResponse(
        content = content.map { it.toResponse() },
        page = number,
        size = size,
        totalElements = totalElements,
        totalPages = totalPages,
    )

    private fun AppUser.toResponse() = UserResponse(
        id = id ?: error("Persisted user has no id"),
        name = name,
        email = email,
        role = role,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun sortProperty(sort: String): String =
        when (sort) {
            "email" -> "email"
            "createdAt", "created_at" -> "createdAt"
            "updatedAt", "updated_at" -> "updatedAt"
            else -> "name"
        }

    private fun sortDirection(direction: String): Sort.Direction =
        if (direction.equals("desc", ignoreCase = true)) Sort.Direction.DESC else Sort.Direction.ASC
}

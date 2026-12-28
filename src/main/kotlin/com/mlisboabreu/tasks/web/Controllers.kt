package com.mlisboabreu.tasks.web

import com.mlisboabreu.tasks.domain.Task
import com.mlisboabreu.tasks.domain.TaskStatus
import com.mlisboabreu.tasks.service.AuthService
import com.mlisboabreu.tasks.service.TaskService
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
import java.time.Instant

data class RegisterRequest(
    @field:NotBlank @field:Email val email: String,
    @field:NotBlank @field:Size(min = 8, max = 72) val password: String,
)

data class LoginRequest(
    @field:NotBlank val email: String,
    @field:NotBlank val password: String,
)

data class UserResponse(val id: Long, val email: String)
data class TokenResponse(val token: String, val tokenType: String = "Bearer")

data class TaskRequest(
    @field:NotBlank @field:Size(max = 120) val title: String,
    @field:Size(max = 1000) val description: String? = null,
    val status: TaskStatus? = null,
)

data class TaskResponse(
    val id: Long,
    val title: String,
    val description: String?,
    val status: TaskStatus,
    val createdAt: Instant,
)

private fun Task.toResponse() = TaskResponse(id!!, title, description, status, createdAt)

@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody request: RegisterRequest): UserResponse {
        val user = authService.register(request.email, request.password)
        return UserResponse(user.id!!, user.email)
    }

    @PostMapping("/login")
    fun login(@Valid @RequestBody request: LoginRequest): TokenResponse =
        TokenResponse(authService.login(request.email, request.password))
}

@RestController
@RequestMapping("/api/tasks")
class TaskController(private val taskService: TaskService) {

    @GetMapping
    fun list(
        @AuthenticationPrincipal userId: Long,
        @RequestParam(required = false) status: TaskStatus?,
    ): List<TaskResponse> = taskService.list(userId, status).map { it.toResponse() }

    @GetMapping("/{id}")
    fun get(@AuthenticationPrincipal userId: Long, @PathVariable id: Long): TaskResponse =
        taskService.get(userId, id).toResponse()

    @PostMapping
    fun create(
        @AuthenticationPrincipal userId: Long,
        @Valid @RequestBody request: TaskRequest,
    ): ResponseEntity<TaskResponse> {
        val task = taskService.create(userId, request.title, request.description, request.status)
        return ResponseEntity.status(HttpStatus.CREATED).body(task.toResponse())
    }

    @PutMapping("/{id}")
    fun update(
        @AuthenticationPrincipal userId: Long,
        @PathVariable id: Long,
        @Valid @RequestBody request: TaskRequest,
    ): TaskResponse =
        taskService.update(userId, id, request.title, request.description, request.status).toResponse()

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@AuthenticationPrincipal userId: Long, @PathVariable id: Long) =
        taskService.delete(userId, id)
}

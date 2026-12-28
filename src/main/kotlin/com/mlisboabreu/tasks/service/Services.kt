package com.mlisboabreu.tasks.service

import com.mlisboabreu.tasks.domain.Task
import com.mlisboabreu.tasks.domain.TaskRepository
import com.mlisboabreu.tasks.domain.TaskStatus
import com.mlisboabreu.tasks.domain.User
import com.mlisboabreu.tasks.domain.UserRepository
import com.mlisboabreu.tasks.security.JwtService
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

class NotFoundException(message: String) : RuntimeException(message)
class EmailAlreadyUsedException(email: String) : RuntimeException("Email already registered: $email")
class InvalidCredentialsException : RuntimeException("Invalid email or password")

@Service
class AuthService(
    private val users: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtService: JwtService,
) {
    @Transactional
    fun register(email: String, password: String): User {
        val normalized = email.trim().lowercase()
        if (users.existsByEmail(normalized)) throw EmailAlreadyUsedException(normalized)
        return users.save(User(email = normalized, passwordHash = passwordEncoder.encode(password)!!))
    }

    fun login(email: String, password: String): String {
        val user = users.findByEmail(email.trim().lowercase()) ?: throw InvalidCredentialsException()
        if (!passwordEncoder.matches(password, user.passwordHash)) throw InvalidCredentialsException()
        return jwtService.generate(user.id!!, user.email)
    }
}

@Service
class TaskService(
    private val tasks: TaskRepository,
    private val users: UserRepository,
) {
    fun list(ownerId: Long, status: TaskStatus?): List<Task> =
        if (status == null) tasks.findByOwnerIdOrderByIdAsc(ownerId)
        else tasks.findByOwnerIdAndStatusOrderByIdAsc(ownerId, status)

    fun get(ownerId: Long, id: Long): Task = findOwned(ownerId, id)

    @Transactional
    fun create(ownerId: Long, title: String, description: String?, status: TaskStatus?): Task {
        val owner = users.findById(ownerId).orElseThrow { NotFoundException("User not found") }
        return tasks.save(Task(title = title, description = description, status = status ?: TaskStatus.TODO, owner = owner))
    }

    @Transactional
    fun update(ownerId: Long, id: Long, title: String, description: String?, status: TaskStatus?): Task {
        val task = findOwned(ownerId, id)
        task.title = title
        task.description = description
        if (status != null) task.status = status
        return task
    }

    @Transactional
    fun delete(ownerId: Long, id: Long) {
        tasks.delete(findOwned(ownerId, id))
    }

    // A task that belongs to another user is reported as "not found" so ids are not leaked.
    private fun findOwned(ownerId: Long, id: Long): Task =
        tasks.findByIdAndOwnerId(id, ownerId) ?: throw NotFoundException("Task $id not found")
}

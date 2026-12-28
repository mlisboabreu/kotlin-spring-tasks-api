package com.mlisboabreu.tasks

import com.mlisboabreu.tasks.domain.Task
import com.mlisboabreu.tasks.domain.TaskRepository
import com.mlisboabreu.tasks.domain.TaskStatus
import com.mlisboabreu.tasks.domain.User
import com.mlisboabreu.tasks.domain.UserRepository
import com.mlisboabreu.tasks.service.NotFoundException
import com.mlisboabreu.tasks.service.TaskService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.Optional

class TaskServiceTest {
    private val tasks = mockk<TaskRepository>()
    private val users = mockk<UserRepository>()
    private val service = TaskService(tasks, users)
    private val owner = User(email = "a@b.com", passwordHash = "x", id = 1L)

    @Test
    fun `list without status returns every task of the owner`() {
        val all = listOf(Task(title = "one", owner = owner, id = 1L))
        every { tasks.findByOwnerIdOrderByIdAsc(1L) } returns all
        assertEquals(all, service.list(1L, null))
    }

    @Test
    fun `list with status filters in the repository`() {
        every { tasks.findByOwnerIdAndStatusOrderByIdAsc(1L, TaskStatus.DONE) } returns emptyList()
        assertEquals(emptyList<Task>(), service.list(1L, TaskStatus.DONE))
    }

    @Test
    fun `create defaults the status to TODO`() {
        every { users.findById(1L) } returns Optional.of(owner)
        every { tasks.save(any()) } answers { firstArg() }
        val created = service.create(1L, "write tests", null, null)
        assertEquals(TaskStatus.TODO, created.status)
    }

    @Test
    fun `get of a task from another user is not found`() {
        every { tasks.findByIdAndOwnerId(5L, 1L) } returns null
        assertThrows<NotFoundException> { service.get(1L, 5L) }
    }

    @Test
    fun `delete removes the task only when it is owned`() {
        val task = Task(title = "x", owner = owner, id = 5L)
        every { tasks.findByIdAndOwnerId(5L, 1L) } returns task
        every { tasks.delete(task) } returns Unit
        service.delete(1L, 5L)
        verify(exactly = 1) { tasks.delete(task) }
    }
}

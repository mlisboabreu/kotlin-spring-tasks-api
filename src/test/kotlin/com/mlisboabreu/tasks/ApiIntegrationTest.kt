package com.mlisboabreu.tasks

import com.fasterxml.jackson.databind.ObjectMapper
import com.mlisboabreu.tasks.domain.TaskRepository
import com.mlisboabreu.tasks.domain.UserRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val mapper: ObjectMapper,
    @Autowired private val tasks: TaskRepository,
    @Autowired private val users: UserRepository,
) {
    @BeforeEach
    fun clean() {
        tasks.deleteAll()
        users.deleteAll()
    }

    private fun register(email: String, password: String = "password123") =
        mockMvc.post("/api/auth/register") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password"}"""
        }

    private fun tokenFor(email: String, password: String = "password123"): String {
        register(email, password)
        val body = mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"$email","password":"$password"}"""
        }.andReturn().response.contentAsString
        return mapper.readTree(body)["token"].asText()
    }

    private fun createTask(token: String, title: String): Long {
        val body = mockMvc.post("/api/tasks") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"$title"}"""
        }.andReturn().response.contentAsString
        return mapper.readTree(body)["id"].asLong()
    }

    @Test
    fun `register then login returns a token`() {
        register("ana@example.com").andExpect { status { isCreated() } }
        val token = tokenFor("bia@example.com")
        assertNotNull(token)
    }

    @Test
    fun `duplicate email returns 409`() {
        register("ana@example.com")
        register("ana@example.com").andExpect { status { isConflict() } }
    }

    @Test
    fun `invalid payload returns 400`() {
        register("not-an-email", "short").andExpect { status { isBadRequest() } }
    }

    @Test
    fun `wrong password returns 401`() {
        register("ana@example.com")
        mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"ana@example.com","password":"wrong-password"}"""
        }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `tasks require a valid token`() {
        mockMvc.get("/api/tasks").andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/tasks") { header("Authorization", "Bearer garbage") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `task crud with status filter`() {
        val token = tokenFor("ana@example.com")
        val id = createTask(token, "learn kotlin")

        mockMvc.put("/api/tasks/$id") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"learn kotlin","description":"coroutines too","status":"DONE"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.status") { value("DONE") }
        }

        val done = mockMvc.get("/api/tasks?status=DONE") { header("Authorization", "Bearer $token") }
            .andReturn().response.contentAsString
        assertEquals(1, mapper.readTree(done).size())
        val todo = mockMvc.get("/api/tasks?status=TODO") { header("Authorization", "Bearer $token") }
            .andReturn().response.contentAsString
        assertEquals(0, mapper.readTree(todo).size())

        mockMvc.delete("/api/tasks/$id") { header("Authorization", "Bearer $token") }
            .andExpect { status { isNoContent() } }
        mockMvc.get("/api/tasks/$id") { header("Authorization", "Bearer $token") }
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `a user cannot see or change tasks of another user`() {
        val ana = tokenFor("ana@example.com")
        val bia = tokenFor("bia@example.com")
        val anaTask = createTask(ana, "private task")

        mockMvc.get("/api/tasks/$anaTask") { header("Authorization", "Bearer $bia") }
            .andExpect { status { isNotFound() } }
        mockMvc.delete("/api/tasks/$anaTask") { header("Authorization", "Bearer $bia") }
            .andExpect { status { isNotFound() } }
        val list = mockMvc.get("/api/tasks") { header("Authorization", "Bearer $bia") }
            .andReturn().response.contentAsString
        assertEquals(0, mapper.readTree(list).size())
    }

    @Test
    fun `health endpoint is public`() {
        mockMvc.get("/actuator/health").andExpect { status { isOk() } }
    }
}

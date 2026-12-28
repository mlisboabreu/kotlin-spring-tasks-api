package com.mlisboabreu.tasks

import com.mlisboabreu.tasks.security.JwtService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class JwtServiceTest {
    private val secret = "unit-test-secret-unit-test-secret-1234"

    @Test
    fun `token round trip returns the same user id`() {
        val service = JwtService(secret, 60)
        val token = service.generate(42L, "a@b.com")
        assertEquals(42L, service.parseUserId(token))
    }

    @Test
    fun `expired token is rejected`() {
        val service = JwtService(secret, -1)
        assertNull(service.parseUserId(service.generate(1L, "a@b.com")))
    }

    @Test
    fun `token signed with another secret is rejected`() {
        val token = JwtService("another-secret-another-secret-another-1", 60).generate(1L, "a@b.com")
        assertNull(JwtService(secret, 60).parseUserId(token))
    }

    @Test
    fun `garbage token is rejected`() {
        assertNull(JwtService(secret, 60).parseUserId("not-a-jwt"))
    }
}

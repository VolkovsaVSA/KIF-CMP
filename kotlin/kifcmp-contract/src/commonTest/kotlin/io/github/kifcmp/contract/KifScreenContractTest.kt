package io.github.kifcmp.contract

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KifScreenContractTest {
    private object Login : KifScreenContract("login") {
        val email = id("email")
        val title = exactId("TITLE")
    }

    private object Custom : KifScreenContract("custom", idPrefix = "CUSTOM_") {
        val button = id("BUTTON")
    }

    @Test
    fun idUsesScreenPrefix() {
        assertEquals("login.email", Login.email.value)
        assertEquals("TITLE", Login.title.value)
        assertEquals(listOf(Login.email, Login.title), Login.allIds)
    }

    @Test
    fun customPrefix() {
        assertEquals("CUSTOM_BUTTON", Custom.button.value)
    }

    @Test
    fun duplicateIdFails() {
        assertFailsWith<IllegalStateException> {
            object : KifScreenContract("dup") {
                val a = id("a")
                val b = id("a")
            }
        }
    }
}

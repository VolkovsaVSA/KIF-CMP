package io.github.kifcmp.gradle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KotlinContractParserTest {
    private val source = """
        package com.example

        import io.github.kifcmp.contract.KifScreenContract

        /** Login screen. { braces in comments are ignored } */
        object LoginContract : KifScreenContract("login") {
            val email = id("email")
            val password: KifId = id("password") // trailing comment
            val legacy = exactId("TITLE_TEXT")
            private fun helper() { val ignored = id("not-a-field") }
        }

        object Prefixed : KifScreenContract(screenName = "settings", idPrefix = "SETTINGS_") {
            val save = id("SAVE")
        }

        class AppiumTags {
            object LoginTags {
                const val SIGN_IN_BUTTON: String = "SIGN_IN_BUTTON"
                const val TEMPLATE = "has {brace} and \"quote\""
            }
            object Empty {
                val notConst = "skip"
            }
        }

        data class Model(val id: String = "x")
        object AfterDataClass {
            const val VALUE = "after"
        }

        object NoBody
        fun helper() {
            val local = KifId("local")
        }
    """.trimIndent()

    @Test
    fun parsesBothStyles() {
        val nodes = KotlinContractParser.parse(source)
        val login = nodes.single { it.name == "LoginContract" }
        assertEquals(
            listOf("email" to "login.email", "password" to "login.password", "legacy" to "TITLE_TEXT"),
            login.ids,
        )
        assertEquals(listOf("save" to "SETTINGS_SAVE"), nodes.single { it.name == "Prefixed" }.ids)

        val tags = nodes.single { it.name == "AppiumTags" }.children.single { it.name == "LoginTags" }
        assertEquals(
            listOf("SIGN_IN_BUTTON" to "SIGN_IN_BUTTON", "TEMPLATE" to "has {brace} and \"quote\""),
            tags.ids,
        )
        assertEquals(listOf("VALUE" to "after"), nodes.single { it.name == "AfterDataClass" }.ids)
        assertTrue(nodes.none { it.name == "NoBody" || it.name == "Model" }, nodes.toString())
    }

    @Test
    fun writesSwiftEnums() {
        val swift = SwiftContractWriter.write("KifContracts", "", KotlinContractParser.parse(source), listOf("Login.kt"))
        assertTrue("static let email = KifId(\"login.email\")" in swift, swift)
        assertTrue("enum AppiumTags {" in swift, swift)
        assertTrue("static let TEMPLATE = KifId(\"has {brace} and \\\"quote\\\"\")" in swift, swift)
        assertTrue("enum Empty" !in swift, swift)

        val plain = SwiftContractWriter.write(
            "ScreenIds", "public", KotlinContractParser.parse(source), emptyList(), SwiftContractWriter.IdType.String,
        )
        assertTrue("public static let email = \"login.email\"" in plain, plain)
        assertTrue("import KIFCMPCore" !in plain, plain)
    }
}

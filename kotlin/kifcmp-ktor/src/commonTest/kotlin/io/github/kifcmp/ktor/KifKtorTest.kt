package io.github.kifcmp.ktor

import io.github.kifcmp.core.fakes.KifNetworkStub
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KifKtorTest {
    @Test
    fun routesRequestsThroughStub() = runTest {
        val stub = KifNetworkStub()
        stub.on("POST", "/api/login") { request ->
            KifNetworkStub.Response(body = """{"echo":${request.body}}""")
        }
        val client = HttpClient(stub.asMockEngine())

        val ok = client.post("https://example.test/api/login") { setBody("\"ann\"") }
        val missing = client.post("https://example.test/api/other")

        assertEquals("""{"echo":"ann"}""", ok.bodyAsText())
        assertEquals(599, missing.status.value)
        assertEquals(listOf("/api/login", "/api/other"), stub.requests.map { it.path })
    }
}

package io.github.kifcmp.ktor

import io.github.kifcmp.core.fakes.KifNetworkStub
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.delay

/**
 * Ktor engine that answers from the stub. Give it to the `HttpClient` the screen uses:
 * `HttpClient(stub.asMockEngine()) { install(ContentNegotiation) { json() } }`.
 */
public fun KifNetworkStub.asMockEngine(): MockEngine = MockEngine { request ->
    val body = request.body.toByteArray().decodeToString().ifEmpty { null }
    val response = handle(
        KifNetworkStub.Request(
            method = request.method.value,
            url = request.url.toString(),
            path = request.url.encodedPath,
            headers = request.headers.entries().associate { (name, values) -> name to values.joinToString(",") },
            body = body,
        ),
    )
    if (response.delay.isPositive()) delay(response.delay)
    respond(
        content = response.body,
        status = HttpStatusCode.fromValue(response.status),
        headers = headersOf(*response.headers.map { (name, value) -> name to listOf(value) }.toTypedArray()),
    )
}

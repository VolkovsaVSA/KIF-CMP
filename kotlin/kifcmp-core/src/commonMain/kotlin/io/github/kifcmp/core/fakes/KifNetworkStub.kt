package io.github.kifcmp.core.fakes

import kotlin.time.Duration

/**
 * Client-independent table of stubbed HTTP responses.
 *
 * Adapters turn it into a transport of a concrete client: `kifcmp-ktor` for Ktor, the Swift
 * `KifNetworkStub` for URLSession. Unmatched requests get [unmatchedStatus] and are recorded, so
 * a test never reaches a real server.
 */
public class KifNetworkStub(public val unmatchedStatus: Int = 599) {
    public data class Request(
        val method: String,
        val url: String,
        val path: String,
        val headers: Map<String, String> = emptyMap(),
        val body: String? = null,
    )

    public data class Response(
        val status: Int = 200,
        val body: String = "",
        val headers: Map<String, String> = mapOf("Content-Type" to "application/json"),
        val delay: Duration = Duration.ZERO,
    )

    private class Route(val method: String, val path: Regex, val respond: (Request) -> Response)

    private val routes = mutableListOf<Route>()
    private val received = mutableListOf<Request>()

    public val requests: List<Request> get() = received.toList()

    /**
     * Adds a route. [pathPattern] is a regular expression matched against the whole URL path;
     * later routes win over earlier ones, so a test can redefine a default route.
     */
    public fun on(method: String, pathPattern: String, respond: (Request) -> Response) {
        routes += Route(method.uppercase(), Regex(pathPattern), respond)
    }

    public fun handle(request: Request): Response {
        received += request
        val route = routes.lastOrNull { it.method == request.method.uppercase() && it.path.matches(request.path) }
        return route?.respond?.invoke(request)
            ?: Response(status = unmatchedStatus, body = "KifNetworkStub: no route for ${request.method} ${request.path}")
    }
}

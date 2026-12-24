package io.github.kifcmp.sample.login

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlin.time.Clock

/** Everything the login screen talks to: network, storage, time and navigation. */
class LoginDependencies(
    val api: AuthApi,
    val session: SessionStore,
    val clock: Clock,
    val navigator: LoginNavigator,
)

interface AuthApi {
    suspend fun login(email: String, password: String): AuthResult
}

sealed interface AuthResult {
    data class Success(val name: String, val token: String) : AuthResult
    data object InvalidCredentials : AuthResult
    data class Failure(val reason: String) : AuthResult
}

interface SessionStore {
    var token: String?
}

interface LoginNavigator {
    fun openHome(userName: String)
}

class KtorAuthApi(private val client: HttpClient, private val baseUrl: String) : AuthApi {
    override suspend fun login(email: String, password: String): AuthResult = try {
        val response = client.post("$baseUrl/api/login") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"$email","password":"$password"}""")
        }
        when (response.status.value) {
            200 -> {
                val body = response.bodyAsText()
                AuthResult.Success(name = body.jsonField("name"), token = body.jsonField("token"))
            }
            401 -> AuthResult.InvalidCredentials
            else -> AuthResult.Failure("HTTP ${response.status.value}")
        }
    } catch (e: Exception) {
        AuthResult.Failure(e.message ?: "network error")
    }

    private fun String.jsonField(name: String): String =
        Regex(""""$name"\s*:\s*"([^"]*)"""").find(this)?.groupValues?.get(1).orEmpty()
}

sealed interface LoginOutcome {
    data class SignedIn(val greeting: String, val signedInAt: String) : LoginOutcome
    data class Error(val message: String) : LoginOutcome
}

/** Login logic shared by the Compose screen and the Android View screen. */
suspend fun LoginDependencies.signIn(email: String, password: String, rememberMe: Boolean): LoginOutcome =
    when (val result = api.login(email, password)) {
        is AuthResult.Success -> {
            if (rememberMe) session.token = result.token
            navigator.openHome(result.name)
            LoginOutcome.SignedIn(greeting = "Welcome, ${result.name}", signedInAt = "Signed in at ${clock.now()}")
        }
        AuthResult.InvalidCredentials -> LoginOutcome.Error("Wrong email or password")
        is AuthResult.Failure -> LoginOutcome.Error("Network error")
    }

package io.github.kifcmp.sample.login

import io.github.kifcmp.core.fakes.KifInMemoryStore
import io.github.kifcmp.core.fakes.KifNetworkStub
import io.github.kifcmp.core.fakes.KifRecordingNavigator
import io.github.kifcmp.core.fakes.KifTestClock
import io.github.kifcmp.ktor.asMockEngine
import io.ktor.client.HttpClient

/** Fakes for the four kinds of dependencies: network, storage, time and navigation. */
class LoginTestFixture {
    val network = KifNetworkStub().apply {
        on("POST", "/api/login") { request ->
            if (request.body.orEmpty().contains("\"password\":\"secret\"")) {
                KifNetworkStub.Response(body = """{"name":"Ann","token":"token-1"}""")
            } else {
                KifNetworkStub.Response(status = 401)
            }
        }
    }
    val storage = KifInMemoryStore()
    val clock = KifTestClock()
    val navigation = KifRecordingNavigator<String>()

    val dependencies = LoginDependencies(
        api = KtorAuthApi(HttpClient(network.asMockEngine()), baseUrl = "https://api.example.test"),
        session = object : SessionStore {
            override var token: String?
                get() = storage.value("token")
                set(value) {
                    storage["token"] = value
                }
        },
        clock = clock,
        navigator = object : LoginNavigator {
            override fun openHome(userName: String) = navigation.record("home/$userName")
        },
    )
}

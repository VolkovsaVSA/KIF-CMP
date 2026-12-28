package io.github.kifcmp.sample.views

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.kifcmp.core.fakes.KifInMemoryStore
import io.github.kifcmp.core.fakes.KifNetworkStub
import io.github.kifcmp.core.fakes.KifRecordingNavigator
import io.github.kifcmp.core.fakes.KifTestClock
import io.github.kifcmp.espresso.runKifViewTest
import io.github.kifcmp.ktor.asMockEngine
import io.github.kifcmp.sample.login.KtorAuthApi
import io.github.kifcmp.sample.login.LoginDependencies
import io.github.kifcmp.sample.login.LoginNavigator
import io.github.kifcmp.sample.login.SessionStore
import io.github.kifcmp.sample.contract.LoginContract
import io.github.kifcmp.sample.robots.LoginRobot
import io.ktor.client.HttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import org.junit.runner.RunWith

/**
 * The same robot as the Compose test, against an Android View screen.
 * `connectedDebugAndroidTest` runs it on a device, `testDebugUnitTest` under Robolectric.
 */
@RunWith(AndroidJUnit4::class)
class LoginActivityTest {
    private val network = KifNetworkStub().apply {
        on("POST", "/api/login") { request ->
            if (request.body.orEmpty().contains("\"password\":\"secret\"")) {
                KifNetworkStub.Response(body = """{"name":"Ann","token":"token-1"}""")
            } else {
                KifNetworkStub.Response(status = 401)
            }
        }
    }
    private val storage = KifInMemoryStore()
    private val navigation = KifRecordingNavigator<String>()
    private val fakes = LoginDependencies(
        api = KtorAuthApi(HttpClient(network.asMockEngine()), baseUrl = "https://api.example.test"),
        session = object : SessionStore {
            override var token: String?
                get() = storage.value("token")
                set(value) {
                    storage["token"] = value
                }
        },
        clock = KifTestClock(),
        navigator = object : LoginNavigator {
            override fun openHome(userName: String) = navigation.record("home/$userName")
        },
    )

    @Test
    fun signsInWithRememberMe() = runKifViewTest<LoginActivity>(
        overrides = {
            replace("SampleServices.login", get = { SampleServices.login }, set = { SampleServices.login = it }, value = fakes)
        },
    ) {
        LoginRobot(driver)
            .assertShown()
            .enterCredentials("ann@example.test", "secret")
            .toggleRememberMe()
            .assertRememberMe(true)
            .submit()
            .assertGreeting("Ann")
            .assertSignedInAt("2024-01-01T00:00:00Z")

        driver.waitUntil("navigation to home") { navigation.last == "home/Ann" }
        assertEquals("token-1", storage["token"])
    }

    @Test
    fun showsErrorForWrongPassword() = runKifViewTest<LoginActivity>(
        overrides = {
            replace("SampleServices.login", get = { SampleServices.login }, set = { SampleServices.login = it }, value = fakes)
        },
    ) {
        LoginRobot(driver)
            .enterCredentials("ann@example.test", "wrong")
            .submit()
            .assertError("Wrong email or password")
    }

    @Test
    fun submitButtonHasSizeAndAppearsInTime() = runKifViewTest<LoginActivity>(
        overrides = {
            replace("SampleServices.login", get = { SampleServices.login }, set = { SampleServices.login = it }, value = fakes)
        },
    ) {
        driver.assertAppearsWithin(LoginContract.submit, limit = 5.seconds)
        val frame = driver.frame(LoginContract.submit)
        assertTrue(frame.width > 0f)
        assertTrue(frame.height > 0f)
        driver.assertSize(LoginContract.submit, width = frame.width, height = frame.height)
        driver.assertPosition(LoginContract.submit, x = frame.x, y = frame.y)
    }
}

package io.github.kifcmp.sample.login

import io.github.kifcmp.compose.KifTestCase
import io.github.kifcmp.compose.runKifComposeTest
import io.github.kifcmp.koin.koin
import io.github.kifcmp.sample.contract.LoginContract
import io.github.kifcmp.sample.robots.LoginRobot
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/** Runs on the iOS simulator, on Android under Robolectric and on an Android device. */
class LoginScreenTest : KifTestCase() {
    private val fixture = LoginTestFixture()

    @Test
    fun signsInRemembersTokenAndOpensHome() = runKifComposeTest {
        setContent { LoginScreen(fixture.dependencies) }

        LoginRobot(driver)
            .assertShown()
            .enterCredentials("ann@example.test", "secret")
            .toggleRememberMe()
            .assertRememberMe(true)
            .submit()
            .assertGreeting("Ann")
            .assertSignedInAt("2024-01-01T00:00:00Z")

        driver.waitUntil("navigation to home") { fixture.navigation.last == "home/Ann" }
        assertEquals("token-1", fixture.storage["token"])
        assertEquals(listOf("/api/login"), fixture.network.requests.map { it.path })
    }

    @Test
    fun showsErrorForWrongPassword() = runKifComposeTest {
        setContent { LoginScreen(fixture.dependencies) }

        LoginRobot(driver)
            .enterCredentials("ann@example.test", "wrong")
            .submit()
            .assertError("Wrong email or password")

        assertNull(fixture.storage["token"])
        assertEquals(emptyList(), fixture.navigation.events)
    }

    @Test
    fun takesDependenciesFromKoin() = runKifComposeTest(
        overrides = { koin(module { single { fixture.dependencies } }) },
    ) {
        setContent { LoginRoute() }

        LoginRobot(driver)
            .enterCredentials("ann@example.test", "secret")
            .submit()
            .assertGreeting("Ann")
    }

    @Test
    fun submitButtonHasSizeAndAppearsInTime() = runKifComposeTest {
        setContent { LoginScreen(fixture.dependencies) }

        driver.assertAppearsWithin(LoginContract.submit, limit = 5.seconds)
        val frame = driver.frame(LoginContract.submit)
        assertTrue(frame.width > 0f)
        assertTrue(frame.height > 0f)
        driver.assertSize(LoginContract.submit, width = frame.width, height = frame.height)
        driver.assertPosition(LoginContract.submit, x = frame.x, y = frame.y)
    }
}

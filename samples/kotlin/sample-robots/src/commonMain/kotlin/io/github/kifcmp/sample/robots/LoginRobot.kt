package io.github.kifcmp.sample.robots

import io.github.kifcmp.core.KifDriver
import io.github.kifcmp.core.KifRobot
import io.github.kifcmp.sample.contract.LoginContract

/** Login scenario steps. The same robot drives the Compose screen and the Android View screen. */
class LoginRobot(driver: KifDriver) : KifRobot<LoginContract>(driver, LoginContract) {
    fun assertShown() = apply {
        driver.assertVisible(screen.email)
        driver.assertEnabled(screen.submit, enabled = false)
    }

    fun enterCredentials(email: String, password: String) = apply {
        driver.typeText(screen.email, email)
        driver.typeText(screen.password, password)
        driver.assertEnabled(screen.submit)
    }

    fun toggleRememberMe() = apply { driver.tap(screen.rememberMe) }

    fun assertRememberMe(enabled: Boolean) = apply { driver.assertChecked(screen.rememberMe, enabled) }

    fun submit() = apply { driver.tap(screen.submit) }

    fun assertGreeting(name: String) = apply { driver.assertTextEquals(screen.greeting, "Welcome, $name") }

    fun assertSignedInAt(text: String) = apply { driver.assertTextEquals(screen.signedInAt, "Signed in at $text") }

    fun assertError(text: String) = apply {
        driver.assertTextEquals(screen.error, text)
        driver.assertNotVisible(screen.greeting)
    }
}

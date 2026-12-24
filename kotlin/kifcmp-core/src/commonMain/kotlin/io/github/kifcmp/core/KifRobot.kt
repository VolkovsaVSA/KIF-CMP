package io.github.kifcmp.core

import io.github.kifcmp.contract.KifScreenContract

/**
 * Base class of a screen robot: scenario steps ("log in", "accept terms") built from driver
 * actions on the identifiers of one [KifScreenContract].
 *
 * A robot depends only on [KifDriver], so the same robot runs against Compose on Android, Compose
 * on iOS and, through the Espresso driver, Android Views that use the same identifiers.
 *
 * ```
 * class LoginRobot(driver: KifDriver) : KifRobot<LoginContract>(driver, LoginContract) {
 *     fun logIn(email: String, password: String) = apply {
 *         driver.typeText(screen.email, email)
 *         driver.typeText(screen.password, password)
 *         driver.tap(screen.submit)
 *     }
 * }
 * ```
 */
public abstract class KifRobot<C : KifScreenContract>(
    protected val driver: KifDriver,
    protected val screen: C,
)

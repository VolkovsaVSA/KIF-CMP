package io.github.kifcmp.sample.views

import io.github.kifcmp.sample.login.AuthApi
import io.github.kifcmp.sample.login.AuthResult
import io.github.kifcmp.sample.login.LoginDependencies
import io.github.kifcmp.sample.login.LoginNavigator
import io.github.kifcmp.sample.login.SessionStore
import kotlin.time.Clock

/** Service locator of the sample app. Tests swap [login] with `KifOverrides.replace`. */
object SampleServices {
    var login: LoginDependencies = LoginDependencies(
        api = object : AuthApi {
            override suspend fun login(email: String, password: String) =
                if (password == "demo") AuthResult.Success("Demo", "demo-token") else AuthResult.InvalidCredentials
        },
        session = object : SessionStore {
            override var token: String? = null
        },
        clock = Clock.System,
        navigator = object : LoginNavigator {
            override fun openHome(userName: String) = Unit
        },
    )
}

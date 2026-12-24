package io.github.kifcmp.sample.contract

import io.github.kifcmp.contract.KifScreenContract

/** Identifiers of the sample login screen, implemented in Compose, Android Views, UIKit and SwiftUI. */
object LoginContract : KifScreenContract("login") {
    val email = id("email")
    val password = id("password")
    val rememberMe = id("rememberMe")
    val submit = id("submit")
    val greeting = id("greeting")
    val signedInAt = id("signedInAt")
    val error = id("error")
}

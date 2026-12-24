//
// LoginRobot.swift
// KifSampleAppTests
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIFCMPCore

/// Swift twin of the Kotlin `LoginRobot`: same steps, same identifiers (generated KifContracts).
final class LoginRobot: KifRobot {
    private typealias Screen = KifContracts.LoginContract

    @discardableResult
    func assertShown() throws -> Self {
        try driver.assertVisible(Screen.email)
        try driver.assertEnabled(Screen.submit, false)
        return self
    }

    @discardableResult
    func enterCredentials(email: String, password: String) throws -> Self {
        try driver.typeText(email, into: Screen.email)
        try driver.typeText(password, into: Screen.password)
        try driver.assertEnabled(Screen.submit)
        return self
    }

    @discardableResult
    func toggleRememberMe() throws -> Self {
        try driver.tap(Screen.rememberMe)
        return self
    }

    @discardableResult
    func assertRememberMe(_ enabled: Bool) throws -> Self {
        try driver.assertChecked(Screen.rememberMe, enabled)
        return self
    }

    @discardableResult
    func submit() throws -> Self {
        try driver.tap(Screen.submit)
        return self
    }

    @discardableResult
    func assertGreeting(_ name: String) throws -> Self {
        try driver.assertTextEquals(Screen.greeting, "Welcome, \(name)")
        return self
    }

    @discardableResult
    func assertSignedInAt(_ text: String) throws -> Self {
        try driver.assertTextEquals(Screen.signedInAt, "Signed in at \(text)")
        return self
    }

    @discardableResult
    func assertError(_ text: String) throws -> Self {
        try driver.assertTextEquals(Screen.error, text)
        try driver.assertNotVisible(Screen.greeting)
        return self
    }
}

//
// UIKitLoginTests.swift
// KifSampleAppTests
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIFCMPUIKit
@testable import KifSampleApp
import XCTest

final class UIKitLoginTests: KifTestCase {
    private let fixture = LoginFixture()

    func testSignsInRemembersTokenAndOpensHome() throws {
        try show(UIKitLoginViewController(dependencies: fixture.dependencies))

        try LoginRobot(driver: driver)
            .assertShown()
            .enterCredentials(email: "ann@example.test", password: "secret")
            .toggleRememberMe()
            .assertRememberMe(true)
            .submit()
            .assertGreeting("Ann")
            .assertSignedInAt("2024-01-01T00:00:00Z")

        try driver.waitUntil("navigation to home") { fixture.navigation.last == "home/Ann" }
        XCTAssertEqual(fixture.storage.value("token", as: String.self), "token-1")
        XCTAssertEqual(fixture.network.requests.map(\.path), ["/api/login"])
    }

    func testShowsErrorForWrongPassword() throws {
        try show(UIKitLoginViewController(dependencies: fixture.dependencies))

        try LoginRobot(driver: driver)
            .enterCredentials(email: "ann@example.test", password: "wrong")
            .submit()
            .assertError("Wrong email or password")

        XCTAssertNil(fixture.storage["token"])
        XCTAssertEqual(fixture.navigation.events, [])
    }

    func testReplaceAndClearText() throws {
        try show(UIKitLoginViewController(dependencies: fixture.dependencies))
        let email = KifContracts.LoginContract.email

        try driver.typeText("first@example.test", into: email)
        try driver.replaceText("second@example.test", in: email)
        try driver.assertTextEquals(email, "second@example.test")
        try driver.clearText(in: email)
        try driver.assertEnabled(KifContracts.LoginContract.submit, false)
    }
}

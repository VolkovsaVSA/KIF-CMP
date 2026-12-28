//
// SwiftUILoginTests.swift
// KifSampleAppTests
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIFCMPSwiftUI
@testable import KifSampleApp
import XCTest

final class SwiftUILoginTests: KifTestCase {
    private let fixture = LoginFixture()

    func testSignsInRemembersTokenAndOpensHome() throws {
        try show(SwiftUILoginView(dependencies: fixture.dependencies))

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
    }

    func testShowsErrorForWrongPassword() throws {
        try show(SwiftUILoginView(dependencies: fixture.dependencies))

        try LoginRobot(driver: driver)
            .enterCredentials(email: "ann@example.test", password: "wrong")
            .submit()
            .assertError("Wrong email or password")
    }

    func testListRowTapFillsEmail() throws {
        try show(SwiftUILoginView(dependencies: fixture.dependencies))

        try driver.tap(KifId("login.recentAccount.bob@example.test"))
        try driver.assertTextEquals(LoginKifIds.email, "bob@example.test")
    }

    func testSubmitButtonSizeAndAppearance() throws {
        try show(SwiftUILoginView(dependencies: fixture.dependencies))

        try driver.assertAppearsWithin(LoginKifIds.submit, 5)
        let frame = try driver.frame(LoginKifIds.submit)
        XCTAssertGreaterThan(frame.width, 0)
        XCTAssertGreaterThan(frame.height, 0)
        try driver.assertSize(LoginKifIds.submit, width: frame.width, height: frame.height)
        try driver.assertPosition(LoginKifIds.submit, x: frame.x, y: frame.y)
    }

    func testSwipeActionThroughAccessibilityHook() throws {
        try show(SwiftUILoginView(dependencies: fixture.dependencies))
        let row = KifId("login.recentAccount.ann@example.test")

        try driver.performAccessibilityAction(named: "Forget", on: row)
        try driver.assertNotVisible(row)
        try driver.assertVisible(KifId("login.recentAccount.bob@example.test"))
    }
}

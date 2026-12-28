//
// CookbookTests.swift
// KifSampleAppTests
//
// Created by Sergei Volkov on 26.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIFCMPSwiftUI
@testable import KifSampleApp
import SwiftUI
import XCTest

private enum Ids {
    static let open: KifId = "cookbook.open"
    static let sheetTitle: KifId = "cookbook.sheetTitle"
    static let close: KifId = "cookbook.close"
    static let details: KifId = "cookbook.details"
    static let detailsTitle: KifId = "cookbook.detailsTitle"
    static func row(_ id: Int) -> KifId { KifId("cookbook.row.\(id)") }
}

private enum PlainIds {
    static let submit = "login.submit"
}

/// Recipes of docs/WRITING_TESTS.md. Every snippet of the Swift part of the guide is run here.
final class CookbookTests: KifTestCase {
    /// Timeout of every command in this class.
    override var wait: KifWait { KifWait(timeout: 3) }

    func testSheetOpensAndCloses() throws {
        try show(SheetScreen())

        try driver.tap(Ids.open)
        try driver.assertTextEquals(Ids.sheetTitle, "Sheet")
        try driver.tap(Ids.close)
        try driver.assertNotVisible(Ids.sheetTitle)
    }

    /// Swift-only project: identifiers are plain strings, without Kotlin and generated files.
    func testPlainStringIdentifiers() throws {
        try show(Button("Sign in") {}.accessibilityIdentifier(PlainIds.submit))

        try driver.tap(KifId(PlainIds.submit))
        try driver.tap("login.submit")
        try driver.assertTextEquals("login.submit", "Sign in")
    }

    func testNavigationPush() throws {
        try show(NavigationScreen())

        try driver.tap(Ids.details)
        try driver.assertTextEquals(Ids.detailsTitle, "Details")
    }

    func testScrollsListToRow() throws {
        try show(LongListScreen())
        try driver.assertVisible(Ids.row(3))
        try driver.assertNotVisible(Ids.row(30))

        try scroll(until: Ids.row(30))
        try driver.tap(Ids.row(30))
        try driver.assertTextEquals(Ids.row(30), "Selected 30")
    }

    func testLoadingStateWithSlowNetwork() throws {
        let fixture = LoginFixture()
        fixture.network.on("POST", "/api/login") { _ in
            KifNetworkStub.Response(body: #"{"name":"Ann","token":"t"}"#, delay: 0.7)
        }
        try show(UIKitLoginViewController(dependencies: fixture.dependencies))
        typealias Screen = LoginKifIds

        try driver.typeText("ann@example.test", into: Screen.email)
        try driver.typeText("secret", into: Screen.password)
        try driver.tap(Screen.submit)

        try driver.assertEnabled(Screen.submit, false)
        try driver.assertTextEquals(Screen.greeting, "Welcome, Ann")
        try driver.assertEnabled(Screen.submit)
    }

    func testSizePositionAndAppearanceTime() throws {
        try show(SheetScreen())

        _ = try driver.measureAppearance(Ids.open)
        try driver.assertAppearsWithin(Ids.open, 5)
        let frame = try driver.frame(Ids.open)
        XCTAssertGreaterThan(frame.width, 0)
        XCTAssertGreaterThan(frame.height, 0)
        try driver.assertSize(Ids.open, width: frame.width, height: frame.height)
        try driver.assertPosition(Ids.open, x: frame.x, y: frame.y)
    }

    func testMissingElementListsDisplayedIdentifiers() throws {
        try show(SheetScreen())

        try driver.waitForVisible(Ids.open, timeout: 10)
        XCTAssertThrowsError(try driver.waitForVisible("cookbook.missing", timeout: 0.3)) { error in
            XCTAssertTrue("\(error)".contains("cookbook.open"), "\(error)")
        }
    }

    /// Scrolls the first scroll view of the screen down until `target` is displayed.
    private func scroll(until target: KifId, maxPages: Int = 10) throws {
        guard let scrollView = firstScrollView(in: try XCTUnwrap(host?.window)) else {
            return XCTFail("No scroll view on screen")
        }
        for _ in 0 ..< maxPages where !driver.displayedIdentifiers().contains(target.value) {
            let next = min(
                scrollView.contentOffset.y + scrollView.bounds.height * 0.7,
                scrollView.contentSize.height - scrollView.bounds.height
            )
            scrollView.setContentOffset(CGPoint(x: 0, y: next), animated: false)
            KifRunLoop.spin(0.05)
        }
        try driver.assertVisible(target)
    }

    private func firstScrollView(in view: UIView) -> UIScrollView? {
        (view as? UIScrollView) ?? view.subviews.lazy.compactMap { self.firstScrollView(in: $0) }.first
    }
}

private struct SheetScreen: View {
    @State private var isOpen = false

    var body: some View {
        Button("Open") { isOpen = true }
            .accessibilityIdentifier(Ids.open.value)
            .sheet(isPresented: $isOpen) {
                VStack {
                    Text("Sheet").accessibilityIdentifier(Ids.sheetTitle.value)
                    Button("Close") { isOpen = false }.accessibilityIdentifier(Ids.close.value)
                }
            }
    }
}

private struct NavigationScreen: View {
    var body: some View {
        NavigationStack {
            NavigationLink("Details") {
                Text("Details").accessibilityIdentifier(Ids.detailsTitle.value)
            }
            .accessibilityIdentifier(Ids.details.value)
        }
    }
}

private struct LongListScreen: View {
    @State private var selected: Int?

    var body: some View {
        List(0 ..< 100, id: \.self) { index in
            Button(selected == index ? "Selected \(index)" : "Row \(index)") { selected = index }
                .accessibilityIdentifier(Ids.row(index).value)
        }
    }
}

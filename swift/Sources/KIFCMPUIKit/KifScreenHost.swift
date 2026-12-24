//
// KifScreenHost.swift
// KIFCMPUIKit
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIFCMPCore
import UIKit
import XCTest

/// Shows a screen in its own key window above the host app, inside the test process.
public final class KifScreenHost {
    public let window: UIWindow
    public let viewController: UIViewController
    private weak var previousKeyWindow: UIWindow?

    /// Requires a hosted test bundle (TEST_HOST): the window needs a running `UIApplication`.
    public init(_ viewController: UIViewController, embedInNavigationController: Bool = false) {
        dispatchPrecondition(condition: .onQueue(.main))
        guard let scene = KifScreenHost.activeScene() else {
            preconditionFailure("No UIWindowScene: run the tests in a hosted test bundle (TEST_HOST)")
        }
        previousKeyWindow = scene.windows.first(where: \.isKeyWindow)
        self.viewController = viewController
        window = UIWindow(windowScene: scene)
        window.windowLevel = .normal + 1
        window.rootViewController = embedInNavigationController
            ? UINavigationController(rootViewController: viewController)
            : viewController
        window.makeKeyAndVisible()
        window.layoutIfNeeded()
        KifRunLoop.spin(KifWait.defaultPollInterval)
    }

    public func driver(wait: KifWait = .default) -> KifUIKitDriver {
        KifUIKitDriver(window: window, wait: wait)
    }

    /// Hides the window and drops the screen. Safe to call more than once.
    public func tearDown() {
        window.endEditing(true)
        window.isHidden = true
        window.rootViewController = nil
        previousKeyWindow?.makeKey()
        KifRunLoop.spin(KifWait.defaultPollInterval)
    }

    private static func activeScene() -> UIWindowScene? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        return scenes.first { $0.activationState == .foregroundActive } ?? scenes.first
    }
}

/// XCTestCase that hosts one screen per test and cleans up after it.
///
/// ```
/// final class LoginTests: KifTestCase {
///     func testLogin() throws {
///         overrides.network(stub)
///         try show(LoginViewController())
///         try driver.typeText("ann@example.test", into: Ids.email)
///     }
/// }
/// ```
open class KifTestCase: XCTestCase {
    /// Replacements installed right before the screen is shown and restored in tearDown.
    public private(set) var overrides = KifOverrides()
    public private(set) var host: KifScreenHost?
    private var currentDriver: KifUIKitDriver?

    /// Wait rules of this test case; override to change the timeout for a whole class.
    open var wait: KifWait { .default }

    public var driver: KifUIKitDriver {
        guard let currentDriver else { preconditionFailure("Call show(_:) before using the driver") }
        return currentDriver
    }

    public func show(_ viewController: UIViewController, embedInNavigationController: Bool = false) throws {
        try overrides.install()
        let host = KifScreenHost(viewController, embedInNavigationController: embedInNavigationController)
        self.host = host
        currentDriver = host.driver(wait: wait)
    }

    override open func tearDown() {
        host?.tearDown()
        host = nil
        currentDriver = nil
        overrides.restore()
        overrides = KifOverrides()
        super.tearDown()
    }
}

//
// KifSwiftUI.swift
// KIFCMPSwiftUI
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

@_exported import KIFCMPCore
@_exported import KIFCMPUIKit
import SwiftUI

/// Hosting of SwiftUI screens for `KifUIKitDriver`.
///
/// Supported: elements with `.accessibilityIdentifier`, `Button`, `TextField`, `SecureField`,
/// `Toggle`, `Text`, rows of `List` that are on screen. Gestures without an accessibility
/// representation are not supported; expose them with `.accessibilityAction(named:)` and call
/// `driver.performAccessibilityAction(named:on:)`.
public extension KifScreenHost {
    convenience init<Content: View>(swiftUI view: Content, embedInNavigationController: Bool = false) {
        self.init(UIHostingController(rootView: view), embedInNavigationController: embedInNavigationController)
    }
}

public extension KifTestCase {
    func show<Content: View>(_ view: Content, embedInNavigationController: Bool = false) throws {
        try show(UIHostingController(rootView: view), embedInNavigationController: embedInNavigationController)
    }
}

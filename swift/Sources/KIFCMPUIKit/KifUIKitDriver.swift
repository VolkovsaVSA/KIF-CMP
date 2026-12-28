//
// KifUIKitDriver.swift
// KIFCMPUIKit
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIF
import KIFCMPCore
import UIKit

/// `KifDriver` for screens rendered in the test process on iOS: UIKit, SwiftUI and Compose
/// Multiplatform hosted in a `UIViewController`.
///
/// - Elements are found by `accessibilityIdentifier` among views and accessibility elements.
/// - Taps are real touch events synthesized by KIF at the element's activation point, so hit
///   testing, gesture recognizers and SwiftUI buttons behave as with a finger.
/// - Text goes to the first responder through `UIKeyInput.insertText`, the same path the
///   software keyboard uses.
/// - Accessibility is enabled once per process (KIF), otherwise SwiftUI and Compose expose no
///   accessibility tree.
public final class KifUIKitDriver: KifDriver {
    public let wait: KifWait
    private let windows: () -> [UIWindow]

    /// Searches only `window`. Pass the host window of the screen under test.
    public convenience init(window: UIWindow, wait: KifWait = .default) {
        self.init(wait: wait, windows: { [weak window] in window.map { [$0] } ?? [] })
    }

    /// Searches every visible window of the app, front-most first.
    public convenience init(wait: KifWait = .default) {
        self.init(wait: wait, windows: KifUIKitDriver.visibleWindows)
    }

    private init(wait: KifWait, windows: @escaping () -> [UIWindow]) {
        KifUIKitDriver.enableAccessibility()
        self.wait = wait
        self.windows = windows
    }

    public static func enableAccessibility() {
        if !KIFAccessibilityEnabled() {
            KIFEnableAccessibility()
        }
    }

    // MARK: - Lookup

    /// The single displayed element with `id`, waiting for it to appear.
    public func element(_ id: KifId, timeout: TimeInterval? = nil, file: StaticString = #filePath, line: UInt = #line) throws -> KifElement {
        do {
            return try wait.until("'\(id)' to be displayed", timeout: timeout, file: file, line: line) {
                try displayedElement(id)
            }
        } catch let KifError.timeout(message, file, line) {
            throw KifError.timeout(message + "\nDisplayed identifiers: \(displayedIdentifiers())", file: file, line: line)
        }
    }

    /// Identifiers of every displayed element, for failure messages and debugging.
    public func displayedIdentifiers() -> [String] {
        windows().flatMap { KifElementFinder.identifiedElements(in: $0) }
            .filter { $0.1.isDisplayed }
            .map(\.0)
    }

    private func displayedElement(_ id: KifId) throws -> KifElement? {
        let displayed = windows().flatMap { KifElementFinder.find(id.value, in: $0) }.filter(\.isDisplayed)
        if displayed.count > 1 {
            throw KifError.failure("\(displayed.count) displayed elements have id '\(id)'", file: #filePath, line: #line)
        }
        return displayed.first
    }

    // MARK: - KifDriver

    public func waitForVisible(_ id: KifId, timeout: TimeInterval?, file: StaticString, line: UInt) throws {
        _ = try element(id, timeout: timeout, file: file, line: line)
    }

    public func waitForAbsent(_ id: KifId, timeout: TimeInterval?, file: StaticString, line: UInt) throws {
        try wait.until("'\(id)' to disappear", timeout: timeout, file: file, line: line) {
            windows().flatMap { KifElementFinder.find(id.value, in: $0) }.contains(where: \.isDisplayed) ? nil : true
        }
    }

    public func waitUntil(_ description: String, timeout: TimeInterval?, file: StaticString, line: UInt, condition: () -> Bool) throws {
        try wait.until(description, timeout: timeout, file: file, line: line) { condition() ? true : nil }
    }

    public func frame(_ id: KifId, file: StaticString, line: UInt) throws -> KifFrame {
        let target = try element(id, file: file, line: line)
        let rect = target.screenFrame
        return KifFrame(x: rect.minX, y: rect.minY, width: rect.width, height: rect.height)
    }

    public func tap(_ id: KifId, file: StaticString, line: UInt) throws {
        let target = try touchableElement(id, file: file, line: line)
        guard let window = target.hostView.window else {
            throw KifError.failure("'\(id)' is not in a window", file: file, line: line)
        }
        let point = window.screen.coordinateSpace.convert(target.activationPoint, to: window)
        guard let hitView = window.hitTest(point, with: nil) else {
            throw KifError.failure("Nothing receives touches at the activation point of '\(id)'", file: file, line: line)
        }
        let switchView = KifUIKitDriver.enclosingSwitch(of: hitView)
        let wasOn = switchView?.isOn
        // KIF makes the receiver first responder after the touch, so tap the view under the
        // finger: a text field (UIKit or the one backing a SwiftUI TextField) gets focus.
        hitView.tap(at: window.convert(point, to: hitView))
        KifRunLoop.spin(wait.pollInterval)
        if let switchView, let wasOn, switchView.isOn == wasOn {
            // Synthesized touches do not toggle UISwitch on iOS 26+ (also behind SwiftUI Toggle).
            // Fall back to the VoiceOver activation path, then to the control event, as KIF does.
            if !switchView.accessibilityActivate() || switchView.isOn == wasOn {
                switchView.setOn(!wasOn, animated: false)
                switchView.sendActions(for: .valueChanged)
            }
            KifRunLoop.spin(wait.pollInterval)
        }
    }

    private static func enclosingSwitch(of view: UIView) -> UISwitch? {
        var current: UIView? = view
        while let candidate = current {
            if let toggle = candidate as? UISwitch { return toggle }
            current = candidate.superview
        }
        return nil
    }

    public func typeText(_ text: String, into id: KifId, file: StaticString, line: UInt) throws {
        let input = try focus(id, file: file, line: line)
        input.insertText(text)
        KifRunLoop.spin(wait.pollInterval)
    }

    public func replaceText(_ text: String, in id: KifId, file: StaticString, line: UInt) throws {
        let input = try focus(id, file: file, line: line)
        selectAll(input)
        input.insertText(text)
        KifRunLoop.spin(wait.pollInterval)
    }

    public func clearText(in id: KifId, file: StaticString, line: UInt) throws {
        let input = try focus(id, file: file, line: line)
        selectAll(input)
        if input.hasText { input.deleteBackward() }
        KifRunLoop.spin(wait.pollInterval)
    }

    public func assertTextEquals(_ id: KifId, _ text: String, file: StaticString, line: UInt) throws {
        try check(id, "text '\(text)'", file: file, line: line) { $0.texts.contains(text) }
    }

    public func assertTextContains(_ id: KifId, _ text: String, file: StaticString, line: UInt) throws {
        try check(id, "text containing '\(text)'", file: file, line: line) { element in
            element.texts.contains { $0.contains(text) }
        }
    }

    public func assertEnabled(_ id: KifId, _ enabled: Bool, file: StaticString, line: UInt) throws {
        try check(id, enabled ? "enabled" : "disabled", file: file, line: line) { $0.isEnabled == enabled }
    }

    public func assertChecked(_ id: KifId, _ checked: Bool, file: StaticString, line: UInt) throws {
        try check(id, checked ? "checked" : "unchecked", file: file, line: line) { $0.isChecked == checked }
    }

    // MARK: - Test hooks

    /// Performs a named accessibility action, e.g. SwiftUI `.accessibilityAction(named: "Delete")`.
    /// The documented hook for gestures the driver cannot synthesize reliably (swipe actions,
    /// long press menus, custom drag gestures): expose the gesture as an accessibility action.
    public func performAccessibilityAction(named name: String, on id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        let target = try element(id, file: file, line: line)
        guard let action = target.object.accessibilityCustomActions?.first(where: { $0.name == name }) else {
            let names = target.object.accessibilityCustomActions?.map(\.name) ?? []
            throw KifError.failure("'\(id)' has no accessibility action '\(name)'; available: \(names)", file: file, line: line)
        }
        let handled: Bool
        if let handler = action.actionHandler {
            handled = handler(action)
        } else if let target = action.target {
            _ = (target as AnyObject).perform(action.selector, with: action)
            handled = true
        } else {
            handled = false
        }
        if !handled {
            throw KifError.failure("Accessibility action '\(name)' on '\(id)' was not handled", file: file, line: line)
        }
        KifRunLoop.spin(wait.pollInterval)
    }

    /// Drags from the center of the element by `offset` points with synthesized touches.
    public func drag(_ id: KifId, by offset: CGVector, steps: UInt = 10, file: StaticString = #filePath, line: UInt = #line) throws {
        let target = try touchableElement(id, file: file, line: line)
        guard let window = target.hostView.window else {
            throw KifError.failure("'\(id)' is not in a window", file: file, line: line)
        }
        let start = window.screen.coordinateSpace.convert(target.activationPoint, to: window)
        let end = CGPoint(x: start.x + offset.dx, y: start.y + offset.dy)
        window.drag(from: start, to: end, steps: steps)
        KifRunLoop.spin(wait.pollInterval)
    }

    // MARK: - Private

    /// UIKit drops touches while a sheet, a modal screen or a navigation push is animating, although
    /// the new content is already displayed. Waits for the transition to end, then looks the element
    /// up again: it may have moved or disappeared.
    private func touchableElement(_ id: KifId, file: StaticString, line: UInt) throws -> KifElement {
        _ = try element(id, file: file, line: line)
        try wait.until("the screen transition to finish before touching '\(id)'", file: file, line: line) {
            windows().compactMap(\.rootViewController).contains(where: KifUIKitDriver.isInTransition) ? nil : true
        }
        return try element(id, file: file, line: line)
    }

    private static func isInTransition(_ controller: UIViewController) -> Bool {
        if controller.isBeingPresented || controller.isBeingDismissed || controller.transitionCoordinator != nil {
            return true
        }
        if let presented = controller.presentedViewController, isInTransition(presented) { return true }
        return controller.children.contains(where: isInTransition)
    }

    private func check(_ id: KifId, _ what: String, file: StaticString, line: UInt, predicate: (KifElement) -> Bool) throws {
        try wait.until("'\(id)' to be \(what)", file: file, line: line) { () -> Bool? in
            guard let element = try displayedElement(id) else { return nil }
            if predicate(element) { return true }
            throw KifError.failure("'\(id)' texts: \(element.texts), enabled: \(element.isEnabled), checked: \(String(describing: element.isChecked))", file: file, line: line)
        }
    }

    private func focus(_ id: KifId, file: StaticString, line: UInt) throws -> UIKeyInput & UIResponder {
        try tap(id, file: file, line: line)
        return try wait.until("'\(id)' to receive keyboard focus", file: file, line: line) {
            windows().lazy.compactMap { KifUIKitDriver.firstResponder(in: $0) }.first
        }
    }

    private func selectAll(_ input: UIKeyInput) {
        guard let textInput = input as? UITextInput else { return }
        textInput.selectedTextRange = textInput.textRange(from: textInput.beginningOfDocument, to: textInput.endOfDocument)
    }

    private static func firstResponder(in view: UIView) -> (UIKeyInput & UIResponder)? {
        if view.isFirstResponder, let input = view as? (UIKeyInput & UIResponder) { return input }
        for subview in view.subviews {
            if let found = firstResponder(in: subview) { return found }
        }
        return nil
    }

    static func visibleWindows() -> [UIWindow] {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .filter { !$0.isHidden }
            .sorted { $0.windowLevel.rawValue > $1.windowLevel.rawValue }
    }
}

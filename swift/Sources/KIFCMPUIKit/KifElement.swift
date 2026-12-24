//
// KifElement.swift
// KIFCMPUIKit
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import UIKit

/// An element found by identifier: a `UIView` (UIKit) or an accessibility element that is not a
/// view (SwiftUI, Compose Multiplatform on iOS, custom accessibility containers).
public enum KifElement {
    case view(UIView)
    case accessibilityElement(NSObject, container: UIView)

    public var object: NSObject {
        switch self {
        case let .view(view): return view
        case let .accessibilityElement(element, _): return element
        }
    }

    var hostView: UIView {
        switch self {
        case let .view(view): return view
        case let .accessibilityElement(_, container): return container
        }
    }

    /// Frame in screen coordinates.
    var screenFrame: CGRect {
        switch self {
        case let .view(view):
            guard let window = view.window else { return .null }
            let inWindow = view.convert(view.bounds, to: window)
            return window.convert(inWindow, to: window.screen.coordinateSpace)
        case let .accessibilityElement(element, _):
            return element.accessibilityFrame
        }
    }

    /// Point a finger would touch, in screen coordinates.
    var activationPoint: CGPoint {
        switch self {
        case .view:
            let frame = screenFrame
            return CGPoint(x: frame.midX, y: frame.midY)
        case let .accessibilityElement(element, _):
            let point = element.accessibilityActivationPoint
            if point != .zero { return point }
            let frame = element.accessibilityFrame
            return CGPoint(x: frame.midX, y: frame.midY)
        }
    }

    var isDisplayed: Bool {
        let host = hostView
        guard let window = host.window, !window.isHidden else { return false }
        var current: UIView? = host
        while let view = current {
            if view.isHidden || view.alpha <= 0.01 { return false }
            current = view.superview
        }
        if case let .accessibilityElement(element, _) = self, element.accessibilityElementsHidden {
            return false
        }
        let frame = screenFrame
        guard !frame.isNull, frame.width > 0, frame.height > 0 else { return false }
        return frame.intersects(window.convert(window.bounds, to: window.screen.coordinateSpace))
    }

    /// Texts the element shows: label text, field value, button title, accessibility label/value.
    var texts: [String] {
        var result: [String] = []
        switch self {
        case let .view(view):
            if let label = view as? UILabel { result.append(label.text ?? "") }
            if let field = view as? UITextField { result.append(field.text ?? "") }
            if let textView = view as? UITextView { result.append(textView.text ?? "") }
            if let button = view as? UIButton { result.append(button.currentTitle ?? button.titleLabel?.text ?? "") }
        case .accessibilityElement:
            break
        }
        let element = object
        if let value = element.accessibilityValue { result.append(value) }
        if let label = element.accessibilityLabel { result.append(label) }
        return result
    }

    var isEnabled: Bool {
        if case let .view(view) = self, let control = view as? UIControl {
            return control.isEnabled
        }
        return !object.accessibilityTraits.contains(.notEnabled)
    }

    var isChecked: Bool? {
        if case let .view(view) = self, let toggle = view as? UISwitch {
            return toggle.isOn
        }
        switch object.accessibilityValue?.lowercased() {
        case "1", "on": return true
        case "0", "off": return false
        default: return object.accessibilityTraits.contains(.selected) ? true : nil
        }
    }
}

enum KifElementFinder {
    /// Every element with `identifier` under `root`, views and accessibility elements.
    static func find(_ identifier: String, in root: UIView) -> [KifElement] {
        collect(in: root) { $0 == identifier }.map(\.1)
    }

    /// Every element with a non-empty identifier under `root`.
    static func identifiedElements(in root: UIView) -> [(String, KifElement)] {
        collect(in: root) { !$0.isEmpty }
    }

    private static func collect(in root: UIView, matching: (String) -> Bool) -> [(String, KifElement)] {
        var found: [(String, KifElement)] = []
        var visited = Set<ObjectIdentifier>()
        visit(view: root, matching: matching, found: &found, visited: &visited)
        return found
    }

    private static func visit(
        view: UIView,
        matching: (String) -> Bool,
        found: inout [(String, KifElement)],
        visited: inout Set<ObjectIdentifier>
    ) {
        guard visited.insert(ObjectIdentifier(view)).inserted else { return }
        if let identifier = view.accessibilityIdentifier, matching(identifier) {
            found.append((identifier, .view(view)))
        }
        visitAccessibilityChildren(of: view, container: view, matching: matching, found: &found, visited: &visited, depth: 0)
        for subview in view.subviews {
            visit(view: subview, matching: matching, found: &found, visited: &visited)
        }
    }

    private static func visitAccessibilityChildren(
        of object: NSObject,
        container: UIView,
        matching: (String) -> Bool,
        found: inout [(String, KifElement)],
        visited: inout Set<ObjectIdentifier>,
        depth: Int
    ) {
        guard depth < 64 else { return }
        for child in accessibilityChildren(of: object) {
            if let childView = child as? UIView {
                if childView.window != nil, !childView.isDescendant(of: container) {
                    visit(view: childView, matching: matching, found: &found, visited: &visited)
                }
                continue
            }
            guard visited.insert(ObjectIdentifier(child)).inserted else { continue }
            if let identifier = accessibilityIdentifier(of: child), matching(identifier) {
                found.append((identifier, .accessibilityElement(child, container: container)))
            }
            visitAccessibilityChildren(of: child, container: container, matching: matching, found: &found, visited: &visited, depth: depth + 1)
        }
    }

    /// SwiftUI accessibility nodes answer `accessibilityIdentifier` but fail a Swift cast to
    /// `UIAccessibilityIdentification`, so the getter is called by selector.
    private static func accessibilityIdentifier(of object: NSObject) -> String? {
        if let identification = object as? UIAccessibilityIdentification {
            return identification.accessibilityIdentifier
        }
        let getter = #selector(getter: UIAccessibilityIdentification.accessibilityIdentifier)
        guard object.responds(to: getter) else { return nil }
        return object.perform(getter)?.takeUnretainedValue() as? String
    }

    private static func accessibilityChildren(of object: NSObject) -> [NSObject] {
        if let elements = object.accessibilityElements, !elements.isEmpty {
            return elements.compactMap { $0 as? NSObject }
        }
        let count = object.accessibilityElementCount()
        guard count != NSNotFound, count > 0 else { return [] }
        return (0 ..< count).compactMap { object.accessibilityElement(at: $0) as? NSObject }
    }
}

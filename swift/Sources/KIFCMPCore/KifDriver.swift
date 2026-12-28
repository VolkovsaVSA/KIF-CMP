//
// KifDriver.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// Platform-independent actions and checks; mirrors the Kotlin `KifDriver`.
///
/// Every call follows `KifWait`: actions wait for a displayed element, checks are retried until
/// they pass. Call drivers on the main thread (XCTest runs test methods there).
public protocol KifDriver: AnyObject {
    var wait: KifWait { get }

    func waitForVisible(_ id: KifId, timeout: TimeInterval?, file: StaticString, line: UInt) throws
    func waitForAbsent(_ id: KifId, timeout: TimeInterval?, file: StaticString, line: UInt) throws
    func waitUntil(_ description: String, timeout: TimeInterval?, file: StaticString, line: UInt, condition: () -> Bool) throws

    func tap(_ id: KifId, file: StaticString, line: UInt) throws
    /// Focuses the field and types after its current content.
    func typeText(_ text: String, into id: KifId, file: StaticString, line: UInt) throws
    func replaceText(_ text: String, in id: KifId, file: StaticString, line: UInt) throws
    func clearText(in id: KifId, file: StaticString, line: UInt) throws

    func assertTextEquals(_ id: KifId, _ text: String, file: StaticString, line: UInt) throws
    func assertTextContains(_ id: KifId, _ text: String, file: StaticString, line: UInt) throws
    func assertEnabled(_ id: KifId, _ enabled: Bool, file: StaticString, line: UInt) throws
    func assertChecked(_ id: KifId, _ checked: Bool, file: StaticString, line: UInt) throws

    /// Frame of the displayed element, in points.
    func frame(_ id: KifId, file: StaticString, line: UInt) throws -> KifFrame
}

public extension KifDriver {
    func waitForVisible(_ id: KifId, timeout: TimeInterval? = nil, file: StaticString = #filePath, line: UInt = #line) throws {
        try waitForVisible(id, timeout: timeout, file: file, line: line)
    }

    func waitForAbsent(_ id: KifId, timeout: TimeInterval? = nil, file: StaticString = #filePath, line: UInt = #line) throws {
        try waitForAbsent(id, timeout: timeout, file: file, line: line)
    }

    func waitUntil(
        _ description: String,
        timeout: TimeInterval? = nil,
        file: StaticString = #filePath,
        line: UInt = #line,
        condition: () -> Bool
    ) throws {
        try waitUntil(description, timeout: timeout, file: file, line: line, condition: condition)
    }

    func tap(_ id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        try tap(id, file: file, line: line)
    }

    func typeText(_ text: String, into id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        try typeText(text, into: id, file: file, line: line)
    }

    func replaceText(_ text: String, in id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        try replaceText(text, in: id, file: file, line: line)
    }

    func clearText(in id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        try clearText(in: id, file: file, line: line)
    }

    func assertVisible(_ id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        try waitForVisible(id, timeout: nil, file: file, line: line)
    }

    func assertNotVisible(_ id: KifId, file: StaticString = #filePath, line: UInt = #line) throws {
        try waitForAbsent(id, timeout: nil, file: file, line: line)
    }

    func assertTextEquals(_ id: KifId, _ text: String, file: StaticString = #filePath, line: UInt = #line) throws {
        try assertTextEquals(id, text, file: file, line: line)
    }

    func assertTextContains(_ id: KifId, _ text: String, file: StaticString = #filePath, line: UInt = #line) throws {
        try assertTextContains(id, text, file: file, line: line)
    }

    func assertEnabled(_ id: KifId, _ enabled: Bool = true, file: StaticString = #filePath, line: UInt = #line) throws {
        try assertEnabled(id, enabled, file: file, line: line)
    }

    func assertChecked(_ id: KifId, _ checked: Bool = true, file: StaticString = #filePath, line: UInt = #line) throws {
        try assertChecked(id, checked, file: file, line: line)
    }

    func frame(_ id: KifId, file: StaticString = #filePath, line: UInt = #line) throws -> KifFrame {
        try frame(id, file: file, line: line)
    }

    /// Width and height match within `tolerance` points.
    func assertSize(
        _ id: KifId,
        width: CGFloat,
        height: CGFloat,
        tolerance: CGFloat = 1,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws {
        try waitUntil("'\(id)' to be \(width)x\(height)", file: file, line: line) {
            guard let frame = try? frame(id, file: file, line: line) else { return false }
            return abs(frame.width - width) <= tolerance && abs(frame.height - height) <= tolerance
        }
    }

    /// Top-left corner matches within `tolerance` points.
    func assertPosition(
        _ id: KifId,
        x: CGFloat,
        y: CGFloat,
        tolerance: CGFloat = 1,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws {
        try waitUntil("'\(id)' to be at (\(x), \(y))", file: file, line: line) {
            guard let frame = try? frame(id, file: file, line: line) else { return false }
            return abs(frame.x - x) <= tolerance && abs(frame.y - y) <= tolerance
        }
    }

    /// Waits until `id` is displayed and returns how long that took, in seconds.
    func measureAppearance(
        _ id: KifId,
        timeout: TimeInterval? = nil,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws -> TimeInterval {
        let start = Date()
        try waitForVisible(id, timeout: timeout, file: file, line: line)
        return Date().timeIntervalSince(start)
    }

    /// Fails when `id` is not displayed within `limit` seconds. Returns the time until it appeared.
    @discardableResult
    func assertAppearsWithin(
        _ id: KifId,
        _ limit: TimeInterval,
        file: StaticString = #filePath,
        line: UInt = #line
    ) throws -> TimeInterval {
        try measureAppearance(id, timeout: limit, file: file, line: line)
    }
}

/// Base class of a screen robot: scenario steps built from driver actions.
open class KifRobot {
    public let driver: KifDriver

    public init(driver: KifDriver) {
        self.driver = driver
    }
}

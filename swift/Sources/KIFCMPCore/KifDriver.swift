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
}

/// Base class of a screen robot: scenario steps built from driver actions.
open class KifRobot {
    public let driver: KifDriver

    public init(driver: KifDriver) {
        self.driver = driver
    }
}

//
// KifWait.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// Waiting rules shared with the Kotlin `KifWait`:
/// - each action first waits until its element is displayed;
/// - each check is retried until it passes;
/// - both give up after `timeout` and throw `KifError.timeout`;
/// - between attempts the main run loop runs for `pollInterval`, so UIKit, SwiftUI and
///   Compose on iOS keep rendering. Fixed sleeps are never needed in tests.
public struct KifWait: Equatable {
    public static let defaultTimeout: TimeInterval = 5
    public static let defaultPollInterval: TimeInterval = 0.05
    public static let `default` = KifWait()

    public var timeout: TimeInterval
    public var pollInterval: TimeInterval

    public init(timeout: TimeInterval = KifWait.defaultTimeout, pollInterval: TimeInterval = KifWait.defaultPollInterval) {
        precondition(timeout > 0 && pollInterval > 0, "timeout and pollInterval must be positive")
        self.timeout = timeout
        self.pollInterval = pollInterval
    }

    /// Polls `probe` on the main thread until it returns a value. Errors thrown by `probe` count
    /// as "not yet"; the last one is reported when the time is up.
    public func until<T>(
        _ description: String,
        timeout: TimeInterval? = nil,
        file: StaticString = #filePath,
        line: UInt = #line,
        probe: () throws -> T?
    ) throws -> T {
        dispatchPrecondition(condition: .onQueue(.main))
        let limit = timeout ?? self.timeout
        let deadline = Date().addingTimeInterval(limit)
        var lastFailure: String?
        while true {
            do {
                if let value = try probe() {
                    return value
                }
            } catch {
                lastFailure = String(describing: error)
            }
            if Date() >= deadline {
                throw KifError.timeout(
                    "Timed out after \(limit)s waiting for \(description)" + (lastFailure.map { "\nLast failure: \($0)" } ?? ""),
                    file: file,
                    line: line
                )
            }
            KifRunLoop.spin(pollInterval)
        }
    }
}

public enum KifRunLoop {
    /// Lets the main run loop process touches, layout, animations and main-queue work.
    public static func spin(_ interval: TimeInterval) {
        CFRunLoopRunInMode(CFRunLoopMode.defaultMode, interval, false)
    }
}

public enum KifError: Error, CustomStringConvertible {
    case timeout(String, file: StaticString, line: UInt)
    case failure(String, file: StaticString, line: UInt)

    public var description: String {
        switch self {
        case let .timeout(message, file, line), let .failure(message, file, line):
            return "\(message) (\(URL(fileURLWithPath: "\(file)").lastPathComponent):\(line))"
        }
    }
}

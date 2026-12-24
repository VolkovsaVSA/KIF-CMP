//
// Fakes.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// Controllable time source; mirrors the Kotlin `KifTestClock`.
public final class KifTestClock {
    /// 2024-01-01T00:00:00Z: fixed so that date formatting in tests is reproducible.
    public static let defaultStart = Date(timeIntervalSince1970: 1_704_067_200)

    public private(set) var now: Date

    public init(start: Date = KifTestClock.defaultStart) {
        now = start
    }

    public func advance(by interval: TimeInterval) {
        precondition(interval >= 0, "Time cannot go back")
        now = now.addingTimeInterval(interval)
    }

    public func set(to date: Date) {
        now = date
    }
}

/// Records navigation requests instead of performing them; mirrors `KifRecordingNavigator`.
public final class KifRecordingNavigator<Event: Equatable> {
    public private(set) var events: [Event] = []

    public init() {}

    public var last: Event? { events.last }

    public func record(_ event: Event) {
        events.append(event)
    }

    public func clear() {
        events.removeAll()
    }
}

/// Key-value storage kept in memory for one test; mirrors `KifInMemoryStore`.
public final class KifInMemoryStore {
    public private(set) var snapshot: [String: Any]

    public init(_ initial: [String: Any] = [:]) {
        snapshot = initial
    }

    public subscript(key: String) -> Any? {
        get { snapshot[key] }
        set { snapshot[key] = newValue }
    }

    public func value<T>(_ key: String, as _: T.Type = T.self) -> T? {
        snapshot[key] as? T
    }

    public func clear() {
        snapshot.removeAll()
    }
}

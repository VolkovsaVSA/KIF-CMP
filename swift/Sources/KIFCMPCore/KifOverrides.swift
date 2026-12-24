//
// KifOverrides.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// The single way to substitute dependencies of a screen under test; mirrors the Kotlin
/// `KifOverrides`. Replacements are installed before the screen is created and restored after
/// the test in reverse order, even when the test fails.
public final class KifOverrides {
    private struct Entry {
        let name: String
        let install: () throws -> Void
        let restore: () -> Void
    }

    private var entries: [Entry] = []
    private var installed: [Entry] = []

    public init() {}

    /// Registers a replacement with its own install and restore steps.
    public func override(_ name: String, install: @escaping () throws -> Void, restore: @escaping () -> Void) {
        entries.append(Entry(name: name, install: install, restore: restore))
    }

    /// Puts `value` into a mutable slot and puts the original value back after the test.
    public func replace<T>(_ name: String, get: @escaping () -> T, set: @escaping (T) -> Void, with value: T) {
        var original: T?
        override(name, install: {
            original = get()
            set(value)
        }, restore: {
            if let original { set(original) }
        })
    }

    /// Same as `replace`, for a writable key path: `overrides.replace(\.api, on: container, with: fake)`.
    public func replace<Root: AnyObject, T>(_ keyPath: ReferenceWritableKeyPath<Root, T>, on root: Root, with value: T) {
        replace("\(Root.self).\(keyPath)", get: { root[keyPath: keyPath] }, set: { root[keyPath: keyPath] = $0 }, with: value)
    }

    public func install() throws {
        guard installed.isEmpty else { return }
        for entry in entries {
            do {
                try entry.install()
            } catch {
                restore()
                throw KifError.failure("Cannot install override '\(entry.name)': \(error)", file: #filePath, line: #line)
            }
            installed.append(entry)
        }
    }

    public func restore() {
        while let entry = installed.popLast() {
            entry.restore()
        }
    }
}

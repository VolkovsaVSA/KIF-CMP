//
// KifId.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// Stable identifier of a UI element: `accessibilityIdentifier` on iOS, `testTag` in Compose.
/// Create it from a string of the app, `KifId(LoginIds.submit)`, or pass a string literal.
public struct KifId: Hashable, CustomStringConvertible, ExpressibleByStringLiteral {
    public let value: String

    public init(_ value: String) {
        precondition(!value.trimmingCharacters(in: .whitespaces).isEmpty, "KifId must not be blank")
        self.value = value
    }

    public init(stringLiteral value: String) {
        self.init(value)
    }

    public var description: String { value }
}

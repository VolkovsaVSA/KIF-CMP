//
// LoginKifIds.swift
// KifSampleAppTests
//
// Created by Sergei Volkov on 26.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import KIFCMPCore
@testable import KifSampleApp

/// The identifiers of the app, wrapped for the driver.
enum LoginKifIds {
    static let email = KifId(LoginIds.email)
    static let password = KifId(LoginIds.password)
    static let rememberMe = KifId(LoginIds.rememberMe)
    static let submit = KifId(LoginIds.submit)
    static let greeting = KifId(LoginIds.greeting)
    static let signedInAt = KifId(LoginIds.signedInAt)
    static let error = KifId(LoginIds.error)
}

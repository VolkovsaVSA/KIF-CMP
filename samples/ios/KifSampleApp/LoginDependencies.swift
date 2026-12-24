//
// LoginDependencies.swift
// KifSampleApp
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// Everything the login screens talk to: network, storage, time and navigation.
struct LoginDependencies {
    var session: URLSession
    var baseURL: URL
    var tokenStore: TokenStore
    var now: () -> Date
    var openHome: (String) -> Void

    static let demo = LoginDependencies(
        session: .shared,
        baseURL: URL(string: "https://api.example.com")!,
        tokenStore: UserDefaultsTokenStore(),
        now: Date.init,
        openHome: { _ in }
    )
}

protocol TokenStore: AnyObject {
    var token: String? { get set }
}

final class UserDefaultsTokenStore: TokenStore {
    var token: String? {
        get { UserDefaults.standard.string(forKey: "token") }
        set { UserDefaults.standard.set(newValue, forKey: "token") }
    }
}

enum LoginOutcome: Equatable {
    case signedIn(greeting: String, signedInAt: String)
    case error(String)
}

extension LoginDependencies {
    /// Login logic shared by the UIKit and SwiftUI screens.
    func signIn(email: String, password: String, rememberMe: Bool) async -> LoginOutcome {
        var request = URLRequest(url: baseURL.appendingPathComponent("api/login"))
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try? JSONSerialization.data(withJSONObject: ["email": email, "password": password])
        do {
            let (data, response) = try await session.data(for: request)
            switch (response as? HTTPURLResponse)?.statusCode {
            case 200:
                let json = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any]
                let name = json?["name"] as? String ?? ""
                if rememberMe { tokenStore.token = json?["token"] as? String }
                openHome(name)
                let date = ISO8601DateFormatter().string(from: now())
                return .signedIn(greeting: "Welcome, \(name)", signedInAt: "Signed in at \(date)")
            case 401:
                return .error("Wrong email or password")
            default:
                return .error("Network error")
            }
        } catch {
            return .error("Network error")
        }
    }
}

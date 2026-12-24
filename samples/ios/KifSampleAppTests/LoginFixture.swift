//
// LoginFixture.swift
// KifSampleAppTests
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation
import KIFCMPCore
@testable import KifSampleApp

/// Fakes for the four kinds of dependencies: network, storage, time and navigation.
final class LoginFixture {
    let network = KifNetworkStub()
    let storage = KifInMemoryStore()
    let clock = KifTestClock()
    let navigation = KifRecordingNavigator<String>()

    init() {
        network.on("POST", "/api/login") { request in
            if request.body?.contains("\"password\":\"secret\"") == true {
                return KifNetworkStub.Response(body: #"{"name":"Ann","token":"token-1"}"#)
            }
            return KifNetworkStub.Response(status: 401)
        }
    }

    var dependencies: LoginDependencies {
        LoginDependencies(
            session: URLSession(configuration: network.sessionConfiguration()),
            baseURL: URL(string: "https://api.example.test")!,
            tokenStore: StoreBackedTokens(storage),
            now: { [clock] in clock.now },
            openHome: { [navigation] name in navigation.record("home/\(name)") }
        )
    }
}

private final class StoreBackedTokens: TokenStore {
    private let store: KifInMemoryStore

    init(_ store: KifInMemoryStore) {
        self.store = store
    }

    var token: String? {
        get { store.value("token") }
        set { store["token"] = newValue }
    }
}

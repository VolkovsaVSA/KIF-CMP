//
// SwiftUILoginView.swift
// KifSampleApp
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import SwiftUI

/// Login screen built with SwiftUI. Identifiers come from the Kotlin contract (ScreenIds.swift).
struct SwiftUILoginView: View {
    let dependencies: LoginDependencies
    @State private var email = ""
    @State private var password = ""
    @State private var rememberMe = false
    @State private var inProgress = false
    @State private var outcome: LoginOutcome?
    @State private var recentAccounts = ["ann@example.test", "bob@example.test"]

    var body: some View {
        List {
            Section {
                TextField("Email", text: $email)
                    .textInputAutocapitalization(.never)
                    .keyboardType(.emailAddress)
                    .accessibilityIdentifier(ScreenIds.LoginContract.email)
                SecureField("Password", text: $password)
                    .accessibilityIdentifier(ScreenIds.LoginContract.password)
                Toggle("Remember me", isOn: $rememberMe)
                    .accessibilityIdentifier(ScreenIds.LoginContract.rememberMe)
                Button("Sign in") {
                    inProgress = true
                    Task {
                        outcome = await dependencies.signIn(email: email, password: password, rememberMe: rememberMe)
                        inProgress = false
                    }
                }
                .disabled(email.isEmpty || password.isEmpty || inProgress)
                .accessibilityIdentifier(ScreenIds.LoginContract.submit)
            }
            switch outcome {
            case let .signedIn(greeting, signedInAt):
                Section {
                    Text(greeting).accessibilityIdentifier(ScreenIds.LoginContract.greeting)
                    Text(signedInAt).accessibilityIdentifier(ScreenIds.LoginContract.signedInAt)
                }
            case let .error(message):
                Section {
                    Text(message)
                        .foregroundColor(.red)
                        .accessibilityIdentifier(ScreenIds.LoginContract.error)
                }
            case nil:
                EmptyView()
            }
            Section("Recent accounts") {
                ForEach(recentAccounts, id: \.self) { account in
                    Button(account) { email = account }
                        .accessibilityIdentifier("login.recentAccount.\(account)")
                        .swipeActions {
                            Button("Forget", role: .destructive) { forget(account) }
                        }
                        // Test hook for the swipe action: the driver calls it by name.
                        .accessibilityAction(named: "Forget") { forget(account) }
                }
            }
        }
    }

    private func forget(_ account: String) {
        recentAccounts.removeAll { $0 == account }
    }
}

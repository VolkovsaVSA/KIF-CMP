//
// SampleApp.swift
// KifSampleApp
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import SwiftUI

@main
struct SampleApp: App {
    var body: some Scene {
        WindowGroup {
            NavigationStack {
                List {
                    NavigationLink("SwiftUI login") {
                        SwiftUILoginView(dependencies: .demo)
                    }
                    NavigationLink("UIKit login") {
                        UIKitLoginScreen(dependencies: .demo)
                    }
                }
                .navigationTitle("KIF-CMP sample")
            }
        }
    }
}

private struct UIKitLoginScreen: UIViewControllerRepresentable {
    let dependencies: LoginDependencies

    func makeUIViewController(context _: Context) -> UIKitLoginViewController {
        UIKitLoginViewController(dependencies: dependencies)
    }

    func updateUIViewController(_: UIKitLoginViewController, context _: Context) {}
}

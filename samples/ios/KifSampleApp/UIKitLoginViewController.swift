//
// UIKitLoginViewController.swift
// KifSampleApp
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import UIKit

/// Login screen built with UIKit. Identifiers come from the Kotlin contract (ScreenIds.swift).
final class UIKitLoginViewController: UIViewController {
    private let dependencies: LoginDependencies
    private let email = UITextField()
    private let password = UITextField()
    private let rememberMe = UISwitch()
    private let submit = UIButton(type: .system)
    private let greeting = UILabel()
    private let signedInAt = UILabel()
    private let error = UILabel()

    init(dependencies: LoginDependencies) {
        self.dependencies = dependencies
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder _: NSCoder) { fatalError("init(coder:) is not supported") }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .systemBackground

        email.accessibilityIdentifier = ScreenIds.LoginContract.email
        email.placeholder = "Email"
        email.keyboardType = .emailAddress
        email.autocapitalizationType = .none
        email.borderStyle = .roundedRect

        password.accessibilityIdentifier = ScreenIds.LoginContract.password
        password.placeholder = "Password"
        password.isSecureTextEntry = true
        password.borderStyle = .roundedRect

        rememberMe.accessibilityIdentifier = ScreenIds.LoginContract.rememberMe
        let rememberLabel = UILabel()
        rememberLabel.text = "Remember me"
        let rememberRow = UIStackView(arrangedSubviews: [rememberLabel, rememberMe])

        submit.accessibilityIdentifier = ScreenIds.LoginContract.submit
        submit.setTitle("Sign in", for: .normal)
        submit.isEnabled = false

        greeting.accessibilityIdentifier = ScreenIds.LoginContract.greeting
        signedInAt.accessibilityIdentifier = ScreenIds.LoginContract.signedInAt
        error.accessibilityIdentifier = ScreenIds.LoginContract.error
        error.textColor = .systemRed
        [greeting, signedInAt, error].forEach { $0.isHidden = true }

        [email, password].forEach { $0.addTarget(self, action: #selector(textChanged), for: .editingChanged) }
        submit.addTarget(self, action: #selector(submitTapped), for: .touchUpInside)

        let stack = UIStackView(arrangedSubviews: [email, password, rememberRow, submit, greeting, signedInAt, error])
        stack.axis = .vertical
        stack.spacing = 12
        stack.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor, constant: 24),
            stack.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 24),
            stack.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -24),
        ])
    }

    @objc private func textChanged() {
        submit.isEnabled = !(email.text ?? "").isEmpty && !(password.text ?? "").isEmpty
    }

    @objc private func submitTapped() {
        submit.isEnabled = false
        let (emailText, passwordText, remember) = (email.text ?? "", password.text ?? "", rememberMe.isOn)
        Task { @MainActor in
            let outcome = await dependencies.signIn(email: emailText, password: passwordText, rememberMe: remember)
            switch outcome {
            case let .signedIn(greetingText, signedInText):
                greeting.text = greetingText
                signedInAt.text = signedInText
                greeting.isHidden = false
                signedInAt.isHidden = false
                error.isHidden = true
            case let .error(message):
                error.text = message
                error.isHidden = false
                greeting.isHidden = true
                signedInAt.isHidden = true
            }
            submit.isEnabled = true
        }
    }
}

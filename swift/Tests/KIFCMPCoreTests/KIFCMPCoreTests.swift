//
// KIFCMPCoreTests.swift
// KIFCMPCoreTests
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

@testable import KIFCMPCore
import XCTest

final class KIFCMPCoreTests: XCTestCase {
    func testUntilReturnsFirstValue() throws {
        var attempts = 0
        let value = try KifWait().until("third attempt") { () -> String? in
            attempts += 1
            return attempts == 3 ? "done" : nil
        }
        XCTAssertEqual(value, "done")
        XCTAssertEqual(attempts, 3)
    }

    func testUntilTimesOutWithLastFailure() {
        let wait = KifWait(timeout: 0.1, pollInterval: 0.01)
        XCTAssertThrowsError(try wait.until("never") { () -> Int? in
            throw KifError.failure("still loading", file: #filePath, line: #line)
        }) { error in
            XCTAssertTrue(String(describing: error).contains("never"))
            XCTAssertTrue(String(describing: error).contains("still loading"))
        }
    }

    func testOverridesRestoreInReverseOrder() throws {
        final class Box { var value = "original" }
        let box = Box()
        var log: [String] = []
        let overrides = KifOverrides()
        overrides.override("a", install: { log.append("install a") }, restore: { log.append("restore a") })
        overrides.replace(\Box.value, on: box, with: "fake")

        try overrides.install()
        XCTAssertEqual(box.value, "fake")
        overrides.restore()

        XCTAssertEqual(box.value, "original")
        XCTAssertEqual(log, ["install a", "restore a"])
    }

    func testNetworkStubServesURLSession() throws {
        let stub = KifNetworkStub()
        stub.on("POST", "/api/login") { request in
            KifNetworkStub.Response(body: "{\"echo\":\(request.body ?? "null")}")
        }
        let session = URLSession(configuration: stub.sessionConfiguration())
        var request = URLRequest(url: URL(string: "https://api.example.test/api/login")!)
        request.httpMethod = "POST"
        request.httpBody = Data("\"ann\"".utf8)

        let done = expectation(description: "response")
        var body: String?
        var status: Int?
        session.dataTask(with: request) { data, response, _ in
            body = data.flatMap { String(data: $0, encoding: .utf8) }
            status = (response as? HTTPURLResponse)?.statusCode
            done.fulfill()
        }.resume()
        wait(for: [done], timeout: 5)

        XCTAssertEqual(status, 200)
        XCTAssertEqual(body, "{\"echo\":\"ann\"}")
        XCTAssertEqual(stub.requests.map(\.path), ["/api/login"])
    }
}

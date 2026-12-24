//
// KifNetworkStub.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 23.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import Foundation

/// Table of stubbed HTTP responses served through `URLProtocol`; mirrors the Kotlin
/// `KifNetworkStub`. Unmatched requests get `unmatchedStatus`, so a test never reaches a server.
///
/// - `overrides.network(stub)` serves every `URLSession.shared` request from the stub;
/// - `stub.sessionConfiguration()` is for sessions the app creates itself.
public final class KifNetworkStub {
    public struct Request {
        public let method: String
        public let url: URL
        public var path: String { url.path }
        public let headers: [String: String]
        public let body: String?
    }

    public struct Response {
        public var status: Int
        public var body: String
        public var headers: [String: String]
        public var delay: TimeInterval

        public init(status: Int = 200, body: String = "", headers: [String: String] = ["Content-Type": "application/json"], delay: TimeInterval = 0) {
            self.status = status
            self.body = body
            self.headers = headers
            self.delay = delay
        }
    }

    private struct Route {
        let method: String
        let path: NSRegularExpression
        let respond: (Request) -> Response
    }

    public let unmatchedStatus: Int
    private let lock = NSLock()
    private var routes: [Route] = []
    private var received: [Request] = []

    public init(unmatchedStatus: Int = 599) {
        self.unmatchedStatus = unmatchedStatus
    }

    public var requests: [Request] {
        lock.lock()
        defer { lock.unlock() }
        return received
    }

    /// `pathPattern` is a regular expression matched against the whole URL path; later routes win.
    public func on(_ method: String, _ pathPattern: String, respond: @escaping (Request) -> Response) {
        let regex = try! NSRegularExpression(pattern: "^(?:\(pathPattern))$")
        lock.lock()
        routes.append(Route(method: method.uppercased(), path: regex, respond: respond))
        lock.unlock()
    }

    public func handle(_ request: Request) -> Response {
        lock.lock()
        received.append(request)
        let route = routes.last { route in
            let range = NSRange(request.path.startIndex..., in: request.path)
            return route.method == request.method.uppercased() && route.path.firstMatch(in: request.path, range: range) != nil
        }
        lock.unlock()
        return route?.respond(request)
            ?? Response(status: unmatchedStatus, body: "KifNetworkStub: no route for \(request.method) \(request.path)")
    }

    public func sessionConfiguration(_ base: URLSessionConfiguration = .ephemeral) -> URLSessionConfiguration {
        KifStubURLProtocol.current = self
        base.protocolClasses = [KifStubURLProtocol.self] + (base.protocolClasses ?? [])
        return base
    }
}

public extension KifOverrides {
    /// Serves `URLSession.shared` and `sessionConfiguration()` sessions from `stub` during the test.
    func network(_ stub: KifNetworkStub) {
        override("network", install: {
            KifStubURLProtocol.current = stub
            URLProtocol.registerClass(KifStubURLProtocol.self)
        }, restore: {
            URLProtocol.unregisterClass(KifStubURLProtocol.self)
            KifStubURLProtocol.current = nil
        })
    }
}

public final class KifStubURLProtocol: URLProtocol {
    private static let lock = NSLock()
    private static var stub: KifNetworkStub?

    static var current: KifNetworkStub? {
        get {
            lock.lock()
            defer { lock.unlock() }
            return stub
        }
        set {
            lock.lock()
            stub = newValue
            lock.unlock()
        }
    }

    override public class func canInit(with _: URLRequest) -> Bool { current != nil }

    override public class func canonicalRequest(for request: URLRequest) -> URLRequest { request }

    override public func startLoading() {
        guard let stub = Self.current, let url = request.url else {
            client?.urlProtocol(self, didFailWithError: URLError(.unsupportedURL))
            return
        }
        let stubRequest = KifNetworkStub.Request(
            method: request.httpMethod ?? "GET",
            url: url,
            headers: request.allHTTPHeaderFields ?? [:],
            body: Self.body(of: request).flatMap { String(data: $0, encoding: .utf8) }
        )
        let response = stub.handle(stubRequest)
        let deliver = { [weak self] in
            guard let self else { return }
            let http = HTTPURLResponse(url: url, statusCode: response.status, httpVersion: "HTTP/1.1", headerFields: response.headers)!
            self.client?.urlProtocol(self, didReceive: http, cacheStoragePolicy: .notAllowed)
            self.client?.urlProtocol(self, didLoad: Data(response.body.utf8))
            self.client?.urlProtocolDidFinishLoading(self)
        }
        if response.delay > 0 {
            DispatchQueue.global().asyncAfter(deadline: .now() + response.delay, execute: deliver)
        } else {
            deliver()
        }
    }

    override public func stopLoading() {}

    private static func body(of request: URLRequest) -> Data? {
        if let body = request.httpBody { return body }
        guard let stream = request.httpBodyStream else { return nil }
        stream.open()
        defer { stream.close() }
        var data = Data()
        var buffer = [UInt8](repeating: 0, count: 4096)
        while stream.hasBytesAvailable {
            let read = stream.read(&buffer, maxLength: buffer.count)
            if read <= 0 { break }
            data.append(buffer, count: read)
        }
        return data
    }
}

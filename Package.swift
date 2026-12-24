// swift-tools-version:5.9
import PackageDescription

// Test-only libraries: link them to XCTest targets, never to an app target.
let package = Package(
    name: "KIFCMP",
    platforms: [
        .iOS(.v16),
    ],
    products: [
        .library(name: "KIFCMPCore", targets: ["KIFCMPCore"]),
        .library(name: "KIFCMPUIKit", targets: ["KIFCMPUIKit"]),
        .library(name: "KIFCMPSwiftUI", targets: ["KIFCMPSwiftUI"]),
    ],
    dependencies: [
        .package(url: "https://github.com/kif-framework/KIF.git", from: "4.2.0"),
    ],
    targets: [
        .target(
            name: "KIFCMPCore",
            path: "swift/Sources/KIFCMPCore"
        ),
        .target(
            name: "KIFCMPUIKit",
            dependencies: [
                "KIFCMPCore",
                .product(name: "KIF", package: "KIF"),
            ],
            path: "swift/Sources/KIFCMPUIKit"
        ),
        .target(
            name: "KIFCMPSwiftUI",
            dependencies: ["KIFCMPUIKit"],
            path: "swift/Sources/KIFCMPSwiftUI"
        ),
        .testTarget(
            name: "KIFCMPCoreTests",
            dependencies: ["KIFCMPCore"],
            path: "swift/Tests/KIFCMPCoreTests"
        ),
    ]
)

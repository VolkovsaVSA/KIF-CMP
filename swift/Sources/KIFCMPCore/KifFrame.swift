//
// KifFrame.swift
// KIFCMPCore
//
// Created by Sergei Volkov on 28.12.2026.
// Copyright © 2026 Sergei Volkov. Licensed under the Apache License, Version 2.0.
//

import CoreGraphics

/// Position and size of a displayed element, in points.
/// `x` and `y` are the top-left corner in screen coordinates.
public struct KifFrame: Equatable {
    public var x: CGFloat
    public var y: CGFloat
    public var width: CGFloat
    public var height: CGFloat

    public init(x: CGFloat, y: CGFloat, width: CGFloat, height: CGFloat) {
        self.x = x
        self.y = y
        self.width = width
        self.height = height
    }
}

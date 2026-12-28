package io.github.kifcmp.core

/**
 * Position and size of a displayed element.
 *
 * Values are in iOS points or Android dp, so the same number can be asserted on both platforms.
 * [x] and [y] are the top-left corner in screen coordinates.
 */
public data class KifFrame(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

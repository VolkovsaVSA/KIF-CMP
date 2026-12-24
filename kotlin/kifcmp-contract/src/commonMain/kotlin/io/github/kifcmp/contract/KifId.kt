package io.github.kifcmp.contract

import kotlin.jvm.JvmInline

/**
 * Stable identifier of a UI element.
 *
 * The same string is used by every driver:
 * - Compose: `Modifier.testTag(id.value)`;
 * - Android View: view tag or resource entry name (`R.id.<value>`);
 * - UIKit and SwiftUI: `accessibilityIdentifier`.
 */
@JvmInline
public value class KifId(public val value: String) {
    init {
        require(value.isNotBlank()) { "KifId must not be blank" }
    }

    override fun toString(): String = value
}

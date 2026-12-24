package io.github.kifcmp.core

/**
 * The single way to substitute dependencies of a screen under test.
 *
 * Each override installs a replacement before the screen is created and restores the original
 * after the test, in reverse order, even when the test fails. The framework does not know how the
 * app wires dependencies: adapters (`kifcmp-koin`) and [replace] connect it to DI containers,
 * service locators or mutable singletons.
 */
public class KifOverrides {
    private class Entry(val name: String, val install: () -> Unit, val restore: () -> Unit)

    private val entries = mutableListOf<Entry>()
    private val installed = ArrayDeque<Entry>()

    /** Registers a replacement with its own install and restore steps. */
    public fun override(name: String, install: () -> Unit, restore: () -> Unit) {
        entries += Entry(name, install, restore)
    }

    /** Puts [value] into a mutable slot and puts the original value back after the test. */
    public fun <T> replace(name: String, get: () -> T, set: (T) -> Unit, value: T) {
        var original: T? = null
        var saved = false
        override(
            name = name,
            install = {
                original = get()
                saved = true
                set(value)
            },
            restore = {
                @Suppress("UNCHECKED_CAST")
                if (saved) set(original as T)
            },
        )
    }

    public fun install() {
        for (entry in entries) {
            try {
                entry.install()
            } catch (e: Throwable) {
                restore()
                throw IllegalStateException("Cannot install override '${entry.name}'", e)
            }
            installed.addFirst(entry)
        }
    }

    public fun restore() {
        var failure: Throwable? = null
        while (installed.isNotEmpty()) {
            val entry = installed.removeFirst()
            try {
                entry.restore()
            } catch (e: Throwable) {
                if (failure == null) failure = IllegalStateException("Cannot restore override '${entry.name}'", e)
            }
        }
        failure?.let { throw it }
    }
}

/** Installs [configure]d overrides around [block]. */
public inline fun <R> withKifOverrides(configure: KifOverrides.() -> Unit, block: () -> R): R {
    val overrides = KifOverrides().apply(configure)
    overrides.install()
    try {
        return block()
    } finally {
        overrides.restore()
    }
}

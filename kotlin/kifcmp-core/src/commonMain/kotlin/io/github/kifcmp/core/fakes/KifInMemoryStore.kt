package io.github.kifcmp.core.fakes

/**
 * Key-value storage kept in memory for one test. Back the app's settings or token storage
 * interface with it to start every test from a known state and inspect what the screen saved.
 */
public class KifInMemoryStore(initial: Map<String, Any?> = emptyMap()) {
    private val values = LinkedHashMap(initial)

    public val snapshot: Map<String, Any?> get() = values.toMap()

    public operator fun get(key: String): Any? = values[key]

    public operator fun set(key: String, value: Any?) {
        values[key] = value
    }

    public fun remove(key: String): Any? = values.remove(key)

    public fun contains(key: String): Boolean = key in values

    public fun clear() {
        values.clear()
    }

    public inline fun <reified T> value(key: String): T? = get(key) as? T
}

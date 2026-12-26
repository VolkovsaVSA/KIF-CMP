package io.github.kifcmp.contract

/**
 * Identifiers of one screen, declared once and shared by the screen, its tests and robots.
 *
 * ```
 * object LoginContract : KifScreenContract("login") {
 *     val email = id("email")           // "login.email"
 *     val submit = id("submit")         // "login.submit"
 *     val legacyTitle = exactId("TITLE") // "TITLE"
 * }
 * ```
 *
 * Optional: plain `const val` strings wrapped in [KifId] work as well. Prefer them for a list that
 * Swift tests read through a shared KMP framework.
 */
public abstract class KifScreenContract(
    public val screenName: String,
    public val idPrefix: String = "$screenName.",
) {
    private val registered = mutableListOf<KifId>()

    /** Every identifier declared by this contract, in declaration order. */
    public val allIds: List<KifId> get() = registered.toList()

    /** Identifier `idPrefix + name`. */
    protected fun id(name: String): KifId = register(KifId(idPrefix + name))

    /** Identifier used as is, for identifiers that already exist in the app. */
    protected fun exactId(value: String): KifId = register(KifId(value))

    private fun register(id: KifId): KifId {
        check(registered.none { it == id }) { "Duplicate id '$id' in contract '$screenName'" }
        registered += id
        return id
    }
}

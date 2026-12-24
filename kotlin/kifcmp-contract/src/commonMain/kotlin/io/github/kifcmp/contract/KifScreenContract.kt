package io.github.kifcmp.contract

/**
 * Identifiers of one screen, declared once and shared by the screen, its robots and the
 * generated Swift constants.
 *
 * ```
 * object LoginContract : KifScreenContract("login") {
 *     val email = id("email")           // "login.email"
 *     val submit = id("submit")         // "login.submit"
 *     val legacyTitle = exactId("TITLE") // "TITLE"
 * }
 * ```
 *
 * The Swift generator reads declarations as text, so arguments of [id], [exactId] and the
 * constructor must be string literals.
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

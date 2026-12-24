package io.github.kifcmp.gradle

/** Declaration that holds identifiers: an object, a class or a nested declaration. */
internal data class ContractNode(
    val name: String,
    val ids: MutableList<Pair<String, String>> = mutableListOf(),
    val children: MutableList<ContractNode> = mutableListOf(),
) {
    val isEmpty: Boolean get() = ids.isEmpty() && children.all { it.isEmpty }
}

/**
 * Reads identifiers from Kotlin sources without compiling them. Recognized declarations:
 * - `const val NAME = "value"` (or `: String`) inside any class or object;
 * - `val name = id("x")` inside `object X : KifScreenContract("screen")`, resolved with the
 *   contract prefix (`idPrefix = "..."` or `"screen."` by default);
 * - `val name = exactId("value")` and `val name = KifId("value")`.
 *
 * Values must be plain string literals. Anything else is skipped.
 */
internal object KotlinContractParser {
    private val declarationKeyword = Regex("""(?<![:.\w])(class|object|interface)(?!\w)""")
    private val declarationName = Regex("""^\s*([A-Za-z_]\w*)""")
    private val companionBefore = Regex("""\bcompanion\s*$""")
    private val statementAfterHeader = Regex("""[=;]|\b(fun|val|var|init|return|if|when|for|while)\b""")
    private const val LITERAL = """"((?:[^"\\$]|\\.)*)""""
    private val constVal = Regex("""\bconst\s+val\s+([A-Za-z_]\w*)\s*(?::\s*String\s*)?=\s*$LITERAL""")
    private val contractId = Regex("""\bval\s+([A-Za-z_]\w*)\s*(?::\s*KifId\s*)?=\s*id\(\s*$LITERAL\s*\)""")
    private val exactId = Regex("""\bval\s+([A-Za-z_]\w*)\s*(?::\s*KifId\s*)?=\s*(?:exactId|KifId)\(\s*$LITERAL\s*\)""")
    private val contractSuper = Regex("""\bKifScreenContract\s*\((.*)\)""", RegexOption.DOT_MATCHES_ALL)
    private val literal = Regex(LITERAL)
    private val namedPrefix = Regex("""\bidPrefix\s*=\s*$LITERAL""")

    fun parse(source: String): List<ContractNode> {
        val root = ContractNode("<file>")
        parseBody(stripComments(source), root, idPrefix = null)
        return root.children
    }

    private fun parseBody(body: String, node: ContractNode, idPrefix: String?) {
        val flat = StringBuilder()
        var segmentStart = 0
        var i = 0
        while (i < body.length) {
            val skip = skipLiteral(body, i)
            if (skip != i) {
                i = skip
                continue
            }
            if (body[i] == '{') {
                val header = body.substring(segmentStart, i)
                val end = matchingBrace(body, i)
                val inner = body.substring(i + 1, end)
                val declaration = parseHeader(header)
                flat.append(declaration?.let { header.substring(0, it.start) } ?: header).append(';')
                if (declaration != null) {
                    val child = ContractNode(declaration.name ?: "Companion")
                    parseBody(inner, child, contractPrefix(declaration.supertypes))
                    when {
                        declaration.isCompanion -> {
                            node.ids += child.ids
                            node.children += child.children
                        }
                        declaration.name != null -> node.children += child
                    }
                }
                i = end + 1
                segmentStart = i
                continue
            }
            i++
        }
        flat.append(body.substring(segmentStart))
        collectIds(flat.toString(), node, idPrefix)
    }

    private class Header(val start: Int, val name: String?, val isCompanion: Boolean, val supertypes: String)

    /** The declaration that owns the block after [header], or null for functions, lambdas and init blocks. */
    private fun parseHeader(header: String): Header? {
        val keyword = declarationKeyword.findAll(header).lastOrNull() ?: return null
        val rest = header.substring(keyword.range.last + 1)
        // `object Empty` without a body followed by `fun foo() {`: the block belongs to the function.
        if (statementAfterHeader.containsMatchIn(withoutParentheses(rest))) return null
        val nameMatch = declarationName.find(rest)
        val isCompanion = keyword.value == "object" && companionBefore.containsMatchIn(header.substring(0, keyword.range.first))
        val name = nameMatch?.groupValues?.get(1)
        if (name == null && !isCompanion) return null
        val supertypes = nameMatch?.let { rest.substring(it.range.last + 1) } ?: rest
        return Header(keyword.range.first, name, isCompanion, supertypes)
    }

    private fun collectIds(text: String, node: ContractNode, idPrefix: String?) {
        val found = mutableListOf<Pair<Int, Pair<String, String>>>()
        constVal.findAll(text).forEach { found += it.range.first to (it.groupValues[1] to unescape(it.groupValues[2])) }
        exactId.findAll(text).forEach { found += it.range.first to (it.groupValues[1] to unescape(it.groupValues[2])) }
        if (idPrefix != null) {
            contractId.findAll(text).forEach {
                found += it.range.first to (it.groupValues[1] to idPrefix + unescape(it.groupValues[2]))
            }
        }
        node.ids += found.sortedBy { it.first }.map { it.second }
    }

    private fun withoutParentheses(text: String): String = buildString {
        var depth = 0
        var i = 0
        while (i < text.length) {
            val skip = skipLiteral(text, i)
            if (skip != i) {
                i = skip
                continue
            }
            when (val c = text[i]) {
                '(' -> depth++
                ')' -> depth--
                else -> if (depth == 0) append(c)
            }
            i++
        }
    }

    private fun contractPrefix(supertypes: String): String? {
        val args = contractSuper.find(supertypes)?.groupValues?.get(1) ?: return null
        namedPrefix.find(args)?.let { return unescape(it.groupValues[1]) }
        val literals = literal.findAll(args).map { unescape(it.groupValues[1]) }.toList()
        return when {
            literals.size >= 2 -> literals[1]
            literals.size == 1 -> "${literals[0]}."
            else -> null
        }
    }

    private fun matchingBrace(text: String, open: Int): Int {
        var depth = 0
        var i = open
        while (i < text.length) {
            val skip = skipLiteral(text, i)
            if (skip != i) {
                i = skip
                continue
            }
            when (text[i]) {
                '{' -> depth++
                '}' -> if (--depth == 0) return i
            }
            i++
        }
        return text.length - 1
    }

    /** Returns the index after a string or char literal starting at [i], or [i] if there is none. */
    private fun skipLiteral(text: String, i: Int): Int {
        if (text.startsWith("\"\"\"", i)) {
            val end = text.indexOf("\"\"\"", i + 3)
            return if (end < 0) text.length else end + 3
        }
        val quote = text[i]
        if (quote != '"' && quote != '\'') return i
        var j = i + 1
        while (j < text.length && text[j] != quote) {
            if (text[j] == '\\') j++
            j++
        }
        return minOf(j + 1, text.length)
    }

    private fun stripComments(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        while (i < source.length) {
            val skip = skipLiteral(source, i)
            if (skip != i) {
                out.append(source, i, skip)
                i = skip
                continue
            }
            when {
                source.startsWith("//", i) -> {
                    val end = source.indexOf('\n', i).let { if (it < 0) source.length else it }
                    i = end
                }
                source.startsWith("/*", i) -> {
                    val end = source.indexOf("*/", i + 2).let { if (it < 0) source.length else it + 2 }
                    out.append(' ')
                    i = end
                }
                else -> out.append(source[i++])
            }
        }
        return out.toString()
    }

    private fun unescape(value: String): String = buildString {
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                append(
                    when (val next = value[i + 1]) {
                        'n' -> '\n'
                        't' -> '\t'
                        'r' -> '\r'
                        else -> next
                    },
                )
                i += 2
            } else {
                append(c)
                i++
            }
        }
    }
}

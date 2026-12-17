package io.github.tobsef.svgo

import io.github.tobsef.svgo.css.AtRule
import io.github.tobsef.svgo.css.AttribSelector
import io.github.tobsef.svgo.css.ClassSelector
import io.github.tobsef.svgo.css.CombinedSelector
import io.github.tobsef.svgo.css.CommentToken
import io.github.tobsef.svgo.css.CssNode
import io.github.tobsef.svgo.css.DeclarationNode
import io.github.tobsef.svgo.css.DimensionToken
import io.github.tobsef.svgo.css.FunctionBlock
import io.github.tobsef.svgo.css.FunctionSelector
import io.github.tobsef.svgo.css.HashSelector
import io.github.tobsef.svgo.css.NegationSelector
import io.github.tobsef.svgo.css.NumberToken
import io.github.tobsef.svgo.css.ParenthesesBlock
import io.github.tobsef.svgo.css.ParsedSelector
import io.github.tobsef.svgo.css.PercentageToken
import io.github.tobsef.svgo.css.PseudoSelector
import io.github.tobsef.svgo.css.QualifiedRule
import io.github.tobsef.svgo.css.SelectorNode
import io.github.tobsef.svgo.css.StringToken
import io.github.tobsef.svgo.css.TypeSelector
import io.github.tobsef.svgo.css.UrlToken
import io.github.tobsef.svgo.css.WhitespaceToken
import io.github.tobsef.svgo.css.parseDeclarationList
import io.github.tobsef.svgo.css.parseRuleList
import io.github.tobsef.svgo.css.parseSelectorGroup
import io.github.tobsef.svgo.css.parseSelectorGroupOrNull
import io.github.tobsef.svgo.css.parseStylesheet
import io.github.tobsef.svgo.css.serialize

/**
 * CSS parsing, selector matching and specificity.
 *
 * Replaces SVGO's use of `css-tree` (parsing), `css-select` (matching) and `csso`/`css-what`
 * (specificity, selector introspection) with pure-Kotlin equivalents. Matching runs directly
 * against the XAST node model. Pseudo-classes are treated transparently -- exactly mirroring SVGO,
 * which strips pseudo-class selectors before matching and marks the rule `dynamic` instead.
 */
public class Declaration(
    public val name: String,
    public var value: String,
    public val important: Boolean,
)

public class Rule(
    public val selector: String,
    public val specificity: IntArray,
    public val dynamic: Boolean,
    public val declarations: List<Declaration>,
)

// ---------------------------------------------------------------------------
// declaration parsing
// ---------------------------------------------------------------------------

/**
 * Declaration property name: lowercased, except custom properties (`--*`) which are case-sensitive
 * and must be preserved verbatim (like CSSO).
 */
internal fun declName(declaration: DeclarationNode): String =
    if (declaration.name.startsWith("--")) declaration.name else declaration.lowerName

private fun serializeValue(tokens: List<CssNode>): String = serialize(tokens).trim()

public fun parseStyleDeclarations(css: String): List<Declaration> =
    parseDeclarationList(css).filterIsInstance<DeclarationNode>().map {
        Declaration(declName(it), serializeValue(it.value), it.important)
    }

// ---------------------------------------------------------------------------
// stylesheet parsing
// ---------------------------------------------------------------------------

private val KEYFRAME_ATRULES = setOf("keyframes", "-webkit-keyframes", "-o-keyframes", "-moz-keyframes")

internal fun declarationsOf(content: List<CssNode>): List<Declaration> =
    parseDeclarationList(content).filterIsInstance<DeclarationNode>().map {
        Declaration(declName(it), serializeValue(it.value), it.important)
    }

private fun rulesFromQualified(rule: QualifiedRule, dynamic: Boolean): List<Rule> {
    val prelude = serialize(rule.prelude).trim()
    val declarations = declarationsOf(rule.content ?: emptyList())

    val rules = ArrayList<Rule>()
    // a prelude may hold multiple comma-separated selectors
    for (rawSelector in splitSelectorList(prelude)) {
        val selectorText = rawSelector.trim()
        if (selectorText.isEmpty()) continue
        val parsed = parseSelectorGroupOrNull(selectorText) ?: continue
        for (selector in parsed) {
            val hasPseudo = hasPseudoClass(selector.parsedTree) || selector.pseudoElement != null
            rules.add(
                Rule(
                    selector = selectorText,
                    specificity = selector.specificity(),
                    dynamic = hasPseudo || dynamic,
                    declarations = declarations,
                ),
            )
        }
    }
    return rules
}

/** Split a selector list on commas that are not inside brackets/parens. */
internal fun splitSelectorList(prelude: String): List<String> {
    val parts = ArrayList<String>()
    var depth = 0
    var quote = '\u0000'
    val current = StringBuilder()
    for (ch in prelude) {
        if (quote != '\u0000') {
            current.append(ch)
            if (ch == quote) quote = '\u0000'
            continue
        }
        when {
            ch == '"' || ch == '\'' -> {
                quote = ch; current.append(ch)
            }
            ch == '(' || ch == '[' -> {
                depth++; current.append(ch)
            }
            ch == ')' || ch == ']' -> {
                depth--; current.append(ch)
            }
            ch == ',' && depth == 0 -> {
                parts.add(current.toString()); current.clear()
            }
            else -> current.append(ch)
        }
    }
    if (current.isNotEmpty()) parts.add(current.toString())
    return parts
}

public fun parseStylesheetRules(css: String, dynamic: Boolean): List<Rule> {
    val rules = ArrayList<Rule>()
    for (node in parseStylesheet(css)) {
        when (node) {
            is QualifiedRule -> rules.addAll(rulesFromQualified(node, dynamic))
            is AtRule -> {
                if (node.lowerAtKeyword in KEYFRAME_ATRULES) continue
                // descend into nested rules (e.g. @media) marking them dynamic
                val content = node.content ?: continue
                for (inner in parseRuleList(content)) {
                    if (inner is QualifiedRule) rules.addAll(rulesFromQualified(inner, true))
                }
            }
            else -> {}
        }
    }
    return rules
}

// ---------------------------------------------------------------------------
// selector matching
// ---------------------------------------------------------------------------

internal fun hasPseudoClass(tree: SelectorNode): Boolean = when (tree) {
    is PseudoSelector, is FunctionSelector, is NegationSelector -> true
    is HashSelector -> hasPseudoClass(tree.selector)
    is ClassSelector -> hasPseudoClass(tree.selector)
    is AttribSelector -> hasPseudoClass(tree.selector)
    is CombinedSelector -> hasPseudoClass(tree.selector) || hasPseudoClass(tree.subselector)
    is TypeSelector -> false
}

private fun getClasses(node: Element): List<String> {
    val classes = node.attributes["class"] ?: return emptyList()
    return classes.split(' ', '\t', '\n', '\r').filter { it.isNotEmpty() }
}

private fun attrMatches(node: Element, tree: AttribSelector): Boolean {
    val actual = node.attributes[tree.attrib]
    val expected = tree.value
    if (tree.operator == "exists") return actual != null
    if (actual == null) return false
    return when (tree.operator) {
        "=" -> actual == expected
        "~=" -> expected != null && actual.split(' ', '\t', '\n', '\r').contains(expected)
        "|=" -> actual == expected || (expected != null && actual.startsWith("$expected-"))
        "^=" -> !expected.isNullOrEmpty() && actual.startsWith(expected)
        "$=" -> !expected.isNullOrEmpty() && actual.endsWith(expected)
        "*=" -> !expected.isNullOrEmpty() && actual.contains(expected)
        "!=" -> actual != expected
        else -> false
    }
}

private fun elementSiblings(parent: XastParent?): List<Element> =
    parent?.children?.filterIsInstance<Element>() ?: emptyList()

/** Pseudo-classes evaluated by the client only; in strict mode they never match. */
private val DYNAMIC_PSEUDOS = setOf(
    "hover", "focus", "active", "visited", "link", "target", "focus-within",
    "focus-visible", "any-link", "checked", "disabled", "enabled", "required",
    "optional", "read-only", "read-write", "default", "valid", "invalid",
    "in-range", "out-of-range", "placeholder-shown", "autofill", "playing",
    "paused", "current", "past", "future",
)

private val STRUCTURAL_PSEUDOS = setOf(
    "root", "empty", "first-child", "last-child", "only-child",
    "first-of-type", "last-of-type", "only-of-type",
)

private fun structuralPseudo(node: Element, ident: String, parents: Map<XastNode, XastParent?>): Boolean {
    val parent = parents[node]
    val siblings = elementSiblings(parent)
    val index = siblings.indexOfIdentity(node)
    return when (ident) {
        "root" -> parent == null || parent is Root
        "empty" -> node.children.isEmpty()
        "first-child" -> index == 0
        "last-child" -> index == siblings.size - 1
        "only-child" -> siblings.size == 1
        "first-of-type" -> nthOfTypeIndex(siblings, node) == 0
        "last-of-type" -> siblings.lastOrNull { it.name == node.name } === node
        "only-of-type" -> siblings.count { it.name == node.name } == 1
        else -> false
    }
}

private fun nthOfTypeIndex(siblings: List<Element>, node: Element): Int {
    var count = 0
    for (sibling in siblings) {
        if (sibling.name == node.name) {
            if (sibling === node) return count
            count++
        }
    }
    return -1
}

private val NTH_EXPRESSION = Regex("""^([+-]?\d*)n\s*([+-]\s*\d+)?$""")

private fun nthMatches(expression: String, indexOneBased: Int): Boolean {
    val normalized = expression.trim().lowercase()
    val a: Int
    val b: Int
    when {
        normalized == "odd" -> {
            a = 2; b = 1
        }
        normalized == "even" -> {
            a = 2; b = 0
        }
        else -> {
            val match = NTH_EXPRESSION.matchEntire(normalized.replace(" ", ""))
            if (match != null) {
                val aText = match.groupValues[1]
                a = when (aText) {
                    "", "+" -> 1
                    "-" -> -1
                    else -> aText.toInt()
                }
                b = match.groupValues[2].replace(" ", "").let { if (it.isEmpty()) 0 else it.toInt() }
            } else {
                val literal = normalized.toIntOrNull() ?: return false
                a = 0
                b = literal
            }
        }
    }
    if (a == 0) return indexOneBased == b
    val n = (indexOneBased - b).toDouble() / a
    return n >= 0 && n == kotlin.math.floor(n)
}

internal fun matchTree(
    tree: SelectorNode,
    node: XastNode?,
    parents: Map<XastNode, XastParent?>,
    strict: Boolean,
): Boolean {
    if (node !is Element) return false

    when (tree) {
        is TypeSelector -> return tree.element == null || tree.element == "*" || tree.element == node.name

        is HashSelector ->
            return node.attributes["id"] == tree.id && matchTree(tree.selector, node, parents, strict)

        is ClassSelector ->
            return getClasses(node).contains(tree.className) && matchTree(tree.selector, node, parents, strict)

        is AttribSelector ->
            return attrMatches(node, tree) && matchTree(tree.selector, node, parents, strict)

        is PseudoSelector -> {
            if (!strict) return matchTree(tree.selector, node, parents, strict)
            val ident = tree.ident.lowercase()
            if (ident in DYNAMIC_PSEUDOS) return false
            if (ident in STRUCTURAL_PSEUDOS) {
                return structuralPseudo(node, ident, parents) && matchTree(tree.selector, node, parents, strict)
            }
            // unknown pseudo-class in strict mode: do not match
            return false
        }

        is FunctionSelector -> {
            val name = tree.name.lowercase()
            if (name == "not") {
                val inner = parseSelectorGroupOrNull(tree.arguments)
                    ?: return matchTree(tree.selector, node, parents, strict)
                val negated = inner.any { matchTree(it.parsedTree, node, parents, strict) }
                return !negated && matchTree(tree.selector, node, parents, strict)
            }
            if (strict && name in NTH_FUNCTIONS) {
                val parent = parents[node]
                val siblings = elementSiblings(parent)
                val index = when (name) {
                    "nth-child" -> siblings.indexOfIdentity(node) + 1
                    "nth-last-child" -> siblings.size - siblings.indexOfIdentity(node)
                    "nth-of-type" -> nthOfTypeIndex(siblings, node) + 1
                    else -> {
                        val same = siblings.filter { it.name == node.name }
                        same.size - same.indexOfIdentity(node)
                    }
                }
                return nthMatches(tree.arguments, index) && matchTree(tree.selector, node, parents, strict)
            }
            if (strict) return false
            return matchTree(tree.selector, node, parents, strict)
        }

        is NegationSelector -> {
            val negated = matchTree(tree.subselector, node, parents, strict)
            return !negated && matchTree(tree.selector, node, parents, strict)
        }

        is CombinedSelector -> {
            if (!matchTree(tree.subselector, node, parents, strict)) return false
            val parent = parents[node]
            when (tree.combinator) {
                " " -> {
                    var ancestor = parents[node]
                    while (ancestor is Element) {
                        if (matchTree(tree.selector, ancestor, parents, strict)) return true
                        ancestor = parents[ancestor]
                    }
                    return false
                }

                ">" -> return parent != null && matchTree(tree.selector, parent, parents, strict)

                "+" -> {
                    val siblings = elementSiblings(parent)
                    val index = siblings.indexOfIdentity(node)
                    return index > 0 && matchTree(tree.selector, siblings[index - 1], parents, strict)
                }

                "~" -> {
                    val siblings = elementSiblings(parent)
                    val index = siblings.indexOfIdentity(node)
                    for (i in 0 until index) {
                        if (matchTree(tree.selector, siblings[i], parents, strict)) return true
                    }
                    return false
                }

                else -> return false
            }
        }
    }
}

private val NTH_FUNCTIONS = setOf("nth-child", "nth-last-child", "nth-of-type", "nth-last-of-type")

public fun matches(
    node: XastNode,
    selector: String,
    parents: Map<XastNode, XastParent?> = emptyMap(),
    strict: Boolean = false,
): Boolean {
    if (selector == "") return false
    val parsed = parseSelectorGroupOrNull(selector) ?: return false
    return parsed.any { matchTree(it.parsedTree, node, parents, strict) }
}

internal fun buildParents(
    node: XastNode,
    parents: MutableMap<XastNode, XastParent?>,
    parent: XastParent? = null,
) {
    parents[node] = parent
    if (node is XastParent) {
        for (child in node.children) buildParents(child, parents, node)
    }
}

/** Throws [io.github.tobsef.svgo.css.SelectorSyntaxException] when the selector is malformed. */
public fun querySelectorAll(
    node: XastParent,
    selector: String,
    parents: Map<XastNode, XastParent?>? = null,
    strict: Boolean = true,
): List<Element> {
    val resolvedParents = parents ?: LinkedHashMap<XastNode, XastParent?>().also { buildParents(node, it) }
    val parsed: List<ParsedSelector> = parseSelectorGroup(selector)
    val results = ArrayList<Element>()

    fun walk(current: XastParent) {
        for (child in current.children) {
            if (child is Element) {
                if (parsed.any { matchTree(it.parsedTree, child, resolvedParents, strict) }) results.add(child)
                walk(child)
            }
        }
    }

    walk(node)
    return results
}

public fun querySelector(
    node: XastParent,
    selector: String,
    parents: Map<XastNode, XastParent?>? = null,
    strict: Boolean = true,
): Element? = querySelectorAll(node, selector, parents, strict).firstOrNull()

public fun compareSpecificity(a: IntArray, b: IntArray): Int {
    for (i in 0 until 3) {
        val av = if (i < a.size) a[i] else 0
        val bv = if (i < b.size) b[i] else 0
        if (av < bv) return -1
        if (av > bv) return 1
    }
    return 0
}

// ---------------------------------------------------------------------------
// minification (csso-style value minification, whitespace/comment removal)
// ---------------------------------------------------------------------------

private val REG_SHORT_HEX = Regex("""^#(([0-9a-fA-F])\2){3}$""")

/**
 * csso-style number minification: drop a leading `+`, insignificant leading zeros (`0.5` -> `.5`)
 * and trailing fraction zeros (`1.50` -> `1.5`, `1.0` -> `1`). Scientific notation is left as-is.
 */
internal fun minNumberRepr(representation: String): String {
    if ('e' in representation || 'E' in representation) return representation
    var s = representation
    var sign = ""
    if (s.startsWith("+") || s.startsWith("-")) {
        if (s[0] == '-') sign = "-"
        s = s.substring(1)
    }
    s = if ('.' in s) {
        val dot = s.indexOf('.')
        val fraction = s.substring(dot + 1).trimEnd('0')
        val integer = s.substring(0, dot).trimStart('0')
        if (fraction.isNotEmpty()) "$integer.$fraction" else integer.ifEmpty { "0" }
    } else {
        s.trimStart('0').ifEmpty { "0" }
    }
    return sign + s
}

internal fun minHex(value: String): String {
    var result = value
    if (REG_SHORT_HEX.matches(result)) {
        result = "#" + result[1] + result[3] + result[5]
    }
    val lower = result.lowercase()
    return colorsShortNames[lower] ?: lower
}

internal fun minColorName(name: String): String? = colorsNames[name.lowercase()]?.let { minHex(it) }

/**
 * Which tags, ids and classes actually occur in the document.
 *
 * Mirrors the `usage` object SVGO hands to csso: a rule whose every selector references something
 * absent from the document can never match and is dropped. A `null` list disables that dimension.
 */
public class CssUsage(
    public val tags: Set<String>? = null,
    public val ids: Set<String>? = null,
    public val classes: Set<String>? = null,
) {
    internal val isEmpty: Boolean get() = tags == null && ids == null && classes == null
}

/**
 * Whether a selector can still match something in the document.
 *
 * Like csso, contents of `:not()` are ignored, and other functional pseudo-classes are treated as
 * opaque (never a reason to drop a rule).
 */
internal fun selectorIsUsable(tree: SelectorNode, usage: CssUsage): Boolean = when (tree) {
    is TypeSelector ->
        tree.element == null || usage.tags == null || tree.element.lowercase() in usage.tags
    is HashSelector ->
        (usage.ids == null || tree.id in usage.ids) && selectorIsUsable(tree.selector, usage)
    is ClassSelector ->
        (usage.classes == null || tree.className in usage.classes) && selectorIsUsable(tree.selector, usage)
    is AttribSelector -> selectorIsUsable(tree.selector, usage)
    is PseudoSelector -> selectorIsUsable(tree.selector, usage)
    is FunctionSelector -> selectorIsUsable(tree.selector, usage)
    is NegationSelector -> selectorIsUsable(tree.selector, usage)
    is CombinedSelector ->
        selectorIsUsable(tree.selector, usage) && selectorIsUsable(tree.subselector, usage)
}

/** css-tree's `keyword().basename`: strip a vendor prefix from an at-rule name. */
internal fun atRuleBasename(name: String): String {
    val lower = name.lowercase()
    if (lower.startsWith("-")) {
        val second = lower.indexOf('-', 1)
        if (second > 0) return lower.substring(second + 1)
    }
    return lower
}

/**
 * csso/csstree-style at-rule prelude generation: whitespace runs collapse to a single space, except
 * around `(`, `:` and `,` -- so `(max-width: 200px)` becomes `(max-width:200px)` -- and `url()`
 * arguments are unquoted where possible.
 */
public fun generateAtRulePrelude(tokens: List<CssNode>): String {
    val out = ArrayList<String>()
    var pendingWhitespace = false
    for (token in tokens) {
        if (token is WhitespaceToken) {
            pendingWhitespace = true
            continue
        }
        if (token is CommentToken) continue
        val text = when (token) {
            is ParenthesesBlock -> "(" + generateAtRulePrelude(token.content) + ")"
            is FunctionBlock ->
                if (token.lowerName == "url") {
                    val inner = token.arguments.filterNot { it is WhitespaceToken || it is CommentToken }
                    val single = inner.singleOrNull()
                    if (single is StringToken) {
                        encodeUrl(single.value)
                    } else {
                        token.name + "(" + generateAtRulePrelude(token.arguments) + ")"
                    }
                } else {
                    token.name + "(" + generateAtRulePrelude(token.arguments) + ")"
                }
            is UrlToken -> encodeUrl(token.value)
            is StringToken -> encodeStringShortest(token.value)
            is NumberToken -> minNumberRepr(token.representation)
            is PercentageToken -> minNumberRepr(token.representation) + "%"
            is DimensionToken -> minNumberRepr(token.representation) + token.unit
            else -> token.serialize()
        }
        if (text.isEmpty()) continue
        if (out.isNotEmpty() && pendingWhitespace) {
            val previous = out.last().last()
            val next = text.first()
            if (previous !in "(:,/" && next !in "):,") out.add(" ")
        }
        pendingWhitespace = false
        out.add(text)
    }
    return out.joinToString("")
}

private val TRIM_AROUND = "{};:,>+~()"

internal fun minifyWhitespaceOnly(css: String, preserveExclamation: Boolean = true): String {
    val out = StringBuilder()
    var i = 0
    val n = css.length
    while (i < n) {
        val ch = css[i]
        // comments
        if (ch == '/' && i + 1 < n && css[i + 1] == '*') {
            var end = css.indexOf("*/", i + 2)
            if (end == -1) end = n - 2
            if (preserveExclamation && i + 2 < n && css[i + 2] == '!') out.append(css, i, end + 2)
            i = end + 2
            continue
        }
        // strings
        if (ch == '"' || ch == '\'') {
            var j = i + 1
            while (j < n && css[j] != ch) {
                if (css[j] == '\\') j++
                j++
            }
            out.append(css, i, minOf(j + 1, n))
            i = j + 1
            continue
        }
        // unquoted url( ... )
        if ((ch == 'u' || ch == 'U') && i + 4 <= n && css.substring(i, i + 4).lowercase() == "url(") {
            var depth = 1
            var j = i + 4
            while (j < n && depth > 0) {
                when {
                    css[j] == '"' || css[j] == '\'' -> {
                        val quote = css[j]
                        j++
                        while (j < n && css[j] != quote) {
                            if (css[j] == '\\') j++
                            j++
                        }
                    }
                    css[j] == '(' -> depth++
                    css[j] == ')' -> depth--
                }
                j++
            }
            out.append(css, i, minOf(j, n))
            i = j
            continue
        }
        // whitespace runs
        if (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n' || ch == '\u000C') {
            var j = i
            while (j < n && (css[j] == ' ' || css[j] == '\t' || css[j] == '\r' || css[j] == '\n' || css[j] == '\u000C')) j++
            val previous = out.lastOrNull()
            val next = if (j < n) css[j] else null
            val drop = previous == null || next == null ||
                TRIM_AROUND.indexOf(previous) >= 0 || TRIM_AROUND.indexOf(next) >= 0
            if (!drop) out.append(' ')
            i = j
            continue
        }
        out.append(ch)
        i++
    }
    return out.toString().replace(";}", "}").trim()
}
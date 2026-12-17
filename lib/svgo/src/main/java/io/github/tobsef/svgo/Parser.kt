package io.github.tobsef.svgo

/**
 * SVG (XML) string -> XAST parser. Port of `lib/parser.js`.
 *
 * The upstream parser is built on the `sax` package configured with `strict, xmlns, position` but
 * `normalize:false, trim:false, lowercase`. This is a hand-rolled tolerant tokenizer reproducing
 * the observable behavior SVGO depends on:
 *
 * * attribute values are preserved verbatim (whitespace is *not* normalized; the `cleanupAttrs`
 *   plugin is responsible for that),
 * * text is trimmed and dropped when empty, except inside "text" elements ([textElems]) where it is
 *   preserved,
 * * comments are trimmed,
 * * `<!DOCTYPE>` internal entity declarations are parsed and applied.
 */
public class SvgoParserError(
    public val reason: String,
    public val line: Int,
    public val column: Int,
    public val source: String,
    public val file: String? = null,
) : Exception("${file ?: "<input>"}:$line:$column: $reason")

private val ENTITY_DECL = Regex("""<!ENTITY\s+(\S+)\s+(?:'([^']+)'|"([^"]+)")\s*>""")

private val BASE_ENTITIES = mapOf(
    "lt" to "<",
    "gt" to ">",
    "amp" to "&",
    "apos" to "'",
    "quot" to "\"",
)

private val ATTR_RE = Regex("""([^\s"'>/=]+)(?:\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s"'>`]+)))?""")
private val ENTITY_REF = Regex("""&([^;]+);""")
private val TAG_NAME = Regex("""\s*([^\s/>]+)""")

private fun decodeEntities(text: String, entities: Map<String, String>): String {
    if ('&' !in text) return text
    return ENTITY_REF.replace(text) { match ->
        val body = match.groupValues[1]
        when {
            body.startsWith("#x") || body.startsWith("#X") ->
                body.substring(2).toIntOrNull(16)?.let { codePointToString(it) } ?: match.value
            body.startsWith("#") ->
                body.substring(1).toIntOrNull(10)?.let { codePointToString(it) } ?: match.value
            else -> entities[body] ?: match.value
        }
    }
}

private fun codePointToString(codePoint: Int): String {
    if (codePoint < 0 || codePoint > 0x10FFFF) return ""
    if (codePoint <= 0xFFFF) return codePoint.toChar().toString()
    val adjusted = codePoint - 0x10000
    val high = (0xD800 + (adjusted shr 10)).toChar()
    val low = (0xDC00 + (adjusted and 0x3FF)).toChar()
    return charArrayOf(high, low).concatToString()
}

public fun parseSvg(data: String, from: String? = null): Root {
    val root = Root()
    var current: XastParent = root
    val stack = ArrayList<XastParent>().apply { add(root) }
    val entities = LinkedHashMap(BASE_ENTITIES)

    fun push(node: XastChild) {
        current.children.add(node)
    }

    fun positionOf(index: Int): Pair<Int, Int> {
        var line = 1
        for (i in 0 until index) if (data[i] == '\n') line++
        val lastNewline = data.lastIndexOf('\n', index - 1)
        return line to (index - lastNewline)
    }

    fun fail(message: String, index: Int): Nothing {
        val (line, column) = positionOf(index)
        throw SvgoParserError(message, line, column, data, from)
    }

    var i = 0
    val n = data.length
    while (i < n) {
        val lt = data.indexOf('<', i)
        if (lt == -1) {
            emitText(data.substring(i), current, entities, ::push)
            break
        }
        if (lt > i) emitText(data.substring(i, lt), current, entities, ::push)

        when {
            data.startsWith("<!--", lt) -> {
                val end = data.indexOf("-->", lt + 4)
                if (end == -1) fail("Unterminated comment", lt)
                push(Comment(data.substring(lt + 4, end).trim()))
                i = end + 3
            }

            data.startsWith("<![CDATA[", lt) -> {
                val end = data.indexOf("]]>", lt + 9)
                if (end == -1) fail("Unterminated CDATA", lt)
                push(Cdata(data.substring(lt + 9, end)))
                i = end + 3
            }

            data.startsWith("<!DOCTYPE", lt) || data.startsWith("<!doctype", lt) -> {
                val end = findDoctypeEnd(data, lt)
                if (end == -1) fail("Unterminated doctype", lt)
                // store just the part after "<!DOCTYPE" like SVGO (sax gives the doctype text
                // without the surrounding markup delimiters)
                val inner = data.substring(lt + "<!DOCTYPE".length, end)
                push(Doctype("svg", mutableMapOf("doctype" to inner)))
                for (match in ENTITY_DECL.findAll(data.substring(lt, minOf(end + 1, n)))) {
                    val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
                    entities[match.groupValues[1]] = value
                }
                i = end + 1
            }

            data.startsWith("<?", lt) -> {
                val end = data.indexOf("?>", lt + 2)
                if (end == -1) fail("Unterminated processing instruction", lt)
                val body = data.substring(lt + 2, end)
                val trimmed = body.trimStart()
                val space = trimmed.indexOfFirst { it == ' ' || it == '\t' || it == '\n' || it == '\r' }
                val name = if (space < 0) trimmed else trimmed.substring(0, space)
                val value = if (space < 0) "" else trimmed.substring(space).trimStart()
                push(Instruction(name, value))
                i = end + 2
            }

            data.startsWith("</", lt) -> {
                val end = data.indexOf('>', lt + 2)
                if (end == -1) fail("Unterminated closing tag", lt)
                if (stack.size > 1) stack.removeAt(stack.size - 1)
                current = stack[stack.size - 1]
                i = end + 1
            }

            else -> {
                val end = findTagEnd(data, lt)
                if (end == -1) fail("Unterminated tag", lt)
                var raw = data.substring(lt + 1, end)
                val selfClosing = raw.endsWith("/")
                if (selfClosing) raw = raw.substring(0, raw.length - 1)
                val nameMatch = TAG_NAME.matchAt(raw, 0) ?: fail("Invalid tag", lt)
                val name = nameMatch.groupValues[1]
                val attributes = parseAttributes(raw.substring(nameMatch.range.last + 1), entities)
                val element = Element(name, attributes, mutableListOf())
                push(element)
                if (!selfClosing) {
                    current = element
                    stack.add(element)
                }
                i = end + 1
            }
        }
    }

    return root
}

private fun emitText(
    text: String,
    current: XastParent,
    entities: Map<String, String>,
    push: (XastChild) -> Unit,
) {
    // root-level whitespace/text: SVGO ignores text outside of elements
    if (current !is Element) return
    val decoded = decodeEntities(text, entities)
    if (current.name in textElems) {
        push(Text(decoded))
    } else {
        val value = decoded.trim()
        if (value != "") push(Text(value))
    }
}

private fun parseAttributes(text: String, entities: Map<String, String>): MutableMap<String, String?> {
    val attributes = LinkedHashMap<String, String?>()
    for (match in ATTR_RE.findAll(text)) {
        val name = match.groupValues[1]
        if (name.isEmpty()) continue
        val raw = match.groups[2]?.value ?: match.groups[3]?.value ?: match.groups[4]?.value ?: ""
        attributes[name] = decodeEntities(raw, entities)
    }
    return attributes
}

/** Find the `>` that closes a start tag, skipping quoted attribute values. */
private fun findTagEnd(data: String, start: Int): Int {
    var i = start + 1
    var quote = '\u0000'
    while (i < data.length) {
        val ch = data[i]
        if (quote != '\u0000') {
            if (ch == quote) quote = '\u0000'
        } else if (ch == '"' || ch == '\'') {
            quote = ch
        } else if (ch == '>') {
            return i
        }
        i++
    }
    return -1
}

/** Find the `>` closing a DOCTYPE, accounting for an internal subset `[...]`. */
private fun findDoctypeEnd(data: String, start: Int): Int {
    var i = start
    var depth = 0
    var quote = '\u0000'
    while (i < data.length) {
        val ch = data[i]
        if (quote != '\u0000') {
            if (ch == quote) quote = '\u0000'
        } else when (ch) {
            '"', '\'' -> quote = ch
            '[' -> depth++
            ']' -> depth--
            '>' -> if (depth <= 0) return i
        }
        i++
    }
    return -1
}
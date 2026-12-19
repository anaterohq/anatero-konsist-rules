package com.anatero.konsist.rules

/** [source] without its comments, and with what its string literals hold blanked unless [strings]. Code inside `${ }` stays. */
internal fun strip(source: String, strings: Boolean): String = Stripper(source, strings).run()

private class Stripper(private val s: String, private val strings: Boolean) {
    private val out = StringBuilder(s.length)
    private var i = 0

    fun run(): String {
        code(template = false)
        return out.toString()
    }

    private fun at(text: String) = s.startsWith(text, i)

    private fun code(template: Boolean) {
        var depth = 0
        while (i < s.length) {
            val c = s[i]
            when {
                at("//") -> while (i < s.length && s[i] != '\n') i++
                at("/*") -> comment()
                at("\"\"\"") -> string(raw = true)
                c == '"' -> string(raw = false)
                c == '\'' -> char()
                template && c == '}' && depth == 0 -> return
                else -> {
                    if (template && c == '{') depth++
                    if (template && c == '}') depth--
                    out.append(c)
                    i++
                }
            }
        }
    }

    private fun comment() {
        var depth = 0
        while (i < s.length) {
            when {
                at("/*") -> { depth++; i += 2 }
                at("*/") -> { depth--; i += 2; if (depth == 0) return }
                else -> { if (s[i] == '\n') out.append('\n'); i++ }
            }
        }
    }

    private fun string(raw: Boolean) {
        val quote = if (raw) "\"\"\"" else "\""
        out.append(quote)
        i += quote.length
        while (i < s.length) {
            when {
                !raw && s[i] == '\\' -> { if (strings) out.append(s, i, minOf(i + 2, s.length)); i += 2 }
                at("\${") -> {
                    out.append("\${")
                    i += 2
                    code(template = true)
                    if (i < s.length) { out.append('}'); i++ }
                }
                raw && at(quote) -> {
                    var end = i
                    while (end < s.length && s[end] == '"') end++
                    if (strings) out.append(s, i, end - 3)
                    out.append(quote)
                    i = end
                    return
                }
                !raw && s[i] == '"' -> { out.append('"'); i++; return }
                !raw && s[i] == '\n' -> return
                else -> { if (strings || s[i] == '\n') out.append(s[i]); i++ }
            }
        }
    }

    private fun char() {
        val start = i + 1
        val end = s.indexOf('\'', if (start < s.length && s[start] == '\\') start + 2 else start + 1)
        if (end == -1 || end - start > 7 || s.substring(start, end).contains('\n')) {
            out.append('\'')
            i++
            return
        }
        out.append('\'')
        if (strings) out.append(s, start, end)
        out.append('\'')
        i = end + 1
    }
}

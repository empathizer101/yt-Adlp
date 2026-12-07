package com.empathizer101.ytadlp.data

object CliTokenizer {
    /**
     * Quote-aware tokenizer matching shlex-style CLI flags for Custom Syntax input.
     */
    fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inSingle = false
        var inDouble = false
        var escaping = false
        var hasToken = false

        for (ch in input) {
            if (escaping) {
                current.append(ch)
                escaping = false
                hasToken = true
                continue
            }
            when {
                ch == '\\' && !inSingle -> {
                    escaping = true
                    hasToken = true
                }
                ch == '\'' && !inDouble -> {
                    inSingle = !inSingle
                    hasToken = true
                }
                ch == '"' && !inSingle -> {
                    inDouble = !inDouble
                    hasToken = true
                }
                ch.isWhitespace() && !inSingle && !inDouble -> {
                    if (hasToken) {
                        result.add(current.toString())
                        current.setLength(0)
                        hasToken = false
                    }
                }
                else -> {
                    current.append(ch)
                    hasToken = true
                }
            }
        }
        if (hasToken) {
            result.add(current.toString())
        }
        return result
    }

    /**
     * Format a list of tokens into a shlex-safe yt-dlp config line.
     */
    fun formatConfLine(tokens: List<String>): String {
        return tokens.joinToString(" ") { quoteIfNeeded(it) }
    }

    fun quoteIfNeeded(token: String): String {
        if (token.isEmpty()) return "\"\""
        val needsQuotes = token.any { it.isWhitespace() || it == '"' || it == '\'' || it == '#' || it == ';' || it == '\\' }
        if (!needsQuotes) return token
        val escaped = token.replace("\\", "\\\\").replace("\"", "\\\"")
        return "\"$escaped\""
    }
}

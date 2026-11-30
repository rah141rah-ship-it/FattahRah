package ir.fattahrah.app.data

/**
 * Builds a conservative FTS4 expression from user-entered words.
 * User-supplied FTS operators are treated as plain text.
 */
fun toFtsExpression(input: String): String =
    input.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(8)
        .joinToString(" AND ") { word -> "\"" + word.replace("\"", "") + "\"" }

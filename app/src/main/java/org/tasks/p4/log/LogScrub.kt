package org.tasks.p4.log

/** Removes passwords, keys, addresses and the texts of the tasks before a line is stored. */
object LogScrub {
    private const val HIDDEN = "***"
    private const val MAX_LENGTH = 400
    private const val FRAMES = 5

    // The entities of the app already hide these fields; this is for everything else.
    // The text may contain any character, so the rest of the line goes too.
    private val TEXT_FIELD = Regex(
        """(?i)\b(title|notes|description|summary|name|display_?name|content|contentText|comment|message|address|phone|query|ics|vtodo|JSON input)(=|: |":)(?!██|null\b|\d+\b).*""",
        RegexOption.DOT_MATCHES_ALL,
    )
    private val SQL = Regex("""(?i)\b(SELECT|INSERT|UPDATE|DELETE)\b.*""", RegexOption.DOT_MATCHES_ALL)
    private val URI = Regex("""\b(content|file)://\S+""")
    private val URL_QUERY = Regex("""(https?://[^\s?"]+)\?\S*""")
    private val AUTHORIZATION = Regex("""(?i)\b(bearer|basic)\s+\S+""")
    private val SECRET = Regex(
        """(?i)([\w.-]*(?:token|password|passwd|secret|api_?-?key|authorization|cookie|credential|username|account_?name|login)[\w-]*"?\s*[=:]\s*)("[^"]*"|[^\s,;)}&]+)"""
    )
    private val EMAIL = Regex("""[\w.+%-]+@[\w-]+(\.[\w-]+)+""")
    private val GOOGLE_TOKEN = Regex("""ya29\.\S+""")
    private val OPAQUE = Regex("""[A-Za-z0-9_\-+=]{40,}""")
    private val SPACE = Regex("""\s+""")

    fun clean(text: String): String =
        text
            .replace(URI) { "${it.groupValues[1]}://$HIDDEN" }
            .replace(URL_QUERY) { it.groupValues[1] }
            .replace(AUTHORIZATION) { "${it.groupValues[1]} $HIDDEN" }
            .replace(SECRET) { it.groupValues[1] + HIDDEN }
            .replace(EMAIL, HIDDEN)
            .replace(GOOGLE_TOKEN, HIDDEN)
            .replace(OPAQUE, HIDDEN)
            .replace(TEXT_FIELD) { it.groupValues[1] + it.groupValues[2] + HIDDEN }
            .replace(SQL) { "${it.groupValues[1]} $HIDDEN" }
            .replace(SPACE, " ")
            .trim()
            .take(MAX_LENGTH)

    /** One line: the message, the error and where it happened. */
    fun line(message: String, error: Throwable?): String {
        if (error == null) return clean(message)
        // Timber adds the whole stack trace to the message.
        val text = message.substringBefore(error.toString()).trim()
        val causes = generateSequence(error) { it.cause }
            .take(3)
            .joinToString(" < ") { "${it.javaClass.simpleName}: ${clean(it.message.orEmpty())}" }
        val frames = error.stackTrace.take(FRAMES)
            .joinToString(" ") { "${it.fileName ?: it.className}:${it.lineNumber}" }
        return listOf(clean(text).take(MAX_LENGTH / 2), causes.take(MAX_LENGTH / 2), "at $frames")
            .filter { it.isNotEmpty() }
            .joinToString(" | ")
    }
}

package org.tasks.p4.log

/** The last lines of the log. Equal consecutive lines are counted instead of repeated. */
class LogBuffer(private val kept: Int = 1500, private val maximum: Int = 2000) {
    private val lines = ArrayDeque<String>()
    private var last: String? = null
    private var time = ""
    private var repeated = 0

    val size: Int get() = lines.size + if (last == null) 0 else 1
    val bytes: Long get() = all().sumOf { it.toByteArray().size + 1L }

    fun load(stored: List<String>) {
        stored.takeLast(kept).forEach { lines.addLast(it) }
    }

    fun add(time: String, text: String) {
        if (text == last) {
            repeated++
            return
        }
        settle()
        this.time = time
        last = text
        repeated = 1
    }

    fun all(): List<String> = lines + listOfNotNull(current())

    fun clear() {
        lines.clear()
        last = null
    }

    private fun current() = last?.let { "$time $it" + if (repeated > 1) " (x$repeated)" else "" }

    private fun settle() {
        current()?.let { lines.addLast(it) }
        last = null
        if (lines.size > maximum) {
            while (lines.size > kept) lines.removeFirst()
        }
    }
}

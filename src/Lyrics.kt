package cn.cellfloat.monitor

import java.util.TreeMap
import java.util.regex.Pattern

internal class Lyrics(raw: String) {
    private val lines = TreeMap<Int, String>()

    private companion object {
        val TIME = Pattern.compile("""\[(\d{1,3}):([0-5]\d)(?:[.:](\d{1,3}))?\]""")
        val OFFSET = Pattern.compile("""(?i)\[offset:([+-]?\d{1,7})\]""")
        val NEWLINE = Pattern.compile("""\r?\n""")
    }

    init {
        val offset = OFFSET.matcher(raw)
        val shift = if (offset.find()) offset.group(1)!!.toInt() else 0
        for (line in NEWLINE.split(raw)) {
            val m = TIME.matcher(line)
            val end = line.lastIndexOf(']') + 1
            while (m.find() && lines.size < 8000) {
                val ms = m.group(3).orEmpty().padEnd(3, '0').toInt()
                val time = (m.group(1)!!.toInt() * 60 + m.group(2)!!.toInt()) * 1000 + ms - shift
                lines[time] = line.substring(end).trim { it <= ' ' }
            }
        }
    }

    fun key(position: Int): Int? = lines.floorKey(position)

    // A drag is relative to the playing line, even when it starts above or below it.
    fun seekLine(origin: Int, delta: Int, duration: Int): Int {
        if (delta == 0 || lines.isEmpty()) return origin
        var at = key(origin)
        if (at == null && delta < 0) return 0
        var remaining = delta
        while (remaining != 0) {
            val next: Int? = when {
                at == null -> lines.firstKey()
                remaining > 0 -> lines.higherKey(at)
                else -> lines.lowerKey(at)
            }
            if (next == null) return if (remaining < 0) 0 else minOf(duration - 1, maxOf(0, at!!))
            at = next
            remaining += if (remaining > 0) -1 else 1
        }
        return maxOf(0, minOf(duration - 1, at!!))
    }

    fun window(key: Int?, out: Array<String?>) {
        if (out.isEmpty()) return
        out.fill("")
        val mid = out.size / 2
        var prev = key
        var next = key
        if (key != null) out[mid] = lines[key]
        for (i in 1..mid) {
            if (prev != null) prev = lines.lowerKey(prev)
            if (prev != null) out[mid - i] = lines[prev]
            if (next != null) next = lines.higherKey(next)
            else if (i == 1 && lines.isNotEmpty()) next = lines.firstKey()
            if (next != null && mid + i < out.size) out[mid + i] = lines[next]
        }
    }

    fun empty(): Boolean = lines.isEmpty()
    fun at(position: Int): String = lines.floorEntry(position)?.value.orEmpty()
}

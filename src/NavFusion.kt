package cn.cellfloat.monitor

import java.util.Arrays
import java.util.Collections
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** One safe-area coordinate system for both the map view and the Canvas. */
internal class NavFusion(w: Int, h: Int, scale: Float, py: Float) {
    constructor(w: Int, h: Int) : this(w, h, -1f, -1f)

    @JvmField val x: Int
    @JvmField val y: Int
    @JvmField val width: Int
    @JvmField val height: Int
    @JvmField val wide = w > h
    @JvmField val right: Float
    @JvmField val base: Float
    @JvmField val lower: Float

    init {
        val fit = min(
            (w * (if (wide) 0.56f else 0.92f)).toInt(),
            (h * (if (wide) 0.62f else 0.31f) * 16 / 9).toInt()
        )
        width = 16 * max(1, fit / 16)
        val factor = if (scale < 0) 1f else max(0.80f, min(1.22f, scale))
        height = Math.round(width / 16 * 9 * factor)
        x = (if (wide) Math.round(w * 0.69f) else w / 2) - width / 2
        val top = Math.round(h * (if (wide) 0.015f else 0.36f))
        val bottom = Math.round(h * (if (wide) 0.79f else 0.75f))
        val requestedY = if (py < 0) {
            (h * (if (wide) 0.35f else 0.59f)).toInt() - height / 2
        } else Math.round(py * h)
        y = max(top, min(bottom - height, requestedY))
        right = if (wide) x / w.toFloat() - 0.008f else 0.96f
        lower = (y + height) / h.toFloat() + 0.005f
        base = if (wide) 0.71f else y / h.toFloat() - 0.005f
    }

    private var song: Cluster.Cell? = null

    fun music(): Cluster.Cell {
        song?.let { return it }
        val h = if (wide) 0.39f else min(0.245f, base * 0.47f)
        return Cluster.Cell(-1, 0, 0.04f, 0.012f, right - 0.04f, h).also { song = it }
    }

    // Single UI-thread snapshot. The dial arrays are reused by the gesture handler.
    private var snapshot: List<Cluster.Cell>? = null
    private var lastMask = 0
    private var lastPlaying = false
    private var lastBox: FloatArray? = null

    fun layout(mask: Int, playing: Boolean, box: FloatArray?): List<Cluster.Cell> {
        val cached = snapshot
        if (cached != null && lastMask == mask && lastPlaying == playing && Arrays.equals(lastBox, box)) {
            return cached
        }
        val result = Collections.unmodifiableList(cells(mask, playing, box))
        snapshot = result
        lastMask = mask
        lastPlaying = playing
        lastBox = box?.clone()
        return result
    }

    fun adjust(dial: Cluster.Cell, box: FloatArray?) {
        if (box == null) return
        val edge = dial.x + dial.w
        val bottom = dial.y + dial.h
        dial.w = min(dial.w, max(dial.w * 0.48f, box[2]))
        dial.h = min(dial.h, max(dial.h * 0.48f, box[3]))
        dial.x = max(dial.x, min(edge - dial.w, box[0]))
        dial.y = max(dial.y, min(bottom - dial.h, box[1]))
    }

    // Fill only usable strips. Side strips own the corners, so the four grids never intersect.
    private fun strip(
        out: MutableList<Cluster.Cell>, rest: MutableList<Int>,
        x: Float, y: Float, w: Float, h: Float
    ) {
        val cols = (w / (if (wide) 0.102f else 0.205f)).toInt()
        val rows = (h / (if (wide) 0.139f else 0.078f)).toInt()
        if (cols < 1 || rows < 1 || rest.isEmpty()) return
        val part = rest.subList(0, min(rest.size, cols * rows))
        Cluster.grid(out, part, x, y, w, h, cols, 1)
        part.clear()
    }

    fun cells(mask: Int): MutableList<Cluster.Cell> = cells(mask, false, null)

    fun cells(mask: Int, playing: Boolean, box: FloatArray?): MutableList<Cluster.Cell> {
        val out = ArrayList<Cluster.Cell>()
        val rest = ArrayList<Int>()
        for (id in Cluster.order) {
            if (id != 8 && id < 11 && (mask and (1 shl id)) != 0) rest.add(id)
        }
        val left = 0.04f
        val top = if (playing) music().let { it.y + it.h + 0.006f } else 0.018f
        if ((mask and SPEED) != 0) {
            val d = Cluster.Cell(8, 0, left, top, right - left, base - top)
            adjust(d, box)
            out.add(d)
            strip(out, rest, left, top, d.x - left, base - top)
            strip(out, rest, d.x + d.w, top, right - d.x - d.w, base - top)
            strip(out, rest, d.x, top, d.w, d.y - top)
            strip(out, rest, d.x, d.y + d.h, d.w, base - d.y - d.h)
        } else {
            strip(out, rest, left, top, right - left, base - top)
        }
        for (id in 11..14) {
            if ((mask and (1 shl id)) != 0) rest.add(id)
        }
        if (wide) {
            // Each column starts directly below its own content, even for a short map.
            val rideCount = rest.size - Integer.bitCount(mask and 0x7800)
            val leftCount = min(6, min(rideCount, Math.round(rest.size * right)))
            val start = base + 0.006f
            if (leftCount > 0) {
                Cluster.grid(out, rest.subList(0, leftCount), left, start, right - left, 1 - start, 3, 1)
            }
            val count = rest.size - leftCount
            if (count > 0) {
                Cluster.grid(out, rest.subList(leftCount, rest.size), right + 0.008f, lower,
                    0.972f - right, 1 - lower, if (count > 8) 5 else 4, 1)
            }
        } else {
            Cluster.grid(out, rest, 0.035f, lower, 0.93f, 1 - lower, if (rest.size > 8) 5 else 4, 1)
        }
        return out
    }

    companion object {
        private const val SPEED = 1 shl 8

        // Intersect with existing visibility; never enable hidden sensors or rewrite theme keys.
        @JvmStatic
        fun profile(mask: Int, mode: Int): Int {
            val soc = 1 shl 2
            val range = 1 shl 6
            val trip = 1 shl 9
            val time = 1 shl 10
            val clock = 1 shl 11
            val selection = when (mode) {
                1 -> SPEED or soc or range or trip or clock
                2 -> SPEED or soc or range or trip or time or (1 shl 5) or (1 shl 7) or (1 shl 12)
                3 -> SPEED or 0x3f
                else -> return mask
            }
            val shown = mask and selection
            return if ((shown and SPEED.inv()) == 0) mask else shown
        }

        @JvmStatic
        fun groupEnd(list: List<Cluster.Cell>, i: Int, limit: Int): Int {
            val first = list[i]
            var end = i + 1
            while (first.id != 8 && end < list.size && end - i < limit) {
                val next = list[end]
                val prev = list[end - 1]
                if (next.id == 8 || next.y != first.y || next.h != first.h ||
                    abs(prev.x + prev.w - next.x) > 0.0001f) break
                end++
            }
            return end
        }
    }
}

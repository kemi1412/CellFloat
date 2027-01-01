package cn.cellfloat.monitor

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Find an unobstructed rectangle near the dashboard center, in pixels. */
internal class MusicSpace {
    @JvmField val obstacles = FloatArray(64)
    @JvmField var count = 0
    @JvmField var x = 0f
    @JvmField var y = 0f
    @JvmField var width = 0f
    @JvmField var height = 0f

    fun add(l: Float, t: Float, r: Float, b: Float) {
        obstacles[count++] = l
        obstacles[count++] = t
        obstacles[count++] = r
        obstacles[count++] = b
    }

    companion object {
        // Keep the title separate from the current line and its two neighbors.
        @JvmStatic fun portraitHeader(height: Float, unit: Float) = min(32 * unit, height * .16f)

        @JvmStatic fun portraitWave(height: Float, unit: Float): Float {
            val free = height - portraitHeader(height, unit) - 46 * unit
            return max(0f, min(54 * unit, min(free * .27f, free - 102 * unit)))
        }

        @JvmStatic fun portraitGap(free: Float, unit: Float) =
            min(24 * unit, max(0f, free - 72 * unit) * .57f)

        @JvmStatic fun portraitLyrics(free: Float, unit: Float) =
            min(96 * unit, free - portraitGap(free, unit))
    }

    fun find(w: Float, h: Float, unit: Float): Boolean {
        var best = -Float.MAX_VALUE
        width = 0f
        if (!unit.isFinite() || unit <= 0 || !w.isFinite() || !h.isFinite() || w <= 0 || h <= 0) return false
        val portrait = h > w
        // Portrait dashboards often have a single open band above the first card.
        // Allow its center above the old quarter-screen limit, below the edge grip.
        var hh = (if (portrait) 436 else 308) * unit
        while (hh >= 115.9f * unit) {
            var top = if (portrait) 14 * unit else max(6 * unit, h * .25f - hh / 2)
            while (top + hh <= min(h - 6 * unit, h * .75f + hh / 2)) {
                var left = 6 * unit
                var right = w - left
                for (i in 0 until count step 4) {
                    if (obstacles[i + 3] + 4 * unit <= top || obstacles[i + 1] - 4 * unit >= top + hh) continue
                    if (obstacles[i + 2] <= w / 2) left = max(left, obstacles[i + 2] + 4 * unit)
                    else right = min(right, obstacles[i] - 4 * unit)
                }
                val ww = min(right - left, 396 * unit)
                if (!(ww < 132 * unit || left > w / 2 || right < w / 2)) {
                    val cx = max(left + ww / 2, min(right - ww / 2, w / 2))
                    val cy = top + hh / 2
                    val score = ww * .72f + hh * 1.35f - abs(cy - h / 2) * .85f - abs(cx - w / 2)
                    if (score > best) {
                        best = score
                        width = ww
                        height = hh
                        x = cx
                        y = cy
                    }
                }
                top += 4 * unit
            }
            hh -= 8 * unit
        }
        return width > 0f
    }
}

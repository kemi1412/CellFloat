package cn.cellfloat.monitor

/** Shared display rules. Missing and stale samples never turn into measured zeroes. */
internal object DisplayPolicy {
    const val KEEP = "keepEmptyFields"
    private const val COUNT = 11
    private const val ALL = (1 shl COUNT) - 1

    @JvmStatic fun mask(selected: Int, available: Int) = selected and available and ALL
    @JvmStatic fun visible(selected: Int, available: Int, keep: Boolean, locked: Boolean) =
        mask(selected, if (keep && !locked) ALL else available)

    @JvmStatic fun text(raw: String?): String = if (raw != null && Cluster.valid(raw)) raw else "—"

    @JvmStatic fun available(values: Array<String?>): Int {
        var bits = 0
        for (i in 0 until minOf(COUNT, values.size)) {
            if (Cluster.valid(values[i])) bits = bits or (1 shl i)
        }
        return bits
    }

    @JvmStatic fun readings(data: Protocol.Data?, trip: Array<String?>?, fresh: Boolean): Array<String?> {
        val output = arrayOfNulls<String>(COUNT)
        if (data != null) for (i in 0 until (if (fresh) 8 else 6)) {
            val value = data.value(i)
            if (Cluster.valid(value)) output[i] = value
        }
        if (fresh && trip != null) for (i in 0 until minOf(3, trip.size)) {
            if (Cluster.valid(trip[i])) output[8+i] = trip[i]
        }
        return output
    }

    @JvmStatic fun summary(fields: Array<String?>, mask: Int, separator: String): String = buildString {
        for (i in 0 until minOf(fields.size, COUNT)) {
            if ((mask and (1 shl i)) == 0 || !Cluster.valid(fields[i])) continue
            if (isNotEmpty()) append(separator)
            if (i == 3) append('Δ')
            append(fields[i]).append(Protocol.units[i])
        }
    }

    @JvmStatic fun lockField(id: Int) = when (id) {
        0, 1, 2, 3, 6, 8, DashLayout.DATE -> true
        else -> false
    }
    @JvmStatic fun canFloat(on: Boolean, granted: Boolean, panels: Int) = on && granted && panels == 0
    @JvmStatic fun showLock(end: Long, now: Long) = end >= 0 && end <= now
    @JvmStatic fun weather(set: Boolean, at: Long, now: Long) = set && at > 0 && now >= at && now - at < 5_400_000L
    @JvmStatic fun clamp(value: Float, lo: Float, hi: Float) = Math.max(lo, Math.min(hi, value))
    @JvmStatic fun fresh(now: Long, fix: Long) = fix > 0 && now >= fix && now - fix < 8_000L
}

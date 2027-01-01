package cn.cellfloat.monitor

import java.util.regex.Pattern

/** Magnitudes are kept separately, so changing a BMS sign convention is lossless. */
class RideMeter {
    @JvmField var start = 0L
    @JvmField var end = 0L
    @JvmField var ms = 0L
    @JvmField var covered = 0L
    @JvmField var lastMove = 0L
    @JvmField var km = 0.0
    @JvmField var maxSpeed = 0.0
    @JvmField var positiveWh = 0.0
    @JvmField var negativeWh = 0.0
    @JvmField var positivePeak = 0.0
    @JvmField var negativePeak = 0.0
    @JvmField var matchedKm = 0.0
    @JvmField var hot = Double.NaN
    @JvmField var probe = 0
    @JvmField var manual = false
    @JvmField var first = -1
    @JvmField var last = -1

    fun thermal(value: Double, sensor: Int) {
        if (value.isFinite() && (!hot.isFinite() || value > hot)) {
            hot = value
            probe = sensor
        }
    }

    fun avg(): Double = if (ms > 0) km * 3_600_000 / ms else 0.0

    fun expired(at: Long): Boolean = ms > 0 && at - lastMove >= 120_000

    fun rate(sign: Int): Double {
        if (sign == 0 || matchedKm < 0.2 || covered < ms * 0.8 || matchedKm < km * 0.8) {
            return Double.NaN
        }
        return sign * (positiveWh - negativeWh) / matchedKm
    }

    fun segment(
        wall: Long, at: Long, duration: Long, distance: Double, speed: Double,
        sample: Long, watts: Double, soc: Int
    ) {
        if (duration <= 0 || duration >= 8_000 || !distance.isFinite() || distance < 0 ||
            distance * 3_600_000 / duration >= 180 || at <= lastMove) return
        if (ms == 0L) start = wall - duration
        ms += duration
        km += distance
        end = wall
        lastMove = at
        if (speed.isFinite() && speed >= 0 && speed < 180) maxSpeed = Math.max(maxSpeed, speed)

        if (sample <= 0 || sample < at - 5_000 || sample > at + 1_000 ||
            !watts.isFinite() || duration > 5_000) return
        if (soc in 0..100) {
            if (first < 0) first = soc
            last = soc
        }
        covered += duration
        matchedKm += distance
        positiveWh += Math.max(0.0, watts) * duration / 3_600_000
        negativeWh += Math.max(0.0, -watts) * duration / 3_600_000
        peak(watts)
    }

    fun peak(watts: Double) {
        positivePeak = Math.max(positivePeak, watts)
        negativePeak = Math.max(negativePeak, -watts)
    }

    fun encode(): String =
        "$start,$end,$ms,$covered,$km,$maxSpeed,$positiveWh,$negativeWh," +
            "$positivePeak,$negativePeak,$matchedKm,$first,$last,$hot,$probe,$manual"

    companion object {
        // Match Java String.split(","): trailing empty fields are discarded.
        private val separator = Pattern.compile(",")

        @JvmStatic
        fun parse(line: String): RideMeter {
            val a = separator.split(line)
            require(a.size >= 13) { "Incomplete ride" }
            return RideMeter().apply {
                start = a[0].toLong()
                end = a[1].toLong()
                ms = a[2].toLong()
                covered = a[3].toLong()
                km = a[4].toDouble()
                maxSpeed = a[5].toDouble()
                positiveWh = a[6].toDouble()
                negativeWh = a[7].toDouble()
                positivePeak = a[8].toDouble()
                negativePeak = a[9].toDouble()
                matchedKm = a[10].toDouble()
                first = a[11].toInt()
                last = a[12].toInt()
                require(km.isFinite() && km >= 0 && ms >= 0 && covered >= 0 &&
                    matchedKm.isFinite() && matchedKm >= 0 && positiveWh.isFinite() && negativeWh.isFinite()) {
                    "Invalid ride totals"
                }
                if (a.size >= 16) {
                    hot = a[13].toDouble()
                    probe = a[14].toInt()
                    manual = java.lang.Boolean.parseBoolean(a[15])
                }
            }
        }
    }
}

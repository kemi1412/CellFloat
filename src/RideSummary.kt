package cn.cellfloat.monitor

/** Aggregate only the selected records. Time-weighted speed, never an average of averages. */
class RideSummary(trips: List<RideMeter>) {
    @JvmField val km: Double
    @JvmField val ms: Long
    @JvmField val longest: Double
    @JvmField val speed: Double
    @JvmField val manual: Int
    @JvmField val coverage: Double
    init {
        var distance=0.0;var duration=0L;var peak=0.0;var starts=0;var sampled=0L
        for (ride in trips) {
            distance+=ride.km;duration+=ride.ms;peak=maxOf(peak,ride.km)
            if(ride.manual) starts++
            sampled+=ride.covered.coerceIn(0L,ride.ms.coerceAtLeast(0L))
        }
        km=distance;ms=duration;longest=peak;manual=starts
        speed=if(ms>0) km*3600000/ms else Double.NaN
        coverage=if(ms>0) sampled*100.0/ms else Double.NaN
    }
}

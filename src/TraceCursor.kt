package cn.cellfloat.monitor

/** Sorted, nonnegative sample times. On ties retain the earliest sample, including duplicates. */
internal object TraceCursor {
    private fun lower(times:LongArray, count:Int, time:Long):Int {
        var l=0;var r=count
        while(l<r){
            val m=(l+r) ushr 1
            if(times[m]<time) l=m+1 else r=m
        }
        return l
    }
    @JvmStatic fun nearest(times:LongArray,count:Int,time:Long):Int {
        if(count==0) return -1
        val next=lower(times,count,time)
        if(next==0 || next<count && times[next]-time<time-times[next-1]) return next
        return lower(times,next,times[next-1])
    }
}

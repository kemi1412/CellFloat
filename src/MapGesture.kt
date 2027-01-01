package cn.cellfloat.monitor

/** Never forward only the tail of a touch stream after a resize. */
class MapGesture {
    var active=false
        private set
    fun reset(){active=false}
    fun accept(start:Boolean, end:Boolean, available:Boolean):Boolean {
        if(start) active=available
        val accepted=active && available
        if(end || !available) active=false
        return accepted
    }
}

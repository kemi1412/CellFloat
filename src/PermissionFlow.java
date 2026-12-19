package cn.cellfloat.monitor;

/** Always use the current system grant. An old denial is never proof of a permanent block. */
final class PermissionFlow {
    static final int SCAN=8, RIDE=9, GPS=81, NEARBY=82, AUDIO=83, VIDEO=84, NOTICE=85;
    enum State { FULL, APPROXIMATE, LIMITED, OFF }
    enum Result { CANCELLED, READY, RETRY, SETTINGS, SELECTED_MEDIA }
    static boolean ride(int id){return id==RIDE||id==GPS;}
    static State state(int id,boolean full,boolean partial){
        if(full)return State.FULL;
        if(partial&&ride(id))return State.APPROXIMATE;
        if(partial&&id==VIDEO)return State.LIMITED;
        return State.OFF;
    }
    static Result result(State state,boolean received,boolean canExplain){
        if(!received)return Result.CANCELLED;
        if(state==State.FULL)return Result.READY;
        if(state==State.LIMITED)return Result.SELECTED_MEDIA;
        return canExplain?Result.RETRY:Result.SETTINGS;
    }
}

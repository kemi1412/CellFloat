package cn.cellfloat.monitor;

/** One user-confirmed pairing. No PIN or credential enters this object. */
final class BondFlow {
    enum Status { NONE, BONDING, BONDED }
    enum Result { WAIT, CONNECT, CANCELLED, TIMED_OUT, STOP }
    static final long LIMIT=90000L, GRACE=4000L;
    final String address,name;
    final int protocol;
    final long since;
    boolean seenBonding;
    private boolean done;
    BondFlow(String address,String name,int protocol,long since){
        this.address=address;this.name=name;this.protocol=protocol;this.since=since;
    }
    void cancel(){done=true;}
    Result poll(long now,String device,Status state,boolean inForeground,boolean permitted){
        if(done)return Result.STOP;
        if(!inForeground)return Result.WAIT;
        if(!permitted){done=true;return Result.STOP;}
        if(now<since||now-since>=LIMIT){done=true;return Result.TIMED_OUT;}
        if(!address.equalsIgnoreCase(device))return Result.WAIT;
        if(state==Status.BONDED){done=true;return Result.CONNECT;}
        if(state==Status.BONDING)seenBonding=true;
        if(state==Status.NONE&&(seenBonding||now-since>=GRACE)){
            done=true;return Result.CANCELLED;
        }
        return Result.WAIT;
    }
}

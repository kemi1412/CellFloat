package cn.cellfloat.monitor;

/** A cause for each selected but currently unavailable field. Never changes selection. */
final class ReadingGuide {
    enum Cause { PERMISSION, DISABLED, SYSTEM, SUBSCRIPTION, FIX, SPEED, CONNECT, MONITOR, PARTIAL, CONSUMPTION }
    private final int[] groups=new int[Cause.values().length];
    private final int missing;
    static final int ALL=2047;
    ReadingGuide(int selected,int available,boolean precise,boolean enabled,boolean system,
                 boolean subscribed,boolean monitoring,boolean live,boolean capacity){
        missing=selected&~available&ALL;
        int battery=missing&255,ride=missing&0x700,estimates=battery&0xc0;
        boolean locationFix=(available&0x700)!=0;
        if(!live)assign(monitoring?Cause.MONITOR:Cause.CONNECT,battery);
        else{
            assign(Cause.PARTIAL,battery&63);
            if(!capacity){assign(Cause.PARTIAL,estimates&64);estimates&=~64;}
            if(locationFix)assign(Cause.CONSUMPTION,estimates);
            else ride|=estimates;
        }
        if(ride==0)return;
        if(!precise)assign(Cause.PERMISSION,ride);
        else if(!enabled)assign(Cause.DISABLED,ride);
        else if(!system)assign(Cause.SYSTEM,ride);
        else if(!subscribed)assign(Cause.SUBSCRIPTION,ride);
        else if(locationFix){
            assign(Cause.SPEED,ride&256);
            assign(Cause.FIX,ride&~256);
        }else assign(Cause.FIX,ride);
    }
    private void assign(Cause c,int ids){groups[c.ordinal()]|=ids;}
    int fields(Cause c){return groups[c.ordinal()];}
    int missing(){return missing;}
}

package cn.cellfloat.monitor;

import android.content.*;
import android.os.SystemClock;
import java.util.*;
import static cn.cellfloat.monitor.Lang.t;

/** Main-thread recorder. Only aggregate measurements are stored, never coordinates. */
final class RideBook {
    static RideBook singleton;
    static RideBook get(Context c){
        if(singleton==null)singleton=new RideBook(c);
        return singleton;
    }
    final SharedPreferences prefs;
    String id="gps";
    RideMeter ride=new RideMeter();
    final long[] times=new long[240];
    final float[] power=new float[240];
    int cursor,soc=-1;
    long sample,saved,fix;
    double watts;
    RideBook(Context c){
        prefs=c.getSharedPreferences("rideBook",0);
        String pending=prefs.getString("pending","");
        if(!pending.isEmpty()){
            try{id=prefs.getString("source","gps");ride=RideMeter.parse(pending);finish();}
            catch(RuntimeException bad){
                // Quarantine the latest unreadable aggregate locally, never add it to mileage.
                ride=new RideMeter();
                prefs.edit().putString("recovery.pending",pending).putString("recovery.source",id)
                    .remove("pending").remove("source").apply();
            }
            id="gps";
        }
    }
    String name(String key){return key.equals("gps")?t("仅 GPS","GPS only"):prefs.getString("name."+key,"BMS");}
    void select(String key,String name){
        if(!id.equals(key)){
            finish();id=key;sample=fix=0;cursor=0;Arrays.fill(times,0);soc=-1;
        }
        if(name!=null)prefs.edit().putString("name."+key,name+" · "+key.substring(key.length()-5)).apply();
    }
    int sign(){return prefs.getInt("sign."+id,0);}
    boolean fresh(){return DisplayPolicy.fresh(SystemClock.elapsedRealtime(),sample)&&SystemClock.elapsedRealtime()-sample<=5000;}
    void board(Protocol.Data d,long at){
        if(at<=sample||!Double.isFinite(d.powerWatts()))return;
        watts=d.powerWatts();sample=at;soc=d.soc;
        times[cursor]=at;power[cursor]=(float)watts;cursor=(cursor+1)%times.length;
        expire();
        if(ride.ms>0||ride.manual)ride.thermal(d.temperature,d.hottest);
        if(ride.covered>0&&at>=ride.lastMove&&at-ride.lastMove<=1500)ride.peak(watts);
    }
    long boundary;
    boolean automatic(){return prefs.getBoolean("automatic",true);}
    void start(){
        finish();prefs.edit().putBoolean("automatic",false).apply();
        ride.manual=true;boundary=SystemClock.elapsedRealtime();
    }
    boolean canSave(){return ride.manual?ride.ms>0&&ride.km>0:ride.ms>=10000&&ride.km>=.02;}
    void expire(){if(!ride.manual&&ride.expired(SystemClock.elapsedRealtime()))finish();}
    void gps(long at,RideStats stats,double speed){
        if(at<=fix)return;
        fix=at;
        if(!ride.manual&&!automatic())return;
        if(!ride.manual&&ride.expired(at))finish();
        if(at-stats.segmentMs<boundary)return;
        if(stats.segmentMs==0)return;
        ride.segment(System.currentTimeMillis(),at,stats.segmentMs,stats.segmentKm,speed,sample,watts,soc);
        if(ride.ms>0&&(saved==0||at-saved>=5000)){
            prefs.edit().putString("pending",ride.encode()).putString("source",id).apply();saved=at;
        }
    }
    void finish(){
        SharedPreferences.Editor e=prefs.edit().remove("pending").remove("source");
        if(canSave()){
            String key="trips."+id;
            String[] lines=prefs.getString(key,"").split(";");
            StringBuilder log=new StringBuilder(ride.encode());
            for(int i=0;i<Math.min(99,lines.length);i++)if(!lines[i].isEmpty())log.append(';').append(lines[i]);
            e.putString(key,log.toString()).putLong("count."+id,prefs.getLong("count."+id,0)+1)
                .putLong("metres."+id,prefs.getLong("metres."+id,0)+Math.round(ride.km*1000));
        }
        e.apply();saved=0;ride=new RideMeter();
    }
}

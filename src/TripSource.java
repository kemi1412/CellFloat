package cn.cellfloat.monitor;
import android.content.*;
import android.location.*;
import android.os.*;
import android.content.pm.PackageManager;
import java.util.Locale;

final class TripSource implements LocationListener {
    final Context c;
    final LocationManager lm;
    static final RideStats ride=new RideStats();
    long fix;
    boolean speedAvailable;
    String provider;
    TripSource(Context context){c=context;lm=c.getSystemService(LocationManager.class);}
    boolean allowed(){
        return c.getSharedPreferences("ui",0).getBoolean("gpsEnabled",true)&&
            c.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    static String availableProvider(LocationManager lm,boolean allowNetwork){
        if(lm==null)return null;
        try{
            if(lm.isProviderEnabled(LocationManager.GPS_PROVIDER))return LocationManager.GPS_PROVIDER;
            if(allowNetwork&&lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER))return LocationManager.NETWORK_PROVIDER;
        }catch(RuntimeException ignored){}
        return null;
    }
    String target(){return allowed()?availableProvider(lm,false):null;}
    void sync(){sync(target());}
    void sync(String target){
        try{
            if(java.util.Objects.equals(target,provider))return;
            if(provider!=null)ride.interruptFix();
            stop();
            if(target!=null){lm.requestLocationUpdates(target,1000,0,this,Looper.getMainLooper());provider=target;}
        }catch(RuntimeException e){stop();}
    }
    void pauseSource(){
        if(provider!=null)ride.interruptFix();
        stop();
    }
    void stop(){try{lm.removeUpdates(this);}catch(RuntimeException ignored){}provider=null;fix=0;}
    public void onLocationChanged(Location l){
        if(provider==null||!provider.equals(l.getProvider())||!allowed()||!l.hasAccuracy()||!Float.isFinite(l.getAccuracy())||l.getAccuracy()>35||l.getAccuracy()<=0)return;
        long at=l.getElapsedRealtimeNanos()/1000000;
        if(at<=fix||!DisplayPolicy.fresh(SystemClock.elapsedRealtime(),at))return;
        boolean measured=l.hasSpeed()&&Float.isFinite(l.getSpeed())&&l.getSpeed()>=0&&l.getSpeed()<50;
        if(!ride.onLocation(l.getLatitude(),l.getLongitude(),measured?3.6*l.getSpeed():Double.NaN,l.getAccuracy(),at))return;
        fix=at;speedAvailable=measured;
        if(Monitor.active==null||!Monitor.active.ownsGps())
            RideBook.get(c).gps(at,ride,measured?3.6*l.getSpeed():Double.NaN);
    }
    public void onProviderEnabled(String s){}
    public void onProviderDisabled(String s){if(s.equals(provider)){fix=0;speedAvailable=false;ride.interruptFix();}}
    public void onStatusChanged(String s,int status,Bundle b){}
    String[] fields(Protocol.Data board){
        boolean fresh=provider!=null&&allowed()&&DisplayPolicy.fresh(SystemClock.elapsedRealtime(),fix);
        return DisplayPolicy.readings(board,fresh?read():null,fresh);
    }
    private String[] read(){
        long now=SystemClock.elapsedRealtime();
        RideStats.Snapshot r=ride.snapshot(now);
        return new String[]{speedAvailable&&Double.isFinite(r.speedKmh)&&DisplayPolicy.fresh(now,fix)?String.format(Locale.US,"%.1f",r.speedKmh):"—",
            fix==0?"—":String.format(Locale.US,"%.2f",r.tripKm),fix==0?"—":String.valueOf(r.tripSeconds/60)};
    }
}

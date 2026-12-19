package cn.cellfloat.monitor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** GPS/BMS trip estimator; all time inputs use elapsedRealtime milliseconds. */
final class RideStats {
    static final double MIN_RIDE_KM=3.0;
    static final long MIN_RIDE_MS=10*60*1000L;
    private static final double EARTH=6371008.8;
    private static final long PAUSE=120000L;
    private static final int MAX_SAMPLES=100;
    private final List<Sample> rides=new ArrayList<>();
    private double km,usedAh,lastLat,lastLon,emaSpeedKmh=Double.NaN,emaAhPerKm=Double.NaN;
    private long activeMs,lastFix,lastMove,lastBms;
    private double lastRemaining=Double.NaN,currentA=Double.NaN,volts=Double.NaN;
    private boolean hasFix,moving;
    static final class Sample {final double km,ah;final long activeMs;Sample(double k,double a,long m){km=k;ah=a;activeMs=m;}}
    static final class Snapshot {
        final double speedKmh,tripKm,tripAhPerKm,rangeKm,currentRateAhKm,learnedAhKm,remainingAh;
        final long tripSeconds;
        final boolean learned;
        Snapshot(double s,double k,double t,double r,double c,double l,double ah,long sec,boolean learned){speedKmh=s;tripKm=k;tripAhPerKm=t;rangeKm=r;currentRateAhKm=c;learnedAhKm=l;remainingAh=ah;tripSeconds=sec;this.learned=learned;}
    }
    synchronized String consumption(){if(!Double.isFinite(lastRemaining))return "";return String.format(Locale.US,"%.2f Ah",usedAh)+(km>0?String.format(Locale.US,"   %.2f Ah/km",usedAh/km):"");}
    synchronized void onBms(double remainingAh,double currentAmps,double voltage,long now){
        if(Double.isFinite(currentAmps))currentA=currentAmps;if(Double.isFinite(voltage)&&voltage>0)volts=voltage;
        if(Double.isFinite(remainingAh)&&remainingAh>=0&&remainingAh<100000){
            if(Double.isFinite(lastRemaining)&&lastBms>0&&now>lastBms&&now-lastBms<120000&&moving&&hasFix&&DisplayPolicy.fresh(now,lastFix)){
                double delta=lastRemaining-remainingAh;
                double plausible=Math.max(.035,Math.abs(currentA)*(now-lastBms)/3600000.0*3.0+.03);
                if(delta>0&&delta<=plausible)usedAh+=delta;
                // Rising capacity is regen/rounding; don't count it as consumption.
            }
            lastRemaining=remainingAh;lastBms=now;
        }
    }
    // A missing interval has no measured route. Retain totals, never draw a straight
    // connection over the gap or use an old speed to smooth a new fix.
    synchronized void interruptFix(){
        hasFix=moving=false;emaSpeedKmh=Double.NaN;lastBms=0;
    }
    synchronized boolean onLocation(double lat,double lon,double speedKmh,float accuracy,long now){
        if(!Double.isFinite(lat)||lat<-90||lat>90||!Double.isFinite(lon)||lon<-180||lon>180
            ||!Float.isFinite(accuracy)||accuracy<=0||accuracy>35||now<=lastFix)return false;
        if(lastMove>0&&now-lastMove>=PAUSE)closeRide();
        if(hasFix&&!DisplayPolicy.fresh(now,lastFix))interruptFix();
        double speed=Double.isFinite(speedKmh)&&speedKmh>=0&&speedKmh<180?speedKmh:Double.NaN;
        // An explicit standstill trumps positional jitter and clears speed smoothing.
        emaSpeedKmh=Double.isFinite(emaSpeedKmh)&&speed>0?emaSpeedKmh*.72+speed*.28:speed;
        if(hasFix){
            long dt=now-lastFix;double meters=distance(lastLat,lastLon,lat,lon);double geo=meters/(dt/1000.0)*3.6;
            if(Double.isFinite(meters)&&geo<180&&meters<Math.max(120,dt/1000.0*50)){
                boolean isMoving=Double.isFinite(speed)?speed>=3.0:geo>=4.0&&meters>=Math.max(5,accuracy*.35);
                if(isMoving){
                    if(!moving){lastBms=0;moving=true;}
                    km+=meters/1000.0;activeMs+=dt;lastMove=now;
                }
            }
        }
        lastLat=lat;lastLon=lon;lastFix=now;hasFix=true;
        return true;
    }
    synchronized Snapshot snapshot(long now){
        if(lastMove>0&&now-lastMove>=PAUSE)closeRide();
        double learned=learnedRate();boolean trained=Double.isFinite(learned)&&learned>0;
        double speed=hasFix&&DisplayPolicy.fresh(now,lastFix)?emaSpeedKmh:Double.NaN;
        double currentRate=speed>=2.0&&Math.abs(currentA)>=.15?Math.abs(currentA)/speed:Double.NaN;
        double personal=km>=MIN_RIDE_KM&&activeMs>=MIN_RIDE_MS&&usedAh>0?usedAh/km:Double.NaN;
        double rate=trained?learned:Double.isFinite(personal)?personal:currentRate;
        double range=Double.isFinite(lastRemaining)&&Double.isFinite(rate)&&rate>0?lastRemaining/rate:Double.NaN;
        double tripRate=km>=.1&&usedAh>0?usedAh/km:Double.NaN;
        return new Snapshot(speed,km,tripRate,range,currentRate,trained?learned:Double.NaN,lastRemaining,activeMs/1000,trained);
    }
    private double learnedRate(){
        double[] rates=new double[rides.size()];int n=0;
        for(Sample r:rides)if(r.km>=MIN_RIDE_KM&&r.activeMs>=MIN_RIDE_MS&&r.ah>0){double v=r.ah/r.km;if(v>.01&&v<100)rates[n++]=v;}
        if(n==0)return Double.NaN;java.util.Arrays.sort(rates,0,n);return n%2==1?rates[n/2]:(rates[n/2-1]+rates[n/2])/2;
    }
    private void closeRide(){if(km>0)rides.add(new Sample(km,usedAh,activeMs));while(rides.size()>MAX_SAMPLES)rides.remove(0);km=usedAh=0;activeMs=0;lastMove=0;moving=false;lastBms=0;}
    synchronized String serialize(){StringBuilder s=new StringBuilder("1");for(Sample r:rides)s.append(';').append(String.format(Locale.US,"%.5f,%.5f,%d",r.km,r.ah,r.activeMs));s.append(";P,").append(String.format(Locale.US,"%.5f,%.5f,%d",km,usedAh,activeMs));return s.toString();}
    synchronized void restore(String encoded){rides.clear();km=usedAh=0;activeMs=lastFix=lastMove=lastBms=0;interruptFix();currentA=lastRemaining=Double.NaN;if(encoded==null||!encoded.startsWith("1"))return;String[] rows=encoded.split(";");for(int i=1;i<rows.length&&rides.size()<MAX_SAMPLES;i++)try{String[] p=rows[i].split(",");if(p[0].equals("P")){double k=Double.parseDouble(p[1]),a=Double.parseDouble(p[2]);long m=Long.parseLong(p[3]);if(Double.isFinite(k)&&Double.isFinite(a)&&k>=0&&a>=0&&m>=0){km=k;usedAh=a;activeMs=m;}continue;}double k=Double.parseDouble(p[0]),a=Double.parseDouble(p[1]);long m=Long.parseLong(p[2]);if(Double.isFinite(k)&&Double.isFinite(a)&&k>0&&a>=0&&m>=0)rides.add(new Sample(k,a,m));}catch(Exception ignored){}}
    synchronized List<Sample> rides(){return Collections.unmodifiableList(new ArrayList<>(rides));}
    private static double distance(double a,double b,double c,double d){double p=Math.toRadians(c-a),q=Math.toRadians(d-b),x=Math.sin(p/2),y=Math.sin(q/2);double h=x*x+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*y*y;return EARTH*2*Math.asin(Math.sqrt(Math.min(1,h)));}
}

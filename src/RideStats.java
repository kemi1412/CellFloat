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
    // Integrate signed current only over GPS intervals with a recent board sample.
    // Absolute value is taken after integration: boards have different sign conventions.
    private double pairedKm,netAh;
    private long pairedMs,currentAt;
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
        currentA=currentAmps;currentAt=now;
        volts=voltage>0&&Double.isFinite(voltage)?voltage:Double.NaN;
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
        hasFix=moving=false;currentAt=0;emaSpeedKmh=Double.NaN;lastBms=0;
    }
    long segmentMs;double segmentKm;
    synchronized boolean onLocation(double lat,double lon,double speedKmh,float accuracy,long now){
        segmentMs=0;segmentKm=0;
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
                    segmentMs=dt;segmentKm=meters/1000.0;km+=segmentKm;activeMs+=dt;lastMove=now;
                    if(currentAt>0&&Math.abs(now-currentAt)<=5000&&currentAt>=lastFix-5000
                        &&Double.isFinite(currentA)&&Double.isFinite(speed)&&accuracy<=20
                        &&meters>0&&geo<=speed*1.8+5){
                        // Limit excess distance from sideways GPS jitter, especially at low speed.
                        pairedKm+=Math.min(meters/1000.0,speed*dt/3600000.0);
                        netAh+=currentA*dt/3600000.0;
                        pairedMs+=dt;
                    }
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
        double tripRate=pairedKm>=.5&&pairedMs>=60000&&Math.abs(netAh)>=.08
                ?validRate(Math.abs(netAh)/pairedKm):Double.NaN;
        double rate=trained?learned:tripRate;
        if(trained&&Double.isFinite(tripRate)){
            double weight=Math.min(.7,pairedKm/(pairedKm+3));
            rate=learned+(tripRate-learned)*weight;
        }
        double range=Double.isFinite(lastRemaining)&&Double.isFinite(rate)?lastRemaining/rate:Double.NaN;
        return new Snapshot(speed,km,tripRate,range,rate,trained?learned:Double.NaN,lastRemaining,activeMs/1000,trained);
    }
    // Reject implausible estimates rather than publishing a clipped range.
    private double validRate(double rate){
        if(!Double.isFinite(rate)||rate<.08||rate>6)return Double.NaN;
        if(Double.isFinite(volts)&&(rate*volts<5||rate*volts>300))return Double.NaN;
        return rate;
    }
    private double learnedRate(){
        double[] rates=new double[rides.size()];int n=0;
        for(Sample r:rides)if(r.km>=MIN_RIDE_KM&&r.activeMs>=MIN_RIDE_MS&&r.ah>0){double v=validRate(r.ah/r.km);if(Double.isFinite(v))rates[n++]=v;}
        if(n==0)return Double.NaN;java.util.Arrays.sort(rates,0,n);return n%2==1?rates[n/2]:(rates[n/2-1]+rates[n/2])/2;
    }
    private void closeRide(){
        if(pairedKm>=MIN_RIDE_KM&&pairedMs>=MIN_RIDE_MS&&Double.isFinite(validRate(Math.abs(netAh)/pairedKm)))
            rides.add(new Sample(pairedKm,Math.abs(netAh),pairedMs));
        while(rides.size()>MAX_SAMPLES)rides.remove(0);
        km=usedAh=pairedKm=netAh=0;activeMs=pairedMs=lastMove=0;moving=false;lastBms=currentAt=0;
    }
    synchronized String serialize(){
        StringBuilder s=new StringBuilder("2");
        for(Sample r:rides)s.append(';').append(String.format(Locale.US,"%.5f,%.5f,%d",r.km,r.ah,r.activeMs));
        return s.append(String.format(Locale.US,";P,%.5f,%.5f,%d,%.5f,%.6f,%d",km,usedAh,activeMs,pairedKm,netAh,pairedMs)).toString();
    }
    synchronized void restore(String encoded){
        rides.clear();km=usedAh=pairedKm=netAh=0;pairedMs=activeMs=lastFix=lastMove=lastBms=0;
        interruptFix();currentA=lastRemaining=volts=Double.NaN;
        if(encoded==null)return;
        String[] rows=encoded.split(";");
        if(rows.length<2||!rows[0].equals("1")&&!rows[0].equals("2"))return;
        for(int i=1;i<rows.length;i++)try{
            String[] p=rows[i].split(",");
            boolean pending=p[0].equals("P");
            int start=pending?1:0;
            double k=Double.parseDouble(p[start]),a=Double.parseDouble(p[start+1]);
            long m=Long.parseLong(p[start+2]);
            if(!Double.isFinite(k)||!Double.isFinite(a)||k<0||a<0||m<0)continue;
            if(pending){
                km=k;usedAh=a;activeMs=m;
                if(rows[0].equals("2")&&p.length>=7){
                    double distance=Double.parseDouble(p[4]),charge=Double.parseDouble(p[5]);
                    long elapsed=Long.parseLong(p[6]);
                    if(distance>=0&&distance<=k&&Double.isFinite(charge)&&elapsed>=0&&elapsed<=m){
                        pairedKm=distance;netAh=charge;pairedMs=elapsed;
                    }
                }
            }else if(k>0&&a>0&&rides.size()<MAX_SAMPLES)rides.add(new Sample(k,a,m));
        }catch(RuntimeException ignored){}
    }
    synchronized List<Sample> rides(){return Collections.unmodifiableList(new ArrayList<>(rides));}
    private static double distance(double a,double b,double c,double d){double p=Math.toRadians(c-a),q=Math.toRadians(d-b),x=Math.sin(p/2),y=Math.sin(q/2);double h=x*x+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*y*y;return EARTH*2*Math.asin(Math.sqrt(Math.min(1,h)));}
}

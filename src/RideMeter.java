package cn.cellfloat.monitor;

/** Magnitudes are kept separately, so changing a BMS sign convention is lossless. */
final class RideMeter {
    long start,end,ms,covered,lastMove;
    double km,maxSpeed,positiveWh,negativeWh,positivePeak,negativePeak,matchedKm;
    double hot=Double.NaN;
    int probe;
    boolean manual;
    void thermal(double value,int sensor){
        if(Double.isFinite(value)&&(!Double.isFinite(hot)||value>hot)){
            hot=value;probe=sensor;
        }
    }
    int first=-1,last=-1;
    double avg(){return ms>0?km*3600000/ms:0;}
    boolean expired(long at){return ms>0&&at-lastMove>=120000;}
    double rate(int sign){
        if(sign==0||matchedKm<.2||covered<ms*.8||matchedKm<km*.8)return Double.NaN;
        return sign*(positiveWh-negativeWh)/matchedKm;
    }
    void segment(long wall,long at,long duration,double distance,double speed,long sample,double watts,int soc){
        if(duration<=0||duration>=8000||!Double.isFinite(distance)||distance<0||distance*3600000/duration>=180||at<=lastMove)return;
        if(ms==0)start=wall-duration;
        ms+=duration;km+=distance;end=wall;lastMove=at;
        if(Double.isFinite(speed)&&speed>=0&&speed<180)maxSpeed=Math.max(maxSpeed,speed);
        if(sample<=0||sample<at-5000||sample>at+1000||!Double.isFinite(watts)||duration>5000)return;
        if(soc>=0&&soc<=100){if(first<0)first=soc;last=soc;}
        covered+=duration;matchedKm+=distance;
        positiveWh+=Math.max(0,watts)*duration/3600000;
        negativeWh+=Math.max(0,-watts)*duration/3600000;
        peak(watts);
    }
    void peak(double watts){
        positivePeak=Math.max(positivePeak,watts);negativePeak=Math.max(negativePeak,-watts);
    }
    String encode(){
        return start+","+end+","+ms+","+covered+","+km+","+maxSpeed+","+positiveWh+","+negativeWh+","+positivePeak+","+negativePeak+","+matchedKm+","+first+","+last+","+hot+","+probe+","+manual;
    }
    static RideMeter parse(String line){
        String[] a=line.split(",");RideMeter r=new RideMeter();
        r.start=Long.parseLong(a[0]);r.end=Long.parseLong(a[1]);r.ms=Long.parseLong(a[2]);r.covered=Long.parseLong(a[3]);
        r.km=Double.parseDouble(a[4]);r.maxSpeed=Double.parseDouble(a[5]);r.positiveWh=Double.parseDouble(a[6]);
        r.negativeWh=Double.parseDouble(a[7]);r.positivePeak=Double.parseDouble(a[8]);r.negativePeak=Double.parseDouble(a[9]);
        r.matchedKm=Double.parseDouble(a[10]);r.first=Integer.parseInt(a[11]);r.last=Integer.parseInt(a[12]);
        if(a.length>=16){r.hot=Double.parseDouble(a[13]);r.probe=Integer.parseInt(a[14]);r.manual=Boolean.parseBoolean(a[15]);}
        return r;
    }
}

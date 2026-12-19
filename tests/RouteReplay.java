package cn.cellfloat.monitor;
import java.io.*;
import java.util.Locale;

/** No coordinates or personal data in the output. Accept elapsed ms, lat, lon, km/h and accuracy. */
public final class RouteReplay {
    static void check(boolean ok){if(!ok)throw new AssertionError("ride replay");}
    public static void main(String[] args)throws Exception{
        if(args.length==0){stationary();return;}
        RideStats ride=new RideStats();int points=0,accepted=0,gaps=0;long last=0;
        try(BufferedReader in=new BufferedReader(new FileReader(args[0]))){
            String row;
            while((row=in.readLine())!=null){
                String[] p=row.split("\t");long t=Long.parseLong(p[0])+1000;
                if(points++>0&&t-last>=8000)gaps++;
                if(ride.onLocation(Double.parseDouble(p[1]),Double.parseDouble(p[2]),Double.parseDouble(p[3]),Float.parseFloat(p[4]),t))accepted++;
                last=t;
            }
        }
        RideStats.Snapshot end=ride.snapshot(last);
        double km=end.tripKm;
        for(RideStats.Sample part:ride.rides())km+=part.km;
        check(accepted>1&&km>0&&Double.isFinite(km)&&Double.isNaN(end.remainingAh)&&Double.isNaN(end.rangeKm));
        check(Double.isNaN(ride.snapshot(last+8000).speedKmh));
        System.out.printf(Locale.US,"points=%d accepted=%d gaps=%d total=%.3f km%n",points,accepted,gaps,km);
    }
    private static void stationary(){
        RideStats r=new RideStats();
        for(int i=0;i<91;i++)check(r.onLocation(31+(i%2)*.00008,120,0,9,1000+i*1000));
        check(r.snapshot(91000).tripKm==0&&r.snapshot(91000).tripSeconds==0);
        check(r.onLocation(31.00006,120,22,4,92000));
        check(r.onLocation(31.00012,120,22,4,93000));
        double distance=r.snapshot(93000).tripKm;
        check(distance>0);
        check(r.onLocation(31.0002,120,0,4,94000));
        check(r.snapshot(94000).speedKmh==0&&r.snapshot(94000).tripKm==distance);
        check(r.onLocation(31.0003,120,Double.NaN,4,95000));
        check(r.snapshot(95000).tripKm>distance&&Double.isNaN(r.snapshot(95000).speedKmh));
        System.out.println("99 standstill, movement and unavailable speed checks passed");
    }
}

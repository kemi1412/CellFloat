package cn.cellfloat.monitor;

/** Synthetic coordinates and elapsed time, with no Android location service or BMS. */
public final class GpsRecoveryTest {
    private static int checks;
    private static void verify(boolean b){if(!b)throw new AssertionError("GPS recovery "+(checks+1));checks++;}
    private static RideStats started(){
        RideStats r=new RideStats();
        verify(r.onLocation(20,120,36,4,10000));
        verify(r.onLocation(20.00009,120,36,4,11000));
        r.onBms(10,4,52,11000);r.onBms(9.999,4,52,11100);
        return r;
    }
    public static void main(String[] args){
        for(int gap=8000;gap<=31000;gap+=250){
            RideStats r=started();long at=11000+gap;
            RideStats.Snapshot before=r.snapshot(11500);
            String beforeEnergy=r.consumption();
            verify(Double.isNaN(r.snapshot(at).speedKmh));
            verify(Double.isNaN(r.snapshot(at).currentRateAhKm));
            r.onBms(9.997,4,52,at);
            verify(r.onLocation(20.00089,120,0,4,at));
            RideStats.Snapshot after=r.snapshot(at);
            verify(after.tripKm==before.tripKm&&after.tripSeconds==before.tripSeconds);
            verify(!beforeEnergy.isEmpty()&&beforeEnergy.equals(r.consumption()));
            verify(after.speedKmh==0);
            verify(r.onLocation(20.00094,120,20,4,at+1000));
            verify(r.snapshot(at+1000).tripKm>before.tripKm);
            verify(r.snapshot(at+1000).tripSeconds==before.tripSeconds+1);
        }
        RideStats r=started();
        verify(!r.onLocation(21,120,10,5,10900));
        verify(!r.onLocation(21,120,10,5,11000));
        verify(!r.onLocation(21,Double.NaN,10,5,11500));
        verify(r.snapshot(11500).speedKmh==36);
        verify(r.onLocation(20.00018,120,36,4,18999));
        verify(r.snapshot(18999).tripSeconds==8);
        double km=r.snapshot(18999).tripKm;
        r.interruptFix();
        verify(Double.isNaN(r.snapshot(19000).speedKmh));
        verify(r.onLocation(20.00032,120,12,4,20000));
        verify(r.snapshot(20000).speedKmh==12&&r.snapshot(20000).tripKm==km);
        verify(r.onLocation(20.00032,120,Double.NaN,4,21000));
        verify(Double.isNaN(r.snapshot(21000).speedKmh));
        verify(r.onLocation(20.00032,120,0,4,22000));
        verify(r.snapshot(22000).speedKmh==0);
        String saved=r.serialize();r.restore(saved);
        verify(Double.isNaN(r.snapshot(22000).speedKmh));
        verify(r.onLocation(20.0005,120,30,5,23000));
        verify(r.snapshot(23000).speedKmh==30);
        verify(r.onLocation(20.0006,120,35,5,24000));
        verify(r.onLocation(20.009,120,8,5,145000));
        verify(r.snapshot(145000).tripKm==0&&r.snapshot(145000).tripSeconds==0);
        verify(r.snapshot(145000).speedKmh==8);
        System.out.println(checks+" GPS interruption and recovery checks passed");
    }
}

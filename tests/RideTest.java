package cn.cellfloat.monitor;
public final class RideTest {
 static int checks;
 static void ok(boolean b){if(!b)throw new AssertionError("ride check "+checks);checks++;}
 static void ride(RideStats r,long start,int seconds,double lat0,double ah0){
  for(int t=0;t<=seconds;t++){
   double lat=lat0+t*0.000025;
   r.onLocation(lat,120,10,5,start+t*1000L);
   r.onBms(ah0-t*(0.0003),5,52,start+t*1000L);
  }
 }
 public static void main(String[] a){
  RideStats r=new RideStats();long now=1_000_000;
  r.onBms(40,5,52,now);
  RideStats.Snapshot initial=r.snapshot(now);
  ok(Double.isNaN(initial.rangeKm));
  r.onLocation(Double.NaN,120,10,5,now+1);
  r.onLocation(31,120,10,80,now+2);
  ok(r.snapshot(now+2).tripKm==0);
  ride(r,now+1000,601,31,40);
  RideStats.Snapshot shortRide=r.snapshot(now+602000);
  ok(shortRide.tripKm>1.5&&shortRide.tripSeconds>=600);
  ok(Double.isFinite(shortRide.currentRateAhKm));
  ok(Double.isFinite(shortRide.rangeKm));
  String saved=r.serialize();RideStats restored=new RideStats();restored.restore(saved);
  ok(restored.rides().isEmpty());ok(Math.abs(restored.snapshot(now+602000).tripKm-shortRide.tripKm)<0.001);
  // Complete a learnable trip, close it after a two-minute stationary period.
  ride(r,now+700000,1200,31.02,39.5);
  r.onLocation(31.05,120,0,5,now+1_942_000);
  RideStats.Snapshot learned=r.snapshot(now+2_063_000);
  ok(learned.learned);
  ok(Double.isFinite(learned.learnedAhKm)&&learned.learnedAhKm>0);
  ok(Double.isFinite(learned.rangeKm));
  restored.restore(r.serialize());
  ok(restored.snapshot(now+965000).learned);
  // A rising battery estimate is never counted as consumed Ah.
  RideStats regen=new RideStats();regen.onLocation(31,120,10,5,now);regen.onBms(10,3,48,now);
  regen.onLocation(31.0001,120,10,5,now+1000);regen.onBms(11,3,48,now+1000);
  ok(regen.snapshot(now+1000).tripAhPerKm==0||Double.isNaN(regen.snapshot(now+1000).tripAhPerKm));
  System.out.println(checks+" ride-model checks passed");
 }
}

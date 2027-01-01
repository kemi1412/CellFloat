package cn.cellfloat.monitor;

import java.util.Arrays;
import java.util.Random;

/** Run once with the original S141 RideMeter and again with Kotlin. Compare stdout. */
final class CompareRide141 {
    public static void main(String[] args){
        Random random=new Random(141);
        for(int i=0;i<500;i++){
            RideMeter meter=new RideMeter();
            meter.manual=i%2==0;
            long at=1_000_000;
            for(int n=0;n<100;n++){
                int dt=random.nextInt(8500);
                at+=dt;
                meter.thermal(n%8==0?Double.NaN:random.nextDouble()*90,n%5);
                meter.segment(1000000000L+at,at,dt,random.nextDouble()*.04,random.nextDouble()*190,
                        at+random.nextInt(9000)-6500,random.nextGaussian()*450,random.nextInt(110)-5);
            }
            String row=meter.encode();
            System.out.println(row+";"+meter.avg()+";"+meter.rate(-1)+";"+meter.rate(1));
            System.out.println(RideMeter.parse(row).encode());
            System.out.println(RideMeter.parse(String.join(",",Arrays.copyOf(row.split(","),13))).encode());
        }
    }
}

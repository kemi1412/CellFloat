package cn.cellfloat.monitor;
import java.util.*;
final class RideSynthTest {
    public static void main(String[] args){
        Set<Integer> sounds=new HashSet<>();
        for(int mode=1;mode<=24;mode++){
            RideSynth synth=new RideSynth();
            short[] data=new short[4800];
            synth.render(data,mode,0,1,30);
            for(short x:data)if(x!=0)throw new AssertionError();
            synth.render(data,mode,25,6,30);
            if(!sounds.add(Arrays.hashCode(data)))throw new AssertionError();
            long moving=0;
            for(short x:data) moving+=Math.abs(x);
            if(moving<10000)throw new AssertionError();
            synth.render(data,mode,Float.NaN,0,30);
            if(Math.abs(data[data.length-1])>10)throw new AssertionError();
            short[] other=new short[data.length];
            new RideSynth().render(data,mode,40,6,35);
            new RideSynth().render(other,mode,40,-6,35);
            if(Arrays.equals(data,other))throw new AssertionError();
        }
        System.out.println("24 unique engines, acceleration, braking, missing speed and idle passed");
    }
}

package cn.cellfloat.monitor;
import java.util.*;
final class RibbonTest {
    public static void main(String[] args){
        RideSequence seq=new RideSequence();
        for(int[] wh:new int[][]{{240,110},{110,240},{160,160}}){
            int w=wh[0],h=wh[1];
            RimRibbon r=new RimRibbon(w,h);
            Set<Integer> forms=new HashSet<>();
            for(int mode=27;mode<=36;mode++){
                Set<Integer> frames=new HashSet<>();
                for(int f=0;f<96;f++){
                    float drive=seq.demo(f*100)/120;
                    r.render(mode,8,0xffffff,72,100,f*.1,f*.03,drive,seq);
                    int hash=Arrays.hashCode(r.pixels);
                    frames.add(hash);
                    if(f==46&&!forms.add(hash))throw new AssertionError();
                    for(int x=0;x<w;x++)if((r.pixels[x]>>>24)==0||(r.pixels[w*(h-1)+x]>>>24)==0)throw new AssertionError();
                    if(r.pixels[(h/2)*w+w/2]>>>24!=0)throw new AssertionError();
                }
                if(frames.size()<90)throw new AssertionError();
            }
        }
        System.out.println("2880 ribbon frames passed");
    }
}

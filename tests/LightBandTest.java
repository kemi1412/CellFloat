package cn.cellfloat.monitor;
import java.util.*;
final class LightBandTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    static int alpha(int pixel){return pixel>>>24;}
    static long frame(LightBand b,int style,int width,int level,int flow,int beat,float speed){
        b.render(style,0xff74e6fc,level,width,flow,beat,speed,120,.04f);
        long sum=0;
        for(int p:b.pixels)sum+=alpha(p);
        return sum;
    }
    public static void main(String[] args){
        int frames=0;
        for(int h:new int[]{84,192,420}){
            LightBand b=new LightBand(192,h);
            Set<Integer> hashes=new HashSet<>();
            for(int i=1;i<=12;i++){
                long narrow=frame(b,i,15,92,0,0,0);
                check(frame(b,i,100,92,0,0,0)>narrow*2);
                check(hashes.add(Arrays.hashCode(b.pixels)));
                check(frame(b,i,100,10,0,0,0)<narrow);
                for(int j=0;j<60;j++){
                    frame(b,i,72,92,100,100,j==0?Float.NaN:j*1.4f);
                    for(int x=0;x<b.w;x++){
                        check(alpha(b.pixels[x])>110&&alpha(b.pixels[(h-1)*b.w+x])>110);
                    }
                    for(int y=0;y<h;y++){
                        check(alpha(b.pixels[y*b.w])>110&&alpha(b.pixels[y*b.w+b.w-1])>110);
                    }
                    check(alpha(b.pixels[(h/2)*b.w+b.w/2])<10);
                    frames++;
                }
            }
            check(frame(b,0,72,92,100,100,30)==0);
            check(frame(b,8,72,0,100,100,30)==0);
        }
        LightBand b=new LightBand(96,192);
        frame(b,8,72,92,0,0,0);int hash=Arrays.hashCode(b.pixels);
        frame(b,8,72,92,0,0,0);check(hash==Arrays.hashCode(b.pixels));
        frame(b,8,72,92,200,0,0);check(hash!=Arrays.hashCode(b.pixels));
        hash=Arrays.hashCode(b.pixels);
        frame(b,8,72,92,0,200,0);check(hash!=Arrays.hashCode(b.pixels));
        System.out.println(frames+" continuous light frames, four edges, falloff, width, flow, pulse and off passed");
    }
}

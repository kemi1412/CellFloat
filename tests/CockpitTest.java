package cn.cellfloat.monitor;
import java.util.*;
final class CockpitTest extends MotionArt {
    int count,hash;
    void vertex(float x,float y,float width,int color){
        if(!Float.isFinite(x+y+width)||width<0||(color>>>24)>224)throw new AssertionError();
        count++;
        hash=Integer.rotateLeft(hash,7)*31+Integer.reverseBytes(color)+Float.floatToIntBits(x)+Float.floatToIntBits(y)*13+Float.floatToIntBits(width);
    }
    void line(float x,float y,float a,float b,float width,int c){vertex(x,y,width,c);vertex(a,b,width,c);}
    void circle(float x,float y,float r,float width,int c){vertex(x+r,y,width,c);}
    void text(String s,float x,float y,float size,float rotation,float width,int c){vertex(x,y,size,c);}
    void path(float[] xy,int n,boolean closed,float width,int c){
        for(int j=0;j<n;j++)vertex(xy[2*j],xy[2*j+1],width,c);
    }
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        RideSequence s=new RideSequence();
        Object ride=new Object();
        s.observe(ride,false,0);s.live(0);check(s.stage==0);
        s.observe(ride,true,30);s.live(1050);check(s.stage==1&&s.fill(0)>.99);
        s.observe(ride,true,2100);s.live(2180);check(s.stage==2);
        s.observe(ride,true,90000);s.live(90000);check(s.stage==2);
        s=new RideSequence();s.observe(ride,true,91000);s.live(91000);check(s.stage==2);
        s.observe(ride,false,92000);s.live(92100);check(s.stage==3);
        s.observe(ride,true,92200);s.live(92200);check(s.stage==1);
        s.observe(ride,false,92300);s.live(94150);check(s.stage==0);
        CockpitTest a=new CockpitTest();CockpitLights lights=new CockpitLights(a);
        for(int[] wh:new int[][]{{360,800},{800,360},{120,72}}){
            Set<Integer> signatures=new HashSet<>();
            for(int mode=17;mode<27;mode++){
                Set<Integer> frames=new HashSet<>();
                for(int i=0;i<9600;i+=100){
                    a.count=a.hash=0;
                    float v=s.demo(i)/120;
                    lights.draw(mode,8,0xff23eac3,72,100,i*.001f,i*.0003f,v,v,wh[0],wh[1],s);
                    check(a.count>0);frames.add(a.hash);
                    if(i==4600)check(signatures.add(a.hash));
                }
                if(frames.size()<=20)throw new AssertionError(mode+" only "+frames.size());
            }
        }
        System.out.println("Ride transitions and 2880 cockpit frames passed");
    }
}

package cn.cellfloat.monitor;
import java.util.Arrays;
public class BoardsTest {
    static int count;
    static void check(boolean ok){if(!ok)throw new AssertionError("Board test "+count);count++;}
    static byte[] jbd(int reg,int... values){
        byte[] f=new byte[values.length+7];f[0]=(byte)221;f[1]=(byte)reg;f[3]=(byte)values.length;
        int c=-values.length;
        for(int i=0;i<values.length;i++){f[4+i]=(byte)values[i];c-=values[i];}
        f[f.length-3]=(byte)(c>>8);f[f.length-2]=(byte)c;f[f.length-1]=119;return f;
    }
    static byte[] daly(int r,int... payload){
        byte[] f={(byte)165,1,(byte)r,8,0,0,0,0,0,0,0,0,0};
        for(int i=0;i<payload.length;i++)f[i+4]=(byte)payload[i];
        for(int i=0;i<12;i++)f[12]+=f[i];return f;
    }
    public static void main(String[] args){
        byte[] frame=jbd(3,2,139,255,156,1,244,3,232,0,0,0,0,0,0,0,0,0,0,0,50,3,2,1,11,165);
        byte[] cells=jbd(4,12,178,12,188);
        for(int i=0;i<=frame.length;i++){
            Protocol p=new Protocol(3);
            check(p.next(true)[5]==-3);
            check(p.feed(Arrays.copyOf(frame,i))==null);
            check(p.feed(Arrays.copyOfRange(frame,i,frame.length))==null);
            check(p.next(false)[5]==-4);
            Protocol.Data d=p.feed(cells);
            check(d!=null&&d.delta==10&&d.mv==6510&&d.ma==-1000&&d.temperature==25&&d.remainingAh==5);
            check(p.feed(cells)==null);
        }
        Protocol p=new Protocol(3);frame[8]++;check(p.feed(frame)==null&&p.feed(cells)==null);
        p=new Protocol(4);
        check((p.next(true)[2]&255)==144);
        check(p.feed(daly(144,2,8,0,0,117,58,3,32))==null);
        p.feed(daly(145,12,188,2,12,178,3));p.feed(daly(146,70));
        p.feed(daly(147,0,0,0,0,0,0,39,16));
        Protocol.Data d=p.feed(daly(148,16,2));
        check(d!=null&&d.mv==52000&&d.ma==-1000&&d.soc==80&&d.delta==10&&d.temperature==30&&d.remainingAh==10);
        check(d.probes(25,1500,31).mean==28&&d.hottest==3&&d.temperature==31);
        check(d.withRide(1,2,3,4,5).hottest==3);
        byte[] bad=daly(144);bad[12]++;check(p.feed(bad)==null&&p.rejected>0);
        System.out.println(count+" synthetic JBD/DALY checks passed");
    }
}

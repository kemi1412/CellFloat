package cn.cellfloat.monitor;
import java.util.Arrays;
import static cn.cellfloat.monitor.BoardsTest.jbd;
import static cn.cellfloat.monitor.BoardsTest.daly;

public class PartialBoardTest {
    static int tests;static long time;
    static void check(boolean b){if(!b)throw new AssertionError("partial "+tests);tests++;}
    static byte[] basic(int v,int remaining){
        return jbd(3,v>>8,v&255,255,156,remaining>>8,remaining&255,3,232,0,0,0,0,0,0,0,0,0,0,0,50,3,2,1,11,165);
    }
    static byte[] cells(){return jbd(4,12,178,12,188);}
    static byte[] mainDaly(){return daly(144,2,8,0,0,117,58,3,32);}
    static int mask(Protocol.Data data){return DisplayPolicy.available(DisplayPolicy.readings(data,null,false));}
    public static void main(String[] args){
        byte[] info=basic(651,500);
        for(int mode:new int[]{Protocol.JBD,Protocol.DALY}){
            time=100;Protocol p=new Protocol(mode,()->time);p.next(true);
            byte[] frame=mode==Protocol.JBD?info.clone():mainDaly();
            frame[frame.length-1]^=1;p.feed(frame);check(p.baseReading()==null);
            frame[frame.length-1]^=1;p.feed(frame);check(p.baseReading()!=null);
            time+=4000;check(p.baseReading()==null);
        }
        for(int edge=0;edge<=info.length;edge++){
            time=100;
            Protocol p=new Protocol(Protocol.JBD,()->time);p.next(true);
            check(p.feed(Arrays.copyOf(info,edge))==null);
            check(p.feed(Arrays.copyOfRange(info,edge,info.length))==null);
            Protocol.Data early=p.baseReading();
            check(early!=null&&mask(early)==55&&early.mv==6510&&early.temperature==25);
            check(p.endCycle()==null);p.next(false);time+=2000;
            Protocol.Data d=p.endCycle();
            check(d!=null&&mask(d)==55&&d.delta<0&&d.soc==50&&d.mv==6510&&d.ma==-1000);
            check(d.temperature==25&&p.measuredAt()==100&&p.endCycle()==null);
            check(p.feed(cells())==null);
            p.next(false);p.feed(info);p.next(false);time+=900;
            d=p.feed(cells());
            check(d!=null&&mask(d)==63&&d.delta==10&&p.endCycle()==null);
            p.next(false);p.feed(basic(651,65535));p.next(false);d=p.endCycle();
            check(mask(d)==39&&Double.isNaN(d.withRide(12,4,.5,12,60).rangeKm));
        }
        for(int v:new int[]{0,4,1500,65535}){
            Protocol p=new Protocol(Protocol.JBD);p.next(true);p.feed(basic(v,500));p.next(false);
            check(p.endCycle()==null&&p.baseReading()==null);
        }
        for(int missing=0;missing<16;missing++){
            time=700;
            Protocol p=new Protocol(Protocol.DALY,()->time);
            p.next(true);check(p.feed(mainDaly())==null);
            Protocol.Data first=p.baseReading();
            check(first!=null&&mask(first)==39&&first.soc==80&&Double.isNaN(first.temperature));
            byte[][] more={daly(145,12,188,2,12,178,3),daly(146,70),daly(147,0,0,0,0,0,0,39,16),daly(148,16,2)};
            Protocol.Data d=null;
            for(int j=0;j<4;j++){
                time+=500;check(p.endCycle()==null);p.next(false);
                if((missing&(1<<j))==0)d=p.feed(more[j]);
            }
            if(d==null)d=p.endCycle();
            check(p.baseReading()==null&&Double.isNaN(first.temperature)&&mask(first)==39);
            check(d!=null&&d.mv==52000&&d.ma==-1000&&d.soc==80&&p.measuredAt()==700);
            check(d.delta==((missing&1)==0?10:-1));
            check(Double.isFinite(d.temperature)==((missing&10)==0));
            check(Double.isFinite(d.remainingAh)==((missing&4)==0));
            check(d.count==((missing&8)==0?16:0));
            check(mask(d)==(39+((missing&1)==0?8:0)+((missing&4)==0?16:0)));
            check(p.endCycle()==null);
        }
        for(int mode:new int[]{Protocol.DALY,Protocol.JBD}){
            for(int elapsed:new int[]{-1,3999,4000,10000}){
                time=1000;Protocol p=new Protocol(mode,()->time);
                p.next(true);p.feed(mode==Protocol.DALY?mainDaly():info);time+=elapsed;
                for(int j=1;j<(mode==Protocol.DALY?5:2);j++)p.next(false);
                check((p.endCycle()!=null)==(elapsed==3999));check(p.endCycle()==null);
            }
            byte[] damaged=mode==Protocol.DALY?mainDaly():basic(651,500);
            damaged[5]^=1;
            Protocol p=new Protocol(mode);p.next(true);
            check(p.feed(damaged)==null);
            for(int j=1;j<(mode==Protocol.DALY?5:2);j++)p.next(false);
            check(p.endCycle()==null);
        }
        System.out.println(tests+" partial JBD and DALY reading checks passed");
    }
}

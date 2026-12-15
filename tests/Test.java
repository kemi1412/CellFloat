package cn.cellfloat.monitor;
import java.util.*;
import java.nio.file.*;
public class Test {
 static int passed;
 static void check(boolean v){if(!v)throw new AssertionError();passed++;}
 static void sample(String name,int type,int mv,int ma,int soc,int delta,int count,double ah)throws Exception{
   byte[] frame=Files.readAllBytes(Paths.get(name));
   Protocol.Data d=new Protocol(type).feed(frame);
   System.out.println(name+" "+(d==null?"rejected":(d.layout+" "+d.mv+" "+d.ma+" "+d.soc+" "+d.delta+" "+d.count)));
   check(d!=null&&d.mv==mv&&d.ma==ma&&d.soc==soc&&d.count==count&&d.delta==delta);
   check(Math.abs(d.remainingAh-ah)<0.001);check(Math.abs(d.powerWatts()-(double)mv*ma/1_000_000)<0.000001);
   for(int i=1;i<frame.length;i++){
    Protocol p=new Protocol(type);
    check(p.feed(Arrays.copyOf(frame,i))==null);
    check(p.feed(Arrays.copyOfRange(frame,i,frame.length))!=null);
    byte[] corrupt=frame.clone(); corrupt[i]^=1;
    check(p.feed(corrupt)==null);check(p.feed(frame)!=null);
   }
   byte[] both=new byte[frame.length*2+3];System.arraycopy(frame,0,both,3,frame.length);System.arraycopy(frame,0,both,3+frame.length,frame.length);
   check(new Protocol(type).feed(both)!=null);
 }
 public static void main(String[] args)throws Exception{
  check(Protocol.request(0,true)[19]==0x11);check(Protocol.request(0,false)[19]==0x10);
   check(Protocol.EXAMPLE.line(5,false).equals("52.76V   79%"));
    check(Protocol.labels.length==11&&Protocol.units.length==11);
   sample("jk57",0,52971,2329,56,6,16,113.245);
   sample("jk97",0,26509,-7063,68,3,8,142.464);
   sample("jk137",0,53224,31881,25,17,16,49.286);
   sample("jk214",0,26481,-12684,78,5,8,244.296);
   sample("ant96",1,50880,2100,10,148,22,9.957766);
   sample("old121",2,54200,0,100,168,16,139.992578);
   sample("old179",2,48800,-8000,41,41,14,68.769939);
   Protocol.Data metrics=Protocol.EXAMPLE.withRide(20.0,3.5,0.8,39.5,600);
   check(metrics.value(6).equals("39.5")&&metrics.value(7).equals("1.25")&&metrics.value(8).equals("20.0")&&metrics.value(9).equals("3.50")&&metrics.value(10).equals("10"));
   System.out.println(passed+" protocol checks passed");
 }
}

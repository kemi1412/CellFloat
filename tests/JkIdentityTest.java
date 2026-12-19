package cn.cellfloat.monitor;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public class JkIdentityTest {
    static int checks;
    static void check(boolean ok){if(!ok)throw new AssertionError("check "+(checks+1));checks++;}
    static byte[] frame(){
        byte[] b=new byte[300];
        b[0]=0x55;b[1]=(byte)0xaa;b[2]=(byte)0xeb;b[3]=(byte)0x90;b[4]=3;b[5]=4;
        put(b,6,"JK-B2A24S15P");put(b,22,"10.XW");put(b,30,"10.07");
        put(b,38,"NOT-PUBLIC");put(b,112,"not-a-reading");
        return seal(b);
    }
    static void put(byte[] b,int pos,String s){
        byte[] t=s.getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(t,0,b,pos,t.length);
    }
    static byte[] seal(byte[] b){
        b[299]=0;for(int i=0;i<299;i++)b[299]+=b[i];return b;
    }
    static void valid(JkIdentity j){
        check(j.identified());
        check(j.label(false).equals("JK-B2A24S15P  ·  硬件 10.XW  ·  固件 10.07"));
        check(j.label(true).equals("JK-B2A24S15P  ·  HW 10.XW  ·  FW 10.07"));
    }
    public static void main(String[] args)throws Exception{
        byte[] b=frame(),reading=Files.readAllBytes(Paths.get("tests/samples/jk137"));
        for(int split=0;split<300;split++){
            JkIdentity j=new JkIdentity();j.feed(new byte[]{11,85,85,0,85});
            j.feed(Arrays.copyOf(b,split));check(j.label(true).isEmpty());
            j.feed(Arrays.copyOfRange(b,split,b.length));valid(j);
            j=new JkIdentity();byte[] bad=b.clone();bad[split]^=1;
            j.feed(bad);check(!j.identified());j.feed(b);valid(j);
            j=new JkIdentity();j.feed(Arrays.copyOf(b,split));j.feed(b);valid(j);
        }
        byte[] x=frame();x[4]=2;
        JkIdentity j=new JkIdentity();j.feed(seal(x));check(!j.identified());
        x=frame();x[6]='A';j.feed(seal(x));check(!j.identified());
        x=frame();x[8]=10;j.feed(seal(x));check(!j.identified());
        x=frame();x[22]='!';x[30]=0;j.feed(seal(x));check(j.label(true).equals("JK-B2A24S15P"));
        j=new JkIdentity();j.feed(reading);check(!j.identified());
        for(byte v:b)j.feed(new byte[]{v});valid(j);
        Protocol p=new Protocol(Protocol.JK);
        check(p.feed(b)==null);check(p.feed(reading).mv==53224);
        j=new JkIdentity();byte[] combined=Arrays.copyOf(reading,reading.length+300);
        System.arraycopy(b,0,combined,reading.length,300);j.feed(combined);valid(j);
        check(p.feed(combined).mv==53224);
        System.out.println(checks+" JK device identification checks passed");
    }
}

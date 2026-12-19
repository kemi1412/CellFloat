package cn.cellfloat.monitor;
import java.util.Arrays;
import static cn.cellfloat.monitor.AntLogin.State.*;

public final class AntLoginTest {
    private static int checks;
    private static final String SAMPLE="a7T9zP2q"; // Synthetic fixture only
    private static final byte[] OK=hex("7e a1 43 4a 01 02 01 00 9d 5b aa 55");
    private static void check(boolean b){if(!b)throw new AssertionError("check "+(checks+1));checks++;}
    private static byte[] hex(String value){
        String[] words=value.split(" ");byte[] result=new byte[words.length];
        for(int i=0;i<words.length;i++)result[i]=(byte)Integer.parseInt(words[i],16);
        return result;
    }
    private static AntLogin sent(){
        AntLogin a=new AntLogin(0);
        check(Arrays.equals(a.submit(new StringBuilder(SAMPLE),10),hex("7e a1 23 4a 01 08 61 37 54 39 7a 50 32 71 9a d7 aa 55")));
        check(a.submit(SAMPLE,11)==null);
        return a;
    }
    public static void main(String[] args){
        for(String bad:new String[]{null,"","short","a7T9zP2q9","华7T9zP2q","\n7T9zP2q","a7T9zP2\u007f"}){
            AntLogin a=new AntLogin(3);check(a.submit(bad,5)==null);check(a.state(8)==ENTRY);
        }
        for(boolean early:new boolean[]{false,true})for(int split=0;split<=OK.length;split++){
            AntLogin a=sent();
            if(early)a.written(12);
            a.receive(hex("7e a1 11 4a 01 02 7e"),13);
            a.receive(Arrays.copyOfRange(OK,0,split),14);
            if(split<OK.length)check(a.state(15)==SENT);
            a.receive(Arrays.copyOfRange(OK,split,OK.length),16);
            if(!early){check(a.state(16)==SENT);a.written(17);}
            check(a.state(18)==GRANTED);
            check(a.submit(SAMPLE,19)==null);
        }
        for(int i=0;i<OK.length;i++){
            byte[] broken=OK.clone();broken[i]^=1;
            AntLogin a=sent();a.written(12);a.receive(broken,13);
            check(a.state(20)!=GRANTED);check(a.state(8020)!=GRANTED);
        }
        for(String result:new String[]{"7e a1 43 4a 01 02 00 00 9c cb aa 55","7e a1 43 4a 01 02 02 00 9d ab aa 55"}){
            AntLogin a=sent();a.written(13);a.receive(hex(result),14);
            check(a.state(15)==DENIED);a.receive(OK,16);check(a.state(17)==DENIED);
        }
        AntLogin before=new AntLogin(0);before.receive(OK,2);before.written(3);
        check(before.state(89999)==ENTRY);check(before.submit(SAMPLE,90000)==null);check(before.state(90001)==EXPIRED);
        AntLogin late=sent();late.written(80);late.receive(OK,8010);check(late.state(8010)==EXPIRED);
        AntLogin noAck=sent();noAck.receive(OK,81);noAck.written(8011);check(noAck.state(8012)==EXPIRED);
        AntLogin cancelled=sent();cancelled.close();cancelled.written(30);cancelled.receive(OK,40);
        check(cancelled.state(40)==CLOSED);check(cancelled.submit(SAMPLE,41)==null);
        AntLogin fresh=sent();fresh.written(21);fresh.receive(Protocol.request(Protocol.ANT,false),30);
        check(fresh.state(31)==SENT);check(fresh.state(8010)==EXPIRED);
        System.out.println(checks+" ANT read-only login checks passed");
    }
}

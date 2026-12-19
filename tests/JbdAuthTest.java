package cn.cellfloat.monitor;

import java.util.Arrays;
import static cn.cellfloat.monitor.JbdAuth.State.*;

public final class JbdAuthTest {
    private static int checks;
    private static final byte[] ADDRESS=hex("a1 b2 c3 d4 e5 f6");
    private static void check(boolean value){if(!value)throw new AssertionError("check "+(checks+1));checks++;}
    private static byte[] hex(String text){String[] parts=text.split(" ");byte[] out=new byte[parts.length];for(int i=0;i<out.length;i++)out[i]=(byte)Integer.parseInt(parts[i],16);return out;}
    private static byte[] reply(int command,int... data){
        byte[] out=new byte[5+data.length];out[0]=(byte)0xff;out[1]=(byte)0xaa;out[2]=(byte)command;out[3]=(byte)data.length;
        int sum=command+data.length;for(int i=0;i<data.length;i++){out[4+i]=(byte)data[i];sum+=data[i];}out[out.length-1]=(byte)sum;return out;
    }
    private static JbdAuth probing(){JbdAuth a=new JbdAuth(ADDRESS,0);check(Arrays.equals(a.start(1),hex("ff aa 15 06 30 30 30 30 30 30 3b")));return a;}
    public static void main(String[] args){
        for(String bad:new String[]{null,"","12345","1234567","12345\n","中文123"})check(!JbdAuth.valid(bad));
        check(JbdAuth.valid("123456"));
        byte[] keyRequired=reply(0x15,0);
        byte[] random=reply(0x17,0x2a);
        byte[] accepted=reply(0x18,0);
        for(int split=0;split<=keyRequired.length;split++){
            JbdAuth a=probing();
            a.receive(Arrays.copyOfRange(keyRequired,0,split),2);
            if(split<keyRequired.length)check(a.state(3)==PROBING);
            a.receive(Arrays.copyOfRange(keyRequired,split,keyRequired.length),4);
            check(a.state(5)==ENTRY);
            byte[] getRandom=a.submit("123456",6);check(Arrays.equals(getRandom,hex("ff aa 17 00 17")));
            check(a.submit("123456",7)==null);
            byte[] sendPassword=a.receive(random,8);
            check(Arrays.equals(sendPassword,hex("ff aa 18 06 ba aa 1a 0a fa ea 8a")));
            check(a.state(9)==WAIT_PASSWORD);
            a.receive(accepted,10);check(a.state(11)==GRANTED);
            a.close();check(a.state(12)==CLOSED);
        }
        JbdAuth noPassword=probing();noPassword.receive(reply(0x15,2),2);check(noPassword.state(3)==GRANTED);
        JbdAuth rejected=probing();rejected.receive(reply(0x15,1),2);check(rejected.state(3)==DENIED);
        JbdAuth wrong=probing();byte[] corrupt=keyRequired.clone();corrupt[corrupt.length-1]^=1;wrong.receive(corrupt,2);check(wrong.state(3)==BAD_FRAME);
        JbdAuth denied=probing();denied.receive(keyRequired,2);denied.submit("123456",3);denied.receive(random,4);denied.receive(reply(0x18,1),5);check(denied.state(6)==DENIED);
        Protocol decoder=new Protocol(Protocol.JBD,()->100);
        check(decoder.feed(hex("dd a5 01 00 ff ff 77"))==null);check(decoder.accessDenied);
        JbdAuth timeoutProbe=probing();check(timeoutProbe.state(8001)==EXPIRED);
        JbdAuth timeoutEntry=probing();timeoutEntry.receive(keyRequired,2);check(timeoutEntry.state(90002)==EXPIRED);
        JbdAuth timeoutReply=probing();timeoutReply.receive(keyRequired,2);timeoutReply.submit("123456",3);check(timeoutReply.state(8003)==EXPIRED);
        JbdAuth cancelled=probing();cancelled.close();check(cancelled.submit("123456",4)==null);
        System.out.println(checks+" JBD user-authentication checks passed");
    }
}

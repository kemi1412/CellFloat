package cn.cellfloat.monitor;

import java.util.Arrays;

/**
 * Passive reader for the public model, hardware and software fields of JK02 info frames.
 * Only offsets 6..37 are buffered. The rest is included in the checksum, never decoded.
 * It does not send commands, decide authentication or create a battery reading.
 */
final class JkIdentity {
    private static final int[] HEADER={0x55,0xaa,0xeb,0x90};
    private final byte[] fields=new byte[32];
    private int match,position,sum;
    private String model="",hardware="",software="";
    boolean identified(){return !model.isEmpty();}

    void feed(byte[] bytes){
        if(bytes==null||identified())return;
        for(byte value:bytes){
            int octet=value&255;
            if(match==4&&octet==3){
                Arrays.fill(fields,(byte)0);
                match=0;position=5;sum=0x55+0xaa+0xeb+0x90+3;
                continue;
            }
            match=match<4&&HEADER[match]==octet?match+1:octet==HEADER[0]?1:0;
            if(position==0)continue;
            if(position==299){
                if((sum&255)==octet)decode();
                Arrays.fill(fields,(byte)0);position=0;
                if(identified())return;
            }else{
                if(position>=6&&position<38)fields[position-6]=value;
                sum+=octet;position++;
            }
        }
    }
    private void decode(){
        String id=read(0,16);
        if(id.length()<4||!id.regionMatches(true,0,"JK",0,2)||!digit(id))return;
        model=id;
        String hw=read(16,8),sw=read(24,8);
        if(digit(hw))hardware=hw;
        if(digit(sw))software=sw;
    }
    private static boolean digit(String s){
        for(int i=0;i<s.length();i++)if(s.charAt(i)>='0'&&s.charAt(i)<='9')return true;
        return false;
    }
    private String read(int offset,int length){
        StringBuilder text=new StringBuilder(length);
        for(int j=offset;j<offset+length;j++){
            int c=fields[j]&255;
            if(c==0||c==255)break;
            if(!(c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||" .-_+/".indexOf(c)>=0))return "";
            text.append((char)c);
        }
        return text.toString().trim();
    }
    String label(boolean english){
        if(!identified())return "";
        String result=model;
        if(!hardware.isEmpty())result+=(english?"  ·  HW ":"  ·  硬件 ")+hardware;
        if(!software.isEmpty())result+=(english?"  ·  FW ":"  ·  固件 ")+software;
        return result;
    }
}

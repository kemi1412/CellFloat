package cn.cellfloat.monitor;

import java.util.Arrays;

/** One explicit user login for ANT 7E A1. No credentials are retained for reconnect. */
final class AntLogin {
    enum State { ENTRY, SENT, GRANTED, DENIED, BAD_FRAME, EXPIRED, CLOSED }
    private static final int[] HEADER={0x7e,0xa1,0x43,0x4a,0x01,0x02};
    private final byte[] reply=new byte[12];
    private int size;
    private long deadline;
    private boolean wrote,confirmed;
    private State state=State.ENTRY;

    AntLogin(long now){deadline=now+90000;}
    static String key(String address){return "ant.level1."+address;}
    static boolean valid(CharSequence text){
        if(text==null||text.length()!=8)return false;
        for(int i=0;i<8;i++)if(text.charAt(i)<32||text.charAt(i)>126)return false;
        return true;
    }
    private static int crc(byte[] packet){
        int x=0xffff;
        for(int i=1;i<packet.length-4;i++){
            x^=packet[i]&255;
            for(int bit=0;bit<8;bit++)x=(x>>>1)^((x&1)==1?0xa001:0);
        }
        return x;
    }
    State state(long now){
        if((state==State.ENTRY||state==State.SENT)&&now>=deadline)end(State.EXPIRED);
        return state;
    }
    /** The caller owns this single-use frame and must erase it after the write. */
    byte[] submit(CharSequence value,long now){
        if(state(now)!=State.ENTRY||!valid(value))return null;
        byte[] frame={0x7e,(byte)0xa1,0x23,0x4a,1,8,0,0,0,0,0,0,0,0,0,0,(byte)0xaa,0x55};
        for(int i=0;i<8;i++)frame[i+6]=(byte)value.charAt(i);
        int crc=crc(frame);frame[14]=(byte)crc;frame[15]=(byte)(crc>>8);
        state=State.SENT;deadline=now+8000;
        return frame;
    }
    void written(long now){
        if(state(now)!=State.SENT)return;
        wrote=true;
        if(confirmed)end(State.GRANTED);
    }
    void receive(byte[] chunk,long now){
        if(state(now)!=State.SENT||confirmed||chunk==null)return;
        for(byte v:chunk){
            if(size<HEADER.length&&(v&255)!=HEADER[size]){
                size=0;
                if((v&255)!=HEADER[0])continue;
            }
            reply[size++]=v;
            if(size!=reply.length)continue;
            if((reply[10]&255)!=0xaa||reply[11]!=0x55||crc(reply)!=((reply[8]&255)|((reply[9]&255)<<8))){
                end(State.BAD_FRAME);
            }else if(reply[6]!=1||reply[7]!=0){
                end(State.DENIED);
            }else{
                confirmed=true;
                if(wrote)end(State.GRANTED);
            }
            return;
        }
    }
    private void end(State result){Arrays.fill(reply,(byte)0);size=0;state=result;}
    void close(){end(State.CLOSED);}
}

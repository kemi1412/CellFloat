package cn.cellfloat.monitor;

import java.util.Arrays;

/** One connection-scoped JBD user-password exchange. It never persists credentials. */
final class JbdAuth {
    enum State { PROBING, ENTRY, WAIT_RANDOM, WAIT_PASSWORD, GRANTED, DENIED, BAD_FRAME, EXPIRED, CLOSED }
    private static final int HEADER_A=0xff,HEADER_B=0xaa;
    private final byte[] address=new byte[6];
    private final byte[] buffer=new byte[64];
    private int size;
    private byte[] password;
    private long deadline;
    private State state=State.PROBING;

    JbdAuth(byte[] address,long now){
        if(address==null||address.length!=6)throw new IllegalArgumentException("JBD address must be 6 bytes");
        System.arraycopy(address,0,this.address,0,6);
        deadline=now+8000;
    }
    static boolean valid(CharSequence text){
        if(text==null||text.length()!=6)return false;
        for(int i=0;i<6;i++)if(text.charAt(i)<32||text.charAt(i)>126)return false;
        return true;
    }
    private static int u(byte b){return b&255;}
    private static byte checksum(byte[] data,int start,int length){
        int sum=0;for(int i=start;i<start+length;i++)sum+=u(data[i]);return (byte)sum;
    }
    private static byte[] frame(int command,byte[] data){
        int len=data==null?0:data.length;byte[] out=new byte[5+len];
        out[0]=(byte)HEADER_A;out[1]=(byte)HEADER_B;out[2]=(byte)command;out[3]=(byte)len;
        if(len>0)System.arraycopy(data,0,out,4,len);
        out[4+len]=checksum(out,2,2+len);return out;
    }
    byte[] start(long now){
        if(state!=State.PROBING)return null;
        deadline=now+8000;
        byte[] appKey={'0','0','0','0','0','0'};
        byte[] out=frame(0x15,appKey);Arrays.fill(appKey,(byte)0);return out;
    }
    State state(long now){
        if((state==State.PROBING||state==State.WAIT_RANDOM||state==State.WAIT_PASSWORD||state==State.ENTRY)&&now>=deadline){
            clearSecret();state=State.EXPIRED;clearBuffer();
        }
        return state;
    }
    byte[] submit(CharSequence value,long now){
        if(state(now)!=State.ENTRY||!valid(value))return null;
        password=new byte[6];for(int i=0;i<6;i++)password[i]=(byte)value.charAt(i);
        state=State.WAIT_RANDOM;deadline=now+8000;
        return frame(0x17,null);
    }
    /** Returns the next protocol frame, if this response advances the exchange. */
    byte[] receive(byte[] chunk,long now){
        if(chunk==null||state(now)==State.EXPIRED||state==State.CLOSED)return null;
        byte[] next=null;
        for(byte value:chunk){
            if(size==0&&u(value)!=HEADER_A)continue;
            if(size==1&&u(value)!=HEADER_B){size=u(value)==HEADER_A?1:0;if(size==1)buffer[0]=value;continue;}
            if(size>=buffer.length){clearBuffer();state=State.BAD_FRAME;return null;}
            buffer[size++]=value;
            if(size<4)continue;
            int len=u(buffer[3]);
            if(len>32){clearBuffer();state=State.BAD_FRAME;return null;}
            int total=5+len;
            if(size<total)continue;
            if(checksum(buffer,2,2+len)!=buffer[4+len]){
                clearBuffer();state=State.BAD_FRAME;return null;
            }
            int command=u(buffer[2]);int first=len>0?u(buffer[4]):-1;
            if(command==0x15&&state==State.PROBING&&len==1){
                if(first==0){state=State.ENTRY;deadline=now+90000;}
                else if(first==2)state=State.GRANTED;
                else state=State.DENIED;
            }else if(command==0x17&&state==State.WAIT_RANDOM&&len==1){
                next=passwordFrame(first);clearSecret();state=State.WAIT_PASSWORD;deadline=now+8000;
            }else if(command==0x18&&state==State.WAIT_PASSWORD&&len==1){
                state=first==0?State.GRANTED:State.DENIED;clearSecret();
            }
            int remaining=size-total;
            if(remaining>0)System.arraycopy(buffer,total,buffer,0,remaining);
            Arrays.fill(buffer,remaining,size,(byte)0);size=remaining;
            if(next!=null||state==State.GRANTED||state==State.DENIED)break;
        }
        return next;
    }
    private byte[] passwordFrame(int random){
        if(password==null||password.length!=6){state=State.BAD_FRAME;return null;}
        byte[] encrypted=new byte[6];
        for(int i=0;i<6;i++)encrypted[i]=(byte)(((u(address[i])^u(password[i]))+random)&255);
        byte[] out=frame(0x18,encrypted);Arrays.fill(encrypted,(byte)0);return out;
    }
    private void clearSecret(){if(password!=null){Arrays.fill(password,(byte)0);password=null;}}
    private void clearBuffer(){Arrays.fill(buffer,(byte)0);size=0;}
    void close(){clearSecret();clearBuffer();Arrays.fill(address,(byte)0);state=State.CLOSED;}
}
